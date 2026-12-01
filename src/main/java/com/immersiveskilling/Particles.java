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

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/**
 * WHAT: Every small particle drawn in the world: wood chips, sparks, dust, splash droplets, embers, shavings,
 * potion bubbles, glints, leaves, soil, stones, steam, smoke, plus single ripples and glows. Each particle has a
 * position, a height, a speed in each direction, gravity, a size and a lifetime.
 * WHY: Particles are the cheap, lively part of every effect. The overlay draws them every frame and moves them by
 * real time, so they look smooth at any frame rate. Only the client thread touches them (game events and overlay
 * drawing both run there), so no locking is needed.
 * PRE: Units: x and y are local units (128 per tile), z is height above the ground, and time is in seconds.
 * POST: Particles age every frame and are removed when their life ends.
 * RETURN: Not applicable.
 * THROWS: Nothing.
 */
final class Particles
{
	/** A hard cap, so an effect can never pile up thousands of particles. */
	static final int MAX = 400;

	/**
	 * WHAT: Every kind of particle. Most are sprays made by burst() (CHIP, SPARK, DUST, DROPLET, EMBER, SHAVING,
	 * BUBBLE, GLINT, LEAF, MOTE, MAGIC, SOIL, STONE, FALLING_LEAF, STEAM, SMOKE). RIPPLE and GLOW are single shapes
	 * made by single().
	 * WHY: The kind decides how a particle flies (in burst()) and how it is drawn (in the overlay).
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	enum Kind
	{
		CHIP, SPARK, DUST, DROPLET, EMBER, SHAVING, BUBBLE, GLINT, LEAF, MOTE, MAGIC, SOIL, STONE, FALLING_LEAF, RIPPLE, GLOW, STEAM, SMOKE
	}

	/**
	 * WHAT: One particle: what kind it is, where it is, how fast it moves, how strongly gravity pulls it, how long
	 * it lives and how old it is now, plus its spin, size and (for ripples and glows) colour.
	 * WHY: Plain fields keep the per-frame update fast; hundreds of these can be alive at once.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	static final class Particle
	{
		final Kind kind;
		double x;
		double y;
		double z;
		double vx;
		double vy;
		double vz;
		final double gravity;
		final double life;
		double age;
		// The colour of a ripple or glow, as 0xRRGGBB.
		int rgb;
		final double spin;
		final float size;

		/**
		 * WHAT: Makes a particle with everything it needs to fly on its own.
		 * WHY: burst() and single() fill these in, then the particle is left to move and fade by itself.
		 * PRE: life is more than 0, in seconds. Speeds are in local units per second; gravity in units per second
		 * squared.
		 * POST: A new particle exists, aged 0. It isn't live until it's added to the list.
		 * RETURN: Nothing (a constructor).
		 * THROWS: Nothing.
		 */
		Particle(Kind kind, double x, double y, double z, double vx, double vy, double vz, double gravity, double life,
			double spin, float size)
		{
			this.kind = kind;
			this.x = x;
			this.y = y;
			this.z = z;
			this.vx = vx;
			this.vy = vy;
			this.vz = vz;
			this.gravity = gravity;
			this.life = life;
			this.spin = spin;
			this.size = size;
		}

		/**
		 * WHAT: How far through its life the particle is, from 0 (just born) to 1 (about to vanish).
		 * WHY: The overlay fades, grows and shrinks particles by this number.
		 * PRE: None.
		 * POST: Nothing changes.
		 * RETURN: age divided by life, clamped to 0..1
		 * THROWS: Nothing.
		 */
		double progress()
		{
			return Motion.clamp(age / life);
		}
	}

	private final List<Particle> live = new ArrayList<>();
	private final Random random;

	/**
	 * WHAT: Makes an empty particle system with its own random number generator.
	 * WHY: A fixed seed makes tests repeatable: the same burst always sprays the same way in a test.
	 * PRE: seed is any number.
	 * POST: No particles are live yet.
	 * RETURN: Nothing (a constructor).
	 * THROWS: Nothing.
	 */
	Particles(long seed)
	{
		random = new Random(seed);
	}

	/**
	 * WHAT: The list of particles that are alive right now.
	 * WHY: The overlay walks this list to draw each one, and tests check what was added.
	 * PRE: Client thread.
	 * POST: Nothing changes.
	 * RETURN: the live list itself (not a copy), so callers must not change it
	 * THROWS: Nothing.
	 */
	List<Particle> getLive()
	{
		return live;
	}

	/**
	 * WHAT: Moves every particle on by dt seconds and removes the ones whose life is over.
	 *   1. Cap the step at a tenth of a second, so a long pause (such as a minimised client) doesn't fling
	 *      everything across the screen.
	 *   2. Age each particle; remove it if its life is used up.
	 *   3. Apply gravity to its upward speed, then move it by its speed.
	 *   4. If a falling particle reaches the ground, stop it there and let it slide a little (losing 40% of its
	 *      speed), like chips skittering to a halt.
	 * WHY: Called once per frame by the overlay, so motion follows real time instead of frame count.
	 * PRE: dt is 0 or more.
	 * POST: Positions and ages are updated, and dead particles are gone.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void update(double dt)
	{
		double step = Math.min(dt, 0.1);
		Iterator<Particle> it = live.iterator();
		while (it.hasNext())
		{
			Particle p = it.next();
			p.age += step;
			if (p.age >= p.life)
			{
				it.remove();
				continue;
			}
			p.vz -= p.gravity * step;
			p.x += p.vx * step;
			p.y += p.vy * step;
			p.z += p.vz * step;
			if (p.z < 0 && p.gravity > 0)
			{
				// Things that fall stop on the ground and slide a little.
				p.z = 0;
				p.vz = 0;
				p.vx *= 0.6;
				p.vy *= 0.6;
			}
		}
	}

	/**
	 * WHAT: Removes every particle at once.
	 * WHY: Used when you log out, hop worlds or the map reloads, so nothing is left floating where it no longer
	 * belongs.
	 * PRE: Client thread.
	 * POST: No particles are live.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void clear()
	{
		live.clear();
	}

	/**
	 * WHAT: Whether ripple rings may be added. It mirrors the "Ground rings" setting and is updated every game
	 * tick.
	 * WHY: Issue #12: some players don't like the circles. With this off, single() quietly skips every RIPPLE,
	 * wherever in the plugin it was asked for, while all other effects play as normal.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	volatile boolean rings = true;

	/**
	 * WHAT: Adds one still particle with its own colour and size: a ripple ring or a flash of glow.
	 * WHY: Ripples on the water and flashes of light at a fire, altar or anvil aren't sprays. Each is one shape
	 * that grows and fades where it is, so it gets no speed and no gravity.
	 * PRE: rgb is 0xRRGGBB; size is the radius in local units; life is in seconds.
	 * POST: One particle is added, unless the limit is reached or it's a ripple while ground rings are off.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void single(Kind kind, double x, double y, double z, int rgb, float size, double life)
	{
		if (live.size() >= MAX || (kind == Kind.RIPPLE && !rings))
		{
			return;
		}
		Particle p = new Particle(kind, x, y, z, 0, 0, 0, 0, life, 0, size);
		p.rgb = rgb;
		live.add(p);
	}

	/**
	 * WHAT: A burst of particles of one kind from a point, spraying up and outward.
	 *   1. Scale the count by the effect amount setting (0.5 for Subtle, 1 for Normal, 2 for Lots).
	 *   2. For each particle, pick a random direction around the point.
	 *   3. Look up how that kind behaves: its speed, upward push, gravity, lifetime and size. Sparks are fast and
	 *      short-lived, dust drifts without gravity, chips and soil fall heavily, steam and smoke rise slowly.
	 *   4. Add a little random variation so no two particles in a burst are the same, and stop at the hard cap.
	 * WHY: One call per chop, hit, catch or hammer strike gives a lively spray without the caller having to
	 * describe every particle.
	 * PRE: n is the count at Normal; amount scales it (0.5 subtle, 1 normal, 2 lots). (x, y, z) is where the burst
	 * starts.
	 * POST: New particles are added, up to MAX.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void burst(Kind kind, double x, double y, double z, int n, double amount)
	{
		int count = (int) Math.round(n * amount);
		for (int i = 0; i < count && live.size() < MAX; i++)
		{
			double angle = random.nextDouble() * Math.PI * 2;
			double speed;
			double up;
			double gravity;
			double life;
			float size;
			switch (kind)
			{
				case CHIP:
					speed = 90 + random.nextDouble() * 120;
					up = 140 + random.nextDouble() * 120;
					gravity = 620;
					life = 0.9 + random.nextDouble() * 0.5;
					size = 3f;
					break;
				case SPARK:
					speed = 110 + random.nextDouble() * 160;
					up = 120 + random.nextDouble() * 200;
					gravity = 520;
					life = 0.35 + random.nextDouble() * 0.35;
					size = 1.6f;
					break;
				case DUST:
					speed = 20 + random.nextDouble() * 40;
					up = 30 + random.nextDouble() * 40;
					gravity = 0;
					life = 0.8 + random.nextDouble() * 0.5;
					size = 9f;
					break;
				case DROPLET:
					speed = 40 + random.nextDouble() * 80;
					up = 180 + random.nextDouble() * 120;
					gravity = 700;
					life = 0.6 + random.nextDouble() * 0.3;
					size = 2f;
					break;
				case EMBER:
					speed = 8 + random.nextDouble() * 16;
					up = 50 + random.nextDouble() * 50;
					gravity = 0;
					life = 1.2 + random.nextDouble() * 0.8;
					size = 1.8f;
					break;
				case BUBBLE:
					// Rise slowly out of the vial and pop.
					speed = 4 + random.nextDouble() * 10;
					up = 35 + random.nextDouble() * 40;
					gravity = 0;
					life = 0.8 + random.nextDouble() * 0.6;
					size = 2.5f;
					break;
				case GLINT:
					speed = 30 + random.nextDouble() * 50;
					up = 70 + random.nextDouble() * 80;
					gravity = 160;
					life = 0.5 + random.nextDouble() * 0.4;
					size = 3f;
					break;
				case LEAF:
					speed = 40 + random.nextDouble() * 50;
					up = 80 + random.nextDouble() * 60;
					gravity = 380;
					life = 1.0 + random.nextDouble() * 0.4;
					size = 3f;
					break;
				case MOTE:
					// Soft light drifting slowly up, for Prayer.
					speed = 6 + random.nextDouble() * 12;
					up = 40 + random.nextDouble() * 35;
					gravity = 0;
					life = 1.4 + random.nextDouble() * 0.8;
					size = 3f;
					break;
				case MAGIC:
					// A quick green flash outwards, for alching.
					speed = 70 + random.nextDouble() * 90;
					up = 40 + random.nextDouble() * 90;
					gravity = 60;
					life = 0.35 + random.nextDouble() * 0.3;
					size = 2f;
					break;
				case STONE:
					// Rock chips: heavier and greyer than wood chips.
					speed = 60 + random.nextDouble() * 90;
					up = 110 + random.nextDouble() * 90;
					gravity = 700;
					life = 0.7 + random.nextDouble() * 0.3;
					size = 2.5f;
					break;
				case FALLING_LEAF:
					// Shaken loose from the canopy, drifting down slowly.
					speed = 10 + random.nextDouble() * 18;
					up = 5 + random.nextDouble() * 20;
					gravity = 90;
					life = 2.2 + random.nextDouble() * 0.6;
					size = 3f;
					break;
				case SOIL:
					speed = 50 + random.nextDouble() * 60;
					up = 120 + random.nextDouble() * 80;
					gravity = 620;
					life = 0.7 + random.nextDouble() * 0.3;
					size = 2.5f;
					break;
				case STEAM:
					// Soft white puffs rising off hot food.
					speed = 6 + random.nextDouble() * 10;
					up = 45 + random.nextDouble() * 35;
					gravity = 0;
					life = 1.0 + random.nextDouble() * 0.6;
					size = 7f;
					break;
				case SMOKE:
					// Dark, slow and spreading: burnt food.
					speed = 8 + random.nextDouble() * 12;
					up = 35 + random.nextDouble() * 30;
					gravity = 0;
					life = 1.5 + random.nextDouble() * 0.8;
					size = 10f;
					break;
				default:
					speed = 20 + random.nextDouble() * 30;
					up = 20 + random.nextDouble() * 30;
					gravity = 300;
					life = 1.0 + random.nextDouble() * 0.5;
					size = 3f;
					break;
			}
			live.add(new Particle(kind, x, y, z, Math.cos(angle) * speed, Math.sin(angle) * speed, up, gravity, life,
				(random.nextDouble() - 0.5) * 14, size));
		}
	}
}
