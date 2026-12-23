package com.apocollis.aqtweaks.combat;

/** Pure crit rules (plan 20261222-1900): the roll chance and the multiplier. */
public final class CritMath {

    private CritMath() {}

    /** Base chance plus the Keen Edge bonus (per Attack level), capped; never below 0. */
    public static double chance(double base, boolean keenEdge, int attackLevel, double perLevel, double cap) {
        double c = Math.max(0.0D, base);
        if (keenEdge) c += Math.max(0, attackLevel) * Math.max(0.0D, perLevel);
        return Math.min(Math.max(0.0D, cap), c);
    }

    /** Crit multiplier, never below 1. */
    public static double multiplier(double base, boolean keenEdge, double keenEdgeBonus) {
        double m = base + (keenEdge ? Math.max(0.0D, keenEdgeBonus) : 0.0D);
        return Math.max(1.0D, m);
    }

    /** True when a roll in [0,1) lands under the chance. */
    public static boolean rolls(double chance, double roll) {
        return chance > 0.0D && roll < chance;
    }
}
