package com.apocollis.aqtweaks.thaumcraft;

import com.apocollis.aqtweaks.ArcanaQuestTweaksConfig;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.biome.Biome;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import java.util.Set;
import thaumcraft.api.capabilities.IPlayerKnowledge;
import thaumcraft.api.capabilities.ThaumcraftCapabilities;

/**
 * Pack discovery flags beyond Thaumcraft's own: one per biome group, one per listed dimension, and the deeper-than-deep
 * depth. Every 200 ticks per player (server) the flags the player does not have yet are tested and granted with
 * Thaumcraft's own presentation (research flag, sync, dark-purple action-bar line). The flags are plain research keys, so any research
 * stage can list them under {@code required_research}; the {@code m_} prefix gives the requirement list a map icon.
 */
public final class ThaumcraftTriggerTick {

    private static final int INTERVAL = 200;

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.world.isRemote || !(event.player instanceof EntityPlayerMP)
                || (event.player.ticksExisted + event.player.getEntityId()) % INTERVAL != 0) {
            return;
        }
        EntityPlayerMP player = (EntityPlayerMP) event.player;
        IPlayerKnowledge knowledge = ThaumcraftCapabilities.getKnowledge(player);
        if (knowledge == null) {
            return;
        }
        int dim = player.dimension;
        for (String entry : ArcanaQuestTweaksConfig.ThaumcraftConfig.dimensionTriggers) {
            int eq = entry.indexOf('=');
            if (eq > 0 && parse(entry.substring(0, eq).trim()) == dim) {
                grant(player, knowledge, entry.substring(eq + 1).trim());
            }
        }
        if (ArcanaQuestTweaksConfig.ThaumcraftConfig.enableDeeperTrigger
                && DepthTrigger.deeper(dim, player.posY, ArcanaQuestTweaksConfig.ThaumcraftConfig.deeperMaxY)) {
            grant(player, knowledge, "m_aq_deeper");
        }
        if (ArcanaQuestTweaksConfig.ThaumcraftConfig.enableBiomeGroupTriggers && !excluded(dim)) {
            Biome biome = player.world.getBiome(player.getPosition());
            if (biome.getRegistryName() != null && "jeid".equals(biome.getRegistryName().getNamespace())) {
                return;
            }
            Set<String> types = null;
            for (String id : ArcanaQuestTweaksConfig.ThaumcraftConfig.enabledBiomeGroups) {
                BiomeGroups group = BiomeGroups.byId(id.trim());
                if (group == null || knowledge.isResearchKnown(group.key)) {
                    continue;
                }
                if (types == null) {
                    types = ThaumcraftTriggerHooks.typeNames(biome);
                }
                if (group.matches(types)) {
                    grant(player, knowledge, group.key);
                }
            }
        }
    }

    private static boolean excluded(int dimension) {
        for (int d : ArcanaQuestTweaksConfig.ThaumcraftConfig.biomeGroupExcludedDimensions) {
            if (d == dimension) {
                return true;
            }
        }
        return false;
    }

    private static int parse(String s) {
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            return Integer.MIN_VALUE;
        }
    }

    private static void grant(EntityPlayerMP player, IPlayerKnowledge knowledge, String key) {
        if (knowledge.isResearchKnown(key)) {
            return;
        }
        knowledge.addResearch(key);
        knowledge.sync(player);
        TextComponentTranslation line = new TextComponentTranslation("got." + key);
        line.getStyle().setColor(TextFormatting.DARK_PURPLE);
        player.sendStatusMessage(line, true);
    }
}
