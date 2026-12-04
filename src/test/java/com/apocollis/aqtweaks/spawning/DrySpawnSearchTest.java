package com.apocollis.aqtweaks.spawning;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

class DrySpawnSearchTest {

    @Test
    void dryStartReturnsItself() {
        assertArrayEquals(new int[] {5, 70, 5}, DrySpawnSearch.nearest(5, 5, 10, (x, z) -> 70));
    }

    @Test
    void findsNearestDryColumn() {
        // water everywhere except x >= 8
        int[] spot = DrySpawnSearch.nearest(0, 0, 20, (x, z) -> x >= 8 ? 64 : DrySpawnSearch.NO_SPOT);
        assertArrayEquals(new int[] {8, 64, 0}, spot);
    }

    @Test
    void ringChoosesClosestEuclidean() {
        // ring 3: (3,3) is farther than (3,0)
        int[] spot = DrySpawnSearch.nearest(0, 0, 5, (x, z) -> Math.max(Math.abs(x), Math.abs(z)) == 3 ? 65 : DrySpawnSearch.NO_SPOT);
        assertArrayEquals(new int[] {-3, 65, 0}, spot);
    }

    @Test
    void nothingWithinRadiusReturnsNull() {
        assertNull(DrySpawnSearch.nearest(0, 0, 4, (x, z) -> Math.abs(x) > 4 ? 64 : DrySpawnSearch.NO_SPOT));
    }

    @Test
    void zeroRadiusDisablesSearch() {
        assertNull(DrySpawnSearch.nearest(0, 0, -1, (x, z) -> 64));
    }

    @org.junit.jupiter.api.Test
    void gridByDistanceIsNearestFirstAndBounded() {
        int[][] g = DrySpawnSearch.gridByDistance(100, -50, 64, 16);
        org.junit.jupiter.api.Assertions.assertEquals(81, g.length);
        org.junit.jupiter.api.Assertions.assertArrayEquals(new int[] {100, -50}, g[0]);
        long prev = -1;
        for (int[] p : g) {
            long d = (long) (p[0] - 100) * (p[0] - 100) + (long) (p[1] + 50) * (p[1] + 50);
            org.junit.jupiter.api.Assertions.assertTrue(d >= prev);
            org.junit.jupiter.api.Assertions.assertTrue(Math.abs(p[0] - 100) <= 64 && Math.abs(p[1] + 50) <= 64);
            prev = d;
        }
        org.junit.jupiter.api.Assertions.assertEquals(0, DrySpawnSearch.gridByDistance(0, 0, 0, 16).length);
    }
}
