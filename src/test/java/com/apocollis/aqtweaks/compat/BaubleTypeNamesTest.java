package com.apocollis.aqtweaks.compat;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class BaubleTypeNamesTest {

    private static final String[] LEGACY = {"AMULET", "RING", "BELT", "TRINKET", "HEAD", "BODY", "CHARM"};

    @Test
    void legacyNamesMatchInAnyCase() {
        assertTrue(BaubleTypeNames.isLegacy("ring", LEGACY));
        assertTrue(BaubleTypeNames.isLegacy("RING", LEGACY));
        assertTrue(BaubleTypeNames.isLegacy("Charm", LEGACY));
    }

    @Test
    void customSlotTypesAreNotLegacy() {
        for (String n : new String[] {"back", "glove", "pouch", "elytra"}) {
            assertFalse(BaubleTypeNames.isLegacy(n, LEGACY), n);
        }
        assertFalse(BaubleTypeNames.isLegacy(null, LEGACY));
    }
}
