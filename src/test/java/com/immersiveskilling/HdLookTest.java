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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import com.immersiveskilling.kit.hd.HdEffects;
import com.immersiveskilling.kit.paint.HdPainter;
import java.awt.Graphics2D;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import net.runelite.api.Perspective;
import org.junit.Before;
import org.junit.Test;

/**
 * WHAT: Tests the HD look's effects: bursts, landings, rare moments, sparkles on a pile and every skill's own.
 * FUNCTION: Plays them on a small picture with a view from above, and counts what's alive.
 * WHY: An effect that never ends or never starts can't be seen in the code.
 * PRE: None.
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: AssertionError when a check fails.
 */
public class HdLookTest
{
	/** The width and height of the test picture, in pixels. */
	private static final int PICTURE_SIZE = 128;
	/** How many pixels one local unit covers. */
	private static final double PIXELS_PER_UNIT = 0.125;
	/** One frame at 50 a second. */
	private static final double FRAME_STEP = 0.02;
	/** Longer than any effect lasts, in seconds. */
	private static final double LONG_ENOUGH = 12;
	/** The camera's units in a full turn. */
	private static final int CAMERA_TURN = 16384;
	/** How far apart the angles tested are. */
	private static final int CAMERA_STEP = 1024;
	/** What the game's own angle tables count as 1. */
	private static final double FIXED_ONE = 65536;
	/** How closely an angle must match them. */
	private static final double ANGLE_TOLERANCE = 0.001;
	/** Where the effects play. */
	private static final double[] MIDDLE_SPOT = new double[3];

	/** The effects under test. */
	private HdEffects hd;

	/**
	 * WHAT: Makes an empty set of effects.
	 * FUNCTION: A picture seen from above.
	 * WHY: Every test starts from nothing.
	 * PRE: None.
	 * POST: hd is empty.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Before
	public void setUp()
	{
		hd = new HdEffects(new HdPainter((x, y, z) -> new Point2D.Double(PICTURE_SIZE / 2.0 + x * PIXELS_PER_UNIT,
			PICTURE_SIZE / 2.0 + (y - z) * PIXELS_PER_UNIT)));
	}

	/**
	 * WHAT: Every kind of particle the original look has, has an HD form that shows and ends.
	 * FUNCTION: Plays each of them.
	 * WHY: A missing one would leave a skill with no effect.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void everyParticleHasAnHdForm()
	{
		HdParticles stand = new HdParticles(hd);
		for (Particles.Kind each : Particles.Kind.values())
		{
			boolean isLight = each == Particles.Kind.GLOW || each == Particles.Kind.RIPPLE;
			assertTrue(each + " has no HD form", isLight || HdParticles.burstFor(each) != null);
			stand.single(each, 0, 0, 0, 0xFFD25A, 60, 1);
			assertPlaysAndEnds(each.toString());
			stand.burst(each, 0, 0, 0, 3, 0xFFD25A);
			assertEnds(each.toString());
		}
	}

	/**
	 * WHAT: The camera's turn is read in the camera's own units.
	 * FUNCTION: Checks cameraAngle() against the tables the game draws with, all the way round.
	 * WHY: The camera counts 16384 to a turn and everything else 2048; mixing them up swings leaves towards you.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void theCameraTurnsInItsOwnUnits()
	{
		for (int yaw = 0; yaw < CAMERA_TURN; yaw += CAMERA_STEP)
		{
			double angle = EffectsOverlay.cameraAngle(yaw);
			assertEquals(Perspective.COSINE14[yaw] / FIXED_ONE, Math.cos(angle), ANGLE_TOLERANCE);
			assertEquals(Perspective.SINE14[yaw] / FIXED_ONE, Math.sin(angle), ANGLE_TOLERANCE);
		}
	}

	/**
	 * WHAT: Every material lands with an effect of its own that ends.
	 * FUNCTION: Drops each once, with and without known colours.
	 * WHY: "The material reacts."
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void everyLandingShows()
	{
		int[] colours = new int[2];
		colours[0] = 0x7A5230;
		colours[1] = 0xC0A070;
		for (Stuff each : Stuff.values())
		{
			LandingEffects.play(hd, each, "Magic logs", colours, true, MIDDLE_SPOT, 1);
			assertPlaysAndEnds(each.toString());
			LandingEffects.play(hd, each, null, null, false, MIDDLE_SPOT, 1);
			assertEnds(each.toString());
		}
		assertThrows(NullPointerException.class,
			() -> LandingEffects.play(hd, null, "", colours, false, MIDDLE_SPOT, 1));
	}

	/**
	 * WHAT: Every rare find has a moment that ends, and the rarest have the most.
	 * FUNCTION: Plays each and counts.
	 * WHY: 1 in 5,000 should feel like it.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void everyRareFindHasItsMoment()
	{
		RareMoments moments = new RareMoments(hd);
		int silver = 0;
		int celestial = 0;
		for (RareTier each : RareTier.values())
		{
			moments.play(each, MIDDLE_SPOT, 1);
			int most = 0;
			for (double t = 0; t < LONG_ENOUGH; t += FRAME_STEP)
			{
				hd.update(FRAME_STEP);
				moments.update();
				most = Math.max(most, alive());
			}
			assertEquals(each + " never ends", 0, alive());
			assertTrue(each + " shows nothing", most > 0);
			silver = each == RareTier.SILVER ? most : silver;
			celestial = each == RareTier.CELESTIAL ? most : celestial;
		}
		assertTrue(celestial > silver);
		moments.comet(MIDDLE_SPOT);
		assertPlaysAndEnds("the comet");
		moments.clear();
	}

	/**
	 * WHAT: A pile with a rare find on it glows and sheds light, but only once it lies still.
	 * FUNCTION: Runs one for a while before and after it lands.
	 * WHY: It shouldn't glow at the spot it's still flying to.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void rareFindsGlowOnThePile()
	{
		Pile pile = pileWith(RareTier.CELESTIAL, null, 5);
		BufferedImage picture = new BufferedImage(PICTURE_SIZE, PICTURE_SIZE, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = picture.createGraphics();
		PileLife.drawGlow(g, hd.getPainter(), pile, 4);
		assertTrue("It glows before it lands", isEmpty(picture));
		PileLife.drawGlow(g, hd.getPainter(), pile, 6);
		assertFalse(isEmpty(picture));
		g.dispose();
		assertTrue(shed(pile, 0, 4) == 0);
		assertTrue(shed(pile, 6, 20) > 0);
	}

	/**
	 * WHAT: Ordinary things on a pile sparkle now and then, and logs don't.
	 * FUNCTION: Watches a gem and a log for a while.
	 * WHY: Bark doesn't shine.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void pilesSparkleNowAndThen()
	{
		assertTrue(shed(pileWith(null, Matter.GEM, 0), 10, 40) > 0);
		assertEquals(0, shed(pileWith(null, Matter.WOOD, 0), 10, 40));
		assertEquals("Loot with no known material", 0, shed(pileWith(null, null, 0), 10, 40));
	}

	/**
	 * WHAT: Each skill plays something in both looks, and it ends.
	 * FUNCTION: Runs every effect in each look.
	 * WHY: Original must keep the bursts it had.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void everySkillPlaysInBothLooks()
	{
		Particles plain = new Particles(3);
		SkillEffects effects = new SkillEffects(plain, hd);
		double[] trunk = new double[2 + 2];
		for (int look = 0; look < 2; look++)
		{
			boolean isHd = look == 1;
			effects.setDetailed(isHd);
			effects.chop(trunk, 0, 1);
			assertPlays(isHd, plain, "chop");
			effects.splash(0, 0, 0, true, 1);
			assertPlays(isHd, plain, "splash");
			effects.mine(0, 0, 0, 0x8A5A3A, true, 1);
			assertPlays(isHd, plain, "mine");
			effects.forge(0, 0, 40, 1);
			assertPlays(isHd, plain, "forge");
			effects.runes(0, 0, 1);
			assertPlays(isHd, plain, "runes");
			effects.levelUp(0, 0, 1);
			assertPlays(isHd, plain, "level up");
		}
	}

	/**
	 * WHAT: Between items there's a small effect on each swing for the skills that have one.
	 * FUNCTION: Swings once for four skills and once for one without.
	 * WHY: Chopping without chips looks dead.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void swingsHaveTheirOwnEffect()
	{
		SkillEffects effects = new SkillEffects(new Particles(3), hd);
		effects.swing(Activity.WOODCUTTING, 0, 0, 0, 0, 0);
		assertPlaysAndEnds("a chop");
		effects.swing(Activity.MINING, 0, 0, 0, 0x8A5A3A, 1);
		assertPlaysAndEnds("a pick");
		effects.swing(Activity.SMITHING, 0, 0, 0, 0, 1);
		assertPlaysAndEnds("a hammer");
		effects.swing(Activity.FISHING, 0, 0, 0, 0, 0);
		assertPlaysAndEnds("a line");
		effects.swing(Activity.AGILITY, 0, 0, 0, 0, 0);
		hd.update(FRAME_STEP);
		assertEquals(0, alive());
		assertThrows(NullPointerException.class, () -> effects.swing(null, 0, 0, 0, 0, 0));
	}

	/**
	 * WHAT: "Lots" adds particles on top of the HD effect, and an ore's chips take its strongest colour.
	 * FUNCTION: Checks the two helpers.
	 * WHY: The recipes have a fixed size of their own.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void amountsAndColoursAreWorkedOut()
	{
		assertEquals(0, SkillEffects.extra(0.5), 0);
		assertEquals(0, SkillEffects.extra(1), 0);
		assertEquals(1, SkillEffects.extra(2), 0);
		int[] colours = new int[2];
		colours[0] = 0x807C78;
		colours[1] = 0xB05020;
		assertEquals("The ore, not the stone round it", 0xB05020, SkillEffects.vivid(colours));
	}

	/**
	 * WHAT: A pop for a rare find is bigger news than others, and pops still wait their turn.
	 * FUNCTION: Makes one with a light.
	 * WHY: The kind and its odds are in the pop.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void rarePopsStandOut()
	{
		EffectsOverlay.Pop pop = new EffectsOverlay.Pop(1, "Molten! 1 in 2,500", 0, 0, 0, 1);
		double usual = pop.seconds;
		pop.moment(RareTier.MOLTEN.lightRgb);
		assertEquals(RareTier.MOLTEN.lightRgb, pop.rgb);
		assertTrue("It stays longer", pop.seconds > usual);
	}

	/**
	 * WHAT: How many HD particles are alive.
	 * FUNCTION: Counts them.
	 * WHY: Short.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the count
	 * THROWS: Nothing.
	 */
	private int alive()
	{
		return hd.getParticles().getLive().size();
	}

	/**
	 * WHAT: Checks that something shows and then ends.
	 * FUNCTION: Runs the frames and keeps the most alive at once.
	 * WHY: Shared by the tests.
	 * PRE: Something was just played.
	 * POST: Nothing is alive.
	 * RETURN: Nothing.
	 * THROWS: AssertionError if it doesn't.
	 */
	private void assertPlaysAndEnds(String what)
	{
		assertTrue(what + " shows nothing", assertEnds(what) > 0);
	}

	/**
	 * WHAT: Checks that everything ends.
	 * FUNCTION: Runs the frames for longer than any effect lasts.
	 * WHY: Shared by the tests.
	 * PRE: None.
	 * POST: Nothing is alive.
	 * RETURN: the most alive at once
	 * THROWS: AssertionError if something is left.
	 */
	private int assertEnds(String what)
	{
		int most = 0;
		for (double t = 0; t < LONG_ENOUGH; t += FRAME_STEP)
		{
			hd.update(FRAME_STEP);
			most = Math.max(most, alive());
		}
		assertEquals(what + " never ends", 0, alive());
		return most;
	}

	/**
	 * WHAT: Checks that a skill's effect played in the right look.
	 * FUNCTION: Looks in the set that look uses, and that the other is empty.
	 * WHY: Shared by everySkillPlaysInBothLooks().
	 * PRE: Something was just played.
	 * POST: Both sets are empty.
	 * RETURN: Nothing.
	 * THROWS: AssertionError if it doesn't.
	 */
	private void assertPlays(boolean isHd, Particles plain, String what)
	{
		assertEquals(what, isHd, plain.getLive().isEmpty());
		plain.clear();
		int most = assertEnds(what);
		assertEquals(what, isHd, most > 0);
	}

	/**
	 * WHAT: A pile with one thing on it.
	 * FUNCTION: Puts it on the middle spot.
	 * WHY: Shared by the tests.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the pile
	 * THROWS: Nothing.
	 */
	private static Pile pileWith(RareTier tier, Matter matter, double restsAt)
	{
		Pile pile = new Pile(1, Activity.CRAFTING, "", 0, 0, 0, 0, 0, 0, 1);
		double[] size = new double[2];
		size[0] = 10;
		size[1] = 10;
		pile.resting.add(new Pile.Resting(null, 0, MIDDLE_SPOT, tier, matter, size, restsAt));
		return pile;
	}

	/**
	 * WHAT: How much a pile sheds over a while.
	 * FUNCTION: Runs it frame by frame and adds up what's alive.
	 * WHY: Shared by the tests.
	 * PRE: to is after from.
	 * POST: Nothing is alive.
	 * RETURN: 0 if it shed nothing
	 * THROWS: Nothing.
	 */
	private int shed(Pile pile, double from, double to)
	{
		PileLife life = new PileLife(hd);
		int seen = 0;
		for (double now = from; now < to; now += FRAME_STEP)
		{
			life.update(pile, now, FRAME_STEP, 1);
			hd.update(FRAME_STEP);
			seen += alive();
		}
		hd.clear();
		return seen;
	}

	/**
	 * WHAT: Whether a picture has nothing on it.
	 * FUNCTION: Looks at each pixel.
	 * WHY: See rareFindsGlowOnThePile().
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: true if it's empty
	 * THROWS: Nothing.
	 */
	private static boolean isEmpty(BufferedImage picture)
	{
		for (int x = 0; x < PICTURE_SIZE; x++)
		{
			for (int y = 0; y < PICTURE_SIZE; y++)
			{
				if (picture.getRGB(x, y) != 0)
				{
					return false;
				}
			}
		}
		return true;
	}
}
