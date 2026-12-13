package com.apocollis.aqtweaks.gamestages;

import com.apocollis.aqtweaks.ArcanaQuestTweaksConfig;
import com.apocollis.aqtweaks.stamina.StaminaMaxSync;
import com.elenai.elenaidodge2.api.FeathersHelper;
import com.elenai.elenaidodge2.api.MaxFeathersEvent;
import net.darkhax.gamestages.event.GameStageEvent;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.util.Map;

/**
 * Max stamina while a stage is held ({@code Stage Feather Bonuses}: stage to half-feathers, 2 = one feather). A
 * contributor on {@code MaxFeathersEvent}, recomputed from the stages held (nothing stored). After a stage is added or
 * removed the maximum is pushed through {@code StaminaMaxSync.sync}, and a gain also fills the new sockets.
 */
public final class StageFeatherBonuses {

    private String[] sourceLines;
    private Map<String, Integer> parsed = new java.util.HashMap<>();

    @SubscribeEvent
    public void onMaxFeathers(MaxFeathersEvent event) {
        EntityPlayer player = event.getPlayer();
        if (player == null || !ProgressionStageRegistry.enabled()) {
            return;
        }
        int bonus = bonusFor(player);
        if (bonus <= 0) {
            return;
        }
        int room = event.getAbsoluteMaximum() - event.getMaximum();
        if (room > 0) {
            event.addMaximum(Math.min(bonus, room));
        }
    }

    @SubscribeEvent
    public void onStageAdded(GameStageEvent.Added event) {
        changed(event.getEntityPlayer(), event.getStageName(), true);
    }

    @SubscribeEvent
    public void onStageRemoved(GameStageEvent.Removed event) {
        changed(event.getEntityPlayer(), event.getStageName(), false);
    }

    private void changed(EntityPlayer base, String stage, boolean gained) {
        if (!(base instanceof EntityPlayerMP) || base instanceof FakePlayer || !ProgressionStageRegistry.enabled()) {
            return;
        }
        Integer amount = bonuses().get(stage);
        if (amount == null || amount == 0) {
            return;
        }
        EntityPlayerMP player = (EntityPlayerMP) base;
        StaminaMaxSync.sync(player);
        if (gained && amount > 0) {
            FeathersHelper.increaseFeathers(player, amount);
        }
    }

    private int bonusFor(EntityPlayer player) {
        int total = 0;
        for (Map.Entry<String, Integer> e : bonuses().entrySet()) {
            if (e.getValue() > 0 && AqGameStages.hasStage(player, e.getKey())) {
                total += e.getValue();
            }
        }
        return total;
    }

    private Map<String, Integer> bonuses() {
        String[] lines = ArcanaQuestTweaksConfig.GameStagesModuleConfig.progression.stageFeatherBonuses;
        if (lines != sourceLines) {
            sourceLines = lines;
            parsed = StageMaps.parseInts(lines);
        }
        return parsed;
    }
}
