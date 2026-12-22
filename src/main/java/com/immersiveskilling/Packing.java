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
import com.immersiveskilling.kit.core.GameUnits;
import com.immersiveskilling.kit.core.Motion;

/**
 * WHAT: How one kind of item is packed in one pile: how big it's drawn, how many show, and where each one goes.
 * FUNCTION: inside() works that out for a container and loose() for the ground. slot() gives the place of one item.
 * WHY: Everything comes from the item's own shape. Small ones lie side by side, big ones overlap three to a layer,
 * and nothing ever crosses into the next tile.
 * PRE: Built by inside() or loose().
 * POST: It never changes.
 * RETURN: Not applicable.
 * THROWS: Nothing.
 */
final class Packing
{
	/** The least a big item shrinks to, unless it's longer than a whole tile. */
	static final double LEAST_SCALE = 0.8;
	/** How far from the middle of its tile any corner may be. A tile's edge is at 64. */
	static final double EDGE_REACH = 63;
	/** How much longer than the opening an item may stay. */
	private static final double OVERHANG = 1.05;
	/** Above this share of the opening, items can't lie side by side. */
	private static final double BIG_SHARE = 0.62;
	/** Above this share, an item lies right across the container. */
	private static final double LONG_SHARE = 0.97;
	/** The least room small items spread over ... */
	private static final double SMALL_SPREAD = 3;
	/** ... and big ones, so their middles never line up. */
	private static final double BIG_SPREAD = 15;
	/** How far over the rim items may lean. */
	private static final double RIM_LEAN = 4;
	/** The share of a small item's height the next one rests at ... */
	private static final double SMALL_STEP = 0.7;
	/** ... and of a big one's, which sinks in between the others. */
	private static final double BIG_STEP = 0.45;
	/** The most one small item lifts the next ... */
	private static final double MOST_SMALL_STEP = 18;
	/** ... and the most a big one does. */
	private static final double MOST_BIG_STEP = 11;
	/** How much higher a whole layer is than one step. */
	private static final double LAYER_STEPS = 1.6;
	/** The share of an item's height a layer is, at least ... */
	private static final double LAYER_SHARE = 0.6;
	/** ... up to this many units. */
	private static final double MOST_LAYER = 17;
	/** Items taller than this only show a third of your pile size. */
	private static final double VERY_TALL = 45;
	/** How many big items lie in one layer. */
	private static final int LAYER_ITEMS = 3;
	/** How far each big layer is turned from the one below, in radians. */
	private static final double LAYER_TWIST = 1.05;
	/** How much closer to the middle each big layer is. */
	private static final double LAYER_DRAW_IN = 0.22;
	/** Above the first layer, items climb by half steps. */
	private static final double UPPER_CLIMB = 0.5;
	/** How far each big layer turns its items, in game turns. */
	private static final int LAYER_TURN = 430;
	/** As LAYER_TURN, for items that lie right across: hardly at all, so they stay in line. */
	private static final int LONG_LAYER_TURN = 70;
	/** How far each small item is turned from the last. */
	private static final int ITEM_TURN = 733;
	/** How far up the pile each row of the mound starts turning, in radians ... */
	private static final double MOUND_ROW_TURN = 0.6;
	/** ... after this much. */
	private static final double MOUND_START_TURN = 0.5;
	/** Loose heaps: an item this wide needs no extra room ... */
	private static final double HEAP_SMALL = 14;
	/** ... and one this much wider needs the most ... */
	private static final double HEAP_SPAN = 22;
	/** ... which is this much ... */
	private static final double HEAP_MOST_ROOM = 0.75;
	/** ... on top of this. */
	private static final double HEAP_LEAST_ROOM = 0.6;
	/** Where the turn is in what slot() gives back. */
	static final int SLOT_TURN = 3;
	/** The share of an item's height each layer of a loose heap rises. */
	private static final double HEAP_LAYER_SHARE = 0.85;

	/** Where the first six items lie, as shares of the free room: {east, north}. */
	private static final double[][] REST_SPOTS = new double[][]
	{
		{
			0.9, 0.5
		},
		{
			-0.9, 0.5
		},
		{
			0, -0.95
		},
		{
			0.1, 0.3
		},
		{
			0.5, -0.4
		},
		{
			-0.5, -0.2
		}
	};
	/** How the three big items of a layer are turned. */
	private static final int[] LAYER_TURNS = new int[]
	{
		-110, 90, 0
	};
	/** The rows of a mound of 7 to 10, bottom first: how many are in it ... */
	private static final int[] MOUND_COUNT = new int[]
	{
		4, 3, 2, 1
	};
	/** ... and how far out they lie, as a share of the free room. */
	private static final double[] MOUND_REACH = new double[]
	{
		1, 0.72, 0.42, 0
	};

	/** The item's shape. */
	private final ItemMesh mesh;
	/** How big the item is drawn, where 1 is its own size. */
	final double scale;
	/** How many of it show before the next ones sink in. */
	final int mostShown;
	/** The most items the player wants to see. */
	private final int cap;
	/** The container, or null for a loose pile. */
	private final Holder holder;
	/** The arrangement of a loose pile, or null in a container. */
	private final PileLayout.Shape shape;
	/** Whether three make a layer. */
	private boolean big;
	/** Whether it lies right across the container. */
	private boolean across;
	/** How far from the middle items may be. */
	private double room;
	/** How much one item lifts the next. */
	private double step;
	/** How much one big layer lifts the next. */
	private double layer;

	/**
	 * WHAT: Stores what both kinds of packing share.
	 * FUNCTION: Sets the fields that never change.
	 * WHY: inside() and loose() fill in the rest.
	 * PRE: As inside() and loose().
	 * POST: The fields are set.
	 * RETURN: Nothing (a constructor).
	 * THROWS: Nothing.
	 */
	private Packing(ItemMesh mesh, double scale, int mostShown, int cap, Holder holder, PileLayout.Shape shape)
	{
		this.mesh = mesh;
		this.scale = scale;
		this.mostShown = mostShown;
		this.cap = cap;
		this.holder = holder;
		this.shape = shape;
	}

	/**
	 * WHAT: Packs an item in a container.
	 * FUNCTION: In order:
	 * 1. Shrinks it a little if it's longer than the opening, never below LEAST_SCALE unless it's longer than a tile.
	 * 2. Decides whether it's big, meaning three to a layer, and whether it lies right across.
	 * 3. Shows fewer of the big ones: half your pile size when they lie across, a third when they're very tall.
	 * WHY: Ten sharks on top of each other would be a tower. Five in a crate look like a catch, and the label still
	 * counts them all.
	 * PRE: growth is the container's, from Holder.growthFor(). cap is 1 or more.
	 * POST: Nothing changes.
	 * RETURN: the packing
	 * THROWS: NullPointerException if mesh or holder is null; IllegalArgumentException if cap is below 1.
	 */
	static Packing inside(Holder holder, double growth, ItemMesh mesh, int cap)
	{
		Checks.atLeast(cap, 1, "cap");
		double open = Checks.notNull(holder, "holder").openingAt(growth);
		double scale = Math.min(EDGE_REACH * 2 / mesh.length,
			Math.max(LEAST_SCALE, Math.min(1, open * OVERHANG / mesh.length)));
		double length = mesh.length * scale;
		double tall = mesh.tall * scale;
		boolean big = length > open * BIG_SHARE;
		boolean across = length > open * LONG_SHARE;
		int share = !big ? 1 : tall > VERY_TALL ? LAYER_ITEMS : across ? 2 : 1;
		int most = Math.min(cap, Math.max(2, (cap + share - 1) / share));
		Packing packing = new Packing(mesh, scale, most, cap, holder, null);
		packing.big = big;
		packing.across = across;
		packing.room = Math.max(big ? BIG_SPREAD : SMALL_SPREAD, (open - length) / 2 + RIM_LEAN);
		packing.step = Math.min(tall * (big ? BIG_STEP : SMALL_STEP), big ? MOST_BIG_STEP : MOST_SMALL_STEP);
		packing.layer = Math.max(packing.step * LAYER_STEPS, Math.min(tall * LAYER_SHARE, MOST_LAYER));
		return packing;
	}

	/**
	 * WHAT: Packs an item in a loose pile, a woodpile or the original look's fishing basket.
	 * FUNCTION: Keeps PileLayout's arrangement. A heap is spaced to the item's width and height.
	 * WHY: The original look keeps its shapes. Only the spacing was wrong: big things sat inside each other and
	 * small ones floated.
	 * PRE: cap is 1 or more.
	 * POST: Nothing changes.
	 * RETURN: the packing
	 * THROWS: NullPointerException if shape or mesh is null; IllegalArgumentException if cap is below 1.
	 */
	static Packing loose(PileLayout.Shape shape, ItemMesh mesh, int cap)
	{
		Checks.notNull(shape, "shape");
		Packing packing = new Packing(mesh, 1, Checks.atLeast(cap, 1, "cap"), cap, null, shape);
		boolean heap = shape == PileLayout.Shape.HEAP;
		double across = Math.sqrt(mesh.length * mesh.breadth);
		packing.room = heap ? Motion.clamp((across - HEAP_SMALL) / HEAP_SPAN) * HEAP_MOST_ROOM + HEAP_LEAST_ROOM : 1;
		packing.step = heap ? mesh.tall * HEAP_LAYER_SHARE / PileLayout.HEAP_LAYER_HEIGHT : 1;
		return packing;
	}

	/**
	 * WHAT: Where one item goes.
	 * FUNCTION: Works out its place, then slides it back if a corner would leave the tile.
	 * WHY: The pile is the same every time, and never pokes through the wall next to it.
	 * PRE: index is 0 or more; an index past the last place gets the last place.
	 * POST: Nothing changes.
	 * RETURN: {east, north, height, turn}, from the middle of the pile
	 * THROWS: IllegalArgumentException if index is below 0.
	 */
	double[] slot(int index)
	{
		int n = Math.min(Checks.atLeast(index, 0, "index"), mostShown - 1);
		double[] at = holder == null ? looseSlot(n) : big ? bigSlot(n) : smallSlot(n);
		int turn = (int) Math.round(at[3]) & GameUnits.TURN_MASK;
		double[] kept = mesh.keepInside(at[0], at[1], turn, scale, EDGE_REACH);
		return Spots.of(kept[0], kept[1], at[2], turn);
	}

	/**
	 * WHAT: A place in a loose pile.
	 * FUNCTION: Takes PileLayout's place and spaces it.
	 * WHY: See loose().
	 * PRE: n is 0 or more.
	 * POST: Nothing changes.
	 * RETURN: as slot()
	 * THROWS: Nothing.
	 */
	private double[] looseSlot(int n)
	{
		int[] at = PileLayout.slot(shape, n, cap);
		return Spots.of(at[0] * room, at[1] * room, at[2] * step, at[3]);
	}

	/**
	 * WHAT: A place for a big item.
	 * FUNCTION: Three to a layer. Each layer is turned into the gaps of the one below and drawn in a little.
	 * WHY: That's how people stack things that don't fit side by side.
	 * PRE: n is 0 or more.
	 * POST: Nothing changes.
	 * RETURN: as slot()
	 * THROWS: Nothing.
	 */
	private double[] bigSlot(int n)
	{
		int row = n / LAYER_ITEMS;
		int place = n % LAYER_ITEMS;
		double x = REST_SPOTS[place][0];
		double y = REST_SPOTS[place][1];
		double cos = Math.cos(row * LAYER_TWIST);
		double sin = Math.sin(row * LAYER_TWIST);
		double near = room * Math.max(0, 1 - row * LAYER_DRAW_IN);
		return Spots.of((x * cos - y * sin) * near, (x * sin + y * cos) * near,
			holder.restHeight + row * layer + place * step * (row > 0 ? UPPER_CLIMB : 1),
			LAYER_TURNS[place] + row * (across ? LONG_LAYER_TURN : LAYER_TURN));
	}

	/**
	 * WHAT: A place for a small item.
	 * FUNCTION: Up to six use the rest spots: three down, three on top. More than six make a rounded mound.
	 * WHY: Six look tidy as two layers; ten need rows that get smaller, or they'd spill out.
	 * PRE: n is 0 or more.
	 * POST: Nothing changes.
	 * RETURN: as slot()
	 * THROWS: Nothing.
	 */
	private double[] smallSlot(int n)
	{
		if (cap <= REST_SPOTS.length)
		{
			return Spots.of(REST_SPOTS[n][0] * room, REST_SPOTS[n][1] * room,
				holder.restHeight + (n >= LAYER_ITEMS ? step : 0), n * ITEM_TURN);
		}
		int row = 0;
		int place = n;
		while (row < MOUND_COUNT.length - 1 && place >= MOUND_COUNT[row])
		{
			place -= MOUND_COUNT[row++];
		}
		double angle = place * 2 * Math.PI / MOUND_COUNT[row] + row * MOUND_ROW_TURN + MOUND_START_TURN;
		double reach = MOUND_REACH[row] * room;
		return Spots.of(Math.cos(angle) * reach, Math.sin(angle) * reach, holder.restHeight + row * step,
			n * ITEM_TURN);
	}
}
