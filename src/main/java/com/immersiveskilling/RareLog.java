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

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * WHAT: The rare moments log. It counts how many rare moments you've had and in which skills, keeps the latest few,
 * and works out which achievements they unlock. It saves itself per account as one short line of text.
 * WHY: A 1 in 512 golden moment is worth remembering. A small log and a handful of goals give people something to
 * chase and something to talk about.
 * PRE: record() is called on the client thread, but the panel reads from the Swing thread, so every method that
 * touches the counts is synchronized.
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: Nothing.
 */
final class RareLog
{
	/** Skills that can have a rare moment (Smelting counts as Smithing, Alching as Magic). */
	static final int SKILLS = 18;
	/** How many of the latest rare moments are kept. */
	static final int RECENT = 5;

	/**
	 * WHAT: The goals you can unlock, in the order the panel shows them. Some count rare moments in total (First
	 * gleam, Lucky five, Golden touch, Midas); others count how many different skills have had one (All-rounder,
	 * Gilded hands, Gilded everything).
	 * WHY: A ladder of small and big goals keeps rare moments fun long after the first one.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	enum Achievement
	{
		FIRST_GLEAM("First gleam", "Your first rare moment", false, 1),
		LUCKY_FIVE("Lucky five", "5 rare moments", false, 5),
		ALL_ROUNDER("All-rounder", "Rare moments in 5 skills", true, 5),
		GOLDEN_TOUCH("Golden touch", "25 rare moments", false, 25),
		GILDED_HANDS("Gilded hands", "Rare moments in 10 skills", true, 10),
		MIDAS("Midas", "100 rare moments", false, 100),
		GILDED_EVERYTHING("Gilded everything", "A rare moment in every skill", true, SKILLS);

		private final String title;
		private final String description;
		private final boolean bySkills;
		private final int target;

		/**
		 * WHAT: Sets up one goal: its name, what it asks for, whether it counts skills or total moments, and its
		 * target.
		 * WHY: Each constant above passes its own values here.
		 * PRE: target is 1 or more.
		 * POST: The goal is ready to use.
		 * RETURN: Nothing (a constructor).
		 * THROWS: Nothing.
		 */
		Achievement(String title, String description, boolean bySkills, int target)
		{
			this.title = title;
			this.description = description;
			this.bySkills = bySkills;
			this.target = target;
		}

		/**
		 * WHAT: The goal's short name, such as "Lucky five".
		 * WHY: Shown in the panel and in the pop when you unlock it.
		 * PRE: None.
		 * POST: Nothing changes.
		 * RETURN: the title
		 * THROWS: Nothing.
		 */
		String getTitle()
		{
			return title;
		}

		/**
		 * WHAT: What the goal asks for, such as "5 rare moments".
		 * WHY: Shown under the title in the panel so you know what to aim for.
		 * PRE: None.
		 * POST: Nothing changes.
		 * RETURN: the description
		 * THROWS: Nothing.
		 */
		String getDescription()
		{
			return description;
		}

		/**
		 * WHAT: The number the goal needs: rare moments in total, or different skills, depending on the goal.
		 * WHY: Compared with progress() to decide whether the goal is reached.
		 * PRE: None.
		 * POST: Nothing changes.
		 * RETURN: the target, 1 or more
		 * THROWS: Nothing.
		 */
		int getTarget()
		{
			return target;
		}

		/**
		 * WHAT: How far along this goal is: the total or the skill count (whichever this goal measures), never more
		 * than the target.
		 * WHY: The panel shows "3 / 5" for goals you haven't reached yet.
		 * PRE: total and skills are the log's current counts.
		 * POST: Nothing changes.
		 * RETURN: the progress, capped at the target
		 * THROWS: Nothing.
		 */
		int progress(int total, int skills)
		{
			return Math.min(target, bySkills ? skills : total);
		}
	}

	/**
	 * WHAT: One rare moment: when it happened, in which skill, and which item turned gold.
	 * WHY: The panel lists the latest few, such as "Woodcutting: Yew logs".
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	static final class Entry
	{
		final long time;
		final String skill;
		final String item;

		/**
		 * WHAT: Records one rare moment.
		 * WHY: Made by record() and by load().
		 * PRE: time is milliseconds since 1970; skill and item are already cleaned of the save file's separators.
		 * POST: The entry exists.
		 * RETURN: Nothing (a constructor).
		 * THROWS: Nothing.
		 */
		Entry(long time, String skill, String item)
		{
			this.time = time;
			this.skill = skill;
			this.item = item;
		}
	}

	private final Map<String, Integer> bySkill = new LinkedHashMap<>();
	private final List<Entry> recent = new ArrayList<>();

	/**
	 * WHAT: Records a new rare moment and tells you which achievements it just unlocked.
	 *   1. Note the totals before this moment.
	 *   2. Add one to that skill's count, and put the moment at the front of the latest list, keeping only the
	 *      newest few.
	 *   3. Go through every goal: if it wasn't reached before but is now, it was just unlocked.
	 * WHY: The plugin celebrates each new achievement the moment it happens, so it needs to know exactly which ones
	 * this rare moment tipped over the line.
	 * PRE: skill is the skill's name, such as "Woodcutting"; item may be null; time is milliseconds since 1970.
	 * POST: The counts and the latest list are updated.
	 * RETURN: the achievements unlocked by this one, usually none
	 * THROWS: Nothing.
	 */
	synchronized List<Achievement> record(String skill, String item, long time)
	{
		int totalBefore = total();
		int skillsBefore = bySkill.size();
		bySkill.merge(clean(skill), 1, Integer::sum);
		recent.add(0, new Entry(time, clean(skill), clean(item == null ? "" : item)));
		while (recent.size() > RECENT)
		{
			recent.remove(recent.size() - 1);
		}
		List<Achievement> unlocked = new ArrayList<>();
		for (Achievement a : Achievement.values())
		{
			boolean had = a.progress(totalBefore, skillsBefore) >= a.getTarget();
			if (!had && a.progress(total(), bySkill.size()) >= a.getTarget())
			{
				unlocked.add(a);
			}
		}
		return unlocked;
	}

	/**
	 * WHAT: How many rare moments you've had in all, across every skill.
	 * WHY: Shown in the panel ("12 found") and used by the total-count goals.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the total, 0 or more
	 * THROWS: Nothing.
	 */
	synchronized int total()
	{
		int n = 0;
		for (int c : bySkill.values())
		{
			n += c;
		}
		return n;
	}

	/**
	 * WHAT: How many different skills have had at least one rare moment.
	 * WHY: Used by the skill-count goals, such as "Rare moments in 5 skills".
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the number of skills, 0 to SKILLS
	 * THROWS: Nothing.
	 */
	synchronized int skills()
	{
		return bySkill.size();
	}

	/**
	 * WHAT: How many rare moments one skill has had.
	 * WHY: The panel and tests can show a single skill's count.
	 * PRE: skill is the skill's name, as recorded.
	 * POST: Nothing changes.
	 * RETURN: the count, 0 if that skill has had none
	 * THROWS: Nothing.
	 */
	synchronized int count(String skill)
	{
		return bySkill.getOrDefault(skill, 0);
	}

	/**
	 * WHAT: The latest rare moments, newest first.
	 * WHY: The panel lists them under the goals.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: a read-only copy, so the panel can read it without holding the lock
	 * THROWS: Nothing.
	 */
	synchronized List<Entry> recent()
	{
		return Collections.unmodifiableList(new ArrayList<>(recent));
	}

	/**
	 * WHAT: Whether a goal has been reached.
	 * WHY: The panel ticks off reached goals and shows progress on the rest.
	 * PRE: a is not null.
	 * POST: Nothing changes.
	 * RETURN: true if its progress has reached its target
	 * THROWS: Nothing.
	 */
	synchronized boolean has(Achievement a)
	{
		return a.progress(total(), bySkill.size()) >= a.getTarget();
	}

	/**
	 * WHAT: Turns the log into one line of text for the account's settings: the per-skill counts, a semicolon, then
	 * the latest moments separated by ^, each written as time|skill|item.
	 * WHY: Small and readable, with no files and nothing sent anywhere. RuneLite keeps it with your other settings
	 * for that account.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the text, such as "Woodcutting:3,Fishing:1;1730000000000|Woodcutting|Yew logs"
	 * THROWS: Nothing.
	 */
	synchronized String save()
	{
		StringBuilder s = new StringBuilder();
		for (Map.Entry<String, Integer> e : bySkill.entrySet())
		{
			if (s.length() > 0)
			{
				s.append(',');
			}
			s.append(e.getKey()).append(':').append(e.getValue());
		}
		s.append(';');
		for (int i = 0; i < recent.size(); i++)
		{
			Entry e = recent.get(i);
			if (i > 0)
			{
				s.append('^');
			}
			s.append(e.time).append('|').append(e.skill).append('|').append(e.item);
		}
		return s.toString();
	}

	/**
	 * WHAT: Reads a log written by save() back into a RareLog.
	 *   1. Split the text at the semicolon into counts and latest moments.
	 *   2. Read each "skill:count" pair, skipping any that are damaged or zero.
	 *   3. Read each "time|skill|item" moment, skipping damaged ones and stopping at the newest few.
	 * WHY: Your log carries over between sessions. Settings files can be edited by hand or cut short, so anything
	 * that can't be read is skipped quietly instead of losing the whole log.
	 * PRE: text may be null, empty or damaged.
	 * POST: Nothing changes.
	 * RETURN: the log; never an error, and an empty log when there's nothing to read
	 * THROWS: Nothing.
	 */
	static RareLog load(String text)
	{
		RareLog log = new RareLog();
		if (text == null || text.isEmpty())
		{
			return log;
		}
		String[] parts = text.split(";", -1);
		for (String pair : parts[0].split(","))
		{
			int colon = pair.lastIndexOf(':');
			if (colon <= 0)
			{
				continue;
			}
			try
			{
				int n = Integer.parseInt(pair.substring(colon + 1));
				if (n > 0)
				{
					log.bySkill.put(pair.substring(0, colon), n);
				}
			}
			catch (NumberFormatException ignored)
			{
				// A damaged count is skipped.
			}
		}
		if (parts.length > 1 && !parts[1].isEmpty())
		{
			for (String e : parts[1].split("\\^"))
			{
				String[] f = e.split("\\|", -1);
				if (f.length != 3 || log.recent.size() >= RECENT)
				{
					continue;
				}
				try
				{
					log.recent.add(new Entry(Long.parseLong(f[0]), f[1], f[2]));
				}
				catch (NumberFormatException ignored)
				{
					// A damaged entry is skipped.
				}
			}
		}
		return log;
	}

	/**
	 * WHAT: Replaces the save format's separator characters (; , : | ^) with spaces and trims the result.
	 * WHY: An item name containing one of those characters would break the saved line, so they are taken out before
	 * anything is recorded.
	 * PRE: s is not null.
	 * POST: Nothing changes.
	 * RETURN: the cleaned text
	 * THROWS: Nothing.
	 */
	private static String clean(String s)
	{
		return s.replaceAll("[;,:|^]", " ").trim();
	}
}
