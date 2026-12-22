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
import com.immersiveskilling.kit.core.GameUnits;
import com.immersiveskilling.kit.core.HeatColor;
import com.immersiveskilling.kit.core.Motion;
import com.immersiveskilling.kit.props.PropLook;
import com.immersiveskilling.kit.props.PropModels;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import net.runelite.api.Client;
import net.runelite.api.ItemComposition;
import net.runelite.api.Model;
import net.runelite.api.ModelData;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * WHAT: Builds the item and container models this plugin shows, painted, sized and lit.
 * FUNCTION: look() describes an item once: its paint, size, heat and rare find. The kit then asks that Look for a model
 * every frame, and gets one from the store when it was built before. mesh() measures an item's shape.
 * WHY: Building a model takes far longer than showing one, and a growing or cooling item needs a new one several times
 * a second. Sizes and heats are rounded to a few steps, so the same few models are used again and again.
 * PRE: The game client. Used on the client thread only, as the game's own model code must be.
 * POST: Never more than MOST_MODELS models are kept; the one unused the longest goes first.
 * RETURN: Not applicable.
 * THROWS: Nothing while running. A model that can't be built is null, and nothing is shown.
 */
final class ItemModels
{
	/** Debug log only, as the plugin hub asks. */
	private static final Logger LOG = LoggerFactory.getLogger(ItemModels.class);
	/** How many sizes there are between nothing and full size. */
	static final int SIZE_STEPS = 16;
	/** The most lit models kept at once. */
	static final int MOST_MODELS = 512;
	/** How many versions of the same item there are, so two logs side by side aren't twins. */
	static final int VERSION_COUNT = 3;
	/** The version a container uses. */
	static final int HOLDER_VERSION = 3;
	/** The smallest a model is scaled to; the game's own units, where 128 is full size. */
	private static final int SMALLEST_SCALE = 8;
	/** An item whose lowest point is further below its base than this is lifted to stand on it. */
	private static final double SUNK_BELOW = -1;
	/** For the packing crate: the colour its ice turns to, from dark to light, as 0xRRGGBB. */
	private static final int CRATE_DARK_RGB = 0x2A1C10;
	/** The light end of CRATE_DARK_RGB. */
	private static final int CRATE_LIGHT_RGB = 0x6A4C30;
	/** The room a hash map leaves before it grows. */
	private static final float MAP_LOAD = 0.75f;

	/** The game client. */
	private final Client client;
	/** The shapes measured so far, by item id. An item with no model isn't in it. */
	private final Map<Integer, ItemMesh> meshes = new HashMap<>();
	/** Each item's two commonest colours, as 0xRRGGBB. */
	private final Map<Integer, int[]> colours = new HashMap<>();
	/** The lit models, by everything that makes them differ. */
	private final Map<String, Model> store = new LinkedHashMap<String, Model>(MOST_MODELS, MAP_LOAD, true)
	{
		/**
		 * WHAT: Whether the model unused the longest should go.
		 * FUNCTION: True once there are more than MOST_MODELS.
		 * WHY: A long session would otherwise keep every item ever seen.
		 * PRE: Called by the map after each new model.
		 * POST: The map drops it if this is true.
		 * RETURN: true to drop it
		 * THROWS: Nothing.
		 */
		@Override
		protected boolean removeEldestEntry(Map.Entry<String, Model> eldest)
		{
			return size() > MOST_MODELS;
		}
	};

	/**
	 * WHAT: Makes an empty store.
	 * FUNCTION: Keeps the client.
	 * WHY: Models are built when they're first needed.
	 * PRE: client isn't null.
	 * POST: Nothing is built yet.
	 * RETURN: Nothing (a constructor).
	 * THROWS: NullPointerException if client is null.
	 */
	ItemModels(Client client)
	{
		this.client = Checks.notNull(client, "client");
	}

	/**
	 * WHAT: How one thing looks: everything about it that doesn't change from frame to frame.
	 * FUNCTION: Holds the item and its paint. model() turns the size and the moment into a model.
	 * WHY: The kit moves it; this only answers what to show.
	 * PRE: Made by look() or holder().
	 * POST: The setters change it; nothing else does.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	final class Look implements PropLook
	{
		/** The item. */
		private final int itemId;
		/** The paint, or null for the game's own colours. */
		private final Matter matter;
		/** Which version of it this is. */
		private final int version;
		/** How big it is at full size, where 1 is its own. */
		private double scale = 1;
		/** How tall it is next to that; only containers differ. */
		private double tallness = 1;
		/** The rare find it is, or null. */
		private RareTier tier;
		/** When it starts to cool; before that it's red hot. */
		private double coolStart = Double.NEGATIVE_INFINITY;
		/** How long it takes to cool. */
		private double coolSeconds = 1;

		/**
		 * WHAT: Describes an item in its own colours or painted.
		 * FUNCTION: Stores the three things.
		 * WHY: See Look.
		 * PRE: version is 0 or more.
		 * POST: It's full size, cold and ordinary.
		 * RETURN: Nothing (a constructor).
		 * THROWS: Nothing.
		 */
		private Look(int itemId, Matter matter, int version)
		{
			this.itemId = itemId;
			this.matter = matter;
			this.version = version;
		}

		/**
		 * WHAT: Sets how big it is.
		 * FUNCTION: Stores the scale.
		 * WHY: Big fish shrink a little to fit their crate, and everything is smaller on a raft.
		 * PRE: full is above 0.
		 * POST: It's set.
		 * RETURN: this, so the setters chain
		 * THROWS: IllegalArgumentException if full isn't above 0.
		 */
		Look sized(double full)
		{
			scale = Checks.above(full, 0, "full");
			return this;
		}

		/**
		 * WHAT: Makes it a rare find.
		 * FUNCTION: Stores the kind; null makes it ordinary.
		 * WHY: Only the new item changes, never what went into it.
		 * PRE: None.
		 * POST: It's set.
		 * RETURN: this
		 * THROWS: Nothing.
		 */
		Look rare(RareTier found)
		{
			tier = found;
			return this;
		}

		/**
		 * WHAT: Makes it red hot, and has it cool.
		 * FUNCTION: Stores when it starts to cool and how long that takes.
		 * WHY: Fresh bars and hammered metal glow.
		 * PRE: seconds is above 0.
		 * POST: It's set.
		 * RETURN: this
		 * THROWS: IllegalArgumentException if seconds isn't above 0.
		 */
		Look cooling(double start, double seconds)
		{
			coolStart = Checks.finite(start, "start");
			coolSeconds = Checks.above(seconds, 0, "seconds");
			return this;
		}

		/**
		 * WHAT: The model for this frame.
		 * FUNCTION: Rounds the size and the heat to their steps, picks the frame of a moving find, and looks it up.
		 * WHY: See ItemModels.
		 * PRE: size is above 0, where 1 is full size.
		 * POST: The model is in the store.
		 * RETURN: the model, or null if there is none
		 * THROWS: Nothing.
		 */
		@Override
		public Model model(double size, double now)
		{
			double cooled = Motion.smooth((now - coolStart) / coolSeconds);
			int heat = coolStart == Double.NEGATIVE_INFINITY ? 0
				: (int) Math.round((1 - cooled) * PropModels.HEAT_STEPS);
			int frame = tier == null ? 0 : tier.frameAt(Math.max(0, now));
			return ItemModels.this.model(this, Math.max(1, (int) Math.round(size * SIZE_STEPS)), heat, frame);
		}
	}

	/**
	 * WHAT: Describes an item.
	 * FUNCTION: Makes its Look. The version repeats every VERSION_COUNT items.
	 * WHY: See Look.
	 * PRE: paint is null for the game's own colours. index counts the items, from 0.
	 * POST: Nothing is built yet.
	 * RETURN: the look, ready for its setters
	 * THROWS: IllegalArgumentException if index is below 0.
	 */
	Look look(int itemId, Matter paint, int index)
	{
		return new Look(itemId, paint, Checks.atLeast(index, 0, "index") % VERSION_COUNT);
	}

	/**
	 * WHAT: Describes a container.
	 * FUNCTION: As look(), but its height has its own scale, and the packing crate's ice turns to wood.
	 * WHY: Containers are made wider and lower than the items they come from, so you can see into them.
	 * PRE: holder isn't null. growth and pileScale are above 0.
	 * POST: Nothing is built yet.
	 * RETURN: the look
	 * THROWS: NullPointerException if holder is null.
	 */
	Look holder(Holder holder, double growth, double pileScale)
	{
		Look look = new Look(Checks.notNull(holder, "holder").itemId, holder.matter, HOLDER_VERSION);
		look.scale = growth * pileScale;
		look.tallness = holder.tallness / growth;
		return look;
	}

	/**
	 * WHAT: The two colours an item has the most of.
	 * FUNCTION: Read along with its mesh.
	 * WHY: The bits that fly off an item when it lands match it, whatever item it is.
	 * PRE: Client thread.
	 * POST: They're remembered.
	 * RETURN: {commonest, second}, as 0xRRGGBB; null if the item has no model
	 * THROWS: Nothing.
	 */
	int[] colours(int itemId)
	{
		return mesh(itemId) == null ? null : colours.get(itemId);
	}

	/**
	 * WHAT: An item's shape.
	 * FUNCTION: Measures it once and remembers it.
	 * WHY: The packing needs its length and height.
	 * PRE: None.
	 * POST: The shape is remembered. When there is none, the next call looks again, as it may load later.
	 * RETURN: the shape, or null if the item has no model or it isn't loaded
	 * THROWS: Nothing.
	 */
	ItemMesh mesh(int itemId)
	{
		ItemMesh known = meshes.get(itemId);
		if (known != null)
		{
			return known;
		}
		try
		{
			ModelData data = load(itemId);
			ItemMesh mesh = data == null || data.getFaceCount() == 0 ? null : measure(data);
			if (mesh != null)
			{
				meshes.put(itemId, mesh);
				colours.put(itemId, ItemMesh.commonColours(data.getFaceColors()));
			}
			return mesh;
		}
		catch (RuntimeException e)
		{
			LOG.debug("Could not measure item {}", itemId, e);
			return null;
		}
	}

	/**
	 * WHAT: Measures a loaded model.
	 * FUNCTION: Hands its numbers to ItemMesh.
	 * WHY: Both mesh() and the paint need it.
	 * PRE: data has at least one side.
	 * POST: Nothing changes.
	 * RETURN: the shape
	 * THROWS: As ItemMesh.of().
	 */
	private static ItemMesh measure(ModelData data)
	{
		return ItemMesh.of(data.getVerticesX(), data.getVerticesY(), data.getVerticesZ(), data.getFaceIndices1(),
			data.getFaceIndices2(), data.getFaceIndices3());
	}

	/**
	 * WHAT: Loads an item's model in its own colours.
	 * FUNCTION: Finds the model, copies it so the game's own isn't changed, and swaps the item's colours in.
	 * WHY: Many items share one model and differ only in those colours.
	 * PRE: None.
	 * POST: Nothing changes in the game.
	 * RETURN: a copy that may be changed, or null if the item has no model or it isn't loaded yet
	 * THROWS: Whatever the game throws for a broken model; the callers catch it.
	 */
	private ModelData load(int itemId)
	{
		ItemComposition item = client.getItemDefinition(itemId);
		ModelData data = item == null || item.getInventoryModel() <= 0 ? null
			: client.loadModelData(item.getInventoryModel());
		if (data == null)
		{
			return null;
		}
		data = data.shallowCopy().cloneVertices().cloneColors();
		short[] from = item.getColorToReplace();
		short[] to = item.getColorToReplaceWith();
		for (int i = 0; from != null && to != null && i < Math.min(from.length, to.length); i++)
		{
			data.recolor(from[i], to[i]);
		}
		return data;
	}

	/**
	 * WHAT: One lit model.
	 * FUNCTION: Looks it up, or builds it and stores it.
	 * WHY: See ItemModels.
	 * PRE: sizeStep is 1 or more, heat 0 to PropModels.HEAT_STEPS, frame below RareTier.FRAME_COUNT.
	 * POST: The model is in the store, unless there is none.
	 * RETURN: the model, or null
	 * THROWS: Nothing; what goes wrong is logged and nothing is shown.
	 */
	private Model model(Look look, int sizeStep, int heat, int frame)
	{
		int wide = Math.max(SMALLEST_SCALE,
			(int) Math.round(look.scale * sizeStep / SIZE_STEPS * GameUnits.NORMAL_SCALE));
		int high = Math.max(SMALLEST_SCALE, (int) Math.round(wide * look.tallness));
		String key = look.itemId + ":" + look.matter + ":" + look.version + ":" + look.tier + ":" + frame + ":" + heat
			+ ":" + wide + ":" + high;
		Model known = store.get(key);
		if (known != null)
		{
			return known;
		}
		try
		{
			ModelData data = load(look.itemId);
			if (data == null || data.getFaceCount() == 0)
			{
				return null;
			}
			ItemMesh mesh = measure(data);
			dye(data, mesh, look, heat, frame);
			if (mesh.lowest < SUNK_BELOW)
			{
				data.translate(0, (int) Math.round(mesh.lowest), 0);
			}
			data.scale(wide, high, wide);
			Model model = data.light();
			if (model != null)
			{
				store.put(key, model);
			}
			return model;
		}
		catch (RuntimeException e)
		{
			// Model data that can't be read means nothing is shown, never a crash.
			LOG.debug("Could not build the model for item {}", look.itemId, e);
			return null;
		}
	}

	/**
	 * WHAT: Colours a model.
	 * FUNCTION: A rare find gets its own colours. Anything else gets its paint, if it has one, and its heat.
	 * WHY: Every side is set directly, so no colour is ever changed twice.
	 * PRE: data's colours are its own copy; mesh is its shape.
	 * POST: The colours are changed.
	 * RETURN: Nothing.
	 * THROWS: As Paint.
	 */
	private static void dye(ModelData data, ItemMesh mesh, Look look, int heat, int frame)
	{
		short[] sides = data.getFaceColors();
		short[] painted = sides;
		if (look.tier == RareTier.GOLDEN && look.matter == null)
		{
			// The original look's gold, exactly as it always was.
			for (int i = 0; i < sides.length; i++)
			{
				sides[i] = HeatColor.gold(sides[i]);
			}
			return;
		}
		if (look.itemId == Holder.PACKING_CRATE.itemId && look.matter == Holder.PACKING_CRATE.matter)
		{
			for (int i = 0; i < sides.length; i++)
			{
				sides[i] = Paint.iceToWood(sides[i], CRATE_DARK_RGB, CRATE_LIGHT_RGB);
			}
		}
		if (look.tier != null)
		{
			painted = Paint.rare(mesh, sides, look.tier, frame);
		}
		else if (look.matter != null)
		{
			painted = Paint.matter(mesh, sides, look.matter, look.version);
		}
		for (int i = 0; i < sides.length; i++)
		{
			sides[i] = heat > 0 ? HeatColor.heat(painted[i], heat / (double) PropModels.HEAT_STEPS) : painted[i];
		}
	}

	/**
	 * WHAT: How many lit models are kept.
	 * FUNCTION: The size of the store.
	 * WHY: The tests check that it stays below its limit.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: 0 to MOST_MODELS
	 * THROWS: Nothing.
	 */
	int storedCount()
	{
		return store.size();
	}

	/**
	 * WHAT: Forgets every model and shape.
	 * FUNCTION: Empties all three maps.
	 * WHY: Called when the plugin stops, so it leaves nothing in memory.
	 * PRE: None.
	 * POST: All three are empty.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void clear()
	{
		store.clear();
		meshes.clear();
		colours.clear();
	}
}
