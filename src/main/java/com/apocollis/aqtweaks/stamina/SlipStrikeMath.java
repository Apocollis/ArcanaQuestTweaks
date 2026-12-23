package com.apocollis.aqtweaks.stamina;

/** Pure rules of Slip Strike (the DSS Dodge skill as an Elenai dodge upgrade). */
public final class SlipStrikeMath {

    private SlipStrikeMath() {}

    /** Extra damage fraction at a Dodge level: {@code base + perLevel x (level - 1)}; 0 below level 1. */
    public static double bonus(int level, double base, double perLevel) {
        if (level < 1) return 0.0D;
        return Math.max(0.0D, base + perLevel * (level - 1));
    }

    /** Damage after the bonus. */
    public static float apply(float amount, double bonus) {
        return bonus <= 0.0D ? amount : (float) (amount * (1.0D + bonus));
    }

    /** First tick the window is closed: the dodge tick plus the window length. */
    public static long expiryTick(long now, int windowTicks) {
        return now + Math.max(1, windowTicks);
    }

    /** True while the window is open (the hit lands before the expiry tick). */
    public static boolean open(long now, long expiry) {
        return now < expiry;
    }

    /**
     * Share of the normal dodge cost the slip-out dodge pays: {@code base} at level 1, falling evenly to 0 at the
     * maximum level; 1 below level 1 (no skill). A skill with a maximum of 1 pays {@code base} at that level.
     */
    public static double slipOutMultiplier(int level, int maxLevel, double base) {
        if (level < 1) return 1.0D;
        double b = Math.max(0.0D, Math.min(1.0D, base));
        if (maxLevel <= 1) return b;
        if (level >= maxLevel) return 0.0D;
        return b * (maxLevel - level) / (maxLevel - 1);
    }

    /** Feather cost after the slip-out multiplier, rounded to a whole number. */
    public static int slipOutCost(int cost, double multiplier) {
        return Math.max(0, (int) Math.round(cost * Math.max(0.0D, multiplier)));
    }
}
