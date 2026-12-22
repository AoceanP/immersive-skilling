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

import com.immersiveskilling.kit.props.FlightFeel;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * WHAT: How something behaves when it's thrown on a pile: a log thuds, a gem skips, a fish flaps.
 * FUNCTION: Each kind holds its flight: how much it bounces, how often, and how far it turns. of() picks the kind
 * from the skill and the item's name.
 * WHY: One arc for everything is what made the old piles look stiff. Weight and material are what the eye expects.
 * PRE: Not applicable.
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: Nothing.
 */
enum Stuff
{
	/** Logs, bark and roots. */
	WOOD(0.24, 1, 0.45, false),
	/** Ore, clay and coal. */
	ROCK(0.36, 2, 1.1, false),
	/** Fish, straight out of the water. */
	WATER(0.3, 2, 0, true),
	/** Bars, still hot. */
	HOT(0.22, 1, 0.35, false),
	/** Anything smithed. */
	METAL(0.24, 1, 0.35, false),
	/** Bows, arrows and other fletched things. */
	SHAVINGS(0.3, 2, 0.7, false),
	/** Food, steaming. */
	STEAM(0.22, 1, 0.4, false),
	/** Potions and other glass. */
	POTION(0.2, 1, 0.5, false),
	/** Gems and jewellery. */
	GEM(0.42, 3, 1.4, false),
	/** Anything pulled out of the ground. */
	SOIL(0.34, 2, 0.8, false),
	/** Wreckage from the sea. */
	SALVAGE(0.26, 1, 0.4, false),
	/** Leather and other soft things. */
	CLOTH(0.12, 1, 0.3, false);

	/** Gems, cut or not, and what's made with them. */
	static final Pattern GEM_NAME = Pattern.compile("(?i)\\b(uncut|sapphire|emerald|ruby|diamond|dragonstone|onyx"
		+ "|zenyte|opal|jade|topaz|amethyst|gem|ring|necklace|amulet|bracelet|tiara)\\b");
	/** Herbs and leafy plants. */
	static final Pattern HERB_NAME = Pattern.compile("(?i)\\b(grimy|guam|marrentill|tarromin|harralander|ranarr"
		+ "|toadflax|irit|avantoe|kwuarm|huasca|snapdragon|cadantine|lantadyme|dwarf|torstol|herb|leaf|leaves"
		+ "|weed|weeds|seaweed|woad|marigolds|rosemary|nasturtiums|limpwurt)\\b");
	/** Jewellery, which is mostly metal whatever stone is set in it. */
	static final Pattern JEWELLERY_NAME = Pattern.compile("(?i)\\b(ring|necklace|amulet|bracelet|tiara)\\b");
	/** Food that isn't fish or meat. */
	static final Pattern BAKED_NAME = Pattern.compile("(?i)\\b(pie|cake|bread|pizza|potato|corn|stew|curry|wine|jug|tea"
		+ "|batta|bowl|crunchies|egg|onions?|mushrooms?|kebab|ale|cheese|dough|base|spicy)\\b");
	/** The words for meat that never swam. */
	private static final String MEAT_WORDS = "\\b(meat|beef|chicken|rabbit|chompy|jubbly|spider|kebbit|larupia|graahk"
		+ "|kyatt|fox|antelope|boar)\\b";
	/** Meat, raw or cooked, that isn't fish. */
	static final Pattern MEAT_NAME = Pattern.compile("(?i)" + MEAT_WORDS);
	/** Things made of glass. */
	static final Pattern GLASS_NAME = Pattern.compile("(?i)\\b(vial|orb|glass|lantern|lens|fishbowl|flask|lamp)\\b");
	/** Things made of clay, fired or not. */
	static final Pattern POTTERY_NAME = Pattern.compile("(?i)\\b(pot|pie dish|bowl|cup)\\b");
	/** Things with a wooden shaft or frame. */
	static final Pattern WOODEN_NAME = Pattern.compile("(?i)\\b(staff|battlestaff|plank|stock|shaft|shafts)\\b");

	/** What a boat hauls up or carries. */
	static final Pattern SALVAGE_NAME = Pattern.compile("(?i)\\b(salvage|crate)\\b");

	/** What a word in an ingredient's name says it's made of. The first that fits counts. */
	private static final Map<Pattern, Matter> MADE_OF = new LinkedHashMap<>();

	static
	{
		MADE_OF.put(HERB_NAME, Matter.LEAF);
		MADE_OF.put(Pattern.compile("(?i)\\b(bars?|coins?)\\b"), Matter.METAL);
		MADE_OF.put(Pattern.compile("(?i)\\b(ore|coal|clay|essence|limestone|granite|sandstone)\\b"), Matter.ROCK);
		MADE_OF.put(Pattern.compile("(?i)\\b(logs?|planks?|stock|shafts?|shortbow|longbow|battlestaff)\\b"),
			Matter.WOOD);
		MADE_OF.put(Pattern.compile("(?i)\\b(leather|dragonhide|hide|cloth|wool|flax|string|silk)\\b"), Matter.CLOTH);
		MADE_OF.put(JEWELLERY_NAME, Matter.METAL);
		MADE_OF.put(GEM_NAME, Matter.GEM);
		MADE_OF.put(Pattern.compile("(?i)^raw (?!.*" + MEAT_WORDS + ")"), Matter.FISH);
	}

	/** How it flies. */
	final FlightFeel feel;

	/**
	 * WHAT: Makes a kind from its flight.
	 * FUNCTION: Hands the numbers to the kit.
	 * WHY: See the enum.
	 * PRE: As FlightFeel's constructor.
	 * POST: The kind is ready.
	 * RETURN: Nothing (a constructor).
	 * THROWS: As FlightFeel's constructor.
	 */
	Stuff(double bounceKeep, int bounces, double turns, boolean wriggles)
	{
		feel = new FlightFeel(bounceKeep, bounces, turns, wriggles);
	}

	/**
	 * WHAT: The kind an item is.
	 * FUNCTION: Goes by the skill, and by the name where one skill gives different things.
	 * WHY: Mining gives rocks and gems, and Crafting gives gems, glass, pottery and leather. Pottery lands as softly
	 * and dustily as leather does.
	 * PRE: activity isn't null; name may be.
	 * POST: Nothing changes.
	 * RETURN: the kind; never null
	 * THROWS: NullPointerException if activity is null.
	 */
	static Stuff of(Activity activity, String name)
	{
		switch (activity)
		{
			case WOODCUTTING:
				return is(HERB_NAME, name) ? CLOTH : WOOD;
			case FISHING:
				return is(HERB_NAME, name) ? CLOTH : WATER;
			case MINING:
				return is(GEM_NAME, name) ? GEM : ROCK;
			case SMELTING:
				return HOT;
			case SMITHING:
				return METAL;
			case FLETCHING:
				return SHAVINGS;
			case COOKING:
				return STEAM;
			case HERBLORE:
				return is(HERB_NAME, name) && !ImmersiveSkillingPlugin.isPotion(name) ? CLOTH : POTION;
			case CRAFTING:
				return is(GEM_NAME, name) ? GEM : is(GLASS_NAME, name) ? POTION : is(WOODEN_NAME, name) ? SHAVINGS
					: CLOTH;
			case FARMING:
				return SOIL;
			case SAILING:
				return SALVAGE;
			default:
				return CLOTH;
		}
	}

	/**
	 * WHAT: What an item is made of, for the HD look's paint.
	 * FUNCTION: As of(), but by what you see rather than how it lands. Meat keeps the game's own colours, jewellery is
	 * metal, and a butterfly named after a gem isn't one.
	 * WHY: A cooked shark lands like food and still looks like a fish.
	 * PRE: activity isn't null; name may be.
	 * POST: Nothing changes.
	 * RETURN: the material, or null when it could be anything and the name doesn't say; it then keeps the colours the
	 * game gave it
	 * THROWS: NullPointerException if activity is null.
	 */
	static Matter matterOf(Activity activity, String name)
	{
		switch (activity)
		{
			case COOKING:
				return is(BAKED_NAME, name) ? Matter.FRUIT : is(MEAT_NAME, name) ? null : Matter.FISH;
			case FARMING:
				return is(HERB_NAME, name) ? Matter.LEAF : Matter.FRUIT;
			case RUNECRAFT:
				return is(JEWELLERY_NAME, name) ? Matter.METAL : Matter.ROCK;
			case CONSTRUCTION:
			case FIREMAKING:
				return Matter.WOOD;
			case ALCHING:
				return Matter.METAL;
			case SAILING:
				return is(SALVAGE_NAME, name) ? Matter.WOOD : matterByName(name);
			case HUNTER:
				return is(GEM_NAME, name) ? null : matterByName(name);
			case THIEVING:
			case PRAYER:
			case SPELLCASTING:
				// These can be anything, so only the name can tell.
				return matterByName(name);
			default:
				break;
		}
		if (is(HERB_NAME, name) && !ImmersiveSkillingPlugin.isPotion(name))
		{
			return Matter.LEAF;
		}
		if (activity == Activity.CRAFTING && is(JEWELLERY_NAME, name))
		{
			return Matter.METAL;
		}
		if (activity == Activity.CRAFTING && is(POTTERY_NAME, name))
		{
			return Matter.FRUIT;
		}
		switch (of(activity, name))
		{
			case WOOD:
			case SHAVINGS:
				return Matter.WOOD;
			case ROCK:
				return Matter.ROCK;
			case WATER:
				return Matter.FISH;
			case HOT:
			case METAL:
				return Matter.METAL;
			case GEM:
				return Matter.GEM;
			case POTION:
				return Matter.FRUIT;
			default:
				return Matter.CLOTH;
		}
	}

	/**
	 * WHAT: What an ingredient is made of, by its name alone.
	 * FUNCTION: Goes through the words that give a material away.
	 * WHY: What goes into your work can be anything, whichever skill you're training.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the material, or null when the name doesn't say; it then keeps the game's own colours
	 * THROWS: Nothing.
	 */
	static Matter matterByName(String name)
	{
		for (Map.Entry<Pattern, Matter> each : MADE_OF.entrySet())
		{
			if (is(each.getKey(), name))
			{
				return each.getValue();
			}
		}
		return null;
	}

	/**
	 * WHAT: Whether a name has one of a pattern's words.
	 * FUNCTION: Looks for the pattern anywhere in it.
	 * WHY: Names may be missing while an item is still loading.
	 * PRE: pattern isn't null.
	 * POST: Nothing changes.
	 * RETURN: true if found; false for a null name
	 * THROWS: Nothing.
	 */
	static boolean is(Pattern pattern, String name)
	{
		return name != null && pattern.matcher(name).find();
	}
}
