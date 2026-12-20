package com.apocollis.aqtweaks.comfort.home;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * What counts as a bed for a player home. Asks the block itself ({@link Block#isBed}), the same call
 * {@code EntityBedSeat} makes, so the vanilla bed, the Hay Bed, Cosmetic Beds, the Betweenlands moss bed and the
 * Aether skyroot bed all count, with no dependency on their classes.
 *
 * <p>Comforts hammocks and sleeping bags never count: they are for camping away from home and must not become, or
 * replace, a home. Comforts cancels {@code PlayerSetSpawnEvent} for them, and our handlers run at LOW priority so
 * that cancel comes first.
 */
public final class HomeBeds {

    private static final String COMFORTS = "comforts";

    private HomeBeds() {
    }

    public static boolean isBed(World world, BlockPos pos) {
        IBlockState state = world.getBlockState(pos);
        Block block = state.getBlock();
        if (block.getRegistryName() != null && COMFORTS.equals(block.getRegistryName().getNamespace())) {
            return false;
        }
        return block.isBed(state, world, pos, null);
    }
}
