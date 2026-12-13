package com.apocollis.aqtweaks.mixin.thaumcraft;

import com.apocollis.aqtweaks.thaumcraft.ThaumcraftTriggerHooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import thaumcraft.common.config.ConfigResearch;

/**
 * Thaumcraft's periodic research check ({@code checkPeriodicStuff}) grants {@code m_deepdown} below Y 10, and
 * ThaumcraftFix repeats the same test (see {@code MixinCommonEventHandler}); both must use the same depth, so both read
 * {@code deepDownMaxY}. Y 10 is the only {@code double 10.0} in the method.
 */
@Mixin(value = ConfigResearch.class, remap = false)
public abstract class MixinConfigResearchDeepDown {

    @ModifyConstant(method = "checkPeriodicStuff", constant = @Constant(doubleValue = 10.0D), remap = false)
    private static double aqtweaks$deepDownDepth(double original) {
        return ThaumcraftTriggerHooks.deepDownMaxY(original);
    }
}
