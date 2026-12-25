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
 * One item on its way to a pile: what it is, where it comes from, and who is standing where. Ten skills send items to
 * piles. One object is easier to get right than a list of fifteen numbers.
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
	/** Whether it comes out of the sea beside a boat, so it starts over the water and not over a tile. */
	boolean isFromSea;
	/** Whether you're on a boat, which has one pile for each job. */
	boolean isOnBoat;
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

	/** Starts an arrival. */
	Arrival(Activity activity, int itemId, String name)
	{
		this.activity = Checks.notNull(activity, "activity");
		this.itemId = itemId;
		this.name = name == null || name.isEmpty() ? "Item" : name;
	}

	/** Sets where it starts and how high it arcs. */
	Arrival from(double[] start, double arc)
	{
		from = Checks.notNull(start, "start");
		peak = arc;
		return this;
	}

	/** Sets what it came from. */
	Arrival outOf(double midX, double midY, int size)
	{
		work = Spots.of(midX, midY);
		workSize = size;
		return this;
	}

	/** Sets how many, which find, and when. */
	Arrival count(int many, RareTier found, double time)
	{
		quantity = Math.max(1, many);
		tier = found;
		now = time;
		return this;
	}

	/** Has the hook lift it out of the sea first. */
	Arrival hauledFrom(double[] place)
	{
		sea = place;
		return this;
	}
}
