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
import java.util.Set;
import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.ConfigSection;
import net.runelite.client.config.Range;
import net.runelite.client.config.Units;

/**
 * WHAT: Every setting the plugin has.
 * FUNCTION: Each method below is one setting. The @ConfigItem above it gives its keyName (how it's saved), its name
 * and description (what you see), and its section (which heading it's under). The body, like return true;, is the
 * default for anyone who never changed it. RuneLite builds the settings screen from all of this and saves your
 * choices per player.
 * WHY: RuneLite builds the settings screen from this interface, saves the values per player, and hands them to the
 * plugin through the generated methods. The sidebar panel shows the same settings with nicer controls. Key names
 * must never change once released, or players would lose what they had chosen.
 * PRE: Not applicable.
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: Nothing.
 */
@ConfigGroup(ImmersiveSkillingConfig.CONFIG_GROUP)
public interface ImmersiveSkillingConfig extends Config
{
	/**
	 * WHAT: The name all of the plugin's settings are saved under.
	 * FUNCTION: Every setting is saved as "immersiveskilling.keyName".
	 * WHY: The plugin and panel use it to read and write settings and to tell its own changes from other plugins'.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	String CONFIG_GROUP = "immersiveskilling";

	/**
	 * WHAT: The smallest pop size the slider allows, in percent.
	 * FUNCTION: @Range and the panel's slider stop here.
	 * WHY: Issue #29 asked for smaller pops; below half size the text can't be read.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	int POP_SCALE_MIN = 50;

	/**
	 * WHAT: The normal pop size, in percent.
	 * FUNCTION: The default for popScale, and what the old Normal size moves to.
	 * WHY: 100% draws pops exactly as they looked before the slider.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	int POP_SCALE_NORMAL = 100;

	/**
	 * WHAT: The biggest pop size the slider allows, in percent.
	 * FUNCTION: @Range and the panel's slider stop here.
	 * WHY: It matches the old Huge size (2.0), so no one's saved size is cut short.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	int POP_SCALE_MAX = 200;

	/**
	 * WHAT: How many items a pile can hold, from 1 to 10.
	 * FUNCTION: Each value has a label for the screen and a count. Sizes 3, 6 and 10 are named SMALL, MEDIUM and
	 * LARGE rather than by number.
	 * WHY: Issue #10 asked for every size from 1 to 10. RuneLite saves a setting by its name, and SMALL, MEDIUM and
	 * LARGE are the names older settings files hold, so keeping them means everyone's saved size still loads.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	enum PileSize
	{
		// Named, not numbered, because older settings files hold these names for 3, 6 and 10.
		ONE("1", 1), TWO("2", 2), SMALL("3", 3), FOUR("4", 4), FIVE("5", 5), MEDIUM("6", 6),
		SEVEN("7", 7), EIGHT("8", 8), NINE("9", 9), LARGE("10", 10);

		private final String label;
		private final int count;

		/**
		 * WHAT: Sets up one option.
		 * FUNCTION: It stores the values each option above is listed with.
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
		 * WHAT: How many items this pile size holds.
		 * FUNCTION: It hands back how many items the pile holds, like 6.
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
		 * WHAT: The text shown for this option.
		 * FUNCTION: It hands back the label, so dropdowns and the panel show "6" instead of the constant's name.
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
	 * WHAT: How often a rare moment happens.
	 * FUNCTION: Each value has its label and its odds, like 512 for "1 in 512".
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
		 * WHAT: Sets up one option.
		 * FUNCTION: It stores the values each option above is listed with.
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
		 * WHAT: The odds for this chance.
		 * FUNCTION: It hands back the "1 in" number, like 512.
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
		 * WHAT: The text shown for this option.
		 * FUNCTION: It hands back the label, so dropdowns and the panel show "1 in 512" instead of the constant's name.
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
	 * WHAT: How many particles each effect makes.
	 * FUNCTION: Each value has its label and a multiplier: 0.5, 1.0 or 1.8.
	 * WHY: Some people love a big spray of sparks; others want effects quiet, or have slower computers.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	enum Amount
	{
		SUBTLE_COLOUR("Subtle", 0.5), NORMAL("Normal", 1.0), LOTS("Lots", 1.8);

		private final String label;
		private final double scale;

		/**
		 * WHAT: Sets up one option.
		 * FUNCTION: It stores the values each option above is listed with.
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
		 * WHAT: How much this amount scales particles.
		 * FUNCTION: It hands back the multiplier every particle count is scaled by.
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
		 * WHAT: The text shown for this option.
		 * FUNCTION: It hands back the label, so dropdowns and the panel show "Normal" instead of the constant's name.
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
	 * WHAT: When piles disappear.
	 * FUNCTION: Each value just has the label shown on screen.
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
		 * WHAT: Sets up one option.
		 * FUNCTION: It stores the values each option above is listed with.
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
		 * WHAT: The text shown for this option.
		 * FUNCTION: It hands back the label, so dropdowns and the panel show "Walk away" instead of
		 * the constant's name.
		 * WHY: RuneLite's dropdowns and the panel's buttons show an option by its text, so it reads nicely instead of
		 * showing the code name.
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
	 * WHAT: The old pop sizes, from before the Pop size slider.
	 * FUNCTION: Each value has its label and a scale: 1.0, 1.5 or 2.0.
	 * WHY: Issue #16 added these three sizes; issue #29 replaced them with a slider. They stay so a saved size can
	 * be read once and moved onto the slider at the same scale.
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
		 * WHAT: Sets up one option.
		 * FUNCTION: It stores the values each option above is listed with.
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
		 * WHAT: How much this size scales pops.
		 * FUNCTION: It hands back how much bigger the pop text is drawn.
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
		 * WHAT: The text shown for this option.
		 * FUNCTION: It hands back the label, so dropdowns and the panel show "Large" instead of the constant's name.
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
	 * WHAT: Where item pops rise.
	 * FUNCTION: Each value just has the label shown on screen.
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
		 * WHAT: Sets up one option.
		 * FUNCTION: It stores the values each option above is listed with.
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
		 * WHAT: The text shown for this option.
		 * FUNCTION: It hands back the label, so dropdowns and the panel show "Where it lands" instead of
		 * the constant's name.
		 * WHY: RuneLite's dropdowns and the panel's buttons show an option by its text, so it reads nicely instead of
		 * showing the code name.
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
	 * WHAT: How long an untouched pile lasts.
	 * FUNCTION: Each value has its label and minutes, where 0 means never.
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
		 * WHAT: Sets up one option.
		 * FUNCTION: It stores the values each option above is listed with.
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
		 * FUNCTION: It hands back the minutes, where 0 means never.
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
		 * WHAT: The text shown for this option.
		 * FUNCTION: It hands back the label, so dropdowns and the panel show "5 min" instead of the constant's name.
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
	 * FUNCTION: Every setting with section = woodcuttingSection is listed under this heading in RuneLite's settings.
	 * WHY: Sections fold the long list of settings into groups, so you can find a skill's switches quickly.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	@ConfigSection(
		name = "Woodcutting",
		description = "Log pile, wood chips, and a puff of leaves when the tree falls",
		position = 0
	)
	String woodcuttingSection = "woodcutting";

	/**
	 * WHAT: The settings section for Fishing: the catch basket and splashes.
	 * FUNCTION: Every setting with section = fishingSection is listed under this heading in RuneLite's settings.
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
	 * FUNCTION: Every setting with section = miningSection is listed under this heading in RuneLite's settings.
	 * WHY: Sections fold the long list of settings into groups, so you can find a skill's switches quickly.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	@ConfigSection(
		name = "Mining",
		description = "Ore chunks, dust and sparks, and the rock crumbling when it runs out",
		position = 2
	)
	String miningSection = "mining";

	/**
	 * WHAT: The settings section for Smelting and Smithing: hot metal, ingredients, sparks and embers.
	 * FUNCTION: Every setting with section = metalSection is listed under this heading in RuneLite's settings.
	 * WHY: Sections fold the long list of settings into groups, so you can find a skill's switches quickly.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	@ConfigSection(
		name = "Smelting and Smithing",
		description = "Hot bars and items that cool, sparks and embers",
		position = 3
	)
	String metalSection = "metal";

	/**
	 * WHAT: The settings section for Fletching: the finished item, ingredients and shavings.
	 * FUNCTION: Every setting with section = fletchingSection is listed under this heading in RuneLite's settings.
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
	 * FUNCTION: Every setting with section = firemakingSection is listed under this heading in RuneLite's settings.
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
	 * FUNCTION: Every setting with section = runecraftSection is listed under this heading in RuneLite's settings.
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
	 * FUNCTION: Every setting with section = thievingSection is listed under this heading in RuneLite's settings.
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
	 * FUNCTION: Every setting with section = herbloreSection is listed under this heading in RuneLite's settings.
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
	 * FUNCTION: Every setting with section = craftingSection is listed under this heading in RuneLite's settings.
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
	 * FUNCTION: Every setting with section = prayerSection is listed under this heading in RuneLite's settings.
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
	 * FUNCTION: Every setting with section = magicSection is listed under this heading in RuneLite's settings.
	 * WHY: Sections fold the long list of settings into groups, so you can find a skill's switches quickly.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	@ConfigSection(
		name = "Magic",
		description = "Alching, enchanting, Superheat, Plank Make and String Jewellery",
		position = 11
	)
	String magicSection = "magic";

	/**
	 * WHAT: The settings section for Farming: the harvest pile and soil.
	 * FUNCTION: Every setting with section = farmingSection is listed under this heading in RuneLite's settings.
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
	 * FUNCTION: Every setting with section = hunterSection is listed under this heading in RuneLite's settings.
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
	 * FUNCTION: Every setting with section = agilitySection is listed under this heading in RuneLite's settings.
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
	 * FUNCTION: Every setting with section = constructionSection is listed under this heading in RuneLite's settings.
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
	 * FUNCTION: Every setting with section = sailingSection is listed under this heading in RuneLite's settings.
	 * WHY: Sections fold the long list of settings into groups, so you can find a skill's switches quickly.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	@ConfigSection(
		name = "Sailing",
		description = "Salvage hauled onto your deck, sorted finds and cargo deliveries",
		position = 16
	)
	String sailingSection = "sailing";

	/**
	 * WHAT: The settings section for Cooking: steam, cooked food and burnt smoke, all off by default.
	 * FUNCTION: Every setting with section = cookingSection is listed under this heading in RuneLite's settings.
	 * WHY: Sections fold the long list of settings into groups, so you can find a skill's switches quickly.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	@ConfigSection(
		name = "Cooking",
		description = "Off by default, so it doesn't double up with other cooking plugins. Steam off the range, cooked food lifting off, smoke when it burns",
		position = 17
	)
	String cookingSection = "cooking";

	/**
	 * WHAT: The "Shooting Stars" heading in the settings, holding the three star switches: sparkle, shrink and crumble.
	 * FUNCTION: RuneLite lists every setting that names this section under one heading that you can fold open and
	 * closed. The plugin's own sidebar panel has a matching fold with the same switches and a Preview button.
	 * WHY: Stars are their own activity with their own moments, so they get their own group instead of
	 * hiding under Mining.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	@ConfigSection(
		name = "Shooting Stars",
		description = "A star sparkles as you mine it, bursts when it shrinks and crumbles when it's mined out",
		position = 18
	)
	String starsSection = "stars";

	/**
	 * WHAT: The "Forestry" heading in the settings, holding three switches: event effects, rewards and hand-ins, and
	 * the big event moments.
	 * FUNCTION: RuneLite lists every setting that names this section under one heading that you can fold open and
	 * closed. The plugin's own sidebar panel has a matching fold with the same switches and a Preview button.
	 * WHY: Forestry has a lot going on, so splitting it into three switches lets you keep, say, the rewards flying to
	 * you but turn off the effects at the events themselves.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	@ConfigSection(
		name = "Forestry",
		description = "Roots, saplings, entlings, flowering bushes, beehives, fox traps, ritual circles, the leprechaun and pheasants",
		position = 19
	)
	String forestrySection = "forestry";

	/**
	 * WHAT: The "Minigames" heading in the settings. It holds the switches for hand-ins (Motherlode hopper, Blast
	 * Furnace belt, Tempoross crates), the Motherlode sack, Giants' Foundry, Guardians of the Rift, Volcanic Mine,
	 * Zalcano, Mastering Mixology and the Hallowed Sepulchre.
	 * FUNCTION: RuneLite lists every setting that names this section under one heading that you can fold open and
	 * closed. The plugin's own sidebar panel has a matching fold with the same switches and a Preview button.
	 * WHY: Each minigame has its own switch, so you can quiet one you play a lot without losing the rest.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	@ConfigSection(
		name = "Minigames",
		description = "Motherlode, Blast Furnace, Tempoross, Giants' Foundry, Guardians of the Rift, Volcanic Mine, Zalcano, Mastering Mixology and the Hallowed Sepulchre",
		position = 20
	)
	String minigameSection = "minigames";

	/**
	 * WHAT: The "Lucky finds" heading in the settings, holding three switches: bird nests, clue finds and pet moments.
	 * FUNCTION: RuneLite lists every setting that names this section under one heading that you can fold open and
	 * closed. The plugin's own sidebar panel has a matching fold with the same switches and a Preview button.
	 * WHY: These are the rare surprises of skilling. Grouping them makes them easy to find, and easy to turn off if you
	 * prefer your lucky drops quiet.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	@ConfigSection(name = "Lucky finds", description = "Bird nests falling, clue finds and pets", position = 21)
	String luckySection = "lucky";

	/**
	 * WHAT: The settings section for Rare moments: whether they happen and how often.
	 * FUNCTION: Every setting with section = rareSection is listed under this heading in RuneLite's settings.
	 * WHY: Sections fold the long list of settings into groups, so you can find a skill's switches quickly.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	@ConfigSection(
		name = "Rare moments",
		description = "Golden and rarer items now and then; a log of them, with achievements",
		position = 22
	)
	String rareSection = "rare";

	/**
	 * WHAT: The settings section for General: piles, item pops, effect amount, ground rings, level-ups and the panel.
	 * FUNCTION: Every setting with section = generalSection is listed under this heading in RuneLite's settings.
	 * WHY: Sections fold the long list of settings into groups, so you can find a skill's switches quickly.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	@ConfigSection(name = "General", description = "Shared options", position = 23)
	String generalSection = "general";

	/**
	 * WHAT: The settings section for Just for fun: extras that are off until you turn them on, such as the imp.
	 * FUNCTION: Every setting with section = funSection is listed under this heading in RuneLite's settings.
	 * WHY: Sections fold the long list of settings into groups, so you can find a skill's switches quickly.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	@ConfigSection(name = "Just for fun", description = "Extras that are off by default", position = 24)
	String funSection = "fun";

	/**
	 * WHAT: The master switch: turns every effect on or off at once.
	 * FUNCTION: RuneLite calls this to read what you picked. return true; is the default for anyone who
	 * never changed it.
	 * WHY: A quick way to stop everything, for a boss fight or a screenshot, without losing your other choices.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice
	 * THROWS: Nothing.
	 */
	@ConfigItem(
		keyName = "enabled",
		name = "Effects on",
		description = "Turn every effect on or off at once",
		position = 0
	)
	default boolean enabled()
	{
		return true;
	}

	/** The HD look: painted items, containers for your piles and richer effects. */
	@ConfigItem(
		keyName = "hdLook",
		name = "HD look",
		description = "Painted items, containers for your piles and richer effects. Off brings back the original look",
		position = 0
	)
	default boolean hdLook()
	{
		return true;
	}

	/**
	 * WHAT: Logs arc off the tree and stack up on a crisscross pile beside it as you chop.
	 * FUNCTION: RuneLite calls this to read what you picked. return true; is the default for anyone who
	 * never changed it.
	 * WHY: The pile is the heart of Woodcutting here: you can see your haul grow.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice
	 * THROWS: Nothing.
	 */
	@ConfigItem(
		keyName = "logPile",
		name = "Log pile",
		description = "Logs pile up beside you as you chop",
		section = woodcuttingSection,
		position = 1
	)
	default boolean logPile()
	{
		return true;
	}

	/**
	 * WHAT: Wood chips fly off the trunk where your axe bites, and a few leaves fall from the canopy.
	 * FUNCTION: RuneLite calls this to read what you picked. return true; is the default for anyone who
	 * never changed it.
	 * WHY: Each swing feels like it hits something.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice
	 * THROWS: Nothing.
	 */
	@ConfigItem(
		keyName = "woodChips",
		name = "Wood chips",
		description = "Chips fly off the tree as you chop",
		section = woodcuttingSection,
		position = 2
	)
	default boolean woodChips()
	{
		return true;
	}

	/**
	 * WHAT: The most items any pile holds, from 1 to 10. It covers every pile: logs, fish, ore, harvests
	 * and made items.
	 * FUNCTION: RuneLite calls this to read what you picked. return PileSize.MEDIUM; is the default for anyone who
	 * never changed it.
	 * WHY: Issue #10: it changes every pile, not just log piles, so it lives under General and offers every size.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice
	 * THROWS: Nothing.
	 */
	@ConfigItem(
		keyName = "pileSize",
		name = "Pile size",
		description = "The most items a pile holds, for every pile: logs, fish, ore, harvests and made items",
		section = generalSection,
		position = 12
	)
	default PileSize pileSize()
	{
		return PileSize.MEDIUM;
	}

	/**
	 * WHAT: Your catches leap out of the fishing spot into a crate of ice beside you that fills up, or into a basket
	 * in the original look.
	 * FUNCTION: RuneLite calls this to read what you picked. return true; is the default for anyone who
	 * never changed it.
	 * WHY: Fishing has very little to look at otherwise; a filling basket makes each catch count.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice
	 * THROWS: Nothing.
	 */
	@ConfigItem(
		keyName = "catchBasket",
		name = "Catch basket",
		description = "Your catches fly into a crate of ice beside you, or a basket in the original look",
		section = fishingSection,
		position = 4
	)
	default boolean catchBasket()
	{
		return true;
	}

	/**
	 * WHAT: Droplets fly up and rings spread on the water when you catch something.
	 * FUNCTION: RuneLite calls this to read what you picked. return true; is the default for anyone who
	 * never changed it.
	 * WHY: A catch should make a splash.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice
	 * THROWS: Nothing.
	 */
	@ConfigItem(
		keyName = "splashes",
		name = "Splashes",
		description = "Droplets fly up from the water when you catch something",
		section = fishingSection,
		position = 5
	)
	default boolean splashes()
	{
		return true;
	}

	/**
	 * WHAT: Ore breaks off the rock face and bounces onto a heap beside it.
	 * FUNCTION: RuneLite calls this to read what you picked. return true; is the default for anyone who
	 * never changed it.
	 * WHY: Mining gets a pile of its own, so you can see what you've mined.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice
	 * THROWS: Nothing.
	 */
	@ConfigItem(
		keyName = "oreChunks",
		name = "Ore chunks",
		description = "Ore bounces out of the rock and lands beside you",
		section = miningSection,
		position = 6
	)
	default boolean oreChunks()
	{
		return true;
	}

	/**
	 * WHAT: Dust, sparks and stone chips fly from the rock face on each swing.
	 * FUNCTION: RuneLite calls this to read what you picked. return true; is the default for anyone who
	 * never changed it.
	 * WHY: Each pickaxe hit feels solid.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice
	 * THROWS: Nothing.
	 */
	@ConfigItem(
		keyName = "dustSparks",
		name = "Dust and sparks",
		description = "Dust and sparks while you mine",
		section = miningSection,
		position = 7
	)
	default boolean dustSparks()
	{
		return true;
	}

	/**
	 * WHAT: Bars slide out of the furnace and smithed items appear on the anvil red-hot, then cool down.
	 * FUNCTION: RuneLite calls this to read what you picked. return true; is the default for anyone who
	 * never changed it.
	 * WHY: Glowing metal is the most satisfying part of smithing to watch.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice
	 * THROWS: Nothing.
	 */
	@ConfigItem(
		keyName = "hotMetal",
		name = "Hot metal",
		description = "Bars and smithed items appear red-hot and cool down",
		section = metalSection,
		position = 8
	)
	default boolean hotMetal()
	{
		return true;
	}

	/**
	 * WHAT: Sparks fly at the anvil and embers rise at the furnace.
	 * FUNCTION: RuneLite calls this to read what you picked. return true; is the default for anyone who
	 * never changed it.
	 * WHY: The forge should feel hot and busy.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice
	 * THROWS: Nothing.
	 */
	@ConfigItem(
		keyName = "forgeSparks",
		name = "Sparks and embers",
		description = "Sparks at the anvil, embers at the furnace",
		section = metalSection,
		position = 9
	)
	default boolean forgeSparks()
	{
		return true;
	}

	/**
	 * WHAT: Each finished bow, arrow or shaft appears in front of you for a moment.
	 * FUNCTION: RuneLite calls this to read what you picked. return true; is the default for anyone who
	 * never changed it.
	 * WHY: You see what you made instead of it just appearing in your pack.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice
	 * THROWS: Nothing.
	 */
	@ConfigItem(
		keyName = "fletchedItem",
		name = "Finished item",
		description = "Each finished item appears in front of you for a moment",
		section = fletchingSection,
		position = 10
	)
	default boolean fletchedItem()
	{
		return true;
	}

	/**
	 * WHAT: Curls of wood drift down while you fletch.
	 * FUNCTION: RuneLite calls this to read what you picked. return true; is the default for anyone who
	 * never changed it.
	 * WHY: A small touch that makes fletching feel like carving.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice
	 * THROWS: Nothing.
	 */
	@ConfigItem(
		keyName = "shavings",
		name = "Shavings",
		description = "Wood shavings drift down as you fletch",
		section = fletchingSection,
		position = 11
	)
	default boolean shavings()
	{
		return true;
	}

	/**
	 * WHAT: Each time you get something, its icon rises with how many you got, such as "+15 Arrow shaft".
	 * FUNCTION: RuneLite calls this to read what you picked. return true; is the default for anyone who
	 * never changed it.
	 * WHY: A quick, readable count of what just arrived, right where it happened.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice
	 * THROWS: Nothing.
	 */
	@ConfigItem(
		keyName = "itemPops",
		name = "Item pops",
		description = "The item rises with how many you got, e.g. \"+15\", each time you get some",
		section = generalSection,
		position = 17
	)
	default boolean itemPops()
	{
		return true;
	}

	/** The skills that show no item pops. Kept as the ones that are off, so new skills start with theirs on. */
	@ConfigItem(
		keyName = "hiddenPops",
		name = "Hide pops for",
		description = "Skills that show no item pops. Ctrl-click to choose more than one",
		section = generalSection,
		position = 26
	)
	default Set<Activity> hiddenPops()
	{
		return Collections.emptySet();
	}

	/** Whether effects hold back while you fight. */
	@ConfigItem(
		keyName = "quietInCombat",
		name = "Quiet in combat",
		description = "No skill effects in a fight, such as when you alch or bury bones. Minigame hand-ins still show",
		section = generalSection,
		position = 27
	)
	default boolean quietInCombat()
	{
		return false;
	}

	/**
	 * WHAT: How many particles each effect makes: Subtle, Normal or Lots.
	 * FUNCTION: RuneLite calls this to read what you picked. return Amount.NORMAL; is the default for anyone who
	 * never changed it.
	 * WHY: Lets people dial effects up or down for taste or for a slower computer.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice
	 * THROWS: Nothing.
	 */
	@ConfigItem(
		keyName = "amount",
		name = "Effect amount",
		description = "How many particles each effect makes",
		section = generalSection,
		position = 18
	)
	default Amount amount()
	{
		return Amount.NORMAL;
	}

	/**
	 * WHAT: When piles disappear: when you walk away, when you open a bank, or only at logout. They always clear
	 * when you leave the area.
	 * FUNCTION: RuneLite calls this to read what you picked. return ClearWhen.WALK_AWAY; is the default for anyone
	 * who never changed it.
	 * WHY: Some like piles to tidy up as they move on; others like to build a big collection.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice
	 * THROWS: Nothing.
	 */
	@ConfigItem(
		keyName = "clearWhen",
		name = "Clear piles when",
		description = "When piles beside you disappear. They always clear when you leave the area.",
		section = generalSection,
		position = 14
	)
	default ClearWhen clearWhen()
	{
		return ClearWhen.WALK_AWAY;
	}

	/**
	 * WHAT: Fletched, crafted, cooked, Herblore, smithed and smelted items land on a pile (by the anvil, the furnace
	 * or you) instead of flying into your pack. Off by default.
	 * FUNCTION: RuneLite calls this to read what you picked. return false; is the default for anyone who
	 * never changed it.
	 * WHY: Issue #8 asked for made items to pile up like gathered ones.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice
	 * THROWS: Nothing.
	 */
	@ConfigItem(
		keyName = "productionPiles",
		name = "Piles for made items",
		description = "Fletched, crafted, cooked, Herblore, smithed and smelted items land on a pile beside you (or the anvil or furnace) instead of flying into your pack",
		section = generalSection,
		position = 13
	)
	default boolean productionPiles()
	{
		return false;
	}

	/**
	 * WHAT: How long an untouched pile stays before it shrinks away: never, 1, 5 or 10 minutes.
	 * FUNCTION: RuneLite calls this to read what you picked. return PileFade.NEVER; is the default for anyone who
	 * never changed it.
	 * WHY: Tidies up piles you left behind without walking far.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice
	 * THROWS: Nothing.
	 */
	@ConfigItem(
		keyName = "pileFade",
		name = "Piles fade after",
		description = "A pile you haven't added to for this long shrinks away",
		section = generalSection,
		position = 15
	)
	default PileFade pileFade()
	{
		return PileFade.NEVER;
	}

	/**
	 * WHAT: Hover a pile to see how many items are on it, such as "23 Yew logs".
	 * FUNCTION: RuneLite calls this to read what you picked. return true; is the default for anyone who
	 * never changed it.
	 * WHY: You can check your haul at a glance without counting.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice
	 * THROWS: Nothing.
	 */
	@ConfigItem(
		keyName = "pileHover",
		name = "Pile count on hover",
		description = "Hover a pile to see how many items are on it",
		section = generalSection,
		position = 16
	)
	default boolean pileHover()
	{
		return true;
	}

	/**
	 * WHAT: Adds golden light, sparkles and your new level on top of the game's own fireworks when you level up. It
	 * never replaces them. Off by default.
	 * FUNCTION: RuneLite calls this to read what you picked. return false; is the default for anyone who
	 * never changed it.
	 * WHY: A level is worth celebrating, but some people like the classic fireworks just as they are.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice
	 * THROWS: Nothing.
	 */
	@ConfigItem(
		keyName = "levelUpMoments",
		name = "Level-up moments",
		description = "Adds golden light, sparkles and your new level on top of the game's own fireworks when you level up. Never replaces them.",
		section = generalSection,
		position = 19
	)
	default boolean levelUpMoments()
	{
		return false;
	}

	/**
	 * WHAT: Shows the Immersive Skilling panel in RuneLite's sidebar.
	 * FUNCTION: RuneLite calls this to read what you picked. return true; is the default for anyone who
	 * never changed it.
	 * WHY: The panel is the easiest way to change things, but some people like a tidy sidebar.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice
	 * THROWS: Nothing.
	 */
	@ConfigItem(
		keyName = "showPanel",
		name = "Sidebar panel",
		description = "Show the Immersive Skilling panel in the sidebar",
		section = generalSection,
		position = 20
	)
	default boolean showPanel()
	{
		return true;
	}

	/**
	 * WHAT: Each log arcs from you onto the fire, brazier or campfire.
	 * FUNCTION: RuneLite calls this to read what you picked. return true; is the default for anyone who
	 * never changed it.
	 * WHY: You see what you're burning go in.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice
	 * THROWS: Nothing.
	 */
	@ConfigItem(
		keyName = "tossedLog",
		name = "Log into the fire",
		description = "Each log arcs from you onto the fire",
		section = firemakingSection,
		position = 16
	)
	default boolean tossedLog()
	{
		return true;
	}

	/**
	 * WHAT: Embers rise from the fire each time a log goes in.
	 * FUNCTION: RuneLite calls this to read what you picked. return true; is the default for anyone who
	 * never changed it.
	 * WHY: The fire flares up as you feed it.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice
	 * THROWS: Nothing.
	 */
	@ConfigItem(
		keyName = "fireEmbers",
		name = "Embers",
		description = "Embers and sparks rise as the log catches",
		section = firemakingSection,
		position = 17
	)
	default boolean fireEmbers()
	{
		return true;
	}

	/**
	 * WHAT: Your new runes burst up out of the altar and scatter.
	 * FUNCTION: RuneLite calls this to read what you picked. return true; is the default for anyone who
	 * never changed it.
	 * WHY: Crafting a big stack of runes should look like magic.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice
	 * THROWS: Nothing.
	 */
	@ConfigItem(
		keyName = "runeBurst",
		name = "Rune burst",
		description = "Your new runes burst up out of the altar",
		section = runecraftSection,
		position = 18
	)
	default boolean runeBurst()
	{
		return true;
	}

	/**
	 * WHAT: Glints sparkle around the runes as they appear.
	 * FUNCTION: RuneLite calls this to read what you picked. return true; is the default for anyone who
	 * never changed it.
	 * WHY: Extra sparkle for the burst.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice
	 * THROWS: Nothing.
	 */
	@ConfigItem(
		keyName = "runeGlints",
		name = "Glints",
		description = "Glints sparkle around the altar",
		section = runecraftSection,
		position = 19
	)
	default boolean runeGlints()
	{
		return true;
	}

	/**
	 * WHAT: What you steal flies from the pocket or stall to you.
	 * FUNCTION: RuneLite calls this to read what you picked. return true; is the default for anyone who
	 * never changed it.
	 * WHY: Thieving feels like taking something.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice
	 * THROWS: Nothing.
	 */
	@ConfigItem(
		keyName = "lootFlight",
		name = "Loot flight",
		description = "What you steal flies from the stall or pocket to you",
		section = thievingSection,
		position = 20
	)
	default boolean lootFlight()
	{
		return true;
	}

	/**
	 * WHAT: Glints sparkle on your loot as it flies.
	 * FUNCTION: RuneLite calls this to read what you picked. return true; is the default for anyone who
	 * never changed it.
	 * WHY: A little shine for the payoff.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice
	 * THROWS: Nothing.
	 */
	@ConfigItem(
		keyName = "lootGlints",
		name = "Glints",
		description = "Glints sparkle as the loot reaches you",
		section = thievingSection,
		position = 21
	)
	default boolean lootGlints()
	{
		return true;
	}

	/**
	 * WHAT: The finished potion or clean herb appears in front of you.
	 * FUNCTION: RuneLite calls this to read what you picked. return true; is the default for anyone who
	 * never changed it.
	 * WHY: You see what you made.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice
	 * THROWS: Nothing.
	 */
	@ConfigItem(
		keyName = "herbItem",
		name = "Finished item",
		description = "The potion or clean herb appears in front of you for a moment",
		section = herbloreSection,
		position = 22
	)
	default boolean herbItem()
	{
		return true;
	}

	/**
	 * WHAT: Potions bubble and glow; herbs shed a few leaves.
	 * FUNCTION: RuneLite calls this to read what you picked. return true; is the default for anyone who
	 * never changed it.
	 * WHY: Brewing looks like brewing.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice
	 * THROWS: Nothing.
	 */
	@ConfigItem(
		keyName = "bubbles",
		name = "Bubbles and leaves",
		description = "Potions bubble; cleaned herbs shed a few leaves",
		section = herbloreSection,
		position = 23
	)
	default boolean bubbles()
	{
		return true;
	}

	/**
	 * WHAT: What you make rises in front of you.
	 * FUNCTION: RuneLite calls this to read what you picked. return true; is the default for anyone who
	 * never changed it.
	 * WHY: You see each gem, bowl or piece of leatherwork you make.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice
	 * THROWS: Nothing.
	 */
	@ConfigItem(
		keyName = "craftedItem",
		name = "Finished item",
		description = "Each finished item appears in front of you for a moment",
		section = craftingSection,
		position = 24
	)
	default boolean craftedItem()
	{
		return true;
	}

	/**
	 * WHAT: Gems and jewellery glint; leather and pottery give a puff of dust.
	 * FUNCTION: RuneLite calls this to read what you picked. return true; is the default for anyone who
	 * never changed it.
	 * WHY: Each material gets its own feel.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice
	 * THROWS: Nothing.
	 */
	@ConfigItem(
		keyName = "craftGlints",
		name = "Glints and dust",
		description = "Gems and jewellery glint; everything else gives a puff of dust",
		section = craftingSection,
		position = 25
	)
	default boolean craftGlints()
	{
		return true;
	}

	/**
	 * WHAT: Each bone arcs onto the altar, or sinks into the ground when you bury it.
	 * FUNCTION: RuneLite calls this to read what you picked. return true; is the default for anyone who
	 * never changed it.
	 * WHY: You see each offering go.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice
	 * THROWS: Nothing.
	 */
	@ConfigItem(
		keyName = "offeredBone",
		name = "Bone offering",
		description = "The bone flies onto the altar, or sinks into the ground when you bury it",
		section = prayerSection,
		position = 26
	)
	default boolean offeredBone()
	{
		return true;
	}

	/**
	 * WHAT: Soft light rises from the altar or the ground.
	 * FUNCTION: RuneLite calls this to read what you picked. return true; is the default for anyone who
	 * never changed it.
	 * WHY: Prayer should feel a little holy.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice
	 * THROWS: Nothing.
	 */
	@ConfigItem(
		keyName = "prayerLight",
		name = "Rising light",
		description = "Soft motes of light rise from the altar or the ground",
		section = prayerSection,
		position = 27
	)
	default boolean prayerLight()
	{
		return true;
	}

	/**
	 * WHAT: The item vanishes above you in a green flash when you alch.
	 * FUNCTION: RuneLite calls this to read what you picked. return true; is the default for anyone who
	 * never changed it.
	 * WHY: High alching is fast and repetitive; a flash makes each cast feel real.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice
	 * THROWS: Nothing.
	 */
	@ConfigItem(
		keyName = "alchFlash",
		name = "Green flash",
		description = "The item vanishes above you in a green flash",
		section = magicSection,
		position = 28
	)
	default boolean alchFlash()
	{
		return true;
	}

	/**
	 * WHAT: Coins burst out around you after an alch.
	 * FUNCTION: RuneLite calls this to read what you picked. return true; is the default for anyone who
	 * never changed it.
	 * WHY: The payoff of alching, made visible.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice
	 * THROWS: Nothing.
	 */
	@ConfigItem(
		keyName = "alchCoins",
		name = "Coin shower",
		description = "Coins burst out and fall around you",
		section = magicSection,
		position = 29
	)
	default boolean alchCoins()
	{
		return true;
	}

	/**
	 * WHAT: Your harvest pops out of the patch onto a pile beside it.
	 * FUNCTION: RuneLite calls this to read what you picked. return true; is the default for anyone who
	 * never changed it.
	 * WHY: Farm runs get a pile, like the other gathering skills.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice
	 * THROWS: Nothing.
	 */
	@ConfigItem(
		keyName = "harvestPile",
		name = "Harvest pile",
		description = "Your harvest pops out of the patch onto a pile beside you",
		section = farmingSection,
		position = 30
	)
	default boolean harvestPile()
	{
		return true;
	}

	/**
	 * WHAT: Clumps of soil fly up as you harvest.
	 * FUNCTION: RuneLite calls this to read what you picked. return true; is the default for anyone who
	 * never changed it.
	 * WHY: Pulling crops out of the ground should be a bit messy.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice
	 * THROWS: Nothing.
	 */
	@ConfigItem(
		keyName = "soilPuffs",
		name = "Soil",
		description = "Clumps of soil fly up as you harvest",
		section = farmingSection,
		position = 31
	)
	default boolean soilPuffs()
	{
		return true;
	}

	/**
	 * WHAT: Your catch flies from the trap or net to you.
	 * FUNCTION: RuneLite calls this to read what you picked. return true; is the default for anyone who
	 * never changed it.
	 * WHY: You see what you caught.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice
	 * THROWS: Nothing.
	 */
	@ConfigItem(
		keyName = "huntCatch",
		name = "Catch flight",
		description = "Your catch flies from the trap or net to you",
		section = hunterSection,
		position = 32
	)
	default boolean huntCatch()
	{
		return true;
	}

	/**
	 * WHAT: A puff where the catch came from.
	 * FUNCTION: RuneLite calls this to read what you picked. return true; is the default for anyone who
	 * never changed it.
	 * WHY: Marks where the trap was sprung.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice
	 * THROWS: Nothing.
	 */
	@ConfigItem(
		keyName = "huntPuffs",
		name = "Puffs",
		description = "A puff of dust where the catch came from",
		section = hunterSection,
		position = 33
	)
	default boolean huntPuffs()
	{
		return true;
	}

	/**
	 * WHAT: A puff of dust where you land after each Agility obstacle.
	 * FUNCTION: RuneLite calls this to read what you picked. return true; is the default for anyone who
	 * never changed it.
	 * WHY: Landings feel like landings.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice
	 * THROWS: Nothing.
	 */
	@ConfigItem(
		keyName = "landingDust",
		name = "Landing dust",
		description = "A puff of dust where you land after each obstacle",
		section = agilitySection,
		position = 34
	)
	default boolean landingDust()
	{
		return true;
	}

	/**
	 * WHAT: The XP from each obstacle rises over you.
	 * FUNCTION: RuneLite calls this to read what you picked. return true; is the default for anyone who
	 * never changed it.
	 * WHY: Agility gives no items, so this is its pop.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice
	 * THROWS: Nothing.
	 */
	@ConfigItem(
		keyName = "agilityPops",
		name = "XP pops",
		description = "The XP for each obstacle rises over you, e.g. \"+46 Agility XP\"",
		section = agilitySection,
		position = 35
	)
	default boolean agilityPops()
	{
		return true;
	}

	/**
	 * WHAT: The plank flies from you to what you build.
	 * FUNCTION: RuneLite calls this to read what you picked. return true; is the default for anyone who
	 * never changed it.
	 * WHY: You see the material go into the build.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice
	 * THROWS: Nothing.
	 */
	@ConfigItem(
		keyName = "plankFlight",
		name = "Plank flight",
		description = "The plank flies from you to what you build",
		section = constructionSection,
		position = 36
	)
	default boolean plankFlight()
	{
		return true;
	}

	/**
	 * WHAT: A cloud of sawdust and hammer sparks as you build.
	 * FUNCTION: RuneLite calls this to read what you picked. return true; is the default for anyone who
	 * never changed it.
	 * WHY: Building should look like work.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice
	 * THROWS: Nothing.
	 */
	@ConfigItem(
		keyName = "buildDust",
		name = "Dust and sparks",
		description = "Sawdust and hammer sparks where you build",
		section = constructionSection,
		position = 37
	)
	default boolean buildDust()
	{
		return true;
	}

	/**
	 * WHAT: Salvage swings up from your hook onto a pile on deck, and sorted finds pop out of the salvaging station.
	 * FUNCTION: RuneLite calls this to read what you picked. return true; is the default for anyone who
	 * never changed it.
	 * WHY: Sailing's salvaging gets the same pile treatment as the gathering skills.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice
	 * THROWS: Nothing.
	 */
	@ConfigItem(
		keyName = "salvageHaul",
		name = "Salvage haul",
		description = "Salvage swings up from your hook onto a pile on deck; sorted finds pop out of the salvaging station",
		section = sailingSection,
		position = 38
	)
	default boolean salvageHaul()
	{
		return true;
	}

	/**
	 * WHAT: Spray flies up when salvage comes aboard and trawled fish come out of the net.
	 * FUNCTION: RuneLite calls this to read what you picked. return true; is the default for anyone who
	 * never changed it.
	 * WHY: Things coming out of the sea should be wet.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice
	 * THROWS: Nothing.
	 */
	@ConfigItem(
		keyName = "seaSpray",
		name = "Spray",
		description = "Water sprays up at your hook as the salvage comes up",
		section = sailingSection,
		position = 39
	)
	default boolean seaSpray()
	{
		return true;
	}

	/**
	 * WHAT: Courier crates swing from you onto the ledger table.
	 * FUNCTION: RuneLite calls this to read what you picked. return true; is the default for anyone who
	 * never changed it.
	 * WHY: You see each delivery handed over.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice
	 * THROWS: Nothing.
	 */
	@ConfigItem(
		keyName = "cargoFlight",
		name = "Cargo delivery",
		description = "Courier crates swing from you onto the ledger table",
		section = sailingSection,
		position = 40
	)
	default boolean cargoFlight()
	{
		return true;
	}

	/**
	 * WHAT: Minigame hand-ins: pay-dirt into the hopper, ore onto the Blast Furnace belt, fish into Tempoross crates,
	 * bars into the Giants' Foundry crucible, runes into the deposit pool and guardian stones to the Great Guardian.
	 * FUNCTION: RuneLite calls this to read what you picked. return true; is the default for anyone who
	 * never changed it.
	 * WHY: Minigames are where people spend hours, and hand-ins had nothing to see.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice
	 * THROWS: Nothing.
	 */
	@ConfigItem(
		keyName = "depositFlight",
		name = "Hand-ins",
		description = "Pay-dirt into the hopper, ore onto the Blast Furnace belt, fish into Tempoross crates, bars into the Giants' Foundry crucible, runes into the deposit pool and guardian stones to the Great Guardian",
		section = minigameSection,
		position = 41
	)
	default boolean depositFlight()
	{
		return true;
	}

	/**
	 * WHAT: Ore, coal, nuggets and gems fly up out of the Motherlode sack to you.
	 * FUNCTION: RuneLite calls this to read what you picked. return true; is the default for anyone who
	 * never changed it.
	 * WHY: Emptying the sack is the payoff of a Motherlode trip.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice
	 * THROWS: Nothing.
	 */
	@ConfigItem(
		keyName = "sackHaul",
		name = "Sack haul",
		description = "Ore and nuggets fly out of the Motherlode Mine sack to you",
		section = minigameSection,
		position = 42
	)
	default boolean sackHaul()
	{
		return true;
	}

	/**
	 * WHAT: Steam rises and the range or fire flares as your food cooks. Off by default.
	 * FUNCTION: RuneLite calls this to read what you picked. return false; is the default for anyone who
	 * never changed it.
	 * WHY: Off so it never doubles up with the Immersive Cooking plugin; turn it on if you don't use that.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice
	 * THROWS: Nothing.
	 */
	@ConfigItem(
		keyName = "cookSteam",
		name = "Steam and sizzle",
		description = "Steam rises and the range or fire flares as your food cooks",
		section = cookingSection,
		position = 43
	)
	default boolean cookSteam()
	{
		return false;
	}

	/**
	 * WHAT: The cooked food lifts off the range, steams for a moment and flies to you. Off by default.
	 * FUNCTION: RuneLite calls this to read what you picked. return false; is the default for anyone who
	 * never changed it.
	 * WHY: Off so it never doubles up with other cooking plugins.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice
	 * THROWS: Nothing.
	 */
	@ConfigItem(
		keyName = "cookedItem",
		name = "Cooked food",
		description = "The cooked food lifts off the range, steams for a moment and flies to you",
		section = cookingSection,
		position = 44
	)
	default boolean cookedItem()
	{
		return false;
	}

	/**
	 * WHAT: A puff of dark smoke when food burns. Off by default.
	 * FUNCTION: RuneLite calls this to read what you picked. return false; is the default for anyone who
	 * never changed it.
	 * WHY: Off so it never doubles up with other cooking plugins.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice
	 * THROWS: Nothing.
	 */
	@ConfigItem(
		keyName = "burntSmoke",
		name = "Burnt smoke",
		description = "A puff of dark smoke when food burns",
		section = cookingSection,
		position = 45
	)
	default boolean burntSmoke()
	{
		return false;
	}

	/**
	 * WHAT: Enchanting bolts and jewellery flashes in the gem's colour.
	 * FUNCTION: RuneLite calls this to read what you picked. return true; is the default for anyone who
	 * never changed it.
	 * WHY: A ruby bolt should flash red, a sapphire ring blue.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice
	 * THROWS: Nothing.
	 */
	@ConfigItem(
		keyName = "enchantGlow",
		name = "Enchanting",
		description = "Bolts and jewellery change in a flash of their gem's colour",
		section = magicSection,
		position = 48
	)
	default boolean enchantGlow()
	{
		return true;
	}

	/**
	 * WHAT: Superheat melts the ore into a red-hot bar in front of you.
	 * FUNCTION: RuneLite calls this to read what you picked. return true; is the default for anyone who
	 * never changed it.
	 * WHY: The spell should look like it's melting something.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice
	 * THROWS: Nothing.
	 */
	@ConfigItem(
		keyName = "superheatMelt",
		name = "Superheat",
		description = "The ore melts in a burst of embers into a red-hot bar that cools",
		section = magicSection,
		position = 49
	)
	default boolean superheatMelt()
	{
		return true;
	}

	/**
	 * WHAT: Plank Make turns logs into a plank with a puff of shavings.
	 * FUNCTION: RuneLite calls this to read what you picked. return true; is the default for anyone who
	 * never changed it.
	 * WHY: You see the logs become a plank.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice
	 * THROWS: Nothing.
	 */
	@ConfigItem(
		keyName = "plankMake",
		name = "Plank Make",
		description = "The logs turn into a plank with a puff of shavings",
		section = magicSection,
		position = 50
	)
	default boolean plankMake()
	{
		return true;
	}

	/**
	 * WHAT: String Jewellery strings the amulet in a soft glow.
	 * FUNCTION: RuneLite calls this to read what you picked. return true; is the default for anyone who
	 * never changed it.
	 * WHY: A gentle effect for a gentle spell.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice
	 * THROWS: Nothing.
	 */
	@ConfigItem(
		keyName = "stringJewellery",
		name = "String Jewellery",
		description = "The amulet is strung in a soft glow of light",
		section = magicSection,
		position = 51
	)
	default boolean stringJewellery()
	{
		return true;
	}

	/**
	 * WHAT: When the tree falls, its stump puffs dust while leaves rain down.
	 * FUNCTION: RuneLite calls this to read what you picked. return true; is the default for anyone who
	 * never changed it.
	 * WHY: A tree running out is a moment; it shouldn't just blink into a stump.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice
	 * THROWS: Nothing.
	 */
	@ConfigItem(
		keyName = "treeFall",
		name = "Tree falls",
		description = "When your tree is cut down, the stump puffs dust and leaves rain down",
		section = woodcuttingSection,
		position = 52
	)
	default boolean treeFall()
	{
		return true;
	}

	/**
	 * WHAT: When the rock runs out, it crumbles into stones and dust.
	 * FUNCTION: RuneLite calls this to read what you picked. return true; is the default for anyone who
	 * never changed it.
	 * WHY: Same idea as the falling tree, for rocks.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice
	 * THROWS: Nothing.
	 */
	@ConfigItem(
		keyName = "rockCrumble",
		name = "Rock crumbles",
		description = "When your rock runs out, it crumbles into stones and dust",
		section = miningSection,
		position = 53
	)
	default boolean rockCrumble()
	{
		return true;
	}

	/**
	 * WHAT: In Giants' Foundry the trip hammer, grindstone and polishing wheel throw sparks or glints as you
	 * work the sword.
	 * FUNCTION: RuneLite calls this to read what you picked. return true; is the default for anyone who
	 * never changed it.
	 * WHY: Working the sword gives XP every few ticks with no item, so without this nothing would show.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice
	 * THROWS: Nothing.
	 */
	@ConfigItem(
		keyName = "foundryWork",
		name = "Giants' Foundry",
		description = "Sparks fly at the trip hammer and grindstone, and the polishing wheel glints, as you work the sword",
		section = minigameSection,
		position = 54
	)
	default boolean foundryWork()
	{
		return true;
	}

	/**
	 * WHAT: Now and then an item comes out golden, or rarer, with a flourish of light. It's just for fun, and nothing
	 * in the game changes.
	 * FUNCTION: RuneLite calls this to read what you picked. return true; is the default for anyone who
	 * never changed it.
	 * WHY: A tiny lottery that makes long grinds a bit more exciting.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice
	 * THROWS: Nothing.
	 */
	@ConfigItem(
		keyName = "rareMoments",
		name = "Rare moments",
		description = "Now and then an item comes out golden, or rarer, with a flourish of light. Just for fun.",
		section = rareSection,
		position = 46
	)
	default boolean rareMoments()
	{
		return true;
	}

	/**
	 * WHAT: How often a golden one comes: 1 in 128, 1 in 512 or 1 in 1,024. The other kinds follow it.
	 * FUNCTION: RuneLite calls this to read what you picked. return RareChance.ONE_IN_512; is the default for
	 * anyone who never changed it.
	 * WHY: Some want them often, some want them truly rare.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice
	 * THROWS: Nothing.
	 */
	@ConfigItem(
		keyName = "rareChance",
		name = "How rare",
		description = "The chance of a golden one for each item or action. The other kinds follow it",
		section = rareSection,
		position = 47
	)
	default RareChance rareChance()
	{
		return RareChance.ONE_IN_512;
	}

	/** The four other kinds of rare finds: silver, crystal, molten and celestial. */
	@ConfigItem(
		keyName = "moreRareFinds",
		name = "More rare finds",
		description = "Silver, crystal, molten and celestial finds too. Off leaves only golden ones",
		section = rareSection,
		position = 60
	)
	default boolean moreRareFinds()
	{
		return true;
	}

	/**
	 * WHAT: Rings that spread on the ground or water: splashes, landings, level-ups and rare moments.
	 * FUNCTION: RuneLite calls this to read what you picked. return true; is the default for anyone who
	 * never changed it.
	 * WHY: Issue #12: some people don't like the circles. With this off, every other effect still plays.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice
	 * THROWS: Nothing.
	 */
	@ConfigItem(
		keyName = "groundRings",
		name = "Ground rings",
		description = "Rings that spread on the ground or water: splashes, landings, level-ups and rare moments",
		section = generalSection,
		position = 21
	)
	default boolean groundRings()
	{
		return true;
	}

	/**
	 * WHAT: How big pops are, from 50% to 200% of the normal size.
	 * FUNCTION: RuneLite calls this to read what you picked. return POP_SCALE_NORMAL; (100%) is the default for
	 * anyone who never changed it. @Range keeps it between POP_SCALE_MIN and POP_SCALE_MAX.
	 * WHY: Issue #29: Normal was too big for some, and a slider gives more control than fixed steps.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice, in percent
	 * THROWS: Nothing.
	 */
	@Range(min = POP_SCALE_MIN, max = POP_SCALE_MAX)
	@Units(Units.PERCENT)
	@ConfigItem(
		keyName = "popScale",
		name = "Pop size",
		description = "How big pops are, from 50% to 200% of the normal size",
		section = generalSection,
		position = 22
	)
	default int popScale()
	{
		return POP_SCALE_NORMAL;
	}

	/**
	 * WHAT: Whether item pops show the item's icon.
	 * FUNCTION: RuneLite calls this to read what you picked. return true; is the default for anyone who
	 * never changed it.
	 * WHY: Issue #29: some want text-only pops.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice
	 * THROWS: Nothing.
	 */
	@ConfigItem(
		keyName = "popIcon",
		name = "Pop icon",
		description = "Item pops show the item's icon",
		section = generalSection,
		position = 24
	)
	default boolean popIcon()
	{
		return true;
	}

	/**
	 * WHAT: Whether item pops show their text, such as "+15 Oak logs".
	 * FUNCTION: RuneLite calls this to read what you picked. return true; is the default for anyone who never
	 * changed it. With Pop icon off too, item pops show nothing. Pops that never have an icon, like level-ups and
	 * Agility XP, always show their text.
	 * WHY: Issue #29: some want icon-only pops.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice
	 * THROWS: Nothing.
	 */
	@ConfigItem(
		keyName = "popText",
		name = "Pop text",
		description = "Item pops show how many you got and the name. Level-up and XP pops always show their text",
		section = generalSection,
		position = 25
	)
	default boolean popText()
	{
		return true;
	}

	/**
	 * WHAT: Where item pops rise: where the item lands, or over your head.
	 * FUNCTION: RuneLite calls this to read what you picked. return PopPlace.ITEM; is the default for anyone who
	 * never changed it.
	 * WHY: Issue #16: some prefer their pops in one place they're always looking at.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice
	 * THROWS: Nothing.
	 */
	@ConfigItem(
		keyName = "popPlace",
		name = "Pops appear",
		description = "Where item pops rise: where the item lands, or over your head",
		section = generalSection,
		position = 23
	)
	default PopPlace popPlace()
	{
		return PopPlace.ITEM;
	}

	/**
	 * WHAT: Ore flies into the furnace and bars onto the anvil before the item appears.
	 * FUNCTION: RuneLite calls this to read what you picked. return true; is the default for anyone who
	 * never changed it.
	 * WHY: Issue #13: some people only want the result and the sparks, without things flying out in front of them.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice
	 * THROWS: Nothing.
	 */
	@ConfigItem(
		keyName = "smithIngredients",
		name = "Ingredients fly in",
		description = "Ore flies into the furnace and bars onto the anvil before the item appears",
		section = metalSection,
		position = 55
	)
	default boolean smithIngredients()
	{
		return true;
	}

	/**
	 * WHAT: The logs or arrow parts fly out in front of you before the item appears.
	 * FUNCTION: RuneLite calls this to read what you picked. return true; is the default for anyone who
	 * never changed it.
	 * WHY: Issue #13: keep the shavings without logs flying in front of you.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice
	 * THROWS: Nothing.
	 */
	@ConfigItem(
		keyName = "fletchIngredients",
		name = "Ingredients fly in",
		description = "The logs or arrow parts fly out in front of you before the item appears",
		section = fletchingSection,
		position = 56
	)
	default boolean fletchIngredients()
	{
		return true;
	}

	/**
	 * WHAT: The herb, vial or secondary flies out in front of you before the potion appears.
	 * FUNCTION: RuneLite calls this to read what you picked. return true; is the default for anyone who
	 * never changed it.
	 * WHY: Issue #13: keep the bubbles without ingredients flying out.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice
	 * THROWS: Nothing.
	 */
	@ConfigItem(
		keyName = "herbIngredients",
		name = "Ingredients fly in",
		description = "The herb, vial or secondary flies out in front of you before the potion appears",
		section = herbloreSection,
		position = 57
	)
	default boolean herbIngredients()
	{
		return true;
	}

	/**
	 * WHAT: Shows the herb when you clean a grimy one. Turn it off to keep effects for potions only.
	 * FUNCTION: RuneLite calls this to read what you picked. return true; is the default for anyone who
	 * never changed it.
	 * WHY: Issue #15: during Slayer, a pile of cleaned herbs looked like loot on the ground and got clicked.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice
	 * THROWS: Nothing.
	 */
	@ConfigItem(
		keyName = "cleanedHerbs",
		name = "Cleaned herbs",
		description = "Show the herb when you clean a grimy one. Turn off to keep effects for potions only.",
		section = herbloreSection,
		position = 58
	)
	default boolean cleanedHerbs()
	{
		return true;
	}

	/**
	 * WHAT: The gem, leather or glass flies out in front of you before the item appears.
	 * FUNCTION: RuneLite calls this to read what you picked. return true; is the default for anyone who
	 * never changed it.
	 * WHY: Issue #13: keep the glints and dust without ingredients flying out.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice
	 * THROWS: Nothing.
	 */
	@ConfigItem(
		keyName = "craftIngredients",
		name = "Ingredients fly in",
		description = "The gem, leather or glass flies out in front of you before the item appears",
		section = craftingSection,
		position = 59
	)
	default boolean craftIngredients()
	{
		return true;
	}

	/**
	 * WHAT: When you walk away from a pile, an imp pops in, takes the pile and teleports off in a puff. Off by default.
	 * FUNCTION: RuneLite calls this to read what you picked. return false; is the default for anyone who
	 * never changed it.
	 * WHY: Issue #11: a cute send-off for your pile, for people who want it.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice
	 * THROWS: Nothing.
	 */
	@ConfigItem(
		keyName = "impCollector",
		name = "Imp collects piles",
		description = "When you walk away, an imp pops in, takes the pile and teleports off in a puff",
		section = funSection,
		position = 60
	)
	default boolean impCollector()
	{
		return false;
	}

	/**
	 * WHAT: The switch for the star sparkle: gold glints off the rock and motes rising from its top each time you mine
	 * a crashed star. It also controls the gentle sparkle that keeps going between swings.
	 * FUNCTION: RuneLite calls this whenever the plugin needs to know your choice. The "return true;" below is only the
	 * starting value for anyone who has never touched the setting, so it's on until you switch it off. The plugin
	 * checks it right before playing the effect, so flipping it takes effect straight away, with no restart.
	 * WHY: Mining a star is long and quiet. Stardust glittering off it makes every swing feel like it counts.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice (true = on)
	 * THROWS: Nothing.
	 */
	@ConfigItem(
		keyName = "starSparkle",
		name = "Star sparkle",
		description = "Golden glints and motes rise from the star as you mine it",
		section = starsSection,
		position = 61
	)
	default boolean starSparkle()
	{
		return true;
	}

	/**
	 * WHAT: The switch for the burst of stone and stardust when a star drops one size.
	 * FUNCTION: RuneLite calls this whenever the plugin needs to know your choice. The "return true;" below is only the
	 * starting value for anyone who has never touched the setting, so it's on until you switch it off. The plugin
	 * checks it right before playing the effect, so flipping it takes effect straight away, with no restart.
	 * WHY: Each size down is a milestone for everyone mining, but the game only swaps the model.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice (true = on)
	 * THROWS: Nothing.
	 */
	@ConfigItem(
		keyName = "starShrink",
		name = "Star shrinks",
		description = "A burst of stone and stardust when the star drops a size",
		section = starsSection,
		position = 62
	)
	default boolean starShrink()
	{
		return true;
	}

	/**
	 * WHAT: The switch for the big finish when a star is fully mined out: stone, dust, a shower of light and two rings
	 * on the ground. It only plays if you're still near the star when it goes.
	 * FUNCTION: RuneLite calls this whenever the plugin needs to know your choice. The "return true;" below is only the
	 * starting value for anyone who has never touched the setting, so it's on until you switch it off. The plugin
	 * checks it right before playing the effect, so flipping it takes effect straight away, with no restart.
	 * WHY: The end of a star is the end of a group effort and deserves a proper send-off.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice (true = on)
	 * THROWS: Nothing.
	 */
	@ConfigItem(
		keyName = "starCrumble",
		name = "Star crumbles",
		description = "The star breaks apart in a shower of light when it's mined out",
		section = starsSection,
		position = 63
	)
	default boolean starCrumble()
	{
		return true;
	}

	/**
	 * WHAT: The switch for the effects at Forestry events while you work them.
	 * FUNCTION: It covers six events:
	 * - anima glowing off Rising roots as you chop (and in between chops),
	 * - leaves snipped off a Tangled Entling,
	 * - pollen drifting off a Flowering bush,
	 * - bees buzzing round a beehive,
	 * - a fox trap snapping shut,
	 * - a ritual circle lighting up under you.
	 * The "return true;" below is only the starting value, so it's on until you switch it off. The plugin checks it
	 * right before each effect, so flipping it works straight away, with no restart.
	 * WHY: These events give XP with no item, so without this nothing would show while you work them.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice (true = on)
	 * THROWS: Nothing.
	 */
	@ConfigItem(
		keyName = "forestryEvents",
		name = "Event effects",
		description = "Anima at roots, leaves off entlings, pollen at bushes, bees at hives, fox traps snapping and ritual circles glowing",
		section = forestrySection,
		position = 64
	)
	default boolean forestryEvents()
	{
		return true;
	}

	/**
	 * WHAT: The switch for Forestry items flying to you and from you.
	 * FUNCTION: It covers two kinds of flight:
	 * - bark, mulch, pollen and pheasant eggs fly to you from where they came from;
	 * - mulch, pollen, eggs and logs fly from you to the sapling, a bush, the Freaky Forester, the leprechaun or a
	 *   beehive when you hand them in.
	 * With it off, the items still never land on your log pile; they just arrive quietly.
	 * The "return true;" below is only the starting value, so it's on until you switch it off. The plugin checks it
	 * right before each effect, so flipping it works straight away, with no restart.
	 * WHY: Without it, bark would land on your log pile next to the roots, and hand-ins would show nothing.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice (true = on)
	 * THROWS: Nothing.
	 */
	@ConfigItem(
		keyName = "forestryRewards",
		name = "Rewards and hand-ins",
		description = "Bark, mulch, pollen and eggs fly to you; mulch, pollen, eggs and logs fly to the sapling, bush, Freaky Forester, leprechaun or hive",
		section = forestrySection,
		position = 65
	)
	default boolean forestryRewards()
	{
		return true;
	}

	/**
	 * WHAT: The switch for the big Forestry moments: the saved sapling blooming, a pruned entling sparkling, and the
	 * rainbow shimmering when you step onto it.
	 * FUNCTION: RuneLite calls this whenever the plugin needs to know your choice. The "return true;" below is only the
	 * starting value for anyone who has never touched the setting, so it's on until you switch it off. The plugin
	 * checks it right before playing the effect, so flipping it takes effect straight away, with no restart.
	 * WHY: These are the payoffs of each event. They happen once, so they can be bigger than the effects you see
	 * on every action.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice (true = on)
	 * THROWS: Nothing.
	 */
	@ConfigItem(
		keyName = "forestryMoments",
		name = "Event moments",
		description = "The sapling blooms when saved, a pruned entling sparkles, and the rainbow shimmers when you step on it",
		section = forestrySection,
		position = 66
	)
	default boolean forestryMoments()
	{
		return true;
	}

	/**
	 * WHAT: The switch for Volcanic Mine: lava embers and sparks off the boulder as you mine it (and in between
	 * swings), and ore fragments flying from the boulder to you.
	 * FUNCTION: RuneLite calls this whenever the plugin needs to know your choice. The "return true;" below is only the
	 * starting value for anyone who has never touched the setting, so it's on until you switch it off. The plugin
	 * checks it right before playing the effect, so flipping it takes effect straight away, with no restart.
	 * WHY: The boulder often gives XP with no fragment, and without this a bag would replay your last fragment
	 * on every swing.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice (true = on)
	 * THROWS: Nothing.
	 */
	@ConfigItem(
		keyName = "volcanicMine",
		name = "Volcanic Mine",
		description = "Lava embers and sparks off the boulder; fragments fly from it to you",
		section = minigameSection,
		position = 67
	)
	default boolean volcanicMine()
	{
		return true;
	}

	/**
	 * WHAT: The switch for Zalcano, covering the whole cycle.
	 * FUNCTION: In order:
	 * 1. Tephra flies to you from the rock (with sparks between swings).
	 * 2. Refined tephra comes out of the furnace red-hot.
	 * 3. Imbued tephra flashes purple at the altar.
	 * 4. Thrown tephra bursts on Zalcano as it lands.
	 * The "return true;" below is only the starting value, so it's on until you switch it off. The plugin checks it
	 * right before each effect, so flipping it works straight away, with no restart.
	 * WHY: Each step of the cycle is a different kind of work, and now each one looks like it.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice (true = on)
	 * THROWS: Nothing.
	 */
	@ConfigItem(
		keyName = "zalcanoEffects",
		name = "Zalcano",
		description = "Tephra flies to you, comes out of the furnace red-hot, flashes purple at the altar and bursts on Zalcano",
		section = minigameSection,
		position = 68
	)
	default boolean zalcanoEffects()
	{
		return true;
	}

	/**
	 * WHAT: The switch for Mastering Mixology.
	 * FUNCTION: It covers each station in the lab:
	 * - paste flies out of the mill, and into the hopper when you hand it in;
	 * - an unfinished potion flies out of the mixing vessel;
	 * - a finished potion comes out of its machine: steam and crystal-blue glints at the retort, bubbles and green
	 *   motes at the agitator, steam and green glints at the alembic;
	 * - a finished potion flies onto the conveyor when you hand it in.
	 * The "return true;" below is only the starting value, so it's on until you switch it off. The plugin checks it
	 * right before each effect, so flipping it works straight away, with no restart.
	 * WHY: Without it, potions would play the plain Herblore effect, and the machines would show nothing of their own.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice (true = on)
	 * THROWS: Nothing.
	 */
	@ConfigItem(
		keyName = "mixologyEffects",
		name = "Mastering Mixology",
		description = "Paste, potions and machines: steam at the retort, bubbles at the agitator, glints at the alembic, and hand-ins to the hopper and conveyor",
		section = minigameSection,
		position = 69
	)
	default boolean mixologyEffects()
	{
		return true;
	}

	/**
	 * WHAT: The switch for Hallowed Sepulchre coffins: loot flies out of the coffin to you with a puff of old dust.
	 * FUNCTION: RuneLite calls this whenever the plugin needs to know your choice. The "return true;" below is only the
	 * starting value for anyone who has never touched the setting, so it's on until you switch it off. The plugin
	 * checks it right before playing the effect, so flipping it takes effect straight away, with no restart.
	 * WHY: Opening an ancient coffin should feel like it, and the loot otherwise just appeared in your pack.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice (true = on)
	 * THROWS: Nothing.
	 */
	@ConfigItem(
		keyName = "sepulchreLoot",
		name = "Sepulchre coffins",
		description = "Loot flies out of the coffin to you with a puff of dust",
		section = minigameSection,
		position = 70
	)
	default boolean sepulchreLoot()
	{
		return true;
	}

	/** The switch for the Tithe Farm. */
	@ConfigItem(
		keyName = "titheFarm",
		name = "Tithe Farm",
		description = "Soil, water, growing plants, and fruit that flies to you and into the sack",
		section = minigameSection,
		position = 71
	)
	default boolean titheFarm()
	{
		return true;
	}

	/** The switch for Hunters' Rumours. */
	@ConfigItem(
		keyName = "hunterRumours",
		name = "Hunters' Rumours",
		description = "A moment for the rare part you were sent for, and for the loot sack you get for it",
		section = minigameSection,
		position = 72
	)
	default boolean hunterRumours()
	{
		return true;
	}

	/**
	 * WHAT: The switch for bird nests: leaves shake down from the tree you're chopping and the nest lands with a burst
	 * of leaves and glints.
	 * FUNCTION: RuneLite calls this whenever the plugin needs to know your choice. The "return true;" below is only the
	 * starting value for anyone who has never touched the setting, so it's on until you switch it off. The plugin
	 * checks it right before playing the effect, so flipping it takes effect straight away, with no restart.
	 * WHY: Nests drop on the ground with only a sound, so they're easy to miss.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice (true = on)
	 * THROWS: Nothing.
	 */
	@ConfigItem(
		keyName = "birdNests",
		name = "Bird nests",
		description = "Leaves shower from the tree and the nest lands with a burst of leaves and glints",
		section = luckySection,
		position = 71
	)
	default boolean birdNests()
	{
		return true;
	}

	/**
	 * WHAT: The switch for clue finds: a gold flourish around you, and a pop with the clue's name, when a clue geode,
	 * bottle, nest or scroll box turns up while you skill.
	 * FUNCTION: RuneLite calls this whenever the plugin needs to know your choice. The "return true;" below is only the
	 * starting value for anyone who has never touched the setting, so it's on until you switch it off. The plugin
	 * checks it right before playing the effect, so flipping it takes effect straight away, with no restart.
	 * WHY: A clue is worth noticing in a long grind, not just another item landing on your ore pile.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice (true = on)
	 * THROWS: Nothing.
	 */
	@ConfigItem(
		keyName = "clueFinds",
		name = "Clue finds",
		description = "A gold flourish when a clue geode, bottle, nest or scroll box turns up while you skill",
		section = luckySection,
		position = 72
	)
	default boolean clueFinds()
	{
		return true;
	}

	/**
	 * WHAT: The switch for pet moments: a burst of rainbow and pink light around you, played twice like fireworks, with
	 * a "New pet!" pop. It works for every pet, from skilling or anywhere else.
	 * FUNCTION: RuneLite calls this whenever the plugin needs to know your choice. The "return true;" below is only the
	 * starting value for anyone who has never touched the setting, so it's on until you switch it off. The plugin
	 * checks it right before playing the effect, so flipping it takes effect straight away, with no restart.
	 * WHY: The game only tells you in chat, and a pet is the rarest thing it gives.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice (true = on)
	 * THROWS: Nothing.
	 */
	@ConfigItem(
		keyName = "petMoments",
		name = "Pet moments",
		description = "A burst of rainbow light around you when you get a pet, from skilling or anywhere else",
		section = luckySection,
		position = 73
	)
	default boolean petMoments()
	{
		return true;
	}

	/**
	 * WHAT: Hidden: the item id of the last thing Woodcutting gave you (a log). It never shows in the settings.
	 * FUNCTION: Hidden from the settings screen (hidden = true). The plugin saves an item id here itself; return
	 * -1; means nothing's been saved yet.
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
	 * FUNCTION: Hidden from the settings screen (hidden = true). The plugin saves an item id here itself; return
	 * -1; means nothing's been saved yet.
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
	 * FUNCTION: Hidden from the settings screen (hidden = true). The plugin saves an item id here itself; return
	 * -1; means nothing's been saved yet.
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
