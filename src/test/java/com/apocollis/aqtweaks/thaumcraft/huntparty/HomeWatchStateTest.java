package com.apocollis.aqtweaks.thaumcraft.huntparty;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.apocollis.aqtweaks.thaumcraft.huntparty.HomeWatchState.Phase;
import org.junit.jupiter.api.Test;

class HomeWatchStateTest {

    @Test
    void windowClosesAtDawnWhileWatching() {
        HomeWatchState s = new HomeWatchState();
        assertFalse(s.windowClosed(99999L));
        s.startWatch(24000L, -1L);
        assertFalse(s.windowClosed(23999L));
        assertTrue(s.windowClosed(24000L));
        s.startRaid(5000L);
        assertFalse(s.windowClosed(99999L));
    }

    @Test
    void partyLaunchesWhenSeenAtTheHomeOrAfterTheDelay() {
        HomeWatchState s = new HomeWatchState();
        s.startWatch(24000L, -1L);
        assertFalse(s.shouldLaunch(100L, false)); // not home
        assertTrue(s.shouldLaunch(150L, true)); // first seen home: at once
        HomeWatchState home = new HomeWatchState();
        home.startWatch(24000L, 100L + 400L); // already home: after a delay
        assertFalse(home.shouldLaunch(300L, true));
        assertTrue(home.shouldLaunch(500L, true));
    }

    @Test
    void defendingEndsWithTheCooldownAndNoTaglock() {
        HomeWatchState s = new HomeWatchState();
        s.startWatch(24000L, 0L);
        s.startRaid(9000L);
        s.defended(10L, 14);
        assertEquals(Phase.IDLE, s.phase);
        assertEquals(24L, s.cooldownUntilDay);
        assertFalse(s.queued);
    }

    @Test
    void taglockThenRitualCountsDawnsAndStartsTheCooldownAtTheEnd() {
        HomeWatchState s = new HomeWatchState();
        s.startWatch(24000L, 0L);
        s.taglock(2);
        assertEquals(Phase.TAGLOCK, s.phase);
        assertFalse(s.ritualDue());
        s.onDawn();
        assertFalse(s.ritualDue());
        s.onDawn();
        assertTrue(s.ritualDue());
        s.onDawn(); // never below zero
        assertEquals(0, s.ritualDays);
        s.ritualEnded(20L, 14);
        assertEquals(Phase.IDLE, s.phase);
        assertEquals(34L, s.cooldownUntilDay);
    }

    @Test
    void goingOfflineDuringAnIncidentQueuesItWithoutATaglockOrCooldown() {
        HomeWatchState watch = new HomeWatchState();
        watch.startWatch(24000L, 0L);
        assertTrue(watch.cancelOffline());
        assertEquals(Phase.IDLE, watch.phase);
        assertTrue(watch.queued);
        assertEquals(0L, watch.cooldownUntilDay);

        HomeWatchState raid = new HomeWatchState();
        raid.startWatch(24000L, 0L);
        raid.startRaid(9000L);
        assertTrue(raid.cancelOffline());
        assertTrue(raid.queued);
        // a queued incident that starts again clears the flag
        raid.startWatch(48000L, -1L);
        assertFalse(raid.queued);
    }

    @Test
    void aPendingRitualSurvivesLogoffAndIsOnlyPostponed() {
        HomeWatchState s = new HomeWatchState();
        s.taglock(3);
        assertFalse(s.cancelOffline());
        assertEquals(Phase.TAGLOCK, s.phase);
        assertEquals(3, s.ritualDays);
        assertFalse(s.queued);
    }

    @Test
    void droppingQuietlyKeepsAPendingRitual() {
        HomeWatchState s = new HomeWatchState();
        s.startWatch(24000L, 0L);
        s.queued = true;
        s.dropQuiet();
        assertEquals(Phase.IDLE, s.phase);
        assertFalse(s.queued);
        HomeWatchState t = new HomeWatchState();
        t.taglock(1);
        t.dropQuiet();
        assertEquals(Phase.TAGLOCK, t.phase);
    }
}
