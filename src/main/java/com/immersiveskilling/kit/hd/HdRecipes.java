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
import com.immersiveskilling.kit.paint.Ramp;
import com.immersiveskilling.kit.paint.Shapes;
import com.immersiveskilling.kit.particles.Particle;
import com.immersiveskilling.kit.particles.Particles;
import java.awt.geom.Path2D;

/**
 * The HD effects the skilling plugins use: forge sparks, rock shards, splinters, leaves, sizzling, splashes, leaping
 * fish, rune crafting and level ups. One call plays each. The rest are in HdExtras, in a package of its own, so a
 * plugin that doesn't need them can leave them out.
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
	public static final double EMBER_FLICKER_LOW = 14;
	/** The fastest an ember flickers, in radians per second. */
	public static final double EMBER_FLICKER_HIGH = 24;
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
	public static final double SLOW_FADE_IN = 0.2;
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
	public static final double LEAF_DRAG = 2.4;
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
	public static final int GOLD_GLOW_RGB = 0xFFC84A;
	/** How strong a level-up's glow on the ground is. */
	static final double LEVEL_GLOW_ALPHA = 0.3;
	/** How many spots of its path an idle or burst mote remembers. */
	public static final int RUNE_SHORT_SPOTS = 8;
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
	public static final double WISP_SIZE = 1.8;

	/** The engine these recipes fire into. */
	private final HdEffects effects;
	/**
	 * Where a recipe's look settings go when the cap is full and nothing was added; never drawn, so writes to it
	 * are harmless and the recipes need no null checks for their looks.
	 */
	private final HdLook spare = new HdLook();

	/** The recipes for one HD engine. */
	HdRecipes(HdEffects effects)
	{
		this.effects = effects;
	}

	/** Embers lifting from a spot. */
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

	/** A hammer hitting hot metal on an anvil. */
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

	/** A pickaxe biting into a rock. */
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

	/** A nugget of ore flying out of the rock, glinting, then lying where it lands. */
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

	/** An axe biting into a tree. */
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

	/** A couple of leaves shaken loose, rocking and swaying down to the ground. */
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

	/** Food sizzling on a fire. */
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

	/** A splash on water. */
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

	/** A fish leaping out of the water and diving back in. */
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

	/** A level up. */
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

	/** Runes being made at an altar. */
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

	/** Forge sparks, all round or aimed. */
	public void sparkBurst(double x, double y, double z, int n, boolean aimed, double heading)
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

	/** One rock shard breaking off. */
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

	/** One puff of rock dust rolling out. */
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

	/** A wave of dust rolling out over the ground. */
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

	/** One wood chip or splinter flying off. */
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

	/** One plume of steam. */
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

	/** A splash's jet: a column of drops, each higher and smaller. */
	private void jet(double x, double y)
	{
		for (int i = 0; i < effects.count(JET_DROPS); i++)
		{
			drop(x + effects.between(-JET_JITTER, JET_JITTER), y + effects.between(-JET_JITTER, JET_JITTER),
				effects.between(-JET_SCATTER, JET_SCATTER), effects.between(-JET_SCATTER, JET_SCATTER),
				JET_UP + i * JET_UP_STEP, JET_SIZE - i * JET_SIZE_STEP, JET_RGB);
		}
	}

	/** Puffs of foam rolling out from a splash. */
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

	/** One wave spreading from a splash. */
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

	/** One mote spiralling up round the player. */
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

	/** One glint twinkling near a level up. */
	private void levelGlint(double x, double y, double z)
	{
		double angle = effects.between(0, Particles.FULL_CIRCLE);
		double reach = effects.between(LEVEL_GLINT_NEAREST, LEVEL_GLINT_FURTHEST);
		glint(x + Math.cos(angle) * reach, y + Math.sin(angle) * reach,
			z + effects.between(LEVEL_GLINT_LOWEST, LEVEL_GLINT_HIGHEST), 0, 0, 0,
			effects.between(LEVEL_GLINT_LIFE_LOW, LEVEL_GLINT_LIFE_HIGH), LEVEL_GLINT_SIZE, PALE_GOLD_RGB,
			effects.between(-LEVEL_GLINT_SPIN, LEVEL_GLINT_SPIN));
	}

	/** One mote homing in on an altar. */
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

	/** The moment runes are made. */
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

	/** Adds a puff: smoke, ink or steam. */
	public Particle<HdKind> puff(HdKind kind, double x, double y, double z, double vx, double vy, double vz,
		double life, int rgb, double startRadius, double endRadius, double alpha)
	{
		Particle<HdKind> p = effects.add(kind, x, y, z, vx, vy, vz, 0, life, rgb, 1);
		HdLook look = lookOf(p);
		look.startRadius = startRadius;
		look.endRadius = endRadius;
		look.alpha = alpha;
		return p;
	}

	/** Adds a spark. */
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

	/** Adds a drop of water. */
	private void drop(double x, double y, double vx, double vy, double vz, double size, int rgb)
	{
		effects.add(HdKind.DROP, x, y, SPLASH_HEIGHT, vx, vy, vz, DROP_GRAVITY, SPLASH_DROP_LIFE, rgb, size);
	}

	/** Adds a glint: a turning star that swells and fades. */
	public void glint(double x, double y, double z, double vx, double vy, double vz, double life, double size,
		int rgb, double spin)
	{
		Particle<HdKind> p = effects.add(HdKind.GLINT, x, y, z, vx, vy, vz, 0, life, rgb, size);
		tumble(p, spin, 0);
	}

	/** Adds a flash: a light that swells a little and fades fast. */
	public void flash(double x, double y, double z, double life, double size, int rgb, double alpha)
	{
		Particle<HdKind> p = effects.still(HdKind.FLASH, x, y, z, life, rgb, size);
		lookOf(p).alpha = alpha;
	}

	/** Adds a ring on the ground. */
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

	/** Adds a burst: a ring facing the camera. */
	public void burstRing(double x, double y, double z, double startRadius, double endRadius, double life,
		double alpha, int rgb)
	{
		Particle<HdKind> p = effects.still(HdKind.BURST_RING, x, y, z, life, rgb, 1);
		HdLook look = lookOf(p);
		look.startRadius = startRadius;
		look.endRadius = endRadius;
		look.alpha = alpha;
	}

	/** Adds a glow on the ground. */
	public void glow(double x, double y, double z, double radius, int rgb, double alpha, double life,
		HdLook.Envelope envelope)
	{
		Particle<HdKind> p = effects.still(HdKind.GLOW, x, y, z, life, rgb, 1);
		HdLook look = lookOf(p);
		look.startRadius = radius;
		look.alpha = alpha;
		look.envelope = envelope;
	}

	/** Adds a mote on a curved trail. */
	public Particle<HdKind> mote(double x, double y, double z, double vx, double vy, double vz, double life,
		double size, int rgb, int spots)
	{
		Particle<HdKind> p = effects.add(HdKind.MOTE, x, y, z, vx, vy, vz, 0, life, rgb, size);
		HdEffects.remember(p, spots);
		return p;
	}

	/** A random shard outline, three or four cornered. */
	private Path2D shard(double size)
	{
		int corners = effects.chance(SHARD_TRIANGLE_CHANCE) ? SHARD_FEWEST_CORNERS : SHARD_MOST_CORNERS;
		return Shapes.shard(corners, size, () -> effects.between(0, 1));
	}

	/** Random crack lines out from a point. */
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

	/** A particle's look, or the spare when no particle was added. */
	public HdLook lookOf(Particle<HdKind> p)
	{
		return p != null ? HdEffects.look(p) : spare;
	}

	/** Sets a puff's fades. */
	public void fades(Particle<HdKind> p, double fadeIn, double fadeOutFrom)
	{
		HdLook look = lookOf(p);
		look.fadeIn = fadeIn;
		look.fadeOutFrom = fadeOutFrom;
	}

	/** Sets the shadow under a flat piece. */
	public void shadow(Particle<HdKind> p, double radius, double alpha)
	{
		HdLook look = lookOf(p);
		look.shadow = radius;
		look.shadowAlpha = alpha;
	}

	/** Sets a particle's air drag. */
	public static void drag(Particle<HdKind> p, double airDrag)
	{
		if (p != null)
		{
			p.airDrag = airDrag;
		}
	}

	/** Sets how a particle bounces. */
	public static void bounces(Particle<HdKind> p, int most, double keep, double skid)
	{
		if (p != null)
		{
			p.maxBounces = most;
			p.bounceKeep = keep;
			p.skidKeep = skid;
		}
	}

	/** Sets how a particle turns and flips. */
	public static void tumble(Particle<HdKind> p, double spin, double flipRate)
	{
		if (p != null)
		{
			p.spin = spin;
			p.flipRate = flipRate;
		}
	}

	/** Makes sure a spot is real numbers. */
	public static void spot(double x, double y, double z)
	{
		Checks.finite(x, "x");
		Checks.finite(y, "y");
		Checks.finite(z, "z");
	}

	/** The speed along x of something thrown forward along a heading, with some sideways. */
	private static double forwardX(double heading, double forward, double side)
	{
		return Math.cos(heading) * forward - Math.sin(heading) * side;
	}

	/** The speed along y of something thrown forward along a heading, with some sideways. */
	private static double forwardY(double heading, double forward, double side)
	{
		return Math.sin(heading) * forward + Math.cos(heading) * side;
	}
}
