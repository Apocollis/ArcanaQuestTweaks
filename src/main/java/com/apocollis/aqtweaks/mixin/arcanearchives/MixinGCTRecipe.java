package com.apocollis.aqtweaks.mixin.arcanearchives;

import com.apocollis.aqtweaks.gamestages.GemCutterStageGate;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Gem Cutter's Table recipes added by CraftTweaker are plain {@code GCTRecipe}s whose {@code craftable} is always true
 * and which ignore {@code addCondition}. Gating the portal key recipes by Game Stage therefore happens here. The table's
 * container (server) and GUI (client) both call {@code craftable}.
 */
@Mixin(targets = "com.aranaira.arcanearchives.recipe.gct.GCTRecipe", remap = false)
public abstract class MixinGCTRecipe {

    @Shadow
    public abstract ItemStack getRecipeOutput();

    @Inject(method = "craftable(Lnet/minecraft/entity/player/EntityPlayer;Lnet/minecraft/tileentity/TileEntity;)Z",
            at = @At("HEAD"), cancellable = true, remap = false)
    private void aqtweaks$stageGate(EntityPlayer player, TileEntity tile, CallbackInfoReturnable<Boolean> cir) {
        if (GemCutterStageGate.locked(player, getRecipeOutput())) {
            cir.setReturnValue(false);
        }
    }
}
