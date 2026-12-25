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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.runelite.api.Client;
import net.runelite.api.CollisionData;
import net.runelite.api.CollisionDataFlag;
import net.runelite.api.GameObject;
import net.runelite.api.GroundObject;
import net.runelite.api.IndexedObjectSet;
import net.runelite.api.Model;
import net.runelite.api.NPC;
import net.runelite.api.Scene;
import net.runelite.api.SceneTilePaint;
import net.runelite.api.Tile;
import net.runelite.api.WorldView;
import net.runelite.api.coords.LocalPoint;
import org.junit.Test;

/**
 * Tests where a pile goes on a boat, with decks and fittings like the game's own. The crate hung in the air outside the
 * rail (issue #31), and it may never touch a hook, a net, a cannon or anything else on the deck.
 */
public class BoatTest
{
	/** The boat's worldview. */
	private static final int BOAT_VIEW = 3;
	/** The size of a tile in local units. */
	private static final int TILE_SIZE = 128;
	/** How much bigger than the boat its walking map is. */
	private static final int MAP_SURPLUS = 6;
	/** Slack for comparing numbers. */
	private static final double TINY_SLACK = 1e-6;
	/** The letters of deck, and of deck a pile can go on: free, under a sail, or over a flat mark or a low hull. */
	private static final String DECK_LETTERS = "OSmhfNCcPRX";
	/** As DECK_LETTERS, for a pile. */
	private static final String FREE_LETTERS = "OSmf";
	/** The game's own sizes: west, east, south, north, and the height in the south and in the north. */
	private static final Map<Character, float[]> MODEL_SIZES = Map.of('N', floats(-176, -36, -64, 40, 50, 50),
		'C', floats(21, 96, -64, 68, 50, 50), 'R', floats(-5, 5, -60, 500, 20, 700),
		'S', floats(-200, 200, -200, 200, 178, 178), 'm', floats(-47, 47, -47, 47, 5, 5),
		'h', floats(-47, 47, -47, 47, 100, 100), 'f', floats(-47, 47, -47, 47, 36, 36));

	/** On every boat, from every tile, the crate goes on the free tile of deck nearest the middle. */
	@Test
	public void theCrateIsAlwaysInTheMiddleOfTheDeck()
	{
		// Decks like the game's: O is deck, # is closed, ~ is sea, and an anchor hangs on A (closed) and a (open).
		String rail = "~#####~";
		String row = "~AOOOA~";
		String thin = "~AOOA~";
		String cabin = "~####~";
		checkCrate("Raft", "~###~", "~AOA~", "~AOA~", "~AOA~", "~###~");
		checkCrate("Skiff", cabin, thin, thin, thin, thin, cabin, cabin);
		checkCrate("Sloop", rail, row, row, row, row, row, row, rail, rail, rail);
		checkCrate("Sloop with a mast", rail, row, row, row, row, "~AO#OA~", row, row, row, rail);
		checkCrate("Boat without a rail", "~~~~~~~", "~~~~~~~", "~OOOa~~", "~OOOa~~", "~OOOa~~", "~~~~~~~");
	}

	/** A pile stays clear of what's fitted, also when you can walk through it or it comes from the next tile. */
	@Test
	public void theCrateStaysClearOfFittings()
	{
		// N is a net, C a chum station, both reaching over c, P one of the crew, R a rope, S a sail and m a flat mark.
		checkCrate("Nets", "~#####~", "~#OOO#~", "~#cNO#~", "~#cNO#~", "~#OOO#~", "~#####~");
		checkCrate("Chum station", "~#####~", "~#OOO#~", "~#CcO#~", "~#CcO#~", "~#OOO#~", "~#####~");
		checkCrate("Crew", "~#####~", "~#OPO#~", "~#OPO#~", "~#OOO#~", "~#####~");
		checkCrate("Without a shape", "~#####~", "~#OXO#~", "~#OXO#~", "~#OOO#~", "~#####~");
		checkCrate("Rope to the mast", "~#####~", "~#OOO#~", "~#OOO#~", "~#ORO#~", "~#OOO#~", "~#####~");
		// The hull is on the floor under the deck: h comes up through it and f doesn't.
		checkCrate("Hull", "~#####~", "~#hhh#~", "~#hhO#~", "~#fOO#~", "~#hhh#~", "~#####~");
		checkCrate("Under the sail", "~#####~", "~#OSO#~", "~#OmO#~", "~#OSO#~", "~#####~");
	}

	/** Checks a boat from every tile you can stand on. */
	private static void checkCrate(String name, String... rows)
	{
		List<int[]> deck = decksOf(rows);
		double midX = deck.stream().mapToInt(each -> each[0]).summaryStatistics().getMin()
			+ deck.stream().mapToInt(each -> each[0]).summaryStatistics().getMax();
		double midY = deck.stream().mapToInt(each -> each[1]).summaryStatistics().getMin()
			+ deck.stream().mapToInt(each -> each[1]).summaryStatistics().getMax();
		for (int[] you : deck)
		{
			double least = deck.stream().filter(each -> each != you && FREE_LETTERS.indexOf(letterAt(each, rows)) >= 0)
				.mapToDouble(each -> Math.hypot(each[0] - midX / 2, each[1] - midY / 2)).min().orElse(0);
			int[] spot = deckSpot(you, rows);
			String where = name + " from " + Arrays.toString(you) + " to " + Arrays.toString(spot);
			assertTrue(where, FREE_LETTERS.indexOf(letterAt(spot, rows)) >= 0);
			assertEquals(where, least, Math.hypot(spot[0] - midX / 2, spot[1] - midY / 2), TINY_SLACK);
		}
	}

	/** The letter on a tile of a drawing. */
	private static char letterAt(int[] tile, String... rows)
	{
		return rows[rows.length - 1 - tile[1]].charAt(tile[0]);
	}

	/** Every tile of a drawing's deck. */
	private static List<int[]> decksOf(String... rows)
	{
		List<int[]> found = new ArrayList<>();
		for (int y = 0; y < rows.length; y++)
		{
			for (int x = 0; x < rows[0].length(); x++)
			{
				if (DECK_LETTERS.indexOf(rows[rows.length - 1 - y].charAt(x)) >= 0)
				{
					found.add(Spots.tile(x, y));
				}
			}
		}
		return found;
	}

	/** Where a pile goes on a drawn boat. Its walking map has a border, as the game's has. */
	private static int[] deckSpot(int[] you, String... rows)
	{
		double[] spot = SpotFinder.onDeck(groundOf(MAP_SURPLUS, you, rows).onDeckOnly(), you[0], you[1],
			SpotFinder.PILE_REACH);
		return spot == null ? null : Spots.tile((int) spot[0] / TILE_SIZE, (int) spot[1] / TILE_SIZE);
	}

	/** A drawn place, where o is deck without paint, with a walking map this much bigger than it. */
	static SceneGround groundOf(int surplus, int[] you, String... rows)
	{
		int border = Math.min(surplus, 1);
		int wide = rows[0].length();
		List<NPC> crew = new ArrayList<>();
		Tile[][][] tiles = new Tile[2][wide][rows.length];
		int[][][] heights = new int[2][wide][rows.length];
		int[][] flags = new int[wide + surplus][rows.length + surplus];
		for (int x = 0; x < flags.length; x++)
		{
			for (int y = 0; y < flags[x].length; y++)
			{
				int east = x - border;
				int north = y - border;
				boolean isOnMap = east >= 0 && north >= 0 && east < wide && north < rows.length;
				char letter = isOnMap ? rows[rows.length - 1 - north].charAt(east) : '#';
				flags[x][y] = (DECK_LETTERS + "o~a").indexOf(letter) >= 0 ? 0 : CollisionDataFlag.BLOCK_MOVEMENT_FULL;
				if (isOnMap)
				{
					tiles[0][east][north] = "hf".indexOf(letter) < 0 ? null : tile(letter, east, north);
					tiles[1][east][north] = tile("hf".indexOf(letter) < 0 ? letter : 'O', east, north);
					heights[1][east][north] = -TILE_SIZE / 4;
				}
				if (letter == 'P')
				{
					LocalPoint there = LocalPoint.fromScene(east, north, game(WorldView.class, Map.of("getId", 1)));
					crew.add(game(NPC.class, Map.of("getLocalLocation", there)));
				}
			}
		}
		CollisionData[] walking = new CollisionData[2];
		walking[1] = FakeGame.fake(CollisionData.class, (proxy, method, args) -> flags);
		Scene scene = FakeGame.fake(Scene.class, (proxy, method, args) -> tiles);
		IndexedObjectSet<?> aboard = FakeGame.fake(IndexedObjectSet.class, (proxy, method, args) -> crew.iterator());
		WorldView boat = game(WorldView.class, Map.of("getPlane", 1, "getCollisionMaps", walking, "getScene", scene,
			"npcs", aboard, "getTileHeights", heights));
		return new SceneGround(FakeGame.fake(Client.class, (proxy, method, args) -> 0), boat,
			new LocalPoint(you[0] * TILE_SIZE, you[1] * TILE_SIZE, BOAT_VIEW), id -> null, Spots.of(0, 0));
	}

	/** One tile, with what its letter stands for. An anchor (A or a) and X have no shape to go by. */
	private static Tile tile(char letter, int x, int y)
	{
		float[] size = MODEL_SIZES.get(letter);
		Map<String, Object> thing = new HashMap<>();
		thing.put("getId", 1);
		thing.put("getX", (int) Piles.middle(x));
		thing.put("getY", (int) Piles.middle(y));
		thing.put("getRenderable", size == null ? null : model(size));
		Map<String, Object> answers = new HashMap<>();
		answers.put("getGameObjects", Arrays.asList(size == null ? null : game(GameObject.class, thing))
			.toArray(new GameObject[0]));
		answers.put("getGroundObject", "AaX".indexOf(letter) < 0 ? null : game(GroundObject.class, thing));
		answers.put("getSceneTilePaint", DECK_LETTERS.indexOf(letter) < 0 ? null : game(SceneTilePaint.class, thing));
		return game(Tile.class, answers);
	}

	/** Several numbers together. */
	private static float[] floats(float... numbers)
	{
		return numbers;
	}

	/** A model of two faces with this size. */
	private static Model model(float[] size)
	{
		return game(Model.class, Map.of("getFaceCount", 2, "getFaceIndices1", Spots.tile(0, 0), "getFaceIndices2",
			Spots.tile(1, 2), "getFaceIndices3", Spots.tile(3, 3), "getVerticesX",
			floats(size[0], size[1], size[0], size[1]), "getVerticesY", floats(-size[4], -size[4], -size[5], -size[5]),
			"getVerticesZ", floats(size[2], size[2], size[3], size[3])));
	}

	/** A stand-in for something of the game's, with the answers it gives. It answers null to the rest. */
	private static <T> T game(Class<T> type, Map<String, Object> answers)
	{
		return FakeGame.fake(type, (proxy, method, args) -> answers.get(method.getName()));
	}
}
