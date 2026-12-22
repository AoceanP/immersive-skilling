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
 * WHAT: Tests where a pile is put down, on land and on a boat.
 * FUNCTION: Draws small maps with letters and asks SpotFinder for a tile.
 * WHY: A pile in a wall, in a doorway or in the sea was the most common complaint about them.
 * PRE: None.
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: AssertionError when a check fails.
 */
public class SpotFinderTest
{
	/** Nothing is taken. */
	private static final Set<Long> NONE_TAKEN = Collections.emptySet();
	/** Slack for comparing numbers. */
	private static final double TINY_SLACK = 1e-9;

	/**
	 * WHAT: In the open the pile goes beside you, near what you're working on, and never on your own tile.
	 * FUNCTION: Stands south of a tree in a field.
	 * WHY: The simplest case has to look right.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void openGroundIsBesideYou()
	{
		Drawing map = new Drawing(".......", ".......", "...T...", "...@...", ".......", ".......");
		int[] spot = map.find(NONE_TAKEN);
		assertEquals("One step away", 1, Math.max(Math.abs(spot[0] - map.youX), Math.abs(spot[1] - map.youY)));
		assertTrue("On the tree's side or beside you", spot[1] >= map.youY);
	}

	/**
	 * WHAT: A pile never lands behind a wall, however close that is.
	 * FUNCTION: Puts a wall along your east side with open ground behind it.
	 * WHY: You can't walk through it, so the pile would look lost.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void wallsAreNotCrossed()
	{
		Drawing map = new Drawing("...#...", "...#...", "..@#...", "..T#...", "...#...");
		int[] spot = map.find(NONE_TAKEN);
		assertTrue("West of the wall", spot[0] < 3);
		assertEquals("On open ground", '.', map.letter(spot[0], spot[1]));
	}

	/**
	 * WHAT: Doorways, stairs and bank booths are left alone, and so is the tile in front of them when
	 * there's a choice.
	 * FUNCTION: Puts a door beside you in an open field.
	 * WHY: A pile in a doorway is in everyone's way.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void doorwaysStayFree()
	{
		Drawing map = new Drawing(".......", ".......", "..D@T..", ".......", ".......");
		int[] spot = map.find(NONE_TAKEN);
		assertFalse(map.isWayThrough(spot[0], spot[1]));
		assertTrue("Not right beside the door", Math.abs(spot[0] - 2) + Math.abs(spot[1] - map.youY) > 1);
	}

	/**
	 * WHAT: A tile another pile stands on is never used twice.
	 * FUNCTION: Asks again with each answer taken.
	 * WHY: Two piles in one place would look like a bug.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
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

	/**
	 * WHAT: A pile is never put where it would cut off a corridor.
	 * FUNCTION: Stands in a corridor one tile wide that opens into a side room.
	 * WHY: Walking through a pile looks wrong, and it hides the way.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void corridorsStayOpen()
	{
		Drawing map = new Drawing("###########", ".....@.....", "####.######", "####.######", "###########");
		int[] spot = map.find(NONE_TAKEN);
		assertNotNull(spot);
		assertTrue("In the side room, not in the corridor", spot[1] < map.youY);
	}

	/**
	 * WHAT: With no free tile there is no answer.
	 * FUNCTION: Stands between rocks on every side.
	 * WHY: The pile then goes small at your heels.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void noRoomGivesNoTile()
	{
		assertNull(new Drawing("#####", "##T##", "##@##", "#####").find(NONE_TAKEN));
	}

	/**
	 * WHAT: Flat ground that you can see beats a slope and a spot behind a tree.
	 * FUNCTION: Makes every tile but one steep, then every tile but one hidden.
	 * WHY: A pile you can't see is no use.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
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

	/**
	 * WHAT: On a boat the pile stays on the deck and off the way through it.
	 * FUNCTION: Fishes over the side of a deck three tiles wide.
	 * WHY: The next tile is the sea.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void boatsKeepTheirDeckClear()
	{
		Drawing deck = new Drawing("~~~~~", "~...~", "~...~", "~.@.~", "~...~", "~~~~~");
		int[] spot = SpotFinder.onDeck(deck, deck.youX, deck.youY, 1, 0, deck.youX + 1, deck.youY, NONE_TAKEN);
		assertNotNull(spot);
		assertEquals("On the deck", '.', deck.letter(spot[0], spot[1]));
		assertEquals("Only the pile's own tile is lost", deck.reachWithout(null) - 1, deck.reachWithout(spot));
	}

	/**
	 * WHAT: A raft with room for you alone has no tile for a pile.
	 * FUNCTION: Stands on a deck of one tile.
	 * WHY: It then goes behind your heels, which always fits.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void tinyRaftsHaveNoRoom()
	{
		Drawing raft = new Drawing("~~~", "~@~", "~~~");
		assertNull(SpotFinder.onDeck(raft, raft.youX, raft.youY, 0, 1, raft.youX, raft.youY + 1, NONE_TAKEN));
	}

	/**
	 * WHAT: Missing input is refused by name.
	 * FUNCTION: Leaves out the ground and the taken tiles.
	 * WHY: The message says what was missing.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void missingInputIsNamed()
	{
		double[] work = new double[2 + 2];
		assertThrows(NullPointerException.class, () -> SpotFinder.onLand(null, 0, 0, work, work, NONE_TAKEN));
		assertThrows(NullPointerException.class,
			() -> SpotFinder.onDeck(new Drawing("@"), 0, 0, 0, 1, 0, 0, null));
	}

	/**
	 * WHAT: What counts as a way through goes by the menu.
	 * FUNCTION: Tries a door, a bank and a rock.
	 * WHY: The game has no list of doors.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void waysThroughAreKnownByTheirMenu()
	{
		assertTrue(SceneGround.leadsSomewhere(Arrays.asList("Open", "Examine")));
		assertTrue(SceneGround.leadsSomewhere(Collections.singletonList("Bank")));
		assertTrue(SceneGround.leadsSomewhere(Collections.singletonList("Climb-up")));
		assertFalse(SceneGround.leadsSomewhere(Arrays.asList("Mine", "Prospect")));
		assertFalse(SceneGround.leadsSomewhere(Collections.emptyList()));
	}

	/**
	 * WHAT: A boat's tiles are found from the world around it, whichever way it's turned.
	 * FUNCTION: Turns a boat a quarter and an eighth and maps points back.
	 * WHY: Fishing spots are in the world while the pile is on the boat.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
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

	/**
	 * WHAT: Two numbers together.
	 * FUNCTION: An array of them.
	 * WHY: Short.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: {x, y}
	 * THROWS: Nothing.
	 */
	private static double[] pair(double x, double y)
	{
		double[] made = new double[2];
		made[0] = x;
		made[1] = y;
		return made;
	}

	/**
	 * WHAT: A small map drawn with letters: . is ground, # a wall, T the tree, D a door, ~ the sea and @ you.
	 * FUNCTION: Answers what SpotFinder asks. The first line is the furthest north.
	 * WHY: The rules can be read off the drawing.
	 * PRE: Every line has the same length, and one letter is @.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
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

		/**
		 * WHAT: Reads a drawing.
		 * FUNCTION: Finds you and the tree in it.
		 * WHY: See the class.
		 * PRE: As the class.
		 * POST: Ready to ask.
		 * RETURN: Nothing (a constructor).
		 * THROWS: Nothing.
		 */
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

		/**
		 * WHAT: The letter on a tile.
		 * FUNCTION: Reads the drawing; a wall outside it.
		 * WHY: Shared by the answers.
		 * PRE: None.
		 * POST: Nothing changes.
		 * RETURN: the letter
		 * THROWS: Nothing.
		 */
		private char letter(int x, int y)
		{
			return y < 0 || y >= lines.length || x < 0 || x >= lines[0].length() ? '#'
				: lines[lines.length - 1 - y].charAt(x);
		}

		/**
		 * WHAT: Asks for a tile on land.
		 * FUNCTION: The camera looks from the south.
		 * WHY: Shared by the tests.
		 * PRE: None.
		 * POST: Nothing changes.
		 * RETURN: the tile, or null
		 * THROWS: Nothing.
		 */
		private int[] find(Set<Long> taken)
		{
			double[] work = new double[2 + 2];
			work[0] = treeX + 1 / 2.0;
			work[1] = treeY + 1 / 2.0;
			work[2] = 1 / 2.0;
			work[2 + 1] = 1 / 2.0;
			return SpotFinder.onLand(this, youX, youY, work, pair(0, -1), taken);
		}

		/**
		 * WHAT: How many tiles you can still walk to with a pile on one of them.
		 * FUNCTION: Fills outwards from you, one side at a time.
		 * WHY: To check nothing is cut off, without using SpotFinder's own walk.
		 * PRE: closed may be null for none.
		 * POST: Nothing changes.
		 * RETURN: the count
		 * THROWS: Nothing.
		 */
		private int reachWithout(int[] closed)
		{
			Set<Long> seen = new HashSet<>();
			spread(youX, youY, closed, seen);
			return seen.size();
		}

		/**
		 * WHAT: One step of reachWithout().
		 * FUNCTION: Marks a tile and goes on from it.
		 * WHY: See reachWithout().
		 * PRE: None.
		 * POST: seen has every tile that can be reached.
		 * RETURN: Nothing.
		 * THROWS: Nothing.
		 */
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

		/**
		 * WHAT: Whether you can stand on a tile.
		 * FUNCTION: Ground, doors and your own.
		 * WHY: Shared by the answers.
		 * PRE: None.
		 * POST: Nothing changes.
		 * RETURN: true if you can
		 * THROWS: Nothing.
		 */
		private boolean isOpen(int x, int y)
		{
			return ".D@".indexOf(letter(x, y)) >= 0;
		}

		/**
		 * WHAT: Whether you can take one step.
		 * FUNCTION: Both ends must be open, and the corners too for a slanted one.
		 * WHY: As the game has it.
		 * PRE: None.
		 * POST: Nothing changes.
		 * RETURN: true if you can
		 * THROWS: Nothing.
		 */
		@Override
		public boolean canStep(int x, int y, int dx, int dy)
		{
			return isOpen(x + dx, y + dy) && isOpen(x + dx, y) && isOpen(x, y + dy);
		}

		/**
		 * WHAT: Whether a tile is a door.
		 * FUNCTION: Its letter is D.
		 * WHY: See Ground.
		 * PRE: None.
		 * POST: Nothing changes.
		 * RETURN: true for a door
		 * THROWS: Nothing.
		 */
		@Override
		public boolean isWayThrough(int x, int y)
		{
			return letter(x, y) == 'D';
		}

		/**
		 * WHAT: Whether something hides a tile.
		 * FUNCTION: Everything but the one in view, if that's set.
		 * WHY: See Ground.
		 * PRE: None.
		 * POST: Nothing changes.
		 * RETURN: true if it's hidden
		 * THROWS: Nothing.
		 */
		@Override
		public boolean isHidden(int x, int y)
		{
			return seenX >= 0 && (x != seenX || y != seenY);
		}

		/**
		 * WHAT: How steep a tile is.
		 * FUNCTION: Everything but the flat one, if that's set.
		 * WHY: See Ground.
		 * PRE: None.
		 * POST: Nothing changes.
		 * RETURN: the slope
		 * THROWS: Nothing.
		 */
		@Override
		public double slope(int x, int y)
		{
			return flatX >= 0 && (x != flatX || y != flatY) ? STEEP_SLOPE : 0;
		}

		/**
		 * WHAT: How much lies on a tile.
		 * FUNCTION: Nothing, on these maps.
		 * WHY: See Ground.
		 * PRE: None.
		 * POST: Nothing changes.
		 * RETURN: 0
		 * THROWS: Nothing.
		 */
		@Override
		public int clutter(int x, int y)
		{
			return 0;
		}

		/**
		 * WHAT: How much a tile is used by others.
		 * FUNCTION: More for a door.
		 * WHY: See Ground.
		 * PRE: None.
		 * POST: Nothing changes.
		 * RETURN: the score
		 * THROWS: Nothing.
		 */
		@Override
		public double useScore(int x, int y)
		{
			return isWayThrough(x, y) ? 1 : 0;
		}
	}
}
