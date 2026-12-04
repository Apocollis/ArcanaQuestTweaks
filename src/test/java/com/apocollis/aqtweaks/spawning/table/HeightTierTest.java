package com.apocollis.aqtweaks.spawning.table;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class HeightTierTest {

    private static Map<String, String> pack() {
        Map<String, String> files = new HashMap<String, String>();
        files.put("disabled_mobs.json", "[\"x:off\"]");
        files.put("mob_tier.json", "{\"rare\": [\"x:rare\"], \"common\": [\"x:cave\"], \"deadly\": [\"x:lich\"]}");
        files.put("mob_biometypes.json", "{\"forest\": [\"x:rare\", \"x:cave\", \"x:off\", \"x:lava\", \"x:lich\"],"
                + " \"nether\": [\"x:hot\"], \"dark\": [\"x:deep\"], \"any\": [\"x:anywhere\"]}");
        files.put("mob_extraspawns.json", "{\"lava\": [\"x:lava\"]}");
        files.put("biome_mappings.json", "{\"forest\": [\"minecraft:forest\", \"biomesoplenty:woodland\"]}");
        files.put("mob_types.json", "{\"watercreature\": []}");
        files.put("mob_overworldspawntype.json", "{\"surface\": [], \"underground\": [\"x:cave\"]}");
        files.put("mob_depthsspawns.json", "{\"x:deep\": {\"weight\": 5}, \"x:other\": {}}");
        return files;
    }

    private static List<SpawnRuleSpec> build(Map<String, String> files) throws IOException {
        return SpawnTableBuilder.build(SpawnTableSources.load(files::get));
    }

    private static List<SpawnRuleSpec> rowsOf(List<SpawnRuleSpec> rules, String mob, int dimension) {
        List<SpawnRuleSpec> out = new ArrayList<SpawnRuleSpec>();
        for (SpawnRuleSpec rule : rules) {
            if (mob.equals(rule.mob) && rule.dimension == dimension) {
                out.add(rule);
            }
        }
        return out;
    }

    @Test
    void withoutTheFileNothingChanges() throws IOException {
        List<SpawnRuleSpec> plain = build(pack());
        assertEquals(1, rowsOf(plain, "x:cave", 0).size());
        assertNull(rowsOf(plain, "x:cave", 0).get(0).minHeight);
    }

    @Test
    void aMobGetsOneRowPerTierAndNoPlainOverworldRow() throws IOException {
        Map<String, String> files = pack();
        files.put("mob_heighttiers.json", "{"
                + "\"t1\": {\"minheight\": 30, \"maxheight\": 55, \"mobs\": [\"x:cave\"]},"
                + "\"t4\": {\"maxheight\": -30, \"override_biome\": true,"
                + " \"mobs\": [{\"mob\": \"x:cave\", \"weight\": 200, \"maxcount\": 1, \"groupcountmin\": 1,"
                + " \"groupcountmax\": 1}]}}");
        List<SpawnRuleSpec> cave = rowsOf(build(files), "x:cave", 0);
        assertEquals(2, cave.size());

        SpawnRuleSpec t1 = cave.get(0);
        assertEquals(Integer.valueOf(30), t1.minHeight);
        assertEquals(Integer.valueOf(55), t1.maxHeight);
        assertFalse(t1.includeSurface);
        assertEquals(List.of("biomesoplenty:woodland", "minecraft:forest"), t1.biomes);
        assertEquals(110, t1.weight); // common 100 plus the underground-only bonus
        assertEquals(16, t1.limit);

        SpawnRuleSpec t4 = cave.get(1);
        assertNull(t4.minHeight);
        assertEquals(Integer.valueOf(-30), t4.maxHeight);
        assertNull(t4.biomes);
        assertEquals(200, t4.weight);
        assertEquals(1, t4.limit);
        assertEquals(1, t4.groupMin);
        assertEquals(1, t4.groupMax);
    }

    @Test
    void theSurfaceTierKeepsItsFlagAndMinHeight() throws IOException {
        Map<String, String> files = pack();
        files.put("mob_heighttiers.json",
                "{\"t0\": {\"minheight\": 56, \"include_surface\": true, \"mobs\": [\"x:rare\"]}}");
        SpawnRuleSpec rare = rowsOf(build(files), "x:rare", 0).get(0);
        assertEquals(Integer.valueOf(56), rare.minHeight);
        assertTrue(rare.includeSurface);
        assertNull(rare.maxHeight);
        assertEquals(20, rare.weight);
        assertEquals(5, rare.limit);
        assertEquals(56, rare.toJson().get("minheight").getAsInt());
    }

    @Test
    void tierBonusesAddToTheTierWeight() throws IOException {
        Map<String, String> files = pack();
        files.put("mob_heighttiers.json", "{\"t2\": {\"maxheight\": 29, \"weightbonus\": 7,"
                + " \"mobs\": [\"x:rare\", {\"mob\": \"x:lich\", \"weightbonus\": 3}]}}");
        List<SpawnRuleSpec> rules = build(files);
        assertEquals(27, rowsOf(rules, "x:rare", 0).get(0).weight);
        assertEquals(17, rowsOf(rules, "x:lich", 0).get(0).weight);
    }

    @Test
    void mobsInTheExtraSpawnListCanStillBeTiered() throws IOException {
        Map<String, String> files = pack();
        assertTrue(rowsOf(build(files), "x:lava", 0).isEmpty());
        files.put("mob_heighttiers.json", "{\"t3\": {\"minheight\": -29, \"maxheight\": -1, \"mobs\": [\"x:lava\"]}}");
        List<SpawnRuleSpec> lava = rowsOf(build(files), "x:lava", 0);
        assertEquals(1, lava.size());
        assertEquals(List.of("biomesoplenty:woodland", "minecraft:forest"), lava.get(0).biomes);
    }

    @Test
    void mobsWithoutAnOverworldBiomeOrInTheAnyListSpawnInEveryBiome() throws IOException {
        Map<String, String> files = pack();
        files.put("mob_heighttiers.json", "{\"t3\": {\"maxheight\": -1, \"mobs\": [\"x:anywhere\", \"x:nowhere\"]}}");
        List<SpawnRuleSpec> rules = build(files);
        assertNull(rowsOf(rules, "x:anywhere", 0).get(0).biomes);
        assertNull(rowsOf(rules, "x:nowhere", 0).get(0).biomes);
    }

    @Test
    void otherDimensionsStayAndDepthsRowsOfTieredMobsAreDropped() throws IOException {
        Map<String, String> files = pack();
        files.put("mob_heighttiers.json", "{\"t4\": {\"maxheight\": -30, \"override_biome\": true,"
                + " \"mobs\": [\"x:hot\", \"x:deep\"]}}");
        List<SpawnRuleSpec> rules = build(files);
        assertEquals(1, rowsOf(rules, "x:hot", -1).size());
        assertEquals(1, rowsOf(rules, "x:hot", 0).size());
        assertEquals(1, rowsOf(rules, "x:deep", 10).size());
        assertEquals(1, rowsOf(rules, "x:deep", 0).size());
        assertEquals(Integer.valueOf(-30), rowsOf(rules, "x:deep", 0).get(0).maxHeight);
        assertEquals(1, rowsOf(rules, "x:other", 0).size());
    }

    @Test
    void disabledMobsInATierAreSkipped() throws IOException {
        Map<String, String> files = pack();
        files.put("mob_heighttiers.json", "{\"t3\": {\"maxheight\": -1, \"mobs\": [\"x:off\"]}}");
        assertTrue(rowsOf(build(files), "x:off", 0).isEmpty());
    }
}
