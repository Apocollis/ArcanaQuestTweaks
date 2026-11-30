package com.apocollis.aqtweaks.spawning;

import com.apocollis.aqtweaks.ArcanaQuestTweaksConfig.SpawningModuleConfig;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/** World side of the dry-spawn fix (see {@code MixinWorldProviderDrySpawn}). Loaded chunks only; never loads one. */
public final class DrySpawnHooks {

    private static final Logger LOGGER = LogManager.getLogger("AQTweaks-Spawn");

    private DrySpawnHooks() {}

    /** @return {@code original}, or the nearest dry spot when {@code original} is in or on water. */
    public static BlockPos adjust(World world, BlockPos original) {
        try {
            int radius = SpawningModuleConfig.general.dryWorldSpawnRadius;
            if (radius <= 0 || world == null || world.isRemote || original == null || !world.provider.hasSkyLight()
                    || world.provider.isNether() || !wet(world, original)) {
                return original;
            }
            int[] spot = DrySpawnSearch.nearest(original.getX(), original.getZ(), radius, (x, z) -> dryY(world, x, z));
            if (spot == null) {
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
