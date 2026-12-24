package com.apocollis.aqtweaks.shield;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class PassiveShieldMathTest {

    @Test
    void reductionIsClamped() {
        assertEquals(8.0F, PassiveShieldMath.reduce(10.0F, 0.20D), 1e-4F);
        assertEquals(10.0F, PassiveShieldMath.reduce(10.0F, -1.0D), 1e-4F);
        assertEquals(0.0F, PassiveShieldMath.reduce(10.0F, 5.0D), 1e-4F);
    }

    @Test
    void wearDivisorNeverDropsBelowVanillas() {
        assertEquals(5.0D, PassiveShieldMath.wearDivisor(5.0D), 1e-9D);
        assertEquals(4.0D, PassiveShieldMath.wearDivisor(4.0D), 1e-9D);
        assertEquals(4.0D, PassiveShieldMath.wearDivisor(2.0D), 1e-9D);
    }

    @Test
    void shieldWearIsAtLeastOneAndFollowsTheDivisor() {
        assertEquals(1, PassiveShieldMath.shieldWear(2.0F, 5.0D));
        assertEquals(2, PassiveShieldMath.shieldWear(12.0F, 5.0D));
        assertEquals(3, PassiveShieldMath.shieldWear(12.0F, 4.0D));
    }
}
