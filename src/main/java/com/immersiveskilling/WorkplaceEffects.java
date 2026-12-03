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

import java.util.Objects;

/**
 * WHAT: The particle effects for Shooting Stars, Forestry events, Volcanic Mine, Zalcano, Mastering Mixology and the
 * Hallowed Sepulchre.
 * FUNCTION: Each method plays one moment at a spot in the world: a star sparkling as you mine it, shrinking a size or
 * crumbling away, and each Forestry event (roots, entlings, flowering bushes, beehives, fox traps, ritual circles,
 * the sapling, the leprechaun's rainbow). Every height, count, size, colour and lifetime is a named constant below.
 * WHY: These activities have no item flying anywhere for most of their XP, so particles are what makes them feel
 * alive. Keeping them apart from the plugin's matching logic keeps both easier to read, and keeps every number
 * named in one place.
 * PRE: Every method runs on the client thread, where particles are added.
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: Nothing.
 */
final class WorkplaceEffects
{
	// ---- Colours (0xRRGGBB) --------------------------------------------------------------------
	/** Stardust gold, for a star's glints and motes. */
	static final int STAR_GOLD = 0xFFD86A;
	/** The pale blue-white light inside a star. */
	static final int STAR_LIGHT = 0xDDEBFF;
	/** Anima green, the light of Forestry's magic bark. */
	static final int ANIMA_GREEN = 0x7CF29A;
	/** Strange pollen yellow. */
	static final int POLLEN_YELLOW = 0xFFE36B;
	/** Honey amber, for bees around a hive. */
	static final int BEE_AMBER = 0xF5B53C;
	/** Fresh leaf green, for a saved sapling blooming. */
	static final int LEAF_GREEN = 0x9BE07A;
	/** The ring of earth around a sapling or roots. */
	static final int EARTH_BROWN = 0xA08868;
	/** The colours of the leprechaun's rainbow, in order. */
	static final int[] RAINBOW = {0xFF6B6B, 0xFFB86B, 0xFFF06B, 0x7CF29A, 0x6BB8FF, 0xB98BFF};
	/** The rainbow colour in the middle of the band, for the glow under the glints. */
	static final int RAINBOW_MIDDLE = RAINBOW[RAINBOW.length >> 1];

	// ---- Heights (local units; a tile is 128) ----------------------------------------------------
	/** Ground level. */
	static final double GROUND = 0;
	/** Where your pick strikes a star. */
	static final double STAR_FACE = 60;
	/** The top of the smallest star, where light rises from. */
	static final double STAR_TOP = 70;
	/** Each size up makes a star this much taller, so light rises from its real top. */
	static final double STAR_TOP_PER_SIZE = 12;
	/** Where your axe bites into roots. */
	static final double ROOT_HEIGHT = 30;
	/** The middle of an entling or bush. */
	static final double BUSH_HEIGHT = 70;
	/** The opening of a beehive. */
	static final double HIVE_HEIGHT = 55;
	/** A fox trap on the ground. */
	static final double TRAP_HEIGHT = 15;
	/** The top of a sapling's leaves. */
	static final double SAPLING_TOP = 120;

	// ---- Counts at Normal amount ---------------------------------------------------------------
	/** Glints each time you mine a star. */
	static final int STAR_GLINTS = 6;
	/** Motes rising off a star each time you mine it. */
	static final int STAR_MOTES = 3;
	/** Stone chips when a star shrinks. */
	static final int SHRINK_STONES = 14;
	/** Glints when a star shrinks. */
	static final int SHRINK_GLINTS = 16;
	/** Stone chips when a star crumbles. */
	static final int CRUMBLE_STONES = 24;
	/** Dust puffs when a star crumbles. */
	static final int CRUMBLE_DUST = 16;
	/** Glints when a star crumbles. */
	static final int CRUMBLE_GLINTS = 28;
	/** Motes rising when a star crumbles. */
	static final int CRUMBLE_MOTES = 12;
	/** Chips off roots. */
	static final int ROOT_CHIPS = 8;
	/** Soil off roots. */
	static final int ROOT_SOIL = 5;
	/** Anima motes off plain roots. */
	static final int ROOT_MOTES = 2;
	/** Anima motes off glowing roots. */
	static final int GLOWING_ROOT_MOTES = 7;
	/** Leaves snipped off an entling. */
	static final int SNIP_LEAVES = 8;
	/** Shavings snipped off an entling. */
	static final int SNIP_SHAVINGS = 5;
	/** Glints when an entling is fully pruned. */
	static final int PRUNED_GLINTS = 12;
	/** Motes when an entling is fully pruned. */
	static final int PRUNED_MOTES = 6;
	/** Pollen motes at a bush. */
	static final int POLLEN_MOTES = 7;
	/** Pollen glints at a bush. */
	static final int POLLEN_GLINTS = 4;
	/** Bees around a hive. */
	static final int BEES = 6;
	/** Sawdust at a hive. */
	static final int HIVE_SHAVINGS = 4;
	/** Sparks when a fox trap snaps shut. */
	static final int TRAP_SPARKS = 10;
	/** Dust when a fox trap snaps shut. */
	static final int TRAP_DUST = 5;
	/** Magic sparks at a ritual circle. */
	static final int RITUAL_MAGIC = 10;
	/** Motes at a ritual circle. */
	static final int RITUAL_MOTES = 4;
	/** Soil when mulch goes into the sapling. */
	static final int FEED_SOIL = 8;
	/** Motes when mulch goes into the sapling. */
	static final int FEED_MOTES = 3;
	/** Leaves when a sapling is saved. */
	static final int BLOOM_LEAVES = 16;
	/** Falling leaves when a sapling is saved. */
	static final int BLOOM_FALLING = 12;
	/** Motes when a sapling is saved. */
	static final int BLOOM_MOTES = 12;
	/** Glints of each rainbow colour. */
	static final int RAINBOW_GLINTS = 3;
	/** Glints around a hand-in to a Forestry creature. */
	static final int HAND_IN_GLINTS = 6;
	/** Motes around a Forestry reward as it leaves its source. */
	static final int REWARD_MOTES = 4;

	// ---- Sizes (local units) and lifetimes (seconds) ---------------------------------------------
	/** A small flash of light. */
	static final float SMALL_GLOW = 50f;
	/** A medium flash of light. */
	static final float MEDIUM_GLOW = 80f;
	/** A big flash of light. */
	static final float BIG_GLOW = 130f;
	/** A short flash. */
	static final double SHORT = 0.35;
	/** A medium flash or ring. */
	static final double MEDIUM = 0.7;
	/** A long flash or ring. */
	static final double LONG = 1.2;
	/** A small ring on the ground. */
	static final float SMALL_RING = 70f;
	/** A medium ring on the ground. */
	static final float MEDIUM_RING = 130f;
	/** A big ring on the ground. */
	static final float BIG_RING = 200f;
	/** Each extra tile of size adds this much to a ring. */
	static final float RING_PER_TILE = 40f;
	/** Ambient effects play at this share of the normal amount. */
	static final double AMBIENT_SHARE = 0.5;

	private final Particles particles;

	/**
	 * WHAT: Makes the effects player.
	 * FUNCTION: It keeps the particle system that every effect adds to.
	 * WHY: Made once when the plugin starts; the particle system lives as long as the overlay.
	 * PRE: particles is the overlay's particle system.
	 * POST: The effects are ready to play.
	 * RETURN: Nothing (a constructor).
	 * THROWS: NullPointerException if particles is null, since nothing could ever play.
	 */
	WorkplaceEffects(Particles particles)
	{
		this.particles = Objects.requireNonNull(particles, "particles");
	}

	/**
	 * WHAT: Checks the Effect amount before it's used.
	 * FUNCTION: It throws unless amount is a real number above 0.
	 * WHY: A NaN or negative amount would silently play nothing, or a huge one would flood the screen; a bad value
	 * is a bug to report, and the plugin's safely() catches and logs it.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: amount, unchanged
	 * THROWS: IllegalArgumentException if amount is not a finite number above 0.
	 */
	static double checkAmount(double amount)
	{
		if (!(amount > 0) || Double.isInfinite(amount))
		{
			throw new IllegalArgumentException("Effect amount must be above 0, not " + amount);
		}
		return amount;
	}

	/**
	 * WHAT: Checks a size in tiles before it's used.
	 * FUNCTION: It throws when size is below 1.
	 * WHY: A ring sized from 0 or fewer tiles would draw nothing or invert.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: size, unchanged
	 * THROWS: IllegalArgumentException if size is below 1.
	 */
	static int checkSize(int size)
	{
		if (size < 1)
		{
			throw new IllegalArgumentException("Size must be at least 1 tile, not " + size);
		}
		return size;
	}

	/**
	 * WHAT: How wide a ring is for something of a given size.
	 * FUNCTION: base + RING_PER_TILE for every tile past the first.
	 * WHY: A 4x4 sapling deserves a bigger ring than a 1x1 one.
	 * PRE: size is 1 or more.
	 * POST: Nothing changes.
	 * RETURN: the ring's radius in local units
	 * THROWS: IllegalArgumentException if size is below 1.
	 */
	static float ringFor(float base, int size)
	{
		return base + RING_PER_TILE * (checkSize(size) - 1);
	}

	// ---- Shooting Stars ------------------------------------------------------------------------

	/**
	 * WHAT: The height of a star's top for its size.
	 * FUNCTION: STAR_TOP + STAR_TOP_PER_SIZE for every size above the smallest.
	 * WHY: A size-9 star is far taller than a size-1; light rising from one fixed height looked wrong on both.
	 * PRE: tier is from Workplaces.SMALLEST_STAR to Workplaces.BIGGEST_STAR.
	 * POST: Nothing changes.
	 * RETURN: the height in local units
	 * THROWS: IllegalArgumentException if tier is outside the star sizes.
	 */
	static double starTop(int tier)
	{
		if (tier < Workplaces.SMALLEST_STAR || tier > Workplaces.BIGGEST_STAR)
		{
			throw new IllegalArgumentException("A star's size is " + Workplaces.SMALLEST_STAR + " to " + Workplaces.BIGGEST_STAR
				+ ", not " + tier);
		}
		return STAR_TOP + STAR_TOP_PER_SIZE * (tier - Workplaces.SMALLEST_STAR);
	}

	/**
	 * WHAT: A star sparkling as you mine it.
	 * FUNCTION: Gold GLINTs burst from the face your pick hits and gold MOTEs drift up from the top.
	 * WHY: Mining a star is long and still; stardust glittering off it makes every swing feel like it's chipping
	 * light out of the rock.
	 * PRE: Client thread. (x, y) is the star's face toward you; tier is its size.
	 * POST: Particles are added.
	 * RETURN: Nothing.
	 * THROWS: IllegalArgumentException if amount is not above 0 or tier isn't a star size.
	 */
	void starSparkle(double x, double y, int tier, double amount)
	{
		double a = checkAmount(amount);
		double top = starTop(tier);
		particles.burst(Particles.Kind.GLINT, x, y, STAR_FACE, STAR_GLINTS, a, STAR_GOLD);
		particles.burst(Particles.Kind.MOTE, x, y, top, STAR_MOTES, a, STAR_GOLD);
	}

	/**
	 * WHAT: A star dropping one size.
	 * FUNCTION: STONE chips and gold GLINTs fly off, a pale GLOW flashes and a gold RIPPLE spreads on the ground.
	 * WHY: Each size down is a milestone of a star; the game only swaps the model.
	 * PRE: Client thread. (x, y) is the star's middle; size is its width in tiles; tier is the size it shrank to.
	 * POST: Particles are added.
	 * RETURN: Nothing.
	 * THROWS: IllegalArgumentException if amount is not above 0, size is below 1 or tier isn't a star size.
	 */
	void starShrink(double x, double y, int size, int tier, double amount)
	{
		double a = checkAmount(amount);
		particles.burst(Particles.Kind.STONE, x, y, STAR_FACE, SHRINK_STONES, a);
		particles.burst(Particles.Kind.GLINT, x, y, starTop(tier), SHRINK_GLINTS, a, STAR_GOLD);
		particles.single(Particles.Kind.GLOW, x, y, STAR_FACE, STAR_LIGHT, MEDIUM_GLOW, MEDIUM);
		particles.single(Particles.Kind.RIPPLE, x, y, GROUND, STAR_GOLD, ringFor(MEDIUM_RING, size), LONG);
	}

	/**
	 * WHAT: A star crumbling away once it's mined out.
	 * FUNCTION: A big burst of STONE and DUST, a shower of gold GLINTs, MOTEs rising, a bright GLOW and two
	 * RIPPLEs, one gold and one pale.
	 * WHY: The end of a star is the end of a group effort; it should feel bigger than one size down.
	 * PRE: Client thread. (x, y) is where the star was; size is its width in tiles.
	 * POST: Particles are added.
	 * RETURN: Nothing.
	 * THROWS: IllegalArgumentException if amount is not above 0 or size is below 1.
	 */
	void starCrumble(double x, double y, int size, double amount)
	{
		double a = checkAmount(amount);
		particles.burst(Particles.Kind.STONE, x, y, STAR_FACE, CRUMBLE_STONES, a);
		particles.burst(Particles.Kind.DUST, x, y, STAR_FACE, CRUMBLE_DUST, a);
		particles.burst(Particles.Kind.GLINT, x, y, starTop(Workplaces.SMALLEST_STAR), CRUMBLE_GLINTS, a, STAR_GOLD);
		particles.burst(Particles.Kind.MOTE, x, y, STAR_FACE, CRUMBLE_MOTES, a, STAR_LIGHT);
		particles.single(Particles.Kind.GLOW, x, y, STAR_FACE, STAR_LIGHT, BIG_GLOW, LONG);
		particles.single(Particles.Kind.RIPPLE, x, y, GROUND, STAR_GOLD, ringFor(MEDIUM_RING, size), LONG);
		particles.single(Particles.Kind.RIPPLE, x, y, GROUND, STAR_LIGHT, ringFor(BIG_RING, size), LONG);
	}

	// ---- Forestry ------------------------------------------------------------------------------

	/**
	 * WHAT: Chopping Rising roots.
	 * FUNCTION: CHIP and SOIL fly off the roots, with green anima MOTEs rising; glowing roots give more motes and
	 * a soft green GLOW.
	 * WHY: The roots are magic; the bark they give is anima-infused, so the chopping should show it.
	 * PRE: Client thread. (x, y) is the roots.
	 * POST: Particles are added.
	 * RETURN: Nothing.
	 * THROWS: IllegalArgumentException if amount is not above 0.
	 */
	void roots(double x, double y, boolean glowing, double amount)
	{
		double a = checkAmount(amount);
		particles.burst(Particles.Kind.CHIP, x, y, ROOT_HEIGHT, ROOT_CHIPS, a);
		particles.burst(Particles.Kind.SOIL, x, y, GROUND, ROOT_SOIL, a);
		particles.burst(Particles.Kind.MOTE, x, y, ROOT_HEIGHT, glowing ? GLOWING_ROOT_MOTES : ROOT_MOTES, a, ANIMA_GREEN);
		if (glowing)
		{
			particles.single(Particles.Kind.GLOW, x, y, ROOT_HEIGHT, ANIMA_GREEN, SMALL_GLOW, MEDIUM);
		}
	}

	/**
	 * WHAT: Pruning a Tangled Entling.
	 * FUNCTION: LEAF and SHAVING bursts snip off the entling.
	 * WHY: You're giving it a haircut; leaves and twigs should fly.
	 * PRE: Client thread. (x, y) is the entling.
	 * POST: Particles are added.
	 * RETURN: Nothing.
	 * THROWS: IllegalArgumentException if amount is not above 0.
	 */
	void entlingSnip(double x, double y, double amount)
	{
		double a = checkAmount(amount);
		particles.burst(Particles.Kind.LEAF, x, y, BUSH_HEIGHT, SNIP_LEAVES, a);
		particles.burst(Particles.Kind.SHAVING, x, y, BUSH_HEIGHT, SNIP_SHAVINGS, a);
	}

	/**
	 * WHAT: An entling fully pruned.
	 * FUNCTION: Green GLINTs and MOTEs and a green GLOW at the entling.
	 * WHY: A small happy moment when the entling is satisfied with its new look.
	 * PRE: Client thread. (x, y) is the entling.
	 * POST: Particles are added.
	 * RETURN: Nothing.
	 * THROWS: IllegalArgumentException if amount is not above 0.
	 */
	void entlingPruned(double x, double y, double amount)
	{
		double a = checkAmount(amount);
		particles.burst(Particles.Kind.GLINT, x, y, BUSH_HEIGHT, PRUNED_GLINTS, a, LEAF_GREEN);
		particles.burst(Particles.Kind.MOTE, x, y, BUSH_HEIGHT, PRUNED_MOTES, a, ANIMA_GREEN);
		particles.single(Particles.Kind.GLOW, x, y, BUSH_HEIGHT, LEAF_GREEN, MEDIUM_GLOW, MEDIUM);
	}

	/**
	 * WHAT: Tending a Flowering bush.
	 * FUNCTION: Yellow pollen MOTEs and GLINTs drift off the bush.
	 * WHY: The event is all about carrying pollen between bushes; showing it makes the matching visible.
	 * PRE: Client thread. (x, y) is the bush.
	 * POST: Particles are added.
	 * RETURN: Nothing.
	 * THROWS: IllegalArgumentException if amount is not above 0.
	 */
	void pollen(double x, double y, double amount)
	{
		double a = checkAmount(amount);
		particles.burst(Particles.Kind.MOTE, x, y, BUSH_HEIGHT, POLLEN_MOTES, a, POLLEN_YELLOW);
		particles.burst(Particles.Kind.GLINT, x, y, BUSH_HEIGHT, POLLEN_GLINTS, a, POLLEN_YELLOW);
	}

	/**
	 * WHAT: Building an unfinished beehive.
	 * FUNCTION: Amber MOTEs buzz round the hive, with a little SHAVING sawdust.
	 * WHY: Bees are the point of the event; a hive with no bees around it felt empty.
	 * PRE: Client thread. (x, y) is the hive.
	 * POST: Particles are added.
	 * RETURN: Nothing.
	 * THROWS: IllegalArgumentException if amount is not above 0.
	 */
	void beehive(double x, double y, double amount)
	{
		double a = checkAmount(amount);
		particles.burst(Particles.Kind.MOTE, x, y, HIVE_HEIGHT, BEES, a, BEE_AMBER);
		particles.burst(Particles.Kind.SHAVING, x, y, HIVE_HEIGHT, HIVE_SHAVINGS, a);
	}

	/**
	 * WHAT: Disarming a poacher's fox trap.
	 * FUNCTION: SPARKs and DUST snap off the trap, with a small earth RIPPLE.
	 * WHY: The trap snapping shut harmlessly is the moment the fox is safe.
	 * PRE: Client thread. (x, y) is the trap.
	 * POST: Particles are added.
	 * RETURN: Nothing.
	 * THROWS: IllegalArgumentException if amount is not above 0.
	 */
	void foxTrap(double x, double y, double amount)
	{
		double a = checkAmount(amount);
		particles.burst(Particles.Kind.SPARK, x, y, TRAP_HEIGHT, TRAP_SPARKS, a);
		particles.burst(Particles.Kind.DUST, x, y, TRAP_HEIGHT, TRAP_DUST, a);
		particles.single(Particles.Kind.RIPPLE, x, y, GROUND, EARTH_BROWN, SMALL_RING, MEDIUM);
	}

	/**
	 * WHAT: Standing on the right Enchantment Ritual circle.
	 * FUNCTION: A green RIPPLE spreads from your feet, with green MAGIC sparks and anima MOTEs.
	 * WHY: The dryad's ritual is pure magic; the circle should light up when you find the odd one out.
	 * PRE: Client thread. (x, y) is the circle you stand on.
	 * POST: Particles are added.
	 * RETURN: Nothing.
	 * THROWS: IllegalArgumentException if amount is not above 0.
	 */
	void ritual(double x, double y, double amount)
	{
		double a = checkAmount(amount);
		particles.single(Particles.Kind.RIPPLE, x, y, GROUND, ANIMA_GREEN, MEDIUM_RING, LONG);
		particles.burst(Particles.Kind.MAGIC, x, y, GROUND, RITUAL_MAGIC, a, ANIMA_GREEN);
		particles.burst(Particles.Kind.MOTE, x, y, GROUND, RITUAL_MOTES, a, ANIMA_GREEN);
	}

	/**
	 * WHAT: Mulch going into the Struggling sapling.
	 * FUNCTION: SOIL puffs at its base and green MOTEs rise.
	 * WHY: Feeding the sapling should look like it's doing it good.
	 * PRE: Client thread. (x, y) is the sapling.
	 * POST: Particles are added.
	 * RETURN: Nothing.
	 * THROWS: IllegalArgumentException if amount is not above 0.
	 */
	void saplingFed(double x, double y, double amount)
	{
		double a = checkAmount(amount);
		particles.burst(Particles.Kind.SOIL, x, y, GROUND, FEED_SOIL, a);
		particles.burst(Particles.Kind.MOTE, x, y, ROOT_HEIGHT, FEED_MOTES, a, LEAF_GREEN);
	}

	/**
	 * WHAT: The sapling saved: it blooms.
	 * FUNCTION: A burst of LEAF and FALLING_LEAF from its top, green MOTEs, a green GLOW and a leafy RIPPLE.
	 * WHY: Saving the sapling is the event's whole goal; it deserves a proper bloom.
	 * PRE: Client thread. (x, y) is the sapling's middle; size is its width in tiles.
	 * POST: Particles are added.
	 * RETURN: Nothing.
	 * THROWS: IllegalArgumentException if amount is not above 0 or size is below 1.
	 */
	void saplingSaved(double x, double y, int size, double amount)
	{
		double a = checkAmount(amount);
		particles.burst(Particles.Kind.LEAF, x, y, SAPLING_TOP, BLOOM_LEAVES, a);
		particles.burst(Particles.Kind.FALLING_LEAF, x, y, SAPLING_TOP, BLOOM_FALLING, a);
		particles.burst(Particles.Kind.MOTE, x, y, ROOT_HEIGHT, BLOOM_MOTES, a, LEAF_GREEN);
		particles.single(Particles.Kind.GLOW, x, y, BUSH_HEIGHT, LEAF_GREEN, BIG_GLOW, LONG);
		particles.single(Particles.Kind.RIPPLE, x, y, GROUND, LEAF_GREEN, ringFor(MEDIUM_RING, size), LONG);
	}

	/**
	 * WHAT: Stepping onto the end of the leprechaun's rainbow.
	 * FUNCTION: GLINTs in every RAINBOW colour pop up around you, with a soft GLOW in the middle colour.
	 * WHY: Standing on the rainbow boosts your rewards; you should see that you're on it.
	 * PRE: Client thread. (x, y) is where you stand.
	 * POST: Particles are added.
	 * RETURN: Nothing.
	 * THROWS: IllegalArgumentException if amount is not above 0.
	 */
	void rainbow(double x, double y, double amount)
	{
		double a = checkAmount(amount);
		for (int colour : RAINBOW)
		{
			particles.burst(Particles.Kind.GLINT, x, y, BUSH_HEIGHT, RAINBOW_GLINTS, a, colour);
		}
		particles.single(Particles.Kind.GLOW, x, y, BUSH_HEIGHT, RAINBOW_MIDDLE, MEDIUM_GLOW, MEDIUM);
	}

	/**
	 * WHAT: The sparkle where you hand something to a Forestry creature: logs to the leprechaun or into a hive, or
	 * an egg to the Freaky Forester.
	 * FUNCTION: GLINTs in the given colour at the creature, with a small GLOW.
	 * WHY: The item's flight lands somewhere; this marks the landing.
	 * PRE: Client thread. (x, y) is the creature; rgb is 0xRRGGBB.
	 * POST: Particles are added.
	 * RETURN: Nothing.
	 * THROWS: IllegalArgumentException if amount is not above 0.
	 */
	void handIn(double x, double y, int rgb, double amount)
	{
		double a = checkAmount(amount);
		particles.burst(Particles.Kind.GLINT, x, y, BUSH_HEIGHT, HAND_IN_GLINTS, a, rgb);
		particles.single(Particles.Kind.GLOW, x, y, BUSH_HEIGHT, rgb, SMALL_GLOW, SHORT);
	}

	/**
	 * WHAT: The motes that follow a Forestry reward out of where it came from.
	 * FUNCTION: MOTEs in the given colour at (x, y).
	 * WHY: Bark should leave the roots glowing green, pollen should leave the bush yellow.
	 * PRE: Client thread. rgb is 0xRRGGBB.
	 * POST: Particles are added.
	 * RETURN: Nothing.
	 * THROWS: IllegalArgumentException if amount is not above 0.
	 */
	void rewardMotes(double x, double y, int rgb, double amount)
	{
		particles.burst(Particles.Kind.MOTE, x, y, ROOT_HEIGHT, REWARD_MOTES, checkAmount(amount), rgb);
	}

	// ---- Volcanic Mine, Zalcano, Mixology and the Sepulchre ---------------------------------------
	/** Lava orange, for the Volcanic Mine boulder and Zalcano's furnace. */
	static final int LAVA_ORANGE = 0xFF7A2E;
	/** Imbued tephra purple, from Zalcano's altar. */
	static final int IMBUE_PURPLE = 0xC08BFF;
	/** Herbal green steam and bubbles at the Mixology machines. */
	static final int MIX_GREEN = 0x9BF0C0;
	/** Crystal blue glints from the retort. */
	static final int CRYSTAL_BLUE = 0xA8E6FF;
	/** Where your pick strikes the boulder or a Zalcano rock. */
	static final double ROCK_FACE = 55;
	/** Zalcano's chest, where thrown tephra hits. */
	static final double ZALCANO_CHEST = 160;
	/** The top of a Mixology machine. */
	static final double MACHINE_TOP = 90;
	/** The lip of a coffin. */
	static final double COFFIN_LIP = 40;
	/** Embers off the boulder each swing. */
	static final int LAVA_EMBERS = 6;
	/** Sparks off the boulder or a Zalcano rock each swing. */
	static final int ROCK_SPARKS = 8;
	/** Smoke off the boulder each swing. */
	static final int LAVA_SMOKE = 2;
	/** Stone chips off a Zalcano rock each swing. */
	static final int ROCK_STONES = 5;
	/** Magic sparks as tephra is imbued. */
	static final int IMBUE_MAGIC = 12;
	/** Embers when tephra hits Zalcano. */
	static final int HIT_EMBERS = 14;
	/** Stone chips when tephra hits Zalcano. */
	static final int HIT_STONES = 10;
	/** Puffs of steam, bubbles or glints from a Mixology machine. */
	static final int MACHINE_PUFFS = 8;
	/** Glints from a Mixology machine as the potion comes out. */
	static final int MACHINE_GLINTS = 5;
	/** Dust out of a coffin. */
	static final int COFFIN_DUST = 8;
	/** Glints out of a coffin. */
	static final int COFFIN_GLINTS = 6;

	/**
	 * WHAT: A swing at the Volcanic Mine boulder.
	 * FUNCTION: Lava EMBERs, SPARKs and a little SMOKE off the face you strike.
	 * WHY: The boulder sits in lava; each swing should look hot.
	 * PRE: Client thread. (x, y) is the boulder's face toward you.
	 * POST: Particles are added.
	 * RETURN: Nothing.
	 * THROWS: IllegalArgumentException if amount is not above 0.
	 */
	void lavaRock(double x, double y, double amount)
	{
		double a = checkAmount(amount);
		particles.burst(Particles.Kind.EMBER, x, y, ROCK_FACE, LAVA_EMBERS, a);
		particles.burst(Particles.Kind.SPARK, x, y, ROCK_FACE, ROCK_SPARKS, a);
		particles.burst(Particles.Kind.SMOKE, x, y, ROCK_FACE, LAVA_SMOKE, a);
	}

	/**
	 * WHAT: A swing at a Zalcano rock.
	 * FUNCTION: SPARKs and STONE chips with a few lava EMBERs.
	 * WHY: Tephra is hot volcanic rock; mining it shows that.
	 * PRE: Client thread. (x, y) is the rock's face toward you.
	 * POST: Particles are added.
	 * RETURN: Nothing.
	 * THROWS: IllegalArgumentException if amount is not above 0.
	 */
	void tephraRock(double x, double y, double amount)
	{
		double a = checkAmount(amount);
		particles.burst(Particles.Kind.SPARK, x, y, ROCK_FACE, ROCK_SPARKS, a);
		particles.burst(Particles.Kind.STONE, x, y, ROCK_FACE, ROCK_STONES, a);
		particles.burst(Particles.Kind.EMBER, x, y, ROCK_FACE, LAVA_EMBERS, a);
	}

	/**
	 * WHAT: Tephra imbued at Zalcano's altar.
	 * FUNCTION: Purple MAGIC sparks and a purple GLOW at the altar.
	 * WHY: Imbuing is runecraft magic; it should flash like it.
	 * PRE: Client thread. (x, y) is the altar.
	 * POST: Particles are added.
	 * RETURN: Nothing.
	 * THROWS: IllegalArgumentException if amount is not above 0.
	 */
	void imbue(double x, double y, double amount)
	{
		double a = checkAmount(amount);
		particles.burst(Particles.Kind.MAGIC, x, y, BUSH_HEIGHT, IMBUE_MAGIC, a, IMBUE_PURPLE);
		particles.single(Particles.Kind.GLOW, x, y, BUSH_HEIGHT, IMBUE_PURPLE, MEDIUM_GLOW, MEDIUM);
	}

	/**
	 * WHAT: Imbued tephra hitting Zalcano.
	 * FUNCTION: EMBERs and STONE chips burst on her chest with a purple and orange GLOW.
	 * WHY: The throw is the payoff of the whole cycle and does her real damage.
	 * PRE: Client thread. (x, y) is Zalcano.
	 * POST: Particles are added.
	 * RETURN: Nothing.
	 * THROWS: IllegalArgumentException if amount is not above 0.
	 */
	void zalcanoHit(double x, double y, double amount)
	{
		double a = checkAmount(amount);
		particles.burst(Particles.Kind.EMBER, x, y, ZALCANO_CHEST, HIT_EMBERS, a);
		particles.burst(Particles.Kind.STONE, x, y, ZALCANO_CHEST, HIT_STONES, a);
		particles.single(Particles.Kind.GLOW, x, y, ZALCANO_CHEST, IMBUE_PURPLE, MEDIUM_GLOW, SHORT);
		particles.single(Particles.Kind.GLOW, x, y, ZALCANO_CHEST, LAVA_ORANGE, BIG_GLOW, MEDIUM);
	}

	/**
	 * WHAT: A Mixology machine finishing a potion.
	 * FUNCTION: The retort gives STEAM and crystal-blue GLINTs, the agitator BUBBLEs and green MOTEs, and the alembic
	 * green STEAM and GLINTs.
	 * WHY: Crystalising, homogenising and concentrating are different processes and should look different.
	 * PRE: Client thread. (x, y) is the machine.
	 * POST: Particles are added.
	 * RETURN: Nothing.
	 * THROWS: IllegalArgumentException if amount is not above 0; NullPointerException if machine is null.
	 */
	void machine(Workplaces.Machine machine, double x, double y, double amount)
	{
		double a = checkAmount(amount);
		switch (Objects.requireNonNull(machine, "machine"))
		{
			case RETORT:
				particles.burst(Particles.Kind.STEAM, x, y, MACHINE_TOP, MACHINE_PUFFS, a);
				particles.burst(Particles.Kind.GLINT, x, y, MACHINE_TOP, MACHINE_GLINTS, a, CRYSTAL_BLUE);
				break;
			case AGITATOR:
				particles.burst(Particles.Kind.BUBBLE, x, y, MACHINE_TOP, MACHINE_PUFFS, a);
				particles.burst(Particles.Kind.MOTE, x, y, MACHINE_TOP, MACHINE_GLINTS, a, MIX_GREEN);
				break;
			default:
				particles.burst(Particles.Kind.STEAM, x, y, MACHINE_TOP, MACHINE_PUFFS, a);
				particles.burst(Particles.Kind.GLINT, x, y, MACHINE_TOP, MACHINE_GLINTS, a, MIX_GREEN);
				break;
		}
	}

	/**
	 * WHAT: Loot coming out of a Sepulchre coffin.
	 * FUNCTION: Bone-white DUST and gold GLINTs at the coffin's lip.
	 * WHY: Prising open an ancient coffin should puff old dust.
	 * PRE: Client thread. (x, y) is the coffin.
	 * POST: Particles are added.
	 * RETURN: Nothing.
	 * THROWS: IllegalArgumentException if amount is not above 0.
	 */
	void coffin(double x, double y, double amount)
	{
		double a = checkAmount(amount);
		particles.burst(Particles.Kind.DUST, x, y, COFFIN_LIP, COFFIN_DUST, a);
		particles.burst(Particles.Kind.GLINT, x, y, COFFIN_LIP, COFFIN_GLINTS, a, STAR_GOLD);
	}

	// ---- Lucky finds: bird nests, clue finds and pets -------------------------------------------
	/** Where a tree's canopy is, for leaves shaken loose by a falling nest. */
	static final double CANOPY = 240;
	/** Leaves shaken out of the canopy when a nest falls. */
	static final int NEST_LEAVES = 14;
	/** Leaves bursting where the nest lands. */
	static final int NEST_LANDING_LEAVES = 6;
	/** Glints where a nest lands. */
	static final int NEST_GLINTS = 5;
	/** Gold glints around you for a clue find. */
	static final int CLUE_GLINTS = 16;
	/** Motes around you for a clue find. */
	static final int CLUE_MOTES = 6;
	/** Clue parchment gold. */
	static final int CLUE_GOLD = 0xF2C14E;
	/** Your chest, where a clue's flourish plays. */
	static final double CHEST = 90;
	/** Glints of each rainbow colour when a pet arrives. */
	static final int PET_GLINTS = 5;
	/** Motes rising round you when a pet arrives. */
	static final int PET_MOTES = 14;
	/** A warm pink for the pet's glow. */
	static final int PET_PINK = 0xFFA6D2;
	/** Above your head, where a pet's glints burst. */
	static final double OVER_HEAD = 200;

	/**
	 * WHAT: A bird nest falling out of the tree you're chopping.
	 * FUNCTION: FALLING_LEAF shake down from the canopy above (treeX, treeY); where the nest lands, LEAF and gold
	 * GLINTs burst and a small leafy RIPPLE spreads.
	 * WHY: A nest is a small surprise; the game only drops it on the ground with a sound.
	 * PRE: Client thread. (treeX, treeY) is the tree (or the nest when the tree isn't known); (x, y) is the nest.
	 * POST: Particles are added.
	 * RETURN: Nothing.
	 * THROWS: IllegalArgumentException if amount is not above 0.
	 */
	void nestFall(double treeX, double treeY, double x, double y, double amount)
	{
		double a = checkAmount(amount);
		particles.burst(Particles.Kind.FALLING_LEAF, treeX, treeY, CANOPY, NEST_LEAVES, a);
		particles.burst(Particles.Kind.LEAF, x, y, GROUND, NEST_LANDING_LEAVES, a);
		particles.burst(Particles.Kind.GLINT, x, y, ROOT_HEIGHT, NEST_GLINTS, a, STAR_GOLD);
		particles.single(Particles.Kind.RIPPLE, x, y, GROUND, LEAF_GREEN, SMALL_RING, MEDIUM);
	}

	/**
	 * WHAT: A clue find: a clue geode, bottle, nest or scroll box turning up while you skill.
	 * FUNCTION: Gold GLINTs and MOTEs burst at your chest, with a parchment-gold GLOW and RIPPLE.
	 * WHY: A clue is a moment worth noticing in a long grind, and the game only adds it to your pack.
	 * PRE: Client thread. (x, y) is where you stand.
	 * POST: Particles are added.
	 * RETURN: Nothing.
	 * THROWS: IllegalArgumentException if amount is not above 0.
	 */
	void clueFind(double x, double y, double amount)
	{
		double a = checkAmount(amount);
		particles.burst(Particles.Kind.GLINT, x, y, CHEST, CLUE_GLINTS, a, CLUE_GOLD);
		particles.burst(Particles.Kind.MOTE, x, y, CHEST, CLUE_MOTES, a, CLUE_GOLD);
		particles.single(Particles.Kind.GLOW, x, y, CHEST, CLUE_GOLD, MEDIUM_GLOW, MEDIUM);
		particles.single(Particles.Kind.RIPPLE, x, y, GROUND, CLUE_GOLD, MEDIUM_RING, LONG);
	}

	/**
	 * WHAT: A skilling pet arriving.
	 * FUNCTION: GLINTs in every RAINBOW colour burst over your head, pink MOTEs rise round you, a pink GLOW
	 * swells, and two RIPPLEs spread, one pink and one gold.
	 * WHY: A pet is the rarest thing skilling gives; it deserves the biggest moment the plugin has.
	 * PRE: Client thread. (x, y) is where you stand.
	 * POST: Particles are added.
	 * RETURN: Nothing.
	 * THROWS: IllegalArgumentException if amount is not above 0.
	 */
	void petMoment(double x, double y, double amount)
	{
		double a = checkAmount(amount);
		for (int colour : RAINBOW)
		{
			particles.burst(Particles.Kind.GLINT, x, y, OVER_HEAD, PET_GLINTS, a, colour);
		}
		particles.burst(Particles.Kind.MOTE, x, y, GROUND, PET_MOTES, a, PET_PINK);
		particles.single(Particles.Kind.GLOW, x, y, CHEST, PET_PINK, BIG_GLOW, LONG);
		particles.single(Particles.Kind.RIPPLE, x, y, GROUND, PET_PINK, MEDIUM_RING, LONG);
		particles.single(Particles.Kind.RIPPLE, x, y, GROUND, STAR_GOLD, BIG_RING, LONG);
	}

	// ---- In between: small effects while you keep working -------------------------------------

	/**
	 * WHAT: The places that keep a small effect going between XP drops.
	 * FUNCTION: STAR, ROOTS, GLOWING_ROOTS, BOULDER and TEPHRA each have a gentle version of their effect.
	 * WHY: XP comes every few ticks; without something in between, these spots felt still while you worked.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	enum Ambient
	{
		STAR, ROOTS, GLOWING_ROOTS, BOULDER, TEPHRA
	}

	/** Gold motes off a star between swings. */
	static final int AMBIENT_STAR_MOTES = 2;
	/** Anima motes off roots between swings. */
	static final int AMBIENT_ROOT_MOTES = 1;
	/** Anima motes off glowing roots between swings. */
	static final int AMBIENT_GLOWING_MOTES = 3;
	/** Embers off the boulder between swings. */
	static final int AMBIENT_EMBERS = 3;
	/** Sparks off a Zalcano rock between swings. */
	static final int AMBIENT_SPARKS = 3;

	/**
	 * WHAT: A gentle in-between effect at the spot you're working.
	 * FUNCTION: A switch on kind: a star gives gold MOTEs, roots give anima MOTEs (more when glowing), the boulder
	 * gives EMBERs and a Zalcano rock SPARKs. All at AMBIENT_SHARE of the amount.
	 * WHY: Keeps the spot alive between XP drops without competing with the main effect.
	 * PRE: Client thread. (x, y) is the spot; tier is the star's size (ignored for other kinds).
	 * POST: Particles are added.
	 * RETURN: Nothing.
	 * THROWS: IllegalArgumentException if amount is not above 0 or a star's tier isn't a star size;
	 * NullPointerException if kind is null.
	 */
	void ambient(Ambient kind, double x, double y, int tier, double amount)
	{
		double a = checkAmount(amount) * AMBIENT_SHARE;
		switch (Objects.requireNonNull(kind, "kind"))
		{
			case STAR:
				particles.burst(Particles.Kind.MOTE, x, y, starTop(tier), AMBIENT_STAR_MOTES, a, STAR_GOLD);
				break;
			case ROOTS:
				particles.burst(Particles.Kind.MOTE, x, y, ROOT_HEIGHT, AMBIENT_ROOT_MOTES, a, ANIMA_GREEN);
				break;
			case GLOWING_ROOTS:
				particles.burst(Particles.Kind.MOTE, x, y, ROOT_HEIGHT, AMBIENT_GLOWING_MOTES, a, ANIMA_GREEN);
				break;
			case BOULDER:
				particles.burst(Particles.Kind.EMBER, x, y, ROCK_FACE, AMBIENT_EMBERS, a);
				break;
			default:
				particles.burst(Particles.Kind.SPARK, x, y, ROCK_FACE, AMBIENT_SPARKS, a);
				break;
		}
	}

	/**
	 * WHAT: The colour of the light that follows a Forestry item.
	 * FUNCTION: Pollen is yellow, an egg is pale, mulch is leaf green and bark (anything else) is anima green.
	 * WHY: Each reward looks like where it came from.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: 0xRRGGBB
	 * THROWS: Nothing.
	 */
	static int colourOf(int itemId)
	{
		if (Workplaces.isPollen(itemId))
		{
			return POLLEN_YELLOW;
		}
		if (Workplaces.isEgg(itemId))
		{
			return STAR_LIGHT;
		}
		return Workplaces.isMulch(itemId) ? LEAF_GREEN : ANIMA_GREEN;
	}
}
