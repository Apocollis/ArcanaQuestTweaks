package com.apocollis.aqtweaks.rtg.spawnsite;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

class SpawnSiteSearchTest {

    @Test
    void nearestFullyDrySiteWins() {
        SpawnSiteSearch.Result r = SpawnSiteSearch.find(0, 0, 64, 16, 1000, new SpawnSiteSearch.Probe() {
            public boolean land(int x, int z) { return true; }
            public double wetFraction(int x, int z) { return x >= 32 ? 0.0 : 0.5; }
        });
        assertNotNull(r);
        assertEquals(0.0, r.wet);
        assertEquals(32, r.x);
    }

    @Test
    void driestSiteIsUsedWhenNothingIsDry() {
        SpawnSiteSearch.Result r = SpawnSiteSearch.find(0, 0, 32, 16, 1000, new SpawnSiteSearch.Probe() {
            public boolean land(int x, int z) { return true; }
            public double wetFraction(int x, int z) { return x == 16 && z == 0 ? 0.1 : 0.4; }
        });
        assertNotNull(r);
        assertEquals(0.1, r.wet);
        assertEquals(16, r.x);
    }

    @Test
    void waterBiomesAreSkippedAndNoLandGivesNull() {
        SpawnSiteSearch.Result none = SpawnSiteSearch.find(0, 0, 64, 16, 1000, new SpawnSiteSearch.Probe() {
            public boolean land(int x, int z) { return false; }
            public double wetFraction(int x, int z) { return 0.0; }
        });
        assertNull(none);
    }

    @Test
    void probeCapStopsTheSearch() {
        int[] calls = {0};
        SpawnSiteSearch.find(0, 0, 160, 16, 5, new SpawnSiteSearch.Probe() {
            public boolean land(int x, int z) { return true; }
            public double wetFraction(int x, int z) { calls[0]++; return 0.5; }
        });
        assertEquals(5, calls[0]);
    }
}
