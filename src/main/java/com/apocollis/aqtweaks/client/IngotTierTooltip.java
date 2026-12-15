package com.apocollis.aqtweaks.client;

import com.apocollis.aqtweaks.ArcanaQuestTweaksConfig;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import net.minecraft.item.Item;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemSword;
import net.minecraft.item.ItemTool;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import net.minecraftforge.oredict.OreDictionary;

/**
 * Shows the pack's "Tier: N" line (coloured on the eight-step ladder) on ingots, weapons and armor. Ingots use
 * {@code Ingot Tiers} (ore dictionary name or registry id); Metallurgy's own Tier line is replaced so the ladder is the only
 * one. Weapons and armor use {@code Gear Tiers} (registry id, then material name), then the tier of their repair ingot.
 * Mining tools ({@link ItemTool}) show it too, next to their own Harvest Level stars (a separate block from the client module).
 */
@SideOnly(Side.CLIENT)
public final class IngotTierTooltip {

    private static final TextFormatting[] SCALE = {
            TextFormatting.DARK_RED, TextFormatting.RED, TextFormatting.GOLD, TextFormatting.YELLOW,
            TextFormatting.DARK_GREEN, TextFormatting.AQUA, TextFormatting.LIGHT_PURPLE, TextFormatting.WHITE
    };

    private String[] ingotSource;
    private Map<String, Integer> ingots = Collections.emptyMap();
    private String[] gearSource;
    private Map<String, Integer> gear = Collections.emptyMap();

    @SubscribeEvent
    public void onItemTooltip(ItemTooltipEvent event) {
        ArcanaQuestTweaksConfig.Tooltips cfg = ArcanaQuestTweaksConfig.ClientModuleConfig.tooltips;
        if (!cfg.enableIngotTier) {
            return;
        }
        ItemStack stack = event.getItemStack();
        if (stack == null || stack.isEmpty()) {
            return;
        }
        Item item = stack.getItem();
        if (item.getRegistryName() == null) {
            return;
        }
        Map<String, Integer> tiers = ingots(cfg.ingotTiers);
        Integer tier;
        if (item instanceof ItemArmor || item instanceof ItemSword || item instanceof ItemTool) {
            if (!cfg.enableGearTier) {
                return;
            }
            tier = gearTier(item, tiers, gear(cfg.gearTiers));
        } else {
            tier = ladderTier(stack, tiers);
        }
        if (tier == null) {
            return;
        }
        List<String> tooltip = event.getToolTip();
        tooltip.removeIf(IngotTierTooltip::isNativeTierLine);
        tooltip.add(TextFormatting.GRAY + "Tier: " + SCALE[tier] + tier);
    }

    private static boolean isNativeTierLine(String line) {
        String plain = TextFormatting.getTextWithoutFormattingCodes(line);
        return plain != null && plain.startsWith("Tier:");
    }

    private static Integer gearTier(Item item, Map<String, Integer> tiers, Map<String, Integer> explicit) {
        ResourceLocation id = item.getRegistryName();
        Integer byId = explicit.get(id.toString());
        if (byId != null) {
            return byId;
        }
        String material = null;
        ItemStack repair = ItemStack.EMPTY;
        if (item instanceof ItemArmor) {
            ItemArmor.ArmorMaterial am = ((ItemArmor) item).getArmorMaterial();
            material = am.getName();
            repair = am.getRepairItemStack();
        } else if (item instanceof ItemSword || item instanceof ItemTool) {
            material = item instanceof ItemSword ? ((ItemSword) item).getToolMaterialName() : ((ItemTool) item).getToolMaterialName();
            try {
                repair = Item.ToolMaterial.valueOf(material).getRepairItemStack();
            } catch (IllegalArgumentException ignored) {
                // modded material: only an explicit entry can place it
            }
        }
        if (material != null) {
            Integer byMaterial = explicit.get(material);
            if (byMaterial != null) {
                return byMaterial;
            }
        }
        return repair.isEmpty() ? null : ladderTier(repair, tiers);
    }

    /** Registry id first, then any {@code ingot*} ore dictionary name that has a ladder entry. */
    private static Integer ladderTier(ItemStack stack, Map<String, Integer> tiers) {
        ResourceLocation id = stack.getItem().getRegistryName();
        if (id != null) {
            Integer byId = tiers.get(id.toString());
            if (byId != null) {
                return byId;
            }
        }
        for (int oreId : OreDictionary.getOreIDs(stack)) {
            String name = OreDictionary.getOreName(oreId);
            if (name.startsWith("ingot") && tiers.containsKey(name)) {
                return tiers.get(name);
            }
        }
        return null;
    }

    private Map<String, Integer> ingots(String[] entries) {
        if (entries != ingotSource) {
            ingotSource = entries;
            ingots = IngotTiers.parse(entries);
        }
        return ingots;
    }

    private Map<String, Integer> gear(String[] entries) {
        if (entries != gearSource) {
            gearSource = entries;
            gear = IngotTiers.parse(entries);
        }
        return gear;
    }
}
