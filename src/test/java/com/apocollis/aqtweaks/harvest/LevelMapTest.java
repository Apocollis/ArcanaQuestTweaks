package com.apocollis.aqtweaks.harvest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import org.junit.jupiter.api.Test;

class LevelMapTest {

    @Test
    void parsesNamesAndIds() {
        Map<String, Integer> m = LevelMap.parse(new String[] {"KNIGHTMETAL=4", " astralsorcery:itemchargedcrystalaxe = 4 ", "embers:copper=1"});
        assertEquals(4, m.get("KNIGHTMETAL"));
        assertEquals(4, m.get("astralsorcery:itemchargedcrystalaxe"));
        assertEquals(1, m.get("embers:copper"));
    }

    @Test
    void clampsAndSkipsBadLines() {
        Map<String, Integer> m = LevelMap.parse(new String[] {"a=99", "b=-3", "c", "=2", "d=x", null});
        assertEquals(10, m.get("a"));
        assertEquals(0, m.get("b"));
        assertNull(m.get("c"));
        assertEquals(2, m.size());
    }

    @Test
    void nullGivesEmpty() {
        assertTrue(LevelMap.parse(null).isEmpty());
    }
}
