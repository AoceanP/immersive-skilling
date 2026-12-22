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
import com.immersiveskilling.kit.hd.HdRecipes;
import java.util.EnumMap;
import java.util.Map;

/**
 * WHAT: Plays the plugin's own small bursts in the HD look.
 * FUNCTION: Particles hands every burst to this while the HD look is on. Each kind has a HdBurst that moves the same
 * way but is drawn with the kit's shapes, light and shadow.
 * WHY: Stars, Forestry, the minigames and all the other effects get the new look at once, without being written twice.
 * PRE: Client thread.
 * POST: Nothing is added to the plugin's own particles while this is in use.
 * RETURN: Not applicable.
 * THROWS: Nothing of its own.
 */
final class HdParticles implements Particles.Stand
{
	/** How much of its old radius a flash of light has here, where it's brighter. */
	private static final double FLASH_SHARE = 0.4;
	/** The strongest a flash gets. */
	private static final double FLASH_ALPHA = 0.8;
	/** How big a ring starts, as a share of its last size. */
	private static final double RING_START_SHARE = 0.2;
	/** How strong a ring is. */
	private static final double RING_ALPHA = 0.65;

	/** The burst for each kind. */
	private static final Map<Particles.Kind, HdBurst> BURSTS = new EnumMap<>(Particles.Kind.class);

	static
	{
		BURSTS.put(Particles.Kind.CHIP, new HdBurst(HdKind.CHIP, 1).flies(80, 210, 150, 310).falls(1000, 0.6)
			.lasts(1.3, 2).sized(8, 15).tumbles(16, 20).coloured(0xE4C795, 0xD8B67E).cut(HdBurst.Cut.CHIP));
		BURSTS.put(Particles.Kind.SPARK, new HdBurst(HdKind.SPARK, 1).flies(110, 300, 120, 340).falls(1000, 0.7)
			.lasts(0.35, 0.75).sized(1.4, 2.2).coloured(0xFFF6DA).cools(HdRecipes.FORGE_RAMP));
		BURSTS.put(Particles.Kind.DUST, new HdBurst(HdKind.SMOKE, 1).flies(20, 65, 15, 45).falls(-6, 1.3)
			.lasts(0.8, 1.4).around(10, 14).grows(7, 34, 0.18).coloured(0xA89678, 0x9C8B72));
		BURSTS.put(Particles.Kind.DROPLET, new HdBurst(HdKind.DROP, 1).flies(40, 130, 170, 310).falls(1000, 0)
			.lasts(1.2, 1.5).sized(1.4, 2.2).around(8, 2).coloured(0xE8F7FF));
		BURSTS.put(Particles.Kind.EMBER, new HdBurst(HdKind.EMBER, 1).flies(5, 25, 50, 110).falls(-12, 0.4)
			.lasts(1.3, 2.3).sized(1.4, 1.4).around(10, 6).trails(9, 18).coloured(0xFF9A3A, 0xFFB45A));
		BURSTS.put(Particles.Kind.SHAVING, new HdBurst(HdKind.CHIP, 1).flies(20, 60, 50, 120).falls(380, 1.6)
			.lasts(1.2, 1.9).sized(8, 14).tumbles(10, 12).sways(3, 14).coloured(0xE8D0A0, 0xD6B070)
			.cut(HdBurst.Cut.CURL));
		BURSTS.put(Particles.Kind.BUBBLE, new HdBurst(HdKind.BUBBLE, 1).flies(4, 14, 35, 75).lasts(0.8, 1.4)
			.sized(2, 4).around(8, 4).coloured(0xBEF0D2));
		BURSTS.put(Particles.Kind.GLINT, new HdBurst(HdKind.GLINT, 1).flies(10, 50, 20, 70).falls(30, 1)
			.lasts(0.45, 0.9).sized(5, 9).around(20, 14).tumbles(1, 0).timed(0, 0.25).coloured(0xFFF0C0));
		BURSTS.put(Particles.Kind.LEAF, new HdBurst(HdKind.LEAF, 1).flies(40, 90, 80, 140).falls(260, 1.6)
			.lasts(1.8, 2.8).sized(6, 9).tumbles(4, 6).sways(2.4, 30).coloured(0x6EA046, 0x86B45A, 0x5A8A3C));
		BURSTS.put(Particles.Kind.MOTE, new HdBurst(HdKind.MOTE, 1).flies(6, 20, 35, 75).falls(0, 0.3)
			.lasts(1.3, 2.1).sized(1.6, 2.2).around(14, 8).trails(7, 0).coloured(0xFFF0BE));
		BURSTS.put(Particles.Kind.MAGIC, new HdBurst(HdKind.MOTE, 1).flies(70, 160, 40, 130).falls(60, 1.6)
			.lasts(0.5, 0.9).sized(1.8, 2.4).trails(8, 0).coloured(0x78FF82));
		BURSTS.put(Particles.Kind.SOIL, new HdBurst(HdKind.GRIT, 1).flies(40, 110, 110, 200).falls(800, 0)
			.lasts(0.9, 1.2).sized(1.5, 2.6).around(8, 4).coloured(0x5A4028, 0x6E5034, 0x4A3420));
		BURSTS.put(Particles.Kind.STONE, new HdBurst(HdKind.CHIP, 1).flies(60, 170, 120, 270).falls(1000, 0.3)
			.lasts(1.2, 1.9).sized(8, 14).tumbles(12, 14).coloured(0x8E877E, 0x766F66).cut(HdBurst.Cut.SHARD));
		BURSTS.put(Particles.Kind.FALLING_LEAF, new HdBurst(HdKind.LEAF, 1).flies(5, 25, -20, 10).falls(120, 2.4)
			.lasts(4, 5).sized(8, 11).around(60, 20).tumbles(3, 3).sways(2.2, 65)
			.coloured(0x5F9840, 0x7BAE4E, 0x4C7E34));
		BURSTS.put(Particles.Kind.STEAM, new HdBurst(HdKind.STEAM, 1).flies(6, 20, 50, 100).falls(0, 0.5)
			.lasts(0.9, 1.5).around(12, 10).timed(0, 0.35).grows(5, 26, 0.28).coloured(0xF5F8FF));
		BURSTS.put(Particles.Kind.SMOKE, new HdBurst(HdKind.SMOKE, 1).flies(8, 22, 35, 65).falls(-4, 0.3)
			.lasts(1.5, 2.3).around(12, 8).timed(0, 0.3).grows(8, 36, 0.3).coloured(0x4E4A46, 0x5E5A54));
	}

	/** The kit's effects. */
	private final HdEffects effects;

	/**
	 * WHAT: Plays bursts through these effects.
	 * FUNCTION: Stores them.
	 * WHY: Everything of the HD look shares one set, so they're drawn in the right order.
	 * PRE: effects isn't null.
	 * POST: It's ready.
	 * RETURN: Nothing (a constructor).
	 * THROWS: NullPointerException if effects is null.
	 */
	HdParticles(HdEffects effects)
	{
		this.effects = Checks.notNull(effects, "effects");
	}

	/**
	 * WHAT: The recipe for one kind.
	 * FUNCTION: Looks it up.
	 * WHY: The tests check that no kind is missing.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the recipe, or null for the ring and the glow, which single() draws
	 * THROWS: Nothing.
	 */
	static HdBurst burstFor(Particles.Kind kind)
	{
		return BURSTS.get(kind);
	}

	/**
	 * WHAT: See Particles.Stand.
	 * FUNCTION: Plays the kind's HdBurst count times.
	 * WHY: See HdParticles.
	 * PRE: kind isn't null; count is 0 or more; rgb is a colour or HdBurst.OWN_COLOURS.
	 * POST: The bits are made.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	@Override
	public void burst(Particles.Kind kind, double x, double y, double z, int count, int rgb)
	{
		HdBurst burst = burstFor(kind);
		for (int i = 0; burst != null && i < count; i++)
		{
			burst.play(effects, x, y, z, 1, rgb);
		}
	}

	/**
	 * WHAT: See Particles.Stand.
	 * FUNCTION: A ring spreads over the ground and a glow is a flash of light. Any other kind plays as a burst of one.
	 * WHY: See HdParticles.
	 * PRE: size and life are above 0.
	 * POST: It's made, unless it's a ring and those are off.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	@Override
	public void single(Particles.Kind kind, double x, double y, double z, int rgb, double size, double life)
	{
		if (kind == Particles.Kind.RIPPLE)
		{
			new HdBurst(HdKind.RING, 1).lasts(life, life).grows(size * RING_START_SHARE, size, RING_ALPHA)
				.play(effects, x, y, z, 1, rgb);
		}
		else if (kind == Particles.Kind.GLOW)
		{
			new HdBurst(HdKind.FLASH, 1).lasts(life, life).sized(size * FLASH_SHARE, size * FLASH_SHARE)
				.grows(0, 0, FLASH_ALPHA).play(effects, x, y, z, 1, rgb);
		}
		else
		{
			burst(kind, x, y, z, 1, rgb);
		}
	}
}
