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
import com.immersiveskilling.kit.core.HeatColor;
import com.immersiveskilling.kit.core.Motion;

/**
 * WHAT: Gives every side of an item its own colour.
 * FUNCTION: matter() shades an item by what it's made of. rare() draws it in the colours of a rare find. Both take
 * the item's own colours and give back new ones, in the game's own colour format.
 * WHY: RuneLite lets a plugin change the colour of each side of a model, but not put pictures on it. So detail has to
 * come from giving neighbouring sides slightly different shades.
 * PRE: Colours are packed the game's way: 6 bits of hue, 3 of saturation and 7 of lightness.
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: Nothing.
 */
final class Paint
{
	/** Half a step, for the middle of a range. */
	private static final double HALF_STEP = 0.5;
	/** White, as 0xRRGGBB. */
	private static final int WHITE_RGB = 0xFFFFFF;
	/** How many steps of hue the game has. */
	private static final int HUE_STEPS = 64;
	/** How many steps of saturation the game has. */
	private static final int SATURATION_STEPS = 8;
	/** The brightest lightness the game has. */
	private static final int LIGHTEST_STEP = 127;
	/** The six stretches of the colour wheel. */
	private static final int WHEEL_PARTS = 6;
	/** The brightest a red, green or blue can be. */
	private static final double FULL_CHANNEL = 255;
	/** Where red sits in 0xRRGGBB. */
	private static final int RED_SHIFT = 16;
	/** Where green sits in 0xRRGGBB. */
	private static final int GREEN_SHIFT = 8;
	/** Keeps one of red, green and blue. */
	private static final int CHANNEL_MASK = 0xFF;
	/** Below this much colour, 0 to 1, an item is grey and stays grey. */
	private static final double GREY_BELOW = 0.16;
	/** How much a dark item is still moved by the paint, which would otherwise hardly show on it. */
	private static final double DARK_HELP = 0.07;
	/** Above this lightness, 0 to 1, more light counts for less ... */
	private static final double SOFT_FROM = 0.8;
	/** ... this much less, so a pale item keeps its shading. */
	private static final double SOFT_SHARE = 0.4;
	/** The smallest difference between an item's lightest and darkest parts that's used, 0 to 1. */
	private static final double LEAST_SPAN = 0.05;
	/** A rare find's shade: what every side starts with ... */
	private static final double RARE_BASE = 0.16;
	/** ... what the item's own light and dark parts add, so you can still tell what it is ... */
	private static final double RARE_OWN = 0.34;
	/** ... what facing the light adds ... */
	private static final double RARE_LIT = 0.42;
	/** ... how much of that is facing up ... */
	private static final double RARE_UP = 0.75;
	/** ... and how much is facing west ... */
	private static final double RARE_WEST = 0.45;
	/** ... and how much one side may differ from the next ... */
	private static final double RARE_GRAIN = 0.24;
	/** ... around this random number. */
	private static final double RARE_GRAIN_MIDDLE = 0.4;
	/** Crystal: how much of that shade it keeps ... */
	private static final double CRYSTAL_KEEP = 0.7;
	/** ... how much of its own each side has instead ... */
	private static final double CRYSTAL_OWN = 0.5;
	/** ... around this random number. */
	private static final double CRYSTAL_MIDDLE = 0.25;
	/** Molten: the random number a side needs to be a glowing crack. */
	private static final double CRACK_FROM = 0.62;
	/** A crack at its darkest, as 0xRRGGBB. */
	private static final int CRACK_DIM_RGB = 0xC83A08;
	/** A crack at its brightest, as 0xRRGGBB. */
	private static final int CRACK_HOT_RGB = 0xFFD060;
	/** Celestial: the random number a side needs to be a star. */
	private static final double STAR_FROM = 0.86;
	/** A star at its darkest, as 0xRRGGBB. */
	private static final int STAR_DIM_RGB = 0x6478D8;
	/** A star at its brightest, as 0xRRGGBB. */
	private static final int STAR_BRIGHT_RGB = 0xF4F8FF;
	/** How far out of step two cracks or stars can be, in full beats. */
	private static final double BEAT_SPREAD = 3;

	/**
	 * WHAT: Not used.
	 * FUNCTION: Private, so nobody makes one.
	 * WHY: Everything here is a plain sum.
	 * PRE: None.
	 * POST: Not applicable.
	 * RETURN: Nothing (a constructor).
	 * THROWS: Nothing.
	 */
	private Paint()
	{
	}

	/**
	 * WHAT: Shades an item by what it's made of.
	 * FUNCTION: Finds the item's commonest and brightest colours, picks the material's rule for each side, and adds
	 * up that side's grain, height, light and shine.
	 * WHY: See Matter.
	 * PRE: colours has one entry per side of mesh. seed makes two of the same item differ a little.
	 * POST: Nothing changes; the array given isn't touched.
	 * RETURN: a new packed colour for each side
	 * THROWS: NullPointerException if something is null; IllegalArgumentException if the counts differ.
	 */
	static short[] matter(ItemMesh mesh, short[] colours, Matter matter, int seed)
	{
		Checks.notNull(matter, "matter");
		Checks.inRange(Checks.notNull(colours, "colours").length, mesh.sides(), mesh.sides(), "colours.length");
		short main = ItemMesh.commonest(colours);
		short brightest = main;
		boolean third = false;
		for (short each : colours)
		{
			if (HeatColor.lightness(each) > HeatColor.lightness(brightest))
			{
				brightest = each;
			}
		}
		for (short each : colours)
		{
			third |= each != main && each != brightest;
		}
		short[] painted = new short[colours.length];
		for (int i = 0; i < colours.length; i++)
		{
			// Only an item with three colours or more has ends worth picking out.
			Tone tone = third && colours[i] == brightest ? matter.brightest
				: colours[i] == main ? matter.main : matter.other;
			painted[i] = shade(mesh, i, colours[i], tone, mesh.speck(i, seed));
		}
		return painted;
	}

	/**
	 * WHAT: Paints one side.
	 * FUNCTION: Works out its new hue, saturation and lightness from the rule, then mixes in white where it shines.
	 * WHY: One place for the sum, whatever the material.
	 * PRE: side is a side of mesh; own is its random number, 0 to 1.
	 * POST: Nothing changes.
	 * RETURN: the packed colour
	 * THROWS: Nothing.
	 */
	private static short shade(ItemMesh mesh, int side, short colour, Tone tone, double own)
	{
		double hue = HeatColor.hue(colour) / (double) HUE_STEPS;
		// The game's steps of saturation are counted from their middles, so even its greys have a faint tint.
		double saturation = (HeatColor.saturation(colour) + HALF_STEP) / SATURATION_STEPS;
		double light = HeatColor.lightness(colour) / (double) LIGHTEST_STEP;
		double facing = Math.max(0, mesh.up[side] * tone.lightUp - mesh.east[side] * tone.lightWest);
		double times = tone.base + tone.heightLight * mesh.height[side] + tone.grain * (own - tone.grainMiddle)
			+ tone.light * facing;
		double lit = light * times + (times - 1) * DARK_HELP * (1 - light);
		if (lit > SOFT_FROM)
		{
			lit = SOFT_FROM + (lit - SOFT_FROM) * SOFT_SHARE;
		}
		if (saturation >= GREY_BELOW)
		{
			hue += tone.hueSwing * (own - HALF_STEP) / HUE_STEPS;
			saturation += tone.colour;
		}
		double bright = Math.max(0, mesh.up[side] * tone.shineUp - mesh.east[side] * tone.shineWest
			- mesh.north[side] * tone.shineSouth);
		double shine = tone.shine > 0 ? tone.shine * Math.pow(bright, tone.shinePower) : 0;
		if (own > tone.sparkleFrom)
		{
			shine = Math.max(shine, tone.sparkle);
		}
		short plain = pack(hue, saturation, lit);
		return shine > 0 ? packed(blend(rgb(plain), WHITE_RGB, shine)) : plain;
	}

	/**
	 * WHAT: Draws an item in the colours of a rare find.
	 * FUNCTION: Works out how light each side should be from the item's own light and dark parts, the way it faces
	 * and a little grain. Then it mixes the find's dark and bright colours by that much. Molten's cracks and
	 * Celestial's stars go up and down with the frame instead.
	 * WHY: The item changes completely but keeps its shape and shading, so you still see what you found.
	 * PRE: colours has one entry per side of mesh; frame is 0 to RareTier.FRAME_COUNT - 1.
	 * POST: Nothing changes; the array given isn't touched.
	 * RETURN: a new packed colour for each side
	 * THROWS: NullPointerException if something is null; IllegalArgumentException if frame is out of range or
	 * the counts differ.
	 */
	static short[] rare(ItemMesh mesh, short[] colours, RareTier tier, int frame)
	{
		Checks.notNull(tier, "tier");
		Checks.inRange(frame, 0, RareTier.FRAME_COUNT - 1, "frame");
		Checks.inRange(Checks.notNull(colours, "colours").length, mesh.sides(), mesh.sides(), "colours.length");
		double low = 1;
		double high = 0;
		for (short each : colours)
		{
			double light = HeatColor.lightness(each) / (double) LIGHTEST_STEP;
			low = Math.min(low, light);
			high = Math.max(high, light);
		}
		double span = Math.max(LEAST_SPAN, high - low);
		short[] painted = new short[colours.length];
		for (int i = 0; i < colours.length; i++)
		{
			double own = mesh.speck(i, 0);
			double light = HeatColor.lightness(colours[i]) / (double) LIGHTEST_STEP;
			double facing = Math.max(0, mesh.up[i] * RARE_UP - mesh.east[i] * RARE_WEST);
			double shade = Motion.clamp(RARE_BASE + RARE_OWN * (light - low) / span + RARE_LIT * facing
				+ RARE_GRAIN * (own - RARE_GRAIN_MIDDLE));
			painted[i] = packed(rareRgb(tier, shade, own, frame));
		}
		return painted;
	}

	/**
	 * WHAT: The colour of one side of a rare find.
	 * FUNCTION: See rare().
	 * WHY: Kept apart so rare() only does the shading.
	 * PRE: shade and own are 0 to 1.
	 * POST: Nothing changes.
	 * RETURN: the colour as 0xRRGGBB
	 * THROWS: Nothing.
	 */
	private static int rareRgb(RareTier tier, double shade, double own, int frame)
	{
		double beat = HALF_STEP + HALF_STEP
			* Math.sin((frame / (double) RareTier.FRAME_COUNT + own * BEAT_SPREAD) * 2 * Math.PI);
		if (tier == RareTier.MOLTEN && own > CRACK_FROM)
		{
			return blend(CRACK_DIM_RGB, CRACK_HOT_RGB, beat);
		}
		if (tier == RareTier.CELESTIAL && own > STAR_FROM)
		{
			return blend(STAR_DIM_RGB, STAR_BRIGHT_RGB, beat);
		}
		double mix = tier == RareTier.CRYSTAL
			? Motion.clamp(shade * CRYSTAL_KEEP + CRYSTAL_OWN * (own - CRYSTAL_MIDDLE)) : shade;
		return blend(tier.darkRgb, tier.brightRgb, mix);
	}

	/**
	 * WHAT: Turns one ice-coloured side to wood and leaves the others alone.
	 * FUNCTION: A side with more blue than red gets a brown as light as its blue was.
	 * WHY: The packing crate is the fish crate with straw-coloured wood where the ice was.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the packed colour to use
	 * THROWS: Nothing.
	 */
	static short iceToWood(short colour, int darkRgb, int lightRgb)
	{
		int rgb = rgb(colour);
		int blue = rgb & CHANNEL_MASK;
		return blue > (rgb >> RED_SHIFT & CHANNEL_MASK) ? packed(blend(darkRgb, lightRgb, blue / FULL_CHANNEL))
			: colour;
	}

	/**
	 * WHAT: Mixes two colours.
	 * FUNCTION: Moves red, green and blue the same share of the way.
	 * WHY: Every rare find runs from a dark colour to a bright one.
	 * PRE: share is 0 to 1.
	 * POST: Nothing changes.
	 * RETURN: the colour as 0xRRGGBB
	 * THROWS: Nothing.
	 */
	private static int blend(int from, int to, double share)
	{
		int mixed = 0;
		for (int shift = RED_SHIFT; shift >= 0; shift -= GREEN_SHIFT)
		{
			int a = from >> shift & CHANNEL_MASK;
			int b = to >> shift & CHANNEL_MASK;
			mixed |= (int) Math.round(Motion.lerp(a, b, share)) << shift;
		}
		return mixed;
	}

	/**
	 * WHAT: Packs a colour the game's way.
	 * FUNCTION: Rounds hue and lightness to their steps, cuts saturation down to its step, and wraps the hue.
	 * WHY: Only colours the game can store are ever used.
	 * PRE: hue is any number, where 1 is all the way round; the others are clamped to 0 to 1.
	 * POST: Nothing changes.
	 * RETURN: the packed colour
	 * THROWS: Nothing.
	 */
	private static short pack(double hue, double saturation, double light)
	{
		int h = Math.floorMod((int) Math.round(hue * HUE_STEPS), HUE_STEPS);
		int s = Math.min(SATURATION_STEPS - 1, (int) (Motion.clamp(saturation) * SATURATION_STEPS));
		return HeatColor.pack(h, s, (int) Math.round(Motion.clamp(light) * LIGHTEST_STEP));
	}

	/**
	 * WHAT: A screen colour, packed the game's way.
	 * FUNCTION: Works out its hue, saturation and lightness, then packs them.
	 * WHY: Mixing with white and the rare finds' colours are both easier as red, green and blue.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the nearest packed colour
	 * THROWS: Nothing.
	 */
	static short packed(int rgb)
	{
		double r = (rgb >> RED_SHIFT & CHANNEL_MASK) / FULL_CHANNEL;
		double g = (rgb >> GREEN_SHIFT & CHANNEL_MASK) / FULL_CHANNEL;
		double b = (rgb & CHANNEL_MASK) / FULL_CHANNEL;
		double top = Math.max(r, Math.max(g, b));
		double span = top - Math.min(r, Math.min(g, b));
		double light = top - span / 2;
		if (span == 0)
		{
			return pack(0, 0, light);
		}
		double part = top == r ? (g - b) / span : top == g ? (b - r) / span + 2 : (r - g) / span + 2 + 2;
		return pack(part / WHEEL_PARTS, span / (1 - Math.abs(2 * light - 1)), light);
	}

	/**
	 * WHAT: A packed colour, as the screen would show it.
	 * FUNCTION: Turns hue, saturation and lightness back into red, green and blue.
	 * WHY: The other half of packed().
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the colour as 0xRRGGBB
	 * THROWS: Nothing.
	 */
	static int rgb(short colour)
	{
		double part = HeatColor.hue(colour) / (double) HUE_STEPS * WHEEL_PARTS;
		double saturation = (HeatColor.saturation(colour) + HALF_STEP) / SATURATION_STEPS;
		double light = HeatColor.lightness(colour) / (double) LIGHTEST_STEP;
		double strong = (1 - Math.abs(2 * light - 1)) * saturation;
		double low = light - strong / 2;
		int mixed = 0;
		for (int i = 0; i <= 2; i++)
		{
			// Red is strongest at 0 on the wheel, green a third of the way round and blue two thirds.
			double away = Math.abs(Math.IEEEremainder(part - i * 2, WHEEL_PARTS));
			double channel = low + strong * Motion.clamp(2 - away);
			mixed |= (int) Math.round(channel * FULL_CHANNEL) << RED_SHIFT - i * GREEN_SHIFT;
		}
		return mixed;
	}
}
