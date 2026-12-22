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

/**
 * WHAT: How a prop moves, from the moment it appears.
 * FUNCTION: at() is asked once a frame, with the seconds since the prop started, and fills in where it is then.
 * WHY: A smooth movement is easier to get right as one rule for every moment than as a list of short flights with a
 * join between each. Toss and SpringOpen are the kit's own; a plugin can add its own with a lambda.
 * PRE: Client thread. Asking about the same moment twice gives the same answer.
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: Nothing.
 */
@FunctionalInterface
public interface PropPath
{
	/**
	 * WHAT: Works out where the prop is.
	 * FUNCTION: Sets the pose's spot, height, facing and size for that moment.
	 * WHY: Props.update() draws whatever it says.
	 * PRE: age is 0 or more. The pose has been reset, so its size is 1.
	 * POST: The pose holds this moment.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void at(double age, PropPose pose);

	/**
	 * WHAT: When the prop has come to rest.
	 * FUNCTION: The number of seconds after it started; 0 unless a path says otherwise.
	 * WHY: Something else landing nearby stirs a resting prop, but mustn't pull at one still in the air.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: seconds, 0 or more
	 * THROWS: Nothing.
	 */
	default double restsAt()
	{
		return 0;
	}
}
