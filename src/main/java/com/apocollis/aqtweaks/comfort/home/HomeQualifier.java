package com.apocollis.aqtweaks.comfort.home;

/**
 * Pure rule for when a claimed bed counts as a home: the build is sheltered (the fill closed), or it holds enough
 * comfort pieces, or both, depending on {@code home_qualify_mode}. The bed itself never counts as a piece.
 */
public final class HomeQualifier {

    public static final String EITHER = "either";
    public static final String BOTH = "both";

    private HomeQualifier() {
    }

    public static boolean isBoth(String mode) {
        return BOTH.equalsIgnoreCase(mode);
    }

    /** True when the piece count is needed to decide (so the caller only scans when it has to). */
    public static boolean needsPieces(String mode, boolean sheltered) {
        if (isBoth(mode)) {
            return sheltered; // an open build fails "both" whatever it holds
        }
        return !sheltered; // "either": a sheltered build already qualifies
    }

    /** {@code pieces} is only read when {@link #needsPieces} says so. */
    public static boolean qualifies(String mode, boolean sheltered, int pieces, int minPieces) {
        boolean furnished = pieces >= minPieces;
        return isBoth(mode) ? sheltered && furnished : sheltered || furnished;
    }
}
