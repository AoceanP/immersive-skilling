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

import com.immersiveskilling.kit.core.Motion;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.LayoutManager;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BooleanSupplier;
import java.util.function.IntSupplier;
import java.util.function.Supplier;
import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSlider;
import javax.swing.ScrollPaneConstants;
import javax.swing.Scrollable;
import javax.swing.SwingConstants;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.DynamicGridLayout;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.PluginPanel;
import net.runelite.client.util.LinkBrowser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * WHAT: The sidebar panel with the status card, a card per skill, and the options.
 * FUNCTION: The constructor builds every card once. Each switch and selector adds a small job to refreshers that
 * updates it from the settings, so refresh() just runs them all and then updates the status card from the plugin.
 * Clicking a control writes straight to configManager, so the panel and RuneLite's settings always agree.
 * WHY: RuneLite's own settings list is long and plain. The panel puts the same settings into tidy cards with real
 * switches, shows what the plugin is doing right now, and lets you preview any effect where you stand without
 * having to go and train the skill.
 * PRE: Built and refreshed on the Swing thread. The plugin calls refresh() through invokeLater.
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: Nothing.
 */
class ImmersiveSkillingPanel extends PluginPanel
{
	/** Logs at debug level only, as the Plugin Hub asks. */
	private static final Logger LOG = LoggerFactory.getLogger(ImmersiveSkillingPanel.class);

	/**
	 * WHAT: The GitHub page for new issues; Report bug and Suggest open it.
	 * WHY: Keeping the colours and link in one place makes the whole panel look consistent.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	private static final String ISSUES_LINK = "https://github.com/AoceanP/immersive-skilling/issues/new";
	/**
	 * WHAT: The background colour of every card.
	 * WHY: Keeping the colours and link in one place makes the whole panel look consistent.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	private static final Color CARD_COLOUR = ColorScheme.DARKER_GRAY_COLOR;
	/**
	 * WHAT: The darker colour behind buttons, selectors and the progress bar.
	 * WHY: Keeping the colours and link in one place makes the whole panel look consistent.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	private static final Color SLOT_COLOUR = new Color(22, 22, 22);
	/**
	 * WHAT: The colour for titles and button text.
	 * WHY: Keeping the colours and link in one place makes the whole panel look consistent.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	private static final Color TEXT_COLOUR = Color.WHITE;
	/**
	 * WHAT: The colour for setting names and normal small text.
	 * WHY: Keeping the colours and link in one place makes the whole panel look consistent.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	private static final Color MUTED_COLOUR = new Color(168, 168, 168);
	/**
	 * WHAT: The colour for hints and the quietest text.
	 * WHY: Keeping the colours and link in one place makes the whole panel look consistent.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	private static final Color SUBTLE_COLOUR = new Color(118, 118, 118);
	/** The gap between two side-by-side buttons, in pixels. */
	private static final int BUTTON_GAP = 4;
	/** The gap between a row's label and its value, in pixels. */
	private static final int ROW_GAP = 6;
	/**
	 * WHAT: How far a percent slider moves per step.
	 * FUNCTION: The slider snaps to multiples of this.
	 * WHY: Sizes land on round numbers like 75% or 120%.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	private static final int SLIDER_STEP = 5;
	/**
	 * WHAT: The gap between a control's label and the control under it, in pixels.
	 * FUNCTION: Used by the button rows and the slider.
	 * WHY: Keeps every labelled control spaced the same.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	private static final int LABEL_GAP = 3;
	/** The plugin's name, for the panel header and dialog titles. */
	private static final String PLUGIN_TITLE = "Immersive Skilling";
	/**
	 * WHAT: The colour for "on": switches, "showing", and finished goals.
	 * WHY: Keeping the colours and link in one place makes the whole panel look consistent.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	private static final Color GREEN_COLOUR = new Color(96, 220, 140);
	/** A button under the mouse, the chosen option in a selector, an off switch, and the pile bar's fill. */
	private static final Color HOVER_COLOUR = new Color(44, 44, 44);
	private static final Color CHOSEN_COLOUR = new Color(88, 62, 28);
	private static final Color OFF_COLOUR = new Color(70, 70, 70);
	private static final Color FILL_COLOUR = new Color(160, 110, 60);
	/** How round the corners are on cards, selector bars and buttons. */
	private static final int CARD_ROUND = 12;
	private static final int BAR_ROUND = 10;
	private static final int BUTTON_ROUND = 8;
	/** How round they are on the square of a rare find's colour. */
	private static final int SWATCH_ROUND = 4;
	/** How big the square of a rare find's colour is. */
	private static final int SWATCH_SIZE = 10;
	/**
	 * WHAT: RuneLite's orange, for Show/Hide, the chosen option and "paused".
	 * WHY: Keeping the colours and link in one place makes the whole panel look consistent.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	private static final Color ORANGE_COLOUR = ColorScheme.BRAND_ORANGE;

	private final ImmersiveSkillingPlugin plugin;
	private final ImmersiveSkillingConfig config;
	private final ConfigManager configManager;
	/**
	 * WHAT: One small update job per control.
	 * FUNCTION: Every control adds one with refreshers.add(...) when it's built.
	 * WHY: Each control registers its own refresher when it's built, so refresh() can update everything without
	 * knowing about every control by name.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	private final List<Runnable> refreshers = new ArrayList<>();

	private final JLabel statusTitle = bold("Nothing showing yet", TEXT_COLOUR);
	private final JLabel statusState = small("", GREEN_COLOUR);
	private final JLabel statusDetail = small("Start skilling, or try a Preview.", SUBTLE_COLOUR);
	private final Bar statusBar = new Bar();
	private final JLabel pauseButton;
	private final RoundPanel statusCard = new RoundPanel(new DynamicGridLayout(0, 1, 0, 4), CARD_COLOUR, CARD_ROUND);

	/**
	 * WHAT: Builds the whole panel.
	 * FUNCTION: It stacks the cards into a DynamicGridLayout one after another: the header with toggle("enabled",
	 * ...), the status card, a skillCard(...) per skill, the Minigames and Rare moments cards, General, Just for
	 * fun, then the feedback buttons. All of that goes into a ScrollStack inside a JScrollPane so it scrolls, and
	 * refresh() fills in the current values.
	 * WHY: Built once when the plugin starts; after that only refresh() runs.
	 * PRE: Swing thread. plugin, config and configManager are the running plugin's.
	 * POST: The panel is ready to show in the sidebar.
	 * RETURN: Nothing (a constructor).
	 * THROWS: Nothing.
	 */
	ImmersiveSkillingPanel(ImmersiveSkillingPlugin plugin, ImmersiveSkillingConfig config, ConfigManager configManager)
	{
		super(false);
		this.plugin = plugin;
		this.config = config;
		this.configManager = configManager;
		setLayout(new BorderLayout());
		setBackground(ColorScheme.DARK_GRAY_COLOR);

		JPanel stack = new JPanel(new DynamicGridLayout(0, 1, 0, 6));
		stack.setBackground(ColorScheme.DARK_GRAY_COLOR);
		stack.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

		// Header: title, what it is, and the switch for everything.
		JPanel header = new JPanel(new BorderLayout(ROW_GAP, 0));
		header.setOpaque(false);
		JPanel titles = new JPanel(new GridLayout(2, 1));
		titles.setOpaque(false);
		titles.add(bold(PLUGIN_TITLE, TEXT_COLOUR));
		titles.add(small("Visual only. Only you can see it.", SUBTLE_COLOUR));
		header.add(titles, BorderLayout.CENTER);
		header.add(toggle(config::enabled, () -> configManager.setConfiguration(ImmersiveSkillingConfig.CONFIG_GROUP,
			"enabled", !config.enabled())), BorderLayout.EAST);
		stack.add(header);
		stack.add(lookButton());

		// What's showing now.
		statusCard.setBorder(BorderFactory.createEmptyBorder(7, 8, 8, 8));
		JPanel statusTop = new JPanel(new BorderLayout(ROW_GAP, 0));
		statusTop.setOpaque(false);
		statusTop.add(statusTitle, BorderLayout.CENTER);
		statusState.setHorizontalAlignment(SwingConstants.RIGHT);
		statusTop.add(statusState, BorderLayout.EAST);
		statusCard.add(statusTop);
		statusCard.add(statusDetail);
		// In a holder, so the hidden bar takes no space (the grid keeps a row for hidden children).
		JPanel barHolder = new JPanel(new BorderLayout());
		barHolder.setOpaque(false);
		barHolder.add(statusBar, BorderLayout.CENTER);
		statusCard.add(barHolder);
		JPanel statusButtons = new JPanel(new GridLayout(1, 2, BUTTON_GAP, 0));
		statusButtons.setOpaque(false);
		statusButtons.add(button("Clear props", "Remove every pile and prop now", plugin::clearFromPanel));
		pauseButton = button("Pause", "Stop new effects for now", () -> plugin.setPaused(!plugin.isPaused()));
		statusButtons.add(pauseButton);
		statusCard.add(statusButtons);
		stack.add(statusCard);

		stack.add(skillCard("Woodcutting", "Log pile and flying wood chips", Activity.WOODCUTTING,
			row("Log pile", "logPile", config::logPile),
			row("Wood chips", "woodChips", config::woodChips),
			row("Tree falls", "treeFall", config::treeFall),
			button("Preview tree falling", "Plays the stump puff and falling leaves in front of you",
				() -> plugin.previewDepletion(Activity.WOODCUTTING))));
		stack.add(skillCard("Fishing", "A basket that fills as you fish", Activity.FISHING,
			row("Catch basket", "catchBasket", config::catchBasket),
			row("Splashes", "splashes", config::splashes)));
		stack.add(skillCard("Mining", "Ore chunks, dust and sparks", Activity.MINING,
			row("Ore chunks", "oreChunks", config::oreChunks),
			row("Dust and sparks", "dustSparks", config::dustSparks),
			row("Rock crumbles", "rockCrumble", config::rockCrumble),
			button("Preview rock crumbling", "Plays the rock crumbling into stones and dust in front of you",
				() -> plugin.previewDepletion(Activity.MINING))));
		stack.add(metalCard());
		stack.add(skillCard("Fletching", "The finished item and shavings", Activity.FLETCHING,
			row("Finished item", "fletchedItem", config::fletchedItem),
			row("Ingredients fly in", "fletchIngredients", config::fletchIngredients),
			row("Shavings", "shavings", config::shavings)));
		stack.add(skillCard("Firemaking", "The log lands on the fire", Activity.FIREMAKING,
			row("Log into the fire", "tossedLog", config::tossedLog),
			row("Embers", "fireEmbers", config::fireEmbers)));
		stack.add(skillCard("Cooking", "Steam, sizzle and cooked food", Activity.COOKING,
			row("Steam and sizzle", "cookSteam", config::cookSteam),
			row("Cooked food", "cookedItem", config::cookedItem),
			row("Burnt smoke", "burntSmoke", config::burntSmoke)));
		stack.add(skillCard("Runecraft", "Runes burst out of the altar", Activity.RUNECRAFT,
			row("Rune burst", "runeBurst", config::runeBurst),
			row("Glints", "runeGlints", config::runeGlints)));
		stack.add(skillCard("Thieving", "Loot flies to you, with glints", Activity.THIEVING,
			row("Loot flight", "lootFlight", config::lootFlight),
			row("Glints", "lootGlints", config::lootGlints)));
		stack.add(skillCard("Herblore", "Potions bubble, herbs leaf", Activity.HERBLORE,
			row("Finished item", "herbItem", config::herbItem),
			row("Ingredients fly in", "herbIngredients", config::herbIngredients),
			row("Cleaned herbs", "cleanedHerbs", config::cleanedHerbs),
			row("Bubbles and leaves", "bubbles", config::bubbles)));
		stack.add(skillCard("Crafting", "Gems glint, the rest gives dust", Activity.CRAFTING,
			row("Finished item", "craftedItem", config::craftedItem),
			row("Ingredients fly in", "craftIngredients", config::craftIngredients),
			row("Glints and dust", "craftGlints", config::craftGlints)));
		stack.add(skillCard("Prayer", "Bones on the altar, rising light", Activity.PRAYER,
			row("Bone offering", "offeredBone", config::offeredBone),
			row("Rising light", "prayerLight", config::prayerLight)));
		stack.add(skillCard("Magic", "Alching, enchants and more", Activity.ALCHING,
			row("Green flash", "alchFlash", config::alchFlash),
			row("Coin shower", "alchCoins", config::alchCoins),
			row("Enchanting", "enchantGlow", config::enchantGlow),
			row("Superheat", "superheatMelt", config::superheatMelt),
			row("Plank Make", "plankMake", config::plankMake),
			row("String Jewellery", "stringJewellery", config::stringJewellery),
			button("Preview a spell",
			"Plays Superheat, Plank Make, enchanted bolts, an enchanted ring and String Jewellery in turn",
				() -> plugin.preview(Activity.SPELLCASTING))));
		stack.add(skillCard("Farming", "Harvests pile up beside you", Activity.FARMING,
			row("Harvest pile", "harvestPile", config::harvestPile),
			row("Soil", "soilPuffs", config::soilPuffs)));
		stack.add(skillCard("Hunter", "Your catch flies to you", Activity.HUNTER,
			row("Catch flight", "huntCatch", config::huntCatch),
			row("Puffs", "huntPuffs", config::huntPuffs)));
		stack.add(skillCard("Agility", "Dust where you land, and XP", Activity.AGILITY,
			row("Landing dust", "landingDust", config::landingDust),
			row("XP pops", "agilityPops", config::agilityPops)));
		stack.add(skillCard("Construction", "The plank flies into place", Activity.CONSTRUCTION,
			row("Plank flight", "plankFlight", config::plankFlight),
			row("Dust and sparks", "buildDust", config::buildDust)));
		stack.add(skillCard("Sailing", "Salvage, sorting and cargo", Activity.SAILING,
			row("Salvage haul", "salvageHaul", config::salvageHaul),
			row("Spray", "seaSpray", config::seaSpray),
			row("Cargo delivery", "cargoFlight", config::cargoFlight)));
		stack.add(fold("Shooting Stars", "Sparkle, shrink, crumble",
			row("Star sparkle", "starSparkle", config::starSparkle),
			row("Star shrinks", "starShrink", config::starShrink),
			row("Star crumbles", "starCrumble", config::starCrumble),
			button("Preview star", "Each press plays the next: sparkle, shrink, crumble",
				plugin::previewStar)));
		stack.add(fold("Forestry", "Events, rewards, moments",
			row("Event effects", "forestryEvents", config::forestryEvents),
			row("Rewards and hand-ins", "forestryRewards", config::forestryRewards),
			row("Event moments", "forestryMoments", config::forestryMoments),
			button("Preview event", "Each press plays the next Forestry event in front of you",
				plugin::previewForestry)));
		stack.add(fold("Lucky finds", "Nests, clues, pets",
			row("Bird nests", "birdNests", config::birdNests),
			row("Clue finds", "clueFinds", config::clueFinds),
			row("Pet moments", "petMoments", config::petMoments),
			button("Preview lucky find", "Each press plays the next: a nest, a clue, a pet",
				plugin::previewLucky)));
		stack.add(fold("Minigames", "Hand-ins, sack, Foundry, VM, Zalcano",
			row("Hand-ins", "depositFlight", config::depositFlight),
			row("Sack haul", "sackHaul", config::sackHaul),
			row("Giants' Foundry", "foundryWork", config::foundryWork),
			row("Volcanic Mine", "volcanicMine", config::volcanicMine),
			row("Zalcano", "zalcanoEffects", config::zalcanoEffects),
			row("Mastering Mixology", "mixologyEffects", config::mixologyEffects),
			row("Sepulchre coffins", "sepulchreLoot", config::sepulchreLoot),
			row("Tithe Farm", "titheFarm", config::titheFarm),
			row("Hunters' Rumours", "hunterRumours", config::hunterRumours),
			button("Preview minigame", "Each press plays the next: boulder, Zalcano, Mixology machines, coffin, Tithe "
				+ "Farm, rumour", plugin::previewMinigame),
			button("Preview Foundry", "Plays a trip hammer strike in front of you", plugin::previewFoundry),
			button("Preview at your feet", "Plays a pay-dirt hand-in where you stand", plugin::previewDeposit)));

		stack.add(rareCard());

		RoundPanel general = card();
		general.add(bold("General", TEXT_COLOUR));
		// Pile settings first, together, then the effects themselves.
		general.add(segmented("Pile size", "pileSize", ImmersiveSkillingConfig.PileSize.values(), config::pileSize));
		general.add(row("Piles for made items", "productionPiles", config::productionPiles));
		general.add(segmented("Clear piles when", "clearWhen", ImmersiveSkillingConfig.ClearWhen.values(),
			config::clearWhen));
		general.add(segmented("Piles fade after", "pileFade", ImmersiveSkillingConfig.PileFade.values(),
			config::pileFade));
		general.add(row("Pile count on hover", "pileHover", config::pileHover));
		general.add(row("Item pops", "itemPops", config::itemPops));
		general.add(slider("Pop size", "popScale", ImmersiveSkillingConfig.POP_SCALE_MIN,
			ImmersiveSkillingConfig.POP_SCALE_MAX, config::popScale));
		general.add(segmented("Pops appear", "popPlace", ImmersiveSkillingConfig.PopPlace.values(), config::popPlace));
		general.add(row("Pop icon", "popIcon", config::popIcon));
		general.add(row("Pop text", "popText", config::popText));
		general.add(row("Quiet in combat", "quietInCombat", config::quietInCombat));
		general.add(segmented("Effect amount", "amount", ImmersiveSkillingConfig.Amount.values(), config::amount));
		general.add(row("Ground rings", "groundRings", config::groundRings));
		general.add(row("Level-up moments", "levelUpMoments", config::levelUpMoments));
		general.add(button("Preview level-up", "Plays a level-up moment where you stand", plugin::previewLevelUp));

		stack.add(general);

		RoundPanel fun = card();
		fun.add(bold("Just for fun", TEXT_COLOUR));
		fun.add(small("Extras, off until you turn them on", MUTED_COLOUR));
		fun.add(row("Imp collects piles", "impCollector", config::impCollector));
		fun.add(button("Preview imp", "An imp collects a pile in front of you", plugin::previewImp));
		stack.add(fun);

		JPanel feedback = new JPanel(new GridLayout(1, 2, BUTTON_GAP, 0));
		feedback.setOpaque(false);
		feedback.add(button("Report bug", "Opens the plugin's GitHub page to report a bug",
			() -> LinkBrowser.browse(bugLink())));
		feedback.add(button("Suggest", "Opens the plugin's GitHub page to suggest a feature",
			() -> LinkBrowser.browse(ISSUES_LINK + "?labels=enhancement")));
		stack.add(feedback);

		// Seventeen cards don't fit any screen, so the panel scrolls; it always fills the sidebar's width.
		ScrollStack holder = new ScrollStack();
		holder.add(stack, BorderLayout.NORTH);
		JScrollPane scroll = new JScrollPane(holder, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
			ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
		scroll.setBorder(BorderFactory.createEmptyBorder());
		scroll.getVerticalScrollBar().setUnitIncrement(16);
		add(scroll, BorderLayout.CENTER);
		refresh();
	}

	/**
	 * WHAT: Updates every control and the status card.
	 * FUNCTION: It runs every refresher, sets the Pause button's text, and then picks what the status card says:
	 * "Effects are off" when config.enabled() is false, "Nothing showing yet" (or the plugin's hint) before
	 * anything plays, or the activity with "Pile: count / cap" and its bar. revalidate() and repaint() redraw it.
	 * WHY: Settings can change from the panel, from RuneLite's settings or from another device, and the plugin's
	 * state changes as you skill, so the panel redraws itself whenever either changes.
	 * PRE: Swing thread.
	 * POST: Every control shows the current value.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void refresh()
	{
		for (Runnable r : refreshers)
		{
			guarded("refresh", r);
		}
		String activity = plugin.getStatus();
		boolean paused = plugin.isPaused();
		boolean on = config.enabled();
		pauseButton.setText(paused ? "Resume" : "Pause");
		if (!on)
		{
			statusTitle.setText("Effects are off");
			statusState.setText("");
			statusDetail.setText("Turn them on with the switch above.");
			statusBar.setVisible(false);
			statusCard.outline(null);
		}
		else if (activity.isEmpty())
		{
			String hint = plugin.getHint();
			statusTitle.setText("Nothing showing yet");
			statusState.setText(paused ? "paused" : "");
			statusState.setForeground(ORANGE_COLOUR);
			// The tip is a sentence, so it wraps to the card's width instead of running off it.
			statusDetail.setText(hint.isEmpty() ? "Start skilling, or try a Preview."
				: "<html><body style='width:130px'>" + hint + "</body></html>");
			statusBar.setVisible(false);
			statusCard.outline(null);
		}
		else
		{
			statusTitle.setText(activity);
			statusState.setText(paused ? "paused" : "● showing");
			statusState.setForeground(paused ? ORANGE_COLOUR : GREEN_COLOUR);
			int count = plugin.getStatusCount();
			int cap = plugin.getStatusCap();
			statusDetail.setText(cap > 0 ? "Pile: " + count + " / " + cap : "Effects playing as you work");
			statusBar.setVisible(cap > 0);
			statusBar.setFill(cap > 0 ? count / (double) cap : 0);
			statusCard.outline(paused ? ORANGE_COLOUR : GREEN_COLOUR);
		}
		revalidate();
		repaint();
	}

	/**
	 * WHAT: The link for a new bug report, with questions filled in.
	 * FUNCTION: It writes the version and two questions into body, runs it through encode(), and adds it to the
	 * ISSUES_LINK link with ?labels=bug.
	 * WHY: Bug reports are far more useful when they say which version and which skill, so the form asks up front.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the full link
	 * THROWS: Nothing.
	 */
	static String bugLink()
	{
		String body = "Plugin version: " + ImmersiveSkillingPlugin.PLUGIN_VERSION + "\n\n"
			+ "What happened:\n\n"
			+ "Which skill and where (for example fishing from a boat):\n";
		return ISSUES_LINK + "?labels=bug&body=" + encode(body);
	}

	/**
	 * WHAT: Makes text safe to put in a link.
	 * FUNCTION: Letters, digits and -_.~ stay the same. Everything else becomes %XX using String.format("%%%02X",
	 * (int) c), which is how links carry spaces and line breaks.
	 * WHY: The bug report's questions contain spaces, colons and new lines, which would break the link. Written by
	 * hand so it needs no extra library.
	 * PRE: text is not null.
	 * POST: Nothing changes.
	 * RETURN: the encoded text
	 * THROWS: Nothing.
	 */
	static String encode(String text)
	{
		StringBuilder out = new StringBuilder();
		for (char c : text.toCharArray())
		{
			if ((c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9') || "-_.~".indexOf(c) >= 0)
			{
				out.append(c);
			}
			else
			{
				out.append(String.format("%%%02X", (int) c));
			}
		}
		return out.toString();
	}

	// ---- Building blocks ---------------------------------------------------------------------

	/**
	 * WHAT: A skill card with a Preview button at the bottom.
	 * FUNCTION: The skill's own item pops switch goes under the other switches, a "Preview at your feet" button
	 * at the bottom, and fold() turns it into a card.
	 * WHY: Every skill card works the same way, so they're all made here.
	 * PRE: Swing thread. rows are the card's switches and buttons.
	 * POST: The card's controls register their refreshers.
	 * RETURN: the card
	 * THROWS: Nothing.
	 */
	private RoundPanel skillCard(String title, String what, Activity activity, JComponent... rows)
	{
		List<JComponent> body = new ArrayList<>(Arrays.asList(rows));
		if (activity != Activity.AGILITY)
		{
			// With the other switches, above the preview buttons.
			body.add((int) body.stream().filter(r -> r instanceof JPanel).count(),
				activity == Activity.ALCHING ? popRow(activity, Activity.SPELLCASTING) : popRow(activity));
		}
		body.add(button("Preview at your feet", "Plays the effect where you stand, as if you'd just made one",
			() -> plugin.preview(activity)));
		return fold(title, what, body.toArray(new JComponent[0]));
	}

	/** The switch for a skill's own item pops. */
	private JPanel popRow(Activity... kinds)
	{
		List<Activity> all = Arrays.asList(kinds);
		JPanel r = row("Item pops", () -> !config.hiddenPops().containsAll(all), () ->
		{
			Set<Activity> hidden = new HashSet<>(config.hiddenPops());
			if (!hidden.addAll(all))
			{
				// They were all hidden already.
				hidden.removeAll(all);
			}
			configManager.setConfiguration(ImmersiveSkillingConfig.CONFIG_GROUP, "hiddenPops", hidden);
		});
		r.setToolTipText("Item pops under General has to be on too");
		return r;
	}

	/** The button that switches between the HD look and the original one. */
	private JLabel lookButton()
	{
		JLabel look = button("", "Switches between the HD look and the original one. Nothing else changes",
			() ->
			{
				configManager.setConfiguration(ImmersiveSkillingConfig.CONFIG_GROUP, "hdLook", !config.hdLook());
				refresh();
			});
		refreshers.add(() -> look.setText(config.hdLook() ? "Use original look" : "Use HD look"));
		return look;
	}

	/** One tile for each kind of rare find: its colour, its name, its odds and how many you have. */
	private JPanel rareKinds()
	{
		JPanel kinds = new JPanel(new DynamicGridLayout(0, 1, 0, 2));
		kinds.setOpaque(false);
		for (RareTier tier : RareTier.values())
		{
			RoundPanel tile = new RoundPanel(new BorderLayout(ROW_GAP, 0), SLOT_COLOUR, BUTTON_ROUND);
			tile.setBorder(BorderFactory.createEmptyBorder(4, 6, 4, 6));
			RoundLabel swatch = new RoundLabel("", SWATCH_ROUND);
			swatch.setBackground(new Color(tier.lightRgb));
			swatch.setPreferredSize(new Dimension(SWATCH_SIZE, SWATCH_SIZE));
			JLabel name = small(tier.getTitle(), TEXT_COLOUR);
			JLabel odds = small("", MUTED_COLOUR);
			JLabel count = small("", TEXT_COLOUR);
			JPanel right = new JPanel(new BorderLayout(ROW_GAP, 0));
			right.setOpaque(false);
			right.add(odds, BorderLayout.CENTER);
			right.add(count, BorderLayout.EAST);
			tile.add(swatch, BorderLayout.WEST);
			tile.add(name, BorderLayout.CENTER);
			tile.add(right, BorderLayout.EAST);
			kinds.add(tile);
			refreshers.add(() ->
			{
				boolean on = config.rareMoments() && (config.moreRareFinds() || tier == RareTier.GOLDEN);
				int found = plugin.getRareLog().count(tier);
				odds.setText(on ? tier.oddsText(config.rareChance().getOdds()) : "Off");
				count.setText(found == 0 ? "-" : String.valueOf(found));
				name.setForeground(on ? TEXT_COLOUR : SUBTLE_COLOUR);
				count.setForeground(found == 0 ? SUBTLE_COLOUR : TEXT_COLOUR);
			});
		}
		return kinds;
	}

	/**
	 * WHAT: The Rare moments card.
	 * FUNCTION: From top to bottom:
	 * 1. the Rare moments switch, How rare, More rare finds and a tile for each kind;
	 * 2. label and value rows for the total, this session and how many skills;
	 * 3. "By skill": one row per skill with a rare moment, most first, rebuilt on each refresh;
	 * 4. the goals, each showing "Done" in green or progress like "3 / 5";
	 * 5. the latest finds in their kind's colour, each with how long ago it was (RareLog.ago());
	 * 6. "Preview a rare one", then "Reset session" and "Clear log", which both ask you to confirm first.
	 * foldWith() turns it all into a card that shows "12 found" in its header.
	 * WHY: Gives the rare moments a home: something to look back on and goals to chase.
	 * PRE: Swing thread.
	 * POST: The card's refresher is registered.
	 * RETURN: the card
	 * THROWS: Nothing.
	 */
	private RoundPanel rareCard()
	{
		JLabel total = small("", TEXT_COLOUR);
		JLabel session = small("", TEXT_COLOUR);
		JLabel skillCount = small("", TEXT_COLOUR);
		JPanel bySkill = new JPanel(new DynamicGridLayout(0, 1, 0, 2));
		bySkill.setOpaque(false);
		JPanel goals = new JPanel(new DynamicGridLayout(0, 1, 0, 2));
		goals.setOpaque(false);
		List<Runnable> goalRefreshers = new ArrayList<>();
		for (RareLog.Achievement a : RareLog.Achievement.values())
		{
			JLabel name = small(a.getTitle(), SUBTLE_COLOUR);
			name.setToolTipText(a.getDescription());
			JLabel progress = small("", SUBTLE_COLOUR);
			goals.add(pair(name, progress));
			goalRefreshers.add(() ->
			{
				RareLog log = plugin.getRareLog();
				boolean done = log.has(a);
				name.setForeground(done ? GREEN_COLOUR : MUTED_COLOUR);
				progress.setText(done ? "Done" : a.progress(log.total(), log.skills()) + " / " + a.getTarget());
				progress.setForeground(done ? GREEN_COLOUR : SUBTLE_COLOUR);
			});
		}
		JPanel latest = new JPanel(new DynamicGridLayout(0, 1, 0, 2));
		latest.setOpaque(false);
		JLabel[] items = new JLabel[RareLog.RECENT_KEPT];
		JLabel[] times = new JLabel[RareLog.RECENT_KEPT];
		for (int i = 0; i < items.length; i++)
		{
			items[i] = small("", MUTED_COLOUR);
			times[i] = small("", SUBTLE_COLOUR);
			latest.add(pair(items[i], times[i]));
		}
		refreshers.add(() ->
		{
			RareLog log = plugin.getRareLog();
			total.setText(String.valueOf(log.total()));
			session.setText(String.valueOf(plugin.getRareCount()));
			skillCount.setText(log.skills() + " / " + RareLog.SKILL_COUNT);
			bySkill.removeAll();
			Map<String, Integer> counts = log.counts();
			if (counts.isEmpty())
			{
				bySkill.add(small("None yet", MUTED_COLOUR));
			}
			for (Map.Entry<String, Integer> e : counts.entrySet())
			{
				bySkill.add(pair(small(e.getKey(), MUTED_COLOUR), small(String.valueOf(e.getValue()), TEXT_COLOUR)));
			}
			bySkill.revalidate();
			goalRefreshers.forEach(Runnable::run);
			List<RareLog.Entry> recent = log.recent();
			long now = System.currentTimeMillis();
			for (int i = 0; i < items.length; i++)
			{
				RareLog.Entry e = i < recent.size() ? recent.get(i) : null;
				items[i].setText(e == null ? (i == 0 ? "None yet. Keep skilling!" : "") : e.item);
				items[i].setForeground(e == null ? MUTED_COLOUR : new Color(e.tier.lightRgb));
				items[i].setToolTipText(e == null ? null : e.tier.getTitle() + ", " + e.skill);
				times[i].setText(e == null ? "" : RareLog.ago(e.time, now));
			}
		});
		JPanel resets = new JPanel(new GridLayout(1, 2, BUTTON_GAP, 0));
		resets.setOpaque(false);
		resets.add(button("Reset session", "Sets this session's count back to 0; your log is kept",
			() -> confirmThen("Set this session's rare count back to 0?", plugin::resetRareSession)));
		resets.add(button("Clear log", "Wipes this account's rare log and achievements for good",
			() -> confirmThen("Wipe this account's rare log and achievements? This can't be undone.",
				plugin::clearRareLog)));
		return foldWith("Rare moments", "Five kinds, and goals",
			() -> plugin.getRareLog().total() + " found",
			row("Rare moments", "rareMoments", config::rareMoments),
			segmented("How rare", "rareChance", ImmersiveSkillingConfig.RareChance.values(), config::rareChance),
			row("More rare finds", "moreRareFinds", config::moreRareFinds),
			rareKinds(),
			pair(small("Total", MUTED_COLOUR), total),
			pair(small("This session", MUTED_COLOUR), session),
			pair(small("Skills", MUTED_COLOUR), skillCount),
			small("By skill", TEXT_COLOUR), bySkill,
			small("Achievements", TEXT_COLOUR), goals,
			small("Latest finds", TEXT_COLOUR), latest,
			button("Preview a rare one", "Each press plays the next kind, for the last skill you did; it isn't logged",
				plugin::previewRare),
			resets);
	}

	/**
	 * WHAT: A label on the left and a value on the right, on one row.
	 * FUNCTION: A see-through BorderLayout panel with left in the middle and right at the east edge.
	 * WHY: The rare card's totals, skills, goals and latest items all read as label and value rows.
	 * PRE: Swing thread. left and right aren't null.
	 * POST: Nothing changes.
	 * RETURN: the row
	 * THROWS: Nothing.
	 */
	private static JPanel pair(JLabel left, JLabel right)
	{
		JPanel r = new JPanel(new BorderLayout(ROW_GAP, 0));
		r.setOpaque(false);
		r.add(left, BorderLayout.CENTER);
		r.add(right, BorderLayout.EAST);
		return r;
	}

	/**
	 * WHAT: Asks you to confirm before doing something that can't be taken back.
	 * FUNCTION: Shows a Yes/No JOptionPane over the panel with the question, and runs action only on Yes.
	 * WHY: The reset buttons wipe counts, so a stray click mustn't do it.
	 * PRE: Swing thread. question and action aren't null.
	 * POST: action has run if you said Yes.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void confirmThen(String question, Runnable action)
	{
		int answer = JOptionPane.showConfirmDialog(this, question, PLUGIN_TITLE, JOptionPane.YES_NO_OPTION,
			JOptionPane.WARNING_MESSAGE);
		if (answer == JOptionPane.YES_OPTION)
		{
			action.run();
		}
	}

	/**
	 * WHAT: The Smithing card, with two previews.
	 * FUNCTION: It puts "Preview smelt" and "Preview smith" side by side in a two-column GridLayout, under
	 * the Smithing switches.
	 * WHY: Smithing covers two different effects, so it gets two Preview buttons instead of one.
	 * PRE: Swing thread.
	 * POST: Nothing changes.
	 * RETURN: the card
	 * THROWS: Nothing.
	 */
	private RoundPanel metalCard()
	{
		JPanel previews = new JPanel(new GridLayout(1, 2, BUTTON_GAP, 0));
		previews.setOpaque(false);
		previews.add(button("Preview smelt", "Plays the furnace effect where you stand",
			() -> plugin.preview(Activity.SMELTING)));
		previews.add(button("Preview smith", "Plays the anvil effect where you stand",
			() -> plugin.preview(Activity.SMITHING)));
		return fold("Smithing", "Red-hot bars and items cool",
			row("Hot metal", "hotMetal", config::hotMetal),
			row("Ingredients fly in", "smithIngredients", config::smithIngredients),
			row("Sparks and embers", "forgeSparks", config::forgeSparks),
			popRow(Activity.SMELTING, Activity.SMITHING),
			previews);
	}

	/**
	 * WHAT: A folding card that shows how many switches are on.
	 * FUNCTION: It builds the fold with no fixed subtitle, so the fold shows how many switches are on.
	 * WHY: Most cards want the switch count; this is the short way to ask for it.
	 * PRE: Swing thread.
	 * POST: Nothing changes.
	 * RETURN: the card
	 * THROWS: Nothing.
	 */
	private RoundPanel fold(String title, String what, JComponent... body)
	{
		return foldWith(title, what, null, body);
	}

	/**
	 * WHAT: A card that folds open and closed.
	 * FUNCTION: It builds a header (title and count) and a line underneath with "Show". The body goes in a holder
	 * with inner.setVisible(false), so a folded card is just two lines. The flip listener on both lines opens and
	 * closes it. Its refresher shows the custom status if there is one, otherwise "on of total on", green when
	 * everything is on.
	 * WHY: With a card per skill the panel would be very long. Folding keeps it short while showing at a glance how
	 * much of each skill is on.
	 * PRE: Swing thread. status may be null to show the switch count.
	 * POST: The card's refresher is registered.
	 * RETURN: the card
	 * THROWS: Nothing.
	 */
	private RoundPanel foldWith(String title, String what, Supplier<String> status, JComponent... body)
	{
		RoundPanel c = card();
		JPanel head = new JPanel(new BorderLayout(ROW_GAP, 0));
		head.setOpaque(false);
		head.add(bold(title, TEXT_COLOUR), BorderLayout.CENTER);
		JLabel count = small("", SUBTLE_COLOUR);
		head.add(count, BorderLayout.EAST);
		c.add(head);
		JPanel sub = new JPanel(new BorderLayout(ROW_GAP, 0));
		sub.setOpaque(false);
		sub.add(small(what, SUBTLE_COLOUR), BorderLayout.CENTER);
		JLabel showHide = small("Show", ORANGE_COLOUR);
		sub.add(showHide, BorderLayout.EAST);
		c.add(sub);

		// In a holder, so the folded body takes no space (the grid keeps a row for hidden children).
		JPanel inner = new JPanel(new DynamicGridLayout(0, 1, 0, 4));
		inner.setOpaque(false);
		inner.setBorder(BorderFactory.createEmptyBorder(2, 0, 0, 0));
		List<Toggle> toggles = new ArrayList<>();
		for (JComponent b : body)
		{
			inner.add(b);
			collectToggles(b, toggles);
		}
		inner.setVisible(false);
		JPanel holder = new JPanel(new BorderLayout());
		holder.setOpaque(false);
		holder.add(inner, BorderLayout.CENTER);
		c.add(holder);

		MouseAdapter flip = new MouseAdapter()
		{
			/**
			 * WHAT: Opens or closes the card when you click its header.
			 * FUNCTION: inner.setVisible(!inner.isVisible()) flips it, and showHide switches between "Show" and "Hide".
			 * WHY: The fold toggle. The text switches between Show and Hide to match.
			 * PRE: Swing thread.
			 * POST: The body is shown or hidden and the panel is laid out again.
			 * RETURN: Nothing.
			 * THROWS: Nothing.
			 */
			@Override
			public void mouseReleased(MouseEvent e)
			{
				inner.setVisible(!inner.isVisible());
				showHide.setText(inner.isVisible() ? "Hide" : "Show");
				revalidate();
				repaint();
			}
		};
		for (JComponent clickable : new JComponent[]{head, sub})
		{
			clickable.addMouseListener(flip);
			clickable.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
			clickable.setToolTipText("Show or hide this skill's switches");
		}
		refreshers.add(() ->
		{
			int on = 0;
			for (Toggle t : toggles)
			{
				on += t.isOn() ? 1 : 0;
			}
			if (status != null)
			{
				count.setText(status.get());
				count.setForeground(ORANGE_COLOUR);
				return;
			}
			count.setText(on + " of " + toggles.size() + " on");
			count.setForeground(on == toggles.size() ? GREEN_COLOUR : on == 0 ? SUBTLE_COLOUR : MUTED_COLOUR);
		});
		return c;
	}

	/**
	 * WHAT: Finds every switch inside a component.
	 * FUNCTION: If it's a Toggle, it's added. If it's a Container, it looks inside each child the same way.
	 * WHY: A card counts its own switches for its "3 of 4 on" header, even ones inside rows or groups.
	 * PRE: c is not null.
	 * POST: Every switch found is added to into.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private static void collectToggles(Component c, List<Toggle> into)
	{
		if (c instanceof Toggle)
		{
			into.add((Toggle) c);
		}
		else if (c instanceof Container)
		{
			for (Component child : ((Container) c).getComponents())
			{
				collectToggles(child, into);
			}
		}
	}

	/**
	 * WHAT: A blank rounded card.
	 * FUNCTION: A RoundPanel with CARD_COLOUR colour, CARD_ROUND corners and the standard padding.
	 * WHY: Every card in the panel starts from the same look.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the card
	 * THROWS: Nothing.
	 */
	private static RoundPanel card()
	{
		RoundPanel c = new RoundPanel(new DynamicGridLayout(0, 1, 0, 4), CARD_COLOUR, CARD_ROUND);
		c.setBorder(BorderFactory.createEmptyBorder(7, 8, 8, 8));
		return c;
	}

	/**
	 * WHAT: A setting row: its name and its switch.
	 * FUNCTION: The label goes on the left (BorderLayout.CENTER) and its switch on the right (EAST).
	 * WHY: The most common control in the panel.
	 * PRE: Swing thread. key is the setting's key name; value reads its current value.
	 * POST: The switch registers its refresher.
	 * RETURN: the row
	 * THROWS: Nothing.
	 */
	private JPanel row(String label, String key, BooleanSupplier value)
	{
		return row(label, value,
			() -> configManager.setConfiguration(ImmersiveSkillingConfig.CONFIG_GROUP, key, !value.getAsBoolean()));
	}

	/** A label with a switch that saves in its own way. */
	private JPanel row(String label, BooleanSupplier value, Runnable flip)
	{
		JPanel r = new JPanel(new BorderLayout(ROW_GAP, 0));
		r.setOpaque(false);
		r.add(small(label, MUTED_COLOUR), BorderLayout.CENTER);
		r.add(toggle(value, flip), BorderLayout.EAST);
		return r;
	}

	/**
	 * WHAT: An on/off switch tied to a setting.
	 * FUNCTION: Clicking it runs flip, which saves the setting, then refresh(). Its refresher shows the real value.
	 * WHY: Writing straight to RuneLite's settings means the panel and the settings screen always agree.
	 * PRE: Swing thread. flip saves the opposite of value, which reads the setting.
	 * POST: The switch registers its refresher.
	 * RETURN: the switch
	 * THROWS: Nothing.
	 */
	private JComponent toggle(BooleanSupplier value, Runnable flip)
	{
		Toggle t = new Toggle();
		t.setToolTipText("Turn on or off");
		t.addMouseListener(new MouseAdapter()
		{
			/**
			 * WHAT: Flips the setting when you click the switch.
			 * FUNCTION: It saves the opposite value, then refresh() redraws everything.
			 * WHY: Saves the opposite of the current value and redraws the panel to match.
			 * PRE: Swing thread.
			 * POST: The setting is saved and the panel refreshed.
			 * RETURN: Nothing.
			 * THROWS: Nothing.
			 */
			@Override
			public void mouseReleased(MouseEvent e)
			{
				guarded("a switch", () ->
				{
					flip.run();
					refresh();
				});
			}
		});
		refreshers.add(() -> t.setOn(value.getAsBoolean()));
		return t;
	}

	/**
	 * WHAT: A row of buttons for picking one option.
	 * FUNCTION: One RoundLabel per option, side by side in a GridLayout. Clicking one saves option.name() with
	 * setConfiguration. Each refresher paints the chosen one CHOSEN_COLOUR and orange, and the rest plain.
	 * WHY: Shows every choice at once, which is quicker than a dropdown for a handful of options.
	 * PRE: Swing thread. options are the enum's values; value reads the current choice.
	 * POST: Each button registers its refresher.
	 * RETURN: the selector
	 * THROWS: Nothing.
	 */
	private <E extends Enum<E>> JPanel segmented(String label, String key, E[] options, Supplier<E> value)
	{
		JPanel wrap = new JPanel(new BorderLayout(0, LABEL_GAP));
		wrap.setOpaque(false);
		wrap.add(small(label, MUTED_COLOUR), BorderLayout.NORTH);
		RoundPanel bar = new RoundPanel(new GridLayout(1, options.length, 2, 0), SLOT_COLOUR, BAR_ROUND);
		bar.setBorder(BorderFactory.createEmptyBorder(2, 2, 2, 2));
		for (E option : options)
		{
			RoundLabel cell = new RoundLabel(option.toString(), BUTTON_ROUND);
			cell.setFont(FontManager.getRunescapeSmallFont());
			cell.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
			cell.setBorder(BorderFactory.createEmptyBorder(2, 2, 2, 2));
			cell.addMouseListener(new MouseAdapter()
			{
				/**
				 * WHAT: Saves this option when you click it.
				 * FUNCTION: It saves option.name(), the way RuneLite stores an enum, then refresh().
				 * WHY: RuneLite saves an enum setting by its name, so the option's name is written.
				 * PRE: Swing thread.
				 * POST: The setting is saved and the panel refreshed.
				 * RETURN: Nothing.
				 * THROWS: Nothing.
				 */
				@Override
				public void mouseReleased(MouseEvent e)
				{
					guarded(key, () ->
					{
						configManager.setConfiguration(ImmersiveSkillingConfig.CONFIG_GROUP, key, option.name());
						refresh();
					});
				}
			});
			refreshers.add(() ->
			{
				boolean selected = value.get() == option;
				cell.setBackground(selected ? CHOSEN_COLOUR : SLOT_COLOUR);
				cell.setForeground(selected ? ORANGE_COLOUR : MUTED_COLOUR);
			});
			bar.add(cell);
		}
		wrap.add(bar, BorderLayout.CENTER);
		return wrap;
	}

	/**
	 * WHAT: A slider for a percent setting, with the value shown beside its label.
	 * FUNCTION: A JSlider from min to max that snaps to SLIDER_STEP. While you drag, the label shows the new percent;
	 * when you let go, configManager.setConfiguration() saves it and refresh() redraws the panel. Its refresher moves
	 * the slider to the saved value (clamped to min..max). syncing stops that move from saving anything, so a value
	 * set on RuneLite's settings screen, like 77%, is shown and never rewritten by the panel.
	 * WHY: Issue #29 asked for a pop size slider instead of fixed sizes.
	 * PRE: Swing thread. key is the setting's key name; value reads its current value.
	 * POST: The slider registers its refresher.
	 * RETURN: the slider with its label
	 * THROWS: Nothing.
	 */
	private JPanel slider(String label, String key, int min, int max, IntSupplier value)
	{
		JPanel wrap = new JPanel(new BorderLayout(0, LABEL_GAP));
		wrap.setOpaque(false);
		JPanel top = new JPanel(new BorderLayout(ROW_GAP, 0));
		top.setOpaque(false);
		top.add(small(label, MUTED_COLOUR), BorderLayout.CENTER);
		JLabel shown = small("", ORANGE_COLOUR);
		top.add(shown, BorderLayout.EAST);
		wrap.add(top, BorderLayout.NORTH);
		// JSlider throws on a start value outside min..max, which a hand-edited settings file could hold.
		JSlider bar = new JSlider(min, max, Math.max(min, Math.min(max, value.getAsInt())));
		AtomicBoolean syncing = new AtomicBoolean();
		bar.setOpaque(false);
		bar.setMinorTickSpacing(SLIDER_STEP);
		bar.setSnapToTicks(true);
		bar.setToolTipText("Drag to change the size");
		bar.addChangeListener(e -> guarded(key, () ->
		{
			if (syncing.get())
			{
				return;
			}
			shown.setText(bar.getValue() + "%");
			if (!bar.getValueIsAdjusting() && bar.getValue() != value.getAsInt())
			{
				configManager.setConfiguration(ImmersiveSkillingConfig.CONFIG_GROUP, key, bar.getValue());
				refresh();
			}
		}));
		refreshers.add(() ->
		{
			if (!bar.getValueIsAdjusting())
			{
				int saved = Math.max(min, Math.min(max, value.getAsInt()));
				syncing.set(true);
				try
				{
					bar.setValue(saved);
				}
				finally
				{
					syncing.set(false);
				}
				shown.setText(saved + "%");
			}
		});
		wrap.add(bar, BorderLayout.CENTER);
		return wrap;
	}

	/**
	 * WHAT: Runs one click or refresh, and catches anything unexpected so the panel keeps working.
	 * FUNCTION: job.run() does the work inside a try. A RuntimeException is logged at debug level with what (the
	 * button or setting) and that one click is skipped.
	 * WHY: Swing runs every click on one thread; an error escaping from one would land in the client's error handler
	 * and could leave a button stuck half-pressed. Skipping just that click is the safe choice.
	 * PRE: Swing thread.
	 * POST: The job has run, or was skipped after an error.
	 * RETURN: Nothing.
	 * THROWS: Nothing; RuntimeExceptions are caught.
	 */
	private static void guarded(String what, Runnable job)
	{
		try
		{
			job.run();
		}
		catch (RuntimeException e)
		{
			LOG.debug("Panel action {} failed", what, e);
		}
	}

	/**
	 * WHAT: A rounded button that runs an action when clicked.
	 * FUNCTION: A RoundLabel styled as a button. On hover it turns HOVER_COLOUR and back to SLOT_COLOUR when the mouse
	 * leaves. On release it runs onClick, but only for a left click that's still on the button.
	 * WHY: Swing's own buttons don't match RuneLite's dark look, so the panel draws its own.
	 * PRE: Swing thread. onClick runs on the Swing thread.
	 * POST: Nothing changes.
	 * RETURN: the button
	 * THROWS: Nothing.
	 */
	private static JLabel button(String text, String tooltip, Runnable onClick)
	{
		RoundLabel b = new RoundLabel(text, BUTTON_ROUND);
		b.setFont(FontManager.getRunescapeSmallFont());
		b.setForeground(TEXT_COLOUR);
		b.setBackground(SLOT_COLOUR);
		b.setToolTipText(tooltip);
		b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		b.setBorder(BorderFactory.createEmptyBorder(4, 6, 4, 6));
		b.addMouseListener(new MouseAdapter()
		{
			/**
			 * WHAT: Lightens the button under the mouse.
			 * FUNCTION: It lights the slot up in HOVER_COLOUR.
			 * WHY: Shows that it can be clicked.
			 * PRE: None.
			 * POST: The background is lighter.
			 * RETURN: Nothing.
			 * THROWS: Nothing.
			 */
			@Override
			public void mouseEntered(MouseEvent e)
			{
				b.setBackground(HOVER_COLOUR);
			}

			/**
			 * WHAT: Puts the button's colour back.
			 * FUNCTION: It puts the slot back to SLOT_COLOUR.
			 * WHY: Ends the hover highlight.
			 * PRE: None.
			 * POST: The background is back to normal.
			 * RETURN: Nothing.
			 * THROWS: Nothing.
			 */
			@Override
			public void mouseExited(MouseEvent e)
			{
				b.setBackground(SLOT_COLOUR);
			}

			/**
			 * WHAT: Runs the button's action.
			 * FUNCTION: b.contains(e.getPoint()) checks the mouse is still on the button and BUTTON1 checks it's a
			 * left click, so dragging off cancels it.
			 * WHY: Dragging off a button before letting go cancels the click, like normal buttons do.
			 * PRE: None.
			 * POST: The action may have run.
			 * RETURN: Nothing.
			 * THROWS: Nothing.
			 */
			@Override
			public void mouseReleased(MouseEvent e)
			{
				if (b.contains(e.getPoint()) && e.getButton() == MouseEvent.BUTTON1)
				{
					guarded(text, onClick);
				}
			}
		});
		return b;
	}

	/**
	 * WHAT: A label in RuneScape's bold font.
	 * FUNCTION: A JLabel using FontManager.getRunescapeBoldFont().
	 * WHY: Used for titles, so the panel feels like part of the game.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the label
	 * THROWS: Nothing.
	 */
	private static JLabel bold(String text, Color colour)
	{
		JLabel l = new JLabel(text);
		l.setFont(FontManager.getRunescapeBoldFont());
		l.setForeground(colour);
		return l;
	}

	/**
	 * WHAT: A label in RuneScape's small font.
	 * FUNCTION: A JLabel using FontManager.getRunescapeSmallFont().
	 * WHY: Used for setting names, hints and counts.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the label
	 * THROWS: Nothing.
	 */
	private static JLabel small(String text, Color colour)
	{
		JLabel l = new JLabel(text);
		l.setFont(FontManager.getRunescapeSmallFont());
		l.setForeground(colour);
		return l;
	}

	/**
	 * WHAT: The scrolling holder for all the cards.
	 * FUNCTION: It implements Scrollable, so the scroll pane keeps it exactly as wide as the sidebar and lets it be
	 * as tall as it needs.
	 * WHY: Without it, the cards would either be squeezed to fit the height or spill out sideways. This makes the
	 * panel scroll up and down only, and scroll by a sensible amount.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	static class ScrollStack extends JPanel implements Scrollable
	{
		/**
		 * WHAT: Makes the holder.
		 * FUNCTION: A BorderLayout panel with the dark background.
		 * WHY: The cards go in at the top.
		 * PRE: None.
		 * POST: The holder is ready.
		 * RETURN: Nothing (a constructor).
		 * THROWS: Nothing.
		 */
		ScrollStack()
		{
			super(new BorderLayout());
			setBackground(ColorScheme.DARK_GRAY_COLOR);
		}

		/**
		 * WHAT: The size to show.
		 * FUNCTION: It answers with the panel's own preferred size.
		 * WHY: Part of Swing's Scrollable contract.
		 * PRE: None.
		 * POST: Nothing changes.
		 * RETURN: the preferred size
		 * THROWS: Nothing.
		 */
		@Override
		public Dimension getPreferredScrollableViewportSize()
		{
			return getPreferredSize();
		}

		/**
		 * WHAT: How far one wheel click scrolls.
		 * FUNCTION: One mouse-wheel click scrolls 16 pixels.
		 * WHY: Swing's default of 1 pixel makes scrolling painfully slow.
		 * PRE: None.
		 * POST: Nothing changes.
		 * RETURN: 16
		 * THROWS: Nothing.
		 */
		@Override
		public int getScrollableUnitIncrement(Rectangle visible, int orientation, int direction)
		{
			return 16;
		}

		/**
		 * WHAT: How far a page scroll moves.
		 * FUNCTION: A page scroll moves one screenful.
		 * WHY: Clicking the scroll bar's track should page through.
		 * PRE: None.
		 * POST: Nothing changes.
		 * RETURN: the visible height
		 * THROWS: Nothing.
		 */
		@Override
		public int getScrollableBlockIncrement(Rectangle visible, int orientation, int direction)
		{
			return visible.height;
		}

		/**
		 * WHAT: Says the cards always fill the width.
		 * FUNCTION: It answers yes, so the panel always fits the sidebar's width.
		 * WHY: So nothing ever needs a sideways scroll bar.
		 * PRE: None.
		 * POST: Nothing changes.
		 * RETURN: true
		 * THROWS: Nothing.
		 */
		@Override
		public boolean getScrollableTracksViewportWidth()
		{
			return true;
		}

		/**
		 * WHAT: Says the cards keep their own height.
		 * FUNCTION: It answers no, so the panel can be taller than the sidebar and scroll.
		 * WHY: So the panel scrolls up and down instead of squashing the cards.
		 * PRE: None.
		 * POST: Nothing changes.
		 * RETURN: false
		 * THROWS: Nothing.
		 */
		@Override
		public boolean getScrollableTracksViewportHeight()
		{
			return false;
		}
	}

	/**
	 * WHAT: A panel with rounded corners and an optional outline.
	 * FUNCTION: paintComponent() fills a RoundRectangle2D in its background colour, plus an outline when
	 * outline isn't null.
	 * WHY: Cards and selector bars look softer with rounded corners, and the status card outlines itself green
	 * while effects are playing and orange while paused.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	static class RoundPanel extends JPanel
	{
		private final int radius;
		private Color outline;

		/**
		 * WHAT: Makes a rounded panel.
		 * FUNCTION: setOpaque(false) because it paints its own rounded background.
		 * WHY: It paints its own background, so it's marked see-through for Swing.
		 * PRE: None.
		 * POST: The panel is ready.
		 * RETURN: Nothing (a constructor).
		 * THROWS: Nothing.
		 */
		RoundPanel(LayoutManager layout, Color background, int radius)
		{
			super(layout);
			this.radius = radius;
			setBackground(background);
			setOpaque(false);
		}

		/**
		 * WHAT: Sets the outline colour.
		 * FUNCTION: It stores the colour (null for none) and repaints.
		 * WHY: The status card shows green while showing and orange while paused.
		 * PRE: colour may be null for no outline.
		 * POST: The panel repaints with the new outline.
		 * RETURN: Nothing.
		 * THROWS: Nothing.
		 */
		void outline(Color colour)
		{
			outline = colour;
			repaint();
		}

		/**
		 * WHAT: Paints the rounded background and outline.
		 * FUNCTION: It fills the rounded shape in getBackground(), then draws the outline with a 1.5 pixel stroke
		 * if there is one.
		 * WHY: Custom painting is how the rounded look is made.
		 * PRE: Swing thread.
		 * POST: The panel is painted.
		 * RETURN: Nothing.
		 * THROWS: Nothing.
		 */
		@Override
		protected void paintComponent(Graphics g)
		{
			Graphics2D g2 = (Graphics2D) g.create();
			g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			g2.setColor(getBackground());
			g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), radius, radius));
			if (outline != null)
			{
				g2.setStroke(new BasicStroke(1.5f));
				g2.setColor(outline);
				g2.draw(new RoundRectangle2D.Float(0.75f, 0.75f, getWidth() - 1.5f, getHeight() - 1.5f,
					radius, radius));
			}
			g2.dispose();
		}
	}

	/**
	 * WHAT: A label with a rounded background, used for buttons and options.
	 * FUNCTION: Like RoundPanel, but it's a label with centred text on top.
	 * WHY: Matches the cards' rounded look.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	static class RoundLabel extends JLabel
	{
		private final int radius;

		/**
		 * WHAT: Makes a rounded label.
		 * FUNCTION: It centres the text and setOpaque(false) so it can paint its own background.
		 * WHY: It paints its own background, so it's marked see-through for Swing.
		 * PRE: None.
		 * POST: The label is ready.
		 * RETURN: Nothing (a constructor).
		 * THROWS: Nothing.
		 */
		RoundLabel(String text, int radius)
		{
			super(text, SwingConstants.CENTER);
			this.radius = radius;
			setOpaque(false);
		}

		/**
		 * WHAT: Paints the background, then the text.
		 * FUNCTION: It fills the rounded background first, then super.paintComponent(g) draws the text on top.
		 * WHY: Custom painting gives the rounded corners.
		 * PRE: Swing thread.
		 * POST: The label is painted.
		 * RETURN: Nothing.
		 * THROWS: Nothing.
		 */
		@Override
		protected void paintComponent(Graphics g)
		{
			Graphics2D g2 = (Graphics2D) g.create();
			g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			g2.setColor(getBackground());
			g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), radius, radius));
			g2.dispose();
			super.paintComponent(g);
		}
	}

	/**
	 * WHAT: An on/off switch.
	 * FUNCTION: on decides the look: GREEN_COLOUR with the knob on the right, or OFF_COLOUR with it on the left.
	 * WHY: Checkboxes look out of place in RuneLite's dark sidebar; a switch reads at a glance.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	static class Toggle extends JComponent
	{
		private boolean on;

		/**
		 * WHAT: Makes a switch.
		 * FUNCTION: new Dimension(28, 16) makes it a small pill shape.
		 * WHY: The size fits neatly at the end of a setting row.
		 * PRE: None.
		 * POST: The switch is ready, showing off until refreshed.
		 * RETURN: Nothing (a constructor).
		 * THROWS: Nothing.
		 */
		Toggle()
		{
			setPreferredSize(new Dimension(28, 16));
			setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		}

		/**
		 * WHAT: Shows the switch as on or off.
		 * FUNCTION: It stores it and repaints.
		 * WHY: Called by the switch's refresher with the setting's current value.
		 * PRE: None.
		 * POST: The switch repaints.
		 * RETURN: Nothing.
		 * THROWS: Nothing.
		 */
		void setOn(boolean on)
		{
			this.on = on;
			repaint();
		}

		/**
		 * WHAT: Whether the switch is on.
		 * FUNCTION: It answers whether the switch is on.
		 * WHY: Cards count their switches that are on.
		 * PRE: None.
		 * POST: Nothing changes.
		 * RETURN: true when on
		 * THROWS: Nothing.
		 */
		boolean isOn()
		{
			return on;
		}

		/**
		 * WHAT: Paints the switch.
		 * FUNCTION: It fills a rounded track, GREEN_COLOUR or OFF_COLOUR, then a white circle at w - h + 2 (on)
		 * or 2 (off).
		 * WHY: Custom painting is how the switch is drawn.
		 * PRE: Swing thread.
		 * POST: The switch is painted.
		 * RETURN: Nothing.
		 * THROWS: Nothing.
		 */
		@Override
		protected void paintComponent(Graphics g)
		{
			Graphics2D g2 = (Graphics2D) g.create();
			g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			int h = 14;
			int y = (getHeight() - h) / 2;
			int w = getWidth();
			g2.setColor(on ? GREEN_COLOUR : OFF_COLOUR);
			g2.fill(new RoundRectangle2D.Float(0, y, w, h, h, h));
			g2.setColor(Color.WHITE);
			g2.fill(new Ellipse2D.Float(on ? w - h + 2 : 2, y + 2, h - 4, h - 4));
			g2.dispose();
		}
	}

	/**
	 * WHAT: A thin bar showing how full the pile is.
	 * FUNCTION: fill (0 to 1) is how much of it is coloured in.
	 * WHY: The status card shows "Pile: 4 / 6" and this bar fills to match.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	static class Bar extends JComponent
	{
		private double fill;

		/**
		 * WHAT: Makes the bar.
		 * FUNCTION: new Dimension(0, 6) makes it 6 pixels tall and as wide as the card.
		 * WHY: Small enough to sit under the pile count.
		 * PRE: None.
		 * POST: The bar is ready, empty.
		 * RETURN: Nothing (a constructor).
		 * THROWS: Nothing.
		 */
		Bar()
		{
			setPreferredSize(new Dimension(0, 6));
		}

		/**
		 * WHAT: Sets how full the bar is.
		 * FUNCTION: Motion.clamp(fill) keeps it between 0 and 1, then it repaints.
		 * WHY: Called on refresh with the pile's count divided by its size.
		 * PRE: fill is clamped to 0..1.
		 * POST: The bar repaints.
		 * RETURN: Nothing.
		 * THROWS: Nothing.
		 */
		void setFill(double fill)
		{
			this.fill = Motion.clamp(fill);
			repaint();
		}

		/**
		 * WHAT: Paints the bar.
		 * FUNCTION: It fills the track in SLOT_COLOUR, then getWidth() * fill of it in FILL_COLOUR.
		 * WHY: Custom painting gives the rounded ends.
		 * PRE: Swing thread.
		 * POST: The bar is painted.
		 * RETURN: Nothing.
		 * THROWS: Nothing.
		 */
		@Override
		protected void paintComponent(Graphics g)
		{
			Graphics2D g2 = (Graphics2D) g.create();
			g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			g2.setColor(SLOT_COLOUR);
			g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 6, 6));
			g2.setColor(FILL_COLOUR);
			g2.fill(new RoundRectangle2D.Float(0, 0, (float) (getWidth() * fill), getHeight(), 6, 6));
			g2.dispose();
		}
	}
}
