package com.apocollis.aqtweaks.mixin.twilightforest;

import com.apocollis.aqtweaks.gamestages.ProgressionTriggerHandler;
import net.minecraft.entity.player.EntityPlayerMP;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import twilightforest.advancements.StructureClearedTrigger;

/** Twilight Forest still calls this when a major feature is conquered, even with advancements disabled. */
@Mixin(value = StructureClearedTrigger.class, remap = false)
public abstract class MixinStructureClearedTrigger {

    @Inject(method = "trigger", at = @At("HEAD"))
    private void aqtweaks$structureCleared(EntityPlayerMP player, String structure, CallbackInfo ci) {
        ProgressionTriggerHandler.onTfStructureCleared(player, structure);
    }
}
