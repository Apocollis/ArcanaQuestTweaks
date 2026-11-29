package com.apocollis.aqtweaks.astral;

/**
 * Which Y layers an Astral Sorcery Cave Illuminator searches. Stock scans layers 1 to {@code tileY - 7}: nothing below
 * Y 1, and a tile at Y 7 or lower finds nothing. Plain ints, no Minecraft types.
 */
public final class IlluminatorLayers {

    private IlluminatorLayers() {}

    /** Lowest layer scanned. {@code depthLimit <= 0} is stock (Y 1); otherwise {@code depthLimit} below the tile, not below {@code minY}. */
    public static int bottom(int tileY, int depthLimit, int minY) {
        if (depthLimit <= 0) {
            return 1;
        }
        return Math.max(minY, tileY - depthLimit);
    }

    /** Highest layer scanned: seven below the tile, as stock. */
    public static int top(int tileY) {
        return tileY - 7;
    }

    /** Number of layers from {@code bottom} to {@code top} inclusive, never negative. */
    public static int count(int bottom, int top) {
        return Math.max(0, top - bottom + 1);
    }
}
