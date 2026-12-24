package com.apocollis.aqtweaks.thaumcraft.huntparty;

import com.apocollis.aqtweaks.traders.TraderSchedule;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Set;

/** Pure rules of Home Watch (plan 20261223-0930): the night clock, the roll, the cooldown and the ritual choices. */
public final class HomeWatchRules {

    public static final long DAY = 24000L;

    /** What one step of the world clock did: nothing, opened a window, or passed midnight and dawn in one jump. */
    public enum Crossing {
        NONE, OPEN, SKIPPED
    }

    private HomeWatchRules() {}

    /** The world day a time falls in (the overworld clock's day index). */
    public static long dayOf(long time) {
        return TraderSchedule.dayIndex(time);
    }

    /** First world time strictly after {@code after} whose time of day is {@code tod}. */
    public static long nextTimeOfDay(long after, int tod) {
        long t = Math.floorMod((long) tod, DAY);
        long base = Math.floorDiv(after, DAY) * DAY + t;
        return base > after ? base : base + DAY;
    }

    /** The first midnight (roll time) in {@code (last, now]}, or -1 when the clock did not pass one. */
    public static long midnightIn(long last, long now, int rollTod) {
        if (now <= last) return -1L;
        long t = nextTimeOfDay(last, rollTod);
        return t <= now ? t : -1L;
    }

    /** The dawn that closes a window opened at {@code midnight}: the first end time of day after it. */
    public static long windowEnd(long midnight, int endTod) {
        return nextTimeOfDay(midnight, endTod);
    }

    /**
     * Classifies a clock step: OPEN when it passed a midnight with the window still open, SKIPPED when the same jump also
     * passed the dawn that would close it (a time skip: the player had no chance to react, so nothing is rolled).
     */
    public static Crossing midnight(long last, long now, int rollTod, int endTod) {
        long t = midnightIn(last, now, rollTod);
        if (t < 0L) return Crossing.NONE;
        return now >= windowEnd(t, endTod) ? Crossing.SKIPPED : Crossing.OPEN;
    }

    /** True when the clock step passed at least one dawn (the end time of day). */
    public static boolean dawnCrossed(long last, long now, int endTod) {
        return now > last && nextTimeOfDay(last, endTod) <= now;
    }

    /** True while a home is still cooling down: the cooldown runs until {@code cooldownUntilDay}. */
    public static boolean cooldownActive(long today, long cooldownUntilDay) {
        return today < cooldownUntilDay;
    }

    /** The first day a new incident may roll when the old one ended on {@code today}. */
    public static long cooldownUntil(long today, int cooldownDays) {
        return today + Math.max(0, cooldownDays);
    }

    /** One roll: {@code roll} is a uniform 0..99; a chance of 100 always succeeds. */
    public static boolean rollSucceeds(int roll, int chance) {
        return TraderSchedule.succeeds(roll, chance);
    }

    /** The chance after a failed night: raised by the increment, never above the cap or below the base. */
    public static int nextChance(int chance, int increment, int base, int cap) {
        return TraderSchedule.nextChance(chance, increment, base, cap);
    }

    /** Whole days to wait after the taglock before the ritual may land: uniform in [min, max], at least 1. */
    public static int ritualDelayDays(Random rnd, int min, int max) {
        int lo = Math.max(1, min);
        int hi = Math.max(lo, max);
        return lo + rnd.nextInt(hi - lo + 1);
    }

    /** True for a hex, false for a voodoo stab; {@code roll} is uniform in [0, 1). */
    public static boolean isHex(double roll, double hexChance) {
        return roll < hexChance;
    }

    /** A curse from the pool that the player does not already carry, or null; {@code roll} is uniform in [0, 1). */
    public static String pickCurse(List<String> pool, Set<String> held, double roll) {
        List<String> open = new ArrayList<>();
        for (String id : pool) {
            if (id == null) continue;
            String key = id.trim().toLowerCase(Locale.ROOT);
            if (!key.isEmpty() && !held.contains(key) && !open.contains(key)) open.add(key);
        }
        if (open.isEmpty()) return null;
        int i = (int) Math.floor(roll * open.size());
        return open.get(Math.max(0, Math.min(open.size() - 1, i)));
    }

    public static int hexDuration(int base, int empoweredDuration, boolean empowered) {
        return Math.max(1, empowered ? empoweredDuration : base);
    }

    public static float stabDamage(double base, double empoweredDamage, boolean empowered) {
        return (float) Math.max(0.0D, empowered ? empoweredDamage : base);
    }

    /** True when the player stands in the home's dimension within {@code radius} blocks of the bed. */
    public static boolean within(boolean sameDimension, double distSq, double radius) {
        return sameDimension && distSq <= radius * radius;
    }

    /** True when a raid is lost: the player left the home area, or the raid ran past its timeout. */
    public static boolean raidLost(boolean sameDimension, double distSq, double leaveRadius, long now, long raidEnd) {
        return !within(sameDimension, distSq, leaveRadius) || now >= raidEnd;
    }
}
