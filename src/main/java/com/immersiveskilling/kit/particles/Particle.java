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
package com.immersiveskilling.kit.particles;

import com.immersiveskilling.kit.core.Motion;

/**
 * WHAT: One particle: its kind, where it is, how fast it's going, its gravity, lifetime, age, colour, spin and size,
 * plus the extras some effects use: a phase, the tilt and turn of an aimed shape, and the home, pull and
 * drag of one drawn in. The HD effects add more, each off until set: air drag, bounces and skids, settling flat,
 * a tumble and a flip, a sway, a path memory, and an extra for the kind's own look. The emitters return null when
 * the cap is full, so check before setting any of these.
 * FUNCTION: Plain public fields. Particles makes every particle and update() moves and ages it; the plugin's overlay
 * reads the fields to draw it, and an effect may set the extras on one it has just made. A particle that sets none
 * of the extras moves exactly as it always did.
 * WHY: Hundreds of these move every frame, so they're kept as bare fields with no getters or copying in the way.
 * PRE: x and y are local units, z is height above the ground, time is in seconds. Only the client thread touches
 * them, so there's no locking.
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: Nothing.
 *
 * @param <K> the plugin's own particle kind
 */
public final class Particle<K extends ParticleKind>
{
	/** What kind of particle it is; decides how it's drawn and its flight rules. */
	public final K kind;
	/** Where it is across the ground, in local units. */
	public double x;
	/** Where it is along the ground, in local units. */
	public double y;
	/** How high it is above the ground, in local units. */
	public double z;
	/** Its speed across the ground, in local units per second. */
	public double vx;
	/** Its speed along the ground, in local units per second. */
	public double vy;
	/** Its upward speed, in local units per second. */
	public double vz;
	/** How fast it's pulled down, in local units per second squared. */
	public double gravity;
	/** How long it lives, in seconds; always above 0. Shorten it with endSoon(), never lengthen it. */
	public double life;
	/** How long it has lived so far, in seconds. */
	public double age;
	/** Its colour as 0xRRGGBB, or Particles.NO_TINT for the kind's own colour. */
	public int rgb;
	/** How fast it spins, in radians per second; a wandering kind uses it as its turn rate. */
	public double spin;
	/** A random offset, 0 to a full circle, so twinkles and wanders don't move in step. */
	public double phase;
	/** How big it's drawn; what the number means is up to the overlay. */
	public float size;
	/** An aimed shape's tilt, in radians. */
	public double tilt;
	/** An aimed shape's turn (sweep), in radians. */
	public double turn;
	/** Where a homing particle is drawn to, across the ground. */
	public double homeX;
	/** Where a homing particle is drawn to, along the ground. */
	public double homeY;
	/** Where a homing particle is drawn to, in height. */
	public double homeZ;
	/** How hard it's drawn home, per second squared; 0 means it doesn't home. */
	public double pull;
	/** How fast its speed dies away while homing, per second, so it settles rather than swings. */
	public double drag;
	/** How fast the air slows it, per second: its speed is multiplied by e to the minus this each second. 0 is none. */
	public double airDrag;
	/** How many times it may bounce when it lands hard (above Particles.BOUNCE_FROM); 0 leaves it to its kind. */
	public int maxBounces;
	/** The share of its landing speed it keeps on the way back up; 0 means Particles.BOUNCE_KEEP. */
	public double bounceKeep;
	/** The share of its sideways speed it keeps each time it touches down; 0 means the Particles' own skidKeep. */
	public double skidKeep;
	/** How many times it has bounced so far. */
	public int bounces;
	/** True once it has come down to stay. */
	public boolean grounded;
	/** Whether it settles when it comes down to stay: it stops spinning and flipping and lies flat. */
	public boolean settles;
	/**
	 * How fast it slows once it's on the ground, per second: its sideways speed is multiplied by e to the minus this
	 * each second. 0 means the old way, losing skidKeep of it every frame.
	 */
	public double restSlide;
	/** Whether it glides along the ground when it falls onto it, rather than landing: it keeps moving and swaying. */
	public boolean glides;
	/** Its turn on the screen, in radians: update() adds spin to it every second, until it rests with a restSlide. */
	public double angle;
	/** Its flip, in radians, for a flat piece turning over: 0 is face up, PI face down. */
	public double flip;
	/** How fast it flips over, in radians per second. */
	public double flipRate;
	/** How fast it sways from side to side, in radians per second; 0 is no sway. */
	public double swayRate;
	/** How fast it moves at the height of its sway, in local units per second; 0 is no sway. */
	public double swayReach;
	/** The direction it sways in, across the ground: the x of a unit direction. */
	public double swayX;
	/** The direction it sways in, along the ground: the y of a unit direction. */
	public double swayY;
	/** Where it has been, for a curving trail; null when it keeps no memory. */
	public PathMemory path;
	/** The kind's own extra look for this particle (a shape, a colour ramp), or null; only its plugin reads it. */
	public Object extra;

	/**
	 * WHAT: Makes one particle.
	 * FUNCTION: Stores the values given; everything else starts at 0.
	 * WHY: Only Particles makes particles, after checking what it was given.
	 * PRE: kind isn't null and life is above 0 (Particles checks both).
	 * POST: The particle is ready to add.
	 * RETURN: Nothing (a constructor).
	 * THROWS: Nothing.
	 */
	Particle(K kind, double x, double y, double z, double vx, double vy, double vz, double gravity, double life,
		int rgb, float size)
	{
		this.kind = kind;
		this.x = x;
		this.y = y;
		this.z = z;
		this.vx = vx;
		this.vy = vy;
		this.vz = vz;
		this.gravity = gravity;
		this.life = life;
		this.rgb = rgb;
		this.size = size;
	}

	/**
	 * WHAT: How far through its life it is.
	 * FUNCTION: age / life, clamped to 0..1.
	 * WHY: Overlays fade and shrink particles by this.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: 0 when new, 1 at the end of its life
	 * THROWS: Nothing.
	 */
	public double progress()
	{
		return Motion.clamp(age / life);
	}

	/**
	 * WHAT: Ends the particle soon: within seconds from now, or sooner if its life was already shorter.
	 * FUNCTION: Sets life to the smaller of life and age + seconds. Anything not above 0 (or NaN) means now.
	 * WHY: A spark that hits the ground winks out at once instead of lying there glowing, and a fish that dives back
	 * in is gone the moment it splashes.
	 * PRE: None.
	 * POST: The particle lives at most seconds longer; the next update() removes it once its life is reached.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	public void endSoon(double seconds)
	{
		double left = seconds > 0 ? seconds : 0;
		life = Math.max(Double.MIN_VALUE, Math.min(life, age + left));
	}
}
