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
import com.immersiveskilling.kit.props.Prop;
import com.immersiveskilling.kit.props.PropGroup;
import com.immersiveskilling.kit.props.PropPath;
import com.immersiveskilling.kit.props.Props;

/**
 * WHAT: Sends items through the air along the paths in Flights.
 * FUNCTION: Picks the item's look (painted in the HD look, and in a rare find's colours when it is one), sets it off
 * and has it go away when its path is over.
 * WHY: Every skill does this, so it's done in one place.
 * PRE: Client thread.
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: Nothing of its own.
 */
final class FlyingItems
{
	/** Moves the models. */
	private final Props props;
	/** Makes the models. */
	private final ItemModels models;
	/** True while the HD look is on. */
	private boolean detailed;
	/** The rare find being shown now, or null. */
	private RareTier rare;
	/** How many have been sent, so two in a row don't look the same. */
	private int sent;

	/**
	 * WHAT: Sends items through these.
	 * FUNCTION: Stores them.
	 * WHY: See FlyingItems.
	 * PRE: Neither is null.
	 * POST: The original look is on until setDetailed() says otherwise.
	 * RETURN: Nothing (a constructor).
	 * THROWS: NullPointerException if either is null.
	 */
	FlyingItems(Props props, ItemModels models)
	{
		this.props = Checks.notNull(props, "props");
		this.models = Checks.notNull(models, "models");
	}

	/**
	 * WHAT: Sets the look.
	 * FUNCTION: Stores it.
	 * WHY: It's a setting.
	 * PRE: None.
	 * POST: The next item uses it.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void setDetailed(boolean on)
	{
		detailed = on;
	}

	/**
	 * WHAT: Sets the rare find that new items are, until it's cleared again.
	 * FUNCTION: Stores it.
	 * WHY: One roll covers everything one action makes.
	 * PRE: tier may be null, for none.
	 * POST: made() and hot() use it. used() never does.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void setRare(RareTier tier)
	{
		rare = tier;
	}

	/**
	 * WHAT: The look of an item.
	 * FUNCTION: Painted as this material in the HD look, and in the game's own colours in the original one.
	 * WHY: Shared by the methods below.
	 * PRE: paint may be null, for the game's own colours in both.
	 * POST: The count goes up.
	 * RETURN: the look
	 * THROWS: Nothing.
	 */
	private ItemModels.Look look(int itemId, Matter paint)
	{
		return models.look(itemId, detailed ? paint : null, sent++);
	}

	/**
	 * WHAT: Sends an item you got or made.
	 * FUNCTION: It's in the rare find's colours when there is one.
	 * WHY: See FlyingItems.
	 * PRE: path isn't null. seconds is how long it takes. start is when it sets off, now or later.
	 * POST: It's on its way, unless the item has no model.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void made(int itemId, Matter paint, PropPath path, double seconds, double start, int plane)
	{
		// Any material will do for a rare find: it's painted in the find's own colours.
		Matter any = paint == null && rare != null ? Matter.METAL : paint;
		send(look(itemId, any).rare(rare), path, seconds, start, plane);
	}

	/**
	 * WHAT: Sends something red-hot.
	 * FUNCTION: As made(), but it glows and cools over coolSeconds from coolStart. A rare one doesn't glow, so you see
	 * its own colours.
	 * WHY: Bars and what you hammer from them.
	 * PRE: As made(). coolSeconds is above 0.
	 * POST: It's on its way, unless the item has no model.
	 * RETURN: Nothing.
	 * THROWS: IllegalArgumentException if a time isn't a real number.
	 */
	void hot(int itemId, PropPath path, double seconds, double start, int plane, double coolStart, double coolSeconds)
	{
		ItemModels.Look look = look(itemId, Matter.METAL).rare(rare);
		send(rare == null ? look.cooling(coolStart, coolSeconds) : look, path, seconds, start, plane);
	}

	/**
	 * WHAT: Sends something you used up.
	 * FUNCTION: Its name says what it's made of. It's never in a rare find's colours.
	 * WHY: Only what comes out of your work is rare, not what went in.
	 * PRE: As made().
	 * POST: It's on its way, unless the item has no model.
	 * RETURN: true if it is
	 * THROWS: Nothing.
	 */
	boolean used(int itemId, String name, PropPath path, double seconds, double start, int plane)
	{
		return send(look(itemId, Stuff.matterByName(name)), path, seconds, start, plane);
	}

	/**
	 * WHAT: Sets one item off.
	 * FUNCTION: Launches it in the group of flying things, and has it go when its path is over.
	 * WHY: Shared by the methods above.
	 * PRE: As made().
	 * POST: It's on its way, unless there's no model.
	 * RETURN: true if it is
	 * THROWS: Nothing.
	 */
	private boolean send(ItemModels.Look look, PropPath path, double seconds, double start, int plane)
	{
		Prop prop = props.launch(look, PropGroup.FLOATING, plane, path, start);
		if (prop == null)
		{
			return false;
		}
		prop.expires = start + seconds;
		return true;
	}
}
