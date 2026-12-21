package com.apocollis.aqtweaks.rtg.spawnsite;

import com.apocollis.aqtweaks.ArcanaQuestTweaksConfig;
import com.apocollis.aqtweaks.ArcanaQuestTweaksConfig.RtgModuleConfig;
import com.apocollis.aqtweaks.ArcanaQuestTweaksConfig.SpawningModuleConfig;
import com.apocollis.aqtweaks.rtg.StructureAccess;
import com.apocollis.aqtweaks.rtg.VillageLandHelper;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.BiomeProvider;
import net.minecraftforge.common.BiomeDictionary;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import rtg.world.gen.ChunkGeneratorRTG;

import java.util.Arrays;
import java.util.Random;
import java.util.Set;

/**
 * Chooses the spawn site when a new Overworld is created (search for a dry footprint, else the driest, with the same radii as
 * the dry world spawn), saves it, moves the world spawn beside the Waystone and registers the plate for the chunk generator.
 * Existing worlds have no saved site and are untouched.
 */
public final class SpawnSiteEvents {

    private static final Logger LOGGER = LogManager.getLogger("AQTweaks-SpawnSite");
    private static final int GRID_STEP = 16;
    private static final int MAX_PROBES = 400;
    /** Sample spacing across the footprint when measuring how wet it is. */
    private static final int SAMPLE_STEP = 7;
    /** RTG sea level surface is 62; a column whose terrain height is below 63 holds water on top. */
    private static final float WET_BELOW = 63.0F;

    @SubscribeEvent
    public void onWorldLoad(WorldEvent.Load event) {
        World world = event.getWorld();
        if (world.isRemote || world.provider.getDimension() != 0) {
            return;
        }
        SpawnSiteData data = SpawnSiteData.get(world, false);
        if (data != null && data.present) {
            SpawnSites.register(world, data.toSite());
            LOGGER.info("Spawn site loaded: origin [{}, {}], plate Y {}, placed {}", data.minX, data.minZ, data.plateY, data.placed);
        }
    }

    @SubscribeEvent
    public void onWorldUnload(WorldEvent.Unload event) {
        World world = event.getWorld();
        if (!world.isRemote && world.provider.getDimension() == 0) {
            SpawnSites.forget(world);
        }
    }

    /**
     * GeographiCraft cancels this event and sets its own spawn on worlds it manages, so a plain subscriber never sees it. LOW with
     * {@code receiveCanceled} runs after it and replaces that spawn.
     */
    @SubscribeEvent(priority = EventPriority.LOW, receiveCanceled = true)
    public void onCreateSpawn(WorldEvent.CreateSpawnPosition event) {
        World world = event.getWorld();
        if (world.isRemote || world.provider.getDimension() != 0 || !(world instanceof WorldServer)
                || !RtgModuleConfig.surface.spawnStructureEnabled) {
            return;
        }
        Object generator = StructureAccess.getChunkGenerator(world);
        BiomeProvider provider = StructureAccess.getBiomeProvider(world);
        if (!(generator instanceof ChunkGeneratorRTG) || provider == null) {
            LOGGER.info("Spawn site skipped: this world does not use the RTG chunk generator");
            return;
        }
        try {
            SpawnSiteData data = SpawnSiteData.get(world, true);
            if (data == null || data.present) {
                return;
            }
            long t0 = System.nanoTime();
            ChunkGeneratorRTG rtg = (ChunkGeneratorRTG) generator;
            BlockPos found = provider.findBiomePosition(0, 0, 256, provider.getBiomesToSpawnIn(), new Random(world.getSeed()));
            int startX = found != null ? found.getX() : 0;
            int startZ = found != null ? found.getZ() : 0;
            int radius = Math.max(SpawningModuleConfig.general.dryWorldSpawnFarRadius, SpawningModuleConfig.general.dryWorldSpawnRadius);
            SpawnSiteSearch.Result result = SpawnSiteSearch.find(startX, startZ, Math.max(radius, GRID_STEP), GRID_STEP, MAX_PROBES,
                    new SpawnSiteSearch.Probe() {
                        @Override
                        public boolean land(int x, int z) {
                            return landBiome(provider, x, z);
                        }

                        @Override
                        public double wetFraction(int cx, int cz) {
                            return wet(rtg, provider, cx, cz);
                        }
                    });
            if (result == null) {
                LOGGER.warn("Spawn site: no land within {} blocks of [{}, {}]; the vanilla spawn is kept", radius, startX, startZ);
                return;
            }
            int minX = result.x - SpawnSite.WIDTH / 2;
            int minZ = result.z - SpawnSite.LENGTH / 2;
            int plateY = plateY(rtg, provider, result.x, result.z);
            ArcanaQuestTweaksConfig.Surface cfg = RtgModuleConfig.surface;
            data.present = true;
            data.minX = minX;
            data.minZ = minZ;
            data.plateY = plateY;
            data.pad = Math.max(0, cfg.villageComponentPad);
            data.falloff = Math.max(0, cfg.villageEdgeFalloff);
            data.cornerRadius = cfg.spawnSiteCornerRadius;
            data.placed = false;
            data.markDirty();
            SpawnSite site = data.toSite();
            SpawnSites.register(world, site);
            BlockPos spawn = new BlockPos(site.spawnX(), site.spawnY(), site.spawnZ());
            world.getWorldInfo().setSpawn(spawn);
            event.setCanceled(true);
            LOGGER.info("Spawn site: origin [{}, {}] ({} blocks from the first spawn guess), plate Y {}, {}% wet footprint, corner radius {}, spawn {} ({} ms)",
                    minX, minZ, (int) Math.sqrt((double) (result.x - startX) * (result.x - startX) + (double) (result.z - startZ) * (result.z - startZ)),
                    plateY, (int) Math.round(result.wet * 100.0), site.cornerRadius, spawn, (System.nanoTime() - t0) / 1000000L);
        } catch (RuntimeException failure) {
            LOGGER.warn("Spawn site search failed; the vanilla spawn is kept", failure);
        }
    }

    private static boolean landBiome(BiomeProvider provider, int x, int z) {
        Biome biome = provider.getBiome(new BlockPos(x, 64, z));
        if (biome == null) {
            return false;
        }
        Set<BiomeDictionary.Type> types = BiomeDictionary.getTypes(biome);
        return !(types.contains(BiomeDictionary.Type.OCEAN) || types.contains(BiomeDictionary.Type.RIVER)
                || types.contains(BiomeDictionary.Type.WATER));
    }

    /** Share of sampled footprint columns that are water biome or sit below the shore. */
    private static double wet(ChunkGeneratorRTG rtg, BiomeProvider provider, int centerX, int centerZ) {
        int wet = 0;
        int total = 0;
        int x0 = centerX - SpawnSite.WIDTH / 2;
        int z0 = centerZ - SpawnSite.LENGTH / 2;
        for (int dx = 0; dx < SpawnSite.WIDTH; dx += SAMPLE_STEP) {
            for (int dz = 0; dz < SpawnSite.LENGTH; dz += SAMPLE_STEP) {
                int x = x0 + dx;
                int z = z0 + dz;
                total++;
                float h = VillageLandHelper.sampleNoise(rtg, provider, x, z);
                if (!VillageLandHelper.isUsableHeight(h) || h < WET_BELOW || !landBiome(provider, x, z)) {
                    wet++;
                }
            }
        }
        return total == 0 ? 1.0 : (double) wet / total;
    }

    /** Median terrain height under the footprint, at least the village minimum well height; the config pins it when set. */
    private static int plateY(ChunkGeneratorRTG rtg, BiomeProvider provider, int centerX, int centerZ) {
        int pinned = RtgModuleConfig.surface.spawnStructurePlateY;
        if (pinned > 0) {
            return Math.min(pinned, 240);
        }
        float[] samples = new float[64];
        int n = 0;
        int x0 = centerX - SpawnSite.WIDTH / 2;
        int z0 = centerZ - SpawnSite.LENGTH / 2;
        for (int dx = 0; dx < SpawnSite.WIDTH && n < samples.length; dx += SAMPLE_STEP) {
            for (int dz = 0; dz < SpawnSite.LENGTH && n < samples.length; dz += SAMPLE_STEP) {
                float h = VillageLandHelper.sampleNoise(rtg, provider, x0 + dx, z0 + dz);
                if (VillageLandHelper.isUsableHeight(h)) {
                    samples[n++] = h;
                }
            }
        }
        int median = VillageLandHelper.minWellHeight();
        if (n > 0) {
            Arrays.sort(samples, 0, n);
            median = Math.round(samples[n / 2]);
        }
        return Math.max(VillageLandHelper.minWellHeight(), Math.min(median, 240));
    }
}
