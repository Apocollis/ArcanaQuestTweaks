package com.apocollis.aqtweaks.thaumcraft.praetor;

/** Pure hazard test for the Praetor's emergency blink: what counts as a spot worth teleporting out of. */
final class PraetorHazard {

    /** Ticks between checks, and the wait after a failed search. */
    static final int CHECK_INTERVAL = 5;
    static final int RETRY_TICKS = 10;

    private PraetorHazard() {}

    /**
     * @param feetInBadFluid feet in a liquid other than water (Liquid Death, modded fluids; lava only when not fire immune) or in a quicksand-type block
     * @param fireImmune fire, lava and magma do not hurt it
     * @return true when the Praetor should teleport out of where it stands
     */
    static boolean inHazard(boolean inLava, boolean inFire, boolean onMagmaOrCactus, boolean headInLiquid, boolean feetInBadFluid, boolean fireImmune) {
        if (headInLiquid || feetInBadFluid) {
            return true;
        }
        if (onMagmaOrCactus) {
            return true;
        }
        return !fireImmune && (inLava || inFire);
    }
}
