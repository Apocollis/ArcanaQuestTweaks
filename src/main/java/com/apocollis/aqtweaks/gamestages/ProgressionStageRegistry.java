package com.apocollis.aqtweaks.gamestages;

import com.apocollis.aqtweaks.ArcanaQuestTweaksConfig;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ResourceLocation;

import java.util.List;

/**
 * Cached view of the progression tables in {@code aqtweaks_gamestages.cfg} (Progression). The parsed rules are rebuilt
 * whenever Forge replaces a config array (a config reload), detected by reference.
 */
public final class ProgressionStageRegistry {

    private static Object[] sources;
    private static ProgressionRules parsed;

    private ProgressionStageRegistry() {}

    public static synchronized ProgressionRules rules() {
        ArcanaQuestTweaksConfig.GameStagesProgression c = ArcanaQuestTweaksConfig.GameStagesModuleConfig.progression;
        Object[] now = {c.killRules, c.obtainRules, c.consumeRules, c.eventRules, c.biomeRules, c.compositeRules,
                c.stagePrerequisites, c.advancementAliases, c.researchStageTriggers};
        if (parsed == null || !sameRefs(now, sources)) {
            sources = now;
            parsed = new ProgressionRules(c.killRules, c.obtainRules, c.consumeRules, c.eventRules, c.biomeRules,
                    c.compositeRules, c.stagePrerequisites, c.advancementAliases, c.researchStageTriggers);
        }
        return parsed;
    }

    public static boolean enabled() {
        return ArcanaQuestTweaksConfig.GameStagesModuleConfig.general.enable
                && ArcanaQuestTweaksConfig.GameStagesModuleConfig.progression.enable;
    }

    /**
     * Whether the player counts as having the advancement because they hold the stages it is aliased to, or null when
     * the advancement is not aliased (the caller then falls through to the mod's own check). Works on both sides.
     */
    public static Boolean hasBridgedAdvancement(EntityPlayer player, ResourceLocation advancement) {
        if (player == null || advancement == null || !enabled()) {
            return null;
        }
        List<String> stages = rules().advancements.get(advancement.toString());
        if (stages == null) {
            return null;
        }
        return AqGameStages.hasAllStages(player, stages);
    }

    private static boolean sameRefs(Object[] a, Object[] b) {
        if (b == null) {
            return false;
        }
        for (int i = 0; i < a.length; i++) {
            if (a[i] != b[i]) {
                return false;
            }
        }
        return true;
    }
}
