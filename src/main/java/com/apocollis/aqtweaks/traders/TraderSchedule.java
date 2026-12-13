package com.apocollis.aqtweaks.traders;

/** Pure rules for the trader scheduler and lifetime (no Minecraft types). */
public final class TraderSchedule {

    public static final long DAY_TICKS = 24000L;

    private TraderSchedule() {}

    /** The game day a world time falls in (0 for the first day). */
    public static long dayIndex(long worldTime) {
        return Math.floorDiv(worldTime, DAY_TICKS);
    }

    /** True when {@code worldTime} is in a later day than {@code lastDay}. */
    public static boolean dayChanged(long lastDay, long worldTime) {
        return dayIndex(worldTime) > lastDay;
    }

    /** The chance after a failed roll: raised by the increment, never above the cap, never below the start. */
    public static int nextChance(int chance, int increment, int start, int cap) {
        int raised = chance + Math.max(0, increment);
        return Math.max(Math.min(start, cap), Math.min(raised, cap));
    }

    /** One roll: {@code roll} is a uniform 0..99; a chance of 100 always succeeds. */
    public static boolean succeeds(int roll, int chance) {
        return roll < chance;
    }

    /** Ticks into a day within which a spawn still counts as a dawn spawn. */
    public static final long DAWN_GRACE = 200L;

    /** True while a home is still cooling down from its last spawn day ({@code lastSpawnDay} < 0 means never). */
    public static boolean onCooldownDays(long today, long lastSpawnDay, long cooldownDays) {
        return lastSpawnDay >= 0L && today - lastSpawnDay < cooldownDays;
    }

    /**
     * The first day on which an entity born at {@code bornTime} leaves: {@code lifetimeDays} full days later for a dawn
     * spawn, one more day for a spawn later in the day (so it always stays at least {@code lifetimeDays} full days).
     */
    public static long expireDay(long bornTime, long lifetimeDays) {
        long offset = Math.floorMod(bornTime, DAY_TICKS);
        return dayIndex(bornTime) + Math.max(1L, lifetimeDays) + (offset <= DAWN_GRACE ? 0L : 1L);
    }

    /** True once {@code today} reaches the stamped expiry day (an unstamped entity, expireDay < 0, never). */
    public static boolean expiredDays(long expireDay, long today) {
        return expireDay >= 0L && today >= expireDay;
    }

    /** True once a point is at least {@code min} blocks from its origin (squared distance given). */
    public static boolean awayEnough(double distSq, double min) {
        return distSq >= min * min;
    }
}
