package com.apocollis.aqtweaks.reskillable.client;

import com.apocollis.aqtweaks.reskillable.VeinRhythmClient;
import net.minecraft.client.Minecraft;
import net.minecraft.world.World;

/**
 * Client side of {@code PacketVeinRhythm}. Kept out of the handler class: Forge instantiates every handler on a
 * dedicated server too, and passing {@code mc.world} (a {@code WorldClient}) as a {@code World} there makes the
 * verifier load a class the server does not have. Only loaded on the client thread.
 */
public final class VeinRhythmPacketClient {

    private VeinRhythmPacketClient() {}

    public static void receive(int stacks) {
        World world = Minecraft.getMinecraft().world;
        if (world != null) VeinRhythmClient.set(world, stacks);
    }
}
