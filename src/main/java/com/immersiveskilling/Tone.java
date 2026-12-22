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
 * WHAT: One rule for painting the sides of an item: how light, how colourful and how shiny each one gets.
 * FUNCTION: A list of plain numbers with a named setter for each. Paint reads them for every side.
 * WHY: Bark, stone, scales and metal need the same sums with other numbers, so each material is only a list.
 * PRE: Set up once, when Matter loads.
 * POST: Never changed after that.
 * RETURN: Not applicable.
 * THROWS: Nothing.
 */
final class Tone
{
	/** How light it is before anything else, as a share of the item's own lightness. */
	final double base;
	/** How far the hue may wander, in the game's hue steps. */
	double hueSwing;
	/** Colour added on top of the item's own, 0 to 1. */
	double colour;
	/** Light added from the bottom of the item to its top. */
	double heightLight;
	/** How much one side may differ from the next ... */
	double grain;
	/** ... and the random number, 0 to 1, that changes nothing. */
	double grainMiddle;
	/** Light added to a side that faces the light ... */
	double light;
	/** ... how much facing up counts for that ... */
	double lightUp;
	/** ... and how much facing west does. */
	double lightWest;
	/** How much white a side gets when it catches the light, 0 to 1 ... */
	double shine;
	/** ... how small the shiny patch is: a higher power is smaller ... */
	double shinePower;
	/** ... how much facing up counts for it ... */
	double shineUp;
	/** ... how much facing west does ... */
	double shineWest;
	/** ... and how much facing south does. */
	double shineSouth;
	/** How much white the odd side gets, 0 to 1, wherever it faces ... */
	double sparkle;
	/** ... and the random number, 0 to 1, a side needs to be one of them. */
	double sparkleFrom = 1;

	/**
	 * WHAT: Starts a rule with only its lightness.
	 * FUNCTION: Stores it; everything else adds nothing until it's set.
	 * WHY: Most materials only need two or three of the numbers.
	 * PRE: base is above 0, where 1 is the item's own lightness.
	 * POST: The rule can be used as it is.
	 * RETURN: Nothing (a constructor).
	 * THROWS: Nothing.
	 */
	Tone(double base)
	{
		this.base = base;
	}

	/**
	 * WHAT: Lets the hue wander and adds colour.
	 * FUNCTION: Stores both.
	 * WHY: Leaves and bark are never one exact colour.
	 * PRE: None.
	 * POST: Both are set.
	 * RETURN: this, so the setters chain
	 * THROWS: Nothing.
	 */
	Tone tinted(double swing, double added)
	{
		hueSwing = swing;
		colour = added;
		return this;
	}

	/**
	 * WHAT: Makes the item darker at the bottom and lighter at the top.
	 * FUNCTION: Stores how much is added at the very top.
	 * WHY: It sits the item on the ground, as a soft shadow would.
	 * PRE: None.
	 * POST: It's set.
	 * RETURN: this
	 * THROWS: Nothing.
	 */
	Tone rising(double atTop)
	{
		heightLight = atTop;
		return this;
	}

	/**
	 * WHAT: Makes each side a little different from the next.
	 * FUNCTION: Stores how much, and the middle of the range.
	 * WHY: It's the grain of the wood and the roughness of the rock.
	 * PRE: middle is 0 to 1.
	 * POST: Both are set.
	 * RETURN: this
	 * THROWS: Nothing.
	 */
	Tone grained(double amount, double middle)
	{
		grain = amount;
		grainMiddle = middle;
		return this;
	}

	/**
	 * WHAT: Lightens the sides that face the light.
	 * FUNCTION: Stores how much, and how much facing up and facing west count.
	 * WHY: The game's light comes from above and the west, so this follows it.
	 * PRE: None.
	 * POST: All three are set.
	 * RETURN: this
	 * THROWS: Nothing.
	 */
	Tone lit(double amount, double up, double west)
	{
		light = amount;
		lightUp = up;
		lightWest = west;
		return this;
	}

	/**
	 * WHAT: Adds a bright patch where the light would bounce off.
	 * FUNCTION: Stores how white it gets, how small it is, and the way a side must face.
	 * WHY: Wet scales, polished metal and ripe fruit all have one.
	 * PRE: power is 1 or more.
	 * POST: All five are set.
	 * RETURN: this
	 * THROWS: Nothing.
	 */
	Tone shiny(double amount, double power, double up, double west, double south)
	{
		shine = amount;
		shinePower = power;
		shineUp = up;
		shineWest = west;
		shineSouth = south;
		return this;
	}

	/**
	 * WHAT: Makes the odd side flash white.
	 * FUNCTION: Stores how white, and the random number a side needs.
	 * WHY: Cut gems and ice have a few sides that catch the light, wherever they face.
	 * PRE: from is 0 to 1.
	 * POST: Both are set.
	 * RETURN: this
	 * THROWS: Nothing.
	 */
	Tone sparkling(double amount, double from)
	{
		sparkle = amount;
		sparkleFrom = from;
		return this;
	}
}
