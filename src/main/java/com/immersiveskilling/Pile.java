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

import com.immersiveskilling.kit.props.Prop;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * WHAT: One pile: where it is, what it's in, what lies on it, and how many of each thing you've really got.
 * FUNCTION: Piles fills it. label() writes the words you see when you hover it.
 * WHY: The number of things shown is kept apart from the number you got, so the label is right on a full pile too.
 * PRE: Made by Piles.
 * POST: Piles changes it as items land.
 * RETURN: Not applicable.
 * THROWS: Nothing.
 */
final class Pile
{
	/** Marks a pile that nobody has left. */
	static final double NOT_LEAVING = Double.POSITIVE_INFINITY;
	/** The most kinds the label lists before it says "more". */
	static final int LABEL_KINDS = 3;

	/** Its number, for the kit. */
	final int id;
	/** What you were doing. */
	final Activity activity;
	/** What it was made for, so more of it comes back here. */
	final String resource;
	/** The tile you stood on. */
	final long stand;
	/** Its middle, east. */
	final double x;
	/** Its middle, north. */
	final double y;
	/** Its floor. */
	final int plane;
	/** The world or boat it's in. */
	final int view;
	/** How it's turned: a quarter, half or whole turn. */
	final int turn;
	/** How big it is: 1, or less when there's only room at your heels. */
	final double scale;

	/** The container, or null for a loose pile. */
	Holder holder;
	/** How big the container is next to its model. */
	double growth;
	/** The container's model in the world, or null. */
	Prop holderProp;
	/** What lies on it, in the order it landed. */
	final List<Resting> resting = new ArrayList<>();
	/** How each item is packed, by its id. */
	final Map<Integer, Packing> packings = new HashMap<>();
	/** How many you got of each thing, by name. */
	final Map<String, Integer> kinds = new LinkedHashMap<>();
	/** How many you got altogether. */
	int total;
	/** How many things were thrown at it, so no two throws in a row are alike. */
	int sent;
	/** How many of the last item can lie on it. */
	int mostShown;
	/** When the last item was sent to it. */
	double lastUsed;
	/** When the last item landed on it. */
	double lastLanded;
	/** When it's cleared away because you left; NOT_LEAVING while you're near. */
	double leavesAt = NOT_LEAVING;
	/** True once you've opened the bank, so coming closer again doesn't keep it. */
	boolean isDone;

	/**
	 * WHAT: One thing lying on a pile.
	 * FUNCTION: Holds its model, place and kind.
	 * WHY: A rare find swaps with the top one, and the sparkles need to know where things are.
	 * PRE: Made by Piles.
	 * POST: It never changes.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	static final class Resting
	{
		/** Its model in the world. */
		final Prop prop;
		/** Which place on the pile it has. */
		final int index;
		/** Where it lies: {east, north, height}. */
		final double[] at;
		/** The rare find it is, or null. */
		final RareTier tier;
		/** What it's made of, for its sparkle. */
		final Matter matter;
		/** How far from its middle a sparkle may show, in local units ... */
		final double reach;
		/** ... and how high above its spot. */
		final double top;
		/** When it lies still. */
		final double restsAt;

		/**
		 * WHAT: Stores one thing.
		 * FUNCTION: Sets the fields.
		 * WHY: See Resting.
		 * PRE: prop and at aren't null.
		 * POST: It's ready.
		 * RETURN: Nothing (a constructor).
		 * THROWS: Nothing.
		 */
		Resting(Prop prop, int index, double[] at, RareTier tier, Matter matter, double[] size, double restsAt)
		{
			this.prop = prop;
			this.index = index;
			this.at = at;
			this.tier = tier;
			this.matter = matter;
			this.reach = size[0];
			this.top = size[1];
			this.restsAt = restsAt;
		}
	}

	/**
	 * WHAT: Makes an empty pile.
	 * FUNCTION: Stores its place.
	 * WHY: Piles picks the place first and fills it after.
	 * PRE: scale is above 0.
	 * POST: Nothing lies on it.
	 * RETURN: Nothing (a constructor).
	 * THROWS: Nothing.
	 */
	Pile(int id, Activity activity, String resource, long stand, double x, double y, int plane, int view, int turn,
		double scale)
	{
		this.id = id;
		this.activity = activity;
		this.resource = resource;
		this.stand = stand;
		this.x = x;
		this.y = y;
		this.plane = plane;
		this.view = view;
		this.turn = turn;
		this.scale = scale;
	}

	/**
	 * WHAT: Counts what you got.
	 * FUNCTION: Adds to that kind and to the total.
	 * WHY: See Pile.
	 * PRE: many is 1 or more.
	 * POST: Both are higher.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void count(String name, int many)
	{
		kinds.merge(name, many, Integer::sum);
		total += many;
	}

	/**
	 * WHAT: The words you see when you hover it.
	 * FUNCTION: Lists each kind with its number, the most first. After LABEL_KINDS it says how many more there are.
	 * WHY: "5 Iron ore, 1 Coal" is what's really there. It used to name only the last thing.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the words; "" for an empty pile
	 * THROWS: Nothing.
	 */
	String label()
	{
		List<Map.Entry<String, Integer>> sorted = new ArrayList<>(kinds.entrySet());
		// The sort keeps the order they first landed in when two have the same number.
		sorted.sort(Map.Entry.<String, Integer>comparingByValue().reversed());
		String words = sorted.stream().limit(LABEL_KINDS)
			.map(each -> String.format("%,d %s", each.getValue(), each.getKey())).collect(Collectors.joining(", "));
		int more = sorted.stream().skip(LABEL_KINDS).mapToInt(Map.Entry::getValue).sum();
		return more > 0 ? words + String.format(", %,d more", more) : words;
	}
}
