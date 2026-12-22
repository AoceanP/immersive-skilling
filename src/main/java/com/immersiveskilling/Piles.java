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
 * WHAT: Looks after every pile: makes it, throws things on it, and clears it away when you leave.
 * FUNCTION: add() sends one item to the right pile. watch() runs every game tick and notices that you walked off.
 * update() runs every frame and plays what's due.
 * WHY: This was spread over the plugin. Here the rules are in one place: one pile for each spot you stand on, counts
 * that are always right, a rare find that's never lost on a full pile, and nothing that jumps.
 * PRE: Client thread only.
 * POST: Never more than MOST_PILES piles.
 * RETURN: Not applicable.
 * THROWS: Nothing of its own while running.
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

	/**
	 * WHAT: Something that just landed.
	 * FUNCTION: Holds what, where and when.
	 * WHY: The dust, splash or flash plays at that moment and place, not when the item set off.
	 * PRE: Made by Piles.
	 * POST: It never changes.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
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

		/**
		 * WHAT: Stores one landing.
		 * FUNCTION: Sets the fields.
		 * WHY: See Landing.
		 * PRE: Nothing is null.
		 * POST: It's ready.
		 * RETURN: Nothing (a constructor).
		 * THROWS: Nothing.
		 */
		Landing(Pile pile, Arrival item, double[] at, double time)
		{
			this.pile = pile;
			this.item = item;
			this.at = at;
			this.time = time;
		}
	}

	/**
	 * WHAT: What the plugin does when something happens to a pile.
	 * FUNCTION: One method per event.
	 * WHY: Piles moves things; the sparkles, the imp and the panel are the plugin's.
	 * PRE: Called on the client thread.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	interface Listener
	{
		/**
		 * WHAT: Something is on its way.
		 * FUNCTION: Notes where and when it will land.
		 * WHY: The rarest find sends a star ahead of it.
		 * PRE: landing isn't null.
		 * POST: Not applicable.
		 * RETURN: Nothing.
		 * THROWS: Nothing.
		 */
		void launched(Landing landing);

		/**
		 * WHAT: Something landed.
		 * FUNCTION: Plays its effect.
		 * WHY: See Landing.
		 * PRE: landing isn't null.
		 * POST: The effect has started.
		 * RETURN: Nothing.
		 * THROWS: Nothing.
		 */
		void landed(Landing landing);

		/**
		 * WHAT: A pile is about to be cleared because you left.
		 * FUNCTION: May send the imp for it.
		 * WHY: The pile then waits until the imp has landed on it.
		 * PRE: pile isn't null.
		 * POST: The imp is on its way, or not.
		 * RETURN: how many seconds the pile should wait, 0 for not at all
		 * THROWS: Nothing.
		 */
		double leaving(Pile pile);

		/**
		 * WHAT: Where a new pile goes.
		 * FUNCTION: Asks SpotFinder about the place you're in.
		 * WHY: It needs the game's maps, which the plugin has.
		 * PRE: taken has the tiles of the other piles.
		 * POST: Nothing changes.
		 * RETURN: the tile {x, y}, or null for at your heels
		 * THROWS: Nothing.
		 */
		int[] spotFor(Arrival item, Set<Long> taken);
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

	/**
	 * WHAT: Starts with no piles.
	 * FUNCTION: Stores what it works with.
	 * WHY: See Piles.
	 * PRE: Nothing is null.
	 * POST: It's ready.
	 * RETURN: Nothing (a constructor).
	 * THROWS: NullPointerException if something is null.
	 */
	Piles(Props props, ItemModels models, Listener listener)
	{
		this.props = Checks.notNull(props, "props");
		this.models = Checks.notNull(models, "models");
		this.listener = Checks.notNull(listener, "listener");
	}

	/**
	 * WHAT: Sets the look and the size of new piles.
	 * FUNCTION: Stores both.
	 * WHY: They're settings. The plugin clears the piles when one changes, so a pile never mixes two looks.
	 * PRE: most is 1 or more.
	 * POST: New piles use them.
	 * RETURN: Nothing.
	 * THROWS: IllegalArgumentException if most is below 1.
	 */
	void setUp(boolean hd, int most)
	{
		detailed = hd;
		cap = Checks.atLeast(most, 1, "most");
	}

	/**
	 * WHAT: Throws an item on its pile.
	 * FUNCTION: In order:
	 * 1. Finds the pile, or makes one and its container.
	 * 2. Counts the item, whether or not there's room to show it.
	 * 3. Picks its place. On a full pile it lands on top and sinks in. A rare find always stays: the top item leaves.
	 * 4. Sets it off, and has everything around the landing hop and the container rock as it lands.
	 * WHY: See Piles.
	 * PRE: item has a place to come from and what it came out of; facing is {east, north}, the way you look; heading is
	 * the same in game turns.
	 * POST: The item is on its way and its landing is planned.
	 * RETURN: the pile it goes to
	 * THROWS: NullPointerException if something is null.
	 */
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

	/**
	 * WHAT: The pile an item belongs on.
	 * FUNCTION: The same skill on the same floor, from where you stand now, or made for the same tree or rock.
	 * WHY: A fishing spot moves and a rock runs out while you stand still, and the pile should stay the same one.
	 * Walking around one tree shouldn't start another pile either.
	 * PRE: item isn't null.
	 * POST: Nothing changes.
	 * RETURN: the pile, or null for a new one
	 * THROWS: Nothing.
	 */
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
			if (each.stand == stand)
			{
				return each;
			}
			double away = Math.hypot(each.x - middle(item.standX), each.y - middle(item.standY));
			if (item.workSize > 0 && each.resource.equals(resource) && away <= REUSE_TILES * GameUnits.TILE_SIZE)
			{
				near = each;
			}
		}
		return near;
	}

	/**
	 * WHAT: A name for what an item came from.
	 * FUNCTION: The tile of its middle, or "" when there's no such thing.
	 * WHY: See find().
	 * PRE: item isn't null.
	 * POST: Nothing changes.
	 * RETURN: the name
	 * THROWS: Nothing.
	 */
	static String resourceKey(Arrival item)
	{
		return item.workSize <= 0 ? "" : (int) Math.floor(item.work[0] / GameUnits.TILE_SIZE) + ","
			+ (int) Math.floor(item.work[1] / GameUnits.TILE_SIZE);
	}

	/**
	 * WHAT: The middle of a tile.
	 * FUNCTION: The tile's corner plus half a tile.
	 * WHY: Everything stands in the middle of its tile.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: local units
	 * THROWS: Nothing.
	 */
	private static double middle(int tile)
	{
		return tile * (double) GameUnits.TILE_SIZE + GameUnits.HALF_TILE;
	}

	/**
	 * WHAT: Makes a pile.
	 * FUNCTION: In order:
	 * 1. Clears the one unused the longest if there are too many.
	 * 2. Asks for a tile that no other pile has. With none free, it goes at your heels, smaller.
	 * 3. Turns it square to the grid and puts its container down.
	 * WHY: See Piles.
	 * PRE: As add().
	 * POST: The pile is in the list.
	 * RETURN: the pile
	 * THROWS: Nothing of its own.
	 */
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
		int[] tile = listener.spotFor(item, taken);
		double x = tile != null ? middle(tile[0]) : middle(item.standX) - facing[0] * HEEL_BACK;
		double y = tile != null ? middle(tile[1]) : middle(item.standY) - facing[1] * HEEL_BACK;
		int turn = Math.round(heading / (float) GameUnits.QUARTER_TURN) * GameUnits.QUARTER_TURN & GameUnits.TURN_MASK;
		Pile pile = new Pile(nextId++, item.activity, resourceKey(item), PileLayout.key(item.standX, item.standY), x, y,
			plane, props.getView(), turn, tile != null ? 1 : HEEL_SCALE);
		piles.add(pile);
		putDownHolder(pile, item);
		return pile;
	}

	/**
	 * WHAT: Puts a pile's container down.
	 * FUNCTION: The HD look has one for almost everything, grown to fit the first item. The original look only has the
	 * fishing basket. It springs open into place.
	 * WHY: See Holder.
	 * PRE: pile is new.
	 * POST: The container is there, unless this pile has none.
	 * RETURN: Nothing.
	 * THROWS: Nothing of its own.
	 */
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

	/**
	 * WHAT: How an item is packed on a pile.
	 * FUNCTION: Works it out once for each kind of item.
	 * WHY: See Packing.
	 * PRE: mesh is the item's shape.
	 * POST: It's remembered for the next one.
	 * RETURN: the packing
	 * THROWS: Nothing of its own.
	 */
	private Packing packingFor(Pile pile, int itemId, ItemMesh mesh)
	{
		return pile.packings.computeIfAbsent(itemId, id -> pile.holder != null
			? Packing.inside(pile.holder, pile.growth, mesh, cap)
			: Packing.loose(pile.activity == Activity.WOODCUTTING ? PileLayout.Shape.STACK
				: pile.activity == Activity.FISHING ? PileLayout.Shape.BASKET : PileLayout.Shape.HEAP, mesh, cap));
	}

	/**
	 * WHAT: Has the top item leave, so a rare find can stay.
	 * FUNCTION: Picks the highest ordinary item, or the highest of all if every one is rare.
	 * WHY: A rare find used to vanish into a full pile.
	 * PRE: Something lies on the pile.
	 * POST: That item is leaving and off the list.
	 * RETURN: the place that's free now
	 * THROWS: Nothing.
	 */
	private static int makeRoom(Pile pile, double now)
	{
		Pile.Resting top = Collections.max(pile.resting, Comparator.comparing((Pile.Resting each) -> each.tier == null)
			.thenComparing(each -> each.at[2]));
		top.prop.leave(now + MAKE_ROOM_SECONDS);
		pile.resting.remove(top);
		return top.index;
	}

	/**
	 * WHAT: Sets one item off.
	 * FUNCTION: Builds its look and its toss, starts it, and plans its landing.
	 * WHY: Kept apart so add() only decides.
	 * PRE: index is its place. stays is false for one that sinks into a full pile.
	 * POST: As add().
	 * RETURN: Nothing.
	 * THROWS: Nothing of its own.
	 */
	private void send(Pile pile, Arrival item, Packing packing, ItemMesh mesh, int index, boolean stays)
	{
		double[] slot = packing.slot(index);
		double[] turned = PileLayout.turn(slot[0], slot[1], pile.turn);
		double[] to = Spots.of(pile.x + turned[0] * pile.scale, pile.y + turned[1] * pile.scale,
			(slot[2] + (stays ? 0 : FULL_LIFT)) * pile.scale);
		int nth = pile.sent++;
		Stuff stuff = Stuff.of(item.activity, item.name);
		double heft = stuff == Stuff.WATER ? Motion.clamp((mesh.length - LIGHT_LENGTH) / HEAVY_SPAN) : Toss.HALF_HEFT;
		double[] start = item.sea == null ? item.from : Spots.of(item.sea[0], item.sea[1], item.from[2]);
		Toss toss = new Toss(stuff.feel, start[0], start[1], start[2], to[0], to[1], to[2], item.peak,
			(int) Math.round(slot[Packing.SLOT_TURN]) + pile.turn)
			.vary(VARY_LEAST + VARY_SPAN * (nth * VARY_STRIDE % VARY_STEPS) / VARY_STEPS, heft, nth % 2 == 1);
		if (!stays)
		{
			toss.sinking((FULL_LIFT + SINK_EXTRA) * pile.scale);
		}
		PropPath path = item.sea == null ? toss : Flights.haul(item.sea, item.from[2], toss);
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

	/**
	 * WHAT: Has a pile feel a landing.
	 * FUNCTION: Everything on it hops, less and later the further away it is, and the container rocks.
	 * WHY: The old piles all hopped at once, by the same amount, before the item had landed.
	 * PRE: lands is when; heft is 0 to 1.
	 * POST: The hops are planned.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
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

	/**
	 * WHAT: Notices that you walked off, came back or changed floors.
	 * FUNCTION: A pile on another floor or boat goes at once. One you left, or haven't used for a while, is marked to
	 * go in STAY_SECONDS. Coming back before that takes the mark off.
	 * WHY: A pile that vanished the moment you stepped away was over before you'd seen it.
	 * PRE: (x, y) is where you are, in local units. fadeAfter is in seconds, 0 for never.
	 * POST: Marks are set or taken off.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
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

	/**
	 * WHAT: Plays what's due.
	 * FUNCTION: Reports everything that has landed, and clears every pile whose time is up.
	 * WHY: Both happen between game ticks, so this runs every frame.
	 * PRE: now is in seconds.
	 * POST: What was due has happened.
	 * RETURN: Nothing.
	 * THROWS: Nothing of its own.
	 */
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

	/**
	 * WHAT: Clears one pile.
	 * FUNCTION: Takes it off the list. Its things leave one by one from the top, the container last.
	 * WHY: The old order was bottom first, so the top hung in the air.
	 * PRE: pile is in the list.
	 * POST: It's gone from the list; its models follow within a second or so.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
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

	/**
	 * WHAT: Has every pile go in a moment.
	 * FUNCTION: Marks them all to go in STAY_SECONDS. Another item for a pile takes its mark off.
	 * WHY: Opening the bank means you're done with them, but you still get to see them.
	 * PRE: now is in seconds.
	 * POST: They go by themselves, unless you keep working.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void leaveAll(double now)
	{
		for (Pile each : piles)
		{
			each.isDone = true;
			each.leavesAt = Math.min(each.leavesAt, now + STAY_SECONDS);
		}
	}

	/**
	 * WHAT: Clears every pile, one thing after another.
	 * FUNCTION: As clear(), for all of them.
	 * WHY: For a changed setting and the panel's button.
	 * PRE: now is in seconds.
	 * POST: No piles.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void clearAll(double now)
	{
		for (Pile each : new ArrayList<>(piles))
		{
			clear(each, now);
		}
	}

	/**
	 * WHAT: Forgets every pile.
	 * FUNCTION: Empties the lists and leaves the models alone.
	 * WHY: For logging out and loading, when the plugin removes every model itself.
	 * PRE: None.
	 * POST: No piles, and nothing left to land.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void forget()
	{
		piles.clear();
		landings.clear();
		last = null;
	}

	/**
	 * WHAT: Every pile there is.
	 * FUNCTION: Hands out a view that can't be changed.
	 * WHY: The labels and the sparkles go through them.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the piles, oldest first
	 * THROWS: Nothing.
	 */
	List<Pile> all()
	{
		return Collections.unmodifiableList(piles);
	}

	/**
	 * WHAT: The pile the last item went to.
	 * FUNCTION: Returns it.
	 * WHY: The pop and the panel's status show it.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the pile, or null
	 * THROWS: Nothing.
	 */
	Pile last()
	{
		return last;
	}
}
