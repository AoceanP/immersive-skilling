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

import com.immersiveskilling.kit.props.Props;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import net.runelite.api.Client;
import net.runelite.api.EnumComposition;
import net.runelite.api.Skill;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.NpcID;
import net.runelite.api.gameval.ObjectID;
import net.runelite.api.gameval.VarbitID;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

/**
 * WHAT: Tests for everything 1.7 added: the Shooting Stars, Forestry, minigame and lucky-find lookups, plus the safety
 * checks around their effects.
 * FUNCTION: Each test picks one table or rule and checks it with a few real game ids:
 * - a couple that should match (often the first and last of a run, where "off by one" mistakes hide),
 * - and at least one look-alike that should NOT match.
 * None of these tests need the game running, because Workplaces and WorkplaceEffects never talk to the client.
 * WHY: These lookups decide whether an effect plays at all. A wrong id wouldn't crash anything; it would just quietly
 * show nothing in game, which is the hardest kind of bug to notice. These tests catch it before release.
 * PRE: Not applicable.
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: Nothing.
 */
public class WorkplacesTest
{
	/** An id that can't be any game object, creature or item, for checking that "not found" works. */
	private static final int NOT_AN_ID = -1;
	/** A size-5 star, right in the middle of the 1 to 9 range. */
	private static final int MIDDLE_STAR = 5;
	/** A sensible Effect amount: the "Normal" setting. */
	private static final double NORMAL = 1;
	/** Any fixed seed, so the test particles come out exactly the same on every run. */
	private static final long SEED = 7;
	/** A Tithe Farm patch, and the farm being tested. It shows no items here. */
	private static final LocalPoint PATCH_SPOT = new LocalPoint(6400, 6400, -1);
	private final FakeGame game = new FakeGame();
	private final Fieldwork farm = new Fieldwork(new Particles(SEED), new FlyingItems(new Props(game.getClient()),
		new ItemModels(game.getClient())), (wait, show) -> show.run());
	/** The rune pouch's own numbers for a mind rune and a nature rune, and the tick its tests start at. */
	private static final int MIND_TYPE = 5;
	private static final int NATURE_TYPE = 10;
	private static final int START_TICK = 100;
	/** The pouch being tested, and its slots as the game keeps them. */
	private final RunePouch pouch = new RunePouch();
	private final Map<Integer, Integer> slots = new HashMap<>();
	private final EnumComposition runes = FakeGame.fake(EnumComposition.class, (proxy, method, args) ->
		(Integer) args[0] == MIND_TYPE ? ItemID.MINDRUNE : ItemID.NATURERUNE);
	private final Client bag = FakeGame.fake(Client.class, (proxy, method, args) ->
		method.getName().equals("getEnum") ? runes : (Object) slots.getOrDefault((Integer) args[0], 0));

	/**
	 * WHAT: Checks that every star size gets the right number.
	 * FUNCTION: It checks the smallest (1), the middle (5) and the biggest (9) star, then makes sure a made-up id comes
	 * back as NOT_A_STAR, and that isStar() agrees for a real star and for Forestry roots.
	 * WHY: The shrink check works by comparing these numbers, so if one were wrong, a shrink could be missed or a new
	 * star could look like a shrink.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a size is wrong.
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
	 * WHAT: Checks that only a smaller star replacing a bigger one counts as a shrink.
	 * FUNCTION: It tries each case:
	 * 1. Down one size (9 to 8, and 2 to 1): a shrink.
	 * 2. The same size: not a shrink.
	 * 3. Up a size: not a shrink.
	 * 4. A star replaced by something that isn't a star: not a shrink.
	 * WHY: When you walk back to a star, the area loads again and the same star is added again. That must not set off
	 * the shrink burst.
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
	 * WHAT: Checks that Forestry scenery is matched to the right event.
	 * FUNCTION: It checks both kinds of roots, the smallest sapling and the biggest withering one, a saved sapling, a
	 * mulch pile, the rainbow and a pheasant nest. Last, it makes sure a star isn't mistaken for Forestry.
	 * WHY: A missing id would mean that event's effect never shows.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when an id is matched wrong.
	 */
	@Test
	public void forestryObjectsAreRecognised()
	{
		assertEquals(Workplaces.Forestry.ROOTS,
			Workplaces.forestryObject(ObjectID.GATHERING_EVENT_RISING_ROOTS));
		assertEquals(Workplaces.Forestry.GLOWING_ROOTS,
			Workplaces.forestryObject(ObjectID.GATHERING_EVENT_RISING_ROOTS_SPECIAL));
		assertEquals(Workplaces.Forestry.SAPLING,
			Workplaces.forestryObject(ObjectID.GATHERING_EVENT_SAPLING_1X1));
		assertEquals(Workplaces.Forestry.SAPLING,
			Workplaces.forestryObject(ObjectID.GATHERING_EVENT_SAPLING_WITHERING_4X4));
		assertEquals(Workplaces.Forestry.SAVED_SAPLING,
			Workplaces.forestryObject(ObjectID.GATHERING_EVENT_SAPLING_SAVED_3X3));
		assertEquals(Workplaces.Forestry.MULCH_PILE,
			Workplaces.forestryObject(ObjectID.GATHERING_EVENT_SAPLING_INGREDIENT_4B));
		assertEquals(Workplaces.Forestry.RAINBOW,
			Workplaces.forestryObject(ObjectID.GATHERING_EVENT_WOODCUTTING_LEPRECHAUN_RAINBOW));
		assertEquals(Workplaces.Forestry.NEST,
			Workplaces.forestryObject(ObjectID.GATHERING_EVENT_PHEASANT_NEST02));
		assertNull(Workplaces.forestryObject(ObjectID.STAR_SIZE_ONE_STAR));
	}

	/**
	 * WHAT: Checks that Forestry creatures are matched to the right event, and that isCreature() agrees.
	 * FUNCTION: It checks an entling before and after pruning, a fruited bush, the leprechaun, a beehive, a fox trap,
	 * a ritual circle and the Freaky Forester. Then it checks isCreature() says yes for the ritual and no for roots.
	 * WHY: These are creatures (NPCs) in the game's data, and the plugin searches for them differently from scenery.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when an id is matched wrong.
	 */
	@Test
	public void forestryCreaturesAreRecognised()
	{
		assertEquals(Workplaces.Forestry.ENTLING,
			Workplaces.forestryNpc(NpcID.GATHERING_EVENT_ENTLINGS_NPC_01));
		assertEquals(Workplaces.Forestry.PRUNED_ENTLING,
			Workplaces.forestryNpc(NpcID.GATHERING_EVENT_ENTLINGS_NPC_01_PRUNED));
		assertEquals(Workplaces.Forestry.FLOWERING,
			Workplaces.forestryNpc(NpcID.GATHERING_EVENT_FLOWERING_TREE_BUSH_FRUITED_COL08));
		assertEquals(Workplaces.Forestry.LEPRECHAUN,
			Workplaces.forestryNpc(NpcID.GATHERING_EVENT_WOODCUTTING_LEPRECHAUN));
		assertEquals(Workplaces.Forestry.BEEHIVE, Workplaces.forestryNpc(NpcID.GATHERING_EVENT_BEES_BEEBOX_3));
		assertEquals(Workplaces.Forestry.FOX_TRAP, Workplaces.forestryNpc(NpcID.GATHERING_EVENT_POACHERS_TRAP));
		assertEquals(Workplaces.Forestry.RITUAL,
			Workplaces.forestryNpc(NpcID.GATHERING_EVENT_ENCHANTED_RITUAL_D_4));
		assertEquals(Workplaces.Forestry.FORESTER,
			Workplaces.forestryNpc(NpcID.GATHERING_EVENT_PHEASANT_FORESTER));
		assertTrue(Workplaces.isCreature(Workplaces.Forestry.RITUAL));
		assertFalse(Workplaces.isCreature(Workplaces.Forestry.ROOTS));
	}

	/**
	 * WHAT: Checks that Forestry rewards are recognised, and fly from and to the right places.
	 * FUNCTION: In order:
	 * 1. Bark is a reward; yew logs are not.
	 * 2. Where things come from: mulch from a mulch pile, an egg from a nest, bark from glowing roots first.
	 * 3. Where things go: mulch to the sapling, pollen to a bush, an egg to the Freaky Forester.
	 * 4. Bark isn't handed in anywhere.
	 * WHY: Most of all, bark must never reach the Woodcutting log pile, and each reward should fly the right way.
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
		assertEquals(Workplaces.Forestry.MULCH_PILE,
			Workplaces.sourcesOf(ItemID.GATHERING_EVENT_SAPLING_MULCH_STAGE2)[0]);
		assertEquals(Workplaces.Forestry.NEST, Workplaces.sourcesOf(ItemID.GATHERING_EVENT_PHEASANT_EGG01)[0]);
		assertEquals(Workplaces.Forestry.GLOWING_ROOTS, Workplaces.sourcesOf(ItemID.FORESTRY_CURRENCY)[0]);
		assertEquals(Workplaces.Forestry.SAPLING, Workplaces.targetOf(ItemID.GATHERING_EVENT_SAPLING_MULCH));
		assertEquals(Workplaces.Forestry.FLOWERING,
			Workplaces.targetOf(ItemID.GATHERING_EVENT_FLOWERING_TREE_POWDEREDPOLLEN));
		assertEquals(Workplaces.Forestry.FORESTER, Workplaces.targetOf(ItemID.GATHERING_EVENT_PHEASANT_EGG01));
		assertNull("Bark isn't handed in", Workplaces.targetOf(ItemID.FORESTRY_CURRENCY));
	}

	/**
	 * WHAT: Checks that swapping mulch or pollen for its next stage counts as an upgrade, not a hand-in.
	 * FUNCTION: Two mulch stages: same reward. Raw and powdered pollen: same reward. Mulch and pollen: different.
	 * WHY: Adding an ingredient while standing next to the sapling must not look like feeding it.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when the rule is wrong.
	 */
	@Test
	public void stageSwapsAreUpgrades()
	{
		assertTrue(Workplaces.sameReward(ItemID.GATHERING_EVENT_SAPLING_MULCH_STAGE1,
			ItemID.GATHERING_EVENT_SAPLING_MULCH_STAGE2));
		assertTrue(Workplaces.sameReward(ItemID.GATHERING_EVENT_FLOWERING_TREE_POLLEN,
			ItemID.GATHERING_EVENT_FLOWERING_TREE_POWDEREDPOLLEN));
		assertFalse(Workplaces.sameReward(ItemID.GATHERING_EVENT_SAPLING_MULCH,
			ItemID.GATHERING_EVENT_FLOWERING_TREE_POLLEN));
	}

	/**
	 * WHAT: Checks that each Forestry creature is only spotted by XP of its own skill.
	 * FUNCTION: Entlings give Woodcutting, hives Construction and fox traps Hunter. The leprechaun and a missing event
	 * give nothing. It also checks isRoots() says yes for glowing roots and no for a sapling.
	 * WHY: Chopping a normal tree right beside a bush gives Woodcutting XP too, and that must not play pollen.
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
	 * WHAT: Checks that bad inputs to the effects are refused loudly.
	 * FUNCTION: It goes through each safety check:
	 * - checkAmount() lets "Normal" through, but throws for 0, NaN and infinity.
	 * - checkSize() throws for a size of 0 tiles.
	 * - ringFor() gives the plain base width for a 1-tile thing.
	 * - A tinted burst of GLOW (a single shape, not a spray) throws.
	 * - Making the effects player with no particle system throws.
	 * WHY: A bad amount or size is a bug. It should be reported (the plugin logs it) rather than silently drawing
	 * nothing or flooding the screen.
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
		assertThrows(() -> new Particles(SEED).burst(Particles.Kind.GLOW, 0, 0, 0, 1, NORMAL,
			WorkplaceEffects.STAR_GOLD));
		assertThrows(() -> new WorkplaceEffects(null));
	}

	/**
	 * WHAT: Checks that a tinted particle's core comes out paler than its colour, and that white stays white.
	 * FUNCTION: It builds pure white from the channel constants and checks lighter() leaves it alone (it can't get
	 * any whiter). Then it checks that star gold's blue part goes up, meaning the core really is paler.
	 * WHY: The paler core is what makes a tinted particle look like a glowing point of light.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when the colour is wrong.
	 */
	@Test
	public void tintedCoresAreLighter()
	{
		int white = (EffectsOverlay.CHANNEL_MAX << EffectsOverlay.RED_SHIFT)
			| (EffectsOverlay.CHANNEL_MAX << EffectsOverlay.GREEN_SHIFT)
			| EffectsOverlay.CHANNEL_MAX;
		assertEquals(white, EffectsOverlay.lighter(white));
		int gold = WorkplaceEffects.STAR_GOLD;
		int light = EffectsOverlay.lighter(gold);
		assertTrue((light & EffectsOverlay.CHANNEL_MAX) > (gold & EffectsOverlay.CHANNEL_MAX));
	}

	/**
	 * WHAT: Checks the Volcanic Mine, Zalcano, Mixology and Sepulchre ids.
	 * FUNCTION: For each table it checks an id at the far end of its run (where off-by-one mistakes show up) and one
	 * look-alike that must not match: plain runite ore isn't a fragment, a spent Zalcano rock can't be mined, a golem
	 * isn't Zalcano, the hopper isn't a machine, and a finished potion isn't an unfinished one.
	 * WHY: A run that was one id short would miss the biggest boulder or the last potion.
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
		assertTrue(Workplaces.isCoffin(ObjectID.SEPULCHRE_COFFIN));
		assertTrue(Workplaces.isCoffin(ObjectID.HALLOWED_REWARD_COFFIN_UNLOOTED));
		assertTrue(Workplaces.isCoffin(ObjectID.HALLOWED_FINAL_CHEST_LOOTED));
		assertTrue(Workplaces.isFruit(ItemID.HOSIDIUS_TITHE_FRUIT_C));
		assertTrue(Workplaces.isFruitSack(ObjectID.TITHE_SACK_OF_FRUIT));
		assertTrue(Workplaces.isRumourPart(ItemID.HG_ANTELOPEHOOF_MOON));
		assertTrue(Workplaces.isRumourPart(ItemID.HG_GOAT_PIT_HOOF));
		assertFalse("The sack isn't a part", Workplaces.isRumourPart(ItemID.HG_LOOTSACK_T0));
		assertTrue(Workplaces.isLootSack(ItemID.HG_LOOTSACK_T3));
		assertTrue(Workplaces.isGuildHunter(NpcID.HG_WOLF));
		assertFalse(Workplaces.isGuildHunter(NpcID.HG_VERITY));
	}

	/** One plant's whole life, as the game shows it, ends with its own fruit. */
	@Test
	public void aPlantGrowsUp()
	{
		assertNull("What was there already isn't news", stepTo(ObjectID.HOSIDIUS_TITHE_EMPTY));
		assertEquals(Fieldwork.Step.PLANTED, stepTo(ObjectID.HOSIDIUS_TITHE_B_1_DRY));
		assertEquals(Fieldwork.Step.WATERED, stepTo(ObjectID.HOSIDIUS_TITHE_B_1_WET));
		assertEquals(Fieldwork.Step.GREW, stepTo(ObjectID.HOSIDIUS_TITHE_B_2_DRY));
		assertEquals(Fieldwork.Step.WATERED, stepTo(ObjectID.HOSIDIUS_TITHE_B_2_WET));
		assertEquals(Fieldwork.Step.GREW, stepTo(ObjectID.HOSIDIUS_TITHE_B_3_DRY));
		assertEquals(Fieldwork.Step.WATERED, stepTo(ObjectID.HOSIDIUS_TITHE_B_3_WET));
		assertNull("The same again", stepTo(ObjectID.HOSIDIUS_TITHE_B_3_WET));
		assertEquals(Fieldwork.Step.RIPE, stepTo(ObjectID.HOSIDIUS_TITHE_B_4));
		assertEquals(Fieldwork.Step.PICKED, stepTo(ObjectID.HOSIDIUS_TITHE_EMPTY));
		assertEquals(ItemID.HOSIDIUS_TITHE_FRUIT_B, farm.getFruit());
	}

	/** Every plant can wilt at any stage and is then cleared, and nothing carries over to another area. */
	@Test
	public void aDryPlantWilts()
	{
		assertWilts(ObjectID.HOSIDIUS_TITHE_A_1_DRY, ObjectID.HOSIDIUS_TITHE_A_1_DEAD);
		assertWilts(ObjectID.HOSIDIUS_TITHE_B_3_DRY, ObjectID.HOSIDIUS_TITHE_B_3_DEAD);
		assertWilts(ObjectID.HOSIDIUS_TITHE_C_4, ObjectID.HOSIDIUS_TITHE_C_4_DEAD);
		assertNull("Not a patch", stepTo(ObjectID.TITHE_SACK_OF_FRUIT));
	}

	/** A plant that was there when the area loaded dies, and you clear it. */
	private void assertWilts(int alive, int dead)
	{
		stepTo(ObjectID.HOSIDIUS_TITHE_A_1_DRY);
		farm.forget();
		assertNull("A new area", stepTo(alive));
		assertEquals(Fieldwork.Step.WILTED, stepTo(dead));
		assertEquals(Fieldwork.Step.CLEARED, stepTo(ObjectID.HOSIDIUS_TITHE_EMPTY));
	}

	/** The patch shows another object: says what happened, and makes sure it can be drawn. */
	private Fieldwork.Step stepTo(int objectId)
	{
		Fieldwork.Step step = farm.changed(PATCH_SPOT, objectId);
		if (step != null)
		{
			farm.patch(step, objectId, PATCH_SPOT.getX(), PATCH_SPOT.getY(), 1);
		}
		return step;
	}

	/** Runes crafted into the pouch count once, however many ticks pass, and its last slot works like the first. */
	@Test
	public void craftedRunesAreNoticedOnce()
	{
		assertMindRunes("What was there already isn't new", 50, 0, START_TICK);
		assertMindRunes("Crafted", 77, 27, START_TICK);
		assertMindRunes("Only once", 77, 0, START_TICK + 1);
		slots.put(VarbitID.RUNE_POUCH_TYPE_6, NATURE_TYPE);
		slots.put(VarbitID.RUNE_POUCH_QUANTITY_6, 9);
		assertEquals(Collections.singletonMap(ItemID.NATURERUNE, 9), pouch.added(bag, START_TICK + 2));
	}

	/** Casting a spell, a rune in another slot, and what you put in by hand aren't new. A new world starts over. */
	@Test
	public void otherRunesAreNotNew()
	{
		assertMindRunes("The first look", 50, 0, START_TICK);
		assertMindRunes("A spell", 49, 0, START_TICK);
		slots.put(VarbitID.RUNE_POUCH_TYPE_2, MIND_TYPE);
		slots.put(VarbitID.RUNE_POUCH_QUANTITY_2, 49);
		assertMindRunes("Another slot", 0, 0, START_TICK + 1);
		pouch.leftPack(Collections.singletonList(ItemID.MINDRUNE), START_TICK + 2);
		assertMindRunes("By hand", 11, 0, START_TICK + 3);
		assertMindRunes("Crafted right after", 16, 5, START_TICK + 4);
		pouch.forget();
		assertMindRunes("A new world", 90, 0, START_TICK + 5);
	}

	/** Puts this many mind runes in the first slot, then checks how many count as new, and that nothing else does. */
	private void assertMindRunes(String why, int amount, int added, int tick)
	{
		slots.put(VarbitID.RUNE_POUCH_TYPE_1, MIND_TYPE);
		slots.put(VarbitID.RUNE_POUCH_QUANTITY_1, amount);
		assertEquals(why, added == 0 ? Collections.emptyMap() : Collections.singletonMap(ItemID.MINDRUNE, added),
			pouch.added(bag, tick));
	}

	/**
	 * WHAT: Checks that lucky finds are recognised by their names and chat messages.
	 * FUNCTION: In order:
	 * 1. Clues: a clue geode and a scroll box count; a normal clue scroll (from a monster) and a missing name don't.
	 * 2. Nests: a bird nest and a clue nest count; yew logs don't.
	 * 3. Pets: both real pet messages count; a normal "you get some logs" line and a missing message don't.
	 * WHY: A wrong match would play the gold flourish on an ordinary item, or miss a pet completely.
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
	 * WHAT: Checks that a bigger star's light rises from higher up, and that impossible sizes are refused.
	 * FUNCTION: The smallest star's top is exactly STAR_TOP; the biggest star's top is higher; size 0 and size
	 * 10 both throw.
	 * WHY: The in-between motes and the shrink glints start at the star's real top, so the height must grow with it.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a height is wrong.
	 */
	@Test
	public void biggerStarsAreTaller()
	{
		assertEquals(WorkplaceEffects.STAR_TOP, WorkplaceEffects.starTop(Workplaces.SMALLEST_STAR), 0);
		assertTrue(WorkplaceEffects.starTop(Workplaces.BIGGEST_STAR)
			> WorkplaceEffects.starTop(Workplaces.SMALLEST_STAR));
		assertThrows(() -> WorkplaceEffects.starTop(Workplaces.NOT_A_STAR));
		assertThrows(() -> WorkplaceEffects.starTop(Workplaces.BIGGEST_STAR + 1));
	}

	/**
	 * WHAT: A small helper that checks a piece of code throws the kind of error it's supposed to.
	 * FUNCTION: It runs the code. If it throws IllegalArgumentException or NullPointerException, that's a pass. If it
	 * throws nothing, or some other error, the test fails.
	 * WHY: The JUnit 4 version the plugin's test setup uses on Java 11 has no assertThrows of its own.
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
