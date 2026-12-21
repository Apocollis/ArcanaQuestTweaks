package com.apocollis.aqtweaks.rtg.spawnsite;

import com.apocollis.aqtweaks.spawning.DrySpawnSearch;

/** Picks where the spawn site goes: the nearest fully dry footprint, else the driest one. Pure. */
public final class SpawnSiteSearch {

    /** What the world side answers about a candidate centre. */
    public interface Probe {
        /** Cheap: is the column's biome a land biome? */
        boolean land(int x, int z);

        /** Expensive: the share (0..1) of the footprint around this centre that is water or below the shore. */
        double wetFraction(int centerX, int centerZ);
    }

    /** A chosen centre and how wet its footprint is. */
    public static final class Result {
        public final int x;
        public final int z;
        public final double wet;

        Result(int x, int z, double wet) {
            this.x = x;
            this.z = z;
            this.wet = wet;
        }
    }

    private SpawnSiteSearch() {}

    /**
     * Walks the grid outward from the start. The first fully dry footprint wins. Otherwise the least wet one seen within
     * {@code maxProbes} expensive probes (nearest on a tie). Null when no candidate had a land biome.
     */
    public static Result find(int startX, int startZ, int radius, int step, int maxProbes, Probe probe) {
        Result best = null;
        int probes = 0;
        for (int[] pt : DrySpawnSearch.gridByDistance(startX, startZ, radius, step)) {
            if (!probe.land(pt[0], pt[1])) {
                continue;
            }
            if (probes >= maxProbes) {
                break;
            }
            probes++;
            double wet = probe.wetFraction(pt[0], pt[1]);
            if (wet <= 0.0) {
                return new Result(pt[0], pt[1], 0.0);
            }
            if (best == null || wet < best.wet) {
                best = new Result(pt[0], pt[1], wet);
            }
        }
        return best;
    }
}
