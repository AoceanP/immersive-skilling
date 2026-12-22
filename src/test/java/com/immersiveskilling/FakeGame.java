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

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;
import net.runelite.api.Client;
import net.runelite.api.ItemComposition;
import net.runelite.api.Model;
import net.runelite.api.ModelData;
import net.runelite.api.NPCComposition;
import net.runelite.api.RuneLiteObject;
import net.runelite.api.WorldView;

/**
 * WHAT: A pretend game for tests: just enough of RuneLite's Client to hold props and models.
 * FUNCTION: getClient() is a stand-in made with java.lang.reflect.Proxy. It answers a few calls and
 * throws for any other, so a test notices if the code starts asking the game for something new. Its objects are real
 * RuneLiteObjects. Its models print as their face colours and size, such as "[7, 9] at [64, 64, 64]".
 * WHY: Props can then be tested frame by frame without the game running.
 * PRE: One thread.
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: UnsupportedOperationException from any call it doesn't know.
 */
public final class FakeGame
{
	/** The ground's height everywhere, as the game has it: up is negative. */
	public static final int GROUND_HEIGHT = -40;
	/** The normal size of a model, in every direction. */
	private static final int FULL_SCALE = 128;
	/** The directions a model is sized in: width, height and depth. */
	private static final int SCALE_DIRECTIONS = 3;
	/** How many tiles the pretend map is across. */
	private static final int MAP_TILES = 104;
	/** The corners of each face of a box. Corner n is east if n has a 1, north if it has a 2 and high if it has a 4. */
	private static final int[][] BOX_FACES =
	{
		{
			0, 1, 3
		},
		{
			0, 3, 2
		},
		{
			4, 7, 5
		},
		{
			4, 6, 7
		},
		{
			0, 5, 1
		},
		{
			0, 4, 5
		},
		{
			2, 3, 7
		},
		{
			2, 7, 6
		},
		{
			0, 2, 6
		},
		{
			0, 6, 4
		},
		{
			1, 5, 7
		},
		{
			1, 7, 3
		}
	};
	/** How many corners a box has. */
	private static final int BOX_CORNERS = 8;
	/** How many floors it has. */
	private static final int MAP_FLOORS = 4;

	/** The stand-in client. */
	private final Client client = fake(Client.class, (proxy, method, args) -> answer(method.getName(), args));
	/** The objects shown in the world now. */
	private final Set<Object> shown = Collections.newSetFromMap(new IdentityHashMap<>());
	/** The worldviews that exist, by id. */
	private final Map<Integer, WorldView> views = new HashMap<>();
	/** The items that exist, by id. */
	private final Map<Integer, ItemComposition> items = new HashMap<>();
	/** The creatures that exist, by id. */
	private final Map<Integer, NPCComposition> creatures = new HashMap<>();
	/** The game's own models, by id: their face colours. */
	private final Map<Integer, short[]> models = new HashMap<>();
	/** How wide, deep and tall each model is, by id. */
	private final Map<Integer, float[]> sizes = new HashMap<>();
	/** How many times a model has been loaded. */
	private int loads;

	/**
	 * WHAT: Makes a pretend game with only the main world in it.
	 * FUNCTION: Adds the top-level worldview.
	 * WHY: Every test starts from the same empty world.
	 * PRE: None.
	 * POST: There are no items, creatures or objects.
	 * RETURN: Nothing (a constructor).
	 * THROWS: Nothing.
	 */
	public FakeGame()
	{
		addView(WorldView.TOPLEVEL);
	}

	/**
	 * WHAT: The stand-in client to hand to the tested classes.
	 * FUNCTION: Returns the field.
	 * WHY: The kit's classes take a Client.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the client
	 * THROWS: Nothing.
	 */
	public Client getClient()
	{
		return client;
	}

	/**
	 * WHAT: Adds a worldview, such as a boat.
	 * FUNCTION: Stores a flat one at GROUND_HEIGHT under its id.
	 * WHY: Props can live on a boat.
	 * PRE: None.
	 * POST: The view exists.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	public void addView(int id)
	{
		int[][][] heights = new int[MAP_FLOORS][MAP_TILES + 1][MAP_TILES + 1];
		for (int[][] floor : heights)
		{
			for (int[] row : floor)
			{
				Arrays.fill(row, GROUND_HEIGHT);
			}
		}
		byte[][][] settings = new byte[MAP_FLOORS][MAP_TILES][MAP_TILES];
		views.put(id, fake(WorldView.class, (proxy, method, args) ->
		{
			switch (method.getName())
			{
				case "getId":
					return id;
				case "getSizeX":
				case "getSizeY":
					return MAP_TILES;
				case "getTileHeights":
					return heights;
				case "getTileSettings":
					return settings;
				default:
					throw unknown(method.getName());
			}
		}));
	}

	/**
	 * WHAT: Adds one of the game's own models.
	 * FUNCTION: Stores its face colours; the array itself is kept, so a test can check it's never changed.
	 * WHY: Items and creatures point at models by id.
	 * PRE: None.
	 * POST: The model can be loaded.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	public void addModel(int id, short[] faces)
	{
		models.put(id, faces);
	}

	/**
	 * WHAT: Adds an item of a given size, with a model of its own.
	 * FUNCTION: Makes a box of that size, its foot on the ground, whose six sides (two faces each) wear
	 * the given colour.
	 * WHY: Piles and containers are fitted to the size of what's in them.
	 * PRE: Sizes are above 0.
	 * POST: The item exists; its model has the item's own id.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	public void addBox(int id, double wide, double deep, double tall, int colour)
	{
		short[] faces = new short[BOX_FACES.length];
		Arrays.fill(faces, (short) colour);
		sizes.put(id, new float[]{(float) wide, (float) deep, (float) tall});
		addModel(id, faces);
		addItem(id, id, null, null);
	}

	/**
	 * WHAT: Adds an item that wears a model with its colours swapped.
	 * FUNCTION: Stores a stand-in that answers with these values.
	 * WHY: Bronze and rune versions of an item share one model.
	 * PRE: from and to may be null for no swaps.
	 * POST: The item exists.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	public void addItem(int id, int model, short[] from, short[] to)
	{
		items.put(id, fake(ItemComposition.class, (proxy, method, args) ->
		{
			switch (method.getName())
			{
				case "getInventoryModel":
					return model;
				case "getColorToReplace":
					return from;
				case "getColorToReplaceWith":
					return to;
				default:
					throw unknown(method.getName());
			}
		}));
	}

	/**
	 * WHAT: Adds a creature made of several models.
	 * FUNCTION: Stores a stand-in that answers with these values.
	 * WHY: Creatures are built from parts and have a width and a height.
	 * PRE: parts may be null for a creature with no models; from and to may be null for no colour swaps.
	 * POST: The creature exists.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	public void addCreature(int id, int[] parts, short[] from, short[] to, int width, int height)
	{
		creatures.put(id, fake(NPCComposition.class, (proxy, method, args) ->
		{
			switch (method.getName())
			{
				case "getModels":
					return parts;
				case "getColorToReplace":
					return from;
				case "getColorToReplaceWith":
					return to;
				case "getWidthScale":
					return width;
				case "getHeightScale":
					return height;
				default:
					throw unknown(method.getName());
			}
		}));
	}

	/**
	 * WHAT: How many objects are shown in the world now.
	 * FUNCTION: The shown set's size.
	 * WHY: Proves nothing is left behind.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the count
	 * THROWS: Nothing.
	 */
	public int shownCount()
	{
		return shown.size();
	}

	/**
	 * WHAT: How many times a model has been loaded.
	 * FUNCTION: Returns the count.
	 * WHY: Proves the cache saves work.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the count
	 * THROWS: Nothing.
	 */
	public int loadCount()
	{
		return loads;
	}

	/**
	 * WHAT: Makes a stand-in for one of the game's interfaces.
	 * FUNCTION: A Proxy that answers toString(), equals() and hashCode() plainly and hands the rest to handler.
	 * WHY: The game's interfaces have hundreds of methods; tests need a few.
	 * PRE: type is an interface.
	 * POST: Nothing changes.
	 * RETURN: the stand-in
	 * THROWS: Nothing.
	 */
	public static <T> T fake(Class<T> type, InvocationHandler handler)
	{
		Class<?>[] types = new Class<?>[1];
		types[0] = type;
		return type.cast(Proxy.newProxyInstance(type.getClassLoader(), types, (proxy, method, args) ->
		{
			switch (method.getName())
			{
				case "equals":
					return proxy == args[0];
				case "hashCode":
					return System.identityHashCode(proxy);
				default:
					return handler.invoke(proxy, method, args);
			}
		}));
	}

	/**
	 * WHAT: Answers one call to the client.
	 * FUNCTION: A switch on the method's name.
	 * WHY: Everything the tested classes may ask of the game is listed here.
	 * PRE: None.
	 * POST: Objects may be shown or hidden.
	 * RETURN: the answer
	 * THROWS: UnsupportedOperationException for a call it doesn't know.
	 */
	private Object answer(String call, Object[] args)
	{
		switch (call)
		{
			case "toString":
				return "the fake game";
			case "createRuneLiteObject":
				return new RuneLiteObject(client);
			case "registerRuneLiteObject":
				shown.add(args[0]);
				return null;
			case "removeRuneLiteObject":
				shown.remove(args[0]);
				return null;
			case "isRuneLiteObjectRegistered":
				return shown.contains(args[0]);
			case "getWorldView":
				return views.get((Integer) args[0]);
			case "getItemDefinition":
				return items.get((Integer) args[0]);
			case "getNpcDefinition":
				return creatures.get((Integer) args[0]);
			case "loadModelData":
				loads++;
				return load((Integer) args[0]);
			case "getCameraX":
			case "getCameraY":
				return 0;
			default:
				throw unknown(call);
		}
	}

	/**
	 * WHAT: Loads one of the game's own models.
	 * FUNCTION: Wraps its face colours, not cloned, or null if there's no such model.
	 * WHY: The kit must clone before it changes anything.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the model's data, or null
	 * THROWS: Nothing.
	 */
	private ModelData load(int id)
	{
		short[] faces = models.get(id);
		return faces == null ? null : data(faces, sizes.get(id), false, false);
	}

	/**
	 * WHAT: One model's data, which can be cloned, recoloured, resized and lit.
	 * FUNCTION: A stand-in over the face colours. It refuses to recolour or resize anything that wasn't cloned first.
	 * WHY: Changing the game's own copy would recolour every such item in the game.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the data
	 * THROWS: IllegalStateException, from its own methods, if something not cloned is changed.
	 */
	private static ModelData data(short[] faces, float[] size, boolean ownColours, boolean ownShape)
	{
		int[] scale = new int[SCALE_DIRECTIONS];
		Arrays.fill(scale, FULL_SCALE);
		return fake(ModelData.class, (proxy, method, args) ->
		{
			switch (method.getName())
			{
				case "getFaceColors":
					return faces;
				case "shallowCopy":
					return data(faces, size, false, false);
				case "cloneVertices":
					return data(faces, size, ownColours, true);
				case "cloneColors":
					return data(faces.clone(), size, true, ownShape);
				case "recolor":
					needClone(ownColours);
					for (int i = 0; i < faces.length; i++)
					{
						faces[i] = faces[i] == (Short) args[0] ? (Short) args[1] : faces[i];
					}
					return proxy;
				case "getFaceCount":
					return faces.length;
				case "getVerticesX":
					return corners(size[0], 1, true);
				case "getVerticesZ":
					return corners(size[1], 2, true);
				case "getVerticesY":
					return corners(-size[2], 2 * 2, false);
				case "getFaceIndices1":
					return cornersOf(0);
				case "getFaceIndices2":
					return cornersOf(1);
				case "getFaceIndices3":
					return cornersOf(2);
				case "translate":
					needClone(ownShape);
					return proxy;
				case "scale":
					needClone(ownShape);
					for (int i = 0; i < scale.length; i++)
					{
						scale[i] = scale[i] * (Integer) args[i] / FULL_SCALE;
					}
					return proxy;
				case "light":
					return model(Arrays.toString(faces) + " at " + Arrays.toString(scale));
				default:
					throw unknown(method.getName());
			}
		});
	}

	/**
	 * WHAT: Where a box's corners are in one direction.
	 * FUNCTION: A corner with the bit is on the far side, the others on the near side.
	 * WHY: A model lists its corners one direction at a time.
	 * PRE: bit is 1, 2 or 4.
	 * POST: Nothing changes.
	 * RETURN: one number per corner
	 * THROWS: Nothing.
	 */
	private static float[] corners(float size, int bit, boolean middled)
	{
		float[] at = new float[BOX_CORNERS];
		for (int i = 0; i < at.length; i++)
		{
			at[i] = ((i & bit) != 0 ? size : 0) - (middled ? size / 2 : 0);
		}
		return at;
	}

	/**
	 * WHAT: One corner of every face.
	 * FUNCTION: Reads that column of BOX_FACES.
	 * WHY: A model lists its faces one corner at a time.
	 * PRE: nth is 0, 1 or 2.
	 * POST: Nothing changes.
	 * RETURN: one corner per face
	 * THROWS: Nothing.
	 */
	private static int[] cornersOf(int nth)
	{
		int[] found = new int[BOX_FACES.length];
		for (int i = 0; i < found.length; i++)
		{
			found[i] = BOX_FACES[i][nth];
		}
		return found;
	}

	/**
	 * WHAT: Refuses a change to something that wasn't cloned.
	 * FUNCTION: Throws unless cloned is true.
	 * WHY: See data().
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: IllegalStateException if cloned is false.
	 */
	private static void needClone(boolean cloned)
	{
		if (!cloned)
		{
			throw new IllegalStateException("this would change the game's own model");
		}
	}

	/**
	 * WHAT: A finished model that prints as its label.
	 * FUNCTION: A stand-in that only knows toString().
	 * WHY: A test compares what an object wears by its text.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the model
	 * THROWS: Nothing.
	 */
	public static Model model(String label)
	{
		return fake(Model.class, (proxy, method, args) ->
		{
			if (method.getName().equals("toString"))
			{
				return label;
			}
			throw unknown(method.getName());
		});
	}

	/**
	 * WHAT: The error for a call the pretend game doesn't know.
	 * FUNCTION: Names the call.
	 * WHY: The message says what to add.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the error, for the caller to throw
	 * THROWS: Nothing.
	 */
	private static UnsupportedOperationException unknown(String call)
	{
		return new UnsupportedOperationException("the fake game doesn't answer " + call + "()");
	}
}
