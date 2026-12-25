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

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import org.junit.Test;

/**
 * Tests where a pile is put down, on land and on a boat. A pile in a wall, in a doorway or in the sea was the most
 * common complaint about them.
 */
public class SpotFinderTest
{
	/** Nothing is taken. */
	private static final Set<Long> NONE_TAKEN = Collections.emptySet();
	/** Slack for comparing numbers. */
	private static final double TINY_SLACK = 1e-9;

	/** In the open the pile goes beside you, near what you're working on, and never on your own tile. */
	@Test
	public void openGroundIsBesideYou()
	{
		Drawing map = new Drawing(".......", ".......", "...T...", "...@...", ".......", ".......");
		int[] spot = map.find(NONE_TAKEN);
		assertEquals("One step away", 1, Math.max(Math.abs(spot[0] - map.youX), Math.abs(spot[1] - map.youY)));
		assertTrue("On the tree's side or beside you", spot[1] >= map.youY);
	}

	/** A pile never lands behind a wall, however close that is. */
	@Test
	public void wallsAreNotCrossed()
	{
		Drawing map = new Drawing("...#...", "...#...", "..@#...", "..T#...", "...#...");
		int[] spot = map.find(NONE_TAKEN);
		assertTrue("West of the wall", spot[0] < 3);
		assertEquals("On open ground", '.', map.letter(spot[0], spot[1]));
	}

	/** Doorways, stairs and bank booths are left alone, and so is the tile in front of them when there's a choice. */
	@Test
	public void doorwaysStayFree()
	{
		Drawing map = new Drawing(".......", ".......", "..D@T..", ".......", ".......");
		int[] spot = map.find(NONE_TAKEN);
		assertFalse(map.isWayThrough(spot[0], spot[1]));
		assertTrue("Not right beside the door", Math.abs(spot[0] - 2) + Math.abs(spot[1] - map.youY) > 1);
	}

	/** A tile another pile stands on is never used twice. */
	@Test
	public void everyPileGetsItsOwnTile()
	{
		Drawing map = new Drawing(".......", ".......", "...T...", "...@...", ".......", ".......");
		Set<Long> taken = new HashSet<>();
		for (int i = 0; i < Piles.MOST_PILES; i++)
		{
			int[] spot = map.find(taken);
			assertNotNull(spot);
			assertTrue("A new tile each time", taken.add(PileLayout.key(spot[0], spot[1])));
		}
	}

	/** A pile is never put where it would cut off a corridor. */
	@Test
	public void corridorsStayOpen()
	{
		Drawing map = new Drawing("###########", ".....@.....", "####.######", "####.######", "###########");
		int[] spot = map.find(NONE_TAKEN);
		assertNotNull(spot);
		assertTrue("In the side room, not in the corridor", spot[1] < map.youY);
	}

	/** With no free tile there is no answer. */
	@Test
	public void noRoomGivesNoTile()
	{
		assertNull(new Drawing("#####", "##T##", "##@##", "#####").find(NONE_TAKEN));
	}

	/** Flat ground that you can see beats a slope and a spot behind a tree. */
	@Test
	public void flatGroundInViewIsPreferred()
	{
		Drawing map = new Drawing(".......", ".......", "...T...", "...@...", ".......", ".......");
		map.flatX = map.youX - 1;
		map.flatY = map.youY;
		assertArrayEquals(Spots.tile(map.flatX, map.flatY), map.find(NONE_TAKEN));
		Drawing hidden = new Drawing(".......", ".......", "...T...", "...@...", ".......", ".......");
		hidden.seenX = hidden.youX + 1;
		hidden.seenY = hidden.youY;
		assertArrayEquals(Spots.tile(hidden.seenX, hidden.seenY), hidden.find(NONE_TAKEN));
	}

	/** On a boat the pile goes in the middle of the deck, not where you'd throw the catch through yourself. */
	@Test
	public void boatsKeepTheirPileInTheMiddle()
	{
		Drawing deck = new Drawing("~~~~~", "~...~", "~...~", "~@..~", "~...~", "~~~~~");
		assertArrayEquals(Spots.of(Piles.middle(2), Piles.middle(2 + 1), 1),
			SpotFinder.onDeck(deck, deck.youX, deck.youY, SpotFinder.PILE_REACH), 0);
		Drawing ladder = new Drawing("~~~~~", "~...~", "~.D.~", "~@..~", "~...~", "~~~~~");
		double[] spot = SpotFinder.onDeck(ladder, ladder.youX, ladder.youY, SpotFinder.PILE_REACH);
		assertTrue("Not on the ladder", spot[0] != Piles.middle(2) || spot[1] != Piles.middle(2 + 1));
	}

	/** A raft with room for you alone has no tile for a pile. */
	@Test
	public void tinyRaftsHaveNoRoom()
	{
		Drawing raft = new Drawing("~~~", "~@~", "~~~");
		assertNull(SpotFinder.onDeck(raft, raft.youX, raft.youY, SpotFinder.PILE_REACH));
	}

	/** Missing input is refused by name. */
	@Test
	public void missingInputIsNamed()
	{
		double[] work = new double[2 + 2];
		assertThrows(NullPointerException.class, () -> SpotFinder.onLand(null, 0, 0, work, work, NONE_TAKEN));
		assertThrows(NullPointerException.class, () -> SpotFinder.onDeck(null, 0, 0, 1));
	}

	/** What counts as a way through goes by the menu. */
	@Test
	public void waysThroughAreKnownByTheirMenu()
	{
		assertTrue(SceneGround.leadsSomewhere(Arrays.asList("Open", "Examine")));
		assertTrue(SceneGround.leadsSomewhere(Collections.singletonList("Bank")));
		assertTrue(SceneGround.leadsSomewhere(Collections.singletonList("Climb-up")));
		assertFalse(SceneGround.leadsSomewhere(Arrays.asList("Mine", "Prospect")));
		assertFalse(SceneGround.leadsSomewhere(Collections.emptyList()));
	}

	/** A boat's tiles are found from the world around it, whichever way it's turned. */
	@Test
	public void boatMapsGoBackToTheDeck()
	{
		double[] origin = pair(64, 64);
		double[] zero = pair(1000, 2000);
		BoatMap quarter = new BoatMap(origin, zero, pair(1000, 1900), pair(1100, 2000), 100);
		double[] at = quarter.toBoat(1000, 1872);
		assertEquals("128 along the boat's own east", 64 + 128, at[0], TINY_SLACK);
		assertEquals(64, at[1], TINY_SLACK);
		BoatMap eighth = new BoatMap(origin, zero, pair(1080, 1920), pair(1080, 2080), 100);
		double[] back = eighth.toBoat(1080 + 80, 1920 + 80);
		assertEquals(64 + 100, back[0], TINY_SLACK);
		assertEquals(64 + 100, back[1], TINY_SLACK);
		assertThrows(IllegalArgumentException.class, () -> new BoatMap(origin, zero, zero, zero, 100));
		assertThrows(IllegalArgumentException.class, () -> new BoatMap(origin, zero, zero, zero, 0));
	}

	/** Two numbers together. */
	private static double[] pair(double x, double y)
	{
		double[] made = new double[2];
		made[0] = x;
		made[1] = y;
		return made;
	}

	/** A small map drawn with letters: . is ground, # a wall, T the tree, D a door, ~ the sea and @ you. */
	private static final class Drawing implements SpotFinder.Ground
	{
		/** The slope of steep ground, in local units. */
		private static final double STEEP_SLOPE = 120;
		/** The lines, the furthest north first. */
		private final String[] lines;
		/** Your tile, east. */
		private int youX;
		/** Your tile, north. */
		private int youY;
		/** The tree's tile, east; yours without one. */
		private int treeX;
		/** The tree's tile, north; yours without one. */
		private int treeY;
		/** The only flat tile, east, or -1 when all are flat. */
		private int flatX = -1;
		/** The only flat tile, north. */
		private int flatY;
		/** The only tile in view, east, or -1 when all are. */
		private int seenX = -1;
		/** The only tile in view, north. */
		private int seenY;

		/** Reads a drawing. */
		private Drawing(String... lines)
		{
			this.lines = lines;
			for (int y = 0; y < lines.length; y++)
			{
				if (lines[lines.length - 1 - y].indexOf('@') >= 0)
				{
					youY = y;
					youX = lines[lines.length - 1 - y].indexOf('@');
				}
			}
			treeX = youX;
			treeY = youY;
			for (int y = 0; y < lines.length; y++)
			{
				if (lines[lines.length - 1 - y].indexOf('T') >= 0)
				{
					treeY = y;
					treeX = lines[lines.length - 1 - y].indexOf('T');
				}
			}
		}

		/** The letter on a tile. */
		private char letter(int x, int y)
		{
			return y < 0 || y >= lines.length || x < 0 || x >= lines[0].length() ? '#'
				: lines[lines.length - 1 - y].charAt(x);
		}

		/** Asks for a tile on land. */
		private int[] find(Set<Long> taken)
		{
			double[] work = new double[2 + 2];
			work[0] = treeX + 1 / 2.0;
			work[1] = treeY + 1 / 2.0;
			work[2] = 1 / 2.0;
			work[2 + 1] = 1 / 2.0;
			return SpotFinder.onLand(this, youX, youY, work, pair(0, -1), taken);
		}

		/** How many tiles you can still walk to with a pile on one of them. */
		private int reachWithout(int[] closed)
		{
			Set<Long> seen = new HashSet<>();
			spread(youX, youY, closed, seen);
			return seen.size();
		}

		/** One step of reachWithout(). */
		private void spread(int x, int y, int[] closed, Set<Long> seen)
		{
			boolean isClosed = closed != null && closed[0] == x && closed[1] == y;
			if (isClosed || !isOpen(x, y) || !seen.add(PileLayout.key(x, y)))
			{
				return;
			}
			spread(x + 1, y, closed, seen);
			spread(x - 1, y, closed, seen);
			spread(x, y + 1, closed, seen);
			spread(x, y - 1, closed, seen);
		}

		/** Whether you can stand on a tile. */
		private boolean isOpen(int x, int y)
		{
			return ".D@".indexOf(letter(x, y)) >= 0;
		}

		/** Whether you can take one step. */
		@Override
		public boolean canStep(int x, int y, int dx, int dy)
		{
			return isOpen(x + dx, y + dy) && isOpen(x + dx, y) && isOpen(x, y + dy);
		}

		/** Whether a tile is a door. */
		@Override
		public boolean isWayThrough(int x, int y)
		{
			return letter(x, y) == 'D';
		}

		/** Whether something hides a tile. */
		@Override
		public boolean isHidden(int x, int y)
		{
			return seenX >= 0 && (x != seenX || y != seenY);
		}

		/** How steep a tile is. */
		@Override
		public double slope(int x, int y)
		{
			return flatX >= 0 && (x != flatX || y != flatY) ? STEEP_SLOPE : 0;
		}

		/** How much lies on a tile. */
		@Override
		public int clutter(int x, int y)
		{
			return 0;
		}

		/** How much a tile is used by others. */
		@Override
		public double useScore(int x, int y)
		{
			return isWayThrough(x, y) ? 1 : 0;
		}
	}
}
