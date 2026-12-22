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

/**
 * WHAT: What every particle kind must say about itself: its spray tuning and how it behaves in flight.
 * FUNCTION: A plugin's own Kind enum implements this. spray() gives the tuning burst() uses, or null for a kind that
 * is only ever placed with single(), shape(), aim(), drift() or wander(). The default methods describe the special
 * flight rules; a kind only overrides the ones it needs.
 * WHY: The same name means different things in different plugins: Skilling's SPARK and Combat's SPARK fly
 * differently and are drawn differently. Keeping the kinds and their tunings in each plugin means moving onto the
 * kit changes nothing a player can see, while the physics and the bookkeeping are shared.
 * PRE: Not applicable.
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: Nothing.
 */
public interface ParticleKind
{
	/**
	 * WHAT: The kind's spray tuning.
	 * FUNCTION: Returns the Spray burst() uses, or null if this kind is never sprayed.
	 * WHY: Each plugin tunes its own kinds.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the tuning, or null for a kind that isn't sprayed
	 * THROWS: Nothing.
	 */
	Spray spray();

	/**
	 * WHAT: Whether the kind snakes about as it flies, like a butterfly or a firefly.
	 * FUNCTION: False unless overridden. When true, update() swings its heading back and forth using its spin as a
	 * turn rate and its phase as an offset.
	 * WHY: Living things don't fly in straight lines.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: true for a wandering kind
	 * THROWS: Nothing.
	 */
	default boolean wanders()
	{
		return false;
	}

	/**
	 * WHAT: Whether the kind bounces when it lands hard, like a coin.
	 * FUNCTION: False unless overridden. When true, a falling particle that hits the ground faster than
	 * Particles.BOUNCE_FROM goes back up at Particles.BOUNCE_KEEP of its landing speed, with its sideways speed
	 * unchanged. Each bounce is slower, so it soon lands softly and settles (usually after one bounce).
	 * WHY: Coins clink and bounce before they settle; dust and chips just land.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: true for a kind that bounces
	 * THROWS: Nothing.
	 */
	default boolean bouncesOnce()
	{
		return false;
	}

	/**
	 * WHAT: Whether a floating particle that sinks into the ground disappears.
	 * FUNCTION: False unless overridden. When true, a particle with no gravity that drops below the ground is
	 * removed at once.
	 * WHY: Mist and smoke drifting down should melt into the ground, not slide along under it.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: true for a kind that vanishes below the ground
	 * THROWS: Nothing.
	 */
	default boolean vanishesBelowGround()
	{
		return false;
	}

	/**
	 * WHAT: Whether the kind is a ring on the ground, which the plugin's "Ground rings" setting can hide.
	 * FUNCTION: False unless overridden. single() skips new ring kinds while Particles.setRings(false) is in effect.
	 * WHY: Some players find rings busy at crowded bosses, so one switch turns every ring off.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: true for a ring kind
	 * THROWS: Nothing.
	 */
	default boolean isRing()
	{
		return false;
	}
}
