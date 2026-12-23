package com.apocollis.aqtweaks.dualwield.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.util.EnumHand;
import net.minecraftforge.client.event.RenderSpecificHandEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * First person: while the offhand swing runs, the offhand is drawn with our own swing progress, so it swings with
 * vanilla's mirrored arc whatever the main hand is doing (plan 20261222-1700).
 */
@SideOnly(Side.CLIENT)
public final class OffhandSwingRender {

    private boolean rendering;

    @SubscribeEvent
    public void onRenderHand(RenderSpecificHandEvent event) {
        if (rendering || event.getHand() != EnumHand.OFF_HAND) return;
        Minecraft mc = Minecraft.getMinecraft();
        EntityPlayerSP player = mc.player;
        if (player == null) return;
        float progress = OffhandSwingState.progress(player, event.getPartialTicks());
        if (progress <= 0.0F) return;
        event.setCanceled(true);
        rendering = true; // the item renderer posts this event again for the hand it draws
        try {
            mc.getItemRenderer().renderItemInFirstPerson(player, event.getPartialTicks(), event.getInterpolatedPitch(),
                    EnumHand.OFF_HAND, progress, event.getItemStack(), event.getEquipProgress());
        } finally {
            rendering = false;
        }
    }
}
