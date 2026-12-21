package com.apocollis.aqtweaks.rtg.spawnsite;

import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Per-seed registry the chunk generator mixin and the spawn hook read; filled from {@link SpawnSiteData}. */
public final class SpawnSites {

    private static final Map<Long, SpawnSite> BY_SEED = new ConcurrentHashMap<>();

    private SpawnSites() {}

    public static SpawnSite forWorld(World world) {
        if (world == null || BY_SEED.isEmpty() || world.provider.getDimension() != 0) {
            return null;
        }
        return BY_SEED.get(world.getSeed());
    }

    public static void register(World world, SpawnSite site) {
        BY_SEED.put(world.getSeed(), site);
    }

    public static void forget(World world) {
        BY_SEED.remove(world.getSeed());
    }

    /** The fixed player spawn beside the Waystone, or null when this world has no site. */
    public static BlockPos spawnPos(World world) {
        SpawnSite site = forWorld(world);
        return site == null ? null : new BlockPos(site.spawnX(), site.spawnY(), site.spawnZ());
    }

    /** True when the box touches the site's plate or its falloff. */
    public static boolean overlaps(World world, int minX, int maxX, int minZ, int maxZ) {
        SpawnSite site = forWorld(world);
        if (site == null) {
            return false;
        }
        int r = site.reach();
        return maxX >= site.minX - r && minX <= site.minX + SpawnSite.WIDTH - 1 + r
                && maxZ >= site.minZ - r && minZ <= site.minZ + SpawnSite.LENGTH - 1 + r;
    }

    /** True when the block position is within {@code extra} blocks of the plate and its falloff. */
    public static boolean near(World world, int x, int z, int extra) {
        SpawnSite site = forWorld(world);
        if (site == null) {
            return false;
        }
        int r = site.reach() + Math.max(0, extra);
        return x >= site.minX - r && x <= site.minX + SpawnSite.WIDTH - 1 + r
                && z >= site.minZ - r && z <= site.minZ + SpawnSite.LENGTH - 1 + r;
    }
}
