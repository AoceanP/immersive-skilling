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
import com.immersiveskilling.kit.paint.Colours;
import com.immersiveskilling.kit.paint.Fades;
import com.immersiveskilling.kit.paint.HdPainter;
import com.immersiveskilling.kit.paint.ParticlePainter;
import com.immersiveskilling.kit.paint.Ramp;
import com.immersiveskilling.kit.paint.Shapes;
import com.immersiveskilling.kit.particles.Particle;
import com.immersiveskilling.kit.particles.PathMemory;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.LinearGradientPaint;
import java.awt.Paint;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.QuadCurve2D;
import java.awt.geom.Rectangle2D;

/**
 * WHAT: How each HD kind is drawn.
 * FUNCTION: ground() draws a particle's ground pass (its shadow, ring or glow) and air() the thing itself at its
 * screen spot, each picked by kind. Sizes in pixels are scaled by the HD painter's scaleAt(), so they follow the
 * camera's zoom; sizes in the world are measured with the shared painter's pixels(). The HD look adds the second
 * layers, gradients and details; the Low look leaves them out.
 * WHY: The approved preview's drawing, number for number, on the kit's painters.
 * PRE: Client thread, while rendering; g in plain screen pixels.
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: Not applicable.
 */
final class HdDraw
{
	/** Pure white. */
	static final int WHITE_RGB = 0xFFFFFF;
	/** Pure black, for shadows. */
	static final int BLACK_RGB = 0x000000;
	/** How many seconds before its end a resting thing starts to fade. */
	static final double REST_FADE_SECONDS = 0.5;
	/** How much a flash grows over its life, as a share of its size. */
	static final double FLASH_GROWTH = 0.6;
	/** How far back a spark's trail reaches when its look doesn't say, in seconds. */
	static final double SPARK_TAIL = 0.05;
	/** How thick a spark's trail is when its look doesn't say, in pixels at a scale of 1. */
	static final double SPARK_LINE = 1.4;
	/** The radius of a scorch mark, in pixels at a scale of 1. */
	static final double SCORCH_RADIUS = 1.8;
	/** The dark red a scorch mark cools to. */
	static final int SCORCH_COOL_RGB = 0x3a0e04;
	/** How steeply a scorch mark fades: its strength is (1 - age) to this power. */
	static final double SCORCH_FADE_POWER = 1.4;
	/** How much of its life an ember takes to fade in. */
	static final double EMBER_FADE_IN = 0.1;
	/** Where in its life an ember starts to fade out. */
	static final double EMBER_FADE_OUT_FROM = 0.5;
	/** An ember's strength at the bottom of its flicker. */
	static final double EMBER_FLICKER_BASE = 0.55;
	/** How much an ember's flicker adds at its top. */
	static final double EMBER_FLICKER_SWING = 0.45;
	/** How thick an ember's trail is, in pixels at a scale of 1. */
	static final double EMBER_TRAIL_WIDTH = 1.1;
	/** How strong an ember's trail is, as a share of the ember. */
	static final double EMBER_TRAIL_ALPHA = 0.55;
	/** The smallest radius a puff is drawn at, in pixels. */
	static final double MIN_PUFF_RADIUS = 2;
	/** How far left of a puff's middle its lit top sits, as a share of its radius. */
	static final double LIT_TOP_LEFT = 0.18;
	/** How far above a puff's middle its lit top sits, as a share of its radius. */
	static final double LIT_TOP_UP = 0.26;
	/** The radius of a puff's lit top, as a share of its radius. */
	static final double LIT_TOP_SIZE = 0.62;
	/** How strong a lit top is, as a share of the puff. */
	static final double LIT_TOP_ALPHA = 0.5;
	/** The colour of ink's violet rim. */
	static final int INK_RIM_RGB = 0x8a5ad8;
	/** The radius of ink's violet rim, as a share of the bloom. */
	static final double INK_RIM_SIZE = 1.15;
	/** How strong ink's violet rim is, as a share of the bloom. */
	static final double INK_RIM_ALPHA = 0.16;
	/** The colour of ink's dark heart. */
	static final int INK_CORE_RGB = 0x0c0612;
	/** The radius of ink's dark heart, as a share of the bloom. */
	static final double INK_CORE_SIZE = 0.55;
	/** How strong ink's dark heart is, as a share of the bloom. */
	static final double INK_CORE_ALPHA = 0.5;
	/** The colours ink passes through as it spreads. */
	static final Ramp INK_RAMP = new Ramp(0x2b1040).then(1, 0x150a1e);
	/** The colours a flame passes through as it rises. */
	static final Ramp FLAME_RAMP = new Ramp(0xFFF1B8).then(0.28, 0xFFB444).then(0.65, 0xF0621C).then(1, 0x8E2210);
	/** How much of its life a flame takes to fade in. */
	static final double FLAME_FADE_IN = 0.12;
	/** Where in its life a flame starts to fade out. */
	static final double FLAME_FADE_OUT_FROM = 0.5;
	/** The smallest size a flame is drawn at, in pixels. */
	static final double FLAME_MIN_SIZE = 1.5;
	/** The size a flame shrinks to by the end of its life, in local units. */
	static final double FLAME_END_SIZE = 3;
	/** The speed along x that leans a flame by a full share of its height, in local units per second. */
	static final double FLAME_LEAN_SPEED = 300;
	/** The furthest a flame leans, as a share of its height. */
	static final double FLAME_MAX_LEAN = 0.35;
	/** A flame's half-width at birth, as a share of its size. */
	static final double FLAME_HALF = 0.55;
	/** How much a flame's half-width narrows over its life, as a share of its size. */
	static final double FLAME_HALF_SHRINK = 0.2;
	/** A flame's height at birth, as a multiple of its size. */
	static final double FLAME_HEIGHT = 2.6;
	/** How much a flame's height grows over its life, as a multiple of its size. */
	static final double FLAME_HEIGHT_GROWTH = 1.1;
	/** How far up a flame its glow sits, as a share of its height. */
	static final double FLAME_GLOW_LIFT = 0.35;
	/** The half-width of a flame's glow, as a multiple of its size. */
	static final double FLAME_GLOW_WIDTH = 1.9;
	/** The half-height of a flame's glow, as a multiple of its height. */
	static final double FLAME_GLOW_HEIGHT = 1.1;
	/** How strong a flame's glow is, as a share of the flame. */
	static final double FLAME_GLOW_ALPHA = 0.12;
	/** How strong a flame's body is, as a share of its strength. */
	static final double FLAME_BODY_ALPHA = 0.85;
	/** The colour of a flame's hot core. */
	static final int FLAME_CORE_RGB = 0xFFF3C8;
	/** Until this share of its life a flame shows its hot core. */
	static final double FLAME_CORE_UNTIL = 0.6;
	/** How far below a flame's base its core sits, as a share of its half-width. */
	static final double FLAME_CORE_DROP = 0.15;
	/** The half-width of a flame's core, as a share of the flame's. */
	static final double FLAME_CORE_HALF = 0.5;
	/** The height of a flame's core, as a share of the flame's. */
	static final double FLAME_CORE_HEIGHT = 0.55;
	/** How strong a flame's core is at birth, as a share of the flame. */
	static final double FLAME_CORE_ALPHA = 0.75;
	/** How much of its life steam takes to fade in. */
	static final double STEAM_FADE_IN = 0.1;
	/** Where in its life steam starts to fade out. */
	static final double STEAM_FADE_OUT_FROM = 0.3;
	/** The colour of steam. */
	static final int STEAM_RGB = 0xF3F6F8;
	/** The half-width of a plume of steam, as a share of its radius. */
	static final double STEAM_WIDTH = 0.85;
	/** The half-height of a plume of steam, as a share of its radius. */
	static final double STEAM_HEIGHT = 1.35;
	/** The speed along x that leans steam by a radian, in local units per second. */
	static final double STEAM_LEAN_SPEED = 600;
	/** How far above a plume's middle its bright top sits, as a share of its radius. */
	static final double STEAM_TOP_UP = 0.3;
	/** The radius of a plume's bright top, as a share of its radius. */
	static final double STEAM_TOP_SIZE = 0.5;
	/** How strong a plume's bright top is, as a share of the plume. */
	static final double STEAM_TOP_ALPHA = 0.5;
	/** The narrowest a flat piece is drawn when edge-on, as a share of its width. */
	static final double CHIP_MIN_ACROSS = 0.14;
	/** How dark a chip is when edge-on to the light. */
	static final double CHIP_SHADE_BASE = 0.62;
	/** How much lighter a chip gets as it turns face-on. */
	static final double CHIP_SHADE_GAIN = 0.5;
	/** How much lighter a chip's edge is than its face. */
	static final double CHIP_EDGE_SHADE = 1.3;
	/** How strong a chip's edge is. */
	static final double CHIP_EDGE_ALPHA = 0.7;
	/** How dark a chip's bark is when edge-on. */
	static final double BARK_SHADE_BASE = 0.8;
	/** How much lighter a chip's bark gets as it turns face-on. */
	static final double BARK_SHADE_GAIN = 0.3;
	/** How wide a chip's bark strip is, as a share of its width. */
	static final double BARK_SHARE = 0.35;
	/** How far along a chip its grain reaches either side of the middle, as a share of its length. */
	static final double GRAIN_REACH = 0.42;
	/** Where a chip's first grain line sits, as a share of its width from the middle (above is below 0). */
	static final double GRAIN_FIRST = -0.12;
	/** Where a chip's second grain line sits, as a share of its width from the middle. */
	static final double GRAIN_SECOND = 0.2;
	/** How thick a chip's grain is, in pixels. */
	static final double GRAIN_LINE = 0.7;
	/** How dark a chip's grain is. */
	static final double GRAIN_SHADE = 0.8;
	/** How strong a chip's grain is. */
	static final double GRAIN_ALPHA = 0.6;
	/** How high off the ground a shadow has faded away, in local units. */
	static final double SHADOW_FADE_HEIGHT = 260;
	/** How strong a shadow stays once its thing has landed, as a share. */
	static final double SHADOW_RESTING_SHARE = 0.45;
	/** The radius of a nugget's glow, in pixels at a scale of 1. */
	static final double NUGGET_GLOW_SIZE = 9;
	/** The colour of a nugget's glow. */
	static final int NUGGET_GLOW_RGB = 0xFFB060;
	/** How strong a nugget's glow is. */
	static final double NUGGET_GLOW_ALPHA = 0.2;
	/** How often a nugget's star twinkles, in seconds. */
	static final double NUGGET_BEAT = 0.55;
	/** How far right and up of a nugget its star sits, in pixels. */
	static final double NUGGET_STAR_OFFSET = 2;
	/** The size of a nugget's star, in pixels at a scale of 1. */
	static final double NUGGET_STAR_SIZE = 7;
	/** The colour of a nugget's star. */
	static final int NUGGET_STAR_RGB = 0xFFE6B0;
	/** How fast a nugget's star turns, in radians per second. */
	static final double NUGGET_STAR_TURN = 0.8;
	/** A speck's radius, as a share of its size. */
	static final double SPECK_SHARE = 0.55;
	/** How strong grit is. */
	static final double GRIT_ALPHA = 0.9;
	/** The thickness of crack lines, in pixels at a scale of 1. */
	static final double CRACK_LINE = 1.1;
	/** The colour of crack lines. */
	static final int CRACK_RGB = 0xFFF3DC;
	/** How steeply cracks fade: their strength is (1 - age) to this power. */
	static final double CRACK_FADE_POWER = 1.6;
	/** How strong dust is. */
	static final double DUST_ALPHA = 0.85;
	/** How much of its life dust takes to fade in. */
	static final double DUST_FADE_IN = 0.05;
	/** Where in its life dust starts to fade out. */
	static final double DUST_FADE_OUT_FROM = 0.6;
	/** How much of its life glitter takes to fade in. */
	static final double GLITTER_FADE_IN = 0.1;
	/** Where in its life glitter starts to fade out. */
	static final double GLITTER_FADE_OUT_FROM = 0.4;
	/** How fast glitter twinkles, in radians per second. */
	static final double GLITTER_TWINKLE = 25;
	/** Glitter's strength at the bottom of its twinkle. */
	static final double GLITTER_BASE = 0.6;
	/** How much glitter's twinkle adds at its top. */
	static final double GLITTER_SWING = 0.4;
	/** The radius of glitter's halo, in pixels at a scale of 1. */
	static final double GLITTER_HALO = 2.4;
	/** How strong glitter's halo is, as a share. */
	static final double GLITTER_HALO_ALPHA = 0.5;
	/** The radius of glitter's core, in pixels at a scale of 1. */
	static final double GLITTER_CORE = 0.8;
	/** How much glitter's core is mixed toward white. */
	static final double GLITTER_CORE_WHITE = 0.4;
	/** The narrowest a leaf or petal is drawn when edge-on, as a share of its width. */
	static final double LEAF_MIN_ACROSS = 0.15;
	/** How far a falling leaf rocks either way, in radians. */
	static final double LEAF_ROCK = 0.8;
	/** The pale green the underside of a leaf leans toward. */
	static final int LEAF_UNDERSIDE_RGB = 0xC8D890;
	/** How far the underside of a leaf leans toward its pale green. */
	static final double LEAF_UNDERSIDE_SHARE = 0.3;
	/** How dark a leaf is when edge-on. */
	static final double LEAF_SHADE_BASE = 0.72;
	/** How much lighter a leaf gets as it turns face-on. */
	static final double LEAF_SHADE_GAIN = 0.32;
	/** How dark a leaf's base is in its gradient, as a share of its shade. */
	static final double LEAF_BASE_SHADE = 0.85;
	/** The yellow-green a leaf's tip leans toward. */
	static final int LEAF_TIP_RGB = 0xD8E070;
	/** How far a leaf's tip leans toward its yellow-green. */
	static final double LEAF_TIP_SHARE = 0.25;
	/** How bright a leaf's tip is in its gradient, as a share of its shade. */
	static final double LEAF_TIP_SHADE = 1.05;
	/** Where a leaf's midrib starts, along its length (past the base, as a stalk). */
	static final double LEAF_RIB_START = -1.3;
	/** Where a leaf's midrib ends, along its length. */
	static final double LEAF_RIB_END = 0.9;
	/** Where a leaf's first pair of veins leaves the midrib. */
	static final double LEAF_VEIN_FIRST = -0.5;
	/** Where a leaf's second pair of veins leaves the midrib. */
	static final double LEAF_VEIN_SECOND = 0;
	/** Where a leaf's third pair of veins leaves the midrib. */
	static final double LEAF_VEIN_THIRD = 0.45;
	/** How far toward the tip a leaf's veins reach from the midrib. */
	static final double LEAF_VEIN_ALONG = 0.25;
	/** How far out to each side a leaf's veins reach. */
	static final double LEAF_VEIN_OUT = 0.28;
	/** How dark a leaf's veins are. */
	static final double LEAF_VEIN_SHADE = 0.62;
	/** How strong a leaf's veins are. */
	static final double LEAF_VEIN_ALPHA = 0.85;
	/** How far the underside of a petal leans toward white. */
	static final double PETAL_UNDERSIDE_WHITE = 0.35;
	/** How dark a petal is when edge-on. */
	static final double PETAL_SHADE_BASE = 0.78;
	/** How much lighter a petal gets as it turns face-on. */
	static final double PETAL_SHADE_GAIN = 0.28;
	/** How dark a petal's base is in its gradient, as a share of its shade. */
	static final double PETAL_BASE_SHADE = 0.82;
	/** How far a petal's tip leans toward white. */
	static final double PETAL_TIP_WHITE = 0.4;
	/** Where a petal's crease starts, along its length. */
	static final double PETAL_CREASE_START = -0.9;
	/** How far a petal's crease bows to one side, at its middle. */
	static final double PETAL_CREASE_BOW = 0.06;
	/** Where a petal's crease ends, along its length. */
	static final double PETAL_CREASE_END = 0.7;
	/** How thick a petal's crease is, in pixels. */
	static final double PETAL_CREASE_LINE = 0.7;
	/** How dark a petal's crease is. */
	static final double PETAL_CREASE_SHADE = 0.8;
	/** How strong a petal's crease is. */
	static final double PETAL_CREASE_ALPHA = 0.5;
	/** A feather's half-length, as a share of its size. */
	static final double FEATHER_HALF = 0.5;
	/** The narrowest a feather is drawn when edge-on, as a share of its width. */
	static final double FEATHER_MIN_ACROSS = 0.55;
	/** How far a falling feather rocks either way, in radians. */
	static final double FEATHER_ROCK = 0.75;
	/** How dark a feather is when edge-on. */
	static final double FEATHER_SHADE_BASE = 0.8;
	/** How much lighter a feather gets as it turns face-on. */
	static final double FEATHER_SHADE_GAIN = 0.22;
	/** The grey-brown a feather's tip leans toward. */
	static final int FEATHER_TIP_RGB = 0xB8B2A6;
	/** How far a feather's tip leans toward its grey-brown. */
	static final double FEATHER_TIP_SHARE = 0.35;
	/** Where a feather's quill starts, past its base. */
	static final double QUILL_START = -1.15;
	/** Where a feather's quill ends, at its tip. */
	static final double QUILL_END = 1;
	/** How far off the middle line a feather's quill sits at its base. */
	static final double QUILL_BASE_OFFSET = 0.01;
	/** How far off the middle line a feather's quill sits at its tip. */
	static final double QUILL_TIP_OFFSET = 0.02;
	/** How thick a feather's quill is, in pixels. */
	static final double QUILL_LINE = 1.2;
	/** The colour of a feather's quill. */
	static final int QUILL_RGB = 0x8f897e;
	/** How strong a feather's quill is. */
	static final double QUILL_ALPHA = 0.9;
	/** How many barbs a feather has along each side. */
	static final int BARB_COUNT = 6;
	/** Where a feather's first barb would sit, one step before the first drawn. */
	static final double BARB_FIRST = -0.75;
	/** How far apart a feather's barbs are along it. */
	static final double BARB_STEP = 0.24;
	/** How far back toward the base a barb on the broad side slants. */
	static final double BARB_BROAD_BACK = 0.16;
	/** How far out a barb on the broad side reaches. */
	static final double BARB_BROAD_OUT = 0.32;
	/** How far back toward the base a barb on the narrow side slants. */
	static final double BARB_NARROW_BACK = 0.14;
	/** How far out a barb on the narrow side reaches. */
	static final double BARB_NARROW_OUT = 0.24;
	/** How thick a feather's barbs are, in pixels. */
	static final double BARB_LINE = 0.7;
	/** The colour of a feather's barbs. */
	static final int BARB_RGB = 0xcfc8bb;
	/** How strong a feather's barbs are. */
	static final double BARB_ALPHA = 0.75;
	/** Where the tuft of down at a feather's base sits, along its length. */
	static final double DOWN_AT = -0.92;
	/** How long the tuft of down at a feather's base is, either side of its middle. */
	static final double DOWN_ALONG = 0.16;
	/** How wide the tuft of down at a feather's base is, either side of its middle. */
	static final double DOWN_ACROSS = 0.2;
	/** How strong the tuft of down is. */
	static final double DOWN_ALPHA = 0.7;
	/** How strong a wisp of fluff is. */
	static final double FLUFF_ALPHA = 0.55;
	/** How much of its life fluff takes to fade in. */
	static final double FLUFF_FADE_IN = 0.1;
	/** Where in its life fluff starts to fade out. */
	static final double FLUFF_FADE_OUT_FROM = 0.5;
	/** The smallest radius fluff is drawn at, in pixels. */
	static final double FLUFF_MIN_RADIUS = 1.5;
	/** A coin's radius, in local units. */
	static final double COIN_RADIUS = 7;
	/** The radius of a coin's shadow, in local units. */
	static final double COIN_SHADOW = 9;
	/** How dark a coin's shadow is. */
	static final double COIN_SHADOW_ALPHA = 0.3;
	/** How high off the ground a coin's shadow has faded away, in local units. */
	static final double COIN_SHADOW_HEIGHT = 300;
	/** How high a resting coin's face sits, so it shows above the ground, in local units. */
	static final double COIN_REST_HEIGHT = 0.5;
	/** How many points a resting coin's face is drawn with. */
	static final int COIN_REST_POINTS = 16;
	/** The gold of a resting coin's face. */
	static final int COIN_REST_RGB = 0xE6B634;
	/** The dark gold of a resting coin's rim. */
	static final int COIN_REST_RIM_RGB = 0x8F6414;
	/** The radius of a resting coin's raised ring, in local units. */
	static final double COIN_REST_RING = 4.6;
	/** How high a resting coin's raised ring sits, in local units. */
	static final double COIN_REST_RING_HEIGHT = 0.6;
	/** How many points a resting coin's raised ring is drawn with. */
	static final int COIN_REST_RING_POINTS = 14;
	/** The colour of a coin's raised ring. */
	static final int COIN_RING_RGB = 0xB8862A;
	/** How strong a resting coin's raised ring is. */
	static final double COIN_REST_RING_ALPHA = 0.8;
	/** How thick a resting coin's raised ring is, in pixels. */
	static final double COIN_REST_RING_LINE = 0.7;
	/** How often a shiny resting coin glints, in seconds. */
	static final double COIN_BEAT = 1.1;
	/** The share of each beat a resting coin's glint lasts. */
	static final double COIN_GLINT_SHARE = 0.35;
	/** The size of a resting coin's glint, in pixels at a scale of 1. */
	static final double COIN_REST_GLINT_SIZE = 5;
	/** The colour of a coin's glints. */
	static final int COIN_STAR_RGB = 0xFFF4C8;
	/** The turn of a coin's glints, in radians. */
	static final double COIN_STAR_TURN = 0.3;
	/** The narrowest a flying coin is drawn when edge-on, as a share of its radius. */
	static final double COIN_MIN_ACROSS = 0.1;
	/** Below this share of face-on, a flying coin is drawn as its edge. */
	static final double COIN_EDGE_ON = 0.2;
	/** The thinnest a coin's edge is drawn, in pixels. */
	static final double COIN_EDGE_MIN = 0.8;
	/** The thinnest a coin's edge is drawn, as a share of its radius. */
	static final double COIN_EDGE_SHARE = 0.12;
	/** The colour of a coin's edge. */
	static final int COIN_EDGE_RGB = 0xA87A1C;
	/** The colour of the light along a coin's edge. */
	static final int COIN_EDGE_LIGHT_RGB = 0xE8C060;
	/** How strong the light along a coin's edge is. */
	static final double COIN_EDGE_LIGHT_ALPHA = 0.7;
	/** How wide the light along a coin's edge is, as a share of the edge. */
	static final double COIN_EDGE_LIGHT_SHARE = 0.4;
	/** How thick a coin looks from the side, as a share of its radius. */
	static final double COIN_THICKNESS = 0.2;
	/** The colour of a coin's side. */
	static final int COIN_SIDE_RGB = 0x8A5E14;
	/** The gold of a flying coin's face. */
	static final int COIN_FACE_RGB = 0xF0C23C;
	/** How dark a coin's face is when edge-on. */
	static final double COIN_SHADE_BASE = 0.72;
	/** How much lighter a coin's face gets as it turns face-on. */
	static final double COIN_SHADE_GAIN = 0.32;
	/** How thick a coin's rim is, as a share of its radius. */
	static final double COIN_RIM_SHARE = 0.12;
	/** The thinnest a coin's rim is, in pixels. */
	static final double COIN_RIM_MIN = 0.7;
	/** The colour of a flying coin's rim. */
	static final int COIN_RIM_RGB = 0x9A6A18;
	/** The radius of a coin's raised ring, as a share of its radius. */
	static final double COIN_RING_SHARE = 0.68;
	/** How thick a coin's raised ring is, as a share of its radius. */
	static final double COIN_RING_LINE_SHARE = 0.07;
	/** The thinnest a coin's raised ring is, in pixels. */
	static final double COIN_RING_LINE_MIN = 0.5;
	/** How strong a flying coin's raised ring is. */
	static final double COIN_RING_ALPHA = 0.7;
	/** How far left of the middle a coin's sheen sits, as a share of its width. */
	static final double COIN_SHEEN_LEFT = 0.28;
	/** How far above the middle a coin's sheen sits, as a share of its radius. */
	static final double COIN_SHEEN_UP = 0.32;
	/** The half-width of a coin's sheen, as a share of its width. */
	static final double COIN_SHEEN_WIDTH = 0.3;
	/** The half-height of a coin's sheen, as a share of its radius. */
	static final double COIN_SHEEN_HEIGHT = 0.24;
	/** The colour of a coin's sheen. */
	static final int COIN_SHEEN_RGB = 0xFFF4C0;
	/** How strong a coin's sheen is when face-on. */
	static final double COIN_SHEEN_ALPHA = 0.55;
	/** Above this share of face-on, a shiny flying coin glints. */
	static final double COIN_FLASH_FACING = 0.92;
	/** How far up and left of a flying coin's middle its glint sits, as a share of its radius. */
	static final double COIN_FLASH_OFFSET = 0.3;
	/** The size of a flying coin's glint, in pixels at a scale of 1. */
	static final double COIN_FLASH_SIZE = 6;
	/** How thick a ground ring is when its look doesn't say, in pixels. */
	static final double RING_LINE = 1.5;
	/** How steeply rings fade: their strength is (1 - age) to this power. */
	static final double RING_FADE_POWER = 1.3;
	/** The radius of a thick ring's inner echo, as a share of the ring. */
	static final double RING_ECHO_SIZE = 0.95;
	/** How strong a thick ring's inner echo is, as a share of the ring. */
	static final double RING_ECHO_ALPHA = 0.35;
	/** How thick a wave is at its start, in pixels. */
	static final double WAVE_LINE_START = 2.2;
	/** How thick a wave is at its end, in pixels. */
	static final double WAVE_LINE_END = 1;
	/** How much wider than its wave a trough is, as a share. */
	static final double TROUGH_SIZE = 1.04;
	/** How much further out than its wave a trough sits, in local units. */
	static final double TROUGH_OFFSET = 2;
	/** How much thicker than its wave a trough is, in pixels. */
	static final double TROUGH_EXTRA_LINE = 0.8;
	/** The dark blue of a wave's trough. */
	static final int TROUGH_RGB = 0x123447;
	/** How strong a wave's trough is, as a share of the wave. */
	static final double TROUGH_ALPHA = 0.55;
	/** The size of the glints riding a wave, in pixels at a scale of 1. */
	static final double WAVE_GLINT_SIZE = 4;
	/** How fast the glints riding a wave twinkle, in radians per second. */
	static final double WAVE_GLINT_TWINKLE = 9;
	/** How much the twinkle of a wave's glints is shifted per radian round it. */
	static final double WAVE_GLINT_SHIFT = 3;
	/** The turn of a wave's glints, in radians. */
	static final double WAVE_GLINT_TURN = 0.2;
	/** How far back a drop's trail reaches, in seconds. */
	static final double DROP_TAIL = 0.05;
	/** How thick a drop's trail is, in pixels at a scale of 1. */
	static final double DROP_LINE = 1.1;
	/** How strong a drop's trail is. */
	static final double DROP_TRAIL_ALPHA = 0.85;
	/** A drop's radius, as a share of its size. */
	static final double DROP_SHARE = 0.6;
	/** How strong a drop is. */
	static final double DROP_ALPHA = 0.95;
	/** The size above which a drop gets a highlight. */
	static final double DROP_HIGHLIGHT_FROM = 1.8;
	/** How far up and left of a drop's middle its highlight sits, as a share of its size. */
	static final double DROP_HIGHLIGHT_OFFSET = 0.2;
	/** The radius of a drop's highlight, as a share of its size. */
	static final double DROP_HIGHLIGHT_SIZE = 0.22;
	/** How strong a drop's highlight is. */
	static final double HIGHLIGHT_ALPHA = 0.9;
	/** A bubble's radius at birth, in pixels at a scale of 1. */
	static final double BUBBLE_START = 0.6;
	/** How much a bubble grows over its life, in pixels at a scale of 1. */
	static final double BUBBLE_GROWTH = 1.4;
	/** The colour of a bubble's skin. */
	static final int BUBBLE_RGB = 0xE6F6FF;
	/** How strong a bubble's skin is. */
	static final double BUBBLE_ALPHA = 0.8;
	/** How thick a bubble's skin is, in pixels. */
	static final float BUBBLE_LINE = 0.8f;
	/** How far up and left of a bubble's middle its highlight sits, as a share of its radius. */
	static final double BUBBLE_HIGHLIGHT_OFFSET = 0.35;
	/** The radius of a bubble's highlight, as a share of its radius. */
	static final double BUBBLE_HIGHLIGHT_SIZE = 0.3;
	/** How much of its life a mote takes to fade in. */
	static final double MOTE_FADE_IN = 0.15;
	/** Where in its life a mote starts to fade out. */
	static final double MOTE_FADE_OUT_FROM = 0.85;
	/** How thick a mote's trail is, in pixels at a scale of 1. */
	static final double MOTE_LINE = 1.4;
	/** How strong a mote's curving trail is, as a share of the mote. */
	static final double MOTE_TRACE_ALPHA = 0.8;
	/** How far back a mote's straight trail reaches when its look doesn't say, in seconds. */
	static final double MOTE_TAIL = 0.09;
	/** The radius of a mote's halo, as a multiple of its size. */
	static final double MOTE_HALO = 2.6;
	/** How strong a mote's halo is, as a share of the mote. */
	static final double MOTE_HALO_ALPHA = 0.22;
	/** How much of its life a helix mote takes to fade in. */
	static final double HELIX_FADE_IN = 0.12;
	/** Where in its life a helix mote starts to fade out. */
	static final double HELIX_FADE_OUT_FROM = 0.7;
	/** How fast a helix mote pulses, in radians per second. */
	static final double HELIX_PULSE = 20;
	/** A helix mote's size at the bottom of its pulse, as a share. */
	static final double HELIX_PULSE_BASE = 0.85;
	/** How much a helix mote's pulse adds at its top, as a share. */
	static final double HELIX_PULSE_SWING = 0.25;
	/** How thick a helix mote's trail is, in pixels at a scale of 1. */
	static final double HELIX_LINE = 1.3;
	/** How far ahead along its path a fish faces, in seconds of travel. */
	/**
	 * How many steps a ramp's colour moves through over a life. The baked-picture cache keeps one picture per colour,
	 * so a smooth ramp would bake a new one nearly every frame; at this many steps the change is too quick to see.
	 */
	static final int RAMP_STEPS = 16;
	static final double FISH_LOOK_AHEAD = 0.03;
	/** How many colour stops the fish's back, flank and belly gradient has. */
	static final int FISH_GRADIENT_STOPS = 3;
	/** A fish's half-length, as a share of its length. */
	static final double FISH_HALF = 0.5;
	/** Where a fish's colour gradient starts, above its middle line. */
	static final double FISH_BACK = -0.45;
	/** Where a fish's colour gradient ends, below its middle line. */
	static final double FISH_BELLY = 0.45;
	/** The dark blue-grey of a fish's back. */
	static final int FISH_BACK_RGB = 0x4d6676;
	/** The silver of a fish's flank. */
	static final int FISH_FLANK_RGB = 0xaab9c3;
	/** Where a fish's flank colour sits in its gradient. */
	static final float FISH_FLANK_STOP = 0.55f;
	/** The pale silver of a fish's belly. */
	static final int FISH_BELLY_RGB = 0xe4ecf0;
	/** Where a fish's sheen starts, as x then y. */
	static final double FISH_SHEEN_START_X = 0.78;
	/** Where a fish's sheen starts, y. */
	static final double FISH_SHEEN_START_Y = -0.14;
	/** Where a fish's sheen bends, x. */
	static final double FISH_SHEEN_BEND_X = 0.2;
	/** Where a fish's sheen bends, y. */
	static final double FISH_SHEEN_BEND_Y = -0.3;
	/** Where a fish's sheen ends, x. */
	static final double FISH_SHEEN_END_X = -0.45;
	/** Where a fish's sheen ends, y. */
	static final double FISH_SHEEN_END_Y = -0.12;
	/** How thick a fish's sheen is, in its own units. */
	static final double FISH_SHEEN_LINE = 0.06;
	/** A fish's sheen's strength at the bottom of its shimmer. */
	static final double FISH_SHEEN_BASE = 0.55;
	/** How much a fish's sheen's shimmer adds at its top. */
	static final double FISH_SHEEN_SWING = 0.3;
	/** How fast a fish's sheen shimmers, in radians per second. */
	static final double FISH_SHEEN_RATE = 18;
	/** Where a fish's side line starts, x. */
	static final double FISH_LINE_START_X = -0.4;
	/** Where a fish's side line starts, y. */
	static final double FISH_LINE_START_Y = 0.05;
	/** Where a fish's side line ends, x. */
	static final double FISH_LINE_END_X = 0.55;
	/** Where a fish's side line ends, y. */
	static final double FISH_LINE_END_Y = 0.06;
	/** How thick a fish's side line is, in its own units. */
	static final double FISH_SIDE_LINE = 0.03;
	/** The colour of a fish's side line. */
	static final int FISH_SIDE_LINE_RGB = 0x6f8796;
	/** How strong a fish's side line is. */
	static final double FISH_SIDE_LINE_ALPHA = 0.6;
	/** Where a fish's eye sits, x. */
	static final double FISH_EYE_X = 0.68;
	/** Where a fish's eye sits, y. */
	static final double FISH_EYE_Y = -0.08;
	/** The radius of a fish's eye, in its own units. */
	static final double FISH_EYE_SIZE = 0.07;
	/** The colour of a fish's eye. */
	static final int FISH_EYE_RGB = 0x1a1f24;
	/** How long an orb takes to fade in, in seconds. */
	static final double ORB_FADE_IN_SECONDS = 0.15;
	/** The width of a flying orb's outer trail, in pixels at a scale of 1. */
	static final double ORB_TRAIL_OUTER = 8;
	/** The colour of an orb's outer trail and halo. */
	static final int ORB_GLOW_RGB = 0xFFC24A;
	/** How strong a flying orb's outer trail is. */
	static final double ORB_TRAIL_OUTER_ALPHA = 0.16;
	/** The width of a flying orb's trail, in pixels at a scale of 1. */
	static final double ORB_TRAIL = 3;
	/** The colour of a flying orb's trail. */
	static final int ORB_TRAIL_RGB = 0xFFD66B;
	/** How strong a flying orb's trail is. */
	static final double ORB_TRAIL_ALPHA = 0.8;
	/** The radius of an orb's halo, in pixels at a scale of 1. */
	static final double ORB_HALO = 9;
	/** How strong an orb's halo is. */
	static final double ORB_HALO_ALPHA = 0.35;
	/** The radius of an orb's light, in pixels at a scale of 1. */
	static final double ORB_LIGHT = 4;
	/** The colour of an orb's light. */
	static final int ORB_LIGHT_RGB = 0xFFE7A0;
	/** The size of a hovering orb's twinkle, in pixels at a scale of 1. */
	static final double ORB_TWINKLE_SIZE = 6;
	/** How fast a hovering orb twinkles, in radians per second. */
	static final double ORB_TWINKLE_RATE = 14;
	/** How fast a hovering orb's twinkle turns, in radians per second. */
	static final double ORB_TWINKLE_TURN = 1.5;
	/** The colour of a hovering orb's twinkle. */
	static final int ORB_TWINKLE_RGB = 0xFFF0C0;
	/** How much of its life a speck takes to fade in. */
	static final double SPECK_FADE_IN = 0.05;
	/** Where in its life a speck starts to fade out. */
	static final double SPECK_FADE_OUT_FROM = 0.3;
	/** The radius of a speck's halo, as a multiple of its size. */
	static final double SPECK_HALO = 2.6;
	/** A speck's core radius, as a share of its size. */
	static final double SPECK_CORE = 0.7;
	/** How steeply a burst ring fades: its strength is (1 - age) to this power. */
	static final double BURST_FADE_POWER = 1.5;
	/** How thick a burst ring's soft outer stroke is, in pixels at a scale of 1. */
	static final double BURST_GLOW_LINE = 4;
	/** How strong a burst ring's soft outer stroke is, as a share. */
	static final double BURST_GLOW_ALPHA = 0.22;
	/** How thick a burst ring is when its look doesn't say, in pixels. */
	static final double BURST_LINE = 1.4;
	/** The most a burst ring's line grows with the zoom, as a scale. */
	static final double BURST_LINE_MAX_SCALE = 1.4;
	/** How long a firefly takes to fade in after it's made, in seconds. */
	static final double FIREFLY_FADE_IN_SECONDS = 0.8;
	/** How strong a firefly's light on the ground is at its brightest. */
	static final double FIREFLY_GROUND_ALPHA = 0.18;
	/** How high off the ground a firefly's light on it has faded away, in local units. */
	static final double FIREFLY_GROUND_HEIGHT = 400;
	/** The radius of a firefly's light on the ground, in local units. */
	static final double FIREFLY_GROUND_RADIUS = 50;
	/** The colour of a firefly's light on the ground. */
	static final int FIREFLY_GROUND_RGB = 0xC8F060;
	/** How bright a firefly must be to show its trail. */
	static final double FIREFLY_TRAIL_FROM = 0.05;
	/** How thick a firefly's trail is, in pixels at a scale of 1. */
	static final double FIREFLY_TRAIL = 1.6;
	/** The colour of a firefly's trail. */
	static final int FIREFLY_TRAIL_RGB = 0xD8FF70;
	/** How strong a firefly's trail is at its brightest. */
	static final double FIREFLY_TRAIL_ALPHA = 0.35;
	/** The radius of a firefly's halo, in pixels at a scale of 1. */
	static final double FIREFLY_HALO = 13;
	/** The colour of a firefly's halo. */
	static final int FIREFLY_HALO_RGB = 0xB8F050;
	/** How strong a firefly's halo is at its brightest. */
	static final double FIREFLY_HALO_ALPHA = 0.24;
	/** The radius of a firefly's light, in pixels at a scale of 1. */
	static final double FIREFLY_LIGHT = 3.4;
	/** The colour of a firefly's light. */
	static final int FIREFLY_LIGHT_RGB = 0xE2FF7A;
	/** How strong a firefly's light is while dark, so it never quite vanishes. */
	static final double FIREFLY_DIM = 0.12;
	/** How much of its life haze takes to fade in. */
	static final double HAZE_FADE_IN = 0.25;
	/** Where in its life haze starts to fade out. */
	static final double HAZE_FADE_OUT_FROM = 0.55;
	/** Below this strength haze isn't drawn. */
	static final double HAZE_FAINTEST = 0.003;
	/** How many pieces a haze ribbon is drawn in (it has one more point). */
	static final int HAZE_PIECES = 8;
	/** How fast haze wavers, in radians per second of the clock. */
	static final double HAZE_RATE = 3.1;
	/** How far apart in its waver each point of a haze ribbon is, in radians. */
	static final double HAZE_POINT_STEP = 0.75;
	/** How strong haze's second, faster waver is, as a share. */
	static final double HAZE_SECOND_SHARE = 0.35;
	/** How fast haze's second waver is, in radians per second of the clock. */
	static final double HAZE_SECOND_RATE = 5.3;
	/** How far apart in its second waver each point is, in radians. */
	static final double HAZE_SECOND_STEP = 1.3;
	/** How far right of the pale haze its dark shadow sits, in pixels at a scale of 1. */
	static final double HAZE_SHADOW_OFFSET = 1.6;
	/** The colour of haze's dark shadow. */
	static final int HAZE_SHADOW_RGB = 0x2a2520;
	/** How strong haze's dark shadow is, as a share. */
	static final double HAZE_SHADOW_ALPHA = 0.55;
	/** How wide haze's dark shadow is, as a share of the haze. */
	static final double HAZE_SHADOW_WIDTH = 0.6;
	/** How much of its life a tendril takes to fade in. */
	static final double TENDRIL_FADE_IN = 0.1;
	/** Where in its life a tendril starts to fade out. */
	static final double TENDRIL_FADE_OUT_FROM = 0.6;
	/** How strong a tendril is at most. */
	static final double TENDRIL_ALPHA = 0.8;
	/** How thick a tendril's violet glow is, in pixels at a scale of 1. */
	static final double TENDRIL_GLOW = 5.5;
	/** How strong a tendril's violet glow is, as a share. */
	static final double TENDRIL_GLOW_ALPHA = 0.2;
	/** How thick a tendril is, in pixels at a scale of 1. */
	static final double TENDRIL_LINE = 2.6;
	/** The colour of a tendril and a flying drop of ink. */
	static final int TENDRIL_RGB = 0x1a0b24;
	/** The radius of an ink stain, as a multiple of its drop's size. */
	static final double STAIN_SIZE = 2.2;
	/** The colour of an ink stain. */
	static final int STAIN_RGB = 0x14081c;
	/** How dark an ink stain is. */
	static final double STAIN_ALPHA = 0.6;
	/** A flying drop of ink's radius, as a share of its size. */
	static final double SPLAT_SHARE = 0.5;
	/** How strong a flying drop of ink is. */
	static final double SPLAT_ALPHA = 0.9;
	/** How strong a face flash is at its brightest. */
	static final double FACET_ALPHA = 0.55;
	/** How many numbers one face corner takes (x, y, z). */
	static final int CORNER_NUMBERS = 3;
	/** How much of its life a pillar takes to rise. */
	static final double PILLAR_RISE = 0.12;
	/** Where in its life a pillar starts to fade. */
	static final double PILLAR_FADE_FROM = 0.35;
	/** How far up a pillar's middle sits, as a share of its half-height. */
	static final double PILLAR_LIFT = 0.85;
	/** How strong a pillar is. */
	static final double PILLAR_ALPHA = 0.5;
	/** The half-width of a pillar's white core, as a share of the pillar. */
	static final double PILLAR_CORE_WIDTH = 0.35;
	/** The half-height of a pillar's white core, as a share of the pillar. */
	static final double PILLAR_CORE_HEIGHT = 1.05;
	/** How strong a pillar's white core is. */
	static final double PILLAR_CORE_ALPHA = 0.45;
	/** How long rays take to open, in seconds. */
	static final double RAYS_OPEN = 0.25;
	/** When rays start to close, in seconds. */
	static final double RAYS_CLOSE_FROM = 1.3;
	/** How long rays take to close, in seconds. */
	static final double RAYS_CLOSING = 0.6;
	/** How long rays take to reach full length, in seconds. */
	static final double RAYS_GROW = 0.4;
	/** How long rays are at first, as a share of their full length. */
	static final double RAYS_FIRST_LENGTH = 0.6;
	/** How many rays the main fan has. */
	static final int RAYS_MAIN_COUNT = 12;
	/** How long the main fan's rays are, in pixels at a scale of 1. */
	static final double RAYS_MAIN_LENGTH = 70;
	/** How much the main fan's rays grow and shrink, in pixels at a scale of 1. */
	static final double RAYS_MAIN_VARY = 35;
	/** How wide the main fan's rays are, in radians either side of their middle. */
	static final double RAYS_MAIN_HALF = 0.075;
	/** How strong the main fan is. */
	static final double RAYS_MAIN_ALPHA = 0.3;
	/** How many rays the fine fan has, in the HD look. */
	static final int RAYS_FINE_COUNT = 10;
	/** How long the fine fan's rays are, in pixels at a scale of 1. */
	static final double RAYS_FINE_LENGTH = 95;
	/** How much the fine fan's rays grow and shrink, in pixels at a scale of 1. */
	static final double RAYS_FINE_VARY = 30;
	/** How wide the fine fan's rays are, in radians either side of their middle. */
	static final double RAYS_FINE_HALF = 0.022;
	/** How strong the fine fan is. */
	static final double RAYS_FINE_ALPHA = 0.5;
	/** How far round the fine fan starts from the main one, in radians. */
	static final double RAYS_FINE_OFFSET = 0.3;
	/** How fast the fans turn, in radians per second (the fine one the other way). */
	static final double RAYS_TURN = 0.35;
	/** How fast the rays grow and shrink, in radians per second. */
	static final double RAYS_WOBBLE = 2.3;
	/** The radius of the light at the rays' heart, in pixels at a scale of 1. */
	static final double RAYS_HEART = 26;
	/** How strong the light at the rays' heart is. */
	static final double RAYS_HEART_ALPHA = 0.6;
	/** The size of the star at the rays' heart, in pixels at a scale of 1. */
	static final double RAYS_STAR = 14;
	/** The colour of the star at the rays' heart. */
	static final int RAYS_STAR_RGB = 0xFFF0C0;
	/** How fast the star at the rays' heart turns, in radians per second. */
	static final double RAYS_STAR_TURN = 0.8;

	/** The engine whose particles these are. */
	private final HdEffects effects;
	/** The HD painter. */
	private final HdPainter painter;
	/** Screen x of each spot of an orb's flight path, kept between calls so drawing makes no garbage. */
	private final double[] flightXs = new double[PathMemory.MAX_SPOTS + 1];
	/** Screen y of each spot of an orb's flight path. */
	private final double[] flightYs = new double[PathMemory.MAX_SPOTS + 1];
	/** Screen x of each point of a haze ribbon. */
	private final double[] hazeXs = new double[HAZE_PIECES + 1];
	/** Screen y of each point of a haze ribbon. */
	private final double[] hazeYs = new double[HAZE_PIECES + 1];

	/**
	 * WHAT: The drawing for one HD engine.
	 * FUNCTION: Keeps the engine and its painter.
	 * WHY: The drawing reads the look switch, the clock and the painter through them.
	 * PRE: effects is not null.
	 * POST: Ready.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	HdDraw(HdEffects effects)
	{
		this.effects = effects;
		painter = effects.getPainter();
	}

	/**
	 * WHAT: Draws one particle's ground pass.
	 * FUNCTION: Picks it by kind: shadows under flat pieces and coins, rings, waves, glows, a firefly's light on the
	 * ground and an ink stain.
	 * WHY: HdEffects.drawGround().
	 * PRE: Client thread, while rendering.
	 * POST: It may be drawn; g's settings are as they were.
	 * RETURN: Nothing.
	 * THROWS: Nothing of its own.
	 */
	void ground(Graphics2D g, Particle<HdKind> p)
	{
		HdLook look = HdEffects.look(p);
		switch (p.kind)
		{
			case CHIP:
			case NUGGET:
			case LEAF:
			case PETAL:
			case FEATHER:
				flatShadow(g, p, look);
				break;
			case COIN:
				if (!p.grounded)
				{
					painter.groundGlow(g, p.x, p.y, 0, COIN_SHADOW, BLACK_RGB,
						COIN_SHADOW_ALPHA * (1 - Motion.clamp(p.z / COIN_SHADOW_HEIGHT)));
				}
				break;
			case RING:
				ring(g, p, look);
				break;
			case WAVE:
				wave(g, p, look);
				break;
			case GLOW:
				painter.groundGlow(g, p.x, p.y, p.z, look.startRadius, p.rgb,
					look.alpha * envelope(look.envelope, p.progress()));
				break;
			case FIREFLY:
				painter.groundGlow(g, p.x, p.y, 0, FIREFLY_GROUND_RADIUS, FIREFLY_GROUND_RGB, FIREFLY_GROUND_ALPHA
					* look.bright * Motion.clamp(p.age / FIREFLY_FADE_IN_SECONDS)
					* (1 - Motion.clamp(p.z / FIREFLY_GROUND_HEIGHT)));
				break;
			case SPLAT:
				if (p.grounded)
				{
					painter.groundGlow(g, p.x, p.y, 0, p.size * STAIN_SIZE, STAIN_RGB, STAIN_ALPHA * restFade(p));
				}
				break;
			default:
				break;
		}
	}

	/**
	 * WHAT: Draws one particle's air pass, at its screen spot.
	 * FUNCTION: Picks it by kind.
	 * WHY: HdEffects.drawAir().
	 * PRE: Client thread, while rendering; (x, y) is its screen spot.
	 * POST: It may be drawn; g's settings are as they were.
	 * RETURN: Nothing.
	 * THROWS: Nothing of its own.
	 */
	void air(Graphics2D g, Particle<HdKind> p, double x, double y)
	{
		HdLook look = HdEffects.look(p);
		switch (p.kind)
		{
			case FLASH:
				flash(g, p, look, x, y);
				break;
			case SPARK:
				spark(g, p, look, x, y);
				break;
			case SCORCH:
				scorch(g, p, x, y);
				break;
			case EMBER:
				ember(g, p, look, x, y);
				break;
			case SMOKE:
				smoke(g, p, look, x, y);
				break;
			case INK:
				ink(g, p, look, x, y);
				break;
			case FLAME:
				flame(g, p, look, x, y);
				break;
			case STEAM:
				steam(g, p, look, x, y);
				break;
			case CHIP:
				chip(g, p, look, x, y);
				break;
			case NUGGET:
				nugget(g, p, look, x, y);
				break;
			default:
				airMore(g, p, look, x, y);
				break;
		}
	}

	/**
	 * WHAT: The rest of air(): the kinds after the nugget.
	 * FUNCTION: Picks them by kind.
	 * WHY: Keeps each switch a readable length.
	 * PRE: As air().
	 * POST: As air().
	 * RETURN: Nothing.
	 * THROWS: Nothing of its own.
	 */
	private void airMore(Graphics2D g, Particle<HdKind> p, HdLook look, double x, double y)
	{
		switch (p.kind)
		{
			case GRIT:
				painter.dot(g, x, y, p.size * scale(p, x, y) * SPECK_SHARE, p.rgb, GRIT_ALPHA);
				break;
			case CRACK:
				crack(g, p, look, x, y);
				break;
			case DUST:
				painter.dot(g, x, y, p.size * scale(p, x, y) * SPECK_SHARE, p.rgb,
					DUST_ALPHA * fade(p.progress(), DUST_FADE_IN, DUST_FADE_OUT_FROM));
				break;
			case GLITTER:
				glitter(g, p, x, y);
				break;
			case LEAF:
				leaf(g, p, x, y);
				break;
			case PETAL:
				petal(g, p, x, y);
				break;
			case FEATHER:
				feather(g, p, x, y);
				break;
			case FLUFF:
				painter.soft(g, x, y, Math.max(FLUFF_MIN_RADIUS, painter.getBase().pixels(p.x, p.y, p.z, x, y,
					p.size)), WHITE_RGB, FLUFF_ALPHA * fade(p.progress(), FLUFF_FADE_IN, FLUFF_FADE_OUT_FROM));
				break;
			case COIN:
				coin(g, p, look, x, y);
				break;
			case GLINT:
				painter.star(g, x, y, p.size * scale(p, x, y), Fades.swell(p.progress()) * look.alpha, p.rgb,
					p.angle);
				break;
			default:
				airRest(g, p, look, x, y);
				break;
		}
	}

	/**
	 * WHAT: The rest of air(): the kinds after the glint.
	 * FUNCTION: Picks them by kind.
	 * WHY: Keeps each switch a readable length.
	 * PRE: As air().
	 * POST: As air().
	 * RETURN: Nothing.
	 * THROWS: Nothing of its own.
	 */
	private void airRest(Graphics2D g, Particle<HdKind> p, HdLook look, double x, double y)
	{
		switch (p.kind)
		{
			case DROP:
				drop(g, p, x, y);
				break;
			case BUBBLE:
				bubble(g, p, x, y);
				break;
			case MOTE:
				mote(g, p, look, x, y);
				break;
			case HELIX:
				helix(g, p, x, y);
				break;
			case FISH:
				fish(g, p, look, x, y);
				break;
			case ORB:
				orb(g, p, look, x, y);
				break;
			case SPECK:
				speck(g, p, look, x, y);
				break;
			case BURST_RING:
				burstRing(g, p, look, x, y);
				break;
			case FIREFLY:
				firefly(g, p, look, x, y);
				break;
			case HAZE:
				haze(g, p, look, x, y);
				break;
			case TENDRIL:
				tendril(g, p, x, y);
				break;
			case SPLAT:
				if (!p.grounded)
				{
					painter.dot(g, x, y, p.size * scale(p, x, y) * SPLAT_SHARE, TENDRIL_RGB, SPLAT_ALPHA);
				}
				break;
			case FACET:
				facet(g, p, look);
				break;
			case PILLAR:
				pillar(g, p, look, x, y);
				break;
			case RAYS:
				rays(g, p, x, y);
				break;
			default:
				break;
		}
	}

	/**
	 * WHAT: A flash: a light that swells a little and fades fast.
	 * FUNCTION: Grows by FLASH_GROWTH over its life; its strength falls as the square of what's left.
	 * WHY: The white-hot moment of a hit.
	 * PRE: As air().
	 * POST: Drawn.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void flash(Graphics2D g, Particle<HdKind> p, HdLook look, double x, double y)
	{
		double u = p.progress();
		double left = 1 - u;
		painter.light(g, x, y, p.size * scale(p, x, y) * (1 + FLASH_GROWTH * u), p.rgb, left * left * look.alpha);
	}

	/**
	 * WHAT: A spark: a two-layer trail and a light, both cooling along its ramp.
	 * FUNCTION: Its place on the ramp runs from its ramp start to 1 over its life; its strength is 1 minus that place
	 * cubed, so it stays bright, then dies quickly.
	 * WHY: Forge sparks.
	 * PRE: As air().
	 * POST: Drawn.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void spark(Graphics2D g, Particle<HdKind> p, HdLook look, double x, double y)
	{
		double k = scale(p, x, y);
		double u = look.rampStart + (1 - look.rampStart) * p.progress();
		int colour = look.ramp != null ? stepped(look.ramp, u) : p.rgb;
		double strength = 1 - u * u * u;
		double tail = look.tail > 0 ? look.tail : SPARK_TAIL;
		double line = look.line > 0 ? look.line : SPARK_LINE;
		painter.trail(g, p, x, y, tail, line * k, colour, strength);
		painter.light(g, x, y, p.size * k, colour, strength);
	}

	/**
	 * WHAT: A scorch mark: a small light cooling to dark red.
	 * FUNCTION: Blends from its colour to SCORCH_COOL_RGB over its life and fades steeply.
	 * WHY: Where a spark died.
	 * PRE: As air().
	 * POST: Drawn.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void scorch(Graphics2D g, Particle<HdKind> p, double x, double y)
	{
		double u = p.progress();
		painter.light(g, x, y, SCORCH_RADIUS * scale(p, x, y), Colours.blend(p.rgb, SCORCH_COOL_RGB, u),
			Math.pow(1 - u, SCORCH_FADE_POWER));
	}

	/**
	 * WHAT: An ember: a flickering light on a faint curving trail.
	 * FUNCTION: Fades in and out, flickering by its own rate; the HD look draws its path as a ribbon.
	 * WHY: Embers drifting up from a fire or a forge.
	 * PRE: As air().
	 * POST: Drawn.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void ember(Graphics2D g, Particle<HdKind> p, HdLook look, double x, double y)
	{
		double k = scale(p, x, y);
		double strength = fade(p.progress(), EMBER_FADE_IN, EMBER_FADE_OUT_FROM)
			* (EMBER_FLICKER_BASE + EMBER_FLICKER_SWING * Math.sin(p.age * look.flicker + p.phase));
		if (effects.isDetailed())
		{
			painter.pathRibbon(g, p.path, x, y, EMBER_TRAIL_WIDTH * k, p.rgb, strength * EMBER_TRAIL_ALPHA);
		}
		painter.light(g, x, y, p.size * k, p.rgb, strength);
	}

	/**
	 * WHAT: A puff of smoke or dust, with a lit top in the HD look.
	 * FUNCTION: Its radius grows from its start to its end radius (eased out), measured in the world; its colour
	 * follows its ramp if it has one; it fades in and out as its look says. The lit top is a smaller, paler puff up
	 * and to the left.
	 * WHY: Smoke and dust that read as round and lit, not flat.
	 * PRE: As air().
	 * POST: Drawn.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void smoke(Graphics2D g, Particle<HdKind> p, HdLook look, double x, double y)
	{
		double u = p.progress();
		int colour = look.ramp != null ? stepped(look.ramp, u) : p.rgb;
		double strength = look.alpha * fade(u, look.fadeIn, look.fadeOutFrom);
		double r = puffRadius(p, look, x, y, u);
		painter.soft(g, x, y, r, colour, strength);
		if (effects.isDetailed() && look.litTop)
		{
			painter.soft(g, x - r * LIT_TOP_LEFT, y - r * LIT_TOP_UP, r * LIT_TOP_SIZE,
				Colours.blend(colour, WHITE_RGB, look.shine), strength * LIT_TOP_ALPHA);
		}
	}

	/**
	 * WHAT: A bloom of ink: dark, with a violet rim and a darker heart in the HD look.
	 * FUNCTION: Sized and faded as a puff; its colour follows INK_RAMP.
	 * WHY: Shadow ink reads as liquid dark, not purple smoke.
	 * PRE: As air().
	 * POST: Drawn.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void ink(Graphics2D g, Particle<HdKind> p, HdLook look, double x, double y)
	{
		double u = p.progress();
		double strength = look.alpha * fade(u, look.fadeIn, look.fadeOutFrom);
		double r = puffRadius(p, look, x, y, u);
		boolean detailed = effects.isDetailed();
		if (detailed)
		{
			painter.soft(g, x, y, r * INK_RIM_SIZE, INK_RIM_RGB, strength * INK_RIM_ALPHA);
		}
		painter.soft(g, x, y, r, stepped(INK_RAMP, u), strength);
		if (detailed)
		{
			painter.soft(g, x, y, r * INK_CORE_SIZE, INK_CORE_RGB, strength * INK_CORE_ALPHA);
		}
	}

	/**
	 * WHAT: A tongue of flame, with a tall soft glow and a hot core in the HD look.
	 * FUNCTION: Its colour follows FLAME_RAMP. It shrinks toward FLAME_END_SIZE as it rises (eased in), narrows and
	 * grows taller, and leans with its sideways speed. The core shows for the first FLAME_CORE_UNTIL of its life.
	 * WHY: Campfires and furnace licks that read as fire.
	 * PRE: As air().
	 * POST: Drawn.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void flame(Graphics2D g, Particle<HdKind> p, HdLook look, double x, double y)
	{
		double u = p.progress();
		int colour = stepped(FLAME_RAMP, u);
		double strength = fade(u, FLAME_FADE_IN, FLAME_FADE_OUT_FROM);
		double units = Motion.lerp(look.startRadius, FLAME_END_SIZE, u * u);
		double r = Math.max(FLAME_MIN_SIZE, painter.getBase().pixels(p.x, p.y, p.z, x, y, units));
		double lean = Math.max(-FLAME_MAX_LEAN, Math.min(FLAME_MAX_LEAN, p.vx / FLAME_LEAN_SPEED));
		double half = r * (FLAME_HALF - FLAME_HALF_SHRINK * u);
		double height = r * (FLAME_HEIGHT + FLAME_HEIGHT_GROWTH * u);
		boolean detailed = effects.isDetailed();
		if (detailed)
		{
			painter.stretched(g, x, y - height * FLAME_GLOW_LIFT, r * FLAME_GLOW_WIDTH, height * FLAME_GLOW_HEIGHT,
				lean, colour, strength * FLAME_GLOW_ALPHA, false);
		}
		painter.tongue(g, x, y, half, height, lean, colour, strength * FLAME_BODY_ALPHA);
		if (detailed && u < FLAME_CORE_UNTIL)
		{
			painter.tongue(g, x, y + half * FLAME_CORE_DROP, half * FLAME_CORE_HALF, height * FLAME_CORE_HEIGHT, lean,
				FLAME_CORE_RGB, strength * FLAME_CORE_ALPHA * (1 - u / FLAME_CORE_UNTIL));
		}
	}

	/**
	 * WHAT: A plume of steam: a tall soft oval, with a bright top in the HD look.
	 * FUNCTION: Sized as a puff; leans with its sideways speed; fades in and out quickly.
	 * WHY: Steam off cooking food.
	 * PRE: As air().
	 * POST: Drawn.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void steam(Graphics2D g, Particle<HdKind> p, HdLook look, double x, double y)
	{
		double u = p.progress();
		double strength = look.alpha * fade(u, STEAM_FADE_IN, STEAM_FADE_OUT_FROM);
		double r = puffRadius(p, look, x, y, u);
		painter.stretched(g, x, y, r * STEAM_WIDTH, r * STEAM_HEIGHT, p.vx / STEAM_LEAN_SPEED, STEAM_RGB, strength,
			false);
		if (effects.isDetailed())
		{
			painter.soft(g, x, y - r * STEAM_TOP_UP, r * STEAM_TOP_SIZE, WHITE_RGB, strength * STEAM_TOP_ALPHA);
		}
	}

	/**
	 * WHAT: A flat piece: a rock shard or wood chip turning over, with an edge, bark and grain in the HD look.
	 * FUNCTION: Its size follows the world; it squashes as it flips (never thinner than CHIP_MIN_ACROSS) and shows its
	 * back when turned over, lit more as it faces up. The HD look edges the face, and for wood adds a strip of bark
	 * and two lines of grain. It fades over its last REST_FADE_SECONDS.
	 * WHY: Chips that read as solid pieces turning in the light.
	 * PRE: As air().
	 * POST: Drawn.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void chip(Graphics2D g, Particle<HdKind> p, HdLook look, double x, double y)
	{
		double k = painter.getBase().pixels(p.x, p.y, p.z, x, y, 1);
		double strength = restFade(p);
		if (!(k > 0) || !(strength > 0) || look.outline == null)
		{
			return;
		}
		double turn = Math.cos(p.flip);
		boolean face = turn >= 0;
		double facing = Math.abs(turn);
		int base = face ? p.rgb : look.backRgb;
		Saved saved = new Saved(g);
		place(g, x, y, k, p.angle, Math.max(CHIP_MIN_ACROSS, facing), strength);
		g.setColor(Colours.colour(Colours.shade(base, CHIP_SHADE_BASE + CHIP_SHADE_GAIN * facing), 1));
		g.fill(look.outline);
		if (effects.isDetailed() && face)
		{
			stroke(g, look.outline, 1 / k, Colours.shade(base, CHIP_EDGE_SHADE), CHIP_EDGE_ALPHA);
			if (look.bark)
			{
				double strip = look.width * BARK_SHARE;
				double edge = -look.width / 2 + strip / 2;
				stroke(g, new Line2D.Double(-look.length / 2, edge, look.length / 2, edge), strip,
					Colours.shade(look.backRgb, BARK_SHADE_BASE + BARK_SHADE_GAIN * facing), 1);
			}
			if (look.grain)
			{
				double reach = look.length * GRAIN_REACH;
				Path2D grain = new Path2D.Double();
				grain.moveTo(-reach, look.width * GRAIN_FIRST);
				grain.lineTo(reach, look.width * GRAIN_FIRST);
				grain.moveTo(-reach, look.width * GRAIN_SECOND);
				grain.lineTo(reach, look.width * GRAIN_SECOND);
				stroke(g, grain, GRAIN_LINE / k, Colours.shade(base, GRAIN_SHADE), GRAIN_ALPHA);
			}
		}
		saved.restore(g);
	}

	/**
	 * WHAT: An ore nugget: a chip with a warm glow and a twinkling star.
	 * FUNCTION: chip(), then a soft glow and a star that swells every NUGGET_BEAT seconds.
	 * WHY: Ore you just mined catches the eye.
	 * PRE: As air().
	 * POST: Drawn.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void nugget(Graphics2D g, Particle<HdKind> p, HdLook look, double x, double y)
	{
		chip(g, p, look, x, y);
		double strength = restFade(p);
		double k = scale(p, x, y);
		painter.soft(g, x, y, NUGGET_GLOW_SIZE * k, NUGGET_GLOW_RGB, NUGGET_GLOW_ALPHA * strength);
		double beat = (p.age % NUGGET_BEAT) / NUGGET_BEAT;
		painter.star(g, x + NUGGET_STAR_OFFSET, y - NUGGET_STAR_OFFSET, NUGGET_STAR_SIZE * k,
			Fades.swell(beat) * strength, NUGGET_STAR_RGB, p.age * NUGGET_STAR_TURN);
	}

	/**
	 * WHAT: Crack lines flashing on a struck surface.
	 * FUNCTION: The HD painter's cracks(), fading steeply.
	 * WHY: The moment a pickaxe bites.
	 * PRE: As air().
	 * POST: Drawn.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void crack(Graphics2D g, Particle<HdKind> p, HdLook look, double x, double y)
	{
		if (look.cracks == null)
		{
			return;
		}
		painter.cracks(g, look.cracks, x, y, scale(p, x, y), CRACK_LINE, CRACK_RGB,
			Math.pow(1 - p.progress(), CRACK_FADE_POWER));
	}

	/**
	 * WHAT: A twinkling speck of glitter: a pale core with a halo in the HD look.
	 * FUNCTION: Fades in and out and twinkles quickly.
	 * WHY: Gold dust, pollen and sparkle.
	 * PRE: As air().
	 * POST: Drawn.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void glitter(Graphics2D g, Particle<HdKind> p, double x, double y)
	{
		double k = scale(p, x, y);
		double strength = fade(p.progress(), GLITTER_FADE_IN, GLITTER_FADE_OUT_FROM)
			* (GLITTER_BASE + GLITTER_SWING * Math.sin(p.age * GLITTER_TWINKLE + p.phase));
		if (effects.isDetailed())
		{
			painter.light(g, x, y, GLITTER_HALO * k, p.rgb, strength * GLITTER_HALO_ALPHA);
		}
		painter.dot(g, x, y, GLITTER_CORE * k, Colours.blend(p.rgb, WHITE_RGB, GLITTER_CORE_WHITE), strength);
	}

	/**
	 * WHAT: A falling leaf, rocking as it sways and shaded as it turns, with veins in the HD look.
	 * FUNCTION: Sized in the world by its size; rocks by LEAF_ROCK while in the air; its underside is paler. The HD
	 * look fills it with a gradient from base to tip and adds veins; both looks draw the midrib.
	 * WHY: Leaves shaken loose by woodcutting or blown from a bush.
	 * PRE: As air().
	 * POST: Drawn.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void leaf(Graphics2D g, Particle<HdKind> p, double x, double y)
	{
		double k = painter.getBase().pixels(p.x, p.y, p.z, x, y, 1) * p.size;
		double strength = restFade(p);
		if (!(k > 0) || !(strength > 0))
		{
			return;
		}
		double turn = Math.cos(p.flip);
		double facing = Math.abs(turn);
		double rock = p.grounded ? 0 : Math.sin(p.age * p.swayRate + p.phase) * LEAF_ROCK;
		int base = turn >= 0 ? p.rgb : Colours.blend(p.rgb, LEAF_UNDERSIDE_RGB, LEAF_UNDERSIDE_SHARE);
		double lit = LEAF_SHADE_BASE + LEAF_SHADE_GAIN * facing;
		boolean detailed = effects.isDetailed();
		Saved saved = new Saved(g);
		place(g, x, y, k, p.angle + rock, Math.max(LEAF_MIN_ACROSS, facing), strength);
		if (detailed)
		{
			g.setPaint(sideways(Colours.shade(base, lit * LEAF_BASE_SHADE),
				Colours.shade(Colours.blend(base, LEAF_TIP_RGB, LEAF_TIP_SHARE), lit * LEAF_TIP_SHADE)));
		}
		else
		{
			g.setColor(Colours.colour(Colours.shade(base, lit), 1));
		}
		g.fill(Shapes.broadLeaf());
		Path2D veins = new Path2D.Double();
		veins.moveTo(LEAF_RIB_START, 0);
		veins.lineTo(LEAF_RIB_END, 0);
		if (detailed)
		{
			vein(veins, LEAF_VEIN_FIRST);
			vein(veins, LEAF_VEIN_SECOND);
			vein(veins, LEAF_VEIN_THIRD);
		}
		stroke(g, veins, 1 / k, Colours.shade(p.rgb, LEAF_VEIN_SHADE), LEAF_VEIN_ALPHA);
		saved.restore(g);
	}

	/**
	 * WHAT: A falling petal, shaded as it turns, with a gradient and a crease in the HD look.
	 * FUNCTION: Sized in the world by its size; its underside is paler; the HD look fills it from base to a paler tip
	 * and adds a faint crease.
	 * WHY: Petals from a picked flower or a farming patch.
	 * PRE: As air().
	 * POST: Drawn.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void petal(Graphics2D g, Particle<HdKind> p, double x, double y)
	{
		double k = painter.getBase().pixels(p.x, p.y, p.z, x, y, 1) * p.size;
		double strength = restFade(p);
		if (!(k > 0) || !(strength > 0))
		{
			return;
		}
		double turn = Math.cos(p.flip);
		double facing = Math.abs(turn);
		int base = turn >= 0 ? p.rgb : Colours.blend(p.rgb, WHITE_RGB, PETAL_UNDERSIDE_WHITE);
		double lit = PETAL_SHADE_BASE + PETAL_SHADE_GAIN * facing;
		Saved saved = new Saved(g);
		place(g, x, y, k, p.angle, Math.max(LEAF_MIN_ACROSS, facing), strength);
		if (effects.isDetailed())
		{
			g.setPaint(sideways(Colours.shade(base, lit * PETAL_BASE_SHADE),
				Colours.shade(Colours.blend(base, WHITE_RGB, PETAL_TIP_WHITE), lit)));
			g.fill(Shapes.petal());
			stroke(g, new QuadCurve2D.Double(PETAL_CREASE_START, 0, 0, PETAL_CREASE_BOW, PETAL_CREASE_END, 0),
				PETAL_CREASE_LINE / k, Colours.shade(p.rgb, PETAL_CREASE_SHADE), PETAL_CREASE_ALPHA);
		}
		else
		{
			g.setColor(Colours.colour(Colours.shade(base, lit), 1));
			g.fill(Shapes.petal());
		}
		saved.restore(g);
	}

	/**
	 * WHAT: A feather rocking down, with a quill, and barbs and a tuft of down in the HD look.
	 * FUNCTION: Sized in the world by half its size; rocks by FEATHER_ROCK while in the air round its own turn; never
	 * squashes thinner than FEATHER_MIN_ACROSS. The HD look fills it with a gradient toward grey-brown at the tip.
	 * WHY: Feathers from a chicken or a bird snare.
	 * PRE: As air().
	 * POST: Drawn.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void feather(Graphics2D g, Particle<HdKind> p, double x, double y)
	{
		double k = painter.getBase().pixels(p.x, p.y, p.z, x, y, 1) * p.size * FEATHER_HALF;
		double strength = restFade(p);
		if (!(k > 0) || !(strength > 0))
		{
			return;
		}
		double facing = Math.abs(Math.cos(p.flip));
		double rock = p.grounded ? 0 : Math.sin(p.age * p.swayRate + p.phase) * FEATHER_ROCK;
		double lit = FEATHER_SHADE_BASE + FEATHER_SHADE_GAIN * facing;
		boolean detailed = effects.isDetailed();
		Saved saved = new Saved(g);
		place(g, x, y, k, p.angle + rock, Math.max(FEATHER_MIN_ACROSS, facing), strength);
		if (detailed)
		{
			g.setPaint(sideways(Colours.shade(p.rgb, lit),
				Colours.shade(Colours.blend(p.rgb, FEATHER_TIP_RGB, FEATHER_TIP_SHARE), lit)));
		}
		else
		{
			g.setColor(Colours.colour(Colours.shade(p.rgb, lit), 1));
		}
		g.fill(Shapes.feather());
		stroke(g, new Line2D.Double(QUILL_START, QUILL_BASE_OFFSET, QUILL_END, QUILL_TIP_OFFSET), QUILL_LINE / k,
			QUILL_RGB, QUILL_ALPHA);
		if (detailed)
		{
			Path2D barbs = new Path2D.Double();
			for (int i = 1; i <= BARB_COUNT; i++)
			{
				double at = BARB_FIRST + i * BARB_STEP;
				barbs.moveTo(at, QUILL_TIP_OFFSET);
				barbs.lineTo(at - BARB_BROAD_BACK, BARB_BROAD_OUT);
				barbs.moveTo(at, QUILL_BASE_OFFSET);
				barbs.lineTo(at - BARB_NARROW_BACK, -BARB_NARROW_OUT);
			}
			stroke(g, barbs, BARB_LINE / k, BARB_RGB, BARB_ALPHA);
			g.setColor(Colours.colour(WHITE_RGB, DOWN_ALPHA));
			g.fill(new Ellipse2D.Double(DOWN_AT - DOWN_ALONG, -DOWN_ACROSS, DOWN_ALONG * 2, DOWN_ACROSS * 2));
		}
		saved.restore(g);
	}

	/**
	 * WHAT: A gold coin: spinning with a rim, a side, a raised ring and a sheen in the air; lying flat once it rests.
	 * FUNCTION: In the air its face squashes as it flips; nearly edge-on it's drawn as its edge, otherwise as a face
	 * with its side showing behind (HD), a rim, a raised ring and a sheen (HD). A shiny coin glints when it faces the
	 * camera. At rest it's an oval lying on the ground with a raised ring (HD), a shiny one glinting now and then. It
	 * fades over its last REST_FADE_SECONDS.
	 * WHY: Coins that read as real metal discs, not yellow dots.
	 * PRE: As air().
	 * POST: Drawn.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void coin(Graphics2D g, Particle<HdKind> p, HdLook look, double x, double y)
	{
		double strength = restFade(p);
		if (!(strength > 0))
		{
			return;
		}
		if (p.grounded)
		{
			restingCoin(g, p, look, x, y, strength);
			return;
		}
		double r = painter.getBase().pixels(p.x, p.y, p.z, x, y, COIN_RADIUS);
		if (!(r > 0))
		{
			return;
		}
		double turn = Math.cos(p.flip);
		double facing = Math.abs(turn);
		double w = Math.max(COIN_MIN_ACROSS, facing) * r;
		boolean detailed = effects.isDetailed();
		Saved saved = new Saved(g);
		place(g, x, y, 1, p.tilt, 1, strength);
		if (facing < COIN_EDGE_ON)
		{
			double half = Math.max(w, Math.max(COIN_EDGE_MIN, r * COIN_EDGE_SHARE));
			g.setColor(Colours.colour(COIN_EDGE_RGB, 1));
			g.fill(new Rectangle2D.Double(-half, -r, half * 2, r * 2));
			if (detailed)
			{
				g.setColor(Colours.colour(COIN_EDGE_LIGHT_RGB, COIN_EDGE_LIGHT_ALPHA));
				g.fill(new Rectangle2D.Double(-half * COIN_EDGE_LIGHT_SHARE, -r, half * COIN_EDGE_LIGHT_SHARE, r * 2));
			}
		}
		else
		{
			coinFace(g, r, w, turn, Math.sin(p.flip), detailed);
		}
		saved.restore(g);
		if (look.shiny && facing > COIN_FLASH_FACING)
		{
			painter.star(g, x - r * COIN_FLASH_OFFSET, y - r * COIN_FLASH_OFFSET, COIN_FLASH_SIZE * scale(p, x, y),
				facing * strength, COIN_STAR_RGB, COIN_STAR_TURN);
		}
	}

	/**
	 * WHAT: A flying coin's face, with its side showing behind it and, in the HD look, a raised ring and a sheen.
	 * FUNCTION: In the HD look its side is an oval offset by the coin's thickness toward the side it's turning, joined
	 * by a band; then the face, shaded as it faces the camera, edged with a rim; then the ring and sheen.
	 * WHY: Splits coin() up.
	 * PRE: g is moved to the coin's middle and turned by its tilt; r and w are its radius and squashed width in
	 * pixels; turn and side are the cosine and sine of its flip.
	 * POST: Drawn.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private static void coinFace(Graphics2D g, double r, double w, double turn, double side, boolean detailed)
	{
		double facing = Math.abs(turn);
		double thick = detailed ? Math.max(COIN_EDGE_MIN, r * COIN_THICKNESS) * side : 0;
		if (thick != 0)
		{
			g.setColor(Colours.colour(COIN_SIDE_RGB, 1));
			g.fill(new Ellipse2D.Double(thick - w, -r, w * 2, r * 2));
			g.fill(new Rectangle2D.Double(Math.min(0, thick), -r, Math.abs(thick), r * 2));
		}
		Ellipse2D face = new Ellipse2D.Double(-w, -r, w * 2, r * 2);
		g.setColor(Colours.colour(Colours.shade(COIN_FACE_RGB, COIN_SHADE_BASE + COIN_SHADE_GAIN * facing), 1));
		g.fill(face);
		stroke(g, face, Math.max(COIN_RIM_MIN, r * COIN_RIM_SHARE), COIN_RIM_RGB, 1);
		if (!detailed)
		{
			return;
		}
		double ring = COIN_RING_SHARE;
		stroke(g, new Ellipse2D.Double(-w * ring, -r * ring, w * ring * 2, r * ring * 2),
			Math.max(COIN_RING_LINE_MIN, r * COIN_RING_LINE_SHARE), COIN_RING_RGB, COIN_RING_ALPHA);
		double sheenX = -w * COIN_SHEEN_LEFT * Math.signum(turn);
		double sheenY = -r * COIN_SHEEN_UP;
		double sheenW = w * COIN_SHEEN_WIDTH;
		double sheenH = r * COIN_SHEEN_HEIGHT;
		g.setColor(Colours.colour(COIN_SHEEN_RGB, COIN_SHEEN_ALPHA * facing));
		g.fill(new Ellipse2D.Double(sheenX - sheenW, sheenY - sheenH, sheenW * 2, sheenH * 2));
	}

	/**
	 * WHAT: A coin lying flat on the ground.
	 * FUNCTION: A gold oval with a dark rim lying on the ground, a raised ring in the HD look, and for a shiny coin a
	 * glint at its far edge for COIN_GLINT_SHARE of every COIN_BEAT seconds.
	 * WHY: Splits coin() up.
	 * PRE: p has landed; strength is its rest fade.
	 * POST: Drawn.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void restingCoin(Graphics2D g, Particle<HdKind> p, HdLook look, double x, double y, double strength)
	{
		ParticlePainter base = painter.getBase();
		Path2D face = base.groundOval(p.x, p.y, COIN_REST_HEIGHT, COIN_RADIUS, COIN_RADIUS, 0, COIN_REST_POINTS);
		if (face == null)
		{
			return;
		}
		Saved saved = new Saved(g);
		g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) strength));
		g.setColor(Colours.colour(COIN_REST_RGB, 1));
		g.fill(face);
		stroke(g, face, 1, COIN_REST_RIM_RGB, 1);
		if (effects.isDetailed())
		{
			Path2D ring = base.groundOval(p.x, p.y, COIN_REST_RING_HEIGHT, COIN_REST_RING, COIN_REST_RING, 0,
				COIN_REST_RING_POINTS);
			if (ring != null)
			{
				stroke(g, ring, COIN_REST_RING_LINE, COIN_RING_RGB, COIN_REST_RING_ALPHA);
			}
		}
		saved.restore(g);
		double beat = (p.age % COIN_BEAT) / COIN_BEAT;
		if (look.shiny && beat < COIN_GLINT_SHARE)
		{
			Point2D far = painter.project(p.x, p.y - COIN_RADIUS, COIN_REST_HEIGHT);
			if (far != null)
			{
				painter.star(g, far.getX(), far.getY(), COIN_REST_GLINT_SIZE * scale(p, x, y),
					Fades.swell(beat / COIN_GLINT_SHARE) * strength, COIN_STAR_RGB, COIN_STAR_TURN);
			}
		}
	}

	/**
	 * WHAT: A ring on the ground, with an inner echo in the HD look when it's thick.
	 * FUNCTION: Its radius grows from its start to its end radius (eased out); it fades as (1 - age) to
	 * RING_FADE_POWER. A ring with a line over 1 pixel gets an echo just inside it.
	 * WHY: Shockwaves and ripples.
	 * PRE: As ground().
	 * POST: Drawn.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void ring(Graphics2D g, Particle<HdKind> p, HdLook look)
	{
		double u = p.progress();
		double r = Motion.lerp(look.startRadius, look.endRadius, Motion.easeOut(u));
		double strength = look.alpha * Math.pow(1 - u, RING_FADE_POWER);
		double line = look.line > 0 ? look.line : RING_LINE;
		ParticlePainter base = painter.getBase();
		if (base.groundRing(g, p.x, p.y, p.z, r, (float) line, p.rgb, strength) && effects.isDetailed() && line > 1)
		{
			base.groundRing(g, p.x, p.y, p.z, r * RING_ECHO_SIZE, (float) line, p.rgb, strength * RING_ECHO_ALPHA);
		}
	}

	/**
	 * WHAT: A wave on water: a ring with a dark trough just outside it and two glints riding it in the HD look.
	 * FUNCTION: Grows and fades as a ring; its line thins from WAVE_LINE_START to WAVE_LINE_END. The glints sit at
	 * their two angles round it and twinkle out of step.
	 * WHY: Waves that read as water, not chalk circles.
	 * PRE: As ground().
	 * POST: Drawn.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void wave(Graphics2D g, Particle<HdKind> p, HdLook look)
	{
		double u = p.progress();
		double r = Motion.lerp(look.startRadius, look.endRadius, Motion.easeOut(u));
		double strength = look.alpha * Math.pow(1 - u, RING_FADE_POWER);
		double line = Motion.lerp(WAVE_LINE_START, WAVE_LINE_END, u);
		ParticlePainter base = painter.getBase();
		boolean detailed = effects.isDetailed();
		if (detailed)
		{
			base.groundRing(g, p.x, p.y, 0, r * TROUGH_SIZE + TROUGH_OFFSET, (float) (line + TROUGH_EXTRA_LINE),
				TROUGH_RGB, strength * TROUGH_ALPHA);
		}
		base.groundRing(g, p.x, p.y, 0, r, (float) line, p.rgb, strength);
		if (detailed)
		{
			waveGlint(g, p, r, strength, look.glintAngle);
			waveGlint(g, p, r, strength, look.secondGlintAngle);
		}
	}

	/**
	 * WHAT: One glint riding a wave.
	 * FUNCTION: Projects the point on the wave at the angle and draws a star there that twinkles with the clock.
	 * WHY: Splits wave() up.
	 * PRE: As wave().
	 * POST: Drawn if the point projects.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void waveGlint(Graphics2D g, Particle<HdKind> p, double r, double strength, double angle)
	{
		double gx = p.x + Math.cos(angle) * r;
		double gy = p.y + Math.sin(angle) * r;
		Point2D spot = painter.project(gx, gy, 0);
		if (spot == null)
		{
			return;
		}
		double twinkle = Math.max(0, Math.sin(p.age * WAVE_GLINT_TWINKLE + angle * WAVE_GLINT_SHIFT));
		painter.star(g, spot.getX(), spot.getY(), WAVE_GLINT_SIZE * painter.scaleAt(gx, gy, 0, spot.getX(),
			spot.getY()), strength * twinkle, WHITE_RGB, WAVE_GLINT_TURN);
	}

	/**
	 * WHAT: A drop of water: a short two-layer trail, the drop, and a highlight on big drops in the HD look.
	 * FUNCTION: As described, sized by the zoom.
	 * WHY: Splash crowns and drips.
	 * PRE: As air().
	 * POST: Drawn.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void drop(Graphics2D g, Particle<HdKind> p, double x, double y)
	{
		double k = scale(p, x, y);
		painter.trail(g, p, x, y, DROP_TAIL, DROP_LINE * k, p.rgb, DROP_TRAIL_ALPHA);
		painter.dot(g, x, y, p.size * k * DROP_SHARE, p.rgb, DROP_ALPHA);
		if (effects.isDetailed() && p.size > DROP_HIGHLIGHT_FROM)
		{
			double offset = p.size * k * DROP_HIGHLIGHT_OFFSET;
			painter.dot(g, x - offset, y - offset, p.size * k * DROP_HIGHLIGHT_SIZE, WHITE_RGB, HIGHLIGHT_ALPHA);
		}
	}

	/**
	 * WHAT: A bubble: a thin ring that grows as it rises, with a highlight.
	 * FUNCTION: As described.
	 * WHY: Bubbles over a fishing spot.
	 * PRE: As air().
	 * POST: Drawn.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void bubble(Graphics2D g, Particle<HdKind> p, double x, double y)
	{
		double r = (BUBBLE_START + BUBBLE_GROWTH * p.progress()) * scale(p, x, y);
		if (!(r > 0) || !Double.isFinite(x + y))
		{
			return;
		}
		Saved saved = new Saved(g);
		g.setStroke(new BasicStroke(BUBBLE_LINE));
		g.setColor(Colours.colour(BUBBLE_RGB, BUBBLE_ALPHA));
		g.draw(new Ellipse2D.Double(x - r, y - r, r * 2, r * 2));
		saved.restore(g);
		double offset = r * BUBBLE_HIGHLIGHT_OFFSET;
		painter.dot(g, x - offset, y - offset, r * BUBBLE_HIGHLIGHT_SIZE, WHITE_RGB, HIGHLIGHT_ALPHA);
	}

	/**
	 * WHAT: A glowing mote on a curving trail (or a straight two-layer one with no path), with a halo in the HD look.
	 * FUNCTION: Fades in and out.
	 * WHY: Rune motes, gem motes, ink wisps.
	 * PRE: As air().
	 * POST: Drawn.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void mote(Graphics2D g, Particle<HdKind> p, HdLook look, double x, double y)
	{
		double k = scale(p, x, y);
		double strength = fade(p.progress(), MOTE_FADE_IN, MOTE_FADE_OUT_FROM);
		if (p.path != null)
		{
			painter.trace(g, p.path, x, y, MOTE_LINE * k, p.rgb, strength * MOTE_TRACE_ALPHA);
		}
		else
		{
			painter.trail(g, p, x, y, look.tail > 0 ? look.tail : MOTE_TAIL, MOTE_LINE * k, p.rgb, strength);
		}
		if (effects.isDetailed())
		{
			painter.soft(g, x, y, p.size * MOTE_HALO * k, p.rgb, strength * MOTE_HALO_ALPHA);
		}
		painter.light(g, x, y, p.size * k, p.rgb, strength);
	}

	/**
	 * WHAT: A helix mote: a pulsing light on a curving trail.
	 * FUNCTION: Fades in and out; its size pulses quickly.
	 * WHY: Level-up motes spiralling up.
	 * PRE: As air().
	 * POST: Drawn.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void helix(Graphics2D g, Particle<HdKind> p, double x, double y)
	{
		double k = scale(p, x, y);
		double strength = fade(p.progress(), HELIX_FADE_IN, HELIX_FADE_OUT_FROM);
		double size = p.size * (HELIX_PULSE_BASE + HELIX_PULSE_SWING * Math.sin(p.age * HELIX_PULSE + p.phase));
		painter.trace(g, p.path, x, y, HELIX_LINE * k, p.rgb, strength * MOTE_TRACE_ALPHA);
		painter.light(g, x, y, size * k, p.rgb, strength);
	}

	/**
	 * WHAT: A leaping fish: a silver body facing along its path, with a shimmering sheen and a side line in the HD
	 * look, and an eye.
	 * FUNCTION: Faces the spot it's about to reach; sized in the world by its length; filled with a gradient from a
	 * dark back to a pale belly.
	 * WHY: A fish leaping from a fishing spot.
	 * PRE: As air().
	 * POST: Drawn.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void fish(Graphics2D g, Particle<HdKind> p, HdLook look, double x, double y)
	{
		Point2D ahead = painter.project(p.x + p.vx * FISH_LOOK_AHEAD, p.y + p.vy * FISH_LOOK_AHEAD,
			p.z + p.vz * FISH_LOOK_AHEAD);
		double k = painter.getBase().pixels(p.x, p.y, p.z, x, y, 1) * look.length * FISH_HALF;
		if (ahead == null || !(k > 0))
		{
			return;
		}
		Saved saved = new Saved(g);
		place(g, x, y, k, Math.atan2(ahead.getY() - y, ahead.getX() - x), 1, 1);
		float[] stops = new float[FISH_GRADIENT_STOPS];
		stops[1] = FISH_FLANK_STOP;
		stops[2] = 1;
		Color[] colours = new Color[FISH_GRADIENT_STOPS];
		colours[0] = Colours.colour(FISH_BACK_RGB, 1);
		colours[1] = Colours.colour(FISH_FLANK_RGB, 1);
		colours[2] = Colours.colour(FISH_BELLY_RGB, 1);
		g.setPaint(new LinearGradientPaint(0, (float) FISH_BACK, 0, (float) FISH_BELLY, stops, colours));
		g.fill(Shapes.fish());
		if (effects.isDetailed())
		{
			stroke(g, new QuadCurve2D.Double(FISH_SHEEN_START_X, FISH_SHEEN_START_Y, FISH_SHEEN_BEND_X,
				FISH_SHEEN_BEND_Y, FISH_SHEEN_END_X, FISH_SHEEN_END_Y), FISH_SHEEN_LINE, WHITE_RGB,
				FISH_SHEEN_BASE + FISH_SHEEN_SWING * Math.sin(p.age * FISH_SHEEN_RATE));
			stroke(g, new Line2D.Double(FISH_LINE_START_X, FISH_LINE_START_Y, FISH_LINE_END_X, FISH_LINE_END_Y),
				FISH_SIDE_LINE, FISH_SIDE_LINE_RGB, FISH_SIDE_LINE_ALPHA);
		}
		g.setColor(Colours.colour(FISH_EYE_RGB, 1));
		g.fill(new Ellipse2D.Double(FISH_EYE_X - FISH_EYE_SIZE, FISH_EYE_Y - FISH_EYE_SIZE, FISH_EYE_SIZE * 2,
			FISH_EYE_SIZE * 2));
		saved.restore(g);
	}

	/**
	 * WHAT: A ramp's colour at a point in a life, moved on in RAMP_STEPS steps rather than smoothly.
	 * FUNCTION: Rounds u down to the nearest step (a step of 1 at the end) and asks the ramp for that colour.
	 * WHY: Sparks, smoke, ink and flames draw baked pictures in their ramp colour; stepping keeps the pictures needed
	 * to a few dozen, so several effects at once don't push each other out of the cache.
	 * PRE: ramp isn't null.
	 * POST: Nothing changes.
	 * RETURN: the colour, 0xRRGGBB
	 * THROWS: Nothing.
	 */
	private static int stepped(Ramp ramp, double u)
	{
		return ramp.at(Math.floor(u * RAMP_STEPS) / RAMP_STEPS);
	}

	/**
	 * WHAT: An XP orb: a halo and a light, twinkling while it hovers (HD) and trailing a two-layer ribbon as it flies.
	 * FUNCTION: Fades in over ORB_FADE_IN_SECONDS. While flying, its remembered screen spots and where it is now
	 * make the ribbon (the wide outer layer in the HD look only).
	 * WHY: XP flying into the XP drop.
	 * PRE: As air().
	 * POST: Drawn.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void orb(Graphics2D g, Particle<HdKind> p, HdLook look, double x, double y)
	{
		double strength = Motion.clamp(p.age / ORB_FADE_IN_SECONDS);
		double lens = look.onScreen ? look.scale : scale(p, x, y);
		boolean detailed = effects.isDetailed();
		if (look.onScreen && look.flightPath != null)
		{
			int n = 0;
			for (int i = 0; i < look.flightPath.size(); i++)
			{
				flightXs[n] = look.flightPath.x(i);
				flightYs[n] = look.flightPath.y(i);
				n++;
			}
			flightXs[n] = x;
			flightYs[n] = y;
			n++;
			if (detailed)
			{
				painter.ribbon(g, flightXs, flightYs, n, ORB_TRAIL_OUTER * lens, ORB_GLOW_RGB, ORB_TRAIL_OUTER_ALPHA);
			}
			painter.ribbon(g, flightXs, flightYs, n, ORB_TRAIL * lens, ORB_TRAIL_RGB, ORB_TRAIL_ALPHA);
		}
		painter.soft(g, x, y, ORB_HALO * lens, ORB_GLOW_RGB, ORB_HALO_ALPHA * strength);
		painter.light(g, x, y, ORB_LIGHT * lens, ORB_LIGHT_RGB, strength);
		if (detailed && !look.onScreen)
		{
			double twinkle = 1 + Math.sin(p.age * ORB_TWINKLE_RATE + p.phase);
			painter.star(g, x, y, ORB_TWINKLE_SIZE * lens, strength * twinkle / 2, ORB_TWINKLE_RGB,
				p.age * ORB_TWINKLE_TURN);
		}
	}

	/**
	 * WHAT: A speck on the screen: a pale core with a halo in the HD look.
	 * FUNCTION: Fades in and out quickly; sized by the scale it was made at.
	 * WHY: Specks shed by flying orbs.
	 * PRE: As air().
	 * POST: Drawn.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void speck(Graphics2D g, Particle<HdKind> p, HdLook look, double x, double y)
	{
		double strength = fade(p.progress(), SPECK_FADE_IN, SPECK_FADE_OUT_FROM);
		if (effects.isDetailed())
		{
			painter.light(g, x, y, SPECK_HALO * p.size * look.scale, p.rgb, strength * GLITTER_HALO_ALPHA);
		}
		painter.dot(g, x, y, p.size * look.scale * SPECK_CORE, Colours.blend(p.rgb, WHITE_RGB, GLITTER_CORE_WHITE),
			strength);
	}

	/**
	 * WHAT: A ring facing the camera, with a soft outer stroke in the HD look.
	 * FUNCTION: Its radius grows from its start to its end radius (eased out), in pixels at its scale; it fades as
	 * (1 - age) to BURST_FADE_POWER. Its line grows with the zoom up to BURST_LINE_MAX_SCALE.
	 * WHY: The burst where something arrives or begins.
	 * PRE: As air().
	 * POST: Drawn.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void burstRing(Graphics2D g, Particle<HdKind> p, HdLook look, double x, double y)
	{
		double u = p.progress();
		double k = look.onScreen ? look.scale : scale(p, x, y);
		double r = Motion.lerp(look.startRadius, look.endRadius, Motion.easeOut(u)) * k;
		double strength = look.alpha * Math.pow(1 - u, BURST_FADE_POWER);
		if (!(r > 0) || !(strength > 0) || !Double.isFinite(x + y))
		{
			return;
		}
		Ellipse2D circle = new Ellipse2D.Double(x - r, y - r, r * 2, r * 2);
		Saved saved = new Saved(g);
		if (effects.isDetailed())
		{
			stroke(g, circle, BURST_GLOW_LINE * k, p.rgb, strength * BURST_GLOW_ALPHA);
		}
		double line = look.line > 0 ? look.line : BURST_LINE;
		stroke(g, circle, line * Math.min(BURST_LINE_MAX_SCALE, k), p.rgb, strength);
		saved.restore(g);
	}

	/**
	 * WHAT: A firefly: a halo and a light that blink, and a faint trail in the HD look while it's lit.
	 * FUNCTION: Fades in over FIREFLY_FADE_IN_SECONDS after it's made; never quite dark (FIREFLY_DIM).
	 * WHY: Night fireflies.
	 * PRE: As air().
	 * POST: Drawn.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void firefly(Graphics2D g, Particle<HdKind> p, HdLook look, double x, double y)
	{
		double k = scale(p, x, y);
		double shown = Motion.clamp(p.age / FIREFLY_FADE_IN_SECONDS);
		double bright = look.bright * shown;
		if (effects.isDetailed() && bright > FIREFLY_TRAIL_FROM)
		{
			painter.pathRibbon(g, p.path, x, y, FIREFLY_TRAIL * k, FIREFLY_TRAIL_RGB, FIREFLY_TRAIL_ALPHA * bright);
		}
		painter.soft(g, x, y, FIREFLY_HALO * k, FIREFLY_HALO_RGB, FIREFLY_HALO_ALPHA * bright);
		painter.light(g, x, y, FIREFLY_LIGHT * k, FIREFLY_LIGHT_RGB, FIREFLY_DIM * shown + (1 - FIREFLY_DIM) * bright);
	}

	/**
	 * WHAT: A ribbon of heat haze, with a dark shadow beside it in the HD look.
	 * FUNCTION: Nine points rise from it through its height, each wavering sideways to the camera (two waves on the
	 * clock, out of step along the ribbon), more toward the top. Skipped if any point doesn't project.
	 * WHY: Shimmer over a furnace.
	 * PRE: As air().
	 * POST: Drawn.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void haze(Graphics2D g, Particle<HdKind> p, HdLook look, double x, double y)
	{
		double strength = fade(p.progress(), HAZE_FADE_IN, HAZE_FADE_OUT_FROM) * look.alpha;
		if (strength <= HAZE_FAINTEST)
		{
			return;
		}
		double clock = effects.getParticles().getClock();
		double sideX = painter.getSideX();
		double sideY = painter.getSideY();
		for (int i = 0; i <= HAZE_PIECES; i++)
		{
			double f = (double) i / HAZE_PIECES;
			double waver = (Math.sin(clock * HAZE_RATE + i * HAZE_POINT_STEP + p.phase)
				+ HAZE_SECOND_SHARE * Math.sin(clock * HAZE_SECOND_RATE + i * HAZE_SECOND_STEP + p.phase * 2))
				* look.sway * f;
			Point2D spot = painter.project(p.x + waver * sideX, p.y + waver * sideY, p.z + f * look.height);
			if (spot == null)
			{
				return;
			}
			hazeXs[i] = spot.getX();
			hazeYs[i] = spot.getY();
		}
		double k = scale(p, x, y);
		int points = HAZE_PIECES + 1;
		if (effects.isDetailed())
		{
			painter.haze(g, hazeXs, hazeYs, points, HAZE_SHADOW_OFFSET * k, look.breadth * HAZE_SHADOW_WIDTH * k,
				HAZE_SHADOW_RGB, strength * HAZE_SHADOW_ALPHA);
		}
		painter.haze(g, hazeXs, hazeYs, points, 0, look.breadth * k, p.rgb, strength);
	}

	/**
	 * WHAT: A tendril of ink: a dark curving ribbon, with a violet glow in the HD look.
	 * FUNCTION: Fades in and out.
	 * WHY: Ink curling out from a dark altar.
	 * PRE: As air().
	 * POST: Drawn.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void tendril(Graphics2D g, Particle<HdKind> p, double x, double y)
	{
		double k = scale(p, x, y);
		double strength = fade(p.progress(), TENDRIL_FADE_IN, TENDRIL_FADE_OUT_FROM) * TENDRIL_ALPHA;
		if (effects.isDetailed())
		{
			painter.pathRibbon(g, p.path, x, y, TENDRIL_GLOW * k, INK_RIM_RGB, strength * TENDRIL_GLOW_ALPHA);
		}
		painter.pathRibbon(g, p.path, x, y, TENDRIL_LINE * k, TENDRIL_RGB, strength);
	}

	/**
	 * WHAT: One face of something flashing.
	 * FUNCTION: Projects its corners (skipping it if any doesn't project) and draws the HD painter's facet() with
	 * Fades.flash() of its age.
	 * WHY: Crystals and gems catching the light.
	 * PRE: As air().
	 * POST: Drawn.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void facet(Graphics2D g, Particle<HdKind> p, HdLook look)
	{
		double[] corners = look.corners;
		if (corners == null || corners.length < CORNER_NUMBERS * CORNER_NUMBERS)
		{
			return;
		}
		Path2D face = new Path2D.Double();
		for (int i = 0; i + CORNER_NUMBERS <= corners.length; i += CORNER_NUMBERS)
		{
			Point2D spot = painter.project(corners[i], corners[i + 1], corners[i + 2]);
			if (spot == null)
			{
				return;
			}
			if (i == 0)
			{
				face.moveTo(spot.getX(), spot.getY());
			}
			else
			{
				face.lineTo(spot.getX(), spot.getY());
			}
		}
		face.closePath();
		painter.facet(g, face, p.rgb, Fades.flash(p.progress()) * FACET_ALPHA);
	}

	/**
	 * WHAT: A pillar of light, with a white core in the HD look.
	 * FUNCTION: Rises over PILLAR_RISE of its life and fades from PILLAR_FADE_FROM; stands on its spot.
	 * WHY: The moment runes are made.
	 * PRE: As air().
	 * POST: Drawn.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void pillar(Graphics2D g, Particle<HdKind> p, HdLook look, double x, double y)
	{
		double u = p.progress();
		double shown = Motion.clamp(u / PILLAR_RISE) * (1 - Motion.clamp((u - PILLAR_FADE_FROM)
			/ (1 - PILLAR_FADE_FROM)));
		double k = scale(p, x, y);
		double rx = look.breadth * k;
		double ry = look.height * k;
		double middle = y - ry * PILLAR_LIFT;
		painter.stretched(g, x, middle, rx, ry, 0, p.rgb, shown * PILLAR_ALPHA, true);
		if (effects.isDetailed())
		{
			painter.stretched(g, x, middle, rx * PILLAR_CORE_WIDTH, ry * PILLAR_CORE_HEIGHT, 0, WHITE_RGB,
				shown * PILLAR_CORE_ALPHA, false);
		}
	}

	/**
	 * WHAT: Light rays: a main fan, a fine fan turning the other way in the HD look, a light and a turning star.
	 * FUNCTION: Opens over RAYS_OPEN seconds and closes from RAYS_CLOSE_FROM over RAYS_CLOSING; the rays grow to
	 * full length over RAYS_GROW. The fans turn and their rays grow and shrink with the clock.
	 * WHY: A level up.
	 * PRE: As air().
	 * POST: Drawn.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void rays(Graphics2D g, Particle<HdKind> p, double x, double y)
	{
		double age = p.age;
		double shown = Motion.clamp(age / RAYS_OPEN) * (1 - Motion.clamp((age - RAYS_CLOSE_FROM) / RAYS_CLOSING));
		if (!(shown > 0))
		{
			return;
		}
		double k = scale(p, x, y);
		double grow = k * (RAYS_FIRST_LENGTH + (1 - RAYS_FIRST_LENGTH) * Motion.clamp(age / RAYS_GROW));
		double clock = effects.getParticles().getClock();
		painter.rays(g, x, y, effects.count(RAYS_MAIN_COUNT), clock * RAYS_TURN, RAYS_MAIN_LENGTH * grow,
			RAYS_MAIN_VARY * grow, RAYS_MAIN_HALF, clock * RAYS_WOBBLE, p.rgb, RAYS_MAIN_ALPHA * shown);
		if (effects.isDetailed())
		{
			painter.rays(g, x, y, RAYS_FINE_COUNT, -clock * RAYS_TURN + RAYS_FINE_OFFSET, RAYS_FINE_LENGTH * grow,
				RAYS_FINE_VARY * grow, RAYS_FINE_HALF, clock * RAYS_WOBBLE, p.rgb, RAYS_FINE_ALPHA * shown);
		}
		painter.light(g, x, y, RAYS_HEART * k, p.rgb, RAYS_HEART_ALPHA * shown);
		painter.star(g, x, y, RAYS_STAR * k, shown, RAYS_STAR_RGB, clock * RAYS_STAR_TURN);
	}

	/**
	 * WHAT: The shadow under a flat piece in the air, fainter once it's landed.
	 * FUNCTION: A ground glow in black of its shadow radius, fading with height (gone at SHADOW_FADE_HEIGHT), with its
	 * rest fade, at SHADOW_RESTING_SHARE once landed. Nothing for a shadow radius of 0.
	 * WHY: Shadows put falling pieces in the world.
	 * PRE: As ground().
	 * POST: Drawn.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void flatShadow(Graphics2D g, Particle<HdKind> p, HdLook look)
	{
		if (!(look.shadow > 0))
		{
			return;
		}
		double strength = look.shadowAlpha * (1 - Motion.clamp(p.z / SHADOW_FADE_HEIGHT)) * restFade(p)
			* (p.grounded ? SHADOW_RESTING_SHARE : 1);
		painter.groundGlow(g, p.x, p.y, 0, look.shadow, BLACK_RGB, strength);
	}

	/**
	 * WHAT: The size of a puff on the screen.
	 * FUNCTION: Its start to end radius (eased out) at the age given, measured in the world at its spot;
	 * at least MIN_PUFF_RADIUS.
	 * WHY: Smoke, ink and steam all grow the same way.
	 * PRE: (x, y) is its screen spot; u its age as a share of its life.
	 * POST: Nothing changes.
	 * RETURN: the radius in pixels
	 * THROWS: Nothing.
	 */
	private double puffRadius(Particle<HdKind> p, HdLook look, double x, double y, double u)
	{
		double units = Motion.lerp(look.startRadius, look.endRadius, Motion.easeOut(u));
		return Math.max(MIN_PUFF_RADIUS, painter.getBase().pixels(p.x, p.y, p.z, x, y, units));
	}

	/**
	 * WHAT: The zoom scale at a particle's spot.
	 * FUNCTION: The HD painter's scaleAt().
	 * WHY: Every size drawn in pixels follows the camera.
	 * PRE: (x, y) is its screen spot.
	 * POST: Nothing changes.
	 * RETURN: the scale
	 * THROWS: Nothing.
	 */
	private double scale(Particle<HdKind> p, double x, double y)
	{
		return painter.scaleAt(p.x, p.y, p.z, x, y);
	}

	/**
	 * WHAT: How a resting thing fades near the end of its life.
	 * FUNCTION: Its remaining life over REST_FADE_SECONDS, kept to 0..1.
	 * WHY: Chips, leaves and coins lie a while, then melt away.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: 0 to 1
	 * THROWS: Nothing.
	 */
	private static double restFade(Particle<HdKind> p)
	{
		return Motion.clamp((p.life - p.age) / REST_FADE_SECONDS);
	}

	/**
	 * WHAT: A fade in and out, safe with any numbers.
	 * FUNCTION: Rises to 1 over fadeIn (at once if fadeIn isn't above 0), and falls to 0 from fadeOutFrom to the end
	 * (not at all if fadeOutFrom isn't below 1); kept to 0..1.
	 * WHY: The same curve as Fades.fade(), but a plugin's odd look can't make drawing throw.
	 * PRE: u is the age as a share of the life.
	 * POST: Nothing changes.
	 * RETURN: 0 to 1
	 * THROWS: Nothing.
	 */
	private static double fade(double u, double fadeIn, double fadeOutFrom)
	{
		double rise = fadeIn > 0 ? Math.min(1, u / fadeIn) : 1;
		double fall = u > fadeOutFrom && fadeOutFrom < 1 ? 1 - (u - fadeOutFrom) / (1 - fadeOutFrom) : 1;
		return Motion.clamp(rise * fall);
	}

	/**
	 * WHAT: How a glow grows and fades over its life.
	 * FUNCTION: SWELL is Fades.swell(); FALL is 1 - u; BLOOM rises over HdLook.BLOOM_RISE and fades
	 * out from HdLook.BLOOM_FADE_FROM.
	 * WHY: Glows each have their own rhythm.
	 * PRE: u is the age as a share of the life.
	 * POST: Nothing changes.
	 * RETURN: 0 to 1
	 * THROWS: Nothing.
	 */
	private static double envelope(HdLook.Envelope envelope, double u)
	{
		if (envelope == HdLook.Envelope.FALL)
		{
			return Motion.clamp(1 - u);
		}
		if (envelope == HdLook.Envelope.BLOOM)
		{
			return Motion.clamp(u / HdLook.BLOOM_RISE)
				* (1 - Motion.clamp((u - HdLook.BLOOM_FADE_FROM) / (1 - HdLook.BLOOM_FADE_FROM)));
		}
		return Fades.swell(u);
	}

	/**
	 * WHAT: Adds a pair of veins to a leaf, leaving the midrib at a point.
	 * FUNCTION: One line out to each side, slanting toward the tip.
	 * WHY: Splits leaf() up.
	 * PRE: veins is in the leaf's own units.
	 * POST: veins has two more lines.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private static void vein(Path2D veins, double at)
	{
		veins.moveTo(at, 0);
		veins.lineTo(at + LEAF_VEIN_ALONG, LEAF_VEIN_OUT);
		veins.moveTo(at, 0);
		veins.lineTo(at + LEAF_VEIN_ALONG, -LEAF_VEIN_OUT);
	}

	/**
	 * WHAT: A gradient along a shape's length, from its base at x = -1 to its tip at x = 1.
	 * FUNCTION: A GradientPaint from one colour to the other.
	 * WHY: Leaves, petals and feathers are darker at the base.
	 * PRE: Colours are 0xRRGGBB.
	 * POST: Nothing changes.
	 * RETURN: the paint
	 * THROWS: Nothing.
	 */
	private static Paint sideways(int baseRgb, int tipRgb)
	{
		return new GradientPaint(-1, 0, Colours.colour(baseRgb, 1), 1, 0, Colours.colour(tipRgb, 1));
	}

	/**
	 * WHAT: Moves g onto a flat piece: to its spot, turned, scaled and squashed, and faded.
	 * FUNCTION: Translates to (x, y), rotates by angle, scales by k along its length and k * across across it, and
	 * sets an alpha composite at strength.
	 * WHY: Every flat piece is drawn in its own units this way.
	 * PRE: The caller saved g's settings first and restores them after.
	 * POST: g is moved and faded.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private static void place(Graphics2D g, double x, double y, double k, double angle, double across,
		double strength)
	{
		g.translate(x, y);
		g.rotate(angle);
		g.scale(k, k * across);
		g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) Motion.clamp(strength)));
	}

	/**
	 * WHAT: Strokes a shape with round ends and joins.
	 * FUNCTION: Sets the stroke and colour and draws it.
	 * WHY: Edges, bark, grain, veins and rims.
	 * PRE: width in the units g is in now; alpha 0 to 1. The caller restores g's settings after.
	 * POST: Drawn; g's stroke and paint are changed.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private static void stroke(Graphics2D g, Shape shape, double width, int rgb, double alpha)
	{
		g.setStroke(new BasicStroke((float) width, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		g.setColor(Colours.colour(rgb, alpha));
		g.draw(shape);
	}

	/**
	 * WHAT: g's paint, stroke, composite and transform, saved to put back after drawing.
	 * FUNCTION: The constructor reads them; restore() sets them back.
	 * WHY: Every piece leaves g as it found it.
	 * PRE: Client thread.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Not applicable.
	 */
	private static final class Saved
	{
		/** The paint. */
		private final Paint paint;
		/** The stroke. */
		private final Stroke stroke;
		/** The composite. */
		private final Composite composite;
		/** The transform. */
		private final AffineTransform transform;

		/**
		 * WHAT: Saves g's settings.
		 * FUNCTION: Reads each one.
		 * WHY: See the class.
		 * PRE: g is not null.
		 * POST: They're saved.
		 * RETURN: Not applicable.
		 * THROWS: Nothing.
		 */
		Saved(Graphics2D g)
		{
			paint = g.getPaint();
			stroke = g.getStroke();
			composite = g.getComposite();
			transform = g.getTransform();
		}

		/**
		 * WHAT: Puts g's settings back.
		 * FUNCTION: Sets each one.
		 * WHY: See the class.
		 * PRE: g is the one saved from.
		 * POST: g is as it was.
		 * RETURN: Nothing.
		 * THROWS: Nothing.
		 */
		void restore(Graphics2D g)
		{
			g.setTransform(transform);
			g.setComposite(composite);
			g.setStroke(stroke);
			g.setPaint(paint);
		}
	}
}
