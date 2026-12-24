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
import java.util.Collections;
import net.runelite.api.Client;
import net.runelite.api.IndexedObjectSet;
import net.runelite.api.Perspective;
import net.runelite.api.WorldEntity;
import net.runelite.api.WorldView;
import net.runelite.api.coords.LocalPoint;
import org.junit.Before;
import org.junit.Test;

/**
 * Tests the HD look's effects: bursts, landings, rare moments, sparkles on a pile and every skill's own. An effect that
 * never ends or never starts can't be seen in the code.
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
	/** How far apart the spots in the boat test are, in local units. */
	private static final double BOAT_LENGTH = 1024;
	/** How close a boat's turn must be, in radians. */
	private static final double TURN_ERROR = 0.002;
	/** Where the boat is in the main world, in local units. */
	private static final int BOAT_SPOT = 6400;
	/** The boat's worldview. */
	private static final int BOAT_VIEW = 3;
	/** The turns tested go this far each way, in radians ... */
	private static final double LAST_TURN = 3;
	/** ... in steps of this. */
	private static final double TURN_STEP = 0.25;
	/** A quarter of the way round. */
	private static final double QUARTER_TURN = Math.PI / 2;
	/** Where the effects play. */
	private static final double[] MIDDLE_SPOT = new double[3];

	/** The effects under test. */
	private HdEffects hd;

	/** Makes an empty set of effects. */
	@Before
	public void setUp()
	{
		hd = new HdEffects(new HdPainter((x, y, z) -> new Point2D.Double(PICTURE_SIZE / 2.0 + x * PIXELS_PER_UNIT,
			PICTURE_SIZE / 2.0 + (y - z) * PIXELS_PER_UNIT)));
	}

	/** Every kind of particle the original look has, has an HD form that shows and ends. */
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

	/** The camera's turn is read in the camera's own units. */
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

	/** A boat's turn is read right in every direction, and there's no turn without both spots. */
	@Test
	public void aBoatsTurnIsReadRight()
	{
		LocalPoint from = new LocalPoint(BOAT_SPOT, BOAT_SPOT, WorldView.TOPLEVEL);
		for (double turn = -LAST_TURN; turn <= LAST_TURN; turn += TURN_STEP)
		{
			assertEquals(turn, EffectsOverlay.turnBetween(from, ashore(turn, BOAT_LENGTH, 0)), TURN_ERROR);
		}
		assertEquals(0, EffectsOverlay.turnBetween(null, from), 0);
		assertEquals(0, EffectsOverlay.turnBetween(from, null), 0);
	}

	/** On a turned boat effects face the camera, and off it nothing changes. */
	@Test
	public void effectsFaceYouOnATurnedBoat()
	{
		EffectsOverlay overlay = new EffectsOverlay(clientWithBoat(QUARTER_TURN), null, null);
		overlay.setLook(true, true, Collections.emptyList());
		assertSide(overlay, WorldView.TOPLEVEL, 1, 0);
		// The boat's own east points north, so the screen's right is the boat's south.
		assertSide(overlay, BOAT_VIEW, 0, -1);
		assertSide(overlay, BOAT_VIEW + 1, 1, 0);
	}

	/** Boarding a boat clears what's still playing, and climbing to another floor doesn't. */
	@Test
	public void boardingClearsWhatIsPlaying()
	{
		EffectsOverlay overlay = new EffectsOverlay(clientWithBoat(0), null, null);
		overlay.setLook(true, true, Collections.emptyList());
		overlay.setView(WorldView.TOPLEVEL, 0);
		overlay.getHd().recipes().levelUp(0, 0, 0);
		overlay.setView(WorldView.TOPLEVEL, 1);
		assertFalse(overlay.getHd().getParticles().getLive().isEmpty());
		overlay.setView(BOAT_VIEW, 1);
		assertTrue(overlay.getHd().getParticles().getLive().isEmpty());
	}

	/** Draws one frame in a view, then checks which way the screen's right is there. */
	private static void assertSide(EffectsOverlay overlay, int view, double east, double north)
	{
		overlay.setView(view, 0);
		Graphics2D g = new BufferedImage(PICTURE_SIZE, PICTURE_SIZE, BufferedImage.TYPE_INT_ARGB).createGraphics();
		overlay.render(g);
		g.dispose();
		assertEquals(east, overlay.getHd().getPainter().getSideX(), TURN_ERROR);
		assertEquals(north, overlay.getHd().getPainter().getSideY(), TURN_ERROR);
	}

	/** A game looking north with one boat in it, turned this far. */
	private static Client clientWithBoat(double turn)
	{
		WorldEntity boat = FakeGame.fake(WorldEntity.class, (proxy, method, args) ->
		{
			LocalPoint aboard = (LocalPoint) args[0];
			return ashore(turn, aboard.getX(), aboard.getY());
		});
		IndexedObjectSet<?> boats = FakeGame.fake(IndexedObjectSet.class,
			(proxy, method, args) -> (Integer) args[0] == BOAT_VIEW ? boat : null);
		WorldView sea = FakeGame.fake(WorldView.class, (proxy, method, args) -> boats);
		return FakeGame.fake(Client.class,
			(proxy, method, args) -> method.getName().equals("getTopLevelWorldView") ? sea : Integer.valueOf(0));
	}

	/** Where a spot on a boat turned this far is in the main world. */
	private static LocalPoint ashore(double turn, double x, double y)
	{
		return new LocalPoint(BOAT_SPOT + (int) Math.round(Math.cos(turn) * x - Math.sin(turn) * y),
			BOAT_SPOT + (int) Math.round(Math.sin(turn) * x + Math.cos(turn) * y), WorldView.TOPLEVEL);
	}

	/** Every material lands with an effect of its own that ends. */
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

	/** Every rare find has a moment that ends, and the rarest have the most. */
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

	/** A pile with a rare find on it glows and sheds light, but only once it lies still. */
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

	/** Ordinary things on a pile sparkle now and then, and logs don't. */
	@Test
	public void pilesSparkleNowAndThen()
	{
		assertTrue(shed(pileWith(null, Matter.GEM, 0), 10, 40) > 0);
		assertEquals(0, shed(pileWith(null, Matter.WOOD, 0), 10, 40));
		assertEquals("Loot with no known material", 0, shed(pileWith(null, null, 0), 10, 40));
	}

	/** Each skill plays something in both looks, and it ends. */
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

	/** Between items there's a small effect on each swing for the skills that have one. */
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

	/** "Lots" adds particles on top of the HD effect, and an ore's chips take its strongest colour. */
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

	/** A pop for a rare find is bigger news than others, and pops still wait their turn. */
	@Test
	public void rarePopsStandOut()
	{
		EffectsOverlay.Pop pop = new EffectsOverlay.Pop(1, "Molten! 1 in 2,500", 0, 0, 0, 1);
		double usual = pop.seconds;
		pop.moment(RareTier.MOLTEN.lightRgb);
		assertEquals(RareTier.MOLTEN.lightRgb, pop.rgb);
		assertTrue("It stays longer", pop.seconds > usual);
	}

	/** How many HD particles are alive. */
	private int alive()
	{
		return hd.getParticles().getLive().size();
	}

	/** Checks that something shows and then ends. */
	private void assertPlaysAndEnds(String what)
	{
		assertTrue(what + " shows nothing", assertEnds(what) > 0);
	}

	/** Checks that everything ends. */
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

	/** Checks that a skill's effect played in the right look. */
	private void assertPlays(boolean isHd, Particles plain, String what)
	{
		assertEquals(what, isHd, plain.getLive().isEmpty());
		plain.clear();
		int most = assertEnds(what);
		assertEquals(what, isHd, most > 0);
	}

	/** A pile with one thing on it. */
	private static Pile pileWith(RareTier tier, Matter matter, double restsAt)
	{
		Pile pile = new Pile(1, Activity.CRAFTING, "", 0, 0, 0, 0, 0, 0, 1);
		double[] size = new double[2];
		size[0] = 10;
		size[1] = 10;
		pile.resting.add(new Pile.Resting(null, 0, MIDDLE_SPOT, tier, matter, size, restsAt));
		return pile;
	}

	/** How much a pile sheds over a while. */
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

	/** Whether a picture has nothing on it. */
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

	/** The size of a piece must stay steady while it drifts and the camera turns, though the game rounds to pixels. */
	@Test
	public void sizesStaySteadyWhenTheScreenRounds()
	{
		double perUnit = 1.4;
		for (int step = 0; step < 200; step++)
		{
			double yaw = step * 0.05;
			double across = Math.cos(yaw);
			double deep = Math.sin(yaw);
			HdPainter steady = new HdPainter((x, y, z) -> new Point2D.Double(
				Math.floor(400 + (x * across + y * deep) * perUnit), Math.floor(300 - z * perUnit)));
			steady.setCameraSide(across, deep);
			double x = step * 0.37;
			double y = step * 0.21;
			Point2D at = steady.project(x, y, 20);
			assertEquals(10 * perUnit, steady.pixels(x, y, 20, at.getX(), at.getY(), 10), 0.2);
		}
	}
}
