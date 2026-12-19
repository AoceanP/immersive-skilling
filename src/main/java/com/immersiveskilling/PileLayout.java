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

import java.util.function.BiPredicate;

/**
 * WHAT: Works out where items sit in a pile, and which tile the pile goes on.
 * FUNCTION: It answers two questions:
 * 1. Where does the next item go? slot() hands each new item the next spot in its pile: stack() for logs, heap()
 *    for ore and harvests, and basket() for fish.
 * 2. Where does the pile go? freeTile() and tileBeside() pick a tile, skipping walls and water. tileBeside() also
 *    skips tiles other piles already use.
 * 3. Which way does the pile face? turn() rotates a spot by the pile's yaw, the same way the game turns models.
 * Everything returns offsets in local units, and turn() faces them your way.
 * WHY: One shape for everything would make ore and potatoes look like logs, and a fixed spot behind you could drop
 * the pile inside a wall, a tree or the sea. Keeping the layout as plain maths makes it testable and lets each
 * skill pile up its own way.
 * PRE: All offsets are in the game's local units (128 per tile) around the pile's centre, with +y pointing behind
 * you and +x to your left when the pile started. turn() faces them that way.
 * POST: Not applicable. The class holds no state.
 * RETURN: Not applicable.
 * THROWS: Not applicable; see each method. Bad arguments are refused through Checks.
 */
final class PileLayout
{
	/** Spacing between items in a row, and height of one layer, in local units. */
	static final int ITEM_SPACING = 26;
	static final int LAYER_HEIGHT = 14;

	/**
	 * WHAT: The three kinds of pile: STACK for logs, HEAP for ore and harvests, BASKET for fish.
	 * FUNCTION: slot() switches on this to choose the right layout.
	 * WHY: Each skill picks the shape that matches what it gathers, and slot() lays the items out by shape.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	enum Shape
	{
		STACK, HEAP, BASKET
	}

	// The heap's layers, bottom first: how many items each holds, and how far from the middle they sit.
	private static final int[] HEAP_COUNT = {5, 3, 2, 1};
	private static final int[] HEAP_RADIUS = {24, 13, 7, 0};

	/**
	 * WHAT: A private constructor, so nobody makes a PileLayout object.
	 * FUNCTION: It's empty on purpose; the class only has static helpers.
	 * WHY: The class is only static helpers; there is nothing to create.
	 * PRE: None.
	 * POST: Nothing changes; this is never called.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private PileLayout()
	{
	}

	/**
	 * WHAT: The spot for an item in a medium log stack.
	 * FUNCTION: It just calls slot(Shape.STACK, index, 6), the full version, for a 6-log stack.
	 * WHY: A short form kept for the original stack shape and its tests.
	 * PRE: index is 0 or more (0 is the first item that landed).
	 * POST: Nothing changes.
	 * RETURN: {dx, dy, height, orientation} for that item, as described on the full slot()
	 * THROWS: IllegalArgumentException if index is below 0 (from the full slot()).
	 */
	static int[] slot(int index)
	{
		return slot(Shape.STACK, index, 6);
	}

	/**
	 * WHAT: The spot for an item in any kind of pile.
	 * FUNCTION: A switch sends HEAP to heap(index), BASKET to basket(index), and everything else to stack(index, cap).
	 * WHY: Each new item lands on the next free spot, bottom layer first, so you can watch the pile build up one
	 * item at a time.
	 * PRE: index is 0 or more; cap is 1 or more (the pile size setting).
	 * POST: Nothing changes.
	 * RETURN: {dx, dy, height, orientation}: how far from the pile's centre across and along, how high above the
	 * ground, and the item's turn in the game's 0-2047 units, all before the pile is turned to face your way
	 * THROWS: NullPointerException if shape is null; IllegalArgumentException if index is below 0 or cap is below 1.
	 */
	static int[] slot(Shape shape, int index, int cap)
	{
		Checks.atLeast(index, 0, "index");
		Checks.atLeast(cap, 1, "cap");
		switch (Checks.notNull(shape, "shape"))
		{
			case HEAP:
				return heap(index);
			case BASKET:
				return basket(index);
			default:
				return stack(index, cap);
		}
	}

	/**
	 * WHAT: Where each log goes in the firewood stack.
	 * FUNCTION: while (base * (base + 1) / 2 < cap) finds how wide the bottom row needs to be. Each row up is one
	 * shorter, so a pile of 10 is 4, 3, 2, 1, and the next loop walks up the rows until it finds the one this log
	 * belongs in. boolean across = layer % 2 == 1 turns every other row crossways, and int wobble = index * 37 % 9
	 * - 4 nudges each log a few units so it looks hand-stacked. The wobble comes from the log's number, so the same
	 * log always lands in the same spot.
	 * WHY: One wide stack that narrows as it rises looks like real firewood, where a big pile split into two
	 * stacks would not.
	 * PRE: index is 0 or more; cap is the pile size.
	 * POST: Nothing changes.
	 * RETURN: {dx, dy, height, orientation}
	 * THROWS: Nothing.
	 */
	private static int[] stack(int index, int cap)
	{
		int base = 2;
		while (base * (base + 1) / 2 < cap)
		{
			base++;
		}
		int layer = 0;
		int count = base;
		int pos = index;
		while (pos >= count && count > 1)
		{
			pos -= count;
			layer++;
			count--;
		}
		// Anything past the top keeps landing on the top log's spot, one layer higher.
		if (pos >= count)
		{
			layer += pos;
			pos = 0;
		}
		int offset = (pos * 2 - (count - 1)) * ITEM_SPACING / 2;
		boolean across = layer % 2 == 1;
		// A little unevenness, the same every time, so it looks stacked by hand.
		int wobble = index * 37 % 9 - 4;
		int dx = across ? wobble : offset;
		int dy = across ? offset : wobble;
		int orientation = ((across ? Units.QUARTER_TURN : 0) + index * 53 % 41 - 20) & Units.TURN_MASK;
		return new int[]{dx, dy, layer * LAYER_HEIGHT, orientation};
	}

	/**
	 * WHAT: Turns a spot in the pile to face the pile's way.
	 * FUNCTION: Rotates (dx, dy) by yaw clockwise, seen from above, which is the way the game turns a model as its
	 * orientation grows (0 faces south, 512 west, 1024 north).
	 * WHY: The spots used to turn the other way. Piles started facing north, south, east or west looked right, but
	 * a pile facing a diagonal had its spots and its logs a quarter turn apart, so logs lay end to end (issue #23).
	 * PRE: yaw is in the game's rotation units (Units.FULL_TURN per turn).
	 * POST: Nothing changes.
	 * RETURN: {x, y} of the turned spot
	 * THROWS: Nothing.
	 */
	static double[] turn(double dx, double dy, int yaw)
	{
		double angle = -yaw * Math.PI * 2 / Units.FULL_TURN;
		double cos = Math.cos(angle);
		double sin = Math.sin(angle);
		return new double[]
		{
			dx * cos - dy * sin, dx * sin + dy * cos
		};
	}

	/**
	 * WHAT: Where each item goes in a rounded heap.
	 * FUNCTION: HEAP_COUNT says each ring holds 5, then 3, 2 and 1, and HEAP_RADIUS says how wide each ring is. The
	 * loop finds which ring this item is in, pos * Math.PI * 2 / HEAP_COUNT[layer] spreads the items evenly around
	 * it, and + layer * 0.7 twists each ring so the layers don't line up. Each ring sits 11 units higher than the
	 * one under it.
	 * WHY: Ore and potatoes tumble into a heap. They don't stack in tidy rows like logs, so they shouldn't look
	 * like they do.
	 * PRE: index is 0 or more.
	 * POST: Nothing changes.
	 * RETURN: {dx, dy, height, orientation}
	 * THROWS: Nothing.
	 */
	private static int[] heap(int index)
	{
		int layer = 0;
		int pos = index;
		while (layer < HEAP_COUNT.length - 1 && pos >= HEAP_COUNT[layer])
		{
			pos -= HEAP_COUNT[layer];
			layer++;
		}
		double angle = pos * Math.PI * 2 / HEAP_COUNT[layer] + layer * 0.7;
		int r = HEAP_RADIUS[layer];
		int dx = (int) Math.round(Math.cos(angle) * r);
		int dy = (int) Math.round(Math.sin(angle) * r);
		int height = Math.min(layer, HEAP_COUNT.length - 1) * 11 + Math.max(0, pos - (HEAP_COUNT[layer] - 1)) * 11;
		return new int[]{dx, dy, height, index * 733 & Units.TURN_MASK};
	}

	/**
	 * WHAT: Where each fish sits in the basket.
	 * FUNCTION: index * 2.39996 is the "golden angle", so each fish lands at a new angle without making a pattern.
	 * The first fish sits in the middle (r is 0), the rest sit 9 to 15 units out, and 22 + index / 3 * 6 lifts them
	 * a little every three fish as the basket fills.
	 * WHY: In a basket, fish lie close together and sit higher than they would on the ground. The spiral uses the
	 * golden angle (about 2.4 radians) so the fish spread out evenly without a pattern showing.
	 * PRE: index is 0 or more.
	 * POST: Nothing changes.
	 * RETURN: {dx, dy, height, orientation}
	 * THROWS: Nothing.
	 */
	private static int[] basket(int index)
	{
		double angle = index * 2.39996;
		double r = index == 0 ? 0 : 9 + (index % 3) * 3;
		return new int[]{(int) Math.round(Math.cos(angle) * r), (int) Math.round(Math.sin(angle) * r),
			22 + index / 3 * 6,
			index * 733 & Units.TURN_MASK};
	}

	/**
	 * WHAT: Picks a free tile beside and behind you for a new pile.
	 * FUNCTION: lx = -fy and ly = fx is "your left". The tries list checks behind-left first, then behind-right, left,
	 * right, straight behind and the two front corners. It skips your own tile and the one in front of you (dx == fx &&
	 * dy == fy), and returns the first tile where blocked.test(...) is false, meaning you could walk on it.
	 * WHY: A pile inside a wall, a tree or the sea looked broken. Behind and to the side of you is always out of the
	 * way of what you're doing and never blocks your view of the work.
	 * PRE: (px, py) is your scene tile. (fx, fy) is the way you face, each -1, 0 or 1 and not both 0. blocked answers
	 * "can this tile NOT be walked on?" and should say true for tiles off the map.
	 * POST: Nothing changes.
	 * RETURN: {x, y} of the chosen tile, or null if every tile around you is blocked
	 * THROWS: NullPointerException if blocked is null; IllegalArgumentException if fx or fy is outside -1..1.
	 */
	static int[] freeTile(int px, int py, int fx, int fy, BiPredicate<Integer, Integer> blocked)
	{
		Checks.notNull(blocked, "blocked");
		Checks.inRange(fx, -1, 1, "fx");
		Checks.inRange(fy, -1, 1, "fy");
		// Left of the way you face is (-fy, fx); behind is (-fx, -fy).
		int lx = -fy;
		int ly = fx;
		int[][] tries =
		{
			{
				-fx + lx, -fy + ly
			},
			{
				-fx - lx, -fy - ly
			},
			{
				lx, ly
			},
			{
				-lx, -ly
			},
			{
				-fx, -fy
			},
			{
				fx + lx, fy + ly
			},
			{
				fx - lx, fy - ly
			}
		};
		for (int[] d : tries)
		{
			int dx = Integer.signum(d[0]);
			int dy = Integer.signum(d[1]);
			if ((dx == 0 && dy == 0) || (dx == fx && dy == fy))
			{
				// Never on you, and never on the tile you're working on.
				continue;
			}
			if (!blocked.test(px + dx, py + dy))
			{
				return new int[]{px + dx, py + dy};
			}
		}
		return null;
	}

	/**
	 * WHAT: Picks the free tile right beside a resource that's closest to you.
	 * FUNCTION: half is half the resource's width, and the loops look at every tile in a small square around it.
	 * onResource skips tiles under the resource, !beside skips tiles not touching it, and it also skips your tile,
	 * taken tiles and blocked tiles. Of what's left, the one with the smallest distance to you wins.
	 * WHY: Each resource keeps its own pile right where it grew, so moving between trees gives each tree its own
	 * stack instead of everything you gather landing in one pile behind you.
	 * PRE: (midX, midY) is the resource's middle in local units (a tile is 128). size is its width in tiles (1 or
	 * more). (px, py) is your scene tile. blocked says whether a tile can't be walked on (water, walls, off the
	 * map). taken holds tiles other piles already use, as key(x, y).
	 * POST: Nothing changes.
	 * RETURN: {x, y} of the scene tile, or null if every tile around the resource is blocked or taken
	 * THROWS: NullPointerException if blocked or taken is null.
	 */
	static int[] tileBeside(double midX, double midY, int size, int px, int py, BiPredicate<Integer, Integer> blocked,
		java.util.Set<Long> taken)
	{
		Checks.notNull(blocked, "blocked");
		Checks.notNull(taken, "taken");
		double half = Math.max(1, size) * (double) Units.HALF_TILE;
		int cx = (int) Math.floor(midX / Units.TILE_SIZE);
		int cy = (int) Math.floor(midY / Units.TILE_SIZE);
		int reach = Math.max(1, size) / 2 + 2;
		int[] best = null;
		long bestDistance = Long.MAX_VALUE;
		for (int x = cx - reach; x <= cx + reach; x++)
		{
			for (int y = cy - reach; y <= cy + reach; y++)
			{
				double ax = Math.abs(x * Units.TILE_SIZE + Units.HALF_TILE - midX);
				double ay = Math.abs(y * Units.TILE_SIZE + Units.HALF_TILE - midY);
				boolean onResource = ax < half && ay < half;
				boolean beside = ax < half + Units.TILE_SIZE && ay < half + Units.TILE_SIZE;
				if (onResource || !beside || (x == px && y == py) || taken.contains(key(x, y)) || blocked.test(x, y))
				{
					continue;
				}
				long distance = (long) (x - px) * (x - px) + (long) (y - py) * (y - py);
				if (distance < bestDistance)
				{
					bestDistance = distance;
					best = new int[]{x, y};
				}
			}
		}
		return best;
	}

	/**
	 * WHAT: One number for a tile, for keeping track of taken tiles.
	 * FUNCTION: ((long) x << 32) puts x in the top half of a long, and ^ (y & 0xffffffffL) puts y in the bottom
	 * half, so every tile gets its own number.
	 * WHY: Sets of taken tiles need one value per tile so two piles never land on top of each other, and a long is
	 * cheaper and simpler than a pair object.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the key for that tile
	 * THROWS: Nothing.
	 */
	static long key(int x, int y)
	{
		return ((long) x << 32) ^ (y & 0xffffffffL);
	}
}
