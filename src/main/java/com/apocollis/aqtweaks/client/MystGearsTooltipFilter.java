package com.apocollis.aqtweaks.client;

import com.apocollis.aqtweaks.ArcanaQuestTweaksConfig;
import java.util.List;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** Removes Mystical Gears' "can be used to skin a mechanical turret" line from ingot tooltips. */
@SideOnly(Side.CLIENT)
public final class MystGearsTooltipFilter {

    private static final String KEY = "desc.turret_skin.name";

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onItemTooltip(ItemTooltipEvent event) {
        if (!ArcanaQuestTweaksConfig.ClientModuleConfig.tooltips.hideTurretSkinTooltip) return;
        String text = I18n.format(KEY);
        if (text.equals(KEY)) return;
        List<String> lines = event.getToolTip();
        lines.removeIf(line -> TextFormatting.getTextWithoutFormattingCodes(line).contains(text));
    }
}
