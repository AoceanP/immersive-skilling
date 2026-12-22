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
package com.immersiveskilling.kit.core;

/**
 * WHAT: The game's measuring units, given names so no plugin ever has to write 128 or 2048.
 * FUNCTION: TILE_SIZE = 128 is how many local units wide one tile is, so tiles times TILE_SIZE is a distance in
 * units. FULL_TURN = 2048 is one full spin in the game's rotation numbers, so a quarter turn is 512 and half a turn
 * is 1024. TURN_MASK = 2047 is used as "& TURN_MASK" to wrap any rotation back into 0 to 2047. NORMAL_SCALE = 128
 * is how the game says "normal size" for a model, so 64 would be half size.
 * WHY: These numbers show up all over the plugins. Naming them once makes every line that uses them easier to read.
 * It's called GameUnits rather than Units so it never clashes with RuneLite's own config Units annotation.
 * PRE: Not applicable.
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: Nothing.
 */
public final class GameUnits
{
	/** One tile, in the game's local units. */
	public static final int TILE_SIZE = 128;
	/** Half a tile: the middle of a tile is at TILE_SIZE * x + HALF_TILE. */
	public static final int HALF_TILE = TILE_SIZE / 2;
	/** One full turn in the game's rotation units. */
	public static final int FULL_TURN = 2048;
	/** Half a turn: facing the opposite way. */
	public static final int HALF_TURN = FULL_TURN / 2;
	/** A quarter turn: facing sideways. */
	public static final int QUARTER_TURN = FULL_TURN / 4;
	/** Keeps a rotation inside 0 to 2047 when used as "& TURN_MASK". */
	public static final int TURN_MASK = FULL_TURN - 1;
	/** A model's normal size; the game scales models out of 128. */
	public static final int NORMAL_SCALE = 128;

	/**
	 * WHAT: A private constructor, so nobody makes a GameUnits object.
	 * FUNCTION: It's empty on purpose. The class only holds constants.
	 * WHY: There's nothing to create.
	 * PRE: None.
	 * POST: Nothing changes; this is never called.
	 * RETURN: Nothing (a constructor).
	 * THROWS: Nothing.
	 */
	private GameUnits()
	{
	}
}
