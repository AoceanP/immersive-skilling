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

import net.runelite.api.Skill;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.NpcID;
import net.runelite.api.gameval.ObjectID;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

/**
 * WHAT: Tests for the Shooting Stars, Forestry and minigame lookups and the checks around their effects.
 * FUNCTION: Each test checks one table or rule in Workplaces, WorkplaceEffects or the plugin's static helpers.
 * WHY: These decide whether an effect plays at all; a wrong id would silently show nothing.
 * PRE: Not applicable.
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: Nothing.
 */
public class WorkplacesTest
{
	/** Something that is no game object, creature or item at all. */
	private static final int NOT_AN_ID = -1;
	/** A size-5 star, in the middle of the range. */
	private static final int MIDDLE_STAR = 5;
	/** A real amount: Normal. */
	private static final double NORMAL = 1;
	/** Any fixed seed, so the test particles are the same every run. */
	private static final long SEED = 7;

	/**
	 * WHAT: Every star size maps to its tier, smallest to biggest.
	 * FUNCTION: Checks the two ends and the middle, and that other ids are NOT_A_STAR.
	 * WHY: The shrink check compares these numbers.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a tier is wrong.
	 */
	@Test
	public void starsHaveTheirSizes()
	{
		assertEquals(Workplaces.SMALLEST_STAR, Workplaces.starTier(ObjectID.STAR_SIZE_ONE_STAR));
		assertEquals(MIDDLE_STAR, Workplaces.starTier(ObjectID.STAR_SIZE_FIVE_STAR));
		assertEquals(Workplaces.BIGGEST_STAR, Workplaces.starTier(ObjectID.STAR_SIZE_NINE_STAR));
		assertEquals(Workplaces.NOT_A_STAR, Workplaces.starTier(NOT_AN_ID));
		assertTrue(Workplaces.isStar(ObjectID.STAR_SIZE_EIGHT_STAR));
		assertFalse(Workplaces.isStar(ObjectID.GATHERING_EVENT_RISING_ROOTS));
	}

	/**
	 * WHAT: Only a smaller star in place of a bigger one is a shrink.
	 * FUNCTION: Checks down a size, the same size, up a size and a non-star.
	 * WHY: The area loading again re-adds the same star; that mustn't burst.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when the rule is wrong.
	 */
	@Test
	public void onlyASmallerStarIsAShrink()
	{
		assertTrue(Workplaces.isShrink(ObjectID.STAR_SIZE_NINE_STAR, ObjectID.STAR_SIZE_EIGHT_STAR));
		assertTrue(Workplaces.isShrink(ObjectID.STAR_SIZE_TWO_STAR, ObjectID.STAR_SIZE_ONE_STAR));
		assertFalse("Same size", Workplaces.isShrink(ObjectID.STAR_SIZE_SIX_STAR, ObjectID.STAR_SIZE_SIX_STAR));
		assertFalse("Bigger", Workplaces.isShrink(ObjectID.STAR_SIZE_THREE_STAR, ObjectID.STAR_SIZE_FOUR_STAR));
		assertFalse("Not a star", Workplaces.isShrink(ObjectID.STAR_SIZE_THREE_STAR, NOT_AN_ID));
	}

	/**
	 * WHAT: Forestry objects map to their events.
	 * FUNCTION: Checks roots, every sapling size, saved saplings, mulch piles, the rainbow and nests.
	 * WHY: A missing id would mean an event shows nothing.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when an id is mapped wrong.
	 */
	@Test
	public void forestryObjectsAreRecognised()
	{
		assertEquals(Workplaces.Forestry.ROOTS, Workplaces.forestryObject(ObjectID.GATHERING_EVENT_RISING_ROOTS));
		assertEquals(Workplaces.Forestry.GLOWING_ROOTS, Workplaces.forestryObject(ObjectID.GATHERING_EVENT_RISING_ROOTS_SPECIAL));
		assertEquals(Workplaces.Forestry.SAPLING, Workplaces.forestryObject(ObjectID.GATHERING_EVENT_SAPLING_1X1));
		assertEquals(Workplaces.Forestry.SAPLING, Workplaces.forestryObject(ObjectID.GATHERING_EVENT_SAPLING_WITHERING_4X4));
		assertEquals(Workplaces.Forestry.SAVED_SAPLING, Workplaces.forestryObject(ObjectID.GATHERING_EVENT_SAPLING_SAVED_3X3));
		assertEquals(Workplaces.Forestry.MULCH_PILE, Workplaces.forestryObject(ObjectID.GATHERING_EVENT_SAPLING_INGREDIENT_4B));
		assertEquals(Workplaces.Forestry.RAINBOW, Workplaces.forestryObject(ObjectID.GATHERING_EVENT_WOODCUTTING_LEPRECHAUN_RAINBOW));
		assertEquals(Workplaces.Forestry.NEST, Workplaces.forestryObject(ObjectID.GATHERING_EVENT_PHEASANT_NEST02));
		assertNull(Workplaces.forestryObject(ObjectID.STAR_SIZE_ONE_STAR));
	}

	/**
	 * WHAT: Forestry creatures map to their events, and isCreature() agrees.
	 * FUNCTION: Checks entlings, bushes, the leprechaun, hives, fox traps, ritual circles and the Freaky Forester.
	 * WHY: These are NPCs, searched differently from objects.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when an id is mapped wrong.
	 */
	@Test
	public void forestryCreaturesAreRecognised()
	{
		assertEquals(Workplaces.Forestry.ENTLING, Workplaces.forestryNpc(NpcID.GATHERING_EVENT_ENTLINGS_NPC_01));
		assertEquals(Workplaces.Forestry.PRUNED_ENTLING, Workplaces.forestryNpc(NpcID.GATHERING_EVENT_ENTLINGS_NPC_01_PRUNED));
		assertEquals(Workplaces.Forestry.FLOWERING, Workplaces.forestryNpc(NpcID.GATHERING_EVENT_FLOWERING_TREE_BUSH_FRUITED_COL08));
		assertEquals(Workplaces.Forestry.LEPRECHAUN, Workplaces.forestryNpc(NpcID.GATHERING_EVENT_WOODCUTTING_LEPRECHAUN));
		assertEquals(Workplaces.Forestry.BEEHIVE, Workplaces.forestryNpc(NpcID.GATHERING_EVENT_BEES_BEEBOX_3));
		assertEquals(Workplaces.Forestry.FOX_TRAP, Workplaces.forestryNpc(NpcID.GATHERING_EVENT_POACHERS_TRAP));
		assertEquals(Workplaces.Forestry.RITUAL, Workplaces.forestryNpc(NpcID.GATHERING_EVENT_ENCHANTED_RITUAL_D_4));
		assertEquals(Workplaces.Forestry.FORESTER, Workplaces.forestryNpc(NpcID.GATHERING_EVENT_PHEASANT_FORESTER));
		assertTrue(Workplaces.isCreature(Workplaces.Forestry.RITUAL));
		assertFalse(Workplaces.isCreature(Workplaces.Forestry.ROOTS));
	}

	/**
	 * WHAT: Forestry rewards are recognised, and their sources and targets are right.
	 * FUNCTION: Checks bark, mulch, pollen and eggs, plus a plain log that isn't one.
	 * WHY: Bark must never reach the Woodcutting log pile.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a reward is handled wrong.
	 */
	@Test
	public void forestryRewardsFlyBetweenTheRightThings()
	{
		assertTrue(Workplaces.isForestryReward(ItemID.FORESTRY_CURRENCY));
		assertFalse(Workplaces.isForestryReward(ItemID.YEW_LOGS));
		assertEquals(Workplaces.Forestry.MULCH_PILE, Workplaces.sourcesOf(ItemID.GATHERING_EVENT_SAPLING_MULCH_STAGE2)[0]);
		assertEquals(Workplaces.Forestry.NEST, Workplaces.sourcesOf(ItemID.GATHERING_EVENT_PHEASANT_EGG01)[0]);
		assertEquals(Workplaces.Forestry.GLOWING_ROOTS, Workplaces.sourcesOf(ItemID.FORESTRY_CURRENCY)[0]);
		assertEquals(Workplaces.Forestry.SAPLING, Workplaces.targetOf(ItemID.GATHERING_EVENT_SAPLING_MULCH));
		assertEquals(Workplaces.Forestry.FLOWERING, Workplaces.targetOf(ItemID.GATHERING_EVENT_FLOWERING_TREE_POWDEREDPOLLEN));
		assertEquals(Workplaces.Forestry.FORESTER, Workplaces.targetOf(ItemID.GATHERING_EVENT_PHEASANT_EGG01));
		assertNull("Bark isn't handed in", Workplaces.targetOf(ItemID.FORESTRY_CURRENCY));
	}

	/**
	 * WHAT: A mulch or pollen stage swap is an upgrade, not a hand-in.
	 * FUNCTION: Checks two mulches, two pollens and a mulch with a pollen.
	 * WHY: Adding an ingredient near the sapling mustn't look like feeding it.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when the rule is wrong.
	 */
	@Test
	public void stageSwapsAreUpgrades()
	{
		assertTrue(Workplaces.sameReward(ItemID.GATHERING_EVENT_SAPLING_MULCH_STAGE1, ItemID.GATHERING_EVENT_SAPLING_MULCH_STAGE2));
		assertTrue(Workplaces.sameReward(ItemID.GATHERING_EVENT_FLOWERING_TREE_POLLEN, ItemID.GATHERING_EVENT_FLOWERING_TREE_POWDEREDPOLLEN));
		assertFalse(Workplaces.sameReward(ItemID.GATHERING_EVENT_SAPLING_MULCH, ItemID.GATHERING_EVENT_FLOWERING_TREE_POLLEN));
	}

	/**
	 * WHAT: Each event creature is spotted by XP of the right skill only.
	 * FUNCTION: Checks forestrySkill() and isRoots().
	 * WHY: Chopping a tree beside a bush mustn't play pollen.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a skill is wrong.
	 */
	@Test
	public void eventCreaturesNeedTheRightSkill()
	{
		assertEquals(Skill.WOODCUTTING, ImmersiveSkillingPlugin.forestrySkill(Workplaces.Forestry.ENTLING));
		assertEquals(Skill.CONSTRUCTION, ImmersiveSkillingPlugin.forestrySkill(Workplaces.Forestry.BEEHIVE));
		assertEquals(Skill.HUNTER, ImmersiveSkillingPlugin.forestrySkill(Workplaces.Forestry.FOX_TRAP));
		assertNull(ImmersiveSkillingPlugin.forestrySkill(Workplaces.Forestry.LEPRECHAUN));
		assertNull(ImmersiveSkillingPlugin.forestrySkill(null));
		assertTrue(ImmersiveSkillingPlugin.isRoots(Workplaces.Forestry.GLOWING_ROOTS));
		assertFalse(ImmersiveSkillingPlugin.isRoots(Workplaces.Forestry.SAPLING));
	}

	/**
	 * WHAT: Bad effect inputs are refused.
	 * FUNCTION: checkAmount() and checkSize() must throw on bad values and pass good ones through; a tinted burst of
	 * a single-shape kind must throw.
	 * WHY: A bad amount or size is a bug to report, not something to draw.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a bad value is accepted.
	 */
	@Test
	public void badEffectInputsThrow()
	{
		assertEquals(NORMAL, WorkplaceEffects.checkAmount(NORMAL), 0);
		assertThrows(() -> WorkplaceEffects.checkAmount(0));
		assertThrows(() -> WorkplaceEffects.checkAmount(Double.NaN));
		assertThrows(() -> WorkplaceEffects.checkAmount(Double.POSITIVE_INFINITY));
		assertThrows(() -> WorkplaceEffects.checkSize(0));
		assertEquals(WorkplaceEffects.MEDIUM_RING, WorkplaceEffects.ringFor(WorkplaceEffects.MEDIUM_RING, 1), 0);
		assertThrows(() -> new Particles(SEED).burst(Particles.Kind.GLOW, 0, 0, 0, 1, NORMAL, WorkplaceEffects.STAR_GOLD));
		assertThrows(() -> new WorkplaceEffects(null));
	}

	/**
	 * WHAT: Tinted cores are lighter than their halos, and white stays white.
	 * FUNCTION: Checks EffectsOverlay.lighter() on white and on gold.
	 * WHY: A tinted particle's core should read as a point of light.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when the colour is wrong.
	 */
	@Test
	public void tintedCoresAreLighter()
	{
		int white = (EffectsOverlay.CHANNEL_MAX << EffectsOverlay.RED_SHIFT) | (EffectsOverlay.CHANNEL_MAX << EffectsOverlay.GREEN_SHIFT)
			| EffectsOverlay.CHANNEL_MAX;
		assertEquals(white, EffectsOverlay.lighter(white));
		int gold = WorkplaceEffects.STAR_GOLD;
		int light = EffectsOverlay.lighter(gold);
		assertTrue((light & EffectsOverlay.CHANNEL_MAX) > (gold & EffectsOverlay.CHANNEL_MAX));
	}

	/**
	 * WHAT: Volcanic Mine, Zalcano, Mixology and Sepulchre ids are recognised.
	 * FUNCTION: Checks each table at both ends of its run, and one id outside it.
	 * WHY: A run that's one off would miss the biggest boulder or the last potion.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when an id is recognised wrong.
	 */
	@Test
	public void minigameIdsAreRecognised()
	{
		assertTrue(Workplaces.isBoulderObject(ObjectID.FOSSIL_MINING_BOULDER_GIANT));
		assertTrue(Workplaces.isBoulderNpc(NpcID.FOSSIL_MINING_BOULDER_TINY_FLOATING));
		assertTrue(Workplaces.isFragment(ItemID.FOSSIL_MINE_FRAGMENT_RUNITE));
		assertFalse(Workplaces.isFragment(ItemID.RUNITE_ORE));
		assertTrue(Workplaces.isZalcanoRock(ObjectID.ZALCANO_ROCK_PARTIAL));
		assertFalse("A spent rock can't be mined", Workplaces.isZalcanoRock(ObjectID.ZALCANO_ROCK_INACTIVE));
		assertTrue(Workplaces.isZalcano(NpcID.ZALCANO_WEAK));
		assertFalse(Workplaces.isZalcano(NpcID.ZALCANO_GOLEM));
		assertEquals(Workplaces.Machine.RETORT, Workplaces.machine(ObjectID.MM_LAB_MACHINE_RETORT_MAL));
		assertEquals(Workplaces.Machine.AGITATOR, Workplaces.machine(ObjectID.MM_LAB_MACHINE_AGITATOR));
		assertEquals(Workplaces.Machine.ALEMBIC, Workplaces.machine(ObjectID.MM_LAB_MACHINE_ALEMBIC_EMPTY));
		assertNull(Workplaces.machine(ObjectID.MM_LAB_HOPPER));
		assertTrue(Workplaces.isVessel(ObjectID.MM_LAB_VESSEL_READY_MAL));
		assertTrue(Workplaces.isPaste(ItemID.MM_LYE_PASTE));
		assertTrue(Workplaces.isUnfinishedMix(ItemID.MM_POTION_MAL_UNFINISHED));
		assertFalse(Workplaces.isUnfinishedMix(ItemID.MM_POTION_MMM_FINISHED));
		assertTrue(Workplaces.isFinishedMix(ItemID.MM_POTION_MAL_FINISHED));
		assertTrue(Workplaces.isCoffin(ObjectID.SEPULCHRE_COFFIN_LID));
	}

	/**
	 * WHAT: Lucky finds are recognised by name and message.
	 * FUNCTION: Checks clue items, nests and the pet messages, plus look-alikes that aren't.
	 * WHY: A wrong match would flourish on a plain item or miss a pet.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when something is recognised wrong.
	 */
	@Test
	public void luckyFindsAreRecognised()
	{
		assertTrue(Workplaces.isClueFind("Clue geode (elite)"));
		assertTrue(Workplaces.isClueFind("Scroll box (beginner)"));
		assertFalse(Workplaces.isClueFind("Clue scroll (hard)"));
		assertFalse(Workplaces.isClueFind(null));
		assertTrue(Workplaces.isNest("Bird nest"));
		assertTrue(Workplaces.isNest("Clue nest (medium)"));
		assertFalse(Workplaces.isNest("Yew logs"));
		assertTrue(Workplaces.isPetMessage("You have a funny feeling like you're being followed."));
		assertTrue(Workplaces.isPetMessage("You feel something weird sneaking into your backpack."));
		assertFalse(Workplaces.isPetMessage("You get some logs."));
		assertFalse(Workplaces.isPetMessage(null));
	}

	/**
	 * WHAT: A star's light rises from higher up the bigger it is, and bad sizes are refused.
	 * FUNCTION: Checks starTop() at both ends and outside the range.
	 * WHY: The in-between motes and shrink glints start at the star's real top.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a height is wrong.
	 */
	@Test
	public void biggerStarsAreTaller()
	{
		assertEquals(WorkplaceEffects.STAR_TOP, WorkplaceEffects.starTop(Workplaces.SMALLEST_STAR), 0);
		assertTrue(WorkplaceEffects.starTop(Workplaces.BIGGEST_STAR) > WorkplaceEffects.starTop(Workplaces.SMALLEST_STAR));
		assertThrows(() -> WorkplaceEffects.starTop(Workplaces.NOT_A_STAR));
		assertThrows(() -> WorkplaceEffects.starTop(Workplaces.BIGGEST_STAR + 1));
	}

	/**
	 * WHAT: Asserts that a piece of code throws an exception it ought to: IllegalArgumentException or
	 * NullPointerException.
	 * FUNCTION: Runs it and fails if nothing, or something else, is thrown.
	 * WHY: JUnit 4 has no assertThrows that the plugin's test setup can use on Java 11.
	 * PRE: job is not null.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when job doesn't throw.
	 */
	private static void assertThrows(Runnable job)
	{
		try
		{
			job.run();
		}
		catch (IllegalArgumentException | NullPointerException expected)
		{
			return;
		}
		throw new AssertionError("Expected an exception");
	}
}
