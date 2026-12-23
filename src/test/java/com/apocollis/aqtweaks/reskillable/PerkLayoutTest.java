package com.apocollis.aqtweaks.reskillable;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.apocollis.aqtweaks.ArcanaQuestTweaksConfig;
import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Perk layout rules of plan 20261222-2100 on the Java defaults of every Tweaks perk. */
class PerkLayoutTest {

    private static Map<String, ReskillablePerkLayout> layouts() throws Exception {
        Map<String, ReskillablePerkLayout> out = new HashMap<>();
        Object perks = ArcanaQuestTweaksConfig.ReskillableModuleConfig.perks;
        for (Field f : perks.getClass().getFields()) {
            if (f.getType() == ReskillablePerkLayout.class) {
                out.put(f.getName(), (ReskillablePerkLayout) f.get(perks));
            }
        }
        return out;
    }

    @Test
    void noTwoEnabledPerksShareACellInASkillTab() throws Exception {
        Map<String, String> seen = new HashMap<>();
        for (Map.Entry<String, ReskillablePerkLayout> e : layouts().entrySet()) {
            ReskillablePerkLayout l = e.getValue();
            if (!l.enable) continue;
            String key = l.parentSkill + "@" + l.x + "," + l.y;
            String other = seen.put(key, e.getKey());
            assertTrue(other == null, key + " is used by both " + other + " and " + e.getKey());
        }
    }

    @Test
    void everyCellIsInsideTheGridAndTheApexSlotStaysEmpty() throws Exception {
        for (Map.Entry<String, ReskillablePerkLayout> e : layouts().entrySet()) {
            ReskillablePerkLayout l = e.getValue();
            assertTrue(l.x >= 0 && l.x <= 4 && l.y >= 0 && l.y <= 3, e.getKey() + " is outside the 5x4 grid");
            assertFalse(l.x == 3 && l.y == 3, e.getKey() + " sits on (3,3), reserved for the Apex perk");
        }
    }

    @Test
    void classPerksSitAtTheBottomRightCorner() throws Exception {
        Map<String, ReskillablePerkLayout> all = layouts();
        for (String id : new String[] {"studious", "hearthkeeper", "steadyDraw", "fleetfoot", "holdTheLine", "veinRhythm"}) {
            ReskillablePerkLayout l = all.get(id);
            assertTrue(l != null, id + " is missing");
            assertEquals(4, l.x, id);
            assertEquals(3, l.y, id);
        }
    }

    @Test
    void keenEdgeAndTwinBladesAreOnTheAttackTab() throws Exception {
        Map<String, ReskillablePerkLayout> all = layouts();
        assertEquals("reskillable:attack", all.get("keenEdge").parentSkill);
        assertEquals(3, all.get("keenEdge").cost);
        assertEquals("reskillable:attack", all.get("twinBlades").parentSkill);
        assertEquals(4, all.get("twinBlades").cost);
    }
}
