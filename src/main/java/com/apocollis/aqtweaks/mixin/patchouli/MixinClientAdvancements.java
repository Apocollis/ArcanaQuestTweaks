package com.apocollis.aqtweaks.mixin.patchouli;

import com.apocollis.aqtweaks.ArcanaQuestTweaksConfig;
import com.apocollis.aqtweaks.gamestages.AqGameStages;
import com.apocollis.aqtweaks.gamestages.ProgressionStageRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import vazkii.patchouli.client.base.ClientAdvancements;

/**
 * Patchouli asks {@code hasDone(advancement)} for entry locks, page locks and quest turn-ins. With vanilla advancements
 * disabled in this pack the answer is always false, so this answers it from Game Stages: {@code gamestage:<stage>} is
 * the stage itself, an advancement in {@code Advancement Aliases} is its aliased stages, and any other advancement is
 * treated as done unless {@code Treat Unmapped Advancements As Done} is off.
 */
@Mixin(value = ClientAdvancements.class, remap = false)
public abstract class MixinClientAdvancements {

    private static final String PREFIX = "gamestage:";

    @Inject(method = "hasDone", at = @At("HEAD"), cancellable = true)
    private static void aqtweaks$hasDone(String advancement, CallbackInfoReturnable<Boolean> cir) {
        ArcanaQuestTweaksConfig.PatchouliGeneral cfg = ArcanaQuestTweaksConfig.PatchouliModuleConfig.general;
        if (advancement == null || !cfg.enableGameStageGating) {
            return;
        }
        EntityPlayer player = Minecraft.getMinecraft().player;
        if (advancement.startsWith(PREFIX)) {
            cir.setReturnValue(player != null && AqGameStages.hasStage(player, advancement.substring(PREFIX.length()).trim()));
            return;
        }
        Boolean bridged = null;
        if (player != null) {
            try {
                bridged = ProgressionStageRegistry.hasBridgedAdvancement(player, new ResourceLocation(advancement));
            } catch (RuntimeException ignored) {
                // not a resource location: not aliased
            }
        }
        if (bridged != null) {
            cir.setReturnValue(bridged);
        } else if (cfg.treatUnmappedAdvancementsAsDone) {
            cir.setReturnValue(Boolean.TRUE);
        }
    }
}
