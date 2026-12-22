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

/**
 * WHAT: One item on its way to a pile: what it is, where it comes from, and who is standing where.
 * FUNCTION: Holds the numbers. The setters add what only some arrivals have.
 * WHY: Ten skills send items to piles. One object is easier to get right than a list of fifteen numbers.
 * PRE: Built and used within one call.
 * POST: Piles only reads it.
 * RETURN: Not applicable.
 * THROWS: Nothing.
 */
final class Arrival
{
	/** What you were doing. */
	final Activity activity;
	/** The item. */
	final int itemId;
	/** Its name, for the label; never null. */
	final String name;
	/** How many you got. */
	int quantity = 1;
	/** Where it starts: {east, north, height}. */
	double[] from;
	/** How high it arcs. */
	double peak;
	/** The rare find it is, or null. */
	RareTier tier;
	/** Where the hook takes it out of the sea, {east, north, height}, or null for everything else. */
	double[] sea;
	/** The middle of what it came from, in local units: {east, north}. */
	double[] work;
	/** How many tiles wide that is; 0 when there's no such thing, as when you fletch. */
	int workSize;
	/** Your tile. */
	int standX;
	/** Your tile. */
	int standY;
	/** When it sets off. */
	double now;

	/**
	 * WHAT: Starts an arrival.
	 * FUNCTION: Stores the item.
	 * WHY: The setters fill in the rest.
	 * PRE: activity isn't null; name may be, and then the label calls it an item.
	 * POST: It comes from nowhere until from() is called.
	 * RETURN: Nothing (a constructor).
	 * THROWS: NullPointerException if activity is null.
	 */
	Arrival(Activity activity, int itemId, String name)
	{
		this.activity = Checks.notNull(activity, "activity");
		this.itemId = itemId;
		this.name = name == null || name.isEmpty() ? "Item" : name;
	}

	/**
	 * WHAT: Sets where it starts and how high it arcs.
	 * FUNCTION: Stores both.
	 * WHY: Fish leap high out of the water; ore only drops off the rock.
	 * PRE: start is {east, north, height}.
	 * POST: They're set.
	 * RETURN: this, so the setters chain
	 * THROWS: NullPointerException if start is null.
	 */
	Arrival from(double[] start, double arc)
	{
		from = Checks.notNull(start, "start");
		peak = arc;
		return this;
	}

	/**
	 * WHAT: Sets what it came from.
	 * FUNCTION: Stores its middle and its width.
	 * WHY: The pile goes beside it, and another item from it goes on the same pile.
	 * PRE: size is 0 or more; 0 means there's no such thing.
	 * POST: They're set.
	 * RETURN: this
	 * THROWS: Nothing.
	 */
	Arrival outOf(double midX, double midY, int size)
	{
		work = Spots.of(midX, midY);
		workSize = size;
		return this;
	}

	/**
	 * WHAT: Sets how many, which find, and when.
	 * FUNCTION: Stores them.
	 * WHY: They're the same for every skill.
	 * PRE: many is 1 or more; found is null for an ordinary item.
	 * POST: They're set.
	 * RETURN: this
	 * THROWS: Nothing.
	 */
	Arrival count(int many, RareTier found, double time)
	{
		quantity = Math.max(1, many);
		tier = found;
		now = time;
		return this;
	}

	/**
	 * WHAT: Has the hook lift it out of the sea first.
	 * FUNCTION: Stores the place.
	 * WHY: Salvage comes up beside the boat.
	 * PRE: place is {east, north, height}.
	 * POST: It's set.
	 * RETURN: this
	 * THROWS: Nothing.
	 */
	Arrival hauledFrom(double[] place)
	{
		sea = place;
		return this;
	}
}
