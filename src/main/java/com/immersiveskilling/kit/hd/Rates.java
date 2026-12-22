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

import com.immersiveskilling.kit.core.Checks;

/**
 * WHAT: The running counts behind one steady source of particles, such as a campfire or a furnace.
 * FUNCTION: Holds up to MAX_STREAMS fractional counts, one per stream (flames, smoke, embers, ash). due() adds the
 * frame's share of a stream's rate and hands back how many whole particles are due, keeping the rest for later.
 * WHY: A fire making 22 flames a second makes one every 45 ms whatever the frame rate; without the fraction kept,
 * a fast client would make too few and a slow one too many.
 * PRE: Client thread. A plugin keeps one Rates for each source it shows (each fire, each furnace).
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: Not applicable; see due().
 */
public final class Rates
{
	/** The most streams one source can have. */
	public static final int MAX_STREAMS = 4;
	/** The most particles one stream may make in a frame, so a long pause can't flood the screen. */
	public static final int MAX_PER_FRAME = 8;

	/** Each stream's count carried over, below 1. */
	private final double[] carried = new double[MAX_STREAMS];

	/**
	 * WHAT: How many particles of a stream are due this frame.
	 * FUNCTION: Adds dt times perSecond to the stream's count, takes the whole part (at most MAX_PER_FRAME) and keeps
	 * the fraction. A frame time or rate that isn't a real number above 0 adds nothing.
	 * WHY: The steady sources call it once a frame for each of their streams.
	 * PRE: stream is 0 to MAX_STREAMS - 1; dt in seconds; perSecond is particles per second.
	 * POST: The stream's count has moved on.
	 * RETURN: 0 to MAX_PER_FRAME
	 * THROWS: IllegalArgumentException if stream is out of range.
	 */
	public int due(int stream, double dt, double perSecond)
	{
		Checks.inRange(stream, 0, MAX_STREAMS - 1, "stream");
		double add = dt * perSecond;
		if (!(add > 0) || Double.isInfinite(add))
		{
			return 0;
		}
		double total = carried[stream] + add;
		int whole = (int) Math.min(MAX_PER_FRAME, Math.floor(total));
		double left = total - whole;
		// A backlog past MAX_PER_FRAME is dropped, not saved up.
		carried[stream] = left < 1 ? left : 0;
		return whole;
	}

	/**
	 * WHAT: Forgets every stream's carried count.
	 * FUNCTION: Sets them all to 0.
	 * WHY: A fire that goes out and is lit again starts afresh.
	 * PRE: None.
	 * POST: Every count is 0.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	public void clear()
	{
		for (int i = 0; i < MAX_STREAMS; i++)
		{
			carried[i] = 0;
		}
	}
}
