package com.apocollis.aqtweaks.simpledifficulty;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class WetScalingTest {

    private static double wet(double dry) {
        return WetScaling.wetValue(dry, 11.0, 14.0, -2.0, 2.0, -8.0, 2.0, 18.0, -6.0, 1.0);
    }

    @Test
    void neutralBandIsGentle() {
        assertEquals(-2.0, wet(11.0), 1e-9);
        assertEquals(-2.0, wet(12.5), 1e-9);
        assertEquals(-2.0, wet(14.0), 1e-9);
    }

    @Test
    void hotSideReachesTheFlatValueAtTheThresholdAndAbove() {
        assertEquals(-6.0, wet(18.0), 1e-9);
        assertEquals(-6.0, wet(20.0), 1e-9);
        assertEquals(-6.0, wet(30.0), 1e-9);
        assertEquals(14.0, 20.0 + wet(20.0), 1e-9);
    }

    @Test
    void hotRampIsLinear() {
        assertEquals(-3.0, wet(15.0), 1e-9);
        assertEquals(-4.0, wet(16.0), 1e-9);
        assertEquals(-5.0, wet(17.0), 1e-9);
    }

    @Test
    void coldSideIsQuadraticAndCapsAtTheColdValue() {
        assertEquals(-8.0, wet(2.0), 1e-9);
        assertEquals(-8.0, wet(-4.0), 1e-9);
        double nearNeutral = wet(9.0);
        assertTrue(nearNeutral < -2.0 && nearNeutral > -2.5, "mild just below neutral: " + nearNeutral);
    }

    @Test
    void neutralBiomeInWaterStaysAboveFreezing() {
        assertEquals(9.0, 11.0 + wet(11.0), 1e-9);
    }
}
