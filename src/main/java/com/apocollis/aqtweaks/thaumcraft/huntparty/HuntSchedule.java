package com.apocollis.aqtweaks.thaumcraft.huntparty;

import java.util.Random;

/** The pure clock of the Cultist Hunt: a countdown per player that only runs while the player can be hunted. */
public final class HuntSchedule {
    public static final int TICKS_PER_MINUTE = 1200;

    private HuntSchedule() {}

    /** Ticks until the next party: the interval plus or minus up to {@code jitterMinutes}, never under one minute. */
    public static int nextDelayTicks(Random rnd, int intervalMinutes, int jitterMinutes) {
        int interval = Math.max(1, intervalMinutes);
        int jitter = Math.max(0, jitterMinutes);
        int low = Math.max(1, interval - jitter);
        int high = Math.max(low, interval + jitter);
        int minutes = low + rnd.nextInt(high - low + 1);
        return minutes * TICKS_PER_MINUTE;
    }

    /** The countdown after {@code elapsed} ticks: it runs only while {@code counting}, and stops at 0. */
    public static int advance(int remaining, boolean counting, int elapsed) {
        return counting ? Math.max(0, remaining - Math.max(0, elapsed)) : remaining;
    }

    /** True when a party is due. */
    public static boolean due(int remaining) {
        return remaining <= 0;
    }
}
