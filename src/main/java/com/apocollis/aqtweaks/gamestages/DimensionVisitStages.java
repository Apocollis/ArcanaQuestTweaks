package com.apocollis.aqtweaks.gamestages;

import com.apocollis.aqtweaks.ArcanaQuestTweaksConfig;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;

import java.util.Map;

/**
 * Grants the {@code visited_<dim>} Game Stage when a player enters (or logs in or respawns inside) a tracked dimension.
 * The dimension to stage table is {@code Dimension Visit Stages} in {@code aqtweaks_gamestages.cfg}. Grants are silent
 * and synced once so the client sees the stage without a chat line.
 */
public final class DimensionVisitStages {

    private String[] sourceEntries;
    private Map<Integer, String> parsed = java.util.Collections.emptyMap();

    @SubscribeEvent
    public void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        grantFor(event.player, event.toDim);
    }

    @SubscribeEvent
    public void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        grantFor(event.player, event.player.dimension);
    }

    @SubscribeEvent
    public void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        grantFor(event.player, event.player.dimension);
    }

    private void grantFor(EntityPlayer player, int dimension) {
        ArcanaQuestTweaksConfig.GameStagesGeneral cfg = ArcanaQuestTweaksConfig.GameStagesModuleConfig.general;
        if (!cfg.enable || !cfg.enableDimensionVisitStages) {
            return;
        }
        if (!(player instanceof EntityPlayerMP) || player instanceof FakePlayer) {
            return;
        }
        String stage = stages(cfg.dimensionVisitStages).get(dimension);
        if (stage == null) {
            return;
        }
        AqGameStages.grantStage(player, stage, true);
    }

    private Map<Integer, String> stages(String[] entries) {
        if (entries != sourceEntries) {
            sourceEntries = entries;
            parsed = StageMaps.parseDimensions(entries);
        }
        return parsed;
    }
}
