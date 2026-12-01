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
 * WHAT: Works out two things for piles. First, exactly where each item sits inside a pile, depending on the kind of
 * pile: logs in a crisscross firewood stack, ore and harvests in a rounded heap, catches nested in a basket.
 * Second, which tile the pile itself goes on, so it lands somewhere sensible beside you or beside the resource.
 * WHY: Early on, one crisscross shape was used for everything, so ore and potatoes looked like logs, and a fixed
 * spot behind you could drop the pile inside a wall, a tree or the sea. Splitting the layout out into plain maths
 * keeps it testable and lets each skill pile up its own way.
 * PRE: All offsets are in the game's local units (128 per tile) around the pile's centre, with +y pointing the way
 * you were facing when the pile started. The plugin turns them to match later.
 * POST: Not applicable. The class holds no state.
 * RETURN: Not applicable.
 * THROWS: Nothing.
 */
final class PileLayout
{
	/** Spacing between items in a row, and height of one layer, in local units. */
	static final int SPACING = 26;
	static final int LAYER_HEIGHT = 14;

	/**
	 * WHAT: The three kinds of pile: STACK (crisscross firewood, for logs), HEAP (a rounded mound, for ore,
	 * harvests and made items) and BASKET (catches nested close together, a little off the ground).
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

	// The heap's layers: how many items each holds, how far from the middle, how high.
	private static final int[] HEAP_COUNT = {5, 3, 2, 1};
	private static final int[] HEAP_RADIUS = {24, 13, 7, 0};

	/**
	 * WHAT: A private constructor, so nobody can make a PileLayout object.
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
	 * WHAT: Where item number index sits in a medium firewood stack (the shape a 6-log pile has: 3, 2, 1).
	 * WHY: A short form kept for the original stack shape and its tests. It simply asks the full slot() for a STACK
	 * that holds 6.
	 * PRE: index is 0 or more (0 is the first item that landed).
	 * POST: Nothing changes.
	 * RETURN: {dx, dy, height, orientation} for that item, as described on the full slot()
	 * THROWS: Nothing.
	 */
	static int[] slot(int index)
	{
		return slot(Shape.STACK, index, 6);
	}

	/**
	 * WHAT: Where item number index sits in a pile of the given shape that holds cap items. It hands the work to
	 * the right layout: heap(), basket() or stack().
	 * WHY: Each new item lands on the next free spot, bottom layer first, so you can watch the pile build up one
	 * item at a time.
	 * PRE: index is 0 or more; cap is 1 or more (the pile size setting).
	 * POST: Nothing changes.
	 * RETURN: {dx, dy, height, orientation}: how far from the pile's centre across and along, how high above the
	 * ground, and the item's turn in the game's 0-2047 units, all before the pile is turned to face your way
	 * THROWS: Nothing.
	 */
	static int[] slot(Shape shape, int index, int cap)
	{
		switch (shape)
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
	 * WHAT: The firewood stack: rows of logs that get one shorter each layer up (for ten logs that is 4, 3, 2, 1),
	 * with every layer turned across the one below, like a real woodpile.
	 *   1. Find the bottom row length: the smallest row that, stepping down by one each layer, holds the whole cap.
	 *   2. Walk up the layers, taking each full row off the index, until we find the layer and position this log
	 *      belongs in.
	 *   3. If the stack is already full, keep landing extra logs on the top spot, one layer higher each time.
	 *   4. Space the logs evenly along the row, run odd layers crossways, and add a small fixed wobble so it looks
	 *      stacked by hand rather than by a machine.
	 * WHY: Big piles used to spill sideways into a second little stack. Building one wider stack looks much more
	 * like real firewood.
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
		int offset = (pos * 2 - (count - 1)) * SPACING / 2;
		boolean across = layer % 2 == 1;
		// A little unevenness, the same every time, so it looks stacked by hand.
		int wobble = index * 37 % 9 - 4;
		int dx = across ? wobble : offset;
		int dy = across ? offset : wobble;
		int orientation = ((across ? 512 : 0) + index * 53 % 41 - 20) & 2047;
		return new int[]{dx, dy, layer * LAYER_HEIGHT, orientation};
	}

	/**
	 * WHAT: A rounded heap: a ring of five on the ground, then a ring of three, then two, then one on the very top.
	 * Each item gets its own angle so nothing lines up neatly.
	 *   1. Walk up the rings until the index fits inside one.
	 *   2. Spread the items evenly around that ring, twisting each ring a little so the layers interleave.
	 *   3. Lift each ring 11 units higher than the one below; extra items past the top keep stacking upward.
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
		return new int[]{dx, dy, height, index * 733 & 2047};
	}

	/**
	 * WHAT: Catches nested inside a basket: the first fish sits in the middle and the rest spiral around it, slowly
	 * rising as the basket fills.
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
		return new int[]{(int) Math.round(Math.cos(angle) * r), (int) Math.round(Math.sin(angle) * r), 22 + index / 3 * 6,
			index * 733 & 2047};
	}

	/**
	 * WHAT: Picks the tile for a new pile next to you when there's no resource to put it beside.
	 *   1. Work out which way is left of you and which way is behind you.
	 *   2. Try the tiles in order of preference: behind-left, behind-right, left, right, straight behind, then the
	 *      two front corners.
	 *   3. Skip your own tile and the tile you're working on (straight in front).
	 *   4. Return the first tile you could walk onto.
	 * WHY: A pile inside a wall, a tree or the sea looked broken. Behind and to the side of you is always out of
	 * the way of what you're doing and never blocks your view of the work.
	 * PRE: (px, py) is your scene tile. (fx, fy) is the way you face, each -1, 0 or 1 and not both 0. blocked
	 * answers "can this tile NOT be walked on?" and should say true for tiles off the map.
	 * POST: Nothing changes.
	 * RETURN: {x, y} of the chosen tile, or null if every tile around you is blocked
	 * THROWS: Nothing.
	 */
	static int[] freeTile(int px, int py, int fx, int fy, BiPredicate<Integer, Integer> blocked)
	{
		// Left of the way you face is (-fy, fx); behind is (-fx, -fy).
		int lx = -fy;
		int ly = fx;
		int[][] tries = {
			{-fx + lx, -fy + ly}, {-fx - lx, -fy - ly}, {lx, ly}, {-lx, -ly}, {-fx, -fy}, {fx + lx, fy + ly}, {fx - lx, fy - ly}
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
	 * WHAT: Picks the tile for a resource's own pile: a free tile right next to the tree, rock, fishing spot or
	 * patch, choosing the one closest to you.
	 *   1. Work out the resource's footprint from its middle and size (big trees are 2x2 or 3x3).
	 *   2. Look at every tile in a small square around it.
	 *   3. Skip tiles on the resource itself, tiles not touching it, your own tile, tiles another pile already
	 *      uses, and tiles you couldn't walk on.
	 *   4. Keep the remaining tile nearest to you.
	 * WHY: Each resource keeps its own pile right where it grew, so moving between trees gives each tree its own
	 * stack instead of everything you gather landing in one pile behind you.
	 * PRE: (midX, midY) is the resource's middle in local units (a tile is 128). size is its width in tiles (1 or
	 * more). (px, py) is your scene tile. blocked says whether a tile can't be walked on (water, walls, off the
	 * map). taken holds tiles other piles already use, as key(x, y).
	 * POST: Nothing changes.
	 * RETURN: {x, y} of the scene tile, or null if every tile around the resource is blocked or taken
	 * THROWS: Nothing.
	 */
	static int[] tileBeside(double midX, double midY, int size, int px, int py, BiPredicate<Integer, Integer> blocked,
		java.util.Set<Long> taken)
	{
		double half = Math.max(1, size) * 64.0;
		int cx = (int) Math.floor(midX / 128);
		int cy = (int) Math.floor(midY / 128);
		int reach = Math.max(1, size) / 2 + 2;
		int[] best = null;
		long bestDistance = Long.MAX_VALUE;
		for (int x = cx - reach; x <= cx + reach; x++)
		{
			for (int y = cy - reach; y <= cy + reach; y++)
			{
				double ax = Math.abs(x * 128 + 64 - midX);
				double ay = Math.abs(y * 128 + 64 - midY);
				boolean onResource = ax < half && ay < half;
				boolean beside = ax < half + 128 && ay < half + 128;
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
	 * WHAT: Packs a tile's x and y into one long number: x in the top half, y in the bottom half.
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
