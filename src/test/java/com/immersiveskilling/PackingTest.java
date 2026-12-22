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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import net.runelite.api.gameval.ItemID;
import org.junit.Before;
import org.junit.Test;

/**
 * WHAT: Tests which container an item goes in, how big it gets and how things sit in it.
 * FUNCTION: Measures boxes of known sizes made by FakeGame.
 * WHY: "What if a shark is bigger than the crate" was asked before this was built.
 * PRE: None.
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: AssertionError when a check fails.
 */
public class PackingTest
{
	/** Something small, such as an ore. */
	private static final int SMALL_ITEM = 1;
	/** Something as long as a tile, such as a shark. */
	private static final int LONG_ITEM = 2;
	/** Something longer than a tile. */
	private static final int HUGE_ITEM = 3;
	/** The first of the containers' models. */
	private static final int FIRST_HOLDER = 100;
	/** Slack for comparing numbers. */
	private static final double TINY_SLACK = 1e-6;
	/** The most items a pile can be set to. */
	private static final int BIGGEST_PILE = 10;

	/** Measures the pretend models. */
	private ItemModels models;

	/**
	 * WHAT: Makes three items and every container.
	 * FUNCTION: Boxes of known sizes.
	 * WHY: Every test measures them.
	 * PRE: None.
	 * POST: models is ready.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Before
	public void setUp()
	{
		FakeGame game = new FakeGame();
		game.addBox(SMALL_ITEM, 26, 24, 18, 700);
		game.addBox(LONG_ITEM, 110, 40, 20, 900);
		game.addBox(HUGE_ITEM, 220, 60, 30, 900);
		for (Holder each : Holder.values())
		{
			game.addBox(FIRST_HOLDER + each.ordinal(), each.width, each.width, each.restHeight, 6000);
		}
		models = new ItemModels(game.getClient());
	}

	/**
	 * WHAT: A model's size is read off its corners.
	 * FUNCTION: Measures the small box.
	 * WHY: Everything else is built on these numbers.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void modelsAreMeasured()
	{
		ItemMesh mesh = models.mesh(SMALL_ITEM);
		assertEquals(26, mesh.length, TINY_SLACK);
		assertEquals(24, mesh.breadth, TINY_SLACK);
		assertEquals(18, mesh.tall, TINY_SLACK);
		assertEquals("It stands on the ground", 0, mesh.lowest, TINY_SLACK);
		assertNull("No such item", models.mesh(BIGGEST_PILE));
	}

	/**
	 * WHAT: A big item gets a bigger container, and no container leaves its tile.
	 * FUNCTION: Compares the crate for an ore and a shark, then tries every container with a huge item.
	 * WHY: The shark hardly has to shrink then.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void containersGrowForBigItems()
	{
		ItemMesh crate = models.mesh(FIRST_HOLDER + Holder.ICE_CRATE.ordinal());
		double small = Holder.ICE_CRATE.growthFor(crate, models.mesh(SMALL_ITEM).length);
		double large = Holder.ICE_CRATE.growthFor(crate, models.mesh(HUGE_ITEM).length);
		assertEquals(Holder.ICE_CRATE.normalGrowth, small, TINY_SLACK);
		assertTrue(large > small);
		for (Holder each : Holder.values())
		{
			ItemMesh own = models.mesh(FIRST_HOLDER + each.ordinal());
			assertTrue(each + " pokes out of its tile",
				own.reach * each.growthFor(own, models.mesh(HUGE_ITEM).length) <= Holder.CORNER_REACH + TINY_SLACK);
		}
	}

	/**
	 * WHAT: A shark stays close to its real size, and a huge item is made to fit.
	 * FUNCTION: Packs both in the crate.
	 * WHY: "It should be as close to the in-game version."
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void itemsKeepTheirSize()
	{
		assertEquals("Small things aren't touched", 1, packed(SMALL_ITEM, 6).scale, TINY_SLACK);
		assertTrue(packed(LONG_ITEM, 6).scale >= Packing.LEAST_SCALE);
		ItemMesh huge = models.mesh(HUGE_ITEM);
		assertTrue(huge.length * packed(HUGE_ITEM, 6).scale <= Packing.EDGE_REACH * 2 + TINY_SLACK);
	}

	/**
	 * WHAT: Fewer big items are shown than small ones, but always two or more when the setting allows.
	 * FUNCTION: Packs both at every pile size.
	 * WHY: Six sharks in one crate would be a tower.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void bigItemsShowFewer()
	{
		for (int cap = 1; cap <= BIGGEST_PILE; cap++)
		{
			assertEquals(cap, packed(SMALL_ITEM, cap).mostShown);
			int big = packed(LONG_ITEM, cap).mostShown;
			assertTrue("At " + cap, big <= cap && big >= Math.min(cap, 2));
		}
	}

	/**
	 * WHAT: Everything stays inside the tile and above the bottom of the container.
	 * FUNCTION: Checks each corner of each item in each place, in and out of a container.
	 * WHY: On a raft the next tile is the sea.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void nothingPokesOut()
	{
		int[] items = new int[2];
		items[0] = SMALL_ITEM;
		items[1] = LONG_ITEM;
		for (int item : items)
		{
			for (int cap = 1; cap <= BIGGEST_PILE; cap++)
			{
				check(packed(item, cap), item, Holder.ICE_CRATE.restHeight);
				for (PileLayout.Shape shape : PileLayout.Shape.values())
				{
					check(Packing.loose(shape, models.mesh(item), cap), item, 0);
				}
			}
		}
	}

	/**
	 * WHAT: Each skill has a container that suits it, and logs none.
	 * FUNCTION: Asks for one of each.
	 * WHY: "Something meaningful for each skill."
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void everySkillHasItsOwnContainer()
	{
		assertNull(Holder.of(Activity.WOODCUTTING, "Yew logs"));
		assertEquals(Holder.ICE_CRATE, Holder.of(Activity.FISHING, "Raw shark"));
		assertEquals(Holder.ORE_SACK, Holder.of(Activity.MINING, "Runite ore"));
		assertEquals(Holder.GEM_SACK, Holder.of(Activity.MINING, "Uncut diamond"));
		assertEquals(Holder.HERB_SACK, Holder.of(Activity.FARMING, "Grimy ranarr weed"));
		assertEquals(Holder.HARVEST_BASKET, Holder.of(Activity.FARMING, "Watermelon"));
		assertEquals(Holder.PACKING_CRATE, Holder.of(Activity.SAILING, "Small salvage"));
		assertEquals(Holder.PACKING_CRATE, Holder.of(Activity.HERBLORE, "Prayer potion(3)"));
		assertEquals(Holder.WOODEN_TUB, Holder.of(Activity.SMITHING, "Rune platebody"));
		assertEquals(Holder.GEM_SACK, Holder.of(Activity.CRAFTING, "Ruby ring"));
		assertEquals(Holder.HARVEST_BASKET, Holder.of(Activity.CRAFTING, "Green d'hide body"));
		assertEquals(Holder.SERVING_BOWL, Holder.of(Activity.COOKING, "Shark"));
		assertThrows(NullPointerException.class, () -> Holder.of(null, "Yew logs"));
	}

	/**
	 * WHAT: An item lands and is painted as what it's made of.
	 * FUNCTION: Asks for one of each kind.
	 * WHY: A cooked shark lands like food and still looks like a fish.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void itemsAreMadeOfTheRightThing()
	{
		assertEquals(Stuff.WOOD, Stuff.of(Activity.WOODCUTTING, "Yew logs"));
		assertEquals(Stuff.WATER, Stuff.of(Activity.FISHING, "Raw shark"));
		assertEquals(Stuff.HOT, Stuff.of(Activity.SMELTING, "Steel bar"));
		assertEquals(Matter.ROCK, Stuff.matterOf(Activity.MINING, "Iron ore"));
		assertEquals(Matter.GEM, Stuff.matterOf(Activity.MINING, "Uncut ruby"));
		assertEquals(Matter.FISH, Stuff.matterOf(Activity.COOKING, "Shark"));
		assertEquals(Matter.FRUIT, Stuff.matterOf(Activity.COOKING, "Meat pie"));
		assertEquals(Matter.FRUIT, Stuff.matterOf(Activity.COOKING, "Chopped onion"));
		assertNull("Meat has no scales", Stuff.matterOf(Activity.COOKING, "Cooked chicken"));
		assertNull(Stuff.matterByName("Raw bird meat"));
		assertEquals(Matter.FISH, Stuff.matterByName("Raw shark"));
		assertNull("A butterfly isn't a gem", Stuff.matterOf(Activity.HUNTER, "Ruby harvest"));
		assertEquals(Matter.METAL, Stuff.matterOf(Activity.CRAFTING, "Gold ring"));
		assertEquals(Matter.METAL, Stuff.matterOf(Activity.RUNECRAFT, "Air tiara"));
		assertEquals(Matter.ROCK, Stuff.matterOf(Activity.RUNECRAFT, "Air rune"));
		assertEquals(Matter.GEM, Stuff.matterOf(Activity.CRAFTING, "Ruby"));
		assertEquals("Jewellery still glints", Stuff.GEM, Stuff.of(Activity.CRAFTING, "Gold ring"));
		assertEquals("Pottery lands in a puff of dust", Stuff.CLOTH, Stuff.of(Activity.CRAFTING, "Unfired pie dish"));
		assertEquals(Matter.FRUIT, Stuff.matterOf(Activity.CRAFTING, "Unfired pie dish"));
		assertEquals(Stuff.POTION, Stuff.of(Activity.CRAFTING, "Empty fishbowl"));
		assertEquals(Matter.LEAF, Stuff.matterOf(Activity.HERBLORE, "Guam leaf"));
		assertEquals(Matter.FRUIT, Stuff.matterOf(Activity.HERBLORE, "Guam potion(3)"));
		assertEquals(Matter.METAL, Stuff.matterByName("Coins"));
		assertEquals(Matter.METAL, Stuff.matterByName("Steel bar"));
		assertEquals(Matter.WOOD, Stuff.matterByName("Oak plank"));
		assertNull("Loot could be anything", Stuff.matterOf(Activity.THIEVING, "Cake of guidance"));
		assertNull(Stuff.matterByName(null));
	}

	/**
	 * WHAT: The game's own containers are the ones named.
	 * FUNCTION: Compares a few ids.
	 * WHY: A wrong id would show some other item.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void containersAreRealItems()
	{
		assertEquals(ItemID.COAL_BAG_OPEN, Holder.ORE_SACK.itemId);
		assertEquals(ItemID.GEM_BAG_OPEN, Holder.GEM_SACK.itemId);
		assertEquals(ItemID.SLAYER_HERB_SACK_OPEN, Holder.HERB_SACK.itemId);
	}

	/**
	 * WHAT: Bad input is refused.
	 * FUNCTION: Asks for a pile of none and a place before the first.
	 * WHY: The message says what was wrong.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void badInputIsRefused()
	{
		assertThrows(IllegalArgumentException.class, () -> packed(SMALL_ITEM, 0));
		assertThrows(IllegalArgumentException.class, () -> packed(SMALL_ITEM, 1).slot(-1));
		assertThrows(NullPointerException.class, () -> Packing.loose(null, models.mesh(SMALL_ITEM), 1));
	}

	/**
	 * WHAT: An item packed in the ice crate.
	 * FUNCTION: Grows the crate for it first, as Piles does.
	 * WHY: Shared by the tests.
	 * PRE: The item exists.
	 * POST: Nothing changes.
	 * RETURN: how it's packed
	 * THROWS: As Packing.inside().
	 */
	private Packing packed(int itemId, int cap)
	{
		ItemMesh crate = models.mesh(FIRST_HOLDER + Holder.ICE_CRATE.ordinal());
		ItemMesh mesh = models.mesh(itemId);
		return Packing.inside(Holder.ICE_CRATE, Holder.ICE_CRATE.growthFor(crate, mesh.length), mesh, cap);
	}

	/**
	 * WHAT: Checks every place in a packing.
	 * FUNCTION: Turns the item's box as it lies and looks at its four corners.
	 * WHY: Shared by nothingPokesOut().
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError if a corner is out.
	 */
	private void check(Packing packing, int itemId, double bottom)
	{
		ItemMesh mesh = models.mesh(itemId);
		for (int i = 0; i < packing.mostShown; i++)
		{
			double[] at = packing.slot(i);
			assertTrue("Under the bottom", at[2] >= bottom - TINY_SLACK);
			for (int corner = 0; corner < 2 * 2; corner++)
			{
				double x = mesh.length * packing.scale / 2 * (corner % 2 == 0 ? 1 : -1);
				double y = mesh.breadth * packing.scale / 2 * (corner < 2 ? 1 : -1);
				double[] turned = PileLayout.turn(x, y, (int) at[2 + 1]);
				assertTrue("Out of its tile", Math.abs(at[0] + turned[0]) <= Packing.EDGE_REACH + 1
					&& Math.abs(at[1] + turned[1]) <= Packing.EDGE_REACH + 1);
			}
		}
	}
}
