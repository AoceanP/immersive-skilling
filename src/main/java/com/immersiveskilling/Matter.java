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
 * WHAT: What something is made of, for the HD look's paint.
 * FUNCTION: Each material has a rule for the item's main colour, one for its other colours, and one for its
 * brightest colour, such as the pale ends of a log.
 * WHY: The game gives most items two or three flat colours. A rule per material makes bark look like bark and
 * metal like metal, while the item keeps its own shape and colours.
 * PRE: Not applicable.
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: Nothing.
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

	/**
	 * WHAT: Makes a material from its three rules.
	 * FUNCTION: Stores them.
	 * WHY: See the enum.
	 * PRE: None is null.
	 * POST: The material is ready.
	 * RETURN: Nothing (a constructor).
	 * THROWS: Nothing.
	 */
	Matter(Tone main, Tone other, Tone brightest)
	{
		this.main = main;
		this.other = other;
		this.brightest = brightest;
	}

	/**
	 * WHAT: The rule for bark and weathered wood.
	 * FUNCTION: A strong grain, a little hue, and lighter towards the top.
	 * WHY: Both of a log's darker colours use it.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: a new rule
	 * THROWS: Nothing.
	 */
	private static Tone bark()
	{
		return new Tone(0.66).tinted(2.4, 0).rising(0.26).grained(0.8, 0.36);
	}

	/**
	 * WHAT: The rule for the metal or coal in a lump of ore.
	 * FUNCTION: More colour, and a shine on the sides that face up.
	 * WHY: The vein is what tells one ore from another, so it should be seen first.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: a new rule
	 * THROWS: Nothing.
	 */
	private static Tone vein()
	{
		return new Tone(0.92).tinted(0, 0.16).grained(0.4, 0.5).lit(0.4, 1, 0).shiny(0.35, 6, 1, 0, 0);
	}

	/**
	 * WHAT: The rule for fish skin.
	 * FUNCTION: Light from above and a small, strong shine towards the south.
	 * WHY: Wet things shine in one tight spot.
	 * PRE: base is above 0.
	 * POST: Nothing changes.
	 * RETURN: a new rule
	 * THROWS: Nothing.
	 */
	private static Tone scales(double base)
	{
		return new Tone(base).tinted(0, 0.06).grained(0.2, 0.5).lit(0.5, 1, 0).shiny(0.75, 8, 0.8, 0, 0.5);
	}

	/**
	 * WHAT: The rule for metal.
	 * FUNCTION: A big difference between lit and unlit sides, and a shine on the edge between.
	 * WHY: Contrast is what makes metal look like metal.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: a new rule
	 * THROWS: Nothing.
	 */
	private static Tone polished()
	{
		return new Tone(0.55).tinted(0, 0.06).grained(0.1, 0.5).lit(0.62, 0.75, 0.5).shiny(0.55, 5, 0.7, 0.7, 0);
	}

	/**
	 * WHAT: The rule for a cut gem.
	 * FUNCTION: A shade of its own for every side, with one in five flashing white.
	 * WHY: That's how a cut stone splits the light.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: a new rule
	 * THROWS: Nothing.
	 */
	private static Tone cut()
	{
		return new Tone(0.66).tinted(2, 0.18).grained(0.75, 0).sparkling(0.45, 0.8);
	}

	/**
	 * WHAT: The rule for leaves.
	 * FUNCTION: The hue wanders the most of all, and the top is lighter than the bottom.
	 * WHY: No two leaves are quite the same green.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: a new rule
	 * THROWS: Nothing.
	 */
	private static Tone leafy()
	{
		return new Tone(0.62).tinted(5, 0.08).rising(0.3).grained(0.4, 0.4);
	}

	/**
	 * WHAT: The rule for smooth skin and glass.
	 * FUNCTION: A soft rise from dark to light and one small highlight.
	 * WHY: Round, smooth things have no grain, only shading.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: a new rule
	 * THROWS: Nothing.
	 */
	private static Tone smooth()
	{
		return new Tone(0.6).tinted(1.6, 0.06).rising(0.5).grained(0.14, 0.5).shiny(0.45, 10, 0.7, 0.6, 0);
	}

	/**
	 * WHAT: The rule for cloth and leather.
	 * FUNCTION: Folds that are lighter on top, and no shine.
	 * WHY: Cloth is dull, which sets off whatever lies in it.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: a new rule
	 * THROWS: Nothing.
	 */
	private static Tone woven()
	{
		return new Tone(0.68).tinted(0, 0.03).rising(0.36).grained(0.2, 0.5);
	}

	/**
	 * WHAT: The rule for the bright parts of ice.
	 * FUNCTION: Light, with four sides in ten flashing white.
	 * WHY: Broken ice glitters all over.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: a new rule
	 * THROWS: Nothing.
	 */
	private static Tone frost()
	{
		return new Tone(1).tinted(0, 0.1).grained(0.5, 0.3).sparkling(0.4, 0.6);
	}
}
