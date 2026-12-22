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
 * WHAT: A recipe for one burst of the HD look: how many bits, how fast, how long they last, and what they look like.
 * FUNCTION: The setters fill it in and hand it back, so a whole recipe reads as one line. play() makes the bits.
 * WHY: The landings, the rare finds and the small bursts are all lists of these. A list is easy to read and to tune.
 * PRE: Fill it in before the first play(), and don't change it after that.
 * POST: Playing it never changes it.
 * RETURN: Not applicable.
 * THROWS: Nothing of its own.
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

	/**
	 * WHAT: The shapes a chip can have.
	 * FUNCTION: Each picks another of the kit's outlines.
	 * WHY: Wood splits into chips and splinters, and stone into shards.
	 * PRE: None.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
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

	/**
	 * WHAT: Starts a recipe.
	 * FUNCTION: Stores what and how many.
	 * WHY: Everything else has a setter.
	 * PRE: kind isn't null; count is 1 or more.
	 * POST: The bits stay where they start until speed() or up() is called.
	 * RETURN: Nothing (a constructor).
	 * THROWS: NullPointerException if kind is null; IllegalArgumentException if count is below 1.
	 */
	HdBurst(HdKind kind, int count)
	{
		this.kind = Checks.notNull(kind, "kind");
		this.count = Checks.atLeast(count, 1, "count");
		size[0] = 1;
		size[1] = 1;
		life[0] = 1;
		life[1] = 1;
	}

	/**
	 * WHAT: Sets how fast the bits fly.
	 * FUNCTION: Each gets its own speed in between, sideways in any direction and upwards.
	 * WHY: Sparks shoot off and dust hardly moves.
	 * PRE: Local units a second.
	 * POST: It's set.
	 * RETURN: this
	 * THROWS: Nothing.
	 */
	HdBurst flies(double sidewaysLow, double sidewaysHigh, double upLow, double upHigh)
	{
		speed[0] = sidewaysLow;
		speed[1] = sidewaysHigh;
		up[0] = upLow;
		up[1] = upHigh;
		return this;
	}

	/**
	 * WHAT: Sets what pulls and slows them.
	 * FUNCTION: Stores both.
	 * WHY: Chips fall and steam doesn't.
	 * PRE: pull may be below 0 for something that rises faster and faster. air is 0 or more.
	 * POST: They're set.
	 * RETURN: this
	 * THROWS: Nothing.
	 */
	HdBurst falls(double pull, double air)
	{
		gravity = pull;
		drag = air;
		return this;
	}

	/**
	 * WHAT: Sets how long they last.
	 * FUNCTION: Each gets its own time in between.
	 * WHY: If they all went out at once you'd see it.
	 * PRE: Seconds, above 0.
	 * POST: It's set.
	 * RETURN: this
	 * THROWS: Nothing.
	 */
	HdBurst lasts(double low, double high)
	{
		life[0] = low;
		life[1] = high;
		return this;
	}

	/**
	 * WHAT: Sets how big they are.
	 * FUNCTION: Each gets its own size in between. For a chip it's its length.
	 * WHY: As lasts().
	 * PRE: Above 0.
	 * POST: It's set.
	 * RETURN: this
	 * THROWS: Nothing.
	 */
	HdBurst sized(double low, double high)
	{
		size[0] = low;
		size[1] = high;
		return this;
	}

	/**
	 * WHAT: Sets their colours.
	 * FUNCTION: Each picks one.
	 * WHY: Two or three shades look like a material. One looks like paint.
	 * PRE: At least one 0xRRGGBB.
	 * POST: They're set.
	 * RETURN: this
	 * THROWS: Nothing.
	 */
	HdBurst coloured(int... rgbs)
	{
		colours = rgbs.clone();
		return this;
	}

	/**
	 * WHAT: Sets where they start.
	 * FUNCTION: Anywhere within that far of the middle and up to that high above it.
	 * WHY: Dust comes off a whole pile, not off one point.
	 * PRE: 0 or more, in local units.
	 * POST: It's set.
	 * RETURN: this
	 * THROWS: Nothing.
	 */
	HdBurst around(double wide, double high)
	{
		spreadWide = wide;
		spreadHigh = high;
		return this;
	}

	/**
	 * WHAT: Sets when they start.
	 * FUNCTION: The first one after a wait, and the rest one by one over the seconds after it.
	 * WHY: Embers keep rising for a while, and a second ring follows the first.
	 * PRE: 0 or more, in seconds.
	 * POST: They're set.
	 * RETURN: this
	 * THROWS: Nothing.
	 */
	HdBurst timed(double first, double over)
	{
		wait = first;
		spreadSeconds = over;
		return this;
	}

	/**
	 * WHAT: Has them swing from side to side.
	 * FUNCTION: Stores how fast and how far.
	 * WHY: Leaves and sawdust float down.
	 * PRE: 0 or more.
	 * POST: They're set.
	 * RETURN: this
	 * THROWS: Nothing.
	 */
	HdBurst sways(double rate, double reach)
	{
		swayRate = rate;
		swayReach = reach;
		return this;
	}

	/**
	 * WHAT: Has them turn and tumble.
	 * FUNCTION: Each turns at up to that speed, either way.
	 * WHY: Chips and leaves show both their sides.
	 * PRE: Radians a second, 0 or more.
	 * POST: They're set.
	 * RETURN: this
	 * THROWS: Nothing.
	 */
	HdBurst tumbles(double turning, double flipping)
	{
		spin = turning;
		flip = flipping;
		return this;
	}

	/**
	 * WHAT: Sets how a puff or a ring grows, and how strong it is.
	 * FUNCTION: Stores its first size, its last size and its strength.
	 * WHY: Dust spreads and thins out.
	 * PRE: Local units, and a strength of 0 to 1.
	 * POST: They're set.
	 * RETURN: this
	 * THROWS: Nothing.
	 */
	HdBurst grows(double start, double end, double strength)
	{
		startRadius = start;
		endRadius = end;
		alpha = strength;
		return this;
	}

	/**
	 * WHAT: Makes a puff thin: no light on top, and quick to show and go.
	 * FUNCTION: Stores when it's fully there and when it starts to go.
	 * WHY: Dust that an item knocks up is thinner than smoke.
	 * PRE: Both are shares of its life, 0 to 1.
	 * POST: They're set.
	 * RETURN: this
	 * THROWS: Nothing.
	 */
	HdBurst thin(double in, double outFrom)
	{
		flat = true;
		fadeIn = in;
		fadeOutFrom = outFrom;
		return this;
	}

	/**
	 * WHAT: Pushes every bit the same way.
	 * FUNCTION: Adds this to each one's own speed.
	 * WHY: Chips fly away from what you hit, not in a circle round it.
	 * PRE: Local units a second.
	 * POST: It's set.
	 * RETURN: this
	 * THROWS: Nothing.
	 */
	HdBurst pushed(double east, double north)
	{
		pushEast = east;
		pushNorth = north;
		return this;
	}

	/**
	 * WHAT: Sets a chip's shape.
	 * FUNCTION: Stores it.
	 * WHY: See Cut.
	 * PRE: shape isn't null.
	 * POST: It's set.
	 * RETURN: this
	 * THROWS: NullPointerException if shape is null.
	 */
	HdBurst cut(Cut shape)
	{
		cut = Checks.notNull(shape, "shape");
		return this;
	}

	/**
	 * WHAT: Has a spark cool through colours.
	 * FUNCTION: Stores them.
	 * WHY: Hot metal goes from white to red.
	 * PRE: None; null keeps one colour.
	 * POST: They're set.
	 * RETURN: this
	 * THROWS: Nothing.
	 */
	HdBurst cools(Ramp through)
	{
		ramp = through;
		return this;
	}

	/**
	 * WHAT: Gives them a trail of light, and a flicker.
	 * FUNCTION: Stores both.
	 * WHY: For embers, motes and a falling star.
	 * PRE: 0 or more.
	 * POST: They're set.
	 * RETURN: this
	 * THROWS: Nothing.
	 */
	HdBurst trails(int spots, double flickering)
	{
		trail = spots;
		flicker = flickering;
		return this;
	}

	/**
	 * WHAT: Sets the size of a beam or a shimmer of heat.
	 * FUNCTION: Stores its height and width.
	 * WHY: Only those two kinds need it.
	 * PRE: Above 0, in local units.
	 * POST: They're set.
	 * RETURN: this
	 * THROWS: Nothing.
	 */
	HdBurst stands(double height, double breadth)
	{
		tall = height;
		broad = breadth;
		return this;
	}

	/**
	 * WHAT: Plays it.
	 * FUNCTION: Makes as many bits as the amount asks for, each when its turn comes. One bit stays one bit.
	 * WHY: "Few" and "Lots" change how many there are, never what they look like.
	 * PRE: effects isn't null; the spot is real numbers; amount is above 0; rgb is a colour or OWN_COLOURS.
	 * POST: The bits are made, or waiting for their turn, as far as the kit's cap allows.
	 * RETURN: Nothing.
	 * THROWS: NullPointerException if effects is null.
	 */
	void play(HdEffects effects, double x, double y, double z, double amount, int rgb)
	{
		Checks.notNull(effects, "effects");
		int many = count == 1 ? 1 : (int) Math.max(1, Math.round(count * amount));
		for (int i = 0; i < many; i++)
		{
			effects.later(wait + spreadSeconds * i / many, () -> make(effects, x, y, z, rgb));
		}
	}

	/**
	 * WHAT: Whether it's a ring on the ground.
	 * FUNCTION: Asks the kit about its kind.
	 * WHY: Rings are played at ground height.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: true for a ring
	 * THROWS: Nothing.
	 */
	boolean isRing()
	{
		return kind.isRing();
	}

	/**
	 * WHAT: Makes one bit.
	 * FUNCTION: Picks its start, speed, life, size and colour. Then it sets the parts that only its kind uses.
	 * WHY: Every bit is a little different, like real ones.
	 * PRE: As play().
	 * POST: The bit is in the world, unless the kit is full or rings are off.
	 * RETURN: the bit, or null if there was no room for it
	 * THROWS: Nothing.
	 */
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

	/**
	 * WHAT: Gives a chip its outline.
	 * FUNCTION: Cuts it to its length, makes its back darker, and lets it bounce once.
	 * WHY: The kit draws a chip only when it has an outline.
	 * PRE: cut isn't NONE.
	 * POST: The chip can be drawn.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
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
