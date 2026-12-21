package com.apocollis.aqtweaks.rtg.spawnsite;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SpawnSiteTest {

    private static SpawnSite site(int radius) {
        return new SpawnSite(100, 200, 70, 12, 12, radius);
    }

    @Test
    void radiusIsClampedSoFootprintCornersStayOnThePlate() {
        assertEquals(0, SpawnSite.effectiveRadius(0, 12, 44, 49));
        assertEquals(24, SpawnSite.effectiveRadius(24, 12, 44, 49));
        // fit 12 * sqrt2 / (sqrt2 - 1) = 40.97; half the short side of the expanded box is 22 + 12 = 34
        assertEquals(34, SpawnSite.effectiveRadius(100, 12, 44, 49));
        assertEquals(10, SpawnSite.effectiveRadius(100, 3, 44, 49));
        assertEquals(0, SpawnSite.effectiveRadius(24, 0, 44, 49));
    }

    @Test
    void everyFootprintCornerIsPlatedAtTheLargestRadius() {
        SpawnSite s = site(100);
        int x1 = 100 + SpawnSite.WIDTH - 1;
        int z1 = 200 + SpawnSite.LENGTH - 1;
        assertTrue(s.plated(100, 200));
        assertTrue(s.plated(x1, 200));
        assertTrue(s.plated(100, z1));
        assertTrue(s.plated(x1, z1));
    }

    @Test
    void roundedCornersCutTheOutsideCornerOfTheSquarePad() {
        SpawnSite round = site(40);
        SpawnSite square = site(0);
        int x = 100 - 12;
        int z = 200 - 12;
        assertTrue(square.plated(x, z));
        assertFalse(round.plated(x, z));
        assertTrue(round.plated(100 + 22, 200 - 12 + 1));
    }

    @Test
    void blendIsOneInsideAndFallsToZeroAtTheFalloff() {
        SpawnSite s = site(24);
        assertEquals(1.0F, s.blend(122, 224), 0.0001F);
        float previous = 1.0F;
        for (int d = 1; d <= 12; d++) {
            float b = s.blend(100 - 12 - d, 200 + 24);
            assertTrue(b <= previous, "monotone at " + d);
            previous = b;
        }
        assertEquals(0.0F, s.blend(100 - 12 - 13, 224), 0.0001F);
        assertEquals(0.0F, s.blend(100 - 12 - 40, 224), 0.0001F);
    }

    @Test
    void reachCoversPadAndFalloffOnly() {
        SpawnSite s = site(24);
        assertEquals(24, s.reach());
        assertTrue(s.reaches(100 >> 4, 200 >> 4));
        assertTrue(s.reaches((100 - 24) >> 4, 200 >> 4));
        assertFalse(s.reaches((100 - 24 - 16) >> 4, 200 >> 4));
        assertFalse(s.reaches(100 >> 4, (200 + 49 + 24 + 16) >> 4));
    }

    @Test
    void spawnCellAndPasteOriginFollowTheGroundLayer() {
        SpawnSite s = site(24);
        assertEquals(66, s.pasteY());
        assertEquals(71, s.spawnY());
        assertEquals(120, s.spawnX());
        assertEquals(224, s.spawnZ());
    }
}
