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

/**
 * WHAT: Where a prop is at one moment: its spot, its height, the way it faces and its size.
 * FUNCTION: Plain numbers. Props.update() resets one, a PropPath fills it in, and the prop is put there.
 * WHY: One set of numbers is used again for every prop each frame, so moving a hundred props makes no garbage.
 * PRE: Client thread. Spots are in local units and height is above the ground.
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: Nothing.
 */
public final class PropPose
{
	/** Where it is, east to west. */
	public double x;
	/** Where it is, south to north. */
	public double y;
	/** How high it is above the ground. */
	public double z;
	/** The way it faces, in game turn units; any number is fine, it's wrapped when it's used. */
	public double orientation;
	/** How big it is: 1 is full size, and 0 hides it. */
	public double size = 1;

	/**
	 * WHAT: Puts everything back to where a path starts from.
	 * FUNCTION: Spot, height and facing become 0 and size becomes 1.
	 * WHY: A path that never sets a size means full size, not whatever the prop before it had.
	 * PRE: None.
	 * POST: The pose holds the starting values.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void reset()
	{
		x = 0;
		y = 0;
		z = 0;
		orientation = 0;
		size = 1;
	}
}
