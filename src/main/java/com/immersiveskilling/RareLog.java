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
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * WHAT: Your rare moments log: totals per skill, the latest few, and the goals they unlock.
 * FUNCTION: bySkill counts rare moments per skill, byTier how many were of each kind, and recent keeps the newest
 * RECENT_KEPT of them. record() adds one
 * and reports any goals it just unlocked. save() writes everything into one line of text for your account's settings,
 * and load() reads it back, skipping anything damaged.
 * WHY: A rare moment is worth remembering. A small log and a handful of goals give people something to chase
 * and something to talk about.
 * PRE: record() is called on the client thread, but the panel reads from the Swing thread, so every method that touches
 * the counts is synchronized.
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: Nothing.
 */
final class RareLog
{
	/** Logs at debug level only, as the Plugin Hub asks. */
	private static final Logger LOG = LoggerFactory.getLogger(RareLog.class);

	/** Skills that can have a rare moment (Smelting counts as Smithing, Alching as Magic). */
	static final int SKILL_COUNT = 18;
	/** How many of the latest rare moments are kept. */
	static final int RECENT_KEPT = 5;
	/** A saved golden find has a time, a skill and an item. Other kinds have their name after that. */
	private static final int ENTRY_PARTS = 3;
	/** Milliseconds in a minute, for ago(). */
	static final long MINUTE_MILLIS = 60_000L;
	/** Milliseconds in an hour, for ago(). */
	static final long HOUR_MILLIS = 60 * MINUTE_MILLIS;
	/** Milliseconds in a day, for ago(). */
	static final long DAY_MILLIS = 24 * HOUR_MILLIS;
	/** What ago() says for anything under a minute old. */
	static final String JUST_NOW = "just now";

	/**
	 * WHAT: The goals you can unlock with rare moments.
	 * FUNCTION: Each goal has a title, a description, whether it counts skills (bySkills) or total moments, and a
	 * target; progress() compares your counts against it.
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
		GILDED_EVERYTHING("Gilded everything", "A rare moment in every skill", true, SKILL_COUNT);

		private final String title;
		private final String description;
		private final boolean bySkills;
		private final int target;

		/**
		 * WHAT: Sets up one goal.
		 * FUNCTION: It stores the four values each goal is listed with.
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
		 * WHAT: The goal's name.
		 * FUNCTION: It hands back the goal's name, like "Lucky five".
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
		 * WHAT: What the goal asks for.
		 * FUNCTION: It hands back what the goal asks for.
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
		 * WHAT: The number the goal needs.
		 * FUNCTION: It hands back the number to reach.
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
		 * WHAT: How far along this goal is.
		 * FUNCTION: bySkills ? skills : total picks the count this goal cares about, and Math.min(target, ...)
		 * stops it going past the target.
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
	 * WHAT: One rare moment: when, which skill, which item and which kind.
	 * FUNCTION: It just holds them, all final.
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
		final RareTier tier;

		/**
		 * WHAT: Records one rare moment.
		 * FUNCTION: It stores the four values.
		 * WHY: Made by record() and by load().
		 * PRE: time is milliseconds since 1970; skill and item are already cleaned of the save file's separators;
		 * tier isn't null.
		 * POST: The entry exists.
		 * RETURN: Nothing (a constructor).
		 * THROWS: Nothing.
		 */
		Entry(long time, String skill, String item, RareTier tier)
		{
			this.time = time;
			this.skill = skill;
			this.item = item;
			this.tier = tier;
		}
	}

	private final Map<String, Integer> bySkill = new LinkedHashMap<>();
	private final List<Entry> recent = new ArrayList<>();
	/** How many of each kind, except golden ones: those are the rest of the total. */
	private final Map<RareTier, Integer> byTier = new EnumMap<>(RareTier.class);

	/**
	 * WHAT: Records a rare moment and says which goals it unlocked.
	 * FUNCTION: It notes totalBefore and skillsBefore, then bySkill.merge(..., 1, Integer::sum) adds one to that
	 * skill and recent.add(0, ...) puts the moment at the front. The while loop trims recent back to RECENT_KEPT.
	 * Finally, any goal where had is false but the new progress reaches the target goes into unlocked.
	 * WHY: The plugin celebrates each new achievement the moment it happens, so it needs to know exactly which ones
	 * this rare moment tipped over the line.
	 * PRE: skill is the skill's name, such as "Woodcutting"; item may be null; tier is which kind it was; time is
	 * milliseconds since 1970.
	 * POST: The counts and the latest list are updated.
	 * RETURN: the achievements unlocked by this one, usually none
	 * THROWS: NullPointerException if skill or tier is null.
	 */
	synchronized List<Achievement> record(String skill, String item, RareTier tier, long time)
	{
		Checks.notNull(skill, "skill");
		if (Checks.notNull(tier, "tier") != RareTier.GOLDEN)
		{
			byTier.merge(tier, 1, Integer::sum);
		}
		int totalBefore = total();
		int skillsBefore = bySkill.size();
		bySkill.merge(clean(skill), 1, Integer::sum);
		recent.add(0, new Entry(time, clean(skill), clean(item == null ? "" : item), tier));
		while (recent.size() > RECENT_KEPT)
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
	 * WHAT: How many rare moments you've had in total.
	 * FUNCTION: It adds up every count in bySkill.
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
	 * WHAT: How many of one kind you've found.
	 * FUNCTION: Golden ones aren't counted by themselves: they're the total less all the others.
	 * WHY: The panel's tiles. Finds from before there were other kinds are golden this way.
	 * PRE: tier isn't null.
	 * POST: Nothing changes.
	 * RETURN: the count
	 * THROWS: NullPointerException if tier is null.
	 */
	synchronized int count(RareTier tier)
	{
		if (Checks.notNull(tier, "tier") != RareTier.GOLDEN)
		{
			return byTier.getOrDefault(tier, 0);
		}
		int others = 0;
		for (int n : byTier.values())
		{
			others += n;
		}
		return total() - others;
	}

	/**
	 * WHAT: How many different skills have had a rare moment.
	 * FUNCTION: bySkill.size() is how many skills have at least one.
	 * WHY: Used by the skill-count goals, such as "Rare moments in 5 skills".
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the number of skills, 0 to SKILL_COUNT
	 * THROWS: Nothing.
	 */
	synchronized int skills()
	{
		return bySkill.size();
	}

	/**
	 * WHAT: How many rare moments one skill has had.
	 * FUNCTION: bySkill.getOrDefault(skill, 0) gives the count, or 0 if none yet.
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
	 * WHAT: Every skill with at least one rare moment, and how many, most first.
	 * FUNCTION: It copies bySkill's entries into a list, sorts them by count (highest first, ties by name), and puts
	 * them into a new LinkedHashMap so the order sticks.
	 * WHY: The panel shows one label and value row per skill.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: a read-only copy, ordered most first
	 * THROWS: Nothing.
	 */
	synchronized Map<String, Integer> counts()
	{
		List<Map.Entry<String, Integer>> sorted = new ArrayList<>(bySkill.entrySet());
		sorted.sort(Map.Entry.<String, Integer>comparingByValue().reversed().thenComparing(Map.Entry.comparingByKey()));
		Map<String, Integer> out = new LinkedHashMap<>();
		for (Map.Entry<String, Integer> e : sorted)
		{
			out.put(e.getKey(), e.getValue());
		}
		return Collections.unmodifiableMap(out);
	}

	/**
	 * WHAT: How long ago a moment was, in a few plain words.
	 * FUNCTION: Works out now - then, then picks the biggest unit that fits:
	 * - under a minute (or a time in the future): JUST_NOW;
	 * - under an hour: "5m ago"; under a day: "3h ago"; otherwise "2d ago".
	 * WHY: The panel shows when each of your latest golden items happened.
	 * PRE: then and now are milliseconds since 1970.
	 * POST: Nothing changes.
	 * RETURN: the text, such as "3h ago"
	 * THROWS: Nothing.
	 */
	static String ago(long then, long now)
	{
		long gap = now - then;
		if (gap < MINUTE_MILLIS)
		{
			return JUST_NOW;
		}
		if (gap < HOUR_MILLIS)
		{
			return gap / MINUTE_MILLIS + "m ago";
		}
		if (gap < DAY_MILLIS)
		{
			return gap / HOUR_MILLIS + "h ago";
		}
		return gap / DAY_MILLIS + "d ago";
	}

	/**
	 * WHAT: The latest rare moments, newest first.
	 * FUNCTION: It copies recent into a new list and wraps it so nobody can change it.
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
	 * FUNCTION: a.progress(total(), bySkill.size()) >= a.getTarget() checks if the goal is reached.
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
	 * WHAT: Turns the log into one line of text.
	 * FUNCTION: First it writes each skill as "Woodcutting:3", split by commas. Then a semicolon. Then each recent
	 * moment as time|skill|item, split by ^, with its kind after that unless it's golden. When there have been other
	 * kinds, another semicolon and how many of each follow.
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
			if (e.tier != RareTier.GOLDEN)
			{
				s.append('|').append(e.tier.getTitle());
			}
		}
		char before = ';';
		for (Map.Entry<RareTier, Integer> e : byTier.entrySet())
		{
			s.append(before).append(e.getKey().getTitle()).append(':').append(e.getValue());
			before = ',';
		}
		return s.toString();
	}

	/**
	 * WHAT: Reads a log back from its saved line.
	 * FUNCTION: text.split(";", -1) splits counts from moments. Each "skill:count" pair is read with
	 * Integer.parseInt, and each "time|skill|item" moment with Long.parseLong. A bad number throws
	 * NumberFormatException, which is caught so that one entry is just skipped. A moment without a kind is golden,
	 * as they all were before 1.11.0.
	 * WHY: Your log carries over between sessions. Settings files can be edited by hand or cut short, so anything
	 * that can't be read is skipped (and logged at debug level) instead of losing the whole log.
	 * PRE: text may be null, empty or damaged.
	 * POST: Nothing changes.
	 * RETURN: the log; never an error, and an empty log when there's nothing to read
	 * THROWS: Nothing; a damaged count or entry is skipped and logged at debug level with the text that failed.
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
			catch (NumberFormatException e)
			{
				// A damaged count is skipped, and logged so a broken save can be traced.
				LOG.debug("Skipped a damaged rare-moment count: {}", pair, e);
			}
		}
		if (parts.length > 1 && !parts[1].isEmpty())
		{
			for (String entry : parts[1].split("\\^"))
			{
				String[] f = entry.split("\\|", -1);
				if (f.length < ENTRY_PARTS || f.length > ENTRY_PARTS + 1 || log.recent.size() >= RECENT_KEPT)
				{
					continue;
				}
				try
				{
					RareTier tier = f.length > ENTRY_PARTS ? RareTier.named(f[ENTRY_PARTS]) : RareTier.GOLDEN;
					log.recent.add(new Entry(Long.parseLong(f[0]), f[1], f[2], tier == null ? RareTier.GOLDEN : tier));
				}
				catch (NumberFormatException e)
				{
					// A damaged entry is skipped, and logged so a broken save can be traced.
					LOG.debug("Skipped a damaged rare-moment entry: {}", entry, e);
				}
			}
		}
		loadTiers(log, parts.length > 2 ? parts[2] : "");
		return log;
	}

	/**
	 * WHAT: Reads how many of each kind there were.
	 * FUNCTION: Goes through "Silver:3,Molten:1". A part it can't read is skipped, and so is any that would make more
	 * finds than there are in all.
	 * WHY: Logs saved before 1.11.0 have no such part: every find in them was golden.
	 * PRE: log has its counts by skill already.
	 * POST: log has its counts by kind.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private static void loadTiers(RareLog log, String text)
	{
		int left = log.total();
		for (String pair : text.split(","))
		{
			int colon = pair.lastIndexOf(':');
			RareTier tier = colon <= 0 ? null : RareTier.named(pair.substring(0, colon));
			if (tier == null || tier == RareTier.GOLDEN || log.byTier.containsKey(tier))
			{
				continue;
			}
			try
			{
				int n = Integer.parseInt(pair.substring(colon + 1));
				if (n > 0 && n <= left)
				{
					log.byTier.put(tier, n);
					left -= n;
				}
			}
			catch (NumberFormatException e)
			{
				LOG.debug("Skipped a damaged count of a kind: {}", pair, e);
			}
		}
	}

	/**
	 * WHAT: Removes characters that would break the saved line.
	 * FUNCTION: s.replaceAll("[;,:|^]", " ") swaps the save format's special characters for spaces, then trim()
	 * tidies the ends.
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
