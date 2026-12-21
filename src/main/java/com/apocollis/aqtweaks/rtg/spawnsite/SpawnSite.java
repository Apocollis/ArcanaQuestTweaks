package com.apocollis.aqtweaks.rtg.spawnsite;

/**
 * The levelled plate under the {@code ArcanaSpawn} structure. Pure geometry: the footprint box expanded by the pad,
 * with rounded corners, is 100% plate; the Hermite falloff blends back to the raw terrain beyond it. See
 * {@code docs/rtg.md} (Spawn site).
 */
public final class SpawnSite {

    /** Measurements of {@code ArcanaSpawn.rcst}: blocks along x, y and z. */
    public static final int WIDTH = 44;
    public static final int HEIGHT = 22;
    public static final int LENGTH = 49;
    /** Local y of the grass / marble ground layer. The plate height is the world Y of that layer. */
    public static final int GROUND_Y = 4;
    /** Local cell beside the central Waystone where the player stands (feet), east of the Waystone at (19, 5, 24). */
    public static final int SPAWN_DX = 20;
    public static final int SPAWN_DY = 5;
    public static final int SPAWN_DZ = 24;

    private static final double SQRT2 = Math.sqrt(2.0);

    /** Footprint origin (lowest x and z of the structure). */
    public final int minX;
    public final int minZ;
    /** World Y of the ground layer. */
    public final int plateY;
    public final int pad;
    public final int falloff;
    /** Effective corner radius of the plate outline (already clamped). */
    public final int cornerRadius;

    private final double centerX;
    private final double centerZ;
    private final double halfX;
    private final double halfZ;

    public SpawnSite(int minX, int minZ, int plateY, int pad, int falloff, int configuredCornerRadius) {
        this.minX = minX;
        this.minZ = minZ;
        this.plateY = plateY;
        this.pad = Math.max(0, pad);
        this.falloff = Math.max(0, falloff);
        this.cornerRadius = effectiveRadius(configuredCornerRadius, this.pad, WIDTH, LENGTH);
        this.centerX = minX + WIDTH / 2.0;
        this.centerZ = minZ + LENGTH / 2.0;
        this.halfX = WIDTH / 2.0 + this.pad;
        this.halfZ = LENGTH / 2.0 + this.pad;
    }

    /**
     * The corner radius that keeps every corner of the footprint on the plate: the arc cuts {@code R * (sqrt2 - 1)} off the
     * expanded corner and the footprint corner sits {@code pad * sqrt2} in, so {@code R <= pad * sqrt2 / (sqrt2 - 1)}.
     * Also at most half the short side of the expanded box.
     */
    public static int effectiveRadius(int configured, int pad, int width, int length) {
        if (configured <= 0) {
            return 0;
        }
        double fit = Math.max(0, pad) * SQRT2 / (SQRT2 - 1.0);
        double half = Math.min(width, length) / 2.0 + Math.max(0, pad);
        return (int) Math.floor(Math.min(configured, Math.min(fit, half)));
    }

    /** Blocks outside the plate outline for the block column (x, z); 0 on and inside it. Block centres are used. */
    public double outsideDistance(int x, int z) {
        double px = Math.abs(x + 0.5 - centerX) - (halfX - cornerRadius);
        double pz = Math.abs(z + 0.5 - centerZ) - (halfZ - cornerRadius);
        double ox = Math.max(px, 0.0);
        double oz = Math.max(pz, 0.0);
        double d = Math.sqrt(ox * ox + oz * oz) + Math.min(Math.max(px, pz), 0.0) - cornerRadius;
        return Math.max(d, 0.0);
    }

    /** 1 inside the outline, falling by a Hermite smoothstep to 0 at {@code falloff} blocks beyond it. */
    public float blend(int x, int z) {
        double d = outsideDistance(x, z);
        if (d <= 0.0) {
            return 1.0F;
        }
        if (falloff <= 0 || d >= falloff) {
            return 0.0F;
        }
        float t = (float) (d / falloff);
        return 1.0F - (t * t * (3.0F - 2.0F * t));
    }

    /** True for columns inside the outline (the sealed plate). */
    public boolean plated(int x, int z) {
        return outsideDistance(x, z) <= 0.0;
    }

    /** Blocks from the footprint box beyond which nothing changes. */
    public int reach() {
        return pad + falloff;
    }

    /** True when any column of the chunk can be touched by the plate or its falloff. */
    public boolean reaches(int chunkX, int chunkZ) {
        int r = reach();
        int cMinX = chunkX << 4;
        int cMinZ = chunkZ << 4;
        return cMinX + 15 >= minX - r && cMinX <= minX + WIDTH - 1 + r
                && cMinZ + 15 >= minZ - r && cMinZ <= minZ + LENGTH - 1 + r;
    }

    public int spawnX() {
        return minX + SPAWN_DX;
    }

    public int spawnY() {
        return plateY - GROUND_Y + SPAWN_DY;
    }

    public int spawnZ() {
        return minZ + SPAWN_DZ;
    }

    /** Lowest world Y of the pasted structure. */
    public int pasteY() {
        return plateY - GROUND_Y;
    }
}
