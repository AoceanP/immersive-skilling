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
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import com.immersiveskilling.kit.props.PropGroup;
import com.immersiveskilling.kit.props.Prop;
import com.immersiveskilling.kit.props.Props;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.runelite.api.gameval.ItemID;
import org.junit.Before;
import org.junit.Test;

/**
 * Tests the piles: what lands where, what stays and when a pile goes. The piles are the heart of the plugin, and most
 * of its bug reports were about them.
 */
public class PilesTest
{
	/** One tile, in local units. */
	private static final int TILE_SIZE = 128;
	/** Where you stand, in tiles. */
	private static final int YOUR_TILE = 20;
	/** How many items fit, as the setting has it. */
	private static final int PILE_SIZE = 6;
	/** Longer than any item flies, in seconds. */
	private static final double LONG_ENOUGH = 3;
	/** A moment when an item thrown is still in the air, in seconds after it set off. */
	private static final double MID_AIR = 0.3;
	/** Slack for comparing numbers. */
	private static final double TINY_SLACK = 1e-9;
	/** Facing north. */
	private static final double[] FACING_NORTH = new double[]
	{
		0, 1
	};

	/** The pretend game. */
	private FakeGame game;
	/** What moves the models. */
	private Props props;
	/** The piles under test. */
	private Piles piles;
	/** The tile a new pile gets, or null for none. */
	private int[] nextSpot;
	/** How long the imp takes, in seconds. */
	private double impSeconds;
	/** Every item that set off. */
	private final List<Piles.Landing> launched = new ArrayList<>();
	/** Every item that landed. */
	private final List<Piles.Landing> landed = new ArrayList<>();
	/** Every pile whose time was up. */
	private final List<Pile> left = new ArrayList<>();
	/** The tiles that were taken when the last pile looked for one. */
	private Set<Long> takenThen;

	/** Makes a game with a few items and the containers. */
	@Before
	public void setUp()
	{
		game = new FakeGame();
		game.addBox(ItemID.YEW_LOGS, 60, 20, 12, 5000);
		game.addBox(ItemID.RAW_LOBSTER, 45, 40, 14, 900);
		game.addBox(ItemID.RAW_SHARK, 110, 40, 20, 900);
		game.addBox(ItemID.IRON_ORE, 26, 24, 18, 700);
		game.addBox(ItemID.COAL, 26, 24, 18, 20);
		game.addBox(ItemID.STEEL_BAR, 40, 20, 10, 60);
		for (Holder each : Holder.values())
		{
			game.addBox(each.itemId, each.width, each.width, each.restHeight, 6000);
		}
		props = new Props(game.getClient());
		piles = new Piles(props, new ItemModels(game.getClient()), new Notes());
		piles.setUp(true, PILE_SIZE);
		nextSpot = tile(YOUR_TILE + 1, YOUR_TILE);
	}

	/** An item lands on a pile of its own, on the spot it was given. */
	@Test
	public void itemsLandOnThePile()
	{
		Pile pile = piles.add(log(0), FACING_NORTH, 0, 0);
		assertEquals((YOUR_TILE + 1.5) * TILE_SIZE, pile.x, TINY_SLACK);
		assertEquals("The log is on its way", 1, launched.size());
		assertTrue(landed.isEmpty());
		run(0, LONG_ENOUGH);
		assertEquals(1, landed.size());
		assertEquals(1, pile.resting.size());
		assertEquals("1 Yew logs", pile.label());
		assertEquals(1, game.shownCount());
	}

	/** A boat has one pile for each job, wherever you stand, and never one you stand in. */
	@Test
	public void boatsHaveOnePileForEachJob()
	{
		Arrival first = fish(YOUR_TILE, 0);
		first.isOnBoat = true;
		Pile pile = piles.add(first, FACING_NORTH, 0, 0);
		Arrival second = fish(YOUR_TILE + 5, 0);
		second.isOnBoat = true;
		second.standX = YOUR_TILE + 5;
		assertSame(pile, piles.add(second, FACING_NORTH, 0, 0));
		Arrival third = fish(YOUR_TILE, 0);
		third.isOnBoat = true;
		third.standX = YOUR_TILE + 1;
		nextSpot = tile(YOUR_TILE + 2, YOUR_TILE);
		Pile beside = piles.add(third, FACING_NORTH, 0, 0);
		assertNotSame("You stood in the first one", pile, beside);
		assertEquals("As small as its spot", Piles.HEEL_SCALE, beside.scale, 0);
		assertSame("The new one is used from now on", beside, piles.add(second, FACING_NORTH, 0, 0));
	}

	/** The same spot keeps one pile, even when the fishing spot moves. */
	@Test
	public void oneContainerPerStandingSpot()
	{
		Pile first = piles.add(fish(YOUR_TILE + 1, 0), FACING_NORTH, 0, 0);
		Pile second = piles.add(fish(YOUR_TILE - 1, 1), FACING_NORTH, 0, 0);
		assertSame(first, second);
		assertEquals(1, piles.all().size());
	}

	/** Another rock from another tile has a pile of its own, and the same rock from beside it doesn't. */
	@Test
	public void eachResourceKeepsItsOwnPile()
	{
		Pile rockA = piles.add(ore(ItemID.IRON_ORE, "Iron ore", YOUR_TILE, 0), FACING_NORTH, 0, 0);
		Arrival again = ore(ItemID.IRON_ORE, "Iron ore", YOUR_TILE, 1);
		again.standX = YOUR_TILE + 1;
		assertSame(rockA, piles.add(again, FACING_NORTH, 0, 0));
		Arrival other = ore(ItemID.IRON_ORE, "Iron ore", YOUR_TILE + 5, 2);
		other.standX = YOUR_TILE + 5;
		nextSpot = tile(YOUR_TILE + 6, YOUR_TILE);
		assertNotSame(rockA, piles.add(other, FACING_NORTH, 0, 0));
		assertTrue("The second one is told where the first is",
			takenThen.contains(PileLayout.key(YOUR_TILE + 1, YOUR_TILE)));
	}

	/** A pile's label counts everything, whole batches too, and names each kind. */
	@Test
	public void labelsCountEveryItem()
	{
		Pile pile = piles.add(ore(ItemID.COAL, "Coal", YOUR_TILE, 0).count(3, null, 0), FACING_NORTH, 0, 0);
		for (int i = 0; i < 20; i++)
		{
			piles.add(ore(ItemID.IRON_ORE, "Iron ore", YOUR_TILE, i), FACING_NORTH, 0, 0);
		}
		assertEquals("20 Iron ore, 3 Coal", pile.label());
		assertTrue(pile.resting.size() <= PILE_SIZE);
	}

	/** On a full pile an ordinary item sinks in and goes, and a rare one always stays. */
	@Test
	public void rareFindsStayOnAFullPile()
	{
		Pile pile = null;
		for (int i = 0; i < PILE_SIZE; i++)
		{
			pile = piles.add(ore(ItemID.IRON_ORE, "Iron ore", YOUR_TILE, 0), FACING_NORTH, 0, 0);
		}
		run(0, LONG_ENOUGH);
		int full = pile.resting.size();
		int shown = game.shownCount();
		piles.add(ore(ItemID.IRON_ORE, "Iron ore", YOUR_TILE, LONG_ENOUGH), FACING_NORTH, 0, 0);
		run(LONG_ENOUGH, LONG_ENOUGH * 2);
		assertEquals(full, pile.resting.size());
		assertEquals("The extra one is gone again", shown, game.shownCount());
		Arrival rare = ore(ItemID.IRON_ORE, "Iron ore", YOUR_TILE, LONG_ENOUGH * 2);
		piles.add(rare.count(1, RareTier.CRYSTAL, LONG_ENOUGH * 2), FACING_NORTH, 0, 0);
		run(LONG_ENOUGH * 2, LONG_ENOUGH * 3);
		assertEquals(full, pile.resting.size());
		assertEquals(1, pile.resting.stream().filter(each -> each.tier == RareTier.CRYSTAL).count());
	}

	/** Clearing the piles takes items still in the air along, also one meant for a full pile. */
	@Test
	public void clearingTakesFlyingItemsAlong()
	{
		for (int i = 0; i < PILE_SIZE; i++)
		{
			piles.add(ore(ItemID.IRON_ORE, "Iron ore", YOUR_TILE, 0), FACING_NORTH, 0, 0);
		}
		run(0, LONG_ENOUGH);
		piles.add(ore(ItemID.IRON_ORE, "Iron ore", YOUR_TILE, LONG_ENOUGH), FACING_NORTH, 0, 0);
		run(LONG_ENOUGH, LONG_ENOUGH + MID_AIR);
		Pile leaving = piles.all().get(0);
		assertTrue("Every item on its way belongs to the pile", game.shownCount() > leaving.resting.size());
		int before = landed.size();
		piles.clearAll(LONG_ENOUGH + MID_AIR);
		assertTrue(piles.all().isEmpty());
		double gone = Prop.LEAVE_SECONDS + (PILE_SIZE + 2) * Props.CLEAR_STAGGER;
		run(LONG_ENOUGH + MID_AIR, LONG_ENOUGH + MID_AIR + gone);
		assertEquals("Nothing flies on", 0, game.shownCount());
		assertEquals("And nothing lands", before, landed.size());
	}

	/** A pile you leave stays for 2.5 seconds, and coming back in time keeps it. */
	@Test
	public void pilesStayAWhileAfterYouLeave()
	{
		piles.add(log(0), FACING_NORTH, 0, 0);
		run(0, LONG_ENOUGH);
		double far = (YOUR_TILE + 1 + Piles.WALK_AWAY_TILES + 2) * TILE_SIZE;
		watch(far, 3, true, 0);
		piles.update(3 + Piles.STAY_SECONDS - 0.1);
		assertEquals(1, piles.all().size());
		watch(YOUR_TILE * TILE_SIZE, 5.4, true, 0);
		piles.update(20);
		assertEquals("You came back in time", 1, piles.all().size());
		watch(far, 20, true, 0);
		watch(far, 21, true, 0);
		piles.update(20 + Piles.STAY_SECONDS);
		assertTrue(piles.all().isEmpty());
		assertEquals(1, left.size());
		run(23, 26);
		assertEquals("Nothing is left behind", 0, game.shownCount());
	}

	/** With "Clear only at logout" a pile waits for you within 20 tiles. */
	@Test
	public void pilesCanWaitForYou()
	{
		piles.add(log(0), FACING_NORTH, 0, 0);
		watch((YOUR_TILE + 12) * TILE_SIZE, 1, false, 0);
		piles.update(10);
		assertEquals(1, piles.all().size());
		watch((YOUR_TILE + 30) * TILE_SIZE, 10, false, 0);
		piles.update(13);
		assertTrue(piles.all().isEmpty());
	}

	/** A pile nobody uses fades when you asked for it. */
	@Test
	public void unusedPilesFade()
	{
		piles.add(log(0), FACING_NORTH, 0, 0);
		watch(YOUR_TILE * TILE_SIZE, 59, true, 60);
		piles.update(65);
		assertEquals(1, piles.all().size());
		watch(YOUR_TILE * TILE_SIZE, 65, true, 60);
		piles.update(65 + Piles.STAY_SECONDS);
		assertTrue(piles.all().isEmpty());
	}

	/** Opening the bank sends every pile off in a moment, unless you go on working. */
	@Test
	public void theBankSendsPilesOff()
	{
		piles.add(log(0), FACING_NORTH, 0, 0);
		Arrival other = ore(ItemID.COAL, "Coal", YOUR_TILE, 0);
		Pile kept = piles.add(other, FACING_NORTH, 0, 0);
		piles.leaveAll(1);
		watch(YOUR_TILE * TILE_SIZE, 2, true, 0);
		assertEquals("Not at once", 2, piles.all().size());
		piles.add(ore(ItemID.COAL, "Coal", YOUR_TILE, 2), FACING_NORTH, 0, 0);
		watch(YOUR_TILE * TILE_SIZE, 2.6, true, 0);
		piles.update(1 + Piles.STAY_SECONDS);
		assertEquals(1, piles.all().size());
		assertSame(kept, piles.all().get(0));
	}

	/** An item that lands just before a pile would go keeps it. */
	@Test
	public void aLastMomentItemKeepsThePile()
	{
		Pile pile = piles.add(log(0), FACING_NORTH, 0, 0);
		piles.leaveAll(1);
		assertSame(pile, piles.add(log(1 + Piles.STAY_SECONDS - 0.1), FACING_NORTH, 0, 0));
		piles.update(1 + Piles.STAY_SECONDS + 0.1);
		assertEquals(1, piles.all().size());
	}

	/** Stairs and boats clear a pile at once. */
	@Test
	public void anotherFloorClearsAtOnce()
	{
		piles.add(log(0), FACING_NORTH, 0, 0);
		piles.watch(YOUR_TILE * TILE_SIZE, YOUR_TILE * TILE_SIZE, 1, props.getView(), true, 0, 1);
		assertTrue(piles.all().isEmpty());
		piles.add(log(2), FACING_NORTH, 0, 0);
		piles.watch(YOUR_TILE * TILE_SIZE, YOUR_TILE * TILE_SIZE, 0, props.getView() + 1, true, 0, 3);
		assertTrue(piles.all().isEmpty());
		assertNull(piles.last());
	}

	/** There are never more than four piles, and the one unused longest makes room. */
	@Test
	public void fourPilesAtMost()
	{
		Pile first = null;
		for (int i = 0; i <= Piles.MOST_PILES; i++)
		{
			Arrival item = ore(ItemID.COAL, "Coal", YOUR_TILE + i * 8, i);
			item.standX = YOUR_TILE + i * 8;
			nextSpot = tile(item.standX + 1, YOUR_TILE);
			Pile pile = piles.add(item, FACING_NORTH, 0, 0);
			first = first == null ? pile : first;
		}
		assertEquals(Piles.MOST_PILES, piles.all().size());
		assertFalse(piles.all().contains(first));
	}

	/** With no good tile, a small pile goes at your heels, on your own tile. */
	@Test
	public void noRoomMeansASmallPileAtYourHeels()
	{
		nextSpot = null;
		Pile pile = piles.add(log(0), FACING_NORTH, 0, 0);
		assertEquals(Piles.HEEL_SCALE, pile.scale, TINY_SLACK);
		assertEquals((YOUR_TILE + 0.5) * TILE_SIZE, pile.x, TINY_SLACK);
		assertEquals((YOUR_TILE + 0.5) * TILE_SIZE - Piles.HEEL_BACK, pile.y, TINY_SLACK);
	}

	/** The HD look has containers, and the original one only the fishing basket. */
	@Test
	public void theLookPicksTheContainer()
	{
		assertEquals(Holder.ICE_CRATE, piles.add(fish(YOUR_TILE, 0), FACING_NORTH, 0, 0).holder);
		assertEquals(Holder.ORE_SACK, piles.add(ore(ItemID.COAL, "Coal", YOUR_TILE, 0), FACING_NORTH, 0, 0).holder);
		assertNull("Logs keep their woodpile", piles.add(log(0), FACING_NORTH, 0, 0).holder);
		piles.clearAll(1);
		piles.setUp(false, PILE_SIZE);
		Pile basket = piles.add(fish(YOUR_TILE, 2), FACING_NORTH, 0, 0);
		assertNull(basket.holder);
		assertNotNull(basket.holderProp);
		assertNull(piles.add(ore(ItemID.COAL, "Coal", YOUR_TILE, 2), FACING_NORTH, 0, 0).holderProp);
	}

	/** An item with no model is counted and nothing else happens. */
	@Test
	public void itemsWithoutAModelAreCounted()
	{
		Pile pile = piles.add(ore(ItemID.GOLD_ORE, "Gold ore", YOUR_TILE, 0), FACING_NORTH, 0, 0);
		assertEquals("1 Gold ore", pile.label());
		assertTrue(launched.isEmpty());
		run(0, LONG_ENOUGH);
		assertTrue(landed.isEmpty());
	}

	/** A pile waits for the imp before it goes. */
	@Test
	public void thePileWaitsForTheImp()
	{
		impSeconds = 1;
		piles.add(log(0), FACING_NORTH, 0, 0);
		run(0, LONG_ENOUGH);
		piles.leaveAll(3);
		piles.update(3 + Piles.STAY_SECONDS);
		props.update(3 + Piles.STAY_SECONDS + 0.9);
		assertEquals("Still there while the imp comes down", 1, game.shownCount());
		run(6.4, 9);
		assertEquals(0, game.shownCount());
	}

	/** Clearing the props forgets the piles, and nothing lands afterwards. */
	@Test
	public void forgettingStopsEverything()
	{
		piles.add(log(0), FACING_NORTH, 0, 0);
		props.clear((PropGroup) null);
		piles.forget();
		run(0, LONG_ENOUGH);
		assertTrue(landed.isEmpty());
		assertEquals(0, game.shownCount());
	}

	/** Everything on a pile stays inside its tile, in every look and size. */
	@Test
	public void pilesStayInsideTheirTile()
	{
		for (int size = 1; size <= 10; size++)
		{
			for (boolean isHd : both())
			{
				piles.clearAll(0);
				piles.setUp(isHd, size);
				Pile pile = null;
				for (int i = 0; i < size; i++)
				{
					Arrival shark = new Arrival(Activity.FISHING, ItemID.RAW_SHARK, "Raw shark");
					pile = piles.add(place(shark, YOUR_TILE, 0), FACING_NORTH, 0, 0);
				}
				for (Pile.Resting each : pile.resting)
				{
					assertTrue("Size " + size, Math.abs(each.at[0] - pile.x) <= TILE_SIZE / 2.0
						&& Math.abs(each.at[1] - pile.y) <= TILE_SIZE / 2.0);
				}
			}
		}
	}

	/** Both answers of a switch. */
	private static boolean[] both()
	{
		boolean[] answers = new boolean[2];
		answers[1] = true;
		return answers;
	}

	/** A tile. */
	private static int[] tile(int x, int y)
	{
		int[] made = new int[2];
		made[0] = x;
		made[1] = y;
		return made;
	}

	/** Some logs from the tree in front of you. */
	private static Arrival log(double now)
	{
		return place(new Arrival(Activity.WOODCUTTING, ItemID.YEW_LOGS, "Yew logs"), YOUR_TILE, now);
	}

	/** A lobster from the spot at a tile. */
	private static Arrival fish(int spotX, double now)
	{
		return place(new Arrival(Activity.FISHING, ItemID.RAW_LOBSTER, "Raw lobster"), spotX, now);
	}

	/** Some ore from the rock at a tile. */
	private static Arrival ore(int itemId, String name, int rockX, double now)
	{
		return place(new Arrival(Activity.MINING, itemId, name), rockX, now);
	}

	/** Says where an item comes from and where you stand. */
	private static Arrival place(Arrival item, int workX, double now)
	{
		double[] start = new double[3];
		start[0] = (workX + 0.5) * TILE_SIZE;
		start[1] = (YOUR_TILE + 1.5) * TILE_SIZE;
		start[2] = 60;
		item.standX = YOUR_TILE;
		item.standY = YOUR_TILE;
		return item.from(start, 50).outOf(start[0], start[1], 1).count(1, null, now);
	}

	/** Runs the piles and the props frame by frame. */
	private void run(double from, double to)
	{
		for (double now = from; now <= to; now += 0.02)
		{
			piles.update(now);
			props.update(now);
		}
	}

	/** Tells the piles where you are. */
	private void watch(double x, double now, boolean walkAway, double fadeAfter)
	{
		piles.watch(x, YOUR_TILE * TILE_SIZE, 0, props.getView(), walkAway, fadeAfter, now);
	}

	/** Notes what the piles report. */
	private final class Notes implements Piles.Listener
	{
		/** Notes an item that set off. */
		@Override
		public void launched(Piles.Landing landing)
		{
			launched.add(landing);
		}

		/** Notes an item that landed. */
		@Override
		public void landed(Piles.Landing landing)
		{
			landed.add(landing);
		}

		/** Notes a pile that goes. */
		@Override
		public double leaving(Pile pile)
		{
			left.add(pile);
			return impSeconds;
		}

		/** Gives a new pile its tile. */
		@Override
		public double[] spotFor(Arrival item, Set<Long> taken)
		{
			takenThen = taken;
			return nextSpot == null ? null : Spots.of(Piles.middle(nextSpot[0]), Piles.middle(nextSpot[1]),
				item.isOnBoat ? Piles.HEEL_SCALE : 1);
		}

		/** The ground is at the water. */
		@Override
		public double overSea(Pile pile, double x, double y)
		{
			return 0;
		}
	}
}
