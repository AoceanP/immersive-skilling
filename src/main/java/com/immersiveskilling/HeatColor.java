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
 * WHAT: Recolours model colours for two special looks: red-hot metal that cools down, and polished gold for a rare
 * moment.
 * WHY: Smelted bars and smithed items come out of the furnace or off the anvil glowing and then cool over a few
 * seconds, and a rare item turns gold. The game does not give us those colours, so we make them ourselves. The game
 * stores each face colour of a model as a 16-bit number in HSL: 6 bits of hue (which colour), 3 bits of saturation
 * (how strong) and 7 bits of lightness (how bright). This class unpacks those parts, changes them and packs them
 * back.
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

	/**
	 * WHAT: A private constructor, so nobody can make a HeatColor object.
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
	 * WHAT: Pulls the hue out of a packed colour: the top 6 bits, a number from 0 to 63 that says which colour it
	 * is on the game's colour wheel (0 is red, and it goes round through orange, yellow, green and blue).
	 * WHY: Heating and gilding both change the hue, so we need to read the current one first.
	 * PRE: hsl is a packed colour, treated as an unsigned 16-bit value.
	 * POST: Nothing changes.
	 * RETURN: the hue, 0..63
	 * THROWS: Nothing.
	 */
	static int hue(int hsl)
	{
		return (hsl >> 10) & 0x3F;
	}

	/**
	 * WHAT: Pulls the saturation out of a packed colour: the middle 3 bits, from 0 (grey) to 7 (full colour).
	 * WHY: Hot metal and gold are both strongly coloured, so the saturation is pushed up towards 7.
	 * PRE: hsl is a packed colour, treated as an unsigned 16-bit value.
	 * POST: Nothing changes.
	 * RETURN: the saturation, 0..7
	 * THROWS: Nothing.
	 */
	static int saturation(int hsl)
	{
		return (hsl >> 7) & 0x7;
	}

	/**
	 * WHAT: Pulls the lightness out of a packed colour: the bottom 7 bits, from 0 (black) to 127 (white).
	 * WHY: The lightness carries the model's shading. We keep it (squeezed or lifted) so a glowing bar or a gold
	 * log still looks three-dimensional instead of a flat blob.
	 * PRE: hsl is a packed colour, treated as an unsigned 16-bit value.
	 * POST: Nothing changes.
	 * RETURN: the lightness, 0..127
	 * THROWS: Nothing.
	 */
	static int lightness(int hsl)
	{
		return hsl & 0x7F;
	}

	/**
	 * WHAT: The reverse of the three methods above: puts a hue, saturation and lightness back together into one
	 * packed 16-bit colour the game understands.
	 * WHY: After changing the parts, the model needs the colour back in the game's own format.
	 * PRE: hue is 0..63, saturation 0..7 and lightness 0..127. Anything outside is cut down to fit by masking off
	 * the extra bits.
	 * POST: Nothing changes.
	 * RETURN: the packed colour
	 * THROWS: Nothing.
	 */
	static short pack(int hue, int saturation, int lightness)
	{
		return (short) (((hue & 0x3F) << 10) | ((saturation & 0x7) << 7) | (lightness & 0x7F));
	}

	/**
	 * WHAT: Turns any colour into polished gold, while keeping its light and shade.
	 *   1. Read how light the original colour is.
	 *   2. Squeeze that lightness into a bright band (between 40 and 118), so dark parts stay a little darker than
	 *      light parts but everything reads as shiny.
	 *   3. Pack it with the gold hue and a strong saturation.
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
	 * WHAT: Heats a colour by an amount from 0 (exactly as it was) to 1 (fully glowing). As the heat rises the hue
	 * slides towards orange, the colour gets fully saturated, and it gets brighter.
	 *   1. Clamp the heat to 0..1 and unpack the colour.
	 *   2. Work out the fully hot lightness: 30 brighter than now, but never below the hot minimum (70) and never
	 *      above white.
	 *   3. Blend each part from where it is towards its hot value by the heat amount.
	 *   4. Pack the blended parts back together.
	 * WHY: One function covers every stage of cooling, so a cooling bar can step smoothly from glowing orange back
	 * to its normal colour over a few seconds, just by passing a smaller heat each step.
	 * PRE: heat is 0..1; anything outside is clamped.
	 * POST: Nothing changes.
	 * RETURN: the heated colour
	 * THROWS: Nothing.
	 */
	static short heat(short color, double heat)
	{
		double h = Motion.clamp(heat);
		int c = color & 0xFFFF;
		int hue = hue(c);
		int sat = saturation(c);
		int light = lightness(c);
		int hotLight = Math.max(HOT_MIN_LIGHTNESS, Math.min(127, light + 30));
		// Hue blends the short way round to orange, without passing through blue.
		int newHue = (int) Math.round(hue + (HOT_HUE - hue) * h);
		int newSat = (int) Math.round(sat + (HOT_SATURATION - sat) * h);
		int newLight = (int) Math.round(light + (hotLight - light) * h);
		return pack(newHue, newSat, newLight);
	}
}
