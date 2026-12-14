package com.apocollis.aqtweaks.mixin.armor;

import com.apocollis.aqtweaks.armor.ArmorContext;
import com.apocollis.aqtweaks.armor.ArmorGear;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Hands entity context (enchant bonus armor, enchant mode) to the CombatRules mixin. See docs/armor.md. */
@Mixin(EntityLivingBase.class)
public abstract class MixinEntityLivingBaseArmor {

    @Inject(method = "applyArmorCalculations", at = @At("HEAD"))
    private void aqtweaks$armorBegin(DamageSource source, float damage, CallbackInfoReturnable<Float> cir) {
        ArmorGear.beginArmorStep((EntityLivingBase) (Object) this, source);
    }

    @Inject(method = "applyArmorCalculations", at = @At("RETURN"))
    private void aqtweaks$armorEnd(DamageSource source, float damage, CallbackInfoReturnable<Float> cir) {
        ArmorContext.clear();
    }

    @Inject(method = "applyPotionDamageCalculations", at = @At("HEAD"))
    private void aqtweaks$enchantBegin(DamageSource source, float damage, CallbackInfoReturnable<Float> cir) {
        ArmorGear.beginEnchantStep((EntityLivingBase) (Object) this, source);
    }

    @Inject(method = "applyPotionDamageCalculations", at = @At("RETURN"))
    private void aqtweaks$enchantEnd(DamageSource source, float damage, CallbackInfoReturnable<Float> cir) {
        ArmorContext.clear();
    }
}
