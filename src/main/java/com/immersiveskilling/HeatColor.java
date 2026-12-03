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

/**
 * WHAT: Recolours models to look red-hot, or turns them gold for a rare moment.
 * FUNCTION: The game stores each colour as one 16-bit number with three parts packed inside: hue (which colour),
 * saturation (how strong) and lightness (how bright). hue(), saturation() and lightness() pull those parts out
 * using HUE_SHIFT and the masks, heat() and gold() change them, and pack() squeezes them back into one number
 * the game understands.
 * WHY: Smelted bars and smithed items come out of the furnace or off the anvil glowing and then cool over a few
 * seconds, and a rare item turns gold. The game does not give us those colours, so we make them ourselves. The game
 * stores each face colour of a model as a 16-bit number in HSL: 6 bits of hue (which colour), 3 bits of saturation (how
 * strong) and 7 bits of lightness (how bright). This class unpacks those parts, changes them and packs them back.
 * PRE: Every colour passed in is one of the game's packed HSL shorts.
 * POST: Not applicable. The class holds no state.
 * RETURN: Not applicable.
 * THROWS: Nothing.
 */
final class HeatColor
{
	/** Orange in the game's 64-step hue wheel (0 is red). */
	static final int HOT_HUE = 5;
	static final int HOT_SATURATION = 7;
	/** Hot metal is bright: lightness never drops below this when fully hot. */
	static final int HOT_MIN_LIGHTNESS = 70;
	/** Gold in the game's hue wheel, a little past orange towards yellow. */
	static final int GOLD_HUE = 8;
	static final int GOLD_SATURATION = 6;
	/** Where hue and saturation sit inside the packed colour, and how many bits each part has. */
	private static final int HUE_SHIFT = 10;
	private static final int SATURATION_SHIFT = 7;
	private static final int HUE_MASK = 0x3F;
	private static final int SATURATION_MASK = 0x7;
	private static final int LIGHTNESS_MASK = 0x7F;

	/**
	 * WHAT: A private constructor, so nobody makes a HeatColor object.
	 * FUNCTION: It's empty on purpose; the class only has static helpers.
	 * WHY: The class is only static helpers; there is nothing to create.
	 * PRE: None.
	 * POST: Nothing changes; this is never called.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private HeatColor()
	{
	}

	/**
	 * WHAT: Reads the hue out of a packed colour.
	 * FUNCTION: (hsl >> HUE_SHIFT) slides the colour 10 bits to the right so the hue sits at the bottom, and &
	 * HUE_MASK keeps just those 6 bits, giving 0 to 63.
	 * WHY: Heating and gilding both change the hue, so we need to read the current one first.
	 * PRE: hsl is a packed colour, treated as an unsigned 16-bit value.
	 * POST: Nothing changes.
	 * RETURN: the hue, 0..63
	 * THROWS: Nothing.
	 */
	static int hue(int hsl)
	{
		return (hsl >> HUE_SHIFT) & HUE_MASK;
	}

	/**
	 * WHAT: Reads the saturation out of a packed colour.
	 * FUNCTION: (hsl >> SATURATION_SHIFT) & SATURATION_MASK slides 7 bits over and keeps 3 bits, giving 0 (grey) to
	 * 7 (full colour).
	 * WHY: Hot metal and gold are both strongly coloured, so the saturation is pushed up towards 7.
	 * PRE: hsl is a packed colour, treated as an unsigned 16-bit value.
	 * POST: Nothing changes.
	 * RETURN: the saturation, 0..7
	 * THROWS: Nothing.
	 */
	static int saturation(int hsl)
	{
		return (hsl >> SATURATION_SHIFT) & SATURATION_MASK;
	}

	/**
	 * WHAT: Reads the lightness out of a packed colour.
	 * FUNCTION: hsl & LIGHTNESS_MASK keeps the bottom 7 bits, giving 0 (black) to 127 (white).
	 * WHY: The lightness carries the model's shading. We keep it (squeezed or lifted) so a glowing bar or a gold
	 * log still looks three-dimensional instead of a flat blob.
	 * PRE: hsl is a packed colour, treated as an unsigned 16-bit value.
	 * POST: Nothing changes.
	 * RETURN: the lightness, 0..127
	 * THROWS: Nothing.
	 */
	static int lightness(int hsl)
	{
		return hsl & LIGHTNESS_MASK;
	}

	/**
	 * WHAT: Packs hue, saturation and lightness back into one game colour.
	 * FUNCTION: In order:
	 * 1. It checks each part is inside its range, so a bad colour is reported instead of quietly wrapping round.
	 * 2. It moves each part into its slot (hue at the top, then saturation, then lightness).
	 * 3. It joins the three into one number, the way the game stores a colour.
	 * WHY: After changing the parts, the model needs the colour back in the game's own format.
	 * PRE: hue is 0..63, saturation 0..7 and lightness 0..127.
	 * POST: Nothing changes.
	 * RETURN: the packed colour
	 * THROWS: IllegalArgumentException if a part is outside its range (hue 0..63, saturation 0..7, lightness 0..127).
	 */
	static short pack(int hue, int saturation, int lightness)
	{
		Checks.inRange(hue, 0, HUE_MASK, "hue");
		Checks.inRange(saturation, 0, SATURATION_MASK, "saturation");
		Checks.inRange(lightness, 0, LIGHTNESS_MASK, "lightness");
		return (short) (((hue & HUE_MASK) << HUE_SHIFT)
			| ((saturation & SATURATION_MASK) << SATURATION_SHIFT)
			| (lightness & LIGHTNESS_MASK));
	}

	/**
	 * WHAT: Turns any colour into shiny gold.
	 * FUNCTION: It reads how light the colour was, then light * 0.6 + 45 squeezes that into a bright band, kept
	 * between 40 and 118. pack(GOLD_HUE, GOLD_SATURATION, goldLight) then makes it gold while dark parts stay a bit
	 * darker, so the item keeps its shading.
	 * WHY: On a rare moment the item turns gold, like a little trophy sitting in your pile. Keeping the shading is
	 * what makes it look like a gold log rather than a yellow cut-out.
	 * PRE: color is a packed HSL colour.
	 * POST: Nothing changes.
	 * RETURN: the golden colour
	 * THROWS: Nothing.
	 */
	static short gold(short color)
	{
		// Keep the model's shading, squeezed into a bright band, so it reads as polished gold.
		int light = lightness(color & 0xFFFF);
		int goldLight = Math.max(40, Math.min(118, (int) Math.round(light * 0.6 + 45)));
		return pack(GOLD_HUE, GOLD_SATURATION, goldLight);
	}

	/**
	 * WHAT: Makes a colour look heated, from 0 (normal) to 1 (glowing).
	 * FUNCTION: hotLight is how bright fully-hot metal should be: 30 brighter than now, but never below
	 * HOT_MIN_LIGHTNESS. Then each part moves from where it is toward its hot value by the heat amount, for example
	 * hue + (HOT_HUE - hue) * h. At heat 0 nothing changes; at heat 1 it's fully orange and glowing.
	 * WHY: One function covers every stage of cooling, so a cooling bar can step smoothly from glowing orange back
	 * to its normal colour over a few seconds, just by passing a smaller heat each step.
	 * PRE: heat is 0..1; anything outside is clamped.
	 * POST: Nothing changes.
	 * RETURN: the heated colour
	 * THROWS: IllegalArgumentException if heat is NaN or infinite.
	 */
	static short heat(short color, double heat)
	{
		double h = Motion.clamp(Checks.finite(heat, "heat"));
		int c = color & 0xFFFF;
		int hue = hue(c);
		int sat = saturation(c);
		int light = lightness(c);
		int hotLight = Math.max(HOT_MIN_LIGHTNESS, Math.min(LIGHTNESS_MASK, light + 30));
		// A straight blend of the hue number towards orange. It suits metals, which start near orange anyway.
		int newHue = (int) Math.round(hue + (HOT_HUE - hue) * h);
		int newSat = (int) Math.round(sat + (HOT_SATURATION - sat) * h);
		int newLight = (int) Math.round(light + (hotLight - light) * h);
		return pack(newHue, newSat, newLight);
	}
}
