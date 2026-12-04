package com.apocollis.aqtweaks.thaumcraft.praetor;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PraetorHazardTest {

    @Test
    void safeGroundIsNotAHazard() {
        assertFalse(PraetorHazard.inHazard(false, false, false, false, false, false));
    }

    @Test
    void lavaAndFireAreHazards() {
        assertTrue(PraetorHazard.inHazard(true, false, false, false, false, false));
        assertTrue(PraetorHazard.inHazard(false, true, false, false, false, false));
    }

    @Test
    void headUnderLiquidIsAHazardEvenWhenFireImmune() {
        assertTrue(PraetorHazard.inHazard(false, false, false, true, false, true));
    }

    @Test
    void fireImmuneIgnoresFireAndLava() {
        assertFalse(PraetorHazard.inHazard(true, true, false, false, false, true));
    }

    @Test
    void feetInNonWaterLiquidOrQuicksandIsAHazard() {
        assertTrue(PraetorHazard.inHazard(false, false, false, false, true, false));
        assertTrue(PraetorHazard.inHazard(false, false, false, false, true, true));
    }

    @Test
    void magmaOrCactusIsAHazard() {
        assertTrue(PraetorHazard.inHazard(false, false, true, false, false, false));
    }
}
