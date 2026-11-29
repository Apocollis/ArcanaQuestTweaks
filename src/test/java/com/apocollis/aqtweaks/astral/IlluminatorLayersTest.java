package com.apocollis.aqtweaks.astral;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class IlluminatorLayersTest {

    @Test
    void zeroLimitIsStock() {
        assertEquals(1, IlluminatorLayers.bottom(60, 0, -64));
        assertEquals(53, IlluminatorLayers.top(60));
        assertEquals(53, IlluminatorLayers.count(1, 53));
        assertEquals(0, IlluminatorLayers.count(IlluminatorLayers.bottom(7, 0, -64), IlluminatorLayers.top(7)));
    }

    @Test
    void limitReachesBelowZeroButNotPastTheFloor() {
        assertEquals(-40, IlluminatorLayers.bottom(20, 60, -64));
        assertEquals(-64, IlluminatorLayers.bottom(-20, 60, -64));
        assertEquals(-64, IlluminatorLayers.bottom(-50, 60, -64));
    }

    @Test
    void tileBelowZeroHasLayers() {
        int bottom = IlluminatorLayers.bottom(-20, 60, -64);
        assertEquals(-27, IlluminatorLayers.top(-20));
        assertEquals(38, IlluminatorLayers.count(bottom, IlluminatorLayers.top(-20)));
    }

    @Test
    void tileTooCloseToTheFloorHasNone() {
        assertEquals(0, IlluminatorLayers.count(IlluminatorLayers.bottom(-60, 60, -64), IlluminatorLayers.top(-60)));
    }
}
