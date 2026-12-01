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

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.ConfigSection;

/**
 * WHAT: Every setting the plugin has, as RuneLite shows them in the plugin's settings: one section per skill, a
 * General section for shared options, a Just for fun section for extras, and a few hidden values the plugin
 * remembers for itself.
 * WHY: RuneLite builds the settings screen from this interface, saves the values per player, and hands them to the
 * plugin through the generated methods. The sidebar panel shows the same settings with nicer controls. Key names
 * must never change once released, or players would lose what they had chosen.
 * PRE: Not applicable.
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: Nothing.
 */
@ConfigGroup(ImmersiveSkillingConfig.GROUP)
public interface ImmersiveSkillingConfig extends Config
{
	/**
	 * WHAT: The name every setting is saved under in RuneLite's settings.
	 * WHY: The plugin and panel use it to read and write settings and to tell its own changes from other plugins'.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	String GROUP = "immersiveskilling";

	/**
	 * WHAT: How many items a pile can hold, any number from 1 to 10.
	 * WHY: Issue #10 asked for every size from 1 to 10. The old names SMALL (3), MEDIUM (6) and LARGE (10) were
	 * kept for those sizes, because RuneLite saves the name, so a size someone picked before 1.5.3 still loads.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	enum PileSize
	{
		// The old names stay, so a size saved before 1.5.3 (3, 6 or 10) still loads.
		ONE("1", 1), TWO("2", 2), SMALL("3", 3), FOUR("4", 4), FIVE("5", 5), MEDIUM("6", 6),
		SEVEN("7", 7), EIGHT("8", 8), NINE("9", 9), LARGE("10", 10);

		private final String label;
		private final int count;

		/**
		 * WHAT: Sets up one size with the text the settings show and the number of items it holds.
		 * WHY: Each constant above passes its own values.
		 * PRE: count is 1 to 10.
		 * POST: The size is ready to use.
		 * RETURN: Nothing (a constructor).
		 * THROWS: Nothing.
		 */
		PileSize(String label, int count)
		{
			this.label = label;
			this.count = count;
		}

		/**
		 * WHAT: How many items a pile of this size holds.
		 * WHY: Piles stop growing at this count; anything past it lands on top and sinks in.
		 * PRE: None.
		 * POST: Nothing changes.
		 * RETURN: the count, 1 to 10
		 * THROWS: Nothing.
		 */
		public int getCount()
		{
			return count;
		}

		/**
		 * WHAT: The text the settings and panel show for this pile size ("1" to "10").
		 * WHY: RuneLite's dropdowns and the panel's buttons show an option by its text, so it reads nicely instead
		 * of showing the code name.
		 * PRE: None.
		 * POST: Nothing changes.
		 * RETURN: the label
		 * THROWS: Nothing.
		 */
		@Override
		public String toString()
		{
			return label;
		}
	}

	/**
	 * WHAT: How often a rare moment happens: 1 in 128, 1 in 512 (the default) or 1 in 1,024 items or actions.
	 * WHY: Some people want golden moments often, others want them to feel truly rare.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	enum RareChance
	{
		ONE_IN_128("1 in 128", 128), ONE_IN_512("1 in 512", 512), ONE_IN_1024("1 in 1,024", 1024);

		private final String label;
		private final int odds;

		/**
		 * WHAT: Sets up one chance with its text and its odds.
		 * WHY: Each constant above passes its own values.
		 * PRE: odds is 1 or more.
		 * POST: The chance is ready to use.
		 * RETURN: Nothing (a constructor).
		 * THROWS: Nothing.
		 */
		RareChance(String label, int odds)
		{
			this.label = label;
			this.odds = odds;
		}

		/**
		 * WHAT: The "1 in" number, such as 512.
		 * WHY: Each item or action rolls a random number below this; 0 means a rare moment.
		 * PRE: None.
		 * POST: Nothing changes.
		 * RETURN: the odds
		 * THROWS: Nothing.
		 */
		public int getOdds()
		{
			return odds;
		}

		/**
		 * WHAT: The text the settings and panel show for this chance ("1 in 512").
		 * WHY: RuneLite's dropdowns and the panel's buttons show an option by its text, so it reads nicely instead
		 * of showing the code name.
		 * PRE: None.
		 * POST: Nothing changes.
		 * RETURN: the label
		 * THROWS: Nothing.
		 */
		@Override
		public String toString()
		{
			return label;
		}
	}

	/**
	 * WHAT: How many particles each effect makes: Subtle (half), Normal or Lots (almost double).
	 * WHY: Some people love a big spray of sparks; others want effects quiet, or have slower computers.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	enum Amount
	{
		SUBTLE("Subtle", 0.5), NORMAL("Normal", 1.0), LOTS("Lots", 1.8);

		private final String label;
		private final double scale;

		/**
		 * WHAT: Sets up one amount with its text and its multiplier.
		 * WHY: Each constant above passes its own values.
		 * PRE: scale is more than 0.
		 * POST: The amount is ready to use.
		 * RETURN: Nothing (a constructor).
		 * THROWS: Nothing.
		 */
		Amount(String label, double scale)
		{
			this.label = label;
			this.scale = scale;
		}

		/**
		 * WHAT: The number every burst's particle count is multiplied by.
		 * WHY: One number scales every effect in the plugin at once.
		 * PRE: None.
		 * POST: Nothing changes.
		 * RETURN: 0.5, 1.0 or 1.8
		 * THROWS: Nothing.
		 */
		public double getScale()
		{
			return scale;
		}

		/**
		 * WHAT: The text the settings and panel show for this amount ("Normal").
		 * WHY: RuneLite's dropdowns and the panel's buttons show an option by its text, so it reads nicely instead
		 * of showing the code name.
		 * PRE: None.
		 * POST: Nothing changes.
		 * RETURN: the label
		 * THROWS: Nothing.
		 */
		@Override
		public String toString()
		{
			return label;
		}
	}

	/**
	 * WHAT: When piles beside you disappear: when you walk away, when you open a bank, or only when you log out.
	 * WHY: Some like piles to tidy up as they move on; others like to build a big collection while they work.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	enum ClearWhen
	{
		WALK_AWAY("Walk away"), BANK("Bank"), LOGOUT("Logout");

		private final String label;

		/**
		 * WHAT: Sets up one choice with the text the settings show.
		 * WHY: Each constant above passes its own text.
		 * PRE: None.
		 * POST: The choice is ready to use.
		 * RETURN: Nothing (a constructor).
		 * THROWS: Nothing.
		 */
		ClearWhen(String label)
		{
			this.label = label;
		}

		/**
		 * WHAT: The text the settings and panel show for this choice ("Walk away").
		 * WHY: RuneLite's dropdowns and the panel's buttons show an option by its text, so it reads nicely instead
		 * of showing the code name.
		 * PRE: None.
		 * POST: Nothing changes.
		 * RETURN: the label
		 * THROWS: Nothing.
		 */
		@Override
		public String toString()
		{
			return label;
		}
	}

	/**
	 * WHAT: How big item pops are: Normal (as before), Large (one and a half times) or Huge (twice the size).
	 * WHY: Issue #16: people play at very different zoom levels and screen sizes. Three fixed steps keep the
	 * RuneScape font crisp, which a free slider wouldn't.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	enum PopSize
	{
		NORMAL("Normal", 1.0), LARGE("Large", 1.5), HUGE("Huge", 2.0);

		private final String label;
		private final double scale;

		/**
		 * WHAT: Sets up one size with its text and its scale.
		 * WHY: Each constant above passes its own values.
		 * PRE: scale is more than 0.
		 * POST: The size is ready to use.
		 * RETURN: Nothing (a constructor).
		 * THROWS: Nothing.
		 */
		PopSize(String label, double scale)
		{
			this.label = label;
			this.scale = scale;
		}

		/**
		 * WHAT: How much to scale pops by.
		 * WHY: The overlay multiplies the pop's icon, text and row spacing by this.
		 * PRE: None.
		 * POST: Nothing changes.
		 * RETURN: 1.0, 1.5 or 2.0
		 * THROWS: Nothing.
		 */
		double getScale()
		{
			return scale;
		}

		/**
		 * WHAT: The text the settings and panel show for this size ("Large").
		 * WHY: RuneLite's dropdowns and the panel's buttons show an option by its text, so it reads nicely instead
		 * of showing the code name.
		 * PRE: None.
		 * POST: Nothing changes.
		 * RETURN: the label
		 * THROWS: Nothing.
		 */
		@Override
		public String toString()
		{
			return label;
		}
	}

	/**
	 * WHAT: Where item pops rise: where the item landed (as before), or over your head.
	 * WHY: Issue #16 asked to move the pops. Over your head keeps them in one place you're always looking at.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	enum PopPlace
	{
		ITEM("Where it lands"), OVER_YOU("Over you");

		private final String label;

		/**
		 * WHAT: Sets up one choice with the text the settings show.
		 * WHY: Each constant above passes its own text.
		 * PRE: None.
		 * POST: The choice is ready to use.
		 * RETURN: Nothing (a constructor).
		 * THROWS: Nothing.
		 */
		PopPlace(String label)
		{
			this.label = label;
		}

		/**
		 * WHAT: The text the settings and panel show for this choice ("Over you").
		 * WHY: RuneLite's dropdowns and the panel's buttons show an option by its text, so it reads nicely instead
		 * of showing the code name.
		 * PRE: None.
		 * POST: Nothing changes.
		 * RETURN: the label
		 * THROWS: Nothing.
		 */
		@Override
		public String toString()
		{
			return label;
		}
	}

	/**
	 * WHAT: How long a pile you haven't added to stays before it shrinks away: never (the default), 1, 5 or 10
	 * minutes.
	 * WHY: For people who leave a spot without walking far, such as standing at a bank chest, so old piles still
	 * tidy themselves up.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	enum PileFade
	{
		NEVER("Never", 0), ONE("1 min", 1), FIVE("5 min", 5), TEN("10 min", 10);

		private final String label;
		private final int minutes;

		/**
		 * WHAT: Sets up one choice with its text and its minutes.
		 * WHY: Each constant above passes its own values.
		 * PRE: minutes is 0 or more (0 means never).
		 * POST: The choice is ready to use.
		 * RETURN: Nothing (a constructor).
		 * THROWS: Nothing.
		 */
		PileFade(String label, int minutes)
		{
			this.label = label;
			this.minutes = minutes;
		}

		/**
		 * WHAT: How many minutes until an untouched pile fades.
		 * WHY: The plugin compares this with how long ago each pile was last added to.
		 * PRE: None.
		 * POST: Nothing changes.
		 * RETURN: the minutes, 0 meaning never
		 * THROWS: Nothing.
		 */
		int getMinutes()
		{
			return minutes;
		}

		/**
		 * WHAT: The text the settings and panel show for this choice ("5 min").
		 * WHY: RuneLite's dropdowns and the panel's buttons show an option by its text, so it reads nicely instead
		 * of showing the code name.
		 * PRE: None.
		 * POST: Nothing changes.
		 * RETURN: the label
		 * THROWS: Nothing.
		 */
		@Override
		public String toString()
		{
			return label;
		}
	}

	/**
	 * WHAT: The settings section for Woodcutting: the log pile, wood chips, and the tree falling.
	 * WHY: Sections fold the long list of settings into groups, so you can find a skill's switches quickly.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	@ConfigSection(name = "Woodcutting", description = "Log pile, wood chips, and a puff of leaves when the tree falls", position = 0)
	String woodcuttingSection = "woodcutting";

	/**
	 * WHAT: The settings section for Fishing: the catch basket and splashes.
	 * WHY: Sections fold the long list of settings into groups, so you can find a skill's switches quickly.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	@ConfigSection(name = "Fishing", description = "Catch basket and splashes", position = 1)
	String fishingSection = "fishing";

	/**
	 * WHAT: The settings section for Mining: ore chunks, dust and sparks, and the rock crumbling.
	 * WHY: Sections fold the long list of settings into groups, so you can find a skill's switches quickly.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	@ConfigSection(name = "Mining", description = "Ore chunks, dust and sparks, and the rock crumbling when it runs out", position = 2)
	String miningSection = "mining";

	/**
	 * WHAT: The settings section for Smelting and Smithing: hot metal, ingredients, sparks and embers.
	 * WHY: Sections fold the long list of settings into groups, so you can find a skill's switches quickly.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	@ConfigSection(name = "Smelting and Smithing", description = "Hot bars and items that cool, sparks and embers", position = 3)
	String metalSection = "metal";

	/**
	 * WHAT: The settings section for Fletching: the finished item, ingredients and shavings.
	 * WHY: Sections fold the long list of settings into groups, so you can find a skill's switches quickly.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	@ConfigSection(name = "Fletching", description = "The finished item and shavings", position = 4)
	String fletchingSection = "fletching";

	/**
	 * WHAT: The settings section for Firemaking: the log into the fire, and embers.
	 * WHY: Sections fold the long list of settings into groups, so you can find a skill's switches quickly.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	@ConfigSection(name = "Firemaking", description = "The log tossed onto the fire, and embers", position = 5)
	String firemakingSection = "firemaking";

	/**
	 * WHAT: The settings section for Runecraft: the rune burst and glints.
	 * WHY: Sections fold the long list of settings into groups, so you can find a skill's switches quickly.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	@ConfigSection(name = "Runecraft", description = "Runes bursting from the altar, and glints", position = 6)
	String runecraftSection = "runecraft";

	/**
	 * WHAT: The settings section for Thieving: loot flying to you, and glints.
	 * WHY: Sections fold the long list of settings into groups, so you can find a skill's switches quickly.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	@ConfigSection(name = "Thieving", description = "Loot flying to you, and glints", position = 7)
	String thievingSection = "thieving";

	/**
	 * WHAT: The settings section for Herblore: the finished item, ingredients, cleaned herbs, bubbles and leaves.
	 * WHY: Sections fold the long list of settings into groups, so you can find a skill's switches quickly.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	@ConfigSection(name = "Herblore", description = "The finished potion or herb, bubbles and leaves", position = 8)
	String herbloreSection = "herblore";

	/**
	 * WHAT: The settings section for Crafting: the finished item, ingredients, glints and dust.
	 * WHY: Sections fold the long list of settings into groups, so you can find a skill's switches quickly.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	@ConfigSection(name = "Crafting", description = "The finished item, glints and dust", position = 9)
	String craftingSection = "crafting";

	/**
	 * WHAT: The settings section for Prayer: the bone offering and rising light.
	 * WHY: Sections fold the long list of settings into groups, so you can find a skill's switches quickly.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	@ConfigSection(name = "Prayer", description = "Bones offered or buried, and rising light", position = 10)
	String prayerSection = "prayer";

	/**
	 * WHAT: The settings section for Magic: alching, enchanting, Superheat, Plank Make and String Jewellery.
	 * WHY: Sections fold the long list of settings into groups, so you can find a skill's switches quickly.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	@ConfigSection(name = "Magic", description = "Alching, enchanting, Superheat, Plank Make and String Jewellery", position = 11)
	String magicSection = "magic";

	/**
	 * WHAT: The settings section for Farming: the harvest pile and soil.
	 * WHY: Sections fold the long list of settings into groups, so you can find a skill's switches quickly.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	@ConfigSection(name = "Farming", description = "A harvest pile beside you, and soil", position = 12)
	String farmingSection = "farming";

	/**
	 * WHAT: The settings section for Hunter: the catch flying to you, and puffs.
	 * WHY: Sections fold the long list of settings into groups, so you can find a skill's switches quickly.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	@ConfigSection(name = "Hunter", description = "Your catch flying to you, and puffs", position = 13)
	String hunterSection = "hunter";

	/**
	 * WHAT: The settings section for Agility: landing dust and XP pops.
	 * WHY: Sections fold the long list of settings into groups, so you can find a skill's switches quickly.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	@ConfigSection(name = "Agility", description = "A puff of dust where you land, and the XP", position = 14)
	String agilitySection = "agility";

	/**
	 * WHAT: The settings section for Construction: the plank flight, dust and sparks.
	 * WHY: Sections fold the long list of settings into groups, so you can find a skill's switches quickly.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	@ConfigSection(name = "Construction", description = "The plank flying into place, dust and sparks", position = 15)
	String constructionSection = "construction";

	/**
	 * WHAT: The settings section for Sailing: salvage, spray and cargo deliveries.
	 * WHY: Sections fold the long list of settings into groups, so you can find a skill's switches quickly.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	@ConfigSection(name = "Sailing", description = "Salvage hauled onto your deck, sorted finds and cargo deliveries", position = 16)
	String sailingSection = "sailing";

	/**
	 * WHAT: The settings section for Cooking: steam, cooked food and burnt smoke, all off by default.
	 * WHY: Sections fold the long list of settings into groups, so you can find a skill's switches quickly.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	@ConfigSection(name = "Cooking", description = "Off by default, so it doesn't double up with other cooking plugins. Steam off the range, cooked food lifting off, smoke when it burns", position = 17)
	String cookingSection = "cooking";

	/**
	 * WHAT: The settings section for Minigames: hand-ins, the Motherlode sack and Giants' Foundry.
	 * WHY: Sections fold the long list of settings into groups, so you can find a skill's switches quickly.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	@ConfigSection(name = "Minigames", description = "Motherlode, Blast Furnace, Tempoross, Giants' Foundry and Guardians of the Rift", position = 18)
	String minigameSection = "minigames";

	/**
	 * WHAT: The settings section for Rare moments: whether they happen and how often.
	 * WHY: Sections fold the long list of settings into groups, so you can find a skill's switches quickly.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	@ConfigSection(name = "Rare moments", description = "Now and then an item turns gold; a log of them, with achievements", position = 19)
	String rareSection = "rare";

	/**
	 * WHAT: The settings section for General: piles, item pops, effect amount, ground rings, level-ups and the
	 * panel.
	 * WHY: Sections fold the long list of settings into groups, so you can find a skill's switches quickly.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	@ConfigSection(name = "General", description = "Shared options", position = 20)
	String generalSection = "general";

	/**
	 * WHAT: The settings section for Just for fun: extras that are off until you turn them on, such as the imp.
	 * WHY: Sections fold the long list of settings into groups, so you can find a skill's switches quickly.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	@ConfigSection(name = "Just for fun", description = "Extras that are off by default", position = 21)
	String funSection = "fun";

	/**
	 * WHAT: The master switch: turns every effect on or off at once.
	 * WHY: A quick way to stop everything, for a boss fight or a screenshot, without losing your other choices.
	 * PRE: None. RuneLite calls this to read the saved value.
	 * POST: Nothing changes.
	 * RETURN: the setting as you chose it; the value returned here is the default for someone who never changed it
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "enabled", name = "Effects on", description = "Turn every effect on or off at once", position = 0)
	default boolean enabled()
	{
		return true;
	}

	/**
	 * WHAT: Logs arc off the tree and stack up on a crisscross pile beside it as you chop.
	 * WHY: The pile is the heart of Woodcutting here: you can see your haul grow.
	 * PRE: None. RuneLite calls this to read the saved value.
	 * POST: Nothing changes.
	 * RETURN: the setting as you chose it; the value returned here is the default for someone who never changed it
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "logPile", name = "Log pile", description = "Logs pile up beside you as you chop", section = woodcuttingSection, position = 1)
	default boolean logPile()
	{
		return true;
	}

	/**
	 * WHAT: Wood chips fly off the trunk where your axe bites, and a few leaves fall from the canopy.
	 * WHY: Each swing feels like it hits something.
	 * PRE: None. RuneLite calls this to read the saved value.
	 * POST: Nothing changes.
	 * RETURN: the setting as you chose it; the value returned here is the default for someone who never changed it
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "woodChips", name = "Wood chips", description = "Chips fly off the tree as you chop", section = woodcuttingSection, position = 2)
	default boolean woodChips()
	{
		return true;
	}

	/**
	 * WHAT: The most items any pile holds, from 1 to 10. It covers every pile: logs, fish, ore, harvests and made
	 * items.
	 * WHY: Issue #10: it used to sit under Woodcutting even though it changed every pile, and only offered 3, 6 or
	 * 10.
	 * PRE: None. RuneLite calls this to read the saved value.
	 * POST: Nothing changes.
	 * RETURN: the setting as you chose it; the value returned here is the default for someone who never changed it
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "pileSize", name = "Pile size", description = "The most items a pile holds, for every pile: logs, fish, ore, harvests and made items", section = generalSection, position = 12)
	default PileSize pileSize()
	{
		return PileSize.MEDIUM;
	}

	/**
	 * WHAT: Your catches leap out of the fishing spot into a basket beside you that fills up.
	 * WHY: Fishing has very little to look at otherwise; a filling basket makes each catch count.
	 * PRE: None. RuneLite calls this to read the saved value.
	 * POST: Nothing changes.
	 * RETURN: the setting as you chose it; the value returned here is the default for someone who never changed it
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "catchBasket", name = "Catch basket", description = "Your catches fly into a basket beside you", section = fishingSection, position = 4)
	default boolean catchBasket()
	{
		return true;
	}

	/**
	 * WHAT: Droplets fly up and rings spread on the water when you catch something.
	 * WHY: A catch should make a splash.
	 * PRE: None. RuneLite calls this to read the saved value.
	 * POST: Nothing changes.
	 * RETURN: the setting as you chose it; the value returned here is the default for someone who never changed it
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "splashes", name = "Splashes", description = "Droplets fly up from the water when you catch something", section = fishingSection, position = 5)
	default boolean splashes()
	{
		return true;
	}

	/**
	 * WHAT: Ore breaks off the rock face and bounces onto a heap beside it.
	 * WHY: Mining gets a pile of its own, so you can see what you've mined.
	 * PRE: None. RuneLite calls this to read the saved value.
	 * POST: Nothing changes.
	 * RETURN: the setting as you chose it; the value returned here is the default for someone who never changed it
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "oreChunks", name = "Ore chunks", description = "Ore bounces out of the rock and lands beside you", section = miningSection, position = 6)
	default boolean oreChunks()
	{
		return true;
	}

	/**
	 * WHAT: Dust, sparks and stone chips fly from the rock face on each swing.
	 * WHY: Each pickaxe hit feels solid.
	 * PRE: None. RuneLite calls this to read the saved value.
	 * POST: Nothing changes.
	 * RETURN: the setting as you chose it; the value returned here is the default for someone who never changed it
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "dustSparks", name = "Dust and sparks", description = "Dust and sparks while you mine", section = miningSection, position = 7)
	default boolean dustSparks()
	{
		return true;
	}

	/**
	 * WHAT: Bars slide out of the furnace and smithed items appear on the anvil red-hot, then cool down.
	 * WHY: Glowing metal is the most satisfying part of smithing to watch.
	 * PRE: None. RuneLite calls this to read the saved value.
	 * POST: Nothing changes.
	 * RETURN: the setting as you chose it; the value returned here is the default for someone who never changed it
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "hotMetal", name = "Hot metal", description = "Bars and smithed items appear red-hot and cool down", section = metalSection, position = 8)
	default boolean hotMetal()
	{
		return true;
	}

	/**
	 * WHAT: Sparks fly at the anvil and embers rise at the furnace.
	 * WHY: The forge should feel hot and busy.
	 * PRE: None. RuneLite calls this to read the saved value.
	 * POST: Nothing changes.
	 * RETURN: the setting as you chose it; the value returned here is the default for someone who never changed it
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "forgeSparks", name = "Sparks and embers", description = "Sparks at the anvil, embers at the furnace", section = metalSection, position = 9)
	default boolean forgeSparks()
	{
		return true;
	}

	/**
	 * WHAT: Each finished bow, arrow or shaft appears in front of you for a moment.
	 * WHY: You see what you made instead of it just appearing in your pack.
	 * PRE: None. RuneLite calls this to read the saved value.
	 * POST: Nothing changes.
	 * RETURN: the setting as you chose it; the value returned here is the default for someone who never changed it
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "fletchedItem", name = "Finished item", description = "Each finished item appears in front of you for a moment", section = fletchingSection, position = 10)
	default boolean fletchedItem()
	{
		return true;
	}

	/**
	 * WHAT: Curls of wood drift down while you fletch.
	 * WHY: A small touch that makes fletching feel like carving.
	 * PRE: None. RuneLite calls this to read the saved value.
	 * POST: Nothing changes.
	 * RETURN: the setting as you chose it; the value returned here is the default for someone who never changed it
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "shavings", name = "Shavings", description = "Wood shavings drift down as you fletch", section = fletchingSection, position = 11)
	default boolean shavings()
	{
		return true;
	}

	/**
	 * WHAT: Each time you get something, its icon rises with how many you got, such as "+15 Arrow shaft".
	 * WHY: A quick, readable count of what just arrived, right where it happened.
	 * PRE: None. RuneLite calls this to read the saved value.
	 * POST: Nothing changes.
	 * RETURN: the setting as you chose it; the value returned here is the default for someone who never changed it
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "itemPops", name = "Item pops", description = "The item rises with how many you got, e.g. \"+15\", each time you get some", section = generalSection, position = 17)
	default boolean itemPops()
	{
		return true;
	}

	/**
	 * WHAT: How many particles each effect makes: Subtle, Normal or Lots.
	 * WHY: Lets people dial effects up or down for taste or for a slower computer.
	 * PRE: None. RuneLite calls this to read the saved value.
	 * POST: Nothing changes.
	 * RETURN: the setting as you chose it; the value returned here is the default for someone who never changed it
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "amount", name = "Effect amount", description = "How many particles each effect makes", section = generalSection, position = 18)
	default Amount amount()
	{
		return Amount.NORMAL;
	}

	/**
	 * WHAT: When piles disappear: when you walk away, when you open a bank, or only at logout. They always clear
	 * when you leave the area.
	 * WHY: Some like piles to tidy up as they move on; others like to build a big collection.
	 * PRE: None. RuneLite calls this to read the saved value.
	 * POST: Nothing changes.
	 * RETURN: the setting as you chose it; the value returned here is the default for someone who never changed it
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "clearWhen", name = "Clear piles when", description = "When piles beside you disappear. They always clear when you leave the area.", section = generalSection, position = 14)
	default ClearWhen clearWhen()
	{
		return ClearWhen.WALK_AWAY;
	}

	/**
	 * WHAT: Fletched, crafted, Herblore, smithed and smelted items land on a pile (by the anvil, the furnace or
	 * you) instead of flying into your pack. Off by default.
	 * WHY: Issue #8 asked for made items to pile up like gathered ones.
	 * PRE: None. RuneLite calls this to read the saved value.
	 * POST: Nothing changes.
	 * RETURN: the setting as you chose it; the value returned here is the default for someone who never changed it
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "productionPiles", name = "Piles for made items", description = "Fletched, crafted, Herblore, smithed and smelted items land on a pile beside you (or the anvil or furnace) instead of flying into your pack", section = generalSection, position = 13)
	default boolean productionPiles()
	{
		return false;
	}

	/**
	 * WHAT: How long an untouched pile stays before it shrinks away: never, 1, 5 or 10 minutes.
	 * WHY: Tidies up piles you left behind without walking far.
	 * PRE: None. RuneLite calls this to read the saved value.
	 * POST: Nothing changes.
	 * RETURN: the setting as you chose it; the value returned here is the default for someone who never changed it
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "pileFade", name = "Piles fade after", description = "A pile you haven't added to for this long shrinks away", section = generalSection, position = 15)
	default PileFade pileFade()
	{
		return PileFade.NEVER;
	}

	/**
	 * WHAT: Hover a pile to see how many items are on it, such as "23 Yew logs".
	 * WHY: You can check your haul at a glance without counting.
	 * PRE: None. RuneLite calls this to read the saved value.
	 * POST: Nothing changes.
	 * RETURN: the setting as you chose it; the value returned here is the default for someone who never changed it
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "pileHover", name = "Pile count on hover", description = "Hover a pile to see how many items are on it", section = generalSection, position = 16)
	default boolean pileHover()
	{
		return true;
	}

	/**
	 * WHAT: Adds golden light, sparkles and your new level on top of the game's own fireworks when you level up. It
	 * never replaces them. Off by default.
	 * WHY: A level is worth celebrating, but some people like the classic fireworks just as they are.
	 * PRE: None. RuneLite calls this to read the saved value.
	 * POST: Nothing changes.
	 * RETURN: the setting as you chose it; the value returned here is the default for someone who never changed it
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "levelUpMoments", name = "Level-up moments", description = "Adds golden light, sparkles and your new level on top of the game's own fireworks when you level up. Never replaces them.", section = generalSection, position = 19)
	default boolean levelUpMoments()
	{
		return false;
	}

	/**
	 * WHAT: Shows the Immersive Skilling panel in RuneLite's sidebar.
	 * WHY: The panel is the easiest way to change things, but some people like a tidy sidebar.
	 * PRE: None. RuneLite calls this to read the saved value.
	 * POST: Nothing changes.
	 * RETURN: the setting as you chose it; the value returned here is the default for someone who never changed it
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "showPanel", name = "Sidebar panel", description = "Show the Immersive Skilling panel in the sidebar", section = generalSection, position = 20)
	default boolean showPanel()
	{
		return true;
	}

	/**
	 * WHAT: Each log arcs from you onto the fire, brazier or campfire.
	 * WHY: You see what you're burning go in.
	 * PRE: None. RuneLite calls this to read the saved value.
	 * POST: Nothing changes.
	 * RETURN: the setting as you chose it; the value returned here is the default for someone who never changed it
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "tossedLog", name = "Log into the fire", description = "Each log arcs from you onto the fire", section = firemakingSection, position = 16)
	default boolean tossedLog()
	{
		return true;
	}

	/**
	 * WHAT: Embers rise from the fire each time a log goes in.
	 * WHY: The fire flares up as you feed it.
	 * PRE: None. RuneLite calls this to read the saved value.
	 * POST: Nothing changes.
	 * RETURN: the setting as you chose it; the value returned here is the default for someone who never changed it
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "fireEmbers", name = "Embers", description = "Embers and sparks rise as the log catches", section = firemakingSection, position = 17)
	default boolean fireEmbers()
	{
		return true;
	}

	/**
	 * WHAT: Your new runes burst up out of the altar and scatter.
	 * WHY: Crafting a big stack of runes should look like magic.
	 * PRE: None. RuneLite calls this to read the saved value.
	 * POST: Nothing changes.
	 * RETURN: the setting as you chose it; the value returned here is the default for someone who never changed it
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "runeBurst", name = "Rune burst", description = "Your new runes burst up out of the altar", section = runecraftSection, position = 18)
	default boolean runeBurst()
	{
		return true;
	}

	/**
	 * WHAT: Glints sparkle around the runes as they appear.
	 * WHY: Extra sparkle for the burst.
	 * PRE: None. RuneLite calls this to read the saved value.
	 * POST: Nothing changes.
	 * RETURN: the setting as you chose it; the value returned here is the default for someone who never changed it
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "runeGlints", name = "Glints", description = "Glints sparkle around the altar", section = runecraftSection, position = 19)
	default boolean runeGlints()
	{
		return true;
	}

	/**
	 * WHAT: What you steal flies from the pocket or stall to you.
	 * WHY: Thieving feels like taking something.
	 * PRE: None. RuneLite calls this to read the saved value.
	 * POST: Nothing changes.
	 * RETURN: the setting as you chose it; the value returned here is the default for someone who never changed it
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "lootFlight", name = "Loot flight", description = "What you steal flies from the stall or pocket to you", section = thievingSection, position = 20)
	default boolean lootFlight()
	{
		return true;
	}

	/**
	 * WHAT: Glints sparkle on your loot as it flies.
	 * WHY: A little shine for the payoff.
	 * PRE: None. RuneLite calls this to read the saved value.
	 * POST: Nothing changes.
	 * RETURN: the setting as you chose it; the value returned here is the default for someone who never changed it
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "lootGlints", name = "Glints", description = "Glints sparkle as the loot reaches you", section = thievingSection, position = 21)
	default boolean lootGlints()
	{
		return true;
	}

	/**
	 * WHAT: The finished potion or clean herb appears in front of you.
	 * WHY: You see what you made.
	 * PRE: None. RuneLite calls this to read the saved value.
	 * POST: Nothing changes.
	 * RETURN: the setting as you chose it; the value returned here is the default for someone who never changed it
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "herbItem", name = "Finished item", description = "The potion or clean herb appears in front of you for a moment", section = herbloreSection, position = 22)
	default boolean herbItem()
	{
		return true;
	}

	/**
	 * WHAT: Potions bubble and glow; herbs shed a few leaves.
	 * WHY: Brewing looks like brewing.
	 * PRE: None. RuneLite calls this to read the saved value.
	 * POST: Nothing changes.
	 * RETURN: the setting as you chose it; the value returned here is the default for someone who never changed it
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "bubbles", name = "Bubbles and leaves", description = "Potions bubble; cleaned herbs shed a few leaves", section = herbloreSection, position = 23)
	default boolean bubbles()
	{
		return true;
	}

	/**
	 * WHAT: What you make rises in front of you.
	 * WHY: You see each gem, bowl or piece of leatherwork you make.
	 * PRE: None. RuneLite calls this to read the saved value.
	 * POST: Nothing changes.
	 * RETURN: the setting as you chose it; the value returned here is the default for someone who never changed it
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "craftedItem", name = "Finished item", description = "Each finished item appears in front of you for a moment", section = craftingSection, position = 24)
	default boolean craftedItem()
	{
		return true;
	}

	/**
	 * WHAT: Gems and jewellery glint; leather and pottery give a puff of dust.
	 * WHY: Each material gets its own feel.
	 * PRE: None. RuneLite calls this to read the saved value.
	 * POST: Nothing changes.
	 * RETURN: the setting as you chose it; the value returned here is the default for someone who never changed it
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "craftGlints", name = "Glints and dust", description = "Gems and jewellery glint; everything else gives a puff of dust", section = craftingSection, position = 25)
	default boolean craftGlints()
	{
		return true;
	}

	/**
	 * WHAT: Each bone arcs onto the altar, or sinks into the ground when you bury it.
	 * WHY: You see each offering go.
	 * PRE: None. RuneLite calls this to read the saved value.
	 * POST: Nothing changes.
	 * RETURN: the setting as you chose it; the value returned here is the default for someone who never changed it
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "offeredBone", name = "Bone offering", description = "The bone flies onto the altar, or sinks into the ground when you bury it", section = prayerSection, position = 26)
	default boolean offeredBone()
	{
		return true;
	}

	/**
	 * WHAT: Soft light rises from the altar or the ground.
	 * WHY: Prayer should feel a little holy.
	 * PRE: None. RuneLite calls this to read the saved value.
	 * POST: Nothing changes.
	 * RETURN: the setting as you chose it; the value returned here is the default for someone who never changed it
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "prayerLight", name = "Rising light", description = "Soft motes of light rise from the altar or the ground", section = prayerSection, position = 27)
	default boolean prayerLight()
	{
		return true;
	}

	/**
	 * WHAT: The item vanishes above you in a green flash when you alch.
	 * WHY: High alching is fast and repetitive; a flash makes each cast feel real.
	 * PRE: None. RuneLite calls this to read the saved value.
	 * POST: Nothing changes.
	 * RETURN: the setting as you chose it; the value returned here is the default for someone who never changed it
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "alchFlash", name = "Green flash", description = "The item vanishes above you in a green flash", section = magicSection, position = 28)
	default boolean alchFlash()
	{
		return true;
	}

	/**
	 * WHAT: Coins burst out around you after an alch.
	 * WHY: The payoff of alching, made visible.
	 * PRE: None. RuneLite calls this to read the saved value.
	 * POST: Nothing changes.
	 * RETURN: the setting as you chose it; the value returned here is the default for someone who never changed it
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "alchCoins", name = "Coin shower", description = "Coins burst out and fall around you", section = magicSection, position = 29)
	default boolean alchCoins()
	{
		return true;
	}

	/**
	 * WHAT: Your harvest pops out of the patch onto a pile beside it.
	 * WHY: Farm runs get a pile, like the other gathering skills.
	 * PRE: None. RuneLite calls this to read the saved value.
	 * POST: Nothing changes.
	 * RETURN: the setting as you chose it; the value returned here is the default for someone who never changed it
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "harvestPile", name = "Harvest pile", description = "Your harvest pops out of the patch onto a pile beside you", section = farmingSection, position = 30)
	default boolean harvestPile()
	{
		return true;
	}

	/**
	 * WHAT: Clumps of soil fly up as you harvest.
	 * WHY: Pulling crops out of the ground should be a bit messy.
	 * PRE: None. RuneLite calls this to read the saved value.
	 * POST: Nothing changes.
	 * RETURN: the setting as you chose it; the value returned here is the default for someone who never changed it
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "soilPuffs", name = "Soil", description = "Clumps of soil fly up as you harvest", section = farmingSection, position = 31)
	default boolean soilPuffs()
	{
		return true;
	}

	/**
	 * WHAT: Your catch flies from the trap or net to you.
	 * WHY: You see what you caught.
	 * PRE: None. RuneLite calls this to read the saved value.
	 * POST: Nothing changes.
	 * RETURN: the setting as you chose it; the value returned here is the default for someone who never changed it
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "huntCatch", name = "Catch flight", description = "Your catch flies from the trap or net to you", section = hunterSection, position = 32)
	default boolean huntCatch()
	{
		return true;
	}

	/**
	 * WHAT: A puff where the catch came from.
	 * WHY: Marks where the trap was sprung.
	 * PRE: None. RuneLite calls this to read the saved value.
	 * POST: Nothing changes.
	 * RETURN: the setting as you chose it; the value returned here is the default for someone who never changed it
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "huntPuffs", name = "Puffs", description = "A puff of dust where the catch came from", section = hunterSection, position = 33)
	default boolean huntPuffs()
	{
		return true;
	}

	/**
	 * WHAT: A puff of dust where you land after each Agility obstacle.
	 * WHY: Landings feel like landings.
	 * PRE: None. RuneLite calls this to read the saved value.
	 * POST: Nothing changes.
	 * RETURN: the setting as you chose it; the value returned here is the default for someone who never changed it
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "landingDust", name = "Landing dust", description = "A puff of dust where you land after each obstacle", section = agilitySection, position = 34)
	default boolean landingDust()
	{
		return true;
	}

	/**
	 * WHAT: The XP from each obstacle rises over you.
	 * WHY: Agility gives no items, so this is its pop.
	 * PRE: None. RuneLite calls this to read the saved value.
	 * POST: Nothing changes.
	 * RETURN: the setting as you chose it; the value returned here is the default for someone who never changed it
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "agilityPops", name = "XP pops", description = "The XP for each obstacle rises over you, e.g. \"+46 Agility XP\"", section = agilitySection, position = 35)
	default boolean agilityPops()
	{
		return true;
	}

	/**
	 * WHAT: The plank flies from you to what you build.
	 * WHY: You see the material go into the build.
	 * PRE: None. RuneLite calls this to read the saved value.
	 * POST: Nothing changes.
	 * RETURN: the setting as you chose it; the value returned here is the default for someone who never changed it
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "plankFlight", name = "Plank flight", description = "The plank flies from you to what you build", section = constructionSection, position = 36)
	default boolean plankFlight()
	{
		return true;
	}

	/**
	 * WHAT: A cloud of sawdust and hammer sparks as you build.
	 * WHY: Building should look like work.
	 * PRE: None. RuneLite calls this to read the saved value.
	 * POST: Nothing changes.
	 * RETURN: the setting as you chose it; the value returned here is the default for someone who never changed it
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "buildDust", name = "Dust and sparks", description = "Sawdust and hammer sparks where you build", section = constructionSection, position = 37)
	default boolean buildDust()
	{
		return true;
	}

	/**
	 * WHAT: Salvage swings up from your hook onto a pile on deck, and sorted finds pop out of the salvaging
	 * station.
	 * WHY: Sailing's salvaging gets the same pile treatment as the gathering skills.
	 * PRE: None. RuneLite calls this to read the saved value.
	 * POST: Nothing changes.
	 * RETURN: the setting as you chose it; the value returned here is the default for someone who never changed it
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "salvageHaul", name = "Salvage haul", description = "Salvage swings up from your hook onto a pile on deck; sorted finds pop out of the salvaging station", section = sailingSection, position = 38)
	default boolean salvageHaul()
	{
		return true;
	}

	/**
	 * WHAT: Spray flies up when salvage comes aboard and trawled fish come out of the net.
	 * WHY: Things coming out of the sea should be wet.
	 * PRE: None. RuneLite calls this to read the saved value.
	 * POST: Nothing changes.
	 * RETURN: the setting as you chose it; the value returned here is the default for someone who never changed it
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "seaSpray", name = "Spray", description = "Water sprays up at your hook as the salvage comes up", section = sailingSection, position = 39)
	default boolean seaSpray()
	{
		return true;
	}

	/**
	 * WHAT: Courier crates swing from you onto the ledger table.
	 * WHY: You see each delivery handed over.
	 * PRE: None. RuneLite calls this to read the saved value.
	 * POST: Nothing changes.
	 * RETURN: the setting as you chose it; the value returned here is the default for someone who never changed it
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "cargoFlight", name = "Cargo delivery", description = "Courier crates swing from you onto the ledger table", section = sailingSection, position = 40)
	default boolean cargoFlight()
	{
		return true;
	}

	/**
	 * WHAT: Minigame hand-ins: pay-dirt into the hopper, ore onto the Blast Furnace belt, fish into Tempoross
	 * crates, bars into the Giants' Foundry crucible, runes into the deposit pool and guardian stones to the Great
	 * Guardian.
	 * WHY: Minigames are where people spend hours, and hand-ins had nothing to see.
	 * PRE: None. RuneLite calls this to read the saved value.
	 * POST: Nothing changes.
	 * RETURN: the setting as you chose it; the value returned here is the default for someone who never changed it
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "depositFlight", name = "Hand-ins", description = "Pay-dirt into the hopper, ore onto the Blast Furnace belt, fish into Tempoross crates, bars into the Giants' Foundry crucible, runes into the deposit pool and guardian stones to the Great Guardian", section = minigameSection, position = 41)
	default boolean depositFlight()
	{
		return true;
	}

	/**
	 * WHAT: Ore, coal, nuggets and gems fly up out of the Motherlode sack to you.
	 * WHY: Emptying the sack is the payoff of a Motherlode trip.
	 * PRE: None. RuneLite calls this to read the saved value.
	 * POST: Nothing changes.
	 * RETURN: the setting as you chose it; the value returned here is the default for someone who never changed it
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "sackHaul", name = "Sack haul", description = "Ore and nuggets fly out of the Motherlode Mine sack to you", section = minigameSection, position = 42)
	default boolean sackHaul()
	{
		return true;
	}

	/**
	 * WHAT: Steam rises and the range or fire flares as your food cooks. Off by default.
	 * WHY: Off so it never doubles up with the Immersive Cooking plugin; turn it on if you don't use that.
	 * PRE: None. RuneLite calls this to read the saved value.
	 * POST: Nothing changes.
	 * RETURN: the setting as you chose it; the value returned here is the default for someone who never changed it
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "cookSteam", name = "Steam and sizzle", description = "Steam rises and the range or fire flares as your food cooks", section = cookingSection, position = 43)
	default boolean cookSteam()
	{
		return false;
	}

	/**
	 * WHAT: The cooked food lifts off the range, steams for a moment and flies to you. Off by default.
	 * WHY: Off so it never doubles up with other cooking plugins.
	 * PRE: None. RuneLite calls this to read the saved value.
	 * POST: Nothing changes.
	 * RETURN: the setting as you chose it; the value returned here is the default for someone who never changed it
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "cookedItem", name = "Cooked food", description = "The cooked food lifts off the range, steams for a moment and flies to you", section = cookingSection, position = 44)
	default boolean cookedItem()
	{
		return false;
	}

	/**
	 * WHAT: A puff of dark smoke when food burns. Off by default.
	 * WHY: Off so it never doubles up with other cooking plugins.
	 * PRE: None. RuneLite calls this to read the saved value.
	 * POST: Nothing changes.
	 * RETURN: the setting as you chose it; the value returned here is the default for someone who never changed it
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "burntSmoke", name = "Burnt smoke", description = "A puff of dark smoke when food burns", section = cookingSection, position = 45)
	default boolean burntSmoke()
	{
		return false;
	}

	/**
	 * WHAT: Enchanting bolts and jewellery flashes in the gem's colour.
	 * WHY: A ruby bolt should flash red, a sapphire ring blue.
	 * PRE: None. RuneLite calls this to read the saved value.
	 * POST: Nothing changes.
	 * RETURN: the setting as you chose it; the value returned here is the default for someone who never changed it
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "enchantGlow", name = "Enchanting", description = "Bolts and jewellery change in a flash of their gem's colour", section = magicSection, position = 48)
	default boolean enchantGlow()
	{
		return true;
	}

	/**
	 * WHAT: Superheat melts the ore into a red-hot bar in front of you.
	 * WHY: The spell should look like it's melting something.
	 * PRE: None. RuneLite calls this to read the saved value.
	 * POST: Nothing changes.
	 * RETURN: the setting as you chose it; the value returned here is the default for someone who never changed it
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "superheatMelt", name = "Superheat", description = "The ore melts in a burst of embers into a red-hot bar that cools", section = magicSection, position = 49)
	default boolean superheatMelt()
	{
		return true;
	}

	/**
	 * WHAT: Plank Make turns logs into a plank with a puff of shavings.
	 * WHY: You see the logs become a plank.
	 * PRE: None. RuneLite calls this to read the saved value.
	 * POST: Nothing changes.
	 * RETURN: the setting as you chose it; the value returned here is the default for someone who never changed it
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "plankMake", name = "Plank Make", description = "The logs turn into a plank with a puff of shavings", section = magicSection, position = 50)
	default boolean plankMake()
	{
		return true;
	}

	/**
	 * WHAT: String Jewellery strings the amulet in a soft glow.
	 * WHY: A gentle effect for a gentle spell.
	 * PRE: None. RuneLite calls this to read the saved value.
	 * POST: Nothing changes.
	 * RETURN: the setting as you chose it; the value returned here is the default for someone who never changed it
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "stringJewellery", name = "String Jewellery", description = "The amulet is strung in a soft glow of light", section = magicSection, position = 51)
	default boolean stringJewellery()
	{
		return true;
	}

	/**
	 * WHAT: When the tree falls, its stump puffs dust while leaves rain down.
	 * WHY: A tree running out is a moment; it shouldn't just blink into a stump.
	 * PRE: None. RuneLite calls this to read the saved value.
	 * POST: Nothing changes.
	 * RETURN: the setting as you chose it; the value returned here is the default for someone who never changed it
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "treeFall", name = "Tree falls", description = "When your tree is cut down, the stump puffs dust and leaves rain down", section = woodcuttingSection, position = 52)
	default boolean treeFall()
	{
		return true;
	}

	/**
	 * WHAT: When the rock runs out, it crumbles into stones and dust.
	 * WHY: Same idea as the falling tree, for rocks.
	 * PRE: None. RuneLite calls this to read the saved value.
	 * POST: Nothing changes.
	 * RETURN: the setting as you chose it; the value returned here is the default for someone who never changed it
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "rockCrumble", name = "Rock crumbles", description = "When your rock runs out, it crumbles into stones and dust", section = miningSection, position = 53)
	default boolean rockCrumble()
	{
		return true;
	}

	/**
	 * WHAT: In Giants' Foundry the trip hammer, grindstone and polishing wheel throw sparks or glints as you work
	 * the sword.
	 * WHY: Working the sword gives XP every few ticks with no item, so nothing used to show.
	 * PRE: None. RuneLite calls this to read the saved value.
	 * POST: Nothing changes.
	 * RETURN: the setting as you chose it; the value returned here is the default for someone who never changed it
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "foundryWork", name = "Giants' Foundry", description = "Sparks fly at the trip hammer and grindstone, and the polishing wheel glints, as you work the sword", section = minigameSection, position = 54)
	default boolean foundryWork()
	{
		return true;
	}

	/**
	 * WHAT: Now and then an item turns gold, with a flourish of light. Just for fun; nothing in the game changes.
	 * WHY: A tiny lottery that makes long grinds a bit more exciting.
	 * PRE: None. RuneLite calls this to read the saved value.
	 * POST: Nothing changes.
	 * RETURN: the setting as you chose it; the value returned here is the default for someone who never changed it
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "rareMoments", name = "Rare moments", description = "Now and then an item turns gold, with a flourish of light. Just for fun.", section = rareSection, position = 46)
	default boolean rareMoments()
	{
		return true;
	}

	/**
	 * WHAT: How often a rare moment happens: 1 in 128, 1 in 512 or 1 in 1,024.
	 * WHY: Some want them often, some want them truly rare.
	 * PRE: None. RuneLite calls this to read the saved value.
	 * POST: Nothing changes.
	 * RETURN: the setting as you chose it; the value returned here is the default for someone who never changed it
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "rareChance", name = "How rare", description = "The chance of a rare moment for each item or action", section = rareSection, position = 47)
	default RareChance rareChance()
	{
		return RareChance.ONE_IN_512;
	}

	/**
	 * WHAT: Rings that spread on the ground or water: splashes, landings, level-ups and rare moments.
	 * WHY: Issue #12: some people don't like the circles. With this off, every other effect still plays.
	 * PRE: None. RuneLite calls this to read the saved value.
	 * POST: Nothing changes.
	 * RETURN: the setting as you chose it; the value returned here is the default for someone who never changed it
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "groundRings", name = "Ground rings", description = "Rings that spread on the ground or water: splashes, landings, level-ups and rare moments", section = generalSection, position = 21)
	default boolean groundRings()
	{
		return true;
	}

	/**
	 * WHAT: How big item pops are: Normal, Large or Huge.
	 * WHY: Issue #16: pops can be hard to read at some zoom levels.
	 * PRE: None. RuneLite calls this to read the saved value.
	 * POST: Nothing changes.
	 * RETURN: the setting as you chose it; the value returned here is the default for someone who never changed it
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "popSize", name = "Pop size", description = "How big item pops are", section = generalSection, position = 22)
	default PopSize popSize()
	{
		return PopSize.NORMAL;
	}

	/**
	 * WHAT: Where item pops rise: where the item lands, or over your head.
	 * WHY: Issue #16: some prefer their pops in one place they're always looking at.
	 * PRE: None. RuneLite calls this to read the saved value.
	 * POST: Nothing changes.
	 * RETURN: the setting as you chose it; the value returned here is the default for someone who never changed it
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "popPlace", name = "Pops appear", description = "Where item pops rise: where the item lands, or over your head", section = generalSection, position = 23)
	default PopPlace popPlace()
	{
		return PopPlace.ITEM;
	}

	/**
	 * WHAT: Ore flies into the furnace and bars onto the anvil before the item appears.
	 * WHY: Issue #13: some people only want the result and the sparks, without things flying out in front of them.
	 * PRE: None. RuneLite calls this to read the saved value.
	 * POST: Nothing changes.
	 * RETURN: the setting as you chose it; the value returned here is the default for someone who never changed it
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "smithIngredients", name = "Ingredients fly in", description = "Ore flies into the furnace and bars onto the anvil before the item appears", section = metalSection, position = 55)
	default boolean smithIngredients()
	{
		return true;
	}

	/**
	 * WHAT: The logs or arrow parts fly out in front of you before the item appears.
	 * WHY: Issue #13: keep the shavings without logs flying in front of you.
	 * PRE: None. RuneLite calls this to read the saved value.
	 * POST: Nothing changes.
	 * RETURN: the setting as you chose it; the value returned here is the default for someone who never changed it
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "fletchIngredients", name = "Ingredients fly in", description = "The logs or arrow parts fly out in front of you before the item appears", section = fletchingSection, position = 56)
	default boolean fletchIngredients()
	{
		return true;
	}

	/**
	 * WHAT: The herb, vial or secondary flies out in front of you before the potion appears.
	 * WHY: Issue #13: keep the bubbles without ingredients flying out.
	 * PRE: None. RuneLite calls this to read the saved value.
	 * POST: Nothing changes.
	 * RETURN: the setting as you chose it; the value returned here is the default for someone who never changed it
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "herbIngredients", name = "Ingredients fly in", description = "The herb, vial or secondary flies out in front of you before the potion appears", section = herbloreSection, position = 57)
	default boolean herbIngredients()
	{
		return true;
	}

	/**
	 * WHAT: Shows the herb when you clean a grimy one. Turn it off to keep effects for potions only.
	 * WHY: Issue #15: during Slayer, a pile of cleaned herbs looked like loot on the ground and got clicked.
	 * PRE: None. RuneLite calls this to read the saved value.
	 * POST: Nothing changes.
	 * RETURN: the setting as you chose it; the value returned here is the default for someone who never changed it
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "cleanedHerbs", name = "Cleaned herbs", description = "Show the herb when you clean a grimy one. Turn off to keep effects for potions only.", section = herbloreSection, position = 58)
	default boolean cleanedHerbs()
	{
		return true;
	}

	/**
	 * WHAT: The gem, leather or glass flies out in front of you before the item appears.
	 * WHY: Issue #13: keep the glints and dust without ingredients flying out.
	 * PRE: None. RuneLite calls this to read the saved value.
	 * POST: Nothing changes.
	 * RETURN: the setting as you chose it; the value returned here is the default for someone who never changed it
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "craftIngredients", name = "Ingredients fly in", description = "The gem, leather or glass flies out in front of you before the item appears", section = craftingSection, position = 59)
	default boolean craftIngredients()
	{
		return true;
	}

	/**
	 * WHAT: When you walk away from a pile, an imp pops in, takes the pile and teleports off in a puff. Off by
	 * default.
	 * WHY: Issue #11: a cute send-off for your pile, for people who want it.
	 * PRE: None. RuneLite calls this to read the saved value.
	 * POST: Nothing changes.
	 * RETURN: the setting as you chose it; the value returned here is the default for someone who never changed it
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "impCollector", name = "Imp collects piles", description = "When you walk away, an imp pops in, takes the pile and teleports off in a puff", section = funSection, position = 60)
	default boolean impCollector()
	{
		return false;
	}

	/**
	 * WHAT: Hidden: the item id of the last thing Woodcutting gave you (a log). It never shows in the settings.
	 * WHY: With a log basket, fish barrel or bag open, nothing reaches your inventory, so the plugin replays this
	 * item. Saving it means effects work even right after you log in.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the item id, or -1 before anything has been remembered
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "lastWoodcutting", name = "", description = "", hidden = true)
	default int lastWoodcutting()
	{
		return -1;
	}

	/**
	 * WHAT: Hidden: the item id of the last thing Fishing gave you (a fish). It never shows in the settings.
	 * WHY: With a log basket, fish barrel or bag open, nothing reaches your inventory, so the plugin replays this
	 * item. Saving it means effects work even right after you log in.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the item id, or -1 before anything has been remembered
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "lastFishing", name = "", description = "", hidden = true)
	default int lastFishing()
	{
		return -1;
	}

	/**
	 * WHAT: Hidden: the item id of the last thing Mining gave you (an ore). It never shows in the settings.
	 * WHY: With a log basket, fish barrel or bag open, nothing reaches your inventory, so the plugin replays this
	 * item. Saving it means effects work even right after you log in.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the item id, or -1 before anything has been remembered
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "lastMining", name = "", description = "", hidden = true)
	default int lastMining()
	{
		return -1;
	}
}
