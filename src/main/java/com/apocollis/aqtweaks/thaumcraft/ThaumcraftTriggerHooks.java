package com.apocollis.aqtweaks.thaumcraft;

import com.apocollis.aqtweaks.ArcanaQuestTweaksConfig;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.world.biome.Biome;
import net.minecraftforge.common.BiomeDictionary;

/** Hooks the Thaumcraft discovery-trigger mixins call (the deep-down depth, the fixed desert check). */
public final class ThaumcraftTriggerHooks {

    private ThaumcraftTriggerHooks() {}

    /** The {@code m_deepdown} depth: Thaumcraft passes its own 10.0; the pack answers the configured value. */
    public static double deepDownMaxY(double original) {
        return ArcanaQuestTweaksConfig.ThaumcraftConfig.deepDownMaxY;
    }

    /**
     * ThaumcraftFix asks {@code BiomeDictionary.hasType(biome, HOT)} for the "scorching desert" research. With the fix on,
     * HOT answers the real desert rule; every other type is the dictionary's own answer.
     */
    public static boolean hasType(Biome biome, BiomeDictionary.Type type) {
        if (type == BiomeDictionary.Type.HOT && ArcanaQuestTweaksConfig.ThaumcraftConfig.enableScorchingDesertFix) {
            return BiomeGroups.desert(typeNames(biome), ArcanaQuestTweaksConfig.ThaumcraftConfig.scorchingDesertExcludeSavanna);
        }
        return BiomeDictionary.hasType(biome, type);
    }

    /** The upper-case dictionary type names of a biome. */
    public static Set<String> typeNames(Biome biome) {
        Set<String> names = new HashSet<>();
        for (BiomeDictionary.Type t : BiomeDictionary.getTypes(biome)) {
            names.add(t.getName().toUpperCase());
        }
        return names;
    }
}
