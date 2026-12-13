package com.apocollis.aqtweaks.gamestages;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import org.junit.jupiter.api.Test;

class StageMapsTest {

    @Test
    void parsesAndTrims() {
        Map<String, String> m = StageMaps.parse(new String[] {"a:b = stage_one ", "c=d"});
        assertEquals("stage_one", m.get("a:b"));
        assertEquals("d", m.get("c"));
    }

    @Test
    void skipsBadLines() {
        Map<String, String> m = StageMaps.parse(new String[] {"x", "=y", "z=", null});
        assertTrue(m.isEmpty());
    }

    @Test
    void dimensionsAreInts() {
        Map<Integer, String> m = StageMaps.parseDimensions(new String[] {"-1=visited_nether", "424=visited_aurorian", "abc=bad"});
        assertEquals("visited_nether", m.get(-1));
        assertEquals("visited_aurorian", m.get(424));
        assertNull(m.get(0));
        assertEquals(2, m.size());
    }

    @Test
    void multiKeepsSeveralKeysPerStageOnce() {
        Map<String, java.util.List<String>> m = StageMaps.parseMulti(new String[] {
                "arcane_infusion=!aq_a", "arcane_infusion=!aq_b", "arcane_infusion=!aq_a", "x", "=y", "z=", null, " other = !k "});
        assertEquals(java.util.Arrays.asList("!aq_a", "!aq_b"), m.get("arcane_infusion"));
        assertEquals(java.util.Collections.singletonList("!k"), m.get("other"));
        assertEquals(2, m.size());
        assertTrue(StageMaps.parseMulti(null).isEmpty());
    }
}
