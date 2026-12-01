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
 * WHAT: The particle system: every small, short-lived speck the plugin draws in the world. That means wood chips,
 * sparks, dust, splash droplets, embers, shavings, potion bubbles, glints, leaves, soil, stones, steam and smoke,
 * plus single rings (ripples) and flashes of light (glows). A particle is not a game model. It is just a point
 * with a speed, a size and a lifetime, which the overlay paints as a small shape every frame.
 * Here is the life of one particle, from start to finish:
 *   1. An effect asks for it. burst() sprays several at once from a point (a chop, a hammer strike, a catch);
 *      single() places one still shape (a ripple on the water, a glow at the altar).
 *   2. Every frame, update() moves it a little by its speed, lets gravity pull it down, and adds to its age.
 *   3. Every frame, the overlay draws it in the style of its kind, fading it in and out by how old it is.
 *   4. When its age reaches its lifetime, update() removes it. Nothing has to clean up after it.
 * WHY: Props (real 3D item models) are lovely but heavy, so they are saved for the items themselves. Particles are
 * the cheap, lively part of every effect: the spray that makes a hit feel like a hit. Moving them by real seconds,
 * not by frames, keeps them smooth and the same speed whether you run at 30 or 144 frames per second. Keeping the
 * maths here, apart from the drawing, means it can be tested without a game client.
 * PRE: Units used everywhere in this class:
 *   1. x and y are the game's local units across the ground. One tile is 128 units, so a speed of 128 moves a
 *      particle one tile per second.
 *   2. z is the height above the ground in the same units. 0 is the ground; about 200 is head height.
 *   3. Speeds are units per second, gravity is units per second per second, and time is in seconds.
 * Only the client thread touches particles (game events add them and the overlay draws them, both on that
 * thread), so there is no locking.
 * POST: Particles age every frame and are removed when their life ends.
 * RETURN: Not applicable.
 * THROWS: Nothing.
 */
final class Particles
{
	/**
	 * WHAT: The most particles that can be alive at once: 400.
	 * WHY: A hard safety limit. Fast activities, Lots of effects, a rare moment and a level-up can all stack up
	 * at once, and without a cap that could mean thousands of shapes to draw and a stutter. 400 is far more than
	 * any normal moment needs, so in practice it is only ever reached in a big pile-up. burst() and single()
	 * quietly stop adding once it is full.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	static final int MAX = 400;

	/**
	 * WHAT: Every kind of particle. The kind decides two things: how it flies (its numbers in burst()) and how it
	 * looks (its drawing in EffectsOverlay). They fall into three families:
	 *   1. Heavy things that fly out and fall back down: CHIP, STONE, SOIL, DROPLET, LEAF, SPARK, GLINT and MAGIC.
	 *   2. Light things that float or rise, with no gravity at all: DUST, EMBER, BUBBLE, MOTE, STEAM and SMOKE.
	 *   3. Still shapes that grow and fade in one place, made by single(): RIPPLE and GLOW.
	 * FALLING_LEAF is in between (very weak gravity, so it drifts down slowly), and SHAVING uses the default
	 * numbers at the bottom of burst().
	 * WHY: One list of kinds lets every effect in the plugin describe itself in a word, such as "a burst of
	 * SPARK", instead of spelling out speeds and colours each time.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	enum Kind
	{
		// Woodcutting and building: small brown splinters that spin as they fly and fall.
		CHIP,
		// Mining, smithing and fires: bright, fast streaks that burn out quickly.
		SPARK,
		// Mining, landings and hand-ins: soft clouds that drift and spread, with no gravity.
		DUST,
		// Fishing and sailing: water drops thrown high that fall back fast.
		DROPLET,
		// Fires and furnaces: glowing specks that float gently upward and pulse.
		EMBER,
		// Fletching: curls of wood that drift down (uses the default numbers in burst()).
		SHAVING,
		// Herblore: little rings that rise slowly out of a potion and vanish.
		BUBBLE,
		// Gems, runes, loot and rare moments: four-pointed twinkles that pop up and fall softly.
		GLINT,
		// Herbs, harvests and the falling tree: green leaves tossed up that fall and spin.
		LEAF,
		// Prayer and level-ups: soft points of light that rise slowly and breathe.
		MOTE,
		// Alching and spells: a quick green flash flung outward.
		MAGIC,
		// Farming: dark clumps of earth thrown up out of the patch.
		SOIL,
		// Mining and the crumbling rock: grey rock chips, heavier than wood chips.
		STONE,
		// The canopy: leaves shaken loose that sway as they drift slowly to the ground.
		FALLING_LEAF,
		// A flat ring that spreads across the ground or water (made by single()).
		RIPPLE,
		// A flash of coloured light that swells and fades (made by single()).
		GLOW,
		// Cooking: soft white puffs that rise and swell off hot food.
		STEAM,
		// Burnt food and the imp: dark puffs that rise slowly and spread wide.
		SMOKE
	}

	/**
	 * WHAT: One particle. It holds what kind it is, where it is, how fast it is moving, how strongly gravity
	 * pulls it, how long it lives, how old it is, how fast it spins, how big it is and, for ripples and glows,
	 * its colour.
	 * WHY: Plain fields with no getters keep the per-frame update as fast as possible, because hundreds of these
	 * can be alive at once and every one is touched every frame. The fields that never change after it is made
	 * (kind, gravity, life, spin, size) are final, so nothing can change them by mistake.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	static final class Particle
	{
		/** What it is, which decides how the overlay draws it. */
		final Kind kind;
		/** Where it is across the ground (local units). */
		double x;
		/** Where it is across the ground the other way (local units). */
		double y;
		/** How high it is above the ground (local units; 0 is the ground). */
		double z;
		/** Its speed across the ground on the x axis, in units per second. It only changes when it lands. */
		double vx;
		/** Its speed across the ground on the y axis, in units per second. It only changes when it lands. */
		double vy;
		/** Its upward speed, in units per second. Gravity takes some away every frame, so it slows, stops, then falls. */
		double vz;
		/** How hard it is pulled down, in units per second per second. 0 means it floats and never falls. */
		final double gravity;
		/** How long it lives, in seconds. */
		final double life;
		/** How long it has been alive so far, in seconds. It is removed when this reaches life. */
		double age;
		/** The colour of a ripple or glow, as 0xRRGGBB. Other kinds have their colour built into their drawing. */
		int rgb;
		/** How fast it turns, in radians per second (positive or negative). Chips, leaves and stones use it. */
		final double spin;
		/** How big it is drawn. For sprays it is pixels; for ripples and glows it is the radius in local units. */
		final float size;

		/**
		 * WHAT: Makes a particle with everything it needs to fly on its own, starting at age 0.
		 * WHY: burst() and single() work out these numbers once; after that the particle moves and fades by
		 * itself, with nothing else needing to look after it.
		 * PRE: life is more than 0, in seconds. Speeds are in local units per second; gravity is in units per
		 * second per second (0 for floating kinds).
		 * POST: A new particle exists, aged 0. It isn't drawn or moved until it is added to the live list.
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
		 * WHAT: How far through its life the particle is, from 0 (just born) to 1 (about to vanish). For
		 * example, a 2 second ember that is 0.5 seconds old is at 0.25.
		 * WHY: The overlay uses this one number for all of a particle's changes over time: fading in at the
		 * start, fading out over the last third, dust clouds swelling, embers pulsing and ripples spreading.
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

	// Every particle alive right now, oldest first. update() removes them as they die.
	private final List<Particle> live = new ArrayList<>();
	// The dice for each burst: which way each particle flies and how fast, within its kind's range.
	private final Random random;

	/**
	 * WHAT: Makes an empty particle system with its own random number generator.
	 * WHY: The overlay makes one for the whole plugin. Passing a fixed seed makes the randomness repeatable: in a
	 * test, the same burst always sprays the same way, so the test can check exact results. In the game the
	 * pattern is still varied, because every burst draws new numbers from the same generator.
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
	 * WHY: The overlay walks this list every frame to draw each one, and the tests look at it to check what an
	 * effect added.
	 * PRE: Client thread.
	 * POST: Nothing changes.
	 * RETURN: the live list itself, not a copy (copying hundreds of particles every frame would be wasteful), so
	 * callers must only read it
	 * THROWS: Nothing.
	 */
	List<Particle> getLive()
	{
		return live;
	}

	/**
	 * WHAT: Moves every particle on by dt seconds, and removes the ones whose life is over. This is a simple
	 * physics step: speed changes position, and gravity changes upward speed.
	 *   1. Cap the step at a tenth of a second. If the client was minimised or froze for a moment, dt could be
	 *      several seconds, and one huge step would fling every particle far away or straight through the ground.
	 *   2. Add the step to each particle's age. If it has lived its full life, remove it and move on.
	 *   3. Take gravity away from its upward speed. A spark thrown up at 200 with gravity 520 slows, stops after
	 *      about 0.4 seconds, then falls faster and faster.
	 *   4. Move it by its speed in all three directions.
	 *   5. If a falling particle has gone below the ground, put it back on the ground, stop it falling, and cut
	 *      its sideways speed by 40%, so chips and stones skid a little and come to rest instead of bouncing
	 *      forever or sinking. Floating kinds (gravity 0) skip this, because they only ever rise.
	 * WHY: Called once per frame by the overlay, just before drawing. Using real elapsed time instead of counting
	 * frames means a burst takes the same time and goes the same distance at any frame rate.
	 * PRE: Client thread. dt is the seconds since the last frame, 0 or more.
	 * POST: Every live particle is older and in its new place, and the ones that ran out of life are gone.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void update(double dt)
	{
		// Never more than a tenth of a second at once (see step 1 above).
		double step = Math.min(dt, 0.1);
		Iterator<Particle> it = live.iterator();
		while (it.hasNext())
		{
			Particle p = it.next();
			p.age += step;
			if (p.age >= p.life)
			{
				// Its time is up. Removing through the iterator is safe while walking the list.
				it.remove();
				continue;
			}
			// Gravity first, then move: the usual simple step that keeps arcs smooth.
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
	 * WHAT: Removes every particle at once, mid-flight or not.
	 * WHY: Used when you log out, hop worlds, load a new area or turn effects off. Particle positions only make
	 * sense for the area that was loaded, so leftovers would otherwise appear in the wrong place.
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
	 * WHAT: Whether ripple rings may be added. It mirrors the "Ground rings" setting, and the plugin copies the
	 * setting into it every game tick.
	 * WHY: Issue #12: some players don't like the circles. Checking this in one place, inside single(), means
	 * every ring in the plugin (splashes, landings, level-ups, rare moments, falling trees) obeys the setting
	 * without each effect having to check it. Every other kind still plays as normal. It is volatile because
	 * the setting can change from another thread.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	volatile boolean rings = true;

	/**
	 * WHAT: Adds one still particle with its own colour and size: a ripple ring or a flash of glow. It doesn't
	 * move. It grows, fades and vanishes where it was placed.
	 * WHY: A ring spreading on the water, or a flash of light at a fire, altar or anvil, is one shape rather than
	 * a spray of many. So it gets no speed and no gravity, just a place, a colour, a size and a lifetime. Ripples
	 * are skipped entirely while ground rings are off.
	 * PRE: Client thread. (x, y, z) is where it sits. rgb is its colour as 0xRRGGBB. size is the radius it grows
	 * to, in local units (128 is one tile). life is how long it lasts, in seconds.
	 * POST: One particle is added, unless the limit is reached or it is a ripple while ground rings are off.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void single(Kind kind, double x, double y, double z, int rgb, float size, double life)
	{
		if (live.size() >= MAX || (kind == Kind.RIPPLE && !rings))
		{
			return;
		}
		// No speed, no gravity and no spin: it stays exactly where it was put.
		Particle p = new Particle(kind, x, y, z, 0, 0, 0, 0, life, 0, size);
		p.rgb = rgb;
		live.add(p);
	}

	/**
	 * WHAT: A burst of particles of one kind from a point, spraying up and outward in every direction.
	 *   1. Work out how many: n at Normal, multiplied by the "Effect amount" setting (0.5 for Subtle, 1 for
	 *      Normal, 1.8 for Lots), rounded.
	 *   2. For each one, pick a random direction around the point, a full circle across the ground.
	 *   3. Look up how its kind behaves. Each kind has a range for its sideways speed, its upward speed and its
	 *      lifetime, plus a fixed gravity and size. A random number picks a value inside each range, so no two
	 *      particles in a burst are exactly alike.
	 *   4. Split the sideways speed along the chosen direction (cos for x, sin for y), give it a small random
	 *      spin, and add it to the live list.
	 *   5. Stop early if the hard cap is reached.
	 * How the numbers shape the feel, roughly:
	 *   1. Sideways speed times life decides how far it spreads. Dust (20 to 60 for about a second) stays in a
	 *      small cloud; sparks (110 to 270 for under a second) reach up to about a tile and a half.
	 *   2. Upward speed against gravity decides how high it goes: the peak height is about up squared divided by
	 *      twice the gravity. Chips (about 200 up, gravity 620) rise about 30 units before falling.
	 *   3. Gravity 0 means it floats on its upward speed alone, like dust, steam and embers.
	 *   4. Life decides how long you see it: sparks under a second, falling leaves over two seconds.
	 * WHY: One call per chop, hit, catch or hammer strike gives a lively, natural spray without the caller having
	 * to describe every particle. All the tuning for every kind lives here, in one place.
	 * PRE: Client thread. n is how many at Normal; amount is the setting's multiplier. (x, y, z) is where the
	 * burst starts, usually the point of contact: the trunk, the rock face, the anvil top.
	 * POST: New particles are added, up to MAX.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void burst(Kind kind, double x, double y, double z, int n, double amount)
	{
		int count = (int) Math.round(n * amount);
		for (int i = 0; i < count && live.size() < MAX; i++)
		{
			// Which way across the ground this one flies, anywhere in a full circle.
			double angle = random.nextDouble() * Math.PI * 2;
			// Filled in per kind below: sideways speed, upward speed, gravity, lifetime and size.
			double speed;
			double up;
			double gravity;
			double life;
			float size;
			switch (kind)
			{
				case CHIP:
					// Splinters fly well clear of the trunk, pop up and drop quickly, lasting about a second.
					speed = 90 + random.nextDouble() * 120;
					up = 140 + random.nextDouble() * 120;
					gravity = 620;
					life = 0.9 + random.nextDouble() * 0.5;
					size = 3f;
					break;
				case SPARK:
					// The fastest and widest spray, gone in under a second, like real sparks burning out.
					speed = 110 + random.nextDouble() * 160;
					up = 120 + random.nextDouble() * 200;
					gravity = 520;
					life = 0.35 + random.nextDouble() * 0.35;
					size = 1.6f;
					break;
				case DUST:
					// Slow, wide and weightless: a cloud that rolls outward and thins away.
					speed = 20 + random.nextDouble() * 40;
					up = 30 + random.nextDouble() * 40;
					gravity = 0;
					life = 0.8 + random.nextDouble() * 0.5;
					size = 9f;
					break;
				case DROPLET:
					// Thrown high (the strongest upward push) and pulled back hard, like splashed water.
					speed = 40 + random.nextDouble() * 80;
					up = 180 + random.nextDouble() * 120;
					gravity = 700;
					life = 0.6 + random.nextDouble() * 0.3;
					size = 2f;
					break;
				case EMBER:
					// Barely moves sideways and floats up on the heat, lasting up to two seconds.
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
					// Pops up and drifts back down gently (light gravity), twinkling as it goes.
					speed = 30 + random.nextDouble() * 50;
					up = 70 + random.nextDouble() * 80;
					gravity = 160;
					life = 0.5 + random.nextDouble() * 0.4;
					size = 3f;
					break;
				case LEAF:
					// Tossed up a little and falls at a middling pace, spinning, about a second.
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
					// Earth flung up out of the patch that falls right back, like the chips but a bit shorter.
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
					// Everything else (shavings): a gentle toss that floats down over a second or so.
					speed = 20 + random.nextDouble() * 30;
					up = 20 + random.nextDouble() * 30;
					gravity = 300;
					life = 1.0 + random.nextDouble() * 0.5;
					size = 3f;
					break;
			}
			// Split the sideways speed along the chosen direction, and give it a random spin of up to 7 radians a
			// second either way, so chips and leaves tumble in different directions.
			live.add(new Particle(kind, x, y, z, Math.cos(angle) * speed, Math.sin(angle) * speed, up, gravity, life,
				(random.nextDouble() - 0.5) * 14, size));
		}
	}
}
