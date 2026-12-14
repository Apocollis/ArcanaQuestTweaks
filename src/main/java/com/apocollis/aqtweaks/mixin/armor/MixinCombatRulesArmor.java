package com.apocollis.aqtweaks.mixin.armor;

import com.apocollis.aqtweaks.ArcanaQuestTweaksConfig;
import com.apocollis.aqtweaks.armor.ArmorContext;
import com.apocollis.aqtweaks.armor.ArmorMath;
import net.minecraft.util.CombatRules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Replaces the Universal Tweaks armor curve. See docs/armor.md. */
@Mixin(CombatRules.class)
public abstract class MixinCombatRulesArmor {

    @Inject(method = "getDamageAfterAbsorb", at = @At("HEAD"), cancellable = true)
    private static void aqtweaks$absorb(float damage, float totalArmor, float toughness, CallbackInfoReturnable<Float> cir) {
        if (!ArcanaQuestTweaksConfig.ArmorModuleConfig.enable) return;
        float cap = (float) ArcanaQuestTweaksConfig.ArmorModuleConfig.armorCap;
        float tcap = (float) ArcanaQuestTweaksConfig.ArmorModuleConfig.toughnessCap;
        float armor = ArmorMath.clamp((float) (totalArmor + ArmorContext.get().bonusArmor), cap);
        cir.setReturnValue(ArmorMath.reduce(damage, armor, ArmorMath.clamp(toughness, tcap)));
    }

    @Inject(method = "getDamageAfterMagicAbsorb", at = @At("HEAD"), cancellable = true)
    private static void aqtweaks$magic(float damage, float enchant, CallbackInfoReturnable<Float> cir) {
        if (!ArcanaQuestTweaksConfig.ArmorModuleConfig.enable) return;
        switch (ArmorContext.get().enchantMode) {
            case ArmorContext.ARMOR_SCALED:
                cir.setReturnValue(damage);
                break;
            case ArmorContext.BYPASS:
                cir.setReturnValue(damage * ArmorMath.bypassFactor(enchant, ArcanaQuestTweaksConfig.ArmorModuleConfig.bypassReductionPerPoint));
                break;
            default:
                break;
        }
    }
}
