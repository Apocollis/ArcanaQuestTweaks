package com.apocollis.aqtweaks.spawning;

import java.util.function.IntBinaryOperator;

/**
 * Finds the nearest dry standing spot around a point, in expanding square rings. Pure: the caller supplies the terrain
 * test, so it can be unit tested without a world.
 */
public final class DrySpawnSearch {

    /** Returned by the terrain test for a column that is wet, unsafe or not loaded. */
    public static final int NO_SPOT = Integer.MIN_VALUE;

    private DrySpawnSearch() {}

    /**
     * @param dryY   {@code (x, z) -> feet Y of a safe dry spot, or NO_SPOT}
     * @param radius largest Chebyshev distance searched; 0 or less returns null
     * @return {@code {x, y, z}} of the nearest dry column (Euclidean within the first ring that has one), or null
     */
    public static int[] nearest(int cx, int cz, int radius, IntBinaryOperator dryY) {
        for (int r = 0; r <= radius; r++) {
            int[] best = null;
            long bestD = Long.MAX_VALUE;
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r) {
                        continue;
                    }
                    int y = dryY.applyAsInt(cx + dx, cz + dz);
                    if (y == NO_SPOT) {
                        continue;
                    }
                    long d = (long) dx * dx + (long) dz * dz;
                    if (d < bestD) {
                        bestD = d;
                        best = new int[] {cx + dx, y, cz + dz};
                    }
                }
            }
            if (best != null) {
                return best;
            }
        }
        return null;
    }
}
