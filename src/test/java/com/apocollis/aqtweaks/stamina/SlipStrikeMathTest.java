package com.apocollis.aqtweaks.stamina;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SlipStrikeMathTest {

    @Test
    void bonusScalesWithLevelAndIsZeroWithoutTheSkill() {
        assertEquals(0.0D, SlipStrikeMath.bonus(0, 0.25D, 0.10D));
        assertEquals(0.25D, SlipStrikeMath.bonus(1, 0.25D, 0.10D), 1e-9);
        assertEquals(0.45D, SlipStrikeMath.bonus(3, 0.25D, 0.10D), 1e-9);
        assertEquals(0.0D, SlipStrikeMath.bonus(2, 0.0D, 0.0D));
    }

    @Test
    void applyMultipliesOnlyForAPositiveBonus() {
        assertEquals(10.0F, SlipStrikeMath.apply(10.0F, 0.0D));
        assertEquals(12.5F, SlipStrikeMath.apply(10.0F, 0.25D), 1e-4F);
    }

    @Test
    void windowClosesAtTheExpiryTick() {
        long expiry = SlipStrikeMath.expiryTick(100L, 30);
        assertEquals(130L, expiry);
        assertTrue(SlipStrikeMath.open(129L, expiry));
        assertFalse(SlipStrikeMath.open(130L, expiry));
        assertEquals(101L, SlipStrikeMath.expiryTick(100L, 0));
    }

    @Test
    void slipOutMultiplierFallsFromTheBaseToFreeAtTheMaxLevel() {
        assertEquals(1.0D, SlipStrikeMath.slipOutMultiplier(0, 5, 0.5D));
        assertEquals(0.5D, SlipStrikeMath.slipOutMultiplier(1, 5, 0.5D), 1e-9);
        assertEquals(0.25D, SlipStrikeMath.slipOutMultiplier(3, 5, 0.5D), 1e-9);
        assertEquals(0.0D, SlipStrikeMath.slipOutMultiplier(5, 5, 0.5D));
        assertEquals(0.5D, SlipStrikeMath.slipOutMultiplier(1, 1, 0.5D), 1e-9);
    }

    @Test
    void slipOutCostRoundsAndNeverGoesNegative() {
        assertEquals(1, SlipStrikeMath.slipOutCost(2, 0.5D));
        assertEquals(0, SlipStrikeMath.slipOutCost(2, 0.0D));
        assertEquals(2, SlipStrikeMath.slipOutCost(2, 1.0D));
    }
}
