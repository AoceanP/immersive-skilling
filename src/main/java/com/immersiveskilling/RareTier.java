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
 * The five kinds of rare find, from the most common to the rarest. Everything that differs between them is here, so the
 * pile, the sparkles, the pop, the log and the panel can never disagree.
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

	/** Makes one kind of find. */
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

	/** Its name. */
	String getTitle()
	{
		return title;
	}

	/** How rare it is at the player's setting. */
	int oddsWhen(int goldenOdds)
	{
		return Math.toIntExact((long) Checks.atLeast(goldenOdds, 1, "goldenOdds") * usualOdds / GOLDEN.usualOdds);
	}

	/** Its odds in words. */
	String oddsText(int goldenOdds)
	{
		return String.format(Locale.US, "1 in %,d", oddsWhen(goldenOdds));
	}

	/** Whether its colours move. */
	boolean isMoving()
	{
		return this == MOLTEN || this == CELESTIAL;
	}

	/** Which picture it shows at a moment. */
	int frameAt(double now)
	{
		return isMoving() ? (int) (long) (now * FRAMES_EACH_SECOND % FRAME_COUNT) : 0;
	}

	/** Turns one random number into a find, or none. */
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

	/** The kind with a name. */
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
