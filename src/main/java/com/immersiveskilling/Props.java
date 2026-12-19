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

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import net.runelite.api.Client;
import net.runelite.api.ItemComposition;
import net.runelite.api.Model;
import net.runelite.api.ModelData;
import net.runelite.api.NPCComposition;
import net.runelite.api.Perspective;
import net.runelite.api.RuneLiteObject;
import net.runelite.api.coords.LocalPoint;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * WHAT: Looks after every 3D item the plugin puts in the world: logs on piles, flying coins, cooling bars, the imp.
 * FUNCTION: launch() creates a prop and tells it where to fly. Every frame, update() moves each prop along its arc,
 * spins it, grows or shrinks it, cools it if it's hot, and removes it once expires has passed. itemModel() and
 * npcModel() build the 3D models and keep them in modelCache, so each one is only built once.
 * WHY: Particles are flat dots; props are the real game models that make an effect feel solid. Keeping all the prop
 * logic in one place means every effect can just say "fly this item from here to there" and the details (timing,
 * cooling, sizing, cleanup) are handled the same way everywhere.
 * PRE: Every method runs on the client thread, because RuneLite objects may only be touched there.
 * POST: Props are added, animated each frame and removed when they expire.
 * RETURN: Not applicable.
 * THROWS: Nothing.
 */
final class Props
{
	/** Logs at debug level only, as the Plugin Hub asks. */
	private static final Logger LOG = LoggerFactory.getLogger(Props.class);

	/**
	 * WHAT: How many steps a red-hot item cools through, from fully glowing back to its normal colour.
	 * WHY: Each step is a separately coloured model. Eight steps look smooth while keeping the model cache small.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	static final int HEAT_STEPS = 8;

	/** The heatStep that asks itemModel() for a gold model instead of a hot one, for a rare moment. */
	static final int GOLD_STEP = -1;

	/** A growing or shrinking prop is drawn at one of this many sizes, so each item needs few cached models. */
	static final int SIZE_STEPS = 8;

	/** The smallest scale a shrinking prop is drawn at (128 is normal size), so its model never collapses. */
	static final int SMALLEST_SCALE = 16;

	/**
	 * WHAT: What a prop belongs to: a PILE, a BASKET, or FLOATING (just passing through).
	 * FUNCTION: nudge() and dissolve() act on a whole group at once, and a clearing pile's props switch to FLOATING.
	 * WHY: Whole groups can be nudged, cleared or dissolved at once, and a pile's props become FLOATING as they
	 * shrink away so a new pile can start straight away.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	enum Group
	{
		PILE, BASKET, FLOATING
	}

	/**
	 * WHAT: One prop and everything about how it moves.
	 * FUNCTION: update() reads these fields every frame, so an effect sets everything up once in launch() and then
	 * leaves the prop to run by itself.
	 * WHY: update() reads these fields every frame to place the prop, so all the behaviour of an effect is set up
	 * once when it's launched and then runs on its own.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	static final class Prop
	{
		final RuneLiteObject object;
		// Not final: a pile that's clearing becomes FLOATING, so a new pile can start at once.
		Group group;
		// The pile it sits on, or -1, so one pile can hop or clear without the others.
		int pile = -1;
		final int plane;
		// The worldview it lives in: the main world, or a boat's deck so it sails with you.
		final int view;
		// Flight from (fromX, fromY, fromZ) to (toX, toY, toZ), heights above the ground.
		double fromX;
		double fromY;
		double fromZ;
		double toX;
		double toY;
		double toZ;
		double peak;
		double start;
		double duration;
		boolean bounce;
		// Cooling: models per heat step (null when the item isn't hot).
		Model[] heatModels;
		double coolStart;
		double coolDuration;
		int shownStep = -1;
		double spinPerSecond;
		// Seconds for the spin to wind down; 0 spins at the same speed until it goes.
		double spinSettle;
		double baseOrientation;
		double expires = Double.MAX_VALUE;
		// Size changes: the item and its normal scale, how long it takes to grow in and to shrink away.
		int itemId = -1;
		int scale = Units.NORMAL_SCALE;
		double growIn;
		double shrinkOut;
		int shownSize = -1;
		// When something lands on the pile, every item already on it hops a little.
		double nudgeStart = -1;
		// A rare moment's item: drawn in gold for as long as it's shown.
		boolean golden;
		// Flights still to come, each {start, x, y, z, peak, duration}: e.g. into your pack.
		final ArrayDeque<double[]> legs = new ArrayDeque<>();

		/**
		 * WHAT: Wraps a game object as a prop.
		 * FUNCTION: It stores the object, group, plane and view; launch() fills in the rest.
		 * WHY: launch() fills in the flight details right after.
		 * PRE: object is a freshly created RuneLite object; view is the worldview id (the main world, or a boat).
		 * POST: The prop exists but isn't tracked until launch() adds it.
		 * RETURN: Nothing (a constructor).
		 * THROWS: Nothing.
		 */
		Prop(RuneLiteObject object, Group group, int plane, int view)
		{
			this.object = object;
			this.group = group;
			this.plane = plane;
			this.view = view;
		}
	}

	private final Client client;
	private final List<Prop> props = new ArrayList<>();
	private final Map<String, Model> modelCache = new HashMap<>();
	private int view = -1;
	private boolean golden;

	/**
	 * WHAT: Makes an empty prop manager.
	 * FUNCTION: It keeps the client so it can create objects and load models later.
	 * WHY: The plugin makes one when it starts and keeps it until it stops.
	 * PRE: client is the game client.
	 * POST: No props exist yet.
	 * RETURN: Nothing (a constructor).
	 * THROWS: Nothing.
	 */
	Props(Client client)
	{
		this.client = client;
	}

	/**
	 * WHAT: Sets which worldview new props go in: the main world, or your boat.
	 * FUNCTION: It stores the worldview; every launch() after this uses it.
	 * WHY: On a Sailing boat, props must live in the boat's worldview so they sail along with you instead of being
	 * left in the sea.
	 * PRE: view is a worldview id.
	 * POST: Props launched from now on go into that worldview.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void setView(int view)
	{
		this.view = view;
	}

	/**
	 * WHAT: The worldview new props go in.
	 * FUNCTION: It hands back the worldview set by setView().
	 * WHY: Used to check whether the view has changed, such as after boarding a boat.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the worldview id, or -1 before one is set
	 * THROWS: Nothing.
	 */
	int getView()
	{
		return view;
	}

	/**
	 * WHAT: Makes the next props golden, for a rare moment.
	 * FUNCTION: It stores the setting; launch() copies it onto each new prop.
	 * WHY: The plugin turns this on just before playing a rare moment's effect and off right after, so only that
	 * item turns gold.
	 * PRE: Client thread.
	 * POST: New props pick up this setting when they're launched.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void setGolden(boolean golden)
	{
		this.golden = golden;
	}

	/**
	 * WHAT: How many props are in a group.
	 * FUNCTION: It loops over props and counts the ones whose group matches.
	 * WHY: Used by tests and to check how full things are.
	 * PRE: group is not null.
	 * POST: Nothing changes.
	 * RETURN: the count
	 * THROWS: Nothing.
	 */
	int count(Group group)
	{
		int n = 0;
		for (Prop p : props)
		{
			if (p.group == group)
			{
				n++;
			}
		}
		return n;
	}

	/**
	 * WHAT: How many props exist right now.
	 * FUNCTION: It counts every prop that exists, in any group.
	 * WHY: Used by tests to check effects add and clean up their props.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the count
	 * THROWS: Nothing.
	 */
	int size()
	{
		return props.size();
	}

	/**
	 * WHAT: Builds an item's 3D model, optionally hot, golden or resized.
	 * FUNCTION: The key is itemId + scale + heatStep, so a cached copy comes straight back. Otherwise
	 * client.loadModelData() loads the model, and shallowCopy().cloneVertices().cloneColors() makes a copy so the
	 * original is never touched. The item's colour swaps go on with recolor(), which is how one model becomes
	 * bronze or rune. A heatStep below 0 turns every face gold with HeatColor.gold(), and above 0 heats it with
	 * HeatColor.heat(). data.scale() resizes it unless it's NORMAL_SCALE, and data.light() finishes it.
	 * WHY: Making a model is slow and the same ones are used again and again (every log on a pile), so they are
	 * built once and reused.
	 * PRE: Client thread. scale is 128 for normal size. heatStep is 0 for normal, 1..HEAT_STEPS for hot, or
	 * GOLD_STEP (-1) for gold.
	 * POST: The model may be added to the cache.
	 * RETURN: the model, or null if the item has no model
	 * THROWS: IllegalArgumentException if scale is below 1 or heatStep is outside GOLD_STEP..HEAT_STEPS. Errors while
	 * building the model are caught and logged with the item id, and give null.
	 */
	Model itemModel(int itemId, int scale, int heatStep)
	{
		// Checked before the try, so a bad argument is reported as a bug instead of quietly giving no model.
		Checks.atLeast(scale, 1, "scale");
		Checks.inRange(heatStep, GOLD_STEP, HEAT_STEPS, "heatStep");
		try
		{
			String key = itemId + ":" + scale + ":" + heatStep;
			Model cached = modelCache.get(key);
			if (cached != null)
			{
				return cached;
			}
			ItemComposition item = client.getItemDefinition(itemId);
			if (item == null || item.getInventoryModel() <= 0)
			{
				return null;
			}
			ModelData data = client.loadModelData(item.getInventoryModel());
			if (data == null)
			{
				return null;
			}
			data = data.shallowCopy().cloneVertices().cloneColors();
			short[] from = item.getColorToReplace();
			short[] to = item.getColorToReplaceWith();
			if (from != null && to != null)
			{
				for (int i = 0; i < Math.min(from.length, to.length); i++)
				{
					data.recolor(from[i], to[i]);
				}
			}
			if (heatStep < 0)
			{
				// Gold, for a rare moment.
				short[] faces = data.getFaceColors();
				for (int i = 0; i < faces.length; i++)
				{
					faces[i] = HeatColor.gold(faces[i]);
				}
			}
			else if (heatStep > 0)
			{
				// Change each face directly, so one colour's new value is never re-heated as another.
				short[] faces = data.getFaceColors();
				double heat = heatStep / (double) HEAT_STEPS;
				for (int i = 0; i < faces.length; i++)
				{
					faces[i] = HeatColor.heat(faces[i], heat);
				}
			}
			if (scale != Units.NORMAL_SCALE)
			{
				data.scale(scale, scale, scale);
			}
			Model model = data.light();
			modelCache.put(key, model);
			return model;
		}
		catch (RuntimeException e)
		{
			// Model data that can't be read means no prop, never a crash.
			LOG.debug("Could not build the model for item {} (scale {}, heat step {})", itemId, scale, heatStep, e);
			return null;
		}
	}

	/**
	 * WHAT: Builds a creature's 3D model, for the imp.
	 * FUNCTION: A creature is made of several model parts, so each id in def.getModels() is loaded and
	 * client.mergeModels(parts, n) joins them. Then come its colour swaps, and its size if getWidthScale() or
	 * getHeightScale() isn't NORMAL_SCALE. data.light() finishes it, and it's cached.
	 * WHY: The imp that collects piles (issue #11) is a creature, not an item, so it needs its own loader.
	 * PRE: Client thread.
	 * POST: The model may be added to the cache.
	 * RETURN: the model, or null when it can't be loaded
	 * THROWS: Nothing; errors while building the model are caught and logged with the creature id, and give null.
	 */
	Model npcModel(int npcId)
	{
		try
		{
			String key = "npc:" + npcId;
			Model cached = modelCache.get(key);
			if (cached != null)
			{
				return cached;
			}
			NPCComposition def = client.getNpcDefinition(npcId);
			int[] ids = def == null ? null : def.getModels();
			if (ids == null || ids.length == 0)
			{
				return null;
			}
			ModelData[] parts = new ModelData[ids.length];
			int n = 0;
			for (int id : ids)
			{
				ModelData part = client.loadModelData(id);
				if (part != null)
				{
					parts[n++] = part;
				}
			}
			if (n == 0)
			{
				return null;
			}
			ModelData data = client.mergeModels(parts, n).cloneColors().cloneVertices();
			short[] from = def.getColorToReplace();
			short[] to = def.getColorToReplaceWith();
			if (from != null && to != null)
			{
				for (int i = 0; i < Math.min(from.length, to.length); i++)
				{
					data.recolor(from[i], to[i]);
				}
			}
			if (def.getWidthScale() != Units.NORMAL_SCALE || def.getHeightScale() != Units.NORMAL_SCALE)
			{
				data.scale(def.getWidthScale(), def.getHeightScale(), def.getWidthScale());
			}
			Model model = data.light();
			modelCache.put(key, model);
			return model;
		}
		catch (RuntimeException e)
		{
			// Model data that can't be read means no prop, never a crash.
			LOG.debug("Could not build the model for creature {}", npcId, e);
			return null;
		}
	}

	/**
	 * WHAT: Throws an item through the air from one spot to another.
	 * FUNCTION: client.createRuneLiteObject() makes a new object in the world, and object.setModel(model) gives it
	 * the item's look. Then the trip is written down: fromX/fromY/fromZ is the start, toX/toY/toZ is where it
	 * lands, peak is how high it arcs, and duration is how long it takes. Math.max(0.001, duration) stops a zero-
	 * length trip breaking the maths. place(p, fromX, fromY, fromZ) puts it at the start, object.setActive(true)
	 * shows it, and props.add(p) means update() moves it every frame.
	 * WHY: This is the heart of every effect: logs onto the pile, catches into the basket, ore out of the rock,
	 * coins to you.
	 * PRE: Client thread. Points are in local units; heights are above the ground. now is the start time in
	 * seconds; a start in the future makes the prop wait unseen until then.
	 * POST: A new object is in the world.
	 * RETURN: the prop, so the caller can add spin, sizing or more flights, or null if there was no model
	 * THROWS: NullPointerException if group is null; IllegalArgumentException if duration is negative or not a real
	 * number, or now isn't a real number.
	 */
	Prop launch(Model model, Group group, int plane, double fromX, double fromY, double fromZ, double toX, double toY,
		double toZ, double peak, double duration, boolean bounce, int orientation, double now)
	{
		Checks.notNull(group, "group");
		Checks.atLeast(duration, 0, "duration");
		Checks.finite(now, "now");
		if (model == null)
		{
			return null;
		}
		RuneLiteObject object = client.createRuneLiteObject();
		object.setModel(model);
		object.setOrientation(orientation);
		Prop p = new Prop(object, group, plane, view);
		p.golden = golden;
		p.fromX = fromX;
		p.fromY = fromY;
		p.fromZ = fromZ;
		p.toX = toX;
		p.toY = toY;
		p.toZ = toZ;
		p.peak = peak;
		p.start = now;
		p.duration = Math.max(0.001, duration);
		p.bounce = bounce;
		p.baseOrientation = orientation;
		place(p, fromX, fromY, fromZ);
		object.setActive(true);
		props.add(p);
		return p;
	}

	/**
	 * WHAT: Makes a prop cool down from red-hot.
	 * FUNCTION: It stores the hot models and when cooling starts and how long it takes; update() steps through them.
	 * WHY: Smelted bars and smithed items come out glowing and fade back to their normal colour.
	 * PRE: models has HEAT_STEPS + 1 entries, from normal (0) to fully hot. start and duration are in seconds.
	 * POST: The prop will swap models as it cools.
	 * RETURN: Nothing.
	 * THROWS: NullPointerException if p or models is null; IllegalArgumentException if models has fewer than
	 * HEAT_STEPS + 1 entries, start isn't a real number, or duration is not above 0.
	 */
	static void cool(Prop p, Model[] models, double start, double duration)
	{
		Checks.notNull(p, "p");
		Checks.atLeast(Checks.notNull(models, "models").length, HEAT_STEPS + 1, "models.length");
		Checks.finite(start, "start");
		Checks.above(duration, 0, "duration");
		p.heatModels = models;
		p.coolStart = start;
		p.coolDuration = duration;
	}

	/**
	 * WHAT: Queues another flight after the current one.
	 * FUNCTION: p.legs.addLast(...) queues the next trip; update() starts it from wherever the last one ended once
	 * its time comes.
	 * WHY: Finished goods don't just vanish where they're made: a bar cools and then goes into your pack, runes
	 * hang over the altar and then stream to you.
	 * PRE: at is when the flight starts, in seconds, after the current one ends. Heights are above the ground.
	 * POST: The prop will fly there at that time.
	 * RETURN: Nothing.
	 * THROWS: NullPointerException if p is null; IllegalArgumentException if at isn't a real number, or duration is
	 * negative or not a real number.
	 */
	static void then(Prop p, double at, double x, double y, double z, double peak, double duration)
	{
		Checks.notNull(p, "p");
		Checks.finite(at, "at");
		Checks.atLeast(duration, 0, "duration");
		p.legs.addLast(new double[]{at, x, y, z, peak, Math.max(0.001, duration)});
	}

	/**
	 * WHAT: Makes everything on one pile hop a little.
	 * FUNCTION: For every prop on that pile that has landed (!p.bounce), nudgeStart = at sets a hop going.
	 * WHY: When a new item lands, everything already on the pile jumps slightly, as if it was knocked. It makes the
	 * pile feel alive.
	 * PRE: pile is the pile's id; at is when the hop starts, in seconds.
	 * POST: The props will hop then (props still in flight are left alone).
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void nudgePile(int pile, double at)
	{
		for (Prop p : props)
		{
			if (p.pile == pile && !p.bounce)
			{
				p.nudgeStart = at;
			}
		}
	}

	/**
	 * WHAT: Clears one pile gently, item by item.
	 * FUNCTION: Each prop on the pile becomes FLOATING, and expires = now + 0.35 + i * 0.05 makes them shrink away
	 * one after another instead of all at once.
	 * WHY: A pile that blinked out at once looked like a glitch. Shrinking item by item reads as the pile being
	 * cleared. Passing a time slightly in the future (as the imp does) waits a moment before starting.
	 * PRE: pile is the pile's id; now is when the shrinking starts, in seconds.
	 * POST: The pile's props become FLOATING and will each shrink away a little after the last.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void dissolvePile(int pile, double now)
	{
		int i = 0;
		for (Prop p : props)
		{
			if (p.pile == pile && p.group != Group.FLOATING)
			{
				p.group = Group.FLOATING;
				p.pile = -1;
				p.expires = Math.min(p.expires, now + 0.35 + i * 0.05);
				p.shrinkOut = 0.35;
				i++;
			}
		}
	}

	/**
	 * WHAT: Makes every landed prop in a group hop a little.
	 * FUNCTION: Same as nudgePile(), but for a whole group.
	 * WHY: The group-wide version of nudgePile(), used for baskets.
	 * PRE: at is when the hop starts, in seconds.
	 * POST: The props will hop then (props still in flight are left alone).
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void nudge(Group group, double at)
	{
		for (Prop p : props)
		{
			if (p.group == group && !p.bounce)
			{
				p.nudgeStart = at;
			}
		}
	}

	/**
	 * WHAT: Clears a whole group gently, item by item.
	 * FUNCTION: Same as dissolvePile(), but for a whole group.
	 * WHY: Walking away or banking clears every pile; doing it gently looks deliberate rather than broken.
	 * PRE: now is when the shrinking starts, in seconds.
	 * POST: The group's props become FLOATING and will each shrink away a little after the last.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void dissolve(Group group, double now)
	{
		int i = 0;
		for (Prop p : props)
		{
			if (p.group == group)
			{
				p.group = Group.FLOATING;
				p.expires = Math.min(p.expires, now + 0.35 + i * 0.05);
				p.shrinkOut = 0.35;
				i++;
			}
		}
	}

	/**
	 * WHAT: Sets a prop up to grow in and shrink away.
	 * FUNCTION: It stores the item, its scale, and how long to grow in and shrink out; update() uses size()
	 * to apply them.
	 * WHY: Items popping into existence at full size looked abrupt. Growing in with a little overshoot and
	 * shrinking out is much softer.
	 * PRE: itemId is the item shown; scale is its normal size (128 is 1x). growIn and shrinkOut are in seconds,
	 * 0 for none.
	 * POST: update() will size the prop over time.
	 * RETURN: Nothing.
	 * THROWS: NullPointerException if p is null; IllegalArgumentException if scale is below 1, or growIn or shrinkOut
	 * is negative or not a real number.
	 */
	static void resize(Prop p, int itemId, int scale, double growIn, double shrinkOut)
	{
		Checks.notNull(p, "p");
		Checks.atLeast(scale, 1, "scale");
		Checks.atLeast(growIn, 0, "growIn");
		Checks.atLeast(shrinkOut, 0, "shrinkOut");
		p.itemId = itemId;
		p.scale = scale;
		p.growIn = growIn;
		p.shrinkOut = shrinkOut;
	}

	/**
	 * WHAT: How big a prop should be right now, as a fraction of full size.
	 * FUNCTION: While growing in, it swells from 0.3 to 1.12 and settles back to 1, a little overshoot that looks
	 * bouncy. While shrinking out, it multiplies by Motion.smooth(left / shrinkOut) down to 0. Otherwise k stays 1.
	 * WHY: Kept as plain maths so it can be tested on its own.
	 * PRE: age is seconds since it appeared; left is seconds until it expires. growIn and shrinkOut are in seconds.
	 * POST: Nothing changes.
	 * RETURN: the size factor, 0 or more (normally 0..1.12)
	 * THROWS: Nothing.
	 */
	static double size(double age, double left, double growIn, double shrinkOut)
	{
		double k = 1;
		if (growIn > 0 && age < growIn)
		{
			double u = Motion.clamp(age / growIn);
			k = u < 0.7 ? 0.3 + 0.82 * Motion.smooth(u / 0.7) : 1.12 - 0.12 * Motion.smooth((u - 0.7) / 0.3);
		}
		if (shrinkOut > 0 && left < shrinkOut)
		{
			k *= Motion.smooth(Math.max(0, left) / shrinkOut);
		}
		return k;
	}

	/**
	 * WHAT: Moves, spins, sizes and cools every prop, once a frame.
	 * FUNCTION: For each prop: it's removed once now >= p.expires, or if its boat's worldview is gone. If now <
	 * p.start it waits unseen. A queued leg starts from where the last trip ended. While u < 1 it's placed along
	 * the arc using Motion.smooth(u) and Motion.arcHeight(u, p.peak), with a little hop at the end if it bounces.
	 * Hot props swap through heatModels as they cool, sized props swap to a model at the right scale, and spinning
	 * props turn by spinPerSecond.
	 * Each prop is moved inside its own try, so one that fails is removed and the rest keep moving.
	 * WHY: Called every frame, so everything moves by real time and stays smooth at any frame rate.
	 * PRE: Client thread. now is the current time in seconds.
	 * POST: Props are moved or removed.
	 * RETURN: Nothing.
	 * THROWS: IllegalArgumentException if now isn't a real number. A prop that fails while moving is logged with its
	 * item id and removed, so one bad prop never stops the rest.
	 */
	void update(double now)
	{
		Checks.finite(now, "now");
		Iterator<Prop> it = props.iterator();
		while (it.hasNext())
		{
			Prop p = it.next();
			try
			{
				// A boat's worldview goes away when it leaves the scene; its props go with it.
				if (now >= p.expires || (p.view != -1 && client.getWorldView(p.view) == null))
				{
					p.object.setActive(false);
					it.remove();
					continue;
				}
				// A prop that starts a moment later (the bar after the ore, the second coin) waits unseen.
				boolean waiting = now < p.start;
				// A prop shrunk to nothing stays hidden too.
				boolean show = !waiting && p.shownSize != 0;
				if (p.object.isActive() != show)
				{
					p.object.setActive(show);
				}
				if (waiting)
				{
					continue;
				}
				if (!p.legs.isEmpty() && now >= p.legs.peekFirst()[0])
				{
					// The next flight starts from where the last one ended.
					double[] leg = p.legs.pollFirst();
					p.fromX = p.toX;
					p.fromY = p.toY;
					p.fromZ = p.toZ;
					p.start = leg[0];
					p.toX = leg[1];
					p.toY = leg[2];
					p.toZ = leg[3];
					p.peak = leg[4];
					p.duration = leg[5];
					p.bounce = false;
					p.nudgeStart = -1;
				}
				double u = Motion.clamp((now - p.start) / p.duration);
				if (u < 1 || p.bounce)
				{
					double move = Motion.smooth(u);
					double x = Motion.lerp(p.fromX, p.toX, move);
					double y = Motion.lerp(p.fromY, p.toY, move);
					double z = Motion.lerp(p.fromZ, p.toZ, move) + Motion.arcHeight(u, p.peak);
					if (p.bounce && u >= 0.7)
					{
						// A small hop as it lands, fading out.
						double b = (u - 0.7) / 0.3;
						z = p.toZ + Math.abs(Math.sin(b * Math.PI * 2)) * 10 * (1 - b);
					}
					place(p, x, y, z);
					if (u >= 1)
					{
						// Landed: stop moving it every frame.
						p.bounce = false;
					}
				}
				else if (p.nudgeStart >= 0 && now >= p.nudgeStart)
				{
					double v = (now - p.nudgeStart) / 0.35;
					if (v >= 1)
					{
						p.nudgeStart = -1;
						place(p, p.toX, p.toY, p.toZ);
					}
					else
					{
						place(p, p.toX, p.toY, p.toZ + Math.abs(Math.sin(v * Math.PI * 2)) * 4 * (1 - v));
					}
				}
				if (p.heatModels != null)
				{
					double cooled = Motion.clamp((now - p.coolStart) / p.coolDuration);
					int step = (int) Math.round((1 - Motion.smooth(cooled)) * HEAT_STEPS);
					if (cooled >= 1 && p.itemId > 0)
					{
						// Cooled: from now on it's sized like any other prop, so it can shrink away.
						p.heatModels = null;
						p.shownSize = -1;
						continue;
					}
					if (step != p.shownStep && p.heatModels[step] != null)
					{
						p.object.setModel(p.heatModels[step]);
						p.shownStep = step;
					}
				}
				if (p.itemId > 0 && p.heatModels == null)
				{
					// At most SIZE_STEPS sizes per item, so the model cache stays small.
					int step = (int) Math.round(size(now - p.start, p.expires - now, p.growIn,
						p.shrinkOut) * SIZE_STEPS);
					if (step != p.shownSize)
					{
						p.shownSize = step;
						Model m = step <= 0 ? null
							: itemModel(p.itemId, Math.max(SMALLEST_SCALE, p.scale * step / SIZE_STEPS),
							p.golden ? GOLD_STEP : 0);
						if (m != null)
						{
							p.object.setModel(m);
						}
						p.object.setActive(m != null);
					}
				}
				if (p.spinPerSecond != 0)
				{
					double age = now - p.start;
					// A settling spin turns fast at first and slows to a stop.
					double turned = p.spinSettle > 0 ? p.spinSettle * (1 - Math.exp(-age / p.spinSettle)) : age;
					int o = (int) (p.baseOrientation + turned * p.spinPerSecond) & Units.TURN_MASK;
					p.object.setOrientation(o);
				}
			}
			catch (RuntimeException e)
			{
				// A prop that can't be moved is taken out, so it never gets stuck or breaks the others.
				LOG.debug("Removed the prop for item {} after an error", p.itemId, e);
				p.object.setActive(false);
				it.remove();
			}
		}
	}

	/**
	 * WHAT: Puts a prop at a spot and height.
	 * FUNCTION: In order:
	 * 1. setLocation() puts the object on the ground at that spot.
	 * 2. setZ() lifts it: the ground height there (from Perspective.getTileHeight()) minus heightAboveGround.
	 * WHY: The height is subtracted because in the game up is a negative number.
	 * PRE: Client thread. (x, y) are local units; heightAboveGround is in local units.
	 * POST: The prop is at that spot.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void place(Prop p, double x, double y, double heightAboveGround)
	{
		LocalPoint lp = new LocalPoint((int) x, (int) y, p.view);
		p.object.setLocation(lp, p.plane);
		// setLocation puts it on the ground; lift it (up is negative in the game).
		p.object.setZ(Perspective.getTileHeight(client, lp, p.plane) - (int) heightAboveGround);
	}

	/**
	 * WHAT: Removes props straight away.
	 * FUNCTION: It hides and removes every prop in the group, or every prop when group is null.
	 * WHY: Logging out, hopping worlds and loading a new map clear everything at once, because the old spots no
	 * longer mean anything.
	 * PRE: Client thread. group may be null for all.
	 * POST: Those props are gone from the world.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void clear(Group group)
	{
		Iterator<Prop> it = props.iterator();
		while (it.hasNext())
		{
			Prop p = it.next();
			if (group == null || p.group == group)
			{
				p.object.setActive(false);
				it.remove();
			}
		}
	}

	/**
	 * WHAT: Removes everything when the plugin stops.
	 * FUNCTION: clear(null) removes every prop and modelCache.clear() frees the models.
	 * WHY: When the plugin is turned off, nothing it made should stay in the world or in memory.
	 * PRE: Client thread.
	 * POST: No props exist and no models are cached.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void shutDown()
	{
		clear(null);
		modelCache.clear();
	}
}
