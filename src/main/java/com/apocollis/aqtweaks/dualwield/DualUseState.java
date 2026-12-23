package com.apocollis.aqtweaks.dualwield;

/** Flags shared by the dual wield classes. */
public final class DualUseState {

    /** True while the server runs an offhand swing (the offhand weapon is in the main slot). Server thread only. */
    public static boolean inOffhandSwing;

    private DualUseState() {}
}
