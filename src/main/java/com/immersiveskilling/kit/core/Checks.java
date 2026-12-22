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
 * WHAT: Small argument checks for every Immersive plugin, each with a clear message.
 * FUNCTION: Every check works the same way:
 * 1. You pass in the value, any limits it needs, and a short name for the value ("amount", "radius", "life").
 * 2. If the value is fine, you get the same value straight back, so a check fits inside an assignment:
 *    double life = Checks.above(seconds, 0, "life");
 * 3. If it isn't, it throws with a message that names the value, says what was expected, and shows what arrived,
 *    for example "count must be at least 1, not 0".
 * The decimal checks (atLeast, above and notNegative) also refuse NaN and infinity, which would otherwise slip
 * through a plain "<" comparison and quietly break the maths further down.
 * WHY: Troubleshooting. A visual plugin rarely crashes; it just shows the wrong thing, or nothing. A check at the
 * front door of a method turns "the effect silently vanished" into one debug log line that names the bad value.
 * The throw should never reach the player: each plugin runs game events inside a guard (such as safely()) and
 * draws inside a guarded render(), and those catch it, log it at debug level and carry on.
 * PRE: Not applicable. Holds no state, so it's safe from any thread.
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: Not applicable; see each method.
 */
public final class Checks
{
	/**
	 * WHAT: A private constructor, so nobody makes a Checks object.
	 * FUNCTION: It's empty on purpose; the class only has static helpers.
	 * WHY: There's nothing to create, only checks to call.
	 * PRE: None.
	 * POST: Nothing changes; this is never called.
	 * RETURN: Nothing (a constructor).
	 * THROWS: Nothing.
	 */
	private Checks()
	{
	}

	/**
	 * WHAT: Makes sure a value isn't null.
	 * FUNCTION: It hands value straight back, or throws if it's null. The message is only joined together when the
	 * check fails, as long as the caller passes a plain name rather than building one.
	 * WHY: A null caught at the front door says exactly which argument was missing. Left alone, it would fail a few
	 * lines later with a bare NullPointerException that doesn't say what was null.
	 * PRE: name is a short name for the value, for the message.
	 * POST: Nothing changes.
	 * RETURN: value, unchanged
	 * THROWS: NullPointerException if value is null, with a message like "kind can't be null".
	 */
	public static <T> T notNull(T value, String name)
	{
		if (value == null)
		{
			throw new NullPointerException(name + " can't be null");
		}
		return value;
	}

	/**
	 * WHAT: Makes sure something that had to be set up beforehand is there.
	 * FUNCTION: It hands value straight back, or throws if it's null. The message is only joined together when it's
	 * needed for a throw.
	 * WHY: A missing recipe or particle kind isn't a bad argument: the plugin forgot a step at startup. The message
	 * says which one it forgot.
	 * PRE: what says what is missing and owner says for which one, for the message.
	 * POST: Nothing changes.
	 * RETURN: value, unchanged
	 * THROWS: IllegalStateException if value is null, with a message like "no style recipe was set for CHOP".
	 */
	public static <T> T wasSet(T value, String what, Object owner)
	{
		if (value == null)
		{
			throw new IllegalStateException("no " + what + " was set for " + owner);
		}
		return value;
	}

	/**
	 * WHAT: Makes sure a whole number is at least a minimum.
	 * FUNCTION: It hands value straight back if value >= min, and throws otherwise.
	 * WHY: A count below its minimum is a bug. Reporting it is better than drawing nothing.
	 * PRE: name is a short name for the value, for the message.
	 * POST: Nothing changes.
	 * RETURN: value, unchanged
	 * THROWS: IllegalArgumentException if value is below min, e.g. "count must be at least 1, not 0".
	 */
	public static int atLeast(int value, int min, String name)
	{
		if (value < min)
		{
			throw new IllegalArgumentException(name + " must be at least " + min + ", not " + value);
		}
		return value;
	}

	/**
	 * WHAT: Makes sure a whole number is an exact multiple of a unit.
	 * FUNCTION: It hands value straight back if it divides by unit with nothing left over, and throws otherwise.
	 * WHY: A flat list of x, y and z numbers must hold whole corners; one stray number would bend every face.
	 * PRE: unit is 1 or more; name is a short name for the value, for the message.
	 * POST: Nothing changes.
	 * RETURN: value, unchanged
	 * THROWS: IllegalArgumentException if unit is below 1, or if value isn't a multiple of it, e.g. "corners.length
	 * must be a multiple of 3, not 10".
	 */
	public static int multipleOf(int value, int unit, String name)
	{
		atLeast(unit, 1, "unit");
		if (value % unit != 0)
		{
			throw new IllegalArgumentException(name + " must be a multiple of " + unit + ", not " + value);
		}
		return value;
	}

	/**
	 * WHAT: Makes sure a decimal number is a real number: not NaN and not infinite.
	 * FUNCTION: It hands value straight back if Double.isFinite() says so, and throws otherwise.
	 * WHY: A spot in the world can be any number, but a NaN or infinite one would send every particle of an effect
	 * off to nowhere, so the effects library refuses it where it comes in.
	 * PRE: name is a short name for the value, for the message.
	 * POST: Nothing changes.
	 * RETURN: value, unchanged
	 * THROWS: IllegalArgumentException if value is NaN or infinite.
	 */
	public static double finite(double value, String name)
	{
		if (!Double.isFinite(value))
		{
			throw new IllegalArgumentException(name + " must be a real number, not " + value);
		}
		return value;
	}

	/**
	 * WHAT: Makes sure a decimal number is a real number and at least a minimum.
	 * FUNCTION: It hands value straight back if it's finite and value >= min, and throws otherwise. The test is
	 * written as !(value >= min) on purpose: any comparison with NaN is false, so this form refuses NaN too.
	 * WHY: Times and sizes come from maths, and NaN or infinity there would fling things off screen or freeze them.
	 * PRE: name is a short name for the value, for the message.
	 * POST: Nothing changes.
	 * RETURN: value, unchanged
	 * THROWS: IllegalArgumentException if value is NaN, infinite or below min.
	 */
	public static double atLeast(double value, double min, String name)
	{
		if (!(value >= min) || Double.isInfinite(value))
		{
			throw new IllegalArgumentException(name + " must be a number of at least " + min + ", not " + value);
		}
		return value;
	}

	/**
	 * WHAT: Makes sure a decimal number is a real number and strictly above a floor.
	 * FUNCTION: It hands value straight back if it's finite and value > floor, and throws otherwise. Like the
	 * decimal atLeast(), the !(value > floor) form refuses NaN as well.
	 * WHY: Some values must never be zero, such as an effect size (0 would quietly draw nothing at all) or a
	 * particle's life, which other numbers are divided by.
	 * PRE: name is a short name for the value, for the message.
	 * POST: Nothing changes.
	 * RETURN: value, unchanged
	 * THROWS: IllegalArgumentException if value is NaN, infinite, or not above floor.
	 */
	public static double above(double value, double floor, String name)
	{
		if (!(value > floor) || Double.isInfinite(value))
		{
			throw new IllegalArgumentException(name + " must be a number above " + floor + ", not " + value);
		}
		return value;
	}

	/**
	 * WHAT: Makes sure a decimal number is a real number and 0 or more.
	 * FUNCTION: It hands value straight back if it's finite and value >= 0, and throws otherwise. The !(value >= 0)
	 * form refuses NaN as well.
	 * WHY: A delay can be 0 (at once) but never negative, since nothing can play before the moment it follows.
	 * PRE: name is a short name for the value, for the message.
	 * POST: Nothing changes.
	 * RETURN: value, unchanged
	 * THROWS: IllegalArgumentException if value is NaN, infinite or negative, for example
	 * "delay must be 0 or more, not -1.0".
	 */
	public static double notNegative(double value, String name)
	{
		if (!(value >= 0) || Double.isInfinite(value))
		{
			throw new IllegalArgumentException(name + " must be 0 or more, not " + value);
		}
		return value;
	}

	/**
	 * WHAT: Makes sure a whole number is inside a range, both ends included.
	 * FUNCTION: It hands value straight back if min <= value <= max, and throws otherwise.
	 * WHY: Percentages only make sense from 0 to 100. One outside that range is a bug that would otherwise show up
	 * as an effect that plays all the time, or never.
	 * PRE: min is at most max. name is a short name for the value, for the message.
	 * POST: Nothing changes.
	 * RETURN: value, unchanged
	 * THROWS: IllegalArgumentException if value is outside min..max, e.g. "percent must be 0 to 100, not 120".
	 */
	public static int inRange(int value, int min, int max, String name)
	{
		if (value < min || value > max)
		{
			throw new IllegalArgumentException(name + " must be " + min + " to " + max + ", not " + value);
		}
		return value;
	}

	/**
	 * WHAT: Checks a decimal is a real number from min to max, inclusive.
	 * FUNCTION: It hands value straight back if min <= value <= max, and throws otherwise. NaN fails every
	 * comparison, so it's refused too.
	 * WHY: Shares such as how much speed a landing keeps only make sense from 0 to 1; one outside that range would
	 * fling particles faster on every bounce.
	 * PRE: min is at most max. name is a short name for the value, for the message.
	 * POST: Nothing changes.
	 * RETURN: value, unchanged
	 * THROWS: IllegalArgumentException if value is NaN or outside min..max, e.g. "skidKeep must be a number from 0.0
	 * to 1.0, not 1.5".
	 */
	public static double inRange(double value, double min, double max, String name)
	{
		if (!(value >= min && value <= max))
		{
			throw new IllegalArgumentException(name + " must be a number from " + min + " to " + max + ", not "
				+ value);
		}
		return value;
	}
}
