package com.apocollis.aqtweaks.armor;

/** Pure damage/armor math for the armor module (no Minecraft types, unit tested). */
public final class ArmorMath {
    private ArmorMath() {}

    /** Universal Tweaks formula [2]: damage*(1-MIN(MAX(armor-damage/(2+toughness/4),armor*0.2),40)/50). Toughness step [3] is the identity. */
    public static float reduce(float damage, float armor, float toughness) {
        double d = damage;
        double eff = Math.min(Math.max(armor - d / (2.0 + toughness / 4.0), armor * 0.2), 40.0);
        return (float) (d * (1.0 - eff / 50.0));
    }

    /** Universal Tweaks formula [5]: base * remaining / MAX(max,1). */
    public static double degrade(double base, int remaining, int max) {
        return base * ((double) remaining / Math.max(max, 1));
    }

    public static float clamp(float value, float cap) {
        return Math.max(0f, Math.min(value, cap));
    }

    /** Share of the gear armor added per enchant point at the given gear armor. */
    public static double sharePerPoint(double gearArmor, double shareAt25) {
        return shareAt25 * gearArmor / 25.0;
    }

    /** Bonus armor from enchant points, scaled to the gear armor. No cap on points. */
    public static double enchantBonus(double points, double gearArmor, double shareAt25) {
        if (points <= 0 || gearArmor <= 0) return 0;
        return points * sharePerPoint(gearArmor, shareAt25) * gearArmor;
    }

    /** Damage multiplier for armor-bypassing hits: 1 - points*perPoint, never below 10%. */
    public static float bypassFactor(float points, double perPoint) {
        double cut = Math.min(Math.max(points, 0) * perPoint, 0.9);
        return (float) (1.0 - cut);
    }

    /** Vanilla enchant step, used only when the module defers to vanilla. */
    public static float vanillaEnchant(float damage, float enchant) {
        float epf = Math.min(Math.max(enchant, 0f), 20f);
        return damage * (1.0f - epf / 25.0f);
    }
}
