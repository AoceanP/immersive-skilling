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
package com.immersiveskilling.kit.props;

import net.runelite.api.Model;

/**
 * WHAT: What a prop wears while it moves along a PropPath.
 * FUNCTION: model() is asked once a frame for the model at that size and time.
 * WHY: Props only knows about movement. The plugin decides how its items look, so each one can keep its own style:
 * cooling metal, painted bark or a slow glow.
 * PRE: Client thread. Models should be kept and handed out again, because this runs every frame.
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: Nothing.
 */
@FunctionalInterface
public interface PropLook
{
	/**
	 * WHAT: The model to show right now.
	 * FUNCTION: Picks one from the size and the time.
	 * WHY: The game can't stretch a model that's already in the world, so each size is a model of its own.
	 * PRE: size is above 0, where 1 is full size. now is on the clock Props.update() was given.
	 * POST: Nothing changes, apart from any cache the look keeps.
	 * RETURN: the model, or null to keep the one it has
	 * THROWS: Nothing.
	 */
	Model model(double size, double now);
}
