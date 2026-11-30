package com.apocollis.aqtweaks.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import org.junit.jupiter.api.Test;

class ChunkResendFiltersTest {

    @Test
    void neverAFullChunkAndCoversEverySection() {
        int all = 0;
        for (int filter : ChunkResendFilters.lightResend()) {
            assertNotEquals(65535, filter);
            all |= filter;
        }
        assertEquals(65535, all);
    }
}
