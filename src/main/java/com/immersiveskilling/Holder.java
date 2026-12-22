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

import net.runelite.api.gameval.ItemID;

/**
 * WHAT: The containers the HD look puts things in: an ice crate for fish, an open bag for ore, and so on.
 * FUNCTION: Each is one of the game's own item models with a size for this plugin. of() picks one, and
 * growthFor() makes it bigger for a big item.
 * WHY: Every skill gets the thing you'd really use. They're the game's own models, so they fit the world.
 * PRE: Not applicable.
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: Nothing.
 */
enum Holder
{
	/** Fishing: a crate of ice. */
	ICE_CRATE(ItemID.FISH_CRATE_EMPTY, 72, 1.2, 0.62, 38, Matter.ICE),
	/** Salvage, potions and pots: the same crate, with its ice turned to wood. */
	PACKING_CRATE(ItemID.FISH_CRATE_EMPTY, 72, 1.2, 0.56, 34, Matter.WOOD),
	/** Ore, clay and coal: an open coal bag. */
	ORE_SACK(ItemID.COAL_BAG_OPEN, 44, 2.35, 1.45, 38, Matter.CLOTH),
	/** Gems and jewellery: an open gem bag. */
	GEM_SACK(ItemID.GEM_BAG_OPEN, 44, 2.3, 1.35, 35, Matter.CLOTH),
	/** Herbs: an open herb sack. */
	HERB_SACK(ItemID.SLAYER_HERB_SACK_OPEN, 55, 1.7, 1.05, 35, Matter.CLOTH),
	/** Fruit, vegetables, leather and caps: a basket. */
	HARVEST_BASKET(ItemID.BASKET_EMPTY, 31, 3.1, 1.95, 30, Matter.WOOD),
	/** Bars, smithed and fletched things: a barrel cut low. */
	WOODEN_TUB(ItemID.THMINEBARREL_EMPTY, 74, 1.32, 0.3, 23, Matter.WOOD),
	/** Food: a big serving bowl. */
	SERVING_BOWL(ItemID.BOWL_EMPTY, 54, 1.95, 1.2, 15, Matter.WOOD);

	/** The widest a container may get, in local units. A tile is 128, so it never pokes into the next one. */
	static final double WIDEST = 120;
	/** The furthest any corner of one may reach from the middle of its tile. */
	static final double CORNER_REACH = 62;
	/** The share of an item's length a container grows to. */
	static final double LENGTH_SHARE = 0.8;
	/** How much of a container's width is open at the top. */
	static final double OPEN_SHARE = 0.84;

	/** The item whose model it is. */
	final int itemId;
	/** The model's own width, in local units. */
	final double width;
	/** How much wider than its model it normally is. */
	final double normalGrowth;
	/** How much taller than its model it is. */
	final double tallness;
	/** How high above the ground the first things in it rest. */
	final double restHeight;
	/** What it's made of, for the paint. */
	final Matter matter;

	/**
	 * WHAT: Makes a container.
	 * FUNCTION: Stores its model and sizes.
	 * WHY: See the enum.
	 * PRE: Every number is above 0.
	 * POST: The container is ready.
	 * RETURN: Nothing (a constructor).
	 * THROWS: Nothing.
	 */
	Holder(int itemId, double width, double normalGrowth, double tallness, double restHeight, Matter matter)
	{
		this.itemId = itemId;
		this.width = width;
		this.normalGrowth = normalGrowth;
		this.tallness = tallness;
		this.restHeight = restHeight;
		this.matter = matter;
	}

	/**
	 * WHAT: The container an item goes in.
	 * FUNCTION: Goes by the skill, and by the name where one skill gives different things.
	 * WHY: Herbs in a sack and cabbages in a basket look right; the other way round doesn't.
	 * PRE: activity isn't null; name may be.
	 * POST: Nothing changes.
	 * RETURN: the container, or null for logs and roots, which are stacked on the ground
	 * THROWS: NullPointerException if activity is null.
	 */
	static Holder of(Activity activity, String name)
	{
		switch (activity)
		{
			case WOODCUTTING:
				return Activity.isStacked(name) ? null : HARVEST_BASKET;
			case FISHING:
				return Stuff.is(Stuff.HERB_NAME, name) ? HARVEST_BASKET : ICE_CRATE;
			case MINING:
				return Stuff.is(Stuff.GEM_NAME, name) ? GEM_SACK : ORE_SACK;
			case FARMING:
				return Stuff.is(Stuff.HERB_NAME, name) ? HERB_SACK : HARVEST_BASKET;
			case CRAFTING:
				return craftedIn(Stuff.of(activity, name));
			case COOKING:
				return SERVING_BOWL;
			case SAILING:
			case HERBLORE:
				return PACKING_CRATE;
			default:
				return WOODEN_TUB;
		}
	}

	/**
	 * WHAT: The container for something crafted.
	 * FUNCTION: Goes by how it behaves: gems, glass, wood or cloth.
	 * WHY: Crafting makes more kinds of things than any other skill.
	 * PRE: stuff isn't null.
	 * POST: Nothing changes.
	 * RETURN: the container
	 * THROWS: Nothing.
	 */
	private static Holder craftedIn(Stuff stuff)
	{
		return stuff == Stuff.GEM ? GEM_SACK
			: stuff == Stuff.POTION ? PACKING_CRATE
			: stuff == Stuff.SHAVINGS ? WOODEN_TUB : HARVEST_BASKET;
	}

	/**
	 * WHAT: How much bigger than its model this container is for a given item.
	 * FUNCTION: Its normal size, or enough to hold most of the item, but never past its tile.
	 * WHY: A shark is far longer than the normal crate. The crate grows first, so the shark hardly has to shrink.
	 * PRE: own is the container's own shape; longest is 0 or more.
	 * POST: Nothing changes.
	 * RETURN: the growth, where 1 is the model's own size
	 * THROWS: NullPointerException if own is null.
	 */
	double growthFor(ItemMesh own, double longest)
	{
		double wanted = Math.max(normalGrowth, Math.min(WIDEST / width, longest / width * LENGTH_SHARE));
		return Math.min(CORNER_REACH / own.reach, wanted);
	}

	/**
	 * WHAT: How wide the opening is.
	 * FUNCTION: Its width at that growth, less the rim.
	 * WHY: What fits side by side depends on it.
	 * PRE: growth is above 0.
	 * POST: Nothing changes.
	 * RETURN: the width in local units
	 * THROWS: Nothing.
	 */
	double openingAt(double growth)
	{
		return width * growth * OPEN_SHARE;
	}
}
