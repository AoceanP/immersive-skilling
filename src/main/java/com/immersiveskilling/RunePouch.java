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
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.runelite.api.Client;
import net.runelite.api.EnumID;
import net.runelite.api.gameval.VarbitID;

/**
 * Notices runes that go straight into your rune pouch. The game keeps the pouch apart from your inventory, so runes you
 * craft into it never show up there and had no effects (issue #32).
 */
final class RunePouch
{
	/** Which rune each slot holds. */
	private static final int[] SLOT_TYPES =
	{
		VarbitID.RUNE_POUCH_TYPE_1, VarbitID.RUNE_POUCH_TYPE_2, VarbitID.RUNE_POUCH_TYPE_3,
		VarbitID.RUNE_POUCH_TYPE_4, VarbitID.RUNE_POUCH_TYPE_5, VarbitID.RUNE_POUCH_TYPE_6
	};
	/** How many of it there are. */
	private static final int[] SLOT_AMOUNTS =
	{
		VarbitID.RUNE_POUCH_QUANTITY_1, VarbitID.RUNE_POUCH_QUANTITY_2, VarbitID.RUNE_POUCH_QUANTITY_3,
		VarbitID.RUNE_POUCH_QUANTITY_4, VarbitID.RUNE_POUCH_QUANTITY_5, VarbitID.RUNE_POUCH_QUANTITY_6
	};

	/** How many of each item it held when last looked at, or null before the first look. */
	private Map<Integer, Integer> held;
	/** The tick each item last left your inventory. */
	private final Map<Integer, Integer> left = new HashMap<>();

	/** Forgets what was in it, so what's there next time isn't taken for new. */
	void forget()
	{
		held = null;
		left.clear();
	}

	/** Remembers what left your inventory, because runes you put in by hand aren't new. */
	void leftPack(List<Integer> items, int tick)
	{
		Checks.notNull(items, "items").forEach(item -> left.put(item, tick));
	}

	/** What went in by itself since the last time this was asked: how many of each item. */
	Map<Integer, Integer> added(Client client, int tick)
	{
		Map<Integer, Integer> before = held;
		held = itemsIn(client);
		if (before == null || before.equals(held))
		{
			return Collections.emptyMap();
		}
		left.values().removeIf(when -> tick - when > ImmersiveSkillingPlugin.MATCH_TICKS);
		Map<Integer, Integer> more = new LinkedHashMap<>(held);
		more.replaceAll((item, amount) -> amount - before.getOrDefault(item, 0));
		more.entrySet().removeIf(each -> each.getValue() <= 0 || left.containsKey(each.getKey()));
		return more;
	}

	/** How many of each item its slots hold. */
	private static Map<Integer, Integer> itemsIn(Client client)
	{
		Map<Integer, Integer> items = new LinkedHashMap<>();
		for (int i = 0; i < SLOT_TYPES.length; i++)
		{
			int type = client.getVarbitValue(SLOT_TYPES[i]);
			int amount = client.getVarbitValue(SLOT_AMOUNTS[i]);
			if (type > 0 && amount > 0)
			{
				items.merge(client.getEnum(EnumID.RUNEPOUCH_RUNE).getIntValue(type), amount, Integer::sum);
			}
		}
		return items;
	}
}
