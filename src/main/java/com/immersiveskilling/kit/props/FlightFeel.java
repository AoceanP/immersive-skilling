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
 * WHAT: How something behaves when it's thrown: how well it bounces, how much it turns, and whether it wriggles.
 * FUNCTION: Plain numbers that Toss reads.
 * WHY: A gem skips, a log thuds and a fish flaps. The same throw with a different feel shows what a thing is made of.
 * PRE: Not applicable.
 * POST: It never changes, so one can be shared by every throw.
 * RETURN: Not applicable.
 * THROWS: Nothing.
 */
public final class FlightFeel
{
	/** The most bounces one can have, so a throw always ends. */
	public static final int MOST_BOUNCES = 5;

	/** How much of its speed it keeps in a bounce, 0 to 1. */
	final double bounceKeep;
	/** How many times it bounces. */
	final int bounces;
	/** How many full turns it makes before it settles. */
	final double turns;
	/** Whether it leads with its nose and wriggles, like a fish. */
	final boolean wriggles;

	/**
	 * WHAT: Makes a feel.
	 * FUNCTION: Checks and stores the numbers.
	 * WHY: A plugin sets up one for each material it throws.
	 * PRE: bounceKeep is 0 to 1; bounces is 0 to MOST_BOUNCES.
	 * POST: The feel is ready to share.
	 * RETURN: Nothing (a constructor).
	 * THROWS: IllegalArgumentException if a number is out of range or isn't real.
	 */
	public FlightFeel(double bounceKeep, int bounces, double turns, boolean wriggles)
	{
		this.bounceKeep = Checks.inRange(bounceKeep, 0, 1, "bounceKeep");
		this.bounces = Checks.inRange(bounces, 0, MOST_BOUNCES, "bounces");
		this.turns = Checks.finite(turns, "turns");
		this.wriggles = wriggles;
	}
}
