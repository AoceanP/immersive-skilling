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
package com.immersiveskilling.kit.props;

import com.immersiveskilling.kit.core.Checks;
import com.immersiveskilling.kit.core.GameUnits;
import com.immersiveskilling.kit.core.Motion;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import net.runelite.api.Client;
import net.runelite.api.Model;
import net.runelite.api.Perspective;
import net.runelite.api.RuneLiteObject;
import net.runelite.api.WorldView;
import net.runelite.api.coords.LocalPoint;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * WHAT: Looks after every 3D model a plugin puts in the world: logs on piles, flying coins, cooling bars, the imp.
 * FUNCTION: launch() makes a prop and tells it where to fly. Once a frame, update() moves each prop along its arc,
 * spins it, grows or shrinks it, cools it if it's hot, and removes it once its time is up. getModels() builds the
 * models they wear. A prop can follow a PropPath instead of an arc, for smoother movement such as a Toss.
 * WHY: Particles are flat shapes; props are the real game models that make an effect feel solid. With all of this in
 * one place an effect just says "fly this item from here to there", and the timing, cooling, sizing and tidying up
 * are handled the same way everywhere.
 * PRE: Client thread, because game objects may only be touched there. Spots are in local units, heights are above
 * the ground, and times are in seconds on whatever clock the plugin passes to update().
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: Nothing.
 */
public final class Props
{
	/** Logs at debug level only, as the Plugin Hub asks. */
	private static final Logger LOG = LoggerFactory.getLogger(Props.class);
	/** The shortest a flight can be, in seconds, so one with no length can't divide by zero. */
	public static final double MIN_FLIGHT_SECONDS = 0.001;
	/** How long a clearing prop takes to shrink away, in seconds ... */
	public static final double SHRINK_SECONDS = 0.35;
	/** ... and how much later each one goes than the last. */
	public static final double SHRINK_STAGGER = 0.05;
	/** Growing in: the size it starts at, as a share of full size. */
	public static final double GROW_START_SIZE = 0.3;
	/** Growing in: the size it overshoots to before it settles. */
	public static final double GROW_PEAK_SIZE = 1.12;
	/** Growing in: how far through it reaches that peak, 0 to 1. */
	public static final double GROW_PEAK_AT = 0.7;
	/** Landing: how far through the flight its hop starts, 0 to 1 ... */
	public static final double LAND_HOP_FROM = 0.7;
	/** ... and how high it goes, in local units, before it fades out. */
	public static final double LAND_HOP_HEIGHT = 10;
	/** A nudge, when something lands on the pile: how long the hop lasts, in seconds ... */
	public static final double NUDGE_SECONDS = 0.35;
	/** ... and how high it goes, in local units, before it fades out. */
	public static final double NUDGE_HEIGHT = 4;
	/** A prop that changes size is shown at this many sizes up to full, so each item needs few models. */
	public static final int SIZE_STEPS = 8;
	/** The smallest scale a shrinking prop is drawn at, so its model never collapses. */
	public static final int SMALLEST_SCALE = 16;
	/** How much later each prop goes than the one above it when a pile clears from the top, in seconds. */
	public static final double CLEAR_STAGGER = 0.08;

	/** The game client, for making objects and reading the ground. */
	private final Client client;
	/** The models props wear. */
	private final PropModels models;
	/** Every prop there is, oldest first. */
	private final List<Prop> props = new ArrayList<>();
	/** The worldview new props go in. */
	private int view = WorldView.TOPLEVEL;
	/** Whether new props are golden. */
	private boolean golden;
	/** Filled in by each path in turn, once a frame. */
	private final PropPose pose = new PropPose();

	/**
	 * WHAT: Makes an empty prop manager.
	 * FUNCTION: Stores the client and makes its own PropModels.
	 * WHY: A plugin makes one when it starts and keeps it until it stops.
	 * PRE: None.
	 * POST: No props exist yet, and new ones would go in the main world.
	 * RETURN: Nothing (a constructor).
	 * THROWS: NullPointerException if client is null.
	 */
	public Props(Client client)
	{
		this.client = Checks.notNull(client, "client");
		this.models = new PropModels(client);
	}

	/**
	 * WHAT: The models props wear.
	 * FUNCTION: Returns this manager's own PropModels.
	 * WHY: An effect asks it for the model to launch, and a resized prop shares the same cache.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the models, never null
	 * THROWS: Nothing.
	 */
	public PropModels getModels()
	{
		return models;
	}

	/**
	 * WHAT: Sets which worldview new props go in: the main world, or your boat.
	 * FUNCTION: Stores it; every launch() after this uses it.
	 * WHY: On a Sailing boat, props must live in the boat's worldview so they sail along with you instead of being
	 * left in the sea.
	 * PRE: id is a worldview's id.
	 * POST: Props launched from now on go into that worldview.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	public void setView(int id)
	{
		view = id;
	}

	/**
	 * WHAT: The worldview new props go in.
	 * FUNCTION: Returns the one set by setView().
	 * WHY: A plugin remembers it with each pile, so it knows which piles are on your boat.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the worldview's id, or WorldView.TOPLEVEL (the main world) before one is set
	 * THROWS: Nothing.
	 */
	public int getView()
	{
		return view;
	}

	/**
	 * WHAT: Makes the next props golden, for a rare moment.
	 * FUNCTION: Stores the setting; launch() copies it onto each new prop.
	 * WHY: The plugin turns this on just before playing a rare moment's effect and off right after, so only that
	 * item turns gold.
	 * PRE: Client thread.
	 * POST: New props pick up this setting when they're launched.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	public void setGolden(boolean gold)
	{
		golden = gold;
	}

	/**
	 * WHAT: How many props are in a group.
	 * FUNCTION: Counts the ones whose group matches.
	 * WHY: Used to check how full things are, and by tests.
	 * PRE: Client thread.
	 * POST: Nothing changes.
	 * RETURN: the count
	 * THROWS: NullPointerException if group is null.
	 */
	public int count(PropGroup group)
	{
		Checks.notNull(group, "group");
		int found = 0;
		for (Prop p : props)
		{
			if (p.group == group)
			{
				found++;
			}
		}
		return found;
	}

	/**
	 * WHAT: How many props exist right now, in any group.
	 * FUNCTION: The list's size.
	 * WHY: Used by tests to check effects add props and tidy them up.
	 * PRE: Client thread.
	 * POST: Nothing changes.
	 * RETURN: the count
	 * THROWS: Nothing.
	 */
	public int size()
	{
		return props.size();
	}

	/**
	 * WHAT: Throws a model through the air from one spot to another.
	 * FUNCTION: In order:
	 * 1. Makes a new object in the world wearing the model, and wraps it as a Prop.
	 * 2. Writes down the trip: where from, where to, how high it arcs (peak) and how long it takes (duration, never
	 *    less than MIN_FLIGHT_SECONDS).
	 * 3. Puts it at the start, shows it, and adds it to the list so update() moves it every frame.
	 * WHY: This is the heart of every effect: logs onto the pile, catches into the basket, ore out of the rock and
	 * coins to you.
	 * PRE: Client thread. now is when the flight starts; one in the future waits unseen until then. bounce adds a
	 * small hop as it lands. orientation is in game turn units.
	 * POST: A new object is in the world, unless null is returned.
	 * RETURN: the prop, so the effect can add a spin, a size or more flights, or null if there was no model or the
	 * view it would go in has gone, as when a boat sails off
	 * THROWS: NullPointerException if group is null; IllegalArgumentException if a spot, height, peak or time isn't
	 * a real number, or duration is negative.
	 */
	public Prop launch(Model model, PropGroup group, int plane, double fromX, double fromY, double fromZ, double toX,
		double toY, double toZ, double peak, double duration, boolean bounce, int orientation, double now)
	{
		Checks.notNull(group, "group");
		Checks.finite(fromX, "fromX");
		Checks.finite(fromY, "fromY");
		Checks.finite(fromZ, "fromZ");
		Checks.finite(toX, "toX");
		Checks.finite(toY, "toY");
		Checks.finite(toZ, "toZ");
		Checks.finite(peak, "peak");
		Checks.notNegative(duration, "duration");
		Checks.finite(now, "now");
		if (model == null || client.getWorldView(view) == null)
		{
			return null;
		}
		RuneLiteObject object = client.createRuneLiteObject();
		object.setModel(model);
		object.setOrientation(orientation);
		Prop p = new Prop(object, group, plane, view);
		p.golden = golden;
		p.fromX = fromX;
		p.fromY = fromY;
		p.fromZ = fromZ;
		p.toX = toX;
		p.toY = toY;
		p.toZ = toZ;
		p.peak = peak;
		p.start = now;
		p.duration = Math.max(MIN_FLIGHT_SECONDS, duration);
		p.bounce = bounce;
		p.baseOrientation = orientation;
		place(p, fromX, fromY, fromZ);
		object.setActive(true);
		props.add(p);
		return p;
	}

	/**
	 * WHAT: Puts a prop in the world that follows a path.
	 * FUNCTION: Makes the object and tracks it. It stays hidden until its time comes; from then on update() puts it on
	 * the path and moves it. It's also hidden whenever its size is 0.
	 * WHY: A path is one smooth rule for the whole trip, where an arc needs a hop tacked on at the end.
	 * PRE: Client thread. now is on the clock update() is given; it may be in the future, to start later.
	 * POST: The prop is tracked. It stays until it leaves, expires or is cleared.
	 * RETURN: the prop, for stir(), rock() and leave(), or null if its worldview is gone
	 * THROWS: NullPointerException if look, group or path is null; IllegalArgumentException if now isn't
	 * a real number.
	 */
	public Prop launch(PropLook look, PropGroup group, int plane, PropPath path, double now)
	{
		Checks.notNull(look, "look");
		Checks.notNull(group, "group");
		Checks.notNull(path, "path");
		Checks.finite(now, "now");
		if (client.getWorldView(view) == null)
		{
			return null;
		}
		Prop p = new Prop(client.createRuneLiteObject(), group, plane, view);
		p.look = look;
		p.path = path;
		p.start = now;
		props.add(p);
		return p;
	}

	/**
	 * WHAT: Makes everything on one pile hop a little.
	 * FUNCTION: Sets nudgeStart on every prop of that pile that has landed.
	 * WHY: When a new item lands, everything already on the pile jumps slightly, as if it was knocked. It makes the
	 * pile feel alive.
	 * PRE: Client thread. pile is the pile's id; at is when the hop starts, 0 or later.
	 * POST: The props will hop then. Props still to do their landing hop are left alone, and so are those that follow a
	 * path: they hop with stir().
	 * RETURN: Nothing.
	 * THROWS: IllegalArgumentException if at is negative or not a real number.
	 */
	public void nudgePile(int pile, double at)
	{
		Checks.notNegative(at, "at");
		for (Prop p : props)
		{
			if (p.pile == pile && !p.bounce)
			{
				p.nudgeStart = at;
			}
		}
	}

	/**
	 * WHAT: Makes every landed prop in a group hop a little.
	 * FUNCTION: As nudgePile(), but for a whole group.
	 * WHY: Used for baskets, which have no pile.
	 * PRE: Client thread. at is when the hop starts, 0 or later.
	 * POST: The props will hop then. Props still to do their landing hop are left alone, and so are those that follow a
	 * path: they hop with stir().
	 * RETURN: Nothing.
	 * THROWS: NullPointerException if group is null; IllegalArgumentException if at is negative or not a real number.
	 */
	public void nudge(PropGroup group, double at)
	{
		Checks.notNull(group, "group");
		Checks.notNegative(at, "at");
		for (Prop p : props)
		{
			if (p.group == group && !p.bounce)
			{
				p.nudgeStart = at;
			}
		}
	}

	/**
	 * WHAT: Clears one pile gently, item by item.
	 * FUNCTION: shrinkAway() for each of its props that isn't already going, each a little after the last.
	 * WHY: A pile that blinked out at once looked like a glitch. Shrinking item by item reads as the pile being
	 * cleared. A time slightly in the future (as for the imp) waits a moment first. Only props given resize() can
	 * shrink; the others just go at their turn.
	 * PRE: Client thread. pile is the pile's id; now is when the shrinking starts.
	 * POST: The pile's props are FLOATING, on no pile, and will go one after another.
	 * RETURN: Nothing.
	 * THROWS: IllegalArgumentException if now isn't a real number.
	 */
	public void dissolvePile(int pile, double now)
	{
		Checks.finite(now, "now");
		int turn = 0;
		for (Prop p : props)
		{
			if (p.pile == pile && p.group != PropGroup.FLOATING)
			{
				shrinkAway(p, now, turn++);
			}
		}
	}

	/**
	 * WHAT: Clears one pile from the top down.
	 * FUNCTION: Finds the pile's props that follow paths, highest first and anything in the BASKET group last, and
	 * tells each to leave a little after the one before.
	 * WHY: Taking the bottom away first leaves the rest hanging in the air, and a container should go last.
	 * PRE: Client thread. now is on the clock update() is given.
	 * POST: They stop counting as part of the pile straight away, so a new one can start.
	 * RETURN: when the last one is gone, in seconds; now if there were none
	 * THROWS: IllegalArgumentException if now isn't a real number.
	 */
	public double clearFromTop(int pile, double now)
	{
		Checks.finite(now, "now");
		List<Prop> going = new ArrayList<>();
		for (Prop p : props)
		{
			if (p.pile == pile && p.path != null)
			{
				going.add(p);
			}
		}
		going.sort(Comparator.comparing((Prop p) -> p.group == PropGroup.BASKET)
			.thenComparing(p -> -restingHeight(p)));
		double at = now;
		for (Prop p : going)
		{
			p.leave(at);
			p.group = PropGroup.FLOATING;
			p.pile = Prop.NO_PILE;
			at += CLEAR_STAGGER;
		}
		return going.isEmpty() ? now : at - CLEAR_STAGGER + Prop.LEAVE_SECONDS;
	}

	/**
	 * WHAT: How high a prop lies once it's still.
	 * FUNCTION: Asks its path about the moment it comes to rest.
	 * WHY: One still in the air when its pile clears belongs where it was going to land.
	 * PRE: The prop follows a path.
	 * POST: The shared pose is overwritten.
	 * RETURN: the height above the ground
	 * THROWS: Nothing.
	 */
	private double restingHeight(Prop p)
	{
		pose.reset();
		p.path.at(p.path.restsAt(), pose);
		return pose.z;
	}

	/**
	 * WHAT: Clears a whole group gently, item by item.
	 * FUNCTION: shrinkAway() for each of its props, each a little after the last, as in dissolvePile().
	 * WHY: Walking away or banking clears every pile; doing it gently looks deliberate rather than broken.
	 * PRE: Client thread. now is when the shrinking starts.
	 * POST: The group's props are FLOATING, on no pile, and will go one after another.
	 * RETURN: Nothing.
	 * THROWS: NullPointerException if group is null; IllegalArgumentException if now isn't a real number.
	 */
	public void dissolve(PropGroup group, double now)
	{
		Checks.notNull(group, "group");
		Checks.finite(now, "now");
		int turn = 0;
		for (Prop p : props)
		{
			if (p.group == group)
			{
				shrinkAway(p, now, turn++);
			}
		}
	}

	/**
	 * WHAT: Sends one prop of a clearing pile or group on its way.
	 * FUNCTION: Takes it off its pile, makes it FLOATING, and has it go after SHRINK_SECONDS, plus SHRINK_STAGGER
	 * for each turn, shrinking meanwhile if it can be resized. One already going sooner keeps its own time.
	 * WHY: dissolvePile() and dissolve() clear things the same way.
	 * PRE: turn is 0 for the first to go.
	 * POST: The prop has a time to go by.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private static void shrinkAway(Prop p, double now, int turn)
	{
		p.group = PropGroup.FLOATING;
		p.pile = Prop.NO_PILE;
		p.expires = Math.min(p.expires, now + SHRINK_SECONDS + turn * SHRINK_STAGGER);
		p.shrinkOut = SHRINK_SECONDS;
	}

	/**
	 * WHAT: How big a prop should be right now, as a share of full size.
	 * FUNCTION: Growing in, it swells from GROW_START_SIZE to GROW_PEAK_SIZE and settles back to 1, a little
	 * overshoot that looks bouncy. Shrinking out, it eases down to 0. Otherwise it's 1.
	 * WHY: Plain maths, apart from the game, so tests can check every moment.
	 * PRE: age is seconds since its current flight began, so a prop with a grow time grows in again on each flight;
	 * left is seconds until it goes. growIn and shrinkOut are in seconds, 0 for none.
	 * POST: Nothing changes.
	 * RETURN: the size, 0 to GROW_PEAK_SIZE
	 * THROWS: Nothing.
	 */
	public static double sizeAt(double age, double left, double growIn, double shrinkOut)
	{
		double size = 1;
		if (growIn > 0 && age < growIn)
		{
			double u = Motion.clamp(age / growIn);
			size = u < GROW_PEAK_AT
				? GROW_START_SIZE + (GROW_PEAK_SIZE - GROW_START_SIZE) * Motion.smooth(u / GROW_PEAK_AT)
				: GROW_PEAK_SIZE - (GROW_PEAK_SIZE - 1) * Motion.smooth((u - GROW_PEAK_AT) / (1 - GROW_PEAK_AT));
		}
		if (shrinkOut > 0 && left < shrinkOut)
		{
			size *= Motion.smooth(Math.max(0, left) / shrinkOut);
		}
		return size;
	}

	/**
	 * WHAT: Moves, spins, sizes and cools every prop, once a frame.
	 * FUNCTION: For each prop: removes it if isOver(), hides it if it's still waiting to start (showing()), and
	 * otherwise lets animate() move it on. Each is handled inside its own try, so one that fails is removed and the
	 * rest keep moving.
	 * WHY: Called every frame with the real time, so everything stays smooth at any frame rate.
	 * PRE: Client thread. now is the current time, on the same clock launch() was given.
	 * POST: Props are moved or removed.
	 * RETURN: Nothing.
	 * THROWS: IllegalArgumentException if now isn't a real number. A prop that fails is logged at debug level with
	 * its item's id.
	 */
	public void update(double now)
	{
		Checks.finite(now, "now");
		Iterator<Prop> it = props.iterator();
		while (it.hasNext())
		{
			Prop p = it.next();
			try
			{
				if (isOver(p, now))
				{
					p.object.setActive(false);
					it.remove();
				}
				else if (p.path != null)
				{
					follow(p, now);
				}
				else if (showing(p, now))
				{
					animate(p, now);
				}
			}
			catch (RuntimeException e)
			{
				// A prop that can't be moved is taken out, so it never gets stuck or breaks the others.
				LOG.debug("Removed the prop for item {} after an error", p.itemId, e);
				it.remove();
				hide(p);
			}
		}
	}

	/**
	 * WHAT: Moves one prop along its path.
	 * FUNCTION: In order:
	 * 1. Hides it if it hasn't started yet.
	 * 2. Asks its path where it is.
	 * 3. Adds the little hops of a stir, if it's at rest, and the turns of a rock.
	 * 4. Lifts and shrinks it if it's leaving.
	 * 5. Puts it there in the model its look picks for that size, or hides it if there's nothing to see.
	 * WHY: Everything that can happen to it is added up into one pose, so no two of them can fight over it.
	 * PRE: Client thread. The prop follows a path.
	 * POST: The object is where it should be, or hidden.
	 * RETURN: Nothing.
	 * THROWS: Whatever its path or look throws; update() removes the prop.
	 */
	private void follow(Prop p, double now)
	{
		double age = now - p.start;
		if (age < 0)
		{
			return;
		}
		pose.reset();
		p.path.at(age, pose);
		double stirred = now - p.stirStart;
		if (stirred >= 0 && age >= p.path.restsAt())
		{
			pose.z += p.stirHeight * Math.exp(-stirred * Prop.STIR_CALM)
				* Math.abs(Math.sin(stirred * Prop.STIR_RATE));
		}
		double rocked = now - p.rockStart;
		if (rocked >= 0)
		{
			pose.orientation += p.rockReach * Math.exp(-rocked * Prop.ROCK_CALM) * Math.sin(rocked * Prop.ROCK_RATE);
		}
		double leaving = (now - p.leaveStart) / Prop.LEAVE_SECONDS;
		if (leaving > 0)
		{
			pose.z += Prop.LEAVE_LIFT * Math.sin(Math.min(1, leaving * 2) * Math.PI / 2);
			pose.size *= 1 - Motion.smooth(leaving);
		}
		Model model = pose.size > 0 ? p.look.model(pose.size, now) : null;
		if (model != null && model != p.shownModel)
		{
			p.object.setModel(model);
			p.shownModel = model;
		}
		boolean show = pose.size > 0 && p.shownModel != null;
		if (show)
		{
			// To the nearest whole unit. place() cuts the rest off, which would make a resting prop flicker by one.
			place(p, Math.rint(pose.x), Math.rint(pose.y), Math.rint(pose.z));
			p.object.setOrientation((int) Math.round(pose.orientation) & GameUnits.TURN_MASK);
		}
		if (p.object.isActive() != show)
		{
			p.object.setActive(show);
		}
	}

	/**
	 * WHAT: Whether a prop's time is up.
	 * FUNCTION: True once now reaches expires, or when the worldview it lives in is gone.
	 * WHY: A boat's worldview goes away when it leaves the scene, and its props must go with it.
	 * PRE: Client thread.
	 * POST: Nothing changes.
	 * RETURN: true if it should be removed
	 * THROWS: Nothing.
	 */
	private boolean isOver(Prop p, double now)
	{
		return now >= p.expires || client.getWorldView(p.view) == null;
	}

	/**
	 * WHAT: Shows or hides a prop, and says whether it has started.
	 * FUNCTION: It's hidden before its flight starts and while it's shrunk to nothing. The object is only touched
	 * when that changes.
	 * WHY: A prop that starts a moment later (the bar after the ore, the second coin) waits unseen.
	 * PRE: Client thread.
	 * POST: The object is shown or hidden to match.
	 * RETURN: true once its flight has started
	 * THROWS: Nothing.
	 */
	private static boolean showing(Prop p, double now)
	{
		boolean started = now >= p.start;
		boolean show = started && p.shownSize != 0;
		if (p.object.isActive() != show)
		{
			p.object.setActive(show);
		}
		return started;
	}

	/**
	 * WHAT: Moves one prop on to where and how it should be now.
	 * FUNCTION: In order:
	 * 1. Starts its next queued flight, if that's due (nextLeg()).
	 * 2. Flies it (fly()), or once it has landed hops it if it was nudged (hop()).
	 * 3. Cools it if it's hot (coolDown()). In the frame it finishes cooling, the rest waits for the next frame.
	 * 4. Sizes it if it has an item (fitSize()).
	 * 5. Turns it if it spins (turn()).
	 * WHY: update() calls it for every prop that has started.
	 * PRE: Client thread; now is at or after its start.
	 * POST: The object is moved.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void animate(Prop p, double now)
	{
		nextLeg(p, now);
		double u = Motion.clamp((now - p.start) / p.duration);
		if (u < 1 || p.bounce)
		{
			fly(p, u);
		}
		else if (p.nudgeStart >= 0 && now >= p.nudgeStart)
		{
			hop(p, now);
		}
		if (p.heatModels != null && coolDown(p, now))
		{
			return;
		}
		if (p.itemId > 0 && p.heatModels == null)
		{
			fitSize(p, now);
		}
		if (p.spinPerSecond != 0)
		{
			turn(p, now);
		}
	}

	/**
	 * WHAT: Starts a prop's next queued flight, if its time has come.
	 * FUNCTION: The new flight starts where the last one ended. A queued flight never hops as it lands.
	 * WHY: A bar cools and then goes into your pack.
	 * PRE: None.
	 * POST: The prop's flight is the new one, and any hop is over.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private static void nextLeg(Prop p, double now)
	{
		if (p.legs.isEmpty() || now < p.legs.peekFirst().start)
		{
			return;
		}
		Prop.Leg leg = p.legs.pollFirst();
		p.fromX = p.toX;
		p.fromY = p.toY;
		p.fromZ = p.toZ;
		p.start = leg.start;
		p.toX = leg.x;
		p.toY = leg.y;
		p.toZ = leg.z;
		p.peak = leg.peak;
		p.duration = leg.duration;
		p.bounce = false;
		p.nudgeStart = Prop.NOT_NUDGED;
	}

	/**
	 * WHAT: Puts a prop where it should be along its flight.
	 * FUNCTION: Eases it from start to end with an arc of p.peak on top. If it bounces, the last part of the flight
	 * (from LAND_HOP_FROM) is a small hop at the landing height instead, fading out.
	 * WHY: Eased movement and a little hop make a flat move look thrown.
	 * PRE: Client thread. u is how far through the flight it is, 0 to 1.
	 * POST: The object is moved. At the end of a bouncing flight it counts as landed, so it's not moved again.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void fly(Prop p, double u)
	{
		double move = Motion.smooth(u);
		double z = Motion.lerp(p.fromZ, p.toZ, move) + Motion.arcHeight(u, p.peak);
		if (p.bounce && u >= LAND_HOP_FROM)
		{
			z = p.toZ + hopHeight((u - LAND_HOP_FROM) / (1 - LAND_HOP_FROM), LAND_HOP_HEIGHT);
		}
		place(p, Motion.lerp(p.fromX, p.toX, move), Motion.lerp(p.fromY, p.toY, move), z);
		if (u >= 1)
		{
			p.bounce = false;
		}
	}

	/**
	 * WHAT: Hops a landed prop that was nudged.
	 * FUNCTION: Two small hops over NUDGE_SECONDS, fading out, then back where it lay.
	 * WHY: See nudgePile().
	 * PRE: Client thread; its hop has started.
	 * POST: The object is moved; once the hop is over the prop is no longer nudged.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void hop(Prop p, double now)
	{
		double u = (now - p.nudgeStart) / NUDGE_SECONDS;
		if (u >= 1)
		{
			p.nudgeStart = Prop.NOT_NUDGED;
			place(p, p.toX, p.toY, p.toZ);
			return;
		}
		place(p, p.toX, p.toY, p.toZ + hopHeight(u, NUDGE_HEIGHT));
	}

	/**
	 * WHAT: How high a hop is at one moment: up and down twice, the second time lower.
	 * FUNCTION: The size of one full sine wave, times the height, fading to 0 at the end.
	 * WHY: The landing hop and the nudge are the same shape at different heights.
	 * PRE: u is how far through the hop it is, 0 to 1.
	 * POST: Nothing changes.
	 * RETURN: the height, 0 to height
	 * THROWS: Nothing.
	 */
	private static double hopHeight(double u, double height)
	{
		return Math.abs(Math.sin(u * Math.PI * 2)) * height * (1 - u);
	}

	/**
	 * WHAT: Shows a hot prop at the heat it has cooled to.
	 * FUNCTION: Eases from HEAT_STEPS down to 0 over its cooling time and swaps the model when the step changes.
	 * Once it's cold and has an item, its hot models are dropped, so from then on it's sized like any other prop
	 * and can shrink away.
	 * WHY: Swapping only on a change means a cooling bar costs almost nothing.
	 * PRE: Client thread; p has hot models.
	 * POST: The object wears the model for its heat.
	 * RETURN: true if it has just finished cooling and its hot models were dropped
	 * THROWS: Nothing.
	 */
	private static boolean coolDown(Prop p, double now)
	{
		double cooled = Motion.clamp((now - p.coolStart) / p.coolDuration);
		if (cooled >= 1 && p.itemId > 0)
		{
			p.heatModels = null;
			p.shownSize = Prop.NOTHING_SHOWN;
			return true;
		}
		int step = (int) Math.round((1 - Motion.smooth(cooled)) * PropModels.HEAT_STEPS);
		if (step != p.shownStep && p.heatModels[step] != null)
		{
			p.object.setModel(p.heatModels[step]);
			p.shownStep = step;
		}
		return false;
	}

	/**
	 * WHAT: Shows a prop at the size it should be now.
	 * FUNCTION: Rounds sizeAt() to one of SIZE_STEPS steps and swaps the model when the step changes, never drawing
	 * it below SMALLEST_SCALE. At step 0 it's hidden. If a size can't be built, it keeps the model it wears.
	 * WHY: Steps keep the model cache small: at most SIZE_STEPS sizes and an overshoot for each item.
	 * PRE: Client thread; p has an item and isn't hot.
	 * POST: The object wears the model for its size, or is hidden at step 0.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void fitSize(Prop p, double now)
	{
		int step = (int) Math.round(sizeAt(now - p.start, p.expires - now, p.growIn, p.shrinkOut) * SIZE_STEPS);
		if (step == p.shownSize)
		{
			return;
		}
		p.shownSize = step;
		Model model = null;
		if (step > 0)
		{
			int scale = Math.max(SMALLEST_SCALE, p.scale * step / SIZE_STEPS);
			model = models.item(p.itemId, scale, p.golden ? PropModels.GOLD_STEP : PropModels.NORMAL_STEP);
		}
		if (model != null)
		{
			p.object.setModel(model);
		}
		p.object.setActive(step > 0);
	}

	/**
	 * WHAT: Turns a spinning prop to where it should face now.
	 * FUNCTION: spinPerSecond times the seconds since its current flight began, on top of the way it first faced.
	 * With a spinSettle the turning starts at full speed and slows to a stop over about that many seconds.
	 * WHY: A thrown item that keeps spinning on the ground looks wrong; one that settles looks real.
	 * PRE: Client thread.
	 * POST: The object faces the new way.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private static void turn(Prop p, double now)
	{
		double age = now - p.start;
		double turned = p.spinSettle > 0 ? p.spinSettle * (1 - Math.exp(-age / p.spinSettle)) : age;
		p.object.setOrientation((int) (p.baseOrientation + turned * p.spinPerSecond) & GameUnits.TURN_MASK);
	}

	/**
	 * WHAT: Puts a prop at a spot and height.
	 * FUNCTION: setLocation() puts the object on the ground there, then setZ() lifts it: the ground's own height
	 * minus the height wanted.
	 * WHY: The height is subtracted because in the game up is a negative number.
	 * PRE: Client thread.
	 * POST: The object is at that spot.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void place(Prop p, double x, double y, double heightAboveGround)
	{
		LocalPoint spot = new LocalPoint((int) x, (int) y, p.view);
		p.object.setLocation(spot, p.plane);
		p.object.setZ(Perspective.getTileHeight(client, spot, p.plane) - (int) heightAboveGround);
	}

	/**
	 * WHAT: Hides a prop that failed, whatever happens.
	 * FUNCTION: setActive(false), logging anything that goes wrong.
	 * WHY: If hiding it fails too, the other props must still be moved.
	 * PRE: Client thread.
	 * POST: The object is hidden, if the game allowed it.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private static void hide(Prop p)
	{
		try
		{
			p.object.setActive(false);
		}
		catch (RuntimeException e)
		{
			LOG.debug("Could not hide the prop for item {}", p.itemId, e);
		}
	}

	/**
	 * WHAT: Removes props straight away.
	 * FUNCTION: Hides and removes every prop in the group, or every prop when group is null.
	 * WHY: Logging out, hopping worlds and loading a new map clear everything at once, because the old spots no
	 * longer mean anything.
	 * PRE: Client thread. group may be null for all of them.
	 * POST: Those props are gone from the world.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	public void clear(PropGroup group)
	{
		Iterator<Prop> it = props.iterator();
		while (it.hasNext())
		{
			Prop p = it.next();
			if (group == null || p.group == group)
			{
				it.remove();
				hide(p);
			}
		}
	}

	/**
	 * WHAT: Removes everything when the plugin stops.
	 * FUNCTION: clear() for every prop, then lets the models go.
	 * WHY: When a plugin is turned off, nothing it made should stay in the world or in memory.
	 * PRE: Client thread.
	 * POST: No props exist and no models are cached.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	public void shutDown()
	{
		clear(null);
		models.clear();
	}
}
