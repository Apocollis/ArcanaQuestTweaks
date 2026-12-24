package com.apocollis.aqtweaks.reskillable;

import net.minecraft.world.World;

/**
 * Client copy of the local player's Vein Rhythm stacks, set by {@code PacketVeinRhythm}. Written and read on the client
 * thread only (scheduled packet handler, client BreakSpeed). No client imports, so the common perk class can call it.
 */
public final class VeinRhythmClient {

    private static int stacks;
    private static long last;
    private static World world;

    private VeinRhythmClient() {}

    public static void set(World clientWorld, int count) {
        world = clientWorld;
        stacks = count;
        last = clientWorld.getTotalWorldTime();
    }

    /** Stacks still active in {@code clientWorld}, 0 after the window, or in another world (relog, dimension change). */
    public static int active(World clientWorld, int windowTicks) {
        if (clientWorld == null || clientWorld != world) return 0;
        return StarterPerkMath.activeStacks(stacks, last, clientWorld.getTotalWorldTime(), windowTicks);
    }
}
