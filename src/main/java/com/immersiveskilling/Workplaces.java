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

import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.NpcID;
import net.runelite.api.gameval.ObjectID;

/**
 * WHAT: The game ids of the places with their own effects: Shooting Stars, every Forestry event, Volcanic Mine,
 * Zalcano, Mastering Mixology and the Hallowed Sepulchre, plus the names behind lucky finds (nests, clues, pets).
 * FUNCTION: Lookup tables built once from RuneLite's named gameval constants, with small pure methods that answer
 * "is this a star, and what size?", "which Forestry event is this object or creature?" and "is this a Forestry
 * reward?".
 * WHY: These activities give XP with no item, or with an item that must not land on a pile, so the plugin has to
 * recognise the thing you're working on. Ids are exact where names are not: every fishing spot is "Fishing spot",
 * but a Rising roots object has one id. Keeping the tables here, apart from the game client, means tests can check
 * them.
 * PRE: Not applicable.
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: Nothing.
 */
final class Workplaces
{
	/** starTier() gives this for anything that is not a star. */
	static final int NOT_A_STAR = 0;
	/** The smallest star: size 1. */
	static final int SMALLEST_STAR = 1;
	/** The biggest star: size 9. */
	static final int BIGGEST_STAR = 9;

	/**
	 * Every star object, smallest first, so a star's size is its place in this list plus one. A star shrinks by
	 * swapping its object for the next one down.
	 */
	private static final int[] STARS_BY_SIZE = {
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

	/** Star object id to its size, from STARS_BY_SIZE. */
	private static final Map<Integer, Integer> STAR_SIZE = new HashMap<>();

	static
	{
		for (int i = 0; i < STARS_BY_SIZE.length; i++)
		{
			STAR_SIZE.put(STARS_BY_SIZE[i], i + SMALLEST_STAR);
		}
	}

	/**
	 * WHAT: Every Forestry event the plugin shows something for.
	 * FUNCTION: Each value is one thing you can do during an event. ROOTS and GLOWING_ROOTS are the two kinds of
	 * Rising roots; SAPLING is the Struggling sapling and MULCH_PILE its ingredient piles; SAVED_SAPLING is the
	 * sapling after it's saved; ENTLING and PRUNED_ENTLING are the Tangled Entlings before and after pruning;
	 * FLOWERING is a Flowering bush; LEPRECHAUN and RAINBOW are the Woodcutting Leprechaun and the end of its
	 * rainbow; BEEHIVE is an unfinished hive; FOX_TRAP is a Poachers trap; RITUAL is an Enchantment Ritual circle;
	 * NEST and FORESTER are the Pheasant Control nest and the Freaky Forester.
	 * WHY: One name per event keeps the plugin's switch readable and lets a test check each id table.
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

	/** Forestry objects (scenery) by id. */
	private static final Map<Integer, Forestry> FORESTRY_OBJECTS = new HashMap<>();
	/** Forestry creatures (NPCs) by id. Bushes, hives, traps and ritual circles are NPCs, not objects. */
	private static final Map<Integer, Forestry> FORESTRY_NPCS = new HashMap<>();

	static
	{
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

		FORESTRY_NPCS.put(NpcID.GATHERING_EVENT_ENTLINGS_NPC_01, Forestry.ENTLING);
		FORESTRY_NPCS.put(NpcID.GATHERING_EVENT_ENTLINGS_NPC_01_PRUNED, Forestry.PRUNED_ENTLING);
		putAll(FORESTRY_NPCS, Forestry.FLOWERING,
			NpcID.GATHERING_EVENT_FLOWERING_TREE_BUSH_COL01, NpcID.GATHERING_EVENT_FLOWERING_TREE_BUSH_FRUITED_COL01,
			NpcID.GATHERING_EVENT_FLOWERING_TREE_BUSH_COL02, NpcID.GATHERING_EVENT_FLOWERING_TREE_BUSH_FRUITED_COL02,
			NpcID.GATHERING_EVENT_FLOWERING_TREE_BUSH_COL03, NpcID.GATHERING_EVENT_FLOWERING_TREE_BUSH_FRUITED_COL03,
			NpcID.GATHERING_EVENT_FLOWERING_TREE_BUSH_COL04, NpcID.GATHERING_EVENT_FLOWERING_TREE_BUSH_FRUITED_COL04,
			NpcID.GATHERING_EVENT_FLOWERING_TREE_BUSH_COL05, NpcID.GATHERING_EVENT_FLOWERING_TREE_BUSH_FRUITED_COL05,
			NpcID.GATHERING_EVENT_FLOWERING_TREE_BUSH_COL06, NpcID.GATHERING_EVENT_FLOWERING_TREE_BUSH_FRUITED_COL06,
			NpcID.GATHERING_EVENT_FLOWERING_TREE_BUSH_COL07, NpcID.GATHERING_EVENT_FLOWERING_TREE_BUSH_FRUITED_COL07,
			NpcID.GATHERING_EVENT_FLOWERING_TREE_BUSH_COL08, NpcID.GATHERING_EVENT_FLOWERING_TREE_BUSH_FRUITED_COL08);
		FORESTRY_NPCS.put(NpcID.GATHERING_EVENT_WOODCUTTING_LEPRECHAUN, Forestry.LEPRECHAUN);
		putAll(FORESTRY_NPCS, Forestry.BEEHIVE,
			NpcID.GATHERING_EVENT_BEES_BEEBOX_1, NpcID.GATHERING_EVENT_BEES_BEEBOX_2,
			NpcID.GATHERING_EVENT_BEES_BEEBOX_3, NpcID.GATHERING_EVENT_BEES_BEEBOX_4);
		FORESTRY_NPCS.put(NpcID.GATHERING_EVENT_POACHERS_TRAP, Forestry.FOX_TRAP);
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
	 * Items a Forestry event hands you: anima-infused bark, mulch, strange pollen and pheasant eggs. They fly to
	 * your pack instead of being matched to a skill, so bark never lands on a log pile.
	 */
	private static final Set<Integer> FORESTRY_REWARDS = Collections.unmodifiableSet(new HashSet<>(java.util.Arrays.asList(
		ItemID.FORESTRY_CURRENCY,
		ItemID.GATHERING_EVENT_SAPLING_MULCH,
		ItemID.GATHERING_EVENT_SAPLING_MULCH_STAGE1,
		ItemID.GATHERING_EVENT_SAPLING_MULCH_STAGE2,
		ItemID.GATHERING_EVENT_SAPLING_MULCH_STAGE3,
		ItemID.GATHERING_EVENT_FLOWERING_TREE_POLLEN,
		ItemID.GATHERING_EVENT_FLOWERING_TREE_POWDEREDPOLLEN,
		ItemID.GATHERING_EVENT_PHEASANT_EGG01)));

	/**
	 * WHAT: The three Mastering Mixology machines that finish a potion.
	 * FUNCTION: RETORT crystalises, AGITATOR homogenises and ALEMBIC concentrates.
	 * WHY: Each machine gets its own look as the potion comes out: steam, bubbles or crystal glints.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	enum Machine
	{
		RETORT, AGITATOR, ALEMBIC
	}

	/** Mixology machine objects by id: the machine itself and each form it takes while loaded. */
	private static final Map<Integer, Machine> MACHINES = new HashMap<>();

	static
	{
		putRange(MACHINES, Machine.RETORT, ObjectID.MM_LAB_MACHINE_RETORT_EMPTY, ObjectID.MM_LAB_MACHINE_RETORT_MAL);
		putRange(MACHINES, Machine.AGITATOR, ObjectID.MM_LAB_MACHINE_AGITATOR_EMPTY, ObjectID.MM_LAB_MACHINE_AGITATOR_MAL);
		putRange(MACHINES, Machine.ALEMBIC, ObjectID.MM_LAB_MACHINE_ALEMBIC_EMPTY, ObjectID.MM_LAB_MACHINE_ALEMBIC_MAL);
		MACHINES.put(ObjectID.MM_LAB_MACHINE_RETORT, Machine.RETORT);
		MACHINES.put(ObjectID.MM_LAB_MACHINE_AGITATOR, Machine.AGITATOR);
		MACHINES.put(ObjectID.MM_LAB_MACHINE_ALEMBIC, Machine.ALEMBIC);
	}

	/**
	 * WHAT: Puts a run of consecutive ids under one machine.
	 * FUNCTION: map.put(id, machine) for every id from first to last.
	 * WHY: Each machine's loaded forms are numbered one after another in the game's data.
	 * PRE: first is at most last.
	 * POST: Every id in the run maps to machine.
	 * RETURN: Nothing.
	 * THROWS: IllegalArgumentException if first is after last; NullPointerException if map or machine is null.
	 */
	private static void putRange(Map<Integer, Machine> map, Machine machine, int first, int last)
	{
		java.util.Objects.requireNonNull(map, "map");
		java.util.Objects.requireNonNull(machine, "machine");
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
	 * WHAT: Hidden constructor: this class only holds tables and static lookups.
	 * FUNCTION: It does nothing; it's private so no one can make one.
	 * WHY: There is nothing to make an instance of.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Nothing (a constructor).
	 * THROWS: Nothing.
	 */
	private Workplaces()
	{
	}

	/**
	 * WHAT: Puts several ids under one event in a table.
	 * FUNCTION: map.put(id, event) for each id.
	 * WHY: Saplings, bushes and ritual circles each have many ids for one event.
	 * PRE: map, event and ids are not null.
	 * POST: Every id maps to event.
	 * RETURN: Nothing.
	 * THROWS: NullPointerException if map, event or ids is null, since a table with a hole would be a bug.
	 */
	private static void putAll(Map<Integer, Forestry> map, Forestry event, int... ids)
	{
		java.util.Objects.requireNonNull(map, "map");
		java.util.Objects.requireNonNull(event, "event");
		for (int id : java.util.Objects.requireNonNull(ids, "ids"))
		{
			map.put(id, event);
		}
	}

	/**
	 * WHAT: A star's size, from 1 (smallest) to 9 (biggest).
	 * FUNCTION: STAR_SIZE.get(objectId), or NOT_A_STAR when it isn't there.
	 * WHY: Mining a star shrinks it one size at a time by swapping its object; comparing sizes tells a shrink from
	 * a new star landing.
	 * PRE: None. Any id is safe.
	 * POST: Nothing changes.
	 * RETURN: 1 to 9, or NOT_A_STAR (0)
	 * THROWS: Nothing.
	 */
	static int starTier(int objectId)
	{
		return STAR_SIZE.getOrDefault(objectId, NOT_A_STAR);
	}

	/**
	 * WHAT: Whether an object is a crashed star.
	 * FUNCTION: starTier(objectId) != NOT_A_STAR.
	 * WHY: The plugin watches stars appearing and disappearing.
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
	 * WHAT: Whether a new star object is the old one after shrinking.
	 * FUNCTION: Both must be stars, and the new size must be smaller than the old one.
	 * WHY: When a layer is mined out, the game swaps the star for one size smaller in the same place. A bigger or
	 * equal size is something else, such as the area loading again.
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

	/**
	 * WHAT: Which Forestry event an object belongs to.
	 * FUNCTION: FORESTRY_OBJECTS.get(objectId).
	 * WHY: Roots, saplings, mulch piles, rainbows and nests are scenery.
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
	 * WHAT: Which Forestry event a creature belongs to.
	 * FUNCTION: FORESTRY_NPCS.get(npcId).
	 * WHY: Entlings, bushes, hives, fox traps, ritual circles, the leprechaun and the Freaky Forester are NPCs.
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
	 * WHAT: Whether an item is a Forestry reward that should fly to your pack.
	 * FUNCTION: FORESTRY_REWARDS.contains(itemId).
	 * WHY: Bark's name ends in " bark", which Woodcutting would otherwise put on a log pile at the roots.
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
	 * WHAT: Whether an item is mulch, at any stage.
	 * FUNCTION: It compares with the four mulch ids.
	 * WHY: Mulch arriving came from an ingredient pile; mulch leaving went into the sapling.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: true for any mulch
	 * THROWS: Nothing.
	 */
	static boolean isMulch(int itemId)
	{
		return itemId == ItemID.GATHERING_EVENT_SAPLING_MULCH || itemId == ItemID.GATHERING_EVENT_SAPLING_MULCH_STAGE1
			|| itemId == ItemID.GATHERING_EVENT_SAPLING_MULCH_STAGE2 || itemId == ItemID.GATHERING_EVENT_SAPLING_MULCH_STAGE3;
	}

	/**
	 * WHAT: Whether an item is strange pollen, raw or powdered.
	 * FUNCTION: It compares with the two pollen ids.
	 * WHY: Pollen comes from one Flowering bush and goes into another.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: true for either pollen
	 * THROWS: Nothing.
	 */
	static boolean isPollen(int itemId)
	{
		return itemId == ItemID.GATHERING_EVENT_FLOWERING_TREE_POLLEN || itemId == ItemID.GATHERING_EVENT_FLOWERING_TREE_POWDEREDPOLLEN;
	}

	/**
	 * WHAT: Whether an item is a pheasant egg.
	 * FUNCTION: itemId == ItemID.GATHERING_EVENT_PHEASANT_EGG01.
	 * WHY: The egg comes out of a nest and goes to the Freaky Forester.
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
	 * WHAT: Whether two items are the same Forestry reward at different stages.
	 * FUNCTION: True when both are mulch or both are pollen.
	 * WHY: Mixing in a mulch ingredient swaps one mulch stage for the next, and powdering pollen swaps one pollen for
	 * the other. Those are upgrades in your pack, not hand-ins to the sapling or a bush.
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
	 * WHAT: Where a Forestry item came from when it arrived.
	 * FUNCTION: Mulch comes from a MULCH_PILE, pollen from a FLOWERING bush, an egg from a NEST, and bark (or
	 * anything else) from GLOWING_ROOTS or ROOTS, whichever the caller finds first.
	 * WHY: The item flies from that thing to you, so the plugin needs to know what to look for.
	 * PRE: itemId is a Forestry reward.
	 * POST: Nothing changes.
	 * RETURN: the events to look for, nearest first in the caller's search; never empty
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
		// Bark is the reward for most events; roots are where it comes from most often.
		return new Forestry[]{Forestry.GLOWING_ROOTS, Forestry.ROOTS, Forestry.ENTLING, Forestry.FLOWERING, Forestry.SAPLING};
	}

	/**
	 * WHAT: Where a Forestry item went when it left with nothing gained.
	 * FUNCTION: Mulch goes into a SAPLING, pollen into a FLOWERING bush and an egg to the FORESTER.
	 * WHY: Feeding the sapling, pollinating a bush and handing in an egg give no item back, so they're spotted by
	 * what left your pack beside the right thing.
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

	/**
	 * WHAT: Whether a number lies in a run of ids, ends included.
	 * FUNCTION: first <= id && id <= last.
	 * WHY: Fragments, boulders, potions and the vessel's forms are numbered one after another.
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
	 * WHAT: Whether an object or creature is a Volcanic Mine boulder.
	 * FUNCTION: The boulder objects (attached to small) and the boulder creatures (floating and breaking).
	 * WHY: Mining the boulder gives Mining XP, often with no fragment; without this a basket or bag replayed your last
	 * fragment on every swing.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: true for a boulder
	 * THROWS: Nothing.
	 */
	static boolean isBoulderObject(int objectId)
	{
		return between(objectId, ObjectID.FOSSIL_MINING_BOULDER_ATTACHED, ObjectID.FOSSIL_MINING_BOULDER_SMALL);
	}

	/**
	 * WHAT: Whether a creature is a Volcanic Mine boulder, floating or breaking.
	 * FUNCTION: The run from the attached breaking boulder to the tiny floating one.
	 * WHY: The boulder floats north as it's mined, and while it moves it's a creature, not an object.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: true for a boulder creature
	 * THROWS: Nothing.
	 */
	static boolean isBoulderNpc(int npcId)
	{
		return between(npcId, NpcID.FOSSIL_MINING_BOULDER_ATTACHED_BREAKING, NpcID.FOSSIL_MINING_BOULDER_TINY_FLOATING);
	}

	/**
	 * WHAT: Whether an item is a Volcanic Mine ore fragment.
	 * FUNCTION: The run from iron to runite fragments.
	 * WHY: Fragments fly from the boulder to your pack instead of piling up on the lava.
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
	 * WHAT: Whether an object is a Zalcano rock you can mine.
	 * FUNCTION: The active and partly mined rock.
	 * WHY: Mining it gives tephra and Mining XP.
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
	 * WHAT: Whether a creature is Zalcano herself.
	 * FUNCTION: ZALCANO or ZALCANO_WEAK.
	 * WHY: Imbued tephra is thrown at her.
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
	 * WHAT: Which Mixology machine an object is.
	 * FUNCTION: MACHINES.get(objectId).
	 * WHY: The finished potion comes out with that machine's look.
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
	 * WHAT: Whether an object is the Mixology vessel, in any form.
	 * FUNCTION: The vessel itself, or the run from empty to the last ready form.
	 * WHY: The potion base is taken out of the vessel.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: true for the vessel
	 * THROWS: Nothing.
	 */
	static boolean isVessel(int objectId)
	{
		return objectId == ObjectID.MM_LAB_VESSEL || between(objectId, ObjectID.MM_LAB_VESSEL_EMPTY, ObjectID.MM_LAB_VESSEL_READY_MAL);
	}

	/**
	 * WHAT: Whether an item is a Mixology paste (Mox, Aga or Lye).
	 * FUNCTION: It compares with the three paste ids.
	 * WHY: Paste comes out of the mill and goes into the hopper.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: true for a paste
	 * THROWS: Nothing.
	 */
	static boolean isPaste(int itemId)
	{
		return itemId == ItemID.MM_MOX_PASTE || itemId == ItemID.MM_AGA_PASTE || itemId == ItemID.MM_LYE_PASTE;
	}

	/**
	 * WHAT: Whether an item is an unfinished Mixology potion.
	 * FUNCTION: The run of unfinished potion ids.
	 * WHY: It comes out of the vessel, then goes into a machine.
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
	 * WHAT: Whether an item is a finished Mixology potion.
	 * FUNCTION: The run of finished potion ids.
	 * WHY: It comes out of a machine, then goes onto the conveyor.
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
	 * WHAT: Whether an object is a Hallowed Sepulchre coffin.
	 * FUNCTION: The coffin or its lid.
	 * WHY: Loot from a coffin flies out of it to you.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: true for a coffin
	 * THROWS: Nothing.
	 */
	static boolean isCoffin(int objectId)
	{
		return objectId == ObjectID.SEPULCHRE_COFFIN || objectId == ObjectID.SEPULCHRE_COFFIN_LID;
	}

	/** How the skilling clue items' names start, in lower case. */
	private static final String[] CLUE_FINDS = {"clue geode", "clue bottle", "clue nest", "scroll box"};
	/** Words in the game's message when a pet arrives, in lower case: following you, or into your full pack. */
	private static final String[] PET_WORDS = {"funny feeling like you", "something weird sneaking into your backpack"};

	/**
	 * WHAT: Whether an item is a clue found while skilling.
	 * FUNCTION: Its lower-case name starts with one of CLUE_FINDS.
	 * WHY: Clue geodes, bottles, nests and scroll boxes turn up from Mining, Fishing, Woodcutting and Thieving; each
	 * gets a gold flourish.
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
		String n = name.toLowerCase(java.util.Locale.ROOT);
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
	 * WHAT: Whether a ground item is a nest that fell from a tree.
	 * FUNCTION: Its lower-case name has "bird nest", or starts with "clue nest".
	 * WHY: Nests drop to the ground beside the tree rather than into your pack.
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
		String n = name.toLowerCase(java.util.Locale.ROOT);
		return n.contains("bird nest") || n.startsWith("clue nest");
	}

	/**
	 * WHAT: Whether a game message says a pet just arrived.
	 * FUNCTION: Its lower-case text contains one of PET_WORDS.
	 * WHY: The game announces a pet only with this message; there's no item or XP to spot it by.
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
		String m = message.toLowerCase(java.util.Locale.ROOT);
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
	 * WHAT: Whether an event's thing is a creature rather than an object.
	 * FUNCTION: True for the events in FORESTRY_NPCS.
	 * WHY: The plugin searches creatures and objects in different ways.
	 * PRE: event is not null.
	 * POST: Nothing changes.
	 * RETURN: true for entlings, bushes, the leprechaun, hives, fox traps, ritual circles and the Freaky Forester
	 * THROWS: NullPointerException if event is null.
	 */
	static boolean isCreature(Forestry event)
	{
		return FORESTRY_NPCS.containsValue(java.util.Objects.requireNonNull(event, "event"));
	}
}
