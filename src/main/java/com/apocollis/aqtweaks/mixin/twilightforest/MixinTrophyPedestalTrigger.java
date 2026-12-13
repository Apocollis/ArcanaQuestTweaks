package com.apocollis.aqtweaks.mixin.twilightforest;

import com.apocollis.aqtweaks.gamestages.ProgressionTriggerHandler;
import net.minecraft.entity.player.EntityPlayerMP;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import twilightforest.advancements.TrophyPedestalTrigger;

/** Twilight Forest still calls this when a trophy is placed on the latent pedestal. */
@Mixin(value = TrophyPedestalTrigger.class, remap = false)
public abstract class MixinTrophyPedestalTrigger {

    @Inject(method = "trigger", at = @At("HEAD"))
    private void aqtweaks$trophyPlaced(EntityPlayerMP player, CallbackInfo ci) {
        ProgressionTriggerHandler.onTfTrophyPedestal(player);
    }
}
