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
 * The way an item flies when it doesn't end on a pile: thrown at something, or into your hand. The old arcs slowed to a
 * stop in the air before they ended, which looked like a glitch.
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

	/** Stores a flight. */
	private Leap(double[] from, double[] to, double peak, double seconds, boolean caught)
	{
		this.from = Checks.notNull(from, "from");
		this.to = Checks.notNull(to, "to");
		this.peak = Checks.finite(peak, "peak");
		this.seconds = Checks.above(seconds, 0, "seconds");
		this.caught = caught;
	}

	/** A flight that ends on or in something. */
	static Leap thrown(double[] from, double[] to, double peak, double seconds)
	{
		return new Leap(from, to, peak, seconds, false);
	}

	/** A flight that ends in your hand. */
	static Leap caught(double[] from, double[] to, double peak, double seconds)
	{
		return new Leap(from, to, peak, seconds, true);
	}

	/** Sets its size and how it appears and goes. */
	Leap sized(double middle, double grow, double shrink, double least)
	{
		size = Checks.above(middle, 0, "middle");
		growSeconds = Checks.notNegative(grow, "grow");
		shrinkSeconds = Checks.notNegative(shrink, "shrink");
		leastSize = Checks.inRange(least, 0, 1, "least");
		return this;
	}

	/** Sets how it turns. */
	Leap turning(double start, double eachSecond)
	{
		startTurn = start;
		turnRate = eachSecond;
		return this;
	}

	/** Where it is at a moment. */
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

	/** Radians as game turns. */
	static double turns(double radians)
	{
		return radians / (2 * Math.PI) * GameUnits.FULL_TURN;
	}
}
