package com.apocollis.aqtweaks.spawning;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class LayerFilterDimensionsTest {

    @Test
    void defaultListIsOverworldOnly() {
        int[] dims = {0};
        assertTrue(LayerFilterDimensions.contains(0, dims));
        assertFalse(LayerFilterDimensions.contains(-1, dims));
        assertFalse(LayerFilterDimensions.contains(17, dims));
    }

    @Test
    void addedDimensionOptsIn() {
        int[] dims = {0, -1, 17};
        assertTrue(LayerFilterDimensions.contains(-1, dims));
        assertTrue(LayerFilterDimensions.contains(17, dims));
        assertFalse(LayerFilterDimensions.contains(1, dims));
    }

    @Test
    void emptyOrNullListDisablesTheFilter() {
        assertFalse(LayerFilterDimensions.contains(0, new int[0]));
        assertFalse(LayerFilterDimensions.contains(0, null));
    }
}
