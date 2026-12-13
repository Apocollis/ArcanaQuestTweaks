package com.apocollis.aqtweaks.rarity.client;

import com.apocollis.aqtweaks.ArcanaQuestTweaksConfig.RarityModuleConfig;
import com.apocollis.aqtweaks.rarity.RarityHotbarFormat;
import com.apocollis.aqtweaks.rarity.RarityModule;
import com.apocollis.aqtweaks.rarity.RarityRegistry;
import com.apocollis.aqtweaks.rarity.RarityTier;
import net.minecraft.item.ItemStack;

/** Called by {@code MixinItemHighlightTip}: colors the item name popup above the hotbar by rarity tier. Client only. */
public final class RarityHotbarName {
    private RarityHotbarName() {}

    public static String format(ItemStack stack, String name) {
        RarityModule.State s = RarityModule.state();
        if (!s.enabled || stack == null || stack.isEmpty()) return name;
        RarityHotbarFormat.Style style = RarityHotbarFormat.parse(RarityModuleConfig.general.hotbarNameStyle);
        if (style == RarityHotbarFormat.Style.OFF) return name;
        RarityTier tier = RarityRegistry.tierOf(stack.getRarity());
        if (tier == null) return name;
        return RarityHotbarFormat.format(name, tier, s.colorOf(tier), style, System.currentTimeMillis(), s.animatedRainbow);
    }
}
