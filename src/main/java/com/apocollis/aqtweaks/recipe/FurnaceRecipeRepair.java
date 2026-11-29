package com.apocollis.aqtweaks.recipe;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.FurnaceRecipes;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * Removes furnace recipes whose input is an empty stack, and restores the two Lycanites ones that caused them.
 *
 * <p>Lycanites Mobs calls {@code GameRegistry.addSmelting(Block, ...)} for propolis and veswax in preInit, before the
 * ItemBlocks exist, so the key becomes {@code Items.AIR} and CraftTweaker's {@code furnace.all} loop warns on world
 * load. Run from {@code CommonProxy.init}: after {@code RegistryEvent.Register<Item>}, before any CraftTweaker furnace
 * action or default-loader script.
 */
public final class FurnaceRecipeRepair {

    private static final Logger LOGGER = LogManager.getLogger("AQTweaks-Recipes");
    private static final int MAX_LOGGED = 10;

    private FurnaceRecipeRepair() {}

    /** Registered in preInit: runs after every mod's item registrations, which is before any mod's init (CraftTweaker's default-loader scripts run in its init). */
    @net.minecraftforge.fml.common.eventhandler.SubscribeEvent(priority = net.minecraftforge.fml.common.eventhandler.EventPriority.LOWEST)
    public static void onRegisterItems(net.minecraftforge.event.RegistryEvent.Register<net.minecraft.item.Item> event) {
        run();
    }

    /** Init pass: sweep, then restore the Lycanites recipes. */
    public static void run() {
        Map<ItemStack, ItemStack> list = FurnaceRecipes.instance().getSmeltingList();
        LOGGER.info("Furnace recipe store: {}", list.getClass().getName());
        List<String> removed = removeEmptyKeys(list);
        List<String> restored = new ArrayList<>();
        if (Loader.isModLoaded("lycanitesmobs")) {
            restore("lycanitesmobs:propolis", new ItemStack(Blocks.HARDENED_CLAY, 1), 0.5F, restored);
            restore("lycanitesmobs:veswax", new ItemStack(Items.SUGAR, 6), 0.5F, restored);
        }
        if (!removed.isEmpty() || !restored.isEmpty()) {
            LOGGER.info("Furnace recipes: removed {} empty-input entries (results: {}), restored {}",
                    removed.size(), removed.size() > MAX_LOGGED ? removed.subList(0, MAX_LOGGED) + "..." : removed, restored);
        }
    }

    /**
     * Later sweep (resource reload before CraftTweaker's scripts, load complete, server about to start). Logs only when
     * something empty is found, so the log shows which phase a re-added entry appeared in.
     */
    public static void sweep(String phase) {
        List<String> removed = removeEmptyKeys(FurnaceRecipes.instance().getSmeltingList());
        if (!removed.isEmpty()) {
            LOGGER.warn("Furnace recipes: an empty-input entry was back at '{}', removed {} (results: {})",
                    phase, removed.size(), removed);
        }
    }

    /** Removes every entry whose key is empty and returns the result stacks of what was removed, for the log. */
    static List<String> removeEmptyKeys(Map<ItemStack, ItemStack> list) {
        List<String> removed = new ArrayList<>();
        Iterator<Map.Entry<ItemStack, ItemStack>> it = list.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<ItemStack, ItemStack> e = it.next();
            if (e.getKey() == null || e.getKey().isEmpty()) {
                removed.add(String.valueOf(e.getValue()));
                it.remove();
            }
        }
        return removed;
    }

    private static void restore(String blockId, ItemStack result, float xp, List<String> restored) {
        Block block = ForgeRegistries.BLOCKS.getValue(new ResourceLocation(blockId));
        if (block == null || Item.getItemFromBlock(block) == Items.AIR) {
            LOGGER.warn("Cannot restore the {} furnace recipe: block or item not registered", blockId);
            return;
        }
        FurnaceRecipes recipes = FurnaceRecipes.instance();
        if (!recipes.getSmeltingResult(new ItemStack(block)).isEmpty()) return;
        recipes.addSmeltingRecipeForBlock(block, result, xp);
        restored.add(blockId + " -> " + result);
    }
}