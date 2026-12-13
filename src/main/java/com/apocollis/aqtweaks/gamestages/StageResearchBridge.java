package com.apocollis.aqtweaks.gamestages;

import com.apocollis.aqtweaks.ArcanaQuestTweaksConfig;
import net.darkhax.gamestages.GameStageHelper;
import net.darkhax.gamestages.event.GameStageEvent;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import thaumcraft.api.ThaumcraftApi;
import thaumcraft.api.capabilities.IPlayerKnowledge;
import thaumcraft.api.capabilities.ThaumcraftCapabilities;

import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Game Stage to Thaumcraft research bridge. Holding a stage grants the research keys mapped to it in
 * {@code Stage To Thaumcraft Research} ({@code aqtweaks_gamestages.cfg}), usually hidden {@code !} keys: on login for
 * stages the player already has, and live on {@link GameStageEvent.Added}. Removing a stage removes the keys only when
 * {@code Revoke Research On Stage Removed} is on. Registered by {@code CommonProxy} only when both mods are loaded.
 */
public final class StageResearchBridge {

    private static final Logger LOG = LogManager.getLogger("AQTweaks-GameStages");

    private String[] sourceEntries;
    private Map<String, List<String>> parsed = Collections.emptyMap();

    @SubscribeEvent
    public void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        EntityPlayerMP player = server(event.player);
        if (player == null || !enabled()) {
            return;
        }
        boolean changed = false;
        for (Map.Entry<String, List<String>> e : mappings().entrySet()) {
            if (GameStageHelper.hasStage(player, e.getKey())) {
                changed |= grant(player, e.getValue());
            }
        }
        if (changed) {
            sync(player);
        }
    }

    @SubscribeEvent
    public void onStageAdded(GameStageEvent.Added event) {
        EntityPlayerMP player = server(event.getEntityPlayer());
        if (player == null || !enabled()) {
            return;
        }
        List<String> keys = mappings().get(event.getStageName());
        if (keys != null && grant(player, keys)) {
            sync(player);
        }
    }

    @SubscribeEvent
    public void onStageRemoved(GameStageEvent.Removed event) {
        EntityPlayerMP player = server(event.getEntityPlayer());
        if (player == null || !enabled()
                || !ArcanaQuestTweaksConfig.GameStagesModuleConfig.general.revokeResearchOnStageRemoved) {
            return;
        }
        List<String> keys = mappings().get(event.getStageName());
        if (keys == null) {
            return;
        }
        IPlayerKnowledge knowledge = ThaumcraftCapabilities.getKnowledge(player);
        boolean changed = false;
        for (String key : keys) {
            changed |= knowledge.removeResearch(key);
        }
        if (changed) {
            sync(player);
        }
    }

    /** Returns true when at least one key was newly granted. */
    private static boolean grant(EntityPlayerMP player, List<String> keys) {
        boolean changed = false;
        for (String key : keys) {
            if (ThaumcraftCapabilities.knowsResearchStrict(player, key)) {
                continue;
            }
            ThaumcraftApi.internalMethods.completeResearch(player, key);
            if (ThaumcraftCapabilities.knowsResearchStrict(player, key)) {
                changed = true;
            } else {
                LOG.warn("Research '{}' was not granted to {} (a parent research is missing, or a listener cancelled it).",
                        key, player.getName());
            }
        }
        return changed;
    }

    private static void sync(EntityPlayerMP player) {
        ThaumcraftCapabilities.getKnowledge(player).sync(player);
    }

    private static EntityPlayerMP server(EntityPlayer player) {
        if (!(player instanceof EntityPlayerMP) || player instanceof FakePlayer) {
            return null;
        }
        return (EntityPlayerMP) player;
    }

    private static boolean enabled() {
        ArcanaQuestTweaksConfig.GameStagesGeneral cfg = ArcanaQuestTweaksConfig.GameStagesModuleConfig.general;
        return cfg.enable && cfg.enableStageResearchBridge;
    }

    private Map<String, List<String>> mappings() {
        String[] entries = ArcanaQuestTweaksConfig.GameStagesModuleConfig.general.stageToThaumcraftResearch;
        if (entries != sourceEntries) {
            sourceEntries = entries;
            parsed = StageMaps.parseMulti(entries);
        }
        return parsed;
    }
}
