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
import com.immersiveskilling.kit.core.Motion;
import com.immersiveskilling.kit.hd.HdEffects;
import com.immersiveskilling.kit.paint.HdPainter;
import com.immersiveskilling.kit.paint.Projector;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Paint;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.api.Perspective;
import net.runelite.api.Player;
import net.runelite.api.Point;
import net.runelite.api.WorldEntity;
import net.runelite.api.WorldView;
import net.runelite.api.coords.LocalPoint;
import net.runelite.client.game.ItemManager;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * WHAT: The drawing layer on top of the game: particles, item pops and pile counts.
 * FUNCTION: Every frame RuneLite calls render(). It moves the particles by however much time has passed, draws each
 * one with drawParticle(), draws the pops with drawPop(), and shows the count for the pile under your mouse with
 * drawPileLabel(). It stops early when there's nothing to draw.
 * WHY: 3D props show the real items, but a lot of what makes skilling feel alive is lighter than that: a puff of
 * dust, a spark, a number rising. Drawing those as an overlay is cheap and smooth, and it all runs on the client
 * thread alongside the game, so the particles never need locking.
 * PRE: The overlay renders on the client thread, the same thread that adds particles and pops.
 * POST: Particles and pops age with real time and are removed when they're done.
 * RETURN: Not applicable.
 * THROWS: Nothing.
 */
class EffectsOverlay extends Overlay
{
	/** Logs at debug level only, as the Plugin Hub asks. */
	private static final Logger LOG = LoggerFactory.getLogger(EffectsOverlay.class);

	/** How close the mouse must be to a pile, in pixels, to show its count. */
	private static final int HOVER_PIXELS = 34;
	private volatile List<PileLabel> pileLabels = java.util.Collections.emptyList();

	/** How long an item pop lasts, in seconds. */
	static final double POP_SECONDS = 1.3;
	/** How long a rare find's pop lasts, in seconds. */
	static final double MOMENT_SECONDS = 1.9;
	/** The lowest row a rare find's pop takes, so it stays clear of the item pops under it. */
	static final int MOMENT_LANE = 2;
	/** White, the colour of a normal pop. */
	static final int WHITE_RGB = 0xFFFFFF;
	/** How high a pop starts above where the item landed, how far it rises, and how far above your head. */
	static final int POP_HEIGHT = 150;
	static final int POP_RISE = 40;
	static final int POP_OVER_HEAD = 50;

	/**
	 * WHAT: One item pop: the icon, the text, where and when.
	 * FUNCTION: lane is the row it rises in, so pops that arrive together don't overlap.
	 * WHY: Several items can arrive at once (a fletching batch, a loot drop), so each pop remembers its own row to
	 * keep them from overlapping.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	static final class Pop
	{
		final int itemId;
		final String text;
		final double x;
		final double y;
		final int plane;
		final double start;
		// Its row when several arrive together: 0 is the lowest.
		int lane;
		// How long it shows, and in what colour.
		double seconds = POP_SECONDS;
		int rgb = WHITE_RGB;
		// Whether it's over the sea beside a boat, where the ground is the water.
		boolean isOverSea;

		/**
		 * WHAT: Makes a pop.
		 * FUNCTION: It stores the item, text, spot, floor and start time. The floor is kept for reference only:
		 * drawing uses the overlay's current floor from setView().
		 * WHY: The plugin makes one each time you get something, and for level-ups, Agility XP and rare moments.
		 * PRE: itemId is the item to show, or -1 for text only. (x, y) are local units; start is in seconds.
		 * POST: The pop exists; it shows once addPop() is called.
		 * RETURN: Nothing (a constructor).
		 * THROWS: Nothing.
		 */
		Pop(int itemId, String text, double x, double y, int plane, double start)
		{
			this.itemId = itemId;
			this.text = text;
			this.x = x;
			this.y = y;
			this.plane = plane;
			this.start = start;
		}

		/** Makes it a big moment's pop: in a colour, and longer on screen. */
		Pop moment(int colour)
		{
			rgb = colour;
			seconds = MOMENT_SECONDS;
			return this;
		}

		/** Says whether it's over the sea beside a boat. */
		Pop overSea(boolean is)
		{
			isOverSea = is;
			return this;
		}
	}

	/**
	 * Everything that plays over one kind of ground: the land or deck you stand on, or the sea beside a boat. A boat's
	 * own map is wrong about how high the sea is, so what plays there is kept apart and drawn at the water's height.
	 */
	static final class EffectLayer
	{
		/** Where the particles' random numbers start. */
		private static final long RANDOM_SEED = 7;

		/** The original look's particles. */
		final Particles particles = new Particles(RANDOM_SEED);
		/** The HD look's effects. */
		final HdEffects hd;
		/** What a rare find plays in the HD look. */
		final RareMoments moments;
		/** What the plugin's own bursts turn into in the HD look. */
		private final HdParticles stand;

		/** Makes an empty layer that finds its place on screen with this. */
		EffectLayer(Projector projector)
		{
			hd = new HdEffects(new HdPainter(Checks.notNull(projector, "projector")));
			moments = new RareMoments(hd);
			stand = new HdParticles(hd);
		}

		/** Switches between the two looks. */
		void setHd(boolean on)
		{
			clear();
			particles.setStand(on ? stand : null);
		}

		/** Turns rings on the ground on or off. */
		void setRings(boolean on)
		{
			particles.rings = on;
			hd.getParticles().setRings(on);
		}

		/** Whether nothing is playing. */
		boolean isEmpty()
		{
			return particles.getLive().isEmpty() && hd.getParticles().getLive().isEmpty();
		}

		/** Removes everything that's playing. */
		void clear()
		{
			particles.clear();
			hd.clear();
			moments.clear();
		}
	}

	private final Client client;
	private final ItemManager itemManager;
	/** What plays on the land or the deck you're on. */
	private final EffectLayer land = new EffectLayer(this::projectSpot);
	private final Particles particles = land.particles;
	/** What plays on the sea beside your boat. */
	private final EffectLayer sea = new EffectLayer(this::projectSpot);
	/** True while the sea's effects are moved or drawn, when the ground is the water. */
	private boolean isAtSea;
	private final List<Pop> pops = new ArrayList<>();
	private int plane;
	private int view = WorldView.TOPLEVEL;
	/** How far apart the two spots are that show a boat's turn, in local units. */
	private static final int TURN_REACH = 1024;
	private long lastNanos;
	/** The HD look's effects. They're only drawn while hdOn is true. */
	private final HdEffects hd = land.hd;
	/** What a rare find plays in the HD look. */
	private final RareMoments moments = land.moments;
	/** The signs of life on piles in the HD look. */
	private final PileLife life = new PileLife(hd);
	/** The piles whose rare finds glow. */
	private List<Pile> glowing = java.util.Collections.emptyList();
	/** True while the HD look is on. */
	private boolean hdOn;

	private final ImmersiveSkillingConfig config;

	/**
	 * WHAT: Sets the overlay up to draw over the world.
	 * FUNCTION: OverlayPosition.DYNAMIC and OverlayLayer.ABOVE_SCENE draw it over the game world, and PRIORITY_LOW
	 * keeps it under RuneLite's more important overlays. It also keeps the settings, for pop size and position.
	 * WHY: It is placed dynamically in the scene, above the world, at low priority, so it sits on top of the game
	 * but under RuneLite's more important overlays. It reads the settings for the pop size and where pops appear.
	 * PRE: Made by RuneLite's injector when the plugin starts.
	 * POST: The overlay is ready; it draws once the plugin adds it to the overlay manager.
	 * RETURN: Nothing (a constructor).
	 * THROWS: Nothing.
	 */
	@Inject
	EffectsOverlay(Client client, ItemManager itemManager, ImmersiveSkillingConfig config)
	{
		this.client = client;
		this.itemManager = itemManager;
		this.config = config;
		setPosition(OverlayPosition.DYNAMIC);
		setLayer(OverlayLayer.ABOVE_SCENE);
		setPriority(Overlay.PRIORITY_LOW);
	}

	/**
	 * WHAT: The overlay's particle system.
	 * FUNCTION: It hands back the one shared particle system that every effect on land or deck adds to.
	 * WHY: Every effect adds its particles here, except on the sea beside a boat, which has getSea().
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the particle system
	 * THROWS: Nothing.
	 */
	Particles getParticles()
	{
		return particles;
	}

	/** What plays on the sea beside your boat, drawn at the water's height. */
	EffectLayer getSea()
	{
		return sea;
	}

	/** The HD look's effects. */
	HdEffects getHd()
	{
		return hd;
	}

	/** What a rare find plays in the HD look. */
	RareMoments getMoments()
	{
		return moments;
	}

	/** The signs of life on piles. */
	PileLife getLife()
	{
		return life;
	}

	/** Sets the look, and which piles may glow. */
	void setLook(boolean on, boolean detailed, List<Pile> piles)
	{
		glowing = Checks.notNull(piles, "piles");
		hd.setDetailed(detailed);
		sea.hd.setDetailed(detailed);
		if (on != hdOn)
		{
			hdOn = on;
			land.setHd(on);
			sea.setHd(on);
		}
	}

	/** Turns rings on the ground on or off. */
	void setRings(boolean on)
	{
		land.setRings(on);
		sea.setRings(on);
	}

	/**
	 * WHAT: Sets which worldview and floor effects are drawn on.
	 * FUNCTION: It stores both; project() uses them to place things on screen. In a new worldview it clears first.
	 * WHY: On a boat everything belongs to the boat's worldview, and on a different floor the projection must use
	 * that floor, or effects would appear in the wrong place. Boarding a boat would move what's still playing.
	 * PRE: view is a worldview id; plane is the floor (0 to 3).
	 * POST: Drawing uses that view and floor from now on.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void setView(int view, int plane)
	{
		if (this.view != view)
		{
			clear();
		}
		this.view = view;
		this.plane = plane;
	}

	/** At most this many pops at once, so a fast activity doesn't stack a tower of them. */
	static final int MAX_POPS = 6;
	/** Pops starting this close together (seconds) share the screen, so they take separate rows. */
	static final double TOGETHER_SECONDS = 0.5;
	/** How far apart the rows are, in pixels. */
	static final int LANE_PIXELS = 18;
	/** The same for pops that are only an icon, which is taller than a line of text. */
	static final int ICON_LANE_PIXELS = 32;

	/**
	 * WHAT: Shows a new item pop.
	 * FUNCTION: If MAX_POPS are already showing, pops.remove(0) drops the oldest. freeLane() finds a row that isn't
	 * busy, and the pop is added.
	 * WHY: Items often arrive together, and pops drawn on top of each other can't be read.
	 * PRE: Client thread.
	 * POST: The pop is showing.
	 * RETURN: Nothing.
	 * THROWS: NullPointerException if pop is null.
	 */
	void addPop(Pop pop)
	{
		Checks.notNull(pop, "pop");
		if (pops.size() >= MAX_POPS)
		{
			pops.remove(0);
		}
		pop.lane = Math.max(pop.seconds > POP_SECONDS ? MOMENT_LANE : 0, freeLane(pops, pop.start));
		pops.add(pop);
	}

	/**
	 * WHAT: The lowest free row for a new pop.
	 * FUNCTION: It collects the rows used by pops that started within TOGETHER_SECONDS, then counts up from 0 to
	 * the first free row.
	 * WHY: Pops that arrive together stack upward in neat rows instead of overlapping. Kept static so it can be tested.
	 * PRE: pops are the pops showing now; start is the new pop's start time.
	 * POST: Nothing changes.
	 * RETURN: the row number, 0 being the lowest
	 * THROWS: Nothing.
	 */
	static int freeLane(java.util.List<Pop> pops, double start)
	{
		java.util.Set<Integer> taken = new java.util.HashSet<>();
		for (Pop other : pops)
		{
			if (Math.abs(other.start - start) < TOGETHER_SECONDS)
			{
				taken.add(other.lane);
			}
		}
		int lane = 0;
		while (taken.contains(lane))
		{
			lane++;
		}
		return lane;
	}

	/**
	 * WHAT: Removes everything drawn.
	 * FUNCTION: It empties the particles, the pops and the pile labels.
	 * WHY: Logging out, hopping worlds or a new map means none of it is in the right place any more.
	 * PRE: Client thread.
	 * POST: Nothing is drawn until new effects play.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void clear()
	{
		land.clear();
		sea.clear();
		pops.clear();
		pileLabels = java.util.Collections.emptyList();
	}

	/**
	 * WHAT: A pile's hover text, like "23 Yew logs".
	 * FUNCTION: It holds a pile's spot and its text.
	 * WHY: The plugin hands the overlay one per visible pile each tick; the overlay shows the one under the mouse.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	static final class PileLabel
	{
		final double x;
		final double y;
		final String text;

		/**
		 * WHAT: Makes a pile label.
		 * FUNCTION: It stores the spot and the text.
		 * WHY: Made fresh each tick by the plugin.
		 * PRE: (x, y) are local units.
		 * POST: The label exists.
		 * RETURN: Nothing (a constructor).
		 * THROWS: Nothing.
		 */
		PileLabel(double x, double y, String text)
		{
			this.x = x;
			this.y = y;
			this.text = text;
		}
	}

	/**
	 * WHAT: Replaces the pile labels.
	 * FUNCTION: It swaps in the whole new list in one go, so drawing never sees a half-built list.
	 * WHY: Called every game tick by the plugin. The field is volatile and replaced whole, so drawing always sees
	 * a complete list.
	 * PRE: labels is not null (it may be empty).
	 * POST: Hovering uses the new labels.
	 * RETURN: Nothing.
	 * THROWS: NullPointerException if labels is null (pass an empty list for none).
	 */
	void setPileLabels(List<PileLabel> labels)
	{
		pileLabels = Checks.notNull(labels, "labels");
	}

	/**
	 * WHAT: Draws the count for the pile under your mouse.
	 * FUNCTION: It gets the mouse position and, for each pile, projects it to the screen. If the mouse is
	 * within HOVER_PIXELS, it draws the text centred above the pile in yellow with a black shadow, then stops
	 * so only one shows.
	 * WHY: Pile polish: hover a pile to see how much you've gathered there.
	 * PRE: Client thread, while rendering.
	 * POST: At most one label is drawn.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void drawPileLabel(Graphics2D g)
	{
		Point mouse = client.getMouseCanvasPosition();
		if (mouse == null || mouse.getX() < 0)
		{
			return;
		}
		for (PileLabel label : pileLabels)
		{
			Point at = project(label.x, label.y, 30);
			if (at == null || Math.hypot(at.getX() - mouse.getX(), at.getY() - mouse.getY()) > HOVER_PIXELS)
			{
				continue;
			}
			g.setFont(FontManager.getRunescapeBoldFont());
			int x = at.getX() - g.getFontMetrics().stringWidth(label.text) / 2;
			int y = at.getY() - 24;
			g.setColor(Color.BLACK);
			g.drawString(label.text, x + 1, y + 1);
			g.setColor(Color.YELLOW);
			g.drawString(label.text, x, y);
			return;
		}
	}

	/** Moves the HD look on by one frame. */
	private void updateHd(double dt)
	{
		double yaw = cameraAngle(client.getCameraYaw()) - boatTurn();
		updateHd(land, yaw, dt);
		onGround(true, () -> updateHd(sea, yaw, dt));
	}

	/** Moves one layer's HD effects on by one frame. */
	private static void updateHd(EffectLayer layer, double yaw, double dt)
	{
		layer.hd.getPainter().setCameraSide(Math.cos(yaw), Math.sin(yaw));
		layer.hd.update(dt);
		layer.moments.update();
	}

	/** Does something with the water as the ground, or the land or deck as usual. */
	private void onGround(boolean isSea, Runnable work)
	{
		isAtSea = isSea;
		try
		{
			work.run();
		}
		finally
		{
			isAtSea = false;
		}
	}

	/** How far the boat you see effects on is turned, in radians. Spots on a boat turn with it; the camera doesn't. */
	private double boatTurn()
	{
		if (view == WorldView.TOPLEVEL)
		{
			return 0;
		}
		WorldEntity boat = client.getTopLevelWorldView().worldEntities().byIndex(view);
		if (boat == null)
		{
			return 0;
		}
		return turnBetween(boat.transformToMainWorld(new LocalPoint(0, 0, view)),
			boat.transformToMainWorld(new LocalPoint(TURN_REACH, 0, view)));
	}

	/** The direction from one spot to another in radians, 0 being east, or 0 without both spots. */
	static double turnBetween(LocalPoint from, LocalPoint to)
	{
		return from == null || to == null ? 0 : Math.atan2(to.getY() - from.getY(), to.getX() - from.getX());
	}

	/** The camera's turn in radians. */
	static double cameraAngle(int yaw)
	{
		return yaw * Perspective.UNIT14;
	}

	/** Where a spot in the world is on screen, for the kit. */
	private Point2D projectSpot(double x, double y, double z)
	{
		if (!Double.isFinite(x + y + z))
		{
			return null;
		}
		try
		{
			Point at = project(x, y, z);
			return at == null ? null : new Point2D.Double(at.getX(), at.getY());
		}
		catch (RuntimeException e)
		{
			LOG.debug("Could not place a spot on screen", e);
			return null;
		}
	}

	/**
	 * WHAT: Draws one frame of effects.
	 * FUNCTION: dt is the time since the last frame, from System.nanoTime(), and each update(dt) moves things by that
	 * much. If there's nothing to draw it returns straight away. Otherwise it draws every particle (those on the sea
	 * beside a boat first), the HD look's effects, the pops that aren't over yet, and then the pile label.
	 * WHY: RuneLite calls this every frame. Moving things by real time keeps the motion smooth whatever the
	 * frame rate is.
	 * PRE: Client thread. g is the game's graphics.
	 * POST: Particles have moved and finished pops are gone.
	 * RETURN: null, because this overlay doesn't take up a box of its own
	 * THROWS: Nothing.
	 */
	@Override
	public Dimension render(Graphics2D g)
	{
		long nanos = System.nanoTime();
		double dt = lastNanos == 0 ? 0 : (nanos - lastNanos) / 1e9;
		lastNanos = nanos;
		// Guarded like the drawing below, so a bad frame time costs one frame, never the overlay.
		guardedDraw(g, () -> particles.update(dt));
		guardedDraw(g, () -> sea.particles.update(dt));
		if (hdOn)
		{
			guardedDraw(g, () -> updateHd(dt));
		}
		List<PileLabel> labels = pileLabels;
		boolean anyHd = hdOn && (!hd.getParticles().getLive().isEmpty() || !glowing.isEmpty());
		if (particles.getLive().isEmpty() && sea.isEmpty() && pops.isEmpty() && labels.isEmpty() && !anyHd)
		{
			return null;
		}
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		onGround(true, () -> drawSea(g));
		for (Particles.Particle p : particles.getLive())
		{
			guardedDraw(g, () -> drawParticle(g, p));
		}
		double now = nanos / 1e9;
		if (anyHd)
		{
			for (Pile pile : glowing)
			{
				// The painter is set to one floor of one worldview, so a pile elsewhere would glow in the wrong place.
				if (pile.view == view && pile.plane == plane)
				{
					guardedDraw(g, () -> PileLife.drawGlow(g, hd.getPainter(), pile, now));
				}
			}
			guardedDraw(g, () -> hd.draw(g));
		}
		Iterator<Pop> it = pops.iterator();
		while (it.hasNext())
		{
			Pop pop = it.next();
			double age = (now - pop.start) / pop.seconds;
			if (age >= 1)
			{
				it.remove();
				continue;
			}
			// Over your head is over the deck, even for a catch from the sea.
			boolean isSea = pop.isOverSea && config.popPlace() != ImmersiveSkillingConfig.PopPlace.OVER_YOU;
			guardedDraw(g, () -> onGround(isSea, () -> drawPop(g, pop, age)));
		}
		if (!labels.isEmpty())
		{
			guardedDraw(g, () -> drawPileLabel(g));
		}
		return null;
	}

	/** Draws everything on the sea beside your boat. */
	private void drawSea(Graphics2D g)
	{
		for (Particles.Particle p : sea.particles.getLive())
		{
			guardedDraw(g, () -> drawParticle(g, p));
		}
		if (hdOn)
		{
			guardedDraw(g, () -> sea.hd.draw(g));
		}
	}

	/**
	 * WHAT: Draws one thing, and puts the drawing settings back afterwards even if it fails.
	 * FUNCTION: It saves g's transform, composite (transparency), paint and stroke, runs draw inside a try, and
	 * restores all four in finally. A RuntimeException is logged at debug level and that one thing is skipped.
	 * WHY: Drawing changes those settings as it goes; if one particle failed halfway, every later one would be drawn
	 * moved, tinted or see-through. This keeps one bad particle from spoiling the frame.
	 * PRE: Client thread, while rendering.
	 * POST: g's transform, composite, paint and stroke are as they were before. (The font is not restored.)
	 * RETURN: Nothing.
	 * THROWS: Nothing; RuntimeExceptions are caught.
	 */
	private static void guardedDraw(Graphics2D g, Runnable draw)
	{
		AffineTransform transform = g.getTransform();
		Composite composite = g.getComposite();
		Paint paint = g.getPaint();
		Stroke stroke = g.getStroke();
		try
		{
			draw.run();
		}
		catch (RuntimeException e)
		{
			LOG.debug("Skipped drawing one effect after an error", e);
		}
		finally
		{
			g.setTransform(transform);
			g.setComposite(composite);
			g.setPaint(paint);
			g.setStroke(stroke);
		}
	}

	/**
	 * WHAT: Turns a spot in the world into a spot on the screen.
	 * FUNCTION: Perspective.localToCanvas() turns a world spot and height into a spot on your screen. For the sea
	 * beside a boat, the height the boat's map gives that spot is taken off again, which leaves the water's.
	 * WHY: Everything the overlay draws lives in the world but is painted on the flat screen. A boat's map has the sea
	 * at many heights, so a ring on the water stood up out of it (issue #31).
	 * PRE: Client thread. (x, y) are local units; z is the height above the ground.
	 * POST: Nothing changes.
	 * RETURN: the screen point, or null when it's off screen or behind the camera
	 * THROWS: Nothing.
	 */
	private Point project(double x, double y, double z)
	{
		LocalPoint lp = new LocalPoint((int) x, (int) y, view);
		WorldView boat = isAtSea && view != WorldView.TOPLEVEL ? client.getWorldView(view) : null;
		int extra = boat == null ? 0 : boat.getTileHeight(lp.getX(), lp.getY(), plane);
		return Perspective.localToCanvas(client, lp, plane, (int) z + extra);
	}

	/**
	 * WHAT: Makes a see-through colour from a hex colour and an alpha.
	 * FUNCTION: It splits 0xRRGGBB into red, green and blue with shifts, and turns alpha (0 to 1) into 0 to 255.
	 * WHY: Ripples and glows carry their own colour and fade, so they need a colour with a changing alpha.
	 * PRE: alpha is clamped to 0..1.
	 * POST: Nothing changes.
	 * RETURN: the colour
	 * THROWS: Nothing.
	 */
	private static Color colour(int rgb, double alpha)
	{
		return new Color((rgb >> 16) & 255, (rgb >> 8) & 255, rgb & 255, (int) Math.round(255 * Math.max(0,
			Math.min(1, alpha))));
	}

	/** How strong a tinted particle's soft halo is, from 0 to 1. */
	static final double TINT_HALO_ALPHA = 0.6;
	/** How strong a tinted particle's bright core is, from 0 to 1. */
	static final double TINT_CORE_ALPHA = 0.92;
	/** How far lighter() moves each colour channel toward white, from 0 (none) to 1 (white). */
	static final double LIGHTEN = 0.6;
	/** The largest value of one colour channel. */
	static final int CHANNEL_MAX = 255;
	/** The shift that pulls the red channel out of 0xRRGGBB. */
	static final int RED_SHIFT = 16;
	/** The shift that pulls the green channel out of 0xRRGGBB. */
	static final int GREEN_SHIFT = 8;
	/** Doubling a radius gives a width. */
	static final int HALVES = 2;

	/**
	 * WHAT: How far an item pop's icon moves left when text sits beside it, in pixels.
	 * FUNCTION: drawPop() shifts the icon by this to make room for the text.
	 * WHY: An icon on its own is centred; with text it moves over so the pair reads as one.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	static final int POP_ICON_SHIFT = 10;
	/** An untinted mote's soft halo: warm cream, and how strong it is. */
	static final int MOTE_HALO_RGB = 0xFFF0BE;
	static final double MOTE_HALO_ALPHA = 150 / (double) CHANNEL_MAX;
	/** An untinted mote's bright core, and how strong it is. */
	static final int MOTE_CORE_RGB = 0xFFFFEB;
	static final double MOTE_CORE_ALPHA = 230 / (double) CHANNEL_MAX;
	/** A mote's halo radius, in pixels. */
	static final float MOTE_RADIUS = 6f;
	/** An untinted glint's pale gold, and how strong it is. */
	static final int GLINT_RGB = 0xFFECAA;
	static final double GLINT_ALPHA = 230 / (double) CHANNEL_MAX;
	/** An untinted magic spark's green halo and pale core, and how strong each is. */
	static final int MAGIC_HALO_RGB = 0x78FF82;
	static final double MAGIC_HALO_ALPHA = 170 / (double) CHANNEL_MAX;
	static final int MAGIC_CORE_RGB = 0xDCFFDC;
	static final double MAGIC_CORE_ALPHA = 240 / (double) CHANNEL_MAX;

	/**
	 * WHAT: Makes a colour paler, moving it part of the way toward white.
	 * FUNCTION: In order:
	 * 1. It splits the colour into its red, green and blue parts (each 0 to 255).
	 * 2. It moves each part LIGHTEN of the way up to 255. With LIGHTEN at 0.6, a part at 100 becomes 100 + 155 *
	 *    0.6 = 193.
	 * 3. It packs the three parts back into one 0xRRGGBB colour.
	 * WHY: A tinted particle is drawn as a coloured halo with a paler core. That paler middle is what makes it look
	 * like a glowing point of light rather than a flat dot.
	 * PRE: rgb is 0xRRGGBB.
	 * POST: Nothing changes.
	 * RETURN: the lighter colour as 0xRRGGBB
	 * THROWS: Nothing.
	 */
	static int lighter(int rgb)
	{
		int r = (rgb >> RED_SHIFT) & CHANNEL_MAX;
		int g = (rgb >> GREEN_SHIFT) & CHANNEL_MAX;
		int b = rgb & CHANNEL_MAX;
		r += (int) Math.round((CHANNEL_MAX - r) * LIGHTEN);
		g += (int) Math.round((CHANNEL_MAX - g) * LIGHTEN);
		b += (int) Math.round((CHANNEL_MAX - b) * LIGHTEN);
		return (r << RED_SHIFT) | (g << GREEN_SHIFT) | b;
	}

	/**
	 * WHAT: Draws one particle in the style of its kind.
	 * FUNCTION: It projects the particle to the screen and works out alpha, which fades in fast and fades out over
	 * the last third of its life. Then a switch on p.kind draws its shape: CHIP is a small spinning rectangle,
	 * SPARK a short streak, DUST a soft round cloud, RIPPLE a flat ellipse that spreads out, GLOW a soft swelling
	 * light, and so on.
	 * WHY: Each kind has its own look so a burst of sparks looks nothing like a puff of dust or a splash.
	 * PRE: Client thread, while rendering.
	 * POST: The particle is drawn.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void drawParticle(Graphics2D g, Particles.Particle p)
	{
		Point at = project(p.x, p.y, p.z);
		if (at == null)
		{
			return;
		}
		double life = p.progress();
		// Fade in quickly, fade out over the last third.
		float alpha = (float) (Math.min(1, life / 0.08) * (life > 0.66 ? 1 - (life - 0.66) / 0.34 : 1));
		int x = at.getX();
		int y = at.getY();
		switch (p.kind)
		{
			case CHIP:
			{
				AffineTransform t = g.getTransform();
				g.translate(x, y);
				g.rotate(p.age * p.spin);
				g.setColor(new Color(178, 132, 74, (int) (230 * alpha)));
				g.fillRect(-3, -1, 6, 3);
				g.setTransform(t);
				break;
			}
			case SPARK:
			{
				Point tail = project(p.x - p.vx * 0.03, p.y - p.vy * 0.03, p.z - p.vz * 0.03);
				g.setStroke(new BasicStroke(p.size, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
				g.setColor(new Color(255, 205, 90, (int) (220 * alpha)));
				if (tail != null)
				{
					g.draw(new Line2D.Double(tail.getX(), tail.getY(), x, y));
				}
				g.setColor(new Color(255, 250, 220, (int) (240 * alpha)));
				g.fill(new Ellipse2D.Double(x - 1, y - 1, 2, 2));
				break;
			}
			case DUST:
			{
				double r = p.size * (0.6 + life);
				g.setPaint(new RadialGradientPaint(new Point2D.Double(x, y), (float) r, new float[]{0f, 1f},
					new Color[]{new Color(205, 195, 180, (int) (90 * alpha)), new Color(205, 195, 180, 0)}));
				g.fill(new Ellipse2D.Double(x - r, y - r, r * 2, r * 2));
				break;
			}
			case STEAM:
			case SMOKE:
			{
				// Puffs that swell as they rise: white steam, or dark smoke.
				boolean smoke = p.kind == Particles.Kind.SMOKE;
				double r = p.size * (0.5 + life * (smoke ? 1.5 : 1.2));
				Color c = smoke ? new Color(50, 46, 44, (int) (150 * alpha)) : new Color(245, 248, 255,
					(int) (80 * alpha));
				g.setPaint(new RadialGradientPaint(new Point2D.Double(x, y), (float) r, new float[]{0f, 1f},
					new Color[]{c, new Color(c.getRed(), c.getGreen(), c.getBlue(), 0)}));
				g.fill(new Ellipse2D.Double(x - r, y - r, r * 2, r * 2));
				break;
			}
			case DROPLET:
				g.setColor(new Color(205, 232, 255, (int) (210 * alpha)));
				g.fill(new Ellipse2D.Double(x - 1.2, y - 1.2, 2.4, 2.4));
				break;
			case EMBER:
			{
				float pulse = (float) Math.sin(life * Math.PI);
				g.setPaint(new RadialGradientPaint(new Point2D.Double(x, y), 4f, new float[]{0f, 1f},
					new Color[]{new Color(255, 160, 60, (int) (160 * pulse)), new Color(255, 160, 60, 0)}));
				g.fill(new Ellipse2D.Double(x - 4, y - 4, 8, 8));
				g.setColor(new Color(255, 220, 140, (int) (230 * pulse)));
				g.fill(new Ellipse2D.Double(x - 1, y - 1, 2, 2));
				break;
			}
			case BUBBLE:
				g.setStroke(new BasicStroke(1f));
				g.setColor(new Color(190, 240, 210, (int) (200 * alpha)));
				g.draw(new Ellipse2D.Double(x - p.size, y - p.size, p.size * 2, p.size * 2));
				g.setColor(new Color(255, 255, 255, (int) (180 * alpha)));
				g.fill(new Ellipse2D.Double(x - p.size * 0.5, y - p.size * 0.6, 1.2, 1.2));
				break;
			case GLINT:
			{
				// A four-point twinkle that grows and shrinks.
				double r = 1 + p.size * Math.sin(life * Math.PI);
				g.setStroke(new BasicStroke(1.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
				g.setColor(colour(p.tinted ? p.rgb : GLINT_RGB,
					(p.tinted ? TINT_CORE_ALPHA : GLINT_ALPHA) * alpha));
				g.draw(new Line2D.Double(x - r, y, x + r, y));
				g.draw(new Line2D.Double(x, y - r, x, y + r));
				break;
			}
			case LEAF:
			{
				AffineTransform t = g.getTransform();
				g.translate(x, y);
				g.rotate(p.age * p.spin);
				g.setColor(new Color(110, 170, 80, (int) (230 * alpha)));
				g.fill(new Ellipse2D.Double(-3, -1.3, 6, 2.6));
				g.setTransform(t);
				break;
			}
			case MOTE:
			{
				// A soft halo with a bright core, breathing as it rises.
				float glow = (float) Math.sin(life * Math.PI);
				// A tinted mote (gold for a star, green for anima) keeps the same shape in its own colour.
				int haloRgb = p.tinted ? p.rgb : MOTE_HALO_RGB;
				Color halo = colour(haloRgb, (p.tinted ? TINT_HALO_ALPHA : MOTE_HALO_ALPHA) * glow);
				Color clear = colour(haloRgb, 0);
				g.setPaint(new RadialGradientPaint(new Point2D.Double(x, y), MOTE_RADIUS, new float[]{0f, 1f},
					new Color[]{halo, clear}));
				g.fill(new Ellipse2D.Double(x - MOTE_RADIUS, y - MOTE_RADIUS, MOTE_RADIUS * HALVES,
					MOTE_RADIUS * HALVES));
				g.setColor(p.tinted ? colour(lighter(p.rgb), TINT_CORE_ALPHA * glow)
					: colour(MOTE_CORE_RGB, MOTE_CORE_ALPHA * glow));
				g.fill(new Ellipse2D.Double(x - 1.2, y - 1.2, 2.4, 2.4));
				break;
			}
			case MAGIC:
				g.setPaint(new RadialGradientPaint(new Point2D.Double(x, y), 4f, new float[]{0f, 1f},
					new Color[]{colour(p.tinted ? p.rgb : MAGIC_HALO_RGB,
						(p.tinted ? TINT_HALO_ALPHA : MAGIC_HALO_ALPHA) * alpha),
						colour(p.tinted ? p.rgb : MAGIC_HALO_RGB, 0)}));
				g.fill(new Ellipse2D.Double(x - 4, y - 4, 8, 8));
				g.setColor(p.tinted ? colour(lighter(p.rgb), TINT_CORE_ALPHA * alpha)
					: colour(MAGIC_CORE_RGB, MAGIC_CORE_ALPHA * alpha));
				g.fill(new Ellipse2D.Double(x - 1, y - 1, 2, 2));
				break;
			case SOIL:
				g.setColor(new Color(96, 70, 44, (int) (230 * alpha)));
				g.fill(new Ellipse2D.Double(x - 1.5, y - 1.5, 3, 3));
				break;
			case STONE:
			{
				AffineTransform t = g.getTransform();
				g.translate(x, y);
				g.rotate(p.age * p.spin);
				g.setColor(new Color(132, 126, 118, (int) (235 * alpha)));
				g.fillRect(-2, -2, 4, 3);
				g.setTransform(t);
				break;
			}
			case FALLING_LEAF:
			{
				// Swings side to side as it falls.
				AffineTransform t = g.getTransform();
				g.translate(x + Math.sin(p.age * 3 + p.spin) * 6, y);
				g.rotate(Math.sin(p.age * 2.5 + p.spin) * 0.9);
				g.setColor(new Color(96, 152, 64, (int) (230 * alpha)));
				g.fill(new Ellipse2D.Double(-3.5, -1.5, 7, 3));
				g.setTransform(t);
				break;
			}
			case RIPPLE:
			{
				// A flat ring on the ground or water, sized by projecting its edge.
				double r = p.size * (0.25 + 0.75 * Motion.easeOut(life));
				Point edge = project(p.x + r, p.y, p.z);
				if (edge != null)
				{
					double rx = Math.max(2, Math.hypot(edge.getX() - x, edge.getY() - y));
					g.setStroke(new BasicStroke(1.6f));
					g.setColor(colour(p.rgb, 0.8 * (1 - life)));
					g.draw(new Ellipse2D.Double(x - rx, y - rx * 0.42, rx * 2, rx * 0.84));
				}
				break;
			}
			case GLOW:
			{
				// A flash of light: swells and fades.
				double k = Math.sin(life * Math.PI);
				Point edge = project(p.x + p.size, p.y, p.z);
				double r = edge == null ? p.size / 4 : Math.max(4, Math.hypot(edge.getX() - x,
					edge.getY() - y)) * (0.6 + 0.4 * k);
				g.setPaint(new RadialGradientPaint(new Point2D.Double(x, y), (float) r, new float[]{0f, 0.4f, 1f},
					new Color[]{colour(p.rgb, 0.55 * k), colour(p.rgb, 0.2 * k), colour(p.rgb, 0)}));
				g.fill(new Ellipse2D.Double(x - r, y - r, r * 2, r * 2));
				break;
			}
			default:
				g.setStroke(new BasicStroke(1.4f));
				g.setColor(new Color(214, 176, 112, (int) (220 * alpha)));
				g.draw(new Arc2D.Double(x - 3.5, y - 2.5, 7, 5, p.spin * 20, 220, Arc2D.OPEN));
				break;
		}
	}

	/**
	 * WHAT: Draws one item pop, rising and fading.
	 * FUNCTION: In order:
	 * 1. It works out how far the pop has risen (up to POP_RISE, easing out as it ages) and how big to draw it (the
	 *    Pop size setting).
	 * 2. It picks where: over your head if "Pops appear" is "Over you", otherwise POP_HEIGHT above where
	 *    the item landed.
	 * 3. It fades the pop in, gives it a little bounce, then draws the icon and the text at that size. "Pop icon" and
	 *    "Pop text" can hide either part (issue #29); with both off, item pops show nothing. Pops that never have an
	 *    icon (level-ups, Agility XP, achievements) always show their text.
	 * WHY: Pops tell you at a glance what you just got and how many. Size and place are settings because people
	 * play at very different zoom levels.
	 * PRE: Client thread, while rendering. age is 0..1 through the pop's life.
	 * POST: The pop is drawn.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void drawPop(Graphics2D g, Pop pop, double age)
	{
		boolean itemPop = pop.itemId > 0;
		BufferedImage icon = itemPop && config.popIcon() ? itemManager.getImage(pop.itemId) : null;
		boolean showText = showsPopText(itemPop, config.popText());
		if (icon == null && !showText)
		{
			return;
		}
		double rise = Motion.smooth(age) * POP_RISE;
		double size = popScaleFactor(config.popScale());
		// Issue #16: pops can rise over your head instead of where the item landed.
		Player you = client.getLocalPlayer();
		boolean overYou = config.popPlace() == ImmersiveSkillingConfig.PopPlace.OVER_YOU && you != null
			&& you.getLocalLocation() != null;
		Point at = overYou ? project(you.getLocalLocation().getX(), you.getLocalLocation().getY(),
			you.getLogicalHeight() + POP_OVER_HEAD + rise) : project(pop.x, pop.y, POP_HEIGHT + rise);
		if (at == null)
		{
			return;
		}
		float alpha = (float) (age < 0.12 ? age / 0.12 : 1 - Motion.smooth((age - 0.55) / 0.45));
		// Bounces in, slightly overshooting.
		double scale = age < 0.18 ? 0.5 + 0.7 * Motion.smooth(age / 0.18) - 0.2 * Motion.smooth((age - 0.1) / 0.08) : 1;
		Composite old = g.getComposite();
		AffineTransform t = g.getTransform();
		g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.max(0f, Math.min(1f, alpha))));
		g.translate(at.getX(), at.getY() - pop.lane * (showText ? LANE_PIXELS : ICON_LANE_PIXELS) * size);
		g.scale(scale * size, scale * size);
		g.setFont(FontManager.getRunescapeBoldFont());
		// Text on its own sits centred too.
		int textX = -g.getFontMetrics().stringWidth(pop.text) / HALVES;
		if (icon != null)
		{
			// An icon on its own sits centred; with text beside it, it moves left to make room.
			int iconX = showText ? -icon.getWidth() / HALVES - POP_ICON_SHIFT : -icon.getWidth() / HALVES;
			g.drawImage(icon, iconX, -icon.getHeight() / 2, null);
			textX = icon.getWidth() / 2 - 6;
		}
		if (showText)
		{
			g.setColor(Color.BLACK);
			g.drawString(pop.text, textX + 1, 5);
			g.setColor(new Color(pop.rgb));
			g.drawString(pop.text, textX, 4);
		}
		g.setTransform(t);
		g.setComposite(old);
	}

	/**
	 * WHAT: Turns the Pop size percent into the scale pops are drawn at.
	 * FUNCTION: It clamps percent between POP_SCALE_MIN and POP_SCALE_MAX, then divides by 100.
	 * WHY: Issue #29: the slider is saved as a whole percent. Clamping keeps a hand-edited settings file from
	 * drawing pops tiny or huge.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: 0.5 to 2.0
	 * THROWS: Nothing.
	 */
	static double popScaleFactor(int percent)
	{
		int clamped = Math.max(ImmersiveSkillingConfig.POP_SCALE_MIN,
			Math.min(ImmersiveSkillingConfig.POP_SCALE_MAX, percent));
		return clamped / (double) ImmersiveSkillingConfig.POP_SCALE_NORMAL;
	}

	/**
	 * WHAT: Whether a pop draws its text.
	 * FUNCTION: It's true when "Pop text" is on, or when the pop has no icon.
	 * WHY: Issue #29 lets you hide the text, but level-ups, Agility XP and achievement pops are text only, so hiding
	 * their text would hide them completely.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: true to draw the text
	 * THROWS: Nothing.
	 */
	static boolean showsPopText(boolean hasIcon, boolean textOn)
	{
		return textOn || !hasIcon;
	}
}
