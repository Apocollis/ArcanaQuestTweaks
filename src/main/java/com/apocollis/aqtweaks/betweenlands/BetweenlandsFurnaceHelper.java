package com.apocollis.aqtweaks.betweenlands;

import com.apocollis.aqtweaks.ArcanaQuestTweaksConfig;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.FurnaceRecipes;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.oredict.OreDictionary;

/**
 * Betweenlands furnaces (Sulfur, Dual Sulfur and Draeton) call {@code FurnaceRecipes.getSmeltingResult}
 * for the item in each smelting slot. CraftTweaker removed the vanilla Syrmorite and Octine recipes
 * (furnace_gated_metals.zs), so those ores could not be smelted at all. This gives the Betweenlands
 * furnaces (only) their own ingot back: one ingot per ore or raw ore, no bonus rolls.
 *
 * No Betweenlands types are used, so no compile dependency on the mod.
 */
public final class BetweenlandsFurnaceHelper {

    private static final String SYRMORITE_INGOT = "thebetweenlands:items_misc";
    private static final int SYRMORITE_INGOT_META = 11;
    private static final String OCTINE_INGOT = "thebetweenlands:octine_ingot";

    private BetweenlandsFurnaceHelper() {}

    public static ItemStack getSmeltingResult(FurnaceRecipes recipes, ItemStack input) {
        ItemStack vanilla = recipes.getSmeltingResult(input);
        if (vanilla != null && !vanilla.isEmpty()) {
            return vanilla;
        }
        if (input == null || input.isEmpty() || !ArcanaQuestTweaksConfig.BetweenlandsFurnaceConfig.enableGatedMetals) {
            return ItemStack.EMPTY;
        }
        if (inOreDict(input, "oreSyrmorite") || inOreDict(input, "rawSyrmorite")) {
            return stack(SYRMORITE_INGOT, SYRMORITE_INGOT_META);
        }
        if (inOreDict(input, "oreOctine") || inOreDict(input, "rawOctine")) {
            return stack(OCTINE_INGOT, 0);
        }
        return ItemStack.EMPTY;
    }

    private static ItemStack stack(String id, int meta) {
        Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(id));
        if (item == null || item == Items.AIR) {
            return ItemStack.EMPTY;
        }
        return new ItemStack(item, 1, meta);
    }

    private static boolean inOreDict(ItemStack stack, String name) {
        for (int id : OreDictionary.getOreIDs(stack)) {
            if (name.equals(OreDictionary.getOreName(id))) {
                return true;
            }
        }
        return false;
    }
}
