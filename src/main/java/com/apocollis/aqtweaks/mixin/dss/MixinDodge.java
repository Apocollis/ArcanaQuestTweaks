package com.apocollis.aqtweaks.mixin.dss;

import com.apocollis.aqtweaks.ArcanaQuestTweaksConfig.DssWeaponConfig;
import dynamicswordskills.skills.Dodge;
import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.player.EntityPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * DSS Dodge no longer reads the movement keys: its double tap overlapped Elenai's dodge and fired both. The skill now
 * only powers Slip Strike. {@code Dodge Uses Movement Keys} restores the stock behaviour.
 */
@Mixin(value = Dodge.class, remap = false)
public abstract class MixinDodge {

    @Inject(method = "isKeyListener", at = @At("HEAD"), cancellable = true)
    private void aqtweaks$noMovementKeys(Minecraft mc, KeyBinding key, CallbackInfoReturnable<Boolean> cir) {
        if (!DssWeaponConfig.dodgeUsesMovementKeys) cir.setReturnValue(false);
    }

    @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
    private void aqtweaks$noKeyActivation(Minecraft mc, KeyBinding key, EntityPlayer player,
            CallbackInfoReturnable<Boolean> cir) {
        if (!DssWeaponConfig.dodgeUsesMovementKeys) cir.setReturnValue(false);
    }
}
