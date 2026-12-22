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

import com.immersiveskilling.kit.core.GameUnits;
import com.immersiveskilling.kit.props.PropPath;
import com.immersiveskilling.kit.props.PropPose;
import com.immersiveskilling.kit.props.Props;
import com.immersiveskilling.kit.props.Toss;
import org.junit.Test;

/**
 * WHAT: Tests how items fly: out of the work, into your hand, onto the altar and out of the sea.
 * FUNCTION: Walks along each path in small steps and checks where it starts, where it ends and that it never jumps.
 * WHY: "The animations must be smooth": a jump between two frames is what looks broken.
 * PRE: None.
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: AssertionError when a check fails.
 */
public class FlightsTest
{
	/** One frame at 50 a second. */
	private static final double FRAME_STEP = 0.02;
	/** The furthest anything may move in one frame, in local units: a quarter of a tile. */
	private static final double MOST_IN_A_FRAME = 32;
	/** Slack for comparing numbers. */
	private static final double TINY_SLACK = 1e-6;
	/** Where the work is. */
	private static final double[] WORK_PLACE = place(1000, 2000, 60);
	/** Where your hand is. */
	private static final double[] YOUR_HAND = place(1128, 2000, Flights.HAND_HEIGHT);

	/**
	 * WHAT: Every flight starts and ends where it should, without a jump.
	 * FUNCTION: Walks along each of them.
	 * WHY: See the class.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void flightsAreSmooth()
	{
		check(Flights.goIn(YOUR_HAND, WORK_PLACE), Flights.GO_IN_SECONDS, YOUR_HAND, WORK_PLACE);
		check(Flights.toYou(WORK_PLACE, YOUR_HAND), Flights.LOOT_SECONDS, WORK_PLACE, YOUR_HAND);
		check(Flights.fromYou(YOUR_HAND, WORK_PLACE), Flights.THROW_SECONDS, YOUR_HAND, WORK_PLACE);
		check(Flights.drift(WORK_PLACE, YOUR_HAND, 1, 0.45), 1, WORK_PLACE, YOUR_HAND);
		check(Flights.reveal(WORK_PLACE, YOUR_HAND), Flights.REVEAL_SECONDS, null, YOUR_HAND);
		for (int i = 0; i < 5; i++)
		{
			check(Flights.rune(WORK_PLACE, YOUR_HAND, i, 5), Flights.runeSeconds(i), null, YOUR_HAND);
		}
	}

	/**
	 * WHAT: A drifting item turns as many times a second as it was told.
	 * FUNCTION: Turns 0.45 of the way round each second.
	 * WHY: The turn used to be read as game units, so it hardly moved.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void driftingItemsTurn()
	{
		PropPose pose = new PropPose();
		Flights.drift(WORK_PLACE, YOUR_HAND, 1, 0.45).at(1, pose);
		assertEquals(0.45 * GameUnits.FULL_TURN, pose.orientation, TINY_SLACK);
		assertEquals("Half way round", GameUnits.FULL_TURN / 2.0, Leap.turns(Math.PI), TINY_SLACK);
	}

	/**
	 * WHAT: Alch coins and the like are swept up from wherever they lie, without a jump.
	 * FUNCTION: Picks up something that was falling until then.
	 * WHY: The two parts are different flights.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void pickingUpContinuesTheFall()
	{
		PropPath first = Flights.fromYou(YOUR_HAND, WORK_PLACE);
		PropPath whole = Flights.pickedUp(first, 1.1, YOUR_HAND);
		check(whole, 1.1 + Flights.TAKE_SECONDS, YOUR_HAND, YOUR_HAND);
	}

	/**
	 * WHAT: Salvage hangs from the hook before it swings onto the deck.
	 * FUNCTION: Follows it out of the sea to where it's thrown from, and on.
	 * WHY: The hook lifts it; you don't throw it from the water.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void salvageComesOutOfTheSea()
	{
		double[] sea = place(1000, 2300, -20);
		double[] deck = place(1064, 2064, 10);
		Toss toss = new Toss(Stuff.SALVAGE.feel, sea[0], sea[1], 100, deck[0], deck[1], deck[2], 60, 0);
		PropPath path = Flights.haul(sea, 100, toss);
		check(path, Flights.HAUL_SECONDS + toss.restsAt(), null, deck);
		PropPose pose = new PropPose();
		path.at(0, pose);
		assertTrue("It starts low", pose.z < 100);
	}

	/**
	 * WHAT: The imp drops onto the pile, waits and rides down with it.
	 * FUNCTION: Reads its height as it lands and at the end.
	 * WHY: "It lands on top of the crate, after the wait."
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void theImpLandsOnTop()
	{
		PropPath path = Flights.imp(1000, 2000, 50, 0);
		PropPose pose = new PropPose();
		path.at(Flights.IMP_LANDS, pose);
		assertEquals(50, pose.z, TINY_SLACK);
		check(path, Flights.IMP_SECONDS, null, null);
	}

	/**
	 * WHAT: Numbers that make no sense are refused.
	 * FUNCTION: Tries no time, a size of nothing and a missing end.
	 * WHY: The message says what was wrong.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void badFlightsAreRefused()
	{
		assertThrows(IllegalArgumentException.class, () -> Leap.thrown(WORK_PLACE, YOUR_HAND, 10, 0));
		assertThrows(IllegalArgumentException.class, () -> Leap.thrown(WORK_PLACE, YOUR_HAND, 10, 1).sized(0, 0, 0, 0));
		assertThrows(NullPointerException.class, () -> Leap.caught(WORK_PLACE, null, 10, 1));
		assertThrows(IllegalArgumentException.class, () -> Flights.rune(WORK_PLACE, YOUR_HAND, 0, 0));
	}

	/**
	 * WHAT: A flying item is shown for its flight and then it's gone.
	 * FUNCTION: Sends one that exists and one that doesn't.
	 * WHY: One unknown item must never break a skill.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void flyingItemsComeAndGo()
	{
		FakeGame game = new FakeGame();
		game.addBox(1, 20, 20, 20, 700);
		Props props = new Props(game.getClient());
		FlyingItems flying = new FlyingItems(props, new ItemModels(game.getClient()));
		for (int look = 0; look < 2; look++)
		{
			flying.setDetailed(look == 1);
			flying.setRare(look == 1 ? RareTier.SILVER : null);
			double start = look * 10;
			flying.made(1, null, Flights.toYou(WORK_PLACE, YOUR_HAND), 1, start, 0);
			flying.hot(1, Flights.toYou(WORK_PLACE, YOUR_HAND), 1, start, 0, start, 1);
			assertTrue(flying.used(1, "Iron ore", Flights.toYou(WORK_PLACE, YOUR_HAND), 1, start, 0));
			props.update(start + 0.4);
			assertEquals(3, game.shownCount());
			props.update(start + 2);
			assertEquals(0, game.shownCount());
		}
		flying.made(2, Matter.WOOD, Flights.toYou(WORK_PLACE, YOUR_HAND), 1, 30, 0);
		props.update(30.4);
		assertEquals("An unknown item shows nothing", 0, game.shownCount());
	}

	/**
	 * WHAT: A place.
	 * FUNCTION: An array of the three.
	 * WHY: Short.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: {x, y, z}
	 * THROWS: Nothing.
	 */
	private static double[] place(double x, double y, double z)
	{
		double[] made = new double[3];
		made[0] = x;
		made[1] = y;
		made[2] = z;
		return made;
	}

	/**
	 * WHAT: Walks along a path.
	 * FUNCTION: Compares each frame with the one before, and both ends with what's expected.
	 * WHY: Shared by the tests.
	 * PRE: from and to may be null for not checked.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError if it jumps or misses.
	 */
	private static void check(PropPath path, double seconds, double[] from, double[] to)
	{
		PropPose pose = new PropPose();
		path.at(0, pose);
		if (from != null)
		{
			assertEquals(from[0], pose.x, TINY_SLACK);
			assertEquals(from[1], pose.y, TINY_SLACK);
			assertEquals(from[2], pose.z, TINY_SLACK);
		}
		double[] before = place(pose.x, pose.y, pose.z);
		for (double age = FRAME_STEP; age <= seconds; age += FRAME_STEP)
		{
			path.at(age, pose);
			assertFalse(Double.isNaN(pose.x + pose.y + pose.z + pose.size + pose.orientation));
			assertTrue("Its size is off at " + age, pose.size >= 0 && pose.size <= 1.5);
			double moved = Math.sqrt(Math.pow(pose.x - before[0], 2) + Math.pow(pose.y - before[1], 2)
				+ Math.pow(pose.z - before[2], 2));
			assertTrue("It jumps " + moved + " at " + age, moved <= MOST_IN_A_FRAME);
			before = place(pose.x, pose.y, pose.z);
		}
		path.at(seconds, pose);
		if (to != null)
		{
			assertEquals(to[0], pose.x, 1);
			assertEquals(to[1], pose.y, 1);
			assertEquals(to[2], pose.z, 1);
		}
	}
}
