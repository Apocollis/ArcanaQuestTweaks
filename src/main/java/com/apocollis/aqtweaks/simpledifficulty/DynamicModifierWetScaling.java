package com.apocollis.aqtweaks.simpledifficulty;

import com.apocollis.aqtweaks.ArcanaQuestTweaksConfig;
import com.charles445.simpledifficulty.api.temperature.ITemperatureDynamicModifier;
import com.charles445.simpledifficulty.api.temperature.ITemperatureModifier;
import com.charles445.simpledifficulty.api.temperature.TemperatureRegistry;
import com.charles445.simpledifficulty.config.ModConfig;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fluids.IFluidBlock;

/**
 * Scales Simple Difficulty's flat {@code WetValue} (plain water and rain) by the dry temperature, so a neutral biome
 * cools a little in water instead of dropping toward freezing. Fluid blocks ({@code IFluidBlock}: hot springs, cold
 * fluids and every other {@code fluidTemperatures.json} entry) and any value other than the configured {@code WetValue}
 * are left exactly as Simple Difficulty computed them.
 *
 * <p>Registered after {@link DynamicModifierInsulation}, so {@code currentTemp} already includes indoor insulation.
 * {@code applyDynamicPlayerInfluence} is a pass-through so thermometers, the world readout and the player target agree.
 * Design: {@code docs/temperature.md}.
 */
public class DynamicModifierWetScaling implements ITemperatureDynamicModifier {

    public static final String NAME = "AQTweaksWetScaling";

    @Override
    public String getName() {
        return NAME;
    }

    @Override
    public float applyDynamicWorldInfluence(World world, BlockPos pos, float currentTemp) {
        if (world == null || pos == null) return currentTemp;
        ArcanaQuestTweaksConfig.SimpleDifficulty cfg = ArcanaQuestTweaksConfig.StaminaModuleConfig.simpleDifficulty;
        if (!cfg.wetScalingEnabled) return currentTemp;

        ITemperatureModifier wet = TemperatureRegistry.modifiers.get("Wet");
        if (wet == null) return currentTemp;
        float wetInfluence;
        try {
            wetInfluence = wet.getWorldInfluence(world, pos);
        } catch (Throwable t) {
            return currentTemp;
        }
        // Only the flat WetValue (water or rain). Positive and fluid-override values keep their fixed numbers.
        if (wetInfluence >= 0.0f || wetInfluence != (float) ModConfig.server.temperature.wetValue) return currentTemp;
        if (world.getBlockState(pos).getBlock() instanceof IFluidBlock) return currentTemp;

        float dryTemp = currentTemp - wetInfluence;
        double scaled = WetScaling.wetValue(dryTemp,
                cfg.wetScalingNeutralMin, cfg.wetScalingNeutralMax, cfg.wetScalingNeutralValue,
                cfg.wetScalingColdThreshold, cfg.wetScalingColdValue, cfg.wetScalingColdCurvePower,
                cfg.wetScalingHotThreshold, cfg.wetScalingHotValue, cfg.wetScalingHotCurvePower);
        return dryTemp + (float) scaled;
    }

    @Override
    public float applyDynamicPlayerInfluence(EntityPlayer player, float currentTemp) {
        return currentTemp;
    }
}
