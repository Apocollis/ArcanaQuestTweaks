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

    /** Divisor of the armor wear while the passive shield took the hit: never below vanilla's, so wear never rises. */
    public static double wearDivisor(double divisor) {
        return Math.max(VANILLA_DIVISOR, divisor);
    }

    /** Durability the shield loses: the same per-piece amount armor loses, at least 1. */
    public static int shieldWear(float damage, double divisor) {
        return Math.max(1, (int) Math.floor(damage / wearDivisor(divisor)));
    }
}
