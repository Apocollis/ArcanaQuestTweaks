package com.apocollis.aqtweaks.mixin.thaumcraft;

import com.apocollis.aqtweaks.ArcanaQuestTweaksConfig;
import com.apocollis.aqtweaks.thaumcraft.VisBatteryCharge;
import net.minecraft.block.state.IBlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import thaumcraft.common.blocks.devices.BlockVisBattery;

/**
 * Portable Vis Battery: the dropped and picked item carries the charge as its damage. Common list. The creative-tab
 * charged battery is {@link MixinBlockVisBatteryCreative} (client list): its target is client-only.
 */
@Mixin(value = BlockVisBattery.class, remap = false)
public abstract class MixinBlockVisBattery {

    @Inject(method = "func_180651_a", at = @At("HEAD"), cancellable = true)
    private void aqtweaks$dropCharge(IBlockState state, CallbackInfoReturnable<Integer> cir) {
        if (!ArcanaQuestTweaksConfig.ThaumcraftConfig.portableVisBatteryCharge) return;
        cir.setReturnValue(VisBatteryCharge.damageFor(state.getValue(BlockVisBattery.CHARGE)));
    }
}
