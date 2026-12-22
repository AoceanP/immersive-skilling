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
import com.immersiveskilling.kit.paint.Colours;
import com.immersiveskilling.kit.paint.HdPainter;
import com.immersiveskilling.kit.paint.Ramp;
import com.immersiveskilling.kit.paint.Shapes;
import com.immersiveskilling.kit.particles.Particle;
import com.immersiveskilling.kit.particles.Particles;
import java.awt.Graphics2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.util.Arrays;

/**
 * WHAT: The HD effects, ready to fire: forge sparks, rock shards, splinters, fire and steam, splashes, level-up rays,
 * gem glints, rune motes, XP orbs, coins, petals and feathers, fireflies, heat haze and shadow ink.
 * FUNCTION: Each one-off effect (forgeHit, rockHit, splash...) adds its particles at once, some a moment later.
 * Each ongoing source (campfire, bubbles, heatHaze...) takes a Rates the plugin keeps for that source and adds what's
 * due for the frame. Every number comes from the approved preview. The HD look adds the extra layers it showed
 * (smoke puffs, forks, foam, pollen...); the Low look keeps about half the main pieces.
 * WHY: Plugins call one line per moment instead of tuning particles themselves, so every plugin's effects match.
 * PRE: Client thread. Spots are local units (x, y across the ground, z height above it); headings are radians
 * across the ground, 0 along +x.
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: Not applicable.
 */
public final class HdRecipes
{
	/** Pure white. */
	public static final int WHITE_RGB = 0xFFFFFF;
	/** The colours a forge spark cools through. */
	public static final Ramp FORGE_RAMP = new Ramp(0xFFF6DA).then(0.22, 0xFFD06E).then(0.55, 0xFF8A2A)
		.then(1, 0xB8361A);
	/** The colours a spark off a pickaxe cools through. */
	public static final Ramp CHIP_SPARK_RAMP = new Ramp(0xFFFFFF).then(0.5, 0xFFE2A0).then(1, 0xFF9A40);
	/** The colours a spark from sizzling food cools through. */
	public static final Ramp SIZZLE_RAMP = new Ramp(0xFFFFF0).then(1, 0xFFD27A);
	/** The colours smoke passes through as it rises: dark at the fire, paler as it thins. */
	public static final Ramp SMOKE_RAMP = new Ramp(0x4e4a46).then(1, 0x9a968f);

	/** How far either side of its heading an aimed spark may fly, in radians. */
	static final double SPARK_HEADING_SPREAD = 0.9;
	/** The least speed across the ground of a spark thrown all round. */
	static final double SPARK_ROUND_LOW = 110;
	/** The most speed across the ground of a spark thrown all round. */
	static final double SPARK_ROUND_HIGH = 520;
	/** The least speed across the ground of an aimed spark. */
	static final double SPARK_AIMED_LOW = 120;
	/** The most speed across the ground of an aimed spark. */
	static final double SPARK_AIMED_HIGH = 300;
	/** The least upward speed of a forge spark. */
	static final double SPARK_UP_LOW = 120;
	/** The most upward speed of a forge spark. */
	static final double SPARK_UP_HIGH = 470;
	/** The gravity on a forge spark. */
	static final double SPARK_GRAVITY = 1100;
	/** The air drag on a forge spark. */
	static final double SPARK_DRAG = 0.7;
	/** The shortest life of a forge spark, in seconds. */
	static final double SPARK_LIFE_LOW = 0.45;
	/** The longest life of a forge spark, in seconds. */
	static final double SPARK_LIFE_HIGH = 1.0;
	/** The smallest forge spark. */
	static final double SPARK_SIZE_LOW = 1.6;
	/** The biggest forge spark. */
	static final double SPARK_SIZE_HIGH = 2.6;
	/** How many times a forge spark bounces. */
	static final int SPARK_BOUNCES = 1;
	/** The share of its upward speed a forge spark keeps when it bounces. */
	static final double SPARK_BOUNCE_KEEP = 0.3;
	/** The share of its speed across the ground a forge spark keeps when it lands. */
	static final double SPARK_SKID_KEEP = 0.5;
	/** The chance a forge spark forks, in the HD look. */
	static final double SPARK_FORK_CHANCE = 0.2;
	/** The chance a forge spark crackles, in the HD look. */
	static final double SPARK_CRACKLE_CHANCE = 0.2;
	/** How far either side of its spot an ember starts, along x. */
	static final double EMBER_SPREAD_X = 10;
	/** How far either side of its spot an ember starts, along y. */
	static final double EMBER_SPREAD_Y = 6;
	/** The most speed across the ground of an ember, either way. */
	static final double EMBER_DRIFT = 25;
	/** The least upward speed of an ember. */
	static final double EMBER_UP_LOW = 50;
	/** The most upward speed of an ember. */
	static final double EMBER_UP_HIGH = 110;
	/** The gravity on an ember (below 0, so it floats up). */
	static final double EMBER_GRAVITY = -12;
	/** The air drag on an ember. */
	static final double EMBER_DRAG = 0.4;
	/** The shortest life of an ember, in seconds. */
	static final double EMBER_LIFE_LOW = 1.4;
	/** The longest life of an ember, in seconds. */
	static final double EMBER_LIFE_HIGH = 2.4;
	/** The size of an ember. */
	static final double EMBER_SIZE = 1.4;
	/** The colour of an ember. */
	static final int EMBER_RGB = 0xFF9A3A;
	/** The slowest an ember flickers, in radians per second. */
	static final double EMBER_FLICKER_LOW = 14;
	/** The fastest an ember flickers, in radians per second. */
	static final double EMBER_FLICKER_HIGH = 24;
	/** How many spots of its path an ember remembers for its trail. */
	static final int EMBER_PATH_SPOTS = 9;

	/** The life of the flash where a hammer hits, in seconds. */
	static final double FORGE_FLASH_LIFE = 0.14;
	/** The size of the flash where a hammer hits. */
	static final double FORGE_FLASH_SIZE = 26;
	/** The colour of the flash where a hammer hits. */
	static final int FORGE_FLASH_RGB = 0xFFF2C8;
	/** How far above the hit the glint sits. */
	static final double FORGE_GLINT_LIFT = 2;
	/** The life of the glint where a hammer hits, in seconds. */
	static final double FORGE_GLINT_LIFE = 0.2;
	/** The size of the glint where a hammer hits. */
	static final double FORGE_GLINT_SIZE = 16;
	/** The colour of the glint where a hammer hits. */
	static final int FORGE_GLINT_RGB = 0xFFF6E0;
	/** How fast the glint where a hammer hits turns, in radians per second. */
	static final double FORGE_GLINT_SPIN = 1.5;
	/** How far below the hit its ring lies, on the face of the bar. */
	static final double FORGE_RING_DROP = 0.5;
	/** The radius the ring where a hammer hits starts at. */
	static final double FORGE_RING_START = 6;
	/** The radius the ring where a hammer hits grows to. */
	static final double FORGE_RING_END = 46;
	/** The life of the ring where a hammer hits, in seconds. */
	static final double FORGE_RING_LIFE = 0.3;
	/** How strong the ring where a hammer hits is. */
	static final double FORGE_RING_ALPHA = 0.7;
	/** How thick the ring where a hammer hits is, in pixels. */
	static final double FORGE_RING_LINE = 1.2;
	/** The colour of the ring where a hammer hits. */
	static final int FORGE_RING_RGB = 0xFFE0A0;
	/** How many sparks a hammer hit throws (the Low look throws half). */
	static final int FORGE_SPARKS = 30;
	/** How many embers a hammer hit lifts. */
	static final int FORGE_EMBERS = 5;
	/** How many wisps of smoke rise from a hammer hit, in the HD look. */
	static final int FORGE_SMOKE_PUFFS = 2;
	/** How far either side of the hit a wisp starts, along x. */
	static final double FORGE_SMOKE_SPREAD_X = 14;
	/** How far either side of the hit a wisp starts, along y. */
	static final double FORGE_SMOKE_SPREAD_Y = 3;
	/** The least upward speed of a wisp. */
	static final double FORGE_SMOKE_UP_LOW = 30;
	/** The most upward speed of a wisp. */
	static final double FORGE_SMOKE_UP_HIGH = 45;
	/** The air drag on a wisp. */
	static final double FORGE_SMOKE_DRAG = 0.3;
	/** The shortest life of a wisp, in seconds. */
	static final double FORGE_SMOKE_LIFE_LOW = 1.2;
	/** The longest life of a wisp, in seconds. */
	static final double FORGE_SMOKE_LIFE_HIGH = 1.6;
	/** The radius a wisp starts at. */
	static final double FORGE_SMOKE_START = 4;
	/** The radius a wisp grows to. */
	static final double FORGE_SMOKE_END = 16;
	/** How strong a wisp is. */
	static final double FORGE_SMOKE_ALPHA = 0.12;
	/** How much of its life a slow puff takes to fade in. */
	static final double SLOW_FADE_IN = 0.2;
	/** Where in its life a wisp starts to fade out. */
	static final double FORGE_SMOKE_FADE_OUT_FROM = 0.4;
	/** The wind on a wisp, in local units per second squared along x. */
	static final double FORGE_SMOKE_WIND = 4;

	/** The life of the flash where a pickaxe hits, in seconds. */
	static final double ROCK_FLASH_LIFE = 0.1;
	/** The size of the flash where a pickaxe hits. */
	static final double ROCK_FLASH_SIZE = 14;
	/** The colour of the flash where a pickaxe hits. */
	static final int ROCK_FLASH_RGB = 0xFFF4E2;
	/** The life of the cracks where a pickaxe hits, in seconds. */
	static final double ROCK_CRACK_LIFE = 0.32;
	/** How many cracks a pickaxe hit shows in the HD look. */
	static final int ROCK_CRACKS_DETAILED = 4;
	/** How many cracks a pickaxe hit shows in the Low look. */
	static final int ROCK_CRACKS_LOW = 2;
	/** How many sparks a pickaxe hit throws. */
	static final int ROCK_SPARKS = 5;
	/** The most sideways speed of a pickaxe spark, either way. */
	static final double ROCK_SPARK_SIDEWAYS = 160;
	/** The least speed of a pickaxe spark out from the rock. */
	static final double ROCK_SPARK_OUT_LOW = 60;
	/** The most speed of a pickaxe spark out from the rock. */
	static final double ROCK_SPARK_OUT_HIGH = 260;
	/** The least upward speed of a pickaxe spark. */
	static final double ROCK_SPARK_UP_LOW = 80;
	/** The most upward speed of a pickaxe spark. */
	static final double ROCK_SPARK_UP_HIGH = 260;
	/** The gravity on a pickaxe spark. */
	static final double ROCK_SPARK_GRAVITY = 900;
	/** The air drag on a pickaxe spark. */
	static final double ROCK_SPARK_DRAG = 1.2;
	/** The shortest life of a pickaxe spark, in seconds. */
	static final double ROCK_SPARK_LIFE_LOW = 0.18;
	/** The longest life of a pickaxe spark, in seconds. */
	static final double ROCK_SPARK_LIFE_HIGH = 0.32;
	/** The size of a pickaxe spark. */
	static final double ROCK_SPARK_SIZE = 1.3;
	/** How thick a pickaxe spark's trail is, in pixels at a scale of 1. */
	static final double ROCK_SPARK_LINE = 1.1;
	/** How many shards a pickaxe hit breaks off. */
	static final int ROCK_SHARDS = 12;
	/** How many of those shards are ore. */
	static final int ROCK_ORE_SHARDS = 2;
	/** How far either side of its heading a shard may fly, in radians. */
	static final double ROCK_SHARD_SPREAD = 1.15;
	/** How far either side of the hit a shard starts, along x. */
	static final double ROCK_SHARD_JITTER_X = 6;
	/** How far either side of the hit a shard starts, along y. */
	static final double ROCK_SHARD_JITTER_Y = 3;
	/** How far above or below the hit a shard starts. */
	static final double ROCK_SHARD_JITTER_Z = 8;
	/** The least speed across the ground of a shard. */
	static final double ROCK_SHARD_SPEED_LOW = 110;
	/** The most speed across the ground of a shard. */
	static final double ROCK_SHARD_SPEED_HIGH = 300;
	/** The least upward speed of a shard. */
	static final double ROCK_SHARD_UP_LOW = 200;
	/** The most upward speed of a shard. */
	static final double ROCK_SHARD_UP_HIGH = 420;
	/** The gravity on falling rock: shards, grit and nuggets. */
	static final double ROCK_GRAVITY = 1300;
	/** The air drag on a shard. */
	static final double ROCK_SHARD_DRAG = 0.3;
	/** The shortest life of a shard, in seconds. */
	static final double ROCK_SHARD_LIFE_LOW = 1.6;
	/** The longest life of a shard, in seconds. */
	static final double ROCK_SHARD_LIFE_HIGH = 2.3;
	/** The smallest shard, in local units. */
	static final double ROCK_SHARD_SIZE_LOW = 4.5;
	/** The biggest shard, in local units. */
	static final double ROCK_SHARD_SIZE_HIGH = 9;
	/** The colour of a rock shard's face. */
	static final int ROCK_FACE_RGB = 0x8c8279;
	/** The colour of a rock shard's back. */
	static final int ROCK_BACK_RGB = 0x564e47;
	/** How dark an ore piece's face is, as a share of the ore colour given. */
	static final double ORE_CHIP_SHADE = 0.9;
	/** How dark the back of an ore piece is, as a share of its face. */
	static final double ORE_BACK_SHADE = 0.63;
	/** The fastest a shard turns, either way, in radians per second. */
	static final double ROCK_SHARD_SPIN = 14;
	/** The slowest a shard flips, in radians per second. */
	static final double ROCK_SHARD_FLIP_LOW = 8;
	/** The fastest a shard flips, in radians per second. */
	static final double ROCK_SHARD_FLIP_HIGH = 18;
	/** How many times a shard bounces. */
	static final int ROCK_SHARD_BOUNCES = 2;
	/** The share of its upward speed a shard keeps when it bounces. */
	static final double ROCK_SHARD_BOUNCE_KEEP = 0.32;
	/** The share of its speed across the ground a shard keeps when it lands. */
	static final double ROCK_SHARD_SKID_KEEP = 0.55;
	/** The radius of a shard's shadow. */
	static final double ROCK_SHARD_SHADOW = 7;
	/** How many grains of grit a pickaxe hit spills. */
	static final int ROCK_GRIT = 22;
	/** How far either side of its heading grit may fly, in radians. */
	static final double ROCK_GRIT_SPREAD = 1.3;
	/** The least speed across the ground of grit. */
	static final double ROCK_GRIT_SPEED_LOW = 80;
	/** The most speed across the ground of grit. */
	static final double ROCK_GRIT_SPEED_HIGH = 260;
	/** The least upward speed of grit. */
	static final double ROCK_GRIT_UP_LOW = 100;
	/** The most upward speed of grit. */
	static final double ROCK_GRIT_UP_HIGH = 300;
	/** The life of grit, in seconds (it ends when it lands). */
	static final double ROCK_GRIT_LIFE = 1;
	/** The smallest grain of grit. */
	static final double ROCK_GRIT_SIZE_LOW = 1;
	/** The biggest grain of grit. */
	static final double ROCK_GRIT_SIZE_HIGH = 1.6;
	/** The darkest colour of grit. */
	static final int GRIT_DARK_RGB = 0x4a433c;
	/** The middle colour of grit. */
	static final int GRIT_MIDDLE_RGB = 0x6a625a;
	/** The lightest colour of grit. */
	static final int GRIT_LIGHT_RGB = 0x857b70;
	/** How many puffs of dust a pickaxe hit raises. */
	static final int ROCK_DUST_PUFFS = 7;
	/** How far either side of its heading a dust puff may drift, in radians. */
	static final double ROCK_DUST_SPREAD = 1.4;
	/** How far either side of the hit a dust puff starts, along x. */
	static final double ROCK_DUST_JITTER_X = 10;
	/** How far either side of the hit a dust puff starts, along y. */
	static final double ROCK_DUST_JITTER_Y = 4;
	/** The lowest a dust puff starts, above the ground. */
	static final double ROCK_DUST_LOWEST = 10;
	/** The highest a dust puff starts, above the ground. */
	static final double ROCK_DUST_HIGHEST = 40;
	/** The least speed across the ground of a dust puff. */
	static final double ROCK_DUST_SPEED_LOW = 30;
	/** The most speed across the ground of a dust puff. */
	static final double ROCK_DUST_SPEED_HIGH = 90;
	/** The least upward speed of a dust puff. */
	static final double ROCK_DUST_UP_LOW = 15;
	/** The most upward speed of a dust puff. */
	static final double ROCK_DUST_UP_HIGH = 55;
	/** The air drag on a dust puff. */
	static final double ROCK_DUST_DRAG = 1.4;
	/** The gravity on a dust puff (below 0, so it floats up). */
	static final double ROCK_DUST_GRAVITY = -8;
	/** The shortest life of a dust puff, in seconds. */
	static final double ROCK_DUST_LIFE_LOW = 0.9;
	/** The longest life of a dust puff, in seconds. */
	static final double ROCK_DUST_LIFE_HIGH = 1.5;
	/** The radius a dust puff starts at. */
	static final double ROCK_DUST_START = 8;
	/** The least radius a dust puff grows to. */
	static final double ROCK_DUST_END_LOW = 36;
	/** The most radius a dust puff grows to. */
	static final double ROCK_DUST_END_HIGH = 58;
	/** How strong a dust puff is. */
	static final double ROCK_DUST_ALPHA = 0.2;
	/** The colour of a dust puff. */
	static final int ROCK_DUST_RGB = 0x9c8b72;
	/** How much of its life a quick puff takes to fade in. */
	static final double QUICK_FADE_IN = 0.1;
	/** Where in its life a dust puff starts to fade out. */
	static final double ROCK_DUST_FADE_OUT_FROM = 0.35;
	/** How much a dust puff's lit top leans toward white. */
	static final double ROCK_DUST_SHINE = 0.12;
	/** How far back from the hit, toward the rock, the ring sits. */
	static final double ROCK_RING_BACK = 6;
	/** The radius the ring round a rock starts at. */
	static final double ROCK_RING_START = 24;
	/** The radius the ring round a rock grows to. */
	static final double ROCK_RING_END = 150;
	/** The life of the ring round a rock, in seconds. */
	static final double ROCK_RING_LIFE = 0.6;
	/** How strong the ring round a rock is. */
	static final double ROCK_RING_ALPHA = 0.55;
	/** The colour of the ring round a rock. */
	static final int ROCK_RING_RGB = 0xDCCBA6;
	/** How long after the hit the wave of dust rolls out, in seconds. */
	static final double ROCK_WAVE_DELAY = 0.05;
	/** How many puffs make the wave of dust, in the HD look. */
	static final int ROCK_WAVE_PUFFS = 10;
	/** How far out from the ring's middle the wave starts. */
	static final double ROCK_WAVE_RADIUS = 34;
	/** The least speed of a puff in the wave. */
	static final double ROCK_WAVE_SPEED_LOW = 90;
	/** The most speed of a puff in the wave. */
	static final double ROCK_WAVE_SPEED_HIGH = 140;
	/** The upward speed of a puff in the wave. */
	static final double ROCK_WAVE_UP = 6;
	/** How high a puff in the wave starts. */
	static final double ROCK_WAVE_HEIGHT = 4;
	/** The air drag on a puff in the wave. */
	static final double ROCK_WAVE_DRAG = 1.6;
	/** The life of a puff in the wave, in seconds. */
	static final double ROCK_WAVE_LIFE = 0.9;
	/** The radius a puff in the wave starts at. */
	static final double ROCK_WAVE_START = 8;
	/** The radius a puff in the wave grows to. */
	static final double ROCK_WAVE_END = 26;
	/** How strong a puff in the wave is. */
	static final double ROCK_WAVE_ALPHA = 0.16;
	/** The colour of a puff in the wave. */
	static final int ROCK_WAVE_RGB = 0xB8A684;
	/** Where in its life a quick puff starts to fade out. */
	static final double QUICK_FADE_OUT_FROM = 0.3;
	/** How far either side of the hit a crack wanders as it grows, in radians per piece. */
	static final double CRACK_BEND = 0.7;
	/** How many pieces each crack has. */
	static final int CRACK_PIECES = 4;
	/** The shortest piece of a crack, in pixels at a scale of 1. */
	static final double CRACK_PIECE_LOW = 2.5;
	/** The longest piece of a crack, in pixels at a scale of 1. */
	static final double CRACK_PIECE_HIGH = 5.5;
	/** The chance a shard has three corners rather than four. */
	static final double SHARD_TRIANGLE_CHANCE = 0.5;
	/** The corners of a three-cornered shard. */
	static final int SHARD_FEWEST_CORNERS = 3;
	/** The corners of a four-cornered shard. */
	static final int SHARD_MOST_CORNERS = 4;

	/** How high above the hit a nugget starts. */
	static final double NUGGET_LIFT = 6;
	/** The most sideways speed of a nugget, either way. */
	static final double NUGGET_SIDEWAYS = 60;
	/** The least speed of a nugget out from the rock. */
	static final double NUGGET_OUT_LOW = 110;
	/** The most speed of a nugget out from the rock. */
	static final double NUGGET_OUT_HIGH = 150;
	/** The upward speed of a nugget. */
	static final double NUGGET_UP = 430;
	/** The gravity on a nugget. */
	static final double NUGGET_GRAVITY = 1250;
	/** The air drag on a nugget. */
	static final double NUGGET_DRAG = 0.2;
	/** The life of a nugget, in seconds. */
	static final double NUGGET_LIFE = 2.4;
	/** The size of a nugget, in local units. */
	static final double NUGGET_SIZE = 8;
	/** The fastest a nugget turns, either way, in radians per second. */
	static final double NUGGET_SPIN = 8;
	/** The slowest a nugget flips, in radians per second. */
	static final double NUGGET_FLIP_LOW = 6;
	/** The fastest a nugget flips, in radians per second. */
	static final double NUGGET_FLIP_HIGH = 10;
	/** How many times a nugget bounces. */
	static final int NUGGET_BOUNCES = 2;
	/** The share of its upward speed a nugget keeps when it bounces. */
	static final double NUGGET_BOUNCE_KEEP = 0.35;
	/** The share of its speed across the ground a nugget or splinter keeps when it lands. */
	static final double HALF_SKID_KEEP = 0.5;
	/** The radius of a nugget's shadow. */
	static final double NUGGET_SHADOW = 9;

	/** How far out from the cut the puff of sawdust starts. */
	static final double WOOD_PUFF_OUT = 4;
	/** How fast the puff of sawdust leaves the cut. */
	static final double WOOD_PUFF_SPEED = 40;
	/** The upward speed of the puff of sawdust. */
	static final double WOOD_PUFF_UP = 20;
	/** The air drag on the puff of sawdust. */
	static final double WOOD_PUFF_DRAG = 1.5;
	/** The life of the puff of sawdust, in seconds. */
	static final double WOOD_PUFF_LIFE = 0.7;
	/** The radius the puff of sawdust starts at. */
	static final double WOOD_PUFF_START = 6;
	/** The radius the puff of sawdust grows to. */
	static final double WOOD_PUFF_END = 26;
	/** How strong the puff of sawdust is. */
	static final double WOOD_PUFF_ALPHA = 0.22;
	/** The colour of sawdust in the air. */
	static final int SAWDUST_RGB = 0xD8C29A;
	/** How much of its life the puff of sawdust takes to fade in. */
	static final double WOOD_PUFF_FADE_IN = 0.08;
	/** How many chips an axe swing knocks off. */
	static final int WOOD_CHIPS = 12;
	/** How far either side of its heading a chip may fly, in radians. */
	static final double WOOD_CHIP_SPREAD = 1.2;
	/** The least speed across the ground of a chip. */
	static final double WOOD_CHIP_SPEED_LOW = 90;
	/** The most speed across the ground of a chip. */
	static final double WOOD_CHIP_SPEED_HIGH = 260;
	/** The chance a chip is a thin splinter. */
	static final double SPLINTER_CHANCE = 0.4;
	/** The shortest splinter, in local units. */
	static final double SPLINTER_LENGTH_LOW = 15;
	/** The longest splinter, in local units. */
	static final double SPLINTER_LENGTH_HIGH = 24;
	/** The narrowest splinter, in local units. */
	static final double SPLINTER_WIDTH_LOW = 2.5;
	/** The widest splinter, in local units. */
	static final double SPLINTER_WIDTH_HIGH = 3.5;
	/** The shortest chip, in local units. */
	static final double WOOD_CHIP_LENGTH_LOW = 10;
	/** The longest chip, in local units. */
	static final double WOOD_CHIP_LENGTH_HIGH = 17;
	/** The narrowest chip, in local units. */
	static final double WOOD_CHIP_WIDTH_LOW = 4;
	/** The widest chip, in local units. */
	static final double WOOD_CHIP_WIDTH_HIGH = 6;
	/** How far either side of the cut a chip starts, along x. */
	static final double WOOD_CHIP_JITTER_X = 5;
	/** How far above or below the cut a chip starts. */
	static final double WOOD_CHIP_JITTER_Z = 6;
	/** The least upward speed of a chip. */
	static final double WOOD_CHIP_UP_LOW = 170;
	/** The most upward speed of a chip. */
	static final double WOOD_CHIP_UP_HIGH = 360;
	/** The gravity on falling wood. */
	static final double WOOD_GRAVITY = 1100;
	/** The air drag on a chip. */
	static final double WOOD_CHIP_DRAG = 0.6;
	/** The shortest life of a chip or bark flake, in seconds. */
	static final double WOOD_CHIP_LIFE_LOW = 1.6;
	/** The longest life of a chip or bark flake, in seconds. */
	static final double WOOD_CHIP_LIFE_HIGH = 2.2;
	/** The chance a chip (not a splinter) has bark along one side. */
	static final double BARK_CHANCE = 0.6;
	/** The colour of fresh-cut wood. */
	static final int WOOD_FACE_RGB = 0xE4C795;
	/** The colour of a chip's bark side. */
	static final int WOOD_BACK_RGB = 0x6c4a2a;
	/** The fastest a chip turns, either way, in radians per second. */
	static final double WOOD_CHIP_SPIN = 18;
	/** The slowest a chip flips, in radians per second. */
	static final double WOOD_CHIP_FLIP_LOW = 10;
	/** The fastest a chip flips, in radians per second. */
	static final double WOOD_CHIP_FLIP_HIGH = 22;
	/** How many times a chip bounces. */
	static final int WOOD_CHIP_BOUNCES = 2;
	/** The share of its upward speed a chip keeps when it bounces. */
	static final double WOOD_CHIP_BOUNCE_KEEP = 0.25;
	/** The radius of a chip's shadow. */
	static final double WOOD_CHIP_SHADOW = 6;
	/** How many flakes of bark an axe swing knocks off. */
	static final int BARK_FLAKES = 4;
	/** How far either side of its heading a bark flake may fly, in radians. */
	static final double BARK_SPREAD = 1.3;
	/** The least speed across the ground of a bark flake. */
	static final double BARK_SPEED_LOW = 80;
	/** The most speed across the ground of a bark flake. */
	static final double BARK_SPEED_HIGH = 200;
	/** The least upward speed of a bark flake. */
	static final double BARK_UP_LOW = 150;
	/** The most upward speed of a bark flake. */
	static final double BARK_UP_HIGH = 300;
	/** The air drag on a bark flake. */
	static final double BARK_DRAG = 0.8;
	/** The smallest bark flake, in local units. */
	static final double BARK_SIZE_LOW = 2.5;
	/** The biggest bark flake, in local units. */
	static final double BARK_SIZE_HIGH = 4;
	/** The colour of a bark flake's face. */
	static final int BARK_FACE_RGB = 0x5a3d22;
	/** The colour of a bark flake's back. */
	static final int BARK_BACK_RGB = 0x3f2a17;
	/** The fastest a bark flake turns, either way, in radians per second. */
	static final double BARK_SPIN = 12;
	/** The slowest a bark flake flips, in radians per second. */
	static final double BARK_FLIP_LOW = 8;
	/** The fastest a bark flake flips, in radians per second. */
	static final double BARK_FLIP_HIGH = 16;
	/** How many times a bark flake bounces. */
	static final int BARK_BOUNCES = 1;
	/** The share of its upward speed a bark flake keeps when it bounces. */
	static final double BARK_BOUNCE_KEEP = 0.2;
	/** The radius of a bark flake's shadow. */
	static final double BARK_SHADOW = 4;
	/** How many motes of sawdust an axe swing scatters. */
	static final int SAWDUST_MOTES = 18;
	/** How far either side of its heading sawdust may drift, in radians. */
	static final double SAWDUST_SPREAD = 1.5;
	/** The least speed across the ground of sawdust. */
	static final double SAWDUST_SPEED_LOW = 30;
	/** The most speed across the ground of sawdust. */
	static final double SAWDUST_SPEED_HIGH = 120;
	/** The least upward speed of sawdust. */
	static final double SAWDUST_UP_LOW = 60;
	/** The most upward speed of sawdust. */
	static final double SAWDUST_UP_HIGH = 200;
	/** The gravity on sawdust. */
	static final double SAWDUST_GRAVITY = 150;
	/** The air drag on sawdust. */
	static final double SAWDUST_DRAG = 2.6;
	/** The shortest life of sawdust, in seconds. */
	static final double SAWDUST_LIFE_LOW = 1.3;
	/** The longest life of sawdust, in seconds. */
	static final double SAWDUST_LIFE_HIGH = 2.3;
	/** The smallest mote of dust. */
	static final double DUST_SIZE_LOW = 1;
	/** The biggest mote of dust. */
	static final double DUST_SIZE_HIGH = 1.6;
	/** The middle colour of sawdust. */
	static final int SAWDUST_MIDDLE_RGB = 0xE6D0A2;
	/** The darkest colour of sawdust. */
	static final int SAWDUST_DARK_RGB = 0xD4B886;
	/** The lightest colour of sawdust. */
	static final int SAWDUST_LIGHT_RGB = 0xF0E0B8;
	/** The slowest sawdust sways, in radians per second. */
	static final double SAWDUST_SWAY_RATE_LOW = 2;
	/** The fastest sawdust sways, in radians per second. */
	static final double SAWDUST_SWAY_RATE_HIGH = 4;
	/** The least sawdust sways, in local units per second. */
	static final double SAWDUST_SWAY_LOW = 10;
	/** The most sawdust sways, in local units per second. */
	static final double SAWDUST_SWAY_HIGH = 25;

	/** How many leaves fall at a time (the Low look drops one). */
	static final int LEAF_COUNT = 2;
	/** How far either side of the tree a leaf starts, along x. */
	static final double LEAF_SPREAD_X = 70;
	/** How far either side of the tree a leaf starts, along y. */
	static final double LEAF_SPREAD_Y = 50;
	/** How far above or below the canopy height given a leaf starts. */
	static final double LEAF_SPREAD_Z = 40;
	/** The downward speed a leaf starts with. */
	static final double LEAF_FALL = -30;
	/** The gravity on a falling leaf. */
	static final double LEAF_GRAVITY = 120;
	/** The air drag on a leaf. */
	static final double LEAF_DRAG = 2.4;
	/** The shortest life of a falling leaf, in seconds. */
	static final double LEAF_LIFE_LOW = 4;
	/** The longest life of a falling leaf, in seconds. */
	static final double LEAF_LIFE_HIGH = 5;
	/** The smallest falling leaf, as its half-length in local units. */
	static final double LEAF_SIZE_LOW = 9;
	/** The biggest falling leaf, as its half-length in local units. */
	static final double LEAF_SIZE_HIGH = 12;
	/** The middle green of a falling leaf. */
	static final int LEAF_MIDDLE_RGB = 0x6a9030;
	/** The lightest green of a falling leaf. */
	static final int LEAF_LIGHT_RGB = 0x86a83a;
	/** The darkest green of a falling leaf. */
	static final int LEAF_DARK_RGB = 0x5c8028;
	/** The slowest a falling leaf flips, in radians per second. */
	static final double LEAF_FLIP_LOW = 1.5;
	/** The fastest a falling leaf flips, in radians per second. */
	static final double LEAF_FLIP_HIGH = 3;
	/** The fastest a falling leaf turns, either way, in radians per second. */
	static final double LEAF_SPIN = 0.6;
	/** The slowest a falling leaf sways, in radians per second. */
	static final double LEAF_SWAY_RATE_LOW = 1.8;
	/** The fastest a falling leaf sways, in radians per second. */
	static final double LEAF_SWAY_RATE_HIGH = 2.6;
	/** The least a falling leaf sways, in local units per second. */
	static final double LEAF_SWAY_LOW = 50;
	/** The most a falling leaf sways, in local units per second. */
	static final double LEAF_SWAY_HIGH = 80;
	/** The radius of a falling leaf's shadow. */
	static final double LEAF_SHADOW = 9;
	/** How dark a falling leaf's shadow is. */
	static final double LEAF_SHADOW_ALPHA = 0.22;

	/** Which of a campfire's streams makes its flames. */
	static final int FLAME_STREAM = 0;
	/** Which stream makes smoke. */
	static final int SMOKE_STREAM = 1;
	/** Which stream makes embers. */
	static final int EMBER_STREAM = 2;
	/** Which stream makes ash. */
	static final int ASH_STREAM = 3;
	/** How many flames a campfire makes a second in the HD look. */
	static final double CAMPFIRE_FLAMES_DETAILED = 46;
	/** How many flames a campfire makes a second in the Low look. */
	static final double CAMPFIRE_FLAMES_LOW = 22;
	/** How far out from the middle of the fire a flame may start. */
	static final double CAMPFIRE_FLAME_REACH = 20;
	/** The lowest a flame starts, above the fire. */
	static final double CAMPFIRE_FLAME_LOWEST = 6;
	/** The highest a flame starts, above the fire. */
	static final double CAMPFIRE_FLAME_HIGHEST = 14;
	/** The most speed across the ground of a flame, either way. */
	static final double FLAME_DRIFT = 10;
	/** The least upward speed of a campfire flame. */
	static final double CAMPFIRE_FLAME_UP_LOW = 60;
	/** The most upward speed of a campfire flame. */
	static final double CAMPFIRE_FLAME_UP_HIGH = 130;
	/** The gravity on a campfire flame (below 0, so it speeds up as it rises). */
	static final double CAMPFIRE_FLAME_GRAVITY = -80;
	/** The shortest life of a campfire flame, in seconds. */
	static final double CAMPFIRE_FLAME_LIFE_LOW = 0.4;
	/** The longest life of a campfire flame, in seconds. */
	static final double CAMPFIRE_FLAME_LIFE_HIGH = 0.75;
	/** The smallest campfire flame at birth, in local units. */
	static final double CAMPFIRE_FLAME_SIZE_LOW = 10;
	/** The biggest campfire flame at birth, in local units. */
	static final double CAMPFIRE_FLAME_SIZE_HIGH = 16;
	/** How many puffs of smoke a campfire makes a second in the HD look. */
	static final double CAMPFIRE_SMOKE_DETAILED = 5;
	/** How many puffs of smoke a campfire makes a second in the Low look. */
	static final double CAMPFIRE_SMOKE_LOW = 2.5;
	/** How far either side of the fire a puff of smoke starts. */
	static final double CAMPFIRE_SMOKE_SPREAD = 8;
	/** The lowest a puff of smoke starts, above the fire. */
	static final double CAMPFIRE_SMOKE_LOWEST = 50;
	/** The highest a puff of smoke starts, above the fire. */
	static final double CAMPFIRE_SMOKE_HIGHEST = 70;
	/** The most speed along x of a puff of smoke, either way. */
	static final double CAMPFIRE_SMOKE_DRIFT_X = 8;
	/** The most speed along y of a puff of smoke, either way. */
	static final double CAMPFIRE_SMOKE_DRIFT_Y = 6;
	/** The least upward speed of a puff of smoke. */
	static final double CAMPFIRE_SMOKE_UP_LOW = 45;
	/** The most upward speed of a puff of smoke. */
	static final double CAMPFIRE_SMOKE_UP_HIGH = 70;
	/** The air drag on a campfire's smoke. */
	static final double CAMPFIRE_SMOKE_DRAG = 0.22;
	/** The gravity on a campfire's smoke (below 0, so it floats up). */
	static final double CAMPFIRE_SMOKE_GRAVITY = -6;
	/** The wind on a campfire's smoke. */
	static final double CAMPFIRE_SMOKE_WIND = 9;
	/** How hard a campfire's smoke wobbles. */
	static final double CAMPFIRE_SMOKE_WOBBLE = 10;
	/** The shortest life of a campfire's smoke, in seconds. */
	static final double CAMPFIRE_SMOKE_LIFE_LOW = 3;
	/** The longest life of a campfire's smoke, in seconds. */
	static final double CAMPFIRE_SMOKE_LIFE_HIGH = 4.2;
	/** The radius a campfire's smoke starts at. */
	static final double CAMPFIRE_SMOKE_START = 10;
	/** The least radius a campfire's smoke grows to. */
	static final double CAMPFIRE_SMOKE_END_LOW = 60;
	/** The most radius a campfire's smoke grows to. */
	static final double CAMPFIRE_SMOKE_END_HIGH = 85;
	/** How strong a campfire's smoke is. */
	static final double CAMPFIRE_SMOKE_ALPHA = 0.38;
	/** Where in its life slow smoke starts to fade out. */
	static final double SLOW_FADE_OUT_FROM = 0.45;
	/** How much a campfire's smoke's lit top leans toward white. */
	static final double CAMPFIRE_SMOKE_SHINE = 0.18;
	/** How many embers a campfire lifts a second in the HD look. */
	static final double CAMPFIRE_EMBERS_DETAILED = 1.8;
	/** How many embers a campfire lifts a second in the Low look. */
	static final double CAMPFIRE_EMBERS_LOW = 0.7;
	/** How far either side of the fire an ember starts. */
	static final double CAMPFIRE_EMBER_SPREAD = 12;
	/** How high above the fire an ember starts. */
	static final double CAMPFIRE_EMBER_LIFT = 20;
	/** The most speed across the ground of a campfire's ember, either way. */
	static final double CAMPFIRE_EMBER_DRIFT = 20;
	/** The least upward speed of a campfire's ember. */
	static final double CAMPFIRE_EMBER_UP_LOW = 120;
	/** The most upward speed of a campfire's ember. */
	static final double CAMPFIRE_EMBER_UP_HIGH = 200;
	/** The gravity on a campfire's ember. */
	static final double CAMPFIRE_EMBER_GRAVITY = 20;
	/** The air drag on a campfire's ember. */
	static final double CAMPFIRE_EMBER_DRAG = 0.5;
	/** The shortest life of a campfire's ember, in seconds. */
	static final double CAMPFIRE_EMBER_LIFE_LOW = 1;
	/** The longest life of a campfire's ember, in seconds. */
	static final double CAMPFIRE_EMBER_LIFE_HIGH = 1.8;
	/** The size of a campfire's ember. */
	static final double CAMPFIRE_EMBER_SIZE = 1.3;
	/** The colour of a campfire's ember. */
	static final int CAMPFIRE_EMBER_RGB = 0xFFA040;
	/** How many spots of its path a campfire's ember remembers. */
	static final int CAMPFIRE_EMBER_SPOTS = 10;
	/** How many flakes of ash a campfire lifts a second, in the HD look. */
	static final double CAMPFIRE_ASH = 2.5;
	/** How far either side of the fire ash starts. */
	static final double CAMPFIRE_ASH_SPREAD = 14;
	/** How high above the fire ash starts. */
	static final double CAMPFIRE_ASH_LIFT = 50;
	/** The least upward speed of ash. */
	static final double CAMPFIRE_ASH_UP_LOW = 50;
	/** The most upward speed of ash. */
	static final double CAMPFIRE_ASH_UP_HIGH = 80;
	/** The gravity on ash (below 0, so it floats up). */
	static final double CAMPFIRE_ASH_GRAVITY = -10;
	/** The air drag on ash. */
	static final double CAMPFIRE_ASH_DRAG = 0.8;
	/** The shortest life of ash, in seconds. */
	static final double CAMPFIRE_ASH_LIFE_LOW = 2;
	/** The longest life of ash, in seconds. */
	static final double CAMPFIRE_ASH_LIFE_HIGH = 3;
	/** The smallest flake of ash. */
	static final double CAMPFIRE_ASH_SIZE_LOW = 0.9;
	/** The biggest flake of ash. */
	static final double CAMPFIRE_ASH_SIZE_HIGH = 1.3;
	/** The middle grey of ash. */
	static final int ASH_MIDDLE_RGB = 0x8a8680;
	/** The darkest grey of ash. */
	static final int ASH_DARK_RGB = 0x6e6a66;
	/** The lightest grey of ash. */
	static final int ASH_LIGHT_RGB = 0xb0aaa2;
	/** The slowest ash sways, in radians per second. */
	static final double ASH_SWAY_RATE_LOW = 2;
	/** The fastest ash sways, in radians per second. */
	static final double ASH_SWAY_RATE_HIGH = 3;
	/** The least ash sways, in local units per second. */
	static final double ASH_SWAY_LOW = 15;
	/** The most ash sways, in local units per second. */
	static final double ASH_SWAY_HIGH = 30;
	/** How fast firelight flickers slowly, in radians per second. */
	static final double FIRELIGHT_SLOW_RATE = 9;
	/** How much firelight's slow flicker swings its strength. */
	static final double FIRELIGHT_SLOW_SWING = 0.05;
	/** How fast firelight flickers quickly, in radians per second. */
	static final double FIRELIGHT_FAST_RATE = 23;
	/** How much firelight's quick flicker swings its strength. */
	static final double FIRELIGHT_FAST_SWING = 0.03;
	/** The radius of firelight on the ground. */
	static final double FIRELIGHT_RADIUS = 180;
	/** The colour of firelight on the ground. */
	static final int FIRELIGHT_RGB = 0xFF8030;
	/** How strong firelight on the ground is between flickers. */
	static final double FIRELIGHT_ALPHA = 0.17;
	/** How high above the fire its glow sits. */
	static final double FIRE_GLOW_LIFT = 10;
	/** The radius of a fire's glow, in pixels at a scale of 1. */
	static final double FIRE_GLOW_RADIUS = 16;
	/** The colour of a fire's glow. */
	static final int FIRE_GLOW_RGB = 0xFFE2A0;
	/** How strong a fire's glow is between flickers. */
	static final double FIRE_GLOW_ALPHA = 0.45;
	/** How much more a fire's glow flickers than the light on the ground. */
	static final double FIRE_GLOW_FLICKER = 2;

	/** How many plumes of steam rise when food sizzles. */
	static final int SIZZLE_STEAM = 10;
	/** The longest wait before a plume rises, in seconds. */
	static final double SIZZLE_STEAM_DELAY = 0.35;
	/** How far either side of the food a plume starts. */
	static final double SIZZLE_STEAM_SPREAD = 18;
	/** The most height above the food a plume starts at. */
	static final double SIZZLE_STEAM_LIFT = 20;
	/** The most speed along x of a plume, either way, before its drift. */
	static final double SIZZLE_STEAM_SCATTER_X = 40;
	/** The drift of every plume along x. */
	static final double SIZZLE_STEAM_DRIFT = 12;
	/** The most speed along y of a plume, either way. */
	static final double SIZZLE_STEAM_SCATTER_Y = 30;
	/** The least upward speed of a plume. */
	static final double SIZZLE_STEAM_UP_LOW = 140;
	/** The most upward speed of a plume. */
	static final double SIZZLE_STEAM_UP_HIGH = 230;
	/** The air drag on a plume. */
	static final double SIZZLE_STEAM_DRAG = 0.9;
	/** How hard a plume wobbles. */
	static final double SIZZLE_STEAM_WOBBLE = 30;
	/** The most a plume curls, either way, in radians per second. */
	static final double SIZZLE_STEAM_CURL = 1;
	/** The shortest life of a plume, in seconds. */
	static final double SIZZLE_STEAM_LIFE_LOW = 0.9;
	/** The longest life of a plume, in seconds. */
	static final double SIZZLE_STEAM_LIFE_HIGH = 1.3;
	/** The radius a plume starts at. */
	static final double SIZZLE_STEAM_START = 6;
	/** The least radius a plume grows to. */
	static final double SIZZLE_STEAM_END_LOW = 30;
	/** The most radius a plume grows to. */
	static final double SIZZLE_STEAM_END_HIGH = 48;
	/** How strong a plume is. */
	static final double SIZZLE_STEAM_ALPHA = 0.34;
	/** How many sparks spit from sizzling food. */
	static final int SIZZLE_SPARKS = 7;
	/** How far either side of the food a spit spark starts. */
	static final double SIZZLE_SPARK_SPREAD = 8;
	/** The most speed across the ground of a spit spark, either way. */
	static final double SIZZLE_SPARK_SCATTER = 60;
	/** The least upward speed of a spit spark. */
	static final double SIZZLE_SPARK_UP_LOW = 120;
	/** The most upward speed of a spit spark. */
	static final double SIZZLE_SPARK_UP_HIGH = 240;
	/** The gravity on a spit spark or a rune spark. */
	static final double LIGHT_SPARK_GRAVITY = 700;
	/** The air drag on a spit spark. */
	static final double SIZZLE_SPARK_DRAG = 1;
	/** The shortest life of a spit spark, in seconds. */
	static final double SIZZLE_SPARK_LIFE_LOW = 0.25;
	/** The longest life of a spit spark, in seconds. */
	static final double SIZZLE_SPARK_LIFE_HIGH = 0.4;
	/** The size of a spit spark. */
	static final double SIZZLE_SPARK_SIZE = 1.2;
	/** How thick a spit spark's trail is, in pixels at a scale of 1. */
	static final double SIZZLE_SPARK_LINE = 1;

	/** How many drops make a splash's crown at a size of 1. */
	static final double CROWN_DROPS = 12;
	/** How far out from the middle a crown's drops start. */
	static final double CROWN_RADIUS = 8;
	/** How far either side of its place round the crown a drop may lean, in radians. */
	static final double CROWN_JITTER = 0.15;
	/** The least speed outward of a crown's drop. */
	static final double CROWN_SPEED_LOW = 40;
	/** The most speed outward of a crown's drop. */
	static final double CROWN_SPEED_HIGH = 80;
	/** The least upward speed of a crown's drop at a size of 1. */
	static final double CROWN_UP_LOW = 240;
	/** The most upward speed of a crown's drop at a size of 1. */
	static final double CROWN_UP_HIGH = 330;
	/** The gravity on drops of water. */
	static final double DROP_GRAVITY = 1000;
	/** The life of a splash's drops, in seconds (they end when they land). */
	static final double SPLASH_DROP_LIFE = 1.5;
	/** The smallest drop in a crown. */
	static final double CROWN_SIZE_LOW = 1.6;
	/** The biggest drop in a crown. */
	static final double CROWN_SIZE_HIGH = 2.4;
	/** The colour of a drop of water. */
	static final int DROP_RGB = 0xE8F7FF;
	/** How high a splash's drops start. */
	static final double SPLASH_HEIGHT = 2;
	/** How many drops of spray fly out at a size of 1. */
	static final double SPRAY_DROPS = 10;
	/** How far either side of the middle a drop of spray starts. */
	static final double SPRAY_JITTER = 6;
	/** The least speed outward of spray. */
	static final double SPRAY_SPEED_LOW = 80;
	/** The most speed outward of spray. */
	static final double SPRAY_SPEED_HIGH = 190;
	/** The least upward speed of spray at a size of 1. */
	static final double SPRAY_UP_LOW = 120;
	/** The most upward speed of spray at a size of 1. */
	static final double SPRAY_UP_HIGH = 260;
	/** The smallest drop of spray. */
	static final double SPRAY_SIZE_LOW = 1.2;
	/** The biggest drop of spray. */
	static final double SPRAY_SIZE_HIGH = 1.8;
	/** The least size of splash that throws up a jet. */
	static final double JET_FROM = 0.9;
	/** How long after the splash its jet rises, in seconds. */
	static final double JET_DELAY = 0.14;
	/** How many drops make a jet. */
	static final int JET_DROPS = 5;
	/** How far either side of the middle a jet's drop starts. */
	static final double JET_JITTER = 2;
	/** The most speed across the ground of a jet's drop, either way. */
	static final double JET_SCATTER = 15;
	/** The upward speed of a jet's first drop. */
	static final double JET_UP = 300;
	/** How much faster each drop up the jet rises. */
	static final double JET_UP_STEP = 38;
	/** The size of a jet's first drop. */
	static final double JET_SIZE = 2.4;
	/** How much smaller each drop up the jet is. */
	static final double JET_SIZE_STEP = 0.2;
	/** The colour of a jet's drops. */
	static final int JET_RGB = 0xF2FAFF;
	/** How high a splash's foam sits. */
	static final double FOAM_HEIGHT = 4;
	/** The life of a splash's foam, in seconds. */
	static final double FOAM_LIFE = 0.55;
	/** The radius a splash's foam starts at. */
	static final double FOAM_START = 10;
	/** The radius a splash's foam grows to. */
	static final double FOAM_END = 42;
	/** How strong a splash's foam is. */
	static final double FOAM_ALPHA = 0.45;
	/** The colour of foam. */
	static final int FOAM_RGB = 0xF4FBFF;
	/** How much of its life a splash's foam takes to fade in. */
	static final double FOAM_FADE_IN = 0.05;
	/** Where in its life a splash's foam starts to fade out. */
	static final double FOAM_FADE_OUT_FROM = 0.25;
	/** How many puffs of foam roll out, in the HD look. */
	static final int FOAM_PUFFS = 6;
	/** How far out from the middle a puff of foam starts. */
	static final double FOAM_PUFF_RADIUS = 18;
	/** The speed outward of a puff of foam. */
	static final double FOAM_PUFF_SPEED = 30;
	/** The air drag on a puff of foam. */
	static final double FOAM_PUFF_DRAG = 2;
	/** The shortest life of a puff of foam, in seconds. */
	static final double FOAM_PUFF_LIFE_LOW = 0.7;
	/** The longest life of a puff of foam, in seconds. */
	static final double FOAM_PUFF_LIFE_HIGH = 1;
	/** The radius a puff of foam starts at. */
	static final double FOAM_PUFF_START = 6;
	/** The radius a puff of foam grows to. */
	static final double FOAM_PUFF_END = 20;
	/** How strong a puff of foam is. */
	static final double FOAM_PUFF_ALPHA = 0.3;
	/** Where in its life a puff of foam starts to fade out. */
	static final double FOAM_PUFF_FADE_OUT_FROM = 0.4;
	/** How many waves spread from a splash. */
	static final int SPLASH_WAVES = 3;
	/** How long between a splash's waves, in seconds. */
	static final double SPLASH_WAVE_GAP = 0.16;
	/** The radius a wave starts at. */
	static final double WAVE_START = 8;
	/** The least radius a wave grows to. */
	static final double WAVE_END_LOW = 150;
	/** The most radius a wave grows to. */
	static final double WAVE_END_HIGH = 185;
	/** The life of a wave, in seconds. */
	static final double WAVE_LIFE = 1.5;
	/** How strong a wave is. */
	static final double WAVE_ALPHA = 0.6;
	/** The colour of a wave. */
	static final int WAVE_RGB = 0xD8F1FF;
	/** How many glints catch on a splash's water, in the HD look. */
	static final int SPLASH_GLINTS = 3;
	/** The longest wait before a glint catches, in seconds. */
	static final double SPLASH_GLINT_DELAY = 0.3;
	/** How far either side of the splash a glint catches, along x. */
	static final double SPLASH_GLINT_SPREAD_X = 45;
	/** How far either side of the splash a glint catches, along y. */
	static final double SPLASH_GLINT_SPREAD_Y = 30;
	/** How high above the water a glint sits. */
	static final double SPLASH_GLINT_HEIGHT = 1;
	/** The life of a glint on the water, in seconds. */
	static final double SPLASH_GLINT_LIFE = 0.4;
	/** The size of a glint on the water. */
	static final double SPLASH_GLINT_SIZE = 5;
	/** How fast a leaping fish travels across the water. */
	static final double FISH_SPEED = 91;
	/** How fast a fish leaps up. */
	static final double FISH_LEAP = 430;
	/** How fast a leaping fish falls back, in local units per second squared. */
	static final double FISH_FALL = 900;
	/** The longest a leaping fish lives, in seconds (it ends when it dives back in). */
	static final double FISH_LIFE = 2;
	/** How long a leaping fish is, in local units. */
	static final double FISH_LENGTH = 42;
	/** How big the splash a fish leaps out of is. */
	static final double FISH_LEAP_SPLASH = 0.75;
	/** How many bubbles rise a second in the HD look. */
	static final double BUBBLES_DETAILED = 3.5;
	/** How many bubbles rise a second in the Low look. */
	static final double BUBBLES_LOW = 2;
	/** How far out from the spot a bubble may rise. */
	static final double BUBBLE_REACH = 40;
	/** The shortest life of a bubble, in seconds. */
	static final double BUBBLE_LIFE_LOW = 0.4;
	/** The longest life of a bubble, in seconds. */
	static final double BUBBLE_LIFE_HIGH = 0.7;

	/** How far above the player's feet a level-up's rays shine from. */
	static final double RAYS_LIFT = 118;
	/** The life of a level-up's rays, in seconds. */
	static final double RAYS_LIFE = 1.9;
	/** The colour of a level-up's rays and bursts. */
	static final int RAYS_RGB = 0xFFD86A;
	/** The radius a level-up's bursts start at, in pixels at a scale of 1. */
	static final double LEVEL_BURST_START = 8;
	/** The radius a level-up's first burst grows to. */
	static final double LEVEL_BURST_END = 70;
	/** The life of a level-up's first burst, in seconds. */
	static final double LEVEL_BURST_LIFE = 0.6;
	/** How strong a level-up's first burst is. */
	static final double LEVEL_BURST_ALPHA = 0.7;
	/** How long after the first a level-up's second burst comes, in the HD look. */
	static final double LEVEL_SECOND_BURST_DELAY = 0.18;
	/** The radius a level-up's second burst grows to. */
	static final double LEVEL_SECOND_BURST_END = 100;
	/** The life of a level-up's second burst, in seconds. */
	static final double LEVEL_SECOND_BURST_LIFE = 0.7;
	/** How strong a level-up's second burst is. */
	static final double LEVEL_SECOND_BURST_ALPHA = 0.4;
	/** The pale gold of a level-up's second burst, glints and second ring. */
	static final int PALE_GOLD_RGB = 0xFFE9A8;
	/** How many motes spiral up at a level-up. */
	static final int HELIX_MOTES = 16;
	/** How far out from the player the motes spiral. */
	static final double HELIX_REACH = 48;
	/** How fast the motes spiral round, in radians per second. */
	static final double HELIX_TURN = 3.4;
	/** The least speed the motes rise at. */
	static final double HELIX_RISE_LOW = 80;
	/** The most speed the motes rise at. */
	static final double HELIX_RISE_HIGH = 110;
	/** The highest above the feet a mote starts. */
	static final double HELIX_START_HIGHEST = 30;
	/** The shortest life of a spiralling mote, in seconds. */
	static final double HELIX_LIFE_LOW = 1.5;
	/** The longest life of a spiralling mote, in seconds. */
	static final double HELIX_LIFE_HIGH = 1.9;
	/** The size of a spiralling mote. */
	static final double HELIX_SIZE = 2.2;
	/** The gold of a level-up's motes and first ring. */
	static final int LEVEL_GOLD_RGB = 0xFFD54A;
	/** How many spots of its path a spiralling mote remembers. */
	static final int HELIX_SPOTS = 9;
	/** How many glints twinkle round a level-up. */
	static final int LEVEL_GLINTS = 10;
	/** The longest wait before a level-up's glint, in seconds. */
	static final double LEVEL_GLINT_DELAY = 1.2;
	/** The nearest a level-up's glint is to the player. */
	static final double LEVEL_GLINT_NEAREST = 30;
	/** The furthest a level-up's glint is from the player. */
	static final double LEVEL_GLINT_FURTHEST = 80;
	/** The lowest a level-up's glint is, above the feet. */
	static final double LEVEL_GLINT_LOWEST = 20;
	/** The highest a level-up's glint is, above the feet. */
	static final double LEVEL_GLINT_HIGHEST = 180;
	/** The shortest life of a level-up's glint, in seconds. */
	static final double LEVEL_GLINT_LIFE_LOW = 0.5;
	/** The longest life of a level-up's glint, in seconds. */
	static final double LEVEL_GLINT_LIFE_HIGH = 0.8;
	/** The size of a level-up's glint. */
	static final double LEVEL_GLINT_SIZE = 7;
	/** The fastest a level-up's glint turns, either way, in radians per second. */
	static final double LEVEL_GLINT_SPIN = 2;
	/** The radius a level-up's rings start at. */
	static final double LEVEL_RING_START = 20;
	/** The radius a level-up's first ring grows to. */
	static final double LEVEL_RING_END = 130;
	/** The life of a level-up's first ring, in seconds. */
	static final double LEVEL_RING_LIFE = 0.8;
	/** How strong a level-up's first ring is. */
	static final double LEVEL_RING_ALPHA = 0.6;
	/** How long after the first a level-up's second ring comes, in seconds. */
	static final double LEVEL_SECOND_RING_DELAY = 0.25;
	/** The radius a level-up's second ring grows to. */
	static final double LEVEL_SECOND_RING_END = 170;
	/** The life of a level-up's second ring, in seconds. */
	static final double LEVEL_SECOND_RING_LIFE = 0.9;
	/** How strong a level-up's second ring is. */
	static final double LEVEL_SECOND_RING_ALPHA = 0.35;
	/** The radius of a level-up's glow on the ground. */
	static final double LEVEL_GLOW_RADIUS = 150;
	/** The colour of a level-up's or coin fountain's glow on the ground. */
	static final int GOLD_GLOW_RGB = 0xFFC84A;
	/** How strong a level-up's glow on the ground is. */
	static final double LEVEL_GLOW_ALPHA = 0.3;

	/** How many glints catch on a gem a second in the HD look. */
	static final double GEM_GLINTS_DETAILED = 5;
	/** How many glints catch on a gem a second in the Low look. */
	static final double GEM_GLINTS_LOW = 2.5;
	/** The nearest to the base a gem's glint catches, as a share of the way to its tip. */
	static final double GEM_GLINT_FROM = 0.2;
	/** The nearest to the tip a gem's glint catches, as a share of the way. */
	static final double GEM_GLINT_TO = 0.85;
	/** How far either side of the gem a glint may sit. */
	static final double GEM_GLINT_JITTER = 4;
	/** The shortest life of a gem's glint, in seconds. */
	static final double GEM_GLINT_LIFE_LOW = 0.45;
	/** The longest life of a gem's glint, in seconds. */
	static final double GEM_GLINT_LIFE_HIGH = 0.8;
	/** The smallest gem glint. */
	static final double GEM_GLINT_SIZE_LOW = 6;
	/** The biggest gem glint. */
	static final double GEM_GLINT_SIZE_HIGH = 10;
	/** The fastest a gem's glint turns, either way, in radians per second. */
	static final double GEM_GLINT_SPIN = 1.5;
	/** How many motes of sparkle dust drift by a gem a second, in the HD look. */
	static final double GEM_DUST = 2;
	/** How far either side of the gem sparkle dust drifts. */
	static final double GEM_DUST_SPREAD = 30;
	/** The least upward speed of sparkle dust. */
	static final double GEM_DUST_UP_LOW = 4;
	/** The most upward speed of sparkle dust. */
	static final double GEM_DUST_UP_HIGH = 12;
	/** The shortest life of sparkle dust, in seconds. */
	static final double GEM_DUST_LIFE_LOW = 1.6;
	/** The longest life of sparkle dust, in seconds. */
	static final double GEM_DUST_LIFE_HIGH = 2.6;
	/**
	 * How far the pale colour of sparkle dust, gem motes and the burst ring leans from the gem's light colour toward
	 * its deep colour (0xE4ECFF and 0x9DB8FF give about 0xD1DEFF, close to the preview's 0xCFE0FF).
	 */
	static final double GEM_PALE_SHARE = 0.27;
	/** The slowest sparkle dust sways, in radians per second. */
	static final double GEM_DUST_SWAY_RATE_LOW = 1;
	/** The fastest sparkle dust sways, in radians per second. */
	static final double GEM_DUST_SWAY_RATE_HIGH = 2;
	/** The least sparkle dust sways, in local units per second. */
	static final double GEM_DUST_SWAY_LOW = 6;
	/** The most sparkle dust sways, in local units per second. */
	static final double GEM_DUST_SWAY_HIGH = 12;
	/** The shortest flash of a gem's face, in seconds. */
	static final double FACET_LIFE_LOW = 0.25;
	/** The longest flash of a gem's face, in seconds. */
	static final double FACET_LIFE_HIGH = 0.4;
	/** How many numbers one face corner takes (x, y, z), for plugins building facetFlash()'s corners. */
	public static final int CORNER_NUMBERS = 3;
	/** The fewest corners a face given to facetFlash() may have. */
	public static final int FEWEST_FACE_CORNERS = 3;
	/** The life of the flash when a gem is cut, in seconds. */
	static final double GEM_FLASH_LIFE = 0.3;
	/** The size of the flash when a gem is cut. */
	static final double GEM_FLASH_SIZE = 20;
	/** How strong the flash when a gem is cut is. */
	static final double GEM_FLASH_ALPHA = 0.35;
	/** The radius the burst when a gem is cut starts at, in pixels at a scale of 1. */
	static final double GEM_BURST_START = 6;
	/** The radius the burst when a gem is cut grows to. */
	static final double GEM_BURST_END = 50;
	/** The life of the burst when a gem is cut, in seconds. */
	static final double GEM_BURST_LIFE = 0.5;
	/** How strong the burst when a gem is cut is. */
	static final double GEM_BURST_ALPHA = 0.5;
	/** How many glints fly out when a gem is cut. */
	static final int GEM_BURST_GLINTS = 6;
	/** How fast those glints fly out. */
	static final double GEM_BURST_GLINT_SPEED = 60;
	/** How fast those glints rise. */
	static final double GEM_BURST_GLINT_UP = 40;
	/** The life of those glints, in seconds. */
	static final double GEM_BURST_GLINT_LIFE = 0.9;
	/** The size of those glints. */
	static final double GEM_BURST_GLINT_SIZE = 9;
	/** How fast those glints turn, in radians per second. */
	static final double GEM_BURST_GLINT_SPIN = 2;
	/** How many motes drift up when a gem is cut. */
	static final int GEM_MOTES = 12;
	/** How far either side of the gem a mote starts, along x. */
	static final double GEM_MOTE_SPREAD_X = 25;
	/** How far either side of the gem a mote starts, along y. */
	static final double GEM_MOTE_SPREAD_Y = 17.5;
	/** How far below the gem the lowest mote starts. */
	static final double GEM_MOTE_BELOW = 30;
	/** How far above the gem the highest mote starts. */
	static final double GEM_MOTE_ABOVE = 20;
	/** The most speed across the ground of a gem's mote, either way. */
	static final double GEM_MOTE_DRIFT = 15;
	/** The least upward speed of a gem's mote. */
	static final double GEM_MOTE_UP_LOW = 20;
	/** The most upward speed of a gem's mote. */
	static final double GEM_MOTE_UP_HIGH = 50;
	/** The shortest life of a gem's mote, in seconds. */
	static final double GEM_MOTE_LIFE_LOW = 1;
	/** The longest life of a gem's mote, in seconds. */
	static final double GEM_MOTE_LIFE_HIGH = 1.6;
	/** The size of a gem's mote. */
	static final double GEM_MOTE_SIZE = 1.4;
	/** How many spots of its path a gem's mote remembers. */
	static final int GEM_MOTE_SPOTS = 7;

	/** How many motes drift round an idle altar a second in the HD look. */
	static final double RUNE_IDLE_DETAILED = 1.6;
	/** How many motes drift round an idle altar a second in the Low look. */
	static final double RUNE_IDLE_LOW = 0.8;
	/** How far out along x an idle mote starts. */
	static final double RUNE_IDLE_REACH_X = 90;
	/** How far out along y an idle mote starts. */
	static final double RUNE_IDLE_REACH_Y = 70;
	/** The lowest above the altar's top an idle mote starts. */
	static final double RUNE_IDLE_LOWEST = 8;
	/** The highest above the altar's top an idle mote starts. */
	static final double RUNE_IDLE_HIGHEST = 58;
	/** How fast an idle mote circles. */
	static final double RUNE_IDLE_SPEED = 40;
	/** The least upward speed of an idle mote. */
	static final double RUNE_IDLE_UP_LOW = 5;
	/** The most upward speed of an idle mote. */
	static final double RUNE_IDLE_UP_HIGH = 20;
	/** The shortest life of an idle mote, in seconds. */
	static final double RUNE_IDLE_LIFE_LOW = 1.6;
	/** The longest life of an idle mote, in seconds. */
	static final double RUNE_IDLE_LIFE_HIGH = 2.4;
	/** The size of an idle mote. */
	static final double RUNE_IDLE_SIZE = 1.6;
	/** How many spots of its path an idle or burst mote remembers. */
	static final int RUNE_SHORT_SPOTS = 8;
	/** How many motes spiral into the altar when runes are made. */
	static final int RUNE_MOTES = 26;
	/** How long the motes take to all set off, in seconds. */
	static final double RUNE_MOTE_SPREAD_SECONDS = 0.4;
	/** The nearest to the altar a homing mote starts. */
	static final double RUNE_MOTE_NEAREST = 170;
	/** The furthest from the altar a homing mote starts. */
	static final double RUNE_MOTE_FURTHEST = 230;
	/** The lowest a homing mote starts, above the ground. */
	static final double RUNE_MOTE_LOWEST = 20;
	/** The highest a homing mote starts, above the ground. */
	static final double RUNE_MOTE_HIGHEST = 140;
	/** How fast a homing mote circles as it sets off. */
	static final double RUNE_MOTE_SPEED = 220;
	/** How hard a homing mote is drawn home. */
	static final double RUNE_MOTE_PULL = 7;
	/** The drag on a homing mote's pull, so it spirals in. */
	static final double RUNE_MOTE_PULL_DRAG = 2;
	/** How far above the altar's top the motes' home is. */
	static final double RUNE_HOME_LIFT = 12;
	/** The life of a homing mote, in seconds. */
	static final double RUNE_MOTE_LIFE = 2;
	/** The smallest homing mote. */
	static final double RUNE_MOTE_SIZE_LOW = 2.2;
	/** The biggest homing mote. */
	static final double RUNE_MOTE_SIZE_HIGH = 3;
	/** How many spots of its path a homing mote remembers. */
	static final int RUNE_MOTE_SPOTS = 9;
	/** How long after the motes set off the runes are made, in seconds. */
	static final double RUNE_BURST_DELAY = 1.05;
	/** The life of the flash when runes are made, in seconds. */
	static final double RUNE_FLASH_LIFE = 0.45;
	/** The size of the flash when runes are made. */
	static final double RUNE_FLASH_SIZE = 44;
	/** How far above the altar's top the pillar of light stands. */
	static final double RUNE_PILLAR_LIFT = 4;
	/** The life of the pillar of light, in seconds. */
	static final double RUNE_PILLAR_LIFE = 0.8;
	/** The half-width of the pillar of light, in pixels at a scale of 1. */
	static final double RUNE_PILLAR_BREADTH = 14;
	/** The half-height of the pillar of light, in pixels at a scale of 1. */
	static final double RUNE_PILLAR_HEIGHT = 120;
	/** The radius the shockwaves start at. */
	static final double RUNE_RING_START = 70;
	/** The radius the first shockwave grows to. */
	static final double RUNE_RING_END = 260;
	/** The life of the first shockwave, in seconds. */
	static final double RUNE_RING_LIFE = 0.7;
	/** How strong the first shockwave is. */
	static final double RUNE_RING_ALPHA = 0.6;
	/** How long after the first the second shockwave comes, in the HD look. */
	static final double RUNE_SECOND_RING_DELAY = 0.12;
	/** The radius the second shockwave grows to. */
	static final double RUNE_SECOND_RING_END = 300;
	/** The life of the second shockwave, in seconds. */
	static final double RUNE_SECOND_RING_LIFE = 0.8;
	/** How strong the second shockwave is. */
	static final double RUNE_SECOND_RING_ALPHA = 0.35;
	/** How many sparks shoot up when runes are made. */
	static final int RUNE_SPARKS = 10;
	/** The least speed across the ground of a rune spark. */
	static final double RUNE_SPARK_SPEED_LOW = 30;
	/** The most speed across the ground of a rune spark. */
	static final double RUNE_SPARK_SPEED_HIGH = 90;
	/** The least upward speed of a rune spark. */
	static final double RUNE_SPARK_UP_LOW = 250;
	/** The most upward speed of a rune spark. */
	static final double RUNE_SPARK_UP_HIGH = 420;
	/** The shortest life of a rune spark, in seconds. */
	static final double RUNE_SPARK_LIFE_LOW = 0.5;
	/** The longest life of a rune spark, in seconds. */
	static final double RUNE_SPARK_LIFE_HIGH = 0.8;
	/** The size of a rune spark. */
	static final double RUNE_SPARK_SIZE = 2;
	/** How many motes burst out when runes are made. */
	static final int RUNE_BURST_MOTES = 8;
	/** How fast those motes burst out. */
	static final double RUNE_BURST_SPEED = 160;
	/** The least upward speed of those motes (below 0 is downward). */
	static final double RUNE_BURST_UP_LOW = -20;
	/** The most upward speed of those motes. */
	static final double RUNE_BURST_UP_HIGH = 40;
	/** The air drag on those motes. */
	static final double RUNE_BURST_DRAG = 1.5;
	/** The most those motes curl, either way, in radians per second. */
	static final double RUNE_BURST_CURL = 2;
	/** The shortest life of those motes, in seconds. */
	static final double RUNE_BURST_LIFE_LOW = 0.9;
	/** The longest life of those motes, in seconds. */
	static final double RUNE_BURST_LIFE_HIGH = 1.3;
	/** The size of those motes, an ink mote or a wisp. */
	static final double WISP_SIZE = 1.8;

	/** The life of the flash where XP orbs appear, in seconds. */
	static final double XP_FLASH_LIFE = 0.25;
	/** The size of the flash where XP orbs appear. */
	static final double XP_FLASH_SIZE = 20;
	/** The colour of an XP orb's light and its flash. */
	static final int XP_LIGHT_RGB = 0xFFE7A0;
	/** How strong the flash where XP orbs appear is, or a cut gem's or coin's. */
	static final double SOFT_FLASH_ALPHA = 0.5;
	/** The radius the burst where XP orbs appear starts at, in pixels at a scale of 1. */
	static final double XP_BURST_START = 6;
	/** The radius the burst where XP orbs appear grows to. */
	static final double XP_BURST_END = 40;
	/** The life of the burst where XP orbs appear, in seconds. */
	static final double XP_BURST_LIFE = 0.4;
	/** How strong the burst where XP orbs appear is. */
	static final double XP_BURST_ALPHA = 0.6;
	/** The colour of that burst and of gold glitter. */
	static final int XP_GOLD_RGB = 0xFFD66B;
	/** How many XP orbs fly out (the Low look sends half). */
	static final int XP_ORBS = 7;
	/** The least speed across the ground of an XP orb. */
	static final double XP_ORB_SPEED_LOW = 60;
	/** The most speed across the ground of an XP orb. */
	static final double XP_ORB_SPEED_HIGH = 140;
	/** The least upward speed of an XP orb. */
	static final double XP_ORB_UP_LOW = 40;
	/** The most upward speed of an XP orb. */
	static final double XP_ORB_UP_HIGH = 140;
	/** The longest an XP orb lives, in seconds (it ends when it arrives). */
	static final double XP_ORB_LIFE = 5;
	/** How long the first XP orb hovers before it flies, in seconds. */
	static final double XP_ORB_HOVER = 0.35;
	/** How much longer each next XP orb hovers, in seconds. */
	static final double XP_ORB_HOVER_STEP = 0.06;
	/** The shortest flight of an XP orb, in seconds. */
	static final double XP_ORB_FLIGHT_LOW = 0.5;
	/** The longest flight of an XP orb, in seconds. */
	static final double XP_ORB_FLIGHT_HIGH = 0.7;
	/** The air drag on a hovering XP orb, so it slows to a hover. */
	static final double XP_ORB_DRAG = 3.2;

	/** The life of the flash where coins burst out, in seconds. */
	static final double COIN_FLASH_LIFE = 0.3;
	/** The size of the flash where coins burst out. */
	static final double COIN_FLASH_SIZE = 22;
	/** How strong the flash where coins burst out is. */
	static final double COIN_FLASH_ALPHA = 0.6;
	/** The radius of the glow under a coin fountain. */
	static final double COIN_GLOW_RADIUS = 120;
	/** How strong the glow under a coin fountain is. */
	static final double COIN_GLOW_ALPHA = 0.22;
	/** The life of the glow under a coin fountain, in seconds. */
	static final double COIN_GLOW_LIFE = 0.8;
	/** How many coins a fountain throws (the Low look throws half). */
	static final int FOUNTAIN_COINS = 22;
	/** How far either side of the spot a coin starts, along x. */
	static final double COIN_JITTER_X = 8;
	/** How far either side of the spot a coin starts, along y. */
	static final double COIN_JITTER_Y = 6;
	/** The least speed across the ground of a coin. */
	static final double COIN_SPEED_LOW = 40;
	/** The most speed across the ground of a coin. */
	static final double COIN_SPEED_HIGH = 170;
	/** The least upward speed of a coin. */
	static final double COIN_UP_LOW = 380;
	/** The most upward speed of a coin. */
	static final double COIN_UP_HIGH = 560;
	/** The gravity on a coin. */
	static final double COIN_GRAVITY = 1250;
	/** The air drag on a coin. */
	static final double COIN_DRAG = 0.15;
	/** How many times a coin bounces. */
	static final int COIN_BOUNCES = 2;
	/** The share of its upward speed a coin keeps when it bounces. */
	static final double COIN_BOUNCE_KEEP = 0.42;
	/** The share of its speed across the ground a coin keeps when it lands. */
	static final double COIN_SKID_KEEP = 0.6;
	/** The slowest a coin flips, in radians per second. */
	static final double COIN_FLIP_LOW = 10;
	/** The fastest a coin flips, in radians per second. */
	static final double COIN_FLIP_HIGH = 24;
	/** The most a coin is tilted, either way, in radians. */
	static final double COIN_TILT = 0.5;
	/** The shortest life of a coin, in seconds. */
	static final double COIN_LIFE_LOW = 2.6;
	/** The longest life of a coin, in seconds. */
	static final double COIN_LIFE_HIGH = 3.2;
	/** The chance a coin is shiny and glints, in the HD look. */
	static final double COIN_SHINY_CHANCE = 0.3;
	/** How many flecks of gold glitter rise with the coins, in the HD look. */
	static final int COIN_GLITTER = 12;
	/** How far either side of the spot gold glitter starts, along x. */
	static final double COIN_GLITTER_SPREAD_X = 20;
	/** How far either side of the spot gold glitter starts, along y. */
	static final double COIN_GLITTER_SPREAD_Y = 12;
	/** How far above the spot gold glitter starts. */
	static final double COIN_GLITTER_LIFT = 2;
	/** The least upward speed of gold glitter. */
	static final double COIN_GLITTER_UP_LOW = 60;
	/** The most upward speed of gold glitter. */
	static final double COIN_GLITTER_UP_HIGH = 130;
	/** The air drag on gold glitter. */
	static final double COIN_GLITTER_DRAG = 1.5;
	/** The shortest life of gold glitter, in seconds. */
	static final double COIN_GLITTER_LIFE_LOW = 0.8;
	/** The longest life of gold glitter, in seconds. */
	static final double COIN_GLITTER_LIFE_HIGH = 1.3;
	/** The slowest glitter or fluff sways, in radians per second. */
	static final double LIGHT_SWAY_RATE_LOW = 2;
	/** The fastest gold glitter sways, in radians per second. */
	static final double COIN_GLITTER_SWAY_RATE_HIGH = 3;
	/** The least gold glitter or pollen sways, in local units per second. */
	static final double GLITTER_SWAY_LOW = 10;
	/** The most gold glitter or pollen sways, in local units per second. */
	static final double GLITTER_SWAY_HIGH = 20;

	/** How many petals flutter from a bush (the Low look drops half). */
	static final int PETAL_COUNT = 14;
	/** How far either side of the bush a petal starts, along x. */
	static final double PETAL_SPREAD_X = 10;
	/** How far either side of the bush a petal starts, along y. */
	static final double PETAL_SPREAD_Y = 8;
	/** The least speed across the ground of a petal. */
	static final double PETAL_SPEED_LOW = 40;
	/** The most speed across the ground of a petal. */
	static final double PETAL_SPEED_HIGH = 110;
	/** The least upward speed of a petal. */
	static final double PETAL_UP_LOW = 150;
	/** The most upward speed of a petal. */
	static final double PETAL_UP_HIGH = 260;
	/** The gravity on a petal. */
	static final double PETAL_GRAVITY = 260;
	/** The air drag on a petal. */
	static final double PETAL_DRAG = 2.2;
	/** The shortest life of a petal, in seconds. */
	static final double PETAL_LIFE_LOW = 3.2;
	/** The longest life of a petal, in seconds. */
	static final double PETAL_LIFE_HIGH = 4.2;
	/** The smallest petal, as its half-length in local units. */
	static final double PETAL_SIZE_LOW = 4;
	/** The biggest petal, as its half-length in local units. */
	static final double PETAL_SIZE_HIGH = 6;
	/** The middle pink of a petal. */
	static final int PETAL_MIDDLE_RGB = 0xF2A6BE;
	/** The deepest pink of a petal. */
	static final int PETAL_DEEP_RGB = 0xEE93B0;
	/** The palest pink of a petal. */
	static final int PETAL_PALE_RGB = 0xF7BFD0;
	/** The slowest a petal flips, in radians per second. */
	static final double PETAL_FLIP_LOW = 4;
	/** The fastest a petal flips, in radians per second. */
	static final double PETAL_FLIP_HIGH = 9;
	/** The fastest a petal turns, either way, in radians per second. */
	static final double PETAL_SPIN = 3;
	/** The slowest a petal sways, in radians per second. */
	static final double PETAL_SWAY_RATE_LOW = 2.5;
	/** The fastest a petal sways, in radians per second. */
	static final double PETAL_SWAY_RATE_HIGH = 3.5;
	/** The least a petal sways, in local units per second. */
	static final double PETAL_SWAY_LOW = 30;
	/** The most a petal sways, in local units per second. */
	static final double PETAL_SWAY_HIGH = 50;
	/** The radius of a petal's shadow. */
	static final double PETAL_SHADOW = 4;
	/** How dark the shadow of a petal or bush leaf is. */
	static final double LIGHT_SHADOW_ALPHA = 0.18;
	/** How many leaves come off with the petals, in the HD look. */
	static final int BUSH_LEAVES = 2;
	/** The most speed across the ground of a bush leaf, either way. */
	static final double BUSH_LEAF_SCATTER = 60;
	/** The least upward speed of a bush leaf. */
	static final double BUSH_LEAF_UP_LOW = 140;
	/** The most upward speed of a bush leaf. */
	static final double BUSH_LEAF_UP_HIGH = 220;
	/** The gravity on a bush leaf or a feather. */
	static final double FEATHER_GRAVITY = 220;
	/** The shortest life of a bush leaf, in seconds. */
	static final double BUSH_LEAF_LIFE_LOW = 3.2;
	/** The longest life of a bush leaf, in seconds. */
	static final double BUSH_LEAF_LIFE_HIGH = 4;
	/** The smallest bush leaf, as its half-length in local units. */
	static final double BUSH_LEAF_SIZE_LOW = 5;
	/** The biggest bush leaf, as its half-length in local units. */
	static final double BUSH_LEAF_SIZE_HIGH = 6;
	/** The green of a bush leaf. */
	static final int BUSH_LEAF_RGB = 0x5e8a2e;
	/** The slowest a bush leaf flips, in radians per second. */
	static final double BUSH_LEAF_FLIP_LOW = 2;
	/** The fastest a bush leaf flips, in radians per second. */
	static final double BUSH_LEAF_FLIP_HIGH = 4;
	/** The fastest a bush leaf turns, either way, in radians per second. */
	static final double BUSH_LEAF_SPIN = 1;
	/** The slowest a bush leaf sways, in radians per second. */
	static final double BUSH_LEAF_SWAY_RATE_LOW = 2;
	/** The fastest a bush leaf sways, in radians per second. */
	static final double BUSH_LEAF_SWAY_RATE_HIGH = 3;
	/** How far a bush leaf sways, in local units per second. */
	static final double BUSH_LEAF_SWAY = 40;
	/** The radius of a bush leaf's shadow. */
	static final double BUSH_LEAF_SHADOW = 5;
	/** How many grains of pollen drift up, in the HD look. */
	static final int POLLEN_GRAINS = 10;
	/** How far either side of the bush pollen starts, along x. */
	static final double POLLEN_SPREAD_X = 20;
	/** How far either side of the bush pollen starts, along y. */
	static final double POLLEN_SPREAD_Y = 15;
	/** The lowest above the spot given pollen starts (below 0 is below it). */
	static final double POLLEN_LOWEST = -4;
	/** The highest above the spot given pollen starts. */
	static final double POLLEN_HIGHEST = 20;
	/** The least upward speed of pollen. */
	static final double POLLEN_UP_LOW = 10;
	/** The most upward speed of pollen. */
	static final double POLLEN_UP_HIGH = 30;
	/** The air drag on pollen. */
	static final double POLLEN_DRAG = 1;
	/** The shortest life of pollen, in seconds. */
	static final double POLLEN_LIFE_LOW = 1.5;
	/** The longest life of pollen, in seconds. */
	static final double POLLEN_LIFE_HIGH = 2.5;
	/** The colour of pollen. */
	static final int POLLEN_RGB = 0xFFE070;
	/** The slowest pollen sways, in radians per second. */
	static final double POLLEN_SWAY_RATE_LOW = 1.5;
	/** The fastest pollen sways, in radians per second. */
	static final double POLLEN_SWAY_RATE_HIGH = 2.5;
	/** How many feathers rock down (the Low look drops half). */
	static final int FEATHER_COUNT = 7;
	/** How far either side of the spot a feather starts, along x. */
	static final double FEATHER_SPREAD_X = 8;
	/** How far either side of the spot a feather starts, along y. */
	static final double FEATHER_SPREAD_Y = 6;
	/** The least speed across the ground of a feather. */
	static final double FEATHER_SPEED_LOW = 30;
	/** The most speed across the ground of a feather. */
	static final double FEATHER_SPEED_HIGH = 90;
	/** The least upward speed of a feather. */
	static final double FEATHER_UP_LOW = 120;
	/** The most upward speed of a feather. */
	static final double FEATHER_UP_HIGH = 200;
	/** The air drag on a feather. */
	static final double FEATHER_DRAG = 3.2;
	/** The shortest life of a feather, in seconds. */
	static final double FEATHER_LIFE_LOW = 3.6;
	/** The longest life of a feather, in seconds. */
	static final double FEATHER_LIFE_HIGH = 4.6;
	/** The shortest feather, in local units. */
	static final double FEATHER_SIZE_LOW = 14;
	/** The longest feather, in local units. */
	static final double FEATHER_SIZE_HIGH = 20;
	/** The colour of a feather. */
	static final int FEATHER_RGB = 0xF5F2EA;
	/** The most a feather is turned at first, either way, in radians. */
	static final double FEATHER_TURN = 0.6;
	/** The slowest a feather flips, in radians per second. */
	static final double FEATHER_FLIP_LOW = 0.3;
	/** The fastest a feather flips, in radians per second. */
	static final double FEATHER_FLIP_HIGH = 0.8;
	/** The slowest a feather sways, in radians per second. */
	static final double FEATHER_SWAY_RATE_LOW = 2.4;
	/** The fastest a feather sways, in radians per second. */
	static final double FEATHER_SWAY_RATE_HIGH = 3.4;
	/** How far a feather sways, in local units per second. */
	static final double FEATHER_SWAY = 70;
	/** The radius of a feather's shadow. */
	static final double FEATHER_SHADOW = 7;
	/** How dark a feather's shadow is. */
	static final double FEATHER_SHADOW_ALPHA = 0.2;
	/** How many wisps of down float off, in the HD look. */
	static final int FLUFF_WISPS = 8;
	/** How far either side of the spot down starts, along x. */
	static final double FLUFF_SPREAD_X = 12;
	/** How far either side of the spot down starts, along y. */
	static final double FLUFF_SPREAD_Y = 10;
	/** The lowest above the spot down starts (below 0 is below it). */
	static final double FLUFF_LOWEST = -5;
	/** The highest above the spot down starts. */
	static final double FLUFF_HIGHEST = 10;
	/** The most speed across the ground of down, either way. */
	static final double FLUFF_SCATTER = 40;
	/** The least upward speed of down. */
	static final double FLUFF_UP_LOW = 60;
	/** The most upward speed of down. */
	static final double FLUFF_UP_HIGH = 120;
	/** The gravity on down. */
	static final double FLUFF_GRAVITY = 90;
	/** The air drag on down. */
	static final double FLUFF_DRAG = 3.5;
	/** The shortest life of down, in seconds. */
	static final double FLUFF_LIFE_LOW = 2;
	/** The longest life of down, in seconds. */
	static final double FLUFF_LIFE_HIGH = 3;
	/** The smallest wisp of down, in local units. */
	static final double FLUFF_SIZE_LOW = 2;
	/** The biggest wisp of down, in local units. */
	static final double FLUFF_SIZE_HIGH = 3.5;
	/** The slowest down sways, in radians per second. */
	static final double FLUFF_SWAY_RATE_LOW = 3;
	/** The fastest down sways, in radians per second. */
	static final double FLUFF_SWAY_RATE_HIGH = 4;
	/** The least down sways, in local units per second. */
	static final double FLUFF_SWAY_LOW = 20;
	/** The most down sways, in local units per second. */
	static final double FLUFF_SWAY_HIGH = 35;

	/** How far either side of the spot along x a firefly is made. */
	static final double FIREFLY_SPREAD_X = 170;
	/** How far either side of the spot along y a firefly is made. */
	static final double FIREFLY_SPREAD_Y = 115;
	/** The lowest a firefly is made. */
	static final double FIREFLY_LOWEST = 30;
	/** The highest a firefly is made. */
	static final double FIREFLY_HIGHEST = 130;
	/** The lowest favourite height of a firefly. */
	static final double FIREFLY_HOME_LOWEST = 40;
	/** The highest favourite height of a firefly. */
	static final double FIREFLY_HOME_HIGHEST = 120;
	/** How far from the spot a firefly may stray before it turns back. */
	static final double FIREFLY_REACH = 190;
	/** The slowest a firefly flies. */
	static final double FIREFLY_SPEED_LOW = 25;
	/** The fastest a firefly flies. */
	static final double FIREFLY_SPEED_HIGH = 45;
	/** The life of a firefly, in seconds: it lives until fireflies() wants fewer, or the engine is cleared. */
	static final double FIREFLY_LIFE = 1.0e9;
	/** The latest in its first blink a firefly is made, in seconds. */
	static final double FIREFLY_FIRST_BLINK = 2;
	/** The shortest a firefly's light stays on, in seconds. */
	static final double FIREFLY_ON_LOW = 0.6;
	/** The longest a firefly's light stays on, in seconds. */
	static final double FIREFLY_ON_HIGH = 1.2;
	/** The shortest a firefly stays dark, in seconds. */
	static final double FIREFLY_OFF_LOW = 0.8;
	/** The longest a firefly stays dark, in seconds. */
	static final double FIREFLY_OFF_HIGH = 2.6;
	/** How many spots of its path a firefly remembers for its trail. */
	static final int FIREFLY_SPOTS = 12;
	/** The most a stirred firefly swerves, either way, in radians. */
	static final double FIREFLY_SWERVE = 1;

	/** Which of a furnace's streams makes haze. */
	static final int HAZE_STREAM = 0;
	/** Which stream makes the warm glow over a furnace. */
	static final int WARM_STREAM = 1;
	/** How many ribbons of haze rise a second in the HD look. */
	static final double HAZE_DETAILED = 4.5;
	/** How many ribbons of haze rise a second in the Low look. */
	static final double HAZE_LOW = 2;
	/** How far either side of the spot along x haze rises. */
	static final double HAZE_SPREAD_X = 40;
	/** How far either side of the spot along y haze rises. */
	static final double HAZE_SPREAD_Y = 20;
	/** How fast haze rises. */
	static final double HAZE_UP = 40;
	/** The shortest life of haze, in seconds. */
	static final double HAZE_LIFE_LOW = 1.6;
	/** The longest life of haze, in seconds. */
	static final double HAZE_LIFE_HIGH = 2.3;
	/** The least haze wavers, in local units at its top. */
	static final double HAZE_SWAY_LOW = 5;
	/** The most haze wavers, in local units at its top. */
	static final double HAZE_SWAY_HIGH = 9;
	/** The shortest ribbon of haze, in local units. */
	static final double HAZE_HEIGHT_LOW = 80;
	/** The tallest ribbon of haze, in local units. */
	static final double HAZE_HEIGHT_HIGH = 110;
	/** The narrowest ribbon of haze, in pixels at a scale of 1. */
	static final double HAZE_BREADTH_LOW = 2.6;
	/** The widest ribbon of haze, in pixels at a scale of 1. */
	static final double HAZE_BREADTH_HIGH = 3.6;
	/** The faintest ribbon of haze. */
	static final double HAZE_ALPHA_LOW = 0.16;
	/** The strongest ribbon of haze. */
	static final double HAZE_ALPHA_HIGH = 0.24;
	/** The colour of haze. */
	static final int HAZE_RGB = 0xFFF1DA;
	/** How many warm glows rise over a furnace a second, in the HD look. */
	static final double WARM_GLOWS = 1.2;
	/** How far either side of the spot along x a warm glow rises. */
	static final double WARM_SPREAD_X = 30;
	/** How far either side of the spot along y a warm glow rises. */
	static final double WARM_SPREAD_Y = 15;
	/** How far above the spot a warm glow starts. */
	static final double WARM_LIFT = 3;
	/** How fast a warm glow rises. */
	static final double WARM_UP = 50;
	/** The life of a warm glow, in seconds. */
	static final double WARM_LIFE = 2.2;
	/** The radius a warm glow starts at. */
	static final double WARM_START = 20;
	/** The radius a warm glow grows to. */
	static final double WARM_END = 60;
	/** How strong a warm glow is. */
	static final double WARM_ALPHA = 0.06;
	/** The colour of a warm glow. */
	static final int WARM_RGB = 0xFFC890;
	/** How much of its life a warm glow takes to fade in. */
	static final double WARM_FADE_IN = 0.3;
	/** Where in its life a warm glow starts to fade out. */
	static final double WARM_FADE_OUT_FROM = 0.5;
	/** How many flames lick out of a furnace a second, in the HD look. */
	static final double LICKS_PER_SECOND = 9;
	/** How far either side of the middle of the mouth a flame licks out. */
	static final double LICK_SPREAD = 22;
	/** The least upward speed of a lick of flame. */
	static final double LICK_UP_LOW = 40;
	/** The most upward speed of a lick of flame. */
	static final double LICK_UP_HIGH = 80;
	/** The gravity on a lick of flame (below 0, so it speeds up as it rises). */
	static final double LICK_GRAVITY = -40;
	/** The shortest life of a lick of flame, in seconds. */
	static final double LICK_LIFE_LOW = 0.3;
	/** The longest life of a lick of flame, in seconds. */
	static final double LICK_LIFE_HIGH = 0.5;
	/** The smallest lick of flame at birth, in local units. */
	static final double LICK_SIZE_LOW = 5;
	/** The biggest lick of flame at birth, in local units. */
	static final double LICK_SIZE_HIGH = 8;
	/** How many puffs of smoke leave a chimney a second, in the HD look. */
	static final double CHIMNEY_PUFFS = 1.1;
	/** How far either side of the chimney a puff starts. */
	static final double CHIMNEY_SPREAD = 6;
	/** The least upward speed of chimney smoke. */
	static final double CHIMNEY_UP_LOW = 40;
	/** The most upward speed of chimney smoke. */
	static final double CHIMNEY_UP_HIGH = 55;
	/** The air drag on chimney smoke. */
	static final double CHIMNEY_DRAG = 0.2;
	/** The wind on chimney smoke. */
	static final double CHIMNEY_WIND = 6;
	/** The shortest life of chimney smoke, in seconds. */
	static final double CHIMNEY_LIFE_LOW = 2.5;
	/** The longest life of chimney smoke, in seconds. */
	static final double CHIMNEY_LIFE_HIGH = 3.2;
	/** The radius chimney smoke starts at. */
	static final double CHIMNEY_START = 8;
	/** The radius chimney smoke grows to. */
	static final double CHIMNEY_END = 40;
	/** How strong chimney smoke is. */
	static final double CHIMNEY_ALPHA = 0.16;
	/** How many sparks fly out of a furnace when a bar is smelted. */
	static final int SMELT_SPARKS = 10;
	/** How far above the sparks a smelt's embers start. */
	static final double SMELT_EMBER_LIFT = 14;
	/** How many embers a smelt lifts. */
	static final int SMELT_EMBERS = 4;
	/** How many ribbons of haze billow out of a furnace when a bar is smelted. */
	static final int SMELT_HAZE = 4;
	/** How far either side of the mouth a smelt's haze rises. */
	static final double SMELT_HAZE_SPREAD = 24;
	/** How far above the sparks a smelt's haze starts. */
	static final double SMELT_HAZE_LIFT = 26;
	/** How fast a smelt's haze rises. */
	static final double SMELT_HAZE_UP = 60;
	/** The shortest life of a smelt's haze, in seconds. */
	static final double SMELT_HAZE_LIFE_LOW = 1.2;
	/** The longest life of a smelt's haze, in seconds. */
	static final double SMELT_HAZE_LIFE_HIGH = 1.6;
	/** The shortest ribbon of a smelt's haze, in local units. */
	static final double SMELT_HAZE_HEIGHT_LOW = 60;
	/** The tallest ribbon of a smelt's haze, in local units. */
	static final double SMELT_HAZE_HEIGHT_HIGH = 90;
	/** The width of a smelt's haze, in pixels at a scale of 1. */
	static final double SMELT_HAZE_BREADTH = 3;

	/** The life of the glint at the tip of a dark altar, in seconds. */
	static final double INK_GLINT_LIFE = 0.5;
	/** The size of the glint at the tip of a dark altar. */
	static final double INK_GLINT_SIZE = 9;
	/** The colour of the glint at the tip of a dark altar. */
	static final int INK_GLINT_RGB = 0xC9A8FF;
	/** How fast the glint at the tip of a dark altar turns, in radians per second. */
	static final double INK_GLINT_SPIN = 1.2;
	/** The radius of the dark pool under a dark altar. */
	static final double INK_POOL_RADIUS = 150;
	/** The colour of the dark pool, tendrils and flying ink. */
	static final int INK_DARK_RGB = 0x1a0b24;
	/** How dark the dark pool is. */
	static final double INK_POOL_ALPHA = 0.32;
	/** The life of the dark pool, in seconds. */
	static final double INK_POOL_LIFE = 3.2;
	/** How many blooms of ink spread out (the Low look spreads half). */
	static final int INK_BLOOMS = 20;
	/** How far out from the altar ink blooms start. */
	static final double INK_RADIUS = 30;
	/** The highest an ink bloom starts. */
	static final double INK_HIGHEST = 20;
	/** The least speed outward of an ink bloom. */
	static final double INK_SPEED_LOW = 40;
	/** The most speed outward of an ink bloom. */
	static final double INK_SPEED_HIGH = 95;
	/** The chance an ink bloom rises like a tendril. */
	static final double INK_RISE_CHANCE = 0.25;
	/** The least upward speed of a rising ink bloom. */
	static final double INK_RISE_LOW = 40;
	/** The most upward speed of a rising ink bloom. */
	static final double INK_RISE_HIGH = 80;
	/** The most upward speed of a low ink bloom. */
	static final double INK_LOW_UP = 25;
	/** The most an ink bloom curls, either way, in radians per second. */
	static final double INK_CURL = 2;
	/** The air drag on an ink bloom. */
	static final double INK_DRAG = 0.45;
	/** The shortest life of an ink bloom, in seconds. */
	static final double INK_LIFE_LOW = 2.2;
	/** The longest life of an ink bloom, in seconds. */
	static final double INK_LIFE_HIGH = 3.2;
	/** The radius an ink bloom starts at. */
	static final double INK_START = 6;
	/** The least radius an ink bloom grows to. */
	static final double INK_END_LOW = 26;
	/** The most radius an ink bloom grows to. */
	static final double INK_END_HIGH = 46;
	/** How strong an ink bloom is. */
	static final double INK_ALPHA = 0.42;
	/** How many tendrils curl out (the Low look sends half). */
	static final int TENDRIL_COUNT = 10;
	/** How far out from the altar a tendril starts. */
	static final double TENDRIL_RADIUS = 28;
	/** The lowest a tendril starts. */
	static final double TENDRIL_LOWEST = 4;
	/** The highest a tendril starts. */
	static final double TENDRIL_HIGHEST = 30;
	/** The least speed outward of a tendril, along each of x and y. */
	static final double TENDRIL_SPEED_LOW = 70;
	/** The most speed outward of a tendril, along each of x and y. */
	static final double TENDRIL_SPEED_HIGH = 120;
	/** The most upward speed of a tendril. */
	static final double TENDRIL_UP = 40;
	/** The most a tendril curls, either way, in radians per second. */
	static final double TENDRIL_CURL = 3;
	/** The air drag on a tendril. */
	static final double TENDRIL_DRAG = 0.6;
	/** The shortest life of a tendril, in seconds. */
	static final double TENDRIL_LIFE_LOW = 1.6;
	/** The longest life of a tendril, in seconds. */
	static final double TENDRIL_LIFE_HIGH = 2.4;
	/** How many spots of its path a tendril remembers. */
	static final int TENDRIL_SPOTS = 28;
	/** How many drops of ink splatter, in the HD look. */
	static final int SPLAT_DROPS = 10;
	/** How high a drop of ink starts. */
	static final double SPLAT_HEIGHT = 20;
	/** The least speed outward of a drop of ink. */
	static final double SPLAT_SPEED_LOW = 80;
	/** The most speed outward of a drop of ink. */
	static final double SPLAT_SPEED_HIGH = 170;
	/** The least upward speed of a drop of ink. */
	static final double SPLAT_UP_LOW = 80;
	/** The most upward speed of a drop of ink. */
	static final double SPLAT_UP_HIGH = 150;
	/** The gravity on a drop of ink. */
	static final double SPLAT_GRAVITY = 900;
	/** The shortest life of a drop of ink and its stain, in seconds. */
	static final double SPLAT_LIFE_LOW = 2;
	/** The longest life of a drop of ink and its stain, in seconds. */
	static final double SPLAT_LIFE_HIGH = 2.8;
	/** The smallest drop of ink. */
	static final double SPLAT_SIZE_LOW = 2;
	/** The biggest drop of ink. */
	static final double SPLAT_SIZE_HIGH = 3.5;
	/** How many violet wisps fly out (the Low look sends half). */
	static final int INK_WISPS = 8;
	/** How far out from the altar a wisp starts. */
	static final double WISP_RADIUS = 32;
	/** The lowest a wisp starts. */
	static final double WISP_LOWEST = 5;
	/** The highest a wisp starts. */
	static final double WISP_HIGHEST = 40;
	/** How fast a wisp flies out. */
	static final double WISP_SPEED = 90;
	/** The least upward speed of a wisp. */
	static final double WISP_UP_LOW = 10;
	/** The most upward speed of a wisp. */
	static final double WISP_UP_HIGH = 40;
	/** The most a wisp curls, either way, in radians per second. */
	static final double WISP_CURL = 2.5;
	/** The air drag on a wisp. */
	static final double WISP_DRAG = 0.4;
	/** The life of a wisp, in seconds. */
	static final double WISP_LIFE = 1.6;
	/** The colour of a wisp. */
	static final int WISP_RGB = 0xA77BFF;
	/** How many spots of its path a wisp remembers. */
	static final int WISP_SPOTS = 10;
	/** How many blooms of ink trickle out a second, in the HD look. */
	static final double TRICKLES_PER_SECOND = 0.8;
	/** How high a trickle of ink starts. */
	static final double TRICKLE_HEIGHT = 2;
	/** How fast a trickle of ink spreads out. */
	static final double TRICKLE_SPEED = 15;
	/** The most a trickle of ink curls, either way, in radians per second. */
	static final double TRICKLE_CURL = 1;
	/** The shortest life of a trickle of ink, in seconds. */
	static final double TRICKLE_LIFE_LOW = 2;
	/** The longest life of a trickle of ink, in seconds. */
	static final double TRICKLE_LIFE_HIGH = 3;
	/** The radius a trickle of ink grows to. */
	static final double TRICKLE_END = 22;
	/** How strong a trickle of ink is. */
	static final double TRICKLE_ALPHA = 0.22;

	/** The engine these recipes fire into. */
	private final HdEffects effects;
	/**
	 * Where a recipe's look settings go when the cap is full and nothing was added; never drawn, so writes to it
	 * are harmless and the recipes need no null checks for their looks.
	 */
	private final HdLook spare = new HdLook();

	/**
	 * WHAT: The recipes for one HD engine.
	 * FUNCTION: Keeps the engine.
	 * WHY: HdEffects owns one, so its behaviours (a fish diving back in) can splash too.
	 * PRE: effects is not null.
	 * POST: Ready.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	HdRecipes(HdEffects effects)
	{
		this.effects = effects;
	}

	/**
	 * WHAT: Forge sparks thrown all round a spot.
	 * FUNCTION: count(n) sparks fly out at random headings and speeds, cooling along FORGE_RAMP; they bounce once and
	 * scorch where they die. In the HD look a fifth fork and a fifth crackle.
	 * WHY: A hammer on hot metal.
	 * PRE: Client thread; the spot in local units; n is 0 or more.
	 * POST: The sparks are added, as far as the cap allows.
	 * RETURN: Nothing.
	 * THROWS: IllegalArgumentException if the spot isn't real numbers or n is below 0.
	 */
	public void sparks(double x, double y, double z, int n)
	{
		spot(x, y, z);
		Checks.atLeast(n, 0, "n");
		sparkBurst(x, y, z, n, false, 0);
	}

	/**
	 * WHAT: Forge sparks thrown one way from a spot.
	 * FUNCTION: As sparks(), but each flies within SPARK_HEADING_SPREAD of the heading at a gentler speed.
	 * WHY: Sparks out of a furnace's mouth.
	 * PRE: As sparks(); heading in radians.
	 * POST: As sparks().
	 * RETURN: Nothing.
	 * THROWS: IllegalArgumentException if the spot or heading isn't real numbers or n is below 0.
	 */
	public void sparksToward(double x, double y, double z, int n, double heading)
	{
		spot(x, y, z);
		Checks.finite(heading, "heading");
		Checks.atLeast(n, 0, "n");
		sparkBurst(x, y, z, n, true, heading);
	}

	/**
	 * WHAT: Embers lifting from a spot.
	 * FUNCTION: count(n) embers drift up and away, flickering, each with a short trail.
	 * WHY: Forges, fires and furnaces.
	 * PRE: As sparks().
	 * POST: The embers are added, as far as the cap allows.
	 * RETURN: Nothing.
	 * THROWS: IllegalArgumentException if the spot isn't real numbers or n is below 0.
	 */
	public void embers(double x, double y, double z, int n)
	{
		spot(x, y, z);
		Checks.atLeast(n, 0, "n");
		if (n == 0)
		{
			return;
		}
		for (int i = 0; i < effects.count(n); i++)
		{
			Particle<HdKind> p = effects.add(HdKind.EMBER, x + effects.between(-EMBER_SPREAD_X, EMBER_SPREAD_X),
				y + effects.between(-EMBER_SPREAD_Y, EMBER_SPREAD_Y), z, effects.between(-EMBER_DRIFT, EMBER_DRIFT),
				effects.between(-EMBER_DRIFT, EMBER_DRIFT), effects.between(EMBER_UP_LOW, EMBER_UP_HIGH),
				EMBER_GRAVITY, effects.between(EMBER_LIFE_LOW, EMBER_LIFE_HIGH), EMBER_RGB, EMBER_SIZE);
			drag(p, EMBER_DRAG);
			HdEffects.remember(p, EMBER_PATH_SPOTS);
			lookOf(p).flicker = effects.between(EMBER_FLICKER_LOW, EMBER_FLICKER_HIGH);
		}
	}

	/**
	 * WHAT: A hammer hitting hot metal on an anvil.
	 * FUNCTION: A white-hot flash, a turning glint and a ring on the bar; FORGE_SPARKS sparks all round and
	 * FORGE_EMBERS embers; in the HD look two wisps of smoke.
	 * WHY: Smithing. The bar's own glow is the plugin's to draw.
	 * PRE: Client thread; (x, y, z) is where the hammer meets the bar.
	 * POST: The effect is added, as far as the cap allows.
	 * RETURN: Nothing.
	 * THROWS: IllegalArgumentException if the spot isn't real numbers.
	 */
	public void forgeHit(double x, double y, double z)
	{
		spot(x, y, z);
		flash(x, y, z, FORGE_FLASH_LIFE, FORGE_FLASH_SIZE, FORGE_FLASH_RGB, 1);
		glint(x, y, z + FORGE_GLINT_LIFT, 0, 0, 0, FORGE_GLINT_LIFE, FORGE_GLINT_SIZE, FORGE_GLINT_RGB,
			FORGE_GLINT_SPIN);
		Particle<HdKind> ring = ring(x, y, z - FORGE_RING_DROP, FORGE_RING_START, FORGE_RING_END, FORGE_RING_LIFE,
			FORGE_RING_ALPHA, FORGE_RING_RGB);
		lookOf(ring).line = FORGE_RING_LINE;
		sparkBurst(x, y, z, FORGE_SPARKS, false, 0);
		embers(x, y, z, FORGE_EMBERS);
		if (!effects.isDetailed())
		{
			return;
		}
		for (int i = 0; i < FORGE_SMOKE_PUFFS; i++)
		{
			Particle<HdKind> p = puff(HdKind.SMOKE, x + effects.between(-FORGE_SMOKE_SPREAD_X, FORGE_SMOKE_SPREAD_X),
				y + effects.between(-FORGE_SMOKE_SPREAD_Y, FORGE_SMOKE_SPREAD_Y), z + FORGE_GLINT_LIFT, 0, 0,
				effects.between(FORGE_SMOKE_UP_LOW, FORGE_SMOKE_UP_HIGH),
				effects.between(FORGE_SMOKE_LIFE_LOW, FORGE_SMOKE_LIFE_HIGH), SMOKE_RAMP.at(0), FORGE_SMOKE_START,
				FORGE_SMOKE_END, FORGE_SMOKE_ALPHA);
			drag(p, FORGE_SMOKE_DRAG);
			HdLook look = lookOf(p);
			look.ramp = SMOKE_RAMP;
			look.fadeIn = SLOW_FADE_IN;
			look.fadeOutFrom = FORGE_SMOKE_FADE_OUT_FROM;
			look.wind = FORGE_SMOKE_WIND;
		}
	}

	/**
	 * WHAT: A pickaxe biting into a rock.
	 * FUNCTION: A flash and cracks where it hits; a few sparks; ROCK_SHARDS shards tumbling out along the heading
	 * (the first ROCK_ORE_SHARDS in the ore's colour), bouncing and kicking up dust; grit; rolling dust; a ring on the
	 * ground; in the HD look a wave of dust rolling out.
	 * WHY: Mining. The nugget for ore actually mined is oreNugget(), fired when the ore arrives.
	 * PRE: Client thread; (x, y, z) is where the pick meets the rock; heading points out of the rock face, toward the
	 * miner; oreRgb is the ore's own colour, 0xRRGGBB, the same one oreNugget() takes (0xB86A34 for the preview's
	 * copper). Ore shards are shaded from it, a little darker, so one colour serves any ore.
	 * POST: The effect is added, as far as the cap allows.
	 * RETURN: Nothing.
	 * THROWS: IllegalArgumentException if the spot or heading isn't real numbers.
	 */
	public void rockHit(double x, double y, double z, double heading, int oreRgb)
	{
		spot(x, y, z);
		Checks.finite(heading, "heading");
		boolean detailed = effects.isDetailed();
		flash(x, y, z, ROCK_FLASH_LIFE, ROCK_FLASH_SIZE, ROCK_FLASH_RGB, 1);
		Particle<HdKind> crack = effects.still(HdKind.CRACK, x, y, z, ROCK_CRACK_LIFE, WHITE_RGB, 1);
		lookOf(crack).cracks = cracks(detailed ? ROCK_CRACKS_DETAILED : ROCK_CRACKS_LOW);
		for (int i = 0; i < effects.count(ROCK_SPARKS); i++)
		{
			double out = effects.between(ROCK_SPARK_OUT_LOW, ROCK_SPARK_OUT_HIGH);
			double side = effects.between(-ROCK_SPARK_SIDEWAYS, ROCK_SPARK_SIDEWAYS);
			spark(x, y, z, forwardX(heading, out, side), forwardY(heading, out, side),
				effects.between(ROCK_SPARK_UP_LOW, ROCK_SPARK_UP_HIGH), ROCK_SPARK_GRAVITY, ROCK_SPARK_DRAG,
				effects.between(ROCK_SPARK_LIFE_LOW, ROCK_SPARK_LIFE_HIGH), ROCK_SPARK_SIZE, CHIP_SPARK_RAMP,
				ROCK_SPARK_LINE);
		}
		int oreChip = Colours.shade(oreRgb, ORE_CHIP_SHADE);
		for (int i = 0; i < effects.count(ROCK_SHARDS); i++)
		{
			boolean ore = i < ROCK_ORE_SHARDS;
			rockShard(x, y, z, heading, ore ? oreChip : ROCK_FACE_RGB,
				ore ? Colours.shade(oreChip, ORE_BACK_SHADE) : ROCK_BACK_RGB);
		}
		for (int i = 0; i < effects.count(ROCK_GRIT); i++)
		{
			double angle = heading + effects.between(-ROCK_GRIT_SPREAD, ROCK_GRIT_SPREAD);
			double speed = effects.between(ROCK_GRIT_SPEED_LOW, ROCK_GRIT_SPEED_HIGH);
			effects.add(HdKind.GRIT, x, y, z, Math.cos(angle) * speed, Math.sin(angle) * speed,
				effects.between(ROCK_GRIT_UP_LOW, ROCK_GRIT_UP_HIGH), ROCK_GRAVITY, ROCK_GRIT_LIFE,
				effects.pick(GRIT_DARK_RGB, GRIT_MIDDLE_RGB, GRIT_LIGHT_RGB),
				effects.between(ROCK_GRIT_SIZE_LOW, ROCK_GRIT_SIZE_HIGH));
		}
		for (int i = 0; i < effects.count(ROCK_DUST_PUFFS); i++)
		{
			rockDust(x, y, heading);
		}
		double ringX = x - Math.cos(heading) * ROCK_RING_BACK;
		double ringY = y - Math.sin(heading) * ROCK_RING_BACK;
		ring(ringX, ringY, 0, ROCK_RING_START, ROCK_RING_END, ROCK_RING_LIFE, ROCK_RING_ALPHA, ROCK_RING_RGB);
		if (detailed)
		{
			effects.later(ROCK_WAVE_DELAY, () -> dustWave(ringX, ringY));
		}
	}

	/**
	 * WHAT: A nugget of ore flying out of the rock, glinting, then lying where it lands.
	 * FUNCTION: One NUGGET, thrown out along the heading, tumbling, bouncing twice, sparkling in the HD look.
	 * WHY: Mining, fired when ore actually arrives in the inventory, not on every swing.
	 * PRE: As rockHit().
	 * POST: The nugget is added, unless the cap is full.
	 * RETURN: Nothing.
	 * THROWS: IllegalArgumentException if the spot or heading isn't real numbers.
	 */
	public void oreNugget(double x, double y, double z, double heading, int oreRgb)
	{
		spot(x, y, z);
		Checks.finite(heading, "heading");
		double out = effects.between(NUGGET_OUT_LOW, NUGGET_OUT_HIGH);
		double side = effects.between(-NUGGET_SIDEWAYS, NUGGET_SIDEWAYS);
		Particle<HdKind> p = effects.add(HdKind.NUGGET, x, y, z + NUGGET_LIFT, forwardX(heading, out, side),
			forwardY(heading, out, side), NUGGET_UP, NUGGET_GRAVITY, NUGGET_LIFE, oreRgb, 1);
		drag(p, NUGGET_DRAG);
		tumble(p, effects.between(-NUGGET_SPIN, NUGGET_SPIN), effects.between(NUGGET_FLIP_LOW, NUGGET_FLIP_HIGH));
		bounces(p, NUGGET_BOUNCES, NUGGET_BOUNCE_KEEP, HALF_SKID_KEEP);
		HdLook look = lookOf(p);
		look.outline = shard(NUGGET_SIZE);
		look.backRgb = Colours.shade(oreRgb, ORE_BACK_SHADE);
		look.shadow = NUGGET_SHADOW;
	}

	/**
	 * WHAT: An axe biting into a tree.
	 * FUNCTION: A puff of sawdust; WOOD_CHIPS chips (some thin splinters, some with bark and grain) tumbling out
	 * along the heading and kicking up dust as they bounce; flakes of bark; drifting sawdust.
	 * WHY: Woodcutting. Leaves shaken loose are fallingLeaves(), for the plugin to fire now and then.
	 * PRE: Client thread; (x, y, z) is where the axe meets the trunk; heading points out of the trunk,
	 * toward the woodcutter.
	 * POST: The effect is added, as far as the cap allows.
	 * RETURN: Nothing.
	 * THROWS: IllegalArgumentException if the spot or heading isn't real numbers.
	 */
	public void woodChop(double x, double y, double z, double heading)
	{
		spot(x, y, z);
		Checks.finite(heading, "heading");
		double cos = Math.cos(heading);
		double sin = Math.sin(heading);
		Particle<HdKind> cloud = puff(HdKind.SMOKE, x + cos * WOOD_PUFF_OUT, y + sin * WOOD_PUFF_OUT, z,
			cos * WOOD_PUFF_SPEED, sin * WOOD_PUFF_SPEED, WOOD_PUFF_UP, WOOD_PUFF_LIFE, SAWDUST_RGB, WOOD_PUFF_START,
			WOOD_PUFF_END, WOOD_PUFF_ALPHA);
		drag(cloud, WOOD_PUFF_DRAG);
		fades(cloud, WOOD_PUFF_FADE_IN, QUICK_FADE_OUT_FROM);
		for (int i = 0; i < effects.count(WOOD_CHIPS); i++)
		{
			woodChip(x, y, z, heading);
		}
		for (int i = 0; i < effects.count(BARK_FLAKES); i++)
		{
			double angle = heading + effects.between(-BARK_SPREAD, BARK_SPREAD);
			double speed = effects.between(BARK_SPEED_LOW, BARK_SPEED_HIGH);
			Particle<HdKind> p = effects.add(HdKind.CHIP, x, y, z, Math.cos(angle) * speed, Math.sin(angle) * speed,
				effects.between(BARK_UP_LOW, BARK_UP_HIGH), WOOD_GRAVITY,
				effects.between(WOOD_CHIP_LIFE_LOW, WOOD_CHIP_LIFE_HIGH), BARK_FACE_RGB, 1);
			drag(p, BARK_DRAG);
			tumble(p, effects.between(-BARK_SPIN, BARK_SPIN), effects.between(BARK_FLIP_LOW, BARK_FLIP_HIGH));
			bounces(p, BARK_BOUNCES, BARK_BOUNCE_KEEP, HALF_SKID_KEEP);
			HdLook look = lookOf(p);
			look.outline = shard(effects.between(BARK_SIZE_LOW, BARK_SIZE_HIGH));
			look.backRgb = BARK_BACK_RGB;
			look.shadow = BARK_SHADOW;
		}
		for (int i = 0; i < effects.count(SAWDUST_MOTES); i++)
		{
			double angle = heading + effects.between(-SAWDUST_SPREAD, SAWDUST_SPREAD);
			double speed = effects.between(SAWDUST_SPEED_LOW, SAWDUST_SPEED_HIGH);
			Particle<HdKind> p = effects.add(HdKind.DUST, x, y, z, Math.cos(angle) * speed, Math.sin(angle) * speed,
				effects.between(SAWDUST_UP_LOW, SAWDUST_UP_HIGH), SAWDUST_GRAVITY,
				effects.between(SAWDUST_LIFE_LOW, SAWDUST_LIFE_HIGH),
				effects.pick(SAWDUST_MIDDLE_RGB, SAWDUST_DARK_RGB, SAWDUST_LIGHT_RGB),
				effects.between(DUST_SIZE_LOW, DUST_SIZE_HIGH));
			drag(p, SAWDUST_DRAG);
			effects.sway(p, effects.between(SAWDUST_SWAY_RATE_LOW, SAWDUST_SWAY_RATE_HIGH),
				effects.between(SAWDUST_SWAY_LOW, SAWDUST_SWAY_HIGH));
		}
	}

	/**
	 * WHAT: A couple of leaves shaken loose, rocking and swaying down to the ground.
	 * FUNCTION: count(LEAF_COUNT) leaves start round the tree near the canopy height and drift down, rocking, flipping
	 * and swaying, with soft shadows; they lie a while, then fade.
	 * WHY: Woodcutting, every other swing or so, as the plugin chooses.
	 * PRE: Client thread; (x, y) is the tree's middle; z is the height of its canopy.
	 * POST: The leaves are added, as far as the cap allows.
	 * RETURN: Nothing.
	 * THROWS: IllegalArgumentException if the spot isn't real numbers.
	 */
	public void fallingLeaves(double x, double y, double z)
	{
		spot(x, y, z);
		for (int i = 0; i < effects.count(LEAF_COUNT); i++)
		{
			Particle<HdKind> p = effects.add(HdKind.LEAF, x + effects.between(-LEAF_SPREAD_X, LEAF_SPREAD_X),
				y + effects.between(-LEAF_SPREAD_Y, LEAF_SPREAD_Y), z + effects.between(-LEAF_SPREAD_Z, LEAF_SPREAD_Z),
				0, 0, LEAF_FALL, LEAF_GRAVITY, effects.between(LEAF_LIFE_LOW, LEAF_LIFE_HIGH),
				effects.pick(LEAF_MIDDLE_RGB, LEAF_LIGHT_RGB, LEAF_DARK_RGB),
				effects.between(LEAF_SIZE_LOW, LEAF_SIZE_HIGH));
			drag(p, LEAF_DRAG);
			tumble(p, effects.between(-LEAF_SPIN, LEAF_SPIN), effects.between(LEAF_FLIP_LOW, LEAF_FLIP_HIGH));
			effects.sway(p, effects.between(LEAF_SWAY_RATE_LOW, LEAF_SWAY_RATE_HIGH),
				effects.between(LEAF_SWAY_LOW, LEAF_SWAY_HIGH));
			shadow(p, LEAF_SHADOW, LEAF_SHADOW_ALPHA);
		}
	}

	/**
	 * WHAT: A campfire burning, for one frame.
	 * FUNCTION: Adds what's due this frame: tongues of flame, rolling smoke that leans with the wind, embers, and in
	 * the HD look ash, each at its own rate per second.
	 * WHY: Firemaking and Cooking. Call it every frame the fire is in view; firelight() draws its light.
	 * PRE: Client thread; rates is kept by the plugin for this fire alone; (x, y, z) is the base of the fire; dt is
	 * the frame's seconds.
	 * POST: This frame's flames, smoke and embers are added, as far as the cap allows.
	 * RETURN: Nothing.
	 * THROWS: NullPointerException if rates is null; IllegalArgumentException if the spot or dt isn't real numbers.
	 */
	public void campfire(Rates rates, double x, double y, double z, double dt)
	{
		Checks.notNull(rates, "rates");
		spot(x, y, z);
		Checks.finite(dt, "dt");
		boolean detailed = effects.isDetailed();
		for (int i = rates.due(FLAME_STREAM, dt, detailed ? CAMPFIRE_FLAMES_DETAILED : CAMPFIRE_FLAMES_LOW); i > 0; i--)
		{
			double angle = effects.between(0, Particles.FULL_CIRCLE);
			double reach = Math.sqrt(effects.between(0, 1)) * CAMPFIRE_FLAME_REACH;
			flame(x + Math.cos(angle) * reach, y + Math.sin(angle) * reach,
				z + effects.between(CAMPFIRE_FLAME_LOWEST, CAMPFIRE_FLAME_HIGHEST), effects.between(-FLAME_DRIFT,
				FLAME_DRIFT), effects.between(CAMPFIRE_FLAME_UP_LOW, CAMPFIRE_FLAME_UP_HIGH), CAMPFIRE_FLAME_GRAVITY,
				effects.between(CAMPFIRE_FLAME_LIFE_LOW, CAMPFIRE_FLAME_LIFE_HIGH),
				effects.between(CAMPFIRE_FLAME_SIZE_LOW, CAMPFIRE_FLAME_SIZE_HIGH));
		}
		for (int i = rates.due(SMOKE_STREAM, dt, detailed ? CAMPFIRE_SMOKE_DETAILED : CAMPFIRE_SMOKE_LOW); i > 0; i--)
		{
			campfireSmoke(x, y, z);
		}
		for (int i = rates.due(EMBER_STREAM, dt, detailed ? CAMPFIRE_EMBERS_DETAILED : CAMPFIRE_EMBERS_LOW); i > 0;
			i--)
		{
			Particle<HdKind> p = effects.add(HdKind.EMBER,
				x + effects.between(-CAMPFIRE_EMBER_SPREAD, CAMPFIRE_EMBER_SPREAD),
				y + effects.between(-CAMPFIRE_EMBER_SPREAD, CAMPFIRE_EMBER_SPREAD), z + CAMPFIRE_EMBER_LIFT,
				effects.between(-CAMPFIRE_EMBER_DRIFT, CAMPFIRE_EMBER_DRIFT),
				effects.between(-CAMPFIRE_EMBER_DRIFT, CAMPFIRE_EMBER_DRIFT),
				effects.between(CAMPFIRE_EMBER_UP_LOW, CAMPFIRE_EMBER_UP_HIGH), CAMPFIRE_EMBER_GRAVITY,
				effects.between(CAMPFIRE_EMBER_LIFE_LOW, CAMPFIRE_EMBER_LIFE_HIGH), CAMPFIRE_EMBER_RGB,
				CAMPFIRE_EMBER_SIZE);
			drag(p, CAMPFIRE_EMBER_DRAG);
			HdEffects.remember(p, CAMPFIRE_EMBER_SPOTS);
			lookOf(p).flicker = effects.between(EMBER_FLICKER_LOW, EMBER_FLICKER_HIGH);
		}
		if (detailed)
		{
			for (int i = rates.due(ASH_STREAM, dt, CAMPFIRE_ASH); i > 0; i--)
			{
				campfireAsh(x, y, z);
			}
		}
	}

	/**
	 * WHAT: A fire's light on the ground round it and its glow, flickering.
	 * FUNCTION: A ground glow of FIRELIGHT_RADIUS and a glow just above the fire, both flickering on two waves of
	 * the engine's clock.
	 * WHY: Makes the fire light its surroundings. Draw it before the particles, under them.
	 * PRE: Client thread, while rendering; (x, y, z) is the base of the fire.
	 * POST: Drawn; g's settings are as they were.
	 * RETURN: Nothing.
	 * THROWS: NullPointerException if g is null.
	 */
	public void firelight(Graphics2D g, double x, double y, double z)
	{
		Checks.notNull(g, "g");
		double clock = effects.getParticles().getClock();
		double flicker = Math.sin(clock * FIRELIGHT_SLOW_RATE) * FIRELIGHT_SLOW_SWING
			+ Math.sin(clock * FIRELIGHT_FAST_RATE) * FIRELIGHT_FAST_SWING;
		HdPainter painter = effects.getPainter();
		painter.groundGlow(g, x, y, 0, FIRELIGHT_RADIUS, FIRELIGHT_RGB, FIRELIGHT_ALPHA + flicker);
		Point2D glow = painter.project(x, y, z + FIRE_GLOW_LIFT);
		if (glow != null)
		{
			painter.light(g, glow.getX(), glow.getY(),
				FIRE_GLOW_RADIUS * painter.scaleAt(x, y, z + FIRE_GLOW_LIFT, glow.getX(), glow.getY()), FIRE_GLOW_RGB,
				FIRE_GLOW_ALPHA + FIRE_GLOW_FLICKER * flicker);
		}
	}

	/**
	 * WHAT: Food sizzling on a fire.
	 * FUNCTION: SIZZLE_STEAM plumes of steam rise over SIZZLE_STEAM_DELAY seconds, twisting as they go, and a
	 * few sparks spit.
	 * WHY: Cooking, as food is cooked or burnt.
	 * PRE: Client thread; (x, y, z) is the food on the fire.
	 * POST: The effect is added, as far as the cap allows (the plumes over the next moment).
	 * RETURN: Nothing.
	 * THROWS: IllegalArgumentException if the spot isn't real numbers.
	 */
	public void sizzle(double x, double y, double z)
	{
		spot(x, y, z);
		for (int i = 0; i < effects.count(SIZZLE_STEAM); i++)
		{
			effects.later(effects.between(0, SIZZLE_STEAM_DELAY), () -> steam(x, y, z));
		}
		for (int i = 0; i < effects.count(SIZZLE_SPARKS); i++)
		{
			spark(x + effects.between(-SIZZLE_SPARK_SPREAD, SIZZLE_SPARK_SPREAD),
				y + effects.between(-SIZZLE_SPARK_SPREAD, SIZZLE_SPARK_SPREAD), z,
				effects.between(-SIZZLE_SPARK_SCATTER, SIZZLE_SPARK_SCATTER),
				effects.between(-SIZZLE_SPARK_SCATTER, SIZZLE_SPARK_SCATTER),
				effects.between(SIZZLE_SPARK_UP_LOW, SIZZLE_SPARK_UP_HIGH), LIGHT_SPARK_GRAVITY, SIZZLE_SPARK_DRAG,
				effects.between(SIZZLE_SPARK_LIFE_LOW, SIZZLE_SPARK_LIFE_HIGH), SIZZLE_SPARK_SIZE, SIZZLE_RAMP,
				SIZZLE_SPARK_LINE);
		}
	}

	/**
	 * WHAT: A splash on water.
	 * FUNCTION: A crown of drops and a spray, a jet a moment later for a big splash, foam (and in the HD look puffs of
	 * foam rolling out), three waves spreading, and in the HD look glints on the water. Each drop leaves a ripple
	 * where it lands. Size scales the drops, their height and (for 0.9 and up) adds the jet.
	 * WHY: Fishing, and anything falling in water.
	 * PRE: Client thread; (x, y) on the water; size above 0, about 1 for a full splash.
	 * POST: The effect is added, as far as the cap allows (the jet and waves over the next moment).
	 * RETURN: Nothing.
	 * THROWS: IllegalArgumentException if the spot isn't real numbers or size isn't above 0.
	 */
	public void splash(double x, double y, double size)
	{
		spot(x, y, 0);
		Checks.above(size, 0, "size");
		boolean detailed = effects.isDetailed();
		int crown = effects.count(CROWN_DROPS * size);
		for (int i = 0; i < crown; i++)
		{
			double angle = (double) i / crown * Particles.FULL_CIRCLE + effects.between(-CROWN_JITTER, CROWN_JITTER);
			double speed = effects.between(CROWN_SPEED_LOW, CROWN_SPEED_HIGH);
			drop(x + Math.cos(angle) * CROWN_RADIUS, y + Math.sin(angle) * CROWN_RADIUS, Math.cos(angle) * speed,
				Math.sin(angle) * speed, effects.between(CROWN_UP_LOW, CROWN_UP_HIGH) * size,
				effects.between(CROWN_SIZE_LOW, CROWN_SIZE_HIGH), DROP_RGB);
		}
		for (int i = 0; i < effects.count(SPRAY_DROPS * size); i++)
		{
			double angle = effects.between(0, Particles.FULL_CIRCLE);
			double speed = effects.between(SPRAY_SPEED_LOW, SPRAY_SPEED_HIGH);
			drop(x + effects.between(-SPRAY_JITTER, SPRAY_JITTER), y + effects.between(-SPRAY_JITTER, SPRAY_JITTER),
				Math.cos(angle) * speed, Math.sin(angle) * speed, effects.between(SPRAY_UP_LOW, SPRAY_UP_HIGH) * size,
				effects.between(SPRAY_SIZE_LOW, SPRAY_SIZE_HIGH), DROP_RGB);
		}
		if (size >= JET_FROM)
		{
			effects.later(JET_DELAY, () -> jet(x, y));
		}
		Particle<HdKind> foam = puff(HdKind.SMOKE, x, y, FOAM_HEIGHT, 0, 0, 0, FOAM_LIFE, FOAM_RGB, FOAM_START,
			FOAM_END, FOAM_ALPHA);
		fades(foam, FOAM_FADE_IN, FOAM_FADE_OUT_FROM);
		lookOf(foam).litTop = false;
		if (detailed)
		{
			foamPuffs(x, y);
		}
		for (int i = 0; i < SPLASH_WAVES; i++)
		{
			effects.later(i * SPLASH_WAVE_GAP, () -> wave(x, y));
		}
		if (detailed)
		{
			for (int i = 0; i < SPLASH_GLINTS; i++)
			{
				effects.later(effects.between(0, SPLASH_GLINT_DELAY), () -> glint(
					x + effects.between(-SPLASH_GLINT_SPREAD_X, SPLASH_GLINT_SPREAD_X),
					y + effects.between(-SPLASH_GLINT_SPREAD_Y, SPLASH_GLINT_SPREAD_Y), SPLASH_GLINT_HEIGHT, 0, 0, 0,
					SPLASH_GLINT_LIFE, SPLASH_GLINT_SIZE, WHITE_RGB, 0));
			}
		}
	}

	/**
	 * WHAT: A fish leaping out of the water and diving back in.
	 * FUNCTION: A FISH leaps from the spot along the heading, glints at the top of its arc and drips, then dives back
	 * in with a full splash; it leaves the water with a smaller splash.
	 * WHY: Fishing, now and then at a fishing spot or on a catch.
	 * PRE: Client thread; (x, y) on the water; heading in radians.
	 * POST: The effect is added, as far as the cap allows.
	 * RETURN: Nothing.
	 * THROWS: IllegalArgumentException if the spot or heading isn't real numbers.
	 */
	public void fishLeap(double x, double y, double heading)
	{
		spot(x, y, 0);
		Checks.finite(heading, "heading");
		Particle<HdKind> fish = effects.add(HdKind.FISH, x, y, 0, Math.cos(heading) * FISH_SPEED,
			Math.sin(heading) * FISH_SPEED, 0, 0, FISH_LIFE, WHITE_RGB, 1);
		HdLook look = lookOf(fish);
		look.leap = FISH_LEAP;
		look.fall = FISH_FALL;
		look.length = FISH_LENGTH;
		splash(x, y, FISH_LEAP_SPLASH);
	}

	/**
	 * WHAT: Bubbles rising and popping on water, for one frame.
	 * FUNCTION: Adds what's due this frame, within BUBBLE_REACH of the spot; each pops with a ripple.
	 * WHY: Fishing spots. Call it every frame the spot is in view.
	 * PRE: As campfire(), with (x, y) on the water.
	 * POST: This frame's bubbles are added, as far as the cap allows.
	 * RETURN: Nothing.
	 * THROWS: NullPointerException if rates is null; IllegalArgumentException if the spot or dt isn't real numbers.
	 */
	public void bubbles(Rates rates, double x, double y, double dt)
	{
		Checks.notNull(rates, "rates");
		spot(x, y, 0);
		Checks.finite(dt, "dt");
		for (int i = rates.due(0, dt, effects.isDetailed() ? BUBBLES_DETAILED : BUBBLES_LOW); i > 0; i--)
		{
			double angle = effects.between(0, Particles.FULL_CIRCLE);
			double reach = effects.between(0, BUBBLE_REACH);
			effects.still(HdKind.BUBBLE, x + Math.cos(angle) * reach, y + Math.sin(angle) * reach, 0,
				effects.between(BUBBLE_LIFE_LOW, BUBBLE_LIFE_HIGH), WHITE_RGB, 1);
		}
	}

	/**
	 * WHAT: A level up.
	 * FUNCTION: Gold rays above the player (two fans in the HD look) with a light and a turning star, bursts of
	 * light, HELIX_MOTES motes spiralling up round the player shedding glitter, glints twinkling round them over the
	 * next second, two rings on the ground and a warm glow under them. Gold only.
	 * WHY: Level ups and rare moments.
	 * PRE: Client thread; (x, y, z) is the player's feet.
	 * POST: The effect is added, as far as the cap allows (glints and the second ring over the next moment).
	 * RETURN: Nothing.
	 * THROWS: IllegalArgumentException if the spot isn't real numbers.
	 */
	public void levelUp(double x, double y, double z)
	{
		spot(x, y, z);
		double top = z + RAYS_LIFT;
		effects.still(HdKind.RAYS, x, y, top, RAYS_LIFE, RAYS_RGB, 1);
		burstRing(x, y, top, LEVEL_BURST_START, LEVEL_BURST_END, LEVEL_BURST_LIFE, LEVEL_BURST_ALPHA, RAYS_RGB);
		if (effects.isDetailed())
		{
			effects.later(LEVEL_SECOND_BURST_DELAY, () -> burstRing(x, y, top, LEVEL_BURST_START,
				LEVEL_SECOND_BURST_END, LEVEL_SECOND_BURST_LIFE, LEVEL_SECOND_BURST_ALPHA, PALE_GOLD_RGB));
		}
		int motes = effects.count(HELIX_MOTES);
		for (int i = 0; i < motes; i++)
		{
			helixMote(x, y, z, (double) i / motes * Particles.FULL_CIRCLE);
		}
		for (int i = 0; i < effects.count(LEVEL_GLINTS); i++)
		{
			effects.later(effects.between(0, LEVEL_GLINT_DELAY), () -> levelGlint(x, y, z));
		}
		ring(x, y, z, LEVEL_RING_START, LEVEL_RING_END, LEVEL_RING_LIFE, LEVEL_RING_ALPHA, LEVEL_GOLD_RGB);
		effects.later(LEVEL_SECOND_RING_DELAY, () -> ring(x, y, z, LEVEL_RING_START, LEVEL_SECOND_RING_END,
			LEVEL_SECOND_RING_LIFE, LEVEL_SECOND_RING_ALPHA, PALE_GOLD_RGB));
		glow(x, y, z, LEVEL_GLOW_RADIUS, GOLD_GLOW_RGB, LEVEL_GLOW_ALPHA, RAYS_LIFE, HdLook.Envelope.SWELL);
	}

	/**
	 * WHAT: Glints catching on a gem or crystal, for one frame.
	 * FUNCTION: Adds what's due this frame: turning stars in the light colour along the line from the gem's base to
	 * its tip, and in the HD look motes of pale sparkle dust drifting round it. (The preview nudged its glints toward
	 * its fixed camera, and filled a box round its whole cluster with dust; here glints are jittered GEM_GLINT_JITTER
	 * either way, and dust drifts within GEM_DUST_SPREAD of the line, so each crystal of a cluster gets its own.)
	 * WHY: Gem rocks, crystals and Crafting. Face flashes are facetFlash(), which needs the face's corners.
	 * PRE: Client thread; rates is kept by the plugin for this gem alone; the base and tip in local units; glowRgb is
	 * the gem's deep colour and lightRgb its pale glint colour, 0xRRGGBB, as gemBurst() takes them (0x9DB8FF and
	 * 0xE4ECFF for the preview's blue crystals); dt is the frame's seconds.
	 * POST: This frame's glints are added, as far as the cap allows.
	 * RETURN: Nothing.
	 * THROWS: NullPointerException if rates is null; IllegalArgumentException if a spot or dt isn't real numbers.
	 */
	public void gemGlints(Rates rates, double baseX, double baseY, double baseZ, double tipX, double tipY,
		double tipZ, int glowRgb, int lightRgb, double dt)
	{
		Checks.notNull(rates, "rates");
		spot(baseX, baseY, baseZ);
		spot(tipX, tipY, tipZ);
		Checks.finite(dt, "dt");
		boolean detailed = effects.isDetailed();
		for (int i = rates.due(0, dt, detailed ? GEM_GLINTS_DETAILED : GEM_GLINTS_LOW); i > 0; i--)
		{
			double f = effects.between(GEM_GLINT_FROM, GEM_GLINT_TO);
			glint(lerp(baseX, tipX, f) + effects.between(-GEM_GLINT_JITTER, GEM_GLINT_JITTER),
				lerp(baseY, tipY, f) + effects.between(-GEM_GLINT_JITTER, GEM_GLINT_JITTER), lerp(baseZ, tipZ, f), 0,
				0, 0, effects.between(GEM_GLINT_LIFE_LOW, GEM_GLINT_LIFE_HIGH),
				effects.between(GEM_GLINT_SIZE_LOW, GEM_GLINT_SIZE_HIGH), lightRgb,
				effects.between(-GEM_GLINT_SPIN, GEM_GLINT_SPIN));
		}
		if (!detailed)
		{
			return;
		}
		int pale = Colours.blend(lightRgb, glowRgb, GEM_PALE_SHARE);
		for (int i = rates.due(1, dt, GEM_DUST); i > 0; i--)
		{
			double f = effects.between(0, 1);
			Particle<HdKind> p = effects.add(HdKind.GLITTER,
				lerp(baseX, tipX, f) + effects.between(-GEM_DUST_SPREAD, GEM_DUST_SPREAD),
				lerp(baseY, tipY, f) + effects.between(-GEM_DUST_SPREAD, GEM_DUST_SPREAD), lerp(baseZ, tipZ, f), 0, 0,
				effects.between(GEM_DUST_UP_LOW, GEM_DUST_UP_HIGH), 0,
				effects.between(GEM_DUST_LIFE_LOW, GEM_DUST_LIFE_HIGH), pale, 1);
			effects.sway(p, effects.between(GEM_DUST_SWAY_RATE_LOW, GEM_DUST_SWAY_RATE_HIGH),
				effects.between(GEM_DUST_SWAY_LOW, GEM_DUST_SWAY_HIGH));
		}
	}

	/**
	 * WHAT: One face of a gem or crystal flashing.
	 * FUNCTION: A FACET over the corners given (copied), flashing quickly then fading.
	 * WHY: Gems catching the light. The plugin picks a face that faces the camera.
	 * PRE: Client thread; corners holds x, y, z for each of three or more corners in order round the face, in local
	 * units; rgb is the flash colour.
	 * POST: The flash is added, unless the cap is full.
	 * RETURN: Nothing.
	 * THROWS: NullPointerException if corners is null; IllegalArgumentException if it holds fewer than three corners,
	 * a part of one, or numbers that aren't real.
	 */
	public void facetFlash(double[] corners, int rgb)
	{
		Checks.notNull(corners, "corners");
		Checks.atLeast(corners.length, FEWEST_FACE_CORNERS * CORNER_NUMBERS, "corners.length");
		Checks.multipleOf(corners.length, CORNER_NUMBERS, "corners.length");
		double x = 0;
		double y = 0;
		double z = 0;
		for (int i = 0; i < corners.length; i += CORNER_NUMBERS)
		{
			x += Checks.finite(corners[i], "corner x");
			y += Checks.finite(corners[i + 1], "corner y");
			z += Checks.finite(corners[i + 2], "corner z");
		}
		int count = corners.length / CORNER_NUMBERS;
		Particle<HdKind> p = effects.still(HdKind.FACET, x / count, y / count, z / count,
			effects.between(FACET_LIFE_LOW, FACET_LIFE_HIGH), rgb, 1);
		lookOf(p).corners = Arrays.copyOf(corners, corners.length);
	}

	/**
	 * WHAT: A gem being cut, or a crystal struck.
	 * FUNCTION: A soft flash in the gem's deep colour, a burst of light, six glints flying out, and
	 * motes drifting up.
	 * WHY: Crafting and gem rocks.
	 * PRE: Client thread; (x, y, z) is the gem; glowRgb is its deep colour, lightRgb its pale glint colour (0x9DB8FF
	 * and 0xE4ECFF for the preview's blue crystals). Motes start round the gem itself, where the preview's sat a
	 * few units to one side.
	 * POST: The effect is added, as far as the cap allows.
	 * RETURN: Nothing.
	 * THROWS: IllegalArgumentException if the spot isn't real numbers.
	 */
	public void gemBurst(double x, double y, double z, int glowRgb, int lightRgb)
	{
		spot(x, y, z);
		int pale = Colours.blend(lightRgb, glowRgb, GEM_PALE_SHARE);
		flash(x, y, z, GEM_FLASH_LIFE, GEM_FLASH_SIZE, glowRgb, GEM_FLASH_ALPHA);
		burstRing(x, y, z, GEM_BURST_START, GEM_BURST_END, GEM_BURST_LIFE, GEM_BURST_ALPHA, pale);
		for (int i = 0; i < GEM_BURST_GLINTS; i++)
		{
			double angle = (double) i / GEM_BURST_GLINTS * Particles.FULL_CIRCLE;
			glint(x, y, z, Math.cos(angle) * GEM_BURST_GLINT_SPEED, Math.sin(angle) * GEM_BURST_GLINT_SPEED,
				GEM_BURST_GLINT_UP, GEM_BURST_GLINT_LIFE, GEM_BURST_GLINT_SIZE, lightRgb, GEM_BURST_GLINT_SPIN);
		}
		for (int i = 0; i < effects.count(GEM_MOTES); i++)
		{
			mote(x + effects.between(-GEM_MOTE_SPREAD_X, GEM_MOTE_SPREAD_X),
				y + effects.between(-GEM_MOTE_SPREAD_Y, GEM_MOTE_SPREAD_Y),
				z + effects.between(-GEM_MOTE_BELOW, GEM_MOTE_ABOVE), effects.between(-GEM_MOTE_DRIFT, GEM_MOTE_DRIFT),
				effects.between(-GEM_MOTE_DRIFT, GEM_MOTE_DRIFT), effects.between(GEM_MOTE_UP_LOW, GEM_MOTE_UP_HIGH),
				effects.between(GEM_MOTE_LIFE_LOW, GEM_MOTE_LIFE_HIGH), GEM_MOTE_SIZE, pale, GEM_MOTE_SPOTS);
		}
	}

	/**
	 * WHAT: Motes drifting round an idle altar, for one frame.
	 * FUNCTION: Adds what's due this frame: motes circling the altar on curved trails.
	 * WHY: Runecrafting altars. Call it every frame the altar is in view.
	 * PRE: Client thread; rates is kept by the plugin for this altar alone; (x, y, z) is the middle of the altar's
	 * top; rgb is the altar's colour; dt is the frame's seconds.
	 * POST: This frame's motes are added, as far as the cap allows.
	 * RETURN: Nothing.
	 * THROWS: NullPointerException if rates is null; IllegalArgumentException if the spot or dt isn't real numbers.
	 */
	public void runeMotes(Rates rates, double x, double y, double z, int rgb, double dt)
	{
		Checks.notNull(rates, "rates");
		spot(x, y, z);
		Checks.finite(dt, "dt");
		for (int i = rates.due(0, dt, effects.isDetailed() ? RUNE_IDLE_DETAILED : RUNE_IDLE_LOW); i > 0; i--)
		{
			double angle = effects.between(0, Particles.FULL_CIRCLE);
			mote(x + Math.cos(angle) * RUNE_IDLE_REACH_X, y + Math.sin(angle) * RUNE_IDLE_REACH_Y,
				z + effects.between(RUNE_IDLE_LOWEST, RUNE_IDLE_HIGHEST), -Math.sin(angle) * RUNE_IDLE_SPEED,
				Math.cos(angle) * RUNE_IDLE_SPEED, effects.between(RUNE_IDLE_UP_LOW, RUNE_IDLE_UP_HIGH),
				effects.between(RUNE_IDLE_LIFE_LOW, RUNE_IDLE_LIFE_HIGH), RUNE_IDLE_SIZE, rgb, RUNE_SHORT_SPOTS);
		}
	}

	/**
	 * WHAT: Runes being made at an altar.
	 * FUNCTION: RUNE_MOTES motes set off round the altar over RUNE_MOTE_SPREAD_SECONDS and spiral in on curved trails,
	 * each pinging as it's taken in (takeAbsorbed() counts them). After RUNE_BURST_DELAY: a flash, a pillar of light,
	 * a shockwave on the ground (two in the HD look), sparks shooting up and motes bursting out.
	 * WHY: Runecrafting. The rune circle on the altar is the plugin's to draw.
	 * PRE: Client thread; (x, y, z) is the middle of the altar's top; rgb is the altar's colour.
	 * POST: The effect is added over the next second, as far as the cap allows.
	 * RETURN: Nothing.
	 * THROWS: IllegalArgumentException if the spot isn't real numbers.
	 */
	public void runeCraft(double x, double y, double z, int rgb)
	{
		spot(x, y, z);
		int motes = effects.count(RUNE_MOTES);
		for (int i = 0; i < motes; i++)
		{
			effects.later((double) i / motes * RUNE_MOTE_SPREAD_SECONDS, () -> homingMote(x, y, z, rgb));
		}
		effects.later(RUNE_BURST_DELAY, () -> runeBurst(x, y, z, rgb));
	}

	/**
	 * WHAT: XP orbs bursting from the player, hovering, then flying into the XP drop.
	 * FUNCTION: A soft flash and a burst of light, then XP_ORBS orbs fly out, slow to a hover one after another, and
	 * fly on curved glittering trails to the target set with setOrbTarget(), bursting as they arrive (takeArrivals()
	 * counts them). With no target they fade where they hover.
	 * WHY: Any XP gain.
	 * PRE: Client thread; (x, y, z) is where the orbs appear, such as the player's chest.
	 * POST: The effect is added, as far as the cap allows.
	 * RETURN: Nothing.
	 * THROWS: IllegalArgumentException if the spot isn't real numbers.
	 */
	public void xpOrbs(double x, double y, double z)
	{
		spot(x, y, z);
		flash(x, y, z, XP_FLASH_LIFE, XP_FLASH_SIZE, XP_LIGHT_RGB, SOFT_FLASH_ALPHA);
		burstRing(x, y, z, XP_BURST_START, XP_BURST_END, XP_BURST_LIFE, XP_BURST_ALPHA, XP_GOLD_RGB);
		for (int i = 0; i < effects.count(XP_ORBS); i++)
		{
			double angle = effects.between(0, Particles.FULL_CIRCLE);
			double speed = effects.between(XP_ORB_SPEED_LOW, XP_ORB_SPEED_HIGH);
			Particle<HdKind> p = effects.add(HdKind.ORB, x, y, z, Math.cos(angle) * speed, Math.sin(angle) * speed,
				effects.between(XP_ORB_UP_LOW, XP_ORB_UP_HIGH), 0, XP_ORB_LIFE, XP_LIGHT_RGB, 1);
			drag(p, XP_ORB_DRAG);
			HdLook look = lookOf(p);
			look.hover = XP_ORB_HOVER + i * XP_ORB_HOVER_STEP;
			look.flight = effects.between(XP_ORB_FLIGHT_LOW, XP_ORB_FLIGHT_HIGH);
		}
	}

	/**
	 * WHAT: A fountain of gold coins.
	 * FUNCTION: A soft flash and a glow on the ground, then FOUNTAIN_COINS coins spin up, bounce twice and lie flat,
	 * a few shiny ones glinting in the HD look, with gold glitter rising in the HD look.
	 * WHY: Coin drops and Thieving.
	 * PRE: Client thread; (x, y, z) is where the coins burst out.
	 * POST: The effect is added, as far as the cap allows.
	 * RETURN: Nothing.
	 * THROWS: IllegalArgumentException if the spot isn't real numbers.
	 */
	public void coinFountain(double x, double y, double z)
	{
		spot(x, y, z);
		boolean detailed = effects.isDetailed();
		flash(x, y, z, COIN_FLASH_LIFE, COIN_FLASH_SIZE, XP_GOLD_RGB, COIN_FLASH_ALPHA);
		glow(x, y, 0, COIN_GLOW_RADIUS, GOLD_GLOW_RGB, COIN_GLOW_ALPHA, COIN_GLOW_LIFE, HdLook.Envelope.SWELL);
		for (int i = 0; i < effects.count(FOUNTAIN_COINS); i++)
		{
			double angle = effects.between(0, Particles.FULL_CIRCLE);
			double speed = effects.between(COIN_SPEED_LOW, COIN_SPEED_HIGH);
			Particle<HdKind> p = effects.add(HdKind.COIN, x + effects.between(-COIN_JITTER_X, COIN_JITTER_X),
				y + effects.between(-COIN_JITTER_Y, COIN_JITTER_Y), z, Math.cos(angle) * speed,
				Math.sin(angle) * speed, effects.between(COIN_UP_LOW, COIN_UP_HIGH), COIN_GRAVITY,
				effects.between(COIN_LIFE_LOW, COIN_LIFE_HIGH), XP_GOLD_RGB, 1);
			drag(p, COIN_DRAG);
			bounces(p, COIN_BOUNCES, COIN_BOUNCE_KEEP, COIN_SKID_KEEP);
			tumble(p, 0, effects.between(COIN_FLIP_LOW, COIN_FLIP_HIGH));
			if (p != null)
			{
				p.tilt = effects.between(-COIN_TILT, COIN_TILT);
			}
			lookOf(p).shiny = detailed && effects.chance(COIN_SHINY_CHANCE);
		}
		if (!detailed)
		{
			return;
		}
		for (int i = 0; i < COIN_GLITTER; i++)
		{
			Particle<HdKind> p = effects.add(HdKind.GLITTER,
				x + effects.between(-COIN_GLITTER_SPREAD_X, COIN_GLITTER_SPREAD_X),
				y + effects.between(-COIN_GLITTER_SPREAD_Y, COIN_GLITTER_SPREAD_Y), z + COIN_GLITTER_LIFT, 0, 0,
				effects.between(COIN_GLITTER_UP_LOW, COIN_GLITTER_UP_HIGH), 0,
				effects.between(COIN_GLITTER_LIFE_LOW, COIN_GLITTER_LIFE_HIGH), XP_GOLD_RGB, 1);
			drag(p, COIN_GLITTER_DRAG);
			effects.sway(p, effects.between(LIGHT_SWAY_RATE_LOW, COIN_GLITTER_SWAY_RATE_HIGH),
				effects.between(GLITTER_SWAY_LOW, GLITTER_SWAY_HIGH));
		}
	}

	/**
	 * WHAT: Petals fluttering off a bush.
	 * FUNCTION: PETAL_COUNT pink petals pop up and flutter down, flipping, turning and swaying, with soft shadows; in
	 * the HD look a couple of leaves come too, and pollen drifts up.
	 * WHY: Farming and picking flowers.
	 * PRE: Client thread; (x, y, z) is the top of the bush.
	 * POST: The effect is added, as far as the cap allows.
	 * RETURN: Nothing.
	 * THROWS: IllegalArgumentException if the spot isn't real numbers.
	 */
	public void petals(double x, double y, double z)
	{
		spot(x, y, z);
		for (int i = 0; i < effects.count(PETAL_COUNT); i++)
		{
			double angle = effects.between(0, Particles.FULL_CIRCLE);
			double speed = effects.between(PETAL_SPEED_LOW, PETAL_SPEED_HIGH);
			Particle<HdKind> p = effects.add(HdKind.PETAL, x + effects.between(-PETAL_SPREAD_X, PETAL_SPREAD_X),
				y + effects.between(-PETAL_SPREAD_Y, PETAL_SPREAD_Y), z, Math.cos(angle) * speed,
				Math.sin(angle) * speed, effects.between(PETAL_UP_LOW, PETAL_UP_HIGH), PETAL_GRAVITY,
				effects.between(PETAL_LIFE_LOW, PETAL_LIFE_HIGH),
				effects.pick(PETAL_MIDDLE_RGB, PETAL_DEEP_RGB, PETAL_PALE_RGB),
				effects.between(PETAL_SIZE_LOW, PETAL_SIZE_HIGH));
			drag(p, PETAL_DRAG);
			tumble(p, effects.between(-PETAL_SPIN, PETAL_SPIN), effects.between(PETAL_FLIP_LOW, PETAL_FLIP_HIGH));
			effects.sway(p, effects.between(PETAL_SWAY_RATE_LOW, PETAL_SWAY_RATE_HIGH),
				effects.between(PETAL_SWAY_LOW, PETAL_SWAY_HIGH));
			shadow(p, PETAL_SHADOW, LIGHT_SHADOW_ALPHA);
		}
		if (!effects.isDetailed())
		{
			return;
		}
		for (int i = 0; i < BUSH_LEAVES; i++)
		{
			bushLeaf(x, y, z);
		}
		for (int i = 0; i < POLLEN_GRAINS; i++)
		{
			Particle<HdKind> p = effects.add(HdKind.GLITTER, x + effects.between(-POLLEN_SPREAD_X, POLLEN_SPREAD_X),
				y + effects.between(-POLLEN_SPREAD_Y, POLLEN_SPREAD_Y), z + effects.between(POLLEN_LOWEST,
				POLLEN_HIGHEST), 0, 0, effects.between(POLLEN_UP_LOW, POLLEN_UP_HIGH), 0,
				effects.between(POLLEN_LIFE_LOW, POLLEN_LIFE_HIGH), POLLEN_RGB, 1);
			drag(p, POLLEN_DRAG);
			effects.sway(p, effects.between(POLLEN_SWAY_RATE_LOW, POLLEN_SWAY_RATE_HIGH),
				effects.between(GLITTER_SWAY_LOW, GLITTER_SWAY_HIGH));
		}
	}

	/**
	 * WHAT: Feathers rocking down.
	 * FUNCTION: FEATHER_COUNT white feathers pop up and rock down like pendulums, with soft shadows; in the HD look
	 * wisps of down float off.
	 * WHY: Hunter, and plucking or killing birds.
	 * PRE: Client thread; (x, y, z) is where the feathers come from.
	 * POST: The effect is added, as far as the cap allows.
	 * RETURN: Nothing.
	 * THROWS: IllegalArgumentException if the spot isn't real numbers.
	 */
	public void feathers(double x, double y, double z)
	{
		spot(x, y, z);
		for (int i = 0; i < effects.count(FEATHER_COUNT); i++)
		{
			double angle = effects.between(0, Particles.FULL_CIRCLE);
			double speed = effects.between(FEATHER_SPEED_LOW, FEATHER_SPEED_HIGH);
			Particle<HdKind> p = effects.add(HdKind.FEATHER, x + effects.between(-FEATHER_SPREAD_X, FEATHER_SPREAD_X),
				y + effects.between(-FEATHER_SPREAD_Y, FEATHER_SPREAD_Y), z, Math.cos(angle) * speed,
				Math.sin(angle) * speed, effects.between(FEATHER_UP_LOW, FEATHER_UP_HIGH), FEATHER_GRAVITY,
				effects.between(FEATHER_LIFE_LOW, FEATHER_LIFE_HIGH), FEATHER_RGB,
				effects.between(FEATHER_SIZE_LOW, FEATHER_SIZE_HIGH));
			drag(p, FEATHER_DRAG);
			tumble(p, 0, effects.between(FEATHER_FLIP_LOW, FEATHER_FLIP_HIGH));
			if (p != null)
			{
				p.angle = effects.between(-FEATHER_TURN, FEATHER_TURN);
			}
			effects.sway(p, effects.between(FEATHER_SWAY_RATE_LOW, FEATHER_SWAY_RATE_HIGH), FEATHER_SWAY);
			shadow(p, FEATHER_SHADOW, FEATHER_SHADOW_ALPHA);
		}
		if (!effects.isDetailed())
		{
			return;
		}
		for (int i = 0; i < FLUFF_WISPS; i++)
		{
			Particle<HdKind> p = effects.add(HdKind.FLUFF, x + effects.between(-FLUFF_SPREAD_X, FLUFF_SPREAD_X),
				y + effects.between(-FLUFF_SPREAD_Y, FLUFF_SPREAD_Y), z + effects.between(FLUFF_LOWEST, FLUFF_HIGHEST),
				effects.between(-FLUFF_SCATTER, FLUFF_SCATTER), effects.between(-FLUFF_SCATTER, FLUFF_SCATTER),
				effects.between(FLUFF_UP_LOW, FLUFF_UP_HIGH), FLUFF_GRAVITY,
				effects.between(FLUFF_LIFE_LOW, FLUFF_LIFE_HIGH), WHITE_RGB,
				effects.between(FLUFF_SIZE_LOW, FLUFF_SIZE_HIGH));
			drag(p, FLUFF_DRAG);
			effects.sway(p, effects.between(FLUFF_SWAY_RATE_LOW, FLUFF_SWAY_RATE_HIGH),
				effects.between(FLUFF_SWAY_LOW, FLUFF_SWAY_HIGH));
		}
	}

	/**
	 * WHAT: Keeps fireflies wandering round a spot.
	 * FUNCTION: Counts the live fireflies; makes more until there are count(want), or ends the extras. Each wanders
	 * in lazy curves within FIREFLY_REACH of the spot, blinks (a quick flash, a slow fade), trails faintly and lights
	 * the ground under it.
	 * WHY: Night ambience and Hunter. Call it every frame while they should show, with want 0 to send them off.
	 * PRE: Client thread; (x, y) in local units; want is 0 or more (16 in the preview). One set of
	 * fireflies per engine.
	 * POST: The engine has the fireflies wanted, as far as the cap allows.
	 * RETURN: Nothing.
	 * THROWS: IllegalArgumentException if the spot isn't real numbers or want is below 0.
	 */
	public void fireflies(double x, double y, int want)
	{
		spot(x, y, 0);
		Checks.atLeast(want, 0, "want");
		int wanted = want > 0 ? effects.count(want) : 0;
		int live = 0;
		for (Particle<HdKind> p : effects.getParticles().getLive())
		{
			if (p.kind != HdKind.FIREFLY || p.life <= p.age)
			{
				continue;
			}
			live++;
			if (live > wanted)
			{
				p.endSoon(0);
			}
		}
		for (int i = live; i < wanted; i++)
		{
			firefly(x, y);
		}
	}

	/**
	 * WHAT: Stirs the fireflies.
	 * FUNCTION: Each live firefly lights up, flies faster for a moment and swerves.
	 * WHY: The player walking through them, or a click.
	 * PRE: Client thread.
	 * POST: The fireflies are stirred.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	public void stirFireflies()
	{
		for (Particle<HdKind> p : effects.getParticles().getLive())
		{
			if (p.kind == HdKind.FIREFLY)
			{
				HdLook look = HdEffects.look(p);
				look.excite = 1;
				look.heading += effects.between(-FIREFLY_SWERVE, FIREFLY_SWERVE);
			}
		}
	}

	/**
	 * WHAT: Heat haze rising over a hot spot, for one frame.
	 * FUNCTION: Adds what's due this frame: ribbons of light haze, each with a dark shadow beside it in the HD look,
	 * wavering as they rise; in the HD look a faint warm glow rises too. (The preview split its haze between the
	 * furnace top and its chimney; to haze both, call this for each with its own Rates.)
	 * WHY: Furnaces and other hot things. Call it every frame the spot is in view.
	 * PRE: As campfire(), with (x, y, z) the middle of the hot top.
	 * POST: This frame's haze is added, as far as the cap allows.
	 * RETURN: Nothing.
	 * THROWS: NullPointerException if rates is null; IllegalArgumentException if the spot or dt isn't real numbers.
	 */
	public void heatHaze(Rates rates, double x, double y, double z, double dt)
	{
		Checks.notNull(rates, "rates");
		spot(x, y, z);
		Checks.finite(dt, "dt");
		boolean detailed = effects.isDetailed();
		for (int i = rates.due(HAZE_STREAM, dt, detailed ? HAZE_DETAILED : HAZE_LOW); i > 0; i--)
		{
			haze(x + effects.between(-HAZE_SPREAD_X, HAZE_SPREAD_X), y + effects.between(-HAZE_SPREAD_Y,
				HAZE_SPREAD_Y), z, HAZE_UP, effects.between(HAZE_LIFE_LOW, HAZE_LIFE_HIGH),
				effects.between(HAZE_HEIGHT_LOW, HAZE_HEIGHT_HIGH), effects.between(HAZE_BREADTH_LOW,
				HAZE_BREADTH_HIGH), effects.between(HAZE_ALPHA_LOW, HAZE_ALPHA_HIGH));
		}
		if (!detailed)
		{
			return;
		}
		for (int i = rates.due(WARM_STREAM, dt, WARM_GLOWS); i > 0; i--)
		{
			Particle<HdKind> p = puff(HdKind.SMOKE, x + effects.between(-WARM_SPREAD_X, WARM_SPREAD_X),
				y + effects.between(-WARM_SPREAD_Y, WARM_SPREAD_Y), z + WARM_LIFT, 0, 0, WARM_UP, WARM_LIFE, WARM_RGB,
				WARM_START, WARM_END, WARM_ALPHA);
			fades(p, WARM_FADE_IN, WARM_FADE_OUT_FROM);
			lookOf(p).litTop = false;
		}
	}

	/**
	 * WHAT: Flames licking out of a furnace's mouth, for one frame, in the HD look.
	 * FUNCTION: Adds what's due this frame: small tongues of flame spread across the mouth, rising.
	 * WHY: Furnaces. Call it every frame the furnace is in view; it adds nothing in the Low look.
	 * PRE: As campfire(), with (x, y, z) the middle of the mouth's bottom edge and heading the way the mouth faces.
	 * POST: This frame's licks are added, as far as the cap allows.
	 * RETURN: Nothing.
	 * THROWS: NullPointerException if rates is null; IllegalArgumentException if the spot, heading or dt
	 * isn't real numbers.
	 */
	public void flameLicks(Rates rates, double x, double y, double z, double heading, double dt)
	{
		Checks.notNull(rates, "rates");
		spot(x, y, z);
		Checks.finite(heading, "heading");
		Checks.finite(dt, "dt");
		if (!effects.isDetailed())
		{
			return;
		}
		double acrossX = -Math.sin(heading);
		double acrossY = Math.cos(heading);
		for (int i = rates.due(0, dt, LICKS_PER_SECOND); i > 0; i--)
		{
			double along = effects.between(-LICK_SPREAD, LICK_SPREAD);
			double drift = effects.between(-FLAME_DRIFT, FLAME_DRIFT);
			Particle<HdKind> p = flame(x + acrossX * along, y + acrossY * along, z, drift,
				effects.between(LICK_UP_LOW, LICK_UP_HIGH), LICK_GRAVITY, effects.between(LICK_LIFE_LOW,
				LICK_LIFE_HIGH), effects.between(LICK_SIZE_LOW, LICK_SIZE_HIGH));
			if (p != null)
			{
				p.vx = acrossX * drift;
				p.vy = acrossY * drift;
			}
		}
	}

	/**
	 * WHAT: Smoke leaving a chimney, for one frame, in the HD look.
	 * FUNCTION: Adds what's due this frame: puffs of smoke that rise, lean with the wind and thin out.
	 * WHY: Furnace chimneys and houses. Call it every frame the chimney is in view; it adds nothing in the Low look.
	 * PRE: As campfire(), with (x, y, z) the top of the chimney.
	 * POST: This frame's smoke is added, as far as the cap allows.
	 * RETURN: Nothing.
	 * THROWS: NullPointerException if rates is null; IllegalArgumentException if the spot or dt isn't real numbers.
	 */
	public void chimneySmoke(Rates rates, double x, double y, double z, double dt)
	{
		Checks.notNull(rates, "rates");
		spot(x, y, z);
		Checks.finite(dt, "dt");
		if (!effects.isDetailed())
		{
			return;
		}
		for (int i = rates.due(0, dt, CHIMNEY_PUFFS); i > 0; i--)
		{
			Particle<HdKind> p = puff(HdKind.SMOKE, x + effects.between(-CHIMNEY_SPREAD, CHIMNEY_SPREAD),
				y + effects.between(-CHIMNEY_SPREAD, CHIMNEY_SPREAD), z, 0, 0,
				effects.between(CHIMNEY_UP_LOW, CHIMNEY_UP_HIGH), effects.between(CHIMNEY_LIFE_LOW, CHIMNEY_LIFE_HIGH),
				SMOKE_RAMP.at(0), CHIMNEY_START, CHIMNEY_END, CHIMNEY_ALPHA);
			drag(p, CHIMNEY_DRAG);
			fades(p, SLOW_FADE_IN, SLOW_FADE_OUT_FROM);
			HdLook look = lookOf(p);
			look.ramp = SMOKE_RAMP;
			look.wind = CHIMNEY_WIND;
		}
	}

	/**
	 * WHAT: A bar being smelted.
	 * FUNCTION: SMELT_SPARKS sparks fly out of the mouth along the heading, embers lift, and haze billows up.
	 * WHY: Smelting. The furnace's glowing mouth and coals are the plugin's to draw.
	 * PRE: Client thread; (x, y, z) is the middle of the furnace's mouth; heading is the way it faces.
	 * POST: The effect is added, as far as the cap allows.
	 * RETURN: Nothing.
	 * THROWS: IllegalArgumentException if the spot or heading isn't real numbers.
	 */
	public void smelt(double x, double y, double z, double heading)
	{
		spot(x, y, z);
		Checks.finite(heading, "heading");
		sparkBurst(x, y, z, SMELT_SPARKS, true, heading);
		embers(x, y, z + SMELT_EMBER_LIFT, SMELT_EMBERS);
		double acrossX = -Math.sin(heading);
		double acrossY = Math.cos(heading);
		for (int i = 0; i < effects.count(SMELT_HAZE); i++)
		{
			double along = effects.between(-SMELT_HAZE_SPREAD, SMELT_HAZE_SPREAD);
			haze(x + acrossX * along, y + acrossY * along, z + SMELT_HAZE_LIFT, SMELT_HAZE_UP,
				effects.between(SMELT_HAZE_LIFE_LOW, SMELT_HAZE_LIFE_HIGH),
				effects.between(SMELT_HAZE_HEIGHT_LOW, SMELT_HAZE_HEIGHT_HIGH), SMELT_HAZE_BREADTH, HAZE_ALPHA_HIGH);
		}
	}

	/**
	 * WHAT: Shadow ink bursting from a dark altar.
	 * FUNCTION: A glint at the altar's tip, a dark pool spreading under it, blooms of violet-edged ink spreading out,
	 * tendrils curling out, in the HD look drops of ink splattering and staining the ground, and violet wisps flying
	 * out on curved trails.
	 * WHY: Arceuus and dark altars.
	 * PRE: Client thread; (x, y) is the middle of the altar on the ground; top is the height of its tip. The pool is
	 * centred there (the preview nudged it 6 units toward its fixed camera).
	 * POST: The effect is added, as far as the cap allows.
	 * RETURN: Nothing.
	 * THROWS: IllegalArgumentException if the spot or top isn't real numbers.
	 */
	public void shadowInk(double x, double y, double top)
	{
		spot(x, y, top);
		glint(x, y, top, 0, 0, 0, INK_GLINT_LIFE, INK_GLINT_SIZE, INK_GLINT_RGB, INK_GLINT_SPIN);
		glow(x, y, 0, INK_POOL_RADIUS, INK_DARK_RGB, INK_POOL_ALPHA, INK_POOL_LIFE, HdLook.Envelope.BLOOM);
		for (int i = 0; i < effects.count(INK_BLOOMS); i++)
		{
			inkBloom(x, y);
		}
		for (int i = 0; i < effects.count(TENDRIL_COUNT); i++)
		{
			double angle = effects.between(0, Particles.FULL_CIRCLE);
			Particle<HdKind> p = effects.add(HdKind.TENDRIL, x + Math.cos(angle) * TENDRIL_RADIUS,
				y + Math.sin(angle) * TENDRIL_RADIUS, effects.between(TENDRIL_LOWEST, TENDRIL_HIGHEST),
				Math.cos(angle) * effects.between(TENDRIL_SPEED_LOW, TENDRIL_SPEED_HIGH),
				Math.sin(angle) * effects.between(TENDRIL_SPEED_LOW, TENDRIL_SPEED_HIGH),
				effects.between(0, TENDRIL_UP), 0, effects.between(TENDRIL_LIFE_LOW, TENDRIL_LIFE_HIGH), INK_DARK_RGB,
				1);
			drag(p, TENDRIL_DRAG);
			HdEffects.remember(p, TENDRIL_SPOTS);
			lookOf(p).curl = effects.between(-TENDRIL_CURL, TENDRIL_CURL);
		}
		if (effects.isDetailed())
		{
			for (int i = 0; i < SPLAT_DROPS; i++)
			{
				double angle = effects.between(0, Particles.FULL_CIRCLE);
				double speed = effects.between(SPLAT_SPEED_LOW, SPLAT_SPEED_HIGH);
				effects.add(HdKind.SPLAT, x + Math.cos(angle) * INK_RADIUS, y + Math.sin(angle) * INK_RADIUS,
					SPLAT_HEIGHT, Math.cos(angle) * speed, Math.sin(angle) * speed,
					effects.between(SPLAT_UP_LOW, SPLAT_UP_HIGH), SPLAT_GRAVITY,
					effects.between(SPLAT_LIFE_LOW, SPLAT_LIFE_HIGH), INK_DARK_RGB,
					effects.between(SPLAT_SIZE_LOW, SPLAT_SIZE_HIGH));
			}
		}
		for (int i = 0; i < effects.count(INK_WISPS); i++)
		{
			double angle = effects.between(0, Particles.FULL_CIRCLE);
			Particle<HdKind> p = mote(x + Math.cos(angle) * WISP_RADIUS, y + Math.sin(angle) * WISP_RADIUS,
				effects.between(WISP_LOWEST, WISP_HIGHEST), Math.cos(angle) * WISP_SPEED, Math.sin(angle) * WISP_SPEED,
				effects.between(WISP_UP_LOW, WISP_UP_HIGH), WISP_LIFE, WISP_SIZE, WISP_RGB, WISP_SPOTS);
			drag(p, WISP_DRAG);
			lookOf(p).curl = effects.between(-WISP_CURL, WISP_CURL);
		}
	}

	/**
	 * WHAT: Ink trickling out round a dark altar, for one frame, in the HD look.
	 * FUNCTION: Adds what's due this frame: small blooms of ink spreading slowly out over the ground, curling.
	 * WHY: Dark altars at rest. Call it every frame the altar is in view; it adds nothing in the Low look.
	 * PRE: As campfire(), with (x, y) the middle of the altar on the ground.
	 * POST: This frame's ink is added, as far as the cap allows.
	 * RETURN: Nothing.
	 * THROWS: NullPointerException if rates is null; IllegalArgumentException if the spot or dt isn't real numbers.
	 */
	public void inkTrickle(Rates rates, double x, double y, double dt)
	{
		Checks.notNull(rates, "rates");
		spot(x, y, 0);
		Checks.finite(dt, "dt");
		if (!effects.isDetailed())
		{
			return;
		}
		for (int i = rates.due(0, dt, TRICKLES_PER_SECOND); i > 0; i--)
		{
			double angle = effects.between(0, Particles.FULL_CIRCLE);
			Particle<HdKind> p = puff(HdKind.INK, x + Math.cos(angle) * INK_RADIUS, y + Math.sin(angle) * INK_RADIUS,
				TRICKLE_HEIGHT, Math.cos(angle) * TRICKLE_SPEED, Math.sin(angle) * TRICKLE_SPEED, 0,
				effects.between(TRICKLE_LIFE_LOW, TRICKLE_LIFE_HIGH), INK_DARK_RGB, INK_START, TRICKLE_END,
				TRICKLE_ALPHA);
			lookOf(p).curl = effects.between(-TRICKLE_CURL, TRICKLE_CURL);
		}
	}

	/**
	 * WHAT: Forge sparks, all round or aimed.
	 * FUNCTION: count(n) sparks; aimed ones fly within SPARK_HEADING_SPREAD of the heading at the aimed speeds.
	 * WHY: Shared by sparks(), sparksToward(), forgeHit() and smelt().
	 * PRE: Checked by the caller.
	 * POST: The sparks are added, as far as the cap allows.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void sparkBurst(double x, double y, double z, int n, boolean aimed, double heading)
	{
		if (n <= 0)
		{
			return;
		}
		boolean detailed = effects.isDetailed();
		for (int i = 0; i < effects.count(n); i++)
		{
			double angle = aimed ? heading + effects.between(-SPARK_HEADING_SPREAD, SPARK_HEADING_SPREAD)
				: effects.between(0, Particles.FULL_CIRCLE);
			double speed = aimed ? effects.between(SPARK_AIMED_LOW, SPARK_AIMED_HIGH)
				: effects.between(SPARK_ROUND_LOW, SPARK_ROUND_HIGH);
			Particle<HdKind> p = spark(x, y, z, Math.cos(angle) * speed, Math.sin(angle) * speed,
				effects.between(SPARK_UP_LOW, SPARK_UP_HIGH), SPARK_GRAVITY, SPARK_DRAG,
				effects.between(SPARK_LIFE_LOW, SPARK_LIFE_HIGH), effects.between(SPARK_SIZE_LOW, SPARK_SIZE_HIGH),
				FORGE_RAMP, 0);
			bounces(p, SPARK_BOUNCES, SPARK_BOUNCE_KEEP, SPARK_SKID_KEEP);
			HdLook look = lookOf(p);
			look.forks = detailed && effects.chance(SPARK_FORK_CHANCE);
			look.crackles = detailed && effects.chance(SPARK_CRACKLE_CHANCE);
			look.scorches = true;
		}
	}

	/**
	 * WHAT: One rock shard breaking off.
	 * FUNCTION: A CHIP with a random shard outline, thrown out along the heading, tumbling, bouncing twice and
	 * kicking up dust.
	 * WHY: Splits rockHit() up.
	 * PRE: Checked by the caller.
	 * POST: The shard is added, unless the cap is full.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void rockShard(double x, double y, double z, double heading, int faceRgb, int backRgb)
	{
		double angle = heading + effects.between(-ROCK_SHARD_SPREAD, ROCK_SHARD_SPREAD);
		double speed = effects.between(ROCK_SHARD_SPEED_LOW, ROCK_SHARD_SPEED_HIGH);
		Particle<HdKind> p = effects.add(HdKind.CHIP, x + effects.between(-ROCK_SHARD_JITTER_X, ROCK_SHARD_JITTER_X),
			y + effects.between(-ROCK_SHARD_JITTER_Y, ROCK_SHARD_JITTER_Y),
			z + effects.between(-ROCK_SHARD_JITTER_Z, ROCK_SHARD_JITTER_Z), Math.cos(angle) * speed,
			Math.sin(angle) * speed, effects.between(ROCK_SHARD_UP_LOW, ROCK_SHARD_UP_HIGH), ROCK_GRAVITY,
			effects.between(ROCK_SHARD_LIFE_LOW, ROCK_SHARD_LIFE_HIGH), faceRgb, 1);
		drag(p, ROCK_SHARD_DRAG);
		tumble(p, effects.between(-ROCK_SHARD_SPIN, ROCK_SHARD_SPIN),
			effects.between(ROCK_SHARD_FLIP_LOW, ROCK_SHARD_FLIP_HIGH));
		bounces(p, ROCK_SHARD_BOUNCES, ROCK_SHARD_BOUNCE_KEEP, ROCK_SHARD_SKID_KEEP);
		HdLook look = lookOf(p);
		look.outline = shard(effects.between(ROCK_SHARD_SIZE_LOW, ROCK_SHARD_SIZE_HIGH));
		look.backRgb = backRgb;
		look.shadow = ROCK_SHARD_SHADOW;
		look.dusty = true;
	}

	/**
	 * WHAT: One puff of rock dust rolling out.
	 * FUNCTION: A lit SMOKE puff drifting out along the heading, rising slowly and spreading.
	 * WHY: Splits rockHit() up.
	 * PRE: Checked by the caller.
	 * POST: The puff is added, unless the cap is full.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void rockDust(double x, double y, double heading)
	{
		double angle = heading + effects.between(-ROCK_DUST_SPREAD, ROCK_DUST_SPREAD);
		double speed = effects.between(ROCK_DUST_SPEED_LOW, ROCK_DUST_SPEED_HIGH);
		Particle<HdKind> p = puff(HdKind.SMOKE, x + effects.between(-ROCK_DUST_JITTER_X, ROCK_DUST_JITTER_X),
			y + effects.between(-ROCK_DUST_JITTER_Y, ROCK_DUST_JITTER_Y),
			effects.between(ROCK_DUST_LOWEST, ROCK_DUST_HIGHEST), Math.cos(angle) * speed, Math.sin(angle) * speed,
			effects.between(ROCK_DUST_UP_LOW, ROCK_DUST_UP_HIGH), effects.between(ROCK_DUST_LIFE_LOW,
			ROCK_DUST_LIFE_HIGH), ROCK_DUST_RGB, ROCK_DUST_START, effects.between(ROCK_DUST_END_LOW,
			ROCK_DUST_END_HIGH), ROCK_DUST_ALPHA);
		drag(p, ROCK_DUST_DRAG);
		if (p != null)
		{
			p.gravity = ROCK_DUST_GRAVITY;
		}
		fades(p, QUICK_FADE_IN, ROCK_DUST_FADE_OUT_FROM);
		lookOf(p).shine = ROCK_DUST_SHINE;
	}

	/**
	 * WHAT: A wave of dust rolling out over the ground.
	 * FUNCTION: ROCK_WAVE_PUFFS flat puffs set round a circle, each rolling outward.
	 * WHY: The HD look of a pickaxe hit, a moment after it.
	 * PRE: Client thread.
	 * POST: The puffs are added, as far as the cap allows.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void dustWave(double x, double y)
	{
		for (int i = 0; i < ROCK_WAVE_PUFFS; i++)
		{
			double angle = (double) i / ROCK_WAVE_PUFFS * Particles.FULL_CIRCLE;
			double cos = Math.cos(angle);
			double sin = Math.sin(angle);
			Particle<HdKind> p = puff(HdKind.SMOKE, x + cos * ROCK_WAVE_RADIUS, y + sin * ROCK_WAVE_RADIUS,
				ROCK_WAVE_HEIGHT, cos * effects.between(ROCK_WAVE_SPEED_LOW, ROCK_WAVE_SPEED_HIGH),
				sin * effects.between(ROCK_WAVE_SPEED_LOW, ROCK_WAVE_SPEED_HIGH), ROCK_WAVE_UP, ROCK_WAVE_LIFE,
				ROCK_WAVE_RGB, ROCK_WAVE_START, ROCK_WAVE_END, ROCK_WAVE_ALPHA);
			drag(p, ROCK_WAVE_DRAG);
			fades(p, QUICK_FADE_IN, QUICK_FADE_OUT_FROM);
			lookOf(p).litTop = false;
		}
	}

	/**
	 * WHAT: One wood chip or splinter flying off.
	 * FUNCTION: A CHIP thrown out along the heading: a thin splinter (SPLINTER_CHANCE), or a chip with grain and, by
	 * BARK_CHANCE, bark along one side; tumbling, bouncing twice and kicking up sawdust.
	 * WHY: Splits woodChop() up.
	 * PRE: Checked by the caller.
	 * POST: The chip is added, unless the cap is full.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void woodChip(double x, double y, double z, double heading)
	{
		double angle = heading + effects.between(-WOOD_CHIP_SPREAD, WOOD_CHIP_SPREAD);
		double speed = effects.between(WOOD_CHIP_SPEED_LOW, WOOD_CHIP_SPEED_HIGH);
		boolean splinter = effects.chance(SPLINTER_CHANCE);
		double length = splinter ? effects.between(SPLINTER_LENGTH_LOW, SPLINTER_LENGTH_HIGH)
			: effects.between(WOOD_CHIP_LENGTH_LOW, WOOD_CHIP_LENGTH_HIGH);
		double width = splinter ? effects.between(SPLINTER_WIDTH_LOW, SPLINTER_WIDTH_HIGH)
			: effects.between(WOOD_CHIP_WIDTH_LOW, WOOD_CHIP_WIDTH_HIGH);
		Particle<HdKind> p = effects.add(HdKind.CHIP, x + effects.between(-WOOD_CHIP_JITTER_X, WOOD_CHIP_JITTER_X), y,
			z + effects.between(-WOOD_CHIP_JITTER_Z, WOOD_CHIP_JITTER_Z), Math.cos(angle) * speed,
			Math.sin(angle) * speed, effects.between(WOOD_CHIP_UP_LOW, WOOD_CHIP_UP_HIGH), WOOD_GRAVITY,
			effects.between(WOOD_CHIP_LIFE_LOW, WOOD_CHIP_LIFE_HIGH), WOOD_FACE_RGB, 1);
		drag(p, WOOD_CHIP_DRAG);
		tumble(p, effects.between(-WOOD_CHIP_SPIN, WOOD_CHIP_SPIN),
			effects.between(WOOD_CHIP_FLIP_LOW, WOOD_CHIP_FLIP_HIGH));
		bounces(p, WOOD_CHIP_BOUNCES, WOOD_CHIP_BOUNCE_KEEP, HALF_SKID_KEEP);
		HdLook look = lookOf(p);
		look.outline = splinter ? Shapes.splinter(length, width) : Shapes.chip(length, width);
		look.length = length;
		look.width = width;
		look.bark = !splinter && effects.chance(BARK_CHANCE);
		look.grain = !splinter;
		look.backRgb = WOOD_BACK_RGB;
		look.shadow = WOOD_CHIP_SHADOW;
		look.dusty = true;
		look.dustRgb = SAWDUST_RGB;
	}

	/**
	 * WHAT: One puff of a campfire's smoke.
	 * FUNCTION: A lit SMOKE puff following SMOKE_RAMP, rising, leaning with the wind and wobbling as it spreads.
	 * WHY: Splits campfire() up.
	 * PRE: Checked by the caller.
	 * POST: The puff is added, unless the cap is full.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void campfireSmoke(double x, double y, double z)
	{
		Particle<HdKind> p = puff(HdKind.SMOKE, x + effects.between(-CAMPFIRE_SMOKE_SPREAD, CAMPFIRE_SMOKE_SPREAD),
			y + effects.between(-CAMPFIRE_SMOKE_SPREAD, CAMPFIRE_SMOKE_SPREAD),
			z + effects.between(CAMPFIRE_SMOKE_LOWEST, CAMPFIRE_SMOKE_HIGHEST),
			effects.between(-CAMPFIRE_SMOKE_DRIFT_X, CAMPFIRE_SMOKE_DRIFT_X),
			effects.between(-CAMPFIRE_SMOKE_DRIFT_Y, CAMPFIRE_SMOKE_DRIFT_Y),
			effects.between(CAMPFIRE_SMOKE_UP_LOW, CAMPFIRE_SMOKE_UP_HIGH),
			effects.between(CAMPFIRE_SMOKE_LIFE_LOW, CAMPFIRE_SMOKE_LIFE_HIGH), SMOKE_RAMP.at(0),
			CAMPFIRE_SMOKE_START, effects.between(CAMPFIRE_SMOKE_END_LOW, CAMPFIRE_SMOKE_END_HIGH),
			CAMPFIRE_SMOKE_ALPHA);
		drag(p, CAMPFIRE_SMOKE_DRAG);
		if (p != null)
		{
			p.gravity = CAMPFIRE_SMOKE_GRAVITY;
		}
		fades(p, SLOW_FADE_IN, SLOW_FADE_OUT_FROM);
		HdLook look = lookOf(p);
		look.ramp = SMOKE_RAMP;
		look.wind = CAMPFIRE_SMOKE_WIND;
		look.wobble = CAMPFIRE_SMOKE_WOBBLE;
		look.shine = CAMPFIRE_SMOKE_SHINE;
	}

	/**
	 * WHAT: One flake of a campfire's ash.
	 * FUNCTION: A grey DUST flake floating up and swaying.
	 * WHY: Splits campfire() up.
	 * PRE: Checked by the caller.
	 * POST: The flake is added, unless the cap is full.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void campfireAsh(double x, double y, double z)
	{
		Particle<HdKind> p = effects.add(HdKind.DUST, x + effects.between(-CAMPFIRE_ASH_SPREAD, CAMPFIRE_ASH_SPREAD),
			y + effects.between(-CAMPFIRE_ASH_SPREAD, CAMPFIRE_ASH_SPREAD), z + CAMPFIRE_ASH_LIFT, 0, 0,
			effects.between(CAMPFIRE_ASH_UP_LOW, CAMPFIRE_ASH_UP_HIGH), CAMPFIRE_ASH_GRAVITY,
			effects.between(CAMPFIRE_ASH_LIFE_LOW, CAMPFIRE_ASH_LIFE_HIGH),
			effects.pick(ASH_MIDDLE_RGB, ASH_DARK_RGB, ASH_LIGHT_RGB),
			effects.between(CAMPFIRE_ASH_SIZE_LOW, CAMPFIRE_ASH_SIZE_HIGH));
		drag(p, CAMPFIRE_ASH_DRAG);
		effects.sway(p, effects.between(ASH_SWAY_RATE_LOW, ASH_SWAY_RATE_HIGH),
			effects.between(ASH_SWAY_LOW, ASH_SWAY_HIGH));
	}

	/**
	 * WHAT: One tongue of flame.
	 * FUNCTION: A FLAME with the speeds, gravity, life and starting size given.
	 * WHY: Campfires and furnace licks.
	 * PRE: Checked by the caller; vx is along x (the licks set both sideways speeds after).
	 * POST: The flame is added, unless the cap is full.
	 * RETURN: the flame, or null when the cap is full
	 * THROWS: Nothing.
	 */
	private Particle<HdKind> flame(double x, double y, double z, double vx, double vz, double gravity, double life,
		double size)
	{
		Particle<HdKind> p = effects.add(HdKind.FLAME, x, y, z, vx, effects.between(-FLAME_DRIFT, FLAME_DRIFT), vz,
			gravity, life, FORGE_RAMP.at(0), 1);
		lookOf(p).startRadius = size;
		return p;
	}

	/**
	 * WHAT: One plume of steam.
	 * FUNCTION: A STEAM plume rising fast from just above the food, drifting, wobbling and curling as it spreads.
	 * WHY: sizzle() fires these a little apart.
	 * PRE: Client thread.
	 * POST: The plume is added, unless the cap is full.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void steam(double x, double y, double z)
	{
		Particle<HdKind> p = puff(HdKind.STEAM, x + effects.between(-SIZZLE_STEAM_SPREAD, SIZZLE_STEAM_SPREAD),
			y + effects.between(-SIZZLE_STEAM_SPREAD, SIZZLE_STEAM_SPREAD), z + effects.between(0, SIZZLE_STEAM_LIFT),
			effects.between(-SIZZLE_STEAM_SCATTER_X, SIZZLE_STEAM_SCATTER_X) + SIZZLE_STEAM_DRIFT,
			effects.between(-SIZZLE_STEAM_SCATTER_Y, SIZZLE_STEAM_SCATTER_Y),
			effects.between(SIZZLE_STEAM_UP_LOW, SIZZLE_STEAM_UP_HIGH),
			effects.between(SIZZLE_STEAM_LIFE_LOW, SIZZLE_STEAM_LIFE_HIGH), WHITE_RGB, SIZZLE_STEAM_START,
			effects.between(SIZZLE_STEAM_END_LOW, SIZZLE_STEAM_END_HIGH), SIZZLE_STEAM_ALPHA);
		drag(p, SIZZLE_STEAM_DRAG);
		HdLook look = lookOf(p);
		look.wobble = SIZZLE_STEAM_WOBBLE;
		look.curl = effects.between(-SIZZLE_STEAM_CURL, SIZZLE_STEAM_CURL);
	}

	/**
	 * WHAT: A splash's jet: a column of drops, each higher and smaller.
	 * FUNCTION: JET_DROPS drops leap straight up from the middle.
	 * WHY: splash() fires it a moment after a big splash.
	 * PRE: Client thread.
	 * POST: The drops are added, as far as the cap allows.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void jet(double x, double y)
	{
		for (int i = 0; i < effects.count(JET_DROPS); i++)
		{
			drop(x + effects.between(-JET_JITTER, JET_JITTER), y + effects.between(-JET_JITTER, JET_JITTER),
				effects.between(-JET_SCATTER, JET_SCATTER), effects.between(-JET_SCATTER, JET_SCATTER),
				JET_UP + i * JET_UP_STEP, JET_SIZE - i * JET_SIZE_STEP, JET_RGB);
		}
	}

	/**
	 * WHAT: Puffs of foam rolling out from a splash.
	 * FUNCTION: FOAM_PUFFS flat puffs round the middle, each rolling outward.
	 * WHY: The HD look of a splash.
	 * PRE: Client thread.
	 * POST: The puffs are added, as far as the cap allows.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void foamPuffs(double x, double y)
	{
		for (int i = 0; i < FOAM_PUFFS; i++)
		{
			double angle = effects.between(0, Particles.FULL_CIRCLE);
			double cos = Math.cos(angle);
			double sin = Math.sin(angle);
			Particle<HdKind> p = puff(HdKind.SMOKE, x + cos * FOAM_PUFF_RADIUS, y + sin * FOAM_PUFF_RADIUS,
				SPLASH_HEIGHT, cos * FOAM_PUFF_SPEED, sin * FOAM_PUFF_SPEED, 0,
				effects.between(FOAM_PUFF_LIFE_LOW, FOAM_PUFF_LIFE_HIGH), FOAM_RGB, FOAM_PUFF_START, FOAM_PUFF_END,
				FOAM_PUFF_ALPHA);
			drag(p, FOAM_PUFF_DRAG);
			fades(p, QUICK_FADE_IN, FOAM_PUFF_FADE_OUT_FROM);
			lookOf(p).litTop = false;
		}
	}

	/**
	 * WHAT: One wave spreading from a splash.
	 * FUNCTION: A WAVE with a dark trough and two glints riding it in the HD look.
	 * WHY: splash() fires three a little apart.
	 * PRE: Client thread.
	 * POST: The wave is added, unless rings are off or the cap is full.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void wave(double x, double y)
	{
		Particle<HdKind> p = effects.still(HdKind.WAVE, x, y, 0, WAVE_LIFE, WAVE_RGB, 1);
		HdLook look = lookOf(p);
		look.startRadius = WAVE_START;
		look.endRadius = effects.between(WAVE_END_LOW, WAVE_END_HIGH);
		look.alpha = WAVE_ALPHA;
		look.glintAngle = effects.between(0, Particles.FULL_CIRCLE);
		look.secondGlintAngle = effects.between(0, Particles.FULL_CIRCLE);
	}

	/**
	 * WHAT: One mote spiralling up round the player.
	 * FUNCTION: A HELIX starting on its circle at the angle given, rising as it turns.
	 * WHY: Splits levelUp() up.
	 * PRE: Client thread.
	 * POST: The mote is added, unless the cap is full.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void helixMote(double x, double y, double z, double angle)
	{
		Particle<HdKind> p = effects.add(HdKind.HELIX, x + Math.cos(angle) * HELIX_REACH,
			y + Math.sin(angle) * HELIX_REACH, z + effects.between(0, HELIX_START_HIGHEST), 0, 0, 0, 0,
			effects.between(HELIX_LIFE_LOW, HELIX_LIFE_HIGH), LEVEL_GOLD_RGB, HELIX_SIZE);
		HdEffects.remember(p, HELIX_SPOTS);
		HdLook look = lookOf(p);
		look.centreX = x;
		look.centreY = y;
		look.heading = angle;
		look.reach = HELIX_REACH;
		look.turnRate = HELIX_TURN;
		look.speed = effects.between(HELIX_RISE_LOW, HELIX_RISE_HIGH);
	}

	/**
	 * WHAT: One glint twinkling near a level up.
	 * FUNCTION: A turning GLINT at a random spot round and above the player.
	 * WHY: levelUp() fires these over its first second.
	 * PRE: Client thread.
	 * POST: The glint is added, unless the cap is full.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void levelGlint(double x, double y, double z)
	{
		double angle = effects.between(0, Particles.FULL_CIRCLE);
		double reach = effects.between(LEVEL_GLINT_NEAREST, LEVEL_GLINT_FURTHEST);
		glint(x + Math.cos(angle) * reach, y + Math.sin(angle) * reach,
			z + effects.between(LEVEL_GLINT_LOWEST, LEVEL_GLINT_HIGHEST), 0, 0, 0,
			effects.between(LEVEL_GLINT_LIFE_LOW, LEVEL_GLINT_LIFE_HIGH), LEVEL_GLINT_SIZE, PALE_GOLD_RGB,
			effects.between(-LEVEL_GLINT_SPIN, LEVEL_GLINT_SPIN));
	}

	/**
	 * WHAT: One mote homing in on an altar.
	 * FUNCTION: A MOTE starting far out round the altar, circling, drawn home to just above the altar's top.
	 * WHY: runeCraft() sets these off one after another.
	 * PRE: Client thread.
	 * POST: The mote is added, unless the cap is full.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void homingMote(double x, double y, double z, int rgb)
	{
		double angle = effects.between(0, Particles.FULL_CIRCLE);
		double reach = effects.between(RUNE_MOTE_NEAREST, RUNE_MOTE_FURTHEST);
		Particle<HdKind> p = mote(x + Math.cos(angle) * reach, y + Math.sin(angle) * reach,
			effects.between(RUNE_MOTE_LOWEST, RUNE_MOTE_HIGHEST), -Math.sin(angle) * RUNE_MOTE_SPEED,
			Math.cos(angle) * RUNE_MOTE_SPEED, 0, RUNE_MOTE_LIFE, effects.between(RUNE_MOTE_SIZE_LOW,
			RUNE_MOTE_SIZE_HIGH), rgb, RUNE_MOTE_SPOTS);
		if (p != null)
		{
			p.pull = RUNE_MOTE_PULL;
			p.drag = RUNE_MOTE_PULL_DRAG;
			p.homeX = x;
			p.homeY = y;
			p.homeZ = z + RUNE_HOME_LIFT;
		}
	}

	/**
	 * WHAT: The moment runes are made.
	 * FUNCTION: A flash and a pillar of light on the altar, a shockwave on the ground (a second in the HD look),
	 * sparks shooting up from white to the altar's colour, and motes bursting out, curling.
	 * WHY: runeCraft() fires it once the motes are in.
	 * PRE: Client thread.
	 * POST: The effect is added, as far as the cap allows.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void runeBurst(double x, double y, double z, int rgb)
	{
		double home = z + RUNE_HOME_LIFT;
		flash(x, y, home, RUNE_FLASH_LIFE, RUNE_FLASH_SIZE, rgb, 1);
		Particle<HdKind> pillar = effects.still(HdKind.PILLAR, x, y, z + RUNE_PILLAR_LIFT, RUNE_PILLAR_LIFE, rgb, 1);
		HdLook beam = lookOf(pillar);
		beam.breadth = RUNE_PILLAR_BREADTH;
		beam.height = RUNE_PILLAR_HEIGHT;
		ring(x, y, 0, RUNE_RING_START, RUNE_RING_END, RUNE_RING_LIFE, RUNE_RING_ALPHA, rgb);
		if (effects.isDetailed())
		{
			effects.later(RUNE_SECOND_RING_DELAY, () -> ring(x, y, 0, RUNE_RING_START, RUNE_SECOND_RING_END,
				RUNE_SECOND_RING_LIFE, RUNE_SECOND_RING_ALPHA, rgb));
		}
		Ramp cooling = new Ramp(WHITE_RGB).then(1, rgb);
		for (int i = 0; i < effects.count(RUNE_SPARKS); i++)
		{
			double angle = effects.between(0, Particles.FULL_CIRCLE);
			double speed = effects.between(RUNE_SPARK_SPEED_LOW, RUNE_SPARK_SPEED_HIGH);
			spark(x, y, home, Math.cos(angle) * speed, Math.sin(angle) * speed,
				effects.between(RUNE_SPARK_UP_LOW, RUNE_SPARK_UP_HIGH), LIGHT_SPARK_GRAVITY, 0,
				effects.between(RUNE_SPARK_LIFE_LOW, RUNE_SPARK_LIFE_HIGH), RUNE_SPARK_SIZE, cooling, 0);
		}
		for (int i = 0; i < effects.count(RUNE_BURST_MOTES); i++)
		{
			double angle = effects.between(0, Particles.FULL_CIRCLE);
			Particle<HdKind> p = mote(x, y, home, Math.cos(angle) * RUNE_BURST_SPEED,
				Math.sin(angle) * RUNE_BURST_SPEED, effects.between(RUNE_BURST_UP_LOW, RUNE_BURST_UP_HIGH),
				effects.between(RUNE_BURST_LIFE_LOW, RUNE_BURST_LIFE_HIGH), WISP_SIZE, rgb, RUNE_SHORT_SPOTS);
			drag(p, RUNE_BURST_DRAG);
			lookOf(p).curl = effects.between(-RUNE_BURST_CURL, RUNE_BURST_CURL);
		}
	}

	/**
	 * WHAT: One leaf coming off a bush with the petals.
	 * FUNCTION: A small LEAF popping up and fluttering down with a soft shadow.
	 * WHY: Splits petals() up.
	 * PRE: Client thread.
	 * POST: The leaf is added, unless the cap is full.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void bushLeaf(double x, double y, double z)
	{
		Particle<HdKind> p = effects.add(HdKind.LEAF, x + effects.between(-PETAL_SPREAD_X, PETAL_SPREAD_X),
			y + effects.between(-PETAL_SPREAD_Y, PETAL_SPREAD_Y), z, effects.between(-BUSH_LEAF_SCATTER,
			BUSH_LEAF_SCATTER), effects.between(-BUSH_LEAF_SCATTER, BUSH_LEAF_SCATTER),
			effects.between(BUSH_LEAF_UP_LOW, BUSH_LEAF_UP_HIGH), FEATHER_GRAVITY,
			effects.between(BUSH_LEAF_LIFE_LOW, BUSH_LEAF_LIFE_HIGH), BUSH_LEAF_RGB,
			effects.between(BUSH_LEAF_SIZE_LOW, BUSH_LEAF_SIZE_HIGH));
		drag(p, LEAF_DRAG);
		tumble(p, effects.between(-BUSH_LEAF_SPIN, BUSH_LEAF_SPIN),
			effects.between(BUSH_LEAF_FLIP_LOW, BUSH_LEAF_FLIP_HIGH));
		effects.sway(p, effects.between(BUSH_LEAF_SWAY_RATE_LOW, BUSH_LEAF_SWAY_RATE_HIGH), BUSH_LEAF_SWAY);
		shadow(p, BUSH_LEAF_SHADOW, LIGHT_SHADOW_ALPHA);
	}

	/**
	 * WHAT: One firefly.
	 * FUNCTION: A FIREFLY somewhere round the spot, with its own speed, favourite height, heading and blink, partway
	 * into its first blink so they don't flash together.
	 * WHY: Splits fireflies() up.
	 * PRE: Client thread.
	 * POST: The firefly is added, unless the cap is full.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void firefly(double x, double y)
	{
		Particle<HdKind> p = effects.add(HdKind.FIREFLY, x + effects.between(-FIREFLY_SPREAD_X, FIREFLY_SPREAD_X),
			y + effects.between(-FIREFLY_SPREAD_Y, FIREFLY_SPREAD_Y),
			effects.between(FIREFLY_LOWEST, FIREFLY_HIGHEST), 0, 0, 0, 0, FIREFLY_LIFE, WHITE_RGB, 1);
		HdEffects.remember(p, FIREFLY_SPOTS);
		HdLook look = lookOf(p);
		look.centreX = x;
		look.centreY = y;
		look.centreZ = effects.between(FIREFLY_HOME_LOWEST, FIREFLY_HOME_HIGHEST);
		look.reach = FIREFLY_REACH;
		look.heading = effects.between(0, Particles.FULL_CIRCLE);
		look.speed = effects.between(FIREFLY_SPEED_LOW, FIREFLY_SPEED_HIGH);
		look.blink = effects.between(0, FIREFLY_FIRST_BLINK);
		look.lightOn = effects.between(FIREFLY_ON_LOW, FIREFLY_ON_HIGH);
		look.lightOff = effects.between(FIREFLY_OFF_LOW, FIREFLY_OFF_HIGH);
	}

	/**
	 * WHAT: One ribbon of heat haze.
	 * FUNCTION: A HAZE rising at the speed given, with its life, height, width and strength.
	 * WHY: heatHaze() and smelt().
	 * PRE: Client thread.
	 * POST: The haze is added, unless the cap is full.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void haze(double x, double y, double z, double rise, double life, double height, double breadth,
		double alpha)
	{
		Particle<HdKind> p = effects.add(HdKind.HAZE, x, y, z, 0, 0, rise, 0, life, HAZE_RGB, 1);
		HdLook look = lookOf(p);
		look.sway = effects.between(HAZE_SWAY_LOW, HAZE_SWAY_HIGH);
		look.height = height;
		look.breadth = breadth;
		look.alpha = alpha;
	}

	/**
	 * WHAT: One bloom of ink spreading from a dark altar.
	 * FUNCTION: An INK bloom set round the altar, spreading out (a quarter rising like tendrils), curling.
	 * WHY: Splits shadowInk() up.
	 * PRE: Client thread.
	 * POST: The bloom is added, unless the cap is full.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void inkBloom(double x, double y)
	{
		double angle = effects.between(0, Particles.FULL_CIRCLE);
		double speed = effects.between(INK_SPEED_LOW, INK_SPEED_HIGH);
		boolean rising = effects.chance(INK_RISE_CHANCE);
		Particle<HdKind> p = puff(HdKind.INK, x + Math.cos(angle) * INK_RADIUS, y + Math.sin(angle) * INK_RADIUS,
			effects.between(0, INK_HIGHEST), Math.cos(angle) * speed, Math.sin(angle) * speed,
			rising ? effects.between(INK_RISE_LOW, INK_RISE_HIGH) : effects.between(0, INK_LOW_UP),
			effects.between(INK_LIFE_LOW, INK_LIFE_HIGH), INK_DARK_RGB, INK_START,
			effects.between(INK_END_LOW, INK_END_HIGH), INK_ALPHA);
		drag(p, INK_DRAG);
		lookOf(p).curl = effects.between(-INK_CURL, INK_CURL);
	}

	/**
	 * WHAT: Adds a puff: smoke, ink or steam.
	 * FUNCTION: The kind at the spot with the speeds, life and colour, and its look's radii and strength set.
	 * WHY: Every puff starts this way.
	 * PRE: Client thread; radii in local units.
	 * POST: The puff is added, unless the cap is full.
	 * RETURN: the puff, or null when the cap is full
	 * THROWS: Nothing.
	 */
	private Particle<HdKind> puff(HdKind kind, double x, double y, double z, double vx, double vy, double vz,
		double life, int rgb, double startRadius, double endRadius, double alpha)
	{
		Particle<HdKind> p = effects.add(kind, x, y, z, vx, vy, vz, 0, life, rgb, 1);
		HdLook look = lookOf(p);
		look.startRadius = startRadius;
		look.endRadius = endRadius;
		look.alpha = alpha;
		return p;
	}

	/**
	 * WHAT: Adds a spark.
	 * FUNCTION: A SPARK with the speeds, gravity, drag, life and size given, cooling along the ramp, its trail as
	 * thick as line (the default when 0).
	 * WHY: Every spark starts this way.
	 * PRE: Client thread.
	 * POST: The spark is added, unless the cap is full.
	 * RETURN: the spark, or null when the cap is full
	 * THROWS: Nothing.
	 */
	private Particle<HdKind> spark(double x, double y, double z, double vx, double vy, double vz, double gravity,
		double airDrag, double life, double size, Ramp ramp, double line)
	{
		Particle<HdKind> p = effects.add(HdKind.SPARK, x, y, z, vx, vy, vz, gravity, life, ramp.at(0), size);
		drag(p, airDrag);
		HdLook look = lookOf(p);
		look.ramp = ramp;
		look.line = line;
		return p;
	}

	/**
	 * WHAT: Adds a drop of water.
	 * FUNCTION: A DROP leaving the water at SPLASH_HEIGHT, falling at DROP_GRAVITY; it ends with a ripple
	 * where it lands.
	 * WHY: Splashes and jets.
	 * PRE: Client thread.
	 * POST: The drop is added, unless the cap is full.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void drop(double x, double y, double vx, double vy, double vz, double size, int rgb)
	{
		effects.add(HdKind.DROP, x, y, SPLASH_HEIGHT, vx, vy, vz, DROP_GRAVITY, SPLASH_DROP_LIFE, rgb, size);
	}

	/**
	 * WHAT: Adds a glint: a turning star that swells and fades.
	 * FUNCTION: A GLINT with the speeds, life, size and colour given, turning at spin radians per second.
	 * WHY: Every glint starts this way.
	 * PRE: Client thread.
	 * POST: The glint is added, unless the cap is full.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void glint(double x, double y, double z, double vx, double vy, double vz, double life, double size,
		int rgb, double spin)
	{
		Particle<HdKind> p = effects.add(HdKind.GLINT, x, y, z, vx, vy, vz, 0, life, rgb, size);
		tumble(p, spin, 0);
	}

	/**
	 * WHAT: Adds a flash: a light that swells a little and fades fast.
	 * FUNCTION: A still FLASH with the life, size, colour and strength given.
	 * WHY: Every flash starts this way.
	 * PRE: Client thread.
	 * POST: The flash is added, unless the cap is full.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void flash(double x, double y, double z, double life, double size, int rgb, double alpha)
	{
		Particle<HdKind> p = effects.still(HdKind.FLASH, x, y, z, life, rgb, size);
		lookOf(p).alpha = alpha;
	}

	/**
	 * WHAT: Adds a ring on the ground.
	 * FUNCTION: A still RING growing from one radius to the other over its life.
	 * WHY: Every ground ring starts this way.
	 * PRE: Client thread; radii in local units.
	 * POST: The ring is added, unless rings are off or the cap is full.
	 * RETURN: the ring, or null when skipped
	 * THROWS: Nothing.
	 */
	private Particle<HdKind> ring(double x, double y, double z, double startRadius, double endRadius, double life,
		double alpha, int rgb)
	{
		Particle<HdKind> p = effects.still(HdKind.RING, x, y, z, life, rgb, 1);
		HdLook look = lookOf(p);
		look.startRadius = startRadius;
		look.endRadius = endRadius;
		look.alpha = alpha;
		return p;
	}

	/**
	 * WHAT: Adds a burst: a ring facing the camera.
	 * FUNCTION: A still BURST_RING growing from one radius to the other over its life.
	 * WHY: Every burst starts this way.
	 * PRE: Client thread; radii in pixels at a scale of 1.
	 * POST: The burst is added, unless the cap is full.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void burstRing(double x, double y, double z, double startRadius, double endRadius, double life,
		double alpha, int rgb)
	{
		Particle<HdKind> p = effects.still(HdKind.BURST_RING, x, y, z, life, rgb, 1);
		HdLook look = lookOf(p);
		look.startRadius = startRadius;
		look.endRadius = endRadius;
		look.alpha = alpha;
	}

	/**
	 * WHAT: Adds a glow on the ground.
	 * FUNCTION: A still GLOW of the radius, colour and strength given, rising and fading by its envelope.
	 * WHY: Every ground glow starts this way.
	 * PRE: Client thread; radius in local units.
	 * POST: The glow is added, unless the cap is full.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void glow(double x, double y, double z, double radius, int rgb, double alpha, double life,
		HdLook.Envelope envelope)
	{
		Particle<HdKind> p = effects.still(HdKind.GLOW, x, y, z, life, rgb, 1);
		HdLook look = lookOf(p);
		look.startRadius = radius;
		look.alpha = alpha;
		look.envelope = envelope;
	}

	/**
	 * WHAT: Adds a mote on a curved trail.
	 * FUNCTION: A MOTE with the speeds, life, size and colour given, remembering spots of its path.
	 * WHY: Every mote starts this way.
	 * PRE: Client thread.
	 * POST: The mote is added, unless the cap is full.
	 * RETURN: the mote, or null when the cap is full
	 * THROWS: Nothing.
	 */
	private Particle<HdKind> mote(double x, double y, double z, double vx, double vy, double vz, double life,
		double size, int rgb, int spots)
	{
		Particle<HdKind> p = effects.add(HdKind.MOTE, x, y, z, vx, vy, vz, 0, life, rgb, size);
		HdEffects.remember(p, spots);
		return p;
	}

	/**
	 * WHAT: A random shard outline, three or four cornered.
	 * FUNCTION: Shapes.shard() with the engine's random numbers.
	 * WHY: Rock shards, bark flakes and nuggets.
	 * PRE: size in local units, above 0.
	 * POST: Nothing changes.
	 * RETURN: the outline
	 * THROWS: Nothing.
	 */
	private Path2D shard(double size)
	{
		int corners = effects.chance(SHARD_TRIANGLE_CHANCE) ? SHARD_FEWEST_CORNERS : SHARD_MOST_CORNERS;
		return Shapes.shard(corners, size, () -> effects.between(0, 1));
	}

	/**
	 * WHAT: Random crack lines out from a point.
	 * FUNCTION: n cracks, each CRACK_PIECES pieces long, wandering by up to CRACK_BEND per piece.
	 * WHY: The cracks where a pickaxe hits, drawn by the HD painter's cracks().
	 * PRE: n is 1 or more.
	 * POST: Nothing changes.
	 * RETURN: the lines, in pixels at a scale of 1, from (0, 0)
	 * THROWS: Nothing.
	 */
	private Path2D cracks(int n)
	{
		Path2D lines = new Path2D.Double();
		for (int i = 0; i < n; i++)
		{
			double angle = effects.between(0, Particles.FULL_CIRCLE);
			double x = 0;
			double y = 0;
			lines.moveTo(x, y);
			for (int piece = 0; piece < CRACK_PIECES; piece++)
			{
				angle += effects.between(-CRACK_BEND, CRACK_BEND);
				double length = effects.between(CRACK_PIECE_LOW, CRACK_PIECE_HIGH);
				x += Math.cos(angle) * length;
				y += Math.sin(angle) * length;
				lines.lineTo(x, y);
			}
		}
		return lines;
	}

	/**
	 * WHAT: A particle's look, or the spare when no particle was added.
	 * FUNCTION: HdEffects.look(p), or the spare for null.
	 * WHY: Recipes set look fields without a null check each time.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the look to set
	 * THROWS: Nothing.
	 */
	private HdLook lookOf(Particle<HdKind> p)
	{
		return p != null ? HdEffects.look(p) : spare;
	}

	/**
	 * WHAT: Sets a puff's fades.
	 * FUNCTION: Sets its look's fade in and fade out from.
	 * WHY: Many puffs fade their own way.
	 * PRE: Shares of the life, 0 to 1.
	 * POST: Set, when p is not null.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void fades(Particle<HdKind> p, double fadeIn, double fadeOutFrom)
	{
		HdLook look = lookOf(p);
		look.fadeIn = fadeIn;
		look.fadeOutFrom = fadeOutFrom;
	}

	/**
	 * WHAT: Sets the shadow under a flat piece.
	 * FUNCTION: Sets its look's shadow radius and strength.
	 * WHY: Leaves, petals and feathers each cast their own.
	 * PRE: radius in local units.
	 * POST: Set, when p is not null.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void shadow(Particle<HdKind> p, double radius, double alpha)
	{
		HdLook look = lookOf(p);
		look.shadow = radius;
		look.shadowAlpha = alpha;
	}

	/**
	 * WHAT: Sets a particle's air drag.
	 * FUNCTION: Sets it, when p is not null.
	 * WHY: Most recipes slow their pieces.
	 * PRE: airDrag is 0 or more.
	 * POST: Set.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private static void drag(Particle<HdKind> p, double airDrag)
	{
		if (p != null)
		{
			p.airDrag = airDrag;
		}
	}

	/**
	 * WHAT: Sets how a particle bounces.
	 * FUNCTION: Sets its most bounces, the share of upward speed kept on each, and the share of speed across the
	 * ground kept on landing, when p is not null.
	 * WHY: Shards, chips, nuggets, coins and sparks bounce their own way.
	 * PRE: most 0 or more; keep and skid 0 to 1.
	 * POST: Set.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private static void bounces(Particle<HdKind> p, int most, double keep, double skid)
	{
		if (p != null)
		{
			p.maxBounces = most;
			p.bounceKeep = keep;
			p.skidKeep = skid;
		}
	}

	/**
	 * WHAT: Sets how a particle turns and flips.
	 * FUNCTION: Sets its turn rate on the screen (spin) and its flip rate, when p is not null.
	 * WHY: Flat pieces and glints tumble at their own rates.
	 * PRE: Radians per second.
	 * POST: Set.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private static void tumble(Particle<HdKind> p, double spin, double flipRate)
	{
		if (p != null)
		{
			p.spin = spin;
			p.flipRate = flipRate;
		}
	}

	/**
	 * WHAT: Makes sure a spot is real numbers.
	 * FUNCTION: Checks.finite() on each.
	 * WHY: Every recipe's guard, so a bad spot fails loudly at the plugin's call, not as NaN particles.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: IllegalArgumentException naming the first that isn't a real number.
	 */
	private static void spot(double x, double y, double z)
	{
		Checks.finite(x, "x");
		Checks.finite(y, "y");
		Checks.finite(z, "z");
	}

	/**
	 * WHAT: The speed along x of something thrown forward along a heading, with some sideways.
	 * FUNCTION: forward along the heading plus side along its left.
	 * WHY: Pickaxe sparks and nuggets fly out of the rock face.
	 * PRE: heading in radians.
	 * POST: Nothing changes.
	 * RETURN: the speed along x
	 * THROWS: Nothing.
	 */
	private static double forwardX(double heading, double forward, double side)
	{
		return Math.cos(heading) * forward - Math.sin(heading) * side;
	}

	/**
	 * WHAT: The speed along y of something thrown forward along a heading, with some sideways.
	 * FUNCTION: As forwardX().
	 * WHY: As forwardX().
	 * PRE: heading in radians.
	 * POST: Nothing changes.
	 * RETURN: the speed along y
	 * THROWS: Nothing.
	 */
	private static double forwardY(double heading, double forward, double side)
	{
		return Math.sin(heading) * forward + Math.cos(heading) * side;
	}

	/**
	 * WHAT: A point part way from one number to another.
	 * FUNCTION: a + (b - a) * f.
	 * WHY: Spots along a gem.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the point
	 * THROWS: Nothing.
	 */
	private static double lerp(double a, double b, double f)
	{
		return a + (b - a) * f;
	}
}
