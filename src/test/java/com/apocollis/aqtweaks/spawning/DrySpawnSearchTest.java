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
}
