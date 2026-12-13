package com.apocollis.aqtweaks.mixin;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.tileentity.TileEntityEndGateway;
import net.minecraftforge.fml.common.Loader;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A player teleporting through an End gateway grants the stage mapped to {@code @end_gateway} (End Expansion's
 * {@code enter_end_gateway} advancement alias). No Game Stages import: the call is made only when it is loaded.
 */
@Mixin(TileEntityEndGateway.class)
public abstract class MixinTileEntityEndGateway {

    @Inject(method = "teleportEntity", at = @At("RETURN"))
    private void aqtweaks$gatewayUsed(Entity entity, CallbackInfo ci) {
        if (entity instanceof EntityPlayerMP && !entity.world.isRemote && Loader.isModLoaded("gamestages")) {
            com.apocollis.aqtweaks.gamestages.ProgressionTriggerHandler.onEndGatewayTeleport((EntityPlayerMP) entity);
        }
    }
}
