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
import com.immersiveskilling.kit.hd.HdEffects;
import com.immersiveskilling.kit.hd.HdKind;
import com.immersiveskilling.kit.hd.HdRecipes;
import com.immersiveskilling.kit.particles.Particle;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * WHAT: The moment a rare find lands, in the HD look.
 * FUNCTION: Each kind has its own list of bursts, longer and bigger the rarer it is. Crystal shards and starlight also
 * circle the item, and a star falls out of the sky for the rarest one.
 * WHY: You should know which one you got before you've read a word.
 * PRE: Client thread.
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: Nothing of its own.
 */
final class RareMoments
{
	/** How long before the item lands the star starts to fall. */
	static final double COMET_SECONDS = 0.5;
	/** Where it starts, from where the item lands: east ... */
	private static final double COMET_EAST = 230;
	/** ... north ... */
	private static final double COMET_NORTH = -90;
	/** ... and up. */
	private static final double COMET_UP = 330;
	/** Its size. */
	private static final double COMET_SIZE = 5;
	/** How long its tail is. */
	private static final int COMET_SPOTS = 16;
	/** Its colour. */
	private static final int COMET_RGB = 0xE4EEFF;
	/** How long something that circles takes to swing out, as a share of its life. */
	private static final double SWING_OUT_SHARE = 0.25;
	/** The colour of the glint a shard ends in. */
	private static final int SHARD_GLINT_RGB = 0xE8FFFA;
	/** How long before its end that glint shows, in seconds. */
	private static final double SHARD_GLINT_BEFORE = 0.05;
	/** The glint a shard ends in. */
	private static final HdBurst SHARD_GLINT = new HdBurst(HdKind.GLINT, 1).lasts(0.35, 0.45).sized(9, 11)
		.tumbles(1, 0);

	/** How many shards circle a crystal find ... */
	private static final int SHARD_COUNT = 9;
	/** ... how fast they go round, in radians a second ... */
	private static final double SHARD_RATE = 1.1;
	/** ... how far out ... */
	private static final double SHARD_REACH = 46;
	/** ... how high the lowest ones climb ... */
	private static final double SHARD_CLIMB = 42;
	/** ... at how many heights ... */
	private static final int SHARD_HEIGHTS = 3;
	/** ... this far apart ... */
	private static final double SHARD_HEIGHT_STEP = 13;
	/** ... and how long after the one before it each sets off. */
	private static final double SHARD_GAP = 0.05;
	/** How many lights circle a celestial find ... */
	private static final int LIGHT_COUNT = 10;
	/** ... how fast ... */
	private static final double LIGHT_RATE = 3;
	/** ... how far out the nearest ones are ... */
	private static final double LIGHT_REACH = 48;
	/** ... and how much further the others ... */
	private static final double LIGHT_REACH_STEP = 12;
	/** ... the lowest they climb ... */
	private static final double LIGHT_CLIMB_LOW = 45;
	/** ... the highest ... */
	private static final double LIGHT_CLIMB_HIGH = 80;
	/** ... and how long after the one before it each sets off. */
	private static final double LIGHT_GAP = 0.07;
	/** How wide a ring starts. */
	private static final double RING_START = 12;

	/** Every kind's bursts. */
	private static final Map<RareTier, List<HdBurst>> MOMENTS = new EnumMap<>(RareTier.class);
	/** What circles a crystal find. */
	private static final HdBurst SHARDS = new HdBurst(HdKind.CHIP, 1).lasts(1.9, 1.9).sized(13, 18).tumbles(3, 5)
		.coloured(0x57D8CC, 0x8FF0E4, 0x48C0D0).cut(HdBurst.Cut.SHARD);
	/** What circles a celestial one. */
	private static final HdBurst STARLIGHT = new HdBurst(HdKind.MOTE, 1).lasts(1.6, 2.2).sized(2, 2).trails(11, 0)
		.coloured(0xDCE8FF, 0x9DBBFF, 0xBFA8FF);

	static
	{
		add(RareTier.SILVER, flash(24, 0.4, 0.7, 0xE4EEF8), ring(84, 0.9, 0.5, 0, 0xD6E2EE),
			glints(9, 36, 40, 0.6, 0xF4F8FF));
		add(RareTier.GOLDEN, flash(34, 0.55, 0.85, 0xFFD84A), pillar(100, 13, 0.9, 0xFFC83A),
			ring(105, 1.1, 0.7, 0, 0xFFD84A), ring(80, 1, 0.5, 0.15, 0xFFE89A), glints(18, 46, 60, 0.9, 0xFFF0C0),
			new HdBurst(HdKind.MOTE, 7).flies(14, 14, 30, 60).falls(0, 0.6).lasts(1, 1.6).sized(1.7, 1.7)
				.around(14, 1).trails(7, 0).coloured(0xFFD25A));
		add(RareTier.CRYSTAL, flash(34, 0.6, 0.85, 0x8FF4E6), ring(110, 1.2, 0.7, 0, 0x8FF4E6),
			ring(90, 1.1, 0.5, 0.2, 0xD8FFF8), glints(12, 50, 70, 1.8, 0xE4FFFA));
		add(RareTier.MOLTEN, flash(44, 0.7, 0.95, 0xFF8A2A), ring(120, 1, 0.7, 0, 0xFF8A3A),
			new HdBurst(HdKind.SPARK, 16).flies(40, 150, 140, 320).falls(620, 0.6).lasts(0.6, 1).sized(1.9, 1.9)
				.coloured(0xFFF6DA).cools(HdRecipes.FORGE_RAMP),
			new HdBurst(HdKind.EMBER, 26).flies(0, 30, 90, 190).falls(10, 0.5).lasts(1.1, 2).sized(1.7, 1.7)
				.around(22, 1).timed(0, 1.3).trails(9, 19).coloured(0xFFA040, 0xFF7A2A, 0xFFC860),
			new HdBurst(HdKind.SMOKE, 4).flies(0, 6, 30, 50).falls(0, 0.3).lasts(1.3, 1.9).around(12, 20)
				.timed(0.2, 0.8).grows(8, 30, 0.2).thin(0.2, 0.4).coloured(0x4A4038),
			new HdBurst(HdKind.HAZE, 5).flies(0, 0, 20, 20).lasts(1.5, 1.5).around(20, 10).timed(0, 1.5).sways(0, 5)
				.stands(60, 2.4).grows(0, 0, 0.26).coloured(0xFFE0B8));
		add(RareTier.CELESTIAL, flash(58, 0.9, 1, 0xBFD4FF), pillar(170, 18, 1.5, 0x8FB0FF),
			ring(140, 1.3, 0.75, 0, 0xDCE8FF), ring(118, 1.3, 0.6, 0.16, 0x9DBBFF),
			ring(96, 1.3, 0.45, 0.34, 0x7088E8),
			new HdBurst(HdKind.GLINT, 16).lasts(1.1, 1.8).sized(5, 10).around(86, 130).tumbles(0.4, 0)
				.timed(0.25, 1.44).coloured(0xF0F5FF));
	}

	/**
	 * WHAT: Something that circles a find and climbs.
	 * FUNCTION: Holds the bit and its path.
	 * WHY: The kit has no path like it, so the plugin moves these itself.
	 * PRE: None.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	private static final class Circler
	{
		/** The bit. */
		private final Particle<HdKind> bit;
		/** The middle it circles, {x, y, z}. */
		private final double[] middle;
		/** Where on the circle it starts, in radians. */
		private final double start;
		/** How fast it goes round, in radians a second. */
		private final double rate;
		/** How far out it gets. */
		private final double reach;
		/** How high it climbs. */
		private final double climb;
		/** True for a shard, which ends in a glint. */
		private final boolean shard;
		/** Whether it already did. */
		private boolean ended;

		/**
		 * WHAT: Sets one going.
		 * FUNCTION: Stores its path: {start, rate, reach, climb}.
		 * WHY: As the class.
		 * PRE: Nothing is null.
		 * POST: It moves on the next update().
		 * RETURN: Nothing (a constructor).
		 * THROWS: Nothing.
		 */
		private Circler(Particle<HdKind> bit, double[] middle, double[] path, boolean shard)
		{
			this.bit = bit;
			this.middle = middle;
			int next = 0;
			this.start = path[next++];
			this.rate = path[next++];
			this.reach = path[next++];
			this.climb = path[next];
			this.shard = shard;
		}
	}

	/** The kit's effects. */
	private final HdEffects effects;
	/** Everything that's circling now. */
	private final List<Circler> circling = new ArrayList<>();

	/**
	 * WHAT: Plays moments through these effects.
	 * FUNCTION: Stores them.
	 * WHY: See RareMoments.
	 * PRE: effects isn't null.
	 * POST: It's ready.
	 * RETURN: Nothing (a constructor).
	 * THROWS: NullPointerException if effects is null.
	 */
	RareMoments(HdEffects effects)
	{
		this.effects = Checks.notNull(effects, "effects");
	}

	/**
	 * WHAT: Sets a kind's bursts.
	 * FUNCTION: Puts them in the table.
	 * WHY: It keeps the table above short.
	 * PRE: None of them is null.
	 * POST: They're set.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private static void add(RareTier tier, HdBurst... bursts)
	{
		MOMENTS.put(tier, List.of(bursts));
	}

	/**
	 * WHAT: A flash of light.
	 * FUNCTION: Fills in the burst.
	 * WHY: Every moment starts with one.
	 * PRE: Everything is above 0.
	 * POST: Nothing changes.
	 * RETURN: a new burst
	 * THROWS: Nothing.
	 */
	private static HdBurst flash(double size, double seconds, double alpha, int rgb)
	{
		return new HdBurst(HdKind.FLASH, 1).lasts(seconds, seconds).sized(size, size).grows(0, 0, alpha)
			.coloured(rgb);
	}

	/**
	 * WHAT: A ring that spreads.
	 * FUNCTION: Fills in the burst.
	 * WHY: It shows from far away.
	 * PRE: Everything is above 0, but the wait may be 0.
	 * POST: Nothing changes.
	 * RETURN: a new burst
	 * THROWS: Nothing.
	 */
	private static HdBurst ring(double radius, double seconds, double alpha, double wait, int rgb)
	{
		return new HdBurst(HdKind.RING, 1).lasts(seconds, seconds).grows(RING_START, radius, alpha).timed(wait, 0)
			.coloured(rgb);
	}

	/**
	 * WHAT: A beam of light.
	 * FUNCTION: Fills in the burst.
	 * WHY: Only gold and the rarest kind have one.
	 * PRE: Everything is above 0.
	 * POST: Nothing changes.
	 * RETURN: a new burst
	 * THROWS: Nothing.
	 */
	private static HdBurst pillar(double height, double breadth, double seconds, int rgb)
	{
		return new HdBurst(HdKind.PILLAR, 1).lasts(seconds, seconds).stands(height, breadth).coloured(rgb);
	}

	/**
	 * WHAT: Sparkles all around.
	 * FUNCTION: Fills in the burst.
	 * WHY: Every kind but the hot one has them.
	 * PRE: Everything is above 0.
	 * POST: Nothing changes.
	 * RETURN: a new burst
	 * THROWS: Nothing.
	 */
	private static HdBurst glints(int count, double wide, double high, double over, int rgb)
	{
		return new HdBurst(HdKind.GLINT, count).lasts(0.45, 0.8).sized(5, 9).around(wide, high).tumbles(1, 0)
			.timed(0, over).coloured(rgb);
	}

	/**
	 * WHAT: The bursts of a kind.
	 * FUNCTION: Looks them up.
	 * WHY: The tests check that every kind has its own.
	 * PRE: tier isn't null.
	 * POST: Nothing changes.
	 * RETURN: the list
	 * THROWS: Nothing.
	 */
	static List<HdBurst> burstsFor(RareTier tier)
	{
		return MOMENTS.get(tier);
	}

	/**
	 * WHAT: Has a star fall to where the item will land.
	 * FUNCTION: One bright mote with a long tail, in a straight line.
	 * WHY: The rarest find gets its own entrance.
	 * PRE: Called COMET_SECONDS before the landing. at is where that is.
	 * POST: The star is falling.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void comet(double[] at)
	{
		Particle<HdKind> star = effects.add(HdKind.MOTE, at[0] + COMET_EAST, at[1] + COMET_NORTH, at[2] + COMET_UP,
			-COMET_EAST / COMET_SECONDS, -COMET_NORTH / COMET_SECONDS, -COMET_UP / COMET_SECONDS, 0, COMET_SECONDS,
			COMET_RGB, COMET_SIZE);
		HdEffects.remember(star, COMET_SPOTS);
	}

	/**
	 * WHAT: Plays a kind's moment.
	 * FUNCTION: Plays its bursts, and sends its shards or its starlight round the item.
	 * WHY: See RareMoments.
	 * PRE: tier isn't null. at is where the item is. amount is above 0.
	 * POST: It's playing.
	 * RETURN: Nothing.
	 * THROWS: NullPointerException if tier is null.
	 */
	void play(RareTier tier, double[] at, double amount)
	{
		for (HdBurst each : MOMENTS.get(Checks.notNull(tier, "tier")))
		{
			// Rings lie on the ground, and light comes off the item.
			each.play(effects, at[0], at[1], each.isRing() ? 0 : at[2], amount, HdBurst.OWN_COLOURS);
		}
		if (tier == RareTier.CRYSTAL)
		{
			for (int i = 0; i < SHARD_COUNT; i++)
			{
				circle(SHARDS, at, i * 2 * Math.PI / SHARD_COUNT, SHARD_RATE, SHARD_REACH,
					SHARD_CLIMB + i % SHARD_HEIGHTS * SHARD_HEIGHT_STEP, i * SHARD_GAP);
			}
		}
		else if (tier == RareTier.CELESTIAL)
		{
			for (int i = 0; i < LIGHT_COUNT; i++)
			{
				circle(STARLIGHT, at, i * 2 * Math.PI / LIGHT_COUNT, LIGHT_RATE, LIGHT_REACH + i % 2 * LIGHT_REACH_STEP,
					effects.between(LIGHT_CLIMB_LOW, LIGHT_CLIMB_HIGH), i * LIGHT_GAP);
			}
		}
	}

	/**
	 * WHAT: Sends one bit round a find.
	 * FUNCTION: Makes it when its turn comes.
	 * WHY: They set off one after another.
	 * PRE: As Circler.
	 * POST: It's circling, or waiting to.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void circle(HdBurst what, double[] at, double start, double rate, double reach, double climb, double wait)
	{
		effects.later(wait, () ->
		{
			Particle<HdKind> bit = what.make(effects, at[0], at[1], at[2], HdBurst.OWN_COLOURS);
			if (bit != null)
			{
				circling.add(new Circler(bit, at, Spots.of(start, rate, reach, climb), what == SHARDS));
			}
		});
	}

	/**
	 * WHAT: Moves everything that circles.
	 * FUNCTION: Swings each one out, round and up. A shard ends in a glint.
	 * WHY: See Circler.
	 * PRE: Called once a frame, after the effects' own update().
	 * POST: Those that have ended are dropped.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void update()
	{
		for (Circler each : new ArrayList<>(circling))
		{
			Particle<HdKind> bit = each.bit;
			double done = bit.progress();
			double out = each.reach * Motion.easeOut(Motion.clamp(done / SWING_OUT_SHARE));
			double angle = each.start + each.rate * bit.age;
			bit.x = each.middle[0] + Math.cos(angle) * out;
			bit.y = each.middle[1] + Math.sin(angle) * out;
			bit.z = each.middle[2] + each.climb * Motion.easeOut(done);
			if (each.shard && !each.ended && bit.life - bit.age <= SHARD_GLINT_BEFORE)
			{
				each.ended = true;
				SHARD_GLINT.play(effects, bit.x, bit.y, bit.z, 1, SHARD_GLINT_RGB);
			}
			if (bit.age >= bit.life)
			{
				circling.remove(each);
			}
		}
	}

	/**
	 * WHAT: Stops everything that circles.
	 * FUNCTION: Forgets it.
	 * WHY: For when the effects themselves are cleared.
	 * PRE: None.
	 * POST: Nothing circles.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void clear()
	{
		circling.clear();
	}
}
