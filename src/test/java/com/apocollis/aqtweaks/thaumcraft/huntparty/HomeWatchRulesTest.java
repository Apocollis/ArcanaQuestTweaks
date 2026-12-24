package com.apocollis.aqtweaks.thaumcraft.huntparty;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Random;
import org.junit.jupiter.api.Test;

class HomeWatchRulesTest {

    @Test
    void nextTimeOfDayIsStrictlyAfter() {
        assertEquals(18000L, HomeWatchRules.nextTimeOfDay(0L, 18000));
        assertEquals(18000L + 24000L, HomeWatchRules.nextTimeOfDay(18000L, 18000));
        assertEquals(24000L, HomeWatchRules.nextTimeOfDay(23999L, 0));
        assertEquals(48000L, HomeWatchRules.nextTimeOfDay(24000L, 0));
    }

    @Test
    void midnightOpensAWindowThatEndsAtDawn() {
        // a normal tick across 18000
        assertEquals(HomeWatchRules.Crossing.OPEN, HomeWatchRules.midnight(17999L, 18000L, 18000, 0));
        assertEquals(24000L, HomeWatchRules.windowEnd(18000L, 0));
        assertEquals(HomeWatchRules.Crossing.NONE, HomeWatchRules.midnight(18000L, 18001L, 18000, 0));
        assertEquals(HomeWatchRules.Crossing.NONE, HomeWatchRules.midnight(100L, 100L, 18000, 0));
        // the clock set back is not a crossing
        assertEquals(HomeWatchRules.Crossing.NONE, HomeWatchRules.midnight(20000L, 5000L, 18000, 0));
    }

    @Test
    void aJumpOverMidnightAndDawnRollsNothing() {
        // sleeping through: from before midnight to after dawn in one step
        assertEquals(HomeWatchRules.Crossing.SKIPPED, HomeWatchRules.midnight(17000L, 24500L, 18000, 0));
        // a jump to just before dawn still leaves the window open
        assertEquals(HomeWatchRules.Crossing.OPEN, HomeWatchRules.midnight(17000L, 23000L, 18000, 0));
    }

    @Test
    void dawnIsDetectedOnTheClockValue() {
        assertTrue(HomeWatchRules.dawnCrossed(23999L, 24000L, 0));
        assertTrue(HomeWatchRules.dawnCrossed(10L, 90000L, 0));
        assertFalse(HomeWatchRules.dawnCrossed(24000L, 24001L, 0));
        assertFalse(HomeWatchRules.dawnCrossed(5000L, 5000L, 0));
    }

    @Test
    void cooldownRunsUntilTheStampedDay() {
        long until = HomeWatchRules.cooldownUntil(10L, 14);
        assertEquals(24L, until);
        assertTrue(HomeWatchRules.cooldownActive(23L, until));
        assertFalse(HomeWatchRules.cooldownActive(24L, until));
        assertFalse(HomeWatchRules.cooldownActive(5L, 0L));
    }

    @Test
    void rollAndChance() {
        assertTrue(HomeWatchRules.rollSucceeds(4, 5));
        assertFalse(HomeWatchRules.rollSucceeds(5, 5));
        assertTrue(HomeWatchRules.rollSucceeds(99, 100));
        assertEquals(5, HomeWatchRules.nextChance(5, 0, 5, 100));
        assertEquals(10, HomeWatchRules.nextChance(5, 5, 5, 100));
        assertEquals(100, HomeWatchRules.nextChance(98, 5, 5, 100));
    }

    @Test
    void ritualDelayStaysInRange() {
        Random r = new Random(7);
        for (int i = 0; i < 200; i++) {
            int d = HomeWatchRules.ritualDelayDays(r, 2, 4);
            assertTrue(d >= 2 && d <= 4);
        }
        assertEquals(1, HomeWatchRules.ritualDelayDays(r, 0, 0));
        assertEquals(3, HomeWatchRules.ritualDelayDays(r, 3, 1));
    }

    @Test
    void hexOrStabFollowsTheChance() {
        assertTrue(HomeWatchRules.isHex(0.39D, 0.4D));
        assertFalse(HomeWatchRules.isHex(0.4D, 0.4D));
        assertFalse(HomeWatchRules.isHex(0.0D, 0.0D));
    }

    @Test
    void curseIsPickedFromThePoolMinusHeldOnes() {
        java.util.List<String> pool = Arrays.asList("bewitchment:misfortune", "bewitchment:darkness", " ", null,
                "bewitchment:misfortune");
        assertEquals("bewitchment:misfortune", HomeWatchRules.pickCurse(pool, Collections.emptySet(), 0.0D));
        assertEquals("bewitchment:darkness", HomeWatchRules.pickCurse(pool, Collections.emptySet(), 0.99D));
        assertEquals("bewitchment:darkness",
                HomeWatchRules.pickCurse(pool, new HashSet<>(Arrays.asList("bewitchment:misfortune")), 0.0D));
        assertNull(HomeWatchRules.pickCurse(pool,
                new HashSet<>(Arrays.asList("bewitchment:misfortune", "bewitchment:darkness")), 0.5D));
        assertNull(HomeWatchRules.pickCurse(Collections.emptyList(), Collections.emptySet(), 0.5D));
    }

    @Test
    void empoweredRaisesTheHexAndTheStab() {
        assertEquals(6000, HomeWatchRules.hexDuration(6000, 9000, false));
        assertEquals(9000, HomeWatchRules.hexDuration(6000, 9000, true));
        assertEquals(6.0F, HomeWatchRules.stabDamage(6.0D, 9.0D, false), 1e-6F);
        assertEquals(9.0F, HomeWatchRules.stabDamage(6.0D, 9.0D, true), 1e-6F);
    }

    @Test
    void raidIsLostByLeavingOrByTime() {
        assertFalse(HomeWatchRules.raidLost(true, 50.0D * 50.0D, 80.0D, 100L, 500L));
        assertTrue(HomeWatchRules.raidLost(true, 90.0D * 90.0D, 80.0D, 100L, 500L));
        assertTrue(HomeWatchRules.raidLost(false, 0.0D, 80.0D, 100L, 500L));
        assertTrue(HomeWatchRules.raidLost(true, 1.0D, 80.0D, 500L, 500L));
        assertTrue(HomeWatchRules.within(true, 24.0D * 24.0D, 24.0D));
        assertFalse(HomeWatchRules.within(true, 24.1D * 24.1D, 24.0D));
    }
}
