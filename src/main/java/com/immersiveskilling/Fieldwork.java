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
import java.util.HashMap;
import java.util.Map;
import java.util.function.BiConsumer;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.ObjectID;

/**
 * The Tithe Farm and Hunters' Rumours: what happened to a patch, and how it all looks. The game shows every stage of a
 * plant as its own object, so what just happened can be read from which object took the place of which.
 */
final class Fieldwork
{
	/** What can happen to a patch. */
	enum Step
	{
		PLANTED, WATERED, GREW, RIPE, PICKED, WILTED, CLEARED
	}

	/** The first stage of the first plant. All three plants' stages follow, one plant after the other. */
	private static final int FIRST_PLANT = ObjectID.HOSIDIUS_TITHE_A_1_DRY;
	/** How many objects each plant has: dry, watered and wilted for three stages, then grown and wilted. */
	private static final int PLANT_FORMS = ObjectID.HOSIDIUS_TITHE_B_1_DRY - FIRST_PLANT;
	/** Which of those is the grown plant, and how many of them make up a stage. */
	private static final int GROWN_FORM = ObjectID.HOSIDIUS_TITHE_A_4 - FIRST_PLANT;
	private static final int STAGE_FORMS = ObjectID.HOSIDIUS_TITHE_A_2_DRY - FIRST_PLANT;
	/** What a patch without a plant counts as. */
	private static final int NO_PLANT = -1;
	/** How far from the middle of a patch its corners are. */
	private static final double PATCH_CORNER = 74;
	/** How high the water comes down, in how many splashes, and how long between them. */
	private static final double POUR_HEIGHT = 46;
	private static final int POUR_DROPS = 8;
	private static final double POUR_GAP = 0.09;
	/** How much taller a plant gets with every stage, and where its fruit hangs. */
	private static final double STAGE_HEIGHT = 32;
	static final double FRUIT_HEIGHT = 70;
	/** How high the mouth of the fruit sack is. */
	private static final double SACK_TOP = 60;
	/** How far fruit hops out of a full sack, how high, for how long, how many, how big, and how they come and go. */
	private static final double HOP_REACH = 105;
	private static final double HOP_PEAK = 130;
	private static final double HOP_SECONDS = 0.85;
	private static final int HOP_COUNT = 6;
	private static final double HOP_SIZE = 0.55;
	private static final double HOP_GROW_SECONDS = 0.1;
	private static final double HOP_SHRINK_SECONDS = 0.2;
	/** How high a caught creature's rare part shows. */
	private static final double PART_HEIGHT = 40;
	/** The feathers that fly up with it: one of every colour hunters collect. */
	private static final int[] FEATHER_COLOURS =
	{
		ItemID.HUNTING_JUNGLE_FEATHER, ItemID.HUNTING_POLAR_FEATHER, ItemID.HUNTING_DESERT_FEATHER,
		ItemID.HUNTING_WOODLAND_FEATHER, ItemID.HUNTING_STRIPY_BIRD_FEATHER
	};
	/** A plant that grew, water, ripe fruit and rare finds, and the Hunter Guild's quetzals. */
	private static final int SPROUT_GREEN = 0x9BD65C;
	private static final int WATER_BLUE = 0xBFE6FF;
	static final int GUILD_GOLD = 0xFFC94A;
	private static final int QUETZAL_GREEN = 0x3FC49A;

	/** The plugin's bursts, which follow the look by themselves. */
	private final Particles particles;
	/** Sends the items. */
	private final FlyingItems flying;
	/** Plays something this many seconds from now. */
	private final BiConsumer<Double, Runnable> after;
	/** The object each patch showed last. */
	private final Map<LocalPoint, Integer> shown = new HashMap<>();
	/** The fruit of the plant that went last. */
	private int fruit;

	/** Plays through these. */
	Fieldwork(Particles particles, FlyingItems flying, BiConsumer<Double, Runnable> after)
	{
		this.particles = Checks.notNull(particles, "particles");
		this.flying = Checks.notNull(flying, "flying");
		this.after = Checks.notNull(after, "after");
	}

	/** Forgets every patch, for when another area loads. */
	void forget()
	{
		shown.clear();
	}

	/** The fruit that came off, after PICKED. */
	int getFruit()
	{
		return fruit;
	}

	/** Remembers the object a spot shows now. Says what happened there, or null for nothing worth showing. */
	Step changed(LocalPoint spot, int objectId)
	{
		boolean isPatch = objectId >= ObjectID.HOSIDIUS_TITHE_EMPTY && objectId <= ObjectID.HOSIDIUS_TITHE_C_4_DEAD;
		Integer before = isPatch ? shown.put(Checks.notNull(spot, "spot"), objectId) : null;
		if (before == null || before == objectId)
		{
			return null;
		}
		int old = formOf(before);
		int form = formOf(objectId);
		if (form == NO_PLANT)
		{
			fruit = ItemID.HOSIDIUS_TITHE_FRUIT_A + (before - FIRST_PLANT) / PLANT_FORMS;
			return old == GROWN_FORM ? Step.PICKED : isWilted(old) ? Step.CLEARED : null;
		}
		if (old == NO_PLANT)
		{
			return form == 0 ? Step.PLANTED : null;
		}
		return isWilted(form) ? Step.WILTED : form == GROWN_FORM ? Step.RIPE
			: form % STAGE_FORMS == 0 ? Step.GREW : Step.WATERED;
	}

	/** Which of its plant's objects this is. */
	private static int formOf(int objectId)
	{
		return objectId < FIRST_PLANT ? NO_PLANT : (objectId - FIRST_PLANT) % PLANT_FORMS;
	}

	/** Whether a plant died, at any stage. */
	private static boolean isWilted(int form)
	{
		return form > GROWN_FORM || form % STAGE_FORMS == STAGE_FORMS - 1;
	}

	/** Something happened to a patch, which shows this object now. */
	void patch(Step step, int objectId, double x, double y, double amount)
	{
		double height = STAGE_HEIGHT * (1 + formOf(objectId) / STAGE_FORMS);
		switch (Checks.notNull(step, "step"))
		{
			case PLANTED:
				particles.burst(Particles.Kind.SOIL, x, y, 0, 10, amount);
				particles.burst(Particles.Kind.LEAF, x, y, 0, 3, amount);
				break;
			case WATERED:
				for (int i = 0; i < POUR_DROPS; i++)
				{
					// The water crosses the patch corner by corner, with the middle in between.
					double reach = i % 2 == 0 ? PATCH_CORNER : 0;
					double angle = (i + 1) * Math.PI / 4;
					double dropX = x + Math.cos(angle) * reach;
					double dropY = y + Math.sin(angle) * reach;
					after.accept(i * POUR_GAP, () ->
					{
						particles.burst(Particles.Kind.DROPLET, dropX, dropY, 4, 4, amount);
						particles.burst(Particles.Kind.GLINT, dropX, dropY, POUR_HEIGHT, 1, amount, WATER_BLUE);
						particles.single(Particles.Kind.RIPPLE, dropX, dropY, 0, WATER_BLUE, 46, 0.6);
					});
				}
				break;
			case GREW:
				particles.burst(Particles.Kind.LEAF, x, y, height, 6, amount);
				particles.burst(Particles.Kind.MOTE, x, y, height, 5, amount, SPROUT_GREEN);
				break;
			case RIPE:
				particles.burst(Particles.Kind.LEAF, x, y, height, 6, amount);
				particles.burst(Particles.Kind.GLINT, x, y, height, 10, amount, GUILD_GOLD);
				particles.single(Particles.Kind.GLOW, x, y, height, GUILD_GOLD, 80, 0.8);
				break;
			case PICKED:
				particles.burst(Particles.Kind.SOIL, x, y, 0, 8, amount);
				particles.burst(Particles.Kind.LEAF, x, y, FRUIT_HEIGHT, 6, amount);
				break;
			case WILTED:
				particles.burst(Particles.Kind.SMOKE, x, y, height / 2, 2, amount);
				particles.burst(Particles.Kind.DUST, x, y, height / 2, 4, amount);
				break;
			default:
				particles.burst(Particles.Kind.SOIL, x, y, 0, 8, amount);
				break;
		}
	}

	/** The sack passes one of its two bonuses: fruit hops out of it onto the ground around. */
	void sackBonus(int fruitId, double x, double y, int plane, double now, double amount)
	{
		for (int i = 0; i < HOP_COUNT; i++)
		{
			double angle = i * 2 * Math.PI / HOP_COUNT;
			double[] out = Spots.of(x + Math.cos(angle) * HOP_REACH, y + Math.sin(angle) * HOP_REACH, 0);
			flying.used(fruitId, "fruit", Leap.thrown(Spots.of(x, y, SACK_TOP), out, HOP_PEAK, HOP_SECONDS)
				.sized(HOP_SIZE, HOP_GROW_SECONDS, HOP_SHRINK_SECONDS, 0)
				.turning(Leap.turns(angle), Leap.turns(Math.PI)), HOP_SECONDS, now, plane);
		}
		particles.burst(Particles.Kind.GLINT, x, y, SACK_TOP, 20, amount, GUILD_GOLD);
		particles.single(Particles.Kind.GLOW, x, y, SACK_TOP, GUILD_GOLD, 130, 1);
		particles.single(Particles.Kind.RIPPLE, x, y, 0, GUILD_GOLD, 170, 1.1);
	}

	/** The rare part a rumour asked for hangs over the catch among feathers, then drops into your hand. */
	void partFound(int partId, String name, double x, double y, double[] hand, int plane, double now, double amount)
	{
		flying.used(partId, name, Flights.reveal(Spots.of(x, y, PART_HEIGHT), hand), Flights.REVEAL_SECONDS, now,
			plane);
		particles.single(Particles.Kind.GLOW, x, y, PART_HEIGHT * 2, QUETZAL_GREEN, 130, 1);
		celebrate(x, y, plane, now, amount);
	}

	/** A rumour's rare part turns up, or its loot sack arrives: feathers fly up, then sway down through gold light. */
	void celebrate(double x, double y, int plane, double now, double amount)
	{
		for (int i = 0; i < FEATHER_COLOURS.length; i++)
		{
			double heading = i * 2 * Math.PI / FEATHER_COLOURS.length;
			flying.used(FEATHER_COLOURS[i], "feather", Flights.feather(Spots.of(x, y, PART_HEIGHT), heading),
				Flights.FEATHER_SECONDS, now, plane);
		}
		particles.burst(Particles.Kind.MOTE, x, y, PART_HEIGHT, 12, amount, QUETZAL_GREEN);
		particles.burst(Particles.Kind.GLINT, x, y, PART_HEIGHT * 2, 12, amount, GUILD_GOLD);
		particles.single(Particles.Kind.RIPPLE, x, y, 0, QUETZAL_GREEN, 170, 1.1);
	}
}
