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
 * WHAT: Hears about particles touching the ground: each bounce, and the moment one comes down to stay.
 * FUNCTION: Particles.setLandingListener() takes one. After each update() has moved everything, it is told about
 * every touchdown that frame, oldest particle first: bounced is true for a bounce and false for the landing that
 * keeps it down. A particle that stays on the ground isn't reported again.
 * WHY: A chip kicks up dust when it bounces, a coin glints when it clinks and a spark leaves a scorch mark where
 * it dies. The listener is told after the move loop, so it may add new particles without upsetting it.
 * PRE: Client thread.
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: Not applicable.
 *
 * @param <K> the plugin's own particle kind
 */
@FunctionalInterface
public interface LandingListener<K extends ParticleKind>
{
	/**
	 * WHAT: One particle touched the ground.
	 * FUNCTION: Whatever the effect needs: add dust, a glint or a scorch mark, or call endSoon() on it.
	 * WHY: See the interface.
	 * PRE: Client thread, inside Particles.update(). p is still alive, at height 0 (or just above, bouncing).
	 * POST: Up to the listener.
	 * RETURN: Nothing.
	 * THROWS: Whatever the listener throws is logged at debug level by Particles and skipped.
	 */
	void landed(Particle<K> p, boolean bounced);
}
