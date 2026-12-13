package com.apocollis.aqtweaks.gamestages;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ProgressionRulesTest {

    @Test
    void compositesParseAllAndAny() {
        List<ProgressionRules.Composite> list = ProgressionRules.parseComposites(new String[] {
                "tf_merge=all(tf_hydra, tf_ur_ghast,tf_glacier)", "hunted=any(a,b)", "bad=some(a)", "=all(x)", "e=all()", null});
        assertEquals(2, list.size());
        Set<String> held = new HashSet<>(Arrays.asList("tf_hydra", "tf_ur_ghast"));
        assertFalse(list.get(0).satisfied(held::contains));
        held.add("tf_glacier");
        assertTrue(list.get(0).satisfied(held::contains));
        assertFalse(list.get(1).satisfied(held::contains));
        held.add("b");
        assertTrue(list.get(1).satisfied(held::contains));
    }

    @Test
    void listsSplitMergeAndSkip() {
        Map<String, List<String>> m = StageMaps.parseLists(new String[] {
                "tf_ur_ghast=tf_knights, tf_hydra", "tf_ur_ghast=tf_hydra,tf_glacier", "x", "y=", null});
        assertEquals(Arrays.asList("tf_knights", "tf_hydra", "tf_glacier"), m.get("tf_ur_ghast"));
        assertEquals(1, m.size());
    }

    @Test
    void rulesBuildAndLookup() {
        ProgressionRules r = new ProgressionRules(new String[] {"twilightforest:naga=tf_naga"}, new String[0], new String[0],
                new String[] {"@end_gateway=ee_end_gateway"}, new String[0], new String[0], new String[] {"tf_lich=tf_naga"},
                new String[] {"twilightforest:progress_naga=tf_naga"}, new String[] {"UNLOCKALCHEMY=awakened"});
        assertEquals(Arrays.asList("tf_naga"), ProgressionRules.get(r.kills, "twilightforest:naga"));
        assertTrue(ProgressionRules.get(r.kills, "twilightforest:lich").isEmpty());
        assertEquals(Arrays.asList("ee_end_gateway"), ProgressionRules.get(r.events, "@end_gateway"));
        assertEquals(Arrays.asList("awakened"), r.research.get("UNLOCKALCHEMY"));
    }

    @Test
    void announcementsKeepEmptyParts() {
        Map<String, String[]> m = StageMaps.parseAnnouncements(new String[] {"hunted=Hunted|Sub|Chat line.", "x=Only title", "y=||only chat|-", "=bad", null});
        assertEquals("Hunted", m.get("hunted")[0]);
        assertEquals("Chat line.", m.get("hunted")[2]);
        assertEquals("", m.get("hunted")[3]);
        assertEquals("Only title", m.get("x")[0]);
        assertEquals("only chat", m.get("y")[2]);
        assertEquals("-", m.get("y")[3]);
        assertEquals(3, m.size());
    }

    @Test
    void bonusesParseNumbersOnly() {
        assertEquals(4.0, StageMaps.parseDoubles(new String[] {"a=4", "b=x", "c=2.5"}).get("a"));
        assertEquals(2, StageMaps.parseDoubles(new String[] {"a=4", "b=x", "c=2.5"}).size());
        assertEquals(Integer.valueOf(6), StageMaps.parseInts(new String[] {"a=6", "b=1.5"}).get("a"));
        assertEquals(1, StageMaps.parseInts(new String[] {"a=6", "b=1.5"}).size());
    }
}
