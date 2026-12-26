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
import com.immersiveskilling.kit.props.PropPath;
import com.immersiveskilling.kit.props.PropPose;
import com.immersiveskilling.kit.props.Toss;
import java.util.function.DoubleBinaryOperator;

/**
 * The flights that need more than a plain toss: things going in, the new item coming out, runes, loot, throws and
 * salvage hauled aboard. All the timing is in one place, so the skills match each other.
 */
final class Flights
{
	/** How high your hand is. */
	static final double HAND_HEIGHT = 80;
	/** How high your pack is, where things come out. */
	static final double PACK_HEIGHT = 70;
	/** How long something takes to go in. */
	static final double GO_IN_SECONDS = 0.42;
	/** How long after one thing goes in the next one follows. */
	static final double GO_IN_GAP = 0.13;
	/** How long the new item hangs before you take it. */
	static final double HANG_SECONDS = 1.2;
	/** How long it takes to reach your hand. */
	static final double TAKE_SECONDS = 0.55;
	/** How long the whole reveal lasts. */
	static final double REVEAL_SECONDS = HANG_SECONDS + TAKE_SECONDS;
	/** How far apart the runes come out. */
	static final double RUNE_GAP = 0.07;
	/** How long the first rune stays in the ring ... */
	static final double RUNE_STAY = 1.05;
	/** ... how much longer each next one stays ... */
	static final double RUNE_STAY_GAP = 0.06;
	/** ... and how long one takes to reach your hand. */
	static final double RUNE_TAKE_SECONDS = 0.5;
	/** How long loot takes to reach your hand. */
	static final double LOOT_SECONDS = 0.68;
	/** How long a throw takes. */
	static final double THROW_SECONDS = 0.62;
	/** How long the hook takes to lift something out of the sea. */
	static final double HAUL_SECONDS = 0.6;

	/** How high the reveal lifts the item. */
	private static final double REVEAL_LIFT = 37;
	/** How fast that lift calms, and how fast it swings, per second. */
	private static final double REVEAL_CALM = 6;
	/** How far the item bobs while it hangs ... */
	private static final double BOB_HEIGHT = 1.5;
	/** ... and how fast. */
	private static final double BOB_RATE = 4;
	/** How far it turns while it appears, in radians ... */
	private static final double REVEAL_TURN = 2.6;
	/** ... and how fast that turn dies away. */
	private static final double REVEAL_TURN_CALM = 2.6;
	/** How small it starts. */
	private static final double REVEAL_START_SIZE = 0.3;
	/** How long it takes to grow. */
	private static final double REVEAL_GROW_SECONDS = 0.3;
	/** How long before the end things shrink into your hand ... */
	private static final double HAND_SHRINK_SECONDS = 0.24;
	/** ... and what's left of them as it closes. */
	private static final double HAND_LEAST_SIZE = 0.15;
	/** How high the new item arcs on its way to you. */
	private static final double TAKE_PEAK = 22;
	/** How wide the ring of runes gets. */
	private static final double RING_REACH = 66;
	/** How long the ring takes to open ... */
	private static final double RING_OPEN_SECONDS = 0.75;
	/** ... how far it turns, in radians ... */
	private static final double RING_TURN = 1.5;
	/** ... and over how long. */
	private static final double RING_TURN_SECONDS = 1.7;
	/** How high above the altar the runes come out ... */
	private static final double RING_START_HEIGHT = 62;
	/** ... how much they rise ... */
	private static final double RING_RISE = 26;
	/** ... and how long that takes. */
	private static final double RING_RISE_SECONDS = 0.6;
	/** How far a rune bobs ... */
	private static final double RUNE_BOB = 3;
	/** ... and how fast. */
	private static final double RUNE_BOB_RATE = 5;
	/** How big runes are drawn. */
	private static final double RUNE_SIZE = 0.8;
	/** How long a rune takes to appear. */
	private static final double RUNE_GROW_SECONDS = 0.22;
	/** How far a rune turns, in radians ... */
	private static final double RUNE_TURN = 3;
	/** ... and how fast that settles. */
	private static final double RUNE_TURN_CALM = 1.6;
	/** How high a rune arcs on its way to you. */
	private static final double RUNE_PEAK = 18;
	/** How far something sways as the hook lifts it ... */
	private static final double HAUL_SWAY = 3;
	/** ... and how fast. */
	private static final double HAUL_SWAY_RATE = 9;
	/** How far it turns with that, in radians ... */
	private static final double HAUL_TURN = 0.25;
	/** ... and how fast. */
	private static final double HAUL_TURN_RATE = 7;
	/** How long it takes to appear out of the water. */
	private static final double HAUL_GROW_SECONDS = 0.2;
	/** How high something going in arcs. */
	private static final double GO_IN_PEAK = 34;
	/** How big it's drawn. */
	private static final double GO_IN_SIZE = 0.6;
	/** How long it takes to appear. */
	private static final double GO_IN_GROW_SECONDS = 0.1;
	/** How long before it lands it starts to shrink. */
	private static final double GO_IN_SHRINK_SECONDS = 0.14;
	/** How it's turned as it sets off, in radians ... */
	private static final double GO_IN_START_TURN = 2;
	/** ... and how fast it turns back, per second. */
	private static final double GO_IN_TURN_RATE = -5;
	/** How big loot and thrown things are drawn. */
	private static final double THROWN_SIZE = 0.85;
	/** How high loot arcs on its way to you. */
	private static final double LOOT_PEAK = 52;
	/** How long loot takes to appear. */
	private static final double LOOT_GROW_SECONDS = 0.14;
	/** How long before it reaches you it starts to shrink. */
	private static final double LOOT_SHRINK_SECONDS = 0.16;
	/** How fast loot turns, in radians a second. */
	private static final double LOOT_TURN_RATE = 4;
	/** How high a throw arcs. */
	private static final double THROW_PEAK = 58;
	/** How long a thrown thing takes to appear, and to shrink again as it lands. */
	private static final double THROW_GROW_SECONDS = 0.1;
	/** How much of it is left when it lands. */
	private static final double THROW_LEAST_SIZE = 0.4;
	/** How a thrown thing is turned as it leaves you, in radians ... */
	private static final double THROW_START_TURN = 0.4;
	/** ... and how fast it turns, per second. */
	private static final double THROW_TURN_RATE = 3.6;
	/** How long something that drifts takes to appear. */
	private static final double DRIFT_GROW_SECONDS = 0.1;
	/** How long before the end it starts to shrink. */
	private static final double DRIFT_SHRINK_SECONDS = 0.3;
	/** How long a feather flies, and how long it takes to appear and to go. */
	static final double FEATHER_SECONDS = 2.6;
	private static final double FEATHER_FADE_SECONDS = 0.35;
	/** How far out it's thrown, how high, and how long that takes. */
	private static final double FEATHER_REACH = 95;
	private static final double FEATHER_RISE = 95;
	private static final double FEATHER_RISE_SECONDS = 0.7;
	/** How fast it comes down after that, and how far and how fast it sways on the way. */
	private static final double FEATHER_FALL_RATE = 52;
	private static final double FEATHER_SWAY = 20;
	private static final double FEATHER_SWAY_RATE = 3.4;
	/** How long the imp shows. */
	static final double IMP_SECONDS = 1.5;
	/** When it lands on the pile. The pile starts to go then. */
	static final double IMP_LANDS = 0.45;
	/** How far above the pile it appears. */
	private static final double IMP_DROP = 90;
	/** When it starts to ride the pile down. */
	private static final double IMP_RIDES = 0.62;
	/** How long that takes. */
	private static final double IMP_RIDE_SECONDS = 0.45;
	/** The little hop it makes on the way. */
	private static final double IMP_HOP = 14;
	/** How long it takes to grow to its full size. */
	private static final double IMP_GROW_SECONDS = 0.1;

	/** Not used. */
	private Flights()
	{
	}

	/** Something going in: bars onto the anvil, a herb into the vial. */
	static PropPath goIn(double[] from, double[] work)
	{
		return Leap.thrown(from, work, GO_IN_PEAK, GO_IN_SECONDS)
			.sized(GO_IN_SIZE, GO_IN_GROW_SECONDS, GO_IN_SHRINK_SECONDS, 0)
			.turning(Leap.turns(GO_IN_START_TURN), Leap.turns(GO_IN_TURN_RATE));
	}

	/** The new item: it lifts out, hangs for a breath, then drops into your hand. */
	static PropPath reveal(double[] work, double[] hand)
	{
		Checks.notNull(work, "work");
		double[] high = Spots.of(work[0], work[1], work[2] + hangHeight(HANG_SECONDS));
		Leap take = Leap.caught(high, hand, TAKE_PEAK, TAKE_SECONDS);
		return (age, pose) ->
		{
			if (age < HANG_SECONDS)
			{
				pose.x = work[0];
				pose.y = work[1];
				pose.z = work[2] + hangHeight(age);
			}
			else
			{
				take.at(age - HANG_SECONDS, pose);
			}
			pose.orientation = Leap.turns(REVEAL_TURN * Math.exp(-age * REVEAL_TURN_CALM));
			pose.size = Motion.lerp(REVEAL_START_SIZE, 1, Motion.smooth(age / REVEAL_GROW_SECONDS))
				* intoHand(REVEAL_SECONDS - age);
		};
	}

	/** How far the new item has lifted. The hang and the drop after it both use this, or it would jump. */
	private static double hangHeight(double age)
	{
		return REVEAL_LIFT * (1 - Math.exp(-age * REVEAL_CALM) * Math.cos(age * REVEAL_CALM))
			+ BOB_HEIGHT * Math.sin(age * BOB_RATE);
	}

	/** How much of something is left as your hand closes on it. */
	private static double intoHand(double left)
	{
		return Motion.lerp(HAND_LEAST_SIZE, 1, Motion.smooth(left / HAND_SHRINK_SECONDS));
	}

	/** One rune: out of the altar into a turning ring, then into your hand. */
	static PropPath rune(double[] altar, double[] hand, int index, int count)
	{
		double start = index * 2 * Math.PI / Checks.atLeast(count, 1, "count");
		double stay = RUNE_STAY + index * RUNE_STAY_GAP;
		double end = stay + RUNE_TAKE_SECONDS;
		Leap take = Leap.caught(ringAt(altar, start, stay, index), hand, RUNE_PEAK, RUNE_TAKE_SECONDS);
		return (age, pose) ->
		{
			if (age < stay)
			{
				double[] at = ringAt(altar, start, age, index);
				pose.x = at[0];
				pose.y = at[1];
				pose.z = at[2];
			}
			else
			{
				take.at(age - stay, pose);
			}
			pose.orientation = Leap.turns(RUNE_TURN * (1 - Math.exp(-age * RUNE_TURN_CALM)));
			pose.size = RUNE_SIZE * Motion.smooth(age / RUNE_GROW_SECONDS) * intoHand(end - age);
		};
	}

	/** How long one rune's flight is. */
	static double runeSeconds(int index)
	{
		return RUNE_STAY + index * RUNE_STAY_GAP + RUNE_TAKE_SECONDS;
	}

	/** Where a rune is in the ring. */
	private static double[] ringAt(double[] altar, double start, double age, int index)
	{
		double angle = start + RING_TURN * Motion.easeOut(Motion.clamp(age / RING_TURN_SECONDS));
		double reach = RING_REACH * Motion.easeOut(Motion.clamp(age / RING_OPEN_SECONDS));
		return Spots.of(altar[0] + Math.cos(angle) * reach, altar[1] + Math.sin(angle) * reach,
			altar[2] + RING_START_HEIGHT + RING_RISE * Motion.easeOut(Motion.clamp(age / RING_RISE_SECONDS))
				+ RUNE_BOB * Math.sin(age * RUNE_BOB_RATE + index));
	}

	/** Something flying to you: loot, a hunter's catch, a find. */
	static PropPath toYou(double[] from, double[] hand)
	{
		return Leap.thrown(from, hand, LOOT_PEAK, LOOT_SECONDS)
			.sized(THROWN_SIZE, LOOT_GROW_SECONDS, LOOT_SHRINK_SECONDS, HAND_LEAST_SIZE)
			.turning(0, Leap.turns(LOOT_TURN_RATE));
	}

	/** Something you throw: a log on the fire, ore on a belt, cargo onto a table. */
	static PropPath fromYou(double[] from, double[] to)
	{
		return Leap.thrown(from, to, THROW_PEAK, THROW_SECONDS)
			.sized(THROWN_SIZE, THROW_GROW_SECONDS, THROW_GROW_SECONDS, THROW_LEAST_SIZE)
			.turning(Leap.turns(THROW_START_TURN), Leap.turns(THROW_TURN_RATE));
	}

	/** A bone sinking into the ground, or an item rising out of your hand. */
	static PropPath drift(double[] from, double[] to, double seconds, double turnsEachSecond)
	{
		return Leap.caught(from, to, 0, seconds)
			.sized(THROWN_SIZE, DRIFT_GROW_SECONDS, Math.min(seconds, DRIFT_SHRINK_SECONDS), 0)
			.turning(0, turnsEachSecond * GameUnits.FULL_TURN);
	}

	/** A feather: thrown up and out, then swaying down. */
	static PropPath feather(double[] from, double heading)
	{
		Checks.notNull(from, "from");
		return (age, pose) ->
		{
			double rise = Motion.easeOut(Motion.clamp(age / FEATHER_RISE_SECONDS));
			double sway = Math.sin(age * FEATHER_SWAY_RATE + heading) * rise;
			pose.x = from[0] + Math.cos(heading) * FEATHER_REACH * rise - Math.sin(heading) * FEATHER_SWAY * sway;
			pose.y = from[1] + Math.sin(heading) * FEATHER_REACH * rise + Math.cos(heading) * FEATHER_SWAY * sway;
			pose.z = Math.max(0, from[2] + FEATHER_RISE * rise
				- FEATHER_FALL_RATE * Math.max(0, age - FEATHER_RISE_SECONDS / 2));
			pose.orientation = Leap.turns(heading + sway);
			pose.size = Motion.smooth(age / FEATHER_FADE_SECONDS)
				* Motion.smooth((FEATHER_SECONDS - age) / FEATHER_FADE_SECONDS);
		};
	}

	/** Something that lies there a while, then is picked up. */
	static PropPath pickedUp(PropPath first, double until, double[] hand)
	{
		PropPose rest = new PropPose();
		rest.size = 1;
		Checks.notNull(first, "first").at(until, rest);
		Leap take = Leap.caught(Spots.of(rest.x, rest.y, rest.z), hand, TAKE_PEAK, TAKE_SECONDS);
		return (age, pose) ->
		{
			if (age < until)
			{
				first.at(age, pose);
				return;
			}
			take.at(age - until, pose);
			pose.orientation = rest.orientation;
			pose.size = rest.size * intoHand(until + TAKE_SECONDS - age);
		};
	}

	/** The imp that takes a pile away. */
	static PropPath imp(double x, double y, double top, double facing)
	{
		return (age, pose) ->
		{
			double fall = Motion.clamp(age / IMP_LANDS);
			double ride = Motion.clamp((age - IMP_RIDES) / IMP_RIDE_SECONDS);
			pose.x = x;
			pose.y = y;
			pose.z = top + IMP_DROP * (1 - fall * fall) - top * ride * ride + Motion.arcHeight(ride, IMP_HOP);
			pose.orientation = facing;
			pose.size = Motion.smooth(age / IMP_GROW_SECONDS);
		};
	}

	/** A catch: from the sea to a deck this high over it, smoothly over whatever heights the boat's map has between. */
	static PropPath overSea(PropPath flight, double deck, DoubleBinaryOperator ground)
	{
		Checks.notNull(flight, "flight");
		Checks.notNull(ground, "ground");
		return new PropPath()
		{
			/** Where it is at a moment. */
			@Override
			public void at(double age, PropPose pose)
			{
				flight.at(age, pose);
				pose.z += deck - ground.applyAsDouble(pose.x, pose.y);
			}

			/** When it lies still. */
			@Override
			public double restsAt()
			{
				return flight.restsAt();
			}
		};
	}

	/** Salvage: up out of the sea on the hook, then swung onto the deck. */
	static PropPath haul(double[] sea, double top, Toss toss)
	{
		Checks.notNull(sea, "sea");
		Checks.notNull(toss, "toss");
		return new PropPath()
		{
			/** Where it is at a moment. */
			@Override
			public void at(double age, PropPose pose)
			{
				toss.at(Math.max(0, age - HAUL_SECONDS), pose);
				double u = Motion.clamp((age - HAUL_SECONDS) / toss.landsAt());
				if (u >= 1)
				{
					return;
				}
				double sway = HAUL_SWAY * Math.sin(age * HAUL_SWAY_RATE) * (1 - u);
				pose.orientation += Leap.turns(HAUL_TURN * Math.sin(age * HAUL_TURN_RATE) * (1 - u));
				if (age < HAUL_SECONDS)
				{
					pose.x = sea[0] + sway;
					pose.y = sea[1];
					pose.z = Motion.lerp(sea[2], top, Motion.smooth(age / HAUL_SECONDS));
					pose.size = Motion.smooth(age / HAUL_GROW_SECONDS);
					return;
				}
				// The toss moves across at one speed. Scaling that by where it should be by now makes it swing in.
				double swing = u * (2 - u);
				pose.x = Motion.lerp(sea[0] + sway, pose.x, swing);
				pose.y = Motion.lerp(sea[1], pose.y, swing);
				pose.size = 1;
			}

			/** When it lies still. */
			@Override
			public double restsAt()
			{
				return HAUL_SECONDS + toss.restsAt();
			}
		};
	}
}
