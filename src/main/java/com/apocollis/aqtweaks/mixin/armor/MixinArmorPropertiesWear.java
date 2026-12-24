package com.apocollis.aqtweaks.mixin.armor;

import com.apocollis.aqtweaks.shield.PassiveShield;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/**
 * Forge's armor step wears every {@code ItemArmor} piece by {@code max(1, damage / 4)} (the 4.0 constant in
 * {@code applyArmor}). While the passive shield took the hit that divisor is the configured one (5 by default), so each
 * piece loses damage / 5 and the shield loses the same share (docs/combat.md). {@code ISpecialArmor} items keep their own
 * wear rules. A Forge class: {@code remap = false}.
 */
@Mixin(targets = "net.minecraftforge.common.ISpecialArmor$ArmorProperties", remap = false)
public abstract class MixinArmorPropertiesWear {

    @ModifyConstant(method = "applyArmor", constant = @Constant(doubleValue = 4.0D))
    private static double aqtweaks$wearDivisor(double vanilla) {
        return PassiveShield.armorWearDivisor(vanilla);
    }
}
