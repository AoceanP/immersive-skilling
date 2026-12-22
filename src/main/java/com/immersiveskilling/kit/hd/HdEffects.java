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
package com.immersiveskilling.kit.hd;

import com.immersiveskilling.kit.core.Checks;
import com.immersiveskilling.kit.paint.HdPainter;
import com.immersiveskilling.kit.particles.Particle;
import com.immersiveskilling.kit.particles.Particles;
import com.immersiveskilling.kit.particles.PathMemory;
import java.awt.Graphics2D;
import java.awt.geom.Point2D;
import java.util.List;

/**
 * WHAT: The HD effects engine: the kit's particle engine running the kit's own HD kinds, with their motion, their
 * landings and their drawing.
 * FUNCTION: Owns a Particles of HdKind and an HdPainter. add() and still() put particles in with an HdLook attached.
 * update() gives the self-moving kinds their motion, runs the engine, then keeps each kind to its ground rule.
 * Landings are heard through the engine's LandingListener: sparks wink out and scorch the floor, drops ripple,
 * chips puff dust and coins glint. draw() draws the ground pass, then the air pass. One switch, detailed, picks the
 * HD look or the Low look (half as many particles, no second layers). HdRecipes builds the finished effects on it.
 * WHY: The approved HD preview, built on the kit's own engine and painter so every plugin shares it.
 * PRE: Client thread for everything except setDetailed().
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: Not applicable; see each method.
 */
public final class HdEffects
{
	/** How much of its life a puff takes to fade in, unless its recipe says otherwise. */
	public static final double DEFAULT_FADE_IN = 0.15;
	/** Where in its life a puff starts to fade out, unless its recipe says otherwise. */
	public static final double DEFAULT_FADE_OUT_FROM = 0.45;
	/** How much a puff's lit top is mixed toward white, unless its recipe says otherwise. */
	public static final double DEFAULT_SHINE = 0.22;
	/** How dark a shadow is, unless its recipe says otherwise. */
	public static final double DEFAULT_SHADOW_ALPHA = 0.32;
	/** The colour of the dust a dusty chip kicks up when its look doesn't say. */
	public static final int DEFAULT_DUST_RGB = 0xA89678;
	/** The share of each count the Low look makes. */
	public static final double LOW_SHARE = 0.5;
	/** How long a spark glows on after it lands, in seconds. */
	public static final double SPARK_LANDED_SECONDS = 0.08;
	/** The shortest life of a scorch mark, in seconds. */
	public static final double SCORCH_LIFE_LOW = 0.35;
	/** The longest life of a scorch mark, in seconds. */
	public static final double SCORCH_LIFE_HIGH = 0.6;
	/** Where along its spark's ramp a scorch mark takes its colour. */
	public static final double SCORCH_RAMP_POINT = 0.45;
	/** The life of the ripple a drop leaves, in seconds. */
	public static final double DROP_RIPPLE_LIFE = 0.45;
	/** The radius a drop's ripple starts at, in local units. */
	public static final double DROP_RIPPLE_START = 2;
	/** The smallest radius a drop's ripple grows to, in local units. */
	public static final double DROP_RIPPLE_LOW = 10;
	/** The largest radius a drop's ripple grows to, in local units. */
	public static final double DROP_RIPPLE_HIGH = 20;
	/** How strong a drop's ripple is. */
	public static final double DROP_RIPPLE_ALPHA = 0.5;
	/** The colour of a drop's ripple. */
	public static final int DROP_RIPPLE_RGB = 0xDDF3FF;
	/** The height a chip's dust puff starts at, in local units. */
	public static final double CHIP_DUST_HEIGHT = 2;
	/** The life of a chip's dust puff, in seconds. */
	public static final double CHIP_DUST_LIFE = 0.5;
	/** The radius a chip's dust puff starts at, in local units. */
	public static final double CHIP_DUST_START = 3;
	/** The radius a chip's dust puff grows to, in local units. */
	public static final double CHIP_DUST_END = 12;
	/** How strong a chip's dust puff is. */
	public static final double CHIP_DUST_ALPHA = 0.18;
	/** How much of its life a chip's dust puff takes to fade in. */
	public static final double CHIP_DUST_FADE_IN = 0.1;
	/** Where in its life a chip's dust puff starts to fade out. */
	public static final double CHIP_DUST_FADE_OUT_FROM = 0.3;
	/** The chance a bouncing coin glints. */
	public static final double COIN_GLINT_CHANCE = 0.45;
	/** The height a coin's glint sits at, in local units. */
	public static final double COIN_GLINT_HEIGHT = 4;
	/** The life of a coin's glint, in seconds. */
	public static final double COIN_GLINT_LIFE = 0.25;
	/** The size of a coin's glint, in pixels at a scale of 1. */
	public static final float COIN_GLINT_SIZE = 5;
	/** The colour of a coin's glint. */
	public static final int COIN_GLINT_RGB = 0xFFF0C0;
	/** The share of its speed a skimming mote keeps as it bounces up off the ground. */
	public static final double MOTE_SKIM_KEEP = 0.3;
	/** The share of its speed a skimming tendril keeps as it bounces up off the ground. */
	public static final double TENDRIL_SKIM_KEEP = 0.2;
	/** How fast a piece that has come to rest slides to a stop, per second (as the particle's restSlide). */
	public static final double REST_SLIDE_RATE = 7;

	/** The particles. */
	private final Particles<HdKind> particles;
	/** The painter. */
	private final HdPainter painter;
	/** Gives the self-moving kinds their motion. */
	private final HdBehaviour behaviour;
	/** Draws each kind. */
	private final HdDraw drawing;
	/** The ready-made effects. */
	private final HdRecipes recipes;
	/** Where XP orbs fly to on the screen, x in pixels. */
	private double orbTargetX;
	/** Where XP orbs fly to on the screen, y in pixels. */
	private double orbTargetY;
	/** Whether XP orbs have somewhere to fly to. */
	private boolean orbTargeted;
	/** How many XP orbs have reached their target since takeArrivals() was last called. */
	private int arrivals;
	/** How many homing motes have been taken in since takeAbsorbed() was last called. */
	private int absorbed;

	/**
	 * WHAT: An HD effects engine with its own particles.
	 * FUNCTION: this(painter, new Particles of HdKind with the engine's defaults).
	 * WHY: Most plugins need just one. Its cap stays at Particles.DEFAULT_MAX_PARTICLES rather than the preview's
	 * 900, so a busy scene can't cost the game client frames; a plugin that wants more passes its own particles.
	 * The engine's shared limits stay too, so classic effects don't change: pieces bounce only above
	 * Particles.BOUNCE_FROM (120 units a second; the preview used 110), and one step is at most
	 * Particles.MAX_STEP (the preview capped it at 0.05 seconds).
	 * PRE: painter is not null.
	 * POST: The engine is ready, in the HD look if the painter is.
	 * RETURN: Not applicable.
	 * THROWS: NullPointerException if painter is null.
	 */
	public HdEffects(HdPainter painter)
	{
		this(painter, new Particles<>());
	}

	/**
	 * WHAT: An HD effects engine on particles given.
	 * FUNCTION: Keeps both, and listens to the particles' landings.
	 * WHY: Tests give seeded particles so their numbers repeat; a plugin can set its own cap.
	 * PRE: Neither is null. Nothing else listens to these particles' landings.
	 * POST: The engine is ready.
	 * RETURN: Not applicable.
	 * THROWS: NullPointerException if either is null.
	 */
	public HdEffects(HdPainter painter, Particles<HdKind> particles)
	{
		this.painter = Checks.notNull(painter, "painter");
		this.particles = Checks.notNull(particles, "particles");
		behaviour = new HdBehaviour(this);
		drawing = new HdDraw(this);
		recipes = new HdRecipes(this);
		particles.setLandingListener(this::landed);
	}

	/**
	 * WHAT: The particles.
	 * FUNCTION: Returns them.
	 * WHY: A plugin reads the count, sets the rings switch, or draws them with its own wall checks.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the particles
	 * THROWS: Nothing.
	 */
	public Particles<HdKind> getParticles()
	{
		return particles;
	}

	/**
	 * WHAT: The painter.
	 * FUNCTION: Returns it.
	 * WHY: The plugin sets its camera side once a frame, and draws its own firelight with it.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the painter
	 * THROWS: Nothing.
	 */
	public HdPainter getPainter()
	{
		return painter;
	}

	/**
	 * WHAT: The ready-made effects: forge sparks, rock shards, splashes, level ups and the rest.
	 * FUNCTION: Returns the engine's recipes.
	 * WHY: Plugins fire one line per moment, such as recipes().forgeHit(x, y, z).
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the recipes
	 * THROWS: Nothing.
	 */
	public HdRecipes recipes()
	{
		return recipes;
	}

	/**
	 * WHAT: Whether the HD look is on.
	 * FUNCTION: The painter's switch.
	 * WHY: Recipes add their extra layers only in the HD look.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: true for HD, false for Low
	 * THROWS: Nothing.
	 */
	public boolean isDetailed()
	{
		return painter.isDetailed();
	}

	/**
	 * WHAT: Picks the HD look or the cheaper Low look.
	 * FUNCTION: Sets the painter's switch.
	 * WHY: A plugin's detail setting.
	 * PRE: Any thread.
	 * POST: From the next frame, the look follows.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	public void setDetailed(boolean detailed)
	{
		painter.setDetailed(detailed);
	}

	/**
	 * WHAT: How many particles to make for a count in the recipe.
	 * FUNCTION: The count in the HD look; LOW_SHARE of it, rounded and at least 1, in the Low look. Never more than
	 * the particles' cap, so a huge count from a plugin bug can't stall a frame or wrap round.
	 * WHY: The Low look is lighter but still shows every effect.
	 * PRE: n is 1 or more.
	 * POST: Nothing changes.
	 * RETURN: the count
	 * THROWS: Nothing.
	 */
	public int count(double n)
	{
		double share = isDetailed() ? 1 : LOW_SHARE;
		return (int) Math.min(particles.getMaxParticles(), Math.max(1, Math.round(n * share)));
	}

	/**
	 * WHAT: A random number between two others.
	 * FUNCTION: The particles' between(), so a seeded test repeats.
	 * WHY: Recipes scatter everything a little.
	 * PRE: None.
	 * POST: The random numbers move on.
	 * RETURN: a number from low up to high
	 * THROWS: Nothing.
	 */
	public double between(double low, double high)
	{
		return particles.between(low, high);
	}

	/**
	 * WHAT: True a share of the time.
	 * FUNCTION: between(0, 1) below chance.
	 * WHY: "One spark in five forks."
	 * PRE: chance is 0 to 1.
	 * POST: The random numbers move on.
	 * RETURN: true about chance of the time
	 * THROWS: Nothing.
	 */
	public boolean chance(double chance)
	{
		return between(0, 1) < chance;
	}

	/**
	 * WHAT: One of a list of colours, at random.
	 * FUNCTION: Picks an index evenly.
	 * WHY: Grit, dust and petals come in a few shades.
	 * PRE: colours isn't empty.
	 * POST: The random numbers move on.
	 * RETURN: one of the colours
	 * THROWS: NullPointerException if colours is null; IllegalArgumentException if it's empty.
	 */
	public int pick(int... colours)
	{
		Checks.notNull(colours, "colours");
		Checks.atLeast(colours.length, 1, "colours");
		int i = (int) Math.min(colours.length - 1, Math.floor(between(0, colours.length)));
		return colours[i];
	}

	/**
	 * WHAT: Adds one HD particle with an HdLook, turned, flipped and phased at random.
	 * FUNCTION: The engine's aim(), then sets the gravity as given (rising things have it below 0), clears the
	 * random spin, sets a random angle, flip and phase, and attaches a new HdLook. It marks a SETTLES kind to settle
	 * and a HOLDS kind to glide, and gives every piece a restSlide of REST_SLIDE_RATE, so whatever comes to rest
	 * slides smoothly to a stop.
	 * WHY: Every recipe adds its particles this way.
	 * PRE: Client thread. Speeds in local units per second; gravity in local units per second squared; life in
	 * seconds; size in pixels at a scale of 1.
	 * POST: One particle is added, unless the cap is full.
	 * RETURN: the particle, or null when the cap is full
	 * THROWS: NullPointerException if kind is null; IllegalArgumentException if life isn't a number above 0.
	 */
	public Particle<HdKind> add(HdKind kind, double x, double y, double z, double vx, double vy, double vz,
		double gravity, double life, int rgb, double size)
	{
		Particle<HdKind> p = particles.aim(kind, x, y, z, vx, vy, vz, 0, life, rgb, (float) size);
		if (p == null)
		{
			return null;
		}
		p.gravity = gravity;
		p.spin = 0;
		p.angle = between(0, Particles.FULL_CIRCLE);
		p.flip = between(0, Particles.FULL_CIRCLE);
		p.phase = between(0, Particles.FULL_CIRCLE);
		p.extra = new HdLook();
		p.settles = kind.ground() == HdKind.Ground.SETTLES;
		p.glides = kind.ground() == HdKind.Ground.HOLDS;
		p.restSlide = REST_SLIDE_RATE;
		return p;
	}

	/**
	 * WHAT: Places one still HD particle, such as a ring or a glow, with an HdLook.
	 * FUNCTION: The engine's single(), which skips ring kinds while rings are off, then attaches a new HdLook and
	 * a random phase.
	 * WHY: Rings, glows, flashes and pillars stay where the moment happened.
	 * PRE: As add().
	 * POST: One particle is added, unless skipped.
	 * RETURN: the particle, or null when skipped
	 * THROWS: As add().
	 */
	public Particle<HdKind> still(HdKind kind, double x, double y, double z, double life, int rgb, double size)
	{
		Particle<HdKind> p = particles.single(kind, x, y, z, life, rgb, (float) size);
		if (p == null)
		{
			return null;
		}
		p.phase = between(0, Particles.FULL_CIRCLE);
		p.extra = new HdLook();
		return p;
	}

	/**
	 * WHAT: Gives a particle a memory of its path.
	 * FUNCTION: Sets a new PathMemory of the size given, unless p is null.
	 * WHY: Curving trails.
	 * PRE: spots is PathMemory.MIN_SPOTS to PathMemory.MAX_SPOTS.
	 * POST: p remembers its path from the next update().
	 * RETURN: Nothing.
	 * THROWS: IllegalArgumentException if spots is out of range.
	 */
	public static void remember(Particle<HdKind> p, int spots)
	{
		if (p != null)
		{
			p.path = new PathMemory(spots);
		}
	}

	/**
	 * WHAT: Sets a particle swaying in a random direction.
	 * FUNCTION: Picks a direction across the ground and sets the sway rate and reach, unless p is null.
	 * WHY: Dust, glitter, petals and leaves sway as they drift.
	 * PRE: rate in radians per second; reach in local units per second.
	 * POST: p sways from the next update().
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	public void sway(Particle<HdKind> p, double rate, double reach)
	{
		if (p == null)
		{
			return;
		}
		double direction = between(0, Particles.FULL_CIRCLE);
		p.swayX = Math.cos(direction);
		p.swayY = Math.sin(direction);
		p.swayRate = rate;
		p.swayReach = reach;
	}

	/**
	 * WHAT: A particle's HdLook.
	 * FUNCTION: Returns its extra as an HdLook, or a fresh default one if it has none (so drawing never fails).
	 * WHY: Every kind reads its look.
	 * PRE: p is not null.
	 * POST: Nothing changes.
	 * RETURN: the look
	 * THROWS: NullPointerException if p is null.
	 */
	public static HdLook look(Particle<HdKind> p)
	{
		Object extra = p.extra;
		if (extra instanceof HdLook)
		{
			return (HdLook) extra;
		}
		HdLook look = new HdLook();
		p.extra = look;
		return look;
	}

	/**
	 * WHAT: Runs an action a little later, on the particles' clock.
	 * FUNCTION: The particles' later().
	 * WHY: An effect's later beats: a second ring, the jet of a splash.
	 * PRE: delay is 0 or more.
	 * POST: As the particles' later().
	 * RETURN: Nothing.
	 * THROWS: As the particles' later().
	 */
	public void later(double delay, Runnable action)
	{
		particles.later(delay, action);
	}

	/**
	 * WHAT: Sets where XP orbs fly to on the screen.
	 * FUNCTION: Keeps the spot.
	 * WHY: The plugin knows where its XP drop is; orbs that hover with nowhere to go fade where they are.
	 * PRE: Client thread. x and y in screen pixels.
	 * POST: Orbs that start flying from now go there.
	 * RETURN: Nothing.
	 * THROWS: IllegalArgumentException if either isn't a real number.
	 */
	public void setOrbTarget(double x, double y)
	{
		orbTargetX = Checks.finite(x, "x");
		orbTargetY = Checks.finite(y, "y");
		orbTargeted = true;
	}

	/**
	 * WHAT: Forgets where XP orbs fly to.
	 * FUNCTION: Clears the switch.
	 * WHY: The XP drop was hidden.
	 * PRE: Client thread.
	 * POST: Orbs that finish hovering fade where they are.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	public void clearOrbTarget()
	{
		orbTargeted = false;
	}

	/**
	 * WHAT: How many XP orbs have reached their target since the last call.
	 * FUNCTION: Returns the count and starts it again from 0.
	 * WHY: The plugin pulses its XP counter as they arrive.
	 * PRE: Client thread.
	 * POST: The count is 0.
	 * RETURN: the count
	 * THROWS: Nothing.
	 */
	public int takeArrivals()
	{
		int count = arrivals;
		arrivals = 0;
		return count;
	}

	/**
	 * WHAT: How many homing motes have been taken in since the last call.
	 * FUNCTION: Returns the count and starts it again from 0.
	 * WHY: The plugin spins its rune faster as motes arrive.
	 * PRE: Client thread.
	 * POST: The count is 0.
	 * RETURN: the count
	 * THROWS: Nothing.
	 */
	public int takeAbsorbed()
	{
		int count = absorbed;
		absorbed = 0;
		return count;
	}

	/**
	 * WHAT: Moves every HD particle on by a frame.
	 * FUNCTION: In order:
	 * 1. Gives each particle that was alive at the start its kind's motion for the frame (new particles added on the
	 *    way wait for the next frame).
	 * 2. Runs the engine's update(), which moves, lands and ages everything and reports landings.
	 * 3. Keeps each kind to its ground rule: HOLDS kinds stop at the ground and SKIMS kinds bounce softly off it.
	 * WHY: Called once a frame with real time.
	 * PRE: Client thread. dt in seconds.
	 * POST: Everything has moved on.
	 * RETURN: Nothing.
	 * THROWS: Nothing of its own.
	 */
	public void update(double dt)
	{
		double step = Math.min(dt > 0 ? dt : 0, Particles.MAX_STEP);
		List<Particle<HdKind>> live = particles.getLive();
		int alive = live.size();
		if (step > 0)
		{
			for (int i = 0; i < alive; i++)
			{
				behaviour.run(live.get(i), step);
			}
		}
		particles.update(dt);
		for (Particle<HdKind> p : particles.getLive())
		{
			holdToGround(p);
		}
	}

	/**
	 * WHAT: Draws every HD particle: the ground pass, then the air pass.
	 * FUNCTION: drawGround() for each, then drawAir() for each.
	 * WHY: The usual overlay call. A plugin that hides particles behind walls loops over getParticles().getLive()
	 * itself and calls drawGround() and drawAir() for the ones it shows.
	 * PRE: Client thread, while rendering; g in plain screen pixels.
	 * POST: Everything is drawn; g's settings are as they were.
	 * RETURN: Nothing.
	 * THROWS: Nothing of its own.
	 */
	public void draw(Graphics2D g)
	{
		List<Particle<HdKind>> live = particles.getLive();
		for (Particle<HdKind> p : live)
		{
			drawGround(g, p);
		}
		for (Particle<HdKind> p : live)
		{
			drawAir(g, p);
		}
	}

	/**
	 * WHAT: Draws one particle's ground pass: its shadow, ring or glow on the ground.
	 * FUNCTION: Hands it to the drawing if its kind is drawn on the ground.
	 * WHY: See draw().
	 * PRE: As draw().
	 * POST: It may be drawn.
	 * RETURN: Nothing.
	 * THROWS: NullPointerException if p is null.
	 */
	public void drawGround(Graphics2D g, Particle<HdKind> p)
	{
		if (p.kind.onGround())
		{
			drawing.ground(g, p);
		}
	}

	/**
	 * WHAT: Draws one particle's air pass: the thing itself.
	 * FUNCTION: Hands it to the drawing if its kind is drawn in the air, with its screen spot (the one it keeps when
	 * it's on the screen, or its world spot projected). Skips it if it doesn't project.
	 * WHY: See draw().
	 * PRE: As draw().
	 * POST: It may be drawn.
	 * RETURN: Nothing.
	 * THROWS: NullPointerException if p is null.
	 */
	public void drawAir(Graphics2D g, Particle<HdKind> p)
	{
		if (!p.kind.inAir())
		{
			return;
		}
		HdLook look = look(p);
		if (look.onScreen)
		{
			drawing.air(g, p, look.screenX, look.screenY);
			return;
		}
		Point2D spot = painter.project(p.x, p.y, p.z);
		if (spot != null)
		{
			drawing.air(g, p, spot.getX(), spot.getY());
		}
	}

	/**
	 * WHAT: Removes every particle and waiting action.
	 * FUNCTION: The particles' clear(), and the orb and mote counts back to 0.
	 * WHY: The plugin is turned off or the player logs out.
	 * PRE: Client thread.
	 * POST: Nothing is left.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	public void clear()
	{
		particles.clear();
		arrivals = 0;
		absorbed = 0;
	}

	/**
	 * WHAT: Whether XP orbs have somewhere to fly.
	 * FUNCTION: Returns the switch.
	 * WHY: HdBehaviour checks before an orb flies.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: true if there's a target
	 * THROWS: Nothing.
	 */
	boolean hasOrbTarget()
	{
		return orbTargeted;
	}

	/**
	 * WHAT: Where XP orbs fly to, x.
	 * FUNCTION: Returns it.
	 * WHY: HdBehaviour aims each orb's flight.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: x in screen pixels
	 * THROWS: Nothing.
	 */
	double orbTargetX()
	{
		return orbTargetX;
	}

	/**
	 * WHAT: Where XP orbs fly to, y.
	 * FUNCTION: Returns it.
	 * WHY: As orbTargetX().
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: y in screen pixels
	 * THROWS: Nothing.
	 */
	double orbTargetY()
	{
		return orbTargetY;
	}

	/**
	 * WHAT: Counts one XP orb reaching its target.
	 * FUNCTION: Adds 1.
	 * WHY: HdBehaviour calls it on arrival.
	 * PRE: Client thread.
	 * POST: The count is 1 higher.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void noteArrival()
	{
		arrivals++;
	}

	/**
	 * WHAT: Counts one homing mote taken in.
	 * FUNCTION: Adds 1.
	 * WHY: HdBehaviour calls it when a mote reaches home.
	 * PRE: Client thread.
	 * POST: The count is 1 higher.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void noteAbsorbed()
	{
		absorbed++;
	}

	/**
	 * WHAT: Keeps one particle to its kind's ground rule after the engine has moved it.
	 * FUNCTION: Below the ground, a HOLDS kind goes back to the ground with its downward speed stopped; a SKIMS kind
	 * goes back to the ground and bounces up at MOTE_SKIM_KEEP (TENDRIL_SKIM_KEEP for tendrils) of its speed.
	 * WHY: The engine lets floating things sink; smoke must roll along the floor and motes skim it.
	 * PRE: Client thread.
	 * POST: p is at or above the ground if its kind holds or skims.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private static void holdToGround(Particle<HdKind> p)
	{
		if (!(p.z < 0))
		{
			return;
		}
		HdKind.Ground rule = p.kind.ground();
		if (rule == HdKind.Ground.HOLDS)
		{
			p.z = 0;
			p.vz = Math.max(0, p.vz);
		}
		else if (rule == HdKind.Ground.SKIMS)
		{
			double keep = p.kind == HdKind.TENDRIL ? TENDRIL_SKIM_KEEP : MOTE_SKIM_KEEP;
			p.z = 0;
			p.vz = Math.abs(p.vz) * keep;
		}
	}

	/**
	 * WHAT: Hears one particle touch the ground.
	 * FUNCTION: By kind:
	 * - A DIES kind ends at once; a drop also leaves a ripple.
	 * - A spark that comes down to stay glows on for SPARK_LANDED_SECONDS, and in the HD look leaves a scorch mark.
	 * - A bouncing dusty chip or nugget kicks up a puff of dust in the HD look.
	 * - A bouncing coin glints COIN_GLINT_CHANCE of the time in the HD look.
	 * WHY: The engine's LandingListener; the reactions are what make landings feel solid.
	 * PRE: Client thread, inside the engine's update().
	 * POST: p may be ending; new particles may be added.
	 * RETURN: Nothing.
	 * THROWS: Nothing of its own.
	 */
	private void landed(Particle<HdKind> p, boolean bounced)
	{
		HdLook look = look(p);
		if (p.kind.ground() == HdKind.Ground.DIES)
		{
			p.endSoon(0);
			if (p.kind == HdKind.DROP)
			{
				Particle<HdKind> ring = still(HdKind.RING, p.x, p.y, 0, DROP_RIPPLE_LIFE, DROP_RIPPLE_RGB, 1);
				if (ring != null)
				{
					HdLook rim = look(ring);
					rim.startRadius = DROP_RIPPLE_START;
					rim.endRadius = between(DROP_RIPPLE_LOW, DROP_RIPPLE_HIGH);
					rim.alpha = DROP_RIPPLE_ALPHA;
					rim.line = 1;
				}
			}
			return;
		}
		if (p.kind == HdKind.SPARK && !bounced)
		{
			p.endSoon(SPARK_LANDED_SECONDS);
			if (isDetailed() && look.scorches && look.ramp != null)
			{
				add(HdKind.SCORCH, p.x, p.y, 0, 0, 0, 0, 0, between(SCORCH_LIFE_LOW, SCORCH_LIFE_HIGH),
					look.ramp.at(SCORCH_RAMP_POINT), 1);
			}
			return;
		}
		if (!bounced || !isDetailed())
		{
			return;
		}
		if ((p.kind == HdKind.CHIP || p.kind == HdKind.NUGGET) && look.dusty)
		{
			Particle<HdKind> dust = add(HdKind.SMOKE, p.x, p.y, CHIP_DUST_HEIGHT, 0, 0, 0, 0, CHIP_DUST_LIFE,
				look.dustRgb, 1);
			if (dust != null)
			{
				HdLook puff = look(dust);
				puff.startRadius = CHIP_DUST_START;
				puff.endRadius = CHIP_DUST_END;
				puff.alpha = CHIP_DUST_ALPHA;
				puff.fadeIn = CHIP_DUST_FADE_IN;
				puff.fadeOutFrom = CHIP_DUST_FADE_OUT_FROM;
				puff.litTop = false;
			}
		}
		else if (p.kind == HdKind.COIN && chance(COIN_GLINT_CHANCE))
		{
			add(HdKind.GLINT, p.x, p.y, COIN_GLINT_HEIGHT, 0, 0, 0, 0, COIN_GLINT_LIFE, COIN_GLINT_RGB,
				COIN_GLINT_SIZE);
		}
	}
}
