package com.apocollis.aqtweaks.gamestages;

import net.darkhax.gamestages.GameStageHelper;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.common.util.FakePlayer;

import java.util.Collection;

/**
 * The one Game Stages facade for Tweaks: the progression rules, the announcer, the stat bonuses, the research
 * bridge and the Gem Cutter gate go through it. Compile-hard on {@code gamestages} (a pack mod), so callers must
 * only run when {@code gamestages} is loaded; they are registered that way in {@code CommonProxy}.
 *
 * Server grants and removals are the only thing that mutates stages. Reads work on both sides: the server reads
 * the player's stage data, the client reads the synced copy.
 */
public final class AqGameStages {

    /** Depth of silent grants in progress; {@link StageAnnouncer} skips announcing while above zero. Server thread only. */
    private static int silentDepth;

    private AqGameStages() {}

    public static boolean isSilent() {
        return silentDepth > 0;
    }

    public static boolean hasStage(EntityPlayer player, String stage) {
        if (player == null || stage == null || stage.isEmpty()) {
            return false;
        }
        if (player.world != null && player.world.isRemote) {
            return GameStageHelper.clientHasStage(player, stage);
        }
        return GameStageHelper.hasStage(player, stage);
    }

    public static boolean hasAnyStage(EntityPlayer player, Collection<String> stages) {
        for (String stage : stages) {
            if (hasStage(player, stage)) {
                return true;
            }
        }
        return false;
    }

    public static boolean hasAllStages(EntityPlayer player, Collection<String> stages) {
        if (stages.isEmpty()) {
            return false;
        }
        for (String stage : stages) {
            if (!hasStage(player, stage)) {
                return false;
            }
        }
        return true;
    }

    /**
     * Grants the stage and syncs the player. Returns true only on a first grant. Fake players, client players and
     * blank names are ignored. {@code announce = false} suppresses the spine announcement (login catch-up).
     */
    public static boolean grantStage(EntityPlayer player, String stage, boolean announce) {
        if (!(player instanceof EntityPlayerMP) || player instanceof FakePlayer || stage == null || stage.isEmpty()) {
            return false;
        }
        EntityPlayerMP mp = (EntityPlayerMP) player;
        if (GameStageHelper.hasStage(mp, stage)) {
            return false;
        }
        if (!announce) {
            silentDepth++;
        }
        try {
            GameStageHelper.addStage(mp, stage);
        } finally {
            if (!announce) {
                silentDepth--;
            }
        }
        GameStageHelper.syncPlayer(mp);
        return true;
    }

    /** Removes the stage and syncs the player. Returns true only if the player held it. */
    public static boolean revokeStage(EntityPlayer player, String stage) {
        if (!(player instanceof EntityPlayerMP) || player instanceof FakePlayer || stage == null || stage.isEmpty()) {
            return false;
        }
        EntityPlayerMP mp = (EntityPlayerMP) player;
        if (!GameStageHelper.hasStage(mp, stage)) {
            return false;
        }
        GameStageHelper.removeStage(mp, stage);
        GameStageHelper.syncPlayer(mp);
        return true;
    }

    public static void sync(EntityPlayer player) {
        if (player instanceof EntityPlayerMP && !(player instanceof FakePlayer)) {
            GameStageHelper.syncPlayer((EntityPlayerMP) player);
        }
    }
}
