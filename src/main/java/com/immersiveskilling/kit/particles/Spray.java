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
package com.immersiveskilling.kit.particles;

import com.immersiveskilling.kit.core.Checks;

/**
 * WHAT: How one kind of particle flies when it's sprayed: its speeds, gravity, lifetime and size.
 * FUNCTION: Speed, upward speed and life are each a low value plus a random extra, so burst() picks every
 * particle's speed between speedLow and speedLow + speedExtra, and the same for the other two. Gravity and size are
 * single values. The constructor
 * checks every value.
 * WHY: Putting a kind's whole personality into one small value means effects can say "a burst of sparks" and the
 * numbers live in one place, in the plugin that owns the kind.
 * PRE: Not applicable.
 * POST: Not applicable. A Spray never changes once made.
 * RETURN: Not applicable.
 * THROWS: Nothing; see the constructor.
 */
public final class Spray
{
	/** The slowest sideways speed, in local units per second. */
	public final double speedLow;
	/** How much faster than speedLow a particle may go sideways. */
	public final double speedExtra;
	/** The slowest upward speed, in local units per second; negative means it starts falling. */
	public final double upLow;
	/** How much faster than upLow a particle may rise. */
	public final double upExtra;
	/** How fast it's pulled down, in local units per second squared; 0 floats. */
	public final double gravity;
	/** The shortest life, in seconds. */
	public final double lifeLow;
	/** How much longer than lifeLow a particle may live. */
	public final double lifeExtra;
	/** How big it's drawn; what the number means is up to the plugin's overlay. */
	public final float size;

	/**
	 * WHAT: Makes one spray tuning.
	 * FUNCTION: Checks each value, then stores it.
	 * WHY: A bad tuning (a negative extra, a life of 0) would make particles that never show, so it's refused when
	 * the plugin starts rather than discovered as an empty effect.
	 * PRE: speedLow, the extras and gravity are 0 or more; lifeLow and size are above 0. upLow may be negative.
	 * POST: The tuning is ready and never changes.
	 * RETURN: Nothing (a constructor).
	 * THROWS: IllegalArgumentException if any value is out of range, NaN or infinite.
	 */
	public Spray(double speedLow, double speedExtra, double upLow, double upExtra, double gravity, double lifeLow,
		double lifeExtra, float size)
	{
		this.speedLow = Checks.notNegative(speedLow, "speedLow");
		this.speedExtra = Checks.notNegative(speedExtra, "speedExtra");
		// Any real number: the lowest double as the floor still refuses NaN and both infinities.
		this.upLow = Checks.atLeast(upLow, -Double.MAX_VALUE, "upLow");
		this.upExtra = Checks.notNegative(upExtra, "upExtra");
		this.gravity = Checks.notNegative(gravity, "gravity");
		this.lifeLow = Checks.above(lifeLow, 0, "lifeLow");
		this.lifeExtra = Checks.notNegative(lifeExtra, "lifeExtra");
		this.size = (float) Checks.above(size, 0, "size");
	}
}
