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
package com.immersiveskilling.kit.core;

/**
 * WHAT: Recolours models to look red-hot, or turns them gold for a rare moment.
 * FUNCTION: The game stores each face colour of a model as one 16-bit number with three parts packed inside: 6 bits
 * of hue (which colour), 3 bits of saturation (how strong) and 7 bits of lightness (how bright). hue(),
 * saturation() and lightness() pull those parts out, heat() and gold() change them, and pack() squeezes them back
 * into one number the game understands.
 * WHY: Smelted bars and smithed items come out glowing and cool over a few seconds, and a rare item turns gold.
 * The game doesn't give us those colours, so we make them ourselves. The model's shading is kept, so a recoloured
 * item still looks solid rather than flat.
 * PRE: Every colour passed in is one of the game's packed HSL shorts.
 * POST: Not applicable. The class holds no state.
 * RETURN: Not applicable.
 * THROWS: Nothing.
 */
public final class HeatColor
{
	/** Orange in the game's 64-step hue wheel (0 is red): the hue of fully hot metal. */
	public static final int HOT_HUE = 5;
	/** How strongly coloured fully hot metal is, from 0 (grey) to 7. */
	public static final int HOT_SATURATION = 7;
	/** Hot metal is bright: lightness never drops below this when fully hot. */
	public static final int HOT_MIN_LIGHTNESS = 70;
	/** How much brighter fully hot metal is than its normal colour, before HOT_MIN_LIGHTNESS lifts it. */
	public static final int HOT_LIGHTNESS_GAIN = 30;
	/** The first hue past the greens, where the wheel turns blue. */
	public static final int FIRST_BLUE_HUE = 29;
	/** The last blue hue. The purples after it reach orange without passing green. */
	public static final int LAST_BLUE_HUE = 44;
	/** Gold in the game's hue wheel, a little past orange towards yellow. */
	public static final int GOLD_HUE = 8;
	/** How strongly coloured gold is, from 0 (grey) to 7. */
	public static final int GOLD_SATURATION = 6;
	/** How much of the original lightness gold keeps, so dark parts stay darker and the shading survives. */
	public static final double GOLD_SHADE_KEPT = 0.6;
	/** The lightness added on top of the kept shading, which lifts gold into a bright band. */
	public static final double GOLD_LIGHT_LIFT = 45;
	/** The darkest a gold face may be. */
	public static final int GOLD_DARKEST = 40;
	/** The brightest a gold face may be, short of white. */
	public static final int GOLD_BRIGHTEST = 118;
	/** Keeps a colour to its low 16 bits, read as unsigned. */
	public static final int SHORT_MASK = 0xFFFF;
	/** How far the hue is shifted inside the packed colour. */
	private static final int HUE_SHIFT = 10;
	/** How far the saturation is shifted inside the packed colour. */
	private static final int SATURATION_SHIFT = 7;
	/** The hue's 6 bits, once shifted down. */
	private static final int HUE_MASK = 0x3F;
	/** One step of hue as an angle: a full circle shared between the wheel's 64 hues. */
	private static final double HUE_ANGLE = 2 * Math.PI / (HUE_MASK + 1);
	/** The saturation's 3 bits, once shifted down. */
	private static final int SATURATION_MASK = 0x7;
	/** The lightness's 7 bits, at the bottom of the packed colour. */
	private static final int LIGHTNESS_MASK = 0x7F;

	/**
	 * WHAT: A private constructor, so nobody makes a HeatColor object.
	 * FUNCTION: It's empty on purpose; the class only has static helpers.
	 * WHY: There's nothing to create.
	 * PRE: None.
	 * POST: Nothing changes; this is never called.
	 * RETURN: Nothing (a constructor).
	 * THROWS: Nothing.
	 */
	private HeatColor()
	{
	}

	/**
	 * WHAT: Reads the hue out of a packed colour.
	 * FUNCTION: (hsl >> HUE_SHIFT) slides the hue to the bottom, and & HUE_MASK keeps just its 6 bits.
	 * WHY: Heating and gilding both change the hue, so the current one is read first.
	 * PRE: hsl is a packed colour, read as an unsigned 16-bit value.
	 * POST: Nothing changes.
	 * RETURN: the hue, 0..63
	 * THROWS: Nothing.
	 */
	public static int hue(int hsl)
	{
		return (hsl >> HUE_SHIFT) & HUE_MASK;
	}

	/**
	 * WHAT: Reads the saturation out of a packed colour.
	 * FUNCTION: (hsl >> SATURATION_SHIFT) & SATURATION_MASK slides it down and keeps its 3 bits.
	 * WHY: Hot metal and gold are both strongly coloured, so the saturation is pushed up.
	 * PRE: hsl is a packed colour, read as an unsigned 16-bit value.
	 * POST: Nothing changes.
	 * RETURN: the saturation, 0 (grey) to 7 (full colour)
	 * THROWS: Nothing.
	 */
	public static int saturation(int hsl)
	{
		return (hsl >> SATURATION_SHIFT) & SATURATION_MASK;
	}

	/**
	 * WHAT: Reads the lightness out of a packed colour.
	 * FUNCTION: hsl & LIGHTNESS_MASK keeps the bottom 7 bits.
	 * WHY: The lightness carries the model's shading, which is kept so a glowing bar or a gold log still has depth.
	 * PRE: hsl is a packed colour, read as an unsigned 16-bit value.
	 * POST: Nothing changes.
	 * RETURN: the lightness, 0 (black) to 127 (white)
	 * THROWS: Nothing.
	 */
	public static int lightness(int hsl)
	{
		return hsl & LIGHTNESS_MASK;
	}

	/**
	 * WHAT: Packs hue, saturation and lightness back into one game colour.
	 * FUNCTION: Each part is masked to its size, shifted into its slot, and the three are joined with |.
	 * WHY: After changing the parts, the model needs the colour back in the game's own format.
	 * PRE: hue is 0..63, saturation 0..7 and lightness 0..127. Anything outside is cut down by masking.
	 * POST: Nothing changes.
	 * RETURN: the packed colour
	 * THROWS: Nothing.
	 */
	public static short pack(int hue, int saturation, int lightness)
	{
		int hueBits = (hue & HUE_MASK) << HUE_SHIFT;
		int saturationBits = (saturation & SATURATION_MASK) << SATURATION_SHIFT;
		return (short) (hueBits | saturationBits | (lightness & LIGHTNESS_MASK));
	}

	/**
	 * WHAT: Turns any colour into shiny gold.
	 * FUNCTION: It keeps GOLD_SHADE_KEPT of the colour's lightness, adds GOLD_LIGHT_LIFT, holds the result between
	 * GOLD_DARKEST and GOLD_BRIGHTEST, and packs it with GOLD_HUE and GOLD_SATURATION. The lightness is rounded to
	 * the nearest whole number, halves going up. With today's numbers the lightest result is GOLD_BRIGHTEST and the
	 * darkest is GOLD_LIGHT_LIFT, so GOLD_DARKEST is only a safety floor.
	 * WHY: On a rare moment the item turns gold, like a little trophy. Keeping the shading is what makes it look
	 * like a gold log rather than a yellow cut-out.
	 * PRE: color is a packed HSL colour.
	 * POST: Nothing changes.
	 * RETURN: the golden colour
	 * THROWS: Nothing.
	 */
	public static short gold(short color)
	{
		int light = lightness(color & SHORT_MASK);
		long lifted = Math.round(light * GOLD_SHADE_KEPT + GOLD_LIGHT_LIFT);
		int goldLight = (int) Math.max(GOLD_DARKEST, Math.min(GOLD_BRIGHTEST, lifted));
		return pack(GOLD_HUE, GOLD_SATURATION, goldLight);
	}

	/**
	 * WHAT: Makes a colour look heated, from 0 (normal) to 1 (glowing).
	 * FUNCTION: Fully hot lightness is HOT_LIGHTNESS_GAIN brighter than now, but never below HOT_MIN_LIGHTNESS or
	 * above white, and the lightness moves toward it by the heat amount. Hue and saturation are read as a spot on a
	 * colour wheel: the hue is the direction and the saturation is how far out from the grey middle. The spot moves
	 * by the heat amount from the colour's own place toward HOT_HUE at HOT_SATURATION: in a straight line for most
	 * colours, and through grey for blues (see blueHeat()). Each part is rounded to the nearest whole number. A heat
	 * of 0 hands the colour back unchanged.
	 * WHY: One function covers every stage of cooling, so a bar can step smoothly from glowing back to normal, just
	 * by passing a smaller heat each step. The plugins' older copies counted along the hue numbers instead, which
	 * took blue metals through yellow and green.
	 * PRE: heat is 0..1; any real number outside is clamped.
	 * POST: Nothing changes.
	 * RETURN: the heated colour
	 * THROWS: IllegalArgumentException if heat is NaN or infinite; NaN would quietly give black.
	 */
	public static short heat(short color, double heat)
	{
		double h = Motion.clamp(Checks.finite(heat, "heat"));
		if (h == 0)
		{
			return color;
		}
		int c = color & SHORT_MASK;
		int hue = hue(c);
		int sat = saturation(c);
		int light = lightness(c);
		int hotLight = Math.max(HOT_MIN_LIGHTNESS, Math.min(LIGHTNESS_MASK, light + HOT_LIGHTNESS_GAIN));
		int newLight = (int) Math.round(Motion.lerp(light, hotLight, h));
		if (hue >= FIRST_BLUE_HUE && hue <= LAST_BLUE_HUE)
		{
			return blueHeat(hue, sat, newLight, h);
		}
		double ownAngle = hue * HUE_ANGLE;
		double hotAngle = HOT_HUE * HUE_ANGLE;
		double across = Motion.lerp(sat * Math.cos(ownAngle), HOT_SATURATION * Math.cos(hotAngle), h);
		double up = Motion.lerp(sat * Math.sin(ownAngle), HOT_SATURATION * Math.sin(hotAngle), h);
		// A hue below 0 is one just short of a full turn; pack() keeps its low 6 bits, which wraps it round.
		int newHue = (int) Math.round(Math.atan2(up, across) / HUE_ANGLE);
		int newSat = (int) Math.round(Math.hypot(across, up));
		return pack(newHue, newSat, newLight);
	}

	/**
	 * WHAT: Heats a blue by way of grey.
	 * FUNCTION: The way from the colour to full heat is its own saturation down to grey, then HOT_SATURATION up from
	 * grey. The heat amount says how far along that way it is. It keeps its own hue until it reaches grey, and has
	 * HOT_HUE from there on.
	 * WHY: Blue is nearly opposite orange on the wheel, and a straight line between them can pass the green side.
	 * Rune is one of those blues.
	 * PRE: hue is FIRST_BLUE_HUE..LAST_BLUE_HUE; light is already heated; h is above 0 and at most 1.
	 * POST: Nothing changes.
	 * RETURN: the heated colour
	 * THROWS: Nothing.
	 */
	private static short blueHeat(int hue, int sat, int light, double h)
	{
		double moved = h * (sat + HOT_SATURATION);
		int newHue = moved < sat ? hue : HOT_HUE;
		return pack(newHue, (int) Math.round(Math.abs(moved - sat)), light);
	}
}
