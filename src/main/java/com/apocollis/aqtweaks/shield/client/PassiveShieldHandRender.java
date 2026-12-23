package com.apocollis.aqtweaks.shield.client;

import com.apocollis.aqtweaks.ArcanaQuestTweaksConfig.ShieldConfig;
import com.apocollis.aqtweaks.shield.PassiveShield;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumHand;
import net.minecraftforge.client.event.RenderSpecificHandEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** First person: an idle offhand shield is not drawn unless it is raised (plan 20261222-1730). */
@SideOnly(Side.CLIENT)
public final class PassiveShieldHandRender {

    @SubscribeEvent
    public void onRenderHand(RenderSpecificHandEvent event) {
        if (!ShieldConfig.enablePassiveShield || !ShieldConfig.hideIdleOffhandShield) return;
        if (event.getHand() != EnumHand.OFF_HAND) return;
        EntityPlayerSP player = Minecraft.getMinecraft().player;
        if (player == null) return;
        ItemStack stack = event.getItemStack();
        if (stack.isEmpty() || !PassiveShield.isShield(player, stack)) return;
        boolean raised = player.isHandActive() && player.getActiveHand() == EnumHand.OFF_HAND;
        if (!raised) event.setCanceled(true);
    }
}
