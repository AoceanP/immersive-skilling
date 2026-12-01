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

/**
 * WHAT: Manages every 3D prop the plugin puts in the world: logs on a pile, fish in a basket, a bar cooling on the
 * ground, a coin flying to you, the imp. Each prop is a RuneLite object showing an item's model, and this class
 * moves it along arcs, bounces it, spins it, grows and shrinks it, cools it from red-hot, and removes it when it's
 * done.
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
	/**
	 * WHAT: How many steps a red-hot item cools through, from fully glowing back to its normal colour.
	 * WHY: Each step is a separately coloured model. Eight steps look smooth while keeping the model cache small.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	static final int HEAT_STEPS = 8;

	/**
	 * WHAT: What a prop is part of: PILE (sitting on a gathering pile), BASKET (a catch in a fishing basket) or
	 * FLOATING (anything passing through, such as a flying coin or a cooling bar).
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
	 * WHAT: One prop and everything about how it moves: where its current flight starts and ends, how high it arcs,
	 * whether it bounces as it lands, any flights still to come, how it spins, grows, shrinks and cools, and when
	 * it should disappear.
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
		int scale = 128;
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
		 * WHAT: Wraps a RuneLite object as a prop, in a group, on a plane, in a worldview.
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
	 * WHAT: Makes an empty prop manager for the game client.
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
	 * WHAT: Sets which worldview new props are placed in: the main world, or the boat you're on.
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
	 * WHAT: The worldview new props are placed in.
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
	 * WHAT: Sets whether props launched from now on are golden (a rare moment).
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
	 * WHAT: How many props are in a group right now.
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
	 * WHAT: How many props exist right now, in every group.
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
	 * WHAT: The 3D model for an item, ready to show: recoloured the way the game recolours it, optionally heated or
	 * gilded, and scaled.
	 *   1. Return a cached copy if this exact item, scale and heat has been made before.
	 *   2. Load the item's inventory model and copy it, so the original is never changed.
	 *   3. Apply the item's own colour swaps (that's how one model becomes bronze, iron, rune and so on).
	 *   4. Turn every face gold for a rare moment (heatStep below 0), or heat every face for a hot item (heatStep
	 *      above 0).
	 *   5. Scale it, light it, and cache the finished model.
	 * WHY: Making a model is slow and the same ones are used again and again (every log on a pile), so they are
	 * built once and reused.
	 * PRE: Client thread. scale is 128 for normal size. heatStep is 0 for normal, 1..HEAT_STEPS for hot, or -1 for
	 * gold.
	 * POST: The model may be added to the cache.
	 * RETURN: the model, or null if the item has no model
	 * THROWS: Nothing.
	 */
	Model itemModel(int itemId, int scale, int heatStep)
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
		if (scale != 128)
		{
			data.scale(scale, scale, scale);
		}
		Model model = data.light();
		modelCache.put(key, model);
		return model;
	}

	/**
	 * WHAT: A creature's 3D model, built from its parts and coloured the way the game colours it.
	 *   1. Return the cached model if it has been built before.
	 *   2. Load each part the creature is made of and merge them into one model.
	 *   3. Apply the creature's own colour swaps and its width and height scale.
	 *   4. Light it and cache it.
	 * WHY: The imp that collects piles (issue #11) is a creature, not an item, so it needs its own loader.
	 * PRE: Client thread.
	 * POST: The model may be added to the cache.
	 * RETURN: the model, or null when it can't be loaded
	 * THROWS: Nothing.
	 */
	Model npcModel(int npcId)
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
		if (def.getWidthScale() != 128 || def.getHeightScale() != 128)
		{
			data.scale(def.getWidthScale(), def.getHeightScale(), def.getWidthScale());
		}
		Model model = data.light();
		modelCache.put(key, model);
		return model;
	}

	/**
	 * WHAT: Adds a prop that flies from one point to another along an arc and then stays there (until it expires or
	 * flies on).
	 *   1. Create a RuneLite object showing the model, turned to the given orientation.
	 *   2. Record the flight: start and end points, how high it arcs, how long it takes, and whether it bounces
	 *      when it lands.
	 *   3. Mark it golden if a rare moment is playing.
	 *   4. Put it at its starting point, show it, and start tracking it.
	 * WHY: This is the heart of every effect: logs onto the pile, catches into the basket, ore out of the rock,
	 * coins to you.
	 * PRE: Client thread. Points are in local units; heights are above the ground. now is the start time in
	 * seconds; a start in the future makes the prop wait unseen until then.
	 * POST: A new object is in the world.
	 * RETURN: the prop, so the caller can add spin, sizing or more flights, or null if there was no model
	 * THROWS: Nothing.
	 */
	Prop launch(Model model, Group group, int plane, double fromX, double fromY, double fromZ, double toX, double toY,
		double toZ, double peak, double duration, boolean bounce, int orientation, double now)
	{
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
	 * WHAT: Makes a prop cool from red-hot over a few seconds by stepping through heated models.
	 * WHY: Smelted bars and smithed items come out glowing and fade back to their normal colour.
	 * PRE: models has HEAT_STEPS + 1 entries, from normal (0) to fully hot. start and duration are in seconds.
	 * POST: The prop will swap models as it cools.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	static void cool(Prop p, Model[] models, double start, double duration)
	{
		p.heatModels = models;
		p.coolStart = start;
		p.coolDuration = duration;
	}

	/**
	 * WHAT: Queues another flight after the current one: from wherever the prop ends up to a new point, starting at
	 * a set time.
	 * WHY: Finished goods don't just vanish where they're made: a bar cools and then goes into your pack, runes
	 * hang over the altar and then stream to you.
	 * PRE: at is when the flight starts, in seconds, after the current one ends. Heights are above the ground.
	 * POST: The prop will fly there at that time.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	static void then(Prop p, double at, double x, double y, double z, double peak, double duration)
	{
		p.legs.addLast(new double[]{at, x, y, z, peak, Math.max(0.001, duration)});
	}

	/**
	 * WHAT: Makes every prop on one pile hop a little at a given time.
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
	 * WHAT: Clears one pile by shrinking its props away one after another.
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
	 * WHAT: Makes every prop in a group hop a little at a given time.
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
	 * WHAT: Clears a whole group by shrinking its props away one after another, instead of all at once.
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
	 * WHAT: Sets up a prop to grow in when it appears and shrink away before it goes.
	 * WHY: Items popping into existence at full size looked abrupt. Growing in with a little overshoot and
	 * shrinking out is much softer.
	 * PRE: itemId is the item shown; scale is its normal size (128 is 1x). growIn and shrinkOut are in seconds, 0
	 * for none.
	 * POST: update() will size the prop over time.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	static void resize(Prop p, int itemId, int scale, double growIn, double shrinkOut)
	{
		p.itemId = itemId;
		p.scale = scale;
		p.growIn = growIn;
		p.shrinkOut = shrinkOut;
	}

	/**
	 * WHAT: How big a prop should be right now, as a fraction of its normal size.
	 *   1. While growing in, it swells from 30% to 112% (a little overshoot) and then settles back to 100%.
	 *   2. While shrinking out, it smoothly goes down to nothing.
	 *   3. Otherwise it's full size.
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
	 * WHAT: Moves, spins, sizes and cools every prop for the current moment, and removes the ones that are
	 * finished.
	 *   1. Remove props that have expired, or whose boat has sailed out of the scene.
	 *   2. Keep props that start later hidden until their start time.
	 *   3. If a queued flight is due, start it from where the last one ended.
	 *   4. Move props in flight along their arc; a bouncing prop hops as it lands, then stops being moved.
	 *   5. Make settled props hop if a nudge is playing.
	 *   6. Step a hot prop through its cooling models; once cool it becomes a normal prop.
	 *   7. Resize props that grow in or shrink out (in at most ten sizes, to keep the model cache small).
	 *   8. Turn spinning props; a settling spin slows smoothly to a stop.
	 * WHY: Called every frame, so everything moves by real time and stays smooth at any frame rate.
	 * PRE: Client thread. now is the current time in seconds.
	 * POST: Props are moved or removed.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void update(double now)
	{
		Iterator<Prop> it = props.iterator();
		while (it.hasNext())
		{
			Prop p = it.next();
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
				// Ten sizes at most per item, so the model cache stays small.
				int step = (int) Math.round(size(now - p.start, p.expires - now, p.growIn, p.shrinkOut) * 8);
				if (step != p.shownSize)
				{
					p.shownSize = step;
					Model m = step <= 0 ? null : itemModel(p.itemId, Math.max(16, p.scale * step / 8), p.golden ? -1 : 0);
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
				int o = (int) (p.baseOrientation + turned * p.spinPerSecond) & 2047;
				p.object.setOrientation(o);
			}
		}
	}

	/**
	 * WHAT: Puts a prop at a point and height in the world.
	 * WHY: setLocation() drops an object onto the ground, so we then lift it by the height we want. In the game, up
	 * is a negative number, which is why the height is subtracted.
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
	 * WHAT: Removes props straight away: one group, or every prop when group is null.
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
	 * WHAT: Removes every prop and empties the model cache.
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
