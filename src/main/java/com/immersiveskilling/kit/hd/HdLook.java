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

import com.immersiveskilling.kit.paint.Ramp;
import com.immersiveskilling.kit.particles.PathMemory;
import java.awt.Shape;

/**
 * WHAT: The extra look of one HD particle: the few settings its kind reads beyond the particle's own fields.
 * FUNCTION: Plain public fields, grouped by the kinds that use them; each kind reads only its own. HdEffects makes
 * one for every particle it adds and keeps it in the particle's extra field, so it stays with the particle for its
 * whole life. Fields a kind doesn't use stay at their defaults.
 * WHY: A spark needs a colour ramp, a chip its outline and bark, a puff of smoke how big it grows and how it fades.
 * One small holder keeps them together without adding dozens of fields to every particle the engine runs
 * for other plugins.
 * PRE: Client thread.
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: Not applicable.
 */
public final class HdLook
{
	/** How much of its life a BLOOM glow takes to spread. */
	public static final double BLOOM_RISE = 0.1;
	/** Where in its life a BLOOM glow starts to fade. */
	public static final double BLOOM_FADE_FROM = 0.3;

	/** How strong it's drawn, 0 to 1 (flashes, puffs, rings, glows, haze). */
	public double alpha = 1;
	/** The colours it passes through as it ages, or null for its plain colour (sparks, smoke). */
	public Ramp ramp;
	/** How far along its ramp it starts, 0 to 1: a spark split off a cooling one starts part-cooled. */
	public double rampStart;
	/** Its trail's thickness, in pixels at a scale of 1 (sparks, drops). */
	public double line;
	/** How far back its trail reaches, in seconds of travel. */
	public double tail;
	/** Whether a spark splits in two part way through its life. */
	public boolean forks;
	/** Whether a spark pops into tiny sparks near the end of its life. */
	public boolean crackles;
	/** Whether a spark leaves a scorch mark where it dies. */
	public boolean scorches;
	/** True once a one-off moment has happened: a spark has forked, a bubble popped, a fish glinted. */
	public boolean done;
	/** True once a second one-off moment has happened: a spark has crackled, a helix mote glinted. */
	public boolean doneAgain;

	/** Its radius when it starts, in local units (puffs, rings); a glow keeps this radius all its life. */
	public double startRadius;
	/** Its radius when it ends, in local units (puffs, rings). */
	public double endRadius;
	/** How much of its life it takes to fade in (puffs). */
	public double fadeIn = HdEffects.DEFAULT_FADE_IN;
	/** Where in its life it starts to fade out (puffs). */
	public double fadeOutFrom = HdEffects.DEFAULT_FADE_OUT_FROM;
	/** How much the lit top of a puff is mixed toward white. */
	public double shine = HdEffects.DEFAULT_SHINE;
	/** Whether a puff gets a lit top in the HD look. */
	public boolean litTop = true;
	/** How hard the wind pushes it along x, in local units per second squared (smoke). */
	public double wind;
	/** How hard it wobbles from side to side, in local units per second squared (smoke, steam). */
	public double wobble;
	/** How fast its path curls round, in radians per second (smoke, ink, motes, tendrils). */
	public double curl;
	/** How fast an ember flickers, in radians per second. */
	public double flicker;

	/** Its outline, in local units, centred on 0, 0 (chips). */
	public Shape outline;
	/** The colour of its underside or bark (chips). */
	public int backRgb;
	/** A chip's length along x, in local units, for its bark and grain. */
	public double length;
	/** A chip's width across y, in local units, for its bark and grain. */
	public double width;
	/** Whether a chip shows a strip of bark along one edge. */
	public boolean bark;
	/** Whether a chip shows lines of grain. */
	public boolean grain;
	/** Whether a chip kicks up dust when it bounces. */
	public boolean dusty;
	/** The colour of the dust a chip kicks up. */
	public int dustRgb = HdEffects.DEFAULT_DUST_RGB;
	/** The radius of its shadow on the ground, in local units; 0 for none (chips, leaves, petals, feathers). */
	public double shadow;
	/** How dark its shadow is, 0 to 1. */
	public double shadowAlpha = HdEffects.DEFAULT_SHADOW_ALPHA;
	/** Whether a coin catches the light with a glint. */
	public boolean shiny;
	/** How it grows and fades over its life (glows). */
	public Envelope envelope = Envelope.SWELL;
	/** Its crack lines, in pixels at a scale of 1, centred on 0, 0. */
	public Shape cracks;
	/** A face's corners in the world, as x, y, z triples. */
	public double[] corners;
	/** The first angle a glint rides a wave at, in radians round it. */
	public double glintAngle;
	/** The second angle a glint rides a wave at, in radians round it. */
	public double secondGlintAngle;

	/** How far a haze ribbon wavers sideways, in local units. */
	public double sway;
	/** How tall a haze ribbon or pillar is, in local units. */
	public double height;
	/** How wide a haze ribbon or pillar is, in pixels at a scale of 1. */
	public double breadth;

	/** The x of the spot a helix mote circles, or a firefly roams round. */
	public double centreX;
	/** The y of the spot a helix mote circles, or a firefly roams round. */
	public double centreY;
	/** The height a firefly likes to fly at. */
	public double centreZ;
	/** Where a helix mote is round its circle, or which way a firefly is heading, in radians. */
	public double heading;
	/** How far from its centre a helix mote circles, or a firefly roams, in local units. */
	public double reach;
	/** How fast a helix mote circles or a firefly turns, in radians per second. */
	public double turnRate;
	/** How fast a helix mote rises, or a firefly flies, in local units per second. */
	public double speed;
	/** How fast a leaping fish starts upward, in local units per second. */
	public double leap;
	/** How strongly gravity pulls a leaping fish down, in local units per second squared. */
	public double fall;

	/** How long an XP orb hovers before it flies, in seconds of its age. */
	public double hover;
	/** How long an XP orb's flight to the XP drop takes, in seconds. */
	public double flight;
	/** Whether it's on the screen now rather than in the world (orbs once they fly, specks, screen rings). */
	public boolean onScreen;
	/** The screen spots a flying orb has passed through, oldest first; null until it takes flight. */
	public PathMemory flightPath;
	/** When an orb's flight began, in seconds of its age. */
	public double flightStart;
	/** Where it is on the screen, x in pixels. */
	public double screenX;
	/** Where it is on the screen, y in pixels. */
	public double screenY;
	/** How fast it moves on the screen, x in pixels per second. */
	public double screenSpeedX;
	/** How fast it moves on the screen, y in pixels per second. */
	public double screenSpeedY;
	/** How fast it falls on the screen, in pixels per second squared. */
	public double screenFall;
	/** The x of the screen spot an orb's flight bends through, in pixels. */
	public double bendX;
	/** The y of the screen spot an orb's flight bends through, in pixels. */
	public double bendY;
	/** The x of the screen spot an orb's flight starts from, in pixels. */
	public double fromX;
	/** The y of the screen spot an orb's flight starts from, in pixels. */
	public double fromY;
	/** The x of the screen spot an orb flies to, in pixels. */
	public double toX;
	/** The y of the screen spot an orb flies to, in pixels. */
	public double toY;
	/** The size it's drawn at on the screen, as a scale, kept from where it was in the world. */
	public double scale = 1;

	/** How excited a firefly is, 0 to 1: it flies faster and glows while it lasts. */
	public double excite;
	/** How far through its blink a firefly is, in seconds. */
	public double blink;
	/** How long a firefly's light stays on in this blink, in seconds. */
	public double lightOn;
	/** How long a firefly stays dark after this blink, in seconds. */
	public double lightOff;
	/** How bright a firefly is now, 0 to 1. */
	public double bright;

	/**
	 * WHAT: How a glow grows and fades over its life.
	 * FUNCTION: SWELL rises and falls as a sine hump; FALL starts full and fades evenly; BLOOM rises over the first
	 * BLOOM_RISE of the life, then fades out from BLOOM_FADE_FROM to the end.
	 * WHY: A level-up glow swells, a forge flare drops off, an ink stain spreads and lingers.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Not applicable.
	 */
	public enum Envelope
	{
		/** A sine hump. */
		SWELL,
		/** Full at once, fading evenly. */
		FALL,
		/** Quick to spread, slow to go. */
		BLOOM
	}
}
