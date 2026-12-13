package com.apocollis.aqtweaks.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import org.junit.jupiter.api.Test;

class IngotTiersTest {

    @Test
    void parsesOreNamesAndRegistryIds() {
        Map<String, Integer> m = IngotTiers.parse(new String[] {"ingotIron=2", " twilightforest:fiery_ingot = 4 "});
        assertEquals(2, m.get("ingotIron"));
        assertEquals(4, m.get("twilightforest:fiery_ingot"));
    }

    @Test
    void clampsTiersAndSkipsBadLines() {
        Map<String, Integer> m = IngotTiers.parse(new String[] {"a=9", "b=-3", "c", "=2", "d=x", null, "e=1"});
        assertEquals(7, m.get("a"));
        assertEquals(0, m.get("b"));
        assertNull(m.get("c"));
        assertNull(m.get("d"));
        assertEquals(1, m.get("e"));
        assertEquals(3, m.size());
    }

    @Test
    void nullEntriesGiveAnEmptyMap() {
        assertTrue(IngotTiers.parse(null).isEmpty());
        assertFalse(IngotTiers.parse(new String[] {"x=1"}).isEmpty());
    }
}
