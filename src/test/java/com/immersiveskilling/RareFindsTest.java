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

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import net.runelite.api.Skill;
import net.runelite.api.gameval.ItemID;
import org.junit.Test;

/**
 * WHAT: Tests the five kinds of rare find, how they're logged and painted, and the chat lines that name a catch.
 * FUNCTION: Rolls them with a seeded random, saves and loads logs, and paints a box.
 * WHY: The odds are shown to players, so they have to be true, and an old log must never be lost.
 * PRE: None.
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: AssertionError when a check fails.
 */
public class RareFindsTest
{
	/** The usual setting: golden is 1 in 512. */
	private static final int USUAL_ODDS = 512;
	/** How many rolls the odds are measured over. */
	private static final int MANY_ROLLS = 4_000_000;
	/** How far a measured share may be off, as a part of it. */
	private static final double SHARE_SLACK = 0.12;
	/** A log as 1.10.0 saved it, before there were kinds. */
	private static final String SAVED_BY_1_10 =
		"Mining:1,Woodcutting:1;1730000000000|Mining|Iron ore^1720000000000|Woodcutting|Yew logs";

	/**
	 * WHAT: The five kinds have the odds that were agreed on.
	 * FUNCTION: Reads them at each setting.
	 * WHY: The panel and the README show them.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void oddsAreAsPromised()
	{
		assertEquals("1 in 256", RareTier.SILVER.oddsText(USUAL_ODDS));
		assertEquals("1 in 512", RareTier.GOLDEN.oddsText(USUAL_ODDS));
		assertEquals("1 in 1,024", RareTier.CRYSTAL.oddsText(USUAL_ODDS));
		assertEquals("1 in 2,500", RareTier.MOLTEN.oddsText(USUAL_ODDS));
		assertEquals("1 in 5,000", RareTier.CELESTIAL.oddsText(USUAL_ODDS));
		assertEquals(64, RareTier.SILVER.oddsWhen(128));
		assertEquals(625, RareTier.MOLTEN.oddsWhen(128));
		assertEquals(10_000, RareTier.CELESTIAL.oddsWhen(1024));
	}

	/**
	 * WHAT: Rolling gives each kind as often as its odds say.
	 * FUNCTION: Rolls four million times and counts.
	 * WHY: One roll picks one kind, and a mistake there would skew them all.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void rollsMatchTheOdds()
	{
		Random random = new Random(7);
		Map<RareTier, Integer> found = new EnumMap<>(RareTier.class);
		for (int i = 0; i < MANY_ROLLS; i++)
		{
			RareTier tier = RareTier.pick(random.nextDouble(), USUAL_ODDS, true);
			if (tier != null)
			{
				found.merge(tier, 1, Integer::sum);
			}
		}
		for (RareTier each : RareTier.values())
		{
			double expected = MANY_ROLLS / (double) each.oddsWhen(USUAL_ODDS);
			assertEquals(each.getTitle(), expected, found.get(each), expected * SHARE_SLACK);
		}
	}

	/**
	 * WHAT: With "More rare finds" off there are only golden ones, as before 1.11.0.
	 * FUNCTION: Goes through every roll in small steps.
	 * WHY: It's how the plugin always was.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void onlyGoldenWhenAsked()
	{
		for (double roll = 0; roll < 1; roll += 0.0001)
		{
			RareTier tier = RareTier.pick(roll, USUAL_ODDS, false);
			assertEquals(roll < 1.0 / USUAL_ODDS ? RareTier.GOLDEN : null, tier);
		}
		assertEquals("The rarest kind wins the lowest roll", RareTier.CELESTIAL, RareTier.pick(0, USUAL_ODDS, true));
		assertNull(RareTier.pick(0.5, USUAL_ODDS, true));
		assertThrows(IllegalArgumentException.class, () -> RareTier.pick(2, USUAL_ODDS, true));
	}

	/**
	 * WHAT: The log counts each kind, and saving keeps it.
	 * FUNCTION: Records four kinds, saves and loads.
	 * WHY: It's kept for each account.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void theLogKeepsEachKind()
	{
		RareLog log = new RareLog();
		log.record("Mining", "Iron ore", RareTier.GOLDEN, 1);
		log.record("Mining", "Coal", RareTier.GOLDEN, 2);
		log.record("Fishing", "Raw shark", RareTier.MOLTEN, 3);
		log.record("Fishing", "Raw shark", RareTier.CELESTIAL, 4);
		RareLog back = RareLog.load(log.save());
		assertEquals(4, back.total());
		assertEquals(2, back.count(RareTier.GOLDEN));
		assertEquals(1, back.count(RareTier.MOLTEN));
		assertEquals(1, back.count(RareTier.CELESTIAL));
		assertEquals(0, back.count(RareTier.SILVER));
		assertEquals(RareTier.CELESTIAL, back.recent().get(0).tier);
		assertEquals(RareTier.GOLDEN, back.recent().get(3).tier);
		assertEquals(log.save(), back.save());
	}

	/**
	 * WHAT: A log saved before 1.11.0 loads as it was, with every find golden.
	 * FUNCTION: Loads a log just as 1.10.0 wrote it, checks golden ones are still saved that way, and loads a damaged
	 * one.
	 * WHY: Nobody may lose their log to an update.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void oldLogsAreAllGolden()
	{
		RareLog kept = RareLog.load(SAVED_BY_1_10);
		assertEquals(2, kept.count(RareTier.GOLDEN));
		assertEquals("Iron ore", kept.recent().get(0).item);
		assertEquals("Nothing is lost or added", SAVED_BY_1_10, kept.save());
		RareLog old = new RareLog();
		old.record("Mining", "Iron ore", RareTier.GOLDEN, 1);
		assertFalse("Golden finds are saved in the old form", old.save().contains("Golden"));
		assertEquals(1, RareLog.load(old.save()).count(RareTier.GOLDEN));
		RareLog damaged = RareLog.load(old.save() + ";Molten:99,Silver:x,Nothing:1,:");
		assertEquals("More than there are in all isn't believed", 0, damaged.count(RareTier.MOLTEN));
		assertEquals(1, damaged.count(RareTier.GOLDEN));
	}

	/**
	 * WHAT: Each kind paints an item in its own colours, the two moving ones change with time, and the game's
	 * copy is untouched.
	 * FUNCTION: Paints a box with every kind.
	 * WHY: They should be told apart at a glance.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void kindsLookDifferent()
	{
		FakeGame game = new FakeGame();
		game.addBox(1, 40, 30, 20, 700);
		ItemMesh mesh = new ItemModels(game.getClient()).mesh(1);
		short[] plain = new short[mesh.sides()];
		Arrays.fill(plain, (short) 700);
		short[] before = plain.clone();
		Set<String> looks = new HashSet<>();
		for (RareTier each : RareTier.values())
		{
			short[] painted = Paint.rare(mesh, plain, each, 0);
			assertTrue(each + " looks like another", looks.add(Arrays.toString(painted)));
			assertEquals(each.isMoving(), each.frameAt(0.5) != each.frameAt(0));
		}
		assertArrayEquals(before, plain);
		assertThrows(IllegalArgumentException.class,
			() -> Paint.rare(mesh, plain, RareTier.GOLDEN, RareTier.FRAME_COUNT));
	}

	/**
	 * WHAT: Every material paints the sides of an item in more than one shade and keeps its main colour.
	 * FUNCTION: Paints a box as each.
	 * WHY: One flat colour is what the original look has.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void materialsHaveDepth()
	{
		FakeGame game = new FakeGame();
		game.addBox(1, 40, 30, 20, 700);
		ItemMesh mesh = new ItemModels(game.getClient()).mesh(1);
		short[] plain = new short[mesh.sides()];
		Arrays.fill(plain, Paint.packed(0x7A5230));
		for (Matter each : Matter.values())
		{
			Set<Short> shades = new HashSet<>();
			for (short colour : Paint.matter(mesh, plain, each, 0))
			{
				shades.add(colour);
			}
			assertTrue(each + " is flat", shades.size() > 1);
		}
		assertThrows(NullPointerException.class, () -> Paint.matter(mesh, plain, null, 0));
	}

	/**
	 * WHAT: A colour survives the trip to the game's own form and back.
	 * FUNCTION: Packs a few and unpacks them.
	 * WHY: The game has 64 hues, 8 strengths and 128 shades, so it's close, not exact.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void coloursSurvivePacking()
	{
		int[] colours = new int[3];
		colours[0] = 0xC03020;
		colours[1] = 0x3060C0;
		colours[2] = 0x40A040;
		for (int rgb : colours)
		{
			int back = Paint.rgb(Paint.packed(rgb));
			for (int shift = 0; shift <= 16; shift += 8)
			{
				assertEquals(rgb >> shift & 0xFF, back >> shift & 0xFF, 28);
			}
		}
		assertEquals("Wood isn't ice", Paint.packed(0x7A5230), Paint.iceToWood(Paint.packed(0x7A5230), 0, 0));
		assertNotEquals(Paint.packed(0x60A0E0), Paint.iceToWood(Paint.packed(0x60A0E0), 0x4A3018, 0xB08850));
	}

	/**
	 * WHAT: The chat names your catch even when it goes into a barrel or a bag.
	 * FUNCTION: Reads lines as the game writes them.
	 * WHY: The item never reaches your pack then, and guessing showed the wrong fish.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void chatNamesTheCatch()
	{
		assertEquals(ItemID.RAW_LOBSTER, CatchLines.itemIn("You catch a lobster."));
		assertEquals(ItemID.RAW_SHARK, CatchLines.itemIn("You catch a shark!"));
		assertEquals(ItemID.RAW_SHRIMP, CatchLines.itemIn("You catch some shrimps."));
		assertEquals(ItemID.YEW_LOGS, CatchLines.itemIn("You get some yew logs."));
		assertEquals(ItemID.LOGS, CatchLines.itemIn("You get some logs."));
		assertEquals(ItemID.ARCTIC_PINE_LOG, CatchLines.itemIn("You get some arctic pine logs."));
		assertEquals(ItemID.IRON_ORE, CatchLines.itemIn("You manage to mine some iron."));
		assertEquals(ItemID.IRON_ORE, CatchLines.itemIn("You manage to mine some iron ore."));
		assertEquals(ItemID.UNCUT_DIAMOND, CatchLines.itemIn("You just mined a diamond!"));
		assertEquals(ItemID.RAW_TROUT, CatchLines.itemIn("<col=ff0000>You catch a trout.</col>"));
		assertEquals(Skill.MINING, CatchLines.skillOf("You manage to mine some coal."));
	}

	/**
	 * WHAT: Other lines are ignored, and an unknown catch is never guessed.
	 * FUNCTION: Tries both and nothing at all.
	 * WHY: A wrong item is worse than none.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void otherLinesAreIgnored()
	{
		assertNull(CatchLines.skillOf("You swing your pick at the rock."));
		assertEquals(CatchLines.NO_ITEM, CatchLines.itemIn("Welcome to Old School RuneScape."));
		assertEquals(CatchLines.NO_ITEM, CatchLines.itemIn(null));
		assertEquals(Skill.FISHING, CatchLines.skillOf("You catch a strange thing."));
		assertEquals(CatchLines.NO_ITEM, CatchLines.itemIn("You catch a strange thing."));
	}
}
