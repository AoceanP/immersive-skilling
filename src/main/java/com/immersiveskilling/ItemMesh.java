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
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

/**
 * The shape of a model, measured once: how long and tall it is, and where each of its sides faces. Containers and
 * paint both depend on the real shape. Measuring it means a shark is treated as a shark without anybody writing
 * its size down.
 */
final class ItemMesh
{
	/** How finely a side's direction is told apart, so two halves of one flat side count as the same. */
	private static final double DIRECTION_STEPS = 5;
	/** How finely a side's distance from the middle is told apart, in the same way. */
	private static final double PLANE_STEP = 3;
	/** The numbers that turn a side's place into its own random number: a well-known trick from shaders. */
	private static final double SPECK_EAST = 127.1;
	/** As SPECK_EAST, for north. */
	private static final double SPECK_NORTH = 311.7;
	/** As SPECK_EAST, for up. */
	private static final double SPECK_UP = 74.7;
	/** As SPECK_EAST, for the seed. */
	private static final double SPECK_SEED = 53.3;
	/** As SPECK_EAST: what the sine is multiplied by. */
	private static final double SPECK_SCALE = 43758.5453;
	/** The corners of one side. */
	private static final int SIDE_CORNERS = 3;

	/** How much each side faces east, -1 to 1. */
	final double[] east;
	/** How much each side faces north, -1 to 1. */
	final double[] north;
	/** How much each side faces up, -1 to 1. */
	final double[] up;
	/** How far up the item each side is: 0 is the bottom, 1 the top. */
	final double[] height;
	/** How far each side's flat surface is from the middle. */
	private final double[] plane;
	/** The corners that are used, east to west. */
	private final double[] cornerX;
	/** The corners that are used, south to north. */
	private final double[] cornerY;
	/** Its longer side as seen from above, in local units. */
	final double length;
	/** Its shorter side as seen from above. */
	final double breadth;
	/** How far its furthest corner is from its middle, along either way. */
	final double reach;
	/** From its lowest point to its highest. */
	final double tall;
	/** The height of its lowest point; below 0 for one that reaches under its own base. */
	final double lowest;

	/** Measures a model. */
	private ItemMesh(float[] x, float[] down, float[] y, int[] first, int[] second, int[] third)
	{
		int sides = Checks.atLeast(first.length, 1, "sides");
		east = new double[sides];
		north = new double[sides];
		up = new double[sides];
		height = new double[sides];
		plane = new double[sides];
		cornerX = new double[sides * SIDE_CORNERS];
		cornerY = new double[sides * SIDE_CORNERS];
		double[] low = Spots.of(Double.MAX_VALUE, Double.MAX_VALUE, Double.MAX_VALUE);
		double[] high = Spots.of(-Double.MAX_VALUE, -Double.MAX_VALUE, -Double.MAX_VALUE);
		for (int i = 0; i < sides; i++)
		{
			int[] corners = Spots.tile(first[i], second[i], third[i]);
			for (int k = 0; k < SIDE_CORNERS; k++)
			{
				int c = corners[k];
				double[] at = Spots.of(x[c], y[c], -down[c]);
				cornerX[i * SIDE_CORNERS + k] = at[0];
				cornerY[i * SIDE_CORNERS + k] = at[1];
				for (int n = 0; n < at.length; n++)
				{
					low[n] = Math.min(low[n], at[n]);
					high[n] = Math.max(high[n], at[n]);
				}
			}
		}
		double wide = high[0] - low[0];
		double deep = high[1] - low[1];
		// At least 1, so a model with no width can be divided by.
		length = Math.max(1, Math.max(wide, deep));
		breadth = Math.min(wide, deep);
		reach = Math.max(1, Math.max(Math.max(-low[0], high[0]), Math.max(-low[1], high[1])));
		lowest = low[2];
		tall = high[2] - low[2];
		for (int i = 0; i < sides; i++)
		{
			measureSide(i, x, down, y, first[i], second[i], third[i]);
		}
	}

	/** Works out one side's direction and place. */
	private void measureSide(int side, float[] x, float[] down, float[] y, int a, int b, int c)
	{
		double x1 = x[b] - x[a];
		double d1 = down[b] - down[a];
		double y1 = y[b] - y[a];
		double x2 = x[c] - x[a];
		double d2 = down[c] - down[a];
		double y2 = y[c] - y[a];
		double nx = d1 * y2 - d2 * y1;
		double nd = y1 * x2 - y2 * x1;
		double ny = x1 * d2 - x2 * d1;
		double size = Math.sqrt(nx * nx + nd * nd + ny * ny);
		east[side] = size > 0 ? nx / size : 0;
		north[side] = size > 0 ? ny / size : 0;
		up[side] = size > 0 ? -nd / size : 1;
		double midX = (x[a] + x[b] + x[c]) / SIDE_CORNERS;
		double midY = (y[a] + y[b] + y[c]) / SIDE_CORNERS;
		double midUp = -(down[a] + down[b] + down[c]) / SIDE_CORNERS;
		height[side] = (midUp - lowest) / Math.max(1, tall);
		plane[side] = east[side] * midX + north[side] * midY + up[side] * midUp;
	}

	/** Measures a model from the game's own numbers. */
	static ItemMesh of(float[] x, float[] down, float[] y, int[] first, int[] second, int[] third)
	{
		return new ItemMesh(x, down, y, first, second, third);
	}

	/** How many sides it has. */
	int sides()
	{
		return east.length;
	}

	/** A side's own random number. */
	double speck(int side, int seed)
	{
		double v = Math.sin(Math.rint(east[side] * DIRECTION_STEPS) * SPECK_EAST
			+ Math.rint(north[side] * DIRECTION_STEPS) * SPECK_NORTH
			+ Math.rint(up[side] * DIRECTION_STEPS) * SPECK_UP
			+ (seed + Math.rint(plane[side] / PLANE_STEP)) * SPECK_SEED) * SPECK_SCALE;
		return v - Math.floor(v);
	}

	/** The colour most of an item's sides have. */
	static short commonest(short[] colours)
	{
		Map<Short, Integer> count = new HashMap<>();
		short best = colours[0];
		for (short each : colours)
		{
			if (count.merge(each, 1, Integer::sum) > count.get(best))
			{
				best = each;
			}
		}
		return best;
	}

	/** The two colours an item has the most of. */
	static int[] commonColours(short[] sides)
	{
		short first = commonest(sides);
		int left = 0;
		short[] rest = new short[sides.length];
		for (short each : sides)
		{
			if (each != first)
			{
				rest[left++] = each;
			}
		}
		short second = left == 0 ? first : commonest(Arrays.copyOf(rest, left));
		return Spots.tile(Paint.rgb(first), Paint.rgb(second));
	}

	/** Slides a spot so no corner of the item leaves a square. */
	double[] keepInside(double x, double y, int turn, double scale, double edge)
	{
		double[] low = Spots.of(Double.MAX_VALUE, Double.MAX_VALUE);
		double[] high = Spots.of(-Double.MAX_VALUE, -Double.MAX_VALUE);
		for (int i = 0; i < cornerX.length; i++)
		{
			double[] at = PileLayout.turn(cornerX[i] * scale, cornerY[i] * scale, turn);
			for (int n = 0; n < at.length; n++)
			{
				low[n] = Math.min(low[n], at[n]);
				high[n] = Math.max(high[n], at[n]);
			}
		}
		return Spots.of(slide(x, low[0], high[0], edge), slide(y, low[1], high[1], edge));
	}

	/** As keepInside(), one way at a time. */
	private static double slide(double at, double low, double high, double edge)
	{
		double from = -edge - low;
		double to = edge - high;
		return from > to ? (from + to) / 2 : Math.max(from, Math.min(to, at));
	}
}
