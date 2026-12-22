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

import com.immersiveskilling.kit.particles.ParticleKind;
import com.immersiveskilling.kit.particles.Spray;

/**
 * WHAT: The kinds of particle the HD effects are made of.
 * FUNCTION: Each kind says where it's drawn (on the ground first, in the air after, or both) and how it meets the
 * ground. HdDraw draws each kind; HdBehaviour gives the kinds that move in their own way (helix motes, a leaping
 * fish, XP orbs, fireflies) their motion each frame.
 * WHY: The kit's engine runs any plugin's own kinds. These are the kit's own, so every plugin that turns on the HD
 * effects gets the same sparks, chips and glints, and a fix to one reaches all of them.
 * PRE: Not applicable.
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: Not applicable.
 */
public enum HdKind implements ParticleKind
{
	/** A burst of light that swells a little and fades fast. */
	FLASH(Layer.AIR, Ground.FREE),
	/** A hot spark with a two-layer trail that cools along a colour ramp, and can fork, crackle and scorch. */
	SPARK(Layer.AIR, Ground.FREE),
	/** A glowing mark where a spark died, cooling to dark red. */
	SCORCH(Layer.AIR, Ground.FREE),
	/** A flickering ember that wanders up on a curving trail and dies if it touches the ground. */
	EMBER(Layer.AIR, Ground.DIES),
	/** A soft puff of smoke or dust that grows as it rises, lit from above in the HD look. */
	SMOKE(Layer.AIR, Ground.HOLDS),
	/** A bloom of dark ink with a violet edge. */
	INK(Layer.AIR, Ground.HOLDS),
	/** A tongue of flame with a hot white core in the HD look. */
	FLAME(Layer.AIR, Ground.FREE),
	/** A tall soft plume of steam. */
	STEAM(Layer.AIR, Ground.HOLDS),
	/** A flat piece (a rock shard, a wood chip or splinter) that tumbles, bounces and lies flat. */
	CHIP(Layer.BOTH, Ground.SETTLES),
	/** An ore nugget: a chip that glows and sparkles. */
	NUGGET(Layer.BOTH, Ground.SETTLES),
	/** A speck of grit that's gone the moment it lands. */
	GRIT(Layer.AIR, Ground.DIES),
	/** Crack lines flashing on a struck surface. */
	CRACK(Layer.AIR, Ground.FREE),
	/** A mote of sawdust or ash drifting and swaying. */
	DUST(Layer.AIR, Ground.FREE),
	/** A twinkling speck of glitter or pollen. */
	GLITTER(Layer.AIR, Ground.HOLDS),
	/** A falling leaf that rocks as it sways down and lies flat. */
	LEAF(Layer.BOTH, Ground.SETTLES),
	/** A falling petal, shaded as it turns over. */
	PETAL(Layer.BOTH, Ground.SETTLES),
	/** A feather that rocks down slowly. */
	FEATHER(Layer.BOTH, Ground.SETTLES),
	/** A wisp of down that drifts along the floor when it comes down. */
	FLUFF(Layer.AIR, Ground.HOLDS),
	/** A gold coin with a rim and a face that spins up, clinks and lies flat. */
	COIN(Layer.BOTH, Ground.SETTLES),
	/** A turning star glint. */
	GLINT(Layer.AIR, Ground.HOLDS),
	/** A ring lying flat on the ground that widens and fades. */
	RING(Layer.GROUND, Ground.FREE),
	/** A wave on water: a ring with a dark trough and glints riding it. */
	WAVE(Layer.GROUND, Ground.FREE),
	/** A soft glow lying flat on the ground. */
	GLOW(Layer.GROUND, Ground.FREE),
	/** A drop of water that leaves a ripple where it lands. */
	DROP(Layer.AIR, Ground.DIES),
	/** A bubble that rises and pops into a ripple. */
	BUBBLE(Layer.AIR, Ground.FREE),
	/** A glowing mote, homing in on a curving trail or flung out. */
	MOTE(Layer.AIR, Ground.SKIMS),
	/** A mote spiralling up round a centre. */
	HELIX(Layer.AIR, Ground.FREE),
	/** A fish leaping out of the water and diving back in. */
	FISH(Layer.AIR, Ground.FREE),
	/** An XP orb that hovers, then flies on the screen to the XP drop. */
	ORB(Layer.AIR, Ground.FREE),
	/** A speck of glitter flying on the screen. */
	SPECK(Layer.AIR, Ground.FREE),
	/** A ring facing the camera that widens and fades. */
	BURST_RING(Layer.AIR, Ground.FREE),
	/** A firefly that wanders, blinks and lights the ground under it. */
	FIREFLY(Layer.BOTH, Ground.FREE),
	/** A ribbon of heat haze wavering as it rises. */
	HAZE(Layer.AIR, Ground.FREE),
	/** A curling tendril of ink. */
	TENDRIL(Layer.AIR, Ground.SKIMS),
	/** A drop of ink that stains the ground where it lands. */
	SPLAT(Layer.BOTH, Ground.SETTLES),
	/** One face of something flashing. */
	FACET(Layer.AIR, Ground.FREE),
	/** A pillar of light. */
	PILLAR(Layer.AIR, Ground.FREE),
	/** Two fans of light rays turning opposite ways round a turning star. */
	RAYS(Layer.AIR, Ground.FREE);

	/**
	 * WHAT: Where a kind is drawn.
	 * FUNCTION: GROUND kinds are drawn first, under everything; AIR kinds after; BOTH kinds in both passes (a
	 * shadow on the ground, then the thing itself).
	 * WHY: A chip's shadow must never cover another chip.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Not applicable.
	 */
	public enum Layer
	{
		/** Drawn only in the ground pass. */
		GROUND,
		/** Drawn only in the air pass. */
		AIR,
		/** Drawn in both passes. */
		BOTH
	}

	/**
	 * WHAT: How a kind meets the ground.
	 * FUNCTION: FREE kinds do what the engine does (land and skid if they fall; stay as they are if they float).
	 * DIES kinds end the moment they touch it. HOLDS kinds are kept at the ground and stop sinking, even if they
	 * fall, and drift on along it. SKIMS kinds bounce up softly. SETTLES kinds bounce as their particle sets,
	 * then lie flat on the ground.
	 * WHY: Smoke and fluff roll along the floor, embers wink out, motes skim and chips settle.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Not applicable.
	 */
	public enum Ground
	{
		/** What the engine does. */
		FREE,
		/** Ends on touching the ground. */
		DIES,
		/** Kept at the ground, with its downward speed stopped. */
		HOLDS,
		/** Kept at the ground and bounced softly back up. */
		SKIMS,
		/** Bounces as set, then lies flat. */
		SETTLES
	}

	/** The spray every HD kind reports: never used, since the HD effects aim every particle themselves. */
	private static final Spray AIMED_ONLY = new Spray(0, 0, 0, 0, 0, 1, 0, 1);

	/** Where the kind is drawn. */
	private final Layer layer;
	/** How the kind meets the ground. */
	private final Ground ground;

	/**
	 * WHAT: Makes one kind.
	 * FUNCTION: Stores where it's drawn and how it meets the ground.
	 * WHY: Each constant says both at a glance.
	 * PRE: Neither is null.
	 * POST: The kind is ready.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	HdKind(Layer layer, Ground ground)
	{
		this.layer = layer;
		this.ground = ground;
	}

	/**
	 * WHAT: Where the kind is drawn.
	 * FUNCTION: Returns it.
	 * WHY: HdEffects.draw() picks the passes from it.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the layer
	 * THROWS: Nothing.
	 */
	public Layer layer()
	{
		return layer;
	}

	/**
	 * WHAT: How the kind meets the ground.
	 * FUNCTION: Returns it.
	 * WHY: HdEffects follows it after each update.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the ground rule
	 * THROWS: Nothing.
	 */
	public Ground ground()
	{
		return ground;
	}

	/**
	 * WHAT: Whether the kind is drawn in the ground pass.
	 * FUNCTION: True for GROUND and BOTH.
	 * WHY: Keeps the draw loop short.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: true if drawn on the ground
	 * THROWS: Nothing.
	 */
	public boolean onGround()
	{
		return layer != Layer.AIR;
	}

	/**
	 * WHAT: Whether the kind is drawn in the air pass.
	 * FUNCTION: True for AIR and BOTH.
	 * WHY: Keeps the draw loop short.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: true if drawn in the air
	 * THROWS: Nothing.
	 */
	public boolean inAir()
	{
		return layer != Layer.GROUND;
	}

	/**
	 * WHAT: The spray for a random burst of this kind.
	 * FUNCTION: Returns AIMED_ONLY: the HD effects never burst at random.
	 * WHY: ParticleKind asks for one.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the spray
	 * THROWS: Nothing.
	 */
	@Override
	public Spray spray()
	{
		return AIMED_ONLY;
	}

	/**
	 * WHAT: Whether the kind is a ring on the ground.
	 * FUNCTION: True for RING and WAVE, so the plugin's "Ground rings" setting turns them off.
	 * WHY: Players who dislike rings on the floor can hide them.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: true for a ring kind
	 * THROWS: Nothing.
	 */
	@Override
	public boolean isRing()
	{
		return this == RING || this == WAVE;
	}

	/**
	 * WHAT: Whether the kind melts away below the ground when it floats.
	 * FUNCTION: True for DIES kinds.
	 * WHY: A rising ember that sinks is gone, as it is when it falls.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: true for a kind that melts away
	 * THROWS: Nothing.
	 */
	@Override
	public boolean vanishesBelowGround()
	{
		return ground == Ground.DIES;
	}
}
