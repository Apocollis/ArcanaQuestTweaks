package com.apocollis.aqtweaks.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class CritMathTest {

    @Test
    void keenEdgeAddsPerAttackLevelAndTheCapHolds() {
        assertEquals(0.10D, CritMath.chance(0.10D, false, 32, 0.0025D, 0.6D), 1e-9);
        assertEquals(0.13D, CritMath.chance(0.10D, true, 12, 0.0025D, 0.6D), 1e-9);
        assertEquals(0.18D, CritMath.chance(0.10D, true, 32, 0.0025D, 0.6D), 1e-9);
        assertEquals(0.6D, CritMath.chance(0.55D, true, 32, 0.0025D, 0.6D), 1e-9);
    }

    @Test
    void multiplierNeverDropsBelowOneAndKeenEdgeAdds() {
        assertEquals(1.0D, CritMath.multiplier(0.2D, false, 0.0D), 1e-9);
        assertEquals(2.5D, CritMath.multiplier(2.0D, true, 0.5D), 1e-9);
        assertEquals(2.0D, CritMath.multiplier(2.0D, false, 0.5D), 1e-9);
    }

    @Test
    void rollsOnlyUnderTheChance() {
        assertTrue(CritMath.rolls(0.15D, 0.14D));
        assertFalse(CritMath.rolls(0.15D, 0.15D));
        assertFalse(CritMath.rolls(0.0D, 0.0D));
    }
}
