package com.apocollis.aqtweaks.questing;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class StageNamesTest {

    @Test
    void trimsAndLowercases() {
        assertEquals("hunted", StageNames.normalize("  Hunted "));
    }

    @Test
    void nullBecomesEmpty() {
        assertEquals("", StageNames.normalize(null));
    }
}
