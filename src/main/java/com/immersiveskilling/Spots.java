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

/**
 * WHAT: Short ways to write a spot or a tile.
 * FUNCTION: Each hands back the numbers it's given as an array.
 * WHY: Spots are passed around as arrays, and Spots.of(x, y, z) reads better than a list in braces.
 * PRE: Not applicable.
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: Nothing.
 */
final class Spots
{
	/**
	 * WHAT: Never made.
	 * FUNCTION: Does nothing.
	 * WHY: Both methods stand on their own.
	 * PRE: None.
	 * POST: Not applicable.
	 * RETURN: Nothing (a constructor).
	 * THROWS: Nothing.
	 */
	private Spots()
	{
	}

	/**
	 * WHAT: A spot, a direction or a size, in local units or shares.
	 * FUNCTION: Hands back the numbers as they are.
	 * WHY: See Spots.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: a new array with the numbers, in order
	 * THROWS: Nothing.
	 */
	static double[] of(double... numbers)
	{
		return numbers;
	}

	/**
	 * WHAT: The same for whole numbers, such as a tile or a pair of colours.
	 * FUNCTION: Hands back the numbers as they are.
	 * WHY: See Spots.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: a new array with the numbers, in order
	 * THROWS: Nothing.
	 */
	static int[] tile(int... numbers)
	{
		return numbers;
	}
}
