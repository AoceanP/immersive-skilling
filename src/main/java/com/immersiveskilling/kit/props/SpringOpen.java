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

/**
 * WHAT: A prop that opens on the spot: it grows from nothing, goes a touch too far and settles.
 * FUNCTION: The size follows a damped spring; the spot, height and facing never change.
 * WHY: A crate that eases open looks placed. One that pops in at full size looks like a glitch.
 * PRE: Client thread.
 * POST: It never changes.
 * RETURN: Not applicable.
 * THROWS: Nothing.
 */
public final class SpringOpen implements PropPath
{
	/** How quickly the spring calms down, per second. */
	public static final double SPRING_CALM = 9;
	/** How quickly the spring swings, in radians per second. */
	public static final double SPRING_RATE = 12;
	/** How much of the swing is there from the start: SPRING_CALM / SPRING_RATE, so it starts from rest. */
	public static final double SPRING_LEAD = SPRING_CALM / SPRING_RATE;

	/** Where it stands, east to west. */
	private final double x;
	/** Where it stands, south to north. */
	private final double y;
	/** How high it stands above the ground. */
	private final double z;
	/** The way it faces, in game turn units. */
	private final int orientation;

	/**
	 * WHAT: Sets where it opens.
	 * FUNCTION: Checks and stores the spot and facing.
	 * WHY: One is made for each container as its pile starts.
	 * PRE: The spot is in local units.
	 * POST: Ready to give to Props.launch().
	 * RETURN: Nothing (a constructor).
	 * THROWS: IllegalArgumentException if a number isn't real.
	 */
	public SpringOpen(double x, double y, double z, int orientation)
	{
		this.x = Checks.finite(x, "x");
		this.y = Checks.finite(y, "y");
		this.z = Checks.finite(z, "z");
		this.orientation = orientation;
	}

	/**
	 * WHAT: How open it is at a moment.
	 * FUNCTION: 1 - e^(-calm x age) x (cos + lead x sin): 0 at the start, a little over 1, then 1.
	 * WHY: Kept apart from at() so it can be tested on its own.
	 * PRE: age is 0 or more.
	 * POST: Nothing changes.
	 * RETURN: the size, 0 to about 1.1
	 * THROWS: Nothing.
	 */
	public static double sizeAt(double age)
	{
		double swing = Math.cos(age * SPRING_RATE) + SPRING_LEAD * Math.sin(age * SPRING_RATE);
		return 1 - Math.exp(-age * SPRING_CALM) * swing;
	}

	/**
	 * WHAT: Where it is and how open.
	 * FUNCTION: The same spot every time, with sizeAt() for the size.
	 * WHY: Only its size moves.
	 * PRE: As PropPath.at().
	 * POST: The pose holds this moment.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	@Override
	public void at(double age, PropPose pose)
	{
		pose.x = x;
		pose.y = y;
		pose.z = z;
		pose.orientation = orientation;
		pose.size = sizeAt(age);
	}
}
