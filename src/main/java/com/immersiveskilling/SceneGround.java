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
import java.awt.Shape;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntFunction;
import java.util.regex.Pattern;
import net.runelite.api.Client;
import net.runelite.api.CollisionData;
import net.runelite.api.CollisionDataFlag;
import net.runelite.api.DecorativeObject;
import net.runelite.api.GameObject;
import net.runelite.api.ObjectComposition;
import net.runelite.api.Perspective;
import net.runelite.api.Point;
import net.runelite.api.Tile;
import net.runelite.api.TileObject;
import net.runelite.api.WallObject;
import net.runelite.api.WorldView;
import net.runelite.api.coords.LocalPoint;

/**
 * WHAT: Answers SpotFinder's questions from the game: where you can walk, what stands where, and what the camera sees.
 * FUNCTION: Reads the walking map, the ground's height, the objects on each tile, and their outlines on screen.
 * WHY: SpotFinder has the rule and this has the game, so each can be read and tested on its own.
 * PRE: Client thread. Made for one decision and then thrown away.
 * POST: It only reads; nothing in the game changes.
 * RETURN: Not applicable.
 * THROWS: Nothing of its own. The plugin's safely() catches what the game may throw.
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

	/** The game client. */
	private final Client client;
	/** The world or boat you're on. */
	private final WorldView world;
	/** The floor you're on. */
	private final int plane;
	/** The walking map, or null when the game has none. */
	private final int[][] flags;
	/** The tiles of your floor. */
	private final Tile[][] tiles;
	/** What an object looks like right now, by its id. */
	private final IntFunction<ObjectComposition> forms;
	/** The middle of what you're working on, in tiles: {east, north}. */
	private final double[] work;
	/** The way to the camera, one unit long: {east, north}. */
	private final double[] camera;
	/** True on a boat, where only real deck counts. */
	private boolean deckOnly;
	/** The outlines found so far, because each one is a lot of work. */
	private final Map<TileObject, Shape> outlines = new IdentityHashMap<>();

	/**
	 * WHAT: Looks at the place you're in.
	 * FUNCTION: Keeps the maps of your floor and the way to the camera.
	 * WHY: One decision asks about the same tiles many times.
	 * PRE: at is where you stand. forms may give null for an unknown object. work is {east, north} in tiles.
	 * POST: Nothing is read from the tiles yet.
	 * RETURN: Nothing (a constructor).
	 * THROWS: NullPointerException if something is null.
	 */
	SceneGround(Client client, WorldView world, LocalPoint at, IntFunction<ObjectComposition> forms, double[] work)
	{
		this.client = Checks.notNull(client, "client");
		this.world = Checks.notNull(world, "world");
		this.forms = Checks.notNull(forms, "forms");
		this.work = Checks.notNull(work, "work");
		plane = world.getPlane();
		CollisionData[] maps = world.getCollisionMaps();
		boolean mapped = maps != null && plane >= 0 && plane < maps.length && maps[plane] != null;
		flags = mapped ? maps[plane].getFlags() : null;
		Tile[][][] all = world.getScene().getTiles();
		tiles = plane >= 0 && plane < all.length ? all[plane] : new Tile[0][0];
		double dx = client.getCameraX() - at.getX();
		double dy = client.getCameraY() - at.getY();
		double away = Math.hypot(dx, dy);
		camera = away < 1 ? Spots.of(0, 0) : Spots.of(dx / away, dy / away);
	}

	/**
	 * WHAT: Counts only tiles that are certainly deck.
	 * FUNCTION: Sets a flag that canStep() looks at.
	 * WHY: Round a small boat every other tile is sea, and the game's walking map doesn't say so (issue #2).
	 * PRE: The world is a boat's.
	 * POST: It's set.
	 * RETURN: this
	 * THROWS: Nothing.
	 */
	SceneGround onDeckOnly()
	{
		deckOnly = true;
		return this;
	}

	/**
	 * WHAT: Whether a tile is certainly deck.
	 * FUNCTION: It must have a floor of its own: a painted or shaped tile, or something lying on it as ground.
	 * WHY: Gear can hang over the side, so gear alone proves nothing. When in doubt the pile stays at your heels.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: true if it has a floor
	 * THROWS: Nothing.
	 */
	private boolean isDeck(int x, int y)
	{
		Tile tile = x < 0 || y < 0 || x >= tiles.length || y >= tiles[x].length ? null : tiles[x][y];
		return tile != null && (tile.getSceneTilePaint() != null || tile.getSceneTileModel() != null
			|| tile.getGroundObject() != null);
	}

	/**
	 * WHAT: The way to the camera.
	 * FUNCTION: Hands out a copy.
	 * WHY: SpotFinder scores tiles behind you.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: {east, north}, one unit long, or {0, 0} when the camera is right above you
	 * THROWS: Nothing.
	 */
	double[] toCamera()
	{
		return camera.clone();
	}

	/**
	 * WHAT: Whether the game knows where you can walk here.
	 * FUNCTION: Checks that there is a walking map.
	 * WHY: Without one there's nothing to choose from.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: true if there is one
	 * THROWS: Nothing.
	 */
	boolean isMapped()
	{
		return flags != null;
	}

	/**
	 * WHAT: A tile's walking flags.
	 * FUNCTION: Reads the map; a tile outside it is completely closed.
	 * WHY: Every check here can then ask about any tile.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the game's CollisionDataFlag bits
	 * THROWS: Nothing.
	 */
	private int flagsAt(int x, int y)
	{
		return flags == null || x < 0 || y < 0 || x >= flags.length || y >= flags[x].length
			? CollisionDataFlag.BLOCK_MOVEMENT_FULL : flags[x][y];
	}

	/**
	 * WHAT: See Ground.
	 * FUNCTION: The tile you go to must be open on the side you come from. A diagonal needs both ways round open too.
	 * WHY: It's the game's own rule for walking.
	 * PRE: As Ground.
	 * POST: Nothing changes.
	 * RETURN: true if you can
	 * THROWS: Nothing.
	 */
	@Override
	public boolean canStep(int x, int y, int dx, int dy)
	{
		if (deckOnly && !isDeck(x + dx, y + dy))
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

	/**
	 * WHAT: Everything that stands on a tile.
	 * FUNCTION: Collects its objects, wall, wall decoration and ground decoration.
	 * WHY: The checks below each look at all of them.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: a new list; empty outside the scene
	 * THROWS: Nothing.
	 */
	private List<TileObject> thingsOn(int x, int y)
	{
		List<TileObject> found = new ArrayList<>();
		if (x < 0 || y < 0 || x >= tiles.length || y >= tiles[x].length || tiles[x][y] == null)
		{
			return found;
		}
		Tile tile = tiles[x][y];
		for (GameObject each : tile.getGameObjects())
		{
			add(found, each);
		}
		add(found, tile.getWallObject());
		add(found, tile.getDecorativeObject());
		add(found, tile.getGroundObject());
		return found;
	}

	/**
	 * WHAT: Adds a thing to a list if there is one.
	 * FUNCTION: Skips null.
	 * WHY: Most tiles have no wall or decoration.
	 * PRE: found isn't null.
	 * POST: found has it, unless it was null.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private static void add(List<TileObject> found, TileObject thing)
	{
		if (thing != null)
		{
			found.add(thing);
		}
	}

	/**
	 * WHAT: The actions you can do on a thing.
	 * FUNCTION: Looks up what it is right now and collects its actions.
	 * WHY: They tell a door from a wall and a bank from a table.
	 * PRE: thing isn't null.
	 * POST: Nothing changes.
	 * RETURN: a new list; empty for scenery
	 * THROWS: Nothing of its own.
	 */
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

	/**
	 * WHAT: Whether a list of actions means you go through it or up to it.
	 * FUNCTION: Tries WAY_THROUGH on each.
	 * WHY: See isWayThrough().
	 * PRE: actions isn't null.
	 * POST: Nothing changes.
	 * RETURN: true if one matches
	 * THROWS: Nothing.
	 */
	static boolean leadsSomewhere(List<String> actions)
	{
		return actions.stream().anyMatch(each -> WAY_THROUGH.matcher(each).matches());
	}

	/**
	 * WHAT: See Ground.
	 * FUNCTION: Checks the actions of everything on the tile.
	 * WHY: See Ground.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: true if one is a way through
	 * THROWS: Nothing of its own.
	 */
	@Override
	public boolean isWayThrough(int x, int y)
	{
		return thingsOn(x, y).stream().anyMatch(each -> leadsSomewhere(actionsOf(each)));
	}

	/**
	 * WHAT: See Ground.
	 * FUNCTION: Counts the ground decoration and the objects you can walk over.
	 * WHY: Whatever is on a tile you can stand on is low: grass, flowers, bones.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: 0 or more
	 * THROWS: Nothing.
	 */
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

	/**
	 * WHAT: See Ground.
	 * FUNCTION: Adds DOOR_SCORE for each way through and THING_SCORE for anything else you use from beside it. What
	 * you're working on now is left out.
	 * WHY: See Ground.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: 0 or more
	 * THROWS: Nothing of its own.
	 */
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

	/**
	 * WHAT: Whether a thing is what you're working on.
	 * FUNCTION: Compares its middle with the middle of your work.
	 * WHY: The pile belongs beside your own tree.
	 * PRE: thing isn't null.
	 * POST: Nothing changes.
	 * RETURN: true if they're less than half a tile apart
	 * THROWS: Nothing.
	 */
	private boolean isWork(TileObject thing)
	{
		LocalPoint middle = thing.getLocalLocation();
		return middle != null && Math.hypot(middle.getX() - work[0] * GameUnits.TILE_SIZE,
			middle.getY() - work[1] * GameUnits.TILE_SIZE) < GameUnits.HALF_TILE;
	}

	/**
	 * WHAT: See Ground.
	 * FUNCTION: The highest corner less the lowest.
	 * WHY: See Ground.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: local units; 0 outside the scene
	 * THROWS: Nothing.
	 */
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

	/**
	 * WHAT: See Ground.
	 * FUNCTION: Finds the middle of the pile on screen. Then it walks towards the camera, three tiles wide, and checks
	 * whether anything's outline covers that point.
	 * WHY: The outline is what you really see, so a thin pole doesn't count as a wall.
	 * PRE: None.
	 * POST: The outlines it needed are remembered.
	 * RETURN: true if something covers it; false when the tile isn't on screen
	 * THROWS: Nothing of its own.
	 */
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

	/**
	 * WHAT: Whether something on a tile covers a point of the screen.
	 * FUNCTION: Checks the outline of each object and wall there.
	 * WHY: See isHidden().
	 * PRE: seen isn't null.
	 * POST: As isHidden().
	 * RETURN: true if one does
	 * THROWS: Nothing of its own.
	 */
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
