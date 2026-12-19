package com.apocollis.aqtweaks.harvest;

import com.apocollis.aqtweaks.ArcanaQuestTweaksConfig;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import net.minecraft.block.Block;
import com.google.common.collect.Multimap;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.init.Blocks;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.Item;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemHoe;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemSword;
import net.minecraft.item.ItemTool;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.item.crafting.Ingredient;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.oredict.OreDictionary;

/**
 * Read-only audit of the loaded game: tool materials and harvest levels, armor materials and the harvest requirement of
 * mineable blocks, as the registries hold them after mods, scripts and configs have run. Written by
 * {@code /aqharvest dump}. Server side.
 */
public final class HarvestAudit {

    private static final String[] CLASSES = {"pickaxe", "axe", "shovel", "hoe", "sword", "shears"};
    private static final int MAX_STATES_PER_BLOCK = 128;

    private HarvestAudit() {}

    /** One audited tool item. */
    private static final class ToolRow {
        String id;
        String material;
        String levels;
        int maxLevel = -1;
        int durability;
        float stone;
        float log;
        float dirt;
        int enchantability;
        boolean noClass;
        boolean sword;
        float damage = Float.NaN;
        float speed = Float.NaN;
    }

    /** Where the report went and a one-line description of what it holds. */
    public static final class Result {
        public final File markdown;
        public final String summary;

        Result(File markdown, String summary) {
            this.markdown = markdown;
            this.summary = summary;
        }
    }

    /** Builds every table, writes the .md and .tsv beside each other and returns where and what. */
    public static Result write(World world, File dir) throws IOException {
        List<ToolRow> tools = collectTools(world);
        List<ReportTable> tables = new ArrayList<>();
        tables.add(settingsTable());
        tables.add(materialTable(tools));
        tables.add(toolTable(tools));
        tables.add(armorTable());
        tables.add(blockTable(world));
        tables.add(duplicateMetalsTable());
        tables.add(thaumcraftBrassRecipesTable());

        StringBuilder md = new StringBuilder("# Harvest and tier audit\n\nGenerated from the loaded game by `/aqharvest dump`. ")
                .append("Levels are vanilla harvest levels (0 wood/gold, 1 stone, 2 iron, 3 diamond, higher for modded); ")
                .append("Metallurgy's ore tier N needs a tool of harvest level N-1 or more by its own rules.\n\n");
        StringBuilder tsv = new StringBuilder();
        for (ReportTable table : tables) {
            md.append(table.markdown());
            tsv.append(table.tsv());
        }
        if (!dir.exists() && !dir.mkdirs()) {
            throw new IOException("Cannot create " + dir);
        }
        File mdFile = new File(dir, "harvest_audit.md");
        Files.write(mdFile.toPath(), md.toString().getBytes(StandardCharsets.UTF_8));
        Files.write(new File(dir, "harvest_audit.tsv").toPath(), tsv.toString().getBytes(StandardCharsets.UTF_8));
        return new Result(mdFile, tables.get(2).size() + " tools, " + tables.get(1).size() + " tool materials, "
                + tables.get(3).size() + " armor materials, " + tables.get(4).size() + " block rows");
    }

    // ---- tools ---------------------------------------------------------------------------------------------

    private static List<ToolRow> collectTools(World world) {
        List<ToolRow> rows = new ArrayList<>();
        IBlockState stone = Blocks.STONE.getDefaultState();
        IBlockState log = Blocks.LOG.getDefaultState();
        IBlockState dirt = Blocks.DIRT.getDefaultState();
        for (Item item : ForgeRegistries.ITEMS) {
            try {
                ItemStack stack = new ItemStack(item);
                Set<String> classes = item.getToolClasses(stack);
                boolean toolish = item instanceof ItemTool || item instanceof ItemSword || item instanceof ItemHoe;
                if ((classes == null || classes.isEmpty()) && !toolish) {
                    continue;
                }
                ToolRow row = new ToolRow();
                row.id = String.valueOf(item.getRegistryName());
                row.material = materialName(item);
                StringBuilder levels = new StringBuilder();
                if (classes != null) {
                    for (String cls : new TreeSet<>(classes)) {
                        int lvl = safeLevel(item, stack, cls);
                        row.maxLevel = Math.max(row.maxLevel, lvl);
                        if (levels.length() > 0) {
                            levels.append(", ");
                        }
                        levels.append(cls).append('=').append(lvl);
                    }
                }
                row.noClass = classes == null || classes.isEmpty();
                row.levels = row.noClass ? "(no tool class)" : levels.toString();
                row.durability = stack.getMaxDamage();
                row.stone = stack.getDestroySpeed(stone);
                row.log = stack.getDestroySpeed(log);
                row.dirt = stack.getDestroySpeed(dirt);
                row.enchantability = item.getItemEnchantability(stack);
                row.sword = item instanceof ItemSword;
                Multimap<String, AttributeModifier> mods = stack.getAttributeModifiers(EntityEquipmentSlot.MAINHAND);
                row.damage = attribute(mods, SharedMonsterAttributes.ATTACK_DAMAGE.getName(), 1.0F);
                row.speed = attribute(mods, SharedMonsterAttributes.ATTACK_SPEED.getName(), 4.0F);
                rows.add(row);
            } catch (Throwable t) {
                ToolRow row = new ToolRow();
                row.id = String.valueOf(item.getRegistryName());
                row.material = "?";
                row.levels = "(error: " + t.getClass().getSimpleName() + ")";
                rows.add(row);
            }
        }
        rows.sort(Comparator.comparing((ToolRow r) -> r.id));
        return rows;
    }

    /** Player base value plus the item's flat (operation 0) modifiers; NaN when the item has none for this attribute. */
    private static float attribute(Multimap<String, AttributeModifier> mods, String name, float base) {
        java.util.Collection<AttributeModifier> list = mods.get(name);
        if (list == null || list.isEmpty()) {
            return Float.NaN;
        }
        double sum = base;
        for (AttributeModifier m : list) {
            if (m.getOperation() == 0) {
                sum += m.getAmount();
            }
        }
        return (float) sum;
    }

    private static String g(float value) {
        return Float.isNaN(value) ? "-" : f(value);
    }

    private static int safeLevel(Item item, ItemStack stack, String cls) {
        try {
            return item.getHarvestLevel(stack, cls, null, null);
        } catch (Throwable t) {
            return -99;
        }
    }

    private static String materialName(Item item) {
        if (item instanceof ItemTool) {
            return ((ItemTool) item).getToolMaterialName();
        }
        if (item instanceof ItemSword) {
            return ((ItemSword) item).getToolMaterialName();
        }
        if (item instanceof ItemHoe) {
            return ((ItemHoe) item).getMaterialName();
        }
        return "-";
    }

    private static ReportTable toolTable(List<ToolRow> tools) {
        List<String[]> rows = new ArrayList<>();
        for (ToolRow r : tools) {
            rows.add(new String[] {r.id, r.material, r.levels, Integer.toString(r.durability), f(r.stone), f(r.log),
                    f(r.dirt), Integer.toString(r.enchantability), g(r.damage), g(r.speed)});
        }
        return new ReportTable("Tools",
                new String[] {"Item", "Material", "Tool class = harvest level", "Durability", "Stone speed", "Log speed",
                        "Dirt speed", "Enchantability", "Attack damage", "Attack speed"}, rows);
    }

    private static ReportTable materialTable(List<ToolRow> tools) {
        Map<String, List<ToolRow>> byMaterial = new TreeMap<>();
        for (ToolRow r : tools) {
            if (r.material != null && !r.material.equals("-") && !r.material.equals("?")) {
                byMaterial.computeIfAbsent(r.material, k -> new ArrayList<>()).add(r);
            }
        }
        List<String[]> rows = new ArrayList<>();
        List<Map.Entry<String, List<ToolRow>>> entries = new ArrayList<>(byMaterial.entrySet());
        entries.sort(Comparator.<Map.Entry<String, List<ToolRow>>>comparingInt(e -> maxLevel(e.getValue()))
                .thenComparing(Map.Entry::getKey));
        for (Map.Entry<String, List<ToolRow>> e : entries) {
            List<ToolRow> list = e.getValue();
            ToolRow first = list.get(0);
            ToolRow weapon = first;
            for (ToolRow r : list) {
                if (r.sword) {
                    weapon = r;
                    break;
                }
            }
            Set<String> mods = new TreeSet<>();
            for (ToolRow r : list) {
                int colon = r.id.indexOf(':');
                mods.add(colon > 0 ? r.id.substring(0, colon) : r.id);
            }
            rows.add(new String[] {e.getKey(), Integer.toString(maxLevel(list)), Integer.toString(first.durability),
                    f(first.stone), Integer.toString(first.enchantability), Integer.toString(list.size()),
                    String.join(", ", mods), g(weapon.damage), g(weapon.speed)});
        }
        return new ReportTable("Tool materials (sorted by harvest level; stats are from the first tool of the material; sword columns from its first sword, else its first tool)",
                new String[] {"Material", "Max harvest level", "Durability", "Stone speed", "Enchantability", "Items", "Mods", "Sword damage", "Sword speed"},
                rows);
    }

    private static int maxLevel(List<ToolRow> list) {
        int max = -99;
        for (ToolRow r : list) {
            max = Math.max(max, r.maxLevel);
        }
        return max;
    }

    // ---- armor ---------------------------------------------------------------------------------------------

    private static final EntityEquipmentSlot[] ARMOR_SLOTS = {
        EntityEquipmentSlot.HEAD, EntityEquipmentSlot.CHEST, EntityEquipmentSlot.LEGS, EntityEquipmentSlot.FEET
    };

    /** Effective (gear-stat overrides included) armor row for one material, built from its piece items. */
    private static final class ArmorRow {
        final int[] armor = {-1, -1, -1, -1};
        double toughness = Double.NaN;
        int chestDurability = -1;
        int enchantability;
        String example;
    }

    private static ReportTable armorTable() {
        Map<String, ArmorRow> seen = new java.util.TreeMap<>();
        for (Item item : ForgeRegistries.ITEMS) {
            if (!(item instanceof ItemArmor)) {
                continue;
            }
            try {
                ItemArmor armor = (ItemArmor) item;
                ItemArmor.ArmorMaterial m = armor.getArmorMaterial();
                ArmorRow row = seen.computeIfAbsent(com.apocollis.aqtweaks.gear.ArmorMaterialNames.of(m), k -> new ArmorRow());
                EntityEquipmentSlot slot = armor.getEquipmentSlot();
                int idx = java.util.Arrays.asList(ARMOR_SLOTS).indexOf(slot);
                if (idx < 0) {
                    continue;
                }
                ItemStack stack = new ItemStack(item);
                Multimap<String, AttributeModifier> mods = stack.getAttributeModifiers(slot);
                double a = flatSum(mods, SharedMonsterAttributes.ARMOR.getName());
                if (row.armor[idx] < 0) {
                    row.armor[idx] = (int) Math.round(a);
                    row.example = row.example == null ? String.valueOf(item.getRegistryName()) : row.example;
                    row.enchantability = m.getEnchantability();
                    if (Double.isNaN(row.toughness)) {
                        row.toughness = flatSum(mods, SharedMonsterAttributes.ARMOR_TOUGHNESS.getName());
                    }
                    if (idx == 1) {
                        row.chestDurability = stack.getMaxDamage();
                    }
                }
            } catch (Throwable ignored) {
                // an armor item with an odd material is skipped
            }
        }
        List<String[]> rows = new ArrayList<>();
        for (Map.Entry<String, ArmorRow> e : seen.entrySet()) {
            ArmorRow r = e.getValue();
            if (r.example == null) {
                continue;
            }
            int total = 0;
            String[] cells = new String[10];
            cells[0] = e.getKey();
            for (int i = 0; i < 4; i++) {
                total += Math.max(0, r.armor[i]);
                cells[1 + i] = r.armor[i] < 0 ? "-" : Integer.toString(r.armor[i]);
            }
            cells[5] = Integer.toString(total);
            cells[6] = r.chestDurability < 0 ? "-" : Integer.toString(r.chestDurability);
            cells[7] = f((float) (Double.isNaN(r.toughness) ? 0 : r.toughness));
            cells[8] = Integer.toString(r.enchantability);
            cells[9] = r.example;
            rows.add(cells);
        }
        return new ReportTable("Armor materials (one row per material; effective values of the worn pieces; durability is the chestplate; toughness is per piece; example item last)",
                new String[] {"Material", "Head", "Chest", "Legs", "Feet", "Total armor", "Chest durability", "Toughness", "Enchantability",
                        "Example item"}, rows);
    }

    private static double flatSum(Multimap<String, AttributeModifier> mods, String name) {
        double sum = 0;
        for (AttributeModifier m : mods.get(name)) {
            if (m.getOperation() == 0) {
                sum += m.getAmount();
            }
        }
        return sum;
    }

    // ---- duplicate metals ----------------------------------------------------------------------------------

    /** Ore dictionary names (ingot, nugget, block, dust of one metal) that more than one registry item answers to. */
    private static ReportTable duplicateMetalsTable() {
        List<String[]> rows = new ArrayList<>();
        for (String name : new TreeSet<>(java.util.Arrays.asList(OreDictionary.getOreNames()))) {
            if (!(name.startsWith("ingot") || name.startsWith("nugget") || name.startsWith("block") || name.startsWith("dust"))) {
                continue;
            }
            Set<String> ids = new TreeSet<>();
            for (ItemStack stack : OreDictionary.getOres(name)) {
                if (!stack.isEmpty() && stack.getItem().getRegistryName() != null) {
                    ids.add(stack.getItem().getRegistryName().toString());
                }
            }
            if (ids.size() > 1) {
                rows.add(new String[] {name, Integer.toString(ids.size()), String.join(", ", ids)});
            }
        }
        return new ReportTable("Ore dictionary names with more than one item (canonical metals should leave one)",
                new String[] {"Ore name", "Items", "Registry ids"}, rows);
    }

    /**
     * Recipes with an ingredient that accepts Thaumcraft's alchemical brass (ingot, nugget, block or plate), so the brass
     * ore dictionary split can be planned: every row either must keep matching it or must be moved to Metallurgy brass.
     */
    private static ReportTable thaumcraftBrassRecipesTable() {
        List<ItemStack> tc = new ArrayList<>();
        for (String name : new String[] {"ingotBrass", "nuggetBrass", "blockBrass", "plateBrass"}) {
            for (ItemStack stack : OreDictionary.getOres(name)) {
                ResourceLocation id = stack.getItem().getRegistryName();
                if (id != null && "thaumcraft".equals(id.getNamespace())) {
                    tc.add(stack);
                }
            }
        }
        List<String[]> rows = new ArrayList<>();
        for (IRecipe recipe : ForgeRegistries.RECIPES) {
            try {
                Set<String> accepted = new TreeSet<>();
                for (Ingredient ingredient : recipe.getIngredients()) {
                    for (ItemStack stack : tc) {
                        if (ingredient.apply(stack)) {
                            accepted.add(String.valueOf(stack.getItem().getRegistryName()) + ":" + stack.getMetadata());
                        }
                    }
                }
                if (!accepted.isEmpty()) {
                    rows.add(new String[] {String.valueOf(recipe.getRegistryName()),
                            String.valueOf(recipe.getRecipeOutput().getItem().getRegistryName()), String.join(", ", accepted)});
                }
            } catch (Throwable ignored) {
                // a recipe type that cannot list its ingredients is skipped
            }
        }
        rows.sort(Comparator.comparing((String[] r) -> r[0]));
        return new ReportTable("Recipes that accept Thaumcraft alchemical brass (vanilla recipe registry only; no Crucible, Infusion or Arcane)",
                new String[] {"Recipe", "Output", "Accepts"}, rows);
    }

    // ---- blocks --------------------------------------------------------------------------------------------

    private static ReportTable blockTable(World world) {
        Map<String, int[]> counts = new TreeMap<>();
        Map<String, Set<String>> ores = new TreeMap<>();
        Map<String, float[]> hardness = new TreeMap<>();
        Map<String, String[]> meta = new TreeMap<>();
        for (Block block : ForgeRegistries.BLOCKS) {
            try {
                int seenStates = 0;
                Item item = Item.getItemFromBlock(block);
                for (IBlockState state : block.getBlockState().getValidStates()) {
                    if (++seenStates > MAX_STATES_PER_BLOCK) {
                        break;
                    }
                    int level = block.getHarvestLevel(state);
                    String tool = block.getHarvestTool(state);
                    Set<String> oreNames = oreNames(item, block, state);
                    if (level < 1 && oreNames.isEmpty()) {
                        continue;
                    }
                    String id = String.valueOf(block.getRegistryName());
                    String key = String.format(java.util.Locale.ROOT, "%03d|%s|%s", level + 1, id, tool);
                    counts.computeIfAbsent(key, k -> new int[1])[0]++;
                    ores.computeIfAbsent(key, k -> new TreeSet<>()).addAll(oreNames);
                    meta.putIfAbsent(key, new String[] {id, tool == null ? "(any)" : tool, Integer.toString(level)});
                    float h = hardness(state, world);
                    float[] range = hardness.computeIfAbsent(key, k -> new float[] {h, h});
                    range[0] = Math.min(range[0], h);
                    range[1] = Math.max(range[1], h);
                }
            } catch (Throwable ignored) {
                // a block that throws on inspection is skipped
            }
        }
        List<String[]> rows = new ArrayList<>();
        List<String> keys = new ArrayList<>(counts.keySet());
        Collections.sort(keys, Collections.reverseOrder());
        for (String key : keys) {
            String[] m = meta.get(key);
            float[] h = hardness.get(key);
            String names = String.join(", ", new ArrayList<>(ores.get(key)).subList(0, Math.min(4, ores.get(key).size())));
            rows.add(new String[] {m[0], m[1], m[2], Integer.toString(counts.get(key)[0]),
                    h[0] == h[1] ? f(h[0]) : f(h[0]) + " to " + f(h[1]), names});
        }
        return new ReportTable("Blocks that need harvest level 1 or more, or are ores (highest level first; one row per block and tool)",
                new String[] {"Block", "Tool", "Harvest level", "States", "Hardness", "Ore dictionary names"}, rows);
    }

    private static Set<String> oreNames(Item item, Block block, IBlockState state) {
        Set<String> out = new TreeSet<>();
        if (item == null || item == net.minecraft.init.Items.AIR) {
            return out;
        }
        try {
            ItemStack stack = new ItemStack(item, 1, block.getMetaFromState(state));
            for (int id : OreDictionary.getOreIDs(stack)) {
                String name = OreDictionary.getOreName(id);
                if (name.startsWith("ore")) {
                    out.add(name);
                }
            }
        } catch (Throwable ignored) {
            // no ore names for this state
        }
        return out;
    }

    private static float hardness(IBlockState state, World world) {
        try {
            return state.getBlockHardness(world, BlockPos.ORIGIN);
        } catch (Throwable t) {
            return -2.0F;
        }
    }

    // ---- pack settings -------------------------------------------------------------------------------------

    private static ReportTable settingsTable() {
        List<String[]> rows = new ArrayList<>();
        rows.add(new String[] {"Mining Expert Harvest Floor",
                Integer.toString(ArcanaQuestTweaksConfig.ReskillableModuleConfig.mining.expertHarvestFloor)});
        rows.add(new String[] {"Metallurgy loaded", Boolean.toString(Loader.isModLoaded("metallurgy"))});
        for (String line : ArcanaQuestTweaksConfig.ClientModuleConfig.tooltips.ingotTiers) {
            rows.add(new String[] {"Ingot Tiers (client tooltip)", line});
        }
        return new ReportTable("Pack settings", new String[] {"Setting", "Value"}, rows);
    }

    private static String f(float value) {
        return value == Math.rint(value) ? Integer.toString((int) value)
                : String.format(java.util.Locale.ROOT, "%.2f", value);
    }
}
