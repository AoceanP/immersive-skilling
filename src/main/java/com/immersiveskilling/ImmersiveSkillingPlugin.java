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
public class ImmersiveSkillingPlugin extends Plugin
{
	/** XP and the item it gave can arrive a tick apart; they still count as one action. */
	/** This release, for bug reports. A test keeps it equal to runelite-plugin.properties. */
	static final String VERSION = "1.6.0";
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
	 * One pile beside the resource it came from: where it is, which way it's turned, and how full.
	 */
	/** Something to run at a set time, on the client thread. */
	private static final class Later
	{
		final double at;
		final Runnable run;

		Later(double at, Runnable run)
		{
			this.at = at;
			this.run = run;
		}
	}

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
	 * An item that arrived in the inventory, with what left it in the same change. When nothing
	 * arrived, each item that left is recorded with used set, for Firemaking.
	 */
	static final class Gain
	{
		final int itemId;
		final int quantity;
		final int tick;
		final List<Integer> lost;
		final boolean used;

		Gain(int itemId, int quantity, int tick, List<Integer> lost, boolean used)
		{
			this.itemId = itemId;
			this.quantity = quantity;
			this.tick = tick;
			this.lost = lost;
			this.used = used;
		}
	}

	@Provides
	ImmersiveSkillingConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(ImmersiveSkillingConfig.class);
	}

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
	 * WHAT: Notices the tree or rock you were working on running out: a stump or an empty rock
	 * appears where it stood.
	 * WHY: The moment a tree falls or a rock is mined out deserves a beat of its own.
	 * PRE: Client thread.
	 * POST: May play a depletion moment.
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
	 * WHY: The stump appears at the same middle as the tree it replaces.
	 * PRE: Points in local units.
	 * POST: Nothing changes.
	 * RETURN: true when they're within half a tile on both axes
	 * THROWS: Nothing.
	 */
	static boolean sameSpot(double ax, double ay, double bx, double by)
	{
		return Math.abs(ax - bx) <= TILE / 2 && Math.abs(ay - by) <= TILE / 2;
	}

	/**
	 * WHAT: A depletion moment: a tree that falls puffs dust from its stump while leaves rain
	 * down; a rock that runs out crumbles into stones and dust.
	 * WHY: Without it a tree just swaps for a stump with nothing to mark the end of the job.
	 * PRE: Client thread. (x, y) is the resource's middle, size its width in tiles (0 or more).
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
	 * WHAT: Plays a tree falling or a rock crumbling on the tile in front of you.
	 * WHY: The panel's preview buttons; waiting for a tree to fall takes a while.
	 * PRE: Any thread. activity is WOODCUTTING or MINING.
	 * POST: The moment plays on the client thread when logged in.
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
	 * WHAT: Plays the last item again when a gathering skill gave XP but nothing arrived.
	 * WHY: With a log basket, fish barrel or bag open, the item goes straight in, so there's no
	 * inventory change to match. Without this those players saw no effects at all.
	 * PRE: Client thread; called every tick, after the item for an XP drop would have arrived.
	 * POST: May play one effect per gathering skill.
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
	 * WHY: Replaying the last item you had showed teak logs at a redwood (issue #18) and coal at a
	 * Sunstone rock (issue #17).
	 * PRE: Client thread. remembered is the last item the skill gave you.
	 * POST: Nothing changes.
	 * RETURN: the item, or -1 when this resource has never given one you can show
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
	 * WHY: With an open herb sack nothing reaches your pack, so pops and soil never played (issue #19).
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

	@Subscribe
	public void onWidgetLoaded(WidgetLoaded event)
	{
		if (event.getGroupId() == InterfaceID.BANKMAIN && config.clearWhen() != ImmersiveSkillingConfig.ClearWhen.LOGOUT)
		{
			clearPile();
		}
	}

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
	 * WHAT: Pairs each new item with the skill that gave XP in the same tick (or one apart),
	 * and plays the effect.
	 * WHY: An item alone could be a bank withdrawal; XP alone could be from anything. Together
	 * they say exactly what you just did.
	 * PRE: Client thread.
	 * POST: Matched items are played and removed from the pending list.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void match()
	{
		match(false);
	}

	/**
	 * WHAT: Matches waiting items to XP; with endOfTick false, skills that take any item wait.
	 * WHY: Fletching, Herblore, Crafting, Thieving, Farming and Hunter can't tell a product from an
	 * item you just took off, so they're matched once the tick's equipment change is in (issue #6).
	 * PRE: Client thread.
	 * POST: Matched items are played and removed from the pending list.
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
	 * WHY: Superheat, Plank Make, enchants and String Jewellery swap one item for another; see
	 * Activity.spell.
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
	 * WHAT: Where an effect comes from: the furnace, anvil, fire, altar, or who you're stealing from.
	 * WHY: Bars come out of the furnace you use, runes out of the altar, loot out of the pocket.
	 * PRE: Client thread.
	 * POST: Nothing changes.
	 * RETURN: the place, or null to use the tile in front of you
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
	 * WHAT: Remembers the last item a gathering skill gave you, in the settings.
	 * WHY: So a basket or barrel gets effects even right after logging in.
	 * PRE: Client thread.
	 * POST: The item is saved when it changed.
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
	 * WHAT: Whether a skill counts any item that arrives as its product.
	 * WHY: These can't tell a product from a swapped item by name, so they wait for the tick to end.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: true for Fletching, Thieving, Herblore, Crafting, Farming, Hunter and Sailing (sorting)
	 * THROWS: Nothing.
	 */
	static boolean takesAnyItem(Skill skill)
	{
		return skill == Skill.FLETCHING || skill == Skill.THIEVING || skill == Skill.HERBLORE || skill == Skill.CRAFTING
			|| skill == Skill.FARMING || skill == Skill.HUNTER || skill == Skill.SAILING || skill == Skill.COOKING;
	}

	/**
	 * WHAT: Whether an item that arrived is just a potion with one dose fewer, or the empty vial.
	 * WHY: Drinking a Prayer potion(4) leaves a Prayer potion(3); that isn't Herblore (issue #6).
	 * PRE: lost holds the names of what left the inventory in the same change; either may hold nulls.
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

	private static final java.util.regex.Pattern DOSE = java.util.regex.Pattern.compile("(.+)\\((\\d)\\)");

	static boolean isShown(Skill skill)
	{
		return skill == Skill.WOODCUTTING || skill == Skill.FISHING || skill == Skill.MINING || skill == Skill.SMITHING
			|| skill == Skill.FLETCHING || skill == Skill.FIREMAKING || skill == Skill.RUNECRAFT || skill == Skill.THIEVING
			|| skill == Skill.HERBLORE || skill == Skill.CRAFTING || skill == Skill.PRAYER || skill == Skill.MAGIC
			|| skill == Skill.FARMING || skill == Skill.HUNTER || skill == Skill.AGILITY || skill == Skill.CONSTRUCTION
			|| skill == Skill.SAILING || skill == Skill.COOKING;
	}

	/**
	 * WHAT: The names of the given items.
	 * WHY: Sailing is told apart by what left the inventory with an item.
	 * PRE: Client thread.
	 * POST: Nothing changes.
	 * RETURN: the names, in the same order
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
	 * WHAT: The nearest object within 3 tiles whose name contains one of the given words, e.g. "anvil".
	 * WHY: Hot bars appear at the furnace you're using and items on the anvil you're using.
	 * PRE: Client thread.
	 * POST: Nothing changes.
	 * RETURN: its location, or null if there isn't one nearby
	 * THROWS: Nothing.
	 */
	private LocalPoint findObject(String... words)
	{
		return findObjectWithin(3, words);
	}

	/**
	 * WHAT: Like findObject, but within the given number of tiles.
	 * WHY: Your salvaging hook or trawling net can be at the far end of a long boat.
	 * PRE: Client thread.
	 * POST: Nothing changes.
	 * RETURN: its location, or null if there isn't one in reach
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
	 * WHAT: The worldview you're standing on: the main world, or your Sailing boat.
	 * WHY: On a boat your position is on the boat's own worldview. Effects placed in the main
	 * world from that position landed somewhere out at sea, so boat fishing showed nothing.
	 * PRE: Client thread.
	 * POST: Nothing changes.
	 * RETURN: the player's worldview, or the main one if the player has none
	 * THROWS: Nothing.
	 */
	private WorldView viewOf(Player player)
	{
		WorldView wv = player == null ? null : player.getWorldView();
		return wv != null ? wv : client.getTopLevelWorldView();
	}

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
	 * WHAT: Plays the effect for one item made by an activity.
	 * WHY: The heart of the plugin: decides which props fly where and which particles burst.
	 * PRE: Client thread. station is the furnace, anvil, fire, altar or loot source, or null.
	 * quantity is how many arrived (or were used), for the pop.
	 * POST: Props and particles are added; the panel status is updated.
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
	 * WHAT: Which pile an item goes on: one per resource (the tree, rock, fishing spot or patch's
	 * tile), one shared pile when no resource was found, and one on your own tile on a boat.
	 * WHY: Each resource keeps its own pile instead of everything landing in one place.
	 * PRE: size is the resource's width in tiles, or 0 when none was found.
	 * POST: Nothing changes.
	 * RETURN: the key; items with the same key share a pile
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
	 * WHAT: Starts a new pile: beside its resource on land, on your own tile on a boat, or behind
	 * you when the resource wasn't found.
	 * WHY: Several piles can be out at once; past MAX_PILES the oldest shrinks away first.
	 * PRE: Client thread.
	 * POST: The pile is in the list (and a basket is out for fishing).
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
	 * WHAT: The middle of a free tile right beside a resource, nearest you, not used by another pile.
	 * WHY: The tree's logs pile up at that tree; the next tree gets its own pile.
	 * PRE: Client thread. (midX, midY) is the resource's middle in local units.
	 * POST: Nothing changes.
	 * RETURN: {x, y} in local units, or null if no tile beside it is free
	 * THROWS: Nothing.
	 */
	/**
	 * WHAT: The way you're facing, as a unit vector in local units.
	 * WHY: Smithing and smelting piles need it, and those effects aren't given it.
	 * PRE: Client thread.
	 * POST: Nothing changes.
	 * RETURN: {x, y}
	 * THROWS: Nothing.
	 */
	private double[] facing()
	{
		Player player = client.getLocalPlayer();
		double angle = player == null ? 0 : player.getCurrentOrientation() * Math.PI * 2 / 2048;
		return new double[]{-Math.sin(angle), -Math.cos(angle)};
	}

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
	 * WHAT: What you used flies from you into what you're making: bars onto the anvil, the herb
	 * and vial into the potion, logs under the knife, the uncut gem under the chisel.
	 * WHY: The product appearing out of nothing skipped half the story; now you see the
	 * ingredients go in, then the product come out.
	 * PRE: Client thread. show is the skill's "Ingredients fly in" switch (issue #13); lost holds
	 * what left your inventory; (x, y, z) is where the product appears, z above the ground.
	 * POST: Up to two small props are added.
	 * RETURN: how long until they arrive, in seconds (0 when nothing went in), so the product can
	 * appear just as they do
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
	 * WHAT: Where a gathered resource comes from: the edge of the tree, rock or patch you're
	 * working (on your side), or the fishing spot you're fishing.
	 * WHY: Everything used to start from the tile in front of you; a big yew's trunk or a
	 * fishing spot two tiles out are somewhere else.
	 * PRE: Client thread. (tx, ty) is the tile in front of you, used if nothing is found.
	 * POST: Nothing changes.
	 * RETURN: {x, y, middleX, middleY, size in tiles (0 when nothing was found)} in local units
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
	 * WHY: Trees say "Chop down" (Gauntlet roots "Cut"), rocks "Mine", patches "Harvest" or "Pick".
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the lower case action starts, or null when the activity has no such resource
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
	 * WHAT: The resource beside you with one of the actions: the side facing you, its middle, its size.
	 * WHY: Shared by source() and the watch kept while you work.
	 * PRE: Client thread.
	 * POST: Nothing changes.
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

	private void rememberSource(Activity activity, LocalPoint at, double[] found)
	{
		sourceActivity = activity;
		sourceName = foundName;
		sourceSeen = found;
		sourceStand = at;
		sourceTick = client.getTickCount();
	}

	/**
	 * WHAT: While you keep chopping, mining or picking, remembers the resource you're at.
	 * WHY: A rock that gives one ore is gone by the time that ore arrives; this saw it a tick before.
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
	 * WHAT: Hands the overlay a label for each pile you can see: how many, and of what.
	 * WHY: Hovering a pile tells you how much you've gathered there.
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
	 * WHAT: A pile's hover text: "23 Yew logs".
	 * WHY: Kept apart so it can be tested.
	 * PRE: name may be null or empty.
	 * POST: Nothing changes.
	 * RETURN: the text
	 * THROWS: Nothing.
	 */
	static String pileText(int count, String name)
	{
		return name == null || name.isEmpty() ? count + " here" : count + " " + name;
	}

	/**
	 * WHAT: A level-up moment: a ring of golden light and sparkles around you, and the new level
	 * rising over you, on top of the game's own fireworks.
	 * WHY: Levelling deserves a little more; it adds to the classic fireworks and never replaces them.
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
	 * WHAT: The level-up pop: "Woodcutting level 70".
	 * WHY: Kept apart so it can be tested.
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
	 * WHY: It's off by default, so you can see it before turning it on.
	 * PRE: Any thread.
	 * POST: The moment plays on the client thread when logged in.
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
	 * WHAT: The object within two tiles that has one of the given right-click actions, e.g. the
	 * tree you can "Chop down", nearest first and in front of you when two are as near.
	 * WHY: Matching by action finds every tree, rock and patch the game has, without a list.
	 * PRE: Client thread. actions are lower case starts of the actions, e.g. "chop".
	 * POST: Nothing changes.
	 * RETURN: the object, or null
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
	 * WHY: Trees say "Chop down", rocks "Mine", patches "Harvest" or "Pick"; the exact wording varies.
	 * PRE: actions may be null or hold nulls; wanted are lower case.
	 * POST: Nothing changes.
	 * RETURN: true if one matches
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
	 * WHAT: The point on an object's edge facing you, from its middle and its size in tiles.
	 * WHY: A log comes off the trunk on your side, ore off the face you're hitting, a bar out of
	 * the furnace's mouth, not out of the middle of the object.
	 * PRE: (cx, cy) is the object's middle and (px, py) is you, in local units; size >= 1.
	 * POST: Nothing changes.
	 * RETURN: {x, y}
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
	 * WHAT: Where a new pile goes: the middle of a free tile beside and behind you.
	 * WHY: A fixed spot behind you could be a wall, a tree or the sea.
	 * PRE: Client thread. (fx, fy) is the way you face, as a unit vector.
	 * POST: Nothing changes.
	 * RETURN: {x, y} in local units
	 * THROWS: Nothing.
	 */
	/**
	 * WHAT: Where a pile goes on a boat: on your own tile, just behind your feet.
	 * WHY: Boats are small; a tile beside or behind you can be over the water, as on a raft.
	 * Your own tile is always deck, whatever the boat.
	 * PRE: (x, y) is where you stand and (fx, fy) the way you face, as a unit vector, in local units.
	 * POST: Nothing changes.
	 * RETURN: {x, y} in local units
	 * THROWS: Nothing.
	 */
	static double[] boatPileSpot(double x, double y, double fx, double fy)
	{
		return new double[]{x - fx * BOAT_PILE_BACK, y - fy * BOAT_PILE_BACK};
	}

	/**
	 * WHAT: Whether you're standing on a boat rather than the main world.
	 * WHY: Piles go on your own tile on a boat, where the tiles around you may be the sea.
	 * PRE: Client thread.
	 * POST: Nothing changes.
	 * RETURN: true on a boat's deck
	 * THROWS: Nothing.
	 */
	private boolean onBoat()
	{
		Player player = client.getLocalPlayer();
		WorldView wv = player == null ? null : player.getWorldView();
		return wv != null && !wv.isTopLevel();
	}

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

	private Model[] heatModels(int itemId)
	{
		Model[] models = new Model[Props.HEAT_STEPS + 1];
		for (int i = 0; i <= Props.HEAT_STEPS; i++)
		{
			models[i] = props.itemModel(itemId, 128, i);
		}
		return models;
	}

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
	 * WHAT: Minigame hand-ins: pay-dirt drops into the Motherlode hopper, ore onto the Blast Furnace
	 * conveyor belt, harpoonfish into a Tempoross ammunition crate.
	 * WHY: Minigames were where you spend hours with nothing to see; these hand-ins give no item and
	 * often no XP, so they're caught by what left your inventory beside the object.
	 * PRE: Client thread. count is how many left.
	 * POST: Props, particles and a pop may be added; depositTick is set.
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
	 * WHAT: The nearest creature within reach tiles whose name contains the word.
	 * WHY: Guardian stones are handed to the Great Guardian, which is a creature, not an object.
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
	 * WHAT: Whether you're in the Tempoross fight.
	 * WHY: There, Fishing XP comes from harpooning Tempoross and filling crates as well as from
	 * catches, so the fish barrel fallback must not replay your last fish (issue #9).
	 * PRE: Client thread.
	 * POST: Nothing changes.
	 * RETURN: true when Tempoross, a spirit pool or an ammunition crate is near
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
	 * WHAT: Giants' Foundry: when Smithing XP comes in beside the trip hammer, grindstone or
	 * polishing wheel, that station throws sparks or glints.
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
	 * WHAT: One strike at a Giants' Foundry station: the hammer's sparks and embers, the
	 * grindstone's spray of sparks, or the polishing wheel's glints.
	 * WHY: Shared by the real work and the panel's preview.
	 * PRE: Client thread. station is one of FOUNDRY_STATIONS; (x, y) is where it stands.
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
	 * WHAT: An imp pops in on a pile in a puff, hops while the pile goes, then teleports off.
	 * WHY: Issue #11: a cute send-off for a pile when you walk away. Off by default.
	 * PRE: Client thread. (x, y) is the pile; at is where you are, so the imp faces you.
	 * POST: A prop is added and two puffs are queued.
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

	/** The puff of smoke and sparkle an imp teleports in and out with. */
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
	 * WHY: So you can see the imp without building and leaving a pile.
	 * PRE: Any thread.
	 * POST: The effect plays on the client thread when logged in.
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
	 * PRE: Any thread.
	 * POST: The effect plays on the client thread when logged in.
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
	 * WHAT: The Motherlode Mine sack: cleaned ore and nuggets fly up out of it to you.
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
	 * WHAT: Throws up to three of an item from one point to another, with a burst at the object
	 * end and a pop.
	 * WHY: Shared by the hand-ins and the sack, which only differ in direction.
	 * PRE: Client thread; props exists. toYou is true when the items fly to you.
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
	 * WHY: So you can see the minigame effects without walking to a hopper.
	 * PRE: Any thread.
	 * POST: The effect plays on the client thread when logged in.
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
	 * WHAT: The pop's text: "+15 Arrow shaft", or "-1 Yew logs" for what you burnt or buried.
	 * WHY: It used to say "+1" even when 15 arrived at once.
	 * PRE: None.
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
	 * WHY: Cooking is off by default so it doesn't double up with other cooking plugins; with
	 * every switch off it plays nothing at all, not even a pop or a rare moment.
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
	 * WHY: Food is cooked on it, so steam and the cooked food come from there.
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
	 * WHAT: Cooking: the food sizzles on the range or fire, steam rises, and the cooked food lifts
	 * off and flies to you (or onto a pile with "Piles for made items"). Mixing a pie or pizza with
	 * no range nearby plays in front of you.
	 * WHY: Cooking was the biggest skill with nothing to see.
	 * PRE: Client thread. range is the range or fire nearby, or null.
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
	 * WHAT: Burnt food: a puff of dark smoke off the range or fire.
	 * WHY: Burning gives no XP, so it's caught by the burnt item arriving beside a range.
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
	 * WHAT: Firemaking: the log arcs onto the fire and embers rise.
	 * WHY: Lighting a fire was the one gathering-style skill with nothing to see.
	 * PRE: Client thread. fire is the fire or brazier nearby, or null.
	 * POST: A prop and particles are added.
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
	 * WHAT: Runecraft: up to six of your new runes burst up out of the altar, with glints.
	 * WHY: Crafting a whole inventory of runes happens in one tick and looked like nothing.
	 * PRE: Client thread. altar is the altar nearby, or null.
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
	 * WHAT: Thieving: what you stole flies from the pocket or stall to you, with glints.
	 * WHY: Shows where the loot came from.
	 * PRE: Client thread. source is who or what you're stealing from, or null for in front of you.
	 * POST: A prop and particles are added.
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
	 * WHAT: Sailing: salvage swings up out of the sea from your salvaging hook onto a pile on deck;
	 * sorted finds burst out of the salvaging station; courier crates swing from you onto the
	 * ledger table.
	 * WHY: Sailing was the one big skill with nothing to see. Everything stays on your own boat or
	 * the pier, since wrecks and shoals are out in the main world while you stand on the boat.
	 * PRE: Client thread.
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
	 * WHAT: Herblore: the potion or clean herb appears in front of you; potions bubble, herbs
	 * shed a few leaves.
	 * WHY: Mixing and cleaning had no feedback beyond the inventory.
	 * PRE: Client thread.
	 * POST: A prop and particles are added.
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
	 * WHAT: Crafting: the finished item rises in front of you; gems and jewellery glint, the
	 * rest gives a puff of dust.
	 * WHY: Cutting a gem or spinning a bowl had nothing to see beyond the inventory.
	 * PRE: Client thread.
	 * POST: A prop and particles are added.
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
	 * WHAT: Whether a Crafting product shines: cut gems, jewellery, gold, silver and glass.
	 * WHY: Those glint; leather, pottery and string get a puff of dust instead.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: true for shiny things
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

	private static final String[] SHINY = {"opal", "jade", "topaz", "sapphire", "emerald", "ruby", "diamond", "dragonstone",
		"onyx", "zenyte", "gold", "silver", "glass", "orb", "ring", "amulet", "necklace", "bracelet", "tiara"};

	/**
	 * WHAT: Prayer: the bone arcs onto the altar, or sinks into the ground when buried, and soft
	 * light rises.
	 * WHY: Offering a whole inventory of bones was the quietest training in the game.
	 * PRE: Client thread. altar is the altar beside you, or null when burying.
	 * POST: A prop and particles are added.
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
	 * WHAT: Alching: the item vanishes above you in a green flash and coins burst out and fall.
	 * WHY: High alching is clicked thousands of times; now each cast pays out visibly.
	 * PRE: Client thread. lost holds what left the inventory, the alched item and its runes.
	 * POST: Props and particles are added.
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
	 * WHAT: An item-changing spell: what you cast it on flashes and vanishes above you, and what
	 * it became appears in its place, then drops into your pack. Superheat ends in embers and a
	 * red-hot bar that cools, Plank Make in shavings, an enchant in a flash of the gem's colour,
	 * and String Jewellery in a soft white glow.
	 * WHY: Enchanting, Superheat and Plank Make are cast thousands of times with nothing to see.
	 * PRE: Client thread. lost holds what left the inventory, the item and its runes.
	 * POST: Props and particles are added, if that spell's switch is on.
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
	 * WHAT: Which of the items that left was the one alched: the first that isn't a rune.
	 * WHY: Casting uses up runes in the same tick as the item.
	 * PRE: Client thread.
	 * POST: Nothing changes.
	 * RETURN: its item id, or -1 if there isn't one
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
	 * WHAT: Hunter: a puff where the catch came from, and the catch flies to you.
	 * WHY: Checking a trap or netting a butterfly showed nothing but the inventory.
	 * PRE: Client thread. source is the trap, net target, or null for in front of you.
	 * POST: A prop and particles are added.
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
	 * WHAT: Construction: the plank flies from you to what you're building, in a cloud of
	 * sawdust with a few hammer sparks.
	 * WHY: Building a whole room of furniture showed only the planks leaving your inventory.
	 * PRE: Client thread. (tx, ty) is the tile in front of you, where you build.
	 * POST: A prop and particles are added.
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
	 * WHAT: Agility: a puff of dust where you land, and the obstacle's XP rising over you.
	 * WHY: Laps are the same clicks over and over; this marks each obstacle cleared.
	 * PRE: Client thread. gained is the XP from this obstacle.
	 * POST: Particles and a pop are added; the panel status is updated.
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
	 * WHAT: Rolls for a rare moment, or takes a forced one from "Preview a rare one".
	 * WHY: One place decides, so every skill uses the same chance setting.
	 * PRE: Client thread.
	 * POST: A forced rare is used up.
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
	 * WHAT: A rare moment's flourish: a golden flash and ring of light, a shower of glints, and a
	 * twist for each skill (a burst of leaves, a big splash, a fountain of sparks, the fire
	 * roaring up, light pouring onto the altar...).
	 * WHY: A 1-in-100 surprise keeps a long grind fun, and it's a moment worth clipping.
	 * PRE: Client thread. targetX/targetY are where this activity's effect is centred.
	 * POST: Particles and a "Rare moment!" pop are added; the log is updated and saved, and each
	 * achievement it unlocks gets its own pop.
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
	 * WHAT: The pop for a newly reached rare moments goal: "Goal reached: Lucky five".
	 * WHY: "Achievement: Lucky five" read like a bug report (issue #7).
	 * PRE: title is the goal's name.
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
	 * WHAT: Loads the rare moments log when the account changes.
	 * WHY: Each account has its own golden moments and achievements.
	 * PRE: Client thread; called every tick while logged in.
	 * POST: The log is the current account's.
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

	RareLog getRareLog()
	{
		return rareLog;
	}

	/**
	 * WHAT: Plays a preview that's always a rare moment, for the last skill you did.
	 * WHY: So you can see one without waiting for the 1 in 100.
	 * PRE: Any thread.
	 * POST: The next effect is rare.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void previewRare()
	{
		forceRare = true;
		Activity last = lastActivity;
		preview(last != null ? last : Activity.WOODCUTTING);
	}

	int getRareCount()
	{
		return rareCount;
	}

	/**
	 * WHAT: The Agility pop's text, e.g. "+46 Agility XP".
	 * WHY: Agility gives XP, not an item, so the pop says what you earned instead.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the text
	 * THROWS: Nothing.
	 */
	static String agilityText(int gained)
	{
		return "+" + String.format("%,d", Math.max(1, gained)) + " Agility XP";
	}

	/**
	 * WHAT: Whether a Herblore product is a potion (it bubbles) rather than a cleaned herb.
	 * WHY: Potions are named with their doses, e.g. "Prayer potion(3)", or as a mix or brew.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: true for potions
	 * THROWS: Nothing.
	 */
	static boolean isPotion(String itemName)
	{
		String name = itemName == null ? "" : itemName.toLowerCase(java.util.Locale.ROOT);
		return name.contains("(") || name.contains("potion") || name.contains("mix") || name.contains("brew");
	}

	/**
	 * WHAT: Small effects while you keep working: chips, sparks, splashes, embers, shavings.
	 * WHY: Between items the scene would otherwise go still; these keep it alive while your
	 * character is still animating at the same spot.
	 * PRE: Client thread; called every tick.
	 * POST: May add a few particles every other tick.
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
	 * WHAT: Plays an activity's effect at your feet, as if you'd just made one item.
	 * WHY: The panel's Preview button lets you try each effect without training.
	 * PRE: Any thread; the work is done on the client thread.
	 * POST: An effect plays if you're logged in.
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

	void clearFromPanel()
	{
		clientThread.invokeLater(this::clearAll);
	}

	void setPaused(boolean paused)
	{
		this.paused = paused;
		refreshPanel();
	}

	boolean isPaused()
	{
		return paused;
	}

	String getStatus()
	{
		return status;
	}

	int getStatusCount()
	{
		return statusCount;
	}

	/**
	 * WHAT: A tip for the panel when effects can't play yet, or "" when there's nothing to say.
	 * WHY: With a basket or barrel from the first catch, nothing plays until one item arrives
	 * normally; without a tip that looks like the plugin is broken.
	 * PRE: Any thread.
	 * POST: Nothing changes.
	 * RETURN: the tip, never null
	 * THROWS: Nothing.
	 */
	String getHint()
	{
		return hint;
	}

	private void setHint(String text)
	{
		if (!hint.equals(text))
		{
			hint = text;
			refreshPanel();
		}
	}

	/**
	 * WHAT: Whether your inventory holds the basket, barrel or bag for a gathering skill.
	 * WHY: Only then is a missing item explained by a bag.
	 * PRE: Client thread.
	 * POST: Nothing changes.
	 * RETURN: true if one is in the last inventory seen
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
	 * WHAT: Whether an item is the basket, barrel or bag a gathering skill's items go into.
	 * WHY: The bag tip should only show when one is really there, not for XP from other things
	 * such as Forestry events.
	 * PRE: name may be null.
	 * POST: Nothing changes.
	 * RETURN: true for a log or forestry basket, fish barrel or sack, coal or gem bag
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
	 * WHAT: The tip for a gathering skill whose items all went into a bag so far.
	 * WHY: Effects replay the last item; until there is one, the player needs to know why.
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

	int getStatusCap()
	{
		return statusCap;
	}

	// ---- Helpers ----------------------------------------------------------------------------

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

	private void updateStatus(Activity activity)
	{
		status = activity.getDisplayName();
		boolean piles = activity.isGathering();
		statusCount = piles && lastPile != null && lastPile.activity == activity ? lastPile.count : 0;
		statusCap = piles ? config.pileSize().getCount() : 0;
		refreshPanel();
	}

	private void refreshPanel()
	{
		ImmersiveSkillingPanel p = panel;
		if (p != null)
		{
			SwingUtilities.invokeLater(p::refresh);
		}
	}

	private static double seconds()
	{
		return System.nanoTime() / 1e9;
	}
}
