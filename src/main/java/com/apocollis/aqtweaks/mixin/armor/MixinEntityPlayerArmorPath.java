package com.apocollis.aqtweaks.mixin.armor;

import com.apocollis.aqtweaks.armor.ArmorContext;
import com.apocollis.aqtweaks.armor.ArmorGear;
import com.apocollis.aqtweaks.shield.PassiveShield;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Armor on the player path. {@code EntityPlayer.damageEntity} does not run {@code applyArmorCalculations}: it calls
 * Forge's {@code ISpecialArmor.ArmorProperties.applyArmor}, which reduces the damage ({@code CombatRules}) and wears the
 * armor itself. This fills the armor context (the Protection bonus armor) for that call and hands the passive shield its
 * wear hooks, so players get the same armor rules as mobs (docs/armor.md, docs/combat.md).
 */
@Mixin(EntityPlayer.class)
public abstract class MixinEntityPlayerArmorPath {

    private static final String APPLY_ARMOR = "Lnet/minecraftforge/common/ISpecialArmor$ArmorProperties;applyArmor("
            + "Lnet/minecraft/entity/EntityLivingBase;Lnet/minecraft/util/NonNullList;Lnet/minecraft/util/DamageSource;D)F";

    @Inject(method = "damageEntity", at = @At(value = "INVOKE", target = APPLY_ARMOR))
    private void aqtweaks$armorBegin(DamageSource source, float damage, CallbackInfo ci) {
        EntityPlayer player = (EntityPlayer) (Object) this;
        ArmorGear.beginArmorStep(player, source);
        PassiveShield.beginArmorWear(player, damage);
    }

    @Inject(method = "damageEntity", at = @At(value = "INVOKE", target = APPLY_ARMOR, shift = At.Shift.AFTER))
    private void aqtweaks$armorEnd(DamageSource source, float damage, CallbackInfo ci) {
        ArmorContext.clear();
        PassiveShield.endArmorWear();
    }
}
