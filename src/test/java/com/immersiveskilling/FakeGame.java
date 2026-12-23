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
 * A pretend game for tests: just enough of RuneLite's Client to hold props and models. Props can then be tested frame
 * by frame without the game running.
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

	/** Makes a pretend game with only the main world in it. */
	public FakeGame()
	{
		addView(WorldView.TOPLEVEL);
	}

	/** The stand-in client to hand to the tested classes. */
	public Client getClient()
	{
		return client;
	}

	/** Adds a worldview, such as a boat. */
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

	/** Adds one of the game's own models. */
	public void addModel(int id, short[] faces)
	{
		models.put(id, faces);
	}

	/** Adds an item of a given size, with a model of its own. */
	public void addBox(int id, double wide, double deep, double tall, int colour)
	{
		short[] faces = new short[BOX_FACES.length];
		Arrays.fill(faces, (short) colour);
		sizes.put(id, new float[]{(float) wide, (float) deep, (float) tall});
		addModel(id, faces);
		addItem(id, id, null, null);
	}

	/** Adds an item that wears a model with its colours swapped. */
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

	/** Adds a creature made of several models. */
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

	/** How many objects are shown in the world now. */
	public int shownCount()
	{
		return shown.size();
	}

	/** How many times a model has been loaded. */
	public int loadCount()
	{
		return loads;
	}

	/** Makes a stand-in for one of the game's interfaces. */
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

	/** Answers one call to the client. */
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

	/** Loads one of the game's own models. */
	private ModelData load(int id)
	{
		short[] faces = models.get(id);
		return faces == null ? null : data(faces, sizes.get(id), false, false);
	}

	/** One model's data, which can be cloned, recoloured, resized and lit. */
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

	/** Where a box's corners are in one direction. */
	private static float[] corners(float size, int bit, boolean middled)
	{
		float[] at = new float[BOX_CORNERS];
		for (int i = 0; i < at.length; i++)
		{
			at[i] = ((i & bit) != 0 ? size : 0) - (middled ? size / 2 : 0);
		}
		return at;
	}

	/** One corner of every face. */
	private static int[] cornersOf(int nth)
	{
		int[] found = new int[BOX_FACES.length];
		for (int i = 0; i < found.length; i++)
		{
			found[i] = BOX_FACES[i][nth];
		}
		return found;
	}

	/** Refuses a change to something that wasn't cloned. */
	private static void needClone(boolean cloned)
	{
		if (!cloned)
		{
			throw new IllegalStateException("this would change the game's own model");
		}
	}

	/** A finished model that prints as its label. */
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

	/** The error for a call the pretend game doesn't know. */
	private static UnsupportedOperationException unknown(String call)
	{
		return new UnsupportedOperationException("the fake game doesn't answer " + call + "()");
	}
}
