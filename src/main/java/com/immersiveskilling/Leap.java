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

/**
 * WHAT: The way an item flies when it doesn't end on a pile: thrown at something, or into your hand.
 * FUNCTION: thrown() moves steadily across like a real throw. caught() sets off gently and is still moving as your
 * hand closes on it. The setters choose its size, its turn, and how it appears and goes.
 * WHY: The old arcs slowed to a stop in the air before they ended, which looked like a glitch.
 * PRE: Built by thrown() or caught().
 * POST: The setters change it; nothing else does.
 * RETURN: Not applicable.
 * THROWS: Nothing.
 */
final class Leap implements PropPath
{
	/** How sharply a caught item speeds up: this much ... */
	private static final double CATCH_START = 1.6;
	/** ... less this much along the way. Together they make 1 at the end. */
	private static final double CATCH_EASE = 0.6;

	/** Where it starts: {east, north, height}. */
	private final double[] from;
	/** Where it ends. */
	private final double[] to;
	/** How far above the straight line it goes. */
	private final double peak;
	/** How long it takes. */
	final double seconds;
	/** Whether it's caught rather than thrown. */
	private final boolean caught;
	/** Its size in the middle of the flight, where 1 is its own. */
	private double size = 1;
	/** How long it takes to appear; 0 for at once. */
	private double growSeconds;
	/** How long before the end it starts to shrink; 0 for not at all. */
	private double shrinkSeconds;
	/** How much of its size is left when it ends. */
	private double leastSize;
	/** How it's turned at the start, in game turns. */
	private double startTurn;
	/** How far it turns each second. */
	private double turnRate;

	/**
	 * WHAT: Stores a flight.
	 * FUNCTION: Sets the fields.
	 * WHY: thrown() and caught() say which kind they mean.
	 * PRE: As thrown().
	 * POST: The flight is ready.
	 * RETURN: Nothing (a constructor).
	 * THROWS: IllegalArgumentException if seconds isn't above 0; NullPointerException if a place is null.
	 */
	private Leap(double[] from, double[] to, double peak, double seconds, boolean caught)
	{
		this.from = Checks.notNull(from, "from");
		this.to = Checks.notNull(to, "to");
		this.peak = Checks.finite(peak, "peak");
		this.seconds = Checks.above(seconds, 0, "seconds");
		this.caught = caught;
	}

	/**
	 * WHAT: A flight that ends on or in something.
	 * FUNCTION: Makes one that moves steadily across.
	 * WHY: Ore into a furnace, a log onto a fire.
	 * PRE: Each place is {east, north, height}. seconds is above 0.
	 * POST: Nothing changes.
	 * RETURN: the flight
	 * THROWS: As the constructor.
	 */
	static Leap thrown(double[] from, double[] to, double peak, double seconds)
	{
		return new Leap(from, to, peak, seconds, false);
	}

	/**
	 * WHAT: A flight that ends in your hand.
	 * FUNCTION: Makes one that sets off gently and speeds up.
	 * WHY: It looks picked up rather than thrown.
	 * PRE: As thrown().
	 * POST: Nothing changes.
	 * RETURN: the flight
	 * THROWS: As the constructor.
	 */
	static Leap caught(double[] from, double[] to, double peak, double seconds)
	{
		return new Leap(from, to, peak, seconds, true);
	}

	/**
	 * WHAT: Sets its size and how it appears and goes.
	 * FUNCTION: Stores the four numbers.
	 * WHY: Things shrink into a pack or a furnace, so they never blink out.
	 * PRE: Every number is 0 or more; least is at most 1.
	 * POST: They're set.
	 * RETURN: this, so the setters chain
	 * THROWS: IllegalArgumentException if a number is out of range.
	 */
	Leap sized(double middle, double grow, double shrink, double least)
	{
		size = Checks.above(middle, 0, "middle");
		growSeconds = Checks.notNegative(grow, "grow");
		shrinkSeconds = Checks.notNegative(shrink, "shrink");
		leastSize = Checks.inRange(least, 0, 1, "least");
		return this;
	}

	/**
	 * WHAT: Sets how it turns.
	 * FUNCTION: Stores both numbers.
	 * WHY: A slow turn shows off the item.
	 * PRE: Both are in game turn units, where a whole turn is 2048.
	 * POST: They're set.
	 * RETURN: this
	 * THROWS: Nothing.
	 */
	Leap turning(double start, double eachSecond)
	{
		startTurn = start;
		turnRate = eachSecond;
		return this;
	}

	/**
	 * WHAT: Where it is at a moment.
	 * FUNCTION: Moves it along the line, adds the arc, and works out its size and turn.
	 * WHY: The kit asks once a frame.
	 * PRE: age is 0 or more, in seconds.
	 * POST: pose is filled in.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	@Override
	public void at(double age, PropPose pose)
	{
		double u = Motion.clamp(age / seconds);
		double along = caught ? u * u * (CATCH_START - CATCH_EASE * u) : u;
		pose.x = Motion.lerp(from[0], to[0], along);
		pose.y = Motion.lerp(from[1], to[1], along);
		pose.z = Motion.lerp(from[2], to[2], along) + Motion.arcHeight(along, peak);
		pose.orientation = startTurn + turnRate * age;
		double grown = growSeconds > 0 ? Motion.smooth(age / growSeconds) : 1;
		double left = shrinkSeconds > 0 ? Motion.smooth((seconds - age) / shrinkSeconds) : 1;
		pose.size = size * grown * Motion.lerp(leastSize, 1, left);
	}

	/**
	 * WHAT: Radians as game turns.
	 * FUNCTION: Scales one full turn to the other.
	 * WHY: The flights were tuned in radians.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the turn in game units
	 * THROWS: Nothing.
	 */
	static double turns(double radians)
	{
		return radians / (2 * Math.PI) * GameUnits.FULL_TURN;
	}
}
