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
import com.immersiveskilling.kit.paint.Colours;
import com.immersiveskilling.kit.paint.Fades;
import com.immersiveskilling.kit.paint.HdPainter;
import java.awt.Graphics2D;
import java.awt.geom.Point2D;
import java.util.EnumMap;
import java.util.Map;

/** The small signs of life on a pile, in the HD look. A pile that just lies there looks like a picture. */
final class PileLife
{
	/** How long a fish drips after it has landed, in seconds. */
	static final double DRIP_SECONDS = 4;
	/** How many drops a second. */
	private static final double DRIP_RATE = 2.2;
	/** How many puffs of cold a second come over the edge of an ice crate ... */
	private static final double COLD_RATE = 3;
	/** ... how far out they start ... */
	private static final double COLD_REACH = 40;
	/** ... how high ... */
	private static final double COLD_HEIGHT = 44;
	/** ... how fast they slide out ... */
	private static final double COLD_OUT = 14;
	/** ... and how fast they sink. */
	private static final double COLD_DOWN = -9;
	/** How many embers a second leave a molten find. */
	private static final double EMBER_RATE = 5;
	/** How many stars a second twinkle round a celestial one. */
	private static final double TWINKLE_RATE = 2.6;
	/** The radius of a rare find's glow. */
	private static final double GLOW_RADIUS = 24;
	/** How high above the find its glow is. */
	private static final double GLOW_HEIGHT = 10;
	/** How strong the glow is on average ... */
	private static final double GLOW_BASE = 0.8;
	/** ... how much it breathes ... */
	private static final double GLOW_BREATH = 0.2;
	/** ... and how fast. */
	private static final double GLOW_BREATH_RATE = 2.6;
	/** How long a star on a rare find shows, in seconds ... */
	private static final double STAR_SECONDS = 0.7;
	/** ... how big it is ... */
	private static final double STAR_SIZE = 11;
	/** ... how far up and to the right of the middle ... */
	private static final double STAR_OFFSET = 6.5;
	/** ... and how white. */
	private static final double STAR_WHITE = 0.7;
	/** White. */
	private static final int WHITE_RGB = 0xFFFFFF;

	/** The sparkle for each matter. */
	private static final Map<Matter, Sparkle> SPARKLES = new EnumMap<>(Matter.class);
	/** A drop off a wet fish. */
	private static final HdBurst DRIP = new HdBurst(HdKind.DROP, 1).falls(500, 0).lasts(1, 1).sized(1.2, 1.2)
		.coloured(0xD8F0FF);
	/** The embers off a molten find. */
	private static final HdBurst EMBERS = new HdBurst(HdKind.EMBER, 1).flies(0, 14, 40, 85).falls(-6, 0.4)
		.lasts(1, 1.7).sized(1.4, 1.4).around(20, 1).trails(8, 19).coloured(0xFF9A3A);
	/** The stars round a celestial find. */
	private static final HdBurst TWINKLES = new HdBurst(HdKind.GLINT, 1).lasts(0.8, 1.3).sized(4, 7).around(34, 38)
		.tumbles(0.5, 0).coloured(0xE8F0FF);

	static
	{
		SPARKLES.put(Matter.ROCK, new Sparkle(0.35, 0xFFF2D8));
		SPARKLES.put(Matter.GEM, new Sparkle(0.8, WHITE_RGB));
		SPARKLES.put(Matter.METAL, new Sparkle(0.4, 0xEAF4FF));
		SPARKLES.put(Matter.FISH, new Sparkle(0.45, 0xE4F4FF));
		SPARKLES.put(Matter.LEAF, new Sparkle(0.2, 0xE4FFD0));
		SPARKLES.put(Matter.FRUIT, new Sparkle(0.15, 0xFFF6E0));
	}

	/** How often something sparkles, and in what colour. */
	private static final class Sparkle
	{
		/** Times a second. */
		private final double rate;
		/** The star itself. */
		private final HdBurst star;

		/** Makes one. */
		private Sparkle(double rate, int rgb)
		{
			this.rate = rate;
			star = new HdBurst(HdKind.GLINT, 1).lasts(0.5, 0.8).sized(4, 7).tumbles(1, 0).coloured(rgb);
		}
	}

	/** The kit's effects. */
	private final HdEffects effects;

	/** Shows signs of life through these effects. */
	PileLife(HdEffects effects)
	{
		this.effects = Checks.notNull(effects, "effects");
	}

	/** Lets one pile live for one frame. */
	void update(Pile pile, double now, double dt, double amount)
	{
		double often = dt * amount;
		for (Pile.Resting each : Checks.notNull(pile, "pile").resting)
		{
			if (now < each.restsAt)
			{
				continue;
			}
			if (each.tier != null)
			{
				rare(each, often);
				continue;
			}
			Sparkle sparkle = SPARKLES.get(each.matter);
			if (sparkle != null && effects.chance(sparkle.rate * often))
			{
				onto(sparkle.star, each, each.top);
			}
			if (each.matter == Matter.FISH && now - each.restsAt < DRIP_SECONDS && isRaw(pile)
				&& effects.chance(DRIP_RATE * often))
			{
				onto(DRIP, each, each.top / 2);
			}
		}
		if (pile.holder == Holder.ICE_CRATE && !pile.resting.isEmpty() && effects.chance(COLD_RATE * often))
		{
			cold(pile);
		}
	}

	/** Whether a pile's fish just came out of the water. */
	private static boolean isRaw(Pile pile)
	{
		return pile.activity == Activity.FISHING;
	}

	/** Puts one bit somewhere on an item. */
	private void onto(HdBurst bit, Pile.Resting item, double height)
	{
		double angle = effects.between(0, 2 * Math.PI);
		double out = effects.between(0, item.reach);
		bit.play(effects, item.at[0] + Math.cos(angle) * out, item.at[1] + Math.sin(angle) * out,
			item.at[2] + height, 1, HdBurst.OWN_COLOURS);
	}

	/** A rare find's own signs of life. */
	private void rare(Pile.Resting item, double often)
	{
		if (item.tier == RareTier.MOLTEN && effects.chance(EMBER_RATE * often))
		{
			EMBERS.play(effects, item.at[0], item.at[1], item.at[2] + item.top, 1, HdBurst.OWN_COLOURS);
		}
		else if (item.tier == RareTier.CELESTIAL && effects.chance(TWINKLE_RATE * often))
		{
			TWINKLES.play(effects, item.at[0], item.at[1], item.at[2] + item.top, 1, HdBurst.OWN_COLOURS);
		}
	}

	/** A puff of cold over the edge of an ice crate. */
	private void cold(Pile pile)
	{
		double angle = effects.between(0, 2 * Math.PI);
		double east = Math.cos(angle);
		double north = Math.sin(angle);
		HdBurst puff = new HdBurst(HdKind.SMOKE, 1).flies(0, 0, COLD_DOWN, COLD_DOWN).falls(0, 0.4).lasts(1.4, 2.1)
			.grows(7 * pile.scale, 20 * pile.scale, 0.13).thin(0.3, 0.4).pushed(east * COLD_OUT, north * COLD_OUT)
			.coloured(0xE4F2FF);
		puff.play(effects, pile.x + east * COLD_REACH * pile.scale, pile.y + north * COLD_REACH * pile.scale,
			COLD_HEIGHT * pile.scale, 1, HdBurst.OWN_COLOURS);
	}

	/** Draws the glow on a pile's rare finds. */
	static void drawGlow(Graphics2D g, HdPainter painter, Pile pile, double now)
	{
		for (Pile.Resting each : pile.resting)
		{
			if (each.tier == null || now < each.restsAt)
			{
				continue;
			}
			double z = each.at[2] + GLOW_HEIGHT;
			Point2D at = painter.project(each.at[0], each.at[1], z);
			if (at == null)
			{
				continue;
			}
			double size = painter.scaleAt(each.at[0], each.at[1], z, at.getX(), at.getY());
			double breath = GLOW_BASE + GLOW_BREATH * Math.sin(now * GLOW_BREATH_RATE);
			painter.soft(g, at.getX(), at.getY(), GLOW_RADIUS * size, each.tier.lightRgb, each.tier.glow * breath);
			double beat = each.tier.starEvery > 0 ? (now - each.restsAt) % each.tier.starEvery / STAR_SECONDS : 1;
			if (beat < 1)
			{
				painter.star(g, at.getX() + STAR_OFFSET * size, at.getY() - STAR_OFFSET * size, STAR_SIZE * size,
					Fades.swell(beat), Colours.blend(each.tier.lightRgb, WHITE_RGB, STAR_WHITE), beat);
			}
		}
	}
}
