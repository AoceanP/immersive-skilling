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
import java.util.Locale;

/**
 * WHAT: The five kinds of rare find, from the most common to the rarest.
 * FUNCTION: Each has its name, how rare it is next to a golden one, the colour of its light and the colours its
 * item is drawn in. pick() turns one random number into a find or none.
 * WHY: Everything that differs between them is here, so the pile, the sparkles, the pop, the log and the panel
 * can never disagree.
 * PRE: Not applicable.
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: Nothing.
 */
enum RareTier
{
	/** Cool white metal. */
	SILVER("Silver", 256, 0xC8D4E0, 0x4C5764, 0xF6FAFF, 0.14, 2.4),
	/** The one every version before 1.11.0 had. */
	GOLDEN("Golden", 512, 0xFFD84A, 0x8A5C0E, 0xFFE270, 0.22, 1.6),
	/** Clear blue-green, with every side its own shade. */
	CRYSTAL("Crystal", 1024, 0x6FE8DA, 0x0C6468, 0xDCFFF8, 0.24, 1.2),
	/** Black crust with glowing cracks that pulse. */
	MOLTEN("Molten", 2500, 0xFF7A2A, 0x140D0B, 0x54342A, 0.34, 0),
	/** Night blue with stars that twinkle. */
	CELESTIAL("Celestial", 5000, 0x9DBBFF, 0x0B1038, 0x4C5CC0, 0.34, 0.7);

	/** How many pictures a moving one goes through before it repeats. */
	static final int FRAME_COUNT = 8;
	/** How many of those it shows a second. */
	static final double FRAMES_EACH_SECOND = 6;

	/** Its name, as players see it. */
	private final String title;
	/** One in this many when golden is 1 in 512, which is the normal setting. */
	private final int usualOdds;
	/** The colour of its light and its pop, as 0xRRGGBB. */
	final int lightRgb;
	/** The darkest its item gets, as 0xRRGGBB. */
	final int darkRgb;
	/** The brightest its item gets, as 0xRRGGBB. */
	final int brightRgb;
	/** How strongly it glows while it lies on a pile, 0 to 1. */
	final double glow;
	/** A star shows on it every so many seconds; 0 for never. */
	final double starEvery;

	/**
	 * WHAT: Makes one kind of find.
	 * FUNCTION: Stores its name, odds and colours.
	 * WHY: See the enum.
	 * PRE: usualOdds is above 1.
	 * POST: The kind is ready.
	 * RETURN: Nothing (a constructor).
	 * THROWS: Nothing.
	 */
	RareTier(String title, int usualOdds, int lightRgb, int darkRgb, int brightRgb, double glow, double starEvery)
	{
		this.title = title;
		this.usualOdds = usualOdds;
		this.lightRgb = lightRgb;
		this.darkRgb = darkRgb;
		this.brightRgb = brightRgb;
		this.glow = glow;
		this.starEvery = starEvery;
	}

	/**
	 * WHAT: Its name.
	 * FUNCTION: Returns the title.
	 * WHY: The panel and the pop show it.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the name, such as "Molten"
	 * THROWS: Nothing.
	 */
	String getTitle()
	{
		return title;
	}

	/**
	 * WHAT: How rare it is at the player's setting.
	 * FUNCTION: The setting is the odds of a golden one; the others keep their distance from it.
	 * WHY: One setting changes all five, so a player who wants more rare moments gets more of every kind.
	 * PRE: goldenOdds is above 0.
	 * POST: Nothing changes.
	 * RETURN: N, for one in N
	 * THROWS: IllegalArgumentException if goldenOdds is below 1.
	 */
	int oddsWhen(int goldenOdds)
	{
		return Math.toIntExact((long) Checks.atLeast(goldenOdds, 1, "goldenOdds") * usualOdds / GOLDEN.usualOdds);
	}

	/**
	 * WHAT: Its odds in words.
	 * FUNCTION: Writes "1 in N" with commas.
	 * WHY: The panel and the pop show the same words.
	 * PRE: goldenOdds is above 0.
	 * POST: Nothing changes.
	 * RETURN: such as "1 in 2,500"
	 * THROWS: As oddsWhen().
	 */
	String oddsText(int goldenOdds)
	{
		return String.format(Locale.US, "1 in %,d", oddsWhen(goldenOdds));
	}

	/**
	 * WHAT: Whether its colours move.
	 * FUNCTION: True for the two rarest.
	 * WHY: The cracks pulse and the stars twinkle; the others stand still and need one picture.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: true if it has FRAME_COUNT pictures
	 * THROWS: Nothing.
	 */
	boolean isMoving()
	{
		return this == MOLTEN || this == CELESTIAL;
	}

	/**
	 * WHAT: Which picture it shows at a moment.
	 * FUNCTION: Counts FRAMES_EACH_SECOND and wraps round; always 0 for one that stands still.
	 * WHY: Every item of the same kind stays in step.
	 * PRE: now is in seconds and isn't below 0.
	 * POST: Nothing changes.
	 * RETURN: 0 to FRAME_COUNT - 1
	 * THROWS: Nothing.
	 */
	int frameAt(double now)
	{
		return isMoving() ? (int) (long) (now * FRAMES_EACH_SECOND % FRAME_COUNT) : 0;
	}

	/**
	 * WHAT: Turns one random number into a find, or none.
	 * FUNCTION: Gives each kind its own stretch of 0 to 1, as wide as its odds, rarest first.
	 * WHY: One roll per item keeps every "1 in N" exactly true, and never gives two at once.
	 * PRE: roll is 0 or more and below 1. goldenOdds is above 0.
	 * POST: Nothing changes.
	 * RETURN: the find, or null for an ordinary item
	 * THROWS: IllegalArgumentException if a number is out of range.
	 */
	static RareTier pick(double roll, int goldenOdds, boolean allKinds)
	{
		double left = Checks.inRange(roll, 0, 1, "roll");
		if (!allKinds)
		{
			return left < 1.0 / GOLDEN.oddsWhen(goldenOdds) ? GOLDEN : null;
		}
		for (int i = values().length - 1; i >= 0; i--)
		{
			double share = 1.0 / values()[i].oddsWhen(goldenOdds);
			if (left < share)
			{
				return values()[i];
			}
			left -= share;
		}
		return null;
	}

	/**
	 * WHAT: The kind with a name.
	 * FUNCTION: Looks for the title, whatever its capitals.
	 * WHY: The saved log stores names, so a new kind added later can't change what an old save means.
	 * PRE: None; null is fine.
	 * POST: Nothing changes.
	 * RETURN: the kind, or null if there's none by that name
	 * THROWS: Nothing.
	 */
	static RareTier named(String title)
	{
		for (RareTier each : values())
		{
			if (each.title.equalsIgnoreCase(title))
			{
				return each;
			}
		}
		return null;
	}
}
