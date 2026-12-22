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
package com.immersiveskilling.kit.paint;

import com.immersiveskilling.kit.core.Checks;
import java.awt.geom.Path2D;
import java.util.function.DoubleSupplier;

/**
 * WHAT: Outlines for particles that need a real shape: a broad leaf, a maple leaf, a petal, a feather and a fish,
 * plus a chip, a splinter and a rough shard for flying pieces.
 * FUNCTION: Each leaf, petal, feather and fish outline lies along the x axis with its tip at x = 1 (most run from
 * -1, a maple leaf from -0.7), so a painter can translate, rotate and scale it to the particle. The chip, splinter
 * and shard are centred on 0, 0 at the size asked for.
 * WHY: An oval reads as a blob; a leaf shape reads as a leaf. Each call builds a fresh path because a Path2D can be
 * changed: a plugin builds the ones it needs once and keeps them.
 * PRE: None.
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: Not applicable; see each method.
 */
public final class Shapes
{
	/** Where a broad leaf's base sits on the x axis. */
	public static final double LEAF_BASE = -1;
	/** Where a broad leaf's tip sits on the x axis. */
	public static final double LEAF_TIP = 1;
	/** How far toward the base a broad leaf's curve control points sit. */
	public static final double LEAF_BACK_CONTROL = -0.75;
	/** How far toward the tip a broad leaf's curve control points sit. */
	public static final double LEAF_FRONT_CONTROL = 0.3;
	/** How far either side of the middle a broad leaf's curve control points sit (the edge reaches 0.45). */
	public static final double LEAF_BULGE = 0.6;
	/** Where a maple leaf's base sits on the x axis. */
	public static final double MAPLE_BASE = -0.7;
	/** How many numbers one point of the maple outline takes (x then y). */
	public static final int POINT_NUMBERS = 2;
	/** Half the maple outline, as x, y pairs from the tip back to the stalk; the other half is its mirror. */
	private static final double[] MAPLE_HALF_OUTLINE =
	{
		1, 0, 0.4, -0.2, 0.55, -0.8, 0.05, -0.38, -0.35, -0.72, -0.5, -0.15
	};
	/** How many numbers one cubic curve takes after its start: two control points and an end, x then y each. */
	public static final int CURVE_NUMBERS = 6;
	/** Where a curve's second control point starts among its CURVE_NUMBERS numbers. */
	private static final int SECOND_CONTROL = 2;
	/** Where a curve's end point starts among its CURVE_NUMBERS numbers. */
	private static final int CURVE_END = 4;
	/** A petal: its base, then two cubic curves (fuller near the tip) round to the base again. */
	private static final double[] PETAL_CURVES =
	{
		-1, 0,
		-0.5, 0.8, 0.55, 0.62, 1, 0,
		0.55, -0.62, -0.5, -0.8, -1, 0
	};
	/** A feather's vane: its quill end, then two cubic curves, the upper side broader, out to the tip and back. */
	private static final double[] FEATHER_CURVES =
	{
		-1, 0,
		-0.7, 0.44, 0.45, 0.46, 1, 0.02,
		0.5, -0.3, -0.6, -0.34, -1, 0
	};
	/** A fish's body: its nose, then two cubic curves round the back and belly to the nose again. */
	private static final double[] FISH_BODY_CURVES =
	{
		1, 0,
		0.62, -0.42, -0.35, -0.38, -0.68, 0,
		-0.35, 0.38, 0.62, 0.42, 1, 0
	};
	/** A fish's forked tail, as x, y corners. */
	private static final double[] FISH_TAIL =
	{
		-0.6, 0, -1.06, -0.36, -0.94, 0, -1.06, 0.36
	};
	/** A fish's back fin, as x, y corners. */
	private static final double[] FISH_BACK_FIN =
	{
		0.38, -0.3, 0.08, -0.62, -0.22, -0.28
	};
	/** A fish's side fin, as x, y corners. */
	private static final double[] FISH_SIDE_FIN =
	{
		0.3, 0.24, 0.05, 0.5, -0.04, 0.26
	};
	/** A splinter's corners, as x, y shares of its length and width: square at one end, pointed at the other. */
	private static final double[] SPLINTER_CORNERS =
	{
		-0.5, -0.5, 0.1, -0.35, 0.5, 0, 0.05, 0.4, -0.5, 0.5
	};
	/** The fewest corners a shard can have. */
	public static final int MIN_SHARD_CORNERS = 3;
	/** The most corners a shard can have. */
	public static final int MAX_SHARD_CORNERS = 8;
	/** How far each shard corner may swing from its even spacing, in radians either way. */
	public static final double SHARD_ANGLE_JITTER = 0.4;
	/** The nearest a shard corner comes to the middle, as a share of its size. */
	public static final double SHARD_NEAREST = 0.55;
	/** Half of something: a rectangle reaches half its length and width either side of its middle. */
	private static final double HALF_SHARE = 0.5;
	/** One full turn, in radians, round which a shard's corners are spread. */
	private static final double FULL_TURN = 2 * Math.PI;

	/**
	 * WHAT: Not used: the class only holds static helpers.
	 * FUNCTION: Private, so nobody makes one.
	 * WHY: Keeps the class a plain toolbox.
	 * PRE: None.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	private Shapes()
	{
	}

	/**
	 * WHAT: A broad leaf: pointed at both ends and full in the middle.
	 * FUNCTION: Two cubic curves from the base at x = -1 to the tip at x = 1, one bulging up and one down.
	 * WHY: Most trees' leaves; from Immersive World.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: a new outline
	 * THROWS: Nothing.
	 */
	public static Path2D broadLeaf()
	{
		Path2D leaf = new Path2D.Double();
		leaf.moveTo(LEAF_BASE, 0);
		leaf.curveTo(LEAF_BACK_CONTROL, -LEAF_BULGE, LEAF_FRONT_CONTROL, -LEAF_BULGE, LEAF_TIP, 0);
		leaf.curveTo(LEAF_FRONT_CONTROL, LEAF_BULGE, LEAF_BACK_CONTROL, LEAF_BULGE, LEAF_BASE, 0);
		leaf.closePath();
		return leaf;
	}

	/**
	 * WHAT: A maple leaf: five pointed lobes joined through notches.
	 * FUNCTION: Starts at the base (x = -0.7), walks one half of the outline (lower lobe, side lobe) out to the tip at
	 * x = 1, then the mirror half back to the base.
	 * WHY: Maple and other lobed trees; from Immersive World.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: a new outline
	 * THROWS: Nothing.
	 */
	public static Path2D mapleLeaf()
	{
		double[] half = MAPLE_HALF_OUTLINE;
		Path2D leaf = new Path2D.Double();
		leaf.moveTo(MAPLE_BASE, 0);
		for (int i = half.length - POINT_NUMBERS; i >= 0; i -= POINT_NUMBERS)
		{
			leaf.lineTo(half[i], half[i + 1]);
		}
		for (int i = POINT_NUMBERS; i < half.length; i += POINT_NUMBERS)
		{
			leaf.lineTo(half[i], -half[i + 1]);
		}
		leaf.closePath();
		return leaf;
	}

	/**
	 * WHAT: A petal: rounded, fuller towards its tip.
	 * FUNCTION: Two cubic curves from the base at x = -1 to the tip at x = 1 and back.
	 * WHY: Petals falling from a picked flower or a farming patch.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: a new outline, x from -1 to 1
	 * THROWS: Nothing.
	 */
	public static Path2D petal()
	{
		return curves(PETAL_CURVES);
	}

	/**
	 * WHAT: A feather's vane: long and narrow, broader on one side.
	 * FUNCTION: Two cubic curves from the quill end at x = -1 to the tip at x = 1 and back.
	 * WHY: Feathers from a chicken or a bird snare; the painter adds the quill and barbs.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: a new outline, x from -1 to 1
	 * THROWS: Nothing.
	 */
	public static Path2D feather()
	{
		return curves(FEATHER_CURVES);
	}

	/**
	 * WHAT: A fish seen from the side: body, forked tail, a back fin and a side fin.
	 * FUNCTION: The body is two cubic curves with its nose at x = 1; the tail and fins are added as closed corners.
	 * WHY: A fish leaping from a fishing spot.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: a new outline, nose at x = 1, tail reaching just past x = -1
	 * THROWS: Nothing.
	 */
	public static Path2D fish()
	{
		Path2D fish = curves(FISH_BODY_CURVES);
		corners(fish, FISH_TAIL, 1, 1);
		corners(fish, FISH_BACK_FIN, 1, 1);
		corners(fish, FISH_SIDE_FIN, 1, 1);
		return fish;
	}

	/**
	 * WHAT: A chip: a plain rectangle.
	 * FUNCTION: Corners at half the length and half the width either side of the middle.
	 * WHY: A wood chip; the painter adds its bark and grain.
	 * PRE: length and width are above 0, in whatever units the painter scales by.
	 * POST: Nothing changes.
	 * RETURN: a new outline, centred on 0, 0
	 * THROWS: IllegalArgumentException if length or width isn't a number above 0.
	 */
	public static Path2D chip(double length, double width)
	{
		Checks.above(length, 0, "length");
		Checks.above(width, 0, "width");
		Path2D chip = new Path2D.Double();
		chip.moveTo(-length * HALF_SHARE, -width * HALF_SHARE);
		chip.lineTo(length * HALF_SHARE, -width * HALF_SHARE);
		chip.lineTo(length * HALF_SHARE, width * HALF_SHARE);
		chip.lineTo(-length * HALF_SHARE, width * HALF_SHARE);
		chip.closePath();
		return chip;
	}

	/**
	 * WHAT: A splinter: square at one end, sharp at the other.
	 * FUNCTION: SPLINTER_CORNERS scaled by the length and width.
	 * WHY: Thin pieces split off a log read as splinters, not chips.
	 * PRE: length and width are above 0.
	 * POST: Nothing changes.
	 * RETURN: a new outline, centred on 0, 0
	 * THROWS: IllegalArgumentException if length or width isn't a number above 0.
	 */
	public static Path2D splinter(double length, double width)
	{
		Checks.above(length, 0, "length");
		Checks.above(width, 0, "width");
		Path2D splinter = new Path2D.Double();
		corners(splinter, SPLINTER_CORNERS, length, width);
		return splinter;
	}

	/**
	 * WHAT: A shard: a rough, uneven chunk with a few corners.
	 * FUNCTION: Spreads the corners evenly round a circle, swings each by up to SHARD_ANGLE_JITTER, and sets each
	 * corner's distance between SHARD_NEAREST and 1 times the size, using numbers from random (each 0 to 1).
	 * WHY: Rock shards and bark flakes; no two alike.
	 * PRE: corners is MIN_SHARD_CORNERS to MAX_SHARD_CORNERS; size is above 0; random gives numbers from 0 to 1
	 * (Particles.between(0, 1) does, so a seeded test repeats).
	 * POST: Nothing changes, except that random moves on.
	 * RETURN: a new outline, centred on 0, 0
	 * THROWS: IllegalArgumentException if corners or size is out of range; NullPointerException if random is null.
	 */
	public static Path2D shard(int corners, double size, DoubleSupplier random)
	{
		Checks.inRange(corners, MIN_SHARD_CORNERS, MAX_SHARD_CORNERS, "corners");
		Checks.above(size, 0, "size");
		Checks.notNull(random, "random");
		Path2D shard = new Path2D.Double();
		for (int i = 0; i < corners; i++)
		{
			double swing = (random.getAsDouble() * 2 - 1) * SHARD_ANGLE_JITTER;
			double angle = FULL_TURN * i / corners + swing;
			double reach = size * (SHARD_NEAREST + (1 - SHARD_NEAREST) * random.getAsDouble());
			if (i == 0)
			{
				shard.moveTo(Math.cos(angle) * reach, Math.sin(angle) * reach);
			}
			else
			{
				shard.lineTo(Math.cos(angle) * reach, Math.sin(angle) * reach);
			}
		}
		shard.closePath();
		return shard;
	}

	/**
	 * WHAT: A closed outline made of cubic curves.
	 * FUNCTION: Moves to the first x, y pair, then makes one curve from each following CURVE_NUMBERS numbers, and
	 * closes the outline.
	 * WHY: The petal, feather and fish body are each written as a short list of numbers.
	 * PRE: numbers holds a start and whole curves.
	 * POST: Nothing changes.
	 * RETURN: a new outline
	 * THROWS: Nothing.
	 */
	private static Path2D curves(double[] numbers)
	{
		Path2D path = new Path2D.Double();
		path.moveTo(numbers[0], numbers[1]);
		for (int i = POINT_NUMBERS; i + CURVE_NUMBERS <= numbers.length; i += CURVE_NUMBERS)
		{
			path.curveTo(numbers[i], numbers[i + 1], numbers[i + SECOND_CONTROL], numbers[i + SECOND_CONTROL + 1],
				numbers[i + CURVE_END], numbers[i + CURVE_END + 1]);
		}
		path.closePath();
		return path;
	}

	/**
	 * WHAT: Adds a closed shape of straight sides to an outline.
	 * FUNCTION: Moves to the first corner, draws a line to each of the rest, and closes it, scaling every x by
	 * across and every y by down.
	 * WHY: The fish's fins and tail and the splinter are lists of corners.
	 * PRE: corners holds x, y pairs.
	 * POST: path has the new closed shape added.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private static void corners(Path2D path, double[] corners, double across, double down)
	{
		path.moveTo(corners[0] * across, corners[1] * down);
		for (int i = POINT_NUMBERS; i < corners.length; i += POINT_NUMBERS)
		{
			path.lineTo(corners[i] * across, corners[i + 1] * down);
		}
		path.closePath();
	}
}
