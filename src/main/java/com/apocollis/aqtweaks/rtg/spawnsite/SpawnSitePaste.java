package com.apocollis.aqtweaks.rtg.spawnsite;

import com.apocollis.aqtweaks.ArcanaQuestTweaksConfig.RtgModuleConfig;
import ivorius.ivtoolkit.math.AxisAlignedTransform2D;
import ivorius.reccomplex.world.gen.feature.StructureGenerator;
import ivorius.reccomplex.world.gen.feature.structure.Structure;
import ivorius.reccomplex.world.gen.feature.structure.StructureRegistry;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Pastes the spawn structure once, when the server has started and before anyone can log in: the footprint chunks are
 * generated (levelled by {@code MixinChunkGeneratorRTGSpawnSite}) and then the RC structure is generated at its saved
 * origin with a fixed rotation. Recurrent Complex resolves the id through its full registry, so the file can stay in
 * {@code structures/inactive}.
 */
public final class SpawnSitePaste {

    private static final Logger LOGGER = LogManager.getLogger("AQTweaks-SpawnSite");

    private SpawnSitePaste() {}

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void onServerStarted(MinecraftServer server) {
        if (!RtgModuleConfig.surface.spawnStructureEnabled) {
            return;
        }
        WorldServer world = server.getWorld(0);
        if (world == null) {
            return;
        }
        SpawnSiteData data = SpawnSiteData.get(world, false);
        if (data == null || !data.present || data.placed) {
            return;
        }
        SpawnSite site = data.toSite();
        String id = RtgModuleConfig.surface.spawnStructureFile;
        Structure<?> structure = StructureRegistry.INSTANCE.get(id);
        if (structure == null) {
            LOGGER.error("Spawn structure '{}' is not in the Recurrent Complex registry (structures/active or structures/inactive); nothing was placed", id);
            return;
        }
        long t0 = System.nanoTime();
        int cx0 = site.minX >> 4;
        int cx1 = (site.minX + SpawnSite.WIDTH - 1) >> 4;
        int cz0 = site.minZ >> 4;
        int cz1 = (site.minZ + SpawnSite.LENGTH - 1) >> 4;
        for (int cx = cx0; cx <= cx1; cx++) {
            for (int cz = cz0; cz <= cz1; cz++) {
                world.getChunk(cx, cz);
            }
        }
        try {
            StructureGenerator generator = new StructureGenerator(structure)
                    .world(world)
                    .seed(world.getSeed() ^ ((long) site.minX * 341873128712L + (long) site.minZ * 132897987541L))
                    .lowerCoord(new BlockPos(site.minX, site.pasteY(), site.minZ))
                    .transform(AxisAlignedTransform2D.R0)
                    .fromCenter(false);
            StructureGenerator.GenerationResult result = generator.generate();
            if (result != null && result.succeeded()) {
                data.placed = true;
                data.markDirty();
                LOGGER.info("Spawn structure '{}' placed at [{}, {}, {}] ({} chunks, {} ms)", id, site.minX, site.pasteY(), site.minZ,
                        (cx1 - cx0 + 1) * (cz1 - cz0 + 1), (System.nanoTime() - t0) / 1000000L);
            } else {
                LOGGER.error("Spawn structure '{}' was not placed: Recurrent Complex reported a failure at [{}, {}, {}]", id, site.minX, site.pasteY(), site.minZ);
            }
        } catch (RuntimeException failure) {
            LOGGER.error("Spawn structure '{}' failed to generate", id, failure);
        }
    }
}
