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
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.NpcID;
import net.runelite.api.gameval.ObjectID;

/**
 * WHAT: The plugin's "phone book" of game ids for the special places it decorates.
 * FUNCTION: It covers Shooting Stars, every Forestry event, Volcanic Mine, Zalcano, Mastering Mixology and the Hallowed
 * Sepulchre, plus the item names and chat messages behind lucky finds (bird nests, clues and pets). Think of it as a
 * set of lookup tables with a few small questions you can ask them. When the class loads, the tables are filled once
 * from RuneLite's named id constants. After that, the rest of the plugin just asks things like:
 * - "Is this object a star, and how big is it?" (starTier, isStar, isShrink)
 * - "Which Forestry event does this object or creature belong to?" (forestryObject, forestryNpc)
 * - "Is this item a Forestry reward, and where did it come from or go to?" (isForestryReward, sourcesOf, targetOf)
 * - "Is this a Volcanic Mine boulder, a Zalcano rock, a Mixology machine or a coffin?"
 * - "Is this item a clue or a nest, and is this chat line a pet message?"
 * Apart from the two private helpers that fill them, every method here only reads the tables. None of them talk
 * to the game client, so they are safe to call from anywhere and easy to unit test.
 * WHY: These activities are tricky for the rest of the plugin. Some give XP with no item at all (mining a star), and
 * some give an item that must NOT land on a skilling pile (bark from Forestry roots). To handle them, the plugin has
 * to recognise exactly what you are working on. Ids are exact where names are not: every fishing spot is called
 * "Fishing spot", but a Rising roots object has its own id. Keeping all of this apart from the game client means the
 * tests in WorkplacesTest can check every table.
 * PRE: Not applicable.
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: Nothing.
 */
final class Workplaces
{
	// ---- Shooting Stars -------------------------------------------------------------------------

	/** starTier() gives this back for anything that is not a star, so "0" means "not a star". */
	static final int NOT_A_STAR = 0;
	/** The smallest star the game has: size 1, the last layer before it crumbles away. */
	static final int SMALLEST_STAR = 1;
	/** The biggest star the game has: size 9, the one that just crashed. */
	static final int BIGGEST_STAR = 9;

	/**
	 * Every star object, smallest first. A star's size is simply its place in this list plus one, so the first entry
	 * is size 1 and the last is size 9. When you mine out a layer, the game swaps the star for the entry just before
	 * it in this list.
	 */
	private static final int[] STARS_BY_SIZE =
	{
		ObjectID.STAR_SIZE_ONE_STAR,
		ObjectID.STAR_SIZE_TWO_STAR,
		ObjectID.STAR_SIZE_THREE_STAR,
		ObjectID.STAR_SIZE_FOUR_STAR,
		ObjectID.STAR_SIZE_FIVE_STAR,
		ObjectID.STAR_SIZE_SIX_STAR,
		ObjectID.STAR_SIZE_SEVEN_STAR,
		ObjectID.STAR_SIZE_EIGHT_STAR,
		ObjectID.STAR_SIZE_NINE_STAR,
	};

	/** A quick way to go from a star's object id to its size, built once from STARS_BY_SIZE below. */
	private static final Map<Integer, Integer> STAR_SIZE = new HashMap<>();

	// Fill STAR_SIZE: walk STARS_BY_SIZE from smallest to biggest and give each star its size (1, 2, 3 ... 9).
	static
	{
		for (int i = 0; i < STARS_BY_SIZE.length; i++)
		{
			STAR_SIZE.put(STARS_BY_SIZE[i], i + SMALLEST_STAR);
		}
	}

	// ---- Forestry -------------------------------------------------------------------------------

	/**
	 * WHAT: A name for every Forestry thing the plugin has an effect for.
	 * FUNCTION: Each value is one thing you can interact with during a Forestry event:
	 * - ROOTS and GLOWING_ROOTS: the plain and the glowing (special) Rising roots you chop.
	 * - SAPLING: the Struggling sapling you feed mulch to. MULCH_PILE: the ingredient piles you take mulch from.
	 * - SAVED_SAPLING: the sapling once it's been saved and blooms.
	 * - ENTLING and PRUNED_ENTLING: a Tangled Entling before and after you prune it.
	 * - FLOWERING: a Flowering bush that you collect pollen from and pollinate.
	 * - LEPRECHAUN and RAINBOW: the Woodcutting Leprechaun and the end of its rainbow that you step on.
	 * - BEEHIVE: an unfinished hive you build. FOX_TRAP: a Poacher's trap you disarm.
	 * - RITUAL: one of the Enchantment Ritual circles you step on.
	 * - NEST and FORESTER: the Pheasant Control nest you take eggs from, and the Freaky Forester you give them to.
	 * WHY: Giving each event one clear name keeps the plugin's code readable ("case FOX_TRAP:" instead of a raw id),
	 * and lets a test check that each event's id table is filled in.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	enum Forestry
	{
		ROOTS, GLOWING_ROOTS, SAPLING, MULCH_PILE, SAVED_SAPLING, ENTLING, PRUNED_ENTLING, FLOWERING, LEPRECHAUN,
		RAINBOW, BEEHIVE, FOX_TRAP, RITUAL, NEST, FORESTER
	}

	/** Forestry scenery (objects), by game id: roots, saplings, mulch piles, the rainbow and pheasant nests. */
	private static final Map<Integer, Forestry> FORESTRY_OBJECTS = new HashMap<>();
	/**
	 * Forestry creatures (NPCs), by game id: entlings, Flowering bushes, the leprechaun, beehives, fox traps, ritual
	 * circles and the Freaky Forester. Bushes, hives, traps and circles look like scenery, but the game stores them
	 * as creatures, which is why they live in this table.
	 */
	private static final Map<Integer, Forestry> FORESTRY_NPCS = new HashMap<>();

	// Fill both Forestry tables. Each event can have one id or many (a sapling has a different id for every size and
	// for when it's withering), so putAll() files a whole list of ids under one event at a time.
	static
	{
		// Scenery first.
		FORESTRY_OBJECTS.put(ObjectID.GATHERING_EVENT_RISING_ROOTS, Forestry.ROOTS);
		FORESTRY_OBJECTS.put(ObjectID.GATHERING_EVENT_RISING_ROOTS_SPECIAL, Forestry.GLOWING_ROOTS);
		putAll(FORESTRY_OBJECTS, Forestry.SAPLING,
			ObjectID.GATHERING_EVENT_SAPLING_1X1, ObjectID.GATHERING_EVENT_SAPLING_2X2,
			ObjectID.GATHERING_EVENT_SAPLING_3X3, ObjectID.GATHERING_EVENT_SAPLING_4X4,
			ObjectID.GATHERING_EVENT_SAPLING_WITHERING_1X1, ObjectID.GATHERING_EVENT_SAPLING_WITHERING_2X2,
			ObjectID.GATHERING_EVENT_SAPLING_WITHERING_3X3, ObjectID.GATHERING_EVENT_SAPLING_WITHERING_4X4);
		putAll(FORESTRY_OBJECTS, Forestry.SAVED_SAPLING,
			ObjectID.GATHERING_EVENT_SAPLING_SAVED_1X1, ObjectID.GATHERING_EVENT_SAPLING_SAVED_2X2,
			ObjectID.GATHERING_EVENT_SAPLING_SAVED_3X3, ObjectID.GATHERING_EVENT_SAPLING_SAVED_4X4);
		putAll(FORESTRY_OBJECTS, Forestry.MULCH_PILE,
			ObjectID.GATHERING_EVENT_SAPLING_INGREDIENT_1, ObjectID.GATHERING_EVENT_SAPLING_INGREDIENT_2,
			ObjectID.GATHERING_EVENT_SAPLING_INGREDIENT_3, ObjectID.GATHERING_EVENT_SAPLING_INGREDIENT_4A,
			ObjectID.GATHERING_EVENT_SAPLING_INGREDIENT_4B, ObjectID.GATHERING_EVENT_SAPLING_INGREDIENT_4C,
			ObjectID.GATHERING_EVENT_SAPLING_INGREDIENT_5);
		FORESTRY_OBJECTS.put(ObjectID.GATHERING_EVENT_WOODCUTTING_LEPRECHAUN_RAINBOW, Forestry.RAINBOW);
		putAll(FORESTRY_OBJECTS, Forestry.NEST, ObjectID.GATHERING_EVENT_PHEASANT_NEST01,
			ObjectID.GATHERING_EVENT_PHEASANT_NEST02);

		// Then the creatures. A Flowering bush has a plain and a "fruited" id for each of its eight colours.
		FORESTRY_NPCS.put(NpcID.GATHERING_EVENT_ENTLINGS_NPC_01, Forestry.ENTLING);
		FORESTRY_NPCS.put(NpcID.GATHERING_EVENT_ENTLINGS_NPC_01_PRUNED, Forestry.PRUNED_ENTLING);
		putAll(FORESTRY_NPCS, Forestry.FLOWERING,
			NpcID.GATHERING_EVENT_FLOWERING_TREE_BUSH_COL01,
			NpcID.GATHERING_EVENT_FLOWERING_TREE_BUSH_FRUITED_COL01,
			NpcID.GATHERING_EVENT_FLOWERING_TREE_BUSH_COL02,
			NpcID.GATHERING_EVENT_FLOWERING_TREE_BUSH_FRUITED_COL02,
			NpcID.GATHERING_EVENT_FLOWERING_TREE_BUSH_COL03,
			NpcID.GATHERING_EVENT_FLOWERING_TREE_BUSH_FRUITED_COL03,
			NpcID.GATHERING_EVENT_FLOWERING_TREE_BUSH_COL04,
			NpcID.GATHERING_EVENT_FLOWERING_TREE_BUSH_FRUITED_COL04,
			NpcID.GATHERING_EVENT_FLOWERING_TREE_BUSH_COL05,
			NpcID.GATHERING_EVENT_FLOWERING_TREE_BUSH_FRUITED_COL05,
			NpcID.GATHERING_EVENT_FLOWERING_TREE_BUSH_COL06,
			NpcID.GATHERING_EVENT_FLOWERING_TREE_BUSH_FRUITED_COL06,
			NpcID.GATHERING_EVENT_FLOWERING_TREE_BUSH_COL07,
			NpcID.GATHERING_EVENT_FLOWERING_TREE_BUSH_FRUITED_COL07,
			NpcID.GATHERING_EVENT_FLOWERING_TREE_BUSH_COL08,
			NpcID.GATHERING_EVENT_FLOWERING_TREE_BUSH_FRUITED_COL08);
		FORESTRY_NPCS.put(NpcID.GATHERING_EVENT_WOODCUTTING_LEPRECHAUN, Forestry.LEPRECHAUN);
		putAll(FORESTRY_NPCS, Forestry.BEEHIVE,
			NpcID.GATHERING_EVENT_BEES_BEEBOX_1, NpcID.GATHERING_EVENT_BEES_BEEBOX_2,
			NpcID.GATHERING_EVENT_BEES_BEEBOX_3, NpcID.GATHERING_EVENT_BEES_BEEBOX_4);
		FORESTRY_NPCS.put(NpcID.GATHERING_EVENT_POACHERS_TRAP, Forestry.FOX_TRAP);
		// The ritual has four sets of circles (A to D), each with four ids.
		putAll(FORESTRY_NPCS, Forestry.RITUAL,
			NpcID.GATHERING_EVENT_ENCHANTED_RITUAL_A_1, NpcID.GATHERING_EVENT_ENCHANTED_RITUAL_A_2,
			NpcID.GATHERING_EVENT_ENCHANTED_RITUAL_A_3, NpcID.GATHERING_EVENT_ENCHANTED_RITUAL_A_4,
			NpcID.GATHERING_EVENT_ENCHANTED_RITUAL_B_1, NpcID.GATHERING_EVENT_ENCHANTED_RITUAL_B_2,
			NpcID.GATHERING_EVENT_ENCHANTED_RITUAL_B_3, NpcID.GATHERING_EVENT_ENCHANTED_RITUAL_B_4,
			NpcID.GATHERING_EVENT_ENCHANTED_RITUAL_C_1, NpcID.GATHERING_EVENT_ENCHANTED_RITUAL_C_2,
			NpcID.GATHERING_EVENT_ENCHANTED_RITUAL_C_3, NpcID.GATHERING_EVENT_ENCHANTED_RITUAL_C_4,
			NpcID.GATHERING_EVENT_ENCHANTED_RITUAL_D_1, NpcID.GATHERING_EVENT_ENCHANTED_RITUAL_D_2,
			NpcID.GATHERING_EVENT_ENCHANTED_RITUAL_D_3, NpcID.GATHERING_EVENT_ENCHANTED_RITUAL_D_4);
		FORESTRY_NPCS.put(NpcID.GATHERING_EVENT_PHEASANT_FORESTER, Forestry.FORESTER);
	}

	/**
	 * Items a Forestry event hands you: anima-infused bark, mulch (all four stages), strange pollen (raw and powdered)
	 * and pheasant eggs. When one of these arrives, it flies to your pack with a little glow instead of being treated
	 * as a normal skilling drop. That's what stops bark from landing on your log pile next to the roots.
	 * The set is read-only so nothing can change it by accident later.
	 */
	private static final Set<Integer> FORESTRY_REWARDS = Collections.unmodifiableSet(new HashSet<>(Arrays.asList(
		ItemID.FORESTRY_CURRENCY,
		ItemID.GATHERING_EVENT_SAPLING_MULCH,
		ItemID.GATHERING_EVENT_SAPLING_MULCH_STAGE1,
		ItemID.GATHERING_EVENT_SAPLING_MULCH_STAGE2,
		ItemID.GATHERING_EVENT_SAPLING_MULCH_STAGE3,
		ItemID.GATHERING_EVENT_FLOWERING_TREE_POLLEN,
		ItemID.GATHERING_EVENT_FLOWERING_TREE_POWDEREDPOLLEN,
		ItemID.GATHERING_EVENT_PHEASANT_EGG01)));

	// ---- Mastering Mixology ---------------------------------------------------------------------

	/**
	 * WHAT: The three Mastering Mixology machines that finish a potion.
	 * FUNCTION: Each value is one machine, and WorkplaceEffects.machine() gives each its own look:
	 * - RETORT: a puff of steam with crystal-blue glints.
	 * - AGITATOR: bubbles with green motes.
	 * - ALEMBIC: a puff of steam with green glints.
	 * Which machine an object is comes from machine(objectId), and the plugin's machineOf() also checks the
	 * machine's loaded forms.
	 * WHY: Each machine does something different to the potion, so each one gets its own look as the potion comes out.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	enum Machine
	{
		RETORT, AGITATOR, ALEMBIC
	}

	/** Mixology machine objects by game id: the machine itself, plus every form it takes while it's loaded. */
	private static final Map<Integer, Machine> MACHINES = new HashMap<>();

	// Fill MACHINES. Each machine's loaded forms are numbered one after another in the game's data (empty, then one
	// per potion), so putRange() files the whole run at once. The machine's own idle id is added on its own after.
	static
	{
		putRange(MACHINES, Machine.RETORT, ObjectID.MM_LAB_MACHINE_RETORT_EMPTY,
			ObjectID.MM_LAB_MACHINE_RETORT_MAL);
		putRange(MACHINES, Machine.AGITATOR, ObjectID.MM_LAB_MACHINE_AGITATOR_EMPTY,
			ObjectID.MM_LAB_MACHINE_AGITATOR_MAL);
		putRange(MACHINES, Machine.ALEMBIC, ObjectID.MM_LAB_MACHINE_ALEMBIC_EMPTY,
			ObjectID.MM_LAB_MACHINE_ALEMBIC_MAL);
		MACHINES.put(ObjectID.MM_LAB_MACHINE_RETORT, Machine.RETORT);
		MACHINES.put(ObjectID.MM_LAB_MACHINE_AGITATOR, Machine.AGITATOR);
		MACHINES.put(ObjectID.MM_LAB_MACHINE_ALEMBIC, Machine.ALEMBIC);
	}

	/**
	 * WHAT: Files a run of back-to-back ids under one Mixology machine.
	 * FUNCTION: It goes through every id from first to last (both ends included) and puts each one in the table
	 * pointing at the machine. Before it starts, it checks its inputs:
	 * 1. map and machine must not be null.
	 * 2. first must not come after last, since a backwards run would quietly add nothing.
	 * 3. Then it fills in first, first + 1, ... up to last.
	 * WHY: Each machine's loaded forms sit next to each other in the game's data, so a run is much shorter and safer
	 * to write than listing a dozen ids by hand.
	 * PRE: first is at most last.
	 * POST: Every id in the run maps to machine.
	 * RETURN: Nothing.
	 * THROWS: IllegalArgumentException if first is after last; NullPointerException if map or machine is null.
	 */
	private static void putRange(Map<Integer, Machine> map, Machine machine, int first, int last)
	{
		Checks.notNull(map, "map");
		Checks.notNull(machine, "machine");
		if (first > last)
		{
			throw new IllegalArgumentException("Range " + first + " to " + last + " is backwards");
		}
		for (int id = first; id <= last; id++)
		{
			map.put(id, machine);
		}
	}

	/**
	 * WHAT: A hidden constructor, because this class is only a holder for tables and lookups.
	 * FUNCTION: It does nothing at all. Making it private means no other code can create a Workplaces object; you
	 * just call its static methods directly, like Workplaces.isStar(id).
	 * WHY: There's nothing that would ever need an instance of this class.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Nothing (a constructor).
	 * THROWS: Nothing.
	 */
	private Workplaces()
	{
	}

	/**
	 * WHAT: Files several ids under one Forestry event in a table.
	 * FUNCTION: For each id it's given, it puts that id in the table pointing at the event. It refuses a null table,
	 * event or id list straight away, rather than leaving a hole in the table that would only show up in game.
	 * WHY: Saplings, bushes and ritual circles each have many ids for the same event, and writing one put() per id
	 * would be long and easy to get wrong.
	 * PRE: map, event and ids are not null.
	 * POST: Every id maps to event.
	 * RETURN: Nothing.
	 * THROWS: NullPointerException if map, event or ids is null, since a table with a hole would be a bug.
	 */
	private static void putAll(Map<Integer, Forestry> map, Forestry event, int... ids)
	{
		Checks.notNull(map, "map");
		Checks.notNull(event, "event");
		for (int id : Checks.notNull(ids, "ids"))
		{
			map.put(id, event);
		}
	}

	// ---- Questions about stars ------------------------------------------------------------------

	/**
	 * WHAT: Tells you how big a star is, from 1 (smallest) to 9 (biggest).
	 * FUNCTION: It looks the object id up in the star table. If it's a star, you get its size back. If it isn't,
	 * you get NOT_A_STAR (0), so callers never have to deal with a null.
	 * WHY: Mining a star shrinks it one size at a time by swapping its object. Comparing the old and new sizes is how
	 * the plugin tells a shrink apart from a brand new star landing. The size also decides how tall the sparkle is.
	 * PRE: None. Any id is safe to pass.
	 * POST: Nothing changes.
	 * RETURN: 1 to 9, or NOT_A_STAR (0)
	 * THROWS: Nothing.
	 */
	static int starTier(int objectId)
	{
		return STAR_SIZE.getOrDefault(objectId, NOT_A_STAR);
	}

	/**
	 * WHAT: Tells you whether an object is a crashed star of any size.
	 * FUNCTION: It asks starTier() for the size, and says yes for anything other than NOT_A_STAR.
	 * WHY: The plugin watches stars appear, shrink and disappear, and needs a quick yes or no for each object.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: true for any star size
	 * THROWS: Nothing.
	 */
	static boolean isStar(int objectId)
	{
		return starTier(objectId) != NOT_A_STAR;
	}

	/**
	 * WHAT: Tells you whether a new star object is really the old star after it shrank.
	 * FUNCTION: It checks three things, in order:
	 * 1. The old object was a star.
	 * 2. The new object is a star.
	 * 3. The new one is smaller than the old one.
	 * Only when all three are true is it a shrink.
	 * WHY: When a layer is mined out, the game swaps the star for one size smaller in the same spot. A bigger or
	 * equal size isn't a shrink: it's something else, like the area loading again when you walk back.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: true when newId is a smaller star than oldId
	 * THROWS: Nothing.
	 */
	static boolean isShrink(int oldId, int newId)
	{
		int before = starTier(oldId);
		int after = starTier(newId);
		return before != NOT_A_STAR && after != NOT_A_STAR && after < before;
	}

	// ---- Questions about Forestry ---------------------------------------------------------------

	/**
	 * WHAT: Tells you which Forestry event a piece of scenery belongs to.
	 * FUNCTION: It looks the object id up in the scenery table and gives back the event, or null if the object has
	 * nothing to do with Forestry.
	 * WHY: Roots, saplings, mulch piles, the rainbow and pheasant nests are all scenery, and each one has
	 * its own effect.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the event, or null when the object isn't part of one
	 * THROWS: Nothing.
	 */
	static Forestry forestryObject(int objectId)
	{
		return FORESTRY_OBJECTS.get(objectId);
	}

	/**
	 * WHAT: Tells you which Forestry event a creature belongs to.
	 * FUNCTION: It looks the NPC id up in the creature table and gives back the event, or null if the creature has
	 * nothing to do with Forestry.
	 * WHY: Entlings, bushes, hives, fox traps, ritual circles, the leprechaun and the Freaky Forester are all
	 * creatures in the game's data.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the event, or null when the creature isn't part of one
	 * THROWS: Nothing.
	 */
	static Forestry forestryNpc(int npcId)
	{
		return FORESTRY_NPCS.get(npcId);
	}

	/**
	 * WHAT: Tells you whether an item is a Forestry reward that should fly to your pack.
	 * FUNCTION: It checks the item id against the reward set: bark, mulch, pollen and pheasant eggs.
	 * WHY: Bark's name ends in " bark", and Woodcutting treats anything like that as a log, so without this check it
	 * would land on a log pile at the roots.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: true for bark, mulch, pollen and pheasant eggs
	 * THROWS: Nothing.
	 */
	static boolean isForestryReward(int itemId)
	{
		return FORESTRY_REWARDS.contains(itemId);
	}

	/**
	 * WHAT: Tells you whether an item is mulch, at any of its four stages.
	 * FUNCTION: It compares the item id with the four mulch ids (plain, then stages 1, 2 and 3).
	 * WHY: The direction tells the story: mulch arriving in your pack came from an ingredient pile, and mulch leaving
	 * your pack went into the sapling.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: true for any mulch
	 * THROWS: Nothing.
	 */
	static boolean isMulch(int itemId)
	{
		return itemId == ItemID.GATHERING_EVENT_SAPLING_MULCH
			|| itemId == ItemID.GATHERING_EVENT_SAPLING_MULCH_STAGE1
			|| itemId == ItemID.GATHERING_EVENT_SAPLING_MULCH_STAGE2
			|| itemId == ItemID.GATHERING_EVENT_SAPLING_MULCH_STAGE3;
	}

	/**
	 * WHAT: Tells you whether an item is strange pollen, raw or powdered.
	 * FUNCTION: It compares the item id with the two pollen ids.
	 * WHY: Pollen is collected from one Flowering bush and carried to another, so the plugin follows it both ways.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: true for either pollen
	 * THROWS: Nothing.
	 */
	static boolean isPollen(int itemId)
	{
		return itemId == ItemID.GATHERING_EVENT_FLOWERING_TREE_POLLEN
			|| itemId == ItemID.GATHERING_EVENT_FLOWERING_TREE_POWDEREDPOLLEN;
	}

	/**
	 * WHAT: Tells you whether an item is a pheasant egg.
	 * FUNCTION: It compares the item id with the one egg id.
	 * WHY: The egg comes out of a nest and goes to the Freaky Forester, and both moments get an effect.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: true for the egg
	 * THROWS: Nothing.
	 */
	static boolean isEgg(int itemId)
	{
		return itemId == ItemID.GATHERING_EVENT_PHEASANT_EGG01;
	}

	/**
	 * WHAT: Tells you whether two items are the same Forestry reward at different stages.
	 * FUNCTION: It says yes when both items are mulch, or when both are pollen. Anything else is a no.
	 * WHY: Mixing in a mulch ingredient swaps one mulch stage for the next, and powdering pollen swaps raw pollen for
	 * powdered. In both cases one item leaves your pack while a similar one arrives. Those are upgrades, not hand-ins,
	 * so the plugin must not play the "fed the sapling" or "pollinated the bush" effect for them.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: true for two mulches or two pollens
	 * THROWS: Nothing.
	 */
	static boolean sameReward(int a, int b)
	{
		return (isMulch(a) && isMulch(b)) || (isPollen(a) && isPollen(b));
	}

	/**
	 * WHAT: Works out where a Forestry item came from when it arrived in your pack.
	 * FUNCTION: It gives back a list of events to look for nearby, in the order to try them:
	 * - Mulch came from a MULCH_PILE.
	 * - Pollen came from a FLOWERING bush.
	 * - An egg came from a NEST.
	 * - Bark (or anything else) could have come from many events, so the list is glowing roots, roots, an entling, a
	 *   bush and the sapling. The caller uses whichever one it finds first.
	 * WHY: The item flies from that thing to you, so the plugin needs to know what to look for around you.
	 * PRE: itemId is a Forestry reward.
	 * POST: Nothing changes.
	 * RETURN: the events to look for, in the order to search; never empty
	 * THROWS: Nothing.
	 */
	static Forestry[] sourcesOf(int itemId)
	{
		if (isMulch(itemId))
		{
			return new Forestry[]{Forestry.MULCH_PILE};
		}
		if (isPollen(itemId))
		{
			return new Forestry[]{Forestry.FLOWERING};
		}
		if (isEgg(itemId))
		{
			return new Forestry[]{Forestry.NEST};
		}
		// Bark is the reward for most events; roots are where it comes from most often, so they're tried first.
		return new Forestry[]{Forestry.GLOWING_ROOTS, Forestry.ROOTS, Forestry.ENTLING, Forestry.FLOWERING,
			Forestry.SAPLING};
	}

	/**
	 * WHAT: Works out where a Forestry item went when it left your pack and nothing came back.
	 * FUNCTION: It matches the item to the one thing that takes it:
	 * - Mulch goes into the SAPLING.
	 * - Pollen goes into a FLOWERING bush.
	 * - An egg goes to the FORESTER.
	 * - Anything else isn't handed in anywhere, so you get null.
	 * WHY: Feeding the sapling, pollinating a bush and handing in an egg don't give you an item back. The only clue is
	 * the item that left your pack while you stood beside the right thing.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the event to look for, or null when the item isn't handed in anywhere
	 * THROWS: Nothing.
	 */
	static Forestry targetOf(int itemId)
	{
		if (isMulch(itemId))
		{
			return Forestry.SAPLING;
		}
		if (isPollen(itemId))
		{
			return Forestry.FLOWERING;
		}
		return isEgg(itemId) ? Forestry.FORESTER : null;
	}

	// ---- Questions about minigames --------------------------------------------------------------

	/**
	 * WHAT: Tells you whether a number falls inside a run of ids, with both ends counted.
	 * FUNCTION: It's simply "first is at most id, and id is at most last".
	 * WHY: Ore fragments, boulders, potions and the vessel's forms are each numbered one after another in the game's
	 * data, so one range check covers a whole family.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: true when id is in the run
	 * THROWS: Nothing.
	 */
	private static boolean between(int id, int first, int last)
	{
		return first <= id && id <= last;
	}

	/**
	 * WHAT: Tells you whether a piece of scenery is the Volcanic Mine boulder.
	 * FUNCTION: It checks the id against the run of boulder objects, from the big attached boulder down to
	 * the small one.
	 * WHY: Mining the boulder gives Mining XP, often with no fragment at all. Without this check, a basket or bag would
	 * make the plugin replay your last fragment on every single swing.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: true for a boulder
	 * THROWS: Nothing.
	 */
	static boolean isBoulderObject(int objectId)
	{
		return between(objectId, ObjectID.FOSSIL_MINING_BOULDER_ATTACHED,
			ObjectID.FOSSIL_MINING_BOULDER_SMALL);
	}

	/**
	 * WHAT: Tells you whether a creature is the Volcanic Mine boulder while it's moving or breaking.
	 * FUNCTION: It checks the id against the run from the attached breaking boulder to the tiny floating one.
	 * WHY: The boulder floats north as it's mined, and while it moves the game treats it as a creature rather than
	 * scenery. Checking both forms means the effect follows it the whole way.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: true for a boulder creature
	 * THROWS: Nothing.
	 */
	static boolean isBoulderNpc(int npcId)
	{
		return between(npcId, NpcID.FOSSIL_MINING_BOULDER_ATTACHED_BREAKING,
			NpcID.FOSSIL_MINING_BOULDER_TINY_FLOATING);
	}

	/**
	 * WHAT: Tells you whether an item is a Volcanic Mine ore fragment.
	 * FUNCTION: It checks the id against the run from iron fragments to runite fragments.
	 * WHY: Fragments fly from the boulder straight to your pack, instead of piling up on the lava next to you.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: true for a fragment
	 * THROWS: Nothing.
	 */
	static boolean isFragment(int itemId)
	{
		return between(itemId, ItemID.FOSSIL_MINE_FRAGMENT_IRON, ItemID.FOSSIL_MINE_FRAGMENT_RUNITE);
	}

	/**
	 * WHAT: Tells you whether a piece of scenery is a Zalcano rock you can mine right now.
	 * FUNCTION: It says yes for the glowing (active) rock and the partly mined one.
	 * WHY: Mining that rock gives you tephra and Mining XP, and the plugin plays the tephra effect on it.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: true for a mineable Zalcano rock
	 * THROWS: Nothing.
	 */
	static boolean isZalcanoRock(int objectId)
	{
		return objectId == ObjectID.ZALCANO_ROCK_ACTIVE || objectId == ObjectID.ZALCANO_ROCK_PARTIAL;
	}

	/**
	 * WHAT: Tells you whether a creature is Zalcano herself.
	 * FUNCTION: It says yes for her normal form and her weakened form.
	 * WHY: Imbued tephra is thrown at her, so the plugin needs to find her to aim the throw.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: true for Zalcano
	 * THROWS: Nothing.
	 */
	static boolean isZalcano(int npcId)
	{
		return npcId == NpcID.ZALCANO || npcId == NpcID.ZALCANO_WEAK;
	}

	/**
	 * WHAT: Tells you which Mixology machine an object is, if any.
	 * FUNCTION: It looks the object id up in the machine table and gives back RETORT, AGITATOR or ALEMBIC, or null.
	 * WHY: The finished potion comes out with that machine's own look.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the machine, or null
	 * THROWS: Nothing.
	 */
	static Machine machine(int objectId)
	{
		return MACHINES.get(objectId);
	}

	/**
	 * WHAT: Tells you whether an object is the Mixology vessel, in any of its forms.
	 * FUNCTION: It says yes for the vessel's own id, or for any id in the run from the empty vessel to its
	 * last "ready" form.
	 * WHY: You take the unfinished potion out of the vessel, so it flies from there to you.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: true for the vessel
	 * THROWS: Nothing.
	 */
	static boolean isVessel(int objectId)
	{
		return objectId == ObjectID.MM_LAB_VESSEL
			|| between(objectId, ObjectID.MM_LAB_VESSEL_EMPTY, ObjectID.MM_LAB_VESSEL_READY_MAL);
	}

	/**
	 * WHAT: Tells you whether an item is a Mixology paste (Mox, Aga or Lye).
	 * FUNCTION: It compares the item id with the three paste ids.
	 * WHY: Paste comes out of the mill and goes into the hopper, and both moments get an effect.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: true for a paste
	 * THROWS: Nothing.
	 */
	static boolean isPaste(int itemId)
	{
		return itemId == ItemID.MM_MOX_PASTE
			|| itemId == ItemID.MM_AGA_PASTE
			|| itemId == ItemID.MM_LYE_PASTE;
	}

	/**
	 * WHAT: Tells you whether an item is an unfinished Mixology potion.
	 * FUNCTION: It checks the id against the run of unfinished potion ids.
	 * WHY: The unfinished potion comes out of the vessel, then goes into one of the machines.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: true for an unfinished potion
	 * THROWS: Nothing.
	 */
	static boolean isUnfinishedMix(int itemId)
	{
		return between(itemId, ItemID.MM_POTION_MMM_UNFINISHED, ItemID.MM_POTION_MAL_UNFINISHED);
	}

	/**
	 * WHAT: Tells you whether an item is a finished Mixology potion.
	 * FUNCTION: It checks the id against the run of finished potion ids.
	 * WHY: The finished potion comes out of a machine, then goes onto the conveyor belt.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: true for a finished potion
	 * THROWS: Nothing.
	 */
	static boolean isFinishedMix(int itemId)
	{
		return between(itemId, ItemID.MM_POTION_MMM_FINISHED, ItemID.MM_POTION_MAL_FINISHED);
	}

	/**
	 * WHAT: Tells you whether an object is a Hallowed Sepulchre coffin.
	 * FUNCTION: It says yes for every coffin you can search, before and after you do.
	 * WHY: Loot you take from a coffin flies out of it to you.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: true for a coffin
	 * THROWS: Nothing.
	 */
	static boolean isCoffin(int objectId)
	{
		return objectId == ObjectID.SEPULCHRE_COFFIN || objectId == ObjectID.SEPULCHRE_COFFIN_LID
			|| between(objectId, ObjectID.HALLOWED_REWARD_COFFIN_UNLOOTED, ObjectID.HALLOWED_FINAL_CHEST_LOOTED);
	}

	/** Whether an item is one of the Tithe Farm's three fruits. */
	static boolean isFruit(int itemId)
	{
		return between(itemId, ItemID.HOSIDIUS_TITHE_FRUIT_A, ItemID.HOSIDIUS_TITHE_FRUIT_C);
	}

	/** Whether an object is a fruit sack at the Tithe Farm, empty or not. */
	static boolean isFruitSack(int objectId)
	{
		return objectId == ObjectID.TITHE_SACK_OF_FRUIT_EMPTY || objectId == ObjectID.TITHE_SACK_OF_FRUIT;
	}

	/** Whether an item is the rare part of a creature that a Hunters' Rumour asks for. */
	static boolean isRumourPart(int itemId)
	{
		return between(itemId, ItemID.HG_CHINCHOMPATUFT, ItemID.HG_ANTELOPEHOOF_MOON)
			|| itemId == ItemID.HG_GOAT_PIT_HOOF;
	}

	/** Whether an item is the loot sack a finished rumour pays. */
	static boolean isLootSack(int itemId)
	{
		return between(itemId, ItemID.HG_LOOTSACK_T0, ItemID.HG_LOOTSACK_T3);
	}

	/** Whether a creature is one of the Guild Hunters who give out rumours. */
	static boolean isGuildHunter(int npcId)
	{
		return between(npcId, NpcID.HG_GILMAN, NpcID.HG_WOLF);
	}

	// ---- Questions about lucky finds ------------------------------------------------------------

	/** How the names of clues you find while skilling begin, in lower case (clue geode, clue bottle and so on). */
	private static final String[] CLUE_FINDS = {"clue geode", "clue bottle", "clue nest", "scroll box"};
	/**
	 * Words from the game's chat message when a pet arrives, in lower case. The first starts the "funny feeling"
	 * messages, which also covers the duplicate-pet line ("...would have been followed"), so a duplicate pet gets the
	 * moment too. The second is the one you get when your pet goes into your backpack because one is already out.
	 */
	private static final String[] PET_WORDS =
	{
		"funny feeling like you",
		"something weird sneaking into your backpack"
	};

	/**
	 * WHAT: Tells you whether an item is a clue found while skilling.
	 * FUNCTION: It works in three steps:
	 * 1. A missing name (null) is simply a no.
	 * 2. The name is lower-cased, so "Clue geode (hard)" and "clue geode (hard)" look the same.
	 * 3. If the name starts with any of CLUE_FINDS, it's a yes.
	 * WHY: Clue geodes, bottles, nests and scroll boxes turn up from Mining, Fishing, Woodcutting and Thieving, and
	 * each one deserves a gold flourish instead of landing on an ore pile.
	 * PRE: None; name may be null.
	 * POST: Nothing changes.
	 * RETURN: true for a skilling clue
	 * THROWS: Nothing.
	 */
	static boolean isClueFind(String name)
	{
		if (name == null)
		{
			return false;
		}
		String n = name.toLowerCase(Locale.ROOT);
		for (String clue : CLUE_FINDS)
		{
			if (n.startsWith(clue))
			{
				return true;
			}
		}
		return false;
	}

	/**
	 * WHAT: Tells you whether an item on the ground is a nest that fell from a tree.
	 * FUNCTION: A missing name is a no. Otherwise the name is lower-cased, and it's a nest if it contains "bird nest"
	 * (seed, ring and empty nests all do) or starts with "clue nest".
	 * WHY: Nests drop to the ground beside the tree rather than into your pack, so the plugin spots them as they land.
	 * PRE: None; name may be null.
	 * POST: Nothing changes.
	 * RETURN: true for any nest
	 * THROWS: Nothing.
	 */
	static boolean isNest(String name)
	{
		if (name == null)
		{
			return false;
		}
		String n = name.toLowerCase(Locale.ROOT);
		return n.contains("bird nest") || n.startsWith("clue nest");
	}

	/**
	 * WHAT: Tells you whether a chat message means a pet just arrived.
	 * FUNCTION: A missing message is a no. Otherwise the text is lower-cased, and it's a pet message if it contains
	 * any of PET_WORDS.
	 * WHY: The game only tells you about a new pet with this message. There's no item or XP to notice it by, so the
	 * chat line is the only signal.
	 * PRE: None; message may be null.
	 * POST: Nothing changes.
	 * RETURN: true when it's a pet message
	 * THROWS: Nothing.
	 */
	static boolean isPetMessage(String message)
	{
		if (message == null)
		{
			return false;
		}
		String m = message.toLowerCase(Locale.ROOT);
		for (String words : PET_WORDS)
		{
			if (m.contains(words))
			{
				return true;
			}
		}
		return false;
	}

	/**
	 * WHAT: Tells you whether a Forestry event's thing is a creature rather than a piece of scenery.
	 * FUNCTION: It says yes if the event appears anywhere in the creature table. A null event is refused straight away.
	 * WHY: The plugin looks for creatures and scenery in different ways (creatures move; scenery sits on a tile), so it
	 * has to know which search to use.
	 * PRE: event is not null.
	 * POST: Nothing changes.
	 * RETURN: true for entlings, bushes, the leprechaun, hives, fox traps, ritual circles and the Freaky Forester
	 * THROWS: NullPointerException if event is null.
	 */
	static boolean isCreature(Forestry event)
	{
		return FORESTRY_NPCS.containsValue(Checks.notNull(event, "event"));
	}
}
