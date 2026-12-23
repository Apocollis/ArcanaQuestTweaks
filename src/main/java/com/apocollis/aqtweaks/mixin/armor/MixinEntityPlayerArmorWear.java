package com.apocollis.aqtweaks.mixin.armor;

import com.apocollis.aqtweaks.shield.PassiveShield;
import net.minecraft.entity.player.EntityPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Passive shield (plan 20261222-1730): while the passive reduction applied to the current hit, armor pieces lose
 * damage / divisor (5 by default) instead of damage / 4 durability and the shield takes the same share.
 */
@Mixin(EntityPlayer.class)
public abstract class MixinEntityPlayerArmorWear {

    @ModifyVariable(method = "damageArmor", at = @At("HEAD"), argsOnly = true)
    private float aqtweaks$passiveShieldWear(float damage) {
        return PassiveShield.onArmorWear((EntityPlayer) (Object) this, damage);
    }
}
