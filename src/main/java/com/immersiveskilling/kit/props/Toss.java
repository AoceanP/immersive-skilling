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

/**
 * WHAT: A real throw: up, over, down, a bounce or two, and still.
 * FUNCTION: The height is worked out from gravity and the bounces from the speed it lands at. It moves across at a
 * steady speed, then drifts the last bit as it settles. Its FlightFeel says how it bounces and turns.
 * WHY: An arc that eases in and out looks like it's on a string. Falling faster and faster is what makes a throw look
 * right, and one rule for the whole trip means there's never a jump in it.
 * PRE: Client thread. Spots are in local units, heights are above the ground.
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: Nothing.
 */
public final class Toss implements PropPath
{
	/** How hard things are pulled down, in units per second, each second. */
	public static final double PULL = 1400;
	/** How much of the asked-for peak it rises above its higher end. */
	public static final double PEAK_SHARE = 0.8;
	/** How much of the way across it is when it lands; the rest is the drift as it settles. */
	public static final double ACROSS_BY_LANDING = 0.9;
	/** How long after its last bounce it's still settling, in seconds. */
	public static final double SETTLE_SECONDS = 0.12;
	/** The size it leaves the hand at, as a share of full size ... */
	public static final double START_SIZE = 0.45;
	/** ... and how long it takes to reach full size, in seconds. */
	public static final double GROW_SECONDS = 0.16;
	/** A wriggle's reach for something light and for something heavy, in game turn units. */
	public static final double LIGHT_WRIGGLE = 163;
	/** As LIGHT_WRIGGLE, for something heavy. */
	public static final double HEAVY_WRIGGLE = 85;
	/** A wriggle's speed for something light, in radians per second. */
	public static final double LIGHT_WRIGGLE_RATE = 34;
	/** As LIGHT_WRIGGLE_RATE, for something heavy. */
	public static final double HEAVY_WRIGGLE_RATE = 17;
	/** How long something light keeps wriggling once it's still, in seconds. */
	public static final double LIGHT_WRIGGLE_AFTER = 0.2;
	/** As LIGHT_WRIGGLE_AFTER, for something heavy. */
	public static final double HEAVY_WRIGGLE_AFTER = 0.6;
	/** How gently a wriggle dies away: 1 is a straight line. */
	public static final double WRIGGLE_FADE_POWER = 0.8;
	/** How far through its flight a fish starts to turn to the way it will lie. */
	public static final double LIE_DOWN_FROM = 0.75;
	/** How long after settling one that doesn't fit starts to sink, in seconds ... */
	public static final double SINK_DELAY = 0.05;
	/** ... how long the sinking takes, in seconds ... */
	public static final double SINK_SECONDS = 0.55;
	/** ... and how much of its size is lost on the way. */
	public static final double SINK_SHRINK = 0.5;
	/** The weight of something nobody gave a weight, 0 to 1. */
	public static final double HALF_HEFT = 0.5;

	/** How it bounces and turns. */
	private final FlightFeel feel;
	/** Where it starts. */
	private final double fromX;
	/** Where it starts, south to north. */
	private final double fromY;
	/** The height it starts at. */
	private final double fromZ;
	/** Where it lands. */
	private final double toX;
	/** Where it lands, south to north. */
	private final double toY;
	/** The height it lands at. */
	private final double toZ;
	/** How high it's asked to arc. */
	private final double peak;
	/** The way it lies in the end, in game turn units. */
	private final int settled;
	/** The way its nose points in the air, in game turn units, for one that wriggles. */
	private final double nose;
	/** How heavy it is, 0 to 1. */
	private double heft;
	/** 1, or -1 to turn the other way. */
	private double turnSide = 1;
	/** How far it sinks once it has settled; 0 stays where it is. */
	private double sinkDepth;
	/** The highest it goes. */
	private double top;
	/** When it's at the top, in seconds. */
	private double topAt;
	/** When it lands, in seconds. */
	private double landsAt;
	/** When it's still, in seconds. */
	private double restsAt;

	/**
	 * WHAT: Plans a throw.
	 * FUNCTION: Stores both ends and the feel, then plans it with nothing varied.
	 * WHY: Everything is worked out once, here, so each frame is only a few sums.
	 * PRE: feel isn't null. settled is in game turn units.
	 * POST: Ready to give to Props.launch(), or to vary() first.
	 * RETURN: Nothing (a constructor).
	 * THROWS: NullPointerException if feel is null; IllegalArgumentException if a number isn't real or peak
	 * is below 0.
	 */
	public Toss(FlightFeel feel, double fromX, double fromY, double fromZ, double toX, double toY, double toZ,
		double peak, int settled)
	{
		this.feel = Checks.notNull(feel, "feel");
		this.fromX = Checks.finite(fromX, "fromX");
		this.fromY = Checks.finite(fromY, "fromY");
		this.fromZ = Checks.finite(fromZ, "fromZ");
		this.toX = Checks.finite(toX, "toX");
		this.toY = Checks.finite(toY, "toY");
		this.toZ = Checks.finite(toZ, "toZ");
		this.peak = Checks.notNegative(peak, "peak");
		this.settled = settled;
		// Item models of fish point west at 0, and the game turns clockwise from there.
		nose = (Math.PI - Math.atan2(toY - fromY, toX - fromX)) / (2 * Math.PI) * GameUnits.FULL_TURN;
		vary(1, HALF_HEFT, false);
	}

	/**
	 * WHAT: Makes this throw a little different from the last.
	 * FUNCTION: Scales how high it goes, sets how heavy it is and which way it turns, and plans it again.
	 * WHY: No two real throws are alike, and a big fish wriggles slower than a small one.
	 * PRE: Called before the throw is launched. heightShare is above 0, where 1 is as asked. heft is 0 to 1.
	 * POST: The plan matches.
	 * RETURN: this, so it can follow the constructor
	 * THROWS: IllegalArgumentException if heightShare isn't above 0 or heft is out of range.
	 */
	public Toss vary(double heightShare, double heft, boolean otherWay)
	{
		Checks.above(heightShare, 0, "heightShare");
		this.heft = Checks.inRange(heft, 0, 1, "heft");
		turnSide = otherWay ? -1 : 1;
		top = Math.max(fromZ, toZ) + peak * PEAK_SHARE * heightShare;
		topAt = Math.sqrt(2 * (top - fromZ) / PULL);
		landsAt = topAt + Math.sqrt(2 * (top - toZ) / PULL);
		double speed = PULL * (landsAt - topAt);
		double at = landsAt;
		for (int i = 0; i < feel.bounces; i++)
		{
			speed *= feel.bounceKeep;
			at += 2 * speed / PULL;
		}
		restsAt = at + SETTLE_SECONDS;
		return this;
	}

	/**
	 * WHAT: Makes it sink away after it lands.
	 * FUNCTION: Stores how far; at() eases it down and shrinks it once it's still.
	 * WHY: On a full pile the new one lands on top, then slips in among the rest instead of vanishing.
	 * PRE: depth is 0 or more.
	 * POST: It's gone from sight SINK_DELAY + SINK_SECONDS after restsAt().
	 * RETURN: this, so it can follow the constructor
	 * THROWS: IllegalArgumentException if depth is below 0.
	 */
	public Toss sinking(double depth)
	{
		sinkDepth = Checks.notNegative(depth, "depth");
		return this;
	}

	/**
	 * WHAT: When it first touches down.
	 * FUNCTION: Worked out in vary().
	 * WHY: The splash, the dust and the pile's little jolt all belong to that moment.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: seconds after it started
	 * THROWS: Nothing.
	 */
	public double landsAt()
	{
		return landsAt;
	}

	/**
	 * WHAT: When it's still.
	 * FUNCTION: Worked out in vary(): after the last bounce, plus SETTLE_SECONDS.
	 * WHY: As PropPath.restsAt().
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: seconds after it started
	 * THROWS: Nothing.
	 */
	@Override
	public double restsAt()
	{
		return restsAt;
	}

	/**
	 * WHAT: When one that sinks is out of sight.
	 * FUNCTION: Adds the sinking to restsAt().
	 * WHY: The plugin takes the prop away at that moment.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: seconds after it started
	 * THROWS: Nothing.
	 */
	public double sunkAt()
	{
		return restsAt + SINK_DELAY + SINK_SECONDS;
	}

	/**
	 * WHAT: Where it is at a moment.
	 * FUNCTION: In order: how high (heightAt()), how far across, which way it faces, its size as it leaves the hand,
	 * and the sinking if it was asked for.
	 * WHY: As PropPath.at().
	 * PRE: As PropPath.at().
	 * POST: The pose holds this moment.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	@Override
	public void at(double age, PropPose pose)
	{
		double across = age < landsAt ? ACROSS_BY_LANDING * age / landsAt
			: ACROSS_BY_LANDING + (1 - ACROSS_BY_LANDING) * Motion.easeOut((age - landsAt) / (restsAt - landsAt));
		pose.x = Motion.lerp(fromX, toX, across);
		pose.y = Motion.lerp(fromY, toY, across);
		pose.z = heightAt(age);
		pose.orientation = feel.wriggles ? wriggleAt(age) : turnAt(age);
		pose.size = Motion.lerp(START_SIZE, 1, Motion.smooth(age / GROW_SECONDS));
		if (sinkDepth > 0)
		{
			double sunk = Motion.smooth((age - restsAt - SINK_DELAY) / SINK_SECONDS);
			pose.z -= sinkDepth * sunk;
			pose.size *= 1 - SINK_SHRINK * sunk;
		}
	}

	/**
	 * WHAT: How high it is at a moment.
	 * FUNCTION: Before it lands, it falls away from the top on both sides. After, it's in one of its bounces, each
	 * starting at a share of the speed before it, or lying still.
	 * WHY: Gravity is the same the whole way, so the bounces match the throw.
	 * PRE: age is 0 or more.
	 * POST: Nothing changes.
	 * RETURN: the height above the ground
	 * THROWS: Nothing.
	 */
	private double heightAt(double age)
	{
		if (age < landsAt)
		{
			double away = age - topAt;
			return top - PULL * away * away / 2;
		}
		double speed = PULL * (landsAt - topAt);
		double start = landsAt;
		for (int i = 0; i < feel.bounces; i++)
		{
			speed *= feel.bounceKeep;
			double length = 2 * speed / PULL;
			double t = age - start;
			if (t < length)
			{
				return toZ + speed * t - PULL * t * t / 2;
			}
			start += length;
		}
		return toZ;
	}

	/**
	 * WHAT: Which way something stiff faces.
	 * FUNCTION: It turns fast at first and slows to a stop exactly as it settles, facing the way it was told to lie.
	 * WHY: A turn that stops dead looks wrong, and so does one that ends in a random direction.
	 * PRE: age is 0 or more.
	 * POST: Nothing changes.
	 * RETURN: game turn units, not wrapped
	 * THROWS: Nothing.
	 */
	private double turnAt(double age)
	{
		double left = 1 - Motion.clamp(age / restsAt);
		return settled + turnSide * feel.turns * GameUnits.FULL_TURN * left * left;
	}

	/**
	 * WHAT: Which way a fish faces.
	 * FUNCTION: Nose first, then round to the way it will lie, by the shorter way. On top of that it wriggles, slower
	 * and longer the heavier it is, until it's still.
	 * WHY: A live catch flaps. It's what makes it a fish and not a fish-shaped log.
	 * PRE: age is 0 or more.
	 * POST: Nothing changes.
	 * RETURN: game turn units, not wrapped
	 * THROWS: Nothing.
	 */
	private double wriggleAt(double age)
	{
		double apart = Math.IEEEremainder(settled - nose, GameUnits.FULL_TURN);
		double from = landsAt * LIE_DOWN_FROM;
		double lying = nose + apart * Motion.smooth((age - from) / (restsAt - from));
		double after = Motion.lerp(LIGHT_WRIGGLE_AFTER, HEAVY_WRIGGLE_AFTER, heft);
		double calm = Math.pow(1 - Motion.clamp(age / (restsAt + after)), WRIGGLE_FADE_POWER);
		double reach = Motion.lerp(LIGHT_WRIGGLE, HEAVY_WRIGGLE, heft);
		return lying + reach * calm * Math.sin(age * Motion.lerp(LIGHT_WRIGGLE_RATE, HEAVY_WRIGGLE_RATE, heft));
	}
}
