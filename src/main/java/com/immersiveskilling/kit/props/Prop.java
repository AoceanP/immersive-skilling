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
package com.immersiveskilling.kit.props;

import com.immersiveskilling.kit.core.Checks;
import com.immersiveskilling.kit.core.GameUnits;
import java.util.ArrayDeque;
import net.runelite.api.Model;
import net.runelite.api.RuneLiteObject;

/**
 * WHAT: One prop, a real 3D game model in the world, and everything about how it moves.
 * FUNCTION: Props.launch() makes one and sets its flight. The effect may then set the public fields (its pile, spin
 * and when it goes) and call cool(), then() and resize(). After that Props.update() reads it every frame.
 * WHY: An effect sets everything up once, when it launches the prop, and then the prop runs by itself.
 * PRE: Client thread. Spots are in local units, heights are above the ground and times are in seconds.
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: Nothing.
 */
public final class Prop
{
	/** The pile of a prop that isn't on one. */
	public static final int NO_PILE = -1;
	/** The item of a prop that never changes size. */
	static final int NO_ITEM = -1;
	/** The step shown before any has been, so the first one is always set. */
	static final int NOTHING_SHOWN = -1;
	/** When a prop that isn't hopping was nudged. */
	static final double NOT_NUDGED = -1;
	/** A stirred prop: how quickly its little hops die away, per second ... */
	public static final double STIR_CALM = 9;
	/** ... and how quickly it hops, in radians per second. */
	public static final double STIR_RATE = 13;
	/** A rocking prop: how quickly it calms down, per second ... */
	public static final double ROCK_CALM = 7;
	/** ... and how quickly it rocks, in radians per second. */
	public static final double ROCK_RATE = 22;
	/** How long one that leaves takes to go, in seconds ... */
	public static final double LEAVE_SECONDS = 0.4;
	/** ... and how far it lifts as it does, in local units. */
	public static final double LEAVE_LIFT = 5;

	/**
	 * WHAT: One flight still to come: when it starts, where it goes, how high it arcs and how long it takes.
	 * FUNCTION: Plain fields. It starts from wherever the flight before it ended.
	 * WHY: then() queues them and Props.update() takes the next one when its time comes.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	static final class Leg
	{
		/** When it starts, in seconds. */
		final double start;
		/** Where it lands, east to west. */
		final double x;
		/** Where it lands, south to north. */
		final double y;
		/** The height it lands at. */
		final double z;
		/** How high it arcs above a straight line. */
		final double peak;
		/** How long it takes, in seconds. */
		final double duration;

		/**
		 * WHAT: Makes one flight.
		 * FUNCTION: Stores the values.
		 * WHY: then() makes one, after checking them.
		 * PRE: duration is above 0.
		 * POST: The flight is ready to queue.
		 * RETURN: Nothing (a constructor).
		 * THROWS: Nothing.
		 */
		Leg(double start, double x, double y, double z, double peak, double duration)
		{
			this.start = start;
			this.x = x;
			this.y = y;
			this.z = z;
			this.peak = peak;
			this.duration = duration;
		}
	}

	/** The game's own object that is drawn in the world. */
	public final RuneLiteObject object;
	/** The floor it's on, 0 to 3. */
	public final int plane;
	/** The worldview it lives in: the main world, or a boat's deck so it sails with you. */
	public final int view;
	/** What it belongs to. A pile that's clearing becomes FLOATING, so a new pile can start at once. */
	public PropGroup group;
	/** The pile it sits on, or NO_PILE, so one pile can hop or clear without the others. */
	public int pile = NO_PILE;
	/** When it goes, in seconds; it stays until it's cleared if this is never set. */
	public double expires = Double.MAX_VALUE;
	/** How fast it turns, in game turn units per second (GameUnits.FULL_TURN is all the way round). */
	public double spinPerSecond;
	/** Seconds for the spin to wind down; 0 spins at the same speed until it goes. */
	public double spinSettle;
	/** Whether its item is drawn in gold, for a rare moment. Only a prop given a size with resize() reads it. */
	public boolean golden;

	/** Where the flight began, east to west. */
	double fromX;
	/** Where the flight began, south to north. */
	double fromY;
	/** The height the flight began at. */
	double fromZ;
	/** Where the flight ends, east to west. */
	double toX;
	/** Where the flight ends, south to north. */
	double toY;
	/** The height the flight ends at. */
	double toZ;
	/** How high the flight arcs above a straight line. */
	double peak;
	/** When the flight starts, in seconds. */
	double start;
	/** How long the flight takes, in seconds. */
	double duration;
	/** Whether it does a small hop as it lands; false once it has landed. */
	boolean bounce;
	/** The way it faces before any spin, in game turn units. */
	double baseOrientation;
	/** Its model for each heat step, normal first, or null when it isn't hot. */
	Model[] heatModels;
	/** When it starts to cool, in seconds. */
	double coolStart;
	/** How long it takes to cool, in seconds. */
	double coolDuration;
	/** The heat step shown now, or NOTHING_SHOWN. */
	int shownStep = NOTHING_SHOWN;
	/** The item it shows, for resizing, or NO_ITEM. */
	int itemId = NO_ITEM;
	/** Its full size, where GameUnits.NORMAL_SCALE is the item's own size. */
	int scale = GameUnits.NORMAL_SCALE;
	/** How long it takes to grow in, in seconds; 0 starts at full size. */
	double growIn;
	/** How long it takes to shrink away before it expires, in seconds; 0 just goes. */
	double shrinkOut;
	/** The size step shown now, or NOTHING_SHOWN. */
	int shownSize = NOTHING_SHOWN;
	/** When its hop starts, in seconds, or NOT_NUDGED. */
	double nudgeStart = NOT_NUDGED;
	/** The flights still to come, soonest first. */
	final ArrayDeque<Leg> legs = new ArrayDeque<>();
	/** How it moves, or null for one that flies in a plain arc. */
	PropPath path;
	/** What it wears while it follows a path. */
	PropLook look;
	/** The model it shows now, so it's only set when it changes. */
	Model shownModel;
	/** When something landing nearby stirs it, in seconds. */
	double stirStart = Double.MAX_VALUE;
	/** How high the stir lifts it, in local units. */
	double stirHeight;
	/** When something landing in it makes it rock, in seconds. */
	double rockStart = Double.MAX_VALUE;
	/** How far it rocks, in game turn units. */
	double rockReach;
	/** When it starts to go, in seconds. */
	double leaveStart = Double.MAX_VALUE;

	/**
	 * WHAT: Wraps a game object as a prop.
	 * FUNCTION: Stores the object, group, plane and view; Props.launch() fills in the flight.
	 * WHY: Only Props makes props, so every one is tracked and tidied up.
	 * PRE: object and group aren't null; view is a worldview's id.
	 * POST: The prop exists but isn't tracked until launch() adds it.
	 * RETURN: Nothing (a constructor).
	 * THROWS: Nothing.
	 */
	Prop(RuneLiteObject object, PropGroup group, int plane, int view)
	{
		this.object = object;
		this.group = group;
		this.plane = plane;
		this.view = view;
	}

	/**
	 * WHAT: Makes this prop cool down from red-hot.
	 * FUNCTION: Stores the hot models, when cooling starts and how long it takes; update() steps through them.
	 * WHY: Smelted bars and smithed items come out glowing and fade back to their normal colour.
	 * PRE: models runs from normal (0) to fully hot (PropModels.HEAT_STEPS). An entry may be null: that step keeps
	 * the model before it.
	 * POST: The prop will swap models as it cools.
	 * RETURN: Nothing.
	 * THROWS: NullPointerException if models is null; IllegalArgumentException if it has fewer than HEAT_STEPS + 1
	 * entries, start isn't a real number, or duration isn't above 0.
	 */
	public void cool(Model[] models, double start, double duration)
	{
		Checks.atLeast(Checks.notNull(models, "models").length, PropModels.HEAT_STEPS + 1, "models.length");
		Checks.finite(start, "start");
		Checks.above(duration, 0, "duration");
		heatModels = models;
		coolStart = start;
		coolDuration = duration;
	}

	/**
	 * WHAT: Queues another flight after the current one.
	 * FUNCTION: Adds a Leg; update() starts it from wherever the last flight ended, once its time comes.
	 * WHY: Finished goods don't just vanish where they're made: a bar cools and then goes into your pack, and runes
	 * hang over the altar and then stream to you.
	 * PRE: at is when it starts, in seconds, after the flight before it has ended.
	 * POST: The prop will fly to (x, y, z) at that time.
	 * RETURN: Nothing.
	 * THROWS: IllegalArgumentException if any value isn't a real number, or duration is negative.
	 */
	public void then(double at, double x, double y, double z, double peak, double duration)
	{
		legs.addLast(new Leg(Checks.finite(at, "at"), Checks.finite(x, "x"), Checks.finite(y, "y"),
			Checks.finite(z, "z"), Checks.finite(peak, "peak"),
			Math.max(Props.MIN_FLIGHT_SECONDS, Checks.notNegative(duration, "duration"))));
	}

	/**
	 * WHAT: Sets this prop up to grow in and shrink away.
	 * FUNCTION: Stores the item, its full size, and how long it grows and shrinks; update() uses Props.sizeAt().
	 * WHY: Items popping into existence at full size looked abrupt. Growing in with a little overshoot and shrinking
	 * out is much softer.
	 * PRE: item is the id of the item shown; an id of 0 or less is never resized. fullScale is its size, where
	 * GameUnits.NORMAL_SCALE is the item's own. Times are in seconds, 0 for none.
	 * POST: update() will size the prop over time.
	 * RETURN: Nothing.
	 * THROWS: IllegalArgumentException if fullScale is below 1, or a time is negative or not a real number.
	 */
	public void resize(int item, int fullScale, double growSeconds, double shrinkSeconds)
	{
		Checks.atLeast(fullScale, 1, "fullScale");
		Checks.notNegative(growSeconds, "growSeconds");
		Checks.notNegative(shrinkSeconds, "shrinkSeconds");
		itemId = item;
		scale = fullScale;
		growIn = growSeconds;
		shrinkOut = shrinkSeconds;
	}

	/**
	 * WHAT: Makes a resting prop jump a little.
	 * FUNCTION: Stores when and how high; Props.update() adds a few small hops that die away.
	 * WHY: When something lands on a pile, what's under it should feel it.
	 * PRE: The prop follows a path. at is in seconds and height in local units.
	 * POST: It hops from that moment, unless it's still in the air. An earlier stir is forgotten.
	 * RETURN: Nothing.
	 * THROWS: IllegalArgumentException if at isn't a real number or height is below 0.
	 */
	public void stir(double at, double height)
	{
		stirStart = Checks.finite(at, "at");
		stirHeight = Checks.notNegative(height, "height");
	}

	/**
	 * WHAT: Makes a prop rock from side to side.
	 * FUNCTION: Stores when and how far; Props.update() turns it back and forth until it's calm.
	 * WHY: A crate rocks when a fish drops into it, and more for a heavy one.
	 * PRE: The prop follows a path. at is in seconds and reach in game turn units.
	 * POST: It rocks from that moment. An earlier rock is forgotten.
	 * RETURN: Nothing.
	 * THROWS: IllegalArgumentException if at isn't a real number or reach is below 0.
	 */
	public void rock(double at, double reach)
	{
		rockStart = Checks.finite(at, "at");
		rockReach = Checks.notNegative(reach, "reach");
	}

	/**
	 * WHAT: Tells a prop to go.
	 * FUNCTION: From that moment it lifts a little, shrinks to nothing and is removed. One that's already going
	 * keeps its time.
	 * WHY: Things that vanish in one frame look like a bug.
	 * PRE: The prop follows a path. at is in seconds.
	 * POST: It's gone LEAVE_SECONDS after at.
	 * RETURN: Nothing.
	 * THROWS: IllegalArgumentException if at isn't a real number.
	 */
	public void leave(double at)
	{
		leaveStart = Math.min(leaveStart, Checks.finite(at, "at"));
		expires = Math.min(expires, leaveStart + LEAVE_SECONDS);
	}

	/**
	 * WHAT: Whether it has been told to go.
	 * FUNCTION: Checks for a leaving time.
	 * WHY: A pile that's clearing mustn't be counted as a full one.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: true once leave() has been called
	 * THROWS: Nothing.
	 */
	public boolean isLeaving()
	{
		return leaveStart != Double.MAX_VALUE;
	}
}
