package com.apocollis.aqtweaks.thaumcraft.huntparty;

import com.apocollis.aqtweaks.ArcanaQuestTweaksConfig.CultHuntConfig;
import com.apocollis.aqtweaks.traders.TraderSchedule;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.World;

/** A player's Home Watch state in the player's persisted data (plan 20261223-0930), and the helpers shared with the cleansing hook. No Bewitchment types. */
public final class HomeWatchData {

    private static final String KEY = "aqtweaks_homewatch";

    private HomeWatchData() {}

    private static NBTTagCompound persisted(EntityPlayer player) {
        NBTTagCompound data = player.getEntityData();
        if (!data.hasKey(EntityPlayer.PERSISTED_NBT_TAG)) {
            data.setTag(EntityPlayer.PERSISTED_NBT_TAG, new NBTTagCompound());
        }
        return data.getCompoundTag(EntityPlayer.PERSISTED_NBT_TAG);
    }

    public static HomeWatchState load(EntityPlayer player) {
        NBTTagCompound c = persisted(player).getCompoundTag(KEY);
        HomeWatchState s = new HomeWatchState();
        HomeWatchState.Phase[] phases = HomeWatchState.Phase.values();
        s.phase = phases[Math.max(0, Math.min(phases.length - 1, c.getInteger("phase")))];
        s.queued = c.getBoolean("queued");
        s.windowEnd = c.getLong("windowEnd");
        s.raidEnd = c.getLong("raidEnd");
        s.arriveAt = c.hasKey("arriveAt") ? c.getLong("arriveAt") : -1L;
        s.cooldownUntilDay = c.getLong("cooldownUntilDay");
        s.chance = c.hasKey("chance") ? c.getInteger("chance") : -1;
        s.ritualDays = c.getInteger("ritualDays");
        s.graceUntil = c.getLong("graceUntil");
        return s;
    }

    public static void save(EntityPlayer player, HomeWatchState s) {
        NBTTagCompound c = new NBTTagCompound();
        c.setInteger("phase", s.phase.ordinal());
        c.setBoolean("queued", s.queued);
        c.setLong("windowEnd", s.windowEnd);
        c.setLong("raidEnd", s.raidEnd);
        c.setLong("arriveAt", s.arriveAt);
        c.setLong("cooldownUntilDay", s.cooldownUntilDay);
        c.setInteger("chance", s.chance);
        c.setInteger("ritualDays", s.ritualDays);
        c.setLong("graceUntil", s.graceUntil);
        persisted(player).setTag(KEY, c);
    }

    /** The overworld, whose clock Home Watch uses for every time and day (null before the server is up). */
    public static World overworld(EntityPlayer player) {
        MinecraftServer server = player.getServer();
        return server == null ? null : server.getWorld(0);
    }

    /** The world day of the overworld clock. */
    public static long today(World overworld) {
        return TraderSchedule.dayIndex(overworld.getWorldTime());
    }

    /** The text stamped on a raid's members for this owner. */
    public static String raidTag(EntityPlayer player) {
        return player.getUniqueID().toString();
    }

    /**
     * Called when the player performs a Bewitchment Curse Cleansing rite: burns a pending taglock and cancels the ritual
     * (the cooldown starts). Does nothing without a pending ritual or with the option off. Server side.
     */
    public static void cleansed(EntityPlayer player) {
        if (!(player instanceof EntityPlayerMP) || !CultHuntConfig.homeWatch.cleansingCancels) return;
        HomeWatchState s = load(player);
        if (s.phase != HomeWatchState.Phase.TAGLOCK) return;
        World ow = overworld(player);
        if (ow == null) return;
        s.ritualEnded(today(ow), CultHuntConfig.homeWatch.cooldownDays);
        save(player, s);
        if (CultHuntConfig.homeWatch.enableNotice) {
            player.sendMessage(new TextComponentTranslation("aqtweaks.homewatch.cleansed"));
        }
    }
}
