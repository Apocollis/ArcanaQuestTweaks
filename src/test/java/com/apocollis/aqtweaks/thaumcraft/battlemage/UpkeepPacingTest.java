package com.apocollis.aqtweaks.thaumcraft.battlemage;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class UpkeepPacingTest {

    private static final int DELAY = 400;
    private static final int GAP = 600;

    @Test
    void theFirstSummonOfAFightIsImmediate() {
        UpkeepPacing p = new UpkeepPacing();
        assertTrue(p.allowed(0, 0, 3, DELAY, GAP));
    }

    @Test
    void noRecastWhileTheMageHasEnoughBats() {
        UpkeepPacing p = new UpkeepPacing();
        p.cast(0);
        assertFalse(p.allowed(5000, 3, 3, DELAY, GAP));
        assertFalse(p.allowed(5000, 5, 3, DELAY, GAP));
    }

    @Test
    void aKillRightAfterACastWaitsForTheDelayAndTheGap() {
        UpkeepPacing p = new UpkeepPacing();
        p.cast(0);
        assertFalse(p.allowed(100, 2, 3, DELAY, GAP), "below the wanted count, timer starts at 100");
        assertFalse(p.allowed(499, 2, 3, DELAY, GAP), "delay not over yet");
        assertFalse(p.allowed(520, 2, 3, DELAY, GAP), "delay over but the 600 tick gap since the cast is not");
        assertTrue(p.allowed(600, 2, 3, DELAY, GAP));
    }

    @Test
    void theDelayCountsFromTheDropNotFromTheLastCast() {
        UpkeepPacing p = new UpkeepPacing();
        p.cast(0);
        assertFalse(p.allowed(2000, 3, 3, DELAY, GAP), "fully stocked for a long time");
        assertFalse(p.allowed(2001, 2, 3, DELAY, GAP), "a bat just died: wait");
        assertFalse(p.allowed(2300, 2, 3, DELAY, GAP));
        assertTrue(p.allowed(2401, 2, 3, DELAY, GAP), "400 ticks after the drop, the gap is long past");
    }

    @Test
    void batsComingBackResetTheTimer() {
        UpkeepPacing p = new UpkeepPacing();
        p.cast(0);
        assertFalse(p.allowed(1000, 2, 3, DELAY, GAP));
        assertFalse(p.allowed(1200, 3, 3, DELAY, GAP), "back to the wanted count");
        assertFalse(p.allowed(1300, 2, 3, DELAY, GAP), "a new drop starts a new wait");
        assertTrue(p.allowed(1700, 2, 3, DELAY, GAP));
    }

    @Test
    void aCastRestartsTheWaitWhenStillShort() {
        UpkeepPacing p = new UpkeepPacing();
        p.cast(0);
        p.cast(1000);
        assertFalse(p.allowed(1100, 1, 2, DELAY, GAP));
        assertFalse(p.allowed(1500, 1, 2, DELAY, GAP), "gap since the cast at 1000 not over");
        assertTrue(p.allowed(1700, 1, 2, DELAY, GAP));
    }

    @Test
    void resetMakesTheNextSummonImmediateAgain() {
        UpkeepPacing p = new UpkeepPacing();
        p.cast(0);
        p.reset();
        assertTrue(p.allowed(10, 0, 3, DELAY, GAP));
    }
}
