package com.apocollis.aqtweaks.thaumcraft.battlemage;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class FluidRuleTest {
    @Test
    void vanillaWaterIsNeverRefused() {
        assertFalse(FluidRule.harmful(true, true, false));
    }

    @Test
    void otherLiquidMaterialIsRefused() {
        assertTrue(FluidRule.harmful(false, true, false));
    }

    @Test
    void modFluidBlockWithWaterMaterialIsRefused() {
        assertTrue(FluidRule.harmful(false, false, true));
    }

    @Test
    void solidIsNotAFluid() {
        assertFalse(FluidRule.harmful(false, false, false));
    }
}
