package com.apocollis.aqtweaks.thaumcraft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class BiomeGroupsTest {

    private static Set<String> types(String... names) {
        return new HashSet<>(Arrays.asList(names));
    }

    @Test
    void desertNeedsHotDrySandy() {
        assertTrue(BiomeGroups.desert(types("HOT", "DRY", "SANDY"), false));
        assertFalse(BiomeGroups.desert(types("HOT", "DRY", "SAVANNA"), false));
        assertFalse(BiomeGroups.desert(types("HOT", "DRY", "SANDY", "NETHER"), false));
        assertFalse(BiomeGroups.desert(types("HOT", "WET", "JUNGLE"), false));
        assertFalse(BiomeGroups.desert(types("HOT", "DRY", "SANDY", "WET"), false));
    }

    @Test
    void savannaExclusionOnlyAppliesWhenAsked() {
        Set<String> outback = types("HOT", "DRY", "SANDY", "SAVANNA");
        assertTrue(BiomeGroups.desert(outback, false));
        assertFalse(BiomeGroups.desert(outback, true));
    }

    @Test
    void arcticIsColdAndSnowyBoreal() {
        assertTrue(BiomeGroups.ARCTIC.matches(types("COLD", "SNOWY", "WASTELAND")));
        assertFalse(BiomeGroups.ARCTIC.matches(types("COLD", "FOREST")));
        assertFalse(BiomeGroups.ARCTIC.matches(types("COLD", "SNOWY", "OCEAN")));
        assertTrue(BiomeGroups.BOREAL.matches(types("COLD", "CONIFEROUS", "FOREST")));
        assertFalse(BiomeGroups.BOREAL.matches(types("COLD", "SNOWY")));
        assertFalse(BiomeGroups.BOREAL.matches(types("COLD", "VOID", "MAGICAL")));
    }

    @Test
    void magicalExcludesColdBiomes() {
        assertTrue(BiomeGroups.MAGICAL.matches(types("MAGICAL", "FOREST")));
        assertFalse(BiomeGroups.MAGICAL.matches(types("MAGICAL", "COLD", "FOREST")));
    }

    @Test
    void badlandsKeepsMesaButNotSandySavanna() {
        assertTrue(BiomeGroups.BADLANDS.matches(types("MESA", "DRY", "SANDY")));
        assertTrue(BiomeGroups.BADLANDS.matches(types("SAVANNA", "PLAINS", "HOT")));
        assertFalse(BiomeGroups.BADLANDS.matches(types("SAVANNA", "SANDY", "HOT", "DRY")));
    }

    @Test
    void plainsSkipsDesertPlainsAndKeepsSteppe() {
        assertTrue(BiomeGroups.PLAINS.matches(types("PLAINS")));
        assertTrue(BiomeGroups.PLAINS.matches(types("PLAINS", "DRY", "SANDY")));
        assertFalse(BiomeGroups.PLAINS.matches(types("PLAINS", "HOT", "SANDY", "DRY")));
    }

    @Test
    void nonOverworldTagsNeverGrantTheCommonGroups() {
        assertFalse(BiomeGroups.FOREST.matches(types("FOREST", "NETHER")));
        assertFalse(BiomeGroups.MOUNTAIN.matches(types("MOUNTAIN", "END")));
        assertFalse(BiomeGroups.FUNGAL.matches(types("MUSHROOM", "NETHER")));
        assertTrue(BiomeGroups.FUNGAL.matches(types("MUSHROOM")));
    }

    @Test
    void idsResolveCaseInsensitively() {
        assertEquals(BiomeGroups.SPOOKY, BiomeGroups.byId("Spooky"));
    }

    @Test
    void deeperIsOverworldOnlyAtOrBelowTheLimit() {
        assertTrue(DepthTrigger.deeper(0, -30.0, -30));
        assertTrue(DepthTrigger.deeper(0, -64.0, -30));
        assertFalse(DepthTrigger.deeper(0, -29.9, -30));
        assertFalse(DepthTrigger.deeper(-1, -40.0, -30));
    }
}
