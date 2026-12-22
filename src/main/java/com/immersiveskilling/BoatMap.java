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

/**
 * WHAT: Turns a place in the world into the same place as seen from a boat.
 * FUNCTION: A boat has its own little map, which moves and turns over the big one. The game can say where a spot on
 * the boat is in the world. Asking that for three spots gives the boat's place and its turn, and from those the way
 * back is worked out.
 * WHY: Fish live in the world, but everything on a boat is drawn on the boat's own map. Without this a catch could only
 * come from a guessed spot beside you.
 * PRE: The boat's map is moved and turned, never stretched out of shape.
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: Nothing of its own.
 */
final class BoatMap
{
	/** Anything flatter than this can't be a boat's map. */
	private static final double LEAST_AREA = 1.0e-6;

	/** Where the first spot is in the world. */
	private final double[] zero;
	/** Where the boat's map has that spot. */
	private final double[] origin;
	/** One step east on the boat, in the world. */
	private final double[] east;
	/** One step north on the boat, in the world. */
	private final double[] north;
	/** The area those two span, which says how to turn them round. */
	private final double area;

	/**
	 * WHAT: Learns how the boat lies.
	 * FUNCTION: Keeps one spot, and how far a step east and a step north on the boat get you in the world.
	 * WHY: The boat moves, so this is made anew each time.
	 * PRE: origin is a spot on the boat's map. zero, eastOf and northOf are where that spot, the one step units east of
	 * it and the one step units north of it are in the world. Each is {east, north}.
	 * POST: toBoat() can be asked.
	 * RETURN: Nothing (a constructor).
	 * THROWS: IllegalArgumentException if step isn't above 0, or the three spots are in one line.
	 */
	BoatMap(double[] origin, double[] zero, double[] eastOf, double[] northOf, double step)
	{
		Checks.above(step, 0, "step");
		this.origin = origin.clone();
		this.zero = zero.clone();
		east = Spots.of((eastOf[0] - zero[0]) / step, (eastOf[1] - zero[1]) / step);
		north = Spots.of((northOf[0] - zero[0]) / step, (northOf[1] - zero[1]) / step);
		area = east[0] * north[1] - east[1] * north[0];
		Checks.above(Math.abs(area), LEAST_AREA, "area");
	}

	/**
	 * WHAT: Where a place in the world is on the boat's map.
	 * FUNCTION: Solves for how many steps east and north on the boat get you there.
	 * WHY: See BoatMap.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: {east, north} on the boat's map, which may well be outside the boat
	 * THROWS: Nothing.
	 */
	double[] toBoat(double x, double y)
	{
		double dx = x - zero[0];
		double dy = y - zero[1];
		return new double[]
		{
			origin[0] + (dx * north[1] - dy * north[0]) / area,
			origin[1] + (dy * east[0] - dx * east[1]) / area
		};
	}
}
