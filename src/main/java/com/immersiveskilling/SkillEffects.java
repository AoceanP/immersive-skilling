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
import com.immersiveskilling.kit.hd.HdEffects;

/**
 * WHAT: The big effect each skill plays when you get an item.
 * FUNCTION: One method for each. In the HD look it plays the kit's own recipe, and in the original look exactly the
 * bursts the plugin always had.
 * WHY: The rest of the plugin asks for "a chop here" and needn't know which look is on.
 * PRE: Client thread.
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: Nothing of its own.
 */
final class SkillEffects
{
	/** Where an axe bites a trunk, above the ground. */
	private static final double CUT_HEIGHT = 70;
	/** Where leaves come from. */
	private static final double CANOPY_HEIGHT = 230;
	/** Where a pickaxe hits a rock. */
	private static final double PICK_HEIGHT = 55;
	/** How high the hammer hits the anvil. */
	private static final double ANVIL_HEIGHT = 75;
	/** How big the splash of a bite is, next to that of a catch. */
	private static final double SMALL_SPLASH = 0.45;
	/** The colour of plain rock, for ore without a model. */
	private static final int PLAIN_ROCK_RGB = 0x9C8B72;
	/** The colour of a ring on water. */
	static final int WATER_RING_RGB = 0xDCF0FF;
	/** The colour of magic at an altar. */
	private static final int ALTAR_RGB = 0xB070FF;
	/** The colour of its ring in the original look. */
	private static final int ALTAR_RING_RGB = 0xC8A0FF;

	/** The plugin's own bursts, which follow the look by themselves. */
	private final Particles particles;
	/** The kit's effects. */
	private final HdEffects hd;
	/** True while the HD look is on. */
	private boolean detailed;

	/**
	 * WHAT: Plays effects through these two.
	 * FUNCTION: Stores them.
	 * WHY: See SkillEffects.
	 * PRE: Neither is null.
	 * POST: The original look is on until setDetailed() says otherwise.
	 * RETURN: Nothing (a constructor).
	 * THROWS: NullPointerException if either is null.
	 */
	SkillEffects(Particles particles, HdEffects hd)
	{
		this.particles = Checks.notNull(particles, "particles");
		this.hd = Checks.notNull(hd, "hd");
	}

	/**
	 * WHAT: Sets the look.
	 * FUNCTION: Stores it.
	 * WHY: It's a setting.
	 * PRE: None.
	 * POST: The next effect uses it.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void setDetailed(boolean on)
	{
		detailed = on;
	}

	/**
	 * WHAT: How much more than the normal amount is asked for.
	 * FUNCTION: The part above 1.
	 * WHY: The kit's recipes have one size. "Lots" adds some of the plugin's own bits on top.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: 0 or more
	 * THROWS: Nothing.
	 */
	static double extra(double amount)
	{
		return Math.max(0, amount - 1);
	}

	/**
	 * WHAT: Throws the bits on top that "Lots" asks for.
	 * FUNCTION: Nothing at the normal amount or below.
	 * WHY: See extra().
	 * PRE: n is 0 or more.
	 * POST: The bits are playing.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void more(Particles.Kind kind, double x, double y, double z, int n, double amount)
	{
		if (extra(amount) > 0)
		{
			particles.burst(kind, x, y, z, n, extra(amount));
		}
	}

	/**
	 * WHAT: The brighter of an item's two colours.
	 * FUNCTION: The one whose strongest and weakest parts are furthest apart.
	 * WHY: Ore is half grey rock. Chips of it should show the ore.
	 * PRE: colours is null or has two entries.
	 * POST: Nothing changes.
	 * RETURN: a colour; plain rock for null
	 * THROWS: Nothing.
	 */
	static int vivid(int[] colours)
	{
		return colours == null ? PLAIN_ROCK_RGB : spread(colours[0]) >= spread(colours[1]) ? colours[0] : colours[1];
	}

	/**
	 * WHAT: How colourful a colour is.
	 * FUNCTION: Its strongest part less its weakest.
	 * WHY: 0 is grey.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: 0 to 255
	 * THROWS: Nothing.
	 */
	private static int spread(int rgb)
	{
		int red = rgb >> Byte.SIZE * 2 & EffectsOverlay.CHANNEL_MAX;
		int green = rgb >> Byte.SIZE & EffectsOverlay.CHANNEL_MAX;
		int blue = rgb & EffectsOverlay.CHANNEL_MAX;
		return Math.max(red, Math.max(green, blue)) - Math.min(red, Math.min(green, blue));
	}

	/**
	 * WHAT: An axe bites a tree.
	 * FUNCTION: Chips fly off the trunk towards you, and leaves come down from above.
	 * WHY: Woodcutting.
	 * PRE: from is {edgeX, edgeY, midX, midY, size}, as source() gives it. heading points at you.
	 * POST: It's playing.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void chop(double[] from, double heading, double amount)
	{
		double midX = from[ImmersiveSkillingPlugin.SEEN_MID_X];
		double midY = from[ImmersiveSkillingPlugin.SEEN_MID_Y];
		if (detailed)
		{
			hd.recipes().woodChop(from[0], from[1], CUT_HEIGHT, heading);
			hd.recipes().fallingLeaves(midX, midY, CANOPY_HEIGHT);
			more(Particles.Kind.CHIP, from[0], from[1], CUT_HEIGHT, 10, amount);
			return;
		}
		particles.burst(Particles.Kind.CHIP, from[0], from[1], CUT_HEIGHT, 10, amount);
		particles.burst(Particles.Kind.FALLING_LEAF, midX, midY, CANOPY_HEIGHT, 3, amount);
	}

	/**
	 * WHAT: Something comes out of the water.
	 * FUNCTION: A splash with rings. In the HD look a fish leaps too when there's no real one to show.
	 * WHY: Fishing.
	 * PRE: (x, y) is on the water. heading points at you.
	 * POST: It's playing.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void splash(double x, double y, double heading, boolean leaps, double amount)
	{
		if (detailed)
		{
			if (leaps)
			{
				hd.recipes().fishLeap(x, y, heading);
			}
			else
			{
				hd.recipes().splash(x, y, 1);
			}
			more(Particles.Kind.DROPLET, x, y, 0, 12, amount);
			return;
		}
		particles.burst(Particles.Kind.DROPLET, x, y, 0, 12, amount);
		particles.single(Particles.Kind.RIPPLE, x, y, 0, WATER_RING_RGB, 70, 1.0);
		particles.single(Particles.Kind.RIPPLE, x, y, 0, WATER_RING_RGB, 120, 1.4);
	}

	/**
	 * WHAT: A pickaxe hits a rock.
	 * FUNCTION: Dust, sparks and stone. In the HD look the stone has the ore's colour, and a nugget flies out when
	 * there's no real ore to show.
	 * WHY: Mining.
	 * PRE: (x, y) is on the face of the rock. heading points at you.
	 * POST: It's playing.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void mine(double x, double y, double heading, int oreRgb, boolean nugget, double amount)
	{
		if (detailed)
		{
			hd.recipes().rockHit(x, y, PICK_HEIGHT, heading, oreRgb);
			if (nugget)
			{
				hd.recipes().oreNugget(x, y, PICK_HEIGHT, heading, oreRgb);
			}
			more(Particles.Kind.STONE, x, y, PICK_HEIGHT, 6, amount);
			more(Particles.Kind.SPARK, x, y, PICK_HEIGHT, 10, amount);
			return;
		}
		particles.burst(Particles.Kind.DUST, x, y, 50, 6, amount);
		particles.burst(Particles.Kind.SPARK, x, y, 60, 10, amount);
		particles.burst(Particles.Kind.STONE, x, y, PICK_HEIGHT, 6, amount);
	}

	/**
	 * WHAT: One swing between two items, in the HD look.
	 * FUNCTION: Woodcutting has chips each time and a few leaves now and then, Mining chips of the ore you're on,
	 * Smithing sparks, and Fishing a small splash every other time.
	 * WHY: You swing many times for one item, and each swing should hit something.
	 * PRE: heading points at you. beat counts the swings. The original look has its own, in the plugin.
	 * POST: The swing is playing.
	 * RETURN: Nothing.
	 * THROWS: NullPointerException if activity is null.
	 */
	void swing(Activity activity, double x, double y, double heading, int oreRgb, int beat)
	{
		switch (Checks.notNull(activity, "activity"))
		{
			case WOODCUTTING:
				hd.recipes().woodChop(x, y, CUT_HEIGHT, heading);
				if (beat % ImmersiveSkillingPlugin.LEAF_EVERY_BEATS == 0)
				{
					hd.recipes().fallingLeaves(x, y, CANOPY_HEIGHT);
				}
				break;
			case MINING:
				hd.recipes().rockHit(x, y, PICK_HEIGHT, heading, oreRgb);
				break;
			case SMITHING:
				hd.recipes().forgeHit(x, y, ANVIL_HEIGHT);
				break;
			case FISHING:
				if (beat % ImmersiveSkillingPlugin.RIPPLE_EVERY_BEATS == 0)
				{
					hd.recipes().splash(x, y, SMALL_SPLASH);
				}
				break;
			default:
				break;
		}
	}

	/**
	 * WHAT: A hammer hits hot metal.
	 * FUNCTION: Sparks and a flash.
	 * WHY: Smithing.
	 * PRE: top is the height of the anvil.
	 * POST: It's playing.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void forge(double x, double y, double top, double amount)
	{
		if (detailed)
		{
			hd.recipes().forgeHit(x, y, top + 5);
			more(Particles.Kind.SPARK, x, y, top + 5, 16, amount);
			return;
		}
		particles.burst(Particles.Kind.SPARK, x, y, top + 5, 16, amount);
		// The flash of the hammer striking hot metal.
		particles.single(Particles.Kind.GLOW, x, y, top + 10, 0xFFD27A, 60, 0.3);
	}

	/**
	 * WHAT: Food cooks.
	 * FUNCTION: Steam, and over a real fire a flare of heat with a few sparks.
	 * WHY: Cooking.
	 * PRE: top is the height of the food. onRange is true when there's a fire or range.
	 * POST: It's playing.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void cook(double x, double y, double top, boolean onRange, double amount)
	{
		if (detailed && onRange)
		{
			hd.recipes().sizzle(x, y, top);
			more(Particles.Kind.STEAM, x, y, top, 8, amount);
		}
		else
		{
			particles.burst(Particles.Kind.STEAM, x, y, top, 8, amount);
		}
		if (onRange)
		{
			// The sizzle: a flare of heat and a few embers off the pan.
			particles.burst(Particles.Kind.EMBER, x, y, top - 10, 4, amount);
			particles.single(Particles.Kind.GLOW, x, y, top - 10, 0xFF9A3C, 70, 0.5);
		}
	}

	/**
	 * WHAT: Runes are made at an altar.
	 * FUNCTION: Magic gathers and bursts.
	 * WHY: Runecraft.
	 * PRE: (x, y) is the middle of the altar.
	 * POST: It's playing.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void runes(double x, double y, double amount)
	{
		if (detailed)
		{
			hd.recipes().runeCraft(x, y, 70, ALTAR_RGB);
			more(Particles.Kind.GLINT, x, y, 80, 12, amount);
			return;
		}
		particles.burst(Particles.Kind.GLINT, x, y, 80, 12, amount);
		particles.single(Particles.Kind.GLOW, x, y, 70, ALTAR_RGB, 130, 0.9);
		particles.single(Particles.Kind.RIPPLE, x, y, 0, ALTAR_RING_RGB, 160, 0.9);
	}

	/**
	 * WHAT: A level up.
	 * FUNCTION: Gold light around you.
	 * WHY: Every skill.
	 * PRE: (x, y) is where you stand.
	 * POST: It's playing.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void levelUp(double x, double y, double amount)
	{
		if (detailed)
		{
			hd.recipes().levelUp(x, y, 0);
			more(Particles.Kind.GLINT, x, y, 120, 16, amount);
			return;
		}
		particles.single(Particles.Kind.GLOW, x, y, 90, 0xFFD24A, 180, 1.4);
		particles.burst(Particles.Kind.GLINT, x, y, 120, 16, amount);
		particles.burst(Particles.Kind.MOTE, x, y, 20, 18, amount);
		particles.burst(Particles.Kind.SPARK, x, y, 100, 10, amount);
	}

	/**
	 * WHAT: The original look's flourish for a rare find, in the find's own colour.
	 * FUNCTION: Light, rings and glints where it is, and a ring round you.
	 * WHY: The original look has all five kinds too. Gold is exactly as it was.
	 * PRE: tier isn't null. (x, y) is the find, and (youX, youY) is where you stand.
	 * POST: It's playing.
	 * RETURN: Nothing.
	 * THROWS: NullPointerException if tier is null.
	 */
	void flourish(RareTier tier, double x, double y, double youX, double youY, double amount)
	{
		boolean gold = Checks.notNull(tier, "tier") == RareTier.GOLDEN;
		int light = tier.lightRgb;
		particles.single(Particles.Kind.GLOW, x, y, 90, light, 160, 1.3);
		particles.single(Particles.Kind.RIPPLE, x, y, 0, light, 200, 1.3);
		particles.single(Particles.Kind.RIPPLE, youX, youY, 0, gold ? 0xFFE89A : EffectsOverlay.lighter(light), 140,
			1.0);
		if (gold)
		{
			particles.burst(Particles.Kind.GLINT, x, y, 90, 24, amount);
		}
		else
		{
			particles.burst(Particles.Kind.GLINT, x, y, 90, 24, amount, EffectsOverlay.lighter(light));
		}
	}
}
