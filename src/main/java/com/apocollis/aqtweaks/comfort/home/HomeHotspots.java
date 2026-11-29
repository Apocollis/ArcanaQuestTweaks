package com.apocollis.aqtweaks.comfort.home;

import com.apocollis.aqtweaks.rtg.PipelineContext;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.util.math.ChunkPos;
import net.minecraftforge.common.DimensionManager;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Reports the player homes to Chunk Steward (API version 7) as stage 2 hotspots: the exact home chunks per dimension,
 * so Chunk Steward stops guessing from online players' beds. Offline owners count; a removed home is removed there at
 * the next sync. Every Chunk Steward call goes through {@link PipelineContext}, so an older jar is never linked.
 *
 * <p>Changes only set a flag ({@link #markChanged}); the overworld tick sends once. Chunk Steward keeps what the API
 * set across its own session reset, but a world load may run before its handler is ready, so a load sets the flag too
 * and the first tick sends. Server thread only.
 */
public final class HomeHotspots {

    private static final Logger LOG = LogManager.getLogger("aqtweaks");

    private static boolean changed = true;
    private static boolean managedSent;
    private static boolean loggedOld;

    private HomeHotspots() {}

    /** True when homes should be reported: Chunk Steward API 7 is present and the switches are on. */
    static boolean wanted() {
        if (!HomeConfig.enabled || !HomeConfig.registerChunkStewardHotspots) return false;
        if (PipelineContext.apiV7()) return true;
        if (!loggedOld && net.minecraftforge.fml.common.Loader.isModLoaded("chunksteward")) {
            loggedOld = true;
            LOG.info("Chunk Steward is older than API 7: home hotspots are not reported, its bed detection stays on.");
        }
        return false;
    }

    /** A home was created, moved or removed, or the registry was loaded. */
    static void markChanged() {
        changed = true;
    }

    /** The overworld unloaded: the next world sends again. */
    static void onCleared() {
        changed = true;
        managedSent = false;
    }

    /** Overworld END tick. */
    public static void tick() {
        if (!changed) return;
        if (!wanted()) {
            if (managedSent) {
                PipelineContext.setHomeHotspotsManaged(false);
                managedSent = false;
            }
            changed = false;
            return;
        }
        changed = false;
        if (!managedSent) {
            PipelineContext.setHomeHotspotsManaged(true);
            managedSent = true;
            LOG.info("Reporting player homes to Chunk Steward as stage 2 hotspots.");
        }
        sync();
    }

    private static void sync() {
        Map<Integer, Set<Long>> byDimension = new HashMap<>();
        for (Integer dim : DimensionManager.getStaticDimensionIDs()) {
            byDimension.put(dim, new HashSet<>());
        }
        for (HomeRecord record : HomeRegistry.allRecords()) {
            byDimension.computeIfAbsent(record.dimension, d -> new HashSet<>())
                    .add(ChunkPos.asLong(record.bed.getX() >> 4, record.bed.getZ() >> 4));
        }
        for (Map.Entry<Integer, Set<Long>> e : byDimension.entrySet()) {
            List<Long> list = new ArrayList<>(e.getValue());
            long[] chunks = new long[list.size()];
            for (int i = 0; i < chunks.length; i++) chunks[i] = list.get(i);
            PipelineContext.setHomeHotspots(e.getKey(), chunks);
        }
    }
}
