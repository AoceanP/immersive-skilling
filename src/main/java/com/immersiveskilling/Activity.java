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

import java.util.Locale;
import net.runelite.api.Skill;
import net.runelite.api.gameval.ItemID;

/**
 * WHAT: Every kind of skilling the plugin shows, and the rules for recognising each one.
 * FUNCTION: The game only tells us "a skill gained XP" and "an item showed up". classify() and classifyUsed() turn
 * those clues into an activity, like "this was Woodcutting". The other helpers handle trickier cases: spell() for
 * item-changing spells, sailing() for Sailing jobs, depositTarget() for minigame hand-ins, and logsFor() for which
 * logs a tree gives.
 * WHY: The game never says "you just chopped a log". It only says your Woodcutting XP went up and a log appeared.
 * This enum turns those clues into "this was Woodcutting", so the plugin knows which effect to play. Keeping the
 * rules here, as plain name checks, means they can all be tested without a game client.
 * PRE: Item names are the game's own names; every check ignores upper and lower case.
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: Nothing.
 */
enum Activity
{
	WOODCUTTING("Woodcutting"),
	FISHING("Fishing"),
	MINING("Mining"),
	SMELTING("Smelting"),
	SMITHING("Smithing"),
	FLETCHING("Fletching"),
	FIREMAKING("Firemaking"),
	RUNECRAFT("Runecraft"),
	THIEVING("Thieving"),
	HERBLORE("Herblore"),
	CRAFTING("Crafting"),
	PRAYER("Prayer"),
	ALCHING("Alching"),
	FARMING("Farming"),
	HUNTER("Hunter"),
	AGILITY("Agility"),
	CONSTRUCTION("Construction"),
	SAILING("Sailing"),
	COOKING("Cooking"),
	SPELLCASTING("Spellcasting");

	/**
	 * WHAT: Matches a ring, necklace, amulet or bracelet, as a whole word anywhere in the name.
	 * WHY: Enchanting and String Jewellery both turn one piece of jewellery into another. Matching whole words
	 * means "Bow string" isn't mistaken for jewellery.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	private static final java.util.regex.Pattern JEWELLERY_PATTERN = java.util.regex.Pattern.compile(
		".*\\b(ring|necklace|amulet|bracelet)\\b.*");

	/**
	 * WHAT: Fish whose names don't start with "raw" or contain "fish": eels, minnows and the aerial fishing catches.
	 * WHY: Most catches are "Raw something", but these are the exceptions, and without this list they would get no
	 * basket at all.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	private static final java.util.Set<String> OTHER_CATCHES = new java.util.HashSet<>(java.util.Arrays.asList(
		"infernal eel", "sacred eel", "minnow", "bluegill", "common tench", "mottled eel", "greater siren"));

	/** What cutting a Sulliuscep gives besides logs, which still counts as Woodcutting (issue #21). */
	private static final java.util.Set<String> WOOD_EXTRAS = new java.util.HashSet<>(java.util.Arrays.asList(
		"sulliuscep cap", "mort myre fungus", "mushroom"));

	private final String displayName;

	/**
	 * WHAT: Sets up an activity with its name.
	 * FUNCTION: It stores the name the panel shows.
	 * WHY: Each constant above passes its own name, such as "Woodcutting".
	 * PRE: displayName is not null.
	 * POST: The activity knows its name.
	 * RETURN: Nothing (a constructor).
	 * THROWS: Nothing.
	 */
	Activity(String displayName)
	{
		this.displayName = displayName;
	}

	/**
	 * WHAT: The activity's name as people read it.
	 * FUNCTION: It hands back the name shown in the panel, like "Smelting".
	 * WHY: Shown in the panel's "What's showing now" card.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the display name
	 * THROWS: Nothing.
	 */
	String getDisplayName()
	{
		return displayName;
	}

	/**
	 * WHAT: The real skill an activity belongs to.
	 * FUNCTION: SMELTING counts as "Smithing", ALCHING and SPELLCASTING count as "Magic", and everything else
	 * returns its own displayName.
	 * WHY: Rare moments and the rare log are counted per skill, so "Smelting" and "Smithing" must add to
	 * the same count.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the skill's name
	 * THROWS: Nothing.
	 */
	String skillName()
	{
		return this == SMELTING ? "Smithing" : this == ALCHING || this == SPELLCASTING ? "Magic" : displayName;
	}

	/**
	 * WHAT: Works out which activity gave you an item.
	 * FUNCTION: It lowercases the item's name and switches on the skill. Woodcutting wants a name with "log",
	 * " bark", " root" or one of WOOD_EXTRAS; Fishing wants "raw ", "fish", "leaping" or one of OTHER_CATCHES.
	 * Mining just returns MINING, because anything with Mining XP was mined. Smithing is SMELTING for a bar near a
	 * furnace, and SMITHING near an anvil. Farming returns null for "bucket" and empty pots, and Cooking returns
	 * null if isBurnt(itemName).
	 * WHY: XP alone isn't enough, because Smithing covers both the furnace and the anvil. An item alone isn't
	 * either, because logs can come from a bank or a trade. Together they tell us what really happened.
	 * PRE: skill is the skill that gained XP this tick, or null. itemName may be null. nearFurnace and nearAnvil
	 * say whether one is close by.
	 * POST: Nothing changes.
	 * RETURN: the activity, or null if this isn't something the plugin shows
	 * THROWS: Nothing.
	 */
	static Activity classify(Skill skill, String itemName, boolean nearFurnace, boolean nearAnvil)
	{
		if (skill == null || itemName == null)
		{
			return null;
		}
		String name = itemName.toLowerCase(Locale.ROOT);
		switch (skill)
		{
			case WOODCUTTING:
				// Gauntlet trees give bark and Wintertodt gives roots, not logs.
				// A Sulliuscep gives caps, and sometimes fungus or a mushroom (issue #21).
				return name.contains("log") || name.endsWith(" bark") || name.endsWith(" root")
					|| WOOD_EXTRAS.contains(name)
					? WOODCUTTING : null;
			case FISHING:
				return name.startsWith("raw ") || name.contains("fish") || name.contains("leaping")
				|| OTHER_CATCHES.contains(name)
					? FISHING : null;
			case MINING:
				// Whatever arrives with Mining XP was mined: ore, gems, essence, Sunstone (issue #17)
				// and any newer finds. Superheat was already told apart before this switch.
				return MINING;
			case SMITHING:
				if (name.endsWith(" bar") && nearFurnace)
				{
					return SMELTING;
				}
				return nearAnvil && !name.endsWith(" bar") ? SMITHING : null;
			case FLETCHING:
				return FLETCHING;
			case RUNECRAFT:
				return name.endsWith(" rune") ? RUNECRAFT : null;
			case THIEVING:
				// Coins, seeds, stall goods: whatever you stole.
				return THIEVING;
			case HERBLORE:
				return HERBLORE;
			case CRAFTING:
				return CRAFTING;
			case MAGIC:
				// Only alching pays out coins for Magic XP; other spells are left alone.
				return name.equals("coins") ? ALCHING : null;
			case FARMING:
				// Emptying compost or supercompost gives the bucket back with the XP (issue #15).
				return name.equals("bucket") || name.startsWith("empty ") || name.equals("plant pot") ? null : FARMING;
			case HUNTER:
				return HUNTER;
			case COOKING:
				// Fish, meat, pies, pizzas, wine: whatever you cooked or made.
				return isBurnt(itemName) ? null : COOKING;
			default:
				return null;
		}
	}

	/**
	 * WHAT: The logs a tree gives, from its name.
	 * FUNCTION: trees and logs are two matching lists. The loop checks n.contains(trees[i]) for each one and
	 * returns logs[i] at the first match, checking "redwood" before plainer names. A plain "tree" or "evergreen"
	 * gives ItemID.LOGS, and anything else gives -1.
	 * WHY: With a log basket filling, no log reaches your inventory, so the plugin has to replay a log. It must be
	 * this tree's log, not the last one you happened to have (issue #18: redwoods showed teak).
	 * PRE: treeName may be null.
	 * POST: Nothing changes.
	 * RETURN: the logs' item id, or -1 for a tree it doesn't know
	 * THROWS: Nothing.
	 */
	static int logsFor(String treeName)
	{
		if (treeName == null)
		{
			return -1;
		}
		String n = treeName.toLowerCase(Locale.ROOT);
		String[] trees = {"redwood", "magic", "yew", "mahogany", "maple", "teak", "willow", "oak", "arctic pine"};
		int[] logs = {ItemID.REDWOOD_LOGS, ItemID.MAGIC_LOGS, ItemID.YEW_LOGS, ItemID.MAHOGANY_LOGS, ItemID.MAPLE_LOGS,
			ItemID.TEAK_LOGS, ItemID.WILLOW_LOGS, ItemID.OAK_LOGS, ItemID.ARCTIC_PINE_LOG};
		for (int i = 0; i < trees.length; i++)
		{
			if (n.contains(trees[i]))
			{
				return logs[i];
			}
		}
		return n.equals("tree") || n.equals("dead tree") || n.equals("evergreen tree")
			|| n.equals("evergreen") ? ItemID.LOGS : -1;
	}

	/**
	 * WHAT: Whether a herb that arrived was one you just cleaned.
	 * FUNCTION: It returns false straight away if the new item's name starts with "grimy ". Otherwise it loops
	 * through lost and returns true if any of them starts with "grimy ".
	 * WHY: Cleaning herbs has its own switch (issue #15), apart from making potions, so the plugin needs to tell
	 * the two apart.
	 * PRE: gained is the arrived item's name. lost holds the names of what left the inventory in the same change.
	 * Either may be null or hold nulls.
	 * POST: Nothing changes.
	 * RETURN: true for a cleaned herb, false for anything else
	 * THROWS: Nothing.
	 */
	static boolean isCleanedHerb(String gained, java.util.List<String> lost)
	{
		if (gained == null || lost == null || gained.toLowerCase(Locale.ROOT).startsWith("grimy "))
		{
			return false;
		}
		for (String l : lost)
		{
			if (l != null && l.toLowerCase(Locale.ROOT).startsWith("grimy "))
			{
				return true;
			}
		}
		return false;
	}

	/**
	 * WHAT: Works out which activity used up an item without giving one back.
	 * FUNCTION: Firemaking counts names with "log", "root" or "kindling"; Prayer counts "bones" or names ending in
	 * "ashes"; Construction counts "plank". Anything else is null.
	 * WHY: Every other activity is recognised by what arrives in your inventory. These three only show up as
	 * something leaving it.
	 * PRE: skill is the skill that gained XP this tick, or null. itemName may be null.
	 * POST: Nothing changes.
	 * RETURN: FIREMAKING, PRAYER or CONSTRUCTION, or null for anything else
	 * THROWS: Nothing.
	 */
	static Activity classifyUsed(Skill skill, String itemName)
	{
		if (itemName == null)
		{
			return null;
		}
		String name = itemName.toLowerCase(Locale.ROOT);
		if (skill == Skill.FIREMAKING)
		{
			return name.contains("log") || name.contains("root") || name.contains("kindling") ? FIREMAKING : null;
		}
		if (skill == Skill.PRAYER)
		{
			return name.contains("bones") || name.endsWith("ashes") ? PRAYER : null;
		}
		if (skill == Skill.CONSTRUCTION)
		{
			// Nails and cloth go too, but the plank is what you see.
			return name.contains("plank") ? CONSTRUCTION : null;
		}
		return null;
	}

	/**
	 * WHAT: Which part of Sailing an item belongs to.
	 * FUNCTION: If used is true and a "crate of " left, it's "deliver". If the new item ends in " salvage", it's
	 * "salvage". If something ending in " salvage" left while something else arrived, it's "sort".
	 * WHY: Sailing XP comes with very different items, and sorting salvage can give almost anything, so the item
	 * alone can't say what happened. What left your inventory with it can.
	 * PRE: gained is the item's name (for a delivery, the crate that left). lost holds the names of what left in
	 * the same change. used is true when nothing arrived.
	 * POST: Nothing changes.
	 * RETURN: "salvage", "sort" or "deliver", or null when it's none of them
	 * THROWS: Nothing.
	 */
	static String sailing(String gained, java.util.List<String> lost, boolean used)
	{
		if (gained == null)
		{
			return null;
		}
		String name = gained.toLowerCase(Locale.ROOT);
		if (used)
		{
			return name.startsWith("crate of ") ? "deliver" : null;
		}
		if (name.endsWith(" salvage"))
		{
			return "salvage";
		}
		if (lost != null)
		{
			for (String l : lost)
			{
				if (l != null && l.toLowerCase(Locale.ROOT).endsWith(" salvage"))
				{
					return "sort";
				}
			}
		}
		return null;
	}

	/**
	 * WHAT: Where a minigame hand-in goes.
	 * FUNCTION: A chain of name checks: "pay-dirt" goes to "hopper", ore and coal to "conveyor belt", bars to
	 * "crucible", runes to "deposit pool", guardian stones to "great guardian", and harpoonfish to "ammunition crate".
	 * WHY: These hand-ins give no item and often no XP, so the only clue is what left your inventory while you were
	 * standing beside the right object. The plugin then looks for an object (or creature) with this name.
	 * PRE: itemName may be null.
	 * POST: Nothing changes.
	 * RETURN: the lower case name of the object to look for, or null when the item isn't a hand-in
	 * THROWS: Nothing.
	 */
	static String depositTarget(String itemName)
	{
		if (itemName == null)
		{
			return null;
		}
		String name = itemName.toLowerCase(Locale.ROOT);
		if (name.equals("pay-dirt"))
		{
			return "hopper";
		}
		if (name.endsWith(" ore") || name.equals("coal"))
		{
			return "conveyor belt";
		}
		if (name.endsWith(" bar"))
		{
			return "crucible";
		}
		if (name.endsWith(" rune"))
		{
			return "deposit pool";
		}
		if (name.endsWith("guardian stone"))
		{
			return "great guardian";
		}
		return name.equals("raw harpoonfish") || name.equals("harpoonfish") ? "ammunition crate" : null;
	}

	/**
	 * WHAT: Whether an item comes out of the Motherlode sack.
	 * FUNCTION: It returns true for names ending in " ore", plus "coal", "golden nugget" and anything starting
	 * with "uncut ".
	 * WHY: Collecting from the sack gives no XP, so the haul is recognised by what arrives while you're
	 * beside the sack.
	 * PRE: itemName may be null.
	 * POST: Nothing changes.
	 * RETURN: true for something the sack gives
	 * THROWS: Nothing.
	 */
	static boolean fromSack(String itemName)
	{
		if (itemName == null)
		{
			return false;
		}
		String name = itemName.toLowerCase(Locale.ROOT);
		return name.endsWith(" ore") || name.equals("coal") || name.equals("golden nugget")
			|| name.startsWith("uncut ");
	}

	/**
	 * WHAT: Which item-changing spell you just cast.
	 * FUNCTION: Coins return null, since alching has its own effect. Then, for each lost item: a bar from ore is
	 * "superheat", a plank from logs is "plank", and "bolts (e)" from bolts is "bolts". Jewellery that
	 * JEWELLERY_PATTERN matches is "string" when it ends in " (u)", and "enchant" otherwise.
	 * WHY: These spells swap one item for another, and some also give other skills' XP (Superheat gives Smithing,
	 * String Jewellery gives Crafting). Spotting the spell first stops them being mistaken for smelting or crafting.
	 * PRE: gained is the arrived item's name; lost holds the names of what left. Either may be null.
	 * POST: Nothing changes.
	 * RETURN: "superheat", "plank", "bolts", "string" or "enchant", or null for anything else
	 * THROWS: Nothing.
	 */
	static String spell(String gained, java.util.List<String> lost)
	{
		if (gained == null || lost == null)
		{
			return null;
		}
		String name = gained.toLowerCase(Locale.ROOT);
		if (name.equals("coins"))
		{
			return null;
		}
		for (String l : lost)
		{
			String used = l == null ? "" : l.toLowerCase(Locale.ROOT);
			if (name.endsWith(" bar") && (used.endsWith(" ore") || used.equals("coal")))
			{
				return "superheat";
			}
			if (name.contains("plank") && used.contains("logs"))
			{
				return "plank";
			}
			if (name.endsWith("bolts (e)") && used.endsWith("bolts"))
			{
				return "bolts";
			}
			if (JEWELLERY_PATTERN.matcher(used).matches() && !used.equals(name))
			{
				return used.endsWith(" (u)") ? "string" : "enchant";
			}
		}
		return null;
	}

	/**
	 * WHAT: The colour of the gem in an item's name.
	 * FUNCTION: gems and colours are matching lists, and the first gem name found in the text picks its colour.
	 * 0x9EC8FF, a soft blue, is used when no gem is named.
	 * WHY: A ruby bolt should flash red and a sapphire ring blue. Every enchant glowing the same colour
	 * would look flat.
	 * PRE: names is any text holding the item names, or null.
	 * POST: Nothing changes.
	 * RETURN: the gem's colour as 0xRRGGBB, or a soft blue when no gem is named
	 * THROWS: Nothing.
	 */
	static int gemColor(String names)
	{
		String n = names == null ? "" : names.toLowerCase(Locale.ROOT);
		String[] gems = {"sapphire", "emerald", "ruby", "diamond", "dragonstone", "onyx", "zenyte", "opal", "jade",
			"topaz", "pearl"};
		int[] colours = {0x4A78FF, 0x3CDC78, 0xFF3C50, 0xDCF0FF, 0xC060FF, 0xB4B4C8, 0xFFB040, 0xF0E0FF, 0x60D080,
			0xFF7840, 0xF5F0E6};
		for (int i = 0; i < gems.length; i++)
		{
			if (n.contains(gems[i]))
			{
				return colours[i];
			}
		}
		return 0x9EC8FF;
	}

	/**
	 * WHAT: Whether something chopped is stacked as a woodpile.
	 * FUNCTION: Looks for log, bark or root in the name.
	 * WHY: Long things stack; a Sulliuscep's caps go in a basket instead.
	 * PRE: itemName may be null.
	 * POST: Nothing changes.
	 * RETURN: true for logs, bark and roots
	 * THROWS: Nothing.
	 */
	static boolean isStacked(String itemName)
	{
		String name = itemName == null ? "" : itemName.toLowerCase(Locale.ROOT);
		return name.contains("log") || name.endsWith(" bark") || name.endsWith(" root");
	}

	/**
	 * WHAT: Whether cooked food came out burnt.
	 * FUNCTION: startsWith("burnt ") on the lowercased name.
	 * WHY: Burnt food gets a puff of dark smoke instead of the nice "cooked food lifts off" effect.
	 * PRE: itemName may be null.
	 * POST: Nothing changes.
	 * RETURN: true for burnt food
	 * THROWS: Nothing.
	 */
	static boolean isBurnt(String itemName)
	{
		return itemName != null && itemName.toLowerCase(Locale.ROOT).startsWith("burnt ");
	}

	/**
	 * WHAT: Whether this activity builds a pile beside a resource.
	 * FUNCTION: True for WOODCUTTING, FISHING, MINING and FARMING.
	 * WHY: Gathering piles up next to the tree, rock, spot or patch; everything else plays its effect and fades.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: true for the four gathering activities
	 * THROWS: Nothing.
	 */
	boolean isGathering()
	{
		return this == WOODCUTTING || this == FISHING || this == MINING || this == FARMING;
	}

	/**
	 * WHAT: Whether this activity's items come out red-hot.
	 * FUNCTION: True for SMELTING and SMITHING.
	 * WHY: Hot items swap through heated models as they cool down.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: true for Smelting and Smithing
	 * THROWS: Nothing.
	 */
	boolean isHot()
	{
		return this == SMELTING || this == SMITHING;
	}
}
