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
import com.immersiveskilling.kit.hd.HdEffects;
import com.immersiveskilling.kit.hd.HdKind;
import com.immersiveskilling.kit.hd.HdLook;
import com.immersiveskilling.kit.paint.Colours;
import com.immersiveskilling.kit.paint.Ramp;
import com.immersiveskilling.kit.paint.Shapes;
import com.immersiveskilling.kit.particles.Particle;

/**
 * A recipe for one burst of the HD look: how many bits, how fast, how long they last, and what they look like. The
 * landings, the rare finds and the small bursts are all lists of these. A list is easy to read and to tune.
 */
final class HdBurst
{
	/** Take this as the colour to keep the recipe's own colours. */
	static final int OWN_COLOURS = -1;
	/** How dark the back of a chip is next to its face. */
	private static final double BACK_SHADE = 0.6;
	/** How dark the darkest bit of a tinted burst is next to the brightest. */
	private static final double TINT_SHADE = 0.75;
	/** The shadow under a falling chip, in local units. */
	private static final double CHIP_SHADOW = 5;
	/** The fewest corners of a shard ... */
	private static final int SHARD_FEWEST = 3;
	/** ... and the most. */
	private static final int SHARD_MOST = 5;
	/** How much of its speed a chip keeps when it bounces. */
	private static final double CHIP_BOUNCE = 0.28;

	/** The shapes a chip can have. */
	enum Cut
	{
		/** No outline, for everything that isn't a chip. */
		NONE,
		/** A short piece of wood. */
		CHIP,
		/** A curl off a blade. */
		CURL,
		/** A broken piece of stone. */
		SHARD
	}

	/** What each bit is. */
	private final HdKind kind;
	/** How many at the normal amount. */
	private final int count;
	/** The slowest and fastest sideways, in local units a second. */
	private final double[] speed = new double[2];
	/** The slowest and fastest upwards. */
	private final double[] up = new double[2];
	/** The shortest and longest life, in seconds. */
	private final double[] life = new double[2];
	/** The smallest and biggest size. */
	private final double[] size = new double[2];
	/** The colours to pick from. */
	private int[] colours = new int[1];
	/** How hard it's pulled down. */
	private double gravity;
	/** How far from the middle a bit may start ... */
	private double spreadWide;
	/** ... and how far above it. */
	private double spreadHigh;
	/** The bits start spread over this many seconds. */
	private double spreadSeconds;
	/** How long before the first one. */
	private double wait;
	/** How quickly the air slows it. */
	private double drag;
	/** How fast it swings as it falls ... */
	private double swayRate;
	/** ... and how far. */
	private double swayReach;
	/** How fast it turns ... */
	private double spin;
	/** ... and tumbles, in radians a second. */
	private double flip;
	/** A puff's or ring's first size ... */
	private double startRadius;
	/** ... and its last. */
	private double endRadius;
	/** How strong it is, 0 to 1. */
	private double alpha = 1;
	/** The share of its life a puff takes to show ... */
	private double fadeIn = HdEffects.DEFAULT_FADE_IN;
	/** ... and the share after which it goes. */
	private double fadeOutFrom = HdEffects.DEFAULT_FADE_OUT_FROM;
	/** Extra speed to the east ... */
	private double pushEast;
	/** ... and to the north, for every bit alike. */
	private double pushNorth;
	/** True for a puff with no light on its top. */
	private boolean flat;
	/** A chip's shape. */
	private Cut cut = Cut.NONE;
	/** The colours it cools through, or null. */
	private Ramp ramp;
	/** How many spots its trail remembers; 0 for no trail. */
	private int trail;
	/** How fast it flickers. */
	private double flicker;
	/** How tall a beam or a shimmer of heat is ... */
	private double tall;
	/** ... and how wide. */
	private double broad;

	/** Starts a recipe. */
	HdBurst(HdKind kind, int count)
	{
		this.kind = Checks.notNull(kind, "kind");
		this.count = Checks.atLeast(count, 1, "count");
		size[0] = 1;
		size[1] = 1;
		life[0] = 1;
		life[1] = 1;
	}

	/** Sets how fast the bits fly. */
	HdBurst flies(double sidewaysLow, double sidewaysHigh, double upLow, double upHigh)
	{
		speed[0] = sidewaysLow;
		speed[1] = sidewaysHigh;
		up[0] = upLow;
		up[1] = upHigh;
		return this;
	}

	/** Sets what pulls and slows them. */
	HdBurst falls(double pull, double air)
	{
		gravity = pull;
		drag = air;
		return this;
	}

	/** Sets how long they last. */
	HdBurst lasts(double low, double high)
	{
		life[0] = low;
		life[1] = high;
		return this;
	}

	/** Sets how big they are. */
	HdBurst sized(double low, double high)
	{
		size[0] = low;
		size[1] = high;
		return this;
	}

	/** Sets their colours. */
	HdBurst coloured(int... rgbs)
	{
		colours = rgbs.clone();
		return this;
	}

	/** Sets where they start. */
	HdBurst around(double wide, double high)
	{
		spreadWide = wide;
		spreadHigh = high;
		return this;
	}

	/** Sets when they start. */
	HdBurst timed(double first, double over)
	{
		wait = first;
		spreadSeconds = over;
		return this;
	}

	/** Has them swing from side to side. */
	HdBurst sways(double rate, double reach)
	{
		swayRate = rate;
		swayReach = reach;
		return this;
	}

	/** Has them turn and tumble. */
	HdBurst tumbles(double turning, double flipping)
	{
		spin = turning;
		flip = flipping;
		return this;
	}

	/** Sets how a puff or a ring grows, and how strong it is. */
	HdBurst grows(double start, double end, double strength)
	{
		startRadius = start;
		endRadius = end;
		alpha = strength;
		return this;
	}

	/** Makes a puff thin: no light on top, and quick to show and go. */
	HdBurst thin(double in, double outFrom)
	{
		flat = true;
		fadeIn = in;
		fadeOutFrom = outFrom;
		return this;
	}

	/** Pushes every bit the same way. */
	HdBurst pushed(double east, double north)
	{
		pushEast = east;
		pushNorth = north;
		return this;
	}

	/** Sets a chip's shape. */
	HdBurst cut(Cut shape)
	{
		cut = Checks.notNull(shape, "shape");
		return this;
	}

	/** Has a spark cool through colours. */
	HdBurst cools(Ramp through)
	{
		ramp = through;
		return this;
	}

	/** Gives them a trail of light, and a flicker. */
	HdBurst trails(int spots, double flickering)
	{
		trail = spots;
		flicker = flickering;
		return this;
	}

	/** Sets the size of a beam or a shimmer of heat. */
	HdBurst stands(double height, double breadth)
	{
		tall = height;
		broad = breadth;
		return this;
	}

	/** Plays it. */
	void play(HdEffects effects, double x, double y, double z, double amount, int rgb)
	{
		Checks.notNull(effects, "effects");
		int many = count == 1 ? 1 : (int) Math.max(1, Math.round(count * amount));
		for (int i = 0; i < many; i++)
		{
			effects.later(wait + spreadSeconds * i / many, () -> make(effects, x, y, z, rgb));
		}
	}

	/** Whether it's a ring on the ground. */
	boolean isRing()
	{
		return kind.isRing();
	}

	/** Makes one bit. */
	Particle<HdKind> make(HdEffects effects, double x, double y, double z, int rgb)
	{
		double heading = effects.between(0, 2 * Math.PI);
		double out = effects.between(0, spreadWide);
		double fast = effects.between(speed[0], speed[1]);
		int colour = rgb == OWN_COLOURS ? effects.pick(colours)
			: colours.length > 1 ? Colours.shade(rgb, effects.between(TINT_SHADE, 1)) : rgb;
		double bitLife = effects.between(life[0], life[1]);
		double bitSize = effects.between(size[0], size[1]);
		double cos = Math.cos(heading);
		double sin = Math.sin(heading);
		boolean still = kind.isRing() || kind == HdKind.FLASH || kind == HdKind.PILLAR;
		Particle<HdKind> p = still ? effects.still(kind, x, y, z, bitLife, colour, bitSize)
			: effects.add(kind, x + cos * out, y + sin * out, z + effects.between(0, spreadHigh),
				cos * fast + pushEast, sin * fast + pushNorth, effects.between(up[0], up[1]), gravity, bitLife,
				colour, cut == Cut.NONE ? bitSize : 1);
		if (p == null)
		{
			return null;
		}
		p.airDrag = drag;
		p.spin = effects.between(-spin, spin);
		p.flipRate = effects.between(flip / 2, flip);
		if (swayReach > 0)
		{
			effects.sway(p, swayRate, swayReach);
		}
		if (trail > 0)
		{
			HdEffects.remember(p, trail);
		}
		HdLook look = HdEffects.look(p);
		look.startRadius = startRadius;
		look.endRadius = endRadius;
		look.alpha = alpha;
		look.fadeIn = fadeIn;
		look.fadeOutFrom = fadeOutFrom;
		look.litTop = !flat;
		look.ramp = ramp;
		look.flicker = flicker;
		look.height = tall;
		look.breadth = broad;
		look.sway = swayReach;
		if (cut != Cut.NONE)
		{
			shape(effects, p, look, bitSize);
		}
		return p;
	}

	/** Gives a chip its outline. */
	private void shape(HdEffects effects, Particle<HdKind> p, HdLook look, double length)
	{
		// A chip is about as wide as a third of its length, and a curl half of that.
		double width = length / (cut == Cut.CURL ? SHARD_FEWEST * 2 : SHARD_FEWEST);
		look.outline = cut == Cut.SHARD
			? Shapes.shard(effects.chance(1.0 / 2) ? SHARD_FEWEST : SHARD_MOST, length / 2, () -> effects.between(0, 1))
			: cut == Cut.CURL ? Shapes.splinter(length, width) : Shapes.chip(length, width);
		look.length = length;
		look.width = width;
		look.grain = cut == Cut.CHIP;
		look.backRgb = Colours.shade(p.rgb, BACK_SHADE);
		look.shadow = CHIP_SHADOW;
		p.maxBounces = 1;
		p.bounceKeep = CHIP_BOUNCE;
		p.skidKeep = 1.0 / 2;
	}
}
