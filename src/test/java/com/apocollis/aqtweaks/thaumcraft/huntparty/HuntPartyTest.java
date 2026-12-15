package com.apocollis.aqtweaks.thaumcraft.huntparty;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

class HuntPartyTest {
    private static final List<String> HUNTED = List.of("c", "k", "k", "a").stream().map(s -> "t:" + s).toList();
    private static final List<String> EMPOWERED = List.of("t:c", "t:c", "t:k", "t:k", "t:k", "t:a", "t:a");

    @Test
    void nextDelayStaysInsideTheJitterWindow() {
        Random rnd = new Random(7);
        for (int i = 0; i < 500; i++) {
            int ticks = HuntSchedule.nextDelayTicks(rnd, 30, 10);
            assertTrue(ticks >= 20 * HuntSchedule.TICKS_PER_MINUTE && ticks <= 40 * HuntSchedule.TICKS_PER_MINUTE, "" + ticks);
            assertEquals(0, ticks % HuntSchedule.TICKS_PER_MINUTE);
        }
        for (int i = 0; i < 200; i++) {
            assertTrue(HuntSchedule.nextDelayTicks(rnd, 1, 50) >= HuntSchedule.TICKS_PER_MINUTE, "never under one minute");
        }
    }

    @Test
    void theClockOnlyRunsWhileCounting() {
        assertEquals(80, HuntSchedule.advance(100, true, 20));
        assertEquals(100, HuntSchedule.advance(100, false, 20), "paused in a home, asleep or in an excluded dimension");
        assertEquals(0, HuntSchedule.advance(10, true, 20));
        assertTrue(HuntSchedule.due(0));
        assertFalse(HuntSchedule.due(1));
    }

    @Test
    void partyLinesExpandInOrderAndSkipBadOnes() {
        List<String> ids = HuntPicker.expand(new String[] {"a:b=2", "bad", "c:d=x", null, "e:f=1", "g:h=0", "Bad:Id=1"});
        assertEquals(List.of("a:b", "a:b", "e:f"), ids);
        assertTrue(HuntPicker.expand(null).isEmpty());
    }

    @Test
    void huntedPartyIsAlwaysTheHuntedList() {
        Random rnd = new Random(1);
        for (int i = 0; i < 50; i++) {
            assertEquals(HUNTED, HuntPicker.party(rnd, false, HUNTED, EMPOWERED, "t:mage", 1.0));
        }
    }

    @Test
    void empoweredPartyIsTheBigListOrAloneBattlemage() {
        Random rnd = new Random(42);
        int mages = 0;
        int n = 20000;
        for (int i = 0; i < n; i++) {
            List<String> party = HuntPicker.party(rnd, true, HUNTED, EMPOWERED, "t:mage", 0.10);
            if (party.size() == 1) {
                assertEquals(List.of("t:mage"), party, "the battlemage replaces the other 7");
                mages++;
            } else {
                assertEquals(EMPOWERED, party);
            }
        }
        double share = mages / (double) n;
        assertTrue(share > 0.09 && share < 0.11, "about 10%: " + share);
        assertEquals(EMPOWERED, HuntPicker.party(new Random(3), true, HUNTED, EMPOWERED, "t:mage", 0.0));
    }

    @Test
    void distanceAndCap() {
        Random rnd = new Random(5);
        for (int i = 0; i < 200; i++) {
            double d = HuntPicker.distance(rnd, 24, 40);
            assertTrue(d >= 24 && d <= 40);
        }
        assertTrue(HuntPicker.distance(rnd, 40, 24) >= 24);
        assertFalse(HuntPicker.capReached(7, 8), "the empowered party of 7 still fits under the default cap");
        assertTrue(HuntPicker.capReached(8, 8));
    }
}
