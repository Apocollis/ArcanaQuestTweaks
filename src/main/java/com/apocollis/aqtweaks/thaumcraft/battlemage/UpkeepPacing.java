package com.apocollis.aqtweaks.thaumcraft.battlemage;

/**
 * Pacing of the Spell Bat upkeep, so killing a bat does not bring the next one back at once (plan
 * 20261219-1830). Pure: the caller passes the clock ({@code ticksExisted}).
 *
 * <p>Rules: the first summon of a fight is immediate. After that the mage waits {@code recastDelay} ticks from
 * the moment its bat count fell below what it wants, and never casts twice within {@code minGap} ticks. Bats
 * coming back up to the wanted count clears the "fell below" moment.
 */
public final class UpkeepPacing {

    private static final long NONE = Long.MIN_VALUE;

    private long belowSince = NONE;
    private long lastCast = NONE;

    /**
     * @return true when the mage may cast its summon focus now (the caller still checks the focus cooldown)
     */
    public boolean allowed(long now, int active, int desired, int recastDelay, int minGap) {
        if (!SummonUpkeep.needed(active, desired)) {
            belowSince = NONE;
            return false;
        }
        if (lastCast == NONE) {
            return true;
        }
        if (belowSince == NONE) {
            belowSince = now;
        }
        return now - belowSince >= Math.max(0, recastDelay) && now - lastCast >= Math.max(0, minGap);
    }

    /** Records an upkeep cast; the "fell below" moment restarts if the mage is still short of bats. */
    public void cast(long now) {
        lastCast = now;
        belowSince = NONE;
    }

    /** A fresh fight (the reset rule): the next summon is immediate again. */
    public void reset() {
        lastCast = NONE;
        belowSince = NONE;
    }
}
