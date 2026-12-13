package com.apocollis.aqtweaks.bewitchment;

import com.apocollis.aqtweaks.ArcanaQuestTweaksConfig;
import com.bewitchment.common.handler.MaterialHandler;
import net.minecraft.item.Item;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

/**
 * Bewitchment's silver bonuses (silver weakness damage, silver armor protection) apply to the items in its
 * {@code MaterialHandler.SILVER_TOOLS} and {@code SILVER_ARMOR} sets. The pack's canon silver is Embers tools and
 * Metallurgy armor, so those items are added to the sets once every registry is filled.
 */
public final class CanonSilver {

    private CanonSilver() {}

    public static void register() {
        if (!ArcanaQuestTweaksConfig.BewitchmentConfig.enableCanonSilver) {
            return;
        }
        int tools = add(ArcanaQuestTweaksConfig.BewitchmentConfig.canonSilverTools, true);
        int armor = add(ArcanaQuestTweaksConfig.BewitchmentConfig.canonSilverArmor, false);
        org.apache.logging.log4j.LogManager.getLogger("AQTweaks-Bewitchment").info("Canon silver: {} tools and {} armor pieces count as Bewitchment silver", tools, armor);
    }

    private static int add(String[] ids, boolean tools) {
        int added = 0;
        if (ids == null) {
            return 0;
        }
        for (String id : ids) {
            if (id == null || id.trim().isEmpty()) {
                continue;
            }
            Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(id.trim()));
            if (item == null) {
                continue;
            }
            if (tools ? MaterialHandler.SILVER_TOOLS.add(item) : MaterialHandler.SILVER_ARMOR.add(item)) {
                added++;
            }
        }
        return added;
    }
}
