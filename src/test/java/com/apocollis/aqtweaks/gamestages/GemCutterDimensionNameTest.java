package com.apocollis.aqtweaks.gamestages;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class GemCutterDimensionNameTest {

    @Test
    void knownStagesReadNaturally() {
        assertEquals("the Nether", GemCutterStageGate.dimensionName("visited_nether"));
        assertEquals("Atum", GemCutterStageGate.dimensionName("visited_atum"));
        assertEquals("the Twilight Forest", GemCutterStageGate.dimensionName("visited_twilight_forest"));
    }

    @Test
    void unknownStagesAreTitleCased() {
        assertEquals("Some Place", GemCutterStageGate.dimensionName("visited_some_place"));
    }
}
