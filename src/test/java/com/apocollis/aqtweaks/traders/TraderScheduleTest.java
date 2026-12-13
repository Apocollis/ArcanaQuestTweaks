package com.apocollis.aqtweaks.traders;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class TraderScheduleTest {

    @Test
    void dayChangesAtTheDayBoundary() {
        assertEquals(0L, TraderSchedule.dayIndex(0L));
        assertEquals(0L, TraderSchedule.dayIndex(23999L));
        assertEquals(1L, TraderSchedule.dayIndex(24000L));
        assertFalse(TraderSchedule.dayChanged(0L, 23999L));
        assertTrue(TraderSchedule.dayChanged(0L, 24000L));
        assertTrue(TraderSchedule.dayChanged(0L, 5 * 24000L + 3L));
    }

    @Test
    void chanceRisesToTheCapThenGuarantees() {
        int chance = 25;
        int[] seen = new int[5];
        for (int i = 0; i < 5; i++) {
            seen[i] = chance;
            chance = TraderSchedule.nextChance(chance, 25, 25, 100);
        }
        assertEquals(25, seen[0]);
        assertEquals(50, seen[1]);
        assertEquals(75, seen[2]);
        assertEquals(100, seen[3]);
        assertEquals(100, seen[4]);
        for (int roll = 0; roll < 100; roll++) {
            assertTrue(TraderSchedule.succeeds(roll, 100));
        }
        assertFalse(TraderSchedule.succeeds(25, 25));
        assertTrue(TraderSchedule.succeeds(24, 25));
    }

    @Test
    void cooldownCountsDaysFromTheLastSpawn() {
        assertFalse(TraderSchedule.onCooldownDays(5L, -1L, 2L));
        assertTrue(TraderSchedule.onCooldownDays(6L, 5L, 2L));
        assertFalse(TraderSchedule.onCooldownDays(7L, 5L, 2L));
        assertTrue(TraderSchedule.onCooldownDays(0L, 0L, 2L));
    }

    @Test
    void dawnSpawnLeavesAfterTheFullDays() {
        assertEquals(1L, TraderSchedule.expireDay(0L, 1L));
        assertEquals(6L, TraderSchedule.expireDay(5L * 24000L + 2L, 1L));
        assertEquals(7L, TraderSchedule.expireDay(5L * 24000L + 2L, 2L));
    }

    @Test
    void midDaySpawnGetsAFullDayPlusTheRest() {
        assertEquals(7L, TraderSchedule.expireDay(5L * 24000L + 6000L, 1L));
        assertEquals(6L, TraderSchedule.expireDay(5L * 24000L + TraderSchedule.DAWN_GRACE, 1L));
        assertEquals(7L, TraderSchedule.expireDay(5L * 24000L + TraderSchedule.DAWN_GRACE + 1L, 1L));
    }

    @Test
    void expiryNeverHitsAnUnstampedEntity() {
        assertFalse(TraderSchedule.expiredDays(-1L, 999L));
        assertFalse(TraderSchedule.expiredDays(6L, 5L));
        assertTrue(TraderSchedule.expiredDays(6L, 6L));
        assertTrue(TraderSchedule.expiredDays(6L, 9L));
    }

    @Test
    void walkAwayDistance() {
        assertFalse(TraderSchedule.awayEnough(29.9 * 29.9, 30.0));
        assertTrue(TraderSchedule.awayEnough(900.0, 30.0));
    }
}
