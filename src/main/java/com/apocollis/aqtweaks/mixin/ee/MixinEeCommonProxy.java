package com.apocollis.aqtweaks.mixin.ee;

import com.apocollis.aqtweaks.gamestages.ProgressionStageRegistry;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * End Expansion key blocks and guidebook pages call this. Their vanilla advancements are disabled in this pack, so the check is answered from the Game Stages aliased in
 * {@code Advancement Aliases}; an advancement with no alias falls through to the mod's own check.
 */
@Mixin(value = com.example.structure.proxy.CommonProxy.class, remap = false)
public abstract class MixinEeCommonProxy {

    @Inject(method = "doesPlayerHaveXAdvancement", at = @At("HEAD"), cancellable = true)
    private void aqtweaks$bridgeAdvancement(EntityPlayer player, ResourceLocation advancement, CallbackInfoReturnable<Boolean> cir) {
        Boolean bridged = ProgressionStageRegistry.hasBridgedAdvancement(player, advancement);
        if (bridged != null) {
            cir.setReturnValue(bridged);
        }
    }
}
