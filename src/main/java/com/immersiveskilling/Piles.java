/*
 * Copyright (c) 2026, AoceanP <https://github.com/AoceanP>
 * All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions are met:
 *
 * 1. Redistributions of source code must retain the above copyright notice, this
 *    list of conditions and the following disclaimer.
 * 2. Redistributions in binary form must reproduce the above copyright notice,
 *    this list of conditions and the following disclaimer in the documentation
 *    and/or other materials provided with the distribution.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS" AND
 * ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE IMPLIED
 * WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE
 * DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT OWNER OR CONTRIBUTORS BE LIABLE FOR
 * ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL DAMAGES
 * (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR SERVICES;
 * LOSS OF USE, DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND
 * ON ANY THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT
 * (INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE OF THIS
 * SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.
 */
package com.immersiveskilling;

import com.immersiveskilling.kit.core.Checks;
import com.immersiveskilling.kit.core.GameUnits;
import com.immersiveskilling.kit.core.Motion;
import com.immersiveskilling.kit.props.Prop;
import com.immersiveskilling.kit.props.PropGroup;
import com.immersiveskilling.kit.props.PropPath;
import com.immersiveskilling.kit.props.Props;
import com.immersiveskilling.kit.props.SpringOpen;
import com.immersiveskilling.kit.props.Toss;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import net.runelite.api.gameval.ItemID;

/**
 * Looks after every pile: makes it, throws things on it, and clears it away when you leave. This was spread over the
 * plugin. Here the rules are in one place: one pile for each spot you stand on, or for each job on a boat, counts that
 * are always right, a rare find that's never lost on a full pile, and nothing that jumps.
 */
final class Piles
{
	/** The most piles at once. The one unused the longest makes room. */
	static final int MOST_PILES = 4;
	/** How long a pile stays after you walk off. Coming back in time keeps it. */
	static final double STAY_SECONDS = 2.5;
	/** How far away you have to be before you've walked off, in tiles. */
	static final double WALK_AWAY_TILES = 8;
	/** From this far you couldn't see it, so it goes whatever the setting, in tiles. */
	static final double FAR_TILES = 20;
	/** A pile made for the same tree or rock is used again from up to this many tiles away. */
	static final double REUSE_TILES = 3.5;
	/** How big a pile is when there's no free tile and it goes at your heels. */
	static final double HEEL_SCALE = 0.6;
	/** How far behind the middle of your tile it goes then, in local units. */
	static final double HEEL_BACK = 38;
	/** How much bigger than its model the original look's fishing basket is. */
	static final double PLAIN_BASKET_GROWTH = 200.0 / GameUnits.NORMAL_SCALE;
	/** How long a fresh bar stays red before it cools, and how long that takes. */
	static final double COOL_SECONDS = 1.8;
	/** How soon after a rare find sets off on a full pile the top item makes room. */
	private static final double MAKE_ROOM_SECONDS = 0.35;
	/** How far above a full pile a new item lands before it sinks in. */
	private static final double FULL_LIFT = PileLayout.LAYER_HEIGHT;
	/** How much further than that it sinks. */
	private static final double SINK_EXTRA = 6;
	/** How fast the bump of a landing travels through a pile, in local units a second. */
	private static final double BUMP_SPEED = 900;
	/** How far things hop from it right beside the landing. */
	private static final double BUMP_HEIGHT = 5;
	/** How far away the hop is half as high. */
	private static final double BUMP_FADE = 22;
	/** How far a container rocks when something lands in it, in game turns ... */
	private static final double ROCK_LIGHT = 0.0525 / (2 * Math.PI) * GameUnits.FULL_TURN;
	/** ... and how much further for something heavy. */
	private static final double ROCK_HEAVY = 0.0875 / (2 * Math.PI) * GameUnits.FULL_TURN;
	/** Throws differ in height by this share, from the lowest ... */
	private static final double VARY_LEAST = 0.88;
	/** ... to this much more. */
	private static final double VARY_SPAN = 0.24;
	/** How many different heights there are. */
	private static final int VARY_STEPS = 11;
	/** Steps through them in a mixed-up order. */
	private static final int VARY_STRIDE = 37;
	/** A fish this long, in local units, weighs next to nothing ... */
	private static final double LIGHT_LENGTH = 18;
	/** ... and one this much longer is as heavy as they get. */
	private static final double HEAVY_SPAN = 30;
	/** The lengths of a container's first item when its shape isn't known. */
	private static final double UNKNOWN_LENGTH = 30;
	/** How far along an item its sparkles reach, as a share of its length. */
	private static final double SPARKLE_SHARE = 0.35;

	/** Something that just landed. */
	static final class Landing
	{
		/** The pile it landed on. */
		final Pile pile;
		/** What landed. */
		final Arrival item;
		/** Where: {east, north, height}. */
		final double[] at;
		/** When. */
		final double time;

		/** Stores one landing. */
		Landing(Pile pile, Arrival item, double[] at, double time)
		{
			this.pile = pile;
			this.item = item;
			this.at = at;
			this.time = time;
		}
	}

	/** What the plugin does when something happens to a pile. */
	interface Listener
	{
		/** Something is on its way. */
		void launched(Landing landing);

		/** Something landed. */
		void landed(Landing landing);

		/** A pile is about to be cleared because you left. */
		double leaving(Pile pile);

		/** Where a new pile goes, as {x, y, size}, or null when there's no room. */
		double[] spotFor(Arrival item, Set<Long> taken);

		/** How high the ground is over the sea at a spot on a pile's boat, which is 0 off the boat's map. */
		double overSea(Pile pile, double x, double y);
	}

	/** Moves the models. */
	private final Props props;
	/** Builds the models. */
	private final ItemModels models;
	/** The plugin. */
	private final Listener listener;
	/** Every pile, oldest first. */
	private final List<Pile> piles = new ArrayList<>();
	/** What hasn't landed yet. */
	private final List<Landing> landings = new ArrayList<>();
	/** The pile the last item went to, or null. */
	private Pile last;
	/** The number of the next pile. */
	private int nextId;
	/** Whether containers and paint are used. */
	private boolean detailed = true;
	/** The most items a pile shows. */
	private int cap = 6;

	/** Starts with no piles. */
	Piles(Props props, ItemModels models, Listener listener)
	{
		this.props = Checks.notNull(props, "props");
		this.models = Checks.notNull(models, "models");
		this.listener = Checks.notNull(listener, "listener");
	}

	/** Sets the look and the size of new piles. */
	void setUp(boolean hd, int most)
	{
		detailed = hd;
		cap = Checks.atLeast(most, 1, "most");
	}

	/** Throws an item on its pile. */
	Pile add(Arrival item, double[] facing, int heading, int plane)
	{
		Checks.notNull(Checks.notNull(item, "item").from, "item.from");
		Checks.notNull(item.work, "item.work");
		Checks.notNull(facing, "facing");
		Pile pile = find(item, plane);
		if (pile == null)
		{
			pile = make(item, facing, heading, plane);
		}
		pile.lastUsed = item.now;
		pile.leavesAt = Pile.NOT_LEAVING;
		pile.isDone = false;
		pile.count(item.name, item.quantity);
		last = pile;
		ItemMesh mesh = models.mesh(item.itemId);
		if (mesh == null)
		{
			return pile;
		}
		Packing packing = packingFor(pile, item.itemId, mesh);
		pile.mostShown = packing.mostShown;
		boolean full = pile.resting.size() >= packing.mostShown;
		boolean stays = !full || item.tier != null;
		int index = !full ? pile.resting.size() : stays ? makeRoom(pile, item.now) : packing.mostShown - 1;
		send(pile, item, packing, mesh, index, stays);
		return pile;
	}

	/** The pile an item belongs on. */
	private Pile find(Arrival item, int plane)
	{
		long stand = PileLayout.key(item.standX, item.standY);
		String resource = resourceKey(item);
		Pile near = null;
		for (Pile each : piles)
		{
			if (each.activity != item.activity || each.plane != plane || each.view != props.getView())
			{
				continue;
			}
			double dx = Math.abs(each.x - middle(item.standX));
			double dy = Math.abs(each.y - middle(item.standY));
			double away = Math.hypot(dx, dy);
			double gap = (detailed ? SpotFinder.PILE_REACH : SpotFinder.LOOSE_REACH) * each.scale;
			if (item.isOnBoat && (each.isDone || each.stand != stand && Math.max(dx, dy) < gap + SpotFinder.YOUR_REACH))
			{
				// You're standing in it, or it's going already, so another one is used.
				each.isDone = true;
				continue;
			}
			if (each.stand == stand)
			{
				return each;
			}
			if (item.isOnBoat && away <= WALK_AWAY_TILES * GameUnits.TILE_SIZE
				|| item.workSize > 0 && each.resource.equals(resource) && away <= REUSE_TILES * GameUnits.TILE_SIZE)
			{
				near = each;
			}
		}
		return near;
	}

	/** A name for what an item came from. */
	static String resourceKey(Arrival item)
	{
		return item.workSize <= 0 ? "" : (int) Math.floor(item.work[0] / GameUnits.TILE_SIZE) + ","
			+ (int) Math.floor(item.work[1] / GameUnits.TILE_SIZE);
	}

	/** The middle of a tile. */
	static double middle(int tile)
	{
		return tile * (double) GameUnits.TILE_SIZE + GameUnits.HALF_TILE;
	}

	/** Makes a pile. */
	private Pile make(Arrival item, double[] facing, int heading, int plane)
	{
		if (piles.size() >= MOST_PILES)
		{
			clear(Collections.min(piles, Comparator.comparingDouble(each -> each.lastUsed)), item.now);
		}
		Set<Long> taken = new HashSet<>();
		for (Pile each : piles)
		{
			if (each.view == props.getView() && each.plane == plane)
			{
				taken.add(PileLayout.key((int) Math.floor(each.x / GameUnits.TILE_SIZE),
					(int) Math.floor(each.y / GameUnits.TILE_SIZE)));
			}
		}
		double[] spot = listener.spotFor(item, taken);
		if (spot == null && item.isOnBoat)
		{
			// There's no room beside the crates of other jobs, so they leave right away.
			clearAll(item.now);
			spot = listener.spotFor(item, Collections.emptySet());
		}
		double x = spot != null ? spot[0] : middle(item.standX) - facing[0] * HEEL_BACK;
		double y = spot != null ? spot[1] : middle(item.standY) - facing[1] * HEEL_BACK;
		int turn = Math.round(heading / (float) GameUnits.QUARTER_TURN) * GameUnits.QUARTER_TURN & GameUnits.TURN_MASK;
		Pile pile = new Pile(nextId++, item.activity, resourceKey(item), PileLayout.key(item.standX, item.standY), x, y,
			plane, props.getView(), turn, spot != null ? spot[2] : HEEL_SCALE);
		piles.add(pile);
		putDownHolder(pile, item);
		return pile;
	}

	/** Puts a pile's container down. */
	private void putDownHolder(Pile pile, Arrival item)
	{
		ItemModels.Look look = null;
		if (detailed)
		{
			Holder holder = Holder.of(item.activity, item.name);
			ItemMesh own = holder == null ? null : models.mesh(holder.itemId);
			if (own != null)
			{
				ItemMesh first = models.mesh(item.itemId);
				pile.holder = holder;
				pile.growth = holder.growthFor(own, first == null ? UNKNOWN_LENGTH : first.length);
				look = models.holder(holder, pile.growth, pile.scale);
			}
		}
		else if (item.activity == Activity.FISHING)
		{
			look = models.look(ItemID.BASKET_EMPTY, null, 0).sized(PLAIN_BASKET_GROWTH * pile.scale);
		}
		if (look != null)
		{
			pile.holderProp = props.launch(look, PropGroup.BASKET, pile.plane,
				new SpringOpen(pile.x, pile.y, 0, pile.turn), item.now);
			if (pile.holderProp != null)
			{
				pile.holderProp.pile = pile.id;
			}
		}
	}

	/** How an item is packed on a pile. */
	private Packing packingFor(Pile pile, int itemId, ItemMesh mesh)
	{
		return pile.packings.computeIfAbsent(itemId, id -> pile.holder != null
			? Packing.inside(pile.holder, pile.growth, mesh, cap)
			: Packing.loose(pile.activity == Activity.WOODCUTTING ? PileLayout.Shape.STACK
				: pile.activity == Activity.FISHING ? PileLayout.Shape.BASKET : PileLayout.Shape.HEAP, mesh, cap));
	}

	/** Has the highest ordinary item leave, or the highest of all if every one is rare, so a rare find can stay. */
	private static int makeRoom(Pile pile, double now)
	{
		Pile.Resting top = Collections.max(pile.resting, Comparator.comparing((Pile.Resting each) -> each.tier == null)
			.thenComparing(each -> each.at[2]));
		top.prop.leave(now + MAKE_ROOM_SECONDS);
		pile.resting.remove(top);
		return top.index;
	}

	/** Sets one item off. */
	private void send(Pile pile, Arrival item, Packing packing, ItemMesh mesh, int index, boolean stays)
	{
		double[] slot = packing.slot(index);
		double[] turned = PileLayout.turn(slot[0], slot[1], pile.turn);
		double[] to = Spots.of(pile.x + turned[0] * pile.scale, pile.y + turned[1] * pile.scale,
			(slot[2] + (stays ? 0 : FULL_LIFT)) * pile.scale);
		int nth = pile.sent++;
		Stuff stuff = Stuff.of(item.activity, item.name);
		double heft = stuff == Stuff.WATER ? Motion.clamp((mesh.length - LIGHT_LENGTH) / HEAVY_SPAN) : Toss.HALF_HEFT;
		// On a boat heights are over the deck, so the sea is below 0.
		double deck = item.isFromSea ? listener.overSea(pile, pile.x, pile.y) : 0;
		double[] start = item.sea != null ? Spots.of(item.sea[0], item.sea[1], item.from[2])
			: Spots.of(item.from[0], item.from[1], item.from[2] - deck);
		Toss toss = new Toss(stuff.feel, start[0], start[1], start[2], to[0], to[1], to[2], item.peak,
			(int) Math.round(slot[Packing.SLOT_TURN]) + pile.turn)
			.vary(VARY_LEAST + VARY_SPAN * (nth * VARY_STRIDE % VARY_STEPS) / VARY_STEPS, heft, nth % 2 == 1);
		if (!stays)
		{
			toss.sinking((FULL_LIFT + SINK_EXTRA) * pile.scale);
		}
		PropPath flight = item.sea == null ? toss
			: Flights.haul(Spots.of(item.sea[0], item.sea[1], item.sea[2] - deck), item.from[2], toss);
		PropPath path = item.isFromSea ? Flights.overSea(flight, deck, (x, y) -> listener.overSea(pile, x, y)) : flight;
		double wait = item.sea == null ? 0 : Flights.HAUL_SECONDS;
		double lands = item.now + wait + toss.landsAt();
		Matter matter = Stuff.matterOf(item.activity, item.name);
		ItemModels.Look look = models.look(item.itemId, detailed ? matter : null, nth)
			.sized(packing.scale * pile.scale).rare(item.tier);
		if (stuff == Stuff.HOT && item.tier == null)
		{
			look.cooling(lands, COOL_SECONDS);
		}
		Prop prop = props.launch(look, stays ? PropGroup.PILE : PropGroup.FLOATING, pile.plane, path, item.now);
		if (prop == null)
		{
			return;
		}
		// Also for one that sinks, so it goes with its pile if that is cleared while it's in the air.
		prop.pile = pile.id;
		bump(pile, to, lands, heft);
		if (stays)
		{
			double scale = packing.scale * pile.scale;
			double[] size = Spots.of(mesh.length * scale * SPARKLE_SHARE, mesh.tall * scale);
			pile.resting.add(new Pile.Resting(prop, index, to, item.tier, matter, size, item.now + path.restsAt()));
		}
		else
		{
			prop.expires = item.now + wait + toss.sunkAt();
		}
		Landing landing = new Landing(pile, item, to, lands);
		landings.add(landing);
		listener.launched(landing);
	}

	/** Has a pile feel a landing. */
	private static void bump(Pile pile, double[] at, double lands, double heft)
	{
		for (Pile.Resting each : pile.resting)
		{
			double away = Math.sqrt((each.at[0] - at[0]) * (each.at[0] - at[0])
				+ (each.at[1] - at[1]) * (each.at[1] - at[1]) + (each.at[2] - at[2]) * (each.at[2] - at[2]));
			each.prop.stir(lands + away / BUMP_SPEED, BUMP_HEIGHT / (1 + away / BUMP_FADE));
		}
		if (pile.holderProp != null)
		{
			pile.holderProp.rock(lands, ROCK_LIGHT + ROCK_HEAVY * heft);
		}
	}

	/** Notices that you walked off, came back or changed floors. */
	void watch(double x, double y, int plane, int view, boolean walkAway, double fadeAfter, double now)
	{
		for (Pile each : new ArrayList<>(piles))
		{
			if (each.plane != plane || each.view != view)
			{
				clear(each, now);
				continue;
			}
			double away = Math.hypot(x - each.x, y - each.y) / GameUnits.TILE_SIZE;
			boolean left = each.isDone || walkAway && away > WALK_AWAY_TILES || away > FAR_TILES
				|| fadeAfter > 0 && now - each.lastUsed > fadeAfter;
			each.leavesAt = !left ? Pile.NOT_LEAVING : Math.min(each.leavesAt, now + STAY_SECONDS);
		}
	}

	/** Plays what's due. */
	void update(double now)
	{
		List<Landing> due = new ArrayList<>();
		for (Iterator<Landing> it = landings.iterator(); it.hasNext(); )
		{
			Landing each = it.next();
			if (each.time <= now)
			{
				due.add(each);
				it.remove();
			}
		}
		for (Landing each : due)
		{
			each.pile.lastLanded = each.time;
			listener.landed(each);
		}
		for (Pile each : new ArrayList<>(piles))
		{
			if (now >= each.leavesAt)
			{
				clear(each, now + listener.leaving(each));
			}
		}
	}

	/** Clears one pile. */
	private void clear(Pile pile, double at)
	{
		piles.remove(pile);
		landings.removeIf(each -> each.pile == pile);
		props.clearFromTop(pile.id, at);
		if (last == pile)
		{
			last = null;
		}
	}

	/** Has every pile go within STAY_SECONDS. */
	void leaveAll(double now)
	{
		for (Pile each : piles)
		{
			each.isDone = true;
			each.leavesAt = Math.min(each.leavesAt, now + STAY_SECONDS);
		}
	}

	/** Clears every pile, one thing after another. */
	void clearAll(double now)
	{
		for (Pile each : new ArrayList<>(piles))
		{
			clear(each, now);
		}
	}

	/** Forgets every pile. */
	void forget()
	{
		piles.clear();
		landings.clear();
		last = null;
	}

	/** Every pile there is. */
	List<Pile> all()
	{
		return Collections.unmodifiableList(piles);
	}

	/** The pile the last item went to. */
	Pile last()
	{
		return last;
	}
}
