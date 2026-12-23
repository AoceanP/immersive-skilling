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
 * What something is made of, for the HD look's paint. The game gives most items two or three flat colours. A rule per
 * material makes bark look like bark and metal like metal, while the item keeps its own shape and colours.
 */
enum Matter
{
	/** Logs, planks and wooden containers: bark with a grain and pale cut ends. */
	WOOD(bark(), bark(), new Tone(1.45).grained(0.35, 0.5)),
	/** Ore: rough dark rock, and a vein that catches the light. */
	ROCK(new Tone(0.62).tinted(0, -0.06).rising(0.24).grained(0.42, 0.4), vein(), vein()),
	/** Fish: a light back, dark sides and a wet shine. */
	FISH(scales(0.52), scales(0.78), scales(0.78)),
	/** Bars, armour and tools: bright edges and dark sides. */
	METAL(polished(), polished(), polished()),
	/** Cut gems: every side its own shade, and a few that flash. */
	GEM(cut(), cut(), cut()),
	/** Herbs and leaves: fresh on top, dark underneath. */
	LEAF(leafy(), leafy(), leafy()),
	/** Fruit, vegetables, baked food, pottery and glass: smooth, with one soft highlight. */
	FRUIT(smooth(), smooth(), smooth()),
	/** Sacks, leather and anything without a rule of its own. */
	CLOTH(woven(), woven(), woven()),
	/** The ice in a fish crate: blue-white, with a few bright faces. */
	ICE(new Tone(0.66).tinted(1.5, 0.04).rising(0.24).grained(0.34, 0.4), frost(), frost());

	/** The rule for the colour most of the item's sides have. */
	final Tone main;
	/** The rule for its other colours. */
	final Tone other;
	/** The rule for its brightest colour. */
	final Tone brightest;

	/** Makes a material from its three rules. */
	Matter(Tone main, Tone other, Tone brightest)
	{
		this.main = main;
		this.other = other;
		this.brightest = brightest;
	}

	/** The rule for bark and weathered wood. */
	private static Tone bark()
	{
		return new Tone(0.66).tinted(2.4, 0).rising(0.26).grained(0.8, 0.36);
	}

	/** The rule for the metal or coal in a lump of ore. */
	private static Tone vein()
	{
		return new Tone(0.92).tinted(0, 0.16).grained(0.4, 0.5).lit(0.4, 1, 0).shiny(0.35, 6, 1, 0, 0);
	}

	/** The rule for fish skin. */
	private static Tone scales(double base)
	{
		return new Tone(base).tinted(0, 0.06).grained(0.2, 0.5).lit(0.5, 1, 0).shiny(0.75, 8, 0.8, 0, 0.5);
	}

	/** The rule for metal. */
	private static Tone polished()
	{
		return new Tone(0.55).tinted(0, 0.06).grained(0.1, 0.5).lit(0.62, 0.75, 0.5).shiny(0.55, 5, 0.7, 0.7, 0);
	}

	/** The rule for a cut gem. */
	private static Tone cut()
	{
		return new Tone(0.66).tinted(2, 0.18).grained(0.75, 0).sparkling(0.45, 0.8);
	}

	/** The rule for leaves. */
	private static Tone leafy()
	{
		return new Tone(0.62).tinted(5, 0.08).rising(0.3).grained(0.4, 0.4);
	}

	/** The rule for smooth skin and glass. */
	private static Tone smooth()
	{
		return new Tone(0.6).tinted(1.6, 0.06).rising(0.5).grained(0.14, 0.5).shiny(0.45, 10, 0.7, 0.6, 0);
	}

	/** The rule for cloth and leather. */
	private static Tone woven()
	{
		return new Tone(0.68).tinted(0, 0.03).rising(0.36).grained(0.2, 0.5);
	}

	/** The rule for the bright parts of ice. */
	private static Tone frost()
	{
		return new Tone(1).tinted(0, 0.1).grained(0.5, 0.3).sparkling(0.4, 0.6);
	}
}
