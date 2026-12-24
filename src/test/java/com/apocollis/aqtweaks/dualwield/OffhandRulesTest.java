package com.apocollis.aqtweaks.dualwield;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.apocollis.aqtweaks.dualwield.OffhandRules.Cat;
import org.junit.jupiter.api.Test;

class OffhandRulesTest {

    @Test
    void lightOffhandNeedsNoPerkButMediumDoes() {
        assertTrue(OffhandRules.pairAllowed(Cat.MEDIUM, Cat.LIGHT, false, true, Cat.MEDIUM));
        assertFalse(OffhandRules.pairAllowed(Cat.MEDIUM, Cat.MEDIUM, false, true, Cat.MEDIUM));
        assertTrue(OffhandRules.pairAllowed(Cat.MEDIUM, Cat.MEDIUM, true, true, Cat.MEDIUM));
        assertTrue(OffhandRules.pairAllowed(Cat.MEDIUM, Cat.MEDIUM, false, false, Cat.MEDIUM));
    }

    @Test
    void heavyIsNeverAllowedAndAHeavyMainHandBlocksDualWield() {
        assertFalse(OffhandRules.pairAllowed(Cat.LIGHT, Cat.HEAVY, true, false, Cat.MEDIUM));
        assertFalse(OffhandRules.pairAllowed(Cat.HEAVY, Cat.LIGHT, true, false, Cat.MEDIUM));
        assertFalse(OffhandRules.pairAllowed(Cat.NONE, Cat.LIGHT, true, false, Cat.MEDIUM));
        assertFalse(OffhandRules.pairAllowed(Cat.LIGHT, Cat.NONE, true, false, Cat.MEDIUM));
    }

    @Test
    void maxMainHandCategoryIsHonoured() {
        assertFalse(OffhandRules.pairAllowed(Cat.MEDIUM, Cat.LIGHT, false, true, Cat.LIGHT));
        assertTrue(OffhandRules.pairAllowed(Cat.LIGHT, Cat.LIGHT, false, true, Cat.LIGHT));
    }

    @Test
    void speedTableMatchesThePlan() {
        OffhandRules.Speed ll = OffhandRules.speed(Cat.LIGHT, Cat.LIGHT, 0.9, 1.0, 1.0, 0.9, 0.8, 0.8);
        assertEquals(1.0, ll.main, 1e-9);
        assertEquals(1.0, ll.off, 1e-9);
        OffhandRules.Speed ml = OffhandRules.speed(Cat.MEDIUM, Cat.LIGHT, 0.9, 1.0, 1.0, 0.9, 0.8, 0.8);
        assertEquals(0.9, ml.main, 1e-9);
        assertEquals(1.0, ml.off, 1e-9);
        OffhandRules.Speed lm = OffhandRules.speed(Cat.LIGHT, Cat.MEDIUM, 0.9, 1.0, 1.0, 0.9, 0.8, 0.8);
        assertEquals(1.0, lm.main, 1e-9);
        assertEquals(0.9, lm.off, 1e-9);
        OffhandRules.Speed mm = OffhandRules.speed(Cat.MEDIUM, Cat.MEDIUM, 0.9, 1.0, 1.0, 0.9, 0.8, 0.8);
        assertEquals(0.8, mm.main, 1e-9);
        assertEquals(0.8, mm.off, 1e-9);
    }

    @Test
    void cooldownRoundsUpAndHonoursTheFloor() {
        assertEquals(8, OffhandRules.cooldownTicks(2.5, 1.0, 4));
        assertEquals(10, OffhandRules.cooldownTicks(2.5, 0.8, 4));
        assertEquals(4, OffhandRules.cooldownTicks(20.0, 1.0, 4));
        assertEquals(200, OffhandRules.cooldownTicks(0.01, 1.0, 4));
    }

    @Test
    void attackSpeedFollowsTheModifierOrder() {
        assertEquals(2.5, OffhandRules.attackSpeed(-1.5, 0.0, 1.0), 1e-9);
        assertEquals(3.0, OffhandRules.attackSpeed(-1.0, 0.0, 1.0), 1e-9);
        assertEquals(4.4, OffhandRules.attackSpeed(0.0, 0.0, 1.1), 1e-9);
    }

    @Test
    void denyReasonNamesTheRefusal() {
        assertEquals(OffhandRules.Deny.NONE, OffhandRules.denyReason(Cat.LIGHT, Cat.LIGHT, false, true, Cat.MEDIUM));
        assertEquals(OffhandRules.Deny.HEAVY_OFFHAND, OffhandRules.denyReason(Cat.LIGHT, Cat.HEAVY, true, false, Cat.MEDIUM));
        assertEquals(OffhandRules.Deny.MAIN_TOO_HEAVY, OffhandRules.denyReason(Cat.HEAVY, Cat.LIGHT, true, false, Cat.MEDIUM));
        assertEquals(OffhandRules.Deny.MAIN_TOO_HEAVY, OffhandRules.denyReason(Cat.MEDIUM, Cat.LIGHT, false, true, Cat.LIGHT));
        assertEquals(OffhandRules.Deny.MEDIUM_NEEDS_PERK, OffhandRules.denyReason(Cat.MEDIUM, Cat.MEDIUM, false, true, Cat.MEDIUM));
        assertEquals(OffhandRules.Deny.NOT_A_PAIR, OffhandRules.denyReason(Cat.NONE, Cat.LIGHT, false, true, Cat.MEDIUM));
        assertEquals(OffhandRules.Deny.NOT_A_PAIR, OffhandRules.denyReason(Cat.LIGHT, Cat.NONE, false, true, Cat.MEDIUM));
        // Both refusals apply: the heavy offhand is named first.
        assertEquals(OffhandRules.Deny.HEAVY_OFFHAND, OffhandRules.denyReason(Cat.HEAVY, Cat.HEAVY, false, true, Cat.MEDIUM));
    }

    @Test
    void pairAllowedAgreesWithDenyReason() {
        for (Cat m : Cat.values()) for (Cat o : Cat.values()) for (Cat max : Cat.values())
            for (boolean twin : new boolean[] {false, true}) for (boolean needs : new boolean[] {false, true}) {
                assertEquals(OffhandRules.denyReason(m, o, twin, needs, max) == OffhandRules.Deny.NONE,
                        OffhandRules.pairAllowed(m, o, twin, needs, max));
            }
    }}
