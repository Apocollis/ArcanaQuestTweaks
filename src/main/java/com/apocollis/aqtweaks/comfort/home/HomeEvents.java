package com.apocollis.aqtweaks.comfort.home;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.player.PlayerSetSpawnEvent;
import net.minecraftforge.event.entity.player.PlayerWakeUpEvent;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.event.world.ExplosionEvent;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/**
 * Forge event wiring for player homes: establish on sleeping or setting spawn at a bed, remove when the owner
 * sets spawn elsewhere, dirty marking on block changes, and the fill tick. Server only.
 */
public final class HomeEvents {

    @SubscribeEvent
    public void onWorldLoad(WorldEvent.Load event) {
        World world = event.getWorld();
        if (!world.isRemote && world.provider.getDimension() == 0) {
            HomeRegistry.load(world);
        }
    }

    @SubscribeEvent
    public void onWorldUnload(WorldEvent.Unload event) {
        World world = event.getWorld();
        if (!world.isRemote && world.provider.getDimension() == 0) {
            HomeRegistry.clear();
        }
    }

    // ----- temporary diagnostics (Hay Bed does not register a home; remove or demote once found) ------------------
    // Probes only: they never change an event. [Home] lines in latest.log show which step is missing.

    private static final org.apache.logging.log4j.Logger LOG = org.apache.logging.log4j.LogManager.getLogger("AQTweaks-Home");

    private static String describe(World world, BlockPos pos) {
        if (pos == null) {
            return "null";
        }
        if (!world.isBlockLoaded(pos)) {
            return pos.getX() + " " + pos.getY() + " " + pos.getZ() + " (not loaded)";
        }
        net.minecraft.block.state.IBlockState state = world.getBlockState(pos);
        return pos.getX() + " " + pos.getY() + " " + pos.getZ() + " " + state.getBlock().getRegistryName()
                + " isBed=" + HomeBeds.isBed(world, pos);
    }

    /** First to see the sleep attempt: the block, and what Somnia or another mod decided. */
    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public void probeSleep(net.minecraftforge.event.entity.player.PlayerSleepInBedEvent event) {
        EntityPlayer player = event.getEntityPlayer();
        if (valid(player)) {
            LOG.info("[Home] sleep attempt by {} at {} result={}", player.getName(), describe(player.world, event.getPos()),
                    event.getResultStatus());
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST, receiveCanceled = true)
    public void probeSetSpawnFirst(PlayerSetSpawnEvent event) {
        EntityPlayer player = event.getEntityPlayer();
        if (valid(player)) {
            LOG.info("[Home] setSpawn seen for {}: new spawn {} (forced={})", player.getName(),
                    describe(player.world, event.getNewSpawn()), event.isForced());
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public void probeSetSpawnLast(PlayerSetSpawnEvent event) {
        EntityPlayer player = event.getEntityPlayer();
        if (valid(player)) {
            LOG.info("[Home] setSpawn end for {}: canceled={} record={}", player.getName(), event.isCanceled(),
                    HomeRegistry.recordOf(player.getUniqueID()) != null);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST, receiveCanceled = true)
    public void probeWake(PlayerWakeUpEvent event) {
        EntityPlayer player = event.getEntityPlayer();
        if (valid(player)) {
            LOG.info("[Home] wake by {}: bed location {} (wakeImmediately={}, updateWorld={}, setSpawn={})",
                    player.getName(), describe(player.world, player.getBedLocation(player.world.provider.getDimension())),
                    event.wakeImmediately(), event.updateWorld(), event.shouldSetSpawn());
        }
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public void onSetSpawn(PlayerSetSpawnEvent event) {
        EntityPlayer player = event.getEntityPlayer();
        if (!valid(player)) {
            return;
        }
        BlockPos spawn = event.getNewSpawn();
        World world = player.world;
        if (spawn != null && world.isBlockLoaded(spawn) && HomeBeds.isBed(world, spawn)) {
            LOG.info("[Home] establishing a home for {} at {}", player.getName(), describe(world, spawn));
            HomeRegistry.establish(world, player, spawn);
        } else {
            LOG.info("[Home] setSpawn for {} is not a bed ({}): removing their home", player.getName(), describe(world, spawn));
            // Spawn cleared or moved to something that is not a bed: no longer their home.
            HomeRegistry.removeOwner(player.getUniqueID());
        }
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public void onWake(PlayerWakeUpEvent event) {
        EntityPlayer player = event.getEntityPlayer();
        if (!valid(player)) {
            return;
        }
        World world = player.world;
        BlockPos bed = player.getBedLocation(world.provider.getDimension());
        LOG.info("[Home] onWake for {}: bed location {}", player.getName(), describe(world, bed));
        if (bed != null && world.isBlockLoaded(bed) && HomeBeds.isBed(world, bed)) {
            HomeRegistry.establish(world, player, bed);
            HomeRegistry.refreshName(player);
            HomeRegistry.remindLeak(player);
        }
    }

    @SubscribeEvent
    public void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (valid(event.player)) {
            HomeRegistry.refreshName(event.player);
        }
    }

    @SubscribeEvent
    public void onPlace(BlockEvent.PlaceEvent event) {
        HomeRegistry.markDirty(event.getWorld(), event.getPos());
    }

    @SubscribeEvent
    public void onBreak(BlockEvent.BreakEvent event) {
        HomeRegistry.markDirty(event.getWorld(), event.getPos());
    }

    @SubscribeEvent
    public void onExplosion(ExplosionEvent.Detonate event) {
        World world = event.getWorld();
        for (BlockPos pos : event.getAffectedBlocks()) {
            HomeRegistry.markDirty(world, pos);
        }
    }

    @SubscribeEvent
    public void onWorldTick(TickEvent.WorldTickEvent event) {
        if (event.phase == TickEvent.Phase.END && !event.world.isRemote) {
            HomeRegistry.tick(event.world);
            if (event.world.provider.getDimension() == 0) {
                HomeHotspots.tick();
            }
        }
    }

    private static boolean valid(EntityPlayer player) {
        return player != null && !(player instanceof FakePlayer) && player.world != null && !player.world.isRemote;
    }
}
