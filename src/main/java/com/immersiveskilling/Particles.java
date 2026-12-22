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
import com.immersiveskilling.kit.core.Motion;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/**
 * WHAT: All the little specks the plugin draws: chips, sparks, dust, splashes, embers, bubbles, leaves and steam.
 * FUNCTION: Each particle is just a point with a speed, a size and a lifetime. Its life goes like this:
 * 1. burst() makes a spray of them, or single() makes one still ring or glow.
 * 2. update() moves it a bit every frame and lets gravity pull it down.
 * 3. The overlay draws it, then it's removed once its time is up.
 * WHY: Particles are the cheap, lively part of every effect. They move by real seconds, so they look the same at
 * any frame rate.
 * PRE: x and y are local units (a tile is 128), z is height above the ground, time is in seconds. Only the
 * client thread touches them, so there's no locking.
 * POST: Particles age every frame and disappear when their life ends.
 * RETURN: Not applicable.
 * THROWS: Nothing.
 */
final class Particles
{
	/** The most particles alive at once, so a busy moment can never pile up thousands of them. */
	static final int MAX_PARTICLES = 400;
	/** The longest step update() takes at once, in seconds. */
	static final double MAX_STEP = 0.1;
	/** How much sideways speed a falling particle keeps when it hits the ground. */
	static final double SKID_KEEP = 0.6;
	/** The widest random spin a burst gives, in radians per second (from -7 to +7). */
	static final double SPIN_RANGE = 14;

	/**
	 * WHAT: Every kind of particle. The kind decides how it flies (in burst()) and how it looks (in the overlay).
	 * Most are sprays from burst(); RIPPLE and GLOW are single shapes from single().
	 * WHY: Effects can just say "a burst of SPARK" instead of spelling out every number.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	enum Kind
	{
		CHIP, SPARK, DUST, DROPLET, EMBER, SHAVING, BUBBLE, GLINT, LEAF, MOTE, MAGIC, SOIL, STONE, FALLING_LEAF, RIPPLE,
			GLOW, STEAM, SMOKE
	}

	/**
	 * WHAT: One particle: its kind, where it is, how fast it's going, its gravity, lifetime, age, spin, size and
	 * (for ripples and glows) colour.
	 * WHY: Plain fields keep the per-frame update fast, since hundreds can be alive at once.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	static final class Particle
	{
		final Kind kind;
		// Where it is: across the ground (x, y) and height above it (z).
		double x;
		double y;
		double z;
		// How fast it's moving each way, in units per second. Gravity only changes vz.
		double vx;
		double vy;
		double vz;
		// How hard it's pulled down; 0 means it floats.
		final double gravity;
		// How long it lives, and how long it's been alive, in seconds.
		final double life;
		double age;
		// Its own colour as 0xRRGGBB: always used by a ripple or glow, and by a mote, glint or magic when tinted.
		int rgb;
		// True when a tinted burst gave this mote, glint or magic particle its own colour in rgb.
		boolean tinted;
		// How fast it tumbles, and how big it's drawn.
		final double spin;
		final float size;

		/**
		 * WHAT: Makes a particle that's ready to fly on its own.
		 * WHY: burst() and single() set the numbers once, then it looks after itself.
		 * PRE: life is more than 0. Speeds are units per second; gravity is units per second per second.
		 * POST: A new particle exists at age 0.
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
		 * WHAT: How far through its life it is, from 0 (just born) to 1 (about to vanish).
		 * WHY: The overlay fades and grows particles by this.
		 * PRE: None.
		 * POST: Nothing changes.
		 * RETURN: age divided by life, kept between 0 and 1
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
	 * WHAT: Makes an empty particle system with its own dice.
	 * WHY: A fixed seed means tests get the same spray every time.
	 * PRE: seed is any number.
	 * POST: No particles yet.
	 * RETURN: Nothing (a constructor).
	 * THROWS: Nothing.
	 */
	Particles(long seed)
	{
		random = new Random(seed);
	}

	/**
	 * WHAT: The particles alive right now.
	 * WHY: The overlay draws from this list, and tests check it.
	 * PRE: Client thread.
	 * POST: Nothing changes.
	 * RETURN: the live list itself (not a copy), so only read it
	 * THROWS: Nothing.
	 */
	List<Particle> getLive()
	{
		return live;
	}

	/**
	 * WHAT: Moves every particle on by dt seconds and drops the ones whose time is up.
	 * FUNCTION: In order:
	 * 1. It caps the step at MAX_STEP (a tenth of a second), so a frozen or minimised client doesn't
	 *    fling everything away.
	 * 2. For each particle, it adds the step to its age, and removes it if its life is over.
	 * 3. Gravity slows its rise (or speeds its fall), then it moves by its speed.
	 * 4. If something falling hits the ground, it stops there and skids a little (SKID_KEEP).
	 * WHY: Called once a frame, using real time, so motion is smooth at any frame rate.
	 * PRE: Client thread. dt is 0 or more.
	 * POST: Particles have moved and aged; dead ones are gone.
	 * RETURN: Nothing.
	 * THROWS: IllegalArgumentException if dt is negative, NaN or infinite (the overlay guards this call).
	 */
	void update(double dt)
	{
		double step = Math.min(Checks.atLeast(dt, 0, "dt"), MAX_STEP);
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
				p.vx *= SKID_KEEP;
				p.vy *= SKID_KEEP;
			}
		}
	}

	/**
	 * WHAT: Removes every particle at once.
	 * WHY: For logging out, hopping or a new area, where old positions no longer mean anything.
	 * PRE: Client thread.
	 * POST: No particles are left.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void clear()
	{
		live.clear();
	}

	/**
	 * WHAT: Whether ripple rings are allowed. It follows the "Ground rings" setting.
	 * WHY: Issue #12. Checking it here means every ring in the plugin listens to the setting.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	volatile boolean rings = true;

	/**
	 * WHAT: Something else that plays the bursts instead.
	 * FUNCTION: While one is set, every burst and single goes to it, and nothing is added here.
	 * WHY: The HD look draws the same bursts in its own way. The code that asks for them needn't know which look is on.
	 * PRE: Called on the client thread, with arguments that were already checked.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	interface Stand
	{
		/**
		 * WHAT: Plays a spray.
		 * FUNCTION: As Particles.burst(), with the amount already worked in.
		 * WHY: See Stand.
		 * PRE: count is 0 or more. rgb is 0xRRGGBB, or HdBurst.OWN_COLOURS for the kind's own colours.
		 * POST: It's playing.
		 * RETURN: Nothing.
		 * THROWS: Nothing.
		 */
		void burst(Kind kind, double x, double y, double z, int count, int rgb);

		/**
		 * WHAT: Plays one still shape.
		 * FUNCTION: As Particles.single().
		 * WHY: See Stand.
		 * PRE: size and life are above 0.
		 * POST: It's playing.
		 * RETURN: Nothing.
		 * THROWS: Nothing.
		 */
		void single(Kind kind, double x, double y, double z, int rgb, double size, double life);
	}

	/** What plays the bursts instead, or null while the original look is on. */
	private Stand stand;

	/**
	 * WHAT: Sets what plays the bursts instead.
	 * FUNCTION: Stores it.
	 * WHY: The look is a setting that can change at any time.
	 * PRE: Client thread. null brings back the original look.
	 * POST: The next burst goes there.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void setStand(Stand other)
	{
		stand = other;
	}

	/**
	 * WHAT: Adds one still shape, a ripple ring or a glow, that grows and fades where it is.
	 * WHY: A ring on the water or a flash at the altar is one shape, not a spray, so it has no speed or gravity.
	 * PRE: Client thread. rgb is 0xRRGGBB, size is its radius in local units, life is in seconds.
	 * POST: One particle is added, unless the cap is hit or it's a ripple with ground rings off.
	 * RETURN: Nothing.
	 * THROWS: NullPointerException if kind is null; IllegalArgumentException if size or life is not above 0.
	 */
	void single(Kind kind, double x, double y, double z, int rgb, float size, double life)
	{
		Checks.notNull(kind, "kind");
		Checks.above(size, 0, "size");
		Checks.above(life, 0, "life");
		if (stand != null)
		{
			stand.single(kind, x, y, z, rgb, size, life);
			return;
		}
		if (live.size() >= MAX_PARTICLES || (kind == Kind.RIPPLE && !rings))
		{
			return;
		}
		Particle p = new Particle(kind, x, y, z, 0, 0, 0, 0, life, 0, size);
		p.rgb = rgb;
		live.add(p);
	}

	/**
	 * WHAT: The same spray as the normal burst(), with the motes, glints and magic in it drawn in one chosen colour.
	 * FUNCTION: In order:
	 * 1. It refuses kinds that aren't sprays. RIPPLE and GLOW are single shapes made with single(), so asking for a
	 *    "burst" of them is a bug.
	 * 2. It notes how many particles are alive right now.
	 * 3. It runs the normal burst(), which adds the new particles to the end of the list (up to MAX_PARTICLES).
	 * 4. It walks just those new particles and gives each the colour, marking them as "tinted". The overlay then draws
	 *    tinted MOTE, GLINT and MAGIC particles in that colour. Other kinds keep their own colour.
	 * WHY: Stars need gold glints, Forestry needs green anima and yellow pollen, a pet needs every colour of the
	 * rainbow. How each particle moves stays exactly the same; only the colour changes.
	 * PRE: Client thread. rgb is 0xRRGGBB. n and amount are as for burst().
	 * POST: New tinted particles are added, up to MAX_PARTICLES.
	 * RETURN: Nothing.
	 * THROWS: NullPointerException if kind is null; IllegalArgumentException if kind is RIPPLE or GLOW (those are
	 * single shapes made by single()), or as for the plain burst().
	 */
	void burst(Kind kind, double x, double y, double z, int n, double amount, int rgb)
	{
		if (Checks.notNull(kind, "kind") == Kind.RIPPLE || kind == Kind.GLOW)
		{
			throw new IllegalArgumentException("A tinted burst needs a spray kind, not " + kind);
		}
		if (stand != null)
		{
			boolean tints = kind == Kind.MOTE || kind == Kind.GLINT || kind == Kind.MAGIC;
			stand.burst(kind, x, y, z, (int) Math.round(Checks.atLeast(n, 0, "n") * Checks.above(amount, 0, "amount")),
				tints ? rgb : HdBurst.OWN_COLOURS);
			return;
		}
		int before = live.size();
		burst(kind, x, y, z, n, amount);
		for (int i = before; i < live.size(); i++)
		{
			Particle p = live.get(i);
			p.rgb = rgb;
			p.tinted = true;
		}
	}

	/**
	 * WHAT: Throws a handful of particles out from one spot, like chips flying off a tree when your axe hits it.
	 * FUNCTION: The count is n times amount. Each kind has its own five settings, and each is a range rather than
	 * one number, so no two particles look the same ("90 + random * 120" means anything from 90 to 210):
	 * 1. speed: how fast it flies outward.
	 * 2. up: how fast it shoots upward.
	 * 3. gravity: how hard it's pulled back down (0 means it floats, like dust).
	 * 4. life: how many seconds you see it.
	 * 5. size: how big it's drawn.
	 * WHY: One call per chop or hammer strike gives a natural-looking spray, and every kind's tuning lives here.
	 * PRE: Client thread. n is the count at Normal; amount is the Effect amount (0.5 Subtle, 1 Normal, 1.8 Lots).
	 * POST: New particles are added, up to MAX_PARTICLES.
	 * RETURN: Nothing.
	 * THROWS: NullPointerException if kind is null; IllegalArgumentException if n is negative or amount is not above 0.
	 */
	void burst(Kind kind, double x, double y, double z, int n, double amount)
	{
		Checks.notNull(kind, "kind");
		Checks.atLeast(n, 0, "n");
		Checks.above(amount, 0, "amount");
		int count = (int) Math.round(n * amount);
		if (stand != null)
		{
			stand.burst(kind, x, y, z, count, HdBurst.OWN_COLOURS);
			return;
		}
		for (int i = 0; i < count && live.size() < MAX_PARTICLES; i++)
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
					// Wood splinters: fly out, pop up, drop fast.
					speed = 90 + random.nextDouble() * 120;
					up = 140 + random.nextDouble() * 120;
					gravity = 620;
					life = 0.9 + random.nextDouble() * 0.5;
					size = 3f;
					break;
				case SPARK:
					// Fast, wide and gone in a blink.
					speed = 110 + random.nextDouble() * 160;
					up = 120 + random.nextDouble() * 200;
					gravity = 520;
					life = 0.35 + random.nextDouble() * 0.35;
					size = 1.6f;
					break;
				case DUST:
					// A slow cloud that floats outward.
					speed = 20 + random.nextDouble() * 40;
					up = 30 + random.nextDouble() * 40;
					gravity = 0;
					life = 0.8 + random.nextDouble() * 0.5;
					size = 9f;
					break;
				case DROPLET:
					// Splashed water: thrown high, falls fast.
					speed = 40 + random.nextDouble() * 80;
					up = 180 + random.nextDouble() * 120;
					gravity = 700;
					life = 0.6 + random.nextDouble() * 0.3;
					size = 2f;
					break;
				case EMBER:
					// Floats up gently off the fire.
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
					// Pops up and drifts down softly.
					speed = 30 + random.nextDouble() * 50;
					up = 70 + random.nextDouble() * 80;
					gravity = 160;
					life = 0.5 + random.nextDouble() * 0.4;
					size = 3f;
					break;
				case LEAF:
					// Tossed up, falls and spins.
					speed = 40 + random.nextDouble() * 50;
					up = 80 + random.nextDouble() * 60;
					gravity = 380;
					life = 1.0 + random.nextDouble() * 0.4;
					size = 3f;
					break;
				case MOTE:
					// Soft light drifting slowly up: Prayer, and tinted for stars, Forestry, Mixology and pets.
					speed = 6 + random.nextDouble() * 12;
					up = 40 + random.nextDouble() * 35;
					gravity = 0;
					life = 1.4 + random.nextDouble() * 0.8;
					size = 3f;
					break;
				case MAGIC:
					// A quick flash outwards: green for alching and other spells, tinted for the ritual and imbuing.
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
					// Earth flung up out of the patch.
					speed = 50 + random.nextDouble() * 60;
					up = 120 + random.nextDouble() * 80;
					gravity = 620;
					life = 0.7 + random.nextDouble() * 0.3;
					size = 2.5f;
					break;
				case STEAM:
					// Soft white puffs rising: off hot food, out of the Mixology machines, and more.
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
					// Shavings and anything else: a gentle toss.
					speed = 20 + random.nextDouble() * 30;
					up = 20 + random.nextDouble() * 30;
					gravity = 300;
					life = 1.0 + random.nextDouble() * 0.5;
					size = 3f;
					break;
			}
			// Point the sideways speed in the chosen direction and add a little random spin.
			live.add(new Particle(kind, x, y, z, Math.cos(angle) * speed, Math.sin(angle) * speed, up, gravity, life,
				(random.nextDouble() - 0.5) * SPIN_RANGE, size));
		}
	}
}
