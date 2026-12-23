package com.apocollis.aqtweaks.shield;

/** Pure rules of the passive shield (plan 20261222-1730). */
public final class PassiveShieldMath {

    /** Vanilla's armor wear divisor: each worn piece loses {@code max(1, floor(damage / 4))} durability. */
    public static final double VANILLA_DIVISOR = 4.0D;

    private PassiveShieldMath() {}

    /** Damage after the passive reduction; the fraction is clamped to 0..1. */
    public static float reduce(float amount, double reduction) {
        double r = Math.min(1.0D, Math.max(0.0D, reduction));
        return (float) (amount * (1.0D - r));
    }

    /** Factor applied to the incoming amount of vanilla's armor wear so each piece loses damage / divisor. */
    public static float armorWearScale(double divisor) {
        double d = Math.max(VANILLA_DIVISOR, divisor);
        return (float) (VANILLA_DIVISOR / d);
    }

    /** Durability the shield loses: the same per-piece amount armor loses, at least 1. */
    public static int shieldWear(float damage, double divisor) {
        double d = Math.max(VANILLA_DIVISOR, divisor);
        return Math.max(1, (int) Math.floor(damage / d));
    }
}
