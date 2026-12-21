package com.apocollis.aqtweaks.spawning;

import com.apocollis.aqtweaks.ArcanaQuestTweaksConfig.SpawningModuleConfig;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * World side of the dry-spawn fix (see {@code MixinWorldProviderDrySpawn}). Stage 1 searches loaded chunks only. Stage 2
 * (a spawn far from any land, such as the middle of an ocean) finds land from the biome provider and loads at most
 * {@link #FAR_CHUNK_CAP} chunks to confirm real dry ground; it also moves the world spawn.
 */
public final class DrySpawnHooks {

    private static final Logger LOGGER = LogManager.getLogger("AQTweaks-Spawn");
    /** Most chunks one far search may load or generate on the server thread. */
    private static final int FAR_CHUNK_CAP = 48;
    private static final int FAR_STEP = 16;

    private DrySpawnHooks() {}

    /** @return {@code original}, or the nearest dry spot when {@code original} is in or on water. */
    public static BlockPos adjust(World world, BlockPos original) {
        BlockPos site = world == null || world.isRemote ? null : com.apocollis.aqtweaks.rtg.spawnsite.SpawnSites.spawnPos(world);
        if (site != null) {
            return site;
        }
        try {
            int radius = SpawningModuleConfig.general.dryWorldSpawnRadius;
            if (radius <= 0 || world == null || world.isRemote || original == null || !world.provider.hasSkyLight()
                    || world.provider.isNether() || !wet(world, original)) {
                return original;
            }
            int[] spot = DrySpawnSearch.nearest(original.getX(), original.getZ(), radius, (x, z) -> dryY(world, x, z));
            if (spot == null) {
                BlockPos far = farSearch(world, original);
                if (far != null) {
                    return far;
                }
                LOGGER.info("Spawn point {} is in water and no dry ground was found within {} blocks; kept", original, radius);
                return original;
            }
            BlockPos moved = new BlockPos(spot[0], spot[1], spot[2]);
            LOGGER.info("Spawn point {} was in water; moved to dry ground at {}", original, moved);
            return moved;
        } catch (RuntimeException failure) {
            LOGGER.warn("Dry spawn search failed; keeping the vanilla spawn point", failure);
            return original;
        }
    }

    /** Stage 2: land from the biome provider, confirmed on the real terrain. Moves the world spawn too. */
    private static BlockPos farSearch(World world, BlockPos original) {
        int farRadius = SpawningModuleConfig.general.dryWorldSpawnFarRadius;
        if (farRadius <= 0) {
            return null;
        }
        long start = System.nanoTime();
        int loads = 0;
        int biomeChecks = 0;
        java.util.Set<Long> tried = new java.util.HashSet<>();
        for (int[] pt : DrySpawnSearch.gridByDistance(original.getX(), original.getZ(), farRadius, FAR_STEP)) {
            biomeChecks++;
            if (!landBiome(world, pt[0], pt[1])) {
                continue;
            }
            int cx = pt[0] >> 4;
            int cz = pt[1] >> 4;
            if (!tried.add(net.minecraft.util.math.ChunkPos.asLong(cx, cz))) {
                continue;
            }
            if (loads >= FAR_CHUNK_CAP) {
                break;
            }
            loads++;
            Chunk chunk = world.getChunk(cx, cz);
            if (chunk == null) {
                continue;
            }
            int[] spot = bestInChunk(world, cx, cz, original);
            if (spot != null) {
                BlockPos moved = new BlockPos(spot[0], spot[1], spot[2]);
                world.setSpawnPoint(moved);
                LOGGER.info("Spawn point {} was in water with no dry ground nearby; moved to dry ground at {} ({} blocks away) and moved the world spawn there too ({} biome checks, {} chunks loaded, {} ms)",
                        original, moved, (int) Math.sqrt(original.distanceSq(moved)), biomeChecks, loads, (System.nanoTime() - start) / 1000000L);
                return moved;
            }
        }
        LOGGER.info("Far dry-spawn search from {} found no dry ground within {} blocks ({} biome checks, {} chunks loaded, {} ms)",
                original, farRadius, biomeChecks, loads, (System.nanoTime() - start) / 1000000L);
        return null;
    }

    /** True unless the biome is an ocean, river or other water biome. Unknown biomes count as land. */
    private static boolean landBiome(World world, int x, int z) {
        net.minecraft.world.biome.Biome biome = world.getBiomeProvider().getBiome(new BlockPos(x, 64, z));
        if (biome == null) {
            return false;
        }
        java.util.Set<net.minecraftforge.common.BiomeDictionary.Type> types = net.minecraftforge.common.BiomeDictionary.getTypes(biome);
        return !(types.contains(net.minecraftforge.common.BiomeDictionary.Type.OCEAN)
                || types.contains(net.minecraftforge.common.BiomeDictionary.Type.RIVER)
                || types.contains(net.minecraftforge.common.BiomeDictionary.Type.WATER));
    }

    /** The dry column in this loaded chunk nearest the target that is not a one-block islet; null when there is none. */
    private static int[] bestInChunk(World world, int cx, int cz, BlockPos target) {
        int[] best = null;
        long bestD = Long.MAX_VALUE;
        for (int dx = 0; dx < 16; dx++) {
            for (int dz = 0; dz < 16; dz++) {
                int x = (cx << 4) + dx;
                int z = (cz << 4) + dz;
                int y = dryY(world, x, z);
                if (y == DrySpawnSearch.NO_SPOT || !solidAround(world, x, z)) {
                    continue;
                }
                long d = (long) (x - target.getX()) * (x - target.getX()) + (long) (z - target.getZ()) * (z - target.getZ());
                if (d < bestD) {
                    bestD = d;
                    best = new int[] {x, y, z};
                }
            }
        }
        return best;
    }

    /** The four columns two blocks away are not water, so the spot is not a one-block islet (unloaded neighbours pass). */
    private static boolean solidAround(World world, int x, int z) {
        int[][] around = {{2, 0}, {-2, 0}, {0, 2}, {0, -2}};
        for (int[] o : around) {
            int nx = x + o[0];
            int nz = z + o[1];
            Chunk c = world.getChunkProvider().getLoadedChunk(nx >> 4, nz >> 4);
            if (c == null) {
                continue;
            }
            int top = c.getHeightValue(nx & 15, nz & 15);
            if (top > 0 && c.getBlockState(new BlockPos(nx, top - 1, nz)).getMaterial().isLiquid()) {
                return false;
            }
        }
        return true;
    }

    private static boolean wet(World world, BlockPos pos) {
        if (world.getChunkProvider().getLoadedChunk(pos.getX() >> 4, pos.getZ() >> 4) == null) {
            return false;
        }
        return world.getBlockState(pos).getMaterial().isLiquid() || world.getBlockState(pos.down()).getMaterial().isLiquid();
    }

    /** Feet Y of a safe dry standing spot in this column, or {@link DrySpawnSearch#NO_SPOT}. */
    private static int dryY(World world, int x, int z) {
        Chunk chunk = world.getChunkProvider().getLoadedChunk(x >> 4, z >> 4);
        if (chunk == null) {
            return DrySpawnSearch.NO_SPOT;
        }
        int top = chunk.getHeightValue(x & 15, z & 15);
        if (top <= 1 || top > 250) {
            return DrySpawnSearch.NO_SPOT;
        }
        BlockPos ground = new BlockPos(x, top - 1, z);
        IBlockState g = chunk.getBlockState(ground);
        Material gm = g.getMaterial();
        if (!gm.blocksMovement() || gm.isLiquid() || gm == Material.LEAVES || gm == Material.CACTUS || gm == Material.FIRE) {
            return DrySpawnSearch.NO_SPOT;
        }
        for (int dy = 0; dy < 2; dy++) {
            Material m = chunk.getBlockState(new BlockPos(x, top + dy, z)).getMaterial();
            if (m.blocksMovement() || m.isLiquid() || m == Material.FIRE) {
                return DrySpawnSearch.NO_SPOT;
            }
        }
        return top;
    }
}
