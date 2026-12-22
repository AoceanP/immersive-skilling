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
import com.immersiveskilling.kit.hd.HdKind;
import com.immersiveskilling.kit.hd.HdRecipes;
import com.immersiveskilling.kit.paint.Colours;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * WHAT: What an item throws up when it lands on a pile, in the HD look.
 * FUNCTION: Every material has its own short list of bursts. A burst can take its colour from the item itself.
 * WHY: Sawdust off a log, water off a fish and sparks off a hot bar tell you what landed. That's the plugin's own
 * touch: the material reacts.
 * PRE: Client thread.
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: Nothing of its own.
 */
final class LandingEffects
{
	/** Ore that catches the light. */
	static final Pattern SHINY_NAME = Pattern.compile("(?i)\\b(gold|silver|mithril|adamantite|runite|lunar|lovakite"
		+ "|perfect|blurite)\\b");
	/** Wood with magic in it. */
	static final Pattern MAGIC_NAME = Pattern.compile("(?i)\\bmagic\\b");
	/** The colour of that magic. */
	private static final int MAGIC_RGB = 0x6AD8D0;
	/** Pale dust, mixed into every item's own colour. */
	private static final int PALE_DUST_RGB = 0xC8B89A;
	/** How much of it. */
	private static final double DUST_SHARE = 0.4;
	/** How much white is in a sparkle. */
	private static final double SPARKLE_WHITE = 0.6;
	/** White. */
	private static final int WHITE_RGB = 0xFFFFFF;

	/**
	 * WHAT: Where a burst gets its colour.
	 * FUNCTION: Each names a part of the item, or the recipe.
	 * WHY: Splinters look like the log they came off, but water always looks like water.
	 * PRE: None.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	private enum Tint
	{
		/** The burst's own colours. */
		RECIPE,
		/** The item's main colour. */
		ITEM,
		/** The item's second colour. */
		SECOND,
		/** The item's main colour, turned to dust. */
		DUST,
		/** The item's second colour, nearly white. */
		SPARKLE
	}

	/**
	 * WHAT: One burst and where its colour comes from.
	 * FUNCTION: Holds both.
	 * WHY: Lists of these are the whole of each landing.
	 * PRE: None.
	 * POST: It never changes.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	private static final class Part
	{
		/** The burst. */
		private final HdBurst burst;
		/** Its colour. */
		private final Tint tint;

		/**
		 * WHAT: Makes a part.
		 * FUNCTION: Stores both.
		 * WHY: As the class.
		 * PRE: Neither is null.
		 * POST: It's ready.
		 * RETURN: Nothing (a constructor).
		 * THROWS: Nothing.
		 */
		private Part(HdBurst burst, Tint tint)
		{
			this.burst = burst;
			this.tint = tint;
		}
	}

	/** Every material's landing. */
	private static final Map<Stuff, List<Part>> LANDINGS = new EnumMap<>(Stuff.class);
	/** Extra motes for wood with magic in it. */
	private static final HdBurst MAGIC_MOTES = new HdBurst(HdKind.MOTE, 7).flies(14, 63, 25, 60).falls(0, 1)
		.lasts(0.8, 1.3).sized(1.5, 1.5).trails(7, 0).coloured(MAGIC_RGB);
	/** Extra bits of ice for a fish on ice. */
	private static final HdBurst ICE_BITS = new HdBurst(HdKind.GRIT, 6).flies(20, 90, 60, 150).falls(800, 0)
		.lasts(1, 1).sized(1.4, 2.4).around(10, 6).coloured(0xE4F0FA, 0xB4CBE4);
	/** Extra sparkles for ore that shines, and for magic wood that was carved. */
	private static final HdBurst EXTRA_SPARKLES = sparkles(2);

	static
	{
		add(Stuff.WOOD, puffs(4, 0.2), Tint.DUST);
		add(Stuff.WOOD, bits(4), Tint.ITEM);
		add(Stuff.WOOD, bits(4), Tint.SECOND);
		add(Stuff.ROCK, puffs(4, 0.2).coloured(0x9C8B72), Tint.DUST);
		add(Stuff.ROCK, bits(5), Tint.ITEM);
		add(Stuff.ROCK, bits(4), Tint.SECOND);
		add(Stuff.WATER, drops(8), Tint.RECIPE);
		add(Stuff.HOT, puffs(2, 0.12).coloured(0xB8AFA5), Tint.RECIPE);
		add(Stuff.HOT, new HdBurst(HdKind.FLASH, 1).lasts(0.25, 0.25).sized(14, 14).grows(0, 0, 0.6)
			.coloured(0xFFB45A), Tint.RECIPE);
		add(Stuff.HOT, new HdBurst(HdKind.SPARK, 5).flies(20, 90, 60, 160).falls(800, 1).lasts(0.25, 0.45)
			.sized(1.3, 1.3).coloured(0xFFF6DA).cools(HdRecipes.FORGE_RAMP), Tint.RECIPE);
		add(Stuff.HOT, new HdBurst(HdKind.HAZE, 3).flies(0, 0, 18, 18).lasts(1.1, 1.1).around(6, 10).timed(0, 1.05)
			.sways(0, 4).stands(34, 2).grows(0, 0, 0.2).coloured(0xFFE6C4), Tint.RECIPE);
		add(Stuff.METAL, puffs(3, 0.14).coloured(0xA8A29A), Tint.RECIPE);
		add(Stuff.METAL, new HdBurst(HdKind.SPARK, 4).flies(26, 117, 50, 130).falls(800, 1).lasts(0.2, 0.35)
			.sized(1.1, 1.1).coloured(WHITE_RGB).cools(HdRecipes.CHIP_SPARK_RAMP), Tint.RECIPE);
		add(Stuff.METAL, sparkles(1), Tint.SPARKLE);
		add(Stuff.SHAVINGS, shavings(5), Tint.SECOND);
		add(Stuff.SHAVINGS, shavings(4), Tint.ITEM);
		add(Stuff.STEAM, new HdBurst(HdKind.STEAM, 4).flies(0, 6, 35, 55).falls(0, 0.5).lasts(0.8, 1.2).around(7, 10)
			.timed(0, 0.48).grows(4, 15, 0.24).coloured(0xF5F8FF), Tint.RECIPE);
		add(Stuff.POTION, new HdBurst(HdKind.FLASH, 1).lasts(0.45, 0.45).sized(13, 13).grows(0, 0, 0.5), Tint.ITEM);
		add(Stuff.POTION, new HdBurst(HdKind.MOTE, 5).flies(6, 27, 20, 45).lasts(0.6, 1).sized(1.3, 1.3)
			.around(4, 14).trails(5, 0), Tint.SECOND);
		add(Stuff.GEM, new HdBurst(HdKind.FLASH, 1).lasts(0.3, 0.3).sized(11, 11).grows(0, 0, 0.5), Tint.ITEM);
		add(Stuff.GEM, sparkles(4), Tint.SPARKLE);
		add(Stuff.CLOTH, puffs(4, 0.18), Tint.DUST);
		add(Stuff.SOIL, puffs(3, 0.18).coloured(0x7A6244), Tint.RECIPE);
		add(Stuff.SOIL, bits(10).coloured(0x5A4028, 0x6E5034, 0x5C8028), Tint.RECIPE);
		add(Stuff.SALVAGE, drops(6), Tint.RECIPE);
		add(Stuff.SALVAGE, bits(3), Tint.ITEM);
		add(Stuff.SALVAGE, bits(3), Tint.SECOND);
	}

	/**
	 * WHAT: Never made.
	 * FUNCTION: Does nothing.
	 * WHY: The class is a table and one method.
	 * PRE: None.
	 * POST: Not applicable.
	 * RETURN: Nothing (a constructor).
	 * THROWS: Nothing.
	 */
	private LandingEffects()
	{
	}

	/**
	 * WHAT: Adds one burst to a material's landing.
	 * FUNCTION: Puts it at the end of its list.
	 * WHY: It keeps the table above short.
	 * PRE: None of them is null.
	 * POST: The burst is in the list.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private static void add(Stuff stuff, HdBurst burst, Tint tint)
	{
		LANDINGS.computeIfAbsent(stuff, each -> new ArrayList<>()).add(new Part(burst, tint));
	}

	/**
	 * WHAT: Low puffs of dust.
	 * FUNCTION: Fills in a burst that spreads along the ground.
	 * WHY: Most materials knock some up.
	 * PRE: count is 1 or more; alpha is 0 to 1.
	 * POST: Nothing changes.
	 * RETURN: a new burst, without a colour
	 * THROWS: Nothing.
	 */
	private static HdBurst puffs(int count, double alpha)
	{
		return new HdBurst(HdKind.SMOKE, count).flies(12, 54, 8, 8).falls(0, 2).lasts(0.5, 0.9).around(8, 3)
			.grows(5, 21, alpha).thin(0.1, 0.3);
	}

	/**
	 * WHAT: Small bits that hop off.
	 * FUNCTION: Fills in a burst of grit.
	 * WHY: Bark, ore and soil all shed them.
	 * PRE: count is 1 or more.
	 * POST: Nothing changes.
	 * RETURN: a new burst, without a colour
	 * THROWS: Nothing.
	 */
	private static HdBurst bits(int count)
	{
		return new HdBurst(HdKind.GRIT, count).flies(20, 90, 60, 150).falls(800, 0).lasts(1, 1).sized(1.4, 2.4)
			.around(10, 6);
	}

	/**
	 * WHAT: Drops of water.
	 * FUNCTION: Fills in a burst that splashes up.
	 * WHY: Fish and salvage come out of the water.
	 * PRE: count is 1 or more.
	 * POST: Nothing changes.
	 * RETURN: a new burst
	 * THROWS: Nothing.
	 */
	private static HdBurst drops(int count)
	{
		return new HdBurst(HdKind.DROP, count).flies(16, 72, 70, 150).falls(800, 0).lasts(1.2, 1.2).sized(1.2, 1.9)
			.around(8, 6).coloured(0xE8F7FF);
	}

	/**
	 * WHAT: Sparkles that show one after another.
	 * FUNCTION: Fills in a burst of small stars.
	 * WHY: Metal and gems catch the light as they settle.
	 * PRE: count is 1 or more.
	 * POST: Nothing changes.
	 * RETURN: a new burst, without a colour
	 * THROWS: Nothing.
	 */
	private static HdBurst sparkles(int count)
	{
		return new HdBurst(HdKind.GLINT, count).lasts(0.35, 0.6).sized(5, 8).around(22, 20).tumbles(2, 0)
			.timed(0, 0.35);
	}

	/**
	 * WHAT: Shavings that float down.
	 * FUNCTION: Fills in a burst of light dust that swings.
	 * WHY: Carved wood sheds them.
	 * PRE: count is 1 or more.
	 * POST: Nothing changes.
	 * RETURN: a new burst, without a colour
	 * THROWS: Nothing.
	 */
	private static HdBurst shavings(int count)
	{
		return new HdBurst(HdKind.DUST, count).flies(20, 90, 40, 110).falls(150, 2.4).lasts(0.8, 1.4).sized(1.6, 2.4)
			.around(0, 8).sways(3, 15);
	}

	/**
	 * WHAT: Plays an item's landing.
	 * FUNCTION: Runs through its material's bursts, then adds what the item itself asks for: motes for magic wood,
	 * sparkles for shiny ore, and ice for a fish on ice.
	 * WHY: See LandingEffects.
	 * PRE: colours is null, or the item's two commonest. amount is above 0.
	 * POST: The bursts are playing. An item without colours only gets the bursts that have their own.
	 * RETURN: Nothing.
	 * THROWS: NullPointerException if effects or stuff is null.
	 */
	static void play(HdEffects effects, Stuff stuff, String name, int[] colours, boolean onIce, double[] at,
		double amount)
	{
		Checks.notNull(effects, "effects");
		for (Part part : LANDINGS.get(Checks.notNull(stuff, "stuff")))
		{
			if (part.tint == Tint.RECIPE || colours != null)
			{
				part.burst.play(effects, at[0], at[1], at[2], amount, tinted(part.tint, colours));
			}
		}
		boolean magic = Stuff.is(MAGIC_NAME, name);
		if (stuff == Stuff.WOOD && magic)
		{
			MAGIC_MOTES.play(effects, at[0], at[1], at[2], amount, HdBurst.OWN_COLOURS);
		}
		else if (stuff == Stuff.SHAVINGS && magic)
		{
			EXTRA_SPARKLES.play(effects, at[0], at[1], at[2], amount, MAGIC_RGB);
		}
		else if (stuff == Stuff.ROCK && Stuff.is(SHINY_NAME, name) && colours != null)
		{
			EXTRA_SPARKLES.play(effects, at[0], at[1], at[2], amount, tinted(Tint.SPARKLE, colours));
		}
		else if (stuff == Stuff.WATER && onIce)
		{
			ICE_BITS.play(effects, at[0], at[1], at[2], amount, HdBurst.OWN_COLOURS);
		}
	}

	/**
	 * WHAT: The colour for a burst.
	 * FUNCTION: Takes it from the item, mixed with dust or white where it asks for that.
	 * WHY: See Tint.
	 * PRE: colours isn't null unless tint is RECIPE.
	 * POST: Nothing changes.
	 * RETURN: a colour, or HdBurst.OWN_COLOURS
	 * THROWS: Nothing.
	 */
	private static int tinted(Tint tint, int[] colours)
	{
		switch (tint)
		{
			case ITEM:
				return colours[0];
			case SECOND:
				return colours[1];
			case DUST:
				return Colours.blend(colours[0], PALE_DUST_RGB, DUST_SHARE);
			case SPARKLE:
				return Colours.blend(colours[1], WHITE_RGB, SPARKLE_WHITE);
			default:
				return HdBurst.OWN_COLOURS;
		}
	}
}
