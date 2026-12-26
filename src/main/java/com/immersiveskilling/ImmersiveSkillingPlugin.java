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
import com.immersiveskilling.kit.core.Checks;
import com.immersiveskilling.kit.core.GameUnits;
import com.immersiveskilling.kit.props.FlightFeel;
import com.immersiveskilling.kit.props.Prop;
import com.immersiveskilling.kit.props.PropGroup;
import com.immersiveskilling.kit.props.PropPath;
import com.immersiveskilling.kit.props.Props;
import com.immersiveskilling.kit.props.Toss;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.function.IntPredicate;
import javax.inject.Inject;
import javax.swing.SwingUtilities;
import net.runelite.api.Actor;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.GameObject;
import net.runelite.api.GameState;
import net.runelite.api.Item;
import net.runelite.api.ItemContainer;
import net.runelite.api.Model;
import net.runelite.api.NPC;
import net.runelite.api.ObjectComposition;
import net.runelite.api.Perspective;
import net.runelite.api.Player;
import net.runelite.api.Scene;
import net.runelite.api.Skill;
import net.runelite.api.Tile;
import net.runelite.api.TileItem;
import net.runelite.api.TileObject;
import net.runelite.api.WallObject;
import net.runelite.api.WorldEntity;
import net.runelite.api.WorldView;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.events.BeforeRender;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.events.GameObjectDespawned;
import net.runelite.api.events.GameObjectSpawned;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.HitsplatApplied;
import net.runelite.api.events.ItemContainerChanged;
import net.runelite.api.events.ItemSpawned;
import net.runelite.api.events.NpcChanged;
import net.runelite.api.events.StatChanged;
import net.runelite.api.events.WidgetLoaded;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.NpcID;
import net.runelite.api.gameval.ObjectID;
import net.runelite.api.gameval.VarbitID;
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
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * WHAT: The plugin itself: it watches your skilling and plays purely visual effects for it.
 * FUNCTION: It works in four steps:
 * 1. onStatChanged() hears about XP drops, and onItemContainerChanged() hears about items arriving or leaving.
 * 2. match() pairs an XP drop with the item that came with it, and Activity.classify() works out what you did.
 * 3. play() shows the effect: logs pile up beside you, your catch flies into a crate of ice, ore tumbles into a
 *    sack, bars come out of the furnace red-hot, runes burst from the altar, loot flies to you, and so on.
 * 4. Every tick, onGameTick() tidies up: it marks the piles you walked away from, labels piles for hovering,
 *    covers items that went into a bag, and plays small effects while you keep working.
 * What lands beside you is in Piles, where a pile goes is in SpotFinder, how things fly is in Flights and how they
 * are painted is in ItemModels. The original look skips the paint, the containers and the HD effects, and nothing
 * else.
 * Places with their own rules (Shooting Stars, Forestry, Volcanic Mine, Zalcano, Mastering Mixology, the
 * Hallowed Sepulchre and lucky finds) are spotted here, and their looks live in WorkplaceEffects.
 * WHY: Skilling is most of the game, and most of it has nothing to look at beyond an XP drop. This makes the work
 * feel physical. It only reacts to things the game already told you (your XP and your inventory), never changes
 * how the game plays, and only you can see it.
 * PRE: RuneLite starts and stops it. Every game event arrives on the client thread; the panel calls in from the
 * Swing thread and hops over with onClientThread().
 * POST: Effects are cleared when the plugin stops.
 * RETURN: Not applicable.
 * THROWS: Nothing; every event handler runs its work inside safely().
 */
@PluginDescriptor(
	name = "Immersive Skilling",
	description = "Visual only: log piles, catch baskets, ore chunks, red-hot metal, logs on the fire, rune bursts, flying loot, bubbling potions and pops while you skill",
	tags = {"immersive", "visual", "cosmetic", "woodcutting", "fishing", "mining", "smithing", "smelting", "fletching",
		"firemaking", "runecraft", "thieving", "herblore", "skilling"}
)
public class ImmersiveSkillingPlugin extends Plugin
{
	/** Logs at debug level only, as the Plugin Hub asks. */
	private static final Logger LOG = LoggerFactory.getLogger(ImmersiveSkillingPlugin.class);

	/** The size of the blank sidebar icon used if the real one can't be loaded. */
	static final int FALLBACK_ICON_PIXELS = 16;
	/** This release, for bug reports. A test keeps it equal to runelite-plugin.properties. */
	static final String PLUGIN_VERSION = "1.12.0";
	/** XP and the item it gave can arrive a tick apart; they still count as one action. */
	static final int MATCH_TICKS = 1;
	/** Unmatched items are forgotten after this many ticks (a bank withdrawal never matches). */
	static final int PENDING_TICKS = 2;
	/** How many ticks a resource you were working on is remembered after it runs out. */
	private static final int SOURCE_TICKS = 6;
	/** Ambient sparks and chips keep going this long (seconds) after the last item. */
	static final double AMBIENT_SECONDS = 6;
	/** In-between effects play at this share of the Effect amount, so they never outshine a real item. */
	static final double AMBIENT_SCALE = 0.5;
	/**
	 * While a swing was seen this recently (seconds), in-between effects follow your swings; after that they fall back
	 * to every FALLBACK_TICKS ticks, for skilling animations that never loop.
	 */
	static final double SWING_GRACE_SECONDS = 1.8;
	/** Woodcutting drops a leaf every this many beats. */
	static final int LEAF_EVERY_BEATS = 3;
	/** Fishing makes a ripple every this many beats. */
	static final int RIPPLE_EVERY_BEATS = 2;
	/** One tile, in the game's local units. */
	private static final int TILE_SIZE = GameUnits.TILE_SIZE;
	/** Height of your hands, where items leave from and fly back into your pack. */
	static final double HAND_HEIGHT = Flights.HAND_HEIGHT;
	/** How far in front of you made items appear, in local units. */
	static final int IN_FRONT = 80;
	/** Where a source's size is kept, after its near side and its middle. */
	private static final int SOURCE_SIZE = 4;
	/** At most this many ingredients are seen going in. */
	private static final int INGREDIENTS_SHOWN = 2;
	/** At most this many runes burst out of an altar. */
	private static final int RUNES_SHOWN = 6;
	/** How many coins an alch throws. */
	private static final int COINS_SHOWN = 5;
	/** How long after a coin sets off it is swept up, in seconds. */
	private static final double COIN_SECONDS = 1;
	/** How much later each next coin is swept up, in seconds. */
	private static final double COIN_GAP = 0.02;
	/** How long a finished bar lies there cooling before you pick it up, in seconds. */
	private static final double BAR_LIES_SECONDS = 1.9;
	/** The same for something you smithed. */
	private static final double ANVIL_LIES_SECONDS = 2.4;
	/** Where a log lands in a fire. */
	private static final double FIRE_HEIGHT = 15;
	/** Where a bone lands on an altar. */
	private static final double ALTAR_HEIGHT = 65;
	/** Where a plank lands in what you build. */
	private static final double BUILD_HEIGHT = 30;
	/** Where a crate lands on a table. */
	private static final double TABLE_HEIGHT = 60;
	/** Where loot leaves a pocket or a stall. */
	private static final double LOOT_HEIGHT = 90;
	/** Where a catch leaves its trap. */
	private static final double TRAP_HEIGHT = 30;
	/** Where a find leaves the salvage. */
	private static final double SORT_HEIGHT = 55;
	/** Where a bone you bury starts. */
	private static final double GRAVE_HEIGHT = 12;
	/** Where it ends, under the ground. */
	private static final double GRAVE_DEPTH = -30;
	/** How long that takes, in seconds. */
	private static final double BURY_SECONDS = 0.9;
	/** Where an alch takes your item. */
	private static final double ALCH_LOW = 120;
	/** Where the alch lets it go. */
	private static final double ALCH_HIGH = 150;
	/** How long that takes, in seconds. */
	private static final double ALCH_SECONDS = 0.35;
	/** Where any other spell takes your item. */
	private static final double SPELL_LOW = 110;
	/** Where that spell lets it go. */
	private static final double SPELL_HIGH = 135;
	/** How long that takes, in seconds. */
	private static final double SPELL_SECONDS = 0.25;
	/** Where what a spell made shows up. */
	private static final double CAST_HEIGHT = 100;
	/** How long after the spell it shows up, in seconds. */
	private static final double CAST_DELAY = 0.2;
	/** How long a superheated bar takes to cool, in seconds. */
	private static final double CAST_COOL_SECONDS = 0.8;
	/** Where an alch's coins start. */
	private static final double COIN_HEIGHT = 140;
	/** How much higher they go. */
	private static final double COIN_PEAK = 40;
	/** How far away they land. */
	private static final double COIN_REACH = 45;
	/** How much further every other coin lands. */
	private static final double COIN_REACH_MORE = 25;
	/** When the first coin sets off, in seconds after the spell. */
	private static final double COIN_DELAY = 0.25;
	/** How much later each next coin sets off, in seconds. */
	private static final double COIN_SETS_OFF = 0.04;
	/** How far round the circle the first coin is, in radians. */
	private static final double COIN_TURN = 0.4;
	/** At most this many of one hand-in are seen. */
	private static final int TOSS_SHOWN = 3;
	/** The time between them, in seconds. */
	private static final double TOSS_GAP = 0.08;
	/** How far something you smithed drops onto the anvil. */
	private static final double ANVIL_DROP = 20;
	/** How often something turns round in a second as a spell takes it. */
	private static final double SPELL_TURNS = 0.45;
	/** Where a log comes out of the tree. */
	private static final double TRUNK_HEIGHT = 90;
	/** How high a log is thrown. */
	private static final double TRUNK_PEAK = 60;
	/** Where a catch comes out of the water. */
	private static final double WATER_HEIGHT = 10;
	/** How high a catch leaps. */
	private static final double WATER_PEAK = 130;
	/** Where ore comes out of the rock. */
	private static final double ROCK_HEIGHT = 45;
	/** How high ore is thrown. */
	private static final double ROCK_PEAK = 60;
	/** Where a harvest comes out of the patch. */
	private static final double PATCH_HEIGHT = 15;
	/** How high a harvest is thrown. */
	private static final double PATCH_PEAK = 80;
	/** How high salvage swings from the hook. */
	private static final double HOOK_PEAK = 45;
	/** How high something you made at a station is thrown. */
	private static final double STATION_PEAK = 40;
	/** How high something you made in your hands is thrown. */
	private static final double MADE_PEAK = 50;
	/** How high your hands work on something you make. */
	private static final double WORK_HEIGHT = 55;
	/** How high they work at a bench. */
	private static final double BENCH_HEIGHT = 60;
	/** Where the mouth of a furnace is. */
	private static final double MOUTH_HEIGHT = 40;
	/** How far a bar slides out of the furnace, as a share of the way to you. */
	private static final double BAR_SLIDES = 0.45;
	/** How high the bar hops as it does. */
	private static final double BAR_PEAK = 25;
	/** Something from the fire or the anvil glows this long before it starts to cool, in seconds. */
	private static final double HOT_SECONDS = 0.4;
	/** Where salvage breaks the surface, over the height of the sea's own tile. */
	private static final double SEA_HEIGHT = 2;
	/** How high the hook lifts it before it swings over the deck. */
	private static final double HOOK_HEIGHT = 120;
	/** At least how far out a catch comes from when its spot can't be told on a boat, in tiles. */
	private static final double SEA_TILES = 2;
	/** How far from its own tile a salvaging hook splashes, in tiles: far enough for the ring to clear the hull. */
	private static final double HOOK_TILES = 1.5;
	/** The same for a trawling net, which hangs further out. */
	private static final double NET_TILES = 1.85;
	/** Where the turn of an object is in its settings, in quarters. */
	private static final int TURN_SHIFT = 6;
	/** How many quarters there are, less one, to read only the turn. */
	private static final int TURN_BITS = 3;
	/** How far away the hook or net on your boat can be, in tiles. */
	private static final int GEAR_REACH = 8;
	/** How far apart the spots are that show how a boat lies: a few tiles, so whole numbers are close enough. */
	private static final int BOAT_STEP = 512;
	/** How high over an item its rare moment plays. */
	private static final double RARE_LIFT = 12;
	/** The same when the item isn't lying on a pile. */
	private static final double RARE_HEIGHT = 60;
	/** A rare find's pop shows this long after it landed, in seconds. */
	private static final double RARE_POP_DELAY = 0.1;
	/** The first goal's pop waits this long, until the rare find's own is gone, in seconds. */
	private static final double GOAL_POP_DELAY = 2.1;
	/** Each next goal pops up this much later, in seconds. */
	private static final double GOAL_POP_GAP = 1.2;
	/** A swing this close to an item's own effect belongs to it, so it doesn't play again. */
	private static final double SAME_HIT_SECONDS = 0.35;
	/** A frame never counts for more than this, in seconds, however long the game stood still. */
	private static final double LONGEST_FRAME = 0.1;
	/** Skills whose items can go straight into a log basket, fish barrel or bag. */
	private static final List<Skill> BAG_SKILLS = Arrays.asList(Skill.WOODCUTTING, Skill.FISHING, Skill.MINING);

	// ---- Shooting Stars and Forestry: how close things must be, and how long they're remembered ----

	/** How far (tiles) a star can be from you while you mine it. Stars are 2x2, so their middle is a step away. */
	static final int STAR_REACH = 2;
	/**
	 * How long (ticks) the star you mined is remembered, so its shrink or crumble still plays a moment later. Long
	 * enough for a slow pickaxe's swings to land.
	 */
	static final int STAR_MEMORY_TICKS = 25;
	/**
	 * Ticks to wait after a star disappears before calling it crumbled. When a star shrinks, the game removes the old
	 * star and adds the smaller one in the same tick, so one tick is enough for the smaller star to cancel the crumble.
	 */
	static final int STAR_SETTLE_TICKS = 1;
	/** A crashed star is this many tiles wide. */
	static final int STAR_TILES = 2;
	/** starId when no star is remembered. */
	static final int NO_STAR = -1;
	/** How far (tiles) a Forestry thing can be from you to count as the one you're working on. */
	static final int FORESTRY_REACH = 2;
	/** How far (tiles) roots can be when you aren't facing any other tree. */
	static final int ROOTS_REACH = 1;
	/** How far (tiles) a saved sapling can be and still bloom for you, and how far a crumbling star can be. */
	static final int BLOOM_REACH = 8;
	/** Something on your own tile: a ritual circle you stand on, or the rainbow's end. */
	static final int ON_YOUR_TILE = 0;

	// ---- Volcanic Mine, Zalcano, Mastering Mixology and the Sepulchre ----

	/** How far (tiles) the Volcanic Mine boulder can be while you mine it. */
	static final int VOLCANIC_REACH = 3;
	/** How far (tiles) a Zalcano rock can be while you mine it. */
	static final int ZALCANO_ROCK_REACH = 2;
	/** How far (tiles) Zalcano can be when you throw tephra at her. */
	static final int ZALCANO_REACH = 12;
	/** How far (tiles) a furnace, altar, mill, vessel, machine, hopper or conveyor can be when you use it. */
	static final int STATION_REACH = 3;
	/** How far (tiles) from you a Tithe Farm patch still shows what happens to it. */
	private static final int TITHE_REACH = 14;
	/** Fruit in the Tithe Farm's sack that earns something extra: bonus XP, and a full sack. */
	private static final int SACK_BONUS = 75;
	private static final int SACK_FULL = 100;
	/** How long (ticks) after your last hit you still count as fighting: longer than the slowest weapon takes. */
	private static final int FIGHT_TICKS = 10;
	/** How far (tiles) a Sepulchre coffin can be when you loot it. */
	static final int COFFIN_REACH = 1;
	/** How long (seconds) toss() takes to land, so an impact can play as the item arrives. */
	static final double TOSS_LANDS = Flights.THROW_SECONDS;

	// ---- Lucky finds and in-between effects ----

	/**
	 * Where a remembered resource's middle is kept in the sourceSeen array, which holds
	 * {face x, face y, middle x, middle y, size}. A falling nest uses the middle so leaves drop from the tree's centre.
	 */
	static final int SEEN_MID_X = 2;
	/** The same for its y. */
	static final int SEEN_MID_Y = 3;
	/**
	 * What getAnimation() gives when you're standing still. Used to tell "you're mid-swing" from "you stopped", so the
	 * in-between effects pause the moment you stop working.
	 */
	static final int NOT_ANIMATING = -1;
	/** How far around you the object you're working is looked for, in tiles each way. */
	static final int WORK_REACH = 2;
	/** How much nearer, in local units, an object in front of you counts than one beside you. */
	static final double FACING_BONUS = 48;
	/** A wall resource, such as a Motherlode Mine vein, counts as one tile wide. */
	static final int WALL_SIZE = 1;
	/** The action that marks a resource as mined; only mining looks at wall objects. */
	static final String MINE_ACTION = "mine";
	/** The right-click actions of a Hunter trap you can collect from. */
	static final String[] TRAP_ACTIONS =
	{
		"check", "dismantle", "reset"
	};
	/** The trap you were working counts for your catch for this many ticks after it was last seen. */
	static final int TRAP_MEMORY_TICKS = 2;
	/** In-between effects fall back to every this many ticks when no swing is seen. */
	static final int FALLBACK_TICKS = 2;
	/** How far, in local units, the remembered trap may be: WORK_REACH tiles each way, corner to corner. */
	static final double TRAP_REACH_UNITS = Math.hypot(WORK_REACH, WORK_REACH) * GameUnits.TILE_SIZE;
	/** A pop with no item icon. */
	static final int NO_ITEM = -1;
	/** A nest counts as yours if it lands this many ticks after your Woodcutting XP or sooner. */
	static final int NEST_TICKS = 2;
	/** How far (tiles) a falling nest can land from you. */
	static final int NEST_REACH = 3;
	/** The pet moment plays again this many seconds later, like a second firework. */
	static final double PET_ENCORE_SECONDS = 0.6;
	/** The pop over you when a pet arrives. */
	static final String PET_TEXT = "New pet!";
	/** The lucky finds preview cycles through this many: a nest, a clue, a pet. */
	static final int LUCKY_DEMOS = 3;
	/** In-between effects at a star, roots or a rock play every this many ticks. */
	static final int AMBIENT_EVERY_TICKS = 2;
	/** How far (tiles) you can wander from the spot before its in-between effect stops and the spot is forgotten. */
	static final int AMBIENT_REACH = 3;

	// ---- The panel's Preview buttons ----

	/** The minigame preview plays these, one per press, then starts again from the first. */
	static final String[] MINIGAME_DEMOS =
	{
		"boulder", "tephra", "imbue", "zalcano", "retort", "agitator", "alembic", "coffin", "tithe", "rumour"
	};
	/** The Shooting Stars preview cycles through this many moments: sparkle, shrink, crumble. */
	static final int STAR_DEMOS = 3;
	/** The Forestry preview plays these, one per press. */
	static final Workplaces.Forestry[] FORESTRY_DEMOS =
	{
		Workplaces.Forestry.GLOWING_ROOTS, Workplaces.Forestry.ENTLING, Workplaces.Forestry.PRUNED_ENTLING,
		Workplaces.Forestry.FLOWERING, Workplaces.Forestry.BEEHIVE, Workplaces.Forestry.FOX_TRAP,
		Workplaces.Forestry.RITUAL, Workplaces.Forestry.SAPLING, Workplaces.Forestry.SAVED_SAPLING,
		Workplaces.Forestry.RAINBOW
	};
	/**
	 * The spell preview plays these, one per press: Superheat, Plank Make, enchanted bolts, a ring and an amulet. Each
	 * row is the item made, then the items used up.
	 */
	static final int[][] SPELL_DEMOS =
	{
		{
			ItemID.STEEL_BAR, ItemID.IRON_ORE, ItemID.COAL
		},
		{
			ItemID.PLANK_OAK, ItemID.OAK_LOGS
		},
		{
			ItemID.XBOWS_CROSSBOW_BOLTS_ADAMANTITE_TIPPED_RUBY_ENCHANTED,
			ItemID.XBOWS_CROSSBOW_BOLTS_ADAMANTITE_TIPPED_RUBY
		},
		{
			ItemID.RING_OF_RECOIL, ItemID.SAPPHIRE_RING
		},
		{
			ItemID.STRUNG_SAPPHIRE_AMULET, ItemID.UNSTRUNG_SAPPHIRE_AMULET
		}
	};
	/** Enchanting bolts makes this many at once, so the bolts preview shows a stack of them. */
	static final int BOLTS_PER_CAST = 10;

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

	// The items' models, the ones that fly, the piles beside you, and what each skill plays. Made in startUp().
	private ItemModels models;
	private FlyingItems flying;
	private Piles piles;
	private SkillEffects effects;
	/** The same, on the sea beside your boat. */
	private SkillEffects seaEffects;
	/** What goes straight into your rune pouch. */
	private final RunePouch pouch = new RunePouch();
	/** The Tithe Farm and Hunters' Rumours. */
	private Fieldwork fieldwork;
	/** How much fruit the Tithe Farm's sack held last tick. */
	private int sackFruit;
	/** The tick you last hit something you're fighting. */
	private int foughtTick = -FIGHT_TICKS;
	// What play() is showing right now: how many items, the rare find they are (or null), and where the one that
	// went to a pile will land (or null).
	private int batchNow = 1;
	private RareTier rareNow;
	private Piles.Landing sentNow;
	// The colour of the ore you mined last, for the chips of the next swings.
	private int oreRgb = SkillEffects.vivid(null);
	// What the chat said each skill gave you last: the item (or -1 for one it doesn't know) and the tick.
	private final Map<Skill, int[]> chatItem = new EnumMap<>(Skill.class);
	// When the last frame was, and the look the last one was drawn in (null before the first).
	private double lastFrame;
	private Boolean lookShown;

	// The last activity, for ambient effects while you keep working.
	private Activity lastActivity;
	private double lastActivityTime;
	private double targetX;
	private double targetY;
	// Whether the last catch came out of the sea beside your boat, which is at another height than the deck.
	private boolean isSeaCatch;
	private LocalPoint lastStandPoint;
	// Swing tracking for the in-between effects: the animation and frame last seen, when the last swing landed, and
	// how many swings (or fallback beats) there have been, for the every-few-beats extras.
	private int swingAnimation = NOT_ANIMATING;
	private int swingFrame;
	private double lastSwingTime = Double.NEGATIVE_INFINITY;
	private int beats;
	// The Hunter trap you were working, and the tick it was last seen, so your catch lands on that one (issue #28).
	private LocalPoint lastTrapAt;
	private int lastTrapTick;
	// Hand-ins (Forestry, minigames, deposits): the tick of the last one, and how many props flew this tick.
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
	// Which fish each fishing spot gave this session, by the spot's NPC id, and the spot the last fish came
	// from, so a fish barrel replays this spot's fish, not the last one you caught anywhere (issue #20).
	private final Map<Integer, Integer> spotFish = new HashMap<>();
	private int lastFishSpot = -1;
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

	// The looks for stars, Forestry, the newer minigames and lucky finds.
	private WorkplaceEffects workplace;
	// The star you last mined: its object id (or NO_STAR), its middle and the tick, so its shrink or crumble plays.
	private int starId = NO_STAR;
	private double starX;
	private double starY;
	private int starTick;
	// A star that just disappeared, {x, y}, and when. It crumbled unless a smaller one appeared in its place.
	private double[] starGone;
	private int starGoneTick;
	// Whether you stood on the leprechaun's rainbow last tick, so it shimmers once as you step on.
	private boolean onRainbow;
	// Which moment each of the panel's preview buttons plays next.
	private int spellDemo;
	private int starDemo;
	private int forestryDemo;
	private int minigameDemo;
	private int luckyDemo;
	private int rareDemo;
	// The spot you're working for the in-between effect: its kind (or null), where it is, a star's size, and when
	// it last gave XP.
	private WorkplaceEffects.Ambient ambientKind;
	private double ambientX;
	private double ambientY;
	private int ambientTier;
	private double ambientTime;

	private volatile boolean paused;
	// Rare moments: the dice, the next preview forced rare, and how many you've seen this session.
	private final Random random = new Random();
	private volatile boolean forceRare;
	// True while the rare moment playing now came from the preview button, so it isn't logged or counted.
	private boolean rareIsPreview;
	private volatile int rareCount;
	// The rare moments log for the account you're on, and which account it belongs to.
	private volatile RareLog rareLog = new RareLog();
	private String rareProfile;
	private volatile String status = "";
	private volatile String hint = "";
	private volatile int statusCount;
	private volatile int statusCap;

	/**
	 * WHAT: A small job to run a moment from now, like the imp's second puff.
	 * FUNCTION: onBeforeRender() runs l.run once now >= l.at.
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
		 * WHAT: Makes a delayed job.
		 * FUNCTION: It stores when to run and what to run.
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

	/** What happens around the piles: landings, rare moments, the imp, and where a new pile goes. */
	private final class PileEvents implements Piles.Listener
	{
		/** Notes the item that just set off to a pile. */
		@Override
		public void launched(Piles.Landing landing)
		{
			sentNow = landing;
			if (landing.item.tier == RareTier.CELESTIAL && config.hdLook())
			{
				later.add(new Later(landing.time - RareMoments.COMET_SECONDS, () ->
				{
					if (piles.all().contains(landing.pile))
					{
						overlay.getMoments().comet(landing.at);
					}
				}));
			}
		}

		/** Plays what an item's landing looks like. */
		@Override
		public void landed(Piles.Landing landing)
		{
			if (!config.enabled() || paused)
			{
				return;
			}
			Arrival item = landing.item;
			double amount = config.amount().getScale();
			if (config.hdLook() && effectsOn(item.activity))
			{
				LandingEffects.play(overlay.getHd(), Stuff.of(item.activity, item.name), item.name,
					models.colours(item.itemId), landing.pile.holder == Holder.ICE_CRATE, landing.at, amount);
			}
			if (item.tier != null && config.hdLook())
			{
				overlay.getMoments().play(item.tier, Spots.of(landing.at[0], landing.at[1],
					landing.at[2] + RARE_LIFT), amount);
			}
		}

		/** Sends the imp for a pile you left, if you want it. */
		@Override
		public double leaving(Pile pile)
		{
			double fadeAfter = config.pileFade().getMinutes() * 60.0;
			boolean faded = fadeAfter > 0 && seconds() - pile.lastUsed > fadeAfter;
			Player player = client.getLocalPlayer();
			LocalPoint at = player == null ? null : player.getLocalLocation();
			if (!config.impCollector() || faded || pile.isDone || at == null)
			{
				return 0;
			}
			double top = 0;
			for (Pile.Resting each : pile.resting)
			{
				top = Math.max(top, each.at[2] + each.top);
			}
			return impCollect(pile.x, pile.y, top, pile.plane, at) ? Flights.IMP_LANDS : 0;
		}

		/** How high the ground is over the sea at a spot on a pile's boat. */
		@Override
		public double overSea(Pile pile, double x, double y)
		{
			return -Perspective.getTileHeight(client, new LocalPoint((int) x, (int) y, pile.view), pile.plane);
		}

		/** Where a new pile goes. */
		@Override
		public double[] spotFor(Arrival item, Set<Long> taken)
		{
			Player player = client.getLocalPlayer();
			LocalPoint at = player == null ? null : player.getLocalLocation();
			if (at == null)
			{
				return null;
			}
			double half = Math.max(item.workSize, 1) / 2.0;
			double[] work = Spots.of(item.work[0] / TILE_SIZE, item.work[1] / TILE_SIZE, half, half);
			SceneGround ground = new SceneGround(client, viewOf(player), at, ImmersiveSkillingPlugin.this::shownForm,
				work);
			if (!ground.isMapped())
			{
				return null;
			}
			int px = at.getSceneX();
			int py = at.getSceneY();
			if (!onBoat())
			{
				int[] tile = SpotFinder.onLand(ground, px, py, work, ground.toCamera(), taken);
				return tile == null ? null : Spots.of(Piles.middle(tile[0]), Piles.middle(tile[1]), 1);
			}
			ground.onDeckOnly();
			double reach = config.hdLook() ? SpotFinder.PILE_REACH : SpotFinder.LOOSE_REACH;
			for (Pile each : piles.all())
			{
				if (each.view == at.getWorldView() && !taken.isEmpty())
				{
					ground.fill(each.x, each.y, reach * each.scale);
				}
			}
			double[] spot = SpotFinder.onDeck(ground, px, py, reach);
			return spot != null ? spot : SpotFinder.onDeck(ground.withoutCrew(), px, py, reach);
		}
	}

	/**
	 * WHAT: One inventory change waiting for its XP drop.
	 * FUNCTION: used is true when the item left instead of arriving, like a log you burnt.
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
		 * FUNCTION: It stores the item, how many, the tick, what left with it, and used.
		 * WHY: Made in onItemContainerChanged() and pouchGains(), and matched in match().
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
	 * WHAT: Gives RuneLite the plugin's settings.
	 * FUNCTION: configManager.getConfig(ImmersiveSkillingConfig.class) makes the settings object, and @Provides
	 * lets RuneLite hand it to anything that asks.
	 * WHY: This is how RuneLite's injector knows how to make an ImmersiveSkillingConfig for the plugin and the overlay.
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
	 * WHAT: Runs a piece of the plugin and catches anything unexpected, so one surprise can't break the game client.
	 * FUNCTION: job.run() does the work inside a try. A RuntimeException (a bug, or game data that wasn't what we
	 * expected) is caught and logged at debug level with what, the name of the step, so it can be traced without
	 * filling anyone's log. Errors like running out of memory are not caught; those should never be hidden.
	 * How to read one of its log lines:
	 * - "Skipped onStatChanged after an error" names the step that was skipped.
	 * - The exception message under it says what went wrong, often naming a bad value (from Checks) or an item or
	 *   object id (from itemName() or objectDefinition()).
	 * - The stack trace under that shows which method it happened in.
	 * WHY: Every event and panel button goes through here. It's a visual-only plugin, so the right response to a
	 * surprise is to skip that one effect and carry on skilling.
	 * PRE: what names the step, for the log.
	 * POST: The job has run, or was skipped after an error.
	 * RETURN: Nothing.
	 * THROWS: Nothing; RuntimeExceptions are caught.
	 */
	private static void safely(String what, Runnable job)
	{
		try
		{
			job.run();
		}
		catch (RuntimeException e)
		{
			LOG.debug("Skipped {} after an error", what, e);
		}
	}

	/**
	 * WHAT: Runs a piece of the plugin on the client thread, inside safely().
	 * FUNCTION: clientThread.invokeLater() moves the job to the client thread, where game data may be read, and
	 * safely() catches anything unexpected there.
	 * WHY: The panel's buttons run on Swing's thread, and settings changes and shutting down tidy props that only the
	 * client thread may touch.
	 * PRE: Any thread.
	 * POST: The job is queued.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void onClientThread(String what, Runnable job)
	{
		clientThread.invokeLater(() -> safely(what, job));
	}

	/**
	 * WHAT: The sidebar button's picture, or a blank one if it can't be loaded.
	 * FUNCTION: In order:
	 * 1. ImageUtil.loadImageResource() reads panel_icon.png from the plugin's jar.
	 * 2. If that gives a picture, it's used.
	 * 3. If it throws, the error is logged at debug level. If it gives null, there's nothing to log.
	 * 4. Either way, a blank FALLBACK_ICON_PIXELS square is used instead.
	 * WHY: A missing or broken picture should cost you the icon, not the whole plugin failing to start.
	 * PRE: Called from startUp().
	 * POST: Nothing changes.
	 * RETURN: the icon, never null
	 * THROWS: Nothing; RuntimeExceptions are caught.
	 */
	private BufferedImage panelIcon()
	{
		try
		{
			BufferedImage icon = ImageUtil.loadImageResource(getClass(), "panel_icon.png");
			if (icon != null)
			{
				return icon;
			}
		}
		catch (RuntimeException e)
		{
			LOG.debug("Could not load the sidebar icon", e);
		}
		return new BufferedImage(FALLBACK_ICON_PIXELS, FALLBACK_ICON_PIXELS, BufferedImage.TYPE_INT_ARGB);
	}

	/**
	 * WHAT: Starts the plugin.
	 * FUNCTION: In order:
	 * 1. It makes the props manager, clears and adds the overlay, and makes WorkplaceEffects.
	 * 2. It builds the panel and its sidebar button, and shows the button if showPanel is on.
	 * 3. resetState() clears the slate.
	 * 4. It loads the last log, fish and ore from the settings, so bags work right after logging in.
	 * movePopSize() runs first, under safely(), so an old Normal, Large or Huge pop size is on the slider before the
	 * panel is built, and a settings failure there costs only the move.
	 * WHY: RuneLite calls this when the plugin is turned on or the client starts.
	 * PRE: Called by RuneLite.
	 * POST: The plugin is running and listening to game events.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	@Override
	protected void startUp()
	{
		safely("movePopSize", this::movePopSize);
		props = new Props(client);
		models = new ItemModels(client);
		flying = new FlyingItems(props, models);
		piles = new Piles(props, models, new PileEvents());
		effects = new SkillEffects(overlay.getParticles(), overlay.getHd());
		seaEffects = new SkillEffects(overlay.getSea().particles, overlay.getSea().hd);
		overlay.clear();
		lookShown = null;
		syncLook();
		workplace = new WorkplaceEffects(overlay.getParticles());
		fieldwork = new Fieldwork(overlay.getParticles(), flying,
			(wait, show) -> later.add(new Later(seconds() + wait, show)));
		overlayManager.add(overlay);
		panel = new ImmersiveSkillingPanel(this, config, configManager);
		BufferedImage icon = panelIcon();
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
	 * WHAT: Moves the old pop size onto the Pop size slider, once.
	 * FUNCTION: If the old popSize key is still saved and the slider is still at 100%, it saves the matching percent
	 * to popScale. Either way it then clears popSize so this never runs again.
	 * WHY: Issue #29 replaced Normal, Large and Huge with a slider. Without this, anyone on Large or Huge would find
	 * their pops back at normal size after updating. popSize is no longer a setting, so RuneLite never saves a
	 * default for it again; it's read here straight from the saved settings. RuneLite has already saved popScale's
	 * 100% default before startUp() runs, so 100% means the slider was never used. Skipping any other value keeps a
	 * downgrade and re-update from undoing a size picked on the slider.
	 * PRE: configManager is set.
	 * POST: popSize is cleared and popScale holds the size you had.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void movePopSize()
	{
		String group = ImmersiveSkillingConfig.CONFIG_GROUP;
		String oldSize = configManager.getConfiguration(group, OLD_POP_SIZE_KEY);
		if (oldSize == null)
		{
			return;
		}
		// Only a slider still at its 100% default is moved, so a size picked on the slider is never undone.
		if (config.popScale() == ImmersiveSkillingConfig.POP_SCALE_NORMAL)
		{
			configManager.setConfiguration(group, POP_SCALE_KEY, popScaleFrom(oldSize));
		}
		configManager.unsetConfiguration(group, OLD_POP_SIZE_KEY);
	}

	/**
	 * WHAT: The slider percent that matches an old saved pop size.
	 * FUNCTION: It reads oldSize as a PopSize name and turns its scale into a percent: Normal 100, Large 150,
	 * Huge 200. Anything it can't read gives POP_SCALE_NORMAL.
	 * WHY: Issue #29: the move must keep each player's size, and a damaged value shouldn't stop the plugin.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the percent, POP_SCALE_MIN to POP_SCALE_MAX
	 * THROWS: Nothing; a bad value gives the normal size.
	 */
	static int popScaleFrom(String oldSize)
	{
		if (oldSize == null)
		{
			return ImmersiveSkillingConfig.POP_SCALE_NORMAL;
		}
		try
		{
			double scale = ImmersiveSkillingConfig.PopSize.valueOf(oldSize.trim()).getScale();
			return (int) Math.round(scale * ImmersiveSkillingConfig.POP_SCALE_NORMAL);
		}
		catch (IllegalArgumentException e)
		{
			// A damaged saved size falls back to normal, and is logged so a broken save can be traced.
			LOG.debug("Skipped a damaged pop size: {}", oldSize, e);
			return ImmersiveSkillingConfig.POP_SCALE_NORMAL;
		}
	}

	/**
	 * WHAT: Stops the plugin and cleans up everything it made.
	 * FUNCTION: It removes the overlay and the sidebar button. Then onClientThread() removes every prop, clears the
	 * overlay and empties pending on the client thread, the only thread allowed to touch them.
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
		Piles toForget = piles;
		ItemModels toEmpty = models;
		onClientThread("shutDown", () ->
		{
			if (toClear != null)
			{
				toClear.shutDown();
				toForget.forget();
				toEmpty.clear();
			}
			overlay.clear();
			pending.clear();
		});
	}

	/**
	 * WHAT: Forgets everything the plugin had noticed.
	 * FUNCTION: It empties every remembered thing: lastInventory, XP and levels, the resource you were at, waiting
	 * items, piles and the panel's status.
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
		pouch.forget();
		foughtTick = -FIGHT_TICKS;
		isSeaCatch = false;
		swingAnimation = NOT_ANIMATING;
		lastSwingTime = Double.NEGATIVE_INFINITY;
		lastTrapAt = null;
		lastXp.clear();
		lastLevel.clear();
		sourceSeen = null;
		sourceName = null;
		itemSource.clear();
		spotFish.clear();
		lastFishSpot = -1;
		starId = NO_STAR;
		starGone = null;
		onRainbow = false;
		ambientKind = null;
		later.clear();
		xpTick.clear();
		matchedXp.clear();
		checkedXp.clear();
		pending.clear();
		chatItem.clear();
		if (piles != null)
		{
			piles.forget();
		}
		lastActivity = null;
		status = "";
		hint = "";
		statusCount = 0;
		statusCap = 0;
	}

	// ---- Events ----------------------------------------------------------------------------

	/**
	 * WHAT: Clears effects when you log out, hop or load a new area.
	 * FUNCTION: When the state is LOGGED_IN it does nothing. Anything else means old positions are useless, so
	 * clearAll() wipes the effects. LOADING (just a new area) returns early to keep your XP and inventory; a logout
	 * or hop also calls resetState(). The Tithe Farm patches are forgotten either way.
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
		safely("onGameStateChanged", () ->
		{
			GameState state = event.getGameState();
			if (state == GameState.LOGGED_IN)
			{
				return;
			}
			// Logging out, hopping or loading a new area: local positions are no longer valid.
			clearAll();
			fieldwork.forget();
			if (state == GameState.LOADING)
			{
				// Only the area changed, not your XP or inventory. Forgetting them here made the first
				// item after every map load (crossing a region, sailing on) play nothing.
				return;
			}
			resetState();
		});
	}

	/**
	 * WHAT: Hears about XP drops and level-ups.
	 * FUNCTION: lastXp.put() and lastLevel.put() remember the new values. A higher level calls levelUp() if it's
	 * on. If xp > before, xpTick remembers the tick; Agility XP calls agility() and Smithing XP calls foundry(),
	 * since those have no item. Then match() tries to pair it with an item.
	 * WHY: The XP drop is half of how the plugin knows what you just did; the item that arrived is the other half.
	 * PRE: Client thread.
	 * POST: XP, level and tick are recorded; effects may play.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	@Subscribe
	public void onStatChanged(StatChanged event)
	{
		safely("onStatChanged", () ->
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
				// Shooting Stars and Forestry: XP from a star or an event creature, often with no item.
				workplaceXp(skill);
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
		});
	}

	/**
	 * WHAT: Spots your tree or rock running out.
	 * FUNCTION: It only cares if you were gathering in the last SOURCE_TICKS ticks. sameSpot() checks the new
	 * object is where your tree or rock was, and hasAction(..., actionsFor(activity)) skips it if it can still be
	 * chopped or mined. depletedAt stops the same spot playing twice. Then deplete() plays the effect.
	 * workplaceSpawned() and tithePatch() look at every new object, too.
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
		safely("onGameObjectSpawned", () ->
		{
			GameObject object = event.getGameObject();
			double[] seen = sourceSeen;
			Activity activity = sourceActivity;
			int tick = client.getTickCount();
			if (object != null)
			{
				// A star shrinking, or a Forestry sapling saved.
				workplaceSpawned(object, tick);
				tithePatch(object);
			}
			if (seen == null || object == null || object.getLocalLocation() == null || !config.enabled() || paused
				|| props == null || tick - sourceTick > SOURCE_TICKS)
			{
				return;
			}
			boolean on = activity == Activity.WOODCUTTING ? config.treeFall()
				: activity == Activity.MINING && config.rockCrumble();
			LocalPoint p = object.getLocalLocation();
			if (!on || !sameSpot(p.getX(), p.getY(), seen[2], seen[3]))
			{
				return;
			}
			ObjectComposition def = shownForm(object.getId());
			if (def != null && hasAction(def.getActions(), actionsFor(activity)))
			{
				// The tree or rock itself (it grew back, or the area loaded again), not a stump.
				return;
			}
			if (depletedAt != null && tick - depletedTick <= 10
				&& sameSpot(depletedAt[0], depletedAt[1], seen[2], seen[3]))
			{
				return;
			}
			depletedAt = new double[]{seen[2], seen[3]};
			depletedTick = tick;
			deplete(activity, seen[2], seen[3], (int) seen[4]);
		});
	}

	/**
	 * WHAT: Whether two spots are on the same tile.
	 * FUNCTION: Both differences must be within TILE_SIZE / 2.
	 * WHY: A stump's position can be a little off the tree's, especially for big trees.
	 * PRE: All values are local units.
	 * POST: Nothing changes.
	 * RETURN: true when they're within half a tile in both directions
	 * THROWS: Nothing.
	 */
	static boolean sameSpot(double ax, double ay, double bx, double by)
	{
		return Math.abs(ax - bx) <= TILE_SIZE / 2 && Math.abs(ay - by) <= TILE_SIZE / 2;
	}

	/**
	 * WHAT: Plays a tree falling or a rock crumbling.
	 * FUNCTION: amount grows with size, so bigger trees give bigger puffs. A tree bursts DUST and CHIP at the stump
	 * and LEAF and FALLING_LEAF from up high; a rock bursts STONE, DUST and SPARK. Both add a RIPPLE ring.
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
	 * WHAT: Plays a tree falling or rock crumbling for the panel's button.
	 * FUNCTION: onClientThread() moves it to the client thread, and it plays deplete() one tile in front of you if
	 * you're logged in.
	 * WHY: So you can see the effect without finding a tree that's about to fall.
	 * PRE: Any thread; it hops to the client thread. Does nothing when you're not logged in.
	 * POST: The effect plays.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void previewDepletion(Activity activity)
	{
		onClientThread("previewDepletion", () ->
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
			deplete(activity, at.getX() + face[0] * TILE_SIZE, at.getY() + face[1] * TILE_SIZE, 1);
		});
	}

	/**
	 * WHAT: Notices what arrived in or left your inventory.
	 * FUNCTION: For worn gear, every item that went on or came off goes into wornChanged, so a gear swap is never
	 * taken for something you made. For the inventory, counts() is compared with lastInventory to find lost and
	 * gained items. isSip() skips a potion that just lost a dose. Gained items may be a sackHaul() or burnt() food,
	 * then wait in pending. If nothing arrived, lost items may be a deposit() hand-in or used up (like a log on a
	 * fire). Then match(). What was lost also goes to pouch.leftPack().
	 * WHY: The item is the other half of the clue, next to the XP drop.
	 * PRE: Client thread.
	 * POST: Inventory and gear are remembered; changes are queued; effects may play.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	@Subscribe
	public void onItemContainerChanged(ItemContainerChanged event)
	{
		safely("onItemContainerChanged", () ->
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
			pouch.leftPack(lost, tick);
			List<String> lostNames = new ArrayList<>();
			for (int id : lost)
			{
				lostNames.add(itemName(id));
			}
			// Forestry hand-ins first: mulch into the sapling, pollen into a bush, an egg to the Freaky Forester.
			// They count even if a reward arrived on the same tick.
			Set<Integer> handled = new HashSet<>();
			for (int id : lost)
			{
				int count = before.get(id) - now.getOrDefault(id, 0);
				if ((!upgraded(id, before, now) && forestryHandIn(id, count, tick))
					|| minigameHandIn(id, count, tick))
				{
					handled.add(id);
				}
			}
			boolean anyGained = false;
			for (Map.Entry<Integer, Integer> e : now.entrySet())
			{
				int gained = e.getValue() - before.getOrDefault(e.getKey(), 0);
				String gainedName = gained > 0 ? itemName(e.getKey()) : null;
				if (Workplaces.isClueFind(gainedName) && clueFind(e.getKey(), gainedName, gained, tick))
				{
					// A clue found while skilling: a gold flourish instead of landing on a pile.
					anyGained = true;
					continue;
				}
				if (gained > 0 && minigameGain(e.getKey(), gained, lost, tick))
				{
					// A fragment, tephra, Mixology paste or potion, or coffin loot: shown by its station.
					anyGained = true;
					continue;
				}
				if (gained > 0 && Workplaces.isForestryReward(e.getKey()))
				{
					// Bark, mulch, pollen and eggs fly to you; they never land on a pile.
					forestryReward(e.getKey(), gained, tick);
					anyGained = true;
					continue;
				}
				if (gained > 0 && isSip(itemName(e.getKey()), lostNames))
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
					int count = before.get(id) - now.getOrDefault(id, 0);
					if (handled.contains(id) || forestryLogs(id, count, tick))
					{
						// Already shown as a Forestry hand-in; it isn't used up by a skill.
						handled.add(id);
						continue;
					}
					deposit(id, count, tick);
				}
				for (int id : lost)
				{
					if (!handled.contains(id))
					{
						pending.add(new Gain(id, before.get(id) - now.getOrDefault(id, 0), tick,
							Collections.emptyList(), true));
					}
				}
			}
			match();
		});
	}

	/**
	 * WHAT: The plugin's once-a-tick housekeeping.
	 * FUNCTION: It drops old pending items and gear swaps, then runs pouchGains() and match(true). piles.watch() checks
	 * whether you left a pile. After that: labelPiles(), watchSource(), syncRareLog(), syncLook(), bagFallback(),
	 * herbSackFallback(), ambient(), starCheck(), rainbowCheck(), workplaceAmbient() and rememberTrap().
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
		safely("onGameTick", () ->
		{
			int tick = client.getTickCount();
			pending.removeIf(g -> tick - g.tick > PENDING_TICKS);
			wornChanged.values().removeIf(t -> tick - t > WORN_TICKS);
			pouchGains(tick);
			sackFruit = client.getVarbitValue(VarbitID.HOSIDIUS_TITHE_SCORE);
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
			// Boarding or leaving a boat moves you to another worldview, so the pile can't follow.
			piles.watch(at.getX(), at.getY(), wv.getPlane(), wv.getId(), walkAway, fadeAfter, seconds());
			labelPiles(wv);
			watchSource(player, at, tick);
			syncRareLog();
			syncLook();
			bagFallback(player, tick);
			herbSackFallback(player, tick);
			ambient(player, tick);
			starCheck(tick);
			rainbowCheck(player);
			workplaceAmbient(player, tick);
			rememberTrap(player, at, tick);
		});
	}

	/** Runes that went straight into your rune pouch wait for their XP, like anything in your inventory (issue #32). */
	private void pouchGains(int tick)
	{
		for (Map.Entry<Integer, Integer> each : pouch.added(client, tick).entrySet())
		{
			if (!minigameGain(each.getKey(), each.getValue(), Collections.emptyList(), tick))
			{
				pending.add(new Gain(each.getKey(), each.getValue(), tick, Collections.emptyList(), false));
			}
		}
	}

	/**
	 * WHAT: Remembers the Hunter trap you're working, while you're still working it.
	 * FUNCTION: While the plugin is on, not paused, a Hunter switch is on and you're animating, workObject() looks
	 * for a trap with one of TRAP_ACTIONS beside you, preferring the one you face, and its spot and the tick are
	 * kept in lastTrapAt and lastTrapTick.
	 * WHY: Once you collect a trap it stops offering "Check", so looking for one when the catch arrives found the
	 * trap next to it instead (issue #28). The trap seen while you were still collecting is the right one.
	 * PRE: Client thread; called every tick. at is where you stand, or null.
	 * POST: lastTrapAt and lastTrapTick may change.
	 * RETURN: Nothing.
	 * THROWS: IllegalStateException, naming the id, if the game can't read an item or object this looks up.
	 */
	private void rememberTrap(Player player, LocalPoint at, int tick)
	{
		if (at == null || player.getAnimation() == NOT_ANIMATING || !config.enabled() || paused
			|| !(config.huntCatch() || config.huntPuffs()))
		{
			return;
		}
		GameObject trap = workObject(at, TRAP_ACTIONS);
		if (trap != null && trap.getLocalLocation() != null)
		{
			lastTrapAt = trap.getLocalLocation();
			lastTrapTick = tick;
		}
	}

	/**
	 * WHAT: Plays effects when your item went into a bag.
	 * FUNCTION: For Woodcutting, Fishing and Mining it checks each new XP drop once (checkedXp). It skips it if an
	 * item was matchedXp, it was a hand-in, you're atTempoross(), or player.getAnimation() == -1 (you stopped).
	 * Woodcutting and Mining XP are also skipped when nothing you could chop or mine is beside you, such as a
	 * Forestry hand-in or Motherlode Mine ore reaching the sack while you fix a strut.
	 * The item is the one the chat just named (chatItem). Without that, itemHere() picks the right one for the tree or
	 * rock you're at, and fishHere() the fish for the spot you're fishing (none for a trawling net). With nothing to
	 * go by it sets a hint. Then play() runs with that item, or with -1 for effects only.
	 * WHY: With a log basket, fish barrel or bag open, the item goes straight in, so there's no inventory change to
	 * match. Without this, those players saw no effects at all.
	 * PRE: Client thread; called every tick.
	 * POST: May play one effect per gathering skill, or set the panel's tip.
	 * RETURN: Nothing.
	 * THROWS: IllegalStateException, naming the id, if the game can't read an item or object this looks up.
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
			// Forestry hand-ins, like pheasant eggs to the forester, give Woodcutting XP with no log (issue #24), and
			// Motherlode Mine ore reaching the sack gives Mining XP while you might be fixing a strut (issue #26).
			// Only a tree, roots, rock or vein right beside you can have dropped something into a bag.
			Activity gathering = skill == Skill.WOODCUTTING ? Activity.WOODCUTTING
				: skill == Skill.MINING ? Activity.MINING : null;
			if (gathering != null && resourceAt(player.getLocalLocation(), actionsFor(gathering)) == null)
			{
				continue;
			}
			int[] said = chatItem.get(skill);
			boolean told = said != null && Math.abs(said[1] - xp) <= MATCH_TICKS;
			if (!told && (itemId == null || itemId <= 0))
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
			// The chat names what you got, whatever it went into; a name CatchLines doesn't know plays effects only.
			// Without that line, it's what this place gave before.
			itemId = told ? Integer.valueOf(said[0])
				: skill == Skill.FISHING ? Integer.valueOf(fishHere(player, trawling, itemId))
				: Integer.valueOf(itemHere(skill, activity, player.getLocalLocation(), itemId));
			// A resource that never gave you an item still gets its chips or dust, just no item.
			play(activity, itemId, itemId > 0 ? itemName(itemId) : null, Collections.emptyList(), null, 1);
		}
	}

	/**
	 * WHAT: Which item the tree or rock you're at gives.
	 * FUNCTION: here is the name of the tree or rock you're at (or were just at). resourceItem.get(here) is what it
	 * gave you earlier. For trees, Activity.logsFor(here) knows the logs by name. If the last item came from a
	 * different resource, or it isn't known where it came from, it returns -1, so you never see the wrong item.
	 * WHY: Replaying the last item you had showed teak logs at a redwood (issue #18) and coal at a Sunstone
	 * rock (issue #17).
	 * PRE: Client thread. remembered is the last item that skill gave you.
	 * POST: Nothing changes.
	 * RETURN: the item, or -1 when this resource has never given one the plugin can show
	 * THROWS: IllegalStateException, naming the id, if the game can't read an item or object this looks up.
	 */
	private int itemHere(Skill skill, Activity activity, LocalPoint at, int remembered)
	{
		String here = resourceAt(at, actionsFor(activity)) != null ? foundName
			: sourceActivity == activity && client.getTickCount() - sourceTick <= SOURCE_TICKS ? sourceName : null;
		if (here == null)
		{
			// Can't tell where you are, so nothing is shown rather than a guess.
			return -1;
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
		// An item from before you logged in has no known source, so it doesn't count either: any tree that gives logs
		// was matched by logsFor() above, and this one gives something else (a Sulliuscep, issue #21).
		return here.equals(itemSource.get(skill)) ? remembered : -1;
	}

	/**
	 * WHAT: Which fish the spot you're fishing gives, for a fish barrel.
	 * FUNCTION: A trawling net returns -1, since its catch is unknown. Otherwise spotFish.get() looks up the NPC id
	 * of the spot you're interacting with. If that spot gave nothing yet, remembered is used only when the last
	 * fish came from this same spot.
	 * WHY: Replaying the last fish showed a Karambwan while trawling and Karambwanji at a Karambwan spot (issue #20).
	 * PRE: Client thread. remembered is the last fish Fishing gave you.
	 * POST: Nothing changes.
	 * RETURN: the fish's item id, or -1 when the spot's fish isn't known
	 * THROWS: Nothing.
	 */
	private int fishHere(Player player, boolean trawling, int remembered)
	{
		if (trawling)
		{
			return -1;
		}
		int spot = fishingSpot(player);
		if (spot < 0)
		{
			return -1;
		}
		Integer known = spotFish.get(spot);
		if (known != null)
		{
			return known;
		}
		return lastFishSpot == spot ? remembered : -1;
	}

	/**
	 * WHAT: The NPC id of the fishing spot you're working.
	 * FUNCTION: player.getInteracting() is the spot when it's an NPC; its getId() is returned.
	 * WHY: Every fishing spot is called "Fishing spot", but each kind has its own NPC id, so the id tells a
	 * Karambwan spot from a Karambwanji one.
	 * PRE: Client thread. player may be null.
	 * POST: Nothing changes.
	 * RETURN: the spot's NPC id, or -1 when you aren't fishing a spot
	 * THROWS: Nothing.
	 */
	private static int fishingSpot(Player player)
	{
		Actor spot = player == null ? null : player.getInteracting();
		return spot instanceof NPC ? ((NPC) spot).getId() : -1;
	}

	/**
	 * WHAT: Plays a harvest when your herb went into a herb sack.
	 * FUNCTION: It checks each new Farming XP drop once. It skips it if an item was matched, you stopped moving, or
	 * !carriesBag(Skill.FARMING). resourceAt() must find a patch you can pick. known checks whether this same patch
	 * gave lastHerb before; if so that herb shows, otherwise "+1 Herb" with no icon.
	 * WHY: With an open herb sack nothing reaches your inventory, so the pops and soil never played (issue #19).
	 * PRE: Client thread; called every tick.
	 * POST: May play one harvest.
	 * RETURN: Nothing.
	 * THROWS: IllegalStateException, naming the id, if the game can't read an item or object this looks up.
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
		play(Activity.FARMING, known ? lastHerb : -1, known ? itemName(lastHerb) : "Herb",
			Collections.emptyList(), null, 1);
	}

	/**
	 * WHAT: Runs due jobs, moves every prop and watches for swings, once a frame.
	 * FUNCTION: It collects every Later whose time has come and runs them. movePiles() plays the landings that are due
	 * and clears the piles you left, props.update(now) moves every prop, and swingWatch() checks for a swing
	 * that just landed.
	 * WHY: Props move every frame, not every tick, so they glide smoothly. Running jobs here means a delayed effect
	 * (such as the imp's second puff) starts on the right frame.
	 * PRE: Client thread.
	 * POST: Due jobs have run, props are in their new positions, and swing particles may be added.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	@Subscribe
	public void onBeforeRender(BeforeRender event)
	{
		safely("onBeforeRender", () ->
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
				movePiles(now);
				props.update(now);
				swingWatch();
			}
		});
	}

	/**
	 * WHAT: Clears piles when you open the bank.
	 * FUNCTION: When the bank (BANKMAIN) opens and piles don't only clear at logout, piles.leaveAll() runs.
	 * WHY: Banking usually means you're done with what you gathered, so the piles tidy themselves up.
	 * PRE: Client thread.
	 * POST: Piles may go in a moment.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	@Subscribe
	public void onWidgetLoaded(WidgetLoaded event)
	{
		safely("onWidgetLoaded", () ->
		{
			if (event.getGroupId() == InterfaceID.BANKMAIN
				&& config.clearWhen() != ImmersiveSkillingConfig.ClearWhen.LOGOUT)
			{
				piles.leaveAll(seconds());
			}
		});
	}

	/**
	 * WHAT: Reacts to a setting changing.
	 * FUNCTION: It ignores other plugins' settings. showPanel adds or removes the sidebar button. Turning effects
	 * off, or changing a pile setting, calls clearPile() on the client thread, and turning effects off also calls
	 * clearAll(). syncLook() puts a new look, pile size or Effect amount to use. Then refreshPanel().
	 * WHY: Settings can change from the panel, RuneLite's settings or another device, and the world should
	 * match straight away.
	 * PRE: Any thread; world changes hop to the client thread.
	 * POST: The panel and the world match the settings.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	@Subscribe
	public void onConfigChanged(ConfigChanged event)
	{
		safely("onConfigChanged", () ->
		{
			if (!ImmersiveSkillingConfig.CONFIG_GROUP.equals(event.getGroup()))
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
				|| "oreChunks".equals(event.getKey()) || "harvestPile".equals(event.getKey())
					|| "pileSize".equals(event.getKey()))
			{
				onClientThread("clearPile", this::clearPile);
			}
			if (!config.enabled())
			{
				onClientThread("clearAll", this::clearAll);
			}
			onClientThread("syncLook", this::syncLook);
			refreshPanel();
		});
	}

	// ---- Matching XP to items ---------------------------------------------------------------

	/**
	 * WHAT: Tries to pair waiting items with XP drops now.
	 * FUNCTION: It runs the full match(), waiting for the end of the tick for skills that take any item.
	 * WHY: The short form used by events. Skills that take any item wait for the end of the tick instead (see
	 * the full match).
	 * PRE: Client thread.
	 * POST: Matched items play their effects.
	 * RETURN: Nothing.
	 * THROWS: IllegalStateException, naming the id, if the game can't read an item or object this looks up.
	 */
	private void match()
	{
		match(false);
	}

	/**
	 * WHAT: Figures out what you did by pairing an item with an XP drop.
	 * FUNCTION: Each item in pending is waiting for its XP. skillNear(gain.tick) finds the skill that gained XP at
	 * the same moment, unless spellFor(gain) says it was a spell, which makes it Magic. If wornChanged says you put
	 * the item on or took it off within WORN_TICKS, it's a gear swap and is thrown away. Otherwise
	 * Activity.classify(skill, name, furnace != null, anvil != null) decides what you did, for example a bar near a
	 * furnace means Smelting. If that gives an activity, it.remove() stops it waiting, play(...) shows the effect,
	 * and learnResource() remembers what that resource gives.
	 * WHY: The game sends the XP drop and the inventory change separately, in either order. Matching them is how
	 * the plugin knows what you actually did.
	 * PRE: Client thread. endOfTick is true when called from onGameTick.
	 * POST: Matched changes are removed from pending and played.
	 * RETURN: Nothing.
	 * THROWS: IllegalStateException, naming the id, if the game can't read an item or object this looks up.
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
			String name = itemName(gain.itemId);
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
	 * WHAT: Remembers which item the resource you gathered from gave.
	 * FUNCTION: For a fish, spotFish remembers it under the spot's NPC id. Otherwise it only runs if sourceActivity
	 * matches. For a tree or rock, resourceItem.put(sourceName, itemId)
	 * remembers its item. For a grimy herb, lastHerb and the patch's spot are remembered for a herb sack.
	 * WHY: So a basket, barrel or bag later replays the right item for that tree, spot, rock or herb patch.
	 * PRE: Client thread; called right after the item played, when its resource is known.
	 * POST: The resource's item may be remembered.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void learnResource(Skill skill, Activity activity, int itemId, String name)
	{
		if (activity == Activity.FISHING)
		{
			// Fishing spots aren't objects, so they're learnt from the spot you're interacting with.
			int spot = fishingSpot(client.getLocalPlayer());
			if (spot >= 0)
			{
				spotFish.put(spot, itemId);
				lastFishSpot = spot;
			}
			return;
		}
		if (sourceActivity != activity || sourceName == null || sourceSeen == null)
		{
			return;
		}
		if (activity == Activity.WOODCUTTING || activity == Activity.MINING)
		{
			resourceItem.put(sourceName, itemId);
			itemSource.put(skill, sourceName);
		}
		else if (activity == Activity.FARMING && name != null
			&& name.toLowerCase(Locale.ROOT).startsWith("grimy "))
		{
			lastHerb = itemId;
			lastHerbX = sourceSeen[2];
			lastHerbY = sourceSeen[3];
		}
	}

	/**
	 * WHAT: Which spell made an item, if any.
	 * FUNCTION: If Magic XP came within MATCH_TICKS of the item, Activity.spell() checks what you got against
	 * what you lost.
	 * WHY: Superheat, Plank Make, enchants and String Jewellery swap one item for another, and some give other
	 * skills' XP too, so the spell is checked first (see Activity.spell).
	 * PRE: Client thread.
	 * POST: Nothing changes.
	 * RETURN: the spell's kind, or null when it isn't one
	 * THROWS: IllegalStateException, naming the id, if the game can't read an item or object this looks up.
	 */
	private String spellFor(Gain gain)
	{
		Integer magic = xpTick.get(Skill.MAGIC);
		if (gain.used || magic == null || Math.abs(magic - gain.tick) > MATCH_TICKS)
		{
			return null;
		}
		return Activity.spell(itemName(gain.itemId), names(gain.lost));
	}

	/**
	 * WHAT: Where an effect comes from: the furnace, fire, altar, or who you robbed.
	 * FUNCTION: A switch on the activity: the furnace or anvil already found, findObject("fire", "brazier"),
	 * findRange(), or findObject("altar"). For Hunter and Thieving it uses player.getInteracting() (who you're
	 * catching or pickpocketing), or a trap or stall beside you, and gives null if you're not in the world. For a
	 * trap it first uses lastTrapAt, the trap you were collecting from, if rememberTrap() saw it in the last
	 * TRAP_MEMORY_TICKS ticks and it's still within WORK_REACH tiles of you.
	 * WHY: The log should land on the fire you're using and loot should fly from the person you robbed, not from
	 * some fixed spot in front of you.
	 * PRE: Client thread.
	 * POST: Nothing changes.
	 * RETURN: the spot, or null to use the tile in front of you
	 * THROWS: IllegalStateException, naming the id, if the game can't read an item or object this looks up.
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
				// The trap you were collecting from, seen before it changed (issue #28); otherwise the one beside you.
				LocalPoint here = player == null ? null : player.getLocalLocation();
				if (lastTrapAt != null && here != null && client.getTickCount() - lastTrapTick <= TRAP_MEMORY_TICKS
					&& here.distanceTo(lastTrapAt) <= TRAP_REACH_UNITS)
				{
					return lastTrapAt;
				}
				GameObject trap = player == null ? null : workObject(player.getLocalLocation(), TRAP_ACTIONS);
				return trap != null ? trap.getLocalLocation() : findObject("trap", "snare", "net");
			}
			case THIEVING:
			{
				Player player = client.getLocalPlayer();
				Actor target = player == null ? null : player.getInteracting();
				if (target == null)
				{
					// Stalls and chests aren't someone you interact with; find the one beside you.
					GameObject stall = player == null ? null : workObject(player.getLocalLocation(), "steal",
						"search", "pick");
					return stall != null ? stall.getLocalLocation() : findObject("stall", "chest");
				}
				// A point on another worldview (a boat and the shore) would land in the wrong place.
				WorldView targetView = target.getWorldView();
				return targetView == null || targetView.getId() != viewOf(player).getId()
					? null : target.getLocalLocation();
			}
			default:
				return null;
		}
	}

	/**
	 * WHAT: Remembers and saves the last item a gathering skill gave.
	 * FUNCTION: lastItem.put() remembers it, and if it changed, configManager.setConfiguration() saves it under
	 * lastWoodcutting, lastFishing or lastMining.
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
			String key = skill == Skill.WOODCUTTING ? "lastWoodcutting"
				: skill == Skill.FISHING ? "lastFishing"
				: "lastMining";
			configManager.setConfiguration(ImmersiveSkillingConfig.CONFIG_GROUP, key, itemId);
		}
	}

	/**
	 * WHAT: The skill whose XP arrived closest to an item.
	 * FUNCTION: It looks through xpTick for the skill whose XP came closest to tick, within MATCH_TICKS, that
	 * isShown() and isn't Cooking while cookingOn() is false.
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
	 * WHAT: Whether any item can be a skill's product.
	 * FUNCTION: True for Fletching, Thieving, Herblore, Crafting, Farming, Hunter, Sailing and Cooking.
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
	 * WHAT: Whether a potion just lost a dose (you drank it).
	 * FUNCTION: DOSE_PATTERN reads the number in brackets, like "(3)". If the new item is the same potion with a lower
	 * number than one that left, it was a sip. A "Vial" arriving as a "(1)" potion left is the last sip.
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
		java.util.regex.Matcher g = DOSE_PATTERN.matcher(gained);
		for (String name : lost)
		{
			java.util.regex.Matcher l = name == null ? null : DOSE_PATTERN.matcher(name);
			if (l == null || !l.matches())
			{
				continue;
			}
			if (g.matches() && g.group(1).equals(l.group(1))
				&& Integer.parseInt(g.group(2)) < Integer.parseInt(l.group(2)))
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
	private static final java.util.regex.Pattern DOSE_PATTERN = java.util.regex.Pattern.compile("(.+)\\((\\d)\\)");

	/**
	 * WHAT: Whether the plugin has effects for a skill.
	 * FUNCTION: A list of every skill with effects.
	 * WHY: XP in a skill without effects (such as Attack) must never be matched with an item.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: true for the skills with effects
	 * THROWS: Nothing.
	 */
	static boolean isShown(Skill skill)
	{
		return skill == Skill.WOODCUTTING || skill == Skill.FISHING || skill == Skill.MINING || skill == Skill.SMITHING
			|| skill == Skill.FLETCHING || skill == Skill.FIREMAKING || skill == Skill.RUNECRAFT
			|| skill == Skill.THIEVING
			|| skill == Skill.HERBLORE || skill == Skill.CRAFTING || skill == Skill.PRAYER || skill == Skill.MAGIC
			|| skill == Skill.FARMING || skill == Skill.HUNTER || skill == Skill.AGILITY || skill == Skill.CONSTRUCTION
			|| skill == Skill.SAILING || skill == Skill.COOKING;
	}

	/**
	 * WHAT: The names of some items.
	 * FUNCTION: itemName(id) for each id, in order.
	 * WHY: Most rules work on names (Sailing, spells, cleaned herbs), and the inventory gives item ids.
	 * PRE: Client thread.
	 * POST: Nothing changes.
	 * RETURN: the names
	 * THROWS: IllegalStateException, naming the id, if the game can't read an item or object this looks up.
	 */
	private List<String> names(List<Integer> ids)
	{
		List<String> out = new ArrayList<>();
		for (int id : ids)
		{
			out.add(itemName(id));
		}
		return out;
	}

	/**
	 * WHAT: How many of each item a container holds.
	 * FUNCTION: counts.merge(id, quantity, Integer::sum) adds up stacks of the same item, skipping empty slots.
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
	 * WHAT: The nearest matching object within 3 tiles.
	 * FUNCTION: It looks for a matching object within 3 tiles, using findObjectWithin().
	 * WHY: Finds the furnace, anvil, fire or altar you're using.
	 * PRE: Client thread. words are lower case.
	 * POST: Nothing changes.
	 * RETURN: its location, or null when there isn't one
	 * THROWS: IllegalStateException, naming the id, if the game can't read an item or object this looks up.
	 */
	private LocalPoint findObject(String... words)
	{
		return findObjectWithin(3, words);
	}

	/**
	 * WHAT: The nearest object whose name has one of the words.
	 * FUNCTION: It checks every tile within reach on your floor. getImpostor() uses an object's current form, since
	 * some change. The closest one whose name containsAny() of the words wins.
	 * WHY: Some things are further away, such as a Tempoross crate or a trawling net on a boat.
	 * PRE: Client thread. reach is in tiles; words are lower case.
	 * POST: Nothing changes.
	 * RETURN: its location, or null when there isn't one in reach
	 * THROWS: IllegalStateException, naming the id, if the game can't read an item or object this looks up.
	 */
	private LocalPoint findObjectWithin(int reach, String... words)
	{
		GameObject found = gearWithin(reach, words);
		return found == null ? null : found.getLocalLocation();
	}

	/** Where a hook or a net on your boat goes into the sea: over the rail, the way it faces. Null without one. */
	private LocalPoint gearInSea(String name, double tilesOut)
	{
		GameObject gear = gearWithin(GEAR_REACH, name);
		return gear == null ? null : overTheRail(gear.getLocalLocation(), gear.getConfig(), tilesOut);
	}

	/** The spot this many tiles out from an object, the way it faces: south, or turned clockwise by its settings. */
	static LocalPoint overTheRail(LocalPoint from, int settings, double tilesOut)
	{
		double angle = (settings >> TURN_SHIFT & TURN_BITS) * Math.PI / 2;
		return new LocalPoint((int) Math.round(from.getX() - Math.sin(angle) * tilesOut * TILE_SIZE),
			(int) Math.round(from.getY() - Math.cos(angle) * tilesOut * TILE_SIZE), from.getWorldView());
	}

	/** As findObjectWithin(), but the object itself. */
	private GameObject gearWithin(int reach, String... words)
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
		GameObject best = null;
		int bestDist = Integer.MAX_VALUE;
		for (int x = px - reach; x <= px + reach; x++)
		{
			for (int y = py - reach; y <= py + reach; y++)
			{
				if (x < 0 || y < 0 || x >= tiles[plane].length || y >= tiles[plane][x].length
					|| tiles[plane][x][y] == null)
				{
					continue;
				}
				for (GameObject object : tiles[plane][x][y].getGameObjects())
				{
					if (object == null)
					{
						continue;
					}
					ObjectComposition def = shownForm(object.getId());
					String name = def == null ? null : def.getName();
					if (name != null && containsAny(name.toLowerCase(Locale.ROOT), words))
					{
						int dist = Math.abs(x - px) + Math.abs(y - py);
						if (dist < bestDist)
						{
							bestDist = dist;
							best = object;
						}
					}
				}
			}
		}
		return best;
	}

	/**
	 * WHAT: The worldview you're in: the main world or your boat.
	 * FUNCTION: player.getWorldView(), or the main world if that's missing.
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
	 * WHAT: Whether a name has any of the words.
	 * FUNCTION: name.contains(word) for each word.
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
	 * WHAT: Plays the whole effect for one item. Every effect starts here.
	 * FUNCTION: It stops if effects are off, paused or quiet, or you're logged out. fx and fy are the way you face,
	 * from getCurrentOrientation(). rollRare() rolls for a rare find, and source() finds where the item really
	 * comes from (the trunk, the rock face, the fishing spot). A switch on the activity plays its effect, for
	 * example WOODCUTTING bursts CHIP and calls addToPile(). Gathering effects skip the pile when itemId is -1.
	 * Then the pop shows, rareFound() plays if it was rare, and updateStatus() tells the panel.
	 * WHY: Every effect starts here, whether it came from a real item, a bag, a herb sack or a Preview button, so
	 * they all behave the same way.
	 * PRE: Client thread. itemId is the item, or -1 for none; itemName may be null when there is no item. lost holds
	 * what left your inventory. station is the furnace, anvil, fire or altar, or null. quantity is how many arrived.
	 * POST: Props, particles and a pop may be added, and the panel's status is updated.
	 * RETURN: Nothing.
	 * THROWS: IllegalStateException, naming the id, if the game can't read an item or object this looks up.
	 */
	void play(Activity activity, int itemId, String itemName, List<Integer> lost, LocalPoint station, int quantity)
	{
		if (!config.enabled() || paused || props == null || isQuiet())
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
		double angle = player.getCurrentOrientation() * Math.PI * 2 / GameUnits.FULL_TURN;
		double fx = -Math.sin(angle);
		double fy = -Math.cos(angle);
		double tx = at.getX() + fx * TILE_SIZE;
		double ty = at.getY() + fy * TILE_SIZE;
		double now = seconds();
		double amount = config.amount().getScale();

		setHint("");
		// Now and then a rare find: the item is made of gold, crystal or a star, and has its own moment.
		RareTier rare = itemId > 0 || itemName != null ? rollRare() : null;
		rareNow = rare;
		flying.setRare(rare);
		batchNow = Math.max(1, quantity);
		sentNow = null;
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
		// The way the chips fly: from where you hit it, toward you.
		double heading = Math.atan2(at.getY() - src[1], at.getX() - src[0]);
		String popText = popText(activity, quantity, itemName);

		switch (activity)
		{
			case WOODCUTTING:
				if (config.woodChips())
				{
					// Chips fly off the trunk where your axe bites; leaves fall from the canopy.
					effects.chop(src, heading, amount);
				}
				if (config.logPile() && itemId > 0)
				{
					// The log drops from the trunk and tumbles onto the pile.
					addToPile(activity, itemId, at, Spots.of(src[0], src[1], TRUNK_HEIGHT), TRUNK_PEAK, src, plane,
						now);
				}
				break;
			case FISHING:
				if (config.splashes())
				{
					// The catch leaps out of the fishing spot itself, with a splash and rings.
					effectsThere().splash(src[0], src[1], heading, itemId > 0 && !config.catchBasket(), amount);
				}
				if (config.catchBasket() && itemId > 0)
				{
					addToPile(activity, itemId, at, Spots.of(src[0], src[1], WATER_HEIGHT), WATER_PEAK, src, plane,
						now);
				}
				break;
			case MINING:
				oreRgb = SkillEffects.vivid(itemId > 0 ? models.colours(itemId) : null);
				if (config.dustSparks())
				{
					// The rock face takes the hit: dust, sparks and chips fly from it.
					effects.mine(src[0], src[1], heading, oreRgb, itemId > 0 && !config.oreChunks(), amount);
				}
				if (config.oreChunks() && itemId > 0)
				{
					// The ore breaks off the face and bounces onto the heap.
					addToPile(activity, itemId, at, Spots.of(src[0], src[1], ROCK_HEIGHT), ROCK_PEAK, src, plane,
						now);
				}
				break;
			case SMELTING:
				smelt(itemId, lost, station, at, plane, now, amount);
				break;
			case SMITHING:
			{
				// The bars go from your pack onto the anvil, then the item takes shape on it.
				double wait = ingredients(config.smithIngredients(), lost, at, station != null ? station.getX() : tx,
					station != null ? station.getY() : ty,
					station != null ? 75 : 45, plane, now);
				smith(itemId, station, tx, ty, plane, now + wait, amount);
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
					now + ingredients(show
					&& config.herbIngredients(), lost, at, at.getX() + fx * IN_FRONT, at.getY() + fy * IN_FRONT, 60,
						plane, now), amount);
				break;
			}
			case CRAFTING:
				craft(itemId, itemName, at, fx, fy, plane,
					now + ingredients(config.craftIngredients(), lost, at, at.getX() + fx * IN_FRONT,
					at.getY() + fy * IN_FRONT, 60, plane, now), amount);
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
					overlay.getParticles().burst(Particles.Kind.SOIL, src[0], src[1], 10, 10, amount);
				}
				if (config.harvestPile() && itemId > 0)
				{
					// Pulled out of the patch, it pops up and drops onto the heap.
					addToPile(activity, itemId, at, Spots.of(src[0], src[1], PATCH_HEIGHT), PATCH_PEAK, src, plane,
						now);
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
					now + ingredients(config.fletchIngredients(), lost, at, at.getX() + fx * IN_FRONT,
					at.getY() + fy * IN_FRONT, 60, plane, now), amount);
				break;
		}
		if (popsFor(activity) && (itemId > 0 || itemName != null))
		{
			// Loot is shown over you, where it lands; the rest where it was made.
			boolean overYou = activity == Activity.THIEVING || activity == Activity.ALCHING
				|| activity == Activity.HUNTER
				|| activity == Activity.SPELLCASTING;
			double popX = sentNow != null ? sentNow.pile.x : overYou ? at.getX() : targetX;
			double popY = sentNow != null ? sentNow.pile.y : overYou ? at.getY() : targetY;
			overlay.addPop(new EffectsOverlay.Pop(itemId, popText, popX, popY, plane, now)
				.overSea(isSeaCatch && sentNow == null));
		}
		flying.setRare(null);
		if (rare != null)
		{
			rareFound(rare, activity, itemName, at, plane, now, amount);
		}
		rareNow = null;
		updateStatus(activity);
	}

	/** Sends an item to the pile for where you're working. */
	private void addToPile(Activity activity, int itemId, LocalPoint at, double[] from, double peak, double[] src,
		int plane, double now)
	{
		boolean found = src[SOURCE_SIZE] > 0;
		Arrival item = new Arrival(activity, itemId, itemName(itemId)).from(from, peak)
			.outOf(found ? src[SEEN_MID_X] : src[0], found ? src[SEEN_MID_Y] : src[1], (int) src[SOURCE_SIZE])
			.count(batchNow, rareNow, now);
		if (activity == Activity.SAILING)
		{
			item.hauledFrom(Spots.of(src[0], src[1], SEA_HEIGHT));
		}
		item.isFromSea = isSeaCatch && (activity == Activity.FISHING || activity == Activity.SAILING);
		item.isOnBoat = onBoat();
		item.standX = at.getSceneX();
		item.standY = at.getSceneY();
		Player player = client.getLocalPlayer();
		piles.add(item, facing(), player == null ? 0 : player.getCurrentOrientation(), plane);
	}

	/**
	 * WHAT: The way you're facing.
	 * FUNCTION: -Math.sin(angle) and -Math.cos(angle) turn your rotation into a direction.
	 * WHY: Effects play in front of you and piles go behind you, so the direction is needed everywhere.
	 * PRE: Client thread.
	 * POST: Nothing changes.
	 * RETURN: {x, y}, pointing straight ahead (south if you're not in the world)
	 * THROWS: Nothing.
	 */
	private double[] facing()
	{
		Player player = client.getLocalPlayer();
		double angle = player == null ? 0 : player.getCurrentOrientation() * Math.PI * 2 / GameUnits.FULL_TURN;
		return new double[]{-Math.sin(angle), -Math.cos(angle)};
	}

	/**
	 * WHAT: What you use goes into your work before the item comes out.
	 * FUNCTION: Up to INGREDIENTS_SHOWN of the items that left your pack fly from you to the work, one
	 * after the other.
	 * WHY: You see what the item is made of.
	 * PRE: Client thread. (x, y, z) is where they go in. lost holds what left your inventory.
	 * POST: They're on their way, unless show is false.
	 * RETURN: how long to wait before the item comes out, in seconds; 0 when nothing goes in
	 * THROWS: IllegalStateException, naming the id, if the game can't read an item or object this looks up.
	 */
	private double ingredients(boolean show, List<Integer> lost, LocalPoint at, double x, double y, double z, int plane,
		double now)
	{
		if (!show)
		{
			return 0;
		}
		int shown = 0;
		double[] work = Spots.of(x, y, z);
		for (int id : lost)
		{
			if (shown < INGREDIENTS_SHOWN && flying.used(id, itemName(id), Flights.goIn(pack(at), work),
				Flights.GO_IN_SECONDS, now + shown * Flights.GO_IN_GAP, plane))
			{
				shown++;
			}
		}
		return shown == 0 ? 0 : Flights.GO_IN_SECONDS + (shown - 1) * Flights.GO_IN_GAP;
	}

	/** Where your hands are. */
	private static double[] hand(LocalPoint at)
	{
		return Spots.of(at.getX(), at.getY(), HAND_HEIGHT);
	}

	/** Where your pack is. */
	private static double[] pack(LocalPoint at)
	{
		return Spots.of(at.getX(), at.getY(), Flights.PACK_HEIGHT);
	}

	/** Shows off something you made, then you take it. */
	private void showMade(Activity activity, int itemId, double[] from, LocalPoint at, int plane, double now)
	{
		flying.made(itemId, Stuff.matterOf(activity, itemName(itemId)), Flights.reveal(from, hand(at)),
			Flights.REVEAL_SECONDS, now, plane);
	}

	/** Something flies to you. */
	private void flyToYou(Activity activity, int itemId, double[] from, LocalPoint at, int plane, double now)
	{
		flying.made(itemId, Stuff.matterOf(activity, itemName(itemId)), Flights.toYou(from, hand(at)),
			Flights.LOOT_SECONDS, now, plane);
	}

	/** Something flies from you to a place. */
	private void flyFromYou(Activity activity, int itemId, double[] from, double[] to, int plane, double now)
	{
		flying.made(itemId, Stuff.matterOf(activity, itemName(itemId)), Flights.fromYou(from, to),
			Flights.THROW_SECONDS, now, plane);
	}

	/**
	 * WHAT: Where a gathered item really comes from.
	 * FUNCTION: For Fishing it's player.getInteracting(), the spot you're fishing, or your trawling net on a boat.
	 * For trees, rocks and patches, resourceAt() finds it and rememberSource() saves it. If it already ran out,
	 * sourceSeen is used if you're still standing in the same place; otherwise the tile in front of you.
	 * WHY: The tile in front of you isn't always where things come from: a big yew's trunk or a fishing spot two
	 * tiles out are somewhere else.
	 * PRE: Client thread. (tx, ty) is the tile in front of you, used when nothing is found.
	 * POST: isSeaCatch says whether it comes out of the sea beside your boat.
	 * RETURN: {x, y, middle x, middle y, size in tiles (0 when nothing was found)} in local units
	 * THROWS: IllegalStateException, naming the id, if the game can't read an item or object this looks up.
	 */
	private double[] source(Activity activity, LocalPoint at, double tx, double ty)
	{
		isSeaCatch = activity == Activity.FISHING && onBoat();
		switch (activity)
		{
			case FISHING:
			{
				Player player = client.getLocalPlayer();
				Actor spot = player == null ? null : player.getInteracting();
				double[] seen = spot == null ? null : spotSeenFrom(viewOf(player), spot);
				if (seen != null)
				{
					return Spots.of(seen[0], seen[1], seen[0], seen[1], 1);
				}
				// Trawling from a boat: the catch comes up out of your net.
				LocalPoint net = onBoat() ? gearInSea("trawling net", NET_TILES) : null;
				if (net != null)
				{
					return Spots.of(net.getX(), net.getY(), net.getX(), net.getY(), 1);
				}
				// Otherwise out of the water: on a boat that's further than the tile in front of you.
				double reach = onBoat() ? seaAhead(at, (tx - at.getX()) / TILE_SIZE, (ty - at.getY()) / TILE_SIZE) : 1;
				double wx = at.getX() + (tx - at.getX()) * reach;
				double wy = at.getY() + (ty - at.getY()) * reach;
				return Spots.of(wx, wy, wx, wy, 0);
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

	/** How many tiles ahead of you the sea beside your boat is. */
	private double seaAhead(LocalPoint at, double east, double north)
	{
		return new SceneGround(client, viewOf(client.getLocalPlayer()), at, this::shownForm, Spots.of(0, 0))
			.toSea(at.getSceneX(), at.getSceneY(), east, north, SEA_TILES);
	}

	/** Where a fishing spot is on the map you're standing on. */
	private double[] spotSeenFrom(WorldView view, Actor spot)
	{
		LocalPoint there = spot.getLocalLocation();
		WorldView spotView = spot.getWorldView();
		if (there == null || spotView == null)
		{
			return null;
		}
		if (spotView.getId() == view.getId())
		{
			return Spots.of(there.getX(), there.getY());
		}
		WorldView top = client.getTopLevelWorldView();
		WorldEntity boat = top == null || !spotView.isTopLevel() ? null : top.worldEntities().byIndex(view.getId());
		Player player = client.getLocalPlayer();
		LocalPoint at = player == null ? null : player.getLocalLocation();
		if (boat == null || at == null)
		{
			return null;
		}
		LocalPoint here = boat.transformToMainWorld(at);
		LocalPoint east = boat.transformToMainWorld(new LocalPoint(at.getX() + BOAT_STEP, at.getY(), view.getId()));
		LocalPoint north = boat.transformToMainWorld(new LocalPoint(at.getX(), at.getY() + BOAT_STEP, view.getId()));
		if (here == null || east == null || north == null)
		{
			return null;
		}
		return new BoatMap(pointOf(at), pointOf(here), pointOf(east), pointOf(north), BOAT_STEP).toBoat(there.getX(),
			there.getY());
	}

	/** A place as two numbers. */
	private static double[] pointOf(LocalPoint point)
	{
		return Spots.of(point.getX(), point.getY());
	}

	/**
	 * WHAT: The right-click words of the thing an activity gathers from.
	 * FUNCTION: "chop"/"cut" for trees, "mine" for rocks, "harvest"/"pick"/"dig" for patches, and null
	 * for everything else.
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
	 * WHAT: The resource next to you: its near side, middle, size and name.
	 * FUNCTION: workObject() finds the best object and, for mining only, workWall() the best wall object; the wall
	 * wins when it scores lower (workScore()), as a WALL_SIZE resource. foundName saves its name (from
	 * getImpostor() if it changes form), and edge() finds the side facing you.
	 * WHY: Shared by source(), the watch kept while you work, and the bag and herb sack checks. The name is what
	 * lets a basket replay the right tree's logs. Motherlode Mine veins are wall objects, so without walls the
	 * rockfall beside a vein was picked instead (issue #25).
	 * PRE: Client thread. actions may be null.
	 * POST: foundName holds the resource's name when one is found.
	 * RETURN: {x, y, middle x, middle y, size}, or null when there isn't one
	 * THROWS: IllegalStateException, naming the id, if the game can't read an item or object this looks up.
	 */
	private double[] resourceAt(LocalPoint at, String[] actions)
	{
		GameObject object = actions == null ? null : workObject(at, actions);
		// Only mining looks at walls: doors say "Pick-lock", which would pass for a patch's "Pick".
		WallObject wall = actions == null || !Arrays.asList(actions).contains(MINE_ACTION) ? null
			: workWall(at, actions);
		boolean useWall = wall != null
			&& (object == null || workScore(wall.getLocalLocation(), at) < workScore(object.getLocalLocation(), at));
		TileObject found = useWall ? wall : object;
		if (found == null || found.getLocalLocation() == null)
		{
			return null;
		}
		ObjectComposition def = shownForm(found.getId());
		foundName = def == null || def.getName() == null ? null : def.getName().toLowerCase(Locale.ROOT);
		double cx = found.getLocalLocation().getX();
		double cy = found.getLocalLocation().getY();
		int size = useWall ? WALL_SIZE : Math.max(1, Math.max(object.sizeX(), object.sizeY()));
		double[] e = edge(cx, cy, size, at.getX(), at.getY());
		return new double[]{e[0], e[1], cx, cy, size};
	}

	/**
	 * WHAT: Remembers the resource you're working.
	 * FUNCTION: It saves sourceActivity, sourceName, sourceSeen, where you stood and the tick.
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
	 * WHAT: Keeps track of your resource while you work.
	 * FUNCTION: While you're animating and have had XP recently, resourceAt() is checked each tick and
	 * rememberSource() saves it.
	 * WHY: So the resource is known even on the tick it runs out, when it's already gone.
	 * PRE: Client thread; called every tick.
	 * POST: The remembered resource may be updated.
	 * RETURN: Nothing.
	 * THROWS: IllegalStateException, naming the id, if the game can't read an item or object this looks up.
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
	 * WHAT: Gives the overlay a hover label for each pile.
	 * FUNCTION: If pileHover is on, every pile on your floor and worldview gets its label(); otherwise
	 * the list is empty.
	 * WHY: Hovering a pile tells you how much you've gathered there. With "Pile count on hover" off, the list is empty.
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
			for (Pile pile : piles.all())
			{
				if (!pile.label().isEmpty() && pile.plane == wv.getPlane() && pile.view == wv.getId())
				{
					labels.add(new EffectsOverlay.PileLabel(pile.x, pile.y, pile.label()));
				}
			}
		}
		overlay.setPileLabels(labels);
	}

	/**
	 * WHAT: Plays a level-up moment.
	 * FUNCTION: At your feet it adds a gold GLOW and bursts of GLINT, MOTE and SPARK, then a pop with levelUpText().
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
		effects.levelUp(x, y, amount);
		overlay.addPop(new EffectsOverlay.Pop(-1, levelUpText(skill, level), x, y, wv.getPlane(), seconds()));
	}

	/**
	 * WHAT: The level-up pop's text.
	 * FUNCTION: skill.getName() + " level " + level.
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
	 * WHAT: Plays a level-up for the panel's button.
	 * FUNCTION: levelUp(Skill.WOODCUTTING, 99) on the client thread, if you're logged in.
	 * WHY: So you can see it before deciding to turn it on.
	 * PRE: Any thread; it hops to the client thread. Does nothing when you're not logged in.
	 * POST: The effect plays.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void previewLevelUp()
	{
		onClientThread("previewLevelUp", () ->
		{
			if (client.getGameState() == GameState.LOGGED_IN)
			{
				levelUp(Skill.WOODCUTTING, 99);
			}
		});
	}

	/**
	 * WHAT: The object you're working on, preferring the one you face.
	 * FUNCTION: It checks a 5 by 5 square around you (WORK_REACH each way) for objects with a matching action. Each
	 * is scored by workScore() and the lowest score wins.
	 * WHY: Finds the tree, rock, patch, trap or stall you're working. When there are several, the one you're facing
	 * is almost always the right one.
	 * PRE: Client thread. actions are lower case starts.
	 * POST: Nothing changes.
	 * RETURN: the object, or null when there isn't one
	 * THROWS: IllegalStateException, naming the id, if the game can't read an item or object this looks up.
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
		GameObject best = null;
		double bestScore = Double.MAX_VALUE;
		for (int x = px - WORK_REACH; x <= px + WORK_REACH; x++)
		{
			for (int y = py - WORK_REACH; y <= py + WORK_REACH; y++)
			{
				if (x < 0 || y < 0 || x >= tiles[plane].length || y >= tiles[plane][x].length
					|| tiles[plane][x][y] == null)
				{
					continue;
				}
				for (GameObject object : tiles[plane][x][y].getGameObjects())
				{
					if (object == null || object.getLocalLocation() == null)
					{
						continue;
					}
					ObjectComposition def = shownForm(object.getId());
					if (def == null || !hasAction(def.getActions(), actions))
					{
						continue;
					}
					double score = workScore(object.getLocalLocation(), at);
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
	 * WHAT: The wall object you're working on, such as a Motherlode Mine vein, preferring the one you face.
	 * FUNCTION: Like workObject(), but for each tile's wall object in the 5 by 5 square around you, which is
	 * WORK_REACH each way.
	 * WHY: Some resources are walls, not objects, and workObject() never sees them (issue #25).
	 * PRE: Client thread. actions are lower case starts.
	 * POST: Nothing changes.
	 * RETURN: the wall object, or null when there isn't one
	 * THROWS: IllegalStateException, naming the id, if the game can't read an object this looks up.
	 */
	private WallObject workWall(LocalPoint at, String... actions)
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
		WallObject best = null;
		double bestScore = Double.MAX_VALUE;
		for (int x = px - WORK_REACH; x <= px + WORK_REACH; x++)
		{
			for (int y = py - WORK_REACH; y <= py + WORK_REACH; y++)
			{
				if (x < 0 || y < 0 || x >= tiles[plane].length || y >= tiles[plane][x].length
					|| tiles[plane][x][y] == null)
				{
					continue;
				}
				WallObject wall = tiles[plane][x][y].getWallObject();
				if (wall == null || wall.getLocalLocation() == null)
				{
					continue;
				}
				ObjectComposition def = shownForm(wall.getId());
				if (def == null || !hasAction(def.getActions(), actions))
				{
					continue;
				}
				double score = workScore(wall.getLocalLocation(), at);
				if (score < bestScore)
				{
					bestScore = score;
					best = wall;
				}
			}
		}
		return best;
	}

	/**
	 * WHAT: How good a pick an object is for the one you're working on; lower is better.
	 * FUNCTION: Its distance from you minus a bonus for being in front of you: (dx * fx + dy * fy) / d *
	 * FACING_BONUS, where (fx, fy) is the way you face, from facing().
	 * WHY: Nearest wins, and one in front of you beats one behind. Shared by workObject() and workWall() so objects
	 * and walls are judged the same way.
	 * PRE: Client thread; neither point is null.
	 * POST: Nothing changes.
	 * RETURN: the score, in local units
	 * THROWS: Nothing.
	 */
	private double workScore(LocalPoint objectAt, LocalPoint at)
	{
		double[] face = facing();
		double dx = objectAt.getX() - at.getX();
		double dy = objectAt.getY() - at.getY();
		double d = Math.hypot(dx, dy);
		return d - (d > 0 ? (dx * face[0] + dy * face[1]) / d * FACING_BONUS : 0);
	}

	/**
	 * WHAT: Whether an object has one of the right-click actions.
	 * FUNCTION: It lowercases each action and checks startsWith() for each wanted word.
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
			String lower = a.toLowerCase(Locale.ROOT);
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
	 * WHAT: The point on an object's edge facing you.
	 * FUNCTION: It moves from the middle toward you by half the object's width minus 16, so it lands just inside
	 * the near edge.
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
		double reach = Math.min(d, Math.max(1, size) * TILE_SIZE / 2.0 - 16);
		return new double[]{cx + dx / d * reach, cy + dy / d * reach};
	}

	/**
	 * WHAT: Whether you're on a boat.
	 * FUNCTION: !wv.isTopLevel() means you're in a boat's worldview.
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
	 * WHAT: Smelting: ore in, glowing bar out.
	 * FUNCTION: It aims at the furnace's mouth with edge(). If smithIngredients is on, up to two ores fly in
	 * first. forgeSparks adds EMBER and a GLOW. With productionPiles the bar goes on a pile. Otherwise, with
	 * hotMetal, it slides out red-hot, cools on the ground and flies to your pack.
	 * WHY: Smelting is a long, quiet grind; seeing ore go in and a glowing bar come out makes it feel like a forge.
	 * PRE: Client thread. lost holds the ore and coal that left; furnace may be null (the tile in front is used).
	 * POST: Props and particles are added.
	 * RETURN: Nothing.
	 * THROWS: IllegalStateException, naming the id, if the game can't read an item or object this looks up.
	 */
	private void smelt(int barId, List<Integer> lost, LocalPoint furnace, LocalPoint at, int plane, double now,
		double amount)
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
		double start = now + ingredients(config.smithIngredients(), lost, at, fx, fy, BENCH_HEIGHT, plane, now);
		if (config.forgeSparks())
		{
			overlay.getParticles().burst(Particles.Kind.EMBER, fx, fy, 70, 8, amount);
			overlay.getParticles().single(Particles.Kind.GLOW, fx, fy, 60, 0xFF8C28, 90, 0.7);
		}
		if (config.productionPiles())
		{
			// Issue #8: the bar lands on a pile beside the furnace instead of going into your pack.
			double[] src = Spots.of(fx, fy, furnace != null ? furnace.getX() : fx,
				furnace != null ? furnace.getY() : fy, furnace != null ? 2 : 0);
			addToPile(Activity.SMELTING, barId, at, Spots.of(fx, fy, MOUTH_HEIGHT), STATION_PEAK, src, plane,
				start);
			return;
		}
		if (!config.hotMetal())
		{
			return;
		}
		// The bar slides out of the furnace toward you, red-hot, then cools on the ground.
		double outX = fx + (at.getX() - fx) * BAR_SLIDES;
		double outY = fy + (at.getY() - fy) * BAR_SLIDES;
		Toss out = new Toss(Stuff.of(Activity.SMELTING, itemName(barId)).feel, fx, fy, MOUTH_HEIGHT, outX, outY, 0,
			BAR_PEAK, 0);
		flying.hot(barId, Flights.pickedUp(out, BAR_LIES_SECONDS, hand(at)), BAR_LIES_SECONDS + Flights.TAKE_SECONDS,
			start, plane, start + HOT_SECONDS, BAR_LIES_SECONDS - HOT_SECONDS);
	}

	/**
	 * WHAT: Smithing: sparks, then a red-hot item that cools.
	 * FUNCTION: forgeSparks plays the hammer blow. With productionPiles the item goes on a pile. Otherwise, with
	 * hotMetal, it drops onto the anvil red-hot, cools there and flies to you before the next one is made.
	 * WHY: The anvil is the most physical part of the skill; red-hot metal cooling down sells it.
	 * PRE: Client thread. anvil may be null, in which case (tx, ty) in front of you is used.
	 * POST: Props and particles are added.
	 * RETURN: Nothing.
	 * THROWS: IllegalStateException, naming the id, if the game can't read an item or object this looks up.
	 */
	private void smith(int itemId, LocalPoint anvil, double tx, double ty, int plane, double now, double amount)
	{
		if (client.getLocalPlayer() == null)
		{
			// Logged out or loading: there is no one to fly things to.
			return;
		}
		double ax = anvil != null ? anvil.getX() : tx;
		double ay = anvil != null ? anvil.getY() : ty;
		double top = anvil != null ? 70 : 40;
		if (config.forgeSparks())
		{
			effects.forge(ax, ay, top, amount);
		}
		if (config.productionPiles())
		{
			// Issue #8: the finished item lands on a pile beside the anvil.
			double[] src = Spots.of(ax, ay, ax, ay, anvil != null ? 1 : 0);
			addToPile(Activity.SMITHING, itemId, client.getLocalPlayer().getLocalLocation(), Spots.of(ax, ay, top),
				STATION_PEAK, src, plane, now);
			return;
		}
		if (!config.hotMetal())
		{
			return;
		}
		// It cools on the anvil, then you pick it up. That's done before the next one is hammered, so the anvil never
		// holds two.
		Toss down = new Toss(Stuff.of(Activity.SMITHING, itemName(itemId)).feel, ax, ay, top + ANVIL_DROP, ax, ay, top,
			0, 0);
		double[] hand = hand(client.getLocalPlayer().getLocalLocation());
		flying.hot(itemId, Flights.pickedUp(down, ANVIL_LIES_SECONDS, hand), ANVIL_LIES_SECONDS + Flights.TAKE_SECONDS,
			now, plane, now + HOT_SECONDS, ANVIL_LIES_SECONDS - HOT_SECONDS);
	}

	/**
	 * WHAT: Fletching: shavings, and the finished item rises and flies to you.
	 * FUNCTION: shavings bursts SHAVING. With productionPiles the item piles up. Otherwise, with fletchedItem,
	 * showMade() shows it off IN_FRONT of you.
	 * WHY: You see each bow or batch of arrows you make instead of it just appearing in your pack.
	 * PRE: Client thread. (fx, fy) is the way you face.
	 * POST: Props and particles are added.
	 * RETURN: Nothing.
	 * THROWS: IllegalStateException, naming the id, if the game can't read an item or object this looks up.
	 */
	private void fletch(int itemId, LocalPoint at, double fx, double fy, int plane, double now, double amount)
	{
		double x = at.getX() + fx * IN_FRONT;
		double y = at.getY() + fy * IN_FRONT;
		if (config.shavings())
		{
			overlay.getParticles().burst(Particles.Kind.SHAVING, x, y, 70, 8, amount);
		}
		if (config.productionPiles())
		{
			addToPile(Activity.FLETCHING, itemId, at, Spots.of(x, y, BENCH_HEIGHT), MADE_PEAK, Spots.of(x, y, x,
				y, 0), plane, now);
			return;
		}
		if (!config.fletchedItem())
		{
			return;
		}
		showMade(Activity.FLETCHING, itemId, Spots.of(x, y, BENCH_HEIGHT), at, plane, now);
	}

	/**
	 * WHAT: Minigame hand-ins: pay-dirt, ore, fish, bars, runes and guardian stones.
	 * FUNCTION: Activity.depositTarget() says where the item goes. findNpcWithin(5, ...) finds the Great Guardian,
	 * and findObjectWithin() finds anything else (3 tiles for a Tempoross crate, 2 otherwise). If found,
	 * depositTick is set, and with depositFlight on, toss() throws the items in with a matching burst.
	 * WHY: Minigames are where you spend hours with nothing to see. These hand-ins give no item and often no XP, so
	 * they're spotted by what left your inventory beside the right object.
	 * PRE: Client thread. count is how many left.
	 * POST: Props, particles and a pop may be added; depositTick is set when it was a hand-in.
	 * RETURN: Nothing.
	 * THROWS: IllegalStateException, naming the id, if the game can't read an item or object this looks up.
	 */
	private void deposit(int itemId, int count, int tick)
	{
		if (client.getLocalPlayer() == null)
		{
			// Logged out or loading: there is no one to fly things to.
			return;
		}
		String name = itemName(itemId);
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
	 * WHAT: A nearby creature by name.
	 * FUNCTION: It checks every creature nearby and returns the first whose name contains the word, within reach
	 * tiles both ways.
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
			if (name != null && l != null && name.toLowerCase(Locale.ROOT).contains(word)
				&& Math.abs(l.getSceneX() - at.getSceneX()) <= reach
					&& Math.abs(l.getSceneY() - at.getSceneY()) <= reach)
			{
				return l;
			}
		}
		return null;
	}

	/**
	 * WHAT: Whether you're in the Tempoross fight.
	 * FUNCTION: True if findNpcWithin() finds "tempoross" or "spirit pool", or findObjectWithin()
	 * finds "ammunition crate".
	 * WHY: There, Fishing XP also comes from harpooning Tempoross and loading the cannon, so the fish barrel
	 * fallback must not replay your last fish (issue #9).
	 * PRE: Client thread.
	 * POST: Nothing changes.
	 * RETURN: true at Tempoross
	 * THROWS: IllegalStateException, naming the id, if the game can't read an item or object this looks up.
	 */
	private boolean atTempoross()
	{
		return findNpcWithin(30, "tempoross") != null || findNpcWithin(30, "spirit pool") != null
			|| findObjectWithin(15, "ammunition crate") != null;
	}

	/** The Giants' Foundry stations that give Smithing XP as you work the sword. */
	private static final String[] FOUNDRY_STATIONS = {"trip hammer", "grindstone", "polishing wheel"};

	/**
	 * WHAT: Giants' Foundry: sparks at the station you're using.
	 * FUNCTION: For each of FOUNDRY_STATIONS, findObjectWithin(2, station) looks for it, and foundryAt() plays at
	 * the first one found.
	 * WHY: Working the sword gives XP every few ticks with no item, so without this nothing would show.
	 * PRE: Client thread; called when Smithing XP goes up.
	 * POST: Particles may be added.
	 * RETURN: Nothing.
	 * THROWS: IllegalStateException, naming the id, if the game can't read an item or object this looks up.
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
	 * WHAT: One strike at a Giants' Foundry station.
	 * FUNCTION: A switch on the station: the trip hammer gets SPARK, EMBER and a GLOW, the grindstone a shower of
	 * SPARK, and the polishing wheel GLINT.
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

	/** The imp pops in, takes the pile and teleports away. */
	private boolean impCollect(double x, double y, double top, int plane, LocalPoint at)
	{
		if (!config.enabled() || paused || props == null)
		{
			return false;
		}
		double now = seconds();
		double facing = (Math.atan2(at.getX() - x, at.getY() - y) / (Math.PI * 2) * GameUnits.FULL_TURN
			+ GameUnits.HALF_TURN) % GameUnits.FULL_TURN;
		Model model = props.getModels().npc(NpcID.IMP);
		Prop imp = model == null ? null : props.launch((size, time) -> model, PropGroup.FLOATING, plane,
			Flights.imp(x, y, top, facing), now);
		if (imp == null)
		{
			return false;
		}
		imp.expires = now + Flights.IMP_SECONDS;
		impPuff(x, y);
		later.add(new Later(imp.expires, () -> impPuff(x, y)));
		return true;
	}

	/**
	 * WHAT: The puff the imp arrives and leaves in.
	 * FUNCTION: SMOKE and MAGIC bursts plus a purple GLOW.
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
	 * WHAT: Plays the imp for the panel's button.
	 * FUNCTION: On the client thread, impCollect() runs one TILE_SIZE in front of you.
	 * WHY: So you can see the imp without building a pile and walking away.
	 * PRE: Any thread; it hops to the client thread. Does nothing when you're not logged in.
	 * POST: The imp plays.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void previewImp()
	{
		onClientThread("previewImp", () ->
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
			impCollect(at.getX() + face[0] * TILE_SIZE, at.getY() + face[1] * TILE_SIZE, 0, wv.getPlane(), at);
		});
	}

	/**
	 * WHAT: Plays a trip hammer strike for the panel's button.
	 * FUNCTION: On the client thread, foundryAt("trip hammer", ...) runs one TILE_SIZE in front of you.
	 * WHY: So you can see the Giants' Foundry effect without going there.
	 * PRE: Any thread; it hops to the client thread. Does nothing when you're not logged in.
	 * POST: The effect plays.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void previewFoundry()
	{
		onClientThread("previewFoundry", () ->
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
			foundryAt("trip hammer", at.getX() + face[0] * TILE_SIZE, at.getY() + face[1] * TILE_SIZE);
		});
	}

	/**
	 * WHAT: Ore and nuggets fly out of the Motherlode sack to you.
	 * FUNCTION: It skips items that came with Mining XP (those were mined) and anything Activity.fromSack() says
	 * the sack doesn't give. If the sack is within 2 tiles, toss() flies the items from it to you.
	 * WHY: Emptying the sack is the payoff of a trip, and it gives no XP, so nothing showed.
	 * PRE: Client thread. count is how many arrived.
	 * POST: Props, particles and a pop may be added.
	 * RETURN: Nothing.
	 * THROWS: IllegalStateException, naming the id, if the game can't read an item or object this looks up.
	 */
	private void sackHaul(int itemId, int count, int tick)
	{
		if (client.getLocalPlayer() == null)
		{
			// Logged out or loading: there is no one to fly things to.
			return;
		}
		if (!config.enabled() || paused || props == null || !config.sackHaul())
		{
			return;
		}
		Integer mined = xpTick.get(Skill.MINING);
		String name = itemName(itemId);
		if ((mined != null && Math.abs(mined - tick) <= MATCH_TICKS) || !Activity.fromSack(name) || isQuiet())
		{
			return;
		}
		LocalPoint sack = findObjectWithin(2, "sack");
		if (sack == null)
		{
			return;
		}
		LocalPoint at = client.getLocalPlayer().getLocalLocation();
		toss(itemId, name, count, sack.getX(), sack.getY(), 60, at.getX(), at.getY(), HAND_HEIGHT, Particles.Kind.DUST,
			true, tick);
	}

	/**
	 * WHAT: Throws up to three items between you and an object.
	 * FUNCTION: tossCount keeps it to TOSS_SHOWN items per tick, each a moment after the last. A burst and a "+"
	 * or "-" pop play at the far end.
	 * WHY: Shared by the hand-ins and the Motherlode sack, which both move items between you and an object.
	 * PRE: Client thread. toYou is true when the items come to you.
	 * POST: Props, particles and a pop may be added.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void toss(int itemId, String name, int count, double fromX, double fromY, double fromZ,
		double toX, double toY,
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
		double[] from = Spots.of(fromX, fromY, fromZ);
		double[] to = Spots.of(toX, toY, toZ);
		PropPath path = toYou ? Flights.toYou(from, to) : Flights.fromYou(from, to);
		for (int i = 0; i < Math.min(count, TOSS_SHOWN) && tossCount < TOSS_SHOWN; i++, tossCount++)
		{
			flying.used(itemId, name, path, toYou ? Flights.LOOT_SECONDS : Flights.THROW_SECONDS, now
				+ tossCount * TOSS_GAP, plane);
		}
		double bx = toYou ? fromX : toX;
		double by = toYou ? fromY : toY;
		overlay.getParticles().burst(kind, bx, by, 60, 6, config.amount().getScale());
		if (config.itemPops())
		{
			overlay.addPop(new EffectsOverlay.Pop(itemId, (toYou ? "+" : "-") + Math.max(1, count) + " " + name,
				bx, by, plane,
				now));
		}
	}

	/**
	 * WHAT: Plays a hand-in for the panel's button.
	 * FUNCTION: toss() throws one pay-dirt from you to the tile in front, on the client thread.
	 * WHY: So you can see the minigame effect without going to a minigame.
	 * PRE: Any thread; it hops to the client thread. Does nothing when you're not logged in or effects are off.
	 * POST: The effect plays.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void previewDeposit()
	{
		onClientThread("previewDeposit", () ->
		{
			Player player = client.getLocalPlayer();
			if (client.getGameState() != GameState.LOGGED_IN || player == null || props == null || !config.enabled())
			{
				return;
			}
			LocalPoint at = player.getLocalLocation();
			double[] face = facing();
			toss(ItemID.PAYDIRT, "Pay-dirt", 1, at.getX(), at.getY(), HAND_HEIGHT, at.getX() + face[0] * TILE_SIZE,
				at.getY() + face[1] * TILE_SIZE,
				40, Particles.Kind.DUST, false, client.getTickCount());
		});
	}

	/**
	 * WHAT: The pop's text, like "+15 Arrow shaft".
	 * FUNCTION: usedUp is true for Firemaking, Prayer, Construction and courier crates, giving "-"; otherwise "+".
	 * Then the quantity and the name.
	 * WHY: The sign tells you at a glance whether you gained or spent it.
	 * PRE: itemName is the item's name.
	 * POST: Nothing changes.
	 * RETURN: the text
	 * THROWS: Nothing.
	 */
	static String popText(Activity activity, int quantity, String itemName)
	{
		boolean usedUp = activity == Activity.FIREMAKING || activity == Activity.PRAYER
			|| activity == Activity.CONSTRUCTION
			|| (activity == Activity.SAILING && itemName != null && itemName.startsWith("Crate of "));
		return (usedUp ? "-" : "+") + Math.max(1, quantity) + " " + itemName;
	}

	/**
	 * WHAT: Whether any Cooking effect is on.
	 * FUNCTION: True if any of cookSteam, cookedItem or burntSmoke is on.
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
	 * WHAT: The cooking spot near you.
	 * FUNCTION: findObject("range", "fire", "stove", "oven").
	 * WHY: Steam rises from where the food is actually cooking.
	 * PRE: Client thread.
	 * POST: Nothing changes.
	 * RETURN: its location, or null
	 * THROWS: IllegalStateException, naming the id, if the game can't read an item or object this looks up.
	 */
	private LocalPoint findRange()
	{
		return findObject("range", "fire", "stove", "oven");
	}

	/**
	 * WHAT: Cooking: steam, then the food lifts off and comes to you.
	 * FUNCTION: cookSteam plays the steam, and the sizzle at a range. With productionPiles the food piles up.
	 * Otherwise, with cookedItem, showMade() lifts it off and brings it to you.
	 * WHY: Cooking already has the game's own animation; this adds the heat and the result.
	 * PRE: Client thread. range may be null (the spot in front of you is used).
	 * POST: Props and particles are added.
	 * RETURN: Nothing.
	 * THROWS: IllegalStateException, naming the id, if the game can't read an item or object this looks up.
	 */
	private void cook(int itemId, LocalPoint range, LocalPoint at, double fx, double fy, int plane, double now,
		double amount)
	{
		double x = range != null ? range.getX() : at.getX() + fx * IN_FRONT;
		double y = range != null ? range.getY() : at.getY() + fy * IN_FRONT;
		double top = range != null ? 60 : 50;
		if (config.cookSteam())
		{
			effects.cook(x, y, top, range != null, amount);
		}
		targetX = x;
		targetY = y;
		if (config.productionPiles())
		{
			double[] src = Spots.of(x, y, x, y, range != null ? 1 : 0);
			addToPile(Activity.COOKING, itemId, at, Spots.of(x, y, top), STATION_PEAK, src, plane, now);
			return;
		}
		if (!config.cookedItem())
		{
			return;
		}
		showMade(Activity.COOKING, itemId, Spots.of(x, y, top), at, plane, now);
	}

	/**
	 * WHAT: Burnt food: a puff of dark smoke.
	 * FUNCTION: If burntSmoke is on and Activity.isBurnt() says it's burnt, SMOKE puffs off findRange() with a pop.
	 * WHY: Burning gives no XP, so it's caught by the burnt item arriving next to a range rather than through match().
	 * PRE: Client thread. count is how many arrived.
	 * POST: Particles and a pop may be added.
	 * RETURN: Nothing.
	 * THROWS: IllegalStateException, naming the id, if the game can't read an item or object this looks up.
	 */
	private void burnt(int itemId, int count)
	{
		if (!config.enabled() || paused || props == null || !config.burntSmoke())
		{
			return;
		}
		String name = itemName(itemId);
		LocalPoint range = Activity.isBurnt(name) ? findRange() : null;
		if (range == null || isQuiet())
		{
			return;
		}
		WorldView wv = viewOf(client.getLocalPlayer());
		overlay.setView(wv.getId(), wv.getPlane());
		overlay.getParticles().burst(Particles.Kind.SMOKE, range.getX(), range.getY(), 60, 10,
			config.amount().getScale());
		if (popsFor(Activity.COOKING))
		{
			overlay.addPop(new EffectsOverlay.Pop(itemId, "+" + Math.max(1, count) + " " + name, range.getX(),
				range.getY(),
				wv.getPlane(), seconds()));
		}
	}

	/**
	 * WHAT: Firemaking: the log goes on the fire and it flares.
	 * FUNCTION: onYourTile checks whether the fire is under you (a new fire). If so the log is thrown from just in
	 * front, otherwise from you. tossedLog throws it, and fireEmbers adds EMBER, SPARK and an orange GLOW.
	 * WHY: You see each log go into the fire instead of it just leaving your pack.
	 * PRE: Client thread. fire may be null, meaning a new fire on your tile.
	 * POST: Props and particles are added.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void firemake(int logId, LocalPoint fire, LocalPoint at, double fx, double fy, int plane, double now,
		double amount)
	{
		// A new fire lights on your own tile; a brazier or campfire is a tile or two away.
		double x = fire != null ? fire.getX() : at.getX();
		double y = fire != null ? fire.getY() : at.getY();
		boolean onYourTile = Math.hypot(x - at.getX(), y - at.getY()) < TILE_SIZE / 2.0;
		double fromX = onYourTile ? at.getX() + fx * 90 : at.getX();
		double fromY = onYourTile ? at.getY() + fy * 90 : at.getY();
		if (config.tossedLog())
		{
			flyFromYou(Activity.FIREMAKING, logId, Spots.of(fromX, fromY, Flights.PACK_HEIGHT),
				Spots.of(x, y, FIRE_HEIGHT), plane, now);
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
	 * WHAT: Runecraft: runes burst from the altar and stream to you.
	 * FUNCTION: Up to RUNES_SHOWN runes rise out of the altar into a ring that hangs over it, then stream to you
	 * one by one. runeGlints plays the altar's light.
	 * WHY: Crafting runes is magic; a burst of runes from the altar makes even a big batch look the part.
	 * PRE: Client thread. quantity is how many runes arrived; altar may be null.
	 * POST: Props and particles are added.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void runecraft(int runeId, int quantity, LocalPoint altar, double tx, double ty, int plane, double now,
		double amount)
	{
		if (client.getLocalPlayer() == null)
		{
			// Logged out or loading: there is no one to fly things to.
			return;
		}
		double ax = altar != null ? altar.getX() : tx;
		double ay = altar != null ? altar.getY() : ty;
		if (config.runeBurst())
		{
			// Out of the altar into a ring that hangs over it, then one by one into your pack.
			int shown = Math.min(RUNES_SHOWN, Math.max(1, quantity));
			double[] hand = hand(client.getLocalPlayer().getLocalLocation());
			Matter paint = Stuff.matterOf(Activity.RUNECRAFT, itemName(runeId));
			for (int i = 0; i < shown; i++)
			{
				flying.made(runeId, paint, Flights.rune(Spots.of(ax, ay, 0), hand, i, shown),
					Flights.runeSeconds(i), now, plane);
			}
		}
		if (config.runeGlints())
		{
			effects.runes(ax, ay, amount);
		}
		targetX = ax;
		targetY = ay;
	}

	/**
	 * WHAT: Thieving: your loot flies to you.
	 * FUNCTION: lootFlight flies the item from source (or in front of you) to you, and lootGlints adds GLINT and
	 * a gold GLOW.
	 * WHY: Thieving should feel like taking something.
	 * PRE: Client thread. source is who or what you stole from, or null.
	 * POST: Props and particles are added.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void thieve(int itemId, LocalPoint source, LocalPoint at, double tx, double ty, int plane, double now,
		double amount)
	{
		double sx = source != null ? source.getX() : tx;
		double sy = source != null ? source.getY() : ty;
		if (config.lootFlight())
		{
			flyToYou(Activity.THIEVING, itemId, Spots.of(sx, sy, LOOT_HEIGHT), at, plane, now);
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
	 * WHAT: Sailing: deliveries, sorting and salvage.
	 * FUNCTION: Activity.sailing() picks the job. "deliver" flies the crate to the ledger table. "sort" breaks the
	 * salvage open at the salvaging station and flies the find to you. Otherwise salvage comes up from the hook
	 * with seaSpray and goes onto the deck pile.
	 * WHY: Sailing XP comes from very different jobs, so each gets its own effect (see Activity.sailing).
	 * PRE: Client thread. lost holds what left your inventory.
	 * POST: Props and particles are added.
	 * RETURN: Nothing.
	 * THROWS: IllegalStateException, naming the id, if the game can't read an item or object this looks up.
	 */
	private void sail(int itemId, String itemName, List<Integer> lost, LocalPoint at, double fx, double fy,
		int plane, double now,
		double amount)
	{
		String kind = Activity.sailing(itemName, names(lost), itemName != null && itemName.startsWith("Crate of "));
		Particles particles = overlay.getParticles();
		if ("deliver".equals(kind))
		{
			LocalPoint table = findObjectWithin(4, "ledger table");
			double x = table != null ? table.getX() : at.getX() + fx * TILE_SIZE;
			double y = table != null ? table.getY() : at.getY() + fy * TILE_SIZE;
			if (config.cargoFlight())
			{
				flyFromYou(Activity.SAILING, itemId, hand(at), Spots.of(x, y, TABLE_HEIGHT), plane, now);
				particles.burst(Particles.Kind.DUST, x, y, 60, 6, amount);
			}
			targetX = x;
			targetY = y;
			return;
		}
		if ("sort".equals(kind))
		{
			LocalPoint station = findObjectWithin(6, "salvaging station");
			double x = station != null ? station.getX() : at.getX() + fx * TILE_SIZE;
			double y = station != null ? station.getY() : at.getY() + fy * TILE_SIZE;
			if (config.salvageHaul())
			{
				// The salvage breaks open: splinters and dust, and the find pops out to you.
				particles.burst(Particles.Kind.CHIP, x, y, 50, 6, amount);
				particles.burst(Particles.Kind.DUST, x, y, 45, 5, amount);
				flyToYou(Activity.SAILING, itemId, Spots.of(x, y, SORT_HEIGHT), at, plane, now);
			}
			targetX = x;
			targetY = y;
			return;
		}
		// Salvage: up from the hook, dripping, and onto the pile on deck.
		isSeaCatch = onBoat();
		LocalPoint hook = isSeaCatch ? gearInSea("salvaging hook", HOOK_TILES) : null;
		double reach = isSeaCatch ? seaAhead(at, fx, fy) * TILE_SIZE : TILE_SIZE;
		double x = hook != null ? hook.getX() : at.getX() + fx * reach;
		double y = hook != null ? hook.getY() : at.getY() + fy * reach;
		if (config.seaSpray())
		{
			particlesThere().burst(Particles.Kind.DROPLET, x, y, 20, 12, amount);
			particlesThere().single(Particles.Kind.RIPPLE, x, y, 0, 0xDCF0FF, 90, 1.2);
		}
		if (config.salvageHaul())
		{
			double[] src = Spots.of(x, y, x, y, hook != null ? 1 : 0);
			addToPile(Activity.SAILING, itemId, at, Spots.of(x, y, HOOK_HEIGHT), HOOK_PEAK, src, plane, now);
		}
		targetX = x;
		targetY = y;
	}

	/**
	 * WHAT: Herblore: bubbles or leaves, and the potion or herb.
	 * FUNCTION: bubbles bursts BUBBLE for a potion or LEAF for a herb. If showItem is false (a cleaned herb with
	 * Cleaned herbs off) it stops there. Otherwise it piles up with productionPiles, or with herbItem showMade()
	 * shows it off.
	 * WHY: Brewing should look like brewing, and you see what you made.
	 * PRE: Client thread. showItem is false for a cleaned herb while "Cleaned herbs" is off.
	 * POST: Props and particles may be added.
	 * RETURN: Nothing.
	 * THROWS: IllegalStateException, naming the id, if the game can't read an item or object this looks up.
	 */
	private void herblore(int itemId, String itemName, boolean showItem, LocalPoint at, double fx, double fy,
		int plane, double now,
		double amount)
	{
		double x = at.getX() + fx * IN_FRONT;
		double y = at.getY() + fy * IN_FRONT;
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
			addToPile(Activity.HERBLORE, itemId, at, Spots.of(x, y, WORK_HEIGHT), MADE_PEAK, Spots.of(x, y, x,
				y, 0), plane, now);
			return;
		}
		if (config.herbItem())
		{
			showMade(Activity.HERBLORE, itemId, Spots.of(x, y, WORK_HEIGHT), at, plane, now);
		}
		targetX = x;
		targetY = y;
	}

	/**
	 * WHAT: Crafting: glints or dust, and the item.
	 * FUNCTION: craftGlints bursts GLINT if isShiny() or DUST if not. Then it piles up with productionPiles, or
	 * with craftedItem showMade() shows it off.
	 * WHY: Cutting a gem or spinning a bowl had nothing to see beyond the inventory.
	 * PRE: Client thread.
	 * POST: Props and particles may be added.
	 * RETURN: Nothing.
	 * THROWS: IllegalStateException, naming the id, if the game can't read an item or object this looks up.
	 */
	private void craft(int itemId, String itemName, LocalPoint at, double fx, double fy, int plane, double now,
		double amount)
	{
		double x = at.getX() + fx * IN_FRONT;
		double y = at.getY() + fy * IN_FRONT;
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
			addToPile(Activity.CRAFTING, itemId, at, Spots.of(x, y, WORK_HEIGHT), MADE_PEAK, Spots.of(x, y, x,
				y, 0), plane, now);
			return;
		}
		if (config.craftedItem())
		{
			showMade(Activity.CRAFTING, itemId, Spots.of(x, y, WORK_HEIGHT), at, plane, now);
		}
		targetX = x;
		targetY = y;
	}

	/**
	 * WHAT: Whether a Crafting product shines.
	 * FUNCTION: Uncut gems return false. Anything with a word from SHINY_WORDS in its name returns true.
	 * WHY: Shiny things glint; leather and pottery get dust instead.
	 * PRE: itemName may be null.
	 * POST: Nothing changes.
	 * RETURN: true for a shiny product
	 * THROWS: Nothing.
	 */
	static boolean isShiny(String itemName)
	{
		String name = itemName == null ? "" : itemName.toLowerCase(Locale.ROOT);
		if (name.startsWith("uncut "))
		{
			return false;
		}
		for (String word : SHINY_WORDS)
		{
			if (name.contains(word))
			{
				return true;
			}
		}
		return false;
	}

	/** Words that make a Crafting product shine: gems, precious metals, glass and jewellery. */
	private static final String[] SHINY_WORDS = {"opal", "jade", "topaz", "sapphire", "emerald", "ruby", "diamond",
		"dragonstone",
		"onyx", "zenyte", "gold", "silver", "glass", "orb", "ring", "amulet", "necklace", "bracelet", "tiara"};

	/**
	 * WHAT: Prayer: the offering and a soft light.
	 * FUNCTION: ashes checks the name. Bones fly onto the altar, or sink into the ground when buried; ashes give
	 * DUST. prayerLight adds a warm GLOW and MOTE.
	 * WHY: You see each offering go, and Prayer gets a little holy glow.
	 * PRE: Client thread. altar may be null, which means burying or scattering.
	 * POST: Props and particles may be added.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void pray(int itemId, String itemName, LocalPoint altar, LocalPoint at, double fx, double fy,
		int plane, double now,
		double amount)
	{
		boolean ashes = itemName != null && itemName.toLowerCase(Locale.ROOT).endsWith("ashes");
		double x = altar != null ? altar.getX() : at.getX() + fx * 70;
		double y = altar != null ? altar.getY() : at.getY() + fy * 70;
		if (config.offeredBone() && !ashes)
		{
			if (altar != null)
			{
				flyFromYou(Activity.PRAYER, itemId, pack(at), Spots.of(x, y, ALTAR_HEIGHT), plane, now);
			}
			else
			{
				// Into the ground, straight down.
				flying.made(itemId, Stuff.matterOf(Activity.PRAYER, itemName), Flights.drift(Spots.of(x, y,
					GRAVE_HEIGHT), Spots.of(x, y, GRAVE_DEPTH), BURY_SECONDS, 0), BURY_SECONDS, now, plane);
			}
		}
		if (ashes && config.offeredBone())
		{
			overlay.getParticles().burst(Particles.Kind.DUST, x, y, 20, 6, amount);
		}
		if (config.prayerLight())
		{
			overlay.getParticles().single(Particles.Kind.GLOW, x, y, altar != null ? 70 : 20, 0xFFF0B0,
				altar != null ? 120 : 70, 1.0);
			overlay.getParticles().burst(Particles.Kind.MOTE, x, y, altar != null ? 75 : 15,
				altar != null ? 12 : 8, amount);
		}
		targetX = x;
		targetY = y;
	}

	/**
	 * WHAT: Alching: a green flash and a coin shower.
	 * FUNCTION: alchFlash lifts the item (alchedItem(lost)) above you as it vanishes in a green MAGIC burst.
	 * alchCoins throws COINS_SHOWN coins in a ring; they bounce, lie there for a second and come back to you.
	 * WHY: High alching is fast and repetitive; each cast deserves a little payoff.
	 * PRE: Client thread. lost holds the item and the runes that left.
	 * POST: Props and particles may be added.
	 * RETURN: Nothing.
	 * THROWS: IllegalStateException, naming the id, if the game can't read an item or object this looks up.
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
				flying.used(alched, itemName(alched), Flights.drift(Spots.of(x, y, ALCH_LOW), Spots.of(x, y,
					ALCH_HIGH), ALCH_SECONDS, SPELL_TURNS), ALCH_SECONDS, now, plane);
			}
			overlay.getParticles().burst(Particles.Kind.MAGIC, x, y, 140, 16, amount);
			overlay.getParticles().single(Particles.Kind.GLOW, x, y, 140, 0x78FF82, 90, 0.5);
		}
		if (config.alchCoins())
		{
			FlightFeel feel = Stuff.of(Activity.ALCHING, itemName(coinsId)).feel;
			for (int i = 0; i < COINS_SHOWN; i++)
			{
				double angle = i * Math.PI * 2 / COINS_SHOWN + COIN_TURN;
				double reach = COIN_REACH + i % 2 * COIN_REACH_MORE;
				Toss out = new Toss(feel, x, y, COIN_HEIGHT, x + Math.cos(angle) * reach, y + Math.sin(angle) * reach,
					0, COIN_PEAK, i * GameUnits.FULL_TURN / COINS_SHOWN);
				// They bounce where they land, then get swept into your pack.
				double lies = COIN_SECONDS + i * COIN_GAP;
				flying.made(coinsId, Matter.METAL, Flights.pickedUp(out, lies, hand(at)), lies + Flights.TAKE_SECONDS,
					now + COIN_DELAY + i * COIN_SETS_OFF, plane);
			}
			overlay.getParticles().burst(Particles.Kind.GLINT, x, y, 40, 6, amount);
		}
		targetX = x;
		targetY = y;
	}

	/**
	 * WHAT: An item-changing spell: old item out, new item in.
	 * FUNCTION: Activity.spell() names the spell, and its own switch must be on. A burst plays for it: EMBER for
	 * superheat, SHAVING for plank, MOTE for string, GLINT in Activity.gemColor() for enchant. The old item lifts
	 * away and the new one is shown off; a superheated bar arrives hot and cools.
	 * WHY: Each spell should look like what it does.
	 * PRE: Client thread. lost holds what left your inventory.
	 * POST: Props and particles may be added.
	 * RETURN: Nothing.
	 * THROWS: IllegalStateException, naming the id, if the game can't read an item or object this looks up.
	 */
	private void cast(int itemId, String itemName, List<Integer> lost, LocalPoint at, int plane, double now,
		double amount)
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
				p.single(Particles.Kind.GLOW, x, y, 130, Activity.gemColor(itemName + " " + String.join(" ",
					lostNames)), 110, 0.6);
				break;
		}
		// What you cast it on rises and vanishes in the flash.
		int used = alchedItem(lost);
		if (used > 0)
		{
			flying.used(used, itemName(used), Flights.drift(Spots.of(x, y, SPELL_LOW), Spots.of(x, y,
				SPELL_HIGH), SPELL_SECONDS, SPELL_TURNS), SPELL_SECONDS, now, plane);
		}
		// What it became grows in where it was, turns once, then drops into your pack.
		double start = now + CAST_DELAY;
		double[] from = Spots.of(x, y, CAST_HEIGHT);
		if (kind.equals("superheat"))
		{
			flying.hot(itemId, Flights.reveal(from, hand(at)), Flights.REVEAL_SECONDS, start, plane, start
				+ HOT_SECONDS, CAST_COOL_SECONDS);
		}
		else
		{
			showMade(Activity.SPELLCASTING, itemId, from, at, plane, start);
		}
	}

	/**
	 * WHAT: The item a spell was cast on.
	 * FUNCTION: The first lost item whose name doesn't end in " rune".
	 * WHY: Runes leave too when you cast, but it's the item you want to see flash away.
	 * PRE: Client thread.
	 * POST: Nothing changes.
	 * RETURN: the item's id, or -1 when only runes left
	 * THROWS: IllegalStateException, naming the id, if the game can't read an item or object this looks up.
	 */
	private int alchedItem(List<Integer> lost)
	{
		for (int id : lost)
		{
			String name = itemName(id);
			if (name != null && !name.toLowerCase(Locale.ROOT).endsWith(" rune"))
			{
				return id;
			}
		}
		return -1;
	}

	/**
	 * WHAT: Hunter: a puff, and your catch flies to you.
	 * FUNCTION: huntPuffs bursts DUST and LEAF where the catch was, and huntCatch flies it to you.
	 * WHY: You see what you caught come to you.
	 * PRE: Client thread. source is the creature or trap, or null.
	 * POST: Props and particles may be added.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void hunt(int itemId, LocalPoint source, LocalPoint at, double tx, double ty, int plane, double now,
		double amount)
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
			flyToYou(Activity.HUNTER, itemId, Spots.of(sx, sy, TRAP_HEIGHT), at, plane, now);
		}
		targetX = sx;
		targetY = sy;
	}

	/**
	 * WHAT: Construction: the plank flies into place.
	 * FUNCTION: workObject() finds the build spot and edge() its near side. plankFlight throws the plank there, and
	 * buildDust adds DUST, SPARK and CHIP.
	 * WHY: You see the material go into the build.
	 * PRE: Client thread. (tx, ty) is in front of you, used when no build spot is found.
	 * POST: Props and particles may be added.
	 * RETURN: Nothing.
	 * THROWS: IllegalStateException, naming the id, if the game can't read an item or object this looks up.
	 */
	private void build(int plankId, LocalPoint at, double tx, double ty, int plane, double now, double amount)
	{
		// The hotspot you're building on, when there is one in reach.
		GameObject spot = workObject(at, "build", "remove", "repair");
		if (spot != null && spot.getLocalLocation() != null)
		{
			double[] e = edge(spot.getLocalLocation().getX(), spot.getLocalLocation().getY(), Math.max(spot.sizeX(),
				spot.sizeY()),
				at.getX(), at.getY());
			tx = e[0];
			ty = e[1];
		}
		if (config.plankFlight())
		{
			flyFromYou(Activity.CONSTRUCTION, plankId, pack(at), Spots.of(tx, ty, BUILD_HEIGHT), plane, now);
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
	 * WHAT: Agility: dust where you land, and the XP.
	 * FUNCTION: landingDust bursts DUST and a ring at your feet, agilityPops shows agilityText(gained), rollRare()
	 * may add a rare find, and updateStatus() tells the panel.
	 * WHY: Agility gives no item, so the XP drop itself is the sign you cleared an obstacle.
	 * PRE: Client thread. gained is the XP from this obstacle.
	 * POST: Particles and a pop may be added; the panel shows Agility.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void agility(int gained)
	{
		if (!config.enabled() || paused || props == null || isQuiet())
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
		// Agility has no item and no spot to work on, so a rare one plays where you land.
		targetX = at.getX();
		targetY = at.getY();
		isSeaCatch = false;
		sentNow = null;
		RareTier rare = rollRare();
		if (rare != null)
		{
			rareFound(rare, Activity.AGILITY, "Agility", at, wv.getPlane(), now, config.amount().getScale());
		}
		setHint("");
		lastActivity = Activity.AGILITY;
		lastActivityTime = now;
		lastStandPoint = at;
		updateStatus(Activity.AGILITY);
	}

	/** Rolls for a rare find. */
	private RareTier rollRare()
	{
		rareIsPreview = forceRare;
		forceRare = false;
		boolean allKinds = config.moreRareFinds();
		if (rareIsPreview)
		{
			RareTier[] kinds = RareTier.values();
			return allKinds ? kinds[Math.floorMod(rareDemo++, kinds.length)] : RareTier.GOLDEN;
		}
		return !config.rareMoments() ? null
			: RareTier.pick(random.nextDouble(), config.rareChance().getOdds(), allKinds);
	}

	/** Everything around a rare find: its moment, its pop and the log. */
	private void rareFound(RareTier tier, Activity activity, String itemName, LocalPoint at, int plane, double now,
		double amount)
	{
		boolean isHd = config.hdLook();
		double shows = now;
		if (isHd && sentNow != null)
		{
			shows = sentNow.time;
		}
		else if (isHd)
		{
			double[] spot = Spots.of(targetX, targetY, RARE_HEIGHT);
			RareMoments moments = isSeaCatch ? overlay.getSea().moments : overlay.getMoments();
			if (tier == RareTier.CELESTIAL)
			{
				// The star falls first.
				moments.comet(spot);
				shows = now + RareMoments.COMET_SECONDS;
				later.add(new Later(shows, () -> moments.play(tier, spot, amount)));
			}
			else
			{
				moments.play(tier, spot, amount);
			}
		}
		else
		{
			effects.flourishYou(tier, at.getX(), at.getY());
			effectsThere().flourish(tier, targetX, targetY, amount);
		}
		rareTwist(activity, targetX, targetY, at, amount);
		if (config.itemPops())
		{
			String text = tier.getTitle() + "! " + tier.oddsText(config.rareChance().getOdds());
			overlay.addPop(new EffectsOverlay.Pop(-1, text, at.getX(), at.getY(), plane, shows + RARE_POP_DELAY)
				.moment(tier.lightRgb));
		}
		if (rareIsPreview)
		{
			// Only a look at the effect: it mustn't fill the log or the session count.
			rareIsPreview = false;
			return;
		}
		rareCount++;
		List<RareLog.Achievement> unlocked = rareLog.record(activity.skillName(), itemName, tier,
			System.currentTimeMillis());
		if (rareProfile != null)
		{
			configManager.setRSProfileConfiguration(ImmersiveSkillingConfig.CONFIG_GROUP, RARE_LOG_KEY, rareLog.save());
		}
		for (int i = 0; i < unlocked.size(); i++)
		{
			// After the find's own pop has gone.
			overlay.addPop(new EffectsOverlay.Pop(-1, goalText(unlocked.get(i).getTitle()), at.getX(), at.getY(), plane,
				shows + GOAL_POP_DELAY + i * GOAL_POP_GAP));
		}
		refreshPanel();
	}

	/** The particles for where the last item came from: the sea beside your boat, or where you stand. */
	private Particles particlesThere()
	{
		return isSeaCatch ? overlay.getSea().particles : overlay.getParticles();
	}

	/** As particlesThere(), for the skills' own effects. */
	private SkillEffects effectsThere()
	{
		return isSeaCatch ? seaEffects : effects;
	}

	/** What a skill adds to a rare find. */
	private void rareTwist(Activity activity, double x, double y, LocalPoint at, double amount)
	{
		Particles p = particlesThere();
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
				overlay.getParticles().burst(Particles.Kind.GLINT, at.getX(), at.getY(), 90, 16, amount);
				break;
		}
	}

	/**
	 * WHAT: The pop for a newly reached goal.
	 * FUNCTION: "Goal reached: " + title.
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
	 * WHAT: The key the old Normal, Large or Huge pop size was saved under.
	 * FUNCTION: movePopSize() reads it once, then clears it.
	 * WHY: Issue #29 replaced it with a slider. It's no longer a setting, so it's read by this raw key.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	static final String OLD_POP_SIZE_KEY = "popSize";

	/**
	 * WHAT: The key the Pop size slider is saved under.
	 * FUNCTION: movePopSize() writes the moved size here.
	 * WHY: It must match keyName on ImmersiveSkillingConfig.popScale().
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	static final String POP_SCALE_KEY = "popScale";

	/**
	 * WHAT: Loads the rare log when you switch accounts.
	 * FUNCTION: If getRSProfileKey() changed, RareLog.load() reads that account's saved log.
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
			rareLog = RareLog.load(configManager.getRSProfileConfiguration(ImmersiveSkillingConfig.CONFIG_GROUP,
				RARE_LOG_KEY));
			refreshPanel();
		}
	}

	/**
	 * WHAT: The rare log for your account.
	 * FUNCTION: It hands back your account's log of rare moments, for the panel.
	 * WHY: The panel shows totals, goals and the latest finds from it.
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
	 * WHAT: Plays a guaranteed rare moment for the panel's button.
	 * FUNCTION: It sets forceRare, so the next effect is a rare one, then previews your last activity (or Woodcutting
	 * if you have none yet).
	 * WHY: So you can see what a rare moment looks like without waiting for a 1 in 512.
	 * PRE: Any thread.
	 * POST: The preview plays as a rare moment, but it isn't logged or counted.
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
	 * WHAT: Sets this session's rare count back to 0.
	 * FUNCTION: On the client thread, where the count goes up, it zeroes rareCount and refreshes the panel. The saved
	 * log isn't touched.
	 * WHY: The panel's "Reset session" button, for starting a fresh count (issue #22).
	 * PRE: Any thread.
	 * POST: The session count is 0.
	 * RETURN: Nothing.
	 * THROWS: Nothing; errors are caught by onClientThread().
	 */
	void resetRareSession()
	{
		onClientThread("resetRareSession", () ->
		{
			rareCount = 0;
			refreshPanel();
		});
	}

	/**
	 * WHAT: Wipes this account's saved rare log.
	 * FUNCTION: On the client thread it swaps in an empty RareLog, removes the saved copy from your RuneLite profile
	 * with unsetRSProfileConfiguration() if an account is loaded, zeroes the session count and refreshes the panel.
	 * WHY: The panel's "Clear log" button, so a log filled by mistake can be started over (issue #22).
	 * PRE: Any thread; the panel has already asked you to confirm.
	 * POST: The log, its goals and the session count are empty, for this account only.
	 * RETURN: Nothing.
	 * THROWS: Nothing; errors are caught by onClientThread().
	 */
	void clearRareLog()
	{
		onClientThread("clearRareLog", () ->
		{
			rareLog = new RareLog();
			rareCount = 0;
			if (rareProfile != null)
			{
				configManager.unsetRSProfileConfiguration(ImmersiveSkillingConfig.CONFIG_GROUP, RARE_LOG_KEY);
			}
			refreshPanel();
		});
	}

	/**
	 * WHAT: How many rare moments you've had this session.
	 * FUNCTION: It hands back how many rare moments you've had this session.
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
	 * WHAT: The Agility pop's text.
	 * FUNCTION: String.format("%,d", ...) adds commas, like "+1,250 Agility XP".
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
	 * WHAT: Whether a Herblore product is a potion.
	 * FUNCTION: True if the name has "(", "potion", "mix" or "brew".
	 * WHY: Doses in brackets, "potion", "mix" and "brew" all mean liquid.
	 * PRE: itemName may be null.
	 * POST: Nothing changes.
	 * RETURN: true for a potion
	 * THROWS: Nothing.
	 */
	static boolean isPotion(String itemName)
	{
		String name = itemName == null ? "" : itemName.toLowerCase(Locale.ROOT);
		return name.contains("(") || name.contains("potion") || name.contains("mix") || name.contains("brew");
	}

	/**
	 * WHAT: Small effects in between items while you keep working, as a fallback beat.
	 * FUNCTION: Normally swingWatch() plays these in time with your swings. This is the backup for animations that
	 * never loop: if no swing was seen in the last SWING_GRACE_SECONDS, then every FALLBACK_TICKS ticks, while
	 * ambientReady() says you're still at it, ambientBurst() plays one beat.
	 * WHY: Items only arrive every few ticks; without this, the gaps between them felt dead.
	 * PRE: Client thread; called every tick.
	 * POST: Particles may be added.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void ambient(Player player, int tick)
	{
		if (tick % FALLBACK_TICKS != 0 || seconds() - lastSwingTime < SWING_GRACE_SECONDS || !ambientReady(player))
		{
			return;
		}
		ambientBurst(player);
	}

	/**
	 * WHAT: Spots the moment a swing lands, once a frame.
	 * FUNCTION: Skilling animations loop, and each loop is one chop, pickaxe hit or line cast:
	 * 1. it reads your animation and its frame;
	 * 2. if the animation changed (or stopped), it just remembers the new one, since a fresh start isn't a hit yet;
	 * 3. if the frame went backwards, the loop started again, so a swing just landed: when ambientReady() agrees,
	 *    ambientBurst() plays one beat and lastSwingTime is noted, which makes ambient() hold off.
	 * WHY: Chips flying off on the exact swing feel far more real than chips on a fixed beat.
	 * PRE: Client thread, once a frame.
	 * POST: Particles may be added; the swing tracking is updated.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void swingWatch()
	{
		Player player = client.getLocalPlayer();
		if (player == null)
		{
			swingAnimation = NOT_ANIMATING;
			return;
		}
		int animation = player.getAnimation();
		int frame = player.getAnimationFrame();
		boolean looped = animation != NOT_ANIMATING && animation == swingAnimation && frame < swingFrame;
		swingAnimation = animation;
		swingFrame = frame;
		if (looped && ambientReady(player))
		{
			lastSwingTime = seconds();
			ambientBurst(player);
		}
	}

	/**
	 * WHAT: Whether you're still working the same spot, so in-between effects may play.
	 * FUNCTION: All of these must hold:
	 * - there's a last activity, the plugin is on and not paused;
	 * - your last item came within AMBIENT_SECONDS;
	 * - you're animating, within a tile of where you stood for that item, and not in a fight it's quiet for.
	 * WHY: Shared by the swing-timed and the fallback beat, so both stop the moment you walk away or stop.
	 * PRE: Client thread. player isn't null.
	 * POST: Nothing changes.
	 * RETURN: true when an in-between effect may play
	 * THROWS: Nothing.
	 */
	private boolean ambientReady(Player player)
	{
		if (lastActivity == null || paused || !config.enabled() || lastStandPoint == null)
		{
			return false;
		}
		LocalPoint at = player.getLocalLocation();
		return seconds() - lastActivityTime <= AMBIENT_SECONDS && player.getAnimation() != NOT_ANIMATING
			&& at != null && at.distanceTo(lastStandPoint) <= TILE_SIZE && !isQuiet();
	}

	/** Whether each swing of a skill has its own HD effect. */
	private static boolean isSwing(Activity activity)
	{
		return activity == Activity.WOODCUTTING || activity == Activity.FISHING || activity == Activity.MINING
			|| activity == Activity.SMITHING;
	}

	/**
	 * WHAT: One beat of in-between effects for the last activity.
	 * FUNCTION: It plays a small version (AMBIENT_SCALE of the Effect amount) of the last activity's particles:
	 * - Woodcutting: a few CHIP, and a FALLING_LEAF every LEAF_EVERY_BEATS beats;
	 * - Fishing: DROPLET, and a RIPPLE every RIPPLE_EVERY_BEATS beats;
	 * - Mining: SPARK, DUST and STONE;
	 * - Firemaking and Smelting: EMBER; Smithing: SPARK; Fletching: SHAVING at your hands.
	 * Each only plays when its own switch is on. In the HD look the first three and Smithing play SkillEffects.swing().
	 * WHY: Kept apart so the swing-timed and fallback beats play exactly the same thing.
	 * PRE: Client thread. player isn't null.
	 * POST: Particles may be added; the beat count goes up.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void ambientBurst(Player player)
	{
		beats++;
		double amount = config.amount().getScale() * AMBIENT_SCALE;
		if (config.hdLook() && isSwing(lastActivity))
		{
			LocalPoint you = player.getLocalLocation();
			// An item that just came has its own, bigger one.
			if (seconds() - lastActivityTime >= SAME_HIT_SECONDS && effectsOn(lastActivity))
			{
				effectsThere().swing(lastActivity, targetX, targetY, Math.atan2(you.getY() - targetY,
					you.getX() - targetX), oreRgb, beats);
			}
			return;
		}
		Particles particles = particlesThere();
		switch (lastActivity)
		{
			case WOODCUTTING:
				if (config.woodChips())
				{
					particles.burst(Particles.Kind.CHIP, targetX, targetY, 70, 5, amount);
					if (beats % LEAF_EVERY_BEATS == 0)
					{
						particles.burst(Particles.Kind.FALLING_LEAF, targetX, targetY, 230, 1, 1);
					}
				}
				break;
			case FISHING:
				if (config.splashes())
				{
					particles.burst(Particles.Kind.DROPLET, targetX, targetY, 0, 4, amount);
					if (beats % RIPPLE_EVERY_BEATS == 0)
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

	// ---- Shooting Stars and Forestry --------------------------------------------------------

	/**
	 * WHAT: Catches two moments when a new object appears: a star shrinking, and a Forestry sapling being saved.
	 * FUNCTION: The game shows both by swapping one object for another, so this runs every time an object appears:
	 * 1. If the new object has no location, there's nothing to do.
	 * 2. If it's a star, it only counts if it's "our" star: we mined a star recently (within STAR_MEMORY_TICKS) and
	 *    the new one sits in the same spot. Then:
	 *    - the pending crumble is cancelled, because the star was swapped rather than mined out;
	 *    - if the new star is smaller (Workplaces.isShrink), the shrink effect plays, if starShrink is on;
	 *    - the new star becomes the one we remember, and the in-between sparkle switches to the new size.
	 * 3. If it's a saved sapling within BLOOM_REACH of you, the bloom plays, if effects and forestryMoments are on.
	 * Called from onGameObjectSpawned().
	 * WHY: Neither moment comes with an item or XP of its own, so watching objects appear is the only way to see them.
	 * PRE: Client thread. object is not null.
	 * POST: The remembered star may change; particles may be added.
	 * RETURN: Nothing.
	 * THROWS: IllegalStateException, naming the id, if the game can't read an item or object this looks up.
	 */
	private void workplaceSpawned(GameObject object, int tick)
	{
		LocalPoint p = object.getLocalLocation();
		if (p == null)
		{
			return;
		}
		int id = object.getId();
		if (Workplaces.isStar(id))
		{
			boolean ours = starId != NO_STAR && tick - starTick <= STAR_MEMORY_TICKS
				&& sameSpot(p.getX(), p.getY(), starX, starY);
			if (!ours)
			{
				return;
			}
			// Swapped for another star, so it didn't crumble.
			starGone = null;
			if (Workplaces.isShrink(starId, id) && effectsOn() && config.starShrink())
			{
				useView();
				workplace.starShrink(starX, starY, STAR_TILES, Workplaces.starTier(id),
					config.amount().getScale());
			}
			starId = id;
			starTick = tick;
			if (ambientKind == WorkplaceEffects.Ambient.STAR)
			{
				ambientTier = Workplaces.starTier(id);
			}
			return;
		}
		if (Workplaces.forestryObject(id) == Workplaces.Forestry.SAVED_SAPLING
			&& effectsOn() && config.forestryMoments() && near(p, BLOOM_REACH))
		{
			useView();
			workplace.saplingSaved(p.getX(), p.getY(), sizeOf(id), config.amount().getScale());
		}
	}

	/**
	 * WHAT: Notices when the star you were mining disappears.
	 * FUNCTION: It only cares about one object: the exact star you mined (same id as starId), recently (within
	 * STAR_MEMORY_TICKS), in the same spot. When that star vanishes, it writes down where and when in starGone. It does
	 * NOT play the crumble yet; starCheck() makes that call on the next tick.
	 * WHY: When a star shrinks, the game removes the old star and adds a smaller one, and those two can arrive in
	 * either order. If the crumble played straight away, every shrink would look like the end of the star. Waiting
	 * STAR_SETTLE_TICKS gives the smaller star time to show up and cancel it.
	 * PRE: Client thread.
	 * POST: starGone may be set.
	 * RETURN: Nothing.
	 * THROWS: Nothing; anything unexpected is caught and logged by safely().
	 */
	@Subscribe
	public void onGameObjectDespawned(GameObjectDespawned event)
	{
		safely("onGameObjectDespawned", () ->
		{
			GameObject object = event.getGameObject();
			int tick = client.getTickCount();
			if (starId == NO_STAR || tick - starTick > STAR_MEMORY_TICKS || object == null
				|| object.getId() != starId || object.getLocalLocation() == null)
			{
				return;
			}
			LocalPoint p = object.getLocalLocation();
			if (sameSpot(p.getX(), p.getY(), starX, starY))
			{
				starGone = new double[]{p.getX(), p.getY()};
				starGoneTick = tick;
			}
		});
	}

	/**
	 * WHAT: Plays the big crumble once a star has really been mined out.
	 * FUNCTION: Called every tick, but it returns straight away unless a star just disappeared. When one did:
	 * 1. It waits until STAR_SETTLE_TICKS have passed (no smaller star replaced it in that time).
	 * 2. It forgets the star, and stops the star's in-between sparkle.
	 * 3. If you're still within BLOOM_REACH of where it was and starCrumble is on, the crumble plays there.
	 * WHY: The crumble must never play when the star only shrank, and a star crumbling across the map after you walked
	 * off isn't yours to see.
	 * PRE: Client thread; called every tick.
	 * POST: starGone and starId may be cleared; particles may be added.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void starCheck(int tick)
	{
		double[] gone = starGone;
		if (gone == null || tick - starGoneTick < STAR_SETTLE_TICKS)
		{
			return;
		}
		starGone = null;
		starId = NO_STAR;
		if (ambientKind == WorkplaceEffects.Ambient.STAR)
		{
			ambientKind = null;
		}
		// A star crumbling across the map after you walked off isn't yours to see.
		if (effectsOn() && config.starCrumble() && withinTiles(gone[0], gone[1], BLOOM_REACH))
		{
			useView();
			workplace.starCrumble(gone[0], gone[1], STAR_TILES, config.amount().getScale());
		}
	}

	/**
	 * WHAT: Notices a Tangled Entling being fully pruned.
	 * FUNCTION: The game calls this whenever a creature changes into a different form. It checks:
	 * 1. Forestry moments are switched on, and the creature and its old form are both known.
	 * 2. The old form was an untidy entling and the new form is a pruned one.
	 * 3. It's within FORESTRY_REACH of you, so it's one you were working on. If all of that is true, the "happy
	 *    entling" effect plays on it.
	 * WHY: The entling turns into its pruned form when it's satisfied with its haircut, and that change is the moment
	 * to celebrate. There's no item or XP for it.
	 * PRE: Client thread.
	 * POST: Particles may be added.
	 * RETURN: Nothing.
	 * THROWS: Nothing; anything unexpected is caught and logged by safely().
	 */
	@Subscribe
	public void onNpcChanged(NpcChanged event)
	{
		safely("onNpcChanged", () ->
		{
			NPC npc = event.getNpc();
			if (npc == null || event.getOld() == null || npc.getLocalLocation() == null || !effectsOn()
				|| !config.forestryMoments())
			{
				return;
			}
			boolean pruned = Workplaces.forestryNpc(event.getOld().getId()) == Workplaces.Forestry.ENTLING
				&& Workplaces.forestryNpc(npc.getId()) == Workplaces.Forestry.PRUNED_ENTLING;
			if (pruned && near(npc.getLocalLocation(), FORESTRY_REACH))
			{
				useView();
				workplace.entlingPruned(npc.getLocalLocation().getX(), npc.getLocalLocation().getY(),
					config.amount().getScale());
			}
		});
	}

	/**
	 * WHAT: The starting point for star, minigame-rock and Forestry effects whenever you gain XP.
	 * FUNCTION: It's called on every XP drop and hands the work to the right helpers:
	 * 1. If you're not in the world, it stops.
	 * 2. For Mining XP:
	 *    - starXp() plays the star sparkle if you're mining a star.
	 *    - heavyRockXp() plays the Volcanic Mine or Zalcano rock effect. If one of those gave the XP, this Mining XP is
	 *      marked as "already shown", so a coal bag or similar can't replay your last ore on top of it.
	 * 3. For any skill, forestryXp() checks whether a Forestry event gave the XP. If it did, that XP is also marked as
	 *    already shown, so a log basket doesn't replay a log at the same time.
	 * WHY: Stars and most Forestry events give XP with no item at all, so the XP itself is the only clue that
	 * you did something.
	 * PRE: Client thread; xpTick already holds this drop.
	 * POST: Particles may be added and matchedXp may be set.
	 * RETURN: Nothing.
	 * THROWS: IllegalStateException, naming the id, if the game can't read an item or object this looks up.
	 */
	private void workplaceXp(Skill skill)
	{
		if (client.getLocalPlayer() == null || client.getLocalPlayer().getLocalLocation() == null)
		{
			return;
		}
		if (skill == Skill.MINING)
		{
			starXp();
			if (heavyRockXp())
			{
				// The boulder or a Zalcano rock gave it; a bag mustn't replay your last ore or fragment.
				markMatched(Skill.MINING, client.getTickCount());
			}
		}
		if (forestryXp(skill))
		{
			// The event's effect played, so a basket or bag mustn't also replay a log here.
			Integer xp = xpTick.get(skill);
			if (xp != null)
			{
				matchedXp.put(skill, xp);
			}
		}
	}

	/**
	 * WHAT: Handles Mining XP when you're mining a crashed star.
	 * FUNCTION: In order:
	 * 1. It looks for a star within STAR_REACH of you. No star means this XP was from something else, so it stops.
	 * 2. It remembers that star: its id, its middle and the tick. The shrink and crumble checks use this later.
	 * 3. It works out the side of the star facing you (edge()), so the effects play where your pick actually hits.
	 * 4. It tells the in-between effect to keep sparkling there.
	 * 5. With starSparkle on, it plays the sparkle, sized to the star.
	 * WHY: The stardust item is already handled like any other ore. This adds the star's own sparkle on top, and keeps
	 * track of which star you're mining so the shrink and crumble play on the right one.
	 * PRE: Client thread; you are logged in.
	 * POST: The remembered star may change; particles may be added.
	 * RETURN: Nothing.
	 * THROWS: IllegalStateException, naming the id, if the game can't read an item or object this looks up.
	 */
	private void starXp()
	{
		GameObject star = findObjectById(STAR_REACH, Workplaces::isStar);
		if (star == null || star.getLocalLocation() == null)
		{
			return;
		}
		starId = star.getId();
		starX = star.getLocalLocation().getX();
		starY = star.getLocalLocation().getY();
		starTick = client.getTickCount();
		int tier = Workplaces.starTier(starId);
		LocalPoint at = client.getLocalPlayer().getLocalLocation();
		double[] face = edge(starX, starY, STAR_TILES, at.getX(), at.getY());
		rememberAmbient(WorkplaceEffects.Ambient.STAR, face[0], face[1], tier);
		if (effectsOn() && config.starSparkle())
		{
			useView();
			workplace.starSparkle(face[0], face[1], tier, config.amount().getScale());
		}
	}

	/**
	 * WHAT: Decides whether this XP came from a Forestry event, and if so plays that event's effect.
	 * FUNCTION: Forestry events give XP with no item, so the only clue is what you're standing at. It tries three
	 * places, in order, and stops at the first that fits:
	 * 1. The creature you're interacting with. If it's a Forestry creature, and this XP is the skill it gives (see
	 *    forestrySkill(): an entling or bush gives Woodcutting, a hive Construction, a fox trap Hunter), it plays.
	 * 2. Rising roots, for Woodcutting XP only. It checks the thing you're facing that has a "Chop" option. If you
	 *    aren't facing a tree, it looks for roots right next to you (within ROOTS_REACH). Roots also start their
	 *    gentle in-between glow, through rememberAmbient().
	 * 3. A ritual circle on your own tile, for Woodcutting XP only.
	 * Recognising the event and showing it are separate: the event is still recognised with forestryEvents off, it
	 * just doesn't play. That matters, because recognising it is what stops the log basket replaying a log.
	 * Called from workplaceXp(), which onStatChanged() runs for every XP drop.
	 * WHY: Without this, these events either showed nothing, or the log basket replayed your last log as if you'd
	 * chopped an ordinary tree.
	 * PRE: Client thread; you are logged in.
	 * POST: Particles may be added; the roots' ambient glow may be remembered.
	 * RETURN: true when a Forestry event gave the XP, so the caller marks that XP as already shown
	 * THROWS: IllegalStateException, naming the id, if the game can't read an item or object this looks up.
	 */
	private boolean forestryXp(Skill skill)
	{
		Player player = client.getLocalPlayer();
		Actor target = player.getInteracting();
		if (target instanceof NPC && target.getLocalLocation() != null)
		{
			Workplaces.Forestry event = Workplaces.forestryNpc(((NPC) target).getId());
			if (event != null && forestrySkill(event) == skill)
			{
				showForestry(event, target.getLocalLocation(), 1);
				return true;
			}
		}
		if (skill != Skill.WOODCUTTING)
		{
			return false;
		}
		LocalPoint at = player.getLocalLocation();
		GameObject faced = workObject(at, "chop");
		Workplaces.Forestry roots = faced == null ? null : forestryOf(faced);
		if (faced == null)
		{
			// Facing no tree: roots right beside you are what you're chopping.
			GameObject near = findObjectById(ROOTS_REACH, id -> isRoots(Workplaces.forestryObject(id)));
			faced = near;
			roots = near == null ? null : forestryOf(near);
		}
		if (isRoots(roots) && faced.getLocalLocation() != null)
		{
			LocalPoint r = faced.getLocalLocation();
			rememberAmbient(roots == Workplaces.Forestry.GLOWING_ROOTS ? WorkplaceEffects.Ambient.GLOWING_ROOTS
				: WorkplaceEffects.Ambient.ROOTS, r.getX(), r.getY(), Workplaces.SMALLEST_STAR);
			showForestry(roots, r, 1);
			return true;
		}
		NPC circle = findNpcById(ON_YOUR_TILE,
			id -> Workplaces.forestryNpc(id) == Workplaces.Forestry.RITUAL);
		if (circle != null)
		{
			showForestry(Workplaces.Forestry.RITUAL, at, 1);
			return true;
		}
		return false;
	}

	/**
	 * WHAT: Plays one Forestry event's effect, if Forestry events are switched on.
	 * FUNCTION: In order:
	 * 1. It checks effectsOn() and the forestryEvents setting. If either is off, it does nothing.
	 * 2. useView() points the drawing at the world you're in (the mainland, or your boat).
	 * 3. playForestry() plays the effect at that spot in Forestry green. Called from forestryXp() only.
	 * WHY: Every XP-driven Forestry effect goes through this one switch, so turning the setting off really turns
	 * them all off.
	 * PRE: Client thread. at is not null. size is 1 or more.
	 * POST: Particles may be added.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void showForestry(Workplaces.Forestry event, LocalPoint at, int size)
	{
		if (effectsOn() && config.forestryEvents())
		{
			useView();
			playForestry(event, at.getX(), at.getY(), size, WorkplaceEffects.ANIMA_GREEN);
		}
	}

	/**
	 * WHAT: Which skill's XP you get for working on a Forestry creature.
	 * FUNCTION: A simple lookup:
	 * - Entlings and Flowering bushes give Woodcutting.
	 * - Unfinished beehives give Construction.
	 * - Fox traps give Hunter.
	 * - Everything else, or null, gives null, meaning "this event isn't spotted by XP from a creature".
	 * Used by forestryXp() as the proof step.
	 * WHY: Only XP of the right skill proves you worked on that creature. Chopping a normal tree beside a bush also
	 * gives Woodcutting XP, but your target isn't the bush then, so no pollen should play. Package-private so a test
	 * can check the table.
	 * PRE: None; event may be null.
	 * POST: Nothing changes.
	 * RETURN: the skill, or null
	 * THROWS: Nothing.
	 */
	static Skill forestrySkill(Workplaces.Forestry event)
	{
		if (event == null)
		{
			return null;
		}
		switch (event)
		{
			case ENTLING:
			case FLOWERING:
				return Skill.WOODCUTTING;
			case BEEHIVE:
				return Skill.CONSTRUCTION;
			case FOX_TRAP:
				return Skill.HUNTER;
			default:
				return null;
		}
	}

	/**
	 * WHAT: Whether a Forestry event is one of the two kinds of Rising roots.
	 * FUNCTION: Yes for ROOTS and GLOWING_ROOTS; no for anything else, including null.
	 * Used by forestryXp() and previewForestry().
	 * WHY: Both kinds are found and chopped the same way; only their glow differs, so most code treats them as one.
	 * PRE: None; event may be null.
	 * POST: Nothing changes.
	 * RETURN: true for either kind of roots
	 * THROWS: Nothing.
	 */
	static boolean isRoots(Workplaces.Forestry event)
	{
		return event == Workplaces.Forestry.ROOTS || event == Workplaces.Forestry.GLOWING_ROOTS;
	}

	/**
	 * WHAT: Plays the right effect for any Forestry event, at a spot.
	 * FUNCTION: It reads the Effect amount once, then picks the WorkplaceEffects method by event:
	 * - ROOTS and GLOWING_ROOTS: roots(), the chopping effect, with extra glow for the glowing kind.
	 * - ENTLING: entlingSnip(). PRUNED_ENTLING: entlingPruned(), the happy burst.
	 * - FLOWERING: pollen(). BEEHIVE: beehive(). FOX_TRAP: foxTrap(). RITUAL: ritual(), the green ring.
	 * - SAPLING: saplingFed(), the feeding puff. SAVED_SAPLING: saplingSaved(), the bloom, sized by size.
	 * - RAINBOW: rainbow(), the rainbow glints.
	 * - Anything else (the leprechaun, the Freaky Forester, a mulch pile, a nest): handIn(), a sparkle in rgb.
	 * This is the one place that maps an event to its look. It's called from three places, so they always match:
	 * showForestry() for XP, forestryHandIn() for hand-ins, and previewForestry() for the panel's button.
	 * WHY: One map from event to effect means a new event needs adding in one switch, not three.
	 * PRE: Client thread; useView() has been called. size is 1 or more. rgb is 0xRRGGBB.
	 * POST: Particles are added.
	 * RETURN: Nothing.
	 * THROWS: NullPointerException if event is null; IllegalArgumentException if size is below 1.
	 */
	private void playForestry(Workplaces.Forestry event, double x, double y, int size, int rgb)
	{
		double amount = config.amount().getScale();
		switch (Checks.notNull(event, "event"))
		{
			case ROOTS:
			case GLOWING_ROOTS:
				workplace.roots(x, y, event == Workplaces.Forestry.GLOWING_ROOTS, amount);
				break;
			case ENTLING:
				workplace.entlingSnip(x, y, amount);
				break;
			case PRUNED_ENTLING:
				workplace.entlingPruned(x, y, amount);
				break;
			case FLOWERING:
				workplace.pollen(x, y, amount);
				break;
			case BEEHIVE:
				workplace.beehive(x, y, amount);
				break;
			case FOX_TRAP:
				workplace.foxTrap(x, y, amount);
				break;
			case RITUAL:
				workplace.ritual(x, y, amount);
				break;
			case SAPLING:
				workplace.saplingFed(x, y, amount);
				break;
			case SAVED_SAPLING:
				workplace.saplingSaved(x, y, size, amount);
				break;
			case RAINBOW:
				workplace.rainbow(x, y, amount);
				break;
			default:
				workplace.handIn(x, y, rgb, amount);
				break;
		}
	}

	/**
	 * WHAT: Flies a Forestry reward that just arrived in your pack to you, from where it came from.
	 * FUNCTION: Rewards are anima-infused bark, mulch, pollen and pheasant eggs
	 * (Workplaces.isForestryReward). In order:
	 * 1. If you also got Woodcutting XP within MATCH_TICKS (one tick either side), that XP drop is marked as already
	 *    shown in matchedXp. Otherwise the log basket would think nothing showed it, and replay a log.
	 * 2. If effects or forestryRewards are off, or you're not in the world, it stops there.
	 * 3. It finds where the item came from (Workplaces.sourcesOf: bark from roots, mulch from a mulch pile, pollen from
	 *    a bush, an egg from a nest) within FORESTRY_REACH. If none is found, it uses the tile in front of you.
	 * 4. toss() flies the item from there to your hands, with a glint and a "+N" pop.
	 * 5. rewardMotes() leaves a short trail of light in the reward's colour at the source. Called from
	 *    onItemContainerChanged() when one of these items goes up in count.
	 * WHY: Without this, bark would land on a log pile beside the roots, and mulch, pollen and eggs would show
	 * nothing at all.
	 * PRE: Client thread. count is how many arrived.
	 * POST: matchedXp may be set; props, particles and a pop may be added.
	 * RETURN: Nothing.
	 * THROWS: IllegalStateException, naming the id, if the game can't read an item or object this looks up.
	 */
	private void forestryReward(int itemId, int count, int tick)
	{
		Integer wc = xpTick.get(Skill.WOODCUTTING);
		if (wc != null && Math.abs(wc - tick) <= MATCH_TICKS)
		{
			matchedXp.put(Skill.WOODCUTTING, wc);
		}
		Player player = client.getLocalPlayer();
		if (!effectsOn() || !config.forestryRewards() || player == null || player.getLocalLocation() == null)
		{
			return;
		}
		LocalPoint at = player.getLocalLocation();
		LocalPoint from = forestryNear(FORESTRY_REACH, Workplaces.sourcesOf(itemId));
		double[] face = facing();
		double fromX = from != null ? from.getX() : at.getX() + face[0] * TILE_SIZE;
		double fromY = from != null ? from.getY() : at.getY() + face[1] * TILE_SIZE;
		String name = itemName(itemId);
		toss(itemId, name, count, fromX, fromY, WorkplaceEffects.ROOT_HEIGHT, at.getX(), at.getY(),
			HAND_HEIGHT, Particles.Kind.GLINT, true, tick);
		workplace.rewardMotes(fromX, fromY, WorkplaceEffects.colourOf(itemId), config.amount().getScale());
	}

	/**
	 * WHAT: Spots you handing in a Forestry item: mulch to a sapling, pollen to a bush, or an egg to the Forester.
	 * FUNCTION: A hand-in gives nothing back, so it's spotted by what left your pack and what's beside you. In order:
	 * 1. Workplaces.targetOf() says where this item goes (mulch to a SAPLING, pollen to a FLOWERING bush, an egg to
	 *    the FORESTER). An item that goes nowhere isn't a hand-in.
	 * 2. That target must be within FORESTRY_REACH. If it isn't, you probably just dropped the item.
	 * 3. It's a hand-in, so depositTick is set to this tick. depositTick means "items just went into something", and it
	 *    stops the log basket from inventing a log for the XP that arrives with the hand-in.
	 * 4. With forestryRewards on, toss() flies the item from your hands to the target, and playForestry() plays the
	 *    target's own effect in the item's colour.
	 * Called from onItemContainerChanged() for each item that went down, after upgraded() has ruled out a mulch
	 * or pollen upgrade.
	 * WHY: None of these give an item back, so without this they showed nothing at all.
	 * PRE: Client thread. count is how many left your pack.
	 * POST: depositTick may be set; props, particles and a pop may be added.
	 * RETURN: true when it was a Forestry hand-in, so the caller marks the item as handled
	 * THROWS: IllegalStateException, naming the id, if the game can't read an item or object this looks up.
	 */
	private boolean forestryHandIn(int itemId, int count, int tick)
	{
		Workplaces.Forestry target = Workplaces.targetOf(itemId);
		Player player = client.getLocalPlayer();
		if (target == null || player == null || player.getLocalLocation() == null)
		{
			return false;
		}
		LocalPoint into = forestryNear(FORESTRY_REACH, target);
		if (into == null)
		{
			return false;
		}
		depositTick = tick;
		if (effectsOn() && config.forestryRewards())
		{
			LocalPoint at = player.getLocalLocation();
			toss(itemId, itemName(itemId), count, at.getX(), at.getY(), HAND_HEIGHT,
				into.getX(), into.getY(), WorkplaceEffects.BUSH_HEIGHT, Particles.Kind.GLINT, false, tick);
			playForestry(target, into.getX(), into.getY(), 1, WorkplaceEffects.colourOf(itemId));
		}
		return true;
	}

	/**
	 * WHAT: Spots logs going to the Woodcutting Leprechaun or into an unfinished beehive.
	 * FUNCTION: In order:
	 * 1. You must be interacting with a creature, and it must be the leprechaun or a beehive.
	 * 2. The item's name must contain "logs".
	 * 3. If both are true, depositTick is set, so nothing else (like a fire or the log basket) claims these logs.
	 * 4. With forestryRewards on, the logs fly from you to it, and handIn() sparkles where they land: gold for the
	 *    leprechaun, amber for a hive.
	 * Called from onItemContainerChanged(), only when nothing arrived in your pack that tick.
	 * WHY: The leprechaun banks your logs and the hive takes them for Construction XP. Neither gives anything back, so
	 * without this the logs simply vanished.
	 * PRE: Client thread. count is how many left your pack.
	 * POST: depositTick may be set; props, particles and a pop may be added.
	 * RETURN: true when it was one of these hand-ins
	 * THROWS: IllegalStateException, naming the id, if the game can't read an item or object this looks up.
	 */
	private boolean forestryLogs(int itemId, int count, int tick)
	{
		Player player = client.getLocalPlayer();
		Actor target = player == null ? null : player.getInteracting();
		if (!(target instanceof NPC) || target.getLocalLocation() == null
			|| player.getLocalLocation() == null)
		{
			return false;
		}
		Workplaces.Forestry event = Workplaces.forestryNpc(((NPC) target).getId());
		String name = itemName(itemId);
		boolean logs = name != null && name.toLowerCase(Locale.ROOT).contains("logs");
		if ((event != Workplaces.Forestry.LEPRECHAUN && event != Workplaces.Forestry.BEEHIVE) || !logs)
		{
			return false;
		}
		depositTick = tick;
		if (effectsOn() && config.forestryRewards())
		{
			LocalPoint at = player.getLocalLocation();
			LocalPoint to = target.getLocalLocation();
			toss(itemId, name, count, at.getX(), at.getY(), HAND_HEIGHT, to.getX(), to.getY(),
				WorkplaceEffects.HIVE_HEIGHT, Particles.Kind.GLINT, false, tick);
			workplace.handIn(to.getX(), to.getY(),
				event == Workplaces.Forestry.LEPRECHAUN ? WorkplaceEffects.STAR_GOLD : WorkplaceEffects.BEE_AMBER,
				config.amount().getScale());
		}
		return true;
	}

	/**
	 * WHAT: Whether an item that left your pack was only swapped for its next stage, not handed in.
	 * FUNCTION: It looks through your pack after the change. If any item went UP in count and is the same kind of
	 * reward as the one that left (Workplaces.sameReward: both mulch, or both pollen), it was an upgrade.
	 * Example: adding an ingredient to stage 1 mulch takes one stage 1 mulch away and gives one stage 2 mulch back.
	 * Called from onItemContainerChanged() just before forestryHandIn().
	 * WHY: Without this check, upgrading mulch looks exactly like feeding the sapling.
	 * PRE: before and now are your pack's item counts, by item id, before and after the change.
	 * POST: Nothing changes.
	 * RETURN: true when it was an upgrade, not a hand-in
	 * THROWS: Nothing.
	 */
	private static boolean upgraded(int itemId, Map<Integer, Integer> before, Map<Integer, Integer> now)
	{
		for (Map.Entry<Integer, Integer> e : now.entrySet())
		{
			if (e.getValue() > before.getOrDefault(e.getKey(), 0)
				&& Workplaces.sameReward(itemId, e.getKey()))
			{
				return true;
			}
		}
		return false;
	}

	/**
	 * WHAT: Shimmers once when you step onto the end of the leprechaun's rainbow.
	 * FUNCTION: Called from onGameTick(), every tick. In order:
	 * 1. If effects or forestryMoments are off, it skips the check and forgets whether you were on the rainbow, so it
	 *    costs nothing when off and starts fresh when switched back on.
	 * 2. Otherwise it looks for the rainbow on your own tile.
	 * 3. If it's there now but wasn't last tick, you just stepped on, so rainbow() plays.
	 * 4. It saves the answer in onRainbow for next tick, so the shimmer plays once per step, not every tick
	 *    you stand there.
	 * WHY: Standing on the rainbow boosts your rewards, so you should be able to see that you're on it.
	 * PRE: Client thread. player is you, and is in the world.
	 * POST: onRainbow is updated; particles may be added.
	 * RETURN: Nothing.
	 * THROWS: IllegalStateException, naming the id, if the game can't read an item or object this looks up.
	 */
	private void rainbowCheck(Player player)
	{
		if (!effectsOn() || !config.forestryMoments())
		{
			// Switched off: skip the tile scan entirely, and forget the step so turning it back on starts fresh.
			onRainbow = false;
			return;
		}
		boolean on = findObjectById(ON_YOUR_TILE,
			id -> Workplaces.forestryObject(id) == Workplaces.Forestry.RAINBOW) != null;
		if (on && !onRainbow)
		{
			useView();
			workplace.rainbow(player.getLocalLocation().getX(), player.getLocalLocation().getY(),
				config.amount().getScale());
		}
		onRainbow = on;
	}

	/**
	 * WHAT: Finds the nearest of some Forestry events around you.
	 * FUNCTION: It goes through the events in the order given, and for each one searches the right way:
	 * - creatures (Workplaces.isCreature) with findNpcById();
	 * - scenery with findObjectById().
	 * It returns the location of the first one it finds within reach, so earlier events in the list win.
	 * Called from forestryReward() (where did this come from?) and forestryHandIn() (where is this going?).
	 * WHY: Rewards fly from the event they came from, and hand-ins fly to the event they go to, so the plugin has to
	 * know where that event is standing.
	 * PRE: Client thread. reach is 0 or more. events and each event are not null.
	 * POST: Nothing changes.
	 * RETURN: the event's location, or null when none is in reach
	 * THROWS: IllegalArgumentException if reach is below 0; NullPointerException if an event is null;
	 * IllegalStateException, naming the id, if the game can't read an item or object this looks up.
	 */
	private LocalPoint forestryNear(int reach, Workplaces.Forestry... events)
	{
		for (Workplaces.Forestry event : events)
		{
			if (Workplaces.isCreature(event))
			{
				NPC npc = findNpcById(reach, id -> Workplaces.forestryNpc(id) == event);
				if (npc != null && npc.getLocalLocation() != null)
				{
					return npc.getLocalLocation();
				}
			}
			else
			{
				GameObject object = findObjectById(reach, id -> Workplaces.forestryObject(id) == event);
				if (object != null && object.getLocalLocation() != null)
				{
					return object.getLocalLocation();
				}
			}
		}
		return null;
	}

	/**
	 * WHAT: Which Forestry event an object belongs to, even if it's in a different form right now.
	 * FUNCTION: In order:
	 * 1. It checks the object's own id with Workplaces.forestryObject().
	 * 2. If that isn't a Forestry object, it asks currentForm() what the object is showing as right now (the game calls
	 *    this its "impostor"), and checks that id instead.
	 * Called from forestryXp() when looking for roots.
	 * WHY: Some Forestry objects change form while staying the same object, so the first id alone can miss them.
	 * PRE: Client thread. object is not null.
	 * POST: Nothing changes.
	 * RETURN: the event, or null when the object isn't part of Forestry
	 * THROWS: IllegalStateException, naming the object id, if the game can't read its definition.
	 */
	private Workplaces.Forestry forestryOf(GameObject object)
	{
		Workplaces.Forestry event = Workplaces.forestryObject(object.getId());
		if (event != null)
		{
			return event;
		}
		ObjectComposition now = currentForm(object.getId());
		return now == null ? null : Workplaces.forestryObject(now.getId());
	}

	/**
	 * WHAT: Asks the game what an object is showing as right now, for objects that change form.
	 * FUNCTION: In order:
	 * 1. It looks up the object's definition.
	 * 2. If the object has other forms (its "impostor ids"), it asks which one it's showing right now.
	 * 3. Otherwise there's nothing else it could be, so the answer is null.
	 * WHY: Mixology machines, some Forestry objects and other scenery swap forms while staying the same object.
	 * Checking the current form catches them. Called from forestryOf(), machineOf() and findObjectById().
	 * PRE: Client thread.
	 * POST: Nothing changes.
	 * RETURN: the current form, or null when the object has only one form (or no definition)
	 * THROWS: IllegalStateException, naming the object id, if the game can't read its definition.
	 */
	private ObjectComposition currentForm(int objectId)
	{
		ObjectComposition def = objectDefinition(objectId);
		return def != null && def.getImpostorIds() != null ? def.getImpostor() : null;
	}

	/**
	 * WHAT: Asks the game what an object looks like right now: its current form if it has one, or itself if not.
	 * FUNCTION: In order:
	 * 1. It looks up the object's definition through objectDefinition().
	 * 2. If the object has other forms, it hands back the one showing right now.
	 * 3. Otherwise it hands back the definition itself.
	 * The difference from currentForm(): that one answers null for a one-form object, this one answers the object.
	 * WHY: The scans that find objects by name or right-click option (resourceAt(), workObject(),
	 * findObjectWithin(), and onGameObjectSpawned() telling a regrown tree from a stump) read whatever is showing,
	 * which for a one-form object is simply the object itself. One helper keeps those scans in step.
	 * PRE: Client thread.
	 * POST: Nothing changes.
	 * RETURN: what the object looks like now, or null when the game has no definition for it
	 * THROWS: IllegalStateException, naming the object id, if the game can't read its definition.
	 */
	private ObjectComposition shownForm(int objectId)
	{
		ObjectComposition def = objectDefinition(objectId);
		return def != null && def.getImpostorIds() != null ? def.getImpostor() : def;
	}

	/**
	 * WHAT: Reads an object's definition (its name, size and right-click options) from the game.
	 * FUNCTION: It calls client.getObjectDefinition(). If the game throws while reading it, the error is wrapped in
	 * an IllegalStateException that names the object id, and passed on.
	 * WHY: Troubleshooting. A bare error from inside the game client doesn't say which object it was reading. With
	 * the id in the message, safely() logs one line that can be looked up straight away.
	 * PRE: Client thread.
	 * POST: Nothing changes.
	 * RETURN: the definition, or null when the game has none
	 * THROWS: IllegalStateException, naming the object id, if the game can't read it.
	 */
	private ObjectComposition objectDefinition(int objectId)
	{
		try
		{
			return client.getObjectDefinition(objectId);
		}
		catch (RuntimeException e)
		{
			throw new IllegalStateException("Could not read the definition of object " + objectId, e);
		}
	}

	/**
	 * WHAT: Reads an item's name, such as "Yew logs", from the game.
	 * FUNCTION: It calls client.getItemDefinition(itemId).getName(). If the game throws while reading it, the error
	 * is wrapped in an IllegalStateException that names the item id, and passed on.
	 * WHY: Nearly every effect needs the item's name (to pick the effect, or for the "+1 Yew logs" pop). Reading it
	 * in one place means a bad id shows up in the log as "Could not read the name of item 1511" instead of a bare
	 * error with no clue which item it was.
	 * PRE: Client thread.
	 * POST: Nothing changes.
	 * RETURN: the item's name (the game gives "null" as text for an id with no item)
	 * THROWS: IllegalStateException, naming the item id, if the game can't read it.
	 */
	private String itemName(int itemId)
	{
		try
		{
			return client.getItemDefinition(itemId).getName();
		}
		catch (RuntimeException e)
		{
			throw new IllegalStateException("Could not read the name of item " + itemId, e);
		}
	}

	/**
	 * WHAT: Finds the nearest object around you whose id passes a test.
	 * FUNCTION: In order:
	 * 1. It checks its inputs: reach can't be negative, and the test can't be null.
	 * 2. If you're not in the world, it returns null.
	 * 3. It goes through every tile within reach of you on your floor (a square, reach tiles each way).
	 * 4. For each object on those tiles, it checks the object's id, and if that fails, the id it's
	 *    currently showing as.
	 * 5. Of the matches, it keeps the one closest to you. With a reach of 0 it only checks your own tile, which makes
	 *    it cheap enough to run every tick.
	 * WHY: Stars and Forestry objects are recognised exactly by id, not by name.
	 * PRE: Client thread. reach is 0 (your tile) or more.
	 * POST: Nothing changes.
	 * RETURN: the object, or null when there isn't one in reach
	 * THROWS: IllegalArgumentException if reach is below 0; NullPointerException if test is null;
	 * IllegalStateException, naming the id, if the game can't read an item or object this looks up.
	 */
	private GameObject findObjectById(int reach, IntPredicate test)
	{
		Checks.atLeast(reach, 0, "reach");
		Checks.notNull(test, "test");
		Player player = client.getLocalPlayer();
		if (player == null || player.getLocalLocation() == null)
		{
			return null;
		}
		WorldView wv = viewOf(player);
		Tile[][][] tiles = wv.getScene().getTiles();
		int plane = wv.getPlane();
		int px = player.getLocalLocation().getSceneX();
		int py = player.getLocalLocation().getSceneY();
		GameObject best = null;
		int bestDist = Integer.MAX_VALUE;
		for (int x = px - reach; x <= px + reach; x++)
		{
			for (int y = py - reach; y <= py + reach; y++)
			{
				if (x < 0 || y < 0 || x >= tiles[plane].length || y >= tiles[plane][x].length
					|| tiles[plane][x][y] == null)
				{
					continue;
				}
				for (GameObject object : tiles[plane][x][y].getGameObjects())
				{
					if (object == null)
					{
						continue;
					}
					boolean match = test.test(object.getId());
					if (!match)
					{
						// Not a match by its own id: try the form it's showing right now.
						ObjectComposition now = currentForm(object.getId());
						match = now != null && test.test(now.getId());
					}
					int dist = Math.abs(x - px) + Math.abs(y - py);
					if (match && dist < bestDist)
					{
						bestDist = dist;
						best = object;
					}
				}
			}
		}
		return best;
	}

	/**
	 * WHAT: Finds the nearest creature around you whose id passes a test.
	 * FUNCTION: In order:
	 * 1. It checks its inputs: reach can't be negative, and the test can't be null.
	 * 2. If you're not in the world, it returns null.
	 * 3. It goes through every creature in your world, skipping any with no location or the wrong id.
	 * 4. Of those within reach tiles of you (in both directions), it keeps the closest.
	 * WHY: Forestry's bushes, hives, traps and ritual circles, the Volcanic Mine boulder while it floats, and Zalcano
	 * are all creatures, recognised exactly by id.
	 * PRE: Client thread. reach is 0 (your tile) or more.
	 * POST: Nothing changes.
	 * RETURN: the creature, or null when there isn't one in reach
	 * THROWS: IllegalArgumentException if reach is below 0; NullPointerException if test is null.
	 */
	private NPC findNpcById(int reach, IntPredicate test)
	{
		Checks.atLeast(reach, 0, "reach");
		Checks.notNull(test, "test");
		Player player = client.getLocalPlayer();
		if (player == null || player.getLocalLocation() == null)
		{
			return null;
		}
		LocalPoint at = player.getLocalLocation();
		NPC best = null;
		int bestDist = Integer.MAX_VALUE;
		for (NPC npc : viewOf(player).npcs())
		{
			LocalPoint l = npc == null ? null : npc.getLocalLocation();
			if (l == null || !test.test(npc.getId()))
			{
				continue;
			}
			int dx = Math.abs(l.getSceneX() - at.getSceneX());
			int dy = Math.abs(l.getSceneY() - at.getSceneY());
			if (dx <= reach && dy <= reach && dx + dy < bestDist)
			{
				bestDist = dx + dy;
				best = npc;
			}
		}
		return best;
	}

	/**
	 * WHAT: Tells you whether a spot is within some tiles of you.
	 * FUNCTION: It compares the spot's tile with yours, across and up and down, and says yes if both are within reach.
	 * If you're not in the world, the answer is no.
	 * WHY: A saved sapling or a pruned entling far away belongs to someone else, so it shouldn't play your effect.
	 * PRE: Client thread. p is not null.
	 * POST: Nothing changes.
	 * RETURN: true when it's in reach (false when you're not in the world)
	 * THROWS: Nothing.
	 */
	private boolean near(LocalPoint p, int reach)
	{
		Player player = client.getLocalPlayer();
		LocalPoint at = player == null ? null : player.getLocalLocation();
		return at != null && Math.abs(p.getSceneX() - at.getSceneX()) <= reach
			&& Math.abs(p.getSceneY() - at.getSceneY()) <= reach;
	}

	/**
	 * WHAT: Tells you how many tiles wide an object is.
	 * FUNCTION: It reads the object's width from the game's definition. If there's no definition, or the width is under
	 * 1, it uses 1, so the answer is always at least one tile.
	 * WHY: A 4x4 sapling's bloom ring should be bigger than a 1x1's.
	 * PRE: Client thread.
	 * POST: Nothing changes.
	 * RETURN: 1 or more
	 * THROWS: IllegalStateException, naming the id, if the game can't read an item or object this looks up.
	 */
	private int sizeOf(int objectId)
	{
		ObjectComposition def = objectDefinition(objectId);
		return def == null ? 1 : Math.max(1, def.getSizeX());
	}

	/** Whether a skill's own effects are switched on. */
	private boolean effectsOn(Activity activity)
	{
		switch (activity)
		{
			case WOODCUTTING:
				return config.woodChips();
			case FISHING:
				return config.splashes();
			case MINING:
				return config.dustSparks();
			case FARMING:
				return config.soilPuffs();
			case SMELTING:
			case SMITHING:
				return config.forgeSparks();
			case COOKING:
				return config.cookSteam();
			case FLETCHING:
				return config.shavings();
			case HERBLORE:
				return config.bubbles();
			case CRAFTING:
				return config.craftGlints();
			case SAILING:
				return config.seaSpray();
			default:
				return false;
		}
	}

	/** Puts the look in your settings to use. */
	private void syncLook()
	{
		if (props == null)
		{
			return;
		}
		boolean isHd = config.hdLook();
		if (lookShown != null && lookShown != isHd)
		{
			clearPile();
		}
		lookShown = isHd;
		overlay.setLook(isHd, config.amount() != ImmersiveSkillingConfig.Amount.SUBTLE_COLOUR, piles.all());
		overlay.setRings(config.groundRings());
		effects.setDetailed(isHd);
		seaEffects.setDetailed(isHd);
		flying.setDetailed(isHd);
		piles.setUp(isHd, config.pileSize().getCount());
	}

	/** Runs the piles for one frame. */
	private void movePiles(double now)
	{
		double passed = Math.min(LONGEST_FRAME, Math.max(0, now - lastFrame));
		lastFrame = now;
		piles.update(now);
		if (config.hdLook() && effectsOn())
		{
			for (Pile pile : piles.all())
			{
				if (effectsOn(pile.activity) && pile.view == props.getView())
				{
					overlay.getLife().update(pile, now, passed, config.amount().getScale());
				}
			}
		}
		if (piles.last() == null && statusCount > 0)
		{
			statusCount = 0;
			refreshPanel();
		}
	}

	/**
	 * WHAT: Tells you whether new effects are allowed to play right now.
	 * FUNCTION: All four must be true:
	 * - The plugin's main switch is on.
	 * - You haven't paused it from the panel.
	 * - The 3D props have been set up.
	 * - The workplace effects have been set up.
	 * WHY: Every star, Forestry, minigame and lucky-find effect checks this first, so pausing really pauses everything.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: true when effects may play
	 * THROWS: Nothing.
	 */
	private boolean effectsOn()
	{
		return config.enabled() && !paused && props != null && workplace != null;
	}

	/**
	 * WHAT: Points the drawing at the world you're in right now.
	 * FUNCTION: It finds your world (the main world, or the boat you're on), and tells both the particle overlay and
	 * the 3D props to use it, along with your current floor.
	 * WHY: Particles are drawn in the world they were made for. Without this, effects made while you're on a boat could
	 * be drawn in the wrong place.
	 * PRE: Client thread; props is made.
	 * POST: The overlay and props use your worldview.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void useView()
	{
		WorldView wv = viewOf(client.getLocalPlayer());
		overlay.setView(wv.getId(), wv.getPlane());
		props.setView(wv.getId());
	}

	/**
	 * WHAT: The panel's "Preview star" button.
	 * FUNCTION: Each press plays the next star moment, one tile in front of you, going round in a loop:
	 * 1. The sparkle (on a big size 9 star).
	 * 2. The shrink (down to size 8).
	 * 3. The crumble.
	 * It does nothing if you're not logged in or effects are off.
	 * WHY: So you can see the star effects without having to find a star.
	 * PRE: Any thread; it hops over to the client thread itself.
	 * POST: The effect plays.
	 * RETURN: Nothing.
	 * THROWS: Nothing; anything unexpected is caught and logged by safely(), through onClientThread().
	 */
	void previewStar()
	{
		onClientThread("previewStar", () ->
		{
			Player player = client.getLocalPlayer();
			if (client.getGameState() != GameState.LOGGED_IN || player == null
				|| player.getLocalLocation() == null || !effectsOn())
			{
				return;
			}
			useView();
			double[] face = facing();
			LocalPoint at = player.getLocalLocation();
			double x = at.getX() + face[0] * TILE_SIZE;
			double y = at.getY() + face[1] * TILE_SIZE;
			double amount = config.amount().getScale();
			int demo = Math.floorMod(starDemo++, STAR_DEMOS);
			if (demo == 0)
			{
				workplace.starSparkle(x, y, Workplaces.BIGGEST_STAR, amount);
			}
			else if (demo == 1)
			{
				workplace.starShrink(x, y, STAR_TILES, Workplaces.BIGGEST_STAR - 1, amount);
			}
			else
			{
				workplace.starCrumble(x, y, STAR_TILES, amount);
			}
		});
	}

	/**
	 * WHAT: The panel's "Preview event" button for Forestry.
	 * FUNCTION: Each press plays the next Forestry event in FORESTRY_DEMOS, going round in a loop. Most play one tile
	 * in front of you; the rainbow and the ritual circle play on your own tile, because that's where you'd stand for
	 * them. The roots demo also flies a piece of anima-infused bark to you, just like really chopping them. It does
	 * nothing if you're not logged in or effects are off.
	 * WHY: So you can see every Forestry effect without waiting for each event to show up.
	 * PRE: Any thread; it hops over to the client thread itself.
	 * POST: The effect plays.
	 * RETURN: Nothing.
	 * THROWS: Nothing; anything unexpected is caught and logged by safely(), through onClientThread().
	 */
	void previewForestry()
	{
		onClientThread("previewForestry", () ->
		{
			Player player = client.getLocalPlayer();
			if (client.getGameState() != GameState.LOGGED_IN || player == null
				|| player.getLocalLocation() == null || !effectsOn())
			{
				return;
			}
			useView();
			double[] face = facing();
			LocalPoint at = player.getLocalLocation();
			double x = at.getX() + face[0] * TILE_SIZE;
			double y = at.getY() + face[1] * TILE_SIZE;
			Workplaces.Forestry event = FORESTRY_DEMOS[Math.floorMod(forestryDemo++, FORESTRY_DEMOS.length)];
			// You stand on the rainbow and the ritual circle, so those two play on your own tile.
			boolean underYou = event == Workplaces.Forestry.RAINBOW || event == Workplaces.Forestry.RITUAL;
			playForestry(event, underYou ? at.getX() : x, underYou ? at.getY() : y, 1,
				WorkplaceEffects.ANIMA_GREEN);
			if (isRoots(event))
			{
				toss(ItemID.FORESTRY_CURRENCY, itemName(ItemID.FORESTRY_CURRENCY), 1, x, y,
					WorkplaceEffects.ROOT_HEIGHT, at.getX(), at.getY(), HAND_HEIGHT, Particles.Kind.GLINT,
					true, client.getTickCount());
			}
		});
	}

	// ---- Volcanic Mine, Zalcano, Mastering Mixology and the Hallowed Sepulchre -----------------

	/**
	 * WHAT: Handles Mining XP at the Volcanic Mine boulder or a Zalcano rock.
	 * FUNCTION: It tries the boulder first, then a Zalcano rock:
	 * 1. Look for the boulder near you (as scenery or, while it floats, as a creature).
	 * 2. If there's no boulder, look for a mineable Zalcano rock within ZALCANO_ROCK_REACH. For whichever is found, it
	 *    works out the side facing you, starts the gentle in-between effect there, and (if that minigame's switch is
	 *    on) plays its swing effect: lava for the boulder, sparks and chips for the Zalcano rock.
	 * WHY: The boulder often gives XP with no fragment, and the basket or bag fallback then replayed your last fragment
	 * or ore on every swing. Recognising the rock stops that, and gives each one its own look.
	 * PRE: Client thread; you are logged in.
	 * POST: Particles may be added.
	 * RETURN: true when the XP came from one of these rocks
	 * THROWS: IllegalStateException, naming the id, if the game can't read an item or object this looks up.
	 */
	private boolean heavyRockXp()
	{
		LocalPoint at = client.getLocalPlayer().getLocalLocation();
		LocalPoint boulder = boulderNear();
		if (boulder != null)
		{
			double[] face = edge(boulder.getX(), boulder.getY(), 1, at.getX(), at.getY());
			rememberAmbient(WorkplaceEffects.Ambient.BOULDER, face[0], face[1], Workplaces.SMALLEST_STAR);
			if (effectsOn() && config.volcanicMine())
			{
				useView();
				workplace.lavaRock(face[0], face[1], config.amount().getScale());
			}
			return true;
		}
		GameObject rock = findObjectById(ZALCANO_ROCK_REACH, Workplaces::isZalcanoRock);
		if (rock != null && rock.getLocalLocation() != null)
		{
			LocalPoint r = rock.getLocalLocation();
			double[] face = edge(r.getX(), r.getY(), 1, at.getX(), at.getY());
			rememberAmbient(WorkplaceEffects.Ambient.TEPHRA,
				face[0], face[1], Workplaces.SMALLEST_STAR);
			if (effectsOn() && config.zalcanoEffects())
			{
				useView();
				workplace.tephraRock(face[0], face[1], config.amount().getScale());
			}
			return true;
		}
		return false;
	}

	/**
	 * WHAT: Finds the Volcanic Mine boulder near you, whichever form it's in.
	 * FUNCTION: It looks for the boulder as scenery first. If that isn't found, it looks for it as a floating creature.
	 * Both searches use VOLCANIC_REACH.
	 * WHY: The boulder is scenery while it's attached, but a creature while it floats north, so both have
	 * to be checked.
	 * PRE: Client thread.
	 * POST: Nothing changes.
	 * RETURN: its location, or null
	 * THROWS: IllegalStateException, naming the id, if the game can't read an item or object this looks up.
	 */
	private LocalPoint boulderNear()
	{
		GameObject object = findObjectById(VOLCANIC_REACH, Workplaces::isBoulderObject);
		if (object != null && object.getLocalLocation() != null)
		{
			return object.getLocalLocation();
		}
		NPC npc = findNpcById(VOLCANIC_REACH, Workplaces::isBoulderNpc);
		return npc == null ? null : npc.getLocalLocation();
	}

	/**
	 * WHAT: Handles an item arriving from a minigame, so it flies out of the station that made it.
	 * FUNCTION: It checks the item against each minigame in turn. The first that fits plays its effect (if that
	 * minigame's setting is on) and returns true, so the item is never treated as normal skilling:
	 * 1. A Volcanic Mine fragment or Zalcano tephra flies from the boulder or rock to you, and the Mining XP is marked
	 *    as already shown with markMatched().
	 * 2. Refined tephra comes out of Zalcano's furnace like a freshly smelted bar.
	 * 3. Imbued tephra: a purple flash at the altar, then it flies to you.
	 * 4. Mastering Mixology: handed to mixologyGain(), which has its own rules.
	 * 5. Loot from a Sepulchre coffin beside you flies out with a puff of dust. Food, potions and gear aren't loot.
	 * If the item fits a kind but its station can't be found nearby, it isn't claimed, and normal matching gets a go.
	 * Called from onItemContainerChanged() and pouchGains() for each item that went up in count.
	 * WHY: Left to normal matching, fragments and tephra piled up on the lava, potions played the plain Herblore
	 * effect, and refined tephra, imbuing and coffins showed nothing.
	 * PRE: Client thread. lost holds what left your pack at the same time; count is how many arrived.
	 * POST: Props, particles and pops may be added; matchedXp may be set.
	 * RETURN: true when the item was claimed by a minigame
	 * THROWS: IllegalStateException, naming the id, if the game can't read an item or object this looks up.
	 */
	private boolean minigameGain(int itemId, int count, List<Integer> lost, int tick)
	{
		Player player = client.getLocalPlayer();
		if (player == null || player.getLocalLocation() == null)
		{
			return false;
		}
		LocalPoint at = player.getLocalLocation();
		boolean on = effectsOn();
		if (fieldGain(itemId, count, on, tick))
		{
			return true;
		}
		if (Workplaces.isFragment(itemId) || itemId == ItemID.ZALCANO_ORE)
		{
			boolean fragment = Workplaces.isFragment(itemId);
			GameObject rock = fragment ? null : findObjectById(ZALCANO_ROCK_REACH, Workplaces::isZalcanoRock);
			LocalPoint from = fragment ? boulderNear() : rock == null ? null : rock.getLocalLocation();
			if (from == null)
			{
				return false;
			}
			markMatched(Skill.MINING, tick);
			if (on && (fragment ? config.volcanicMine() : config.zalcanoEffects()))
			{
				flyToYou(itemId, count, from, WorkplaceEffects.ROCK_FACE, tick);
			}
			return true;
		}
		if (itemId == ItemID.ZALCANO_REFINED_ORE)
		{
			GameObject furnace = findObjectById(STATION_REACH, id -> id == ObjectID.ZALCANO_FURNACE);
			if (furnace == null || furnace.getLocalLocation() == null)
			{
				return false;
			}
			if (on && config.zalcanoEffects())
			{
				useView();
				smelt(itemId, lost, furnace.getLocalLocation(), at, viewOf(player).getPlane(), seconds(),
					config.amount().getScale());
			}
			return true;
		}
		if (itemId == ItemID.ZALCANO_IMBUED_ORE)
		{
			GameObject altar = findObjectById(STATION_REACH, id -> id == ObjectID.ZALCANO_ALTAR);
			if (altar == null || altar.getLocalLocation() == null)
			{
				return false;
			}
			if (on && config.zalcanoEffects())
			{
				LocalPoint a = altar.getLocalLocation();
				useView();
				workplace.imbue(a.getX(), a.getY(), config.amount().getScale());
				flyToYou(itemId, count, a, WorkplaceEffects.BUSH_HEIGHT, tick);
			}
			return true;
		}
		if (mixologyGain(itemId, count, on, tick))
		{
			return true;
		}
		GameObject coffin = findObjectById(COFFIN_REACH, Workplaces::isCoffin);
		// Eating, drinking or swapping gear beside a coffin isn't loot: searching one uses nothing up.
		if (coffin != null && coffin.getLocalLocation() != null && lost.isEmpty()
			&& !lastWorn.contains(itemId) && !wornChanged.containsKey(itemId))
		{
			if (on && config.sepulchreLoot())
			{
				LocalPoint c = coffin.getLocalLocation();
				useView();
				workplace.coffin(c.getX(), c.getY(), config.amount().getScale());
				flyToYou(itemId, count, c, WorkplaceEffects.COFFIN_LIP, tick);
			}
			return true;
		}
		return false;
	}

	/**
	 * WHAT: Mastering Mixology: shows a paste or potion coming out of the station that made it.
	 * FUNCTION: Mixology is a Herblore minigame in three steps, and each item that arrives comes from one station:
	 * 1. Paste (Mox, Aga or Lye) comes out of the mill, where you grind herbs.
	 * 2. An unfinished potion comes out of a mixing vessel, where you combine pastes.
	 * 3. A finished potion comes out of one of the three machines (the retort, agitator or alembic). Only this step
	 *    plays a machine effect: machineOf() says which machine it is, and WorkplaceEffects.machine() plays its look.
	 * In every case the item then flies from the station to your hands.
	 * If the item isn't a Mixology item, or its station isn't within STATION_REACH, it returns false and leaves the
	 * item for the next check (the Sepulchre coffin, then normal skilling).
	 * WHY: Without this, a finished potion played the plain Herblore effect, and paste appeared out of thin air. Kept
	 * apart from minigameGain() so the Mixology rules can be read in one place.
	 * PRE: Client thread. Called only from minigameGain(). on is effectsOn() for this tick.
	 * POST: Props, particles and a pop may be added.
	 * RETURN: true when the item came from a Mixology station near you (even if mixologyEffects is off)
	 * THROWS: IllegalStateException, naming the id, if the game can't read an item or object this looks up.
	 */
	private boolean mixologyGain(int itemId, int count, boolean on, int tick)
	{
		GameObject station = null;
		Workplaces.Machine machine = null;
		if (Workplaces.isPaste(itemId))
		{
			station = findObjectById(STATION_REACH, id -> id == ObjectID.MM_LAB_MILL);
		}
		else if (Workplaces.isUnfinishedMix(itemId))
		{
			station = findObjectById(STATION_REACH, Workplaces::isVessel);
		}
		else if (Workplaces.isFinishedMix(itemId))
		{
			station = findObjectById(STATION_REACH, id -> Workplaces.machine(id) != null);
			machine = station == null ? null : machineOf(station);
		}
		if (station == null || station.getLocalLocation() == null)
		{
			return false;
		}
		if (on && config.mixologyEffects())
		{
			LocalPoint s = station.getLocalLocation();
			if (machine != null)
			{
				useView();
				workplace.machine(machine, s.getX(), s.getY(), config.amount().getScale());
			}
			flyToYou(itemId, count, s, WorkplaceEffects.MACHINE_TOP, tick);
		}
		return true;
	}

	/**
	 * WHAT: Spots an item handed in at a minigame with nothing given back.
	 * FUNCTION: The hand-ins:
	 * - Mixology paste into the hopper.
	 * - A finished Mixology potion onto the conveyor.
	 * - Imbued tephra thrown at Zalcano.
	 * - Tithe Farm fruit into the sack (the 75th and 100th get a bonus), and a rumour's rare part to a Guild Hunter.
	 * This is the order it works in:
	 * 1. It finds where the item is going: Zalcano herself (within ZALCANO_REACH), or its own station (within
	 *    STATION_REACH). Any other item isn't a hand-in.
	 * 2. If the target isn't nearby, it isn't a hand-in either.
	 * 3. It is, so depositTick is set, which stops anything else from claiming the item.
	 * 4. With effects and that minigame's setting on, toss() flies the item from your hands to the target.
	 * 5. For tephra, the hit on Zalcano is queued to play TOSS_LANDS seconds later, right as the throw lands.
	 * Called from onItemContainerChanged() for each item that went down.
	 * WHY: None of these give an item back, so they're spotted by what left your pack beside the right thing.
	 * PRE: Client thread. count is how many left your pack.
	 * POST: depositTick may be set; props, particles and a pop may be added or queued.
	 * RETURN: true when it was one of these hand-ins
	 * THROWS: IllegalStateException, naming the id, if the game can't read an item or object this looks up.
	 */
	private boolean minigameHandIn(int itemId, int count, int tick)
	{
		Player player = client.getLocalPlayer();
		if (player == null || player.getLocalLocation() == null)
		{
			return false;
		}
		LocalPoint into;
		boolean show;
		boolean zalcano = itemId == ItemID.ZALCANO_IMBUED_ORE;
		boolean fruit = Workplaces.isFruit(itemId);
		if (zalcano)
		{
			NPC boss = findNpcById(ZALCANO_REACH, Workplaces::isZalcano);
			into = boss == null ? null : boss.getLocalLocation();
			show = config.zalcanoEffects();
		}
		else if (Workplaces.isPaste(itemId) || Workplaces.isFinishedMix(itemId))
		{
			int target = Workplaces.isPaste(itemId) ? ObjectID.MM_LAB_HOPPER : ObjectID.MM_LAB_CONVEYOR;
			GameObject object = findObjectById(STATION_REACH, id -> id == target);
			into = object == null ? null : object.getLocalLocation();
			show = config.mixologyEffects();
		}
		else if (fruit)
		{
			GameObject sack = findObjectById(STATION_REACH, Workplaces::isFruitSack);
			into = sack == null ? null : sack.getLocalLocation();
			show = config.titheFarm();
		}
		else if (Workplaces.isRumourPart(itemId))
		{
			NPC hunter = guildHunter();
			into = hunter == null ? null : hunter.getLocalLocation();
			show = config.hunterRumours();
		}
		else
		{
			return false;
		}
		if (into == null)
		{
			return false;
		}
		depositTick = tick;
		if (!effectsOn() || !show)
		{
			return true;
		}
		LocalPoint at = player.getLocalLocation();
		double toZ = zalcano ? WorkplaceEffects.ZALCANO_CHEST : WorkplaceEffects.MACHINE_TOP;
		toss(itemId, itemName(itemId), count, at.getX(), at.getY(), HAND_HEIGHT,
			into.getX(), into.getY(), toZ, Particles.Kind.GLINT, false, tick);
		if (zalcano)
		{
			double x = into.getX();
			double y = into.getY();
			later.add(new Later(seconds() + TOSS_LANDS,
				() -> workplace.zalcanoHit(x, y, config.amount().getScale())));
		}
		int sack = sackFruit + count;
		if (fruit && (sackFruit < SACK_BONUS && sack >= SACK_BONUS || sackFruit < SACK_FULL && sack >= SACK_FULL))
		{
			int plane = viewOf(player).getPlane();
			double x = into.getX();
			double y = into.getY();
			later.add(new Later(seconds() + TOSS_LANDS,
				() -> fieldwork.sackBonus(itemId, x, y, plane, seconds(), config.amount().getScale())));
		}
		return true;
	}

	/** Plays what just happened to a Tithe Farm patch, from the object that took the last one's place. */
	private void tithePatch(GameObject object)
	{
		LocalPoint spot = object.getLocalLocation();
		Fieldwork.Step step = spot == null ? null : fieldwork.changed(spot, object.getId());
		if (step == null || !effectsOn() || !config.titheFarm() || !near(spot, TITHE_REACH))
		{
			return;
		}
		useView();
		// Nothing piles up there.
		status = Activity.FARMING.getDisplayName();
		statusCap = 0;
		refreshPanel();
		fieldwork.patch(step, object.getId(), spot.getX(), spot.getY(), config.amount().getScale());
		if (step == Fieldwork.Step.PICKED)
		{
			flyToYou(fieldwork.getFruit(), 1, spot, Fieldwork.FRUIT_HEIGHT, client.getTickCount());
		}
	}

	/** Shows Tithe Farm fruit, a rumour's rare part or its loot sack. True when it was one, even with effects off. */
	private boolean fieldGain(int itemId, int count, boolean on, int tick)
	{
		if (Workplaces.isFruit(itemId))
		{
			// tithePatch() shows it, as the plant goes. Its XP comes on this tick too, maybe after it.
			matchedXp.put(Skill.FARMING, tick);
			return true;
		}
		Player player = client.getLocalPlayer();
		LocalPoint at = player.getLocalLocation();
		if (Workplaces.isLootSack(itemId))
		{
			NPC hunter = guildHunter();
			if (hunter == null)
			{
				return false;
			}
			markMatched(Skill.HUNTER, tick);
			if (on && config.hunterRumours())
			{
				LocalPoint from = hunter.getLocalLocation();
				updateStatus(Activity.HUNTER);
				// The part goes to them first.
				later.add(new Later(seconds() + TOSS_LANDS, () ->
				{
					useView();
					fieldwork.celebrate(at.getX(), at.getY(), viewOf(client.getLocalPlayer()).getPlane(), seconds(),
						config.amount().getScale());
					flyToYou(itemId, count, from, HAND_HEIGHT, client.getTickCount());
				}));
			}
			return true;
		}
		// Taken out of the bank, it's no catch.
		if (!Workplaces.isRumourPart(itemId) || isBanking())
		{
			return false;
		}
		if (on && config.hunterRumours())
		{
			LocalPoint seen = station(Activity.HUNTER, null, null);
			LocalPoint from = seen == null ? at : seen;
			int plane = viewOf(player).getPlane();
			String name = itemName(itemId);
			useView();
			updateStatus(Activity.HUNTER);
			fieldwork.partFound(itemId, name, from.getX(), from.getY(), hand(at), plane, seconds(),
				config.amount().getScale());
			if (config.itemPops())
			{
				overlay.addPop(new EffectsOverlay.Pop(itemId, "+" + count + " " + name, from.getX(), from.getY(), plane,
					seconds()).moment(Fieldwork.GUILD_GOLD));
			}
		}
		return true;
	}

	/** The Guild Hunter you're dealing with: the one you're talking to, or else the nearest. None at the bank. */
	private NPC guildHunter()
	{
		Actor other = client.getLocalPlayer().getInteracting();
		if (isBanking())
		{
			return null;
		}
		return other instanceof NPC && Workplaces.isGuildHunter(((NPC) other).getId()) ? (NPC) other
			: findNpcById(STATION_REACH, Workplaces::isGuildHunter);
	}

	/** Whether the bank is open. What comes and goes then is neither a find nor a hand-in. */
	private boolean isBanking()
	{
		return client.getWidget(InterfaceID.BANKMAIN, 0) != null;
	}

	/** Notices that you're in a fight, by your hits on others. Being hit doesn't: a failed pickpocket hurts, too. */
	@Subscribe
	public void onHitsplatApplied(HitsplatApplied event)
	{
		safely("onHitsplatApplied", () ->
		{
			Actor target = event.getActor();
			if (event.getHitsplat().isMine() && target != client.getLocalPlayer() && target.getCombatLevel() > 0)
			{
				foughtTick = client.getTickCount();
			}
		});
	}

	/** Whether effects hold back because you're fighting. The storm at Tempoross isn't a fight. */
	private boolean isQuiet()
	{
		return config.quietInCombat() && client.getTickCount() - foughtTick < FIGHT_TICKS && !atTempoross();
	}

	/** Whether a kind of work shows its item pops. */
	private boolean popsFor(Activity activity)
	{
		return config.itemPops() && !config.hiddenPops().contains(activity);
	}

	/**
	 * WHAT: Flies an item from a minigame station to your hands.
	 * FUNCTION: toss() throws the item from the station (starting fromZ above the ground) to your hands, with a glint
	 * and a "+N" pop that has the item's name.
	 * Called from minigameGain(), mixologyGain(), tithePatch() and fieldGain().
	 * WHY: Every minigame reward flies the same way, so the code lives in one place.
	 * PRE: Client thread; you are logged in. from is not null.
	 * POST: Props, particles and a pop may be added.
	 * RETURN: Nothing.
	 * THROWS: IllegalStateException, naming the item id, if the game can't read the item's name.
	 */
	private void flyToYou(int itemId, int count, LocalPoint from, double fromZ, int tick)
	{
		LocalPoint at = client.getLocalPlayer().getLocalLocation();
		toss(itemId, itemName(itemId), count, from.getX(), from.getY(), fromZ,
			at.getX(), at.getY(), HAND_HEIGHT, Particles.Kind.GLINT, true, tick);
	}

	/**
	 * WHAT: Marks a skill's latest XP drop as "already shown".
	 * FUNCTION: If that skill gave you XP within MATCH_TICKS of this tick, it writes that XP drop's tick into
	 * matchedXp. Called from workplaceXp() (lava boulder, Zalcano rocks), minigameGain(), fieldGain() and clueFind().
	 * WHY: The log basket and bag fallback replay your last item for any XP drop nothing else showed. Items handled by
	 * the minigame and lucky-find code skip normal matching, so without this note the XP would look unshown and your
	 * last item would be replayed on top.
	 * PRE: Client thread.
	 * POST: matchedXp may be set.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void markMatched(Skill skill, int tick)
	{
		Integer xp = xpTick.get(skill);
		if (xp != null && Math.abs(xp - tick) <= MATCH_TICKS)
		{
			matchedXp.put(skill, xp);
		}
	}

	/**
	 * WHAT: Which Mixology machine an object is, even while it's loaded with a potion.
	 * FUNCTION: In order:
	 * 1. It checks the object's own id with Workplaces.machine().
	 * 2. If that isn't a machine, it asks currentForm() what the object is showing as right now, and checks that id
	 *    instead.
	 * Called from mixologyGain() when a finished potion comes out.
	 * WHY: Each machine changes form as you load it (empty, then one form per potion), and the first id alone can miss
	 * the loaded forms.
	 * PRE: Client thread. object is not null.
	 * POST: Nothing changes.
	 * RETURN: the machine, or null when the object isn't one
	 * THROWS: IllegalStateException, naming the object id, if the game can't read its definition.
	 */
	private Workplaces.Machine machineOf(GameObject object)
	{
		Workplaces.Machine machine = Workplaces.machine(object.getId());
		if (machine != null)
		{
			return machine;
		}
		ObjectComposition now = currentForm(object.getId());
		return now == null ? null : Workplaces.machine(now.getId());
	}

	/**
	 * WHAT: The panel's "Preview minigame" button.
	 * FUNCTION: Each press plays the next minigame moment, one tile in front of you, going round in a loop:
	 * 1. The Volcanic Mine boulder.
	 * 2. A Zalcano rock.
	 * 3. Imbuing tephra.
	 * 4. A hit on Zalcano.
	 * 5. The retort.
	 * 6. The agitator.
	 * 7. The alembic.
	 * 8. A Sepulchre coffin.
	 * 9. A Tithe Farm patch being watered.
	 * 10. A Hunters' Rumour's rare part.
	 * It does nothing if you're not logged in or effects are off.
	 * WHY: So you can see these effects without travelling to each minigame.
	 * PRE: Any thread; it hops over to the client thread itself.
	 * POST: The effect plays.
	 * RETURN: Nothing.
	 * THROWS: Nothing; anything unexpected is caught and logged by safely(), through onClientThread().
	 */
	void previewMinigame()
	{
		onClientThread("previewMinigame", () ->
		{
			Player player = client.getLocalPlayer();
			if (client.getGameState() != GameState.LOGGED_IN || player == null
				|| player.getLocalLocation() == null || !effectsOn())
			{
				return;
			}
			useView();
			double[] face = facing();
			LocalPoint at = player.getLocalLocation();
			double x = at.getX() + face[0] * TILE_SIZE;
			double y = at.getY() + face[1] * TILE_SIZE;
			double amount = config.amount().getScale();
			switch (MINIGAME_DEMOS[Math.floorMod(minigameDemo++, MINIGAME_DEMOS.length)])
			{
				case "boulder":
					workplace.lavaRock(x, y, amount);
					break;
				case "tephra":
					workplace.tephraRock(x, y, amount);
					break;
				case "imbue":
					workplace.imbue(x, y, amount);
					break;
				case "zalcano":
					workplace.zalcanoHit(x, y, amount);
					break;
				case "retort":
					workplace.machine(Workplaces.Machine.RETORT, x, y, amount);
					break;
				case "agitator":
					workplace.machine(Workplaces.Machine.AGITATOR, x, y, amount);
					break;
				case "alembic":
					workplace.machine(Workplaces.Machine.ALEMBIC, x, y, amount);
					break;
				case "tithe":
					fieldwork.patch(Fieldwork.Step.WATERED, ObjectID.HOSIDIUS_TITHE_A_3_WET, x, y, amount);
					break;
				case "rumour":
					fieldwork.partFound(ItemID.HG_KEBBITTUFT, itemName(ItemID.HG_KEBBITTUFT), x, y, hand(at),
						viewOf(player).getPlane(), seconds(), amount);
					break;
				default:
					workplace.coffin(x, y, amount);
					break;
			}
		});
	}

	// ---- Lucky finds and in-between effects ------------------------------------------------

	/**
	 * WHAT: Notices a bird nest falling out of the tree you're chopping.
	 * FUNCTION: The game calls this for every item that appears on the ground. It only plays when all of
	 * these are true:
	 * - you got Woodcutting XP very recently (within NEST_TICKS);
	 * - effects and birdNests are on;
	 * - the item is a nest (Workplaces.isNest) and landed within NEST_REACH of you.
	 * Then, in order:
	 * 1. If the plugin knows which tree you were chopping, leaves shake down from that tree. If not, they fall from
	 *    just above the nest.
	 * 2. The nest lands with a little burst of leaves and glints.
	 * 3. If it's a clue nest and clueFinds is on, the gold clue flourish plays around you as well.
	 * WHY: Nests drop on the ground with only a sound, so they're easy to miss. This makes the surprise visible.
	 * PRE: Client thread.
	 * POST: Particles may be added.
	 * RETURN: Nothing.
	 * THROWS: Nothing; anything unexpected is caught and logged by safely().
	 */
	@Subscribe
	public void onItemSpawned(ItemSpawned event)
	{
		safely("onItemSpawned", () ->
		{
			TileItem item = event.getItem();
			Tile tile = event.getTile();
			Integer chopped = xpTick.get(Skill.WOODCUTTING);
			int tick = client.getTickCount();
			if (item == null || tile == null || tile.getLocalLocation() == null || chopped == null
				|| tick - chopped > NEST_TICKS || !effectsOn() || !config.birdNests())
			{
				return;
			}
			String name = itemName(item.getId());
			LocalPoint p = tile.getLocalLocation();
			if (!Workplaces.isNest(name) || !near(p, NEST_REACH))
			{
				return;
			}
			double[] tree = sourceActivity == Activity.WOODCUTTING && sourceSeen != null
				&& tick - sourceTick <= SOURCE_TICKS ? sourceSeen : null;
			useView();
			workplace.nestFall(tree != null ? tree[SEEN_MID_X] : p.getX(),
				tree != null ? tree[SEEN_MID_Y] : p.getY(), p.getX(), p.getY(), config.amount().getScale());
			if (Workplaces.isClueFind(name) && config.clueFinds())
			{
				LocalPoint at = client.getLocalPlayer().getLocalLocation();
				workplace.clueFind(at.getX(), at.getY(), config.amount().getScale());
			}
		});
	}

	/**
	 * WHAT: Celebrates a clue found while skilling arriving in your pack.
	 * FUNCTION: In order:
	 * 1. If clueFinds is off, effects are off, or you're not in the world, it doesn't claim the item.
	 * 2. It checks you're actually skilling: either you got XP very recently, or you're in the middle of an action. If
	 *    neither, the clue came from somewhere else (the bank, a trade) and it isn't claimed.
	 * 3. The skill's XP is marked as already shown, so a bag can't replay an ore for it.
	 * 4. The gold flourish plays around you.
	 * 5. With item pops on, a "+1 Clue geode (hard)" style pop shows over you.
	 * WHY: A clue geode, bottle or scroll box is a moment worth noticing, not just another item on your ore pile.
	 * PRE: Client thread. count is how many arrived; name is the item's name.
	 * POST: matchedXp may be set; particles and a pop may be added.
	 * RETURN: true when it was shown here, so nothing else handles it again
	 * THROWS: Nothing.
	 */
	private boolean clueFind(int itemId, String name, int count, int tick)
	{
		Player player = client.getLocalPlayer();
		if (!effectsOn() || !config.clueFinds() || player == null || player.getLocalLocation() == null)
		{
			return false;
		}
		Skill skill = skillNear(tick);
		if (skill == null && player.getAnimation() == NOT_ANIMATING)
		{
			// Not skilling: a bank withdrawal or a trade, not a find.
			return false;
		}
		if (skill != null)
		{
			markMatched(skill, tick);
		}
		LocalPoint at = player.getLocalLocation();
		useView();
		workplace.clueFind(at.getX(), at.getY(), config.amount().getScale());
		if (config.itemPops())
		{
			overlay.addPop(new EffectsOverlay.Pop(itemId, "+" + Math.max(1, count) + " " + name, at.getX(), at.getY(),
				viewOf(player).getPlane(), seconds()));
		}
		return true;
	}

	/**
	 * WHAT: Listens to chat for what you got, and for a pet.
	 * FUNCTION: Only lines from the game count, never what a player says. A line such as "You get some yew logs."
	 * is kept in chatItem with its skill and tick (see CatchLines). A pet message plays petMoment(), when effects
	 * and petMoments are on.
	 * WHY: With a log basket, fish barrel or bag open the item never reaches your pack, and the line is the only
	 * thing that says what it was. The game only announces a pet in chat, too.
	 * PRE: Client thread.
	 * POST: chatItem may have a new entry; particles and a pop may be added and an encore queued.
	 * RETURN: Nothing.
	 * THROWS: Nothing; anything unexpected is caught and logged by safely().
	 */
	@Subscribe
	public void onChatMessage(ChatMessage event)
	{
		safely("onChatMessage", () ->
		{
			boolean fromGame = event.getType() == ChatMessageType.GAMEMESSAGE;
			if (!fromGame && event.getType() != ChatMessageType.SPAM)
			{
				return;
			}
			Skill skill = CatchLines.skillOf(event.getMessage());
			if (skill != null)
			{
				chatItem.put(skill, Spots.tile(CatchLines.itemIn(event.getMessage()), client.getTickCount()));
			}
			if (fromGame && Workplaces.isPetMessage(event.getMessage()) && effectsOn() && config.petMoments())
			{
				petMoment();
			}
		});
	}

	/**
	 * WHAT: Plays the full pet celebration around you.
	 * FUNCTION: In order:
	 * 1. If you're not in the world, it stops.
	 * 2. The rainbow-and-pink burst plays where you stand.
	 * 3. A second burst (the "encore") is queued for PET_ENCORE_SECONDS later. It plays wherever you are by then, and
	 *    only if effects are still on.
	 * 4. With item pops on, a "New pet!" pop shows over you.
	 * WHY: The real chat message and the panel's preview both use this, so they always match.
	 * PRE: Client thread.
	 * POST: Particles and a pop may be added and an encore queued.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void petMoment()
	{
		Player player = client.getLocalPlayer();
		if (player == null || player.getLocalLocation() == null)
		{
			return;
		}
		LocalPoint at = player.getLocalLocation();
		useView();
		workplace.petMoment(at.getX(), at.getY(), config.amount().getScale());
		later.add(new Later(seconds() + PET_ENCORE_SECONDS, () ->
		{
			Player now = client.getLocalPlayer();
			if (now != null && now.getLocalLocation() != null && effectsOn())
			{
				workplace.petMoment(now.getLocalLocation().getX(), now.getLocalLocation().getY(),
					config.amount().getScale());
			}
		}));
		if (config.itemPops())
		{
			overlay.addPop(new EffectsOverlay.Pop(NO_ITEM, PET_TEXT, at.getX(), at.getY(),
				viewOf(player).getPlane(), seconds()));
		}
	}

	/**
	 * WHAT: Remembers the spot you're working on, for the gentle in-between effect.
	 * FUNCTION: It stores three things, plus the time right now:
	 * - what kind of place it is (star, roots, boulder, Zalcano rock),
	 * - where it is,
	 * - the star's size (only used for stars).
	 * workplaceAmbient() reads these every couple of ticks.
	 * WHY: XP only comes every few ticks. Remembering the spot lets a small effect keep playing there in the gaps.
	 * PRE: Client thread. kind is not null; tier is a star's size, or any value for other kinds.
	 * POST: The spot is remembered.
	 * RETURN: Nothing.
	 * THROWS: NullPointerException if kind is null.
	 */
	private void rememberAmbient(WorkplaceEffects.Ambient kind, double x, double y, int tier)
	{
		ambientKind = Checks.notNull(kind, "kind");
		ambientX = x;
		ambientY = y;
		ambientTier = tier;
		ambientTime = seconds();
	}

	/**
	 * WHAT: Keeps a gentle effect going at the star, roots, boulder or Zalcano rock you're working, between XP drops.
	 * FUNCTION: Called every tick, but most ticks it returns straight away. In order:
	 * 1. It only runs every AMBIENT_EVERY_TICKS ticks, when a spot is remembered and effects are on.
	 * 2. If it's been longer than AMBIENT_SECONDS since you last got XP there, or you walked more than AMBIENT_REACH
	 *    tiles away, the spot is forgotten.
	 * 3. If you're standing still (not mid-action), or that place's switch is off, it skips this time.
	 * 4. Otherwise the gentle effect plays at the spot.
	 * WHY: Without it, these spots looked frozen between swings. It's the same idea as the in-between effects the
	 * skills already have.
	 * PRE: Client thread; called every tick.
	 * POST: Particles may be added; the spot may be forgotten.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void workplaceAmbient(Player player, int tick)
	{
		WorkplaceEffects.Ambient kind = ambientKind;
		if (kind == null || tick % AMBIENT_EVERY_TICKS != 0 || !effectsOn())
		{
			return;
		}
		if (seconds() - ambientTime > AMBIENT_SECONDS || !withinTiles(ambientX, ambientY, AMBIENT_REACH))
		{
			ambientKind = null;
			return;
		}
		if (player.getAnimation() == NOT_ANIMATING || !ambientOn(kind))
		{
			return;
		}
		useView();
		workplace.ambient(kind, ambientX, ambientY, ambientTier, config.amount().getScale());
	}

	/**
	 * WHAT: Tells you whether a place's in-between effect is allowed to play.
	 * FUNCTION: Each kind follows the switch for its main effect:
	 * - A star follows starSparkle.
	 * - Roots (plain or glowing) follow forestryEvents.
	 * - The boulder follows volcanicMine.
	 * - A Zalcano rock follows zalcanoEffects.
	 * WHY: Turning a place's effect off should make it fully quiet, including the gaps.
	 * PRE: kind is not null.
	 * POST: Nothing changes.
	 * RETURN: true when it may play
	 * THROWS: NullPointerException if kind is null.
	 */
	private boolean ambientOn(WorkplaceEffects.Ambient kind)
	{
		switch (Checks.notNull(kind, "kind"))
		{
			case STAR:
				return config.starSparkle();
			case ROOTS:
			case GLOWING_ROOTS:
				return config.forestryEvents();
			case BOULDER:
				return config.volcanicMine();
			default:
				return config.zalcanoEffects();
		}
	}

	/**
	 * WHAT: Tells you whether a spot is within some tiles of you, measured in a straight line.
	 * FUNCTION: It measures the straight-line distance from you to the spot, turns it into tiles (dividing by
	 * TILE_SIZE) and compares that with reach. If you're not in the world, the answer is no.
	 * WHY: Remembered spots (a star that's gone, the in-between spot) are stored as plain numbers, not as game
	 * locations, so this works with those directly.
	 * PRE: Client thread.
	 * POST: Nothing changes.
	 * RETURN: true when within reach (false when you're not in the world)
	 * THROWS: Nothing.
	 */
	private boolean withinTiles(double x, double y, int reach)
	{
		Player player = client.getLocalPlayer();
		LocalPoint at = player == null ? null : player.getLocalLocation();
		return at != null && Math.hypot(at.getX() - x, at.getY() - y) / TILE_SIZE <= reach;
	}

	/**
	 * WHAT: The panel's "Preview lucky find" button.
	 * FUNCTION: Each press plays the next lucky find, going round in a loop:
	 * 1. A nest falling one tile in front of you.
	 * 2. The gold clue flourish around you.
	 * 3. The full pet celebration, encore and all.
	 * It does nothing if you're not logged in or effects are off.
	 * WHY: Nests, clues and pets are rare, so this is the only easy way to see what they look like.
	 * PRE: Any thread; it hops over to the client thread itself.
	 * POST: The effect plays.
	 * RETURN: Nothing.
	 * THROWS: Nothing; anything unexpected is caught and logged by safely(), through onClientThread().
	 */
	void previewLucky()
	{
		onClientThread("previewLucky", () ->
		{
			Player player = client.getLocalPlayer();
			if (client.getGameState() != GameState.LOGGED_IN || player == null
				|| player.getLocalLocation() == null || !effectsOn())
			{
				return;
			}
			useView();
			double[] face = facing();
			LocalPoint at = player.getLocalLocation();
			double x = at.getX() + face[0] * TILE_SIZE;
			double y = at.getY() + face[1] * TILE_SIZE;
			double amount = config.amount().getScale();
			int demo = Math.floorMod(luckyDemo++, LUCKY_DEMOS);
			if (demo == 0)
			{
				workplace.nestFall(x, y, x, y, amount);
			}
			else if (demo == 1)
			{
				workplace.clueFind(at.getX(), at.getY(), amount);
			}
			else
			{
				petMoment();
			}
		});
	}

	// ---- Panel actions (called on the Swing thread) ----------------------------------------

	/**
	 * WHAT: Plays any activity's effect for the panel's Preview buttons.
	 * FUNCTION: A switch picks a sample item for each activity, like ItemID.YEW_LOGS for Woodcutting, and calls
	 * play() with it. Some samples include what was used, so ingredients fly too. Agility calls agility(46), and
	 * Spellcasting cycles through five spells with spellDemo. forceRare is cleared at the end, so a preview that never
	 * rolls can't make the next real item rare.
	 * WHY: So you can see and tune every effect without going out to train each skill.
	 * PRE: Any thread; it hops to the client thread. Does nothing when you're not logged in.
	 * POST: The effect plays.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void preview(Activity activity)
	{
		onClientThread("preview", () ->
		{
			if (client.getGameState() != GameState.LOGGED_IN)
			{
				forceRare = false;
				return;
			}
			// You asked to see it, so a fight doesn't hold it back.
			foughtTick = -FIGHT_TICKS;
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
					play(activity, ItemID.DRAGON_BONES, "Dragon bones", Collections.emptyList(),
						findObject("altar"), 1);
					break;
				case ALCHING:
					play(activity, ItemID.COINS, "Coins", Arrays.asList(ItemID.RUNE_PLATEBODY, ItemID.NATURERUNE),
						null, 39000);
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
					play(activity, ItemID.SAILING_SMALL_SHIPWRECK_SALVAGE, "Small salvage",
						Collections.emptyList(), null, 1);
					break;
				case COOKING:
					play(activity, ItemID.SHARK, "Shark", Collections.emptyList(), null, 1);
					break;
				case SPELLCASTING:
				{
					// Each press plays the next spell in SPELL_DEMOS.
					int[] demo = SPELL_DEMOS[spellDemo++ % SPELL_DEMOS.length];
					List<Integer> used = new ArrayList<>();
					for (int i = 1; i < demo.length; i++)
					{
						used.add(demo[i]);
					}
					boolean bolts = demo[0] == ItemID.XBOWS_CROSSBOW_BOLTS_ADAMANTITE_TIPPED_RUBY_ENCHANTED;
					play(activity, demo[0], itemName(demo[0]), used, null, bolts ? BOLTS_PER_CAST : 1);
					break;
				}
				default:
					play(activity, ItemID.UNSTRUNG_YEW_LONGBOW, "Yew longbow (u)", Collections.emptyList(), null, 1);
					break;
			}
			// A preview that didn't reach rollRare() mustn't leave the next real item forced rare.
			forceRare = false;
		});
	}

	/**
	 * WHAT: Clears everything, for the panel's button.
	 * FUNCTION: It hops to the client thread with onClientThread() and runs clearAll() there.
	 * WHY: A quick way to tidy up, for a screenshot or when things get busy.
	 * PRE: Any thread; it hops to the client thread.
	 * POST: Everything is cleared.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void clearFromPanel()
	{
		onClientThread("clearFromPanel", this::clearAll);
	}

	/**
	 * WHAT: Pauses or resumes new effects.
	 * FUNCTION: It stores it and refreshes the panel.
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
	 * WHAT: Whether effects are paused.
	 * FUNCTION: It answers whether effects are paused.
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
	 * WHAT: The activity showing right now.
	 * FUNCTION: It hands back the name of the activity showing right now.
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
	 * FUNCTION: It hands back how many items are on the current pile.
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
	 * WHAT: A tip for the panel, or "" if there isn't one.
	 * FUNCTION: It hands back the tip for the panel, or "" when there isn't one.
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
	 * WHAT: Sets the panel's tip.
	 * FUNCTION: Only if the text changed does it store it and refresh the panel.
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
	 * WHAT: Whether you carry the bag for a skill.
	 * FUNCTION: It checks every item in lastInventory with isBag().
	 * WHY: The bag tip should only show when one is really there, and the herb sack fallback only runs with one.
	 * PRE: Client thread.
	 * POST: Nothing changes.
	 * RETURN: true when you carry one
	 * THROWS: IllegalStateException, naming the id, if the game can't read an item or object this looks up.
	 */
	private boolean carriesBag(Skill skill)
	{
		if (lastInventory == null)
		{
			return false;
		}
		for (int id : lastInventory.keySet())
		{
			if (isBag(skill, itemName(id)))
			{
				return true;
			}
		}
		return false;
	}

	/**
	 * WHAT: Whether an item is a skill's bag.
	 * FUNCTION: A switch on the skill: "basket" for Woodcutting, "fish barrel" or "fish sack" for Fishing, "coal
	 * bag" or "gem bag" for Mining, and "herb sack" for Farming.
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
		String n = name.toLowerCase(Locale.ROOT);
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
	 * WHAT: The tip when your items are all going into a bag.
	 * FUNCTION: A switch picks the right sentence for each skill.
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
	 * WHAT: How many items the current pile can hold.
	 * FUNCTION: It hands back how many items the current pile can hold.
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
	 * WHAT: Clears every pile gently.
	 * FUNCTION: piles.clearAll() has the things leave one by one from the top, then the panel refreshes.
	 * WHY: Used when a pile setting or the look changes. Logging out and map loads use clearAll()
	 * instead, which is instant.
	 * PRE: Client thread.
	 * POST: The piles are going and the plugin has forgotten them; the panel is updated.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void clearPile()
	{
		if (piles != null)
		{
			piles.clearAll(seconds());
		}
		statusCount = 0;
		overlay.setPileLabels(Collections.emptyList());
		refreshPanel();
	}

	/**
	 * WHAT: Clears everything straight away.
	 * FUNCTION: props.clear(null) and overlay.clear() remove everything at once, then the piles, status, star and
	 * trap are reset.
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
		if (piles != null)
		{
			piles.forget();
		}
		later.clear();
		lastActivity = null;
		starId = NO_STAR;
		starGone = null;
		lastTrapAt = null;
		status = "";
		statusCount = 0;
		refreshPanel();
	}

	/**
	 * WHAT: Updates what the panel says is playing.
	 * FUNCTION: status is the activity's name, and for gathering statusCount and statusCap come from the current
	 * pile: how many things lie on it, and how many fit.
	 * WHY: Called after every effect, so the panel always shows what just played.
	 * PRE: Client thread.
	 * POST: The status is set and the panel refreshed.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void updateStatus(Activity activity)
	{
		status = activity.getDisplayName();
		Pile pile = piles == null ? null : piles.last();
		boolean shown = activity.isGathering() && pile != null && pile.activity == activity;
		statusCount = shown ? pile.resting.size() : 0;
		// A container may have room for fewer than the setting allows.
		statusCap = shown ? pile.mostShown : activity.isGathering() ? config.pileSize().getCount() : 0;
		refreshPanel();
	}

	/**
	 * WHAT: Asks the panel to redraw.
	 * FUNCTION: SwingUtilities.invokeLater(p::refresh) runs it on the Swing thread.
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
			SwingUtilities.invokeLater(() -> safely("panel refresh", p::refresh));
		}
	}

	/**
	 * WHAT: The current time in seconds.
	 * FUNCTION: System.nanoTime() / 1e9 turns nanoseconds into seconds.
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
