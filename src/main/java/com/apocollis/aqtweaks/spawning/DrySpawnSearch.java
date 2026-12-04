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

    /**
     * Grid points around a centre, nearest first, for the far search: every {@code step} blocks out to {@code radius}
     * (Chebyshev), ordered by squared distance. Pure.
     */
    public static int[][] gridByDistance(int cx, int cz, int radius, int step) {
        if (radius <= 0 || step <= 0) {
            return new int[0][];
        }
        int n = radius / step;
        int side = 2 * n + 1;
        long[] keys = new long[side * side];
        int[][] pts = new int[side * side][];
        int i = 0;
        for (int gx = -n; gx <= n; gx++) {
            for (int gz = -n; gz <= n; gz++) {
                int dx = gx * step;
                int dz = gz * step;
                pts[i] = new int[] {cx + dx, cz + dz};
                keys[i] = (long) dx * dx + (long) dz * dz;
                i++;
            }
        }
        Integer[] order = new Integer[pts.length];
        for (int k = 0; k < order.length; k++) {
            order[k] = k;
        }
        java.util.Arrays.sort(order, (a, b) -> Long.compare(keys[a], keys[b]));
        int[][] out = new int[pts.length][];
        for (int k = 0; k < order.length; k++) {
            out[k] = pts[order[k]];
        }
        return out;
    }
}
