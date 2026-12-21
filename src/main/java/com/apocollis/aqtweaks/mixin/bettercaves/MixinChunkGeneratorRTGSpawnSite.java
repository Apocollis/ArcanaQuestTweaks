package com.apocollis.aqtweaks.mixin.bettercaves;

import com.apocollis.aqtweaks.ArcanaQuestTweaksConfig.RtgModuleConfig;
import com.apocollis.aqtweaks.depths.PrimerAccess;
import com.apocollis.aqtweaks.rtg.StructureAccess;
import com.apocollis.aqtweaks.rtg.VillageLandHelper;
import com.apocollis.aqtweaks.rtg.spawnsite.SpawnSite;
import com.apocollis.aqtweaks.rtg.spawnsite.SpawnSites;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.BiomeProvider;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.ChunkPrimer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import rtg.world.gen.ChunkGeneratorRTG;
import rtg.world.gen.ChunkLandscape;

/**
 * Levels the ground under the spawn structure the way the village plate does: before terrain the RTG height noise is
 * blended to the plate height (100% inside the rounded outline, Hermite falloff beyond), and before the chunk is built the
 * plated columns are sealed solid from the plate down and walled where the plate drops 2+ blocks to its surroundings.
 * Water columns are included: the plate is forced. Chunks outside the site's reach are not touched.
 */
@Mixin(value = ChunkGeneratorRTG.class, remap = false)
public abstract class MixinChunkGeneratorRTGSpawnSite {

    @Unique
    private static final int AQTWEAKS$WALL_MIN_Y = 62;

    @Unique
    private ChunkPrimer aqtweaks$siteSealPrimer;

    @Shadow
    private World world;

    @Shadow
    public abstract ChunkLandscape getLandscape(BiomeProvider biomeProvider, ChunkPos chunkPos);

    @Inject(method = "generateTerrain", at = @At("HEAD"))
    private void aqtweaks$captureSitePrimer(ChunkPrimer primer, float[] noise, CallbackInfo ci) {
        aqtweaks$siteSealPrimer = primer;
    }

    @Inject(method = "func_185932_a", at = @At(value = "INVOKE",
            target = "Lrtg/world/gen/ChunkGeneratorRTG;generateTerrain(Lnet/minecraft/world/chunk/ChunkPrimer;[F)V"))
    private void aqtweaks$flattenSiteBeforeTerrain(int cx, int cz, CallbackInfoReturnable<Chunk> cir) {
        SpawnSite site = SpawnSites.forWorld(world);
        if (site == null || !site.reaches(cx, cz)) {
            return;
        }
        BiomeProvider provider = StructureAccess.getBiomeProvider(world);
        if (provider == null) {
            return;
        }
        ChunkLandscape landscape = getLandscape(provider, new ChunkPos(cx, cz));
        if (landscape == null || landscape.noise == null) {
            return;
        }
        float[] noise = landscape.noise;
        float target = site.plateY;
        for (int lx = 0; lx < 16; lx++) {
            for (int lz = 0; lz < 16; lz++) {
                int index = lx * 16 + lz;
                if (index >= noise.length) {
                    continue;
                }
                float blend = site.blend((cx << 4) + lx, (cz << 4) + lz);
                if (blend <= 0.0F) {
                    continue;
                }
                noise[index] = noise[index] * (1.0F - blend) + target * blend;
            }
        }
    }

    @Inject(method = "func_185932_a", at = @At(value = "INVOKE",
            target = "Lrtg/world/gen/LatePopulatingChunk;<init>(Lnet/minecraft/world/World;Lnet/minecraft/world/chunk/ChunkPrimer;II)V"))
    private void aqtweaks$sealSiteBeforeChunk(int cx, int cz, CallbackInfoReturnable<Chunk> cir) {
        ChunkPrimer primer = aqtweaks$siteSealPrimer;
        aqtweaks$siteSealPrimer = null;
        SpawnSite site = SpawnSites.forWorld(world);
        if (primer == null || site == null || !site.reaches(cx, cz)) {
            return;
        }
        BiomeProvider provider = StructureAccess.getBiomeProvider(world);
        if (provider == null) {
            return;
        }
        int plateY = site.plateY;
        if (plateY < 1 || plateY > 255) {
            return;
        }
        boolean oceanWall = RtgModuleConfig.surface.villageOceanWall;
        int sealFloor = Math.max(1, Math.min(plateY,
                Math.max(RtgModuleConfig.surface.villagePlateMinY, plateY - RtgModuleConfig.surface.villagePlateDepth)));
        IBlockState dirt = Blocks.DIRT.getDefaultState();
        IBlockState stone = Blocks.STONE.getDefaultState();
        IBlockState brick = Blocks.STONEBRICK.getDefaultState();
        IBlockState vanillaGrass = Blocks.GRASS.getDefaultState();
        IBlockState loamy = VillageLandHelper.bopLoamyGrass();
        for (int lx = 0; lx < 16; lx++) {
            int colX = (cx << 4) + lx;
            for (int lz = 0; lz < 16; lz++) {
                int colZ = (cz << 4) + lz;
                if (!site.plated(colX, colZ)) {
                    continue;
                }
                boolean edge = oceanWall && aqtweaks$isCliff(site, provider, colX, colZ);
                Biome biome = StructureAccess.getBiome(provider, colX, colZ);
                IBlockState biomeTop = biome != null && biome.topBlock != null ? biome.topBlock : vanillaGrass;
                if (VillageLandHelper.isBopMud(biomeTop) && loamy != null) {
                    biomeTop = loamy;
                }
                int floor = edge ? Math.max(1, Math.min(plateY, Math.min(sealFloor, AQTWEAKS$WALL_MIN_Y))) : sealFloor;
                for (int y = floor; y <= plateY; y++) {
                    IBlockState cur = PrimerAccess.getBlockState(primer, lx, y, lz);
                    if (edge) {
                        if (cur != null && cur.getMaterial().isLiquid()) {
                            continue;
                        }
                        PrimerAccess.setBlockState(primer, lx, y, lz, brick);
                        continue;
                    }
                    if (!aqtweaks$replaceable(cur)) {
                        continue;
                    }
                    PrimerAccess.setBlockState(primer, lx, y, lz, y == plateY ? biomeTop : (y <= 4 ? stone : dirt));
                }
            }
        }
    }

    /** True when an unplated neighbour column ends at least 2 blocks below the plate (its blended terrain height). */
    @Unique
    private boolean aqtweaks$isCliff(SpawnSite site, BiomeProvider provider, int x, int z) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (dx == 0 && dz == 0) {
                    continue;
                }
                int nx = x + dx;
                int nz = z + dz;
                if (site.plated(nx, nz)) {
                    continue;
                }
                float raw = VillageLandHelper.sampleNoise((ChunkGeneratorRTG) (Object) this, provider, nx, nz);
                if (!VillageLandHelper.isUsableHeight(raw)) {
                    return true;
                }
                float blend = site.blend(nx, nz);
                float height = raw * (1.0F - blend) + site.plateY * blend;
                if (height <= site.plateY - 2) {
                    return true;
                }
            }
        }
        return false;
    }

    @Unique
    private static boolean aqtweaks$replaceable(IBlockState state) {
        if (state == null) {
            return true;
        }
        Material material = state.getMaterial();
        return material == Material.AIR
                || material.isLiquid()
                || material == Material.PLANTS
                || material == Material.VINE
                || material == Material.SNOW
                || material == Material.LEAVES
                || (!material.blocksMovement() && !material.isSolid());
    }
}
