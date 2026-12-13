package com.apocollis.aqtweaks.mixin.thaumcraftfix;

import com.apocollis.aqtweaks.thaumcraft.ThaumcraftTriggerHooks;
import net.minecraft.world.biome.Biome;
import net.minecraftforge.common.BiomeDictionary;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.Redirect;
import thecodex6824.thaumcraftfix.common.event.CommonEventHandler;

/**
 * ThaumcraftFix's periodic discovery check ({@code onLivingTickLate}, every 200 ticks). It grants {@code m_finddesert}
 * for any {@code HOT} biome (savanna, mesa, jungle, Nether) and {@code m_deepdown} below Y 10. HOT is answered with the
 * real desert rule and the depth constant with the configured one; every other type check is untouched.
 */
@Mixin(value = CommonEventHandler.class, remap = false)
public abstract class MixinCommonEventHandler {

    @Redirect(method = "onLivingTickLate",
            at = @At(value = "INVOKE", target = "Lnet/minecraftforge/common/BiomeDictionary;hasType(Lnet/minecraft/world/biome/Biome;Lnet/minecraftforge/common/BiomeDictionary$Type;)Z", remap = false),
            remap = false)
    private static boolean aqtweaks$desertRule(Biome biome, BiomeDictionary.Type type) {
        return ThaumcraftTriggerHooks.hasType(biome, type);
    }

    @ModifyConstant(method = "onLivingTickLate", constant = @Constant(doubleValue = 10.0D), remap = false)
    private static double aqtweaks$deepDownDepth(double original) {
        return ThaumcraftTriggerHooks.deepDownMaxY(original);
    }
}
