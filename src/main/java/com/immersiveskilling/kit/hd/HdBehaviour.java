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

import com.immersiveskilling.kit.core.Motion;
import com.immersiveskilling.kit.paint.Fades;
import com.immersiveskilling.kit.particles.Particle;
import com.immersiveskilling.kit.particles.Particles;
import com.immersiveskilling.kit.particles.PathMemory;
import java.awt.geom.Point2D;

/**
 * WHAT: What each HD kind does of its own accord each frame, before the engine moves it.
 * FUNCTION: run() looks at the kind and, for the ones that need it: splits and crackles sparks, flickers embers and
 * flames, curls and blows smoke, sparkles nuggets, pops bubbles, takes in homing motes, and sets the speed of the
 * kinds that follow their own path (helix motes, leaping fish, XP orbs, screen specks, fireflies) so the engine moves
 * them exactly there.
 * WHY: The preview's per-kind updates, kept in one place so HdEffects stays readable.
 * PRE: Client thread.
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: Not applicable.
 */
final class HdBehaviour
{
	/** Where in its life a forking spark splits. */
	static final double FORK_AT = 0.32;
	/** The share of its speed each half of a split spark keeps across the ground. */
	static final double FORK_KEEP = 0.55;
	/** The most extra speed each half of a split spark gets across the ground, either way. */
	static final double FORK_SCATTER = 140;
	/** The share of its upward speed each half of a split spark keeps. */
	static final double FORK_UP_KEEP = 0.4;
	/** The least extra upward speed each half of a split spark gets. */
	static final double FORK_UP_LOW = 20;
	/** The most extra upward speed each half of a split spark gets. */
	static final double FORK_UP_HIGH = 140;
	/** The shortest share of the parent's remaining life each half gets. */
	static final double FORK_LIFE_LOW = 0.6;
	/** The longest share of the parent's remaining life each half gets. */
	static final double FORK_LIFE_HIGH = 0.9;
	/** Each half's size, as a share of the parent's. */
	static final double FORK_SIZE = 0.65;
	/** Each half's trail thickness, in pixels at a scale of 1. */
	static final double FORK_LINE = 1.1;
	/** How many halves a spark splits into. */
	static final int FORK_PIECES = 2;
	/** Where in its life a crackling spark pops. */
	static final double CRACKLE_AT = 0.8;
	/** How many tiny sparks a crackle throws. */
	static final int CRACKLE_PIECES = 4;
	/** The most speed a crackle's sparks get across the ground, either way. */
	static final double CRACKLE_SCATTER = 110;
	/** The least upward speed a crackle's sparks get (below 0 is downward). */
	static final double CRACKLE_UP_LOW = -30;
	/** The most upward speed a crackle's sparks get. */
	static final double CRACKLE_UP_HIGH = 110;
	/** The gravity on a crackle's sparks. */
	static final double CRACKLE_GRAVITY = 500;
	/** The air drag on a crackle's sparks. */
	static final double CRACKLE_DRAG = 2;
	/** The shortest life of a crackle's sparks, in seconds. */
	static final double CRACKLE_LIFE_LOW = 0.08;
	/** The longest life of a crackle's sparks, in seconds. */
	static final double CRACKLE_LIFE_HIGH = 0.16;
	/** The size of a crackle's sparks. */
	static final double CRACKLE_SIZE = 0.9;
	/** How far along the ramp a crackle's sparks start. */
	static final double CRACKLE_RAMP_START = 0.35;
	/** The trail thickness of a crackle's sparks. */
	static final double CRACKLE_LINE = 0.8;
	/** How far back a crackle's spark trails reach, in seconds. */
	static final double CRACKLE_TAIL = 0.03;
	/** The life of a crackle's glint, in seconds. */
	static final double CRACKLE_GLINT_LIFE = 0.12;
	/** The size of a crackle's glint. */
	static final double CRACKLE_GLINT_SIZE = 3.5;
	/** The colour of a crackle's glint. */
	static final int CRACKLE_GLINT_RGB = 0xFFD890;
	/** How fast an ember drifts along x, in radians per second of its wobble. */
	static final double EMBER_DRIFT_X = 2.3;
	/** How fast an ember drifts along y, in radians per second of its wobble. */
	static final double EMBER_DRIFT_Y = 1.9;
	/** How hard an ember drifts, in local units per second squared. */
	static final double EMBER_DRIFT_FORCE = 40;
	/** How far a puff's height adds to the wind's push: the push grows by its full strength over this height. */
	static final double WIND_HEIGHT = 150;
	/** The share of the wind's push a puff feels at the ground. */
	static final double WIND_GROUND_SHARE = 0.4;
	/** How fast a puff wobbles, in radians per second. */
	static final double PUFF_WOBBLE_RATE = 1.4;
	/** How fast a flame flickers from side to side, in radians per second. */
	static final double FLAME_FLICKER_RATE = 13;
	/** How hard a flame flickers, in local units per second squared. */
	static final double FLAME_FLICKER_FORCE = 110;
	/** How many sparkles a flying nugget sheds a second, in the HD look. */
	static final double NUGGET_SPARKLES = 22;
	/** How fast a nugget's sparkles fall, in local units per second. */
	static final double NUGGET_SPARKLE_FALL = -10;
	/** The air drag on falling sparkles. */
	static final double SPARKLE_DRAG = 2;
	/** The life of a nugget's sparkles, in seconds. */
	static final double NUGGET_SPARKLE_LIFE = 0.5;
	/** The colour of a nugget's sparkles. */
	static final int NUGGET_SPARKLE_RGB = 0xFFD9A0;
	/** Where in its life a bubble pops. */
	static final double BUBBLE_POP_AT = 0.92;
	/** The life of a popped bubble's ripple, in seconds. */
	static final double BUBBLE_RIPPLE_LIFE = 0.6;
	/** The radius a popped bubble's ripple starts at, in local units. */
	static final double BUBBLE_RIPPLE_START = 2;
	/** The least radius a popped bubble's ripple grows to. */
	static final double BUBBLE_RIPPLE_LOW = 12;
	/** The most radius a popped bubble's ripple grows to. */
	static final double BUBBLE_RIPPLE_HIGH = 20;
	/** How strong a popped bubble's ripple is. */
	static final double BUBBLE_RIPPLE_ALPHA = 0.45;
	/** The colour of a popped bubble's ripple. */
	static final int BUBBLE_RIPPLE_RGB = 0xCFEAF7;
	/** How close to home a homing mote must come to be taken in, in local units. */
	static final double MOTE_HOME_REACH = 16;
	/** The life of the flash where a mote is taken in, in seconds. */
	static final double MOTE_FLASH_LIFE = 0.15;
	/** The size of the flash where a mote is taken in. */
	static final double MOTE_FLASH_SIZE = 9;
	/** How strong the flash where a mote is taken in is. */
	static final double MOTE_FLASH_ALPHA = 0.5;
	/** How much a helix mote's circle has closed by the end of its life, as a share of its radius. */
	static final double HELIX_CLOSE = 0.35;
	/** How many sparkles a helix mote sheds a second, in the HD look. */
	static final double HELIX_SPARKLES = 14;
	/** How fast a helix mote's sparkles fall. */
	static final double HELIX_SPARKLE_FALL = -20;
	/** The shortest life of a helix mote's sparkles, in seconds. */
	static final double HELIX_SPARKLE_LIFE_LOW = 0.4;
	/** The longest life of a helix mote's sparkles, in seconds. */
	static final double HELIX_SPARKLE_LIFE_HIGH = 0.7;
	/** The colour of a helix mote's sparkles. */
	static final int HELIX_SPARKLE_RGB = 0xFFE08A;
	/** Where in its life a helix mote glints. */
	static final double HELIX_GLINT_AT = 0.9;
	/** The life of a helix mote's glint, in seconds. */
	static final double HELIX_GLINT_LIFE = 0.3;
	/** The size of a helix mote's glint. */
	static final double HELIX_GLINT_SIZE = 6;
	/** The colour of a glint at the top of an arc or the end of a flight. */
	static final int PALE_GOLD_RGB = 0xFFF0C0;
	/** How far above a fish its glint sits at the top of its leap, in local units. */
	static final double FISH_GLINT_LIFT = 8;
	/** The life of a fish's glint, in seconds. */
	static final double FISH_GLINT_LIFE = 0.45;
	/** The size of a fish's glint. */
	static final double FISH_GLINT_SIZE = 8;
	/** The colour of the glint on a fish, its drips and the light on water. */
	static final int WHITE_RGB = 0xFFFFFF;
	/** How many drips a leaping fish sheds a second, in the HD look. */
	static final double FISH_DRIPS = 22;
	/** How far behind a fish its drips start, in seconds of its travel. */
	static final double FISH_DRIP_BEHIND = 0.1;
	/** The most speed a fish's drips get across the ground, either way. */
	static final double FISH_DRIP_SCATTER = 30;
	/** The most upward speed a fish's drips get. */
	static final double FISH_DRIP_UP = 60;
	/** The gravity on drops of water. */
	static final double DROP_GRAVITY = 1000;
	/** The life of a fish's drips, in seconds (they end on landing). */
	static final double FISH_DRIP_LIFE = 1.2;
	/** The size of a fish's drips. */
	static final double FISH_DRIP_SIZE = 1.2;
	/** The colour of a fish's drips. */
	static final int DRIP_RGB = 0xE8F7FF;
	/** How long a fish must have been leaping before it can dive back in, in seconds. */
	static final double FISH_MIN_AIR = 0.1;
	/** How big the splash is where a fish dives back in. */
	static final double FISH_SPLASH_SIZE = 1;
	/** How fast an XP orb bobs while it hovers, in radians per second. */
	static final double ORB_BOB_RATE = 6;
	/** How far an XP orb bobs, in local units per second. */
	static final double ORB_BOB_SPEED = 8;
	/** How far toward the target the bend of an orb's flight sits, as a share of the way. */
	static final double ORB_BEND_ALONG = 0.25;
	/** The most the bend of an orb's flight swings sideways, in pixels either way. */
	static final double ORB_BEND_SWING = 50;
	/** The least height the bend of an orb's flight rises above the higher end, in pixels. */
	static final double ORB_BEND_RISE_LOW = 20;
	/** The most height the bend of an orb's flight rises above the higher end, in pixels. */
	static final double ORB_BEND_RISE_HIGH = 70;
	/** How many spots of its screen path an orb remembers. */
	static final int ORB_PATH_SPOTS = 9;
	/** How much of an orb's flight speeds up as it goes (the rest is steady). */
	static final double ORB_EASE_SHARE = 0.85;
	/** How many specks an orb sheds a second as it flies, in the HD look. */
	static final double ORB_SPECKS = 35;
	/** The most sideways speed of an orb's specks, in pixels per second either way. */
	static final double ORB_SPECK_SIDEWAYS = 25;
	/** The least downward speed of an orb's specks (below 0 is upward), in pixels per second. */
	static final double ORB_SPECK_DOWN_LOW = -15;
	/** The most downward speed of an orb's specks, in pixels per second. */
	static final double ORB_SPECK_DOWN_HIGH = 10;
	/** How fast an orb's specks fall, in pixels per second squared. */
	static final double ORB_SPECK_FALL = 50;
	/** The shortest life of an orb's specks, in seconds. */
	static final double ORB_SPECK_LIFE_LOW = 0.3;
	/** The longest life of an orb's specks, in seconds. */
	static final double ORB_SPECK_LIFE_HIGH = 0.55;
	/** The size of an orb's specks. */
	static final double ORB_SPECK_SIZE = 0.9;
	/** The colour of an orb's light, its specks and its trail's core. */
	static final int ORB_LIGHT_RGB = 0xFFE7A0;
	/** The colour of the ring where an orb arrives. */
	static final int ORB_RING_RGB = 0xFFD66B;
	/** The radius the ring where an orb arrives starts at, in pixels at a scale of 1. */
	static final double ORB_RING_START = 5;
	/** The radius the ring where an orb arrives grows to. */
	static final double ORB_RING_END = 20;
	/** The life of the ring where an orb arrives, in seconds. */
	static final double ORB_RING_LIFE = 0.35;
	/** How strong the ring where an orb arrives is. */
	static final double ORB_RING_ALPHA = 0.7;
	/** How many specks burst out where an orb arrives, in the HD look. */
	static final int ORB_BURST_SPECKS = 4;
	/** The least speed of an arrival's specks, in pixels per second. */
	static final double ORB_BURST_LOW = 40;
	/** The most speed of an arrival's specks, in pixels per second. */
	static final double ORB_BURST_HIGH = 90;
	/** How fast an arrival's specks fall, in pixels per second squared. */
	static final double ORB_BURST_FALL = 80;
	/** The shortest life of an arrival's specks, in seconds. */
	static final double ORB_BURST_LIFE_LOW = 0.25;
	/** The longest life of an arrival's specks, in seconds. */
	static final double ORB_BURST_LIFE_HIGH = 0.4;
	/** The life of the flash an orb with nowhere to go fades in, in seconds. */
	static final double ORB_FADE_LIFE = 0.15;
	/** How hard a firefly's turning changes at random, in radians per second squared either way. */
	static final double FIREFLY_JITTER = 4;
	/** How fast a firefly's turning dies away, per second. */
	static final double FIREFLY_TURN_DAMPING = 1.5;
	/** How hard a firefly that has strayed turns back toward home, per radian it's off. */
	static final double FIREFLY_HOMING = 1.6;
	/** The fastest a firefly turns, in radians per second. */
	static final double FIREFLY_MAX_TURN = 1.6;
	/** How fast a firefly calms down, per second. */
	static final double FIREFLY_CALMING = 0.8;
	/** How much faster an excited firefly flies, as a share of its speed. */
	static final double FIREFLY_EXCITED_SPEED = 1.6;
	/** How fast a firefly bobs up and down, in radians per second. */
	static final double FIREFLY_BOB_RATE = 1.3;
	/** How fast a firefly bobs, in local units per second. */
	static final double FIREFLY_BOB_SPEED = 16;
	/** How hard a firefly is drawn back to its favourite height, per local unit it's off. */
	static final double FIREFLY_HEIGHT_PULL = 0.8;
	/** The lowest a firefly flies, in local units. */
	static final double FIREFLY_LOWEST = 15;
	/** The shortest a firefly's light stays on, in seconds. */
	static final double FIREFLY_ON_LOW = 0.6;
	/** The longest a firefly's light stays on, in seconds. */
	static final double FIREFLY_ON_HIGH = 1.2;
	/** The shortest a firefly stays dark, in seconds. */
	static final double FIREFLY_OFF_LOW = 0.8;
	/** The longest a firefly stays dark, in seconds. */
	static final double FIREFLY_OFF_HIGH = 2.6;

	/** The engine whose particles these are. */
	private final HdEffects effects;

	/**
	 * WHAT: The behaviour for one HD engine.
	 * FUNCTION: Keeps the engine.
	 * WHY: The behaviours add particles and read the look switch through it.
	 * PRE: effects is not null.
	 * POST: Ready.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	HdBehaviour(HdEffects effects)
	{
		this.effects = effects;
	}

	/**
	 * WHAT: Runs one particle's own behaviour for a frame.
	 * FUNCTION: Picks it by kind; kinds with nothing of their own to do are left alone.
	 * WHY: HdEffects.update() calls it for each particle alive at the start of the frame.
	 * PRE: Client thread. step is above 0 and at most Particles.MAX_STEP.
	 * POST: p's speed or look may have changed; new particles may have been added.
	 * RETURN: Nothing.
	 * THROWS: Nothing of its own.
	 */
	void run(Particle<HdKind> p, double step)
	{
		switch (p.kind)
		{
			case SPARK:
				spark(p);
				break;
			case EMBER:
				p.vx += Math.sin(p.age * EMBER_DRIFT_X + p.phase) * EMBER_DRIFT_FORCE * step;
				p.vy += Math.cos(p.age * EMBER_DRIFT_Y + p.phase) * EMBER_DRIFT_FORCE * step;
				break;
			case SMOKE:
			case INK:
			case STEAM:
				puff(p, step);
				break;
			case FLAME:
				p.vx += Math.sin(p.age * FLAME_FLICKER_RATE + p.phase) * FLAME_FLICKER_FORCE * step;
				break;
			case NUGGET:
				nugget(p, step);
				break;
			case BUBBLE:
				bubble(p);
				break;
			case MOTE:
				mote(p, step);
				break;
			case TENDRIL:
				curl(p, step);
				break;
			case HELIX:
				helix(p, step);
				break;
			case FISH:
				fish(p, step);
				break;
			case ORB:
				orb(p, step);
				break;
			case SPECK:
				speck(p, step);
				break;
			case FIREFLY:
				firefly(p, step);
				break;
			default:
				break;
		}
	}

	/**
	 * WHAT: A spark's split and crackle.
	 * FUNCTION: A forking spark past FORK_AT of its life splits once into FORK_PIECES smaller sparks that carry on
	 * from where it is, starting that far along its ramp. A crackling spark past CRACKLE_AT of its life ends with a
	 * pop of CRACKLE_PIECES tiny sparks and a small glint.
	 * WHY: Real forge sparks branch and pop.
	 * PRE: p is a spark.
	 * POST: p may have split or ended.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void spark(Particle<HdKind> p)
	{
		HdLook look = HdEffects.look(p);
		if (look.forks && !look.done && p.age > p.life * FORK_AT)
		{
			look.done = true;
			double start = p.age / p.life;
			double left = p.life - p.age;
			for (int i = 0; i < FORK_PIECES; i++)
			{
				Particle<HdKind> half = effects.add(HdKind.SPARK, p.x, p.y, p.z,
					p.vx * FORK_KEEP + effects.between(-FORK_SCATTER, FORK_SCATTER),
					p.vy * FORK_KEEP + effects.between(-FORK_SCATTER, FORK_SCATTER),
					p.vz * FORK_UP_KEEP + effects.between(FORK_UP_LOW, FORK_UP_HIGH), p.gravity,
					left * effects.between(FORK_LIFE_LOW, FORK_LIFE_HIGH), p.rgb, p.size * FORK_SIZE);
				if (half != null)
				{
					half.airDrag = p.airDrag;
					HdLook split = HdEffects.look(half);
					split.ramp = look.ramp;
					split.rampStart = start;
					split.line = FORK_LINE;
					split.tail = look.tail;
					split.scorches = look.scorches;
				}
			}
		}
		if (look.crackles && !look.doneAgain && p.age > p.life * CRACKLE_AT)
		{
			look.doneAgain = true;
			p.endSoon(0);
			for (int i = 0; i < CRACKLE_PIECES; i++)
			{
				Particle<HdKind> pop = effects.add(HdKind.SPARK, p.x, p.y, p.z,
					effects.between(-CRACKLE_SCATTER, CRACKLE_SCATTER),
					effects.between(-CRACKLE_SCATTER, CRACKLE_SCATTER),
					effects.between(CRACKLE_UP_LOW, CRACKLE_UP_HIGH), CRACKLE_GRAVITY,
					effects.between(CRACKLE_LIFE_LOW, CRACKLE_LIFE_HIGH), p.rgb, CRACKLE_SIZE);
				if (pop != null)
				{
					pop.airDrag = CRACKLE_DRAG;
					HdLook bit = HdEffects.look(pop);
					bit.ramp = look.ramp;
					bit.rampStart = CRACKLE_RAMP_START;
					bit.line = CRACKLE_LINE;
					bit.tail = CRACKLE_TAIL;
				}
			}
			effects.add(HdKind.GLINT, p.x, p.y, p.z, 0, 0, 0, 0, CRACKLE_GLINT_LIFE, CRACKLE_GLINT_RGB,
				CRACKLE_GLINT_SIZE);
		}
	}

	/**
	 * WHAT: A puff's drift: curl, wind and wobble.
	 * FUNCTION: Curls its path, pushes it along x by its wind (more the higher it is), and wobbles it from
	 * side to side.
	 * WHY: Smoke leans with the wind and rolls; steam twists as it rises.
	 * PRE: p is a puff kind.
	 * POST: p's speed has changed.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private static void puff(Particle<HdKind> p, double step)
	{
		HdLook look = HdEffects.look(p);
		curl(p, step);
		if (look.wind != 0)
		{
			p.vx += look.wind * (WIND_GROUND_SHARE + p.z / WIND_HEIGHT) * step;
		}
		if (look.wobble != 0)
		{
			p.vx += Math.sin(p.age * PUFF_WOBBLE_RATE + p.phase) * look.wobble * step;
		}
	}

	/**
	 * WHAT: Turns a particle's path across the ground by its curl.
	 * FUNCTION: Rotates its sideways speed by curl times step radians.
	 * WHY: Ink tendrils and steam curl rather than fly straight.
	 * PRE: None.
	 * POST: p's sideways speed has turned.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private static void curl(Particle<HdKind> p, double step)
	{
		double curl = HdEffects.look(p).curl;
		if (curl == 0)
		{
			return;
		}
		double turn = curl * step;
		double cos = Math.cos(turn);
		double sin = Math.sin(turn);
		double vx = p.vx * cos - p.vy * sin;
		p.vy = p.vx * sin + p.vy * cos;
		p.vx = vx;
	}

	/**
	 * WHAT: A flying nugget's sparkle.
	 * FUNCTION: In the HD look, while it's in the air, sheds sparkles at NUGGET_SPARKLES a second.
	 * WHY: Ore glints as it flies.
	 * PRE: p is a nugget.
	 * POST: A sparkle may have been added.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void nugget(Particle<HdKind> p, double step)
	{
		if (effects.isDetailed() && !p.grounded && effects.chance(step * NUGGET_SPARKLES))
		{
			Particle<HdKind> sparkle = effects.add(HdKind.GLITTER, p.x, p.y, p.z, 0, 0, NUGGET_SPARKLE_FALL, 0,
				NUGGET_SPARKLE_LIFE, NUGGET_SPARKLE_RGB, 1);
			if (sparkle != null)
			{
				sparkle.airDrag = SPARKLE_DRAG;
			}
		}
	}

	/**
	 * WHAT: A bubble's pop.
	 * FUNCTION: Once past BUBBLE_POP_AT of its life, leaves a ripple on the water below it.
	 * WHY: Bubbles break the surface.
	 * PRE: p is a bubble.
	 * POST: A ripple may have been added.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void bubble(Particle<HdKind> p)
	{
		HdLook look = HdEffects.look(p);
		if (look.done || p.age <= p.life * BUBBLE_POP_AT)
		{
			return;
		}
		look.done = true;
		Particle<HdKind> ring = effects.still(HdKind.RING, p.x, p.y, 0, BUBBLE_RIPPLE_LIFE, BUBBLE_RIPPLE_RGB, 1);
		if (ring != null)
		{
			HdLook rim = HdEffects.look(ring);
			rim.startRadius = BUBBLE_RIPPLE_START;
			rim.endRadius = effects.between(BUBBLE_RIPPLE_LOW, BUBBLE_RIPPLE_HIGH);
			rim.alpha = BUBBLE_RIPPLE_ALPHA;
			rim.line = 1;
		}
	}

	/**
	 * WHAT: A mote's homing and curl.
	 * FUNCTION: A homing mote within MOTE_HOME_REACH of home is taken in: it ends, the engine counts it, and in the
	 * HD look a small flash marks the spot. Then its path curls.
	 * WHY: Rune motes spiral into the altar and ping as they arrive.
	 * PRE: p is a mote.
	 * POST: p may have ended.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void mote(Particle<HdKind> p, double step)
	{
		if (p.pull > 0 && p.life > p.age
			&& Math.hypot(Math.hypot(p.homeX - p.x, p.homeY - p.y), p.homeZ - p.z) < MOTE_HOME_REACH)
		{
			p.endSoon(0);
			effects.noteAbsorbed();
			if (effects.isDetailed())
			{
				Particle<HdKind> flash = effects.still(HdKind.FLASH, p.homeX, p.homeY, p.homeZ, MOTE_FLASH_LIFE, p.rgb,
					MOTE_FLASH_SIZE);
				if (flash != null)
				{
					HdEffects.look(flash).alpha = MOTE_FLASH_ALPHA;
				}
			}
			return;
		}
		curl(p, step);
	}

	/**
	 * WHAT: A helix mote's spiral.
	 * FUNCTION: Moves round its circle by its turn rate, the circle closing by HELIX_CLOSE over its life, and up by
	 * its speed; sets its speed so the engine lands it exactly there. In the HD look it sheds sparkles, and once past
	 * HELIX_GLINT_AT of its life it glints.
	 * WHY: Level-up motes spiral up round the player.
	 * PRE: p is a helix mote; step above 0.
	 * POST: p's speed is set; sparkles or a glint may have been added.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void helix(Particle<HdKind> p, double step)
	{
		HdLook look = HdEffects.look(p);
		look.heading += look.turnRate * step;
		double radius = look.reach * (1 - HELIX_CLOSE * p.progress());
		double nextX = look.centreX + Math.cos(look.heading) * radius;
		double nextY = look.centreY + Math.sin(look.heading) * radius;
		p.vx = (nextX - p.x) / step;
		p.vy = (nextY - p.y) / step;
		p.vz = look.speed;
		if (effects.isDetailed() && effects.chance(step * HELIX_SPARKLES))
		{
			Particle<HdKind> sparkle = effects.add(HdKind.GLITTER, p.x, p.y, p.z, 0, 0, HELIX_SPARKLE_FALL, 0,
				effects.between(HELIX_SPARKLE_LIFE_LOW, HELIX_SPARKLE_LIFE_HIGH), HELIX_SPARKLE_RGB, 1);
			if (sparkle != null)
			{
				sparkle.airDrag = SPARKLE_DRAG;
			}
		}
		if (!look.doneAgain && p.age > p.life * HELIX_GLINT_AT)
		{
			look.doneAgain = true;
			effects.add(HdKind.GLINT, p.x, p.y, p.z, 0, 0, 0, 0, HELIX_GLINT_LIFE, PALE_GOLD_RGB, HELIX_GLINT_SIZE);
		}
	}

	/**
	 * WHAT: A leaping fish's arc.
	 * FUNCTION: Its height follows leap * t - fall * t * t / 2 (t its age after this frame); its speed is set so
	 * the engine lands it there. It glints once at the top, sheds drips in the HD look, and once it's back below the
	 * water ends in a splash.
	 * WHY: A fish leaping from a fishing spot.
	 * PRE: p is a fish; step above 0.
	 * POST: p's speed is set; it may have ended in a splash.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void fish(Particle<HdKind> p, double step)
	{
		HdLook look = HdEffects.look(p);
		double t = p.age + step;
		double nextZ = look.leap * t - look.fall * t * t / 2;
		double rising = look.leap - look.fall * t;
		p.vz = (nextZ - p.z) / step;
		if (!look.done && rising < 0)
		{
			look.done = true;
			effects.add(HdKind.GLINT, p.x, p.y, p.z + FISH_GLINT_LIFT, 0, 0, 0, 0, FISH_GLINT_LIFE, WHITE_RGB,
				FISH_GLINT_SIZE);
		}
		if (effects.isDetailed() && effects.chance(step * FISH_DRIPS))
		{
			effects.add(HdKind.DROP, p.x - p.vx * FISH_DRIP_BEHIND, p.y, p.z,
				effects.between(-FISH_DRIP_SCATTER, FISH_DRIP_SCATTER), effects.between(-FISH_DRIP_SCATTER,
				FISH_DRIP_SCATTER), effects.between(0, FISH_DRIP_UP), DROP_GRAVITY, FISH_DRIP_LIFE, DRIP_RGB,
				FISH_DRIP_SIZE);
		}
		if (t > FISH_MIN_AIR && nextZ < 0 && p.life > p.age)
		{
			p.endSoon(0);
			effects.recipes().splash(p.x, p.y, FISH_SPLASH_SIZE);
		}
	}

	/**
	 * WHAT: An XP orb's hover and flight.
	 * FUNCTION: While hovering in the world it bobs (its air drag, set by the recipe, slows it). Once its hover is
	 * over it moves onto the screen: from where it is, through a bend above and to the side, to the XP target, the
	 * flight speeding up as it goes, shedding specks in the HD look. On arrival it ends with a ring (and a burst of
	 * specks in the HD look) and the engine counts it. With no target, or off screen, it fades where it is.
	 * WHY: XP flies into the XP drop.
	 * PRE: p is an orb.
	 * POST: p has moved on; specks or a ring may have been added.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void orb(Particle<HdKind> p, double step)
	{
		HdLook look = HdEffects.look(p);
		if (!look.onScreen)
		{
			p.z += Math.sin(p.age * ORB_BOB_RATE + p.phase) * ORB_BOB_SPEED * step;
			if (p.age >= look.hover)
			{
				takeFlight(p, look);
			}
			return;
		}
		double u = Motion.clamp((p.age - look.flightStart) / look.flight);
		double e = u * u * ORB_EASE_SHARE + u * (1 - ORB_EASE_SHARE);
		look.flightPath.record(look.screenX, look.screenY, 0, p.age);
		look.screenX = bend(look.fromX, look.bendX, look.toX, e);
		look.screenY = bend(look.fromY, look.bendY, look.toY, e);
		if (effects.isDetailed() && effects.chance(step * ORB_SPECKS))
		{
			speckAt(look.screenX, look.screenY, effects.between(-ORB_SPECK_SIDEWAYS, ORB_SPECK_SIDEWAYS),
				effects.between(ORB_SPECK_DOWN_LOW, ORB_SPECK_DOWN_HIGH), ORB_SPECK_FALL,
				effects.between(ORB_SPECK_LIFE_LOW, ORB_SPECK_LIFE_HIGH), ORB_SPECK_SIZE, look.scale);
		}
		if (u >= 1 && p.life > p.age)
		{
			arrive(p, look);
		}
	}

	/**
	 * WHAT: Moves a hovering orb onto the screen for its flight.
	 * FUNCTION: Projects it; with no spot or no target it fades in a small flash. Otherwise sets its flight from its
	 * spot through a bend to the target, keeps its size there, stops its world motion and gives it a screen path.
	 * WHY: Splits orb() in two.
	 * PRE: p is a hovering orb.
	 * POST: p flies on the screen, or is ending.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void takeFlight(Particle<HdKind> p, HdLook look)
	{
		Point2D spot = effects.getPainter().project(p.x, p.y, p.z);
		if (spot == null || !effects.hasOrbTarget())
		{
			p.endSoon(0);
			Particle<HdKind> flash = effects.still(HdKind.FLASH, p.x, p.y, p.z, ORB_FADE_LIFE, ORB_LIGHT_RGB,
				MOTE_FLASH_SIZE);
			if (flash != null)
			{
				HdEffects.look(flash).alpha = MOTE_FLASH_ALPHA;
			}
			return;
		}
		look.onScreen = true;
		look.flightStart = p.age;
		look.fromX = spot.getX();
		look.fromY = spot.getY();
		look.toX = effects.orbTargetX();
		look.toY = effects.orbTargetY();
		look.bendX = Motion.lerp(look.fromX, look.toX, ORB_BEND_ALONG)
			+ effects.between(-ORB_BEND_SWING, ORB_BEND_SWING);
		look.bendY = Math.min(look.fromY, look.toY) - effects.between(ORB_BEND_RISE_LOW, ORB_BEND_RISE_HIGH);
		look.screenX = look.fromX;
		look.screenY = look.fromY;
		look.scale = effects.getPainter().scaleAt(p.x, p.y, p.z, look.fromX, look.fromY);
		p.vx = 0;
		p.vy = 0;
		p.vz = 0;
		p.airDrag = 0;
		look.flightPath = new PathMemory(ORB_PATH_SPOTS);
	}

	/**
	 * WHAT: An orb reaching the XP target.
	 * FUNCTION: Ends it, counts it, and adds a ring at the target (and a burst of specks in the HD look).
	 * WHY: Splits orb() in two.
	 * PRE: p is a flying orb at the end of its flight.
	 * POST: p is ending.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void arrive(Particle<HdKind> p, HdLook look)
	{
		p.endSoon(0);
		effects.noteArrival();
		Particle<HdKind> ring = effects.add(HdKind.BURST_RING, p.x, p.y, p.z, 0, 0, 0, 0, ORB_RING_LIFE, ORB_RING_RGB,
			1);
		if (ring != null)
		{
			HdLook rim = HdEffects.look(ring);
			rim.onScreen = true;
			rim.screenX = look.toX;
			rim.screenY = look.toY;
			rim.scale = look.scale;
			rim.startRadius = ORB_RING_START;
			rim.endRadius = ORB_RING_END;
			rim.alpha = ORB_RING_ALPHA;
		}
		if (!effects.isDetailed())
		{
			return;
		}
		for (int i = 0; i < ORB_BURST_SPECKS; i++)
		{
			double angle = effects.between(0, Particles.FULL_CIRCLE);
			double speed = effects.between(ORB_BURST_LOW, ORB_BURST_HIGH);
			speckAt(look.toX, look.toY, Math.cos(angle) * speed, Math.sin(angle) * speed, ORB_BURST_FALL,
				effects.between(ORB_BURST_LIFE_LOW, ORB_BURST_LIFE_HIGH), 1, look.scale);
		}
	}

	/**
	 * WHAT: Adds one speck flying on the screen.
	 * FUNCTION: Adds a SPECK (its world spot unused) and sets its screen spot, speed, fall and size.
	 * WHY: Orbs shed specks as they fly and burst into them as they arrive.
	 * PRE: Spots in pixels; speeds in pixels per second; fall in pixels per second squared; life in seconds.
	 * POST: A speck may have been added.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void speckAt(double x, double y, double speedX, double speedY, double fall, double life, double size,
		double scale)
	{
		Particle<HdKind> speck = effects.add(HdKind.SPECK, 0, 0, 0, 0, 0, 0, 0, life, ORB_LIGHT_RGB, size);
		if (speck == null)
		{
			return;
		}
		HdLook look = HdEffects.look(speck);
		look.onScreen = true;
		look.screenX = x;
		look.screenY = y;
		look.screenSpeedX = speedX;
		look.screenSpeedY = speedY;
		look.screenFall = fall;
		look.scale = scale;
	}

	/**
	 * WHAT: A screen speck's flight.
	 * FUNCTION: Its fall adds to its downward speed, then it moves by its speed.
	 * WHY: Specks drift down the screen as they fade.
	 * PRE: p is a speck.
	 * POST: Its screen spot has moved.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private static void speck(Particle<HdKind> p, double step)
	{
		HdLook look = HdEffects.look(p);
		look.screenSpeedY += look.screenFall * step;
		look.screenX += look.screenSpeedX * step;
		look.screenY += look.screenSpeedY * step;
	}

	/**
	 * WHAT: A firefly's wandering and blinking.
	 * FUNCTION: Its turning drifts at random and dies away; if it strays past its reach it turns back toward home.
	 * It flies on its heading (faster while excited), bobs, and is drawn back to its favourite height, never below
	 * FIREFLY_LOWEST; its speed is set so the engine lands it there. Its light blinks on for a while (a quick
	 * flash, then a slow fade) and stays dark for a while, picked afresh each blink.
	 * WHY: Fireflies wander in lazy curves and flash out of step with each other.
	 * PRE: p is a firefly; step above 0.
	 * POST: p's speed and look have moved on.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void firefly(Particle<HdKind> p, double step)
	{
		HdLook look = HdEffects.look(p);
		look.turnRate += effects.between(-1, 1) * FIREFLY_JITTER * step;
		look.turnRate *= Math.exp(-FIREFLY_TURN_DAMPING * step);
		double toX = look.centreX - p.x;
		double toY = look.centreY - p.y;
		if (Math.hypot(toX, toY) > look.reach)
		{
			double off = Math.atan2(toY, toX) - look.heading;
			off = Math.atan2(Math.sin(off), Math.cos(off));
			look.turnRate += off * FIREFLY_HOMING * step;
		}
		look.turnRate = Math.max(-FIREFLY_MAX_TURN, Math.min(FIREFLY_MAX_TURN, look.turnRate));
		look.heading += look.turnRate * step;
		look.excite = Math.max(0, look.excite - step * FIREFLY_CALMING);
		double speed = look.speed * (1 + FIREFLY_EXCITED_SPEED * look.excite);
		p.vx = Math.cos(look.heading) * speed;
		p.vy = Math.sin(look.heading) * speed;
		double rise = Math.sin(p.age * FIREFLY_BOB_RATE + p.phase) * FIREFLY_BOB_SPEED
			+ (look.centreZ - p.z) * FIREFLY_HEIGHT_PULL;
		double nextZ = Math.max(FIREFLY_LOWEST, p.z + rise * step);
		p.vz = (nextZ - p.z) / step;
		look.blink += step;
		if (look.blink > look.lightOn + look.lightOff)
		{
			look.blink = 0;
			look.lightOn = effects.between(FIREFLY_ON_LOW, FIREFLY_ON_HIGH);
			look.lightOff = effects.between(FIREFLY_OFF_LOW, FIREFLY_OFF_HIGH);
		}
		double lit = look.blink < look.lightOn ? Fades.flash(look.blink / look.lightOn) : 0;
		look.bright = Math.max(lit, look.excite);
	}

	/**
	 * WHAT: A point on a curve from one spot, bending toward another, to a third.
	 * FUNCTION: The quadratic Bezier (1 - e)^2 * from + 2 (1 - e) e * bend + e^2 * to.
	 * WHY: An orb's flight curves up and over instead of flying straight.
	 * PRE: e is 0 to 1.
	 * POST: Nothing changes.
	 * RETURN: the point, in the same units
	 * THROWS: Nothing.
	 */
	private static double bend(double from, double bend, double to, double e)
	{
		double rest = 1 - e;
		return rest * rest * from + 2 * rest * e * bend + e * e * to;
	}
}
