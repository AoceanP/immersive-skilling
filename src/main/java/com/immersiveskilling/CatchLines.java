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

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.runelite.api.Skill;
import net.runelite.api.gameval.ItemID;

/**
 * WHAT: Reads the game's own chat lines, such as "You catch a tuna.", and says which item they mean.
 * FUNCTION: A pattern per skill finds the name in the line, and a table turns the name into the item.
 * WHY: With a fish barrel, log basket, coal bag or gem bag open, nothing reaches your pack. The chat line is then the
 * only place the game says what you got. Guessing used to show the wrong item.
 * PRE: Not applicable.
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: Nothing.
 */
final class CatchLines
{
	/** What itemIn() gives back for a line that names no item it knows. */
	static final int NO_ITEM = -1;
	/** Colour tags in a chat line, which can sit around a name. */
	private static final Pattern CHAT_TAG = Pattern.compile("<[^>]*>");
	/** A catch: "You catch a shark!" or "You catch some shrimps." */
	private static final Pattern FISH_LINE = Pattern.compile("^You catch (?:an? |some )?(.+?)[.!]");
	/** A chop: "You get some yew logs." */
	private static final Pattern LOG_LINE = Pattern.compile("^You get some (.*logs)[.!]");
	/** Ore: "You manage to mine some iron.", and a gem rock's "You just mined a Ruby!" */
	private static final Pattern ORE_LINE =
		Pattern.compile("^You (?:manage to mine|just mined) (?:an? |some )?(.+?)[.!]");
	/** Every name the lines use, in small letters, and its item. */
	private static final Map<String, Integer> ITEM_NAMES = new HashMap<>();

	static
	{
		ITEM_NAMES.put("shrimps", ItemID.RAW_SHRIMP);
		ITEM_NAMES.put("anchovies", ItemID.RAW_ANCHOVIES);
		ITEM_NAMES.put("sardine", ItemID.RAW_SARDINE);
		ITEM_NAMES.put("herring", ItemID.RAW_HERRING);
		ITEM_NAMES.put("mackerel", ItemID.RAW_MACKEREL);
		ITEM_NAMES.put("trout", ItemID.RAW_TROUT);
		ITEM_NAMES.put("cod", ItemID.RAW_COD);
		ITEM_NAMES.put("pike", ItemID.RAW_PIKE);
		ITEM_NAMES.put("salmon", ItemID.RAW_SALMON);
		ITEM_NAMES.put("tuna", ItemID.RAW_TUNA);
		ITEM_NAMES.put("bass", ItemID.RAW_BASS);
		ITEM_NAMES.put("lobster", ItemID.RAW_LOBSTER);
		ITEM_NAMES.put("swordfish", ItemID.RAW_SWORDFISH);
		ITEM_NAMES.put("monkfish", ItemID.RAW_MONKFISH);
		ITEM_NAMES.put("karambwan", ItemID.TBWT_RAW_KARAMBWAN);
		ITEM_NAMES.put("karambwanji", ItemID.TBWT_RAW_KARAMBWANJI);
		ITEM_NAMES.put("shark", ItemID.RAW_SHARK);
		ITEM_NAMES.put("sea turtle", ItemID.RAW_SEATURTLE);
		ITEM_NAMES.put("manta ray", ItemID.RAW_MANTARAY);
		ITEM_NAMES.put("anglerfish", ItemID.RAW_ANGLERFISH);
		ITEM_NAMES.put("dark crab", ItemID.RAW_DARK_CRAB);
		ITEM_NAMES.put("logs", ItemID.LOGS);
		ITEM_NAMES.put("achey tree logs", ItemID.ACHEY_TREE_LOGS);
		ITEM_NAMES.put("oak logs", ItemID.OAK_LOGS);
		ITEM_NAMES.put("arctic pine logs", ItemID.ARCTIC_PINE_LOG);
		ITEM_NAMES.put("willow logs", ItemID.WILLOW_LOGS);
		ITEM_NAMES.put("teak logs", ItemID.TEAK_LOGS);
		ITEM_NAMES.put("juniper logs", ItemID.JUNIPER_LOGS);
		ITEM_NAMES.put("maple logs", ItemID.MAPLE_LOGS);
		ITEM_NAMES.put("mahogany logs", ItemID.MAHOGANY_LOGS);
		ITEM_NAMES.put("yew logs", ItemID.YEW_LOGS);
		ITEM_NAMES.put("blisterwood logs", ItemID.BLISTERWOOD_LOGS);
		ITEM_NAMES.put("magic logs", ItemID.MAGIC_LOGS);
		ITEM_NAMES.put("redwood logs", ItemID.REDWOOD_LOGS);
		ITEM_NAMES.put("jatoba logs", ItemID.JATOBA_LOGS);
		ITEM_NAMES.put("camphor logs", ItemID.CAMPHOR_LOGS);
		ITEM_NAMES.put("ironwood logs", ItemID.IRONWOOD_LOGS);
		ITEM_NAMES.put("rosewood logs", ItemID.ROSEWOOD_LOGS);
		ITEM_NAMES.put("clay", ItemID.CLAY);
		ITEM_NAMES.put("copper", ItemID.COPPER_ORE);
		ITEM_NAMES.put("tin", ItemID.TIN_ORE);
		ITEM_NAMES.put("blurite", ItemID.BLURITE_ORE);
		ITEM_NAMES.put("iron", ItemID.IRON_ORE);
		ITEM_NAMES.put("silver", ItemID.SILVER_ORE);
		ITEM_NAMES.put("lead", ItemID.LEAD_ORE);
		ITEM_NAMES.put("coal", ItemID.COAL);
		ITEM_NAMES.put("gold", ItemID.GOLD_ORE);
		ITEM_NAMES.put("mithril", ItemID.MITHRIL_ORE);
		ITEM_NAMES.put("lovakite", ItemID.LOVAKITE_ORE);
		ITEM_NAMES.put("adamantite", ItemID.ADAMANTITE_ORE);
		ITEM_NAMES.put("nickel", ItemID.NICKEL_ORE);
		ITEM_NAMES.put("runite", ItemID.RUNITE_ORE);
		ITEM_NAMES.put("amethyst", ItemID.AMETHYST);
		ITEM_NAMES.put("opal", ItemID.UNCUT_OPAL);
		ITEM_NAMES.put("jade", ItemID.UNCUT_JADE);
		ITEM_NAMES.put("red topaz", ItemID.UNCUT_RED_TOPAZ);
		ITEM_NAMES.put("sapphire", ItemID.UNCUT_SAPPHIRE);
		ITEM_NAMES.put("emerald", ItemID.UNCUT_EMERALD);
		ITEM_NAMES.put("ruby", ItemID.UNCUT_RUBY);
		ITEM_NAMES.put("diamond", ItemID.UNCUT_DIAMOND);
	}

	/**
	 * WHAT: Not used.
	 * FUNCTION: Private, so nobody makes one.
	 * WHY: Everything here is a plain lookup.
	 * PRE: None.
	 * POST: Not applicable.
	 * RETURN: Nothing (a constructor).
	 * THROWS: Nothing.
	 */
	private CatchLines()
	{
	}

	/**
	 * WHAT: Which skill a chat line belongs to.
	 * FUNCTION: Tries each skill's pattern.
	 * WHY: Tells the plugin which skill's item the line names.
	 * PRE: None; null is fine.
	 * POST: Nothing changes.
	 * RETURN: FISHING, WOODCUTTING or MINING, or null for any other line
	 * THROWS: Nothing.
	 */
	static Skill skillOf(String line)
	{
		String plain = plain(line);
		return FISH_LINE.matcher(plain).find() ? Skill.FISHING
			: LOG_LINE.matcher(plain).find() ? Skill.WOODCUTTING
			: ORE_LINE.matcher(plain).find() ? Skill.MINING : null;
	}

	/**
	 * WHAT: The item a chat line names.
	 * FUNCTION: Takes the name out of the line, drops a word such as "raw" or "ore", and looks it up.
	 * WHY: See the class.
	 * PRE: None; null is fine.
	 * POST: Nothing changes.
	 * RETURN: the item's id, or NO_ITEM if the line names nothing in the table
	 * THROWS: Nothing.
	 */
	static int itemIn(String line)
	{
		Skill skill = skillOf(line);
		if (skill == null)
		{
			return NO_ITEM;
		}
		Pattern pattern = skill == Skill.FISHING ? FISH_LINE : skill == Skill.WOODCUTTING ? LOG_LINE : ORE_LINE;
		Matcher found = pattern.matcher(plain(line));
		if (!found.find())
		{
			return NO_ITEM;
		}
		String name = found.group(1).toLowerCase(Locale.ROOT).replaceAll("^(raw|uncut) | ore$", "").trim();
		return ITEM_NAMES.getOrDefault(name, NO_ITEM);
	}

	/**
	 * WHAT: A chat line without its colours.
	 * FUNCTION: Removes every tag and turns the game's hard spaces into plain ones.
	 * WHY: The patterns only look at the words.
	 * PRE: None; null is fine.
	 * POST: Nothing changes.
	 * RETURN: the plain line, or "" for null
	 * THROWS: Nothing.
	 */
	private static String plain(String line)
	{
		return line == null ? "" : CHAT_TAG.matcher(line).replaceAll("").replace('\u00a0', ' ').trim();
	}
}
