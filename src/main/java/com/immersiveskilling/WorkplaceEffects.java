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
 * WHAT: The "special effects department" for places with their own looks: Shooting Stars, Forestry events,
 * Volcanic Mine, Zalcano, Mastering Mixology, the Hallowed Sepulchre, and lucky finds (nests, clues and pets).
 * FUNCTION: Every method here plays one moment at one spot in the world, by adding particles to the shared particle
 * system. The plugin decides WHEN something happened (you mined a star, you pruned an entling); this class decides
 * what it LOOKS like. A typical method does the same few steps:
 * 1. Check the Effect amount with checkAmount(), so a broken value is caught instead of quietly drawing nothing.
 * 2. Fire one or more bursts of particles (glints, motes, chips, leaves...) at the right height for that thing.
 * 3. Sometimes add a single flash of light (GLOW) or a ring on the ground (RIPPLE) to finish it off.
 * Every height, count, size, colour and lifetime is a named constant at the top of its section, so you can tune the
 * look in one place without hunting through the methods.
 * WHY: Most of these activities give XP without any item flying anywhere, so particles are what makes them feel alive.
 * Keeping the looks separate from the plugin's "what just happened?" logic makes both much easier to read.
 * PRE: Every method runs on the client thread, which is where particles are added.
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: Not applicable; see each method. Most refuse a bad Effect amount or a null kind.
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
	 * WHAT: Sets up the effects player.
	 * FUNCTION: It simply remembers the particle system that every effect will add to. If it's handed nothing (null),
	 * it refuses straight away, because every single effect would fail later anyway.
	 * WHY: It's made once when the plugin starts up, and the particle system lives as long as the overlay
	 * that draws it.
	 * PRE: particles is the overlay's particle system.
	 * POST: The effects are ready to play.
	 * RETURN: Nothing (a constructor).
	 * THROWS: NullPointerException if particles is null, since nothing could ever play.
	 */
	WorkplaceEffects(Particles particles)
	{
		this.particles = Checks.notNull(particles, "particles");
	}

	/**
	 * WHAT: Checks the Effect amount (Subtle, Normal or Lots) before any particles are made.
	 * FUNCTION: It lets the value through only if it's a real number above 0. Three kinds of bad value are stopped:
	 * - NaN ("not a number"), which would make every count come out as nothing.
	 * - 0 or anything negative, which would also quietly draw nothing.
	 * - Infinity, which would try to flood the screen.
	 * The work is done by Checks.above(), which is written to refuse NaN as well.
	 * WHY: A bad amount is a bug, and it's much better to report it loudly than to have effects silently vanish. The
	 * plugin's safely() wrapper catches the exception and logs it, so a bug here can never crash anything.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: amount, unchanged
	 * THROWS: IllegalArgumentException if amount is not a finite number above 0.
	 */
	static double checkAmount(double amount)
	{
		return Checks.above(amount, 0, "Effect amount");
	}

	/**
	 * WHAT: Checks a size in tiles (how wide a star or sapling is) before it's used.
	 * FUNCTION: It lets the value through if it's 1 or more, and throws otherwise, using Checks.atLeast().
	 * WHY: Rings are sized from the number of tiles. A size of 0 or less would draw a ring that's too small or even
	 * inside out, so a bad size is treated as a bug and reported.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: size, unchanged
	 * THROWS: IllegalArgumentException if size is below 1.
	 */
	static int checkSize(int size)
	{
		return Checks.atLeast(size, 1, "Size in tiles");
	}

	/**
	 * WHAT: Works out the radius of a ground ring for something of a given size.
	 * FUNCTION: It starts from the base radius and adds RING_PER_TILE for every tile past the first. For example, with
	 * a medium ring (130) a 1x1 thing gets 130, a 2x2 gets 170 and a 4x4 gets 250.
	 * WHY: A big 4x4 sapling looks silly with the same tiny ring as a 1x1 one, so the ring grows with the thing.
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
	 * WHAT: Works out how tall a star is, so light can rise from its real top.
	 * FUNCTION: It checks the size is a real star size (1 to 9), then starts at the smallest star's top (STAR_TOP) and
	 * adds STAR_TOP_PER_SIZE for every size above 1. A size 1 star's top is 70 and a size 9 star's top is 166.
	 * WHY: A size 9 star is far taller than a size 1. With one fixed height, the light floated in mid-air on big stars
	 * and started inside the rock on small ones.
	 * PRE: tier is from Workplaces.SMALLEST_STAR to Workplaces.BIGGEST_STAR.
	 * POST: Nothing changes.
	 * RETURN: the height in local units
	 * THROWS: IllegalArgumentException if tier is outside the star sizes.
	 */
	static double starTop(int tier)
	{
		Checks.inRange(tier, Workplaces.SMALLEST_STAR, Workplaces.BIGGEST_STAR, "Star size");
		return STAR_TOP + STAR_TOP_PER_SIZE * (tier - Workplaces.SMALLEST_STAR);
	}

	/**
	 * WHAT: The sparkle each time you get Mining XP from a star.
	 * FUNCTION: Two things happen at once:
	 * - Gold glints burst from the side of the star your pick is hitting.
	 * - A few gold motes drift up from the star's top, which depends on its size (see starTop).
	 * WHY: Mining a star is long and quiet. Stardust glittering off it makes every swing feel like you're chipping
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
	 * WHAT: The moment a star drops one size because its layer was mined out.
	 * FUNCTION: In order:
	 * 1. Stone chips fly off the star.
	 * 2. Gold glints burst from the top of the new, smaller star.
	 * 3. A pale flash of light pops in the middle.
	 * 4. A gold ring spreads across the ground, sized to the star.
	 * WHY: Each size down is a milestone for everyone mining it, but the game only swaps the model with no fanfare.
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
	 * WHAT: The big finish when a star is fully mined out and crumbles away.
	 * FUNCTION: It's the biggest star effect, built up in layers:
	 * 1. A large burst of stone chips and dust where the star stood.
	 * 2. A shower of gold glints.
	 * 3. Pale motes rising like the last of the starlight.
	 * 4. A big bright flash.
	 * 5. Two rings spreading on the ground: a gold one, then a wider pale one.
	 * WHY: The end of a star is the end of a group effort, so it should feel bigger than a single size down.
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
	 * WHAT: The effect each time you chop Rising roots.
	 * FUNCTION: Every chop throws wood chips and a bit of soil, and green anima motes rise from the roots. Glowing
	 * roots go further: they give more motes than plain ones, and a soft green flash of light as well.
	 * WHY: The roots are magic and the bark they give is anima-infused, so chopping them should look magical. The extra
	 * glow lets you see at a glance that you found the better roots.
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
		particles.burst(Particles.Kind.MOTE, x, y, ROOT_HEIGHT, glowing ? GLOWING_ROOT_MOTES : ROOT_MOTES, a,
			ANIMA_GREEN);
		if (glowing)
		{
			particles.single(Particles.Kind.GLOW, x, y, ROOT_HEIGHT, ANIMA_GREEN, SMALL_GLOW, MEDIUM);
		}
	}

	/**
	 * WHAT: The snip each time you prune a Tangled Entling.
	 * FUNCTION: Leaves and little wood shavings burst off the entling at about its middle.
	 * WHY: You're giving it a haircut, so leaves and twigs should fly.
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
	 * WHAT: The happy moment when an entling is fully pruned.
	 * FUNCTION: Green glints and anima motes burst around it, with a soft green flash.
	 * WHY: The entling changes into its tidy form when it's satisfied. That change is worth celebrating, even if
	 * just a little.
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
	 * WHAT: The effect when you collect pollen from, or pollinate, a Flowering bush.
	 * FUNCTION: Yellow pollen motes and a few yellow glints drift off the bush.
	 * WHY: The whole event is about carrying pollen from one bush to another. Showing the pollen makes it obvious which
	 * bush you just worked with.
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
	 * WHAT: The effect when you build onto an unfinished beehive.
	 * FUNCTION: Amber motes buzz around the hive's opening like bees, with a little sawdust.
	 * WHY: Bees are the whole point of the event, and a hive with no bees around it would look empty.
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
	 * WHAT: The effect when you disarm a poacher's fox trap.
	 * FUNCTION: Sparks and dust snap off the trap, and a small earth-brown ring spreads on the ground.
	 * WHY: The trap snapping shut harmlessly is the moment the fox is safe, so it gets a little "snap".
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
	 * WHAT: The effect when you step onto the right Enchantment Ritual circle.
	 * FUNCTION: A green ring spreads out from your feet, with green magic sparks and anima motes rising around you.
	 * WHY: The dryad's ritual is pure magic, so the circle should light up when you find the odd one out.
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
	 * WHAT: The effect when you feed mulch to the Struggling sapling.
	 * FUNCTION: A puff of soil at the sapling's base, and a few green motes rising out of it.
	 * WHY: Feeding the sapling should look like it's doing it some good.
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
	 * WHAT: The sapling is saved, and it blooms.
	 * FUNCTION: A full bloom, from the top down:
	 * 1. Leaves burst out of the top of the sapling, and more leaves flutter down.
	 * 2. Green motes rise from its roots.
	 * 3. A big green flash.
	 * 4. A green ring spreads on the ground, sized to the sapling.
	 * WHY: Saving the sapling is the event's whole goal, so it deserves a proper bloom.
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
	 * WHAT: The effect when you step onto the end of the leprechaun's rainbow.
	 * FUNCTION: It goes through each RAINBOW colour in turn and pops a few glints of that colour around you, then adds
	 * a soft flash in the middle colour of the band.
	 * WHY: Standing on the rainbow boosts your rewards, so you should be able to see that you're on it.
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
	 * WHAT: The sparkle where you hand something over during Forestry: logs to the leprechaun or into a hive, or an
	 * egg to the Freaky Forester.
	 * FUNCTION: Glints in the given colour burst at the creature, with a small, quick flash of the same colour.
	 * WHY: The item flies from your pack to them, and this marks where it lands.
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
	 * WHAT: The little trail of light a Forestry reward leaves behind where it came from.
	 * FUNCTION: A few motes in the given colour, at about root height. colourOf() picks the colour: green for bark,
	 * yellow for pollen and so on.
	 * WHY: Bark should leave the roots glowing green, and pollen should leave the bush glowing yellow, so you can see
	 * where your reward came from.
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
	/** Lava orange, for the flash of lava when imbued tephra hits Zalcano. */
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
	 * WHAT: The effect each time you swing at the Volcanic Mine boulder.
	 * FUNCTION: Lava embers, sparks and a little smoke come off the side of the boulder you're hitting.
	 * WHY: The boulder sits in a pool of lava, so every swing should look hot.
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
	 * WHAT: The effect each time you swing at a Zalcano rock.
	 * FUNCTION: Sparks and stone chips fly off, with a few lava embers mixed in.
	 * WHY: Tephra is hot volcanic rock, and mining it should show that.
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
	 * WHAT: The effect when you imbue tephra at Zalcano's altar.
	 * FUNCTION: Purple magic sparks burst at the altar, with a purple flash.
	 * WHY: Imbuing works like Runecraft magic, so it should flash like it.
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
	 * WHAT: The effect when your imbued tephra hits Zalcano.
	 * FUNCTION: On her chest:
	 * 1. Lava embers and stone chips burst out.
	 * 2. A quick purple flash (the magic from the altar).
	 * 3. A bigger, longer orange flash (the lava).
	 * WHY: The throw is the payoff of the whole mining, smelting and imbuing cycle, and it does her real damage.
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
	 * WHAT: The effect when a Mixology machine finishes your potion.
	 * FUNCTION: It picks a look by machine, all bursting from MACHINE_TOP, the height of the machine's top:
	 * - RETORT: steam and crystal-blue glints.
	 * - AGITATOR: bubbles and green motes.
	 * - ALEMBIC: steam and green glints.
	 * Called from the plugin's mixologyGain() when a finished potion comes out, and from the Preview minigame button.
	 * WHY: The three machines do different things to the potion, so each one should look different.
	 * PRE: Client thread. (x, y) is the machine.
	 * POST: Particles are added.
	 * RETURN: Nothing.
	 * THROWS: IllegalArgumentException if amount is not above 0; NullPointerException if machine is null.
	 */
	void machine(Workplaces.Machine machine, double x, double y, double amount)
	{
		double a = checkAmount(amount);
		switch (Checks.notNull(machine, "machine"))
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
	 * WHAT: The effect when you take loot out of a Hallowed Sepulchre coffin.
	 * FUNCTION: Old bone-white dust and a few gold glints puff out at the coffin's lip.
	 * WHY: Opening an ancient coffin should send up a cloud of old dust.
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
	 * FUNCTION: It plays in two places:
	 * 1. Up in the tree (treeX, treeY): leaves shake loose from the canopy and flutter down.
	 * 2. Where the nest lands (x, y): a few leaves burst, gold glints sparkle and a small green ring spreads.
	 * If the plugin doesn't know which tree you were chopping, the caller passes the nest's own spot for both, so the
	 * leaves just fall from above the nest.
	 * WHY: A nest is a small surprise, but the game just drops it on the ground with a sound.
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
	 * WHAT: The flourish when a clue geode, bottle, nest or scroll box turns up while you skill.
	 * FUNCTION: Around you:
	 * 1. Gold glints and motes burst at chest height.
	 * 2. A soft parchment-gold flash.
	 * 3. A gold ring spreads out on the ground.
	 * WHY: A clue is a moment worth noticing in a long grind, but the game only slips it into your pack.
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
	 * WHAT: The celebration when you get a pet.
	 * FUNCTION: The biggest moment in the plugin:
	 * 1. Glints in every rainbow colour burst over your head.
	 * 2. Pink motes rise all around you.
	 * 3. A big pink flash at chest height.
	 * 4. Two rings spread on the ground: a pink one and a wider gold one.
	 * The plugin plays this twice, a moment apart, like a second firework.
	 * WHY: A pet is the rarest thing the game gives you, so it deserves the biggest effect.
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
	 * FUNCTION: Each value is one kind of place, with a gentle version of its main effect:
	 * - STAR: a couple of gold motes off the top.
	 * - ROOTS and GLOWING_ROOTS: green anima motes (more for glowing ones).
	 * - BOULDER: lava embers.
	 * - TEPHRA: sparks off a Zalcano rock.
	 * WHY: XP only comes every few ticks. Without something in between, these spots looked frozen while you worked.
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
	 * WHAT: Plays the gentle in-between effect at the spot you're working.
	 * FUNCTION: In order:
	 * 1. It checks the amount, then halves it (AMBIENT_SHARE), so this always stays quieter than the main effect.
	 * 2. It picks the look for the kind of place: gold motes from a star's top, green motes from roots (more when
	 *    glowing), embers from the boulder, or sparks from a Zalcano rock.
	 * WHY: It keeps the spot alive between XP drops without competing with the main effect.
	 * PRE: Client thread. (x, y) is the spot; tier is the star's size (ignored for other kinds).
	 * POST: Particles are added.
	 * RETURN: Nothing.
	 * THROWS: IllegalArgumentException if amount is not above 0 or a star's tier isn't a star size;
	 * NullPointerException if kind is null.
	 */
	void ambient(Ambient kind, double x, double y, int tier, double amount)
	{
		double a = checkAmount(amount) * AMBIENT_SHARE;
		switch (Checks.notNull(kind, "kind"))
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
	 * WHAT: Picks the colour of the light that follows a Forestry item.
	 * FUNCTION: It checks the item in this order and stops at the first match:
	 * 1. Pollen is yellow.
	 * 2. A pheasant egg is pale starlight.
	 * 3. Mulch is leaf green.
	 * 4. Anything else (that's bark) is anima green.
	 * WHY: Each reward should glow like the place it came from.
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
