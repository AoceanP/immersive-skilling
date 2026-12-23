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
 * One rule for painting the sides of an item: how light, how colourful and how shiny each one gets. Bark, stone, scales
 * and metal need the same sums with other numbers, so each material is only a list.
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

	/** Starts a rule with only its lightness. */
	Tone(double base)
	{
		this.base = base;
	}

	/** Lets the hue wander and adds colour. */
	Tone tinted(double swing, double added)
	{
		hueSwing = swing;
		colour = added;
		return this;
	}

	/** Makes the item darker at the bottom and lighter at the top. */
	Tone rising(double atTop)
	{
		heightLight = atTop;
		return this;
	}

	/** Makes each side a little different from the next. */
	Tone grained(double amount, double middle)
	{
		grain = amount;
		grainMiddle = middle;
		return this;
	}

	/** Lightens the sides that face the light. */
	Tone lit(double amount, double up, double west)
	{
		light = amount;
		lightUp = up;
		lightWest = west;
		return this;
	}

	/** Adds a bright patch where the light would bounce off. */
	Tone shiny(double amount, double power, double up, double west, double south)
	{
		shine = amount;
		shinePower = power;
		shineUp = up;
		shineWest = west;
		shineSouth = south;
		return this;
	}

	/** Makes the odd side flash white. */
	Tone sparkling(double amount, double from)
	{
		sparkle = amount;
		sparkleFrom = from;
		return this;
	}
}
