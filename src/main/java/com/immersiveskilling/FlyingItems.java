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

/** Sends items through the air along the paths in Flights. It's done in one place for all of them. */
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

	/** Sends items through these. */
	FlyingItems(Props props, ItemModels models)
	{
		this.props = Checks.notNull(props, "props");
		this.models = Checks.notNull(models, "models");
	}

	/** Sets the look. */
	void setDetailed(boolean on)
	{
		detailed = on;
	}

	/** Sets the rare find that new items are, until it's cleared again. */
	void setRare(RareTier tier)
	{
		rare = tier;
	}

	/** The look of an item. */
	private ItemModels.Look look(int itemId, Matter paint)
	{
		return models.look(itemId, detailed ? paint : null, sent++);
	}

	/** Sends an item you got or made. */
	void made(int itemId, Matter paint, PropPath path, double seconds, double start, int plane)
	{
		// Any material will do for a rare find: it's painted in the find's own colours.
		Matter any = paint == null && rare != null ? Matter.METAL : paint;
		send(look(itemId, any).rare(rare), path, seconds, start, plane);
	}

	/** Sends something red-hot. */
	void hot(int itemId, PropPath path, double seconds, double start, int plane, double coolStart, double coolSeconds)
	{
		ItemModels.Look look = look(itemId, Matter.METAL).rare(rare);
		send(rare == null ? look.cooling(coolStart, coolSeconds) : look, path, seconds, start, plane);
	}

	/** Sends something you used up. */
	boolean used(int itemId, String name, PropPath path, double seconds, double start, int plane)
	{
		return send(look(itemId, Stuff.matterByName(name)), path, seconds, start, plane);
	}

	/** Sets one item off. */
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
