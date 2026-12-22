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
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * WHAT: Picks the tile a pile goes on.
 * FUNCTION: onLand() and onDeck() look at every tile within two steps of you. They rule out the impossible ones,
 * give the rest a score and return the lowest.
 * WHY: A pile in a doorway, behind a wall or under a tree spoils the whole effect. The rule was tried on every tree,
 * rock and shore of the game's map before it was put here.
 * PRE: Not applicable; everything it needs to know about the place comes through Ground.
 * POST: It holds no state.
 * RETURN: Not applicable.
 * THROWS: Nothing.
 */
final class SpotFinder
{
	/** How many tiles away a pile may be, each way. */
	static final int NEAR_TILES = 2;
	/** How far you may have to walk to it. */
	static final int MOST_STEPS = 3;
	/** How far around you is checked for places the pile would cut off. */
	static final int WALK_REACH = 5;
	/** A pile may cut off this many tiles, such as a corner nobody needs. */
	static final int MOST_LOST = 2;
	/** The score for each tile of distance from what you're working on. */
	private static final double WORK_WEIGHT = 0.7;
	/** Where half the width of what you work on is in work ... */
	private static final int HALF_WIDTH = 2;
	/** ... and where half its depth is. */
	private static final int HALF_DEPTH = 3;
	/** Ground this uneven, in local units, still counts as flat ... */
	private static final double FLAT_SLOPE = 16;
	/** ... and every this many more adds one to the score. */
	private static final double SLOPE_WEIGHT = 24;
	/** The score for a tile you couldn't see from where the camera is. */
	private static final double HIDDEN_SCORE = 2;
	/** The score for a tile right behind you, which your own body covers. */
	private static final double BEHIND_SCORE = 0.3;
	/** How straight behind you that is: 1 is exactly. */
	private static final double BEHIND_SHARE = 0.85;
	/** The score for each flower or patch of grass that would poke through. */
	private static final double CLUTTER_SCORE = 0.5;
	/** What a wall or a rock at its back takes off the score, because it looks tucked in ... */
	private static final double TUCKED_SCORE = 0.2;
	/** ... for at most this many sides. */
	private static final int TUCKED_SIDES = 2;
	/** On a boat: the score for each tile of deck it would cut off. */
	private static final double DECK_LOST_SCORE = 0.6;
	/** On a boat: the score for each tile of distance from you. */
	private static final double DECK_YOU_WEIGHT = 0.5;
	/** On a boat: the score for the tile straight ahead, where you'd trip over it. */
	private static final double DECK_AHEAD_SCORE = 0.75;
	/** Marks that no tile is closed. */
	private static final long NONE_CLOSED = Long.MIN_VALUE;

	/** The four tiles that share a side with one: {east, north}. */
	private static final int[][] SIDE_STEPS = new int[][]
	{
		{
			1, 0
		},
		{
			-1, 0
		},
		{
			0, 1
		},
		{
			0, -1
		}
	};
	/** The eight tiles around one: {east, north}. */
	private static final int[][] ALL_STEPS = new int[][]
	{
		{
			1, 0
		},
		{
			-1, 0
		},
		{
			0, 1
		},
		{
			0, -1
		},
		{
			1, 1
		},
		{
			1, -1
		},
		{
			-1, 1
		},
		{
			-1, -1
		}
	};

	/**
	 * WHAT: What SpotFinder needs to know about a place.
	 * FUNCTION: SceneGround answers from the game, and the tests answer from a drawn map.
	 * WHY: The rule can then be tested on any room, cave or boat without starting the game.
	 * PRE: Tiles are scene tiles.
	 * POST: Asking changes nothing.
	 * RETURN: Not applicable.
	 * THROWS: Nothing; a tile outside the scene is simply closed.
	 */
	interface Ground
	{
		/**
		 * WHAT: Whether you can walk from one tile to the one beside it.
		 * FUNCTION: Checks walls, water and everything that blocks.
		 * WHY: A pile you couldn't walk to is behind a wall.
		 * PRE: dx and dy are -1, 0 or 1, and not both 0.
		 * POST: Nothing changes.
		 * RETURN: true if you can
		 * THROWS: Nothing.
		 */
		boolean canStep(int x, int y, int dx, int dy);

		/**
		 * WHAT: Whether something on this tile is meant to be walked through or up to, such as a door or a bank.
		 * FUNCTION: Looks at the actions of what stands there.
		 * WHY: A pile there would sit in the way.
		 * PRE: None.
		 * POST: Nothing changes.
		 * RETURN: true for a door, ladder, gate, bank and so on
		 * THROWS: Nothing.
		 */
		boolean isWayThrough(int x, int y);

		/**
		 * WHAT: Whether you'd not see a pile here.
		 * FUNCTION: Checks what stands between it and the camera.
		 * WHY: A pile behind a tree might as well not be there.
		 * PRE: None.
		 * POST: Nothing changes.
		 * RETURN: true if it's covered
		 * THROWS: Nothing.
		 */
		boolean isHidden(int x, int y);

		/**
		 * WHAT: How uneven a tile is.
		 * FUNCTION: The height of its highest corner less its lowest.
		 * WHY: A flat container on a slope floats on one side and sinks on the other.
		 * PRE: None.
		 * POST: Nothing changes.
		 * RETURN: local units, 0 for flat
		 * THROWS: Nothing.
		 */
		double slope(int x, int y);

		/**
		 * WHAT: How many plants and small things are on a tile.
		 * FUNCTION: Counts them.
		 * WHY: They'd poke through the pile.
		 * PRE: None.
		 * POST: Nothing changes.
		 * RETURN: 0 or more
		 * THROWS: Nothing.
		 */
		int clutter(int x, int y);

		/**
		 * WHAT: How much someone might want to stand beside this tile to use what's on it.
		 * FUNCTION: Adds a little for another tree or rock and more for a door; nothing for what you're working on.
		 * WHY: Your next spot, and everybody else's, should stay clear.
		 * PRE: None.
		 * POST: Nothing changes.
		 * RETURN: the score to add, 0 for an empty tile
		 * THROWS: Nothing.
		 */
		double useScore(int x, int y);
	}

	/**
	 * WHAT: Not used.
	 * FUNCTION: Private, so nobody makes one.
	 * WHY: The rule has no state.
	 * PRE: None.
	 * POST: Not applicable.
	 * RETURN: Nothing (a constructor).
	 * THROWS: Nothing.
	 */
	private SpotFinder()
	{
	}

	/**
	 * WHAT: The best tile for a pile on land.
	 * FUNCTION: For every tile within NEAR_TILES that you can walk to in MOST_STEPS:
	 * 1. Skips your own tile, taken tiles and ways through.
	 * 2. Scores it: close to you and your work, flat, in view, clear of plants and of other things people use, and
	 * tucked against something.
	 * 3. Last, checks what it would cut off, and skips it if that's more than MOST_LOST tiles.
	 * WHY: See the class. The walk is last because it's the most work, and most tiles are out by then.
	 * PRE: (px, py) is your tile. work is {middle east, middle north, half its width, half its depth}, in tiles.
	 * camera is {east, north}, one unit long, pointing from you to the camera.
	 * POST: Nothing changes.
	 * RETURN: {x, y}, or null if there's no good tile
	 * THROWS: NullPointerException if something is null.
	 */
	static int[] onLand(Ground ground, int px, int py, double[] work, double[] camera, Set<Long> taken)
	{
		Checks.notNull(ground, "ground");
		Checks.notNull(work, "work");
		Checks.notNull(camera, "camera");
		Checks.notNull(taken, "taken");
		Map<Long, Integer> steps = walk(ground, px, py, ALL_STEPS, WALK_REACH, NONE_CLOSED);
		int[] best = null;
		double bestScore = Double.MAX_VALUE;
		for (int x = px - NEAR_TILES; x <= px + NEAR_TILES; x++)
		{
			for (int y = py - NEAR_TILES; y <= py + NEAR_TILES; y++)
			{
				long key = PileLayout.key(x, y);
				int far = steps.getOrDefault(key, 0);
				if (far == 0 || far > MOST_STEPS || taken.contains(key) || ground.isWayThrough(x, y))
				{
					continue;
				}
				double score = landScore(ground, x, y, px, py, work, camera);
				if (score >= bestScore)
				{
					continue;
				}
				int lost = steps.size() - 1 - walk(ground, px, py, ALL_STEPS, WALK_REACH, key).size();
				if (lost <= MOST_LOST && score + lost < bestScore)
				{
					bestScore = score + lost;
					best = Spots.tile(x, y);
				}
			}
		}
		return best;
	}

	/**
	 * WHAT: How good one tile on land is; lower is better.
	 * FUNCTION: Adds up everything in onLand()'s second step.
	 * WHY: Kept apart so each part of the rule is one line.
	 * PRE: As onLand().
	 * POST: Nothing changes.
	 * RETURN: the score
	 * THROWS: Nothing.
	 */
	private static double landScore(Ground ground, int x, int y, int px, int py, double[] work, double[] camera)
	{
		double toYou = Math.hypot(x - px, y - py);
		double toWork = Math.hypot(gap(x, work[0], work[HALF_WIDTH]), gap(y, work[1], work[HALF_DEPTH]));
		double score = toYou + WORK_WEIGHT * toWork;
		score += Math.max(0, ground.slope(x, y) - FLAT_SLOPE) / SLOPE_WEIGHT;
		score += ground.isHidden(x, y) ? HIDDEN_SCORE : 0;
		double behind = -((x - px) * camera[0] + (y - py) * camera[1]);
		score += behind > BEHIND_SHARE * toYou ? BEHIND_SCORE : 0;
		score += ground.clutter(x, y) * CLUTTER_SCORE;
		int closed = 0;
		for (int[] side : SIDE_STEPS)
		{
			closed += ground.canStep(x, y, side[0], side[1]) ? 0 : 1;
			score += ground.useScore(x + side[0], y + side[1]);
		}
		return score - TUCKED_SCORE * Math.min(TUCKED_SIDES, closed);
	}

	/**
	 * WHAT: How far a tile is from what you're working on, one way.
	 * FUNCTION: The distance between their edges, or 0 if they touch.
	 * WHY: A big tree is close to every tile around it, not only to its middle.
	 * PRE: half is 0 or more.
	 * POST: Nothing changes.
	 * RETURN: tiles, 0 or more
	 * THROWS: Nothing.
	 */
	private static double gap(int tile, double middle, double half)
	{
		double tileHalf = 1 / 2.0;
		return Math.max(0, Math.abs(tile + tileHalf - middle) - half - tileHalf);
	}

	/**
	 * WHAT: The best tile for a pile on a boat.
	 * FUNCTION: Tries every bit of free deck within NEAR_TILES that you can walk to. The best is near the hook or the
	 * side you fish from, near you, not straight ahead, and doesn't cut the deck in two.
	 * WHY: Decks are narrow and full of gear, so the land rule would find nothing on most of them.
	 * PRE: (px, py) is your tile, (faceX, faceY) the way you face, each -1, 0 or 1, and (nearX, nearY) the tile the
	 * catch comes from.
	 * POST: Nothing changes.
	 * RETURN: {x, y}, or null if there's no free deck, as on a raft
	 * THROWS: NullPointerException if something is null.
	 */
	static int[] onDeck(Ground ground, int px, int py, int faceX, int faceY, int nearX, int nearY, Set<Long> taken)
	{
		Checks.notNull(ground, "ground");
		Checks.notNull(taken, "taken");
		Map<Long, Integer> steps = walk(ground, px, py, SIDE_STEPS, NEAR_TILES, NONE_CLOSED);
		int[] best = null;
		double bestScore = Double.MAX_VALUE;
		for (int x = px - NEAR_TILES; x <= px + NEAR_TILES; x++)
		{
			for (int y = py - NEAR_TILES; y <= py + NEAR_TILES; y++)
			{
				long key = PileLayout.key(x, y);
				if (steps.getOrDefault(key, 0) == 0 || taken.contains(key) || ground.isWayThrough(x, y))
				{
					continue;
				}
				int lost = walk(ground, px, py, SIDE_STEPS, WALK_REACH, NONE_CLOSED).size() - 1
					- walk(ground, px, py, SIDE_STEPS, WALK_REACH, key).size();
				boolean ahead = x == px + faceX && y == py + faceY;
				double score = DECK_LOST_SCORE * lost + Math.hypot(x - nearX, y - nearY)
					+ DECK_YOU_WEIGHT * Math.hypot(x - px, y - py) + (ahead ? DECK_AHEAD_SCORE : 0);
				if (score < bestScore)
				{
					bestScore = score;
					best = Spots.tile(x, y);
				}
			}
		}
		return best;
	}

	/**
	 * WHAT: Every tile you can walk to, and how many steps it takes.
	 * FUNCTION: Spreads out from you one step at a time. A closed tile can't be entered, nor passed on the diagonal.
	 * WHY: Walking once normally and once with the pile's tile closed shows what the pile would cut off.
	 * PRE: moves is SIDE_STEPS or ALL_STEPS. closed is a tile's key, or NONE_CLOSED.
	 * POST: Nothing changes.
	 * RETURN: each tile's key and its steps; yours has 0
	 * THROWS: Nothing.
	 */
	private static Map<Long, Integer> walk(Ground ground, int px, int py, int[][] moves, int reach, long closed)
	{
		Map<Long, Integer> steps = new HashMap<>();
		ArrayDeque<int[]> open = new ArrayDeque<>();
		steps.put(PileLayout.key(px, py), 0);
		open.add(Spots.tile(px, py));
		while (!open.isEmpty())
		{
			int[] from = open.poll();
			int far = steps.get(PileLayout.key(from[0], from[1]));
			for (int[] move : moves)
			{
				int x = from[0] + move[0];
				int y = from[1] + move[1];
				long key = PileLayout.key(x, y);
				boolean tooFar = Math.max(Math.abs(x - px), Math.abs(y - py)) > reach;
				boolean pastCorner = PileLayout.key(x, from[1]) == closed || PileLayout.key(from[0], y) == closed;
				if (!tooFar && key != closed && !pastCorner && !steps.containsKey(key)
					&& ground.canStep(from[0], from[1], move[0], move[1]))
				{
					steps.put(key, far + 1);
					open.add(Spots.tile(x, y));
				}
			}
		}
		return steps;
	}
}
