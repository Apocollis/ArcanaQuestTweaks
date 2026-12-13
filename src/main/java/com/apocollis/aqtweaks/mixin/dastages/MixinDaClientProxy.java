package com.apocollis.aqtweaks.mixin.dastages;

import com.apocollis.aqtweaks.gamestages.ProgressionStageRegistry;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The client copy of the Dungeon Additions check. Their vanilla advancements are disabled in this pack, so the check is answered from the Game Stages aliased in
 * {@code Advancement Aliases}; an advancement with no alias falls through to the mod's own check.
 */
@Mixin(value = com.dungeon_additions.da.proxy.ClientProxy.class, remap = false)
public abstract class MixinDaClientProxy {

    @Inject(method = "doesPlayerHaveXAdvancement", at = @At("HEAD"), cancellable = true)
    private void aqtweaks$bridgeAdvancement(EntityPlayer player, ResourceLocation advancement, CallbackInfoReturnable<Boolean> cir) {
        Boolean bridged = ProgressionStageRegistry.hasBridgedAdvancement(player, advancement);
        if (bridged != null) {
            cir.setReturnValue(bridged);
        }
    }
}
