package com.apocollis.aqtweaks.thaumcraft;

import java.util.Set;

/**
 * Pure biome-group rules for the Thaumcraft discovery flags, written against {@code BiomeDictionary} type names
 * (upper case) so they can be tested without Minecraft. Groups overlap on purpose (a mutated jungle on hills is both
 * jungle and mountain); each flag is still granted once. The desert rule is the fixed {@code m_finddesert}.
 */
public enum BiomeGroups {
    ARCTIC("arctic", "m_aq_arctic"),
    JUNGLE("jungle", "m_aq_jungle"),
    MOUNTAIN("mountain", "m_aq_mountain"),
    SWAMP("swamp", "m_aq_swamp"),
    BADLANDS("badlands", "m_aq_badlands"),
    BOREAL("boreal", "m_aq_boreal"),
    FUNGAL("fungal", "m_aq_fungal"),
    MAGICAL("magical", "m_aq_magical"),
    SPOOKY("spooky", "m_aq_spooky"),
    PLAINS("plains", "m_aq_plains"),
    FOREST("forest", "m_aq_forest");

    public final String id;
    public final String key;

    BiomeGroups(String id, String key) {
        this.id = id;
        this.key = key;
    }

    private static boolean any(Set<String> t, String... names) {
        for (String n : names) {
            if (t.contains(n)) {
                return true;
            }
        }
        return false;
    }

    /** True when a biome with these dictionary types belongs to the group. */
    public boolean matches(Set<String> t) {
        switch (this) {
            case ARCTIC:
                return t.contains("COLD") && t.contains("SNOWY") && !any(t, "NETHER", "END", "OCEAN", "RIVER", "BEACH");
            case JUNGLE:
                return t.contains("JUNGLE") && !any(t, "NETHER", "END");
            case MOUNTAIN:
                return t.contains("MOUNTAIN") && !any(t, "NETHER", "END");
            case SWAMP:
                return t.contains("SWAMP") && !any(t, "NETHER", "END");
            case BADLANDS:
                return !any(t, "NETHER", "END") && (t.contains("MESA") || (t.contains("SAVANNA") && !t.contains("SANDY")));
            case BOREAL:
                return t.contains("COLD") && !t.contains("SNOWY") && !any(t, "NETHER", "END", "VOID", "OCEAN", "RIVER", "BEACH");
            case FUNGAL:
                return t.contains("MUSHROOM") && !any(t, "NETHER", "END");
            case MAGICAL:
                return t.contains("MAGICAL") && !any(t, "COLD", "NETHER", "END");
            case SPOOKY:
                return t.contains("SPOOKY") && !any(t, "NETHER", "END");
            case PLAINS:
                return t.contains("PLAINS") && !(t.contains("HOT") && t.contains("SANDY")) && !any(t, "NETHER", "END", "VOID");
            case FOREST:
                return t.contains("FOREST") && !any(t, "NETHER", "END", "VOID");
            default:
                return false;
        }
    }

    /** The fixed {@code m_finddesert} rule: hot, dry and sandy, never Nether, wet, jungle or swamp (optionally not savanna). */
    public static boolean desert(Set<String> t, boolean excludeSavanna) {
        return t.contains("HOT") && t.contains("DRY") && t.contains("SANDY")
                && !any(t, "NETHER", "WET", "JUNGLE", "SWAMP")
                && !(excludeSavanna && t.contains("SAVANNA"));
    }

    public static BiomeGroups byId(String id) {
        for (BiomeGroups g : values()) {
            if (g.id.equalsIgnoreCase(id)) {
                return g;
            }
        }
        return null;
    }
}
