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
 * WHAT: The game's measuring units, given names so the rest of the plugin never has to write 128 or 2048.
 * FUNCTION: Each name stands for one of the game's fixed numbers:
 * - TILE_SIZE (128) is how many local units wide one tile is, so a number of tiles times TILE_SIZE is a distance in
 *   local units. HALF_TILE is half of that, the middle of a tile.
 * - FULL_TURN (2048) is one full spin in the game's rotation numbers, so HALF_TURN is 1024 and QUARTER_TURN is 512.
 * - TURN_MASK (2047) is used as "& TURN_MASK" to wrap any rotation back into 0 to 2047.
 * - NORMAL_SCALE (128) is how the game says "normal size" for a model, so 64 would be half size.
 * WHY: These numbers show up all over the plugin. Naming them once makes every line that uses them easier to read.
 * PRE: Not applicable.
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: Nothing.
 */
final class Units
{
	/** One tile, in the game's local units. */
	static final int TILE_SIZE = 128;
	/** Half a tile: the middle of a tile is at TILE_SIZE * x + HALF_TILE. */
	static final int HALF_TILE = TILE_SIZE / 2;
	/** One full turn in the game's rotation units. */
	static final int FULL_TURN = 2048;
	/** Half a turn: facing the opposite way. */
	static final int HALF_TURN = FULL_TURN / 2;
	/** A quarter turn: facing sideways. */
	static final int QUARTER_TURN = FULL_TURN / 4;
	/** Keeps a rotation inside 0 to 2047 when used as "& TURN_MASK". */
	static final int TURN_MASK = FULL_TURN - 1;
	/** A model's normal size; the game scales models out of 128. */
	static final int NORMAL_SCALE = 128;

	/**
	 * WHAT: A private constructor, so nobody makes a Units object.
	 * FUNCTION: It's empty on purpose. The class only holds constants.
	 * WHY: There's nothing to create.
	 * PRE: None.
	 * POST: Nothing changes; this is never called.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private Units()
	{
	}
}
