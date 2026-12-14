package com.apocollis.aqtweaks.armor;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class ArmorMathTest {

    /** Reference: Universal Tweaks [2] evaluated directly. */
    private static double ut(double damage, double armor, double toughness) {
        return damage * (1 - Math.min(Math.max(armor - damage / (2 + toughness / 4), armor * 0.2), 40) / 50);
    }

    @Test
    void reduceMatchesUniversalTweaksFormula() {
        for (float armor = 0; armor <= 40; armor += 2.5f) {
            for (float tough = 0; tough <= 28; tough += 4) {
                for (float dmg = 1; dmg <= 30; dmg += 1.5f) {
                    assertEquals(ut(dmg, armor, tough), ArmorMath.reduce(dmg, armor, tough), 1e-4,
                        "armor " + armor + " tough " + tough + " dmg " + dmg);
                }
            }
        }
    }

    @Test
    void knownValues() {
        // diamond-like 20 armor / 8 toughness vs a 10.5 hit
        assertEquals(ut(10.5, 20, 8), ArmorMath.reduce(10.5f, 20, 8), 1e-4);
        assertEquals(10f, ArmorMath.reduce(10f, 0, 0), 1e-6);
    }

    @Test
    void degradeScalesByRemainingDurability() {
        assertEquals(10.0, ArmorMath.degrade(10, 100, 100), 1e-9);
        assertEquals(5.0, ArmorMath.degrade(10, 50, 100), 1e-9);
        assertEquals(0.0, ArmorMath.degrade(10, 0, 100), 1e-9);
        assertEquals(10.0, ArmorMath.degrade(10, 1, 0), 1e-9);
    }

    @Test
    void clampKeepsRange() {
        assertEquals(0f, ArmorMath.clamp(-3, 40));
        assertEquals(40f, ArmorMath.clamp(75, 40));
        assertEquals(12f, ArmorMath.clamp(12, 40));
    }

    @Test
    void sharePerPointScalesWithGearArmor() {
        assertEquals(0.0064, ArmorMath.sharePerPoint(8, 0.02), 1e-9);
        assertEquals(0.012, ArmorMath.sharePerPoint(15, 0.02), 1e-9);
        assertEquals(0.0168, ArmorMath.sharePerPoint(21, 0.02), 1e-9);
        assertEquals(0.02, ArmorMath.sharePerPoint(25, 0.02), 1e-9);
    }

    @Test
    void enchantBonusMatchesPlanTable() {
        assertEquals(0.82, ArmorMath.enchantBonus(16, 8, 0.02), 0.01);
        assertEquals(2.69, ArmorMath.enchantBonus(16, 14.5, 0.02), 0.02);
        assertEquals(4.62, ArmorMath.enchantBonus(16, 19, 0.02), 0.02);
        assertEquals(5.64, ArmorMath.enchantBonus(16, 21, 0.02), 0.02);
        assertEquals(7.68, ArmorMath.enchantBonus(16, 24.5, 0.02), 0.02);
        // 24 points at 21 armor is +40%
        assertEquals(21 * 0.4032, ArmorMath.enchantBonus(24, 21, 0.02), 0.01);
        // no cap on points, linear
        assertEquals(2 * ArmorMath.enchantBonus(16, 21, 0.02), ArmorMath.enchantBonus(32, 21, 0.02), 1e-9);
        assertEquals(0.0, ArmorMath.enchantBonus(0, 21, 0.02));
        assertEquals(0.0, ArmorMath.enchantBonus(16, 0, 0.02));
    }

    @Test
    void ironProtectionIsWorseThanBetterGear() {
        double iron = ArmorMath.enchantBonus(16, 15, 0.02);
        double better = ArmorMath.enchantBonus(16, 21, 0.02);
        assertEquals(true, better > iron);
    }

    @Test
    void bypassFactorIsLinearAndGuarded() {
        assertEquals(0.84f, ArmorMath.bypassFactor(16, 0.01), 1e-6);
        assertEquals(1.0f, ArmorMath.bypassFactor(0, 0.01), 1e-6);
        assertEquals(0.1f, ArmorMath.bypassFactor(500, 0.01), 1e-6);
    }
}
