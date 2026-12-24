package com.apocollis.aqtweaks.thaumcraft.huntparty;

/**
 * One player's Home Watch incident (plan 20261223-0930), as a plain state machine so the transitions are unit tested.
 * IDLE, then WATCH (presence sensed, window open until dawn), RAID (the party is at the home), TAGLOCK (the cult holds a
 * taglock and a ritual is pending). Times are absolute: {@code windowEnd} and the day numbers use the overworld clock
 * ({@code getWorldTime}), {@code raidEnd}, {@code arriveAt} and {@code graceUntil} the overworld's total world time.
 */
public final class HomeWatchState {

    public enum Phase {
        IDLE, WATCH, RAID, TAGLOCK
    }

    public Phase phase = Phase.IDLE;
    /** An incident was cancelled while the owner was offline: it fires again at the next midnight the owner is online. */
    public boolean queued;
    public long windowEnd;
    public long raidEnd;
    /** Total world time the party may arrive at; -1 until the player is first seen at the home. */
    public long arriveAt = -1L;
    /** The first world day a new incident may roll (the cooldown). */
    public long cooldownUntilDay;
    /** The current roll chance in percent; -1 until first used. */
    public int chance = -1;
    /** Dawns the owner must still be online for before the ritual may land. */
    public int ritualDays;
    /** Total world time before which no incident starts (the grace after the stage); 0 = not set yet. */
    public long graceUntil;

    public void startWatch(long windowEnd, long arriveAt) {
        this.phase = Phase.WATCH;
        this.windowEnd = windowEnd;
        this.arriveAt = arriveAt;
        this.queued = false;
    }

    /** True once the window has closed with the owner online (the cult gets its taglock). */
    public boolean windowClosed(long worldNow) {
        return phase == Phase.WATCH && worldNow >= windowEnd;
    }

    /**
     * Whether the party should be launched now. The first time the player is seen inside the arrive radius with no delay
     * set, the arrival is immediate; a delay set when the presence was sensed (the player was already home) is honoured.
     */
    public boolean shouldLaunch(long totalNow, boolean inRadius) {
        if (phase != Phase.WATCH || !inRadius) return false;
        if (arriveAt < 0L) arriveAt = totalNow;
        return totalNow >= arriveAt;
    }

    public void startRaid(long raidEnd) {
        this.phase = Phase.RAID;
        this.raidEnd = raidEnd;
    }

    /** The home was defended: no taglock, the cooldown starts today. */
    public void defended(long today, int cooldownDays) {
        endIncident(today, cooldownDays);
    }

    /** The cult has its taglock: a ritual is pending after {@code days} dawns. */
    public void taglock(int days) {
        this.phase = Phase.TAGLOCK;
        this.ritualDays = Math.max(0, days);
    }

    /** A dawn passed with the owner online: one day of the ritual delay is spent. */
    public void onDawn() {
        if (phase == Phase.TAGLOCK && ritualDays > 0) ritualDays--;
    }

    public boolean ritualDue() {
        return phase == Phase.TAGLOCK && ritualDays <= 0;
    }

    /** The ritual landed, was absorbed or was cancelled: the incident ends and the cooldown starts. */
    public void ritualEnded(long today, int cooldownDays) {
        endIncident(today, cooldownDays);
    }

    /**
     * The owner went offline (or the game restarted) during the presence or the raid: no taglock, no cooldown, and the
     * incident fires again at the next midnight the owner is online. A pending ritual is not touched. True if it changed.
     */
    public boolean cancelOffline() {
        if (phase != Phase.WATCH && phase != Phase.RAID) return false;
        phase = Phase.IDLE;
        queued = true;
        arriveAt = -1L;
        return true;
    }

    /** The home or the stage is gone: drop the incident quietly (a pending ritual stays, the owner is still marked). */
    public void dropQuiet() {
        if (phase == Phase.WATCH || phase == Phase.RAID) {
            phase = Phase.IDLE;
            arriveAt = -1L;
        }
        queued = false;
    }

    private void endIncident(long today, int cooldownDays) {
        phase = Phase.IDLE;
        queued = false;
        arriveAt = -1L;
        ritualDays = 0;
        cooldownUntilDay = HomeWatchRules.cooldownUntil(today, cooldownDays);
    }
}
