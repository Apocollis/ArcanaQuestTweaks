package com.apocollis.aqtweaks.traders;

import com.apocollis.aqtweaks.ArcanaQuestTweaksConfig;
import com.apocollis.aqtweaks.comfort.home.HomeRecord;
import com.apocollis.aqtweaks.comfort.home.HomeRegistry;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.entity.Entity;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.smileycorp.traders.common.entities.EntityTraderLlama;
import net.smileycorp.traders.common.entities.EntityWanderingTrader;

/**
 * Sends a loaded trader on its way once its expiry day arrives (see {@link TraderLifetime}). Every second a loaded world
 * checks its traders: one that is expired and not trading walks to a spot {@code traderWalkAwayMin..Max} blocks from its
 * home bed (or from where it stands when no home is near) and is removed when it is far enough, when no player is within
 * {@link #WATCH_RANGE}, or when the timeout passes. Orphaned expired llamas are removed. Server thread only.
 */
public final class TraderLeaving {

    private static final String LEAVE_START = "AQTraderLeaveStart";
    private static final String ORIGIN_X = "AQTraderOriginX";
    private static final String ORIGIN_Z = "AQTraderOriginZ";
    private static final String DEST = "AQTraderDest";
    private static final double WATCH_RANGE = 16.0D;
    private static final double HOME_SEARCH = 96.0D;

    @SubscribeEvent
    public void onWorldTick(TickEvent.WorldTickEvent event) {
        World world = event.world;
        if (event.phase != TickEvent.Phase.END || world.isRemote
                || !ArcanaQuestTweaksConfig.TradersConfig.enableTraderLifetime
                || world.getTotalWorldTime() % 20L != 0L) {
            return;
        }
        long today = TraderSchedule.dayIndex(world.getWorldTime());
        List<Entity> snapshot = new ArrayList<>(world.loadedEntityList);
        for (Entity entity : snapshot) {
            if (entity.isDead) {
                continue;
            }
            if (entity instanceof EntityWanderingTrader) {
                checkTrader(world, (EntityWanderingTrader) entity, today);
            } else if (entity instanceof EntityTraderLlama) {
                checkLlama((EntityTraderLlama) entity, today);
            }
        }
    }

    private static boolean expired(Entity entity, long today) {
        NBTTagCompound data = entity.getEntityData();
        return data.hasKey(TraderLifetime.EXPIRE) && TraderSchedule.expiredDays(data.getLong(TraderLifetime.EXPIRE), today);
    }

    private static void checkLlama(EntityTraderLlama llama, long today) {
        if (expired(llama, today) && !(llama.getLeashHolder() instanceof EntityWanderingTrader)) {
            llama.setDead();
        }
    }

    private static void checkTrader(World world, EntityWanderingTrader trader, long today) {
        if (!expired(trader, today) || trader.isTrading()) {
            return;
        }
        if (!ArcanaQuestTweaksConfig.TradersConfig.enableTraderWalkAway) {
            remove(world, trader);
            return;
        }
        NBTTagCompound data = trader.getEntityData();
        long now = world.getTotalWorldTime();
        if (!data.hasKey(LEAVE_START)) {
            BlockPos origin = origin(world, trader);
            data.setLong(LEAVE_START, now);
            data.setInteger(ORIGIN_X, origin.getX());
            data.setInteger(ORIGIN_Z, origin.getZ());
            BlockPos dest = destination(world, origin.getX() + 0.5D, origin.getZ() + 0.5D);
            if (dest != null) {
                data.setIntArray(DEST, new int[] {dest.getX(), dest.getY(), dest.getZ()});
            }
        }
        double ox = data.getInteger(ORIGIN_X) + 0.5D;
        double oz = data.getInteger(ORIGIN_Z) + 0.5D;
        double dx = trader.posX - ox;
        double dz = trader.posZ - oz;
        boolean far = TraderSchedule.awayEnough(dx * dx + dz * dz, ArcanaQuestTweaksConfig.TradersConfig.traderWalkAwayMin);
        boolean timedOut = now - data.getLong(LEAVE_START) >= ArcanaQuestTweaksConfig.TradersConfig.traderWalkAwayTimeoutTicks;
        boolean unwatched = world.getClosestPlayerToEntity(trader, WATCH_RANGE) == null;
        if (far || timedOut || unwatched) {
            remove(world, trader);
            return;
        }
        int[] dest = data.getIntArray(DEST);
        if (dest.length == 3) {
            trader.setWanderTarget(new BlockPos(dest[0], dest[1], dest[2]));
            trader.getNavigator().tryMoveToXYZ(dest[0] + 0.5D, dest[1], dest[2] + 0.5D, 1.0D);
        }
    }

    /** Nearest home bed in the trader's dimension within {@link #HOME_SEARCH} blocks, else the trader's own spot. */
    private static BlockPos origin(World world, EntityWanderingTrader trader) {
        BlockPos best = null;
        double bestSq = HOME_SEARCH * HOME_SEARCH;
        for (HomeRecord record : HomeRegistry.records()) {
            if (record.dimension != world.provider.getDimension()) {
                continue;
            }
            double sq = record.bed.distanceSqToCenter(trader.posX, trader.posY, trader.posZ);
            if (sq < bestSq) {
                bestSq = sq;
                best = record.bed;
            }
        }
        return best != null ? best : new BlockPos(trader);
    }

    /** A loaded spot {@code Min..Max} blocks from the origin, or null when four tries find none loaded. */
    private static BlockPos destination(World world, double ox, double oz) {
        int min = ArcanaQuestTweaksConfig.TradersConfig.traderWalkAwayMin;
        int max = Math.max(min, ArcanaQuestTweaksConfig.TradersConfig.traderWalkAwayMax);
        for (int i = 0; i < 4; i++) {
            double angle = world.rand.nextDouble() * Math.PI * 2.0D;
            double dist = min + world.rand.nextDouble() * (max - min);
            BlockPos column = new BlockPos(ox + Math.cos(angle) * dist, 0, oz + Math.sin(angle) * dist);
            if (!world.isBlockLoaded(column)) {
                continue;
            }
            int y = world.getHeight(column).getY();
            return new BlockPos(column.getX(), Math.max(y, 1), column.getZ());
        }
        return null;
    }

    private static void remove(World world, EntityWanderingTrader trader) {
        for (EntityTraderLlama llama : world.getEntitiesWithinAABB(EntityTraderLlama.class, trader.getEntityBoundingBox().grow(24.0D))) {
            if (llama.getLeashHolder() == trader || llama.getLeashHolder() == null) {
                llama.setDead();
            }
        }
        trader.setDead();
    }
}
