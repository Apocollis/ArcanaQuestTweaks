package com.apocollis.aqtweaks.thaumcraft.praetor;

/** Pure hazard test for the Praetor's emergency blink: what counts as a spot worth teleporting out of. */
final class PraetorHazard {

    /** Ticks between checks, and the wait after a failed search. */
    static final int CHECK_INTERVAL = 5;
    static final int RETRY_TICKS = 10;

    private PraetorHazard() {}

    /**
     * @param fireImmune fire, lava and magma do not hurt it
     * @return true when the Praetor should teleport out of where it stands
     */
    static boolean inHazard(boolean inLava, boolean inFire, boolean onMagmaOrCactus, boolean headInLiquid, boolean fireImmune) {
        if (headInLiquid) {
            return true;
        }
        if (onMagmaOrCactus) {
            return true;
        }
        return !fireImmune && (inLava || inFire);
    }
}
