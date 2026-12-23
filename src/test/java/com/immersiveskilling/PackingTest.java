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
 * Tests which container an item goes in, how big it gets and how things sit in it. "What if a shark is bigger than the
 * crate" was asked before this was built.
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

	/** Makes three items and every container. */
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

	/** A model's size is read off its corners. */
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

	/** A big item gets a bigger container, and no container leaves its tile. */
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

	/** A shark stays close to its real size, and a huge item is made to fit. */
	@Test
	public void itemsKeepTheirSize()
	{
		assertEquals("Small things aren't touched", 1, packed(SMALL_ITEM, 6).scale, TINY_SLACK);
		assertTrue(packed(LONG_ITEM, 6).scale >= Packing.LEAST_SCALE);
		ItemMesh huge = models.mesh(HUGE_ITEM);
		assertTrue(huge.length * packed(HUGE_ITEM, 6).scale <= Packing.EDGE_REACH * 2 + TINY_SLACK);
	}

	/** Fewer big items are shown than small ones, but always two or more when the setting allows. */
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

	/** Everything stays inside the tile and above the bottom of the container. */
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

	/** Each skill has a container that suits it, and logs none. */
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

	/** An item lands and is painted as what it's made of. */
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

	/** The game's own containers are the ones named. */
	@Test
	public void containersAreRealItems()
	{
		assertEquals(ItemID.COAL_BAG_OPEN, Holder.ORE_SACK.itemId);
		assertEquals(ItemID.GEM_BAG_OPEN, Holder.GEM_SACK.itemId);
		assertEquals(ItemID.SLAYER_HERB_SACK_OPEN, Holder.HERB_SACK.itemId);
	}

	/** Bad input is refused. */
	@Test
	public void badInputIsRefused()
	{
		assertThrows(IllegalArgumentException.class, () -> packed(SMALL_ITEM, 0));
		assertThrows(IllegalArgumentException.class, () -> packed(SMALL_ITEM, 1).slot(-1));
		assertThrows(NullPointerException.class, () -> Packing.loose(null, models.mesh(SMALL_ITEM), 1));
	}

	/** An item packed in the ice crate. */
	private Packing packed(int itemId, int cap)
	{
		ItemMesh crate = models.mesh(FIRST_HOLDER + Holder.ICE_CRATE.ordinal());
		ItemMesh mesh = models.mesh(itemId);
		return Packing.inside(Holder.ICE_CRATE, Holder.ICE_CRATE.growthFor(crate, mesh.length), mesh, cap);
	}

	/** Checks every place in a packing. */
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
