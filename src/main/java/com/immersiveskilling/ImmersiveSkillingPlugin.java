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

import com.google.inject.Provides;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Random;
import javax.inject.Inject;
import javax.swing.SwingUtilities;
import net.runelite.api.Actor;
import net.runelite.api.Client;
import net.runelite.api.CollisionData;
import net.runelite.api.CollisionDataFlag;
import net.runelite.api.GameObject;
import net.runelite.api.GameState;
import net.runelite.api.Item;
import net.runelite.api.ItemContainer;
import net.runelite.api.Model;
import net.runelite.api.NPC;
import net.runelite.api.ObjectComposition;
import net.runelite.api.Player;
import net.runelite.api.Scene;
import net.runelite.api.Skill;
import net.runelite.api.Tile;
import net.runelite.api.WorldView;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.events.BeforeRender;
import net.runelite.api.events.GameObjectSpawned;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.ItemContainerChanged;
import net.runelite.api.events.StatChanged;
import net.runelite.api.events.WidgetLoaded;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.NpcID;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.ClientToolbar;
import net.runelite.client.ui.NavigationButton;
import net.runelite.client.ui.overlay.OverlayManager;
import net.runelite.client.util.ImageUtil;

/**
 * WHAT: Immersive Skilling: purely visual effects while you skill. Logs pile up beside you, your
 * catch flies into a basket, ore bounces out of the rock, bars come out of the furnace red-hot,
 * smithed items cool on the anvil, the item you fletch appears in front of you, logs land on the
 * fire, runes burst from the altar, loot flies to you and potions bubble.
 * WHY: Makes skilling feel more alive. Everything is client-side and seen only by you; nothing
 * changes how the game plays and nothing shows information you don't already have.
 * PRE: RuneLite loads it as a plugin. Game events and rendering run on the client thread.
 * POST: Effects are cleared when the plugin stops.
 * RETURN: Not applicable.
 * THROWS: Nothing.
 */
@PluginDescriptor(
	name = "Immersive Skilling",
	description = "Visual only: log piles, catch baskets, ore chunks, red-hot metal, logs on the fire, rune bursts, flying loot, bubbling potions and pops while you skill",
	tags = {"immersive", "visual", "cosmetic", "woodcutting", "fishing", "mining", "smithing", "smelting", "fletching",
		"firemaking", "runecraft", "thieving", "herblore", "skilling"}
)
/**
 * WHAT: Immersive Skilling itself: purely visual effects while you skill. Logs pile up beside the tree, your catch
 * flies into a basket, ore bounces out of the rock, bars come out of the furnace red-hot, logs land on the fire,
 * runes burst from the altar, loot flies to you, potions bubble, and much more.
 *   1. Watch your XP drops (onStatChanged) and your inventory (onItemContainerChanged).
 *   2. When an item arrives, or leaves, close in time to an XP drop, pair them up (match) and work out what you
 *      were doing (Activity.classify).
 *   3. Play that activity's effect (play): props flying, piles growing, particles and an item pop.
 *   4. Every tick, tidy up: clear piles you walked away from, label piles for hovering, cover items that went into
 *      a bag, and play small ambient effects while you keep working.
 * WHY: Skilling is most of the game, and most of it has nothing to look at beyond an XP drop. This makes the work
 * feel physical. It only ever reacts to things the game already told you (your XP and your inventory), never
 * changes anything, and only you can see it.
 * PRE: RuneLite starts and stops it. Every game event arrives on the client thread; the panel calls in from the
 * Swing thread and hops over with clientThread.invokeLater.
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: Nothing.
 */
public class ImmersiveSkillingPlugin extends Plugin
{
	/** This release, for bug reports. A test keeps it equal to runelite-plugin.properties. */
	static final String VERSION = "1.6.0";
	/** XP and the item it gave can arrive a tick apart; they still count as one action. */
	static final int MATCH_TICKS = 1;
	/** Unmatched items are forgotten after this many ticks (a bank withdrawal never matches). */
	static final int PENDING_TICKS = 2;
	/** Piles clear when you're this far away (in tiles) and "Walk away" is chosen. Far enough to move
	 * between the trees or rocks of one spot without losing their piles. */
	static final int WALK_AWAY_TILES = 8;
	/** How many ticks a resource you were working on is remembered after it runs out. */
	private static final int SOURCE_TICKS = 6;
	/** At most this many piles at once; a new one past it shrinks the oldest away. */
	static final int MAX_PILES = 4;
	/** Piles always clear when you're this far away (in tiles). */
	static final int FAR_TILES = 20;
	/** Ambient sparks and chips keep going this long (seconds) after the last item. */
	static final double AMBIENT_SECONDS = 6;
	/** One tile, in the game's local units. */
	private static final int TILE = 128;
	/** On a boat the pile is packed this much closer, so a full pile still fits on your own tile. */
	static final double BOAT_SPREAD = 0.8;
	/** How far behind your feet a pile on a boat sits, in local units (a tile is 128). */
	static final int BOAT_PILE_BACK = 16;
	/** Skills whose items can go straight into a log basket, fish barrel or bag. */
	private static final List<Skill> BAG_SKILLS = Arrays.asList(Skill.WOODCUTTING, Skill.FISHING, Skill.MINING);

	@Inject
	private Client client;
	@Inject
	private ClientThread clientThread;
	@Inject
	private ImmersiveSkillingConfig config;
	@Inject
	private ConfigManager configManager;
	@Inject
	private OverlayManager overlayManager;
	@Inject
	private EffectsOverlay overlay;
	@Inject
	private ClientToolbar clientToolbar;

	private Props props;
	private ImmersiveSkillingPanel panel;
	private NavigationButton navButton;

	// Inventory and XP last seen, to spot what was gained this tick.
	private Map<Integer, Integer> lastInventory;
	private final Map<Skill, Integer> lastXp = new EnumMap<>(Skill.class);
	private final Map<Skill, Integer> lastLevel = new EnumMap<>(Skill.class);
	private final Map<Skill, Integer> xpTick = new EnumMap<>(Skill.class);
	private final List<Gain> pending = new ArrayList<>();
	// What you're wearing, and the tick each item last went on or came off, so a gear swap
	// is never taken for something you made (issue #6).
	private Set<Integer> lastWorn = new HashSet<>();
	private final Map<Integer, Integer> wornChanged = new HashMap<>();
	// The XP drop each skill's last item was matched to, and the last one checked for a bag.
	private final Map<Skill, Integer> matchedXp = new EnumMap<>(Skill.class);
	private final Map<Skill, Integer> checkedXp = new EnumMap<>(Skill.class);
	// The last item each gathering skill gave you, for when the next one goes into a bag instead.
	private final Map<Skill, Integer> lastItem = new EnumMap<>(Skill.class);

	// A pile (or basket) beside each resource you've gathered from, and the one added to last.
	private final List<Pile> piles = new ArrayList<>();
	private Pile lastPile;
	private int nextPileId;

	// The last activity, for ambient effects while you keep working.
	private Activity lastActivity;
	// Which spell the Magic card's "Preview a spell" button plays next.
	private int spellDemo;
	private double lastActivityTime;
	private double targetX;
	private double targetY;
	private LocalPoint lastStandPoint;
	// Minigame hand-ins: the tick of the last one, and how many props flew this tick.
	private int depositTick = -100;
	private int tossTick = -1;
	private int tossCount;
	// The resource you were last working on, for when it runs out on the tick your item arrives.
	private Activity sourceActivity;
	private double[] sourceSeen;
	// The name of that resource ("redwood tree", "sunstone rocks"), and of the last one found.
	private String sourceName;
	private String foundName;
	// Which item each resource gave this session, and where the last item for each skill came from,
	// so a basket or bag replays this resource's item, not the last one you had (issues #17, #18).
	private final Map<String, Integer> resourceItem = new HashMap<>();
	private final Map<Skill, String> itemSource = new EnumMap<>(Skill.class);
	// The last herb picked into your pack and its patch, for a herb sack (issue #19).
	private int lastHerb = -1;
	private double lastHerbX;
	private double lastHerbY;
	// Effects to play a moment from now, such as the imp's puff as it leaves.
	private final List<Later> later = new ArrayList<>();
	private LocalPoint sourceStand;
	private int sourceTick;
	// The last resource that ran out, {middle x, middle y}, and when, so it only plays once.
	private double[] depletedAt;
	private int depletedTick;

	private volatile boolean paused;
	// Rare moments: the dice, the next preview forced rare, and how many you've seen this session.
	private final Random random = new Random();
	private volatile boolean forceRare;
	private volatile int rareCount;
	// The rare moments log for the account you're on, and which account it belongs to.
	private volatile RareLog rareLog = new RareLog();
	private String rareProfile;
	private volatile String status = "";
	private volatile String hint = "";
	private volatile int statusCount;
	private volatile int statusCap;

	/**
	 * WHAT: A small job to run at a set time on the client thread, such as the imp's second puff.
	 * WHY: Particles play the moment they're added, so an effect that needs something to happen a second later
	 * queues it here. onBeforeRender() runs the ones that are due.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	private static final class Later
	{
		final double at;
		final Runnable run;

		/**
		 * WHAT: Makes a job that runs at a given time.
		 * WHY: Added to the later list by effects that need a delay.
		 * PRE: at is in seconds, on the same clock as seconds().
		 * POST: The job exists; it runs once it's in the list and its time comes.
		 * RETURN: Nothing (a constructor).
		 * THROWS: Nothing.
		 */
		Later(double at, Runnable run)
		{
			this.at = at;
			this.run = run;
		}
	}

	/**
	 * WHAT: One pile or basket beside a resource: which activity made it, which resource it belongs to, where it
	 * is, which way it faces, how many items it holds, when it was last added to, and the name of its last item.
	 * WHY: Each tree, rock, fishing spot and patch keeps its own pile, so the plugin keeps a short list of them.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	private static final class Pile
	{
		final int id;
		final Activity activity;
		final String key;
		final double x;
		final double y;
		final int plane;
		final int view;
		final int yaw;
		// How spread out it is: 1 on land, closer on a boat.
		final double spread;
		int count;
		double lastUsed;
		// The last item that landed on it, for the hover label.
		String name = "";

		/**
		 * WHAT: Records a new, empty pile.
		 * WHY: Made by newPile() when the first item from a resource arrives.
		 * PRE: id is unique; (x, y) are local units; yaw is the game's 0-2047 turn; spread is 1 on land and smaller
		 * on a boat.
		 * POST: The pile exists with a count of 0.
		 * RETURN: Nothing (a constructor).
		 * THROWS: Nothing.
		 */
		Pile(int id, Activity activity, String key, double x, double y, int plane, int view, int yaw, double spread)
		{
			this.id = id;
			this.activity = activity;
			this.key = key;
			this.x = x;
			this.y = y;
			this.plane = plane;
			this.view = view;
			this.yaw = yaw;
			this.spread = spread;
		}
	}

	/**
	 * WHAT: One change to your inventory waiting to be matched with an XP drop: the item, how many, which tick,
	 * what left your inventory at the same time, and whether it was used up rather than gained.
	 * WHY: Items and XP don't always arrive in the same order within a tick, so each change waits a moment for its
	 * XP drop. Used items (logs burnt, bones buried, planks built) are recorded too, because those skills only show
	 * up as something leaving.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	static final class Gain
	{
		final int itemId;
		final int quantity;
		final int tick;
		final List<Integer> lost;
		final boolean used;

		/**
		 * WHAT: Records one inventory change.
		 * WHY: Made in onItemContainerChanged() and matched in match().
		 * PRE: quantity is 1 or more; lost is never null (it may be empty).
		 * POST: The change exists; it waits in pending until matched or too old.
		 * RETURN: Nothing (a constructor).
		 * THROWS: Nothing.
		 */
		Gain(int itemId, int quantity, int tick, List<Integer> lost, boolean used)
		{
			this.itemId = itemId;
			this.quantity = quantity;
			this.tick = tick;
			this.lost = lost;
			this.used = used;
		}
	}

	/**
	 * WHAT: Hands RuneLite the plugin's settings so they can be injected wherever they're needed.
	 * WHY: This is how RuneLite's injector knows how to make an ImmersiveSkillingConfig for the plugin and the
	 * overlay.
	 * PRE: Called by RuneLite's injector.
	 * POST: Nothing changes.
	 * RETURN: the settings
	 * THROWS: Nothing.
	 */
	@Provides
	ImmersiveSkillingConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(ImmersiveSkillingConfig.class);
	}

	/**
	 * WHAT: Starts the plugin.
	 *   1. Make the prop manager and add the overlay.
	 *   2. Build the sidebar panel and its button, and show the button if "Sidebar panel" is on.
	 *   3. Start with a clean state.
	 *   4. Load the last item each gathering skill gave you, so a basket or bag works right after you log in.
	 * WHY: RuneLite calls this when the plugin is turned on or the client starts.
	 * PRE: Called by RuneLite.
	 * POST: The plugin is running and listening to game events.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	@Override
	protected void startUp()
	{
		props = new Props(client);
		overlay.clear();
		overlayManager.add(overlay);
		panel = new ImmersiveSkillingPanel(this, config, configManager);
		BufferedImage icon = ImageUtil.loadImageResource(getClass(), "panel_icon.png");
		navButton = NavigationButton.builder()
			.tooltip("Immersive Skilling")
			.icon(icon)
			.priority(9)
			.panel(panel)
			.build();
		if (config.showPanel())
		{
			clientToolbar.addNavigation(navButton);
		}
		resetState();
		lastItem.clear();
		lastItem.put(Skill.WOODCUTTING, config.lastWoodcutting());
		lastItem.put(Skill.FISHING, config.lastFishing());
		lastItem.put(Skill.MINING, config.lastMining());
	}

	/**
	 * WHAT: Stops the plugin and removes everything it made.
	 *   1. Remove the overlay and the sidebar button.
	 *   2. On the client thread, remove every prop and clear the overlay (props may only be touched there).
	 *   3. Forget any inventory changes still waiting.
	 * WHY: Turning the plugin off must leave nothing behind in the world.
	 * PRE: Called by RuneLite.
	 * POST: Nothing the plugin made is left showing.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	@Override
	protected void shutDown()
	{
		overlayManager.remove(overlay);
		if (navButton != null)
		{
			clientToolbar.removeNavigation(navButton);
		}
		Props toClear = props;
		clientThread.invokeLater(() ->
		{
			if (toClear != null)
			{
				toClear.shutDown();
			}
			overlay.clear();
		});
		pending.clear();
	}

	/**
	 * WHAT: Forgets everything the plugin had noticed: your last inventory and XP, the resource you were at,
	 * waiting items, piles, the current activity and the panel's status.
	 * WHY: After logging out or hopping worlds, nothing from before is still true, and an old inventory would make
	 * everything look newly gained.
	 * PRE: Client thread.
	 * POST: The plugin starts fresh on the next event.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void resetState()
	{
		lastInventory = null;
		lastXp.clear();
		lastLevel.clear();
		sourceSeen = null;
		sourceName = null;
		itemSource.clear();
		later.clear();
		xpTick.clear();
		matchedXp.clear();
		checkedXp.clear();
		pending.clear();
		piles.clear();
		lastPile = null;
		lastActivity = null;
		status = "";
		hint = "";
		statusCount = 0;
		statusCap = 0;
	}

	// ---- Events ----------------------------------------------------------------------------

	/**
	 * WHAT: Clears effects when you log out, hop worlds or load a new area.
	 *   1. Nothing to do when you've just logged in.
	 *   2. Otherwise remove every prop, particle and pile, because their positions no longer mean anything.
	 *   3. When only the map is loading (crossing a region, sailing on), keep your XP and inventory, or the next
	 *      item you get would play nothing.
	 *   4. For a logout or hop, forget everything.
	 * WHY: Local positions are only valid for the area that's loaded. A pile left over from the last area would
	 * show up somewhere random.
	 * PRE: Client thread.
	 * POST: Effects are cleared, and state is reset unless only the map reloaded.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		GameState state = event.getGameState();
		if (state == GameState.LOGGED_IN)
		{
			return;
		}
		// Logging out, hopping or loading a new area: local positions are no longer valid.
		clearAll();
		if (state == GameState.LOADING)
		{
			// Only the area changed, not your XP or inventory. Forgetting them here made the first
			// item after every map load (crossing a region, sailing on) play nothing.
			return;
		}
		resetState();
	}

	/**
	 * WHAT: Notices XP drops and level-ups.
	 *   1. Remember the new XP and level for the skill.
	 *   2. If the level went up and level-up moments are on, play one.
	 *   3. If the XP went up (not on the first value after logging in, which is your total), remember the tick.
	 *   4. Agility gives no item, so the XP itself plays the landing effect; Smithing XP may be Giants' Foundry,
	 *      which also has no item.
	 *   5. Try to match waiting items with this XP drop.
	 * WHY: The XP drop is half of how the plugin knows what you just did; the item that arrived is the other half.
	 * PRE: Client thread.
	 * POST: XP, level and tick are recorded; effects may play.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	@Subscribe
	public void onStatChanged(StatChanged event)
	{
		Skill skill = event.getSkill();
		int xp = event.getXp();
		Integer before = lastXp.put(skill, xp);
		Integer levelBefore = lastLevel.put(skill, event.getLevel());
		if (levelBefore != null && event.getLevel() > levelBefore && config.levelUpMoments())
		{
			levelUp(skill, event.getLevel());
		}
		if (before != null && xp > before)
		{
			xpTick.put(skill, client.getTickCount());
			if (skill == Skill.AGILITY)
			{
				// Agility gives no item: the XP itself says you cleared an obstacle.
				agility(xp - before);
			}
			if (skill == Skill.SMITHING)
			{
				// Giants' Foundry gives Smithing XP for each strike, with no item at all.
				foundry();
			}
			match();
		}
	}

	/**
	 * WHAT: Notices the tree or rock you were working on running out: a stump or an empty rock appearing right
	 * where it was.
	 *   1. Skip unless you were gathering from something in the last few ticks and the effect is on.
	 *   2. Check the new object is on the same tile as the resource you were at.
	 *   3. Skip it if it can still be chopped or mined (it grew back, or the area loaded again).
	 *   4. Skip it if this spot already played in the last few ticks, so it only plays once.
	 *   5. Play the tree falling or the rock crumbling.
	 * WHY: When a tree falls or a rock runs out the game swaps it for a stump or an empty rock. That moment
	 * deserved something better than a model blinking.
	 * PRE: Client thread.
	 * POST: A depletion effect may play.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	@Subscribe
	public void onGameObjectSpawned(GameObjectSpawned event)
	{
		GameObject object = event.getGameObject();
		double[] seen = sourceSeen;
		Activity activity = sourceActivity;
		int tick = client.getTickCount();
		if (seen == null || object == null || object.getLocalLocation() == null || !config.enabled() || paused
			|| props == null || tick - sourceTick > SOURCE_TICKS)
		{
			return;
		}
		boolean on = activity == Activity.WOODCUTTING ? config.treeFall() : activity == Activity.MINING && config.rockCrumble();
		LocalPoint p = object.getLocalLocation();
		if (!on || !sameSpot(p.getX(), p.getY(), seen[2], seen[3]))
		{
			return;
		}
		ObjectComposition def = client.getObjectDefinition(object.getId());
		if (def != null && def.getImpostorIds() != null)
		{
			def = def.getImpostor();
		}
		if (def != null && hasAction(def.getActions(), actionsFor(activity)))
		{
			// The tree or rock itself (it grew back, or the area loaded again), not a stump.
			return;
		}
		if (depletedAt != null && tick - depletedTick <= 10 && sameSpot(depletedAt[0], depletedAt[1], seen[2], seen[3]))
		{
			return;
		}
		depletedAt = new double[]{seen[2], seen[3]};
		depletedTick = tick;
		deplete(activity, seen[2], seen[3], (int) seen[4]);
	}

	/**
	 * WHAT: Whether two points are on the same tile, give or take half a tile.
	 * WHY: A stump's position can be a little off the tree's, especially for big trees.
	 * PRE: All values are local units.
	 * POST: Nothing changes.
	 * RETURN: true when they're within half a tile in both directions
	 * THROWS: Nothing.
	 */
	static boolean sameSpot(double ax, double ay, double bx, double by)
	{
		return Math.abs(ax - bx) <= TILE / 2 && Math.abs(ay - by) <= TILE / 2;
	}

	/**
	 * WHAT: A depletion moment. A falling tree puffs dust and chips from its stump while leaves rain down from
	 * where the canopy was; a mined-out rock crumbles into stones, dust and a few sparks. Both get a ring on the
	 * ground.
	 * WHY: Bigger trees and rocks give a bigger effect, so a magic tree falling feels like more than a normal tree.
	 * PRE: Client thread. (x, y) is the resource's middle; size is its width in tiles.
	 * POST: Particles are added.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void deplete(Activity activity, double x, double y, int size)
	{
		Particles p = overlay.getParticles();
		double amount = config.amount().getScale() * Math.max(1, Math.min(2, size));
		if (activity == Activity.WOODCUTTING)
		{
			p.burst(Particles.Kind.DUST, x, y, 20, 14, amount);
			p.burst(Particles.Kind.CHIP, x, y, 50, 8, amount);
			p.burst(Particles.Kind.LEAF, x, y, 150, 10, amount);
			p.burst(Particles.Kind.FALLING_LEAF, x, y, 260, 18, amount);
			p.single(Particles.Kind.RIPPLE, x, y, 0, 0xB4A078, 150 + 40 * size, 1.1);
		}
		else
		{
			p.burst(Particles.Kind.STONE, x, y, 50, 16, amount);
			p.burst(Particles.Kind.DUST, x, y, 40, 14, amount);
			p.burst(Particles.Kind.DUST, x, y, 70, 6, amount);
			p.burst(Particles.Kind.SPARK, x, y, 60, 4, amount);
			p.single(Particles.Kind.RIPPLE, x, y, 0, 0xA0A0A0, 130 + 40 * size, 1.0);
		}
	}

	/**
	 * WHAT: Plays a tree falling or a rock crumbling on the tile in front of you, for the panel's preview buttons.
	 * WHY: So you can see the effect without finding a tree that's about to fall.
	 * PRE: Any thread; it hops to the client thread. Does nothing when you're not logged in.
	 * POST: The effect plays.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void previewDepletion(Activity activity)
	{
		clientThread.invokeLater(() ->
		{
			Player player = client.getLocalPlayer();
			if (client.getGameState() != GameState.LOGGED_IN || player == null || player.getLocalLocation() == null)
			{
				return;
			}
			WorldView wv = viewOf(player);
			overlay.setView(wv.getId(), wv.getPlane());
			double[] face = facing();
			LocalPoint at = player.getLocalLocation();
			deplete(activity, at.getX() + face[0] * TILE, at.getY() + face[1] * TILE, 1);
		});
	}

	/**
	 * WHAT: Notices what arrived in or left your inventory, and what you put on or took off.
	 *   1. If your worn gear changed, note every item that went on or came off, so a gear swap is never mistaken
	 *      for something you made (issue #6).
	 *   2. For the inventory, compare it with last time to find what was lost and what was gained.
	 *   3. A potion with one dose fewer is just a sip, not a new potion (issue #6), so it's skipped.
	 *   4. Each gained item may be a Motherlode sack haul or burnt food; it then waits to be matched with an XP
	 *      drop.
	 *   5. If nothing arrived at all, the lost items may be a minigame hand-in, or a used-up item (a log on the
	 *      fire, a bone on the altar) that waits for its XP.
	 *   6. Try to match.
	 * WHY: The item is the other half of the clue, next to the XP drop.
	 * PRE: Client thread.
	 * POST: Inventory and gear are remembered; changes are queued; effects may play.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	@Subscribe
	public void onItemContainerChanged(ItemContainerChanged event)
	{
		if (event.getContainerId() == InventoryID.WORN)
		{
			// Everything that was or is worn now was just swapped, so it's not a product.
			int tick = client.getTickCount();
			Set<Integer> worn = counts(event.getItemContainer()).keySet();
			for (int id : lastWorn)
			{
				wornChanged.put(id, tick);
			}
			for (int id : worn)
			{
				wornChanged.put(id, tick);
			}
			lastWorn = new HashSet<>(worn);
			return;
		}
		if (event.getContainerId() != InventoryID.INV)
		{
			return;
		}
		Map<Integer, Integer> now = counts(event.getItemContainer());
		Map<Integer, Integer> before = lastInventory;
		lastInventory = now;
		if (before == null)
		{
			return;
		}
		List<Integer> lost = new ArrayList<>();
		for (Map.Entry<Integer, Integer> e : before.entrySet())
		{
			if (now.getOrDefault(e.getKey(), 0) < e.getValue())
			{
				lost.add(e.getKey());
			}
		}
		int tick = client.getTickCount();
		List<String> lostNames = new ArrayList<>();
		for (int id : lost)
		{
			lostNames.add(client.getItemDefinition(id).getName());
		}
		boolean anyGained = false;
		for (Map.Entry<Integer, Integer> e : now.entrySet())
		{
			int gained = e.getValue() - before.getOrDefault(e.getKey(), 0);
			if (gained > 0 && isSip(client.getItemDefinition(e.getKey()).getName(), lostNames))
			{
				// Drinking a dose isn't making a potion (issue #6).
				anyGained = true;
				continue;
			}
			if (gained > 0)
			{
				sackHaul(e.getKey(), gained, tick);
				burnt(e.getKey(), gained);
				pending.add(new Gain(e.getKey(), gained, tick, lost, false));
				anyGained = true;
			}
		}
		if (!anyGained)
		{
			// Nothing arrived: maybe pay-dirt went into the hopper, or a log onto a fire.
			for (int id : lost)
			{
				deposit(id, before.get(id) - now.getOrDefault(id, 0), tick);
			}
			for (int id : lost)
			{
				pending.add(new Gain(id, before.get(id) - now.getOrDefault(id, 0), tick, Collections.emptyList(), true));
			}
		}
		match();
	}

	/**
	 * WHAT: The plugin's once-a-tick housekeeping (a tick is 0.6 seconds).
	 *   1. Drop inventory changes and gear swaps that are too old to match.
	 *   2. Match items for skills that wait until the end of the tick, when a gear swap is known.
	 *   3. Clear piles you walked away from, piles on another floor or boat, and piles that faded. With the imp on,
	 *      the imp collects a pile you walked away from first.
	 *   4. Update the pile labels for hovering, remember the resource you're working, and load the rare log if the
	 *      account changed.
	 *   5. Copy the Ground rings setting to the particles.
	 *   6. Cover items that went into a log basket, fish barrel, bag or herb sack.
	 *   7. Play small ambient effects while you keep working.
	 * WHY: Some things can't be done the moment an event arrives: they need a moment to settle, or they're about
	 * where you are now rather than what just happened.
	 * PRE: Client thread.
	 * POST: Piles, labels and state are up to date; effects may play.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	@Subscribe
	public void onGameTick(GameTick event)
	{
		int tick = client.getTickCount();
		pending.removeIf(g -> tick - g.tick > PENDING_TICKS);
		wornChanged.values().removeIf(t -> tick - t > WORN_TICKS);
		// Items for skills that take any item wait for the end of the tick, when a gear swap is known.
		match(true);
		Player player = client.getLocalPlayer();
		if (player == null || player.getLocalLocation() == null)
		{
			return;
		}
		WorldView wv = viewOf(player);
		overlay.setView(wv.getId(), wv.getPlane());
		LocalPoint at = player.getLocalLocation();
		boolean walkAway = config.clearWhen() == ImmersiveSkillingConfig.ClearWhen.WALK_AWAY;
		double fadeAfter = config.pileFade().getMinutes() * 60.0;
		double clock = seconds();
		Iterator<Pile> each = piles.iterator();
		while (each.hasNext())
		{
			Pile pile = each.next();
			double dist = Math.hypot(at.getX() - pile.x, at.getY() - pile.y) / TILE;
			// Boarding or leaving a boat moves you to another worldview, so the pile can't follow.
			boolean faded = fadeAfter > 0 && clock - pile.lastUsed > fadeAfter;
			if ((walkAway && dist > WALK_AWAY_TILES) || dist > FAR_TILES || wv.getPlane() != pile.plane || wv.getId() != pile.view
				|| faded)
			{
				boolean imp = config.impCollector() && !faded && wv.getPlane() == pile.plane && wv.getId() == pile.view
					&& dist <= FAR_TILES;
				if (imp)
				{
					impCollect(pile.x, pile.y, pile.plane, at);
				}
				// With the imp, the pile waits a moment so it's taken as the imp lands.
				props.dissolvePile(pile.id, seconds() + (imp ? 0.45 : 0));
				each.remove();
				if (pile == lastPile)
				{
					lastPile = null;
					statusCount = 0;
					refreshPanel();
				}
			}
		}
		labelPiles(wv);
		watchSource(player, at, tick);
		syncRareLog();
		overlay.getParticles().rings = config.groundRings();
		bagFallback(player, tick);
		herbSackFallback(player, tick);
		ambient(player, tick);
	}

	/**
	 * WHAT: Plays an item when a gathering skill gave XP but nothing arrived in your inventory.
	 *   1. For each of Woodcutting, Fishing and Mining, look at its latest XP drop once, after the item would have
	 *      arrived.
	 *   2. Skip it if an item was matched to that XP, if it was a minigame hand-in, if you're at Tempoross (issue
	 *      #9: harpooning and loading the cannon give Fishing XP with no catch), or if you aren't working (a
	 *      trawling net catches on its own, so that one doesn't need you to be moving).
	 *   3. If no item has ever been remembered, show a tip in the panel when you carry a basket, barrel or bag.
	 *   4. For Woodcutting and Mining, use the item this tree or rock gives (issues #17 and #18), not just the last
	 *      one you had.
	 *   5. Play it. A resource that never gave you an item still gets its chips or dust, just no item.
	 * WHY: With a log basket, fish barrel or bag open, the item goes straight in, so there's no inventory change to
	 * match. Without this, those players saw no effects at all.
	 * PRE: Client thread; called every tick.
	 * POST: May play one effect per gathering skill, or set the panel's tip.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void bagFallback(Player player, int tick)
	{
		for (Skill skill : BAG_SKILLS)
		{
			Integer xp = xpTick.get(skill);
			if (xp == null || tick - xp <= MATCH_TICKS || xp.equals(checkedXp.get(skill)))
			{
				continue;
			}
			checkedXp.put(skill, xp);
			Integer itemId = lastItem.get(skill);
			// A trawling net catches on its own, so on a boat you needn't be animating.
			boolean trawling = skill == Skill.FISHING && onBoat() && findObjectWithin(8, "trawling net") != null;
			// Filling a Tempoross crate gives Fishing XP, but nothing was caught.
			boolean handedIn = Math.abs(xp - depositTick) <= MATCH_TICKS;
			// So does harpooning Tempoross or loading its cannon (issue #9); real catches there
			// still land in your inventory and are matched the normal way.
			boolean tempoross = skill == Skill.FISHING && atTempoross();
			if (xp.equals(matchedXp.get(skill)) || handedIn || tempoross || (player.getAnimation() == -1 && !trawling))
			{
				continue;
			}
			if (itemId == null || itemId <= 0)
			{
				// Nothing to replay yet: say why in the panel rather than showing nothing at all.
				if (carriesBag(skill))
				{
					setHint(bagHint(skill));
				}
				continue;
			}
			Activity activity = skill == Skill.WOODCUTTING ? Activity.WOODCUTTING
				: skill == Skill.FISHING ? Activity.FISHING : Activity.MINING;
			if (skill != Skill.FISHING)
			{
				itemId = itemHere(skill, activity, player.getLocalLocation(), itemId);
			}
			// A resource that never gave you an item still gets its chips or dust, just no item.
			play(activity, itemId, itemId > 0 ? client.getItemDefinition(itemId).getName() : null, Collections.emptyList(), null, 1);
		}
	}

	/**
	 * WHAT: Which item the tree or rock you're at gives, for an item that went into a bag.
	 *   1. Find the name of the resource you're at, or the one you were just at if it already ran out.
	 *   2. If you can't tell, the last item is the best guess.
	 *   3. If this resource gave you an item earlier this session, use that.
	 *   4. For a tree, use the logs it's known to give by name.
	 *   5. If the last item came from a different resource, show no item rather than the wrong one. If where it
	 *      came from isn't known (it was saved before you logged in), keep using it as before.
	 * WHY: Replaying the last item you had showed teak logs at a redwood (issue #18) and coal at a Sunstone rock
	 * (issue #17).
	 * PRE: Client thread. remembered is the last item that skill gave you.
	 * POST: Nothing changes.
	 * RETURN: the item, or -1 when this resource has never given one the plugin can show
	 * THROWS: Nothing.
	 */
	private int itemHere(Skill skill, Activity activity, LocalPoint at, int remembered)
	{
		String here = resourceAt(at, actionsFor(activity)) != null ? foundName
			: sourceActivity == activity && client.getTickCount() - sourceTick <= SOURCE_TICKS ? sourceName : null;
		if (here == null)
		{
			// Can't tell where you are: the last item is the best guess.
			return remembered;
		}
		Integer known = resourceItem.get(here);
		if (known != null)
		{
			return known;
		}
		int logs = skill == Skill.WOODCUTTING ? Activity.logsFor(here) : -1;
		if (logs > 0)
		{
			return logs;
		}
		String from = itemSource.get(skill);
		// Remembered from before you logged in, its resource isn't known; keep the old behaviour.
		return from == null || from.equals(here) ? remembered : -1;
	}

	/**
	 * WHAT: Plays a harvest when Farming XP comes in at a herb patch but the herb went into a herb sack.
	 *   1. Look at the latest Farming XP once, after the item would have arrived.
	 *   2. Skip it if an item was matched, you aren't working, or you don't carry a herb sack.
	 *   3. Only carry on at a patch you're picking from; planting, composting and raking have no pick action.
	 *   4. If this same patch gave you a herb in your inventory before, show that herb; otherwise show "+1 Herb"
	 *      without an icon, plus the soil.
	 * WHY: With an open herb sack nothing reaches your inventory, so the pops and soil never played (issue #19).
	 * PRE: Client thread; called every tick.
	 * POST: May play one harvest.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void herbSackFallback(Player player, int tick)
	{
		Integer xp = xpTick.get(Skill.FARMING);
		if (xp == null || tick - xp <= MATCH_TICKS || xp.equals(checkedXp.get(Skill.FARMING)))
		{
			return;
		}
		checkedXp.put(Skill.FARMING, xp);
		if (xp.equals(matchedXp.get(Skill.FARMING)) || player.getAnimation() == -1 || !carriesBag(Skill.FARMING))
		{
			return;
		}
		// Only at a patch you're picking: planting, composting and raking have no pick action.
		double[] patch = resourceAt(player.getLocalLocation(), actionsFor(Activity.FARMING));
		if (patch == null)
		{
			return;
		}
		// The same patch keeps giving the same herb; otherwise it's shown without an icon.
		boolean known = lastHerb > 0 && lastHerbX == patch[2] && lastHerbY == patch[3];
		play(Activity.FARMING, known ? lastHerb : -1, known ? client.getItemDefinition(lastHerb).getName() : "Herb",
			Collections.emptyList(), null, 1);
	}

	/**
	 * WHAT: Runs just before each frame is drawn: starts any queued jobs that are due, then moves every prop.
	 * WHY: Props move every frame, not every tick, so they glide smoothly. Running jobs here means a delayed effect
	 * (such as the imp's second puff) starts on the right frame.
	 * PRE: Client thread.
	 * POST: Due jobs have run and props are in their new positions.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	@Subscribe
	public void onBeforeRender(BeforeRender event)
	{
		if (props != null)
		{
			double now = seconds();
			Iterator<Later> due = later.iterator();
			List<Runnable> run = new ArrayList<>();
			while (due.hasNext())
			{
				Later l = due.next();
				if (l.at <= now)
				{
					run.add(l.run);
					due.remove();
				}
			}
			run.forEach(Runnable::run);
			props.update(now);
		}
	}

	/**
	 * WHAT: Clears piles when you open a bank, unless piles are set to clear only at logout.
	 * WHY: Banking usually means you're done with what you gathered, so the piles tidy themselves up.
	 * PRE: Client thread.
	 * POST: Piles may start shrinking away.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	@Subscribe
	public void onWidgetLoaded(WidgetLoaded event)
	{
		if (event.getGroupId() == InterfaceID.BANKMAIN && config.clearWhen() != ImmersiveSkillingConfig.ClearWhen.LOGOUT)
		{
			clearPile();
		}
	}

	/**
	 * WHAT: Reacts to a setting changing.
	 *   1. Ignore settings that belong to other plugins.
	 *   2. Show or hide the sidebar button when "Sidebar panel" changes.
	 *   3. Clear piles when effects are turned off or a pile setting changes, so no pile is left in the old style.
	 *   4. Clear everything when effects are turned off.
	 *   5. Refresh the panel so it shows the new value.
	 * WHY: Settings can change from the panel, RuneLite's settings or another device, and the world should match
	 * straight away.
	 * PRE: Any thread; world changes hop to the client thread.
	 * POST: The panel and the world match the settings.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	@Subscribe
	public void onConfigChanged(ConfigChanged event)
	{
		if (!ImmersiveSkillingConfig.GROUP.equals(event.getGroup()))
		{
			return;
		}
		if ("showPanel".equals(event.getKey()) && navButton != null)
		{
			if (config.showPanel())
			{
				clientToolbar.addNavigation(navButton);
			}
			else
			{
				clientToolbar.removeNavigation(navButton);
			}
		}
		if (!config.enabled() || "logPile".equals(event.getKey()) || "catchBasket".equals(event.getKey())
			|| "oreChunks".equals(event.getKey()) || "harvestPile".equals(event.getKey()) || "pileSize".equals(event.getKey()))
		{
			clientThread.invokeLater(this::clearPile);
		}
		if (!config.enabled())
		{
			clientThread.invokeLater(this::clearAll);
		}
		refreshPanel();
	}

	// ---- Matching XP to items ---------------------------------------------------------------

	/**
	 * WHAT: Tries to match waiting items with XP drops right away.
	 * WHY: The short form used by events. Skills that take any item wait for the end of the tick instead (see the
	 * full match).
	 * PRE: Client thread.
	 * POST: Matched items play their effects.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void match()
	{
		match(false);
	}

	/**
	 * WHAT: Pairs each waiting inventory change with the skill that gave XP in the same tick (or one either side),
	 * and plays its effect.
	 *   1. Find the skill: Magic if it was an item-changing spell, otherwise whichever skill's XP is nearest in
	 *      time.
	 *   2. Skills that count any item, and spells, wait until the end of the tick, when we know whether it was
	 *      really a gear swap.
	 *   3. Drop items you just put on or took off; you didn't make them.
	 *   4. For Smithing, look for a furnace (or the Blast Furnace's bar dispenser) and an anvil nearby.
	 *   5. Work out the activity from the skill, the item and what you're standing next to.
	 *   6. Remember the item for a basket or bag, play the effect, and learn which item this resource gives.
	 * WHY: The game sends the XP drop and the inventory change separately, in either order. Matching them is how
	 * the plugin knows what you actually did.
	 * PRE: Client thread. endOfTick is true when called from onGameTick.
	 * POST: Matched changes are removed from pending and played.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void match(boolean endOfTick)
	{
		if (pending.isEmpty() || xpTick.isEmpty())
		{
			return;
		}
		Iterator<Gain> it = pending.iterator();
		while (it.hasNext())
		{
			Gain gain = it.next();
			// Superheat also gives Smithing XP and String Jewellery Crafting XP, so a spell is
			// recognised first, whichever skill's XP is nearest.
			String spell = spellFor(gain);
			Skill skill = spell != null ? Skill.MAGIC : skillNear(gain.tick);
			if (skill == null || (!endOfTick && (spell != null || takesAnyItem(skill))))
			{
				continue;
			}
			Integer swapped = wornChanged.get(gain.itemId);
			if (swapped != null && Math.abs(swapped - gain.tick) <= WORN_TICKS)
			{
				// You took it off or put it on; you didn't make it.
				it.remove();
				continue;
			}
			String name = client.getItemDefinition(gain.itemId).getName();
			LocalPoint furnace = null;
			LocalPoint anvil = null;
			if (skill == Skill.SMITHING && !gain.used)
			{
				furnace = findObject("furnace");
				if (furnace == null)
				{
					// Blast Furnace bars are collected, with the XP, from the bar dispenser.
					furnace = findObject("bar dispenser");
				}
				anvil = findObject("anvil");
			}
			Activity activity = spell != null ? Activity.SPELLCASTING
				: skill == Skill.SAILING
				? (Activity.sailing(name, names(gain.lost), gain.used) != null ? Activity.SAILING : null)
				: gain.used ? Activity.classifyUsed(skill, name)
				: Activity.classify(skill, name, furnace != null, anvil != null);
			if (activity == null)
			{
				continue;
			}
			it.remove();
			matchedXp.put(skill, xpTick.get(skill));
			if (BAG_SKILLS.contains(skill))
			{
				rememberItem(skill, gain.itemId);
			}
			play(activity, gain.itemId, name, gain.lost, station(activity, furnace, anvil), gain.quantity);
			learnResource(skill, activity, gain.itemId, name);
		}
	}

	/**
	 * WHAT: Remembers which item the resource you just gathered from gave.
	 *   1. Only when the resource is known and belongs to this activity.
	 *   2. For a tree or rock, remember its item and that the skill's last item came from it.
	 *   3. For a grimy herb from a patch, remember the herb and the patch, for a herb sack later.
	 * WHY: So a basket or bag later replays the right item for that tree, rock or herb patch.
	 * PRE: Client thread; called right after the item played, when its resource is known.
	 * POST: The resource's item may be remembered.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void learnResource(Skill skill, Activity activity, int itemId, String name)
	{
		if (sourceActivity != activity || sourceName == null || sourceSeen == null)
		{
			return;
		}
		if (activity == Activity.WOODCUTTING || activity == Activity.MINING)
		{
			resourceItem.put(sourceName, itemId);
			itemSource.put(skill, sourceName);
		}
		else if (activity == Activity.FARMING && name != null && name.toLowerCase(java.util.Locale.ROOT).startsWith("grimy "))
		{
			lastHerb = itemId;
			lastHerbX = sourceSeen[2];
			lastHerbY = sourceSeen[3];
		}
	}

	/**
	 * WHAT: Which item-changing spell an arrived item came from, if Magic XP came with it.
	 * WHY: Superheat, Plank Make, enchants and String Jewellery swap one item for another, and some give other
	 * skills' XP too, so the spell is checked first (see Activity.spell).
	 * PRE: Client thread.
	 * POST: Nothing changes.
	 * RETURN: the spell's kind, or null when it isn't one
	 * THROWS: Nothing.
	 */
	private String spellFor(Gain gain)
	{
		Integer magic = xpTick.get(Skill.MAGIC);
		if (gain.used || magic == null || Math.abs(magic - gain.tick) > MATCH_TICKS)
		{
			return null;
		}
		return Activity.spell(client.getItemDefinition(gain.itemId).getName(), names(gain.lost));
	}

	/**
	 * WHAT: Where an effect comes from or goes to: the furnace, anvil, fire, range, altar, the creature you're
	 * hunting or pickpocketing, a trap or a stall.
	 *   1. Smelting and Smithing use the furnace and anvil already found.
	 *   2. Firemaking looks for a fire or brazier; Cooking for a range or fire; Runecraft and Prayer for an altar.
	 *   3. Hunter uses what you're interacting with, or a trap you can check or reset nearby.
	 *   4. Thieving uses who you're pickpocketing, or a stall or chest you're stealing from.
	 * WHY: The log should land on the fire you're using and loot should fly from the person you robbed, not from
	 * some fixed spot in front of you.
	 * PRE: Client thread.
	 * POST: Nothing changes.
	 * RETURN: the spot, or null to use the tile in front of you
	 * THROWS: Nothing.
	 */
	private LocalPoint station(Activity activity, LocalPoint furnace, LocalPoint anvil)
	{
		switch (activity)
		{
			case SMELTING:
				return furnace;
			case SMITHING:
				return anvil;
			case FIREMAKING:
				return findObject("fire", "brazier");
			case COOKING:
				return findRange();
			case RUNECRAFT:
			case PRAYER:
				// Bones go onto the altar beside you; with none, they're buried.
				return findObject("altar");
			case HUNTER:
			{
				Player player = client.getLocalPlayer();
				Actor target = player == null ? null : player.getInteracting();
				WorldView targetView = target == null ? null : target.getWorldView();
				if (targetView != null && targetView.getId() == viewOf(player).getId())
				{
					// Butterflies and implings are caught with a net in your hand.
					return target.getLocalLocation();
				}
				GameObject trap = workObject(client.getLocalPlayer().getLocalLocation(), "check", "dismantle", "reset");
				return trap != null ? trap.getLocalLocation() : findObject("trap", "snare", "net");
			}
			case THIEVING:
			{
				Player player = client.getLocalPlayer();
				Actor target = player == null ? null : player.getInteracting();
				if (target == null)
				{
					// Stalls and chests aren't someone you interact with; find the one beside you.
					GameObject stall = workObject(player.getLocalLocation(), "steal", "search", "pick");
					return stall != null ? stall.getLocalLocation() : findObject("stall", "chest");
				}
				// A point on another worldview (a boat and the shore) would land in the wrong place.
				WorldView targetView = target.getWorldView();
				return targetView == null || targetView.getId() != viewOf(player).getId() ? null : target.getLocalLocation();
			}
			default:
				return null;
		}
	}

	/**
	 * WHAT: Remembers the last item a gathering skill gave you, and saves it in the settings when it changed.
	 * WHY: So a basket or barrel gets effects even right after logging in.
	 * PRE: Client thread. skill is Woodcutting, Fishing or Mining.
	 * POST: The item is remembered, and saved if it changed.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void rememberItem(Skill skill, int itemId)
	{
		Integer before = lastItem.put(skill, itemId);
		if (before == null || before != itemId)
		{
			String key = skill == Skill.WOODCUTTING ? "lastWoodcutting" : skill == Skill.FISHING ? "lastFishing" : "lastMining";
			configManager.setConfiguration(ImmersiveSkillingConfig.GROUP, key, itemId);
		}
	}

	/**
	 * WHAT: The skill whose latest XP drop is closest in time to a tick, within the matching window.
	 * WHY: An item belongs to the skill that gave XP at the same moment. Skills the plugin doesn't show are
	 * ignored, and Cooking is ignored entirely while all its effects are off.
	 * PRE: Client thread.
	 * POST: Nothing changes.
	 * RETURN: the skill, or null when no shown skill gave XP close enough
	 * THROWS: Nothing.
	 */
	private Skill skillNear(int tick)
	{
		Skill best = null;
		int bestGap = Integer.MAX_VALUE;
		for (Map.Entry<Skill, Integer> e : xpTick.entrySet())
		{
			int gap = Math.abs(e.getValue() - tick);
			// Cooking is off by default; while it is, Cooking XP is ignored entirely.
			boolean on = e.getKey() != Skill.COOKING || cookingOn();
			if (gap <= MATCH_TICKS && gap < bestGap && isShown(e.getKey()) && on)
			{
				best = e.getKey();
				bestGap = gap;
			}
		}
		return best;
	}

	/** An item that went on or came off within this many ticks of arriving is a gear swap. */
	static final int WORN_TICKS = 2;

	/**
	 * WHAT: Whether a skill counts any item that arrives as its product: Fletching, Thieving, Herblore, Crafting,
	 * Farming, Hunter, Sailing and Cooking.
	 * WHY: For these, anything could be the product, so they wait until the end of the tick, when a gear swap would
	 * be known, before matching.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: true for those skills
	 * THROWS: Nothing.
	 */
	static boolean takesAnyItem(Skill skill)
	{
		return skill == Skill.FLETCHING || skill == Skill.THIEVING || skill == Skill.HERBLORE || skill == Skill.CRAFTING
			|| skill == Skill.FARMING || skill == Skill.HUNTER || skill == Skill.SAILING || skill == Skill.COOKING;
	}

	/**
	 * WHAT: Whether an item that arrived is just a potion with one dose fewer, or the empty vial from its last
	 * dose.
	 *   1. Read the dose number in brackets from each name, such as "(3)".
	 *   2. If the new item is the same potion with fewer doses than one that left, it was a sip.
	 *   3. If a Vial arrived as a one-dose potion left, it was the last sip.
	 * WHY: Drinking a potion while you skill is not making one (issue #6), so it must never play a Herblore effect.
	 * PRE: gained is the arrived item's name; lost holds what left. Either may be null.
	 * POST: Nothing changes.
	 * RETURN: true for a sip
	 * THROWS: Nothing.
	 */
	static boolean isSip(String gained, List<String> lost)
	{
		if (gained == null || lost == null)
		{
			return false;
		}
		java.util.regex.Matcher g = DOSE.matcher(gained);
		for (String name : lost)
		{
			java.util.regex.Matcher l = name == null ? null : DOSE.matcher(name);
			if (l == null || !l.matches())
			{
				continue;
			}
			if (g.matches() && g.group(1).equals(l.group(1)) && Integer.parseInt(g.group(2)) < Integer.parseInt(l.group(2)))
			{
				return true;
			}
			if (gained.equals("Vial") && l.group(2).equals("1"))
			{
				return true;
			}
		}
		return false;
	}

	/** A potion's name and its dose in brackets, such as "Prayer potion(3)": group 1 is the name, group 2 the dose. */
	private static final java.util.regex.Pattern DOSE = java.util.regex.Pattern.compile("(.+)\\((\\d)\\)");

	/**
	 * WHAT: Whether the plugin has effects for a skill.
	 * WHY: XP in a skill without effects (such as Attack) must never be matched with an item.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: true for the skills with effects
	 * THROWS: Nothing.
	 */
	static boolean isShown(Skill skill)
	{
		return skill == Skill.WOODCUTTING || skill == Skill.FISHING || skill == Skill.MINING || skill == Skill.SMITHING
			|| skill == Skill.FLETCHING || skill == Skill.FIREMAKING || skill == Skill.RUNECRAFT || skill == Skill.THIEVING
			|| skill == Skill.HERBLORE || skill == Skill.CRAFTING || skill == Skill.PRAYER || skill == Skill.MAGIC
			|| skill == Skill.FARMING || skill == Skill.HUNTER || skill == Skill.AGILITY || skill == Skill.CONSTRUCTION
			|| skill == Skill.SAILING || skill == Skill.COOKING;
	}

	/**
	 * WHAT: The names of the given items, in the same order.
	 * WHY: Most rules work on names (Sailing, spells, cleaned herbs), and the inventory gives item ids.
	 * PRE: Client thread.
	 * POST: Nothing changes.
	 * RETURN: the names
	 * THROWS: Nothing.
	 */
	private List<String> names(List<Integer> ids)
	{
		List<String> out = new ArrayList<>();
		for (int id : ids)
		{
			out.add(client.getItemDefinition(id).getName());
		}
		return out;
	}

	/**
	 * WHAT: How many of each item a container holds, adding up stacks of the same item.
	 * WHY: Comparing two of these is how gains and losses are found.
	 * PRE: container may be null.
	 * POST: Nothing changes.
	 * RETURN: item id to count, empty when there's no container
	 * THROWS: Nothing.
	 */
	private static Map<Integer, Integer> counts(ItemContainer container)
	{
		Map<Integer, Integer> counts = new HashMap<>();
		if (container == null)
		{
			return counts;
		}
		for (Item item : container.getItems())
		{
			if (item.getId() > 0 && item.getQuantity() > 0)
			{
				counts.merge(item.getId(), item.getQuantity(), Integer::sum);
			}
		}
		return counts;
	}

	/**
	 * WHAT: The nearest object within 3 tiles whose name contains one of the given words.
	 * WHY: Finds the furnace, anvil, fire or altar you're using.
	 * PRE: Client thread. words are lower case.
	 * POST: Nothing changes.
	 * RETURN: its location, or null when there isn't one
	 * THROWS: Nothing.
	 */
	private LocalPoint findObject(String... words)
	{
		return findObjectWithin(3, words);
	}

	/**
	 * WHAT: Like findObject, but within any number of tiles.
	 *   1. Look at every tile in a square around you on your floor.
	 *   2. For each object there, use its real name (some objects change what they are, so the current version is
	 *      used).
	 *   3. Keep the closest one whose name contains one of the words.
	 * WHY: Some things are further away, such as a Tempoross crate or a trawling net on a boat.
	 * PRE: Client thread. reach is in tiles; words are lower case.
	 * POST: Nothing changes.
	 * RETURN: its location, or null when there isn't one in reach
	 * THROWS: Nothing.
	 */
	private LocalPoint findObjectWithin(int reach, String... words)
	{
		Player player = client.getLocalPlayer();
		if (player == null || player.getLocalLocation() == null)
		{
			return null;
		}
		WorldView wv = viewOf(player);
		Scene scene = wv.getScene();
		Tile[][][] tiles = scene.getTiles();
		int plane = wv.getPlane();
		int px = player.getLocalLocation().getSceneX();
		int py = player.getLocalLocation().getSceneY();
		LocalPoint best = null;
		int bestDist = Integer.MAX_VALUE;
		for (int x = px - reach; x <= px + reach; x++)
		{
			for (int y = py - reach; y <= py + reach; y++)
			{
				if (x < 0 || y < 0 || x >= tiles[plane].length || y >= tiles[plane][x].length || tiles[plane][x][y] == null)
				{
					continue;
				}
				for (GameObject object : tiles[plane][x][y].getGameObjects())
				{
					if (object == null)
					{
						continue;
					}
					ObjectComposition def = client.getObjectDefinition(object.getId());
					if (def != null && def.getImpostorIds() != null)
					{
						def = def.getImpostor();
					}
					String name = def == null ? null : def.getName();
					if (name != null && containsAny(name.toLowerCase(java.util.Locale.ROOT), words))
					{
						int dist = Math.abs(x - px) + Math.abs(y - py);
						if (dist < bestDist)
						{
							bestDist = dist;
							best = object.getLocalLocation();
						}
					}
				}
			}
		}
		return best;
	}

	/**
	 * WHAT: The worldview you're standing in: the main world, or your Sailing boat.
	 * WHY: On a boat, positions are relative to the boat, so everything has to use the boat's worldview.
	 * PRE: Client thread. player may be null.
	 * POST: Nothing changes.
	 * RETURN: the worldview, falling back to the main world
	 * THROWS: Nothing.
	 */
	private WorldView viewOf(Player player)
	{
		WorldView wv = player == null ? null : player.getWorldView();
		return wv != null ? wv : client.getTopLevelWorldView();
	}

	/**
	 * WHAT: Whether a name contains any of the words.
	 * WHY: Object searches accept several names, such as "fire" or "brazier".
	 * PRE: name and words are lower case.
	 * POST: Nothing changes.
	 * RETURN: true if any word is in the name
	 * THROWS: Nothing.
	 */
	private static boolean containsAny(String name, String[] words)
	{
		for (String word : words)
		{
			if (name.contains(word))
			{
				return true;
			}
		}
		return false;
	}

	// ---- Effects ----------------------------------------------------------------------------

	/**
	 * WHAT: Plays the whole effect for one item made by an activity. This is the plugin's main stage.
	 *   1. Stop if effects are off, paused, or you aren't in the world.
	 *   2. Work out where you are, which way you face, the tile in front of you, the time, and the effect amount.
	 *   3. Roll for a rare moment (only when there is an item or a name to show).
	 *   4. Find where the item really comes from: the tree's trunk, the rock face, the fishing spot, the patch.
	 *   5. Play the activity's own effect: chips and a log onto the pile, a splash and a fish into the basket, ore
	 *      off the rock, a bar out of the furnace, and so on. A gathering effect with no item (-1) plays its
	 *      particles but adds nothing to the pile.
	 *   6. Show the item pop: over you for loot, otherwise on the pile or where it was made.
	 *   7. If it was a rare moment, play the golden flourish; then update the panel.
	 * WHY: Every effect starts here, whether it came from a real item, a bag, a herb sack or a Preview button, so
	 * they all behave the same way.
	 * PRE: Client thread. itemId is the item, or -1 for none; itemName may be null when there is no item. lost
	 * holds what left your inventory. station is the furnace, anvil, fire or altar, or null. quantity is how many
	 * arrived.
	 * POST: Props, particles and a pop may be added, and the panel's status is updated.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void play(Activity activity, int itemId, String itemName, List<Integer> lost, LocalPoint station, int quantity)
	{
		if (!config.enabled() || paused || props == null)
		{
			return;
		}
		Player player = client.getLocalPlayer();
		if (player == null || player.getLocalLocation() == null)
		{
			return;
		}
		WorldView wv = viewOf(player);
		int plane = wv.getPlane();
		overlay.setView(wv.getId(), plane);
		props.setView(wv.getId());
		LocalPoint at = player.getLocalLocation();
		double angle = player.getCurrentOrientation() * Math.PI * 2 / 2048;
		double fx = -Math.sin(angle);
		double fy = -Math.cos(angle);
		double tx = at.getX() + fx * TILE;
		double ty = at.getY() + fy * TILE;
		double now = seconds();
		double amount = config.amount().getScale();
		Particles particles = overlay.getParticles();

		setHint("");
		// Now and then a rare moment: the item turns gold and a flourish of light plays.
		boolean rare = (itemId > 0 || itemName != null) && rollRare();
		props.setGolden(rare);
		lastActivity = activity;
		lastActivityTime = now;
		targetX = station != null ? station.getX() : tx;
		targetY = station != null ? station.getY() : ty;
		lastStandPoint = at;
		// Where a gathered resource really comes from: the trunk, the rock face, the fishing spot,
		// the patch. {x, y} on the side facing you, then the object's middle.
		double[] src = source(activity, at, tx, ty);
		if (activity.isGathering())
		{
			targetX = src[0];
			targetY = src[1];
		}
		String popText = popText(activity, quantity, itemName);

		switch (activity)
		{
			case WOODCUTTING:
				if (config.woodChips())
				{
					// Chips fly off the trunk where your axe bites; leaves fall from the canopy.
					particles.burst(Particles.Kind.CHIP, src[0], src[1], 70, 10, amount);
					particles.burst(Particles.Kind.FALLING_LEAF, src[2], src[3], 230, 3, amount);
				}
				if (config.logPile() && itemId > 0)
				{
					// The log drops from the trunk and tumbles onto the pile.
					addToPile(activity, itemId, at, fx, fy, plane, src[0], src[1], src[2], src[3], (int) src[4], 90, 60, now);
				}
				break;
			case FISHING:
				if (config.splashes())
				{
					// The catch leaps out of the fishing spot itself, with a splash and rings.
					particles.burst(Particles.Kind.DROPLET, src[0], src[1], 0, 12, amount);
					particles.single(Particles.Kind.RIPPLE, src[0], src[1], 0, 0xDCF0FF, 70, 1.0);
					particles.single(Particles.Kind.RIPPLE, src[0], src[1], 0, 0xDCF0FF, 120, 1.4);
				}
				if (config.catchBasket() && itemId > 0)
				{
					addToPile(activity, itemId, at, fx, fy, plane, src[0], src[1], src[2], src[3], (int) src[4], 10, 130, now);
				}
				break;
			case MINING:
				if (config.dustSparks())
				{
					// The rock face takes the hit: dust, sparks and chips fly from it.
					particles.burst(Particles.Kind.DUST, src[0], src[1], 50, 6, amount);
					particles.burst(Particles.Kind.SPARK, src[0], src[1], 60, 10, amount);
					particles.burst(Particles.Kind.STONE, src[0], src[1], 55, 6, amount);
				}
				if (config.oreChunks() && itemId > 0)
				{
					// The ore breaks off the face and bounces onto the heap.
					addToPile(activity, itemId, at, fx, fy, plane, src[0], src[1], src[2], src[3], (int) src[4], 45, 60, now);
				}
				break;
			case SMELTING:
				smelt(itemId, lost, station, at, plane, now, amount);
				break;
			case SMITHING:
			{
				// The bars go from your pack onto the anvil, then the item takes shape on it.
				double d = ingredients(config.smithIngredients(), lost, at, station != null ? station.getX() : tx, station != null ? station.getY() : ty,
					station != null ? 75 : 45, plane, now);
				smith(itemId, station, tx, ty, plane, now + d, amount);
			}
				break;
			case FIREMAKING:
				firemake(itemId, station, at, fx, fy, plane, now, amount);
				break;
			case COOKING:
				cook(itemId, station, at, fx, fy, plane, now, amount);
				break;
			case RUNECRAFT:
				runecraft(itemId, quantity, station, tx, ty, plane, now, amount);
				break;
			case THIEVING:
				thieve(itemId, station, at, tx, ty, plane, now, amount);
				break;
			case HERBLORE:
			{
				// The herb and vial (or the unfinished potion and its secondary) go in first. Cleaning
				// a herb has its own switch (issue #15).
				boolean show = config.cleanedHerbs() || !Activity.isCleanedHerb(itemName, names(lost));
				herblore(itemId, itemName, show, at, fx, fy, plane,
					now + ingredients(show && config.herbIngredients(), lost, at, at.getX() + fx * 80, at.getY() + fy * 80, 60,
						plane, now), amount);
				break;
			}
			case CRAFTING:
				craft(itemId, itemName, at, fx, fy, plane,
					now + ingredients(config.craftIngredients(), lost, at, at.getX() + fx * 80, at.getY() + fy * 80, 60, plane, now), amount);
				break;
			case PRAYER:
				pray(itemId, itemName, station, at, fx, fy, plane, now, amount);
				break;
			case ALCHING:
				alch(itemId, lost, at, plane, now, amount);
				break;
			case SPELLCASTING:
				cast(itemId, itemName, lost, at, plane, now, amount);
				break;
			case FARMING:
				if (config.soilPuffs())
				{
					particles.burst(Particles.Kind.SOIL, src[0], src[1], 10, 10, amount);
				}
				if (config.harvestPile() && itemId > 0)
				{
					// Pulled out of the patch, it pops up and drops onto the heap.
					addToPile(activity, itemId, at, fx, fy, plane, src[0], src[1], src[2], src[3], (int) src[4], 15, 80, now);
				}
				break;
			case HUNTER:
				hunt(itemId, station, at, tx, ty, plane, now, amount);
				break;
			case CONSTRUCTION:
				build(itemId, at, tx, ty, plane, now, amount);
				break;
			case SAILING:
				sail(itemId, itemName, lost, at, fx, fy, plane, now, amount);
				break;
			default:
				fletch(itemId, at, fx, fy, plane,
					now + ingredients(config.fletchIngredients(), lost, at, at.getX() + fx * 80, at.getY() + fy * 80, 60, plane, now), amount);
				break;
		}
		if (config.itemPops() && (itemId > 0 || itemName != null))
		{
			// Loot is shown over you, where it lands; the rest where it was made.
			boolean overYou = activity == Activity.THIEVING || activity == Activity.ALCHING || activity == Activity.HUNTER
				|| activity == Activity.SPELLCASTING;
			boolean onPile = lastPile != null && lastPile.activity == activity && lastPile.lastUsed == now;
			double popX = onPile ? lastPile.x : overYou ? at.getX() : targetX;
			double popY = onPile ? lastPile.y : overYou ? at.getY() : targetY;
			overlay.addPop(new EffectsOverlay.Pop(itemId, popText, popX, popY, plane, now));
		}
		props.setGolden(false);
		if (rare)
		{
			rareFlourish(activity, itemName, at, plane, now, amount);
		}
		updateStatus(activity);
	}

	/**
	 * WHAT: Adds an item to the right pile: the log tumbles off the trunk onto its tree's stack, the fish leaps
	 * into its spot's basket, the ore bounces onto its rock's heap.
	 *   1. Find this resource's pile, or start a new one (on a boat there is one pile on your deck).
	 *   2. Pick the pile's shape: a basket for fish, a stack for logs, a heap for everything else.
	 *   3. Find the next free slot, turned to match the way the pile faces. A full pile still takes the item: it
	 *      lands on top and sinks in.
	 *   4. Make everything already on the pile hop as the new item lands.
	 *   5. Launch the item from where it came from, bouncing as it lands, and count it on the pile.
	 * WHY: Each resource keeps its own pile, and watching it grow is the most satisfying part of gathering.
	 * PRE: Client thread. (fromX, fromY, fromZ) is where the item starts; (midX, midY) and size describe the
	 * resource (size 0 when there isn't one); peak is how high it arcs; now is the time in seconds.
	 * POST: The item flies onto its pile; the pile's count, name and last-used time are updated.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void addToPile(Activity activity, int itemId, LocalPoint at, double fx, double fy, int plane,
		double fromX, double fromY, double midX, double midY, int size, double fromZ, double peak, double now)
	{
		int cap = config.pileSize().getCount();
		boolean boat = onBoat();
		String key = pileKey(activity, boat, size, midX, midY, plane, props.getView());
		Pile pile = null;
		for (Pile each : piles)
		{
			if (each.key.equals(key))
			{
				pile = each;
			}
		}
		if (pile == null)
		{
			pile = newPile(activity, key, at, fx, fy, plane, midX, midY, size, boat, now);
		}
		pile.lastUsed = now;
		pile.name = client.getItemDefinition(itemId).getName();
		lastPile = pile;
		PileLayout.Shape shape = activity == Activity.FISHING ? PileLayout.Shape.BASKET
			: activity == Activity.WOODCUTTING ? PileLayout.Shape.STACK : PileLayout.Shape.HEAP;
		boolean full = pile.count >= cap;
		// A full pile still takes the new item: it lands on top, then sinks in.
		int[] slot = PileLayout.slot(shape, full ? cap - 1 : pile.count, cap);
		double angle = pile.yaw * Math.PI * 2 / 2048;
		double cos = Math.cos(angle);
		double sin = Math.sin(angle);
		double toX = pile.x + (slot[0] * cos - slot[1] * sin) * pile.spread;
		double toY = pile.y + (slot[0] * sin + slot[1] * cos) * pile.spread;
		double toZ = slot[2] + (full ? PileLayout.LAYER_HEIGHT : 0);
		int orientation = (slot[3] + pile.yaw) & 2047;
		// Everything already on this pile hops as the new item lands.
		props.nudgePile(pile.id, now + 0.5);
		Model model = props.itemModel(itemId, 128, 0);
		Props.Prop p = props.launch(model, full ? Props.Group.FLOATING : Props.Group.PILE, plane, fromX, fromY, fromZ, toX, toY,
			toZ, peak, 0.55, true, orientation, now);
		if (p == null)
		{
			return;
		}
		Props.resize(p, itemId, 128, 0, full ? 0.35 : 0);
		if (full)
		{
			p.expires = now + 1.0;
		}
		else
		{
			p.pile = pile.id;
			pile.count++;
		}
	}

	/**
	 * WHAT: Which pile an item goes on: one per resource (the tree, rock, fishing spot or patch it came from), one
	 * on your deck when you're on a boat, or one beside you when there's no resource.
	 * WHY: Moving between trees should give each tree its own pile instead of one shared heap.
	 * PRE: midX and midY are the resource's middle in local units; size is 0 when there's no resource.
	 * POST: Nothing changes.
	 * RETURN: the key, the same for every item from the same resource
	 * THROWS: Nothing.
	 */
	static String pileKey(Activity activity, boolean boat, int size, double midX, double midY, int plane, int view)
	{
		if (boat)
		{
			return activity + ":boat:" + view;
		}
		if (size <= 0)
		{
			return activity + ":here:" + plane + ":" + view;
		}
		return activity + ":" + (int) Math.floor(midX / TILE) + "," + (int) Math.floor(midY / TILE) + ":" + plane + ":" + view;
	}

	/**
	 * WHAT: Starts a new pile.
	 *   1. If there are already four piles, shrink the oldest away to make room.
	 *   2. Pick the spot: on your own tile on a boat, beside the resource on land, or a free tile beside and behind
	 *      you when there's no resource or no room.
	 *   3. Face it the way you're facing, packed a little closer on a boat.
	 *   4. For Fishing, pop an empty basket into place.
	 * WHY: A pile must never land in a wall, a tree or the sea, and on a raft the tile behind you is the sea (issue
	 * #2).
	 * PRE: Client thread.
	 * POST: A new pile is added to the list.
	 * RETURN: the new pile
	 * THROWS: Nothing.
	 */
	private Pile newPile(Activity activity, String key, LocalPoint at, double fx, double fy, int plane, double midX,
		double midY, int size, boolean boat, double now)
	{
		if (piles.size() >= MAX_PILES)
		{
			Pile oldest = piles.get(0);
			for (Pile each : piles)
			{
				if (each.lastUsed < oldest.lastUsed)
				{
					oldest = each;
				}
			}
			props.dissolvePile(oldest.id, now);
			piles.remove(oldest);
		}
		double[] spot = null;
		if (boat)
		{
			// On a boat, your own tile, so it stays on the deck of every boat from a raft up
			// (issue #2: on a raft the tile behind you is the sea).
			spot = boatPileSpot(at.getX(), at.getY(), fx, fy);
		}
		else if (size > 0)
		{
			spot = besideResource(at, midX, midY, size);
		}
		if (spot == null)
		{
			// A free tile beside and behind you: never in a wall, a tree or the water.
			spot = pileSpot(at, fx, fy);
		}
		Player player = client.getLocalPlayer();
		int yaw = player == null ? 0 : player.getCurrentOrientation();
		Pile pile = new Pile(nextPileId++, activity, key, spot[0], spot[1], plane, props.getView(), yaw, boat ? BOAT_SPREAD : 1);
		piles.add(pile);
		if (activity == Activity.FISHING)
		{
			Model basket = props.itemModel(ItemID.BASKET_EMPTY, 200, 0);
			Props.Prop b = props.launch(basket, Props.Group.BASKET, plane, pile.x, pile.y, 0, pile.x, pile.y, 0, 0, 0.01, false,
				yaw, now);
			if (b != null)
			{
				b.golden = false;
				b.pile = pile.id;
				// The basket pops into place.
				Props.resize(b, ItemID.BASKET_EMPTY, 200, 0.25, 0);
			}
		}
		return pile;
	}

	/**
	 * WHAT: The way you're facing, as a direction one unit long.
	 * WHY: Effects play in front of you and piles go behind you, so the direction is needed everywhere.
	 * PRE: Client thread.
	 * POST: Nothing changes.
	 * RETURN: {x, y}, pointing straight ahead (south if you're not in the world)
	 * THROWS: Nothing.
	 */
	private double[] facing()
	{
		Player player = client.getLocalPlayer();
		double angle = player == null ? 0 : player.getCurrentOrientation() * Math.PI * 2 / 2048;
		return new double[]{-Math.sin(angle), -Math.cos(angle)};
	}

	/**
	 * WHAT: The middle of a free tile right beside a resource, closest to you.
	 *   1. Read which tiles can be walked on from the game's collision map.
	 *   2. Note the tiles other piles already use.
	 *   3. Ask PileLayout for the best tile beside the resource.
	 * WHY: Each resource's pile sits where it grew, never on another pile and never in a wall or the water.
	 * PRE: Client thread. (midX, midY) is the resource's middle; size is its width in tiles.
	 * POST: Nothing changes.
	 * RETURN: {x, y} in local units, or null when there's no free tile
	 * THROWS: Nothing.
	 */
	private double[] besideResource(LocalPoint at, double midX, double midY, int size)
	{
		WorldView wv = viewOf(client.getLocalPlayer());
		CollisionData[] maps = wv.getCollisionMaps();
		int plane = wv.getPlane();
		if (maps == null || plane < 0 || plane >= maps.length || maps[plane] == null)
		{
			return null;
		}
		int[][] flags = maps[plane].getFlags();
		java.util.Set<Long> taken = new java.util.HashSet<>();
		for (Pile each : piles)
		{
			taken.add(PileLayout.key((int) Math.floor(each.x / TILE), (int) Math.floor(each.y / TILE)));
		}
		int[] tile = PileLayout.tileBeside(midX, midY, size, at.getSceneX(), at.getSceneY(),
			(x, y) -> x < 0 || y < 0 || x >= flags.length || y >= flags[x].length
				|| (flags[x][y] & CollisionDataFlag.BLOCK_MOVEMENT_FULL) != 0, taken);
		return tile == null ? null : new double[]{tile[0] * TILE + TILE / 2.0, tile[1] * TILE + TILE / 2.0};
	}

	/**
	 * WHAT: What you used flies from you into what you're making: bars onto the anvil, the herb and vial into the
	 * potion, logs under the knife, the uncut gem under the chisel.
	 *   1. Do nothing if this skill's "Ingredients fly in" switch is off (issue #13).
	 *   2. Launch up to two of the items that left your inventory, spinning, from you to where the product appears,
	 *      one just after the other.
	 *   3. They never turn gold; only the product of a rare moment does.
	 *   4. Say how long they take, so the product can appear just as they arrive.
	 * WHY: The product appearing out of nothing skipped half the story. Now you see the ingredients go in, then the
	 * product come out.
	 * PRE: Client thread. show is the skill's switch; lost holds what left your inventory; (x, y, z) is where the
	 * product appears, z above the ground.
	 * POST: Up to two small props are added.
	 * RETURN: how long until they arrive, in seconds (0 when nothing went in)
	 * THROWS: Nothing.
	 */
	private double ingredients(boolean show, List<Integer> lost, LocalPoint at, double x, double y, double z, int plane,
		double now)
	{
		if (!show)
		{
			return 0;
		}
		int shown = 0;
		for (int id : lost)
		{
			if (shown >= 2)
			{
				break;
			}
			Props.Prop p = props.launch(props.itemModel(id, 90, 0), Props.Group.FLOATING, plane, at.getX(), at.getY(), 70, x, y, z,
				30, 0.28, false, 0, now + shown * 0.06);
			if (p != null)
			{
				// Only the product of a rare moment turns gold, not what went into it.
				p.golden = false;
				p.spinPerSecond = 500;
				p.expires = now + 0.28 + shown * 0.06;
				Props.resize(p, id, 90, 0.08, 0.1);
				shown++;
			}
		}
		return shown == 0 ? 0 : 0.3 + (shown - 1) * 0.06;
	}

	/**
	 * WHAT: Where a gathered item comes from.
	 *   1. For Fishing, the fishing spot you're fishing at, or your trawling net on a boat.
	 *   2. For trees, rocks and patches, the side of the one you're working that faces you, remembered for later.
	 *   3. If it has already run out (most rocks go on the tick your ore arrives), use the one you were just
	 *      working on.
	 *   4. Otherwise, the tile in front of you.
	 * WHY: Everything used to start from the tile in front of you, but a big yew's trunk or a fishing spot two
	 * tiles out are somewhere else.
	 * PRE: Client thread. (tx, ty) is the tile in front of you, used when nothing is found.
	 * POST: Nothing changes.
	 * RETURN: {x, y, middle x, middle y, size in tiles (0 when nothing was found)} in local units
	 * THROWS: Nothing.
	 */
	private double[] source(Activity activity, LocalPoint at, double tx, double ty)
	{
		switch (activity)
		{
			case FISHING:
			{
				Player player = client.getLocalPlayer();
				Actor spot = player == null ? null : player.getInteracting();
				WorldView spotView = spot == null ? null : spot.getWorldView();
				if (spotView != null && spotView.getId() == viewOf(player).getId() && spot.getLocalLocation() != null)
				{
					LocalPoint s = spot.getLocalLocation();
					return new double[]{s.getX(), s.getY(), s.getX(), s.getY(), 1};
				}
				// Trawling from a boat: the catch comes up out of your net.
				LocalPoint net = onBoat() ? findObjectWithin(8, "trawling net") : null;
				return net != null ? new double[]{net.getX(), net.getY(), net.getX(), net.getY(), 1} : new double[]{tx, ty, tx, ty, 0};
			}
			default:
				break;
		}
		String[] actions = actionsFor(activity);
		double[] found = actions == null ? null : resourceAt(at, actions);
		if (found != null)
		{
			rememberSource(activity, at, found);
			return found;
		}
		// Gauntlet deposits and roots, and most rocks, run out on the tick your item arrives, so
		// the resource is gone; use the one you were just working on (or every last item from
		// every rock landed on one shared pile).
		boolean same = sourceSeen != null && sourceActivity == activity && at.equals(sourceStand)
			&& client.getTickCount() - sourceTick <= SOURCE_TICKS;
		return same ? sourceSeen : new double[]{tx, ty, tx, ty, 0};
	}

	/**
	 * WHAT: The right-click actions of the resource an activity gathers from.
	 * WHY: Trees say "Chop down" (Gauntlet roots "Cut"), rocks "Mine", and patches "Harvest", "Pick" or "Dig". This
	 * is how the plugin finds the resource you're working.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the lower case starts of the actions, or null when the activity has no such resource
	 * THROWS: Nothing.
	 */
	static String[] actionsFor(Activity activity)
	{
		switch (activity)
		{
			case WOODCUTTING:
				return new String[]{"chop", "cut"};
			case MINING:
				return new String[]{"mine"};
			case FARMING:
				return new String[]{"harvest", "pick", "dig"};
			default:
				return null;
		}
	}

	/**
	 * WHAT: The resource beside you with one of the given actions: the side facing you, its middle and its size. It
	 * also notes the resource's name.
	 * WHY: Shared by source(), the watch kept while you work, and the bag and herb sack checks. The name is what
	 * lets a basket replay the right tree's logs.
	 * PRE: Client thread. actions may be null.
	 * POST: foundName holds the resource's name when one is found.
	 * RETURN: {x, y, middle x, middle y, size}, or null when there isn't one
	 * THROWS: Nothing.
	 */
	private double[] resourceAt(LocalPoint at, String[] actions)
	{
		GameObject object = actions == null ? null : workObject(at, actions);
		if (object == null || object.getLocalLocation() == null)
		{
			return null;
		}
		ObjectComposition def = client.getObjectDefinition(object.getId());
		if (def != null && def.getImpostorIds() != null)
		{
			def = def.getImpostor();
		}
		foundName = def == null || def.getName() == null ? null : def.getName().toLowerCase(java.util.Locale.ROOT);
		double cx = object.getLocalLocation().getX();
		double cy = object.getLocalLocation().getY();
		int size = Math.max(1, Math.max(object.sizeX(), object.sizeY()));
		double[] e = edge(cx, cy, size, at.getX(), at.getY());
		return new double[]{e[0], e[1], cx, cy, size};
	}

	/**
	 * WHAT: Remembers the resource you're working: which activity, its name, where it is, where you stood and when.
	 * WHY: A rock that gives one ore is often gone by the time that ore arrives; remembering it a tick earlier
	 * keeps the ore landing on that rock's pile.
	 * PRE: Client thread.
	 * POST: The remembered resource is updated.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void rememberSource(Activity activity, LocalPoint at, double[] found)
	{
		sourceActivity = activity;
		sourceName = foundName;
		sourceSeen = found;
		sourceStand = at;
		sourceTick = client.getTickCount();
	}

	/**
	 * WHAT: While you keep chopping, mining or picking, keeps remembering the resource you're at.
	 * WHY: So the resource is known even on the tick it runs out, when it's already gone.
	 * PRE: Client thread; called every tick.
	 * POST: The remembered resource may be updated.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void watchSource(Player player, LocalPoint at, int tick)
	{
		String[] actions = lastActivity == null ? null : actionsFor(lastActivity);
		if (actions == null || player.getAnimation() == -1 || tick - xpTick.getOrDefault(lastActivity == Activity.MINING
			? Skill.MINING : lastActivity == Activity.FARMING ? Skill.FARMING : Skill.WOODCUTTING, -100) > 100)
		{
			return;
		}
		double[] found = resourceAt(at, actions);
		if (found != null)
		{
			rememberSource(lastActivity, at, found);
		}
	}

	/**
	 * WHAT: Hands the overlay a hover label for each pile you can see: how many, and of what.
	 * WHY: Hovering a pile tells you how much you've gathered there. With "Pile count on hover" off, the list is
	 * empty.
	 * PRE: Client thread; called every tick.
	 * POST: The overlay's labels are replaced.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void labelPiles(WorldView wv)
	{
		List<EffectsOverlay.PileLabel> labels = new ArrayList<>();
		if (config.pileHover())
		{
			for (Pile pile : piles)
			{
				if (pile.count > 0 && pile.plane == wv.getPlane() && pile.view == wv.getId())
				{
					labels.add(new EffectsOverlay.PileLabel(pile.x, pile.y, pileText(pile.count, pile.name)));
				}
			}
		}
		overlay.setPileLabels(labels);
	}

	/**
	 * WHAT: A pile's hover text, such as "23 Yew logs".
	 * WHY: Kept on its own so it can be tested.
	 * PRE: name may be null or empty.
	 * POST: Nothing changes.
	 * RETURN: the text, or "23 here" when there's no name
	 * THROWS: Nothing.
	 */
	static String pileText(int count, String name)
	{
		return name == null || name.isEmpty() ? count + " here" : count + " " + name;
	}

	/**
	 * WHAT: A level-up moment: a golden glow, glints, rising motes and sparks around you, and your new level rising
	 * over you.
	 * WHY: A level is worth celebrating. It plays on top of the game's own fireworks and never replaces them.
	 * PRE: Client thread.
	 * POST: Particles and a pop are added.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void levelUp(Skill skill, int level)
	{
		Player player = client.getLocalPlayer();
		if (!config.enabled() || paused || props == null || player == null || player.getLocalLocation() == null)
		{
			return;
		}
		WorldView wv = viewOf(player);
		overlay.setView(wv.getId(), wv.getPlane());
		LocalPoint at = player.getLocalLocation();
		double x = at.getX();
		double y = at.getY();
		double amount = config.amount().getScale();
		Particles particles = overlay.getParticles();
		particles.single(Particles.Kind.GLOW, x, y, 90, 0xFFD24A, 180, 1.4);
		particles.burst(Particles.Kind.GLINT, x, y, 120, 16, amount);
		particles.burst(Particles.Kind.MOTE, x, y, 20, 18, amount);
		particles.burst(Particles.Kind.SPARK, x, y, 100, 10, amount);
		overlay.addPop(new EffectsOverlay.Pop(-1, levelUpText(skill, level), x, y, wv.getPlane(), seconds()));
	}

	/**
	 * WHAT: The level-up pop's text, such as "Woodcutting level 70".
	 * WHY: Kept on its own so it can be tested.
	 * PRE: skill is not null.
	 * POST: Nothing changes.
	 * RETURN: the text
	 * THROWS: Nothing.
	 */
	static String levelUpText(Skill skill, int level)
	{
		return skill.getName() + " level " + level;
	}

	/**
	 * WHAT: Plays a level-up moment where you stand, for the panel's preview button.
	 * WHY: So you can see it before deciding to turn it on.
	 * PRE: Any thread; it hops to the client thread. Does nothing when you're not logged in.
	 * POST: The effect plays.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void previewLevelUp()
	{
		clientThread.invokeLater(() ->
		{
			if (client.getGameState() == GameState.LOGGED_IN)
			{
				levelUp(Skill.WOODCUTTING, 99);
			}
		});
	}

	/**
	 * WHAT: The object within two tiles that has one of the given right-click actions, preferring the one in front
	 * of you.
	 *   1. Look at every object in a 5 by 5 square around the spot.
	 *   2. Keep those with a matching action (using the object's current version, since some change).
	 *   3. Score each by distance, with a bonus for being in front of you, and keep the best.
	 * WHY: Finds the tree, rock, patch, trap or stall you're working. When there are several, the one you're facing
	 * is almost always the right one.
	 * PRE: Client thread. actions are lower case starts.
	 * POST: Nothing changes.
	 * RETURN: the object, or null when there isn't one
	 * THROWS: Nothing.
	 */
	private GameObject workObject(LocalPoint at, String... actions)
	{
		Player player = client.getLocalPlayer();
		if (player == null || at == null)
		{
			return null;
		}
		WorldView wv = viewOf(player);
		Tile[][][] tiles = wv.getScene().getTiles();
		int plane = wv.getPlane();
		int px = at.getSceneX();
		int py = at.getSceneY();
		double angle = player.getCurrentOrientation() * Math.PI * 2 / 2048;
		double fx = -Math.sin(angle);
		double fy = -Math.cos(angle);
		GameObject best = null;
		double bestScore = Double.MAX_VALUE;
		for (int x = px - 2; x <= px + 2; x++)
		{
			for (int y = py - 2; y <= py + 2; y++)
			{
				if (x < 0 || y < 0 || x >= tiles[plane].length || y >= tiles[plane][x].length || tiles[plane][x][y] == null)
				{
					continue;
				}
				for (GameObject object : tiles[plane][x][y].getGameObjects())
				{
					if (object == null || object.getLocalLocation() == null)
					{
						continue;
					}
					ObjectComposition def = client.getObjectDefinition(object.getId());
					if (def != null && def.getImpostorIds() != null)
					{
						def = def.getImpostor();
					}
					if (def == null || !hasAction(def.getActions(), actions))
					{
						continue;
					}
					double dx = object.getLocalLocation().getX() - at.getX();
					double dy = object.getLocalLocation().getY() - at.getY();
					double d = Math.hypot(dx, dy);
					// Nearest wins; one in front of you beats one behind.
					double score = d - (d > 0 ? (dx * fx + dy * fy) / d * 48 : 0);
					if (score < bestScore)
					{
						bestScore = score;
						best = object;
					}
				}
			}
		}
		return best;
	}

	/**
	 * WHAT: Whether any of an object's right-click actions starts with one of the wanted words.
	 * WHY: "Chop down" and "Chop" should both count as chopping, and the game's capitals vary.
	 * PRE: actions may be null or hold nulls; wanted are lower case.
	 * POST: Nothing changes.
	 * RETURN: true when one matches
	 * THROWS: Nothing.
	 */
	static boolean hasAction(String[] actions, String... wanted)
	{
		if (actions == null)
		{
			return false;
		}
		for (String a : actions)
		{
			if (a == null)
			{
				continue;
			}
			String lower = a.toLowerCase(java.util.Locale.ROOT);
			for (String w : wanted)
			{
				if (lower.startsWith(w))
				{
					return true;
				}
			}
		}
		return false;
	}

	/**
	 * WHAT: The point on an object's edge facing you, from its middle and its size.
	 * WHY: A big tree's logs come off its trunk on your side, not out of the middle of it.
	 * PRE: All points are local units; size is in tiles.
	 * POST: Nothing changes.
	 * RETURN: {x, y} of that point, or the middle when you're standing on it
	 * THROWS: Nothing.
	 */
	static double[] edge(double cx, double cy, int size, double px, double py)
	{
		double dx = px - cx;
		double dy = py - cy;
		double d = Math.hypot(dx, dy);
		if (d < 1)
		{
			return new double[]{cx, cy};
		}
		double reach = Math.min(d, Math.max(1, size) * TILE / 2.0 - 16);
		return new double[]{cx + dx / d * reach, cy + dy / d * reach};
	}

	/**
	 * WHAT: Where a pile goes on a boat: on your own tile, just behind your feet.
	 * WHY: On a raft every other tile is the sea (issue #2), so the pile stays on the one tile you know is deck.
	 * PRE: (x, y) is where you stand; (fx, fy) is the way you face.
	 * POST: Nothing changes.
	 * RETURN: {x, y} in local units
	 * THROWS: Nothing.
	 */
	static double[] boatPileSpot(double x, double y, double fx, double fy)
	{
		return new double[]{x - fx * BOAT_PILE_BACK, y - fy * BOAT_PILE_BACK};
	}

	/**
	 * WHAT: Whether you're standing on a boat rather than in the main world.
	 * WHY: Boats have their own worldview, which changes where piles go and how they're packed.
	 * PRE: Client thread.
	 * POST: Nothing changes.
	 * RETURN: true on a boat
	 * THROWS: Nothing.
	 */
	private boolean onBoat()
	{
		Player player = client.getLocalPlayer();
		WorldView wv = player == null ? null : player.getWorldView();
		return wv != null && !wv.isTopLevel();
	}

	/**
	 * WHAT: The middle of a free tile beside and behind you, for a pile with no resource.
	 *   1. Read which tiles can be walked on from the game's collision map.
	 *   2. Ask PileLayout for the best free tile around you.
	 *   3. If the map can't be read or every tile is blocked, fall back to a spot behind and to the left.
	 * WHY: A pile in a wall, a tree or the water looked broken.
	 * PRE: Client thread. (fx, fy) is the way you face.
	 * POST: Nothing changes.
	 * RETURN: {x, y} in local units
	 * THROWS: Nothing.
	 */
	private double[] pileSpot(LocalPoint at, double fx, double fy)
	{
		double[] fallback = {at.getX() - fx * 90 - fy * 90, at.getY() - fy * 90 + fx * 90};
		WorldView wv = viewOf(client.getLocalPlayer());
		CollisionData[] maps = wv.getCollisionMaps();
		int plane = wv.getPlane();
		if (maps == null || plane < 0 || plane >= maps.length || maps[plane] == null)
		{
			return fallback;
		}
		int[][] flags = maps[plane].getFlags();
		int[] tile = PileLayout.freeTile(at.getSceneX(), at.getSceneY(), (int) Math.round(fx), (int) Math.round(fy),
			(x, y) -> x < 0 || y < 0 || x >= flags.length || y >= flags[x].length
				|| (flags[x][y] & CollisionDataFlag.BLOCK_MOVEMENT_FULL) != 0);
		if (tile == null)
		{
			return fallback;
		}
		return new double[]{tile[0] * TILE + TILE / 2.0, tile[1] * TILE + TILE / 2.0};
	}

	/**
	 * WHAT: An item's model at every heat, from normal (0) up to fully glowing.
	 * WHY: A cooling item steps through these, from the last (hottest) back to the first.
	 * PRE: Client thread.
	 * POST: Nothing changes.
	 * RETURN: HEAT_STEPS + 1 models (any may be null if the item has no model)
	 * THROWS: Nothing.
	 */
	private Model[] heatModels(int itemId)
	{
		Model[] models = new Model[Props.HEAT_STEPS + 1];
		for (int i = 0; i <= Props.HEAT_STEPS; i++)
		{
			models[i] = props.itemModel(itemId, 128, i);
		}
		return models;
	}

	/**
	 * WHAT: Smelting: your ore flies into the furnace, embers rise, and the bar slides out red-hot and cools.
	 *   1. Aim at the furnace's mouth on your side, not its middle.
	 *   2. If "Ingredients fly in" is on, throw up to two of the ores and coal you used into the furnace.
	 *   3. Puff embers and a warm glow at the mouth if sparks are on.
	 *   4. With "Piles for made items" on, the bar lands on a pile beside the furnace instead (issue #8).
	 *   5. Otherwise, with hot metal on, the bar slides out towards you glowing, cools on the ground, then goes
	 *      into your pack.
	 * WHY: Smelting is a long, quiet grind; seeing ore go in and a glowing bar come out makes it feel like a forge.
	 * PRE: Client thread. lost holds the ore and coal that left; furnace may be null (the tile in front is used).
	 * POST: Props and particles are added.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void smelt(int barId, List<Integer> lost, LocalPoint furnace, LocalPoint at, int plane, double now, double amount)
	{
		double fx = furnace != null ? furnace.getX() : targetX;
		double fy = furnace != null ? furnace.getY() : targetY;
		if (furnace != null)
		{
			// The furnace's mouth, on the side facing you, not its middle.
			double[] mouth = edge(fx, fy, 2, at.getX(), at.getY());
			fx = mouth[0];
			fy = mouth[1];
		}
		// Ore and coal fly from you into the furnace.
		int thrown = 0;
		for (int oreId : config.smithIngredients() ? lost : Collections.<Integer>emptyList())
		{
			if (thrown++ >= 2)
			{
				break;
			}
			Props.Prop ore = props.launch(props.itemModel(oreId, 100, 0), Props.Group.FLOATING, plane, at.getX(), at.getY(), 80,
				fx, fy, 60, 60, 0.35, false, 0, now + thrown * 0.06);
			if (ore != null)
			{
				ore.expires = now + 0.45;
				Props.resize(ore, oreId, 100, 0, 0.1);
			}
		}
		if (config.forgeSparks())
		{
			overlay.getParticles().burst(Particles.Kind.EMBER, fx, fy, 70, 8, amount);
			overlay.getParticles().single(Particles.Kind.GLOW, fx, fy, 60, 0xFF8C28, 90, 0.7);
		}
		if (config.productionPiles())
		{
			// Issue #8: the bar lands on a pile beside the furnace instead of going into your pack.
			double[] face = facing();
			addToPile(Activity.SMELTING, barId, at, face[0], face[1], plane, fx, fy,
				furnace != null ? furnace.getX() : 0, furnace != null ? furnace.getY() : 0, furnace != null ? 2 : 0, 40, 40, now);
			return;
		}
		if (!config.hotMetal())
		{
			return;
		}
		// The bar slides out of the furnace toward you, red-hot, then cools on the ground.
		double outX = fx + (at.getX() - fx) * 0.45;
		double outY = fy + (at.getY() - fy) * 0.45;
		Model[] models = heatModels(barId);
		Props.Prop bar = props.launch(models[Props.HEAT_STEPS], Props.Group.FLOATING, plane, fx, fy, 40, outX, outY, 0, 25, 0.5,
			true, 0, now + 0.35);
		if (bar != null)
		{
			// It cools where it landed, then you pick it up.
			Props.cool(bar, models, now + 0.9, 1.8);
			Props.then(bar, now + 2.8, at.getX(), at.getY(), 80, 40, 0.45);
			bar.expires = now + 3.25;
			Props.resize(bar, barId, 128, 0, 0.2);
		}
	}

	/**
	 * WHAT: Smithing: sparks fly off the anvil, the hammer flashes, and the item appears red-hot on the anvil,
	 * cools, and goes into your pack.
	 *   1. Burst sparks and a hammer flash at the anvil if sparks are on.
	 *   2. With "Piles for made items" on, the item lands on a pile beside the anvil instead (issue #8).
	 *   3. Otherwise, with hot metal on, the item drops onto the anvil glowing, cools there, then flies to you,
	 *      finishing before the next one is hammered so the anvil never holds two.
	 * WHY: The anvil is the most physical part of the skill; red-hot metal cooling down sells it.
	 * PRE: Client thread. anvil may be null, in which case (tx, ty) in front of you is used.
	 * POST: Props and particles are added.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void smith(int itemId, LocalPoint anvil, double tx, double ty, int plane, double now, double amount)
	{
		double ax = anvil != null ? anvil.getX() : tx;
		double ay = anvil != null ? anvil.getY() : ty;
		double top = anvil != null ? 70 : 40;
		if (config.forgeSparks())
		{
			overlay.getParticles().burst(Particles.Kind.SPARK, ax, ay, top + 5, 16, amount);
			// The flash of the hammer striking hot metal.
			overlay.getParticles().single(Particles.Kind.GLOW, ax, ay, top + 10, 0xFFD27A, 60, 0.3);
		}
		if (config.productionPiles())
		{
			// Issue #8: the finished item lands on a pile beside the anvil.
			LocalPoint me = client.getLocalPlayer().getLocalLocation();
			double[] face = facing();
			addToPile(Activity.SMITHING, itemId, me, face[0], face[1], plane, ax, ay, ax, ay, anvil != null ? 1 : 0, top, 40, now);
			return;
		}
		if (!config.hotMetal())
		{
			return;
		}
		Model[] models = heatModels(itemId);
		Props.Prop item = props.launch(models[Props.HEAT_STEPS], Props.Group.FLOATING, plane, ax, ay, top + 20, ax, ay, top, 0,
			0.25, true, 0, now);
		if (item != null)
		{
			// It cools on the anvil, then you pick it up: it flies into your pack. Done before the
			// next one is hammered, so the anvil never holds two.
			LocalPoint me = client.getLocalPlayer().getLocalLocation();
			Props.cool(item, models, now + 0.4, 1.9);
			Props.then(item, now + 2.4, me.getX(), me.getY(), 80, 45, 0.45);
			item.expires = now + 2.85;
			Props.resize(item, itemId, 128, 0, 0.2);
		}
	}

	/**
	 * WHAT: Fletching (and anything else that doesn't have its own effect): wood shavings drift down, and the
	 * finished item rises in front of you, spins to a stop, then flies into your pack.
	 *   1. Drop shavings if they're on.
	 *   2. With "Piles for made items" on, the item lands on a pile beside you instead.
	 *   3. Otherwise, if "Finished item" is on, the item rises, spins and settles, then flies to you and shrinks
	 *      away.
	 * WHY: You see each bow or batch of arrows you make instead of it just appearing in your pack.
	 * PRE: Client thread. (fx, fy) is the way you face.
	 * POST: Props and particles are added.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void fletch(int itemId, LocalPoint at, double fx, double fy, int plane, double now, double amount)
	{
		double x = at.getX() + fx * 80;
		double y = at.getY() + fy * 80;
		if (config.shavings())
		{
			overlay.getParticles().burst(Particles.Kind.SHAVING, x, y, 70, 8, amount);
		}
		if (config.productionPiles())
		{
			addToPile(Activity.FLETCHING, itemId, at, fx, fy, plane, x, y, 0, 0, 0, 60, 50, now);
			return;
		}
		if (!config.fletchedItem())
		{
			return;
		}
		Props.Prop item = props.launch(props.itemModel(itemId, 128, 0), Props.Group.FLOATING, plane, x, y, 60, x, y, 95, 0, 0.6,
			false, 0, now);
		if (item != null)
		{
			item.spinPerSecond = 1400;
			item.spinSettle = 0.5;
			// Then into your pack: it flies to you and shrinks away.
			Props.then(item, now + 1.15, at.getX(), at.getY(), 80, 30, 0.4);
			item.expires = now + 1.55;
			Props.resize(item, itemId, 128, 0.2, 0.2);
		}
	}

	/**
	 * WHAT: Minigame hand-ins: pay-dirt drops into the Motherlode hopper, ore onto the Blast Furnace belt,
	 * harpoonfish into a Tempoross crate, bars into the Giants' Foundry crucible, runes into the deposit pool and
	 * guardian stones to the Great Guardian.
	 *   1. Work out where this item would go (Activity.depositTarget).
	 *   2. Look for that object nearby: the Great Guardian is a big creature, so it's searched for further away,
	 *      and a Tempoross crate sits a step away from the cannon you stand at.
	 *   3. If it's there, note the tick (so a basket doesn't also replay a fish), then, if hand-ins are on, toss
	 *      the items in with a burst that suits the place: droplets, embers, glints or dust.
	 * WHY: Minigames are where you spend hours with nothing to see. These hand-ins give no item and often no XP, so
	 * they're spotted by what left your inventory beside the right object.
	 * PRE: Client thread. count is how many left.
	 * POST: Props, particles and a pop may be added; depositTick is set when it was a hand-in.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void deposit(int itemId, int count, int tick)
	{
		String name = client.getItemDefinition(itemId).getName();
		String target = Activity.depositTarget(name);
		// The Great Guardian is a creature, not an object, and a big one. A Tempoross crate sits a
		// step off the cannon you stand at.
		LocalPoint into = target == null ? null : target.equals("great guardian") ? findNpcWithin(5, target)
			: findObjectWithin(target.equals("ammunition crate") ? 3 : 2, target);
		if (into == null)
		{
			return;
		}
		depositTick = tick;
		if (!config.enabled() || paused || props == null || !config.depositFlight())
		{
			return;
		}
		Particles.Kind kind = target.equals("ammunition crate") ? Particles.Kind.DROPLET
			: target.equals("crucible") ? Particles.Kind.EMBER
			: target.equals("deposit pool") || target.equals("great guardian") ? Particles.Kind.GLINT
			: Particles.Kind.DUST;
		toss(itemId, name, count, client.getLocalPlayer().getLocalLocation().getX(),
			client.getLocalPlayer().getLocalLocation().getY(), 80, into.getX(), into.getY(), 60, kind, false, tick);
	}

	/**
	 * WHAT: The nearest creature within a number of tiles whose name contains the word.
	 * WHY: Some things you hand items to, or work beside, are creatures rather than objects: the Great Guardian,
	 * Tempoross, a spirit pool.
	 * PRE: Client thread. word is lower case.
	 * POST: Nothing changes.
	 * RETURN: its location, or null when there isn't one in reach
	 * THROWS: Nothing.
	 */
	private LocalPoint findNpcWithin(int reach, String word)
	{
		Player player = client.getLocalPlayer();
		if (player == null || player.getLocalLocation() == null)
		{
			return null;
		}
		LocalPoint at = player.getLocalLocation();
		for (NPC npc : viewOf(player).npcs())
		{
			String name = npc == null ? null : npc.getName();
			LocalPoint l = npc == null ? null : npc.getLocalLocation();
			if (name != null && l != null && name.toLowerCase(java.util.Locale.ROOT).contains(word)
				&& Math.abs(l.getSceneX() - at.getSceneX()) <= reach && Math.abs(l.getSceneY() - at.getSceneY()) <= reach)
			{
				return l;
			}
		}
		return null;
	}

	/**
	 * WHAT: Whether you're in the Tempoross fight: Tempoross, a spirit pool or an ammunition crate is near.
	 * WHY: There, Fishing XP also comes from harpooning Tempoross and loading the cannon, so the fish barrel
	 * fallback must not replay your last fish (issue #9).
	 * PRE: Client thread.
	 * POST: Nothing changes.
	 * RETURN: true at Tempoross
	 * THROWS: Nothing.
	 */
	private boolean atTempoross()
	{
		return findNpcWithin(30, "tempoross") != null || findNpcWithin(30, "spirit pool") != null
			|| findObjectWithin(15, "ammunition crate") != null;
	}

	/** The Giants' Foundry stations that give Smithing XP as you work the sword. */
	private static final String[] FOUNDRY_STATIONS = {"trip hammer", "grindstone", "polishing wheel"};

	/**
	 * WHAT: Giants' Foundry: when Smithing XP comes in beside the trip hammer, grindstone or polishing wheel, that
	 * station throws sparks or glints.
	 * WHY: Working the sword gives XP every few ticks with no item, so nothing used to show.
	 * PRE: Client thread; called when Smithing XP goes up.
	 * POST: Particles may be added.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void foundry()
	{
		if (!config.enabled() || paused || props == null || !config.foundryWork())
		{
			return;
		}
		for (String station : FOUNDRY_STATIONS)
		{
			LocalPoint at = findObjectWithin(2, station);
			if (at != null)
			{
				WorldView wv = viewOf(client.getLocalPlayer());
				overlay.setView(wv.getId(), wv.getPlane());
				foundryAt(station, at.getX(), at.getY());
				return;
			}
		}
	}

	/**
	 * WHAT: One strike at a Giants' Foundry station: the trip hammer throws sparks and embers with a flash, the
	 * grindstone a shower of sparks, and the polishing wheel soft glints.
	 * WHY: Each station should feel different, matching what it does to the sword.
	 * PRE: Client thread. station is one of FOUNDRY_STATIONS; (x, y) is where it is.
	 * POST: Particles are added.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void foundryAt(String station, double x, double y)
	{
		Particles p = overlay.getParticles();
		double amount = config.amount().getScale();
		switch (station)
		{
			case "trip hammer":
				p.burst(Particles.Kind.SPARK, x, y, 70, 14, amount);
				p.burst(Particles.Kind.EMBER, x, y, 70, 4, amount);
				p.single(Particles.Kind.GLOW, x, y, 75, 0xFFB45A, 70, 0.3);
				break;
			case "grindstone":
				p.burst(Particles.Kind.SPARK, x, y, 55, 18, amount);
				p.single(Particles.Kind.GLOW, x, y, 55, 0xFFD27A, 50, 0.25);
				break;
			default:
				p.burst(Particles.Kind.GLINT, x, y, 60, 8, amount);
				p.single(Particles.Kind.GLOW, x, y, 60, 0xF0F5FF, 50, 0.3);
				break;
		}
	}

	/**
	 * WHAT: An imp pops in on a pile in a puff of smoke, hops while the pile goes, then teleports off in another
	 * puff.
	 *   1. Stop if effects are off or paused.
	 *   2. Turn the imp to face you and drop it onto the pile with a hop.
	 *   3. Queue a second, smaller hop as it scoops the pile up, and have it vanish a little over a second later.
	 *   4. Puff now as it arrives, and queue the second puff for when it leaves.
	 * WHY: Issue #11: a cute send-off for a pile when you walk away. It's off by default and only you see it.
	 * PRE: Client thread. (x, y) is the pile; at is where you are, so the imp faces you.
	 * POST: A prop is added and two puffs are played or queued.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void impCollect(double x, double y, int plane, LocalPoint at)
	{
		if (!config.enabled() || paused || props == null)
		{
			return;
		}
		double now = seconds();
		int yaw = (int) (Math.atan2(at.getX() - x, at.getY() - y) / (Math.PI * 2) * 2048 + 1024) & 2047;
		Props.Prop imp = props.launch(props.npcModel(NpcID.IMP), Props.Group.FLOATING, plane, x, y, 0, x, y, 0, 70, 0.45,
			false, yaw, now);
		if (imp == null)
		{
			return;
		}
		imp.golden = false;
		// A second, smaller hop as it scoops the pile up.
		Props.then(imp, now + 0.6, x, y, 0, 40, 0.35);
		imp.expires = now + 1.15;
		impPuff(x, y);
		later.add(new Later(now + 1.1, () -> impPuff(x, y)));
	}

	/**
	 * WHAT: The puff the imp teleports in and out with: dark smoke, purple magic sparks and a soft purple glow.
	 * WHY: Used twice per imp, so it's kept in one place.
	 * PRE: Client thread. (x, y) is the pile.
	 * POST: Particles are added.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void impPuff(double x, double y)
	{
		Particles p = overlay.getParticles();
		double amount = config.amount().getScale();
		p.burst(Particles.Kind.SMOKE, x, y, 40, 8, amount);
		p.burst(Particles.Kind.MAGIC, x, y, 60, 8, amount);
		p.single(Particles.Kind.GLOW, x, y, 50, 0xC8A0FF, 70, 0.5);
	}

	/**
	 * WHAT: Plays the imp collecting a pile in front of you, for the panel's preview button.
	 * WHY: So you can see the imp without building a pile and walking away.
	 * PRE: Any thread; it hops to the client thread. Does nothing when you're not logged in.
	 * POST: The imp plays.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void previewImp()
	{
		clientThread.invokeLater(() ->
		{
			Player player = client.getLocalPlayer();
			if (client.getGameState() != GameState.LOGGED_IN || player == null || player.getLocalLocation() == null)
			{
				return;
			}
			WorldView wv = viewOf(player);
			overlay.setView(wv.getId(), wv.getPlane());
			props.setView(wv.getId());
			double[] face = facing();
			LocalPoint at = player.getLocalLocation();
			impCollect(at.getX() + face[0] * TILE, at.getY() + face[1] * TILE, wv.getPlane(), at);
		});
	}

	/**
	 * WHAT: Plays a trip hammer strike in front of you, for the panel's preview button.
	 * WHY: So you can see the Giants' Foundry effect without going there.
	 * PRE: Any thread; it hops to the client thread. Does nothing when you're not logged in.
	 * POST: The effect plays.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void previewFoundry()
	{
		clientThread.invokeLater(() ->
		{
			Player player = client.getLocalPlayer();
			if (client.getGameState() != GameState.LOGGED_IN || player == null || player.getLocalLocation() == null)
			{
				return;
			}
			WorldView wv = viewOf(player);
			overlay.setView(wv.getId(), wv.getPlane());
			double[] face = facing();
			LocalPoint at = player.getLocalLocation();
			foundryAt("trip hammer", at.getX() + face[0] * TILE, at.getY() + face[1] * TILE);
		});
	}

	/**
	 * WHAT: The Motherlode Mine sack: cleaned ore, coal, nuggets and gems fly up out of it to you.
	 *   1. Stop if the effect is off.
	 *   2. Skip items that came with Mining XP (those were mined) and items the sack doesn't give.
	 *   3. If the sack is right beside you, toss the items from it to you with a puff of dust.
	 * WHY: Emptying the sack is the payoff of a trip, and it gives no XP, so nothing showed.
	 * PRE: Client thread. count is how many arrived.
	 * POST: Props, particles and a pop may be added.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void sackHaul(int itemId, int count, int tick)
	{
		if (!config.enabled() || paused || props == null || !config.sackHaul())
		{
			return;
		}
		Integer mined = xpTick.get(Skill.MINING);
		String name = client.getItemDefinition(itemId).getName();
		if ((mined != null && Math.abs(mined - tick) <= MATCH_TICKS) || !Activity.fromSack(name))
		{
			return;
		}
		LocalPoint sack = findObjectWithin(2, "sack");
		if (sack == null)
		{
			return;
		}
		LocalPoint at = client.getLocalPlayer().getLocalLocation();
		toss(itemId, name, count, sack.getX(), sack.getY(), 60, at.getX(), at.getY(), 80, Particles.Kind.DUST, true, tick);
	}

	/**
	 * WHAT: Throws up to three of an item from one point to another, with a burst and a pop.
	 *   1. Use the worldview you're in.
	 *   2. Count items already thrown this tick, so a big hand-in never throws more than three in total.
	 *   3. Launch each one a moment after the last, spinning, and shrink it away as it arrives.
	 *   4. Burst particles at the far end (the sack when it comes to you, the object when it goes in) and show a
	 *      "+" or "-" pop there.
	 * WHY: Shared by the hand-ins and the Motherlode sack, which both move items between you and an object.
	 * PRE: Client thread. toYou is true when the items come to you.
	 * POST: Props, particles and a pop may be added.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void toss(int itemId, String name, int count, double fromX, double fromY, double fromZ, double toX, double toY,
		double toZ, Particles.Kind kind, boolean toYou, int tick)
	{
		WorldView wv = viewOf(client.getLocalPlayer());
		int plane = wv.getPlane();
		overlay.setView(wv.getId(), plane);
		props.setView(wv.getId());
		double now = seconds();
		if (tossTick != tick)
		{
			tossTick = tick;
			tossCount = 0;
		}
		for (int i = 0; i < Math.min(count, 3) && tossCount < 3; i++, tossCount++)
		{
			double start = now + tossCount * 0.08;
			Props.Prop p = props.launch(props.itemModel(itemId, 110, 0), Props.Group.FLOATING, plane, fromX, fromY, fromZ, toX, toY,
				toZ, 60, 0.45, false, 0, start);
			if (p != null)
			{
				p.spinPerSecond = 400;
				p.expires = start + 0.5;
				Props.resize(p, itemId, 110, toYou ? 0.1 : 0, toYou ? 0.15 : 0.1);
			}
		}
		double bx = toYou ? fromX : toX;
		double by = toYou ? fromY : toY;
		overlay.getParticles().burst(kind, bx, by, 60, 6, config.amount().getScale());
		if (config.itemPops())
		{
			overlay.addPop(new EffectsOverlay.Pop(itemId, (toYou ? "+" : "-") + Math.max(1, count) + " " + name, bx, by, plane,
				now));
		}
	}

	/**
	 * WHAT: Plays a pay-dirt hand-in in front of you, for the panel's preview button.
	 * WHY: So you can see the minigame effect without going to a minigame.
	 * PRE: Any thread; it hops to the client thread. Does nothing when you're not logged in or effects are off.
	 * POST: The effect plays.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void previewDeposit()
	{
		clientThread.invokeLater(() ->
		{
			Player player = client.getLocalPlayer();
			if (client.getGameState() != GameState.LOGGED_IN || player == null || props == null || !config.enabled())
			{
				return;
			}
			LocalPoint at = player.getLocalLocation();
			double[] face = facing();
			toss(ItemID.PAYDIRT, "Pay-dirt", 1, at.getX(), at.getY(), 80, at.getX() + face[0] * TILE, at.getY() + face[1] * TILE,
				40, Particles.Kind.DUST, false, client.getTickCount());
		});
	}

	/**
	 * WHAT: The pop's text: "+15 Arrow shaft" for something you got, or "-1 Yew logs" for something you used up
	 * (burnt, offered, built with, or a courier crate handed over).
	 * WHY: The sign tells you at a glance whether you gained or spent it.
	 * PRE: itemName is the item's name.
	 * POST: Nothing changes.
	 * RETURN: the text
	 * THROWS: Nothing.
	 */
	static String popText(Activity activity, int quantity, String itemName)
	{
		boolean usedUp = activity == Activity.FIREMAKING || activity == Activity.PRAYER || activity == Activity.CONSTRUCTION
			|| (activity == Activity.SAILING && itemName != null && itemName.startsWith("Crate of "));
		return (usedUp ? "-" : "+") + Math.max(1, quantity) + " " + itemName;
	}

	/**
	 * WHAT: Whether any Cooking effect is turned on.
	 * WHY: Cooking is off by default so it never doubles up with other cooking plugins. With every switch off it
	 * plays nothing at all, not even a pop or a rare moment, because Cooking XP is ignored completely.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: true if steam, cooked food or burnt smoke is on
	 * THROWS: Nothing.
	 */
	private boolean cookingOn()
	{
		return config.cookSteam() || config.cookedItem() || config.burntSmoke();
	}

	/**
	 * WHAT: The range, fire, stove or oven within three tiles.
	 * WHY: Steam rises from where the food is actually cooking.
	 * PRE: Client thread.
	 * POST: Nothing changes.
	 * RETURN: its location, or null
	 * THROWS: Nothing.
	 */
	private LocalPoint findRange()
	{
		return findObject("range", "fire", "stove", "oven");
	}

	/**
	 * WHAT: Cooking: the food sizzles on the range or fire and steam rises, then the cooked food lifts off, steams
	 * for a moment and flies to you.
	 *   1. Puff steam if it's on; at a range, add a flare of heat and a few embers off the pan.
	 *   2. With "Piles for made items" on, the food lands on a pile beside the range instead.
	 *   3. Otherwise, if "Cooked food" is on, it lifts off the range, spins gently, then flies to you.
	 * WHY: Cooking already has the game's own animation; this adds the heat and the result.
	 * PRE: Client thread. range may be null (the spot in front of you is used).
	 * POST: Props and particles are added.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void cook(int itemId, LocalPoint range, LocalPoint at, double fx, double fy, int plane, double now, double amount)
	{
		double x = range != null ? range.getX() : at.getX() + fx * 80;
		double y = range != null ? range.getY() : at.getY() + fy * 80;
		double top = range != null ? 60 : 50;
		Particles particles = overlay.getParticles();
		if (config.cookSteam())
		{
			particles.burst(Particles.Kind.STEAM, x, y, top, 8, amount);
			if (range != null)
			{
				// The sizzle: a flare of heat and a few embers off the pan.
				particles.burst(Particles.Kind.EMBER, x, y, top - 10, 4, amount);
				particles.single(Particles.Kind.GLOW, x, y, top - 10, 0xFF9A3C, 70, 0.5);
			}
		}
		targetX = x;
		targetY = y;
		if (config.productionPiles())
		{
			addToPile(Activity.COOKING, itemId, at, fx, fy, plane, x, y, range != null ? range.getX() : 0,
				range != null ? range.getY() : 0, range != null ? 1 : 0, top, 40, now);
			return;
		}
		if (!config.cookedItem())
		{
			return;
		}
		Props.Prop food = props.launch(props.itemModel(itemId, 120, 0), Props.Group.FLOATING, plane, x, y, top, x, y, top + 35, 0,
			0.45, false, 0, now);
		if (food != null)
		{
			food.spinPerSecond = 300;
			food.spinSettle = 0.4;
			// It steams for a moment, then you take it.
			Props.then(food, now + 1.0, at.getX(), at.getY(), 80, 35, 0.4);
			food.expires = now + 1.4;
			Props.resize(food, itemId, 120, 0.15, 0.2);
		}
	}

	/**
	 * WHAT: Burnt food: a puff of dark smoke off the range or fire, and a pop.
	 * WHY: Burning gives no XP, so it's caught by the burnt item arriving next to a range rather than through
	 * match().
	 * PRE: Client thread. count is how many arrived.
	 * POST: Particles and a pop may be added.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void burnt(int itemId, int count)
	{
		if (!config.enabled() || paused || props == null || !config.burntSmoke())
		{
			return;
		}
		String name = client.getItemDefinition(itemId).getName();
		LocalPoint range = Activity.isBurnt(name) ? findRange() : null;
		if (range == null)
		{
			return;
		}
		WorldView wv = viewOf(client.getLocalPlayer());
		overlay.setView(wv.getId(), wv.getPlane());
		overlay.getParticles().burst(Particles.Kind.SMOKE, range.getX(), range.getY(), 60, 10, config.amount().getScale());
		if (config.itemPops())
		{
			overlay.addPop(new EffectsOverlay.Pop(itemId, "+" + Math.max(1, count) + " " + name, range.getX(), range.getY(),
				wv.getPlane(), seconds()));
		}
	}

	/**
	 * WHAT: Firemaking: the log arcs onto the fire and embers rise as it catches.
	 *   1. Find the fire. A new fire lights on your own tile, so the log is thrown from just in front of you; a
	 *      brazier or campfire a tile or two away gets the log thrown from you.
	 *   2. Throw the spinning log onto it if "Log into the fire" is on.
	 *   3. Burst embers and sparks with a warm flare if embers are on.
	 * WHY: You see each log go into the fire instead of it just leaving your pack.
	 * PRE: Client thread. fire may be null, meaning a new fire on your tile.
	 * POST: Props and particles are added.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void firemake(int logId, LocalPoint fire, LocalPoint at, double fx, double fy, int plane, double now, double amount)
	{
		// A new fire lights on your own tile; a brazier or campfire is a tile or two away.
		double x = fire != null ? fire.getX() : at.getX();
		double y = fire != null ? fire.getY() : at.getY();
		boolean onYourTile = Math.hypot(x - at.getX(), y - at.getY()) < TILE / 2.0;
		double fromX = onYourTile ? at.getX() + fx * 90 : at.getX();
		double fromY = onYourTile ? at.getY() + fy * 90 : at.getY();
		if (config.tossedLog())
		{
			Props.Prop log = props.launch(props.itemModel(logId, 110, 0), Props.Group.FLOATING, plane, fromX, fromY, 70, x, y, 15, 70,
				0.45, false, 0, now);
			if (log != null)
			{
				log.spinPerSecond = 500;
				log.expires = now + 0.5;
				Props.resize(log, logId, 110, 0, 0.12);
			}
		}
		if (config.fireEmbers())
		{
			overlay.getParticles().burst(Particles.Kind.EMBER, x, y, 40, 10, amount);
			overlay.getParticles().burst(Particles.Kind.SPARK, x, y, 30, 6, amount);
			// The fire flares as the log catches.
			overlay.getParticles().single(Particles.Kind.GLOW, x, y, 50, 0xFF8A2A, 110, 0.8);
		}
		targetX = x;
		targetY = y;
	}

	/**
	 * WHAT: Runecraft: up to six of your new runes burst up out of the altar into a ring hanging over it, then one
	 * by one stream into your pack, with glints, a purple glow and a ring.
	 * WHY: Crafting runes is magic; a burst of runes from the altar makes even a big batch look the part.
	 * PRE: Client thread. quantity is how many runes arrived; altar may be null.
	 * POST: Props and particles are added.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void runecraft(int runeId, int quantity, LocalPoint altar, double tx, double ty, int plane, double now, double amount)
	{
		double ax = altar != null ? altar.getX() : tx;
		double ay = altar != null ? altar.getY() : ty;
		if (config.runeBurst())
		{
			// Spread evenly around the altar, a moment apart; they fade as they land.
			Model model = props.itemModel(runeId, 100, 0);
			int n = Math.min(6, Math.max(1, quantity));
			LocalPoint me = client.getLocalPlayer().getLocalLocation();
			for (int i = 0; i < n; i++)
			{
				// Out of the altar into a ring hanging over it, then one by one into your pack.
				double angle = i * Math.PI * 2 / n;
				Props.Prop rune = props.launch(model, Props.Group.FLOATING, plane, ax, ay, 60, ax + Math.cos(angle) * 70,
					ay + Math.sin(angle) * 70, 75, 60, 0.6, false, 0, now + i * 0.05);
				if (rune != null)
				{
					rune.spinPerSecond = 600;
					Props.then(rune, now + 0.95 + i * 0.07, me.getX(), me.getY(), 85, 25, 0.3);
					rune.expires = now + 1.25 + i * 0.07;
					Props.resize(rune, runeId, 100, 0.12, 0.15);
				}
			}
		}
		if (config.runeGlints())
		{
			overlay.getParticles().burst(Particles.Kind.GLINT, ax, ay, 80, 12, amount);
			overlay.getParticles().single(Particles.Kind.GLOW, ax, ay, 70, 0xB070FF, 130, 0.9);
			overlay.getParticles().single(Particles.Kind.RIPPLE, ax, ay, 0, 0xC8A0FF, 160, 0.9);
		}
		targetX = ax;
		targetY = ay;
	}

	/**
	 * WHAT: Thieving: what you stole flies from the pocket or stall to you, with glints and a warm glow when it
	 * arrives.
	 * WHY: Thieving should feel like taking something.
	 * PRE: Client thread. source is who or what you stole from, or null.
	 * POST: Props and particles are added.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void thieve(int itemId, LocalPoint source, LocalPoint at, double tx, double ty, int plane, double now, double amount)
	{
		double sx = source != null ? source.getX() : tx;
		double sy = source != null ? source.getY() : ty;
		if (config.lootFlight())
		{
			Props.Prop loot = props.launch(props.itemModel(itemId, 110, 0), Props.Group.FLOATING, plane, sx, sy, 90, at.getX(),
				at.getY(), 80, 60, 0.5, false, 0, now);
			if (loot != null)
			{
				loot.spinPerSecond = 400;
				loot.expires = now + 0.5;
				Props.resize(loot, itemId, 110, 0.1, 0.12);
			}
		}
		if (config.lootGlints())
		{
			overlay.getParticles().burst(Particles.Kind.GLINT, at.getX(), at.getY(), 90, 8, amount);
			overlay.getParticles().single(Particles.Kind.GLOW, at.getX(), at.getY(), 90, 0xFFE08A, 45, 0.4);
		}
		targetX = sx;
		targetY = sy;
	}

	/**
	 * WHAT: Sailing, in three parts.
	 *   1. A delivery: the courier crate swings from you onto the ledger table, with a puff of dust.
	 *   2. Sorting: the salvage breaks open at the salvaging station in splinters and dust, and the find pops out
	 *      to you.
	 *   3. Salvaging: the salvage comes up from your hook, dripping with spray and a ring, and lands on the pile on
	 *      deck.
	 * WHY: Sailing XP comes from very different jobs, so each gets its own effect (see Activity.sailing).
	 * PRE: Client thread. lost holds what left your inventory.
	 * POST: Props and particles are added.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void sail(int itemId, String itemName, List<Integer> lost, LocalPoint at, double fx, double fy, int plane, double now,
		double amount)
	{
		String kind = Activity.sailing(itemName, names(lost), itemName != null && itemName.startsWith("Crate of "));
		Particles particles = overlay.getParticles();
		if ("deliver".equals(kind))
		{
			LocalPoint table = findObjectWithin(4, "ledger table");
			double x = table != null ? table.getX() : at.getX() + fx * TILE;
			double y = table != null ? table.getY() : at.getY() + fy * TILE;
			if (config.cargoFlight())
			{
				Props.Prop crate = props.launch(props.itemModel(itemId, 128, 0), Props.Group.FLOATING, plane, at.getX(), at.getY(), 80,
					x, y, 60, 60, 0.5, false, 0, now);
				if (crate != null)
				{
					crate.expires = now + 0.9;
					Props.resize(crate, itemId, 128, 0.1, 0.3);
				}
				particles.burst(Particles.Kind.DUST, x, y, 60, 6, amount);
			}
			targetX = x;
			targetY = y;
			return;
		}
		if ("sort".equals(kind))
		{
			LocalPoint station = findObjectWithin(6, "salvaging station");
			double x = station != null ? station.getX() : at.getX() + fx * TILE;
			double y = station != null ? station.getY() : at.getY() + fy * TILE;
			if (config.salvageHaul())
			{
				// The salvage breaks open: splinters and dust, and the find pops out to you.
				particles.burst(Particles.Kind.CHIP, x, y, 50, 6, amount);
				particles.burst(Particles.Kind.DUST, x, y, 45, 5, amount);
				Props.Prop find = props.launch(props.itemModel(itemId, 120, 0), Props.Group.FLOATING, plane, x, y, 55, at.getX(),
					at.getY(), 80, 70, 0.55, false, 0, now);
				if (find != null)
				{
					find.spinPerSecond = 500;
					find.expires = now + 0.55;
					Props.resize(find, itemId, 120, 0.12, 0.12);
				}
			}
			targetX = x;
			targetY = y;
			return;
		}
		// Salvage: up from the hook, dripping, and onto the pile on deck.
		LocalPoint hook = findObjectWithin(8, "salvaging hook");
		double x = hook != null ? hook.getX() : at.getX() + fx * TILE;
		double y = hook != null ? hook.getY() : at.getY() + fy * TILE;
		if (config.seaSpray())
		{
			particles.burst(Particles.Kind.DROPLET, x, y, 20, 12, amount);
			particles.single(Particles.Kind.RIPPLE, x, y, 0, 0xDCF0FF, 90, 1.2);
		}
		if (config.salvageHaul())
		{
			addToPile(Activity.SAILING, itemId, at, fx, fy, plane, x, y, x, y, hook != null ? 1 : 0, 20, 140, now);
		}
		targetX = x;
		targetY = y;
	}

	/**
	 * WHAT: Herblore: potions bubble with a green glow and herbs shed a few leaves, then the potion or clean herb
	 * rises in front of you, spins to a stop and flies into your pack.
	 *   1. Bubbles for a potion, leaves for a herb, if "Bubbles and leaves" is on.
	 *   2. If this was a cleaned herb and "Cleaned herbs" is off (issue #15), stop there: no item and no pile.
	 *   3. With "Piles for made items" on, the item lands on a pile beside you instead.
	 *   4. Otherwise, if "Finished item" is on, it rises, spins, settles and flies to you.
	 * WHY: Brewing should look like brewing, and you see what you made.
	 * PRE: Client thread. showItem is false for a cleaned herb while "Cleaned herbs" is off.
	 * POST: Props and particles may be added.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void herblore(int itemId, String itemName, boolean showItem, LocalPoint at, double fx, double fy, int plane, double now,
		double amount)
	{
		double x = at.getX() + fx * 80;
		double y = at.getY() + fy * 80;
		if (config.bubbles())
		{
			boolean potion = isPotion(itemName);
			overlay.getParticles().burst(potion ? Particles.Kind.BUBBLE : Particles.Kind.LEAF, x, y, potion ? 75 : 70,
				potion ? 10 : 6, amount);
			if (potion)
			{
				overlay.getParticles().single(Particles.Kind.GLOW, x, y, 75, 0x8CF0A0, 50, 0.6);
			}
		}
		if (!showItem)
		{
			targetX = x;
			targetY = y;
			return;
		}
		if (config.productionPiles())
		{
			addToPile(Activity.HERBLORE, itemId, at, fx, fy, plane, x, y, 0, 0, 0, 55, 50, now);
			return;
		}
		if (config.herbItem())
		{
			Props.Prop item = props.launch(props.itemModel(itemId, 128, 0), Props.Group.FLOATING, plane, x, y, 55, x, y, 85, 0, 0.6,
				false, 0, now);
			if (item != null)
			{
				item.spinPerSecond = 900;
				item.spinSettle = 0.45;
				// Then into your pack: it flies to you and shrinks away.
				Props.then(item, now + 1.15, at.getX(), at.getY(), 80, 30, 0.4);
				item.expires = now + 1.55;
				Props.resize(item, itemId, 128, 0.2, 0.2);
			}
		}
		targetX = x;
		targetY = y;
	}

	/**
	 * WHAT: Crafting: gems and jewellery glint with a soft blue glow, leather and pottery give a puff of dust, and
	 * the finished item rises in front of you, spins and flies into your pack.
	 *   1. Glints for something shiny, dust for anything else, if "Glints and dust" is on.
	 *   2. With "Piles for made items" on, the item lands on a pile beside you instead.
	 *   3. Otherwise, if "Finished item" is on, it rises, spins, settles and flies to you.
	 * WHY: Cutting a gem or spinning a bowl had nothing to see beyond the inventory.
	 * PRE: Client thread.
	 * POST: Props and particles may be added.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void craft(int itemId, String itemName, LocalPoint at, double fx, double fy, int plane, double now, double amount)
	{
		double x = at.getX() + fx * 80;
		double y = at.getY() + fy * 80;
		if (config.craftGlints())
		{
			boolean shiny = isShiny(itemName);
			overlay.getParticles().burst(shiny ? Particles.Kind.GLINT : Particles.Kind.DUST, x, y, shiny ? 85 : 60,
				shiny ? 10 : 4, amount);
			if (shiny)
			{
				overlay.getParticles().single(Particles.Kind.GLOW, x, y, 80, 0xB4C8FF, 45, 0.6);
			}
		}
		if (config.productionPiles())
		{
			addToPile(Activity.CRAFTING, itemId, at, fx, fy, plane, x, y, 0, 0, 0, 55, 50, now);
			return;
		}
		if (config.craftedItem())
		{
			Props.Prop item = props.launch(props.itemModel(itemId, 128, 0), Props.Group.FLOATING, plane, x, y, 55, x, y, 90, 0,
				0.6, false, 0, now);
			if (item != null)
			{
				item.spinPerSecond = 1100;
				item.spinSettle = 0.5;
				// Then into your pack: it flies to you and shrinks away.
				Props.then(item, now + 1.15, at.getX(), at.getY(), 80, 30, 0.4);
				item.expires = now + 1.55;
				Props.resize(item, itemId, 128, 0.2, 0.2);
			}
		}
		targetX = x;
		targetY = y;
	}

	/**
	 * WHAT: Whether a Crafting product shines: cut gems, jewellery, gold, silver, glass and orbs. Uncut gems don't.
	 * WHY: Shiny things glint; leather and pottery get dust instead.
	 * PRE: itemName may be null.
	 * POST: Nothing changes.
	 * RETURN: true for a shiny product
	 * THROWS: Nothing.
	 */
	static boolean isShiny(String itemName)
	{
		String name = itemName == null ? "" : itemName.toLowerCase(java.util.Locale.ROOT);
		if (name.startsWith("uncut "))
		{
			return false;
		}
		for (String word : SHINY)
		{
			if (name.contains(word))
			{
				return true;
			}
		}
		return false;
	}

	/** Words that make a Crafting product shine: gems, precious metals, glass and jewellery. */
	private static final String[] SHINY = {"opal", "jade", "topaz", "sapphire", "emerald", "ruby", "diamond", "dragonstone",
		"onyx", "zenyte", "gold", "silver", "glass", "orb", "ring", "amulet", "necklace", "bracelet", "tiara"};

	/**
	 * WHAT: Prayer: at an altar the bone arcs onto it; buried, it sinks into the ground. Ashes give a puff of dust.
	 * Soft light and rising motes follow.
	 * WHY: You see each offering go, and Prayer gets a little holy glow.
	 * PRE: Client thread. altar may be null, which means burying or scattering.
	 * POST: Props and particles may be added.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void pray(int itemId, String itemName, LocalPoint altar, LocalPoint at, double fx, double fy, int plane, double now,
		double amount)
	{
		boolean ashes = itemName != null && itemName.toLowerCase(java.util.Locale.ROOT).endsWith("ashes");
		double x = altar != null ? altar.getX() : at.getX() + fx * 70;
		double y = altar != null ? altar.getY() : at.getY() + fy * 70;
		if (config.offeredBone() && !ashes)
		{
			Props.Prop bone = altar != null
				? props.launch(props.itemModel(itemId, 110, 0), Props.Group.FLOATING, plane, at.getX(), at.getY(), 70, x, y, 65, 50,
					0.45, false, 0, now)
				: props.launch(props.itemModel(itemId, 110, 0), Props.Group.FLOATING, plane, x, y, 12, x, y, -30, 0, 0.9, false, 0,
					now);
			if (bone != null)
			{
				bone.expires = now + (altar != null ? 0.5 : 0.9);
				Props.resize(bone, itemId, 110, 0.1, altar != null ? 0.12 : 0);
			}
		}
		if (ashes && config.offeredBone())
		{
			overlay.getParticles().burst(Particles.Kind.DUST, x, y, 20, 6, amount);
		}
		if (config.prayerLight())
		{
			overlay.getParticles().single(Particles.Kind.GLOW, x, y, altar != null ? 70 : 20, 0xFFF0B0, altar != null ? 120 : 70, 1.0);
			overlay.getParticles().burst(Particles.Kind.MOTE, x, y, altar != null ? 75 : 15, altar != null ? 12 : 8, amount);
		}
		targetX = x;
		targetY = y;
	}

	/**
	 * WHAT: Alching: the item vanishes above you in a green flash, then five coins burst out around you, bounce,
	 * and gather back into your pack.
	 *   1. If "Green flash" is on, lift the alched item above you, spin it and shrink it away in a burst of green
	 *      magic.
	 *   2. If "Coin shower" is on, scatter five coins in a ring around you, bouncing, then pull them back to you.
	 * WHY: High alching is fast and repetitive; each cast deserves a little payoff.
	 * PRE: Client thread. lost holds the item and the runes that left.
	 * POST: Props and particles may be added.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void alch(int coinsId, List<Integer> lost, LocalPoint at, int plane, double now, double amount)
	{
		double x = at.getX();
		double y = at.getY();
		if (config.alchFlash())
		{
			int alched = alchedItem(lost);
			if (alched > 0)
			{
				Props.Prop item = props.launch(props.itemModel(alched, 110, 0), Props.Group.FLOATING, plane, x, y, 120, x, y, 150, 0,
					0.35, false, 0, now);
				if (item != null)
				{
					item.spinPerSecond = 900;
					item.expires = now + 0.35;
					Props.resize(item, alched, 110, 0, 0.3);
				}
			}
			overlay.getParticles().burst(Particles.Kind.MAGIC, x, y, 140, 16, amount);
			overlay.getParticles().single(Particles.Kind.GLOW, x, y, 140, 0x78FF82, 90, 0.5);
		}
		if (config.alchCoins())
		{
			Model coin = props.itemModel(coinsId, 90, 0);
			for (int i = 0; i < 5; i++)
			{
				double angle = i * Math.PI * 2 / 5 + 0.4;
				double r = 45 + (i % 2) * 25;
				Props.Prop c = props.launch(coin, Props.Group.FLOATING, plane, x, y, 140, x + Math.cos(angle) * r, y + Math.sin(angle) * r,
					0, 40, 0.6, true, i * 400, now + 0.25 + i * 0.04);
				if (c != null)
				{
					// They bounce where they land, then get swept into your pack.
					Props.then(c, now + 1.25 + i * 0.06, x, y, 70, 30, 0.3);
					c.expires = now + 1.55 + i * 0.06;
					Props.resize(c, coinsId, 90, 0, 0.15);
				}
			}
			overlay.getParticles().burst(Particles.Kind.GLINT, x, y, 40, 6, amount);
		}
		targetX = x;
		targetY = y;
	}

	/**
	 * WHAT: An item-changing spell: what you cast it on flashes and vanishes above you, and what it became appears,
	 * turns and drops into your pack.
	 *   1. Work out which spell it was, and stop if that spell's switch is off.
	 *   2. Play its burst: embers for Superheat, shavings for Plank Make, soft motes for String Jewellery, and
	 *      glints in the gem's colour for an enchant.
	 *   3. Lift the old item away with a quick spin.
	 *   4. Bring in the new one; a Superheated bar arrives red-hot and cools before it goes into your pack.
	 * WHY: Each spell should look like what it does.
	 * PRE: Client thread. lost holds what left your inventory.
	 * POST: Props and particles may be added.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void cast(int itemId, String itemName, List<Integer> lost, LocalPoint at, int plane, double now, double amount)
	{
		double x = at.getX();
		double y = at.getY();
		targetX = x;
		targetY = y;
		List<String> lostNames = names(lost);
		String kind = Activity.spell(itemName, lostNames);
		boolean on = kind != null && (kind.equals("superheat") ? config.superheatMelt()
			: kind.equals("plank") ? config.plankMake()
			: kind.equals("string") ? config.stringJewellery()
			: config.enchantGlow());
		if (!on)
		{
			return;
		}
		Particles p = overlay.getParticles();
		switch (kind)
		{
			case "superheat":
				p.burst(Particles.Kind.EMBER, x, y, 130, 12, amount);
				p.single(Particles.Kind.GLOW, x, y, 130, 0xFF8C28, 110, 0.6);
				break;
			case "plank":
				p.burst(Particles.Kind.SHAVING, x, y, 130, 8, amount);
				p.burst(Particles.Kind.DUST, x, y, 130, 4, amount);
				p.single(Particles.Kind.GLOW, x, y, 130, 0xFFE6B4, 80, 0.4);
				break;
			case "string":
				p.burst(Particles.Kind.MOTE, x, y, 120, 6, amount);
				p.single(Particles.Kind.GLOW, x, y, 130, 0xF0F0FF, 80, 0.45);
				break;
			default:
				p.burst(Particles.Kind.GLINT, x, y, 130, 12, amount);
				p.single(Particles.Kind.GLOW, x, y, 130, Activity.gemColor(itemName + " " + String.join(" ", lostNames)), 110, 0.6);
				break;
		}
		// What you cast it on rises and vanishes in the flash.
		int used = alchedItem(lost);
		if (used > 0)
		{
			Props.Prop before = props.launch(props.itemModel(used, 110, 0), Props.Group.FLOATING, plane, x, y, 110, x, y, 135, 0,
				0.25, false, 0, now);
			if (before != null)
			{
				// Only the product of a rare moment turns gold.
				before.golden = false;
				before.spinPerSecond = 900;
				before.expires = now + 0.25;
				Props.resize(before, used, 110, 0, 0.25);
			}
		}
		// What it became grows in where it was, turns once, then drops into your pack.
		Model[] heat = kind.equals("superheat") ? heatModels(itemId) : null;
		Props.Prop after = props.launch(heat != null ? heat[Props.HEAT_STEPS] : props.itemModel(itemId, 128, 0),
			Props.Group.FLOATING, plane, x, y, 140, x, y, 130, 0, 0.6, false, 0, now + 0.2);
		if (after != null)
		{
			after.spinPerSecond = 500;
			after.spinSettle = 0.6;
			if (heat != null)
			{
				Props.cool(after, heat, now + 0.5, 0.8);
			}
			Props.then(after, now + 1.3, x, y, 70, 30, 0.35);
			after.expires = now + 1.65;
			Props.resize(after, itemId, 128, 0.25, 0.2);
		}
	}

	/**
	 * WHAT: Which of the items that left was the one cast on: the first one that isn't a rune.
	 * WHY: Runes leave too when you cast, but it's the item you want to see flash away.
	 * PRE: Client thread.
	 * POST: Nothing changes.
	 * RETURN: the item's id, or -1 when only runes left
	 * THROWS: Nothing.
	 */
	private int alchedItem(List<Integer> lost)
	{
		for (int id : lost)
		{
			String name = client.getItemDefinition(id).getName();
			if (name != null && !name.toLowerCase(java.util.Locale.ROOT).endsWith(" rune"))
			{
				return id;
			}
		}
		return -1;
	}

	/**
	 * WHAT: Hunter: a puff of dust and leaves where the catch came from, and the catch flies from the trap or net
	 * to you.
	 * WHY: You see what you caught come to you.
	 * PRE: Client thread. source is the creature or trap, or null.
	 * POST: Props and particles may be added.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void hunt(int itemId, LocalPoint source, LocalPoint at, double tx, double ty, int plane, double now, double amount)
	{
		double sx = source != null ? source.getX() : tx;
		double sy = source != null ? source.getY() : ty;
		if (config.huntPuffs())
		{
			overlay.getParticles().burst(Particles.Kind.DUST, sx, sy, 20, 6, amount);
			overlay.getParticles().burst(Particles.Kind.LEAF, sx, sy, 20, 3, amount);
		}
		if (config.huntCatch())
		{
			Props.Prop loot = props.launch(props.itemModel(itemId, 110, 0), Props.Group.FLOATING, plane, sx, sy, 30, at.getX(),
				at.getY(), 80, 70, 0.55, false, 0, now);
			if (loot != null)
			{
				loot.spinPerSecond = 300;
				loot.expires = now + 0.55;
				Props.resize(loot, itemId, 110, 0.1, 0.12);
			}
		}
		targetX = sx;
		targetY = sy;
	}

	/**
	 * WHAT: Construction: the plank flies from you to what you're building, in a cloud of sawdust, hammer sparks
	 * and chips.
	 *   1. Find the build spot you're working on (anything you can build, remove or repair), on your side of it.
	 *   2. Throw the spinning plank there if "Plank flight" is on.
	 *   3. Burst dust, sparks and chips there if "Dust and sparks" is on.
	 * WHY: You see the material go into the build.
	 * PRE: Client thread. (tx, ty) is in front of you, used when no build spot is found.
	 * POST: Props and particles may be added.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void build(int plankId, LocalPoint at, double tx, double ty, int plane, double now, double amount)
	{
		// The hotspot you're building on, when there is one in reach.
		GameObject spot = workObject(at, "build", "remove", "repair");
		if (spot != null && spot.getLocalLocation() != null)
		{
			double[] e = edge(spot.getLocalLocation().getX(), spot.getLocalLocation().getY(), Math.max(spot.sizeX(), spot.sizeY()),
				at.getX(), at.getY());
			tx = e[0];
			ty = e[1];
		}
		if (config.plankFlight())
		{
			Props.Prop plank = props.launch(props.itemModel(plankId, 120, 0), Props.Group.FLOATING, plane, at.getX(), at.getY(), 70, tx,
				ty, 30, 50, 0.4, false, 0, now);
			if (plank != null)
			{
				plank.spinPerSecond = 700;
				plank.expires = now + 0.45;
				Props.resize(plank, plankId, 120, 0.08, 0.15);
			}
		}
		if (config.buildDust())
		{
			overlay.getParticles().burst(Particles.Kind.DUST, tx, ty, 30, 8, amount);
			overlay.getParticles().burst(Particles.Kind.SPARK, tx, ty, 40, 6, amount);
			overlay.getParticles().burst(Particles.Kind.CHIP, tx, ty, 30, 5, amount);
		}
		targetX = tx;
		targetY = ty;
	}

	/**
	 * WHAT: Agility: a puff of dust and a ring where you land, and the obstacle's XP rising over you.
	 *   1. Stop if effects are off or paused.
	 *   2. Puff dust where you stand if "Landing dust" is on, and pop the XP if "XP pops" is on.
	 *   3. Roll for a rare moment, and update the panel to show Agility.
	 * WHY: Agility gives no item, so the XP drop itself is the sign you cleared an obstacle.
	 * PRE: Client thread. gained is the XP from this obstacle.
	 * POST: Particles and a pop may be added; the panel shows Agility.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void agility(int gained)
	{
		if (!config.enabled() || paused || props == null)
		{
			return;
		}
		Player player = client.getLocalPlayer();
		if (player == null || player.getLocalLocation() == null)
		{
			return;
		}
		WorldView wv = viewOf(player);
		overlay.setView(wv.getId(), wv.getPlane());
		LocalPoint at = player.getLocalLocation();
		double now = seconds();
		if (config.landingDust())
		{
			overlay.getParticles().burst(Particles.Kind.DUST, at.getX(), at.getY(), 5, 10, config.amount().getScale());
			overlay.getParticles().single(Particles.Kind.RIPPLE, at.getX(), at.getY(), 0, 0xD8CBB4, 100, 0.6);
		}
		if (config.agilityPops())
		{
			overlay.addPop(new EffectsOverlay.Pop(-1, agilityText(gained), at.getX(), at.getY(), wv.getPlane(), now));
		}
		if (rollRare())
		{
			rareFlourish(Activity.AGILITY, "Agility", at, wv.getPlane(), now, config.amount().getScale());
		}
		setHint("");
		lastActivity = Activity.AGILITY;
		lastActivityTime = now;
		lastStandPoint = at;
		updateStatus(Activity.AGILITY);
	}

	/**
	 * WHAT: Rolls the dice for a rare moment, or uses a forced one from "Preview a rare one".
	 * WHY: Rare moments are a tiny lottery on each item or action; the preview button needs one on demand.
	 * PRE: Client thread.
	 * POST: The forced flag is cleared.
	 * RETURN: true for a rare moment
	 * THROWS: Nothing.
	 */
	private boolean rollRare()
	{
		boolean rare = forceRare || (config.rareMoments() && random.nextInt(config.rareChance().getOdds()) == 0);
		forceRare = false;
		return rare;
	}

	/**
	 * WHAT: A rare moment's flourish, then it's logged.
	 *   1. A golden glow and ring where the item came from, a ring around you, and a shower of glints.
	 *   2. A twist for each skill: a burst of leaves, a big splash, a fountain of sparks, steam, the fire roaring
	 *      up, light pouring onto the altar, and so on.
	 *   3. Pop "Rare moment!" over you.
	 *   4. Count it, record it in the rare log (saved for your account), and pop any goals it just reached.
	 * WHY: A 1 in 512 moment should feel special and be remembered.
	 * PRE: Client thread. itemName is what turned gold; at is where you stand.
	 * POST: Particles and pops are added; the log is updated and saved.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void rareFlourish(Activity activity, String itemName, LocalPoint at, int plane, double now, double amount)
	{
		Particles p = overlay.getParticles();
		double x = targetX;
		double y = targetY;
		p.single(Particles.Kind.GLOW, x, y, 90, 0xFFD84A, 160, 1.3);
		p.single(Particles.Kind.RIPPLE, x, y, 0, 0xFFD84A, 200, 1.3);
		p.single(Particles.Kind.RIPPLE, at.getX(), at.getY(), 0, 0xFFE89A, 140, 1.0);
		p.burst(Particles.Kind.GLINT, x, y, 90, 24, amount);
		switch (activity)
		{
			case WOODCUTTING:
				p.burst(Particles.Kind.FALLING_LEAF, x, y, 240, 14, amount);
				p.burst(Particles.Kind.CHIP, x, y, 70, 12, amount);
				break;
			case FISHING:
				p.burst(Particles.Kind.DROPLET, x, y, 0, 30, amount);
				p.single(Particles.Kind.RIPPLE, x, y, 0, 0xDCF0FF, 240, 1.8);
				break;
			case MINING:
			case SMELTING:
			case SMITHING:
				p.burst(Particles.Kind.SPARK, x, y, 70, 36, amount);
				p.burst(Particles.Kind.EMBER, x, y, 60, 14, amount);
				break;
			case COOKING:
				p.burst(Particles.Kind.STEAM, x, y, 60, 16, amount);
				p.single(Particles.Kind.GLOW, x, y, 70, 0xFFB050, 200, 1.4);
				break;
			case FIREMAKING:
				p.burst(Particles.Kind.EMBER, x, y, 50, 40, amount);
				p.single(Particles.Kind.GLOW, x, y, 80, 0xFF8A2A, 240, 1.6);
				break;
			case PRAYER:
				p.burst(Particles.Kind.MOTE, x, y, 20, 30, amount);
				p.single(Particles.Kind.GLOW, x, y, 160, 0xFFF0B0, 220, 1.6);
				break;
			case RUNECRAFT:
				p.single(Particles.Kind.GLOW, x, y, 80, 0xB070FF, 220, 1.4);
				p.burst(Particles.Kind.GLINT, x, y, 120, 20, amount);
				break;
			case ALCHING:
			case SPELLCASTING:
				p.burst(Particles.Kind.MAGIC, x, y, 140, 30, amount);
				break;
			case HERBLORE:
				p.burst(Particles.Kind.BUBBLE, x, y, 75, 30, amount);
				break;
			case FARMING:
			case HUNTER:
				p.burst(Particles.Kind.LEAF, x, y, 40, 12, amount);
				p.burst(Particles.Kind.DUST, x, y, 20, 8, amount);
				break;
			case CONSTRUCTION:
			case AGILITY:
				p.burst(Particles.Kind.DUST, x, y, 20, 14, amount);
				p.burst(Particles.Kind.GLINT, at.getX(), at.getY(), 60, 12, amount);
				break;
			default:
				p.burst(Particles.Kind.GLINT, at.getX(), at.getY(), 90, 16, amount);
				break;
		}
		if (config.itemPops())
		{
			overlay.addPop(new EffectsOverlay.Pop(-1, "Rare moment!", at.getX(), at.getY(), plane, now + 0.05));
		}
		rareCount++;
		List<RareLog.Achievement> unlocked = rareLog.record(activity.skillName(), itemName, System.currentTimeMillis());
		if (rareProfile != null)
		{
			configManager.setRSProfileConfiguration(ImmersiveSkillingConfig.GROUP, RARE_LOG_KEY, rareLog.save());
		}
		for (int i = 0; i < unlocked.size(); i++)
		{
			// After the "Rare moment!" pop has risen out of the way.
			overlay.addPop(new EffectsOverlay.Pop(-1, goalText(unlocked.get(i).getTitle()), at.getX(), at.getY(), plane,
				now + 1.0 + i * 1.2));
		}
		refreshPanel();
	}

	/**
	 * WHAT: The pop for a newly reached rare moments goal, such as "Goal reached: Lucky five".
	 * WHY: Kept on its own so it can be tested.
	 * PRE: title is the goal's title.
	 * POST: Nothing changes.
	 * RETURN: the text
	 * THROWS: Nothing.
	 */
	static String goalText(String title)
	{
		return "Goal reached: " + title;
	}

	/** The account setting the rare moments log is saved under. */
	static final String RARE_LOG_KEY = "rareLog";

	/**
	 * WHAT: Loads the rare log for the account you're on, whenever the account changes.
	 * WHY: Each account has its own log, saved in its own RuneLite profile settings.
	 * PRE: Client thread; called every tick.
	 * POST: The log matches the current account.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void syncRareLog()
	{
		String key = configManager.getRSProfileKey();
		if (key != null && !key.equals(rareProfile))
		{
			rareProfile = key;
			rareLog = RareLog.load(configManager.getRSProfileConfiguration(ImmersiveSkillingConfig.GROUP, RARE_LOG_KEY));
			refreshPanel();
		}
	}

	/**
	 * WHAT: The rare log for the account you're on.
	 * WHY: The panel shows totals, goals and the latest golden items from it.
	 * PRE: Any thread; the log is safe to read from the panel.
	 * POST: Nothing changes.
	 * RETURN: the log
	 * THROWS: Nothing.
	 */
	RareLog getRareLog()
	{
		return rareLog;
	}

	/**
	 * WHAT: Plays a preview that's always a rare moment, for the last skill you did (Woodcutting if none yet).
	 * WHY: So you can see what a rare moment looks like without waiting for a 1 in 512.
	 * PRE: Any thread.
	 * POST: The preview plays as a rare moment, and it counts in the log like a real one.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void previewRare()
	{
		forceRare = true;
		Activity last = lastActivity;
		preview(last != null ? last : Activity.WOODCUTTING);
	}

	/**
	 * WHAT: How many rare moments you've had this session.
	 * WHY: Shown in the panel next to the all-time total.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the count
	 * THROWS: Nothing.
	 */
	int getRareCount()
	{
		return rareCount;
	}

	/**
	 * WHAT: The Agility pop's text, such as "+46 Agility XP", with thousands separators.
	 * WHY: Agility gives no item, so its pop shows the XP instead.
	 * PRE: gained is the XP, at least 1 is shown.
	 * POST: Nothing changes.
	 * RETURN: the text
	 * THROWS: Nothing.
	 */
	static String agilityText(int gained)
	{
		return "+" + String.format("%,d", Math.max(1, gained)) + " Agility XP";
	}

	/**
	 * WHAT: Whether a Herblore product is a potion (it bubbles) rather than a clean herb (it sheds leaves).
	 * WHY: Doses in brackets, "potion", "mix" and "brew" all mean liquid.
	 * PRE: itemName may be null.
	 * POST: Nothing changes.
	 * RETURN: true for a potion
	 * THROWS: Nothing.
	 */
	static boolean isPotion(String itemName)
	{
		String name = itemName == null ? "" : itemName.toLowerCase(java.util.Locale.ROOT);
		return name.contains("(") || name.contains("potion") || name.contains("mix") || name.contains("brew");
	}

	/**
	 * WHAT: Small effects while you keep working between items: chips off the tree, splashes, sparks off the rock,
	 * embers, forge sparks and shavings.
	 *   1. Run every other tick, and only while you're still animating on the same spot within a few seconds of
	 *      your last item.
	 *   2. Play a light version (half strength) of the last activity's particles at the same target.
	 * WHY: Items only arrive every few ticks; without this, the gaps between them felt dead.
	 * PRE: Client thread; called every tick.
	 * POST: Particles may be added.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void ambient(Player player, int tick)
	{
		if (lastActivity == null || paused || !config.enabled() || tick % 2 != 0)
		{
			return;
		}
		double now = seconds();
		if (now - lastActivityTime > AMBIENT_SECONDS || player.getAnimation() == -1
			|| lastStandPoint == null || player.getLocalLocation().distanceTo(lastStandPoint) > TILE)
		{
			return;
		}
		double amount = config.amount().getScale() * 0.5;
		Particles particles = overlay.getParticles();
		switch (lastActivity)
		{
			case WOODCUTTING:
				if (config.woodChips())
				{
					particles.burst(Particles.Kind.CHIP, targetX, targetY, 70, 5, amount);
					if (tick % 6 == 0)
					{
						particles.burst(Particles.Kind.FALLING_LEAF, targetX, targetY, 230, 1, 1);
					}
				}
				break;
			case FISHING:
				if (config.splashes())
				{
					particles.burst(Particles.Kind.DROPLET, targetX, targetY, 0, 4, amount);
					if (tick % 4 == 0)
					{
						particles.single(Particles.Kind.RIPPLE, targetX, targetY, 0, 0xDCF0FF, 60, 1.2);
					}
				}
				break;
			case MINING:
				if (config.dustSparks())
				{
					particles.burst(Particles.Kind.SPARK, targetX, targetY, 60, 6, amount);
					particles.burst(Particles.Kind.DUST, targetX, targetY, 50, 2, amount);
					particles.burst(Particles.Kind.STONE, targetX, targetY, 55, 2, amount);
				}
				break;
			case FIREMAKING:
				if (config.fireEmbers())
				{
					// The fire you lit keeps sending up embers while you stand by it.
					particles.burst(Particles.Kind.EMBER, targetX, targetY, 40, 3, amount);
				}
				break;
			case SMELTING:
				if (config.forgeSparks())
				{
					particles.burst(Particles.Kind.EMBER, targetX, targetY, 70, 4, amount);
				}
				break;
			case SMITHING:
				if (config.forgeSparks())
				{
					particles.burst(Particles.Kind.SPARK, targetX, targetY, 75, 8, amount);
				}
				break;
			case FLETCHING:
				if (config.shavings())
				{
					LocalPoint at = player.getLocalLocation();
					particles.burst(Particles.Kind.SHAVING, at.getX(), at.getY(), 70, 2, amount);
				}
				break;
			default:
				// The other skills play once per item.
				break;
		}
	}

	// ---- Panel actions (called on the Swing thread) ----------------------------------------

	/**
	 * WHAT: Plays an activity's effect where you stand, as if you'd just made one item, for the panel's Preview
	 * buttons.
	 *   1. Pick a sample item for the activity: yew logs, a lobster, iron ore, a steel bar, a prayer potion, and so
	 *      on.
	 *   2. Some samples come with what was used (ore and coal for a steel bar, a rune platebody for an alch) so the
	 *      ingredients fly too.
	 *   3. Agility plays its landing; Magic's "Preview a spell" cycles through Superheat, Plank Make, a bolt
	 *      enchant, a ring enchant and String Jewellery.
	 * WHY: So you can see and tune every effect without going out to train each skill.
	 * PRE: Any thread; it hops to the client thread. Does nothing when you're not logged in.
	 * POST: The effect plays.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void preview(Activity activity)
	{
		clientThread.invokeLater(() ->
		{
			if (client.getGameState() != GameState.LOGGED_IN)
			{
				return;
			}
			switch (activity)
			{
				case WOODCUTTING:
					play(activity, ItemID.YEW_LOGS, "Yew logs", Collections.emptyList(), null, 1);
					break;
				case FISHING:
					play(activity, ItemID.RAW_LOBSTER, "Raw lobster", Collections.emptyList(), null, 1);
					break;
				case MINING:
					play(activity, ItemID.IRON_ORE, "Iron ore", Collections.emptyList(), null, 1);
					break;
				case SMELTING:
					play(activity, ItemID.STEEL_BAR, "Steel bar", Arrays.asList(ItemID.IRON_ORE, ItemID.COAL), null, 1);
					break;
				case SMITHING:
					play(activity, ItemID.STEEL_PLATEBODY, "Steel platebody", Collections.emptyList(), null, 1);
					break;
				case FIREMAKING:
					play(activity, ItemID.YEW_LOGS, "Yew logs", Collections.emptyList(), null, 1);
					break;
				case RUNECRAFT:
					play(activity, ItemID.NATURERUNE, "Nature rune", Collections.emptyList(), null, 28);
					break;
				case THIEVING:
					play(activity, ItemID.COINS, "Coins", Collections.emptyList(), null, 54);
					break;
				case HERBLORE:
					play(activity, ItemID._4DOSEPRAYERRESTORE, "Prayer potion(4)", Collections.emptyList(), null, 1);
					break;
				case CRAFTING:
					play(activity, ItemID.SAPPHIRE_RING, "Sapphire ring", Collections.emptyList(), null, 1);
					break;
				case PRAYER:
					play(activity, ItemID.DRAGON_BONES, "Dragon bones", Collections.emptyList(), findObject("altar"), 1);
					break;
				case ALCHING:
					play(activity, ItemID.COINS, "Coins", Arrays.asList(ItemID.RUNE_PLATEBODY, ItemID.NATURERUNE), null, 39000);
					break;
				case FARMING:
					play(activity, ItemID.POTATO, "Potato", Collections.emptyList(), null, 1);
					break;
				case HUNTER:
					play(activity, ItemID.CHINCHOMPA_BIG_CAPTURED, "Red chinchompa", Collections.emptyList(), null, 1);
					break;
				case CONSTRUCTION:
					play(activity, ItemID.PLANK_OAK, "Oak plank", Collections.emptyList(), null, 2);
					break;
				case AGILITY:
					agility(46);
					break;
				case SAILING:
					play(activity, ItemID.SAILING_SMALL_SHIPWRECK_SALVAGE, "Small salvage", Collections.emptyList(), null, 1);
					break;
				case COOKING:
					play(activity, ItemID.SHARK, "Shark", Collections.emptyList(), null, 1);
					break;
				case SPELLCASTING:
				{
					// Each press plays the next spell: Superheat, Plank Make, bolts, a ring, an amulet.
					int[][] demos = {
						{ItemID.STEEL_BAR, ItemID.IRON_ORE, ItemID.COAL},
						{ItemID.PLANK_OAK, ItemID.OAK_LOGS},
						{ItemID.XBOWS_CROSSBOW_BOLTS_ADAMANTITE_TIPPED_RUBY_ENCHANTED, ItemID.XBOWS_CROSSBOW_BOLTS_ADAMANTITE_TIPPED_RUBY},
						{ItemID.RING_OF_RECOIL, ItemID.SAPPHIRE_RING},
						{ItemID.STRUNG_SAPPHIRE_AMULET, ItemID.UNSTRUNG_SAPPHIRE_AMULET}};
					int[] demo = demos[spellDemo++ % demos.length];
					List<Integer> used = new ArrayList<>();
					for (int i = 1; i < demo.length; i++)
					{
						used.add(demo[i]);
					}
					play(activity, demo[0], client.getItemDefinition(demo[0]).getName(), used, null, demo.length == 3 ? 1 : demo[0]
						== ItemID.XBOWS_CROSSBOW_BOLTS_ADAMANTITE_TIPPED_RUBY_ENCHANTED ? 10 : 1);
				}
					break;
				default:
					play(activity, ItemID.UNSTRUNG_YEW_LONGBOW, "Yew longbow (u)", Collections.emptyList(), null, 1);
					break;
			}
		});
	}

	/**
	 * WHAT: Removes every pile and prop now, for the panel's Clear props button.
	 * WHY: A quick way to tidy up, for a screenshot or when things get busy.
	 * PRE: Any thread; it hops to the client thread.
	 * POST: Everything is cleared.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void clearFromPanel()
	{
		clientThread.invokeLater(this::clearAll);
	}

	/**
	 * WHAT: Pauses or resumes new effects, for the panel's Pause button.
	 * WHY: Stops new effects for a while without changing any settings; what's already showing finishes.
	 * PRE: Any thread.
	 * POST: Effects stop or start, and the panel updates.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void setPaused(boolean paused)
	{
		this.paused = paused;
		refreshPanel();
	}

	/**
	 * WHAT: Whether new effects are paused.
	 * WHY: The panel shows Pause or Resume and "paused".
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: true when paused
	 * THROWS: Nothing.
	 */
	boolean isPaused()
	{
		return paused;
	}

	/**
	 * WHAT: The activity showing right now, such as "Woodcutting", or "" when nothing has played yet.
	 * WHY: The panel's "What's showing now" card shows it.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the activity's name, or ""
	 * THROWS: Nothing.
	 */
	String getStatus()
	{
		return status;
	}

	/**
	 * WHAT: How many items are on the current pile.
	 * WHY: The panel shows "Pile: 4 / 6" and fills its bar.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the count
	 * THROWS: Nothing.
	 */
	int getStatusCount()
	{
		return statusCount;
	}

	/**
	 * WHAT: A tip for the panel when effects can't play yet, such as the log basket hint, or "" when there's none.
	 * WHY: Better to say why nothing shows than to show nothing.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the tip, or ""
	 * THROWS: Nothing.
	 */
	String getHint()
	{
		return hint;
	}

	/**
	 * WHAT: Sets the panel's tip, refreshing the panel only when it actually changes.
	 * WHY: This is called often; refreshing every time would waste work.
	 * PRE: text is not null ("" for none).
	 * POST: The tip is set.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void setHint(String text)
	{
		if (!hint.equals(text))
		{
			hint = text;
			refreshPanel();
		}
	}

	/**
	 * WHAT: Whether your inventory holds the basket, barrel, bag or sack for a gathering skill.
	 * WHY: The bag tip should only show when one is really there, and the herb sack fallback only runs with one.
	 * PRE: Client thread.
	 * POST: Nothing changes.
	 * RETURN: true when you carry one
	 * THROWS: Nothing.
	 */
	private boolean carriesBag(Skill skill)
	{
		if (lastInventory == null)
		{
			return false;
		}
		for (int id : lastInventory.keySet())
		{
			if (isBag(skill, client.getItemDefinition(id).getName()))
			{
				return true;
			}
		}
		return false;
	}

	/**
	 * WHAT: Whether an item is the container a gathering skill's items go into: a log or forestry basket for
	 * Woodcutting, a fish barrel or sack for Fishing, a coal or gem bag for Mining, a herb sack for Farming.
	 * WHY: Kept on its own so it can be tested.
	 * PRE: name may be null.
	 * POST: Nothing changes.
	 * RETURN: true for that skill's container
	 * THROWS: Nothing.
	 */
	static boolean isBag(Skill skill, String name)
	{
		if (name == null)
		{
			return false;
		}
		String n = name.toLowerCase(java.util.Locale.ROOT);
		switch (skill)
		{
			case WOODCUTTING:
				return n.contains("basket");
			case FISHING:
				return n.contains("fish barrel") || n.contains("fish sack");
			case MINING:
				return n.contains("coal bag") || n.contains("gem bag");
			case FARMING:
				return n.contains("herb sack");
			default:
				return false;
		}
	}

	/**
	 * WHAT: The tip for a gathering skill whose items have all gone into a bag so far.
	 * WHY: Effects replay the last item; until there is one, the player needs to know why nothing shows and what to
	 * do about it.
	 * PRE: skill is Woodcutting, Fishing or Mining.
	 * POST: Nothing changes.
	 * RETURN: the tip
	 * THROWS: Nothing.
	 */
	static String bagHint(Skill skill)
	{
		switch (skill)
		{
			case WOODCUTTING:
				return "Your logs are going into a basket. Chop one without it and effects will follow.";
			case FISHING:
				return "Your catches are going into a barrel. Catch one without it and effects will follow.";
			default:
				return "Your ore is going into a bag. Mine one without it and effects will follow.";
		}
	}

	/**
	 * WHAT: How many items the current pile can hold, or 0 when the activity doesn't build a pile.
	 * WHY: The panel shows "Pile: 4 / 6" only for gathering.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the cap, or 0
	 * THROWS: Nothing.
	 */
	int getStatusCap()
	{
		return statusCap;
	}

	// ---- Helpers ----------------------------------------------------------------------------

	/**
	 * WHAT: Clears every pile gently, shrinking them away item by item.
	 * WHY: Used for banking and when a pile setting changes. Logging out and map loads use clearAll() instead,
	 * which is instant.
	 * PRE: Client thread.
	 * POST: Piles start shrinking; the plugin forgets them and the panel updates.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void clearPile()
	{
		if (props != null)
		{
			// Shrinks away item by item; logging out and map loads still clear at once (clearAll).
			props.dissolve(Props.Group.PILE, seconds());
			props.dissolve(Props.Group.BASKET, seconds());
		}
		piles.clear();
		lastPile = null;
		statusCount = 0;
		overlay.setPileLabels(Collections.emptyList());
		refreshPanel();
	}

	/**
	 * WHAT: Removes every prop, particle, pop and pile at once, and forgets the current activity.
	 * WHY: For logging out, hopping, a new area, turning effects off and the Clear props button.
	 * PRE: Client thread.
	 * POST: Nothing the plugin made is showing.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void clearAll()
	{
		if (props != null)
		{
			props.clear(null);
		}
		overlay.clear();
		piles.clear();
		lastPile = null;
		lastActivity = null;
		status = "";
		statusCount = 0;
		refreshPanel();
	}

	/**
	 * WHAT: Updates the panel's status: the activity, and for gathering how full the current pile is.
	 * WHY: Called after every effect, so the panel always shows what just played.
	 * PRE: Client thread.
	 * POST: The status is set and the panel refreshed.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void updateStatus(Activity activity)
	{
		status = activity.getDisplayName();
		boolean piles = activity.isGathering();
		statusCount = piles && lastPile != null && lastPile.activity == activity ? lastPile.count : 0;
		statusCap = piles ? config.pileSize().getCount() : 0;
		refreshPanel();
	}

	/**
	 * WHAT: Asks the panel to redraw itself on the Swing thread.
	 * WHY: The plugin runs on the client thread, but Swing must only be touched on its own thread.
	 * PRE: Any thread.
	 * POST: A refresh is queued if the panel exists.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void refreshPanel()
	{
		ImmersiveSkillingPanel p = panel;
		if (p != null)
		{
			SwingUtilities.invokeLater(p::refresh);
		}
	}

	/**
	 * WHAT: The current time in seconds, from the system's high-resolution clock.
	 * WHY: Every animation is timed on this one clock, so props, particles and queued jobs all agree.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: seconds, with fractions
	 * THROWS: Nothing.
	 */
	private static double seconds()
	{
		return System.nanoTime() / 1e9;
	}
}
