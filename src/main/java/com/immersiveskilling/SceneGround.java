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
import com.immersiveskilling.kit.core.Motion;
import java.awt.Shape;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.IntFunction;
import java.util.regex.Pattern;
import net.runelite.api.Client;
import net.runelite.api.CollisionData;
import net.runelite.api.CollisionDataFlag;
import net.runelite.api.DecorativeObject;
import net.runelite.api.GameObject;
import net.runelite.api.GroundObject;
import net.runelite.api.Model;
import net.runelite.api.NPC;
import net.runelite.api.ObjectComposition;
import net.runelite.api.Perspective;
import net.runelite.api.Point;
import net.runelite.api.Renderable;
import net.runelite.api.Tile;
import net.runelite.api.TileObject;
import net.runelite.api.WallObject;
import net.runelite.api.WorldView;
import net.runelite.api.coords.LocalPoint;

/**
 * Answers SpotFinder's questions from the game: where you can walk, what stands where, and what the camera sees.
 * SpotFinder has the rule and this has the game, so each can be read and tested on its own.
 */
final class SceneGround implements SpotFinder.Ground
{
	/** Actions of things you go through or walk up to. A pile never goes on their tile. */
	static final Pattern WAY_THROUGH = Pattern.compile(
		"(?i).*(open|close|climb|enter|exit|pass|go-through|bank|deposit|walk|cross|jump|squeeze).*");
	/** What a door or the like beside a pile adds to its score. */
	private static final double DOOR_SCORE = 1.5;
	/** What another tree, rock or bench beside it adds. */
	private static final double THING_SCORE = 0.35;
	/** How high above the ground the middle of a pile is, for what the camera sees. */
	private static final int PILE_MIDDLE = 25;
	/** How many tiles towards the camera are checked for things in the way. */
	private static final int VIEW_REACH = 5;
	/** On a boat, how high over the deck a pile starts and ends. A mark on the floor is lower and a sail is higher. */
	private static final double PILE_BOTTOM = 8;
	/** As PILE_BOTTOM, for the top. */
	private static final double PILE_TOP = 96;
	/** How much room someone of the crew takes, each way. */
	private static final double CREW_REACH = 24;
	/** How far a boat's hull and a ring on the water beside it reach past the deck, in tiles. */
	private static final double HULL_TILES = 1;
	/** The same for the bow, which is in the south of every boat. */
	private static final double BOW_TILES = 2.9;
	/** How many tiles further each next look for the end of the deck is. */
	private static final double SEA_STEP = 0.5;
	/** Where the north side is in a box. */
	private static final int BOX_NORTH = 3;

	/** The game client. */
	private final Client client;
	/** The world or boat you're on. */
	private final WorldView world;
	/** The floor you're on. */
	private final int plane;
	/** The walking map, or null when the game has none. */
	private final int[][] flags;
	/** How far in the map's first tile is: a boat's walking map has a border round it, and the world's has none. */
	private final int border;
	/** The tiles of your floor. */
	private final Tile[][] tiles;
	/** What an object looks like right now, by its id. */
	private final IntFunction<ObjectComposition> forms;
	/** The middle of what you're working on, in tiles: {east, north}. */
	private final double[] work;
	/** Where you are. */
	private final LocalPoint you;
	/** The way to the camera, one unit long: {east, north}. */
	private final double[] camera;
	/** True on a boat, where only real deck counts. */
	private boolean deckOnly;
	/** What piles on a boat stay clear of, as {west, east, south, north}, in local units. */
	private final List<double[]> filled = new ArrayList<>();
	/** The part of it that's the crew. */
	private final List<double[]> crew = new ArrayList<>();
	/** The outlines found so far, because each one is a lot of work. */
	private final Map<TileObject, Shape> outlines = new IdentityHashMap<>();

	/** Looks at the place you're in. */
	SceneGround(Client client, WorldView world, LocalPoint at, IntFunction<ObjectComposition> forms, double[] work)
	{
		this.client = Checks.notNull(client, "client");
		this.world = Checks.notNull(world, "world");
		this.forms = Checks.notNull(forms, "forms");
		this.work = Checks.notNull(work, "work");
		plane = world.getPlane();
		you = at;
		CollisionData[] maps = world.getCollisionMaps();
		boolean mapped = maps != null && plane >= 0 && plane < maps.length && maps[plane] != null;
		flags = mapped ? maps[plane].getFlags() : null;
		Tile[][][] all = world.getScene().getTiles();
		tiles = plane >= 0 && plane < all.length ? all[plane] : new Tile[0][0];
		border = mapped && flags.length > tiles.length ? 1 : 0;
		double dx = client.getCameraX() - at.getX();
		double dy = client.getCameraY() - at.getY();
		double away = Math.hypot(dx, dy);
		camera = away < 1 ? Spots.of(0, 0) : Spots.of(dx / away, dy / away);
	}

	/** From now on only tiles with a floor count, and piles stay clear of what's on them and of the hull below. */
	SceneGround onDeckOnly()
	{
		deckOnly = true;
		Set<TileObject> seen = Collections.newSetFromMap(new IdentityHashMap<>());
		Tile[][][] floors = world.getScene().getTiles();
		for (int floor = 0; floor <= plane && floor < floors.length; floor++)
		{
			double under = heightAt(floor) - heightAt(plane);
			Arrays.stream(floors[floor]).flatMap(Arrays::stream).flatMap(each -> thingsOn(each).stream())
				.filter(seen::add).forEach(each -> fill(each, under));
		}
		// Faces above or below a pile have an empty box, and leaving those out makes the search much faster.
		filled.removeIf(each -> each[0] > each[1]);
		for (NPC each : world.npcs())
		{
			fill(each.getLocalLocation().getX(), each.getLocalLocation().getY(), CREW_REACH);
			crew.add(filled.get(filled.size() - 1));
		}
		return this;
	}

	/** The same, but the crew's spots are fine too, as they walk about. For when there's no other room. */
	SceneGround withoutCrew()
	{
		filled.removeAll(crew);
		return this;
	}

	/** Keeps piles this far from a spot, in local units. */
	void fill(double x, double y, double reach)
	{
		filled.add(Spots.of(x - reach, x + reach, y - reach, y + reach));
	}

	/** How high a floor is where you are, with up being less. */
	private int heightAt(int floor)
	{
		int[][][] heights = world.getTileHeights();
		return heights == null ? 0 : heights[floor][you.getSceneX()][you.getSceneY()];
	}

	/** Keeps piles off a fitting, such as a hook, a cannon or the hull, by the shape of its model. */
	private void fill(TileObject thing, double under)
	{
		Renderable look = thing instanceof GameObject ? ((GameObject) thing).getRenderable()
			: thing instanceof GroundObject ? ((GroundObject) thing).getRenderable() : null;
		Model model = look == null || look instanceof Model ? (Model) look : look.getModel();
		if (model == null)
		{
			fill(thing.getX(), thing.getY(), GameUnits.HALF_TILE - 1);
			return;
		}
		List<int[]> corners = Arrays.asList(model.getFaceIndices1(), model.getFaceIndices2(), model.getFaceIndices3());
		for (int face = 0; face < model.getFaceCount(); face++)
		{
			double[] box = Spots.of(Double.MAX_VALUE, -Double.MAX_VALUE, Double.MAX_VALUE, -Double.MAX_VALUE);
			for (int i = 0; i < corners.size(); i++)
			{
				stretch(box, thing, model, under, corners.get(i)[face], corners.get((i + 1) % corners.size())[face]);
			}
			filled.add(box);
		}
	}

	/** Stretches a box round the part of a model's edge that's as high over the deck as a pile. */
	private static void stretch(double[] box, TileObject thing, Model model, double under, int from, int to)
	{
		double low = -model.getVerticesY()[from] - under;
		double rise = model.getVerticesY()[from] - model.getVerticesY()[to];
		double enters = (PILE_BOTTOM - low) / rise;
		double leaves = (PILE_TOP - low) / rise;
		double first = Math.max(0, Math.min(enters, leaves));
		double last = Math.min(1, Math.max(enters, leaves));
		for (double share : first <= last ? Spots.of(first, last) : Spots.of())
		{
			double x = thing.getX() + Motion.lerp(model.getVerticesX()[from], model.getVerticesX()[to], share);
			double y = thing.getY() + Motion.lerp(model.getVerticesZ()[from], model.getVerticesZ()[to], share);
			box[0] = Math.min(box[0], x);
			box[1] = Math.max(box[1], x);
			box[2] = Math.min(box[2], y);
			box[BOX_NORTH] = Math.max(box[BOX_NORTH], y);
		}
	}

	/** See Ground. */
	@Override
	public boolean isClear(double x, double y, double reach)
	{
		return filled.stream().noneMatch(each -> each[0] < x + reach && each[1] > x - reach && each[2] < y + reach
			&& each[BOX_NORTH] > y - reach);
	}

	/** Whether a tile has a floor. A thing on it doesn't make it one, as some hang outside the rail (issue #31). */
	private boolean isFloor(int x, int y)
	{
		Tile tile = x < 0 || y < 0 || x >= tiles.length || y >= tiles[x].length ? null : tiles[x][y];
		return tile != null && (tile.getSceneTilePaint() != null || tile.getSceneTileModel() != null);
	}

	/** How many tiles ahead the sea is from a tile of a boat, this way: past the deck, and at least this many. */
	double toSea(int x, int y, double east, double north, double least)
	{
		double out = 0;
		while (out < SpotFinder.DECK_REACH
			&& isFloor(x + (int) Math.round(east * out), y + (int) Math.round(north * out)))
		{
			out += SEA_STEP;
		}
		return Math.max(least, out + (Math.round(north) < 0 ? BOW_TILES : HULL_TILES));
	}

	/** The way to the camera. */
	double[] toCamera()
	{
		return camera.clone();
	}

	/** Whether the game knows where you can walk here. */
	boolean isMapped()
	{
		return flags != null;
	}

	/** A tile's walking flags. */
	private int flagsAt(int x, int y)
	{
		int east = x + border;
		int north = y + border;
		return flags == null || east < 0 || north < 0 || east >= flags.length || north >= flags[east].length
			? CollisionDataFlag.BLOCK_MOVEMENT_FULL : flags[east][north];
	}

	/** See Ground. */
	@Override
	public boolean canStep(int x, int y, int dx, int dy)
	{
		if (deckOnly && !isFloor(x + dx, y + dy))
		{
			return false;
		}
		if (dx != 0 && dy != 0)
		{
			int corner = dx > 0
				? dy > 0 ? CollisionDataFlag.BLOCK_MOVEMENT_SOUTH_WEST : CollisionDataFlag.BLOCK_MOVEMENT_NORTH_WEST
				: dy > 0 ? CollisionDataFlag.BLOCK_MOVEMENT_SOUTH_EAST : CollisionDataFlag.BLOCK_MOVEMENT_NORTH_EAST;
			return canStep(x, y, dx, 0) && canStep(x, y, 0, dy) && canStep(x + dx, y, 0, dy)
				&& canStep(x, y + dy, dx, 0) && (flagsAt(x + dx, y + dy) & corner) == 0;
		}
		int side = dx > 0 ? CollisionDataFlag.BLOCK_MOVEMENT_WEST : dx < 0 ? CollisionDataFlag.BLOCK_MOVEMENT_EAST
			: dy > 0 ? CollisionDataFlag.BLOCK_MOVEMENT_SOUTH : CollisionDataFlag.BLOCK_MOVEMENT_NORTH;
		return (flagsAt(x + dx, y + dy) & (side | CollisionDataFlag.BLOCK_MOVEMENT_FULL)) == 0;
	}

	/** Everything that stands on a tile. */
	private List<TileObject> thingsOn(int x, int y)
	{
		return thingsOn(x < 0 || y < 0 || x >= tiles.length || y >= tiles[x].length ? null : tiles[x][y]);
	}

	/** As above, for a tile of any floor, or null. */
	private static List<TileObject> thingsOn(Tile tile)
	{
		List<TileObject> found = new ArrayList<>();
		if (tile == null)
		{
			return found;
		}
		for (GameObject each : tile.getGameObjects())
		{
			add(found, each);
		}
		add(found, tile.getWallObject());
		add(found, tile.getDecorativeObject());
		add(found, tile.getGroundObject());
		return found;
	}

	/** Adds a thing to a list if there is one. */
	private static void add(List<TileObject> found, TileObject thing)
	{
		if (thing != null)
		{
			found.add(thing);
		}
	}

	/** The actions you can do on a thing. */
	private List<String> actionsOf(TileObject thing)
	{
		List<String> found = new ArrayList<>();
		ObjectComposition form = forms.apply(thing.getId());
		String[] actions = form == null ? null : form.getActions();
		for (int i = 0; actions != null && i < actions.length; i++)
		{
			if (actions[i] != null)
			{
				found.add(actions[i]);
			}
		}
		return found;
	}

	/** Whether a list of actions means you go through it or up to it. */
	static boolean leadsSomewhere(List<String> actions)
	{
		return actions.stream().anyMatch(each -> WAY_THROUGH.matcher(each).matches());
	}

	/** See Ground. */
	@Override
	public boolean isWayThrough(int x, int y)
	{
		return thingsOn(x, y).stream().anyMatch(each -> leadsSomewhere(actionsOf(each)));
	}

	/** See Ground. */
	@Override
	public int clutter(int x, int y)
	{
		int count = 0;
		for (TileObject each : thingsOn(x, y))
		{
			count += each instanceof WallObject || each instanceof DecorativeObject ? 0 : 1;
		}
		return count;
	}

	/** See Ground. */
	@Override
	public double useScore(int x, int y)
	{
		double score = 0;
		boolean closed = (flagsAt(x, y) & CollisionDataFlag.BLOCK_MOVEMENT_FULL) != 0;
		for (TileObject each : thingsOn(x, y))
		{
			List<String> actions = actionsOf(each);
			if (actions.isEmpty() || isWork(each))
			{
				continue;
			}
			boolean door = leadsSomewhere(actions);
			score += door ? DOOR_SCORE : closed || each instanceof WallObject ? THING_SCORE : 0;
		}
		return score;
	}

	/** Whether a thing is what you're working on. */
	private boolean isWork(TileObject thing)
	{
		LocalPoint middle = thing.getLocalLocation();
		return middle != null && Math.hypot(middle.getX() - work[0] * GameUnits.TILE_SIZE,
			middle.getY() - work[1] * GameUnits.TILE_SIZE) < GameUnits.HALF_TILE;
	}

	/** See Ground. */
	@Override
	public double slope(int x, int y)
	{
		int[][][] heights = world.getTileHeights();
		if (heights == null || plane < 0 || plane >= heights.length || x < 0 || y < 0
			|| x + 1 >= heights[plane].length || y + 1 >= heights[plane][x].length)
		{
			return 0;
		}
		int[][] floor = heights[plane];
		int low = Math.min(Math.min(floor[x][y], floor[x + 1][y]), Math.min(floor[x][y + 1], floor[x + 1][y + 1]));
		int high = Math.max(Math.max(floor[x][y], floor[x + 1][y]), Math.max(floor[x][y + 1], floor[x + 1][y + 1]));
		return high - low;
	}

	/** See Ground. */
	@Override
	public boolean isHidden(int x, int y)
	{
		LocalPoint middle = LocalPoint.fromScene(x, y, world);
		Point seen = Perspective.localToCanvas(client, middle, plane, PILE_MIDDLE);
		if (seen == null || camera[0] == 0 && camera[1] == 0)
		{
			return false;
		}
		for (int far = 1; far <= VIEW_REACH; far++)
		{
			for (int side = -1; side <= 1; side++)
			{
				int tx = (int) Math.round(x + camera[0] * far - camera[1] * side);
				int ty = (int) Math.round(y + camera[1] * far + camera[0] * side);
				if ((tx != x || ty != y) && covers(tx, ty, seen))
				{
					return true;
				}
			}
		}
		return false;
	}

	/** Whether something on a tile covers a point of the screen. */
	private boolean covers(int x, int y, Point seen)
	{
		for (TileObject each : thingsOn(x, y))
		{
			if (!(each instanceof GameObject || each instanceof WallObject))
			{
				continue;
			}
			if (!outlines.containsKey(each))
			{
				outlines.put(each, each instanceof GameObject ? ((GameObject) each).getConvexHull()
					: ((WallObject) each).getConvexHull());
			}
			Shape outline = outlines.get(each);
			if (outline != null && outline.contains(seen.getX(), seen.getY()))
			{
				return true;
			}
		}
		return false;
	}
}
