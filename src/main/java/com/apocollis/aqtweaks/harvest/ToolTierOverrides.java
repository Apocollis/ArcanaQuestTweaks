package com.apocollis.aqtweaks.harvest;

import com.apocollis.aqtweaks.ArcanaQuestTweaksConfig;
import net.minecraft.item.Item;
import net.minecraft.item.ItemHoe;
import net.minecraft.item.ItemSword;
import net.minecraft.item.ItemTool;
import net.minecraft.util.ResourceLocation;

import java.util.Collections;
import java.util.Map;

/**
 * Pack tool tiers: a tool of tier T harvests blocks needing level T (ores sit one tier higher than the metal they give).
 * Mods with no config for their tool materials get their harvest level replaced here. Looked up by tool material name
 * (as printed by {@code /aqharvest dump}) first, then by item registry id. Called from {@code MixinItemHarvestLevel}.
 */
public final class ToolTierOverrides {

    private static String[] materialSource;
    private static Map<String, Integer> materials = Collections.emptyMap();
    private static String[] itemSource;
    private static Map<String, Integer> items = Collections.emptyMap();

    private ToolTierOverrides() {}

    /** Returns {@code current} unless the item is overridden. A level below 0 (the tool does not harvest that class) is kept. */
    public static int adjust(Item item, int current) {
        if (current < 0) {
            return current;
        }
        ArcanaQuestTweaksConfig.HarvestGeneral cfg = ArcanaQuestTweaksConfig.HarvestModuleConfig.general;
        if (!cfg.enable) {
            return current;
        }
        ResourceLocation id = item.getRegistryName();
        if (id != null) {
            Integer byItem = items(cfg.itemLevels).get(id.toString());
            if (byItem != null) {
                return byItem;
            }
        }
        String material = materialName(item);
        if (material != null) {
            Integer byMaterial = materials(cfg.toolMaterialLevels).get(material);
            if (byMaterial != null) {
                return byMaterial;
            }
        }
        return current;
    }

    /** Tool material name as the dump prints it, or null when the item is not a tool. */
    public static String materialName(Item item) {
        if (item instanceof ItemTool) {
            return ((ItemTool) item).getToolMaterialName();
        }
        if (item instanceof ItemSword) {
            return ((ItemSword) item).getToolMaterialName();
        }
        if (item instanceof ItemHoe) {
            return ((ItemHoe) item).getMaterialName();
        }
        return null;
    }

    private static synchronized Map<String, Integer> materials(String[] entries) {
        if (entries != materialSource) {
            materialSource = entries;
            materials = LevelMap.parse(entries);
        }
        return materials;
    }

    private static synchronized Map<String, Integer> items(String[] entries) {
        if (entries != itemSource) {
            itemSource = entries;
            items = LevelMap.parse(entries);
        }
        return items;
    }
}
