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

/**
 * WHAT: A small toolbox of easing and path maths. Every animation in the plugin asks this class "how far along
 * should I be?" and gets back a nicely curved answer instead of a straight line.
 * WHY: Things in the real world never start or stop instantly. A log tossed onto a pile speeds up, slows down and
 * bounces; a spark shoots out fast and then drifts. Keeping that maths in one place means every prop and particle
 * moves the same believable way, at any frame rate, and it can all be tested without a game client.
 * PRE: Not applicable. Everything here works on plain numbers and never touches the game.
 * POST: Not applicable. The class holds no state at all.
 * RETURN: Not applicable.
 * THROWS: Nothing.
 */
final class Motion
{
	/**
	 * WHAT: A private constructor, so nobody can make a Motion object.
	 * WHY: Motion is just a bag of static helper methods. There is nothing to hold, so creating one would be a
	 * mistake.
	 * PRE: None.
	 * POST: Nothing changes; this is never called.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private Motion()
	{
	}

	/**
	 * WHAT: Pins a number into the range 0 to 1. Anything below 0 becomes 0, anything above 1 becomes 1, and
	 * everything in between is left alone.
	 * WHY: Animation progress is measured from 0 (just started) to 1 (finished). Timers can run a little past the
	 * end between frames, and a prop at 1.05 would overshoot its target and jump. Clamping first keeps every curve
	 * inside its start and end.
	 * PRE: x can be any number, even negative or huge.
	 * POST: Nothing changes.
	 * RETURN: the number, limited to 0..1
	 * THROWS: Nothing.
	 */
	static double clamp(double x)
	{
		return Math.max(0, Math.min(1, x));
	}

	/**
	 * WHAT: The "smoothstep" curve: it starts slowly, picks up speed in the middle, then eases gently into the end.
	 * Picture a car pulling away from a stop sign and rolling up to the next one.
	 * WHY: This is the default motion for anything that slides, grows or fades, such as an item spinning to a stop
	 * or a pop text rising. Moving at a constant speed looks robotic; easing at both ends looks natural.
	 * PRE: x is the progress. It is clamped first, so any number is safe.
	 * POST: Nothing changes.
	 * RETURN: the eased progress, 0..1
	 * THROWS: Nothing.
	 */
	static double smooth(double x)
	{
		x = clamp(x);
		return x * x * (3 - 2 * x);
	}

	/**
	 * WHAT: The "ease-out" curve: very fast at the start, then slowing steadily to a stop (a cubic curve).
	 * WHY: Bursts of sparks, wood chips and droplets leave their source quickly and then lose speed in the air.
	 * Using ease-out for them makes a burst look like a burst instead of a slow drift.
	 * PRE: x is the progress. It is clamped first, so any number is safe.
	 * POST: Nothing changes.
	 * RETURN: the eased progress, 0..1
	 * THROWS: Nothing.
	 */
	static double easeOut(double x)
	{
		x = clamp(x);
		return 1 - (1 - x) * (1 - x) * (1 - x);
	}

	/**
	 * WHAT: A landing curve. The object falls in, hits the ground, bounces up a little, bounces once more even
	 * less, and settles.
	 *   1. For the first 60% of the time it falls, speeding up like gravity (u squared).
	 *   2. From 60% to 85% it bounces back up by up to 18% of the drop.
	 *   3. From 85% to the end it gives a last small bounce of 5% and comes to rest at 1.
	 * WHY: Ore chunks, logs and harvests landing on a pile feel heavy and physical when they bounce a bit, rather
	 * than just stopping dead.
	 * PRE: x is the progress. It is clamped first, so any number is safe.
	 * POST: Nothing changes.
	 * RETURN: about 0..1. It dips just below 1 during the two bounces and ends at exactly 1.
	 * THROWS: Nothing.
	 */
	static double bounce(double x)
	{
		x = clamp(x);
		if (x < 0.6)
		{
			double u = x / 0.6;
			return u * u;
		}
		if (x < 0.85)
		{
			double u = (x - 0.6) / 0.25;
			return 1 - 0.18 * Math.sin(u * Math.PI);
		}
		double u = (x - 0.85) / 0.15;
		return 1 - 0.05 * Math.sin(u * Math.PI);
	}

	/**
	 * WHAT: How high a thrown object is at a point in its flight. It is a simple parabola: 0 at the start, the full
	 * peak exactly halfway, and back to 0 at the end.
	 * WHY: Every flying prop, from a log tossed onto a fire to ore leaping out of a rock, follows a natural
	 * throwing arc. Adding this height on top of the straight-line path is what makes it look thrown.
	 * PRE: u is the progress along the flight (clamped to 0..1). peak is the highest point, in local units (a tile
	 * is 128 units).
	 * POST: Nothing changes.
	 * RETURN: the height above the straight path, in local units: 0 at both ends and peak in the middle
	 * THROWS: Nothing.
	 */
	static double arcHeight(double u, double peak)
	{
		u = clamp(u);
		return 4 * peak * u * (1 - u);
	}

	/**
	 * WHAT: Linear interpolation: the point a fraction of the way from a to b. At u = 0 you get a, at u = 1 you get
	 * b, and at u = 0.5 you get the middle.
	 * WHY: This is how every position along a path is worked out: start point, end point, and how far along we are
	 * (usually after one of the easing curves above has shaped the progress).
	 * PRE: None. u is normally 0..1, but it is not clamped, so the caller decides.
	 * POST: Nothing changes.
	 * RETURN: a + (b - a) * u
	 * THROWS: Nothing.
	 */
	static double lerp(double a, double b, double u)
	{
		return a + (b - a) * u;
	}
}
