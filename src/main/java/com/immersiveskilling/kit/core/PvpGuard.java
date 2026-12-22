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
package com.immersiveskilling.kit.core;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.Actor;
import net.runelite.api.Client;
import net.runelite.api.Player;
import net.runelite.api.WorldType;
import net.runelite.api.gameval.VarbitID;

/**
 * WHAT: Knows when you're somewhere made for PvP, and keeps effects off other players while you are.
 * FUNCTION: isPvpArea() is true in the Wilderness, and everywhere on a world whose type is made for PvP (PvP,
 * Deadman, high-risk, PvP Arena, Last Man Standing and Bounty worlds). Some of those only allow fights in part of
 * the world, but the whole world counts, to be on the safe side. hides() says whether an actor is another player while
 * that's so; the plugin skips every effect on such an actor. Effects on you and on monsters are never hidden.
 * WHY: Effects drawn on other players could help in a PvP fight, by showing where someone walked or how a fight on
 * them is going. The Plugin Hub asks that plugins give no such edge, so in PvP areas these effects stay on your own
 * character and on monsters, which is where an Immersive plugin's effects mainly belong anyway. It's automatic,
 * with no setting, so it can't be turned back on where it matters.
 * PRE: Client thread only: it reads a varbit and the world type.
 * POST: Not applicable; it keeps no state.
 * RETURN: Not applicable.
 * THROWS: Nothing.
 */
@Singleton
public final class PvpGuard
{
	/** The world types made for PvP. The whole world counts, even where only part of it allows fights. */
	public static final Set<WorldType> PVP_WORLD_TYPES = Collections.unmodifiableSet(EnumSet.of(WorldType.PVP,
		WorldType.DEADMAN, WorldType.HIGH_RISK, WorldType.PVP_ARENA, WorldType.LAST_MAN_STANDING, WorldType.BOUNTY));
	/** The INSIDE_WILDERNESS varbit's value while you're in the Wilderness. */
	public static final int IN_WILDERNESS_VALUE = 1;

	/** The game client, for the world type, the Wilderness varbit and you. */
	private final Client client;

	/**
	 * WHAT: Makes the guard.
	 * FUNCTION: Stores the client.
	 * WHY: Injected by RuneLite, one per plugin.
	 * PRE: None.
	 * POST: The guard is ready.
	 * RETURN: Nothing (a constructor).
	 * THROWS: NullPointerException if client is null.
	 */
	@Inject
	public PvpGuard(Client client)
	{
		this.client = Checks.notNull(client, "client");
	}

	/**
	 * WHAT: Whether an effect on this actor must be skipped because it's another player in a PvP area.
	 * FUNCTION: True only when the actor is a Player, isn't you, and inPvpArea() says you're somewhere PvP is
	 * possible. The cheap checks come first, so the area is only read for other players.
	 * WHY: One call at each place an effect lands on someone else.
	 * PRE: Client thread.
	 * POST: Nothing changes.
	 * RETURN: true when the effect must be skipped
	 * THROWS: Nothing.
	 */
	public boolean hides(Actor actor)
	{
		return actor instanceof Player && actor != client.getLocalPlayer() && inPvpArea();
	}

	/**
	 * WHAT: Whether you're in the Wilderness or on a PvP world right now.
	 * FUNCTION: isPvpArea() with the client's world types and its INSIDE_WILDERNESS varbit.
	 * WHY: The world can change on a hop and the Wilderness on any step, so it's read fresh each time.
	 * PRE: Client thread.
	 * POST: Nothing changes.
	 * RETURN: true in a PvP area
	 * THROWS: Nothing.
	 */
	public boolean inPvpArea()
	{
		return isPvpArea(client.getWorldType(), client.getVarbitValue(VarbitID.INSIDE_WILDERNESS));
	}

	/**
	 * WHAT: The PvP area rule itself, from plain values.
	 * FUNCTION: True when insideWilderness is IN_WILDERNESS_VALUE, or worldTypes holds any of PVP_WORLD_TYPES.
	 * WHY: Kept apart from the client so tests can check every case.
	 * PRE: None. A null worldTypes counts as an ordinary world.
	 * POST: Nothing changes.
	 * RETURN: true in a PvP area
	 * THROWS: Nothing.
	 */
	public static boolean isPvpArea(Set<WorldType> worldTypes, int insideWilderness)
	{
		if (insideWilderness == IN_WILDERNESS_VALUE)
		{
			return true;
		}
		return worldTypes != null && !Collections.disjoint(worldTypes, PVP_WORLD_TYPES);
	}
}
