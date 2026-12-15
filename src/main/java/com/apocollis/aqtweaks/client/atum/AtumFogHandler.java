package com.apocollis.aqtweaks.client.atum;

import com.apocollis.aqtweaks.ArcanaQuestTweaksConfig;
import com.teammetallurgy.atum.world.WorldProviderAtum;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.Entity;
import net.minecraft.world.WorldProvider;
import net.minecraftforge.client.event.EntityViewRenderEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Client-only fog controller for the Atum dimension.
 * Replaces Atum's blinding exponential fog with clean, uniform linear fog across the dimension.
 * Keeps horizons, caves, and structures consistently clear and visible without any artificial darkening.
 */
@SideOnly(Side.CLIENT)
public class AtumFogHandler {

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onRenderFog(EntityViewRenderEvent.RenderFogEvent event) {
        Entity entity = event.getEntity();
        if (entity == null || entity.world == null) return;
        WorldProvider provider = entity.world.provider;
        if (!(provider instanceof WorldProviderAtum) && (provider == null || provider.getDimension() != 17)) {
            return;
        }
        if (!ArcanaQuestTweaksConfig.ClientModuleConfig.atumFog.disableUndergroundFog) {
            return;
        }

        GlStateManager.setFog(GlStateManager.FogMode.LINEAR);
        float farPlaneDistance = event.getFarPlaneDistance();

        if (event.getFogMode() < 0) {
            // Sky pass: clean linear sky fog, eliminating Atum's blinding yellow EXP fog
            GlStateManager.setFogStart(0.0F);
            GlStateManager.setFogEnd(farPlaneDistance);
        } else {
            // Terrain pass: the same clear-weather horizon in every weather and under every roof. The storm has no fog,
            // so there is nothing to snap at a doorway; visibility in a storm comes from the dust veil.
            float fogStart = farPlaneDistance * 0.75F;
            float fogEnd = farPlaneDistance;

            GlStateManager.setFogStart(fogStart);
            GlStateManager.setFogEnd(fogEnd);
        }
    }
}
