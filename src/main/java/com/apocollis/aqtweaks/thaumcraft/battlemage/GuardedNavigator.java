package com.apocollis.aqtweaks.thaumcraft.battlemage;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLiving;
import net.minecraft.init.Blocks;
import net.minecraft.pathfinding.PathFinder;
import net.minecraft.pathfinding.PathNavigateGround;
import net.minecraft.pathfinding.PathNodeType;
import net.minecraft.pathfinding.WalkNodeProcessor;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.fluids.IFluidBlock;

/**
 * The movement layer of the cultists (Battlemage and Praetor; any cultist can adopt it through {@link CultistMovement}).
 * <ul>
 * <li><b>Pathfinding:</b> harmful fluid (Liquid Death, lava, quicksand, any fluid but plain water) is typed as lava, so no
 *     route through it is ever planned. With no dry route the stock AI gets no path and the mob stands at the edge.</li>
 * <li><b>Per-tick guard:</b> {@link #onUpdateNavigation} runs after the AI tasks and before the move helper, so the guard
 *     (the bypass blink / stop at a hazard) has the last word each tick.</li>
 * </ul>
 */
public class GuardedNavigator extends PathNavigateGround {

    /** Runs once per tick after the tasks have chosen a path. */
    public interface Guard {
        void guardTick();
    }

    private final Guard guard;

    public GuardedNavigator(EntityLiving entity, World world, Guard guard) {
        super(entity, world);
        this.guard = guard;
    }

    @Override
    protected PathFinder getPathFinder() {
        this.nodeProcessor = new FluidAvoidingProcessor();
        this.nodeProcessor.setCanEnterDoors(true);
        return new PathFinder(this.nodeProcessor);
    }

    @Override
    public void onUpdateNavigation() {
        super.onUpdateNavigation();
        if (guard != null && !this.entity.world.isRemote) {
            guard.guardTick();
        }
    }

    /** True for a fluid cell the cultists must never path through. */
    static boolean harmfulFluid(IBlockState state) {
        Block b = state.getBlock();
        boolean water = b == Blocks.WATER || b == Blocks.FLOWING_WATER;
        return FluidRule.harmful(water, state.getMaterial().isLiquid(), b instanceof IFluidBlock);
    }

    private static final class FluidAvoidingProcessor extends WalkNodeProcessor {
        @Override
        protected PathNodeType getPathNodeTypeRaw(IBlockAccess access, int x, int y, int z) {
            PathNodeType type = super.getPathNodeTypeRaw(access, x, y, z);
            if (type != PathNodeType.LAVA && type != PathNodeType.BLOCKED && harmfulFluid(access.getBlockState(new BlockPos(x, y, z)))) {
                return PathNodeType.LAVA;
            }
            return type;
        }
    }
}
