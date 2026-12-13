package com.apocollis.aqtweaks.gamestages;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import thaumcraft.api.capabilities.ThaumcraftCapabilities;
import thaumcraft.api.research.ResearchEvent;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Research to stage, the reverse of {@link StageResearchBridge}: completing a Thaumcraft research in
 * {@code Research Stage Triggers} (default {@code UNLOCKALCHEMY=awakened}) grants the stage.
 *
 * <p>{@code ResearchEvent.Research} is posted at the start of every research advance, before anything changes, and it
 * fires once per stage of the research. So the event only queues the player; the completion check
 * ({@code knowsResearchStrict}) runs at the end of the same server tick, when the advance has finished. Players who
 * already finished the research are granted silently on login.
 */
public final class ResearchStageTriggers {

    private final Set<UUID> queued = new LinkedHashSet<>();
    private final List<EntityPlayerMP> pending = new ArrayList<>();

    @SubscribeEvent
    public void onResearch(ResearchEvent.Research event) {
        if (!(event.getPlayer() instanceof EntityPlayerMP) || event.getPlayer() instanceof FakePlayer
                || !ProgressionStageRegistry.enabled()) {
            return;
        }
        EntityPlayerMP player = (EntityPlayerMP) event.getPlayer();
        if (ProgressionStageRegistry.rules().research.containsKey(event.getResearchKey()) && queued.add(player.getUniqueID())) {
            pending.add(player);
        }
    }

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || pending.isEmpty()) {
            return;
        }
        List<EntityPlayerMP> drain = new ArrayList<>(pending);
        pending.clear();
        queued.clear();
        for (EntityPlayerMP player : drain) {
            if (!player.hasDisconnected()) {
                grantCompleted(player, true);
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.player instanceof EntityPlayerMP && !(event.player instanceof FakePlayer) && ProgressionStageRegistry.enabled()) {
            grantCompleted((EntityPlayerMP) event.player, false);
        }
    }

    private static void grantCompleted(EntityPlayerMP player, boolean announce) {
        for (Map.Entry<String, List<String>> e : ProgressionStageRegistry.rules().research.entrySet()) {
            if (ThaumcraftCapabilities.knowsResearchStrict(player, e.getKey())) {
                for (String stage : e.getValue()) {
                    AqGameStages.grantStage(player, stage, announce);
                }
            }
        }
    }
}
