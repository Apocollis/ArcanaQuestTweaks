package com.apocollis.aqtweaks.world;

/** Section filters for resending a chunk's light without making the client build a second chunk. No Minecraft types. */
public final class ChunkResendFilters {

    private ChunkResendFilters() {}

    /** Together all 16 sections; none equals 65535, which {@code SPacketChunkData} treats as a full chunk. */
    public static int[] lightResend() {
        return new int[] {0x7FFF, 0x8000};
    }
}
