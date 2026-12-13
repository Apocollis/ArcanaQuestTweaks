package com.apocollis.aqtweaks.thaumcraft.battlemage;

/** Pure rule for which fluid cells a guarded cultist's pathfinder refuses (the same set the Praetor hazard escape matches). */
public final class FluidRule {

    private FluidRule() {}

    /**
     * @param vanillaWater   the block is vanilla water (still or flowing): walkable or swimmable, never refused
     * @param liquidMaterial the block's material is a liquid (water, lava, Liquid Death)
     * @param fluidBlock     the block implements Forge's IFluidBlock (modded fluids, quicksand that uses Material.WATER)
     */
    public static boolean harmful(boolean vanillaWater, boolean liquidMaterial, boolean fluidBlock) {
        return !vanillaWater && (liquidMaterial || fluidBlock);
    }
}
