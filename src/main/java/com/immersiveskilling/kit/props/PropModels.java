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
package com.immersiveskilling.kit.props;

import com.immersiveskilling.kit.core.Checks;
import com.immersiveskilling.kit.core.GameUnits;
import com.immersiveskilling.kit.core.HeatColor;
import java.util.HashMap;
import java.util.Map;
import net.runelite.api.Client;
import net.runelite.api.ItemComposition;
import net.runelite.api.Model;
import net.runelite.api.ModelData;
import net.runelite.api.NPCComposition;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * WHAT: Builds the 3D models props wear, from the game's own items and creatures, and keeps them.
 * FUNCTION: item() and npc() each look in the cache first. If the model isn't there they load the game's copy, clone
 * it, change the clone's colours and size, light it, and keep the result.
 * WHY: Making a model is slow and the same few are used again and again (every log on a pile), so each is built
 * once. Working on a clone means the game's own copy is never changed.
 * PRE: Client thread, because the game's models may only be read there.
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: Nothing.
 */
public final class PropModels
{
	/** Logs at debug level only, as the Plugin Hub asks. */
	private static final Logger LOG = LoggerFactory.getLogger(PropModels.class);
	/** Steps from normal to red-hot. Each is its own model: eight looks smooth and keeps the cache small. */
	public static final int HEAT_STEPS = 8;
	/** The heatStep that asks item() for a gold model instead of a hot one, for a rare moment. */
	public static final int GOLD_STEP = -1;
	/** The heatStep for an item in its own colours. */
	public static final int NORMAL_STEP = 0;

	/** The game client, for the items, creatures and models. */
	private final Client client;
	/** Every model built so far, by what it was made from. */
	private final Map<String, Model> cache = new HashMap<>();

	/**
	 * WHAT: Makes a model builder with nothing cached.
	 * FUNCTION: Stores the client.
	 * WHY: Props makes one for itself.
	 * PRE: None.
	 * POST: The cache is empty.
	 * RETURN: Nothing (a constructor).
	 * THROWS: NullPointerException if client is null.
	 */
	public PropModels(Client client)
	{
		this.client = Checks.notNull(client, "client");
	}

	/**
	 * WHAT: An item's 3D model, optionally hot, gold or resized.
	 * FUNCTION: In order:
	 * 1. Hands back the cached copy for this item, scale and heat step, if there is one.
	 * 2. Loads the item's model, clones it and puts on the item's colour swaps (recolour()), which is how one model
	 *    becomes bronze or rune.
	 * 3. Turns every face gold or hot if asked (tintFaces()).
	 * 4. Resizes it, unless scale is GameUnits.NORMAL_SCALE, then lights it and keeps it.
	 * WHY: Every item prop wears one of these.
	 * PRE: Client thread. heatStep is NORMAL_STEP, 1 to HEAT_STEPS for hot, or GOLD_STEP for gold.
	 * POST: The model may be added to the cache.
	 * RETURN: the model, or null if the item has none or it couldn't be built
	 * THROWS: IllegalArgumentException if scale is below 1 or heatStep is outside GOLD_STEP to HEAT_STEPS. Errors
	 * while building are logged with the item's id and give null.
	 */
	public Model item(int itemId, int scale, int heatStep)
	{
		// Checked before the try, so a bad argument is reported as a bug instead of quietly giving no model.
		Checks.atLeast(scale, 1, "scale");
		Checks.inRange(heatStep, GOLD_STEP, HEAT_STEPS, "heatStep");
		try
		{
			String key = itemId + ":" + scale + ":" + heatStep;
			Model cached = cache.get(key);
			if (cached != null)
			{
				return cached;
			}
			ItemComposition item = client.getItemDefinition(itemId);
			if (item == null || item.getInventoryModel() <= 0)
			{
				return null;
			}
			ModelData data = client.loadModelData(item.getInventoryModel());
			if (data == null)
			{
				return null;
			}
			data = data.shallowCopy().cloneVertices().cloneColors();
			recolour(data, item.getColorToReplace(), item.getColorToReplaceWith());
			tintFaces(data, heatStep);
			if (scale != GameUnits.NORMAL_SCALE)
			{
				data.scale(scale, scale, scale);
			}
			return keep(key, data.light());
		}
		catch (RuntimeException e)
		{
			// Model data that can't be read means no prop, never a crash.
			LOG.debug("Could not build the model for item {} (scale {}, heat step {})", itemId, scale, heatStep, e);
			return null;
		}
	}

	/**
	 * WHAT: A creature's 3D model, such as the imp that collects piles.
	 * FUNCTION: In order:
	 * 1. Hands back the cached copy, if there is one.
	 * 2. Loads each part a creature is made of and merges them, skipping any that won't load.
	 * 3. Puts on its colour swaps and its size, then lights it and keeps it.
	 * WHY: A creature is made of several parts and an item of one, so it needs its own loader.
	 * PRE: Client thread.
	 * POST: The model may be added to the cache.
	 * RETURN: the model, or null if the creature has none or it couldn't be built
	 * THROWS: Nothing; errors while building are logged with the creature's id and give null.
	 */
	public Model npc(int npcId)
	{
		try
		{
			String key = "npc:" + npcId;
			Model cached = cache.get(key);
			if (cached != null)
			{
				return cached;
			}
			NPCComposition creature = client.getNpcDefinition(npcId);
			int[] ids = creature == null ? null : creature.getModels();
			if (ids == null)
			{
				return null;
			}
			ModelData[] parts = new ModelData[ids.length];
			int found = 0;
			for (int id : ids)
			{
				ModelData part = client.loadModelData(id);
				if (part != null)
				{
					parts[found++] = part;
				}
			}
			if (found == 0)
			{
				return null;
			}
			ModelData data = client.mergeModels(parts, found).cloneColors().cloneVertices();
			recolour(data, creature.getColorToReplace(), creature.getColorToReplaceWith());
			int width = creature.getWidthScale();
			int height = creature.getHeightScale();
			if (width != GameUnits.NORMAL_SCALE || height != GameUnits.NORMAL_SCALE)
			{
				data.scale(width, height, width);
			}
			return keep(key, data.light());
		}
		catch (RuntimeException e)
		{
			// Model data that can't be read means no prop, never a crash.
			LOG.debug("Could not build the model for creature {}", npcId, e);
			return null;
		}
	}

	/**
	 * WHAT: How many models are kept.
	 * FUNCTION: The cache's size.
	 * WHY: Tests check each model is built once and that clear() lets them go.
	 * PRE: Client thread.
	 * POST: Nothing changes.
	 * RETURN: the count
	 * THROWS: Nothing.
	 */
	public int cachedCount()
	{
		return cache.size();
	}

	/**
	 * WHAT: Lets every kept model go.
	 * FUNCTION: Empties the cache.
	 * WHY: A plugin that's turned off shouldn't hold on to memory.
	 * PRE: Client thread.
	 * POST: The next item() or npc() builds its model again.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	public void clear()
	{
		cache.clear();
	}

	/**
	 * WHAT: Keeps a finished model and hands it straight back.
	 * FUNCTION: Puts it in the cache under its key, unless the game gave none.
	 * WHY: item() and npc() both end this way.
	 * PRE: key isn't null.
	 * POST: The model is cached.
	 * RETURN: the model, which may be null
	 * THROWS: Nothing.
	 */
	private Model keep(String key, Model model)
	{
		if (model != null)
		{
			cache.put(key, model);
		}
		return model;
	}

	/**
	 * WHAT: Puts an item's or creature's colour swaps on a model.
	 * FUNCTION: recolor() for each pair of colours; nothing if either list is missing.
	 * WHY: The game stores one model and a list of swaps for each version of it.
	 * PRE: data's colours are a clone, not the game's own.
	 * POST: The model wears the swapped colours.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private static void recolour(ModelData data, short[] from, short[] to)
	{
		if (from == null || to == null)
		{
			return;
		}
		for (int i = 0; i < Math.min(from.length, to.length); i++)
		{
			data.recolor(from[i], to[i]);
		}
	}

	/**
	 * WHAT: Turns every face of a model gold or hot, or leaves it alone.
	 * FUNCTION: HeatColor.gold() on each face for GOLD_STEP, HeatColor.heat() for a step above NORMAL_STEP. Each face
	 * is changed directly rather than with recolor(), so one colour's new value is never heated again as another.
	 * WHY: Rare moments are gold and smithed metal glows.
	 * PRE: data's colours are a clone, not the game's own.
	 * POST: The model's face colours are changed.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private static void tintFaces(ModelData data, int heatStep)
	{
		if (heatStep == NORMAL_STEP)
		{
			return;
		}
		short[] faces = data.getFaceColors();
		double heat = heatStep / (double) HEAT_STEPS;
		for (int i = 0; i < faces.length; i++)
		{
			faces[i] = heatStep == GOLD_STEP ? HeatColor.gold(faces[i]) : HeatColor.heat(faces[i], heat);
		}
	}
}
