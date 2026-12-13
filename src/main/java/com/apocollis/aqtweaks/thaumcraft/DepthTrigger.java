package com.apocollis.aqtweaks.thaumcraft;

/** Pure rule for the deeper-than-deep flag. */
public final class DepthTrigger {

    private DepthTrigger() {}

    /** True in the Overworld at or below {@code deeperMaxY}. */
    public static boolean deeper(int dimension, double y, int deeperMaxY) {
        return dimension == 0 && y <= deeperMaxY;
    }
}
