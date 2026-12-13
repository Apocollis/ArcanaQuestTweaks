package com.apocollis.aqtweaks.mixin.arcanearchives;

import com.apocollis.aqtweaks.gamestages.GemCutterStageGate;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The Gem Cutter's Table output slot (anonymous slot 1 of {@code ContainerGemCuttersTable}). When the player cannot take
 * the output, tell them on the server if a Game Stage is the reason. {@code MixinGCTRecipe} does the blocking.
 */
@Mixin(targets = "com.aranaira.arcanearchives.inventory.ContainerGemCuttersTable$1", remap = false)
public abstract class MixinGCTOutputSlot {

    @Inject(method = "func_82869_a(Lnet/minecraft/entity/player/EntityPlayer;)Z", at = @At("RETURN"), remap = false)
    private void aqtweaks$notifyStageLock(EntityPlayer player, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ()) {
            GemCutterStageGate.notifyLocked(player, ((Slot) (Object) this).getStack());
        }
    }
}
