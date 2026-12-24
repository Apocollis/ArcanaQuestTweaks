package com.apocollis.aqtweaks.rtg;

import com.apocollis.aqtweaks.ArcanaQuestTweaks;
import com.apocollis.aqtweaks.ArcanaQuestTweaksConfig;
import com.apocollis.aqtweaks.perf.StageTimer;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.BiomeProvider;
import net.minecraft.world.chunk.ChunkPrimer;
import net.minecraft.world.gen.structure.MapGenVillage;
import net.minecraft.world.gen.structure.StructureBoundingBox;
import net.minecraft.world.gen.structure.StructureVillagePieces;
import net.minecraftforge.common.BiomeDictionary;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import rtg.api.world.biome.IRealisticBiome;
import rtg.world.gen.ChunkGeneratorRTG;
import rtg.world.gen.ChunkLandscape;

import java.lang.reflect.Field;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Village placement: wet-column tests, ocean-like well veto, coast buffer, and land retry slots for buildings.
 */
public final class VillageLandHelper {

    public static final float STRONG_RIVER = 0.4F;
    public static final int VILLAGE_LAYOUT_RADIUS = 8;
    public static final int BANK_BLEND = 8;
    public static final float PATH_WET_FRACTION = 0.5F;
    /** RTG fills water up to y 62; noise below this is a submerged column. */
    public static final float WATER_SURFACE_NOISE = 62.5F;

    private static final ThreadLocal<Deque<World>> WORLDS = ThreadLocal.withInitial(ArrayDeque::new);
    private static final ThreadLocal<Deque<ChunkGeneratorRTG>> GENERATORS = ThreadLocal.withInitial(ArrayDeque::new);
    private static final ThreadLocal<Integer> SAMPLING = ThreadLocal.withInitial(() -> 0);
    private static final ThreadLocal<Deque<Map<Long, ChunkLandscape>>> COLUMN_LANDSCAPE =
            ThreadLocal.withInitial(ArrayDeque::new);
    private static final Map<World, MapGenVillage> STASHED_VILLAGE = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<World, ChunkGeneratorRTG> STASHED_RTG = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<StashKey, MapGenVillage> STASHED_VILLAGE_BY_DIM = new ConcurrentHashMap<>();
    private static final Map<StashKey, ChunkGeneratorRTG> STASHED_RTG_BY_DIM = new ConcurrentHashMap<>();
    private static final Set<String> VETTED_STARTS = ConcurrentHashMap.newKeySet();
    /** Successful path slides per start. Always on; not tied to the layout audit. */
    private static final ThreadLocal<IdentityHashMap<Object, Integer>> PATH_RETRY_COUNT =
            ThreadLocal.withInitial(IdentityHashMap::new);
    private static IBlockState loamyGrass;
    private static boolean loamyGrassLoaded;

    private VillageLandHelper() {}

    public static void pushWorld(World world) {
        WORLDS.get().push(world);
    }

    public static void popWorld() {
        Deque<World> stack = WORLDS.get();
        if (!stack.isEmpty()) {
            stack.pop();
        }
    }

    public static World currentWorld() {
        Deque<World> stack = WORLDS.get();
        return stack.isEmpty() ? null : stack.peek();
    }

    public static void pushGenerator(ChunkGeneratorRTG gen) {
        if (gen != null) GENERATORS.get().push(gen);
    }

    public static void popGenerator() {
        Deque<ChunkGeneratorRTG> stack = GENERATORS.get();
        if (!stack.isEmpty()) {
            stack.pop();
        }
    }

    /** Drops every pushed generator on this thread. A terrain worker has no outer frame to leave them in. */
    public static void clearGenerators() {
        GENERATORS.get().clear();
    }

    public static ChunkGeneratorRTG currentGenerator() {
        Deque<ChunkGeneratorRTG> stack = GENERATORS.get();
        return stack.isEmpty() ? null : stack.peek();
    }

    public static void stashGenerators(World world, MapGenVillage village, ChunkGeneratorRTG rtg) {
        if (world == null) return;
        StashKey key = stashKey(world);
        if (village != null) {
            STASHED_VILLAGE.put(world, village);
            if (key != null) STASHED_VILLAGE_BY_DIM.put(key, village);
        }
        if (rtg != null) {
            STASHED_RTG.put(world, rtg);
            if (key != null) STASHED_RTG_BY_DIM.put(key, rtg);
        }
    }

    public static MapGenVillage stashedVillage(World world) {
        if (world == null) return null;
        MapGenVillage direct = STASHED_VILLAGE.get(world);
        if (direct != null) return direct;
        StashKey key = stashKey(world);
        return key == null ? null : STASHED_VILLAGE_BY_DIM.get(key);
    }

    public static ChunkGeneratorRTG stashedRtg(World world) {
        if (world == null) return null;
        ChunkGeneratorRTG direct = STASHED_RTG.get(world);
        if (direct != null) return direct;
        StashKey key = stashKey(world);
        return key == null ? null : STASHED_RTG_BY_DIM.get(key);
    }

    public static void dropStash(World world) {
        if (world == null || world.isRemote) return;
        STASHED_VILLAGE.remove(world);
        STASHED_RTG.remove(world);
        StashKey key = stashKey(world);
        if (key != null) {
            STASHED_VILLAGE_BY_DIM.remove(key);
            STASHED_RTG_BY_DIM.remove(key);
        }
    }

    private static StashKey stashKey(World world) {
        if (world == null || world.provider == null) return null;
        try {
            return new StashKey(world.getSeed(), world.provider.getDimension());
        } catch (Throwable t) {
            com.apocollis.aqtweaks.util.LogOnce.warn("VillageLandHelper.stashKey", t);
            return null;
        }
    }

    private record StashKey(long seed, int dim) {}

    public static final class Events {
        static {
            // Unload is the first use of VillagePlate. EventSubscriptionTransformer
            // ClassReader-s it then; during stopServer the jar bytes can already be empty.
            VillagePlate.class.getName();
        }

        @SubscribeEvent
        public void onWorldUnload(WorldEvent.Unload event) {
            World world = event.getWorld();
            if (world == null || world.isRemote) return;
            dropStash(world);
            VillageWellCache.invalidateWorld(world);

            // Village records and plate heights are keyed by seed, not by dimension, and villages
            // are overworld-only. Only an overworld unload means the session is really over —
            // clearing on a Nether unload would wipe plates for a still-loaded overworld.
            if (world.provider != null && world.provider.getDimension() == 0) {
                long seed = world.getSeed();
                VillagePlate.forgetSeed(seed);
                VETTED_STARTS.removeIf(k -> k.startsWith(seed + ":"));
                VillageDebug.reset();
            }
        }
    }

    public static boolean isSamplingLandscape() {
        return SAMPLING.get() > 0;
    }

    public static void pushSampling() {
        SAMPLING.set(SAMPLING.get() + 1);
    }

    public static void popSampling() {
        SAMPLING.set(Math.max(0, SAMPLING.get() - 1));
    }

    /**
     * {@link #layoutVillageGrid} calls {@code gen.generate} once per nearby well chunk. Each of
     * those returns through {@code MixinMapGenVillageWorld}, which would otherwise run
     * {@link #forgetRejectedStarts} ~289 times per new chunk. Push this for the duration of one
     * layout pass so the mixin skips, then forget once at the end of the grid walk.
     */
    private static final ThreadLocal<Integer> LAYING_OUT = ThreadLocal.withInitial(() -> 0);

    public static boolean isLayingOut() {
        return LAYING_OUT.get() > 0;
    }

    public static void pushLayout() {
        LAYING_OUT.set(LAYING_OUT.get() + 1);
    }

    public static void popLayout() {
        LAYING_OUT.set(Math.max(0, LAYING_OUT.get() - 1));
    }

    /** Retry slot kinds recorded by the layout audit. Order is the order {@link #inlandCandidates} tries them. */
    public static final int SLOT_BACK = 0;
    public static final int SLOT_LATERAL = 1;
    public static final int SLOT_TOWARD_WELL = 2;
    public static final int SLOT_SPIRAL = 3;

    /**
     * Reuse {@code getLandscape} results while scanning one Start's road AABBs.
     * Nested pushes keep an inner scan from clearing an outer cache.
     */
    public static void pushColumnLandscapeCache() {
        COLUMN_LANDSCAPE.get().push(new HashMap<>());
    }

    public static void popColumnLandscapeCache() {
        Deque<Map<Long, ChunkLandscape>> stack = COLUMN_LANDSCAPE.get();
        if (!stack.isEmpty()) {
            stack.pop();
        }
    }

    private static Map<Long, ChunkLandscape> columnLandscapeCache() {
        Deque<Map<Long, ChunkLandscape>> stack = COLUMN_LANDSCAPE.get();
        return stack.isEmpty() ? null : stack.peek();
    }

    public static int minWellHeight() {
        int value = ArcanaQuestTweaksConfig.RtgModuleConfig.surface.villageMinWellHeight;
        return Math.max(1, Math.min(255, value));
    }

    public static float minWellHeightF() {
        return minWellHeight();
    }

    /**
     * BOP loamy grass ({@code biomesoplenty:grass} meta 2). Null if BOP is missing.
     * Used only to replace mud on the village plate.
     */
    public static IBlockState bopLoamyGrass() {
        if (!loamyGrassLoaded) {
            loamyGrassLoaded = true;
            loamyGrass = null;
            try {
                if (Loader.isModLoaded("biomesoplenty")) {
                    Block grass = ForgeRegistries.BLOCKS.getValue(new ResourceLocation("biomesoplenty", "grass"));
                    if (grass != null) {
                        loamyGrass = grass.getStateFromMeta(2);
                    }
                }
            } catch (Throwable logged) { com.apocollis.aqtweaks.util.LogOnce.warn("VillageLandHelper.loamyGrass", logged); }
        }
        return loamyGrass;
    }

    public static boolean isBopMud(IBlockState state) {
        if (state == null || state.getBlock() == null) return false;
        try {
            ResourceLocation name = state.getBlock().getRegistryName();
            return name != null && "biomesoplenty".equals(name.getNamespace()) && "mud".equals(name.getPath());
        } catch (Throwable t) {
            com.apocollis.aqtweaks.util.LogOnce.warn("VillageLandHelper.isBopMud", t);
            return false;
        }
    }

    /**
     * Houses and RC skip/retry on watercourses, not swamp-like land. Those pieces stay and get a land pad.
     * Ocean and river are always wet, even if a pack also tags them swamp. RTG {@code getRiverBiome()}
     * overlay counts when river strength is above {@link #STRONG_RIVER} (F3 River can paint while
     * {@code landscape.biome} is still forest/beach).
     */
    public static boolean isWaterAt(Object villageStart, int x, int z) {
        return isBuildingWet(villageStart, x, z);
    }

    public static boolean isBuildingWet(Object villageStart, int x, int z) {
        World world = currentWorld();
        if (world == null) {
            world = StructureAccess.getVillageStartWorld(villageStart);
        }
        if (world == null) {
            return isNeverRaiseAt(null, villageStart, x, z);
        }
        Map<Long, ChunkLandscape> cache = columnLandscapeCache();
        ChunkLandscape landscape = cache != null
                ? landscapeCached(world, x, z, cache)
                : sampleLandscape(world, x, z);
        if (isOceanOrRiverBiomeSources(world, world.getBiomeProvider(), landscape, x, z)) {
            return true;
        }
        int index = (x & 15) * 16 + (z & 15);
        return isLandscapeNeverRaise(landscape, index)
                || isRiverOverlayWatercourse(landscape, index);
    }

    public static boolean isFloodedAt(Object villageStart, int x, int z) {
        World world = currentWorld();
        if (world == null) {
            world = StructureAccess.getVillageStartWorld(villageStart);
        }
        if (world != null) {
            if (isNeverRaiseAt(world, x, z, columnLandscapeCache())) return true;
            return isRtgLandscapeLake(world, x, z);
        }
        if (isNeverRaiseAt(world, villageStart, x, z)) return true;
        return isRtgLandscapeLake(world, x, z);
    }

    public static boolean villageStartAllowed(World world, int chunkX, int chunkZ) {
        return startRejectReason(world, chunkX, chunkZ) == null;
    }

    /**
     * Veto only when the well column is never-raise (ocean/river biome or RTG river)
     * and there is no dry land within retry distance. Dry land below min well Y is kept and raised.
     * Land wells too close to ocean still fail the coast buffer. Nearby river does not cancel a dry well.
     */
    /** A village well closer than this to the spawn site plate is rejected, so village pieces never reach the site. */
    private static final int SPAWN_SITE_VILLAGE_CLEARANCE = 112;

    public static String startRejectReason(World world, int chunkX, int chunkZ) {
        if (world == null) return null;
        return VillageWellCache.startRejectReason(
                world, chunkX, chunkZ, () -> startRejectReasonUncached(world, chunkX, chunkZ));
    }

    private static String startRejectReasonUncached(World world, int chunkX, int chunkZ) {
        if (world == null) return null;
        int wellX = chunkX * 16 + 2;
        int wellZ = chunkZ * 16 + 2;
        if (com.apocollis.aqtweaks.rtg.spawnsite.SpawnSites.near(world, wellX, wellZ, SPAWN_SITE_VILLAGE_CLEARANCE)) {
            return "spawn_site";
        }
        BiomeProvider provider = world.getBiomeProvider();
        Biome biome = StructureAccess.getBiome(provider, wellX, wellZ);
        if (isNeverRaiseAt(world, wellX, wellZ)) {
            if (findDryWell(world, wellX, wellZ) != null) {
                return null;
            }
            if (isOceanBiome(biome)) {
                return "ocean_well " + biomeId(biome);
            }
            return "river_well " + biomeId(biome);
        }
        String coast = coastOceanRejectReason(provider, wellX, wellZ);
        if (coast != null) return coast;
        return null;
    }

    public static int[] resolvedWellXZ(World world, int wellX, int wellZ) {
        if (world == null || !isNeverRaiseAt(world, wellX, wellZ)) {
            return new int[] {wellX, wellZ};
        }
        int[] dry = findDryWell(world, wellX, wellZ);
        return dry != null ? dry : new int[] {wellX, wellZ};
    }

    public static int[] resolvedWellForChunk(World world, int chunkX, int chunkZ) {
        return resolvedWellXZ(world, chunkX * 16 + 2, chunkZ * 16 + 2);
    }

    /**
     * First dry (not never-raise) column within {@code villageWaterRetryDistance}, Chebyshev rings.
     */
    public static int[] findDryWell(World world, int wellX, int wellZ) {
        if (world == null) return null;
        return VillageWellCache.findDryWell(
                world, wellX, wellZ, () -> findDryWellUncached(world, wellX, wellZ));
    }

    private static int[] findDryWellUncached(World world, int wellX, int wellZ) {
        if (world == null) return null;
        int max = Math.max(0, ArcanaQuestTweaksConfig.RtgModuleConfig.surface.villageWaterRetryDistance);
        if (max <= 0) return null;
        Map<Long, ChunkLandscape> cache = new HashMap<>();
        for (int r = 1; r <= max; r++) {
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                    int x = wellX + dx;
                    int z = wellZ + dz;
                    if (!isNeverRaiseAt(world, x, z, cache)) {
                        return new int[] {x, z};
                    }
                }
            }
        }
        return null;
    }

    public static void offsetStructureStart(Object start, int dx, int dz) {
        if (start == null || (dx == 0 && dz == 0)) return;
        for (Object piece : StructureAccess.getStructureStartComponents(start)) {
            StructureAccess.offsetStructureComponent(piece, dx, 0, dz);
        }
        StructureAccess.updateStructureStartBoundingBox(start);
    }

    /**
     * Drop Starts that fail {@link #startRejectReason} from {@code structureMap} and the plate cache.
     * {@code /locate Village} reads the map, so a vetoed well must not remain there.
     * Walked river/ocean wells pass {@code startRejectReason} and are kept.
     */
    public static void forgetRejectedStarts(MapGenVillage gen, World world) {
        if (gen == null || world == null) return;
        if (!ArcanaQuestTweaksConfig.RtgModuleConfig.surface.rejectCoastalVillageStarts) return;
        List<Object> snapshot = new ArrayList<>();
        for (Object start : StructureAccess.getMapGenStructureStarts(gen)) {
            snapshot.add(start);
        }
        long seed = world.getSeed();
        for (Object start : snapshot) {
            int cx = StructureAccess.getStructureStartChunkX(start);
            int cz = StructureAccess.getStructureStartChunkZ(start);
            if (cx == Integer.MIN_VALUE || cz == Integer.MIN_VALUE) continue;
            String key = seed + ":" + cx + "," + cz;
            if (VETTED_STARTS.contains(key)) continue;
            if (VETTED_STARTS.size() > 20000) VETTED_STARTS.clear();
            String reason = startRejectReason(world, cx, cz);
            if (reason == null) {
                if (!isLayingOut()) {
                    VETTED_STARTS.add(key);
                }
                continue;
            }
            StructureAccess.removeStructureStart(gen, cx, cz);
            VillagePlate.forget(world, start, cx, cz);
            if (VillageDebug.once("forget:" + seed + ":" + cx + "," + cz)) {
                VillageDebug.log("forget chunk=%d,%d well=%d,%d %s",
                        cx, cz, cx * 16 + 2, cz * 16 + 2, reason);
            }
        }
    }

    /**
     * Populate-time check on the remembered well column. Layout can treat a well as dry before
     * RTG terrain exists; do not cache that in {@link #VETTED_STARTS}. If the well is still
     * never-raise here, walk inland or drop the Start so {@code /locate} and paste cannot keep
     * an ocean well. Returns {@code true} when the Start was removed (caller should skip paste).
     */
    public static boolean relocateOrDropWetWell(MapGenVillage gen, World world, Object start) {
        if (gen == null || world == null || start == null) return false;
        if (!ArcanaQuestTweaksConfig.RtgModuleConfig.surface.rejectCoastalVillageStarts) return false;
        int cx = StructureAccess.getStructureStartChunkX(start);
        int cz = StructureAccess.getStructureStartChunkZ(start);
        if (cx == Integer.MIN_VALUE || cz == Integer.MIN_VALUE) return false;
        long seed = world.getSeed();
        int wellX = cx * 16 + 2;
        int wellZ = cz * 16 + 2;
        for (VillagePlate.Record rec : VillagePlate.starts(seed)) {
            if (rec.start == start) {
                wellX = rec.wellX;
                wellZ = rec.wellZ;
                break;
            }
        }
        String key = seed + ":" + cx + "," + cz;
        if (!isNeverRaiseAt(world, wellX, wellZ)) {
            VETTED_STARTS.add(key);
            return false;
        }
        int[] dry = findDryWell(world, wellX, wellZ);
        if (dry != null) {
            int dx = dry[0] - wellX;
            int dz = dry[1] - wellZ;
            if (dx != 0 || dz != 0) {
                offsetStructureStart(start, dx, dz);
                VillagePlate.remember(world, start, cx, cz, dry[0], dry[1]);
                VillageDebug.log("well-walk populate chunk=%d,%d from=%d,%d to=%d,%d",
                        cx, cz, wellX, wellZ, dry[0], dry[1]);
            }
            VETTED_STARTS.add(key);
            return false;
        }
        StructureAccess.removeStructureStart(gen, cx, cz);
        VillagePlate.forget(world, start, cx, cz);
        if (VillageDebug.once("forget-paste:" + seed + ":" + cx + "," + cz)) {
            VillageDebug.log("forget paste chunk=%d,%d well=%d,%d ocean_well",
                    cx, cz, wellX, wellZ);
        }
        return true;
    }

    /**
     * Snapshot iterator for {@code StructureStart.generateStructure}. Nested populate (water ticks
     * loading a neighbor chunk) must not CME the live {@code LinkedList}. {@code Iterator.remove()}
     * still drops the piece from the live list.
     */
    @SuppressWarnings({"rawtypes", "unchecked"})
    public static Iterator snapshotStructureIterator(List list) {
        if (list == null) {
            return Collections.emptyIterator();
        }
        List live = list;
        Iterator snap = new ArrayList<>(list).iterator();
        return new Iterator() {
            private Object last;

            @Override
            public boolean hasNext() {
                return snap.hasNext();
            }

            @Override
            public Object next() {
                last = snap.next();
                return last;
            }

            @Override
            public void remove() {
                if (last != null) {
                    live.remove(last);
                }
            }
        };
    }

    /**
     * Reject a land/beach well if ocean-like is closer than the coast buffer. 0 = well column only.
     * Nearby river does not cancel a dry well.
     */
    private static String coastOceanRejectReason(BiomeProvider provider, int wellX, int wellZ) {
        int buffer = Math.max(0, ArcanaQuestTweaksConfig.RtgModuleConfig.surface.villageCoastBuffer);
        if (buffer <= 0 || provider == null) return null;
        int limit = buffer - 1;
        for (int dx = -limit; dx <= limit; dx += 2) {
            for (int dz = -limit; dz <= limit; dz += 2) {
                if (dx == 0 && dz == 0) continue;
                if (Math.max(Math.abs(dx), Math.abs(dz)) >= buffer) continue;
                Biome nearby = StructureAccess.getBiome(provider, wellX + dx, wellZ + dz);
                if (isOceanBiome(nearby)) {
                    return "coast_ocean " + biomeId(nearby);
                }
            }
        }
        return null;
    }

    /**
     * Ocean and river columns are never raised or plated, even inside a house or road box.
     * Also true when RTG river strength is high even if the biome provider says plains.
     */
    public static boolean isNeverRaiseBiome(Biome biome) {
        return isOceanOrRiverBiome(biome);
    }

    public static boolean isNeverRaiseAt(World world, int x, int z) {
        return isNeverRaiseAt(world, x, z, null);
    }

    public static boolean isNeverRaiseAt(World world, Object villageStart, int x, int z) {
        if (world != null) {
            return isNeverRaiseAt(world, x, z, null);
        }
        BiomeProvider provider = StructureAccess.getVillageStartBiomeProvider(villageStart);
        return isNeverRaiseBiome(StructureAccess.getBiome(provider, x, z));
    }

    public static boolean isNeverRaiseColumn(Biome biome, ChunkLandscape landscape, int index) {
        return isNeverRaiseBiome(biome)
                || isNeverRaiseBiome(landscapeBaseBiome(landscape, index))
                || isLandscapeNeverRaise(landscape, index);
    }

    /**
     * Ocean/river as F3 shows it: provider, RTG {@code landscape.biome}, or loaded chunk array.
     * Does not use river <em>noise</em> (desert paths over river noise stay).
     */
    public static boolean isOceanOrRiverColumnBiome(World world, int x, int z) {
        if (world == null) return false;
        Map<Long, ChunkLandscape> cache = columnLandscapeCache();
        ChunkLandscape landscape = cache != null
                ? landscapeCached(world, x, z, cache)
                : sampleLandscape(world, x, z);
        return isOceanOrRiverBiomeSources(world, world.getBiomeProvider(), landscape, x, z);
    }

    public static boolean isOceanOrRiverColumnBiome(World world, BiomeProvider provider,
                                                    ChunkLandscape landscape, int x, int z) {
        BiomeProvider biomes = provider;
        if (biomes == null && world != null) {
            biomes = world.getBiomeProvider();
        }
        ChunkLandscape land = landscape;
        if (land == null && world != null) {
            Map<Long, ChunkLandscape> cache = columnLandscapeCache();
            land = cache != null ? landscapeCached(world, x, z, cache) : sampleLandscape(world, x, z);
        }
        return isOceanOrRiverBiomeSources(world, biomes, land, x, z);
    }

    /**
     * Ocean/river biome, or strong RTG river noise that is actually under water. Inside the hard pad
     * this keeps Land of Lakes / forest watercourses open while dry desert river noise still plates.
     * Flatten never writes these columns, so the flattened noise seen by seal stays below water too.
     */
    public static boolean isVillageWaterColumn(World world, BiomeProvider provider,
                                               ChunkLandscape landscape, int x, int z) {
        BiomeProvider biomes = provider;
        if (biomes == null && world != null) {
            biomes = world.getBiomeProvider();
        }
        ChunkLandscape land = landscape;
        if (land == null && world != null) {
            Map<Long, ChunkLandscape> cache = columnLandscapeCache();
            land = cache != null ? landscapeCached(world, x, z, cache) : sampleLandscape(world, x, z);
        }
        if (isOceanOrRiverBiomeSources(world, biomes, land, x, z)) return true;
        return isFloodedWatercourse(land, (x & 15) * 16 + (z & 15));
    }

    public static boolean isFloodedWatercourse(ChunkLandscape landscape, int index) {
        if (!isLandscapeNeverRaise(landscape, index)) return false;
        return landscape.noise != null && index < landscape.noise.length
                && landscape.noise[index] < WATER_SURFACE_NOISE;
    }

    private static boolean isOceanColumn(World world, BiomeProvider provider,
                                         ChunkLandscape landscape, int x, int z) {
        if (isOceanBiome(StructureAccess.getBiome(provider, x, z))) return true;
        if (isOceanBiome(landscapeBaseBiome(landscape, (x & 15) * 16 + (z & 15)))) return true;
        if (chunkExists(world, x >> 4, z >> 4)) {
            try {
                if (isOceanBiome(world.getBiome(new BlockPos(x, 64, z)))) return true;
            } catch (Throwable logged) { com.apocollis.aqtweaks.util.LogOnce.warn("VillageLandHelper.oceanBiome", logged); }
        }
        return false;
    }

    private static boolean isOceanOrRiverBiomeSources(World world, BiomeProvider provider,
                                                      ChunkLandscape landscape, int x, int z) {
        if (isNeverRaiseBiome(StructureAccess.getBiome(provider, x, z))) return true;
        int index = (x & 15) * 16 + (z & 15);
        if (isNeverRaiseBiome(landscapeBaseBiome(landscape, index))) return true;
        if (chunkExists(world, x >> 4, z >> 4)) {
            try {
                if (isNeverRaiseBiome(world.getBiome(new BlockPos(x, 64, z)))) return true;
            } catch (Throwable logged) { com.apocollis.aqtweaks.util.LogOnce.warn("VillageLandHelper.neverRaiseBiome", logged); }
        }
        return false;
    }

    public static Biome landscapeBaseBiome(ChunkLandscape landscape, int index) {
        if (landscape == null || landscape.biome == null) return null;
        if (index < 0 || index >= landscape.biome.length) return null;
        IRealisticBiome realistic = landscape.biome[index];
        if (realistic == null) return null;
        try {
            return realistic.baseBiome();
        } catch (Throwable t) {
            com.apocollis.aqtweaks.util.LogOnce.warn("VillageLandHelper.landscapeBaseBiome", t);
            return null;
        }
    }

    /**
     * RTG {@link IRealisticBiome#getRiverBiome()} when river noise is a watercourse. Landscape
     * {@code biome[]} is often still forest/beach; F3 River comes from this overlay.
     */
    private static boolean isRiverOverlayWatercourse(ChunkLandscape landscape, int index) {
        if (landscape == null || landscape.biome == null || landscape.river == null) return false;
        if (index < 0 || index >= landscape.biome.length || index >= landscape.river.length) return false;
        if (Math.abs(landscape.river[index]) <= STRONG_RIVER) return false;
        IRealisticBiome realistic = landscape.biome[index];
        if (realistic == null) return false;
        try {
            IRealisticBiome river = realistic.getRiverBiome();
            if (river != null && isNeverRaiseBiome(river.baseBiome())) {
                return true;
            }
            var riverType = realistic.getRiverType();
            return riverType != null && isNeverRaiseBiome(riverType.getBiome());
        } catch (Throwable t) {
            com.apocollis.aqtweaks.util.LogOnce.warn("VillageLandHelper.isRiverOverlayWatercourse", t);
            return false;
        }
    }

    private static boolean chunkExists(World world, int cx, int cz) {
        return VillageWellCache.chunkExists(world, cx, cz);
    }

    private static boolean isNeverRaiseAt(World world, int x, int z, Map<Long, ChunkLandscape> cache) {
        if (world == null) return false;
        ChunkLandscape landscape = cache != null ? landscapeCached(world, x, z, cache) : sampleLandscape(world, x, z);
        if (isOceanOrRiverBiomeSources(world, world.getBiomeProvider(), landscape, x, z)) return true;
        int index = (x & 15) * 16 + (z & 15);
        return isLandscapeNeverRaise(landscape, index);
    }

    private static ChunkLandscape landscapeCached(World world, int x, int z, Map<Long, ChunkLandscape> cache) {
        long key = ChunkPos.asLong(x >> 4, z >> 4);
        if (cache.containsKey(key)) return cache.get(key);
        ChunkLandscape landscape = sampleLandscape(world, x, z);
        if (landscape != null) {
            cache.put(key, landscape);
        }
        return landscape;
    }

    /**
     * Swamp-like land that may be raised under houses. Never ocean or river.
     */
    public static boolean isSwampLikeForRaise(Biome biome) {
        if (isNeverRaiseBiome(biome)) return false;
        return isSwampBiome(biome);
    }

    /**
     * True for ocean/river biome, or RTG water that is not swamp-like (those get a rounded pad instead).
     */
    public static boolean isFlattenSkipColumn(BiomeProvider provider, ChunkLandscape landscape, int index, int worldX, int worldZ) {
        if (isOceanOrRiverBiomeSources(null, provider, landscape, worldX, worldZ)) return true;
        return isLandscapeNeverRaise(landscape, index);
    }

    public static boolean isWetColumn(BiomeProvider provider, ChunkLandscape landscape, int index, int worldX, int worldZ) {
        return isFlattenSkipColumn(provider, landscape, index, worldX, worldZ);
    }

    /** Bits of the per-biome classification: all four answers are pure functions of the Biome. */
    private static final Logger LOGGER = LogManager.getLogger(ArcanaQuestTweaks.MODID);
    private static final int BC_OCEAN = 1;
    private static final int BC_OCEAN_OR_RIVER = 2;
    private static final int BC_BEACH = 4;
    private static final int BC_SWAMP_TAGGED = 8;
    private static final Map<Biome, Integer> BIOME_CLASS = new ConcurrentHashMap<>();
    private static volatile boolean biomeClassMismatchLogged;

    private static int biomeClass(Biome biome) {
        Integer cached = BIOME_CLASS.get(biome);
        if (cached == null) {
            int bits = (isOceanBiomeUncached(biome) ? BC_OCEAN : 0)
                    | (isOceanOrRiverBiomeUncached(biome) ? BC_OCEAN_OR_RIVER : 0)
                    | (isBeachBiomeUncached(biome) ? BC_BEACH : 0)
                    | (swampTaggedUncached(biome) ? BC_SWAMP_TAGGED : 0);
            cached = BIOME_CLASS.putIfAbsent(biome, bits);
            if (cached == null) cached = bits;
        }
        return cached;
    }

    private static boolean biomeClassBit(Biome biome, int bit, boolean uncached, String what) {
        boolean cached = (biomeClass(biome) & bit) != 0;
        if (ArcanaQuestTweaksConfig.RtgModuleConfig.surface.verifyBiomeClassCache
                && cached != uncached && !biomeClassMismatchLogged) {
            biomeClassMismatchLogged = true;
            LOGGER.error("[AQ-VERIFY] biome class cache mismatch {} for {}: cached={} uncached={}",
                    what, biomeId(biome), cached, uncached);
        }
        return cached;
    }

    /**
     * Ocean, kelp forest, coral reef, and similar water biomes. Pure beach is not ocean.
     */
    public static boolean isOceanBiome(Biome biome) {
        if (biome == null) return false;
        return biomeClassBit(biome, BC_OCEAN, verifyOn() && isOceanBiomeUncached(biome), "ocean");
    }

    public static boolean isOceanOrRiverBiome(Biome biome) {
        if (biome == null) return false;
        return biomeClassBit(biome, BC_OCEAN_OR_RIVER, verifyOn() && isOceanOrRiverBiomeUncached(biome), "oceanOrRiver");
    }

    public static boolean isBeachBiome(Biome biome) {
        if (biome == null) return false;
        return biomeClassBit(biome, BC_BEACH, verifyOn() && isBeachBiomeUncached(biome), "beach");
    }

    private static boolean swampTagged(Biome biome) {
        if (biome == null) return false;
        return biomeClassBit(biome, BC_SWAMP_TAGGED, verifyOn() && swampTaggedUncached(biome), "swampTagged");
    }

    private static boolean verifyOn() {
        return ArcanaQuestTweaksConfig.RtgModuleConfig.surface.verifyBiomeClassCache;
    }

    public static boolean isSwampBiome(Biome biome) {
        if (biome == null || isBeachBiome(biome) || isNeverRaiseBiome(biome)) return false;
        return swampTagged(biome);
    }

    private static boolean isOceanBiomeUncached(Biome biome) {
        if (oceanLikeName(biome)) return true;
        if (isBeachBiomeUncached(biome)) return false;
        try {
            if (BiomeDictionary.hasType(biome, BiomeDictionary.Type.OCEAN)) {
                return true;
            }
            if (swampTaggedUncached(biome)) return false;
            return BiomeDictionary.hasType(biome, BiomeDictionary.Type.WATER);
        } catch (Throwable t) {
            com.apocollis.aqtweaks.util.LogOnce.warn("VillageLandHelper.isOceanBiomeUncached", t);
            return false;
        }
    }

    private static boolean isOceanOrRiverBiomeUncached(Biome biome) {
        if (isOceanBiomeUncached(biome)) return true;
        if (isBeachBiomeUncached(biome)) return false;
        try {
            if (BiomeDictionary.hasType(biome, BiomeDictionary.Type.RIVER)) {
                return true;
            }
            if (biome.getRegistryName() == null) return false;
            String name = biome.getRegistryName().toString().toLowerCase();
            return name.contains("river") && !name.contains("dried");
        } catch (Throwable t) {
            com.apocollis.aqtweaks.util.LogOnce.warn("VillageLandHelper.isOceanOrRiverBiomeUncached", t);
            return false;
        }
    }

    private static boolean isBeachBiomeUncached(Biome biome) {
        try {
            if (BiomeDictionary.hasType(biome, BiomeDictionary.Type.BEACH)) {
                return true;
            }
            if (biome.getRegistryName() == null) return false;
            return biome.getRegistryName().toString().toLowerCase().contains("beach");
        } catch (Throwable t) {
            com.apocollis.aqtweaks.util.LogOnce.warn("VillageLandHelper.isBeachBiomeUncached", t);
            return false;
        }
    }

    private static boolean swampTaggedUncached(Biome biome) {
        try {
            if (BiomeDictionary.hasType(biome, BiomeDictionary.Type.SWAMP)) {
                return true;
            }
            if (biome.getRegistryName() == null) return false;
            String name = biome.getRegistryName().toString().toLowerCase();
            return name.contains("swamp") || name.contains("marsh") || name.contains("bog")
                    || name.contains("wetland") || name.contains("bayou")
                    || name.contains("mangrove") || name.contains("fen")
                    || name.contains("moor") || name.contains("peat") || name.contains("muskeg");
        } catch (Throwable t) {
            com.apocollis.aqtweaks.util.LogOnce.warn("VillageLandHelper.swampTaggedUncached", t);
            return false;
        }
    }

    private static boolean oceanLikeName(Biome biome) {
        try {
            if (biome == null || biome.getRegistryName() == null) return false;
            String name = biome.getRegistryName().toString().toLowerCase();
            return name.contains("ocean") || name.contains("kelp") || name.contains("coral")
                    || name.contains("reef") || name.contains("atoll") || name.contains("lagoon");
        } catch (Throwable t) {
            com.apocollis.aqtweaks.util.LogOnce.warn("VillageLandHelper.oceanLikeName", t);
            return false;
        }
    }

    public static String biomeId(Biome biome) {
        if (biome == null || biome.getRegistryName() == null) return "unknown";
        return biome.getRegistryName().toString();
    }

    public static boolean isVillageRoad(Object component) {
        if (component == null) return false;
        String name = component.getClass().getName();
        return name.contains("StructureVillagePieces$Path")
                || name.contains("StructureVillagePieces$Road")
                || name.contains("StructureVillagePieces.Path")
                || name.contains("StructureVillagePieces.Road");
    }

    public static boolean isVillageWellOrStart(Object component) {
        return component instanceof StructureVillagePieces.Start
                || component instanceof StructureVillagePieces.Well;
    }

    public static boolean isVillagePlatePad(Object component) {
        return component instanceof VillagePieceVillagePlate;
    }

    /**
     * Drop a layout piece from the start lists so it cannot paste or grow more roads/houses.
     */
    public static void removeVillagePiece(Object start, List<?> pieces, Object placed) {
        if (placed == null) return;
        VillageLayoutAudit.drop(placed);
        if (pieces != null) {
            pieces.remove(placed);
        }
        if (start == null) return;
        for (Class<?> type = start.getClass(); type != null && type != Object.class; type = type.getSuperclass()) {
            for (Field field : type.getDeclaredFields()) {
                if (!List.class.isAssignableFrom(field.getType())) continue;
                try {
                    field.setAccessible(true);
                    Object list = field.get(start);
                    if (list instanceof List) {
                        ((List<?>) list).remove(placed);
                    }
                } catch (Throwable t) {
                    com.apocollis.aqtweaks.util.LogOnce.warn("VillageLandHelper.removeVillagePiece", t);
                }
            }
        }
    }

    /**
     * Drop every piece appended after {@code sizeBefore}, including a wet path and the pieces it built.
     */
    public static void removePiecesAddedSince(Object start, List<?> pieces, int sizeBefore) {
        if (pieces == null) return;
        int guard = pieces.size() + 1;
        while (pieces.size() > sizeBefore && guard-- > 0) {
            Object piece = pieces.get(pieces.size() - 1);
            int size = pieces.size();
            removeVillagePiece(start, pieces, piece);
            if (pieces.size() >= size) {
                pieces.remove(pieces.size() - 1);
            }
        }
    }

    /** True when this start has already used its path slides, or the cap is 0. */
    public static boolean pathRetryBlocked(Object start) {
        int cap = ArcanaQuestTweaksConfig.RtgModuleConfig.surface.villagePathRetryCap;
        if (cap <= 0) return true;
        if (start == null) return true;
        Integer used = PATH_RETRY_COUNT.get().get(start);
        return used != null && used >= cap;
    }

    public static void notePathRetry(Object start) {
        if (start == null) return;
        IdentityHashMap<Object, Integer> map = PATH_RETRY_COUNT.get();
        Integer used = map.get(start);
        map.put(start, used == null ? 1 : used + 1);
    }

    public static void clearPathRetries() {
        PATH_RETRY_COUNT.get().clear();
    }

    /**
     * Layout the current chunk plus nearby village wells.
     * Wells sit at a seeded offset inside each spacing cell, not at the cell origin.
     */
    public static void layoutVillageGrid(MapGenVillage gen, World world, int cx, int cz, ChunkPrimer primer) {
        if (gen == null || world == null) return;
        long t0 = StageTimer.start();
        pushLayout();
        try {
            layoutVillageGridBody(gen, world, cx, cz, primer);
        } finally {
            try {
                pushWorld(world);
                try {
                    VillageLayoutAudit.flush(world);
                } finally {
                    popWorld();
                }
            } finally {
                popLayout();
                if (!isLayingOut()) clearPathRetries();
                StageTimer.end("village.layout", t0);
            }
        }
    }

    private static void layoutVillageGridBody(MapGenVillage gen, World world, int cx, int cz, ChunkPrimer primer) {
        int startsBefore = structureStartCount(gen);
        gen.generate(world, cx, cz, primer);
        int spacing = StructureAccess.getVillageDistance(gen);
        if (spacing < 9) spacing = 32;
        int minTown = StructureAccess.getVillageMinDistance(gen);
        if (minTown < 1 || minTown >= spacing) minTown = 8;
        int minCellX = villageCell(cx - VILLAGE_LAYOUT_RADIUS, spacing);
        int maxCellX = villageCell(cx + VILLAGE_LAYOUT_RADIUS, spacing);
        int minCellZ = villageCell(cz - VILLAGE_LAYOUT_RADIUS, spacing);
        int maxCellZ = villageCell(cz + VILLAGE_LAYOUT_RADIUS, spacing);
        if (minCellX > maxCellX) {
            int tmp = minCellX;
            minCellX = maxCellX;
            maxCellX = tmp;
        }
        if (minCellZ > maxCellZ) {
            int tmp = minCellZ;
            minCellZ = maxCellZ;
            maxCellZ = tmp;
        }
        long seed = world.getSeed();
        stashGenerators(world, gen, currentGenerator());
        for (int cellX = minCellX; cellX <= maxCellX; cellX++) {
            for (int cellZ = minCellZ; cellZ <= maxCellZ; cellZ++) {
                int[] well = villageWellChunk(seed, cellX, cellZ, spacing, minTown);
                int gx = well[0];
                int gz = well[1];
                if (gx == cx && gz == cz) continue;
                gen.generate(world, gx, gz, primer);
                if (VillageDebug.once("layout:" + seed + ":" + cellX + "," + cellZ)) {
                    VillageDebug.log("layout cell=%d,%d origin=%d,%d wellChunk=%d,%d hit=%s",
                            cellX, cellZ, cellX * spacing, cellZ * spacing, gx, gz,
                            villageStartAt(world, gx, gz) ? "yes" : "no");
                }
            }
        }
        if (structureStartCount(gen) != startsBefore) {
            forgetRejectedStarts(gen, world);
        }
    }

    private static int structureStartCount(MapGenVillage gen) {
        int n = 0;
        for (Object ignored : StructureAccess.getMapGenStructureStarts(gen)) {
            n++;
        }
        return n;
    }

    /**
     * Vanilla {@code MapGenVillage} cell index. Matches toward-zero division after the
     * negative-chunk subtract, not {@code floorDiv}.
     */
    public static int villageCell(int chunk, int spacing) {
        int c = chunk;
        if (c < 0) {
            c -= spacing - 1;
        }
        return c / spacing;
    }

    /**
     * Well chunk inside a village cell. Same RNG as vanilla {@code canSpawnStructureAtCoords}
     * ({@code World.setRandomSeed(cellX, cellZ, 10387312)}) without mutating {@code world.rand}.
     */
    public static int[] villageWellChunk(long worldSeed, int cellX, int cellZ, int spacing, int minTown) {
        int span = Math.max(1, spacing - minTown);
        long rngSeed = (long) cellX * 341873128712L
                + (long) cellZ * 132897987541L
                + worldSeed
                + 10387312L;
        Random random = new Random(rngSeed);
        return new int[] {
                cellX * spacing + random.nextInt(span),
                cellZ * spacing + random.nextInt(span)
        };
    }

    static boolean villageStartAt(World world, int chunkX, int chunkZ) {
        if (world == null) return false;
        int wellX = chunkX * 16 + 2;
        int wellZ = chunkZ * 16 + 2;
        for (VillagePlate.Record rec : VillagePlate.starts(world.getSeed())) {
            if (rec.wellX == wellX && rec.wellZ == wellZ) return true;
            int cx = StructureAccess.getStructureStartChunkX(rec.start);
            int cz = StructureAccess.getStructureStartChunkZ(rec.start);
            if (cx == chunkX && cz == chunkZ) return true;
        }
        return false;
    }

    public static boolean isAabbWet(Object villageStart, Object component) {
        return isAabbWet(villageStart, component, false);
    }

    public static boolean isAabbFlooded(Object villageStart, Object component) {
        return isAabbWet(villageStart, component, true);
    }

    /**
     * True only if every column is flooded. Mixed road + puddle still plates with houses.
     * Fully flooded roads are omitted from layout (no wooden docks).
     */
    public static boolean isAabbFullyFlooded(Object villageStart, Object component) {
        return wetFraction(villageStart, component, true) >= 1.0F;
    }

    /**
     * True if at least half the path columns are wet. Keeps a forest path with a puddle;
     * drops a plank bridge over a lake.
     *
     * <p>Counts flooded columns, so RTG landscape lakes are included. Counting only never-raise
     * columns (biome ocean/river) let plank bridges span lakes, which is the case this test exists
     * to catch. A fully flooded path scores 1.0 here, so no separate check is needed.
     */
    public static boolean isAabbMostlyWet(Object villageStart, Object component) {
        return pathWetFraction(villageStart, component) >= PATH_WET_FRACTION;
    }

    /**
     * True if any column is ocean-like or river <em>biome</em>. RTG river noise on desert/mesa
     * land does not drop the path (those columns still plate inside the component pad).
     */
    public static boolean isAabbTouchesOceanOrRiver(Object villageStart, Object component) {
        int[] box = StructureAccess.getStructureComponentBoxXZ(component);
        if (box == null) return false;
        BiomeProvider provider = StructureAccess.getVillageStartBiomeProvider(villageStart);
        World world = currentWorld();
        if (world == null) {
            world = StructureAccess.getVillageStartWorld(villageStart);
        }
        BiomeProvider biomes = provider;
        if (biomes == null && world != null) {
            biomes = world.getBiomeProvider();
        }
        Map<Long, ChunkLandscape> cache = columnLandscapeCache();
        if (cache == null) {
            cache = new HashMap<>();
        }
        for (int x = box[0]; x <= box[1]; x++) {
            for (int z = box[2]; z <= box[3]; z++) {
                ChunkLandscape land = world != null ? landscapeCached(world, x, z, cache) : null;
                if (isOceanOrRiverBiomeSources(world, biomes, land, x, z)) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Drop a path that crosses ocean/river, or that is mostly lake outside the village pad.
     * Flooded swamp and lake inside another kept piece's pad count as dry, because flatten raises them.
     * A river crossing that {@link #isBridgeablePath} accepts stays and becomes a bridge at paste.
     */
    public static boolean shouldOmitPath(Object villageStart, Object component) {
        if (!isAabbTouchesOceanOrRiver(villageStart, component)
                && !isAabbMostlyWet(villageStart, component)) {
            return false;
        }
        return !isBridgeablePath(villageStart, component);
    }

    public static boolean isBridgeablePath(Object villageStart, Object component) {
        if (!ArcanaQuestTweaksConfig.RtgModuleConfig.surface.villageRiverBridges) return false;
        int run = bridgeRun(villageStart, component);
        return run > 0 && run <= Math.max(1, ArcanaQuestTweaksConfig.RtgModuleConfig.surface.villageBridgeMaxSpan);
    }

    /**
     * Longest water run along the road's long axis, or -1 if any column is ocean or either end is wet.
     * A slice is wet if any column across the road width is {@link #isVillageWaterColumn}.
     */
    public static int bridgeRun(Object villageStart, Object component) {
        int[] box = StructureAccess.getStructureComponentBoxXZ(component);
        if (box == null) return -1;
        World world = currentWorld();
        if (world == null) {
            world = StructureAccess.getVillageStartWorld(villageStart);
        }
        if (world == null) return -1;
        BiomeProvider provider = StructureAccess.getVillageStartBiomeProvider(villageStart);
        if (provider == null) {
            provider = world.getBiomeProvider();
        }
        boolean alongX = box[1] - box[0] >= box[3] - box[2];
        int axisMin = alongX ? box[0] : box[2];
        int axisMax = alongX ? box[1] : box[3];
        int crossMin = alongX ? box[2] : box[0];
        int crossMax = alongX ? box[3] : box[1];
        int best = 0;
        int run = 0;
        boolean firstWet = false;
        boolean lastWet = false;
        pushColumnLandscapeCache();
        try {
            Map<Long, ChunkLandscape> cache = columnLandscapeCache();
            for (int a = axisMin; a <= axisMax; a++) {
                boolean wet = false;
                for (int c = crossMin; c <= crossMax; c++) {
                    int x = alongX ? a : c;
                    int z = alongX ? c : a;
                    ChunkLandscape land = landscapeCached(world, x, z, cache);
                    if (isOceanColumn(world, provider, land, x, z)) return -1;
                    if (isVillageWaterColumn(world, provider, land, x, z)) {
                        wet = true;
                    }
                }
                if (a == axisMin) firstWet = wet;
                lastWet = wet;
                run = wet ? run + 1 : 0;
                best = Math.max(best, run);
            }
        } finally {
            popColumnLandscapeCache();
        }
        if (firstWet || lastWet) return -1;
        return best;
    }

    /**
     * Wet profile of a road for {@link VillageBridgeRule}: per slice along its long axis, whether any column across
     * the width is water; {@code ocean} when any column is ocean. Null when the road is dry along its whole length
     * or its world cannot be read. Pure landscape, so every chunk clip gets the same answer.
     */
    public static VillageBridgeRule.Wet wetProfile(Object villageStart, Object component) {
        int[] box = StructureAccess.getStructureComponentBoxXZ(component);
        if (box == null) return null;
        World world = currentWorld();
        if (world == null) {
            world = StructureAccess.getVillageStartWorld(villageStart);
        }
        if (world == null) return null;
        BiomeProvider provider = StructureAccess.getVillageStartBiomeProvider(villageStart);
        if (provider == null) {
            provider = world.getBiomeProvider();
        }
        boolean alongX = box[1] - box[0] >= box[3] - box[2];
        int axisMin = alongX ? box[0] : box[2];
        int axisMax = alongX ? box[1] : box[3];
        int crossMin = alongX ? box[2] : box[0];
        int crossMax = alongX ? box[3] : box[1];
        boolean[] wet = new boolean[axisMax - axisMin + 1];
        boolean any = false;
        boolean ocean = false;
        pushColumnLandscapeCache();
        try {
            Map<Long, ChunkLandscape> cache = columnLandscapeCache();
            for (int a = axisMin; a <= axisMax; a++) {
                for (int c = crossMin; c <= crossMax; c++) {
                    int x = alongX ? a : c;
                    int z = alongX ? c : a;
                    ChunkLandscape land = landscapeCached(world, x, z, cache);
                    if (isOceanColumn(world, provider, land, x, z)) {
                        ocean = true;
                        wet[a - axisMin] = true;
                        any = true;
                    } else if (isVillageWaterColumn(world, provider, land, x, z)) {
                        wet[a - axisMin] = true;
                        any = true;
                    }
                }
            }
        } finally {
            popColumnLandscapeCache();
        }
        if (!any) return null;
        return new VillageBridgeRule.Wet(component, alongX, axisMin, (crossMin + crossMax) >> 1, wet, ocean);
    }

    /** A lamp post: part of a plate's pad but not a structure. */
    public static boolean isVillageLamp(Object component) {
        return component instanceof StructureVillagePieces.Torch;
    }

    public static String pathOmitReason(Object villageStart, Object component) {
        if (isAabbTouchesOceanOrRiver(villageStart, component)) {
            int[] box = StructureAccess.getStructureComponentBoxXZ(component);
            BiomeProvider provider = StructureAccess.getVillageStartBiomeProvider(villageStart);
            Biome biome = box == null ? null : StructureAccess.getBiome(provider, box[0], box[2]);
            return "ocean_or_river " + biomeId(biome) + " bridgeRun=" + bridgeRun(villageStart, component);
        }
        return String.format("mostly_wet %.2f", pathWetFraction(villageStart, component));
    }

    /**
     * Path wet share. A flooded column that is not ocean or river, and sits within the component pad
     * of another piece on this start, does not count: flatten will raise it with that piece.
     */
    private static float pathWetFraction(Object villageStart, Object component) {
        int[] box = StructureAccess.getStructureComponentBoxXZ(component);
        if (box == null) return 0.0F;
        int pad = Math.max(0, ArcanaQuestTweaksConfig.RtgModuleConfig.surface.villageComponentPad);
        List<int[]> others = otherPieceBoxes(villageStart, component);
        World world = currentWorld();
        if (world == null) {
            world = StructureAccess.getVillageStartWorld(villageStart);
        }
        BiomeProvider provider = StructureAccess.getVillageStartBiomeProvider(villageStart);
        if (provider == null && world != null) {
            provider = world.getBiomeProvider();
        }
        int wet = 0;
        int total = 0;
        pushColumnLandscapeCache();
        try {
            Map<Long, ChunkLandscape> cache = columnLandscapeCache();
            for (int x = box[0]; x <= box[1]; x++) {
                for (int z = box[2]; z <= box[3]; z++) {
                    total++;
                    if (!isFloodedAt(villageStart, x, z)) continue;
                    ChunkLandscape land = world != null && cache != null
                            ? landscapeCached(world, x, z, cache) : null;
                    if (isOceanOrRiverColumnBiome(world, provider, land, x, z)) {
                        wet++;
                        continue;
                    }
                    if (withinPiecePad(x, z, others, pad)) continue;
                    wet++;
                }
            }
        } finally {
            popColumnLandscapeCache();
        }
        return total == 0 ? 0.0F : (float) wet / (float) total;
    }

    private static List<int[]> otherPieceBoxes(Object villageStart, Object component) {
        List<int[]> boxes = new ArrayList<int[]>();
        for (Object piece : StructureAccess.getStructureStartComponents(villageStart)) {
            if (piece == null || piece == component || isVillagePlatePad(piece)) continue;
            int[] box = StructureAccess.getStructureComponentBoxXZ(piece);
            if (box != null) boxes.add(box);
        }
        return boxes;
    }

    private static boolean withinPiecePad(int x, int z, List<int[]> boxes, int pad) {
        for (int i = 0; i < boxes.size(); i++) {
            if (VillagePlate.distanceToBoxXZ(x, z, boxes.get(i)) <= pad) return true;
        }
        return false;
    }

    private static boolean isAabbWet(Object villageStart, Object component, boolean flooded) {
        return wetFraction(villageStart, component, flooded) > 0.0F;
    }

    private static float wetFraction(Object villageStart, Object component, boolean flooded) {
        int[] box = StructureAccess.getStructureComponentBoxXZ(component);
        if (box == null) return 0.0F;
        int wet = 0;
        int total = 0;
        pushColumnLandscapeCache();
        try {
            for (int x = box[0]; x <= box[1]; x++) {
                for (int z = box[2]; z <= box[3]; z++) {
                    total++;
                    if (flooded ? isFloodedAt(villageStart, x, z) : isBuildingWet(villageStart, x, z)) {
                        wet++;
                    }
                }
            }
        } finally {
            popColumnLandscapeCache();
        }
        return total == 0 ? 0.0F : (float) wet / (float) total;
    }

    /**
     * Last-resort populate check: do not paste a village building onto leftover ocean/river.
     * Non-road village pieces (vanilla houses, RC {@code GenericVillagePiece}, shrine) skip if
     * <em>any</em> column of the full AABB is ocean/river biome. Roads stay exempt. Leftover
     * lakes still paste.
     */
    public static boolean isOceanOrRiverFloor(World world, Object component, StructureBoundingBox clip) {
        if (world == null || world.isRemote || component == null) return false;
        if (!(component instanceof StructureVillagePieces.Village)) return false;
        if (isVillageRoad(component)) return false;
        int[] box = StructureAccess.getStructureComponentBoxXZ(component);
        if (box == null) return false;
        int minX = box[0];
        int maxX = box[1];
        int minZ = box[2];
        int maxZ = box[3];
        if (minX > maxX || minZ > maxZ) return false;
        pushColumnLandscapeCache();
        try {
            for (int x = minX; x <= maxX; x++) {
                for (int z = minZ; z <= maxZ; z++) {
                    if (isOceanOrRiverColumnBiome(world, x, z)) return true;
                }
            }
            return false;
        } finally {
            popColumnLandscapeCache();
        }
    }

    /**
     * Layout-time twin of {@link #isOceanOrRiverFloor}: the piece will be skipped at paste, so it must
     * not get a plate either.
     */
    public static boolean isPasteSkippedPiece(Object villageStart, Object component) {
        if (!ArcanaQuestTweaksConfig.RtgModuleConfig.surface.skipWaterVillagePieces) return false;
        if (!(component instanceof StructureVillagePieces.Village)) return false;
        if (isVillageRoad(component) || isVillageWellOrStart(component)) return false;
        return isAabbTouchesOceanOrRiver(villageStart, component);
    }

    public static boolean withinVillageCap(Object villageStart, int x, int z) {
        int[] box = StructureAccess.getStructureComponentBoxXZ(villageStart);
        if (box == null) return true;
        return Math.abs(x - box[0]) <= 112 && Math.abs(z - box[2]) <= 112;
    }

    public static boolean isWaystonePiece(Object component) {
        if (component == null) return false;
        return component.getClass().getName().contains("ComponentVillageWaystone");
    }

    /**
     * Nearby land slots, still attached to the incoming street. Does not include the original water position.
     */
    public static List<int[]> landCandidates(Object villageStart, int x, int z, EnumFacing facing, int maxStep) {
        List<int[]> out = new ArrayList<>();
        if (maxStep <= 0) return out;

        int backX = 0;
        int backZ = 0;
        int leftX = 0;
        int leftZ = 0;
        int rightX = 0;
        int rightZ = 0;
        if (facing != null) {
            backX = -facing.getXOffset();
            backZ = -facing.getZOffset();
            EnumFacing left = facing.rotateYCCW();
            EnumFacing right = facing.rotateY();
            leftX = left.getXOffset();
            leftZ = left.getZOffset();
            rightX = right.getXOffset();
            rightZ = right.getZOffset();
        }

        addSteps(out, villageStart, x, z, backX, backZ, maxStep, 4, SLOT_BACK);
        int sideMax = Math.min(maxStep, 12);
        addSteps(out, villageStart, x, z, leftX, leftZ, sideMax, 4, SLOT_LATERAL);
        addSteps(out, villageStart, x, z, rightX, rightZ, sideMax, 4, SLOT_LATERAL);
        return out;
    }

    /**
     * Dry columns on a path's own line, forward and back. No lateral, well, or spiral slots.
     */
    public static List<int[]> pathContinuationCandidates(Object villageStart, int x, int z, EnumFacing facing, int maxStep) {
        List<int[]> out = new ArrayList<>();
        if (maxStep <= 0 || facing == null || facing.getAxis() == EnumFacing.Axis.Y) return out;
        addSteps(out, villageStart, x, z, -facing.getXOffset(), -facing.getZOffset(), maxStep, 4, SLOT_BACK);
        addSteps(out, villageStart, x, z, facing.getXOffset(), facing.getZOffset(), maxStep, 4, SLOT_BACK);
        return out;
    }

    /**
     * The rebuilt path stays on the original facing's axis and its long side meets the original box.
     */
    public static boolean pathContinuesLine(int[] origin, int[] next, EnumFacing facing) {
        if (origin == null || next == null || facing == null || facing.getAxis() == EnumFacing.Axis.Y) return false;
        boolean alongX = facing.getAxis() == EnumFacing.Axis.X;
        if (rangeGap(crossMin(origin, alongX), crossMax(origin, alongX), crossMin(next, alongX), crossMax(next, alongX)) != 0) {
            return false;
        }
        return rangeGap(longMin(origin, alongX), longMax(origin, alongX), longMin(next, alongX), longMax(next, alongX)) == 0;
    }

    /**
     * Same axis, overlapping long side, and 1 to 4 blocks between the roads.
     * {@code addedSince} is the list size before this attempt, so the attempt's own pieces are ignored.
     */
    public static boolean pathRunsParallel(Object pathPiece, List<?> components, int addedSince, EnumFacing facing) {
        if (pathPiece == null || components == null || facing == null || facing.getAxis() == EnumFacing.Axis.Y) return false;
        int[] box = StructureAccess.getStructureComponentBoxXZ(pathPiece);
        if (box == null) return false;
        boolean alongX = facing.getAxis() == EnumFacing.Axis.X;
        int limit = Math.min(Math.max(addedSince, 0), components.size());
        for (int i = 0; i < limit; i++) {
            Object other = components.get(i);
            if (other == pathPiece || !isVillageRoad(other)) continue;
            int[] otherBox = StructureAccess.getStructureComponentBoxXZ(other);
            if (otherBox == null) continue;
            boolean otherAlongX = (otherBox[1] - otherBox[0]) >= (otherBox[3] - otherBox[2]);
            if (otherAlongX != alongX) continue;
            if (rangeGap(longMin(box, alongX), longMax(box, alongX), longMin(otherBox, alongX), longMax(otherBox, alongX)) != 0) {
                continue;
            }
            int gap = rangeGap(crossMin(box, alongX), crossMax(box, alongX), crossMin(otherBox, alongX), crossMax(otherBox, alongX));
            if (gap >= 1 && gap <= 4) return true;
        }
        return false;
    }

    private static int crossMin(int[] box, boolean alongX) {
        return alongX ? box[2] : box[0];
    }

    private static int crossMax(int[] box, boolean alongX) {
        return alongX ? box[3] : box[1];
    }

    private static int longMin(int[] box, boolean alongX) {
        return alongX ? box[0] : box[2];
    }

    private static int longMax(int[] box, boolean alongX) {
        return alongX ? box[1] : box[3];
    }

    /** 0 when the ranges overlap or touch. Otherwise the empty blocks between them. */
    private static int rangeGap(int minA, int maxA, int minB, int maxB) {
        if (maxA < minB) return minB - maxA - 1;
        if (maxB < minA) return minA - maxB - 1;
        return 0;
    }

    private static void addSteps(List<int[]> out, Object villageStart,
                                 int originX, int originZ, int dirX, int dirZ, int maxStep, int stride, int kind) {
        if (dirX == 0 && dirZ == 0) return;
        for (int step = stride; step <= maxStep; step += stride) {
            int nx = originX + dirX * step;
            int nz = originZ + dirZ * step;
            if (!withinVillageCap(villageStart, nx, nz)) continue;
            if (isWaterAt(villageStart, nx, nz)) continue;
            out.add(new int[] {nx, nz, kind});
        }
    }

    /**
     * Street slots, then toward the well, then a spiral around the well. Dry columns only, inside the village cap.
     */
    public static List<int[]> inlandCandidates(Object villageStart, int x, int z, EnumFacing facing, int streetMax) {
        List<int[]> out = new ArrayList<>();
        LinkedHashSet<Long> seen = new LinkedHashSet<>();
        for (int[] slot : landCandidates(villageStart, x, z, facing, streetMax)) {
            int kind = slot.length > 2 ? slot[2] : SLOT_BACK;
            addLandSlot(out, seen, villageStart, slot[0], slot[1], kind);
        }
        int wellX = x;
        int wellZ = z;
        int[] startBox = StructureAccess.getStructureComponentBoxXZ(villageStart);
        if (startBox != null) {
            wellX = (startBox[0] + startBox[1]) >> 1;
            wellZ = (startBox[2] + startBox[3]) >> 1;
        }
        addLandSlot(out, seen, villageStart, wellX, wellZ, SLOT_TOWARD_WELL);
        int sx = Integer.signum(wellX - x);
        int sz = Integer.signum(wellZ - z);
        int dist = Math.max(Math.abs(wellX - x), Math.abs(wellZ - z));
        for (int step = 4; step <= Math.max(dist, 4); step += 4) {
            int nx = sx == 0 ? x : x + sx * step;
            int nz = sz == 0 ? z : z + sz * step;
            if (sx != 0 && Math.abs(nx - x) >= Math.abs(wellX - x)) nx = wellX;
            if (sz != 0 && Math.abs(nz - z) >= Math.abs(wellZ - z)) nz = wellZ;
            addLandSlot(out, seen, villageStart, nx, nz, SLOT_TOWARD_WELL);
            if (nx == wellX && nz == wellZ) break;
        }
        for (int r = 4; r <= 80; r += 4) {
            for (int ox = -r; ox <= r; ox += 4) {
                addLandSlot(out, seen, villageStart, wellX + ox, wellZ - r, SLOT_SPIRAL);
                addLandSlot(out, seen, villageStart, wellX + ox, wellZ + r, SLOT_SPIRAL);
            }
            for (int oz = -r + 4; oz <= r - 4; oz += 4) {
                addLandSlot(out, seen, villageStart, wellX - r, wellZ + oz, SLOT_SPIRAL);
                addLandSlot(out, seen, villageStart, wellX + r, wellZ + oz, SLOT_SPIRAL);
            }
        }
        return out;
    }

    private static void addLandSlot(List<int[]> out, Set<Long> seen, Object villageStart, int x, int z, int kind) {
        if (!withinVillageCap(villageStart, x, z)) return;
        if (isWaterAt(villageStart, x, z)) return;
        long key = ((long) x << 32) | (z & 0xFFFFFFFFL);
        if (!seen.add(key)) return;
        out.add(new int[] {x, z, kind});
    }

    public static boolean isLandscapeNeverRaise(ChunkLandscape landscape, int index) {
        return landscape != null && landscape.river != null && index >= 0 && index < landscape.river.length
                && Math.abs(landscape.river[index]) > STRONG_RIVER;
    }

    public static boolean isLandscapeLake(ChunkLandscape landscape, int index) {
        if (isLandscapeNeverRaise(landscape, index)) return false;
        return landscape != null && landscape.noise != null && index >= 0 && index < landscape.noise.length
                && landscape.noise[index] < minWellHeightF();
    }

    public static boolean isLandscapeWet(ChunkLandscape landscape, int index) {
        return isLandscapeNeverRaise(landscape, index) || isLandscapeLake(landscape, index);
    }

    public static float sampleNoise(World world, int x, int z) {
        ChunkLandscape landscape = sampleLandscape(world, x, z);
        return heightAt(landscape, x, z);
    }

    /**
     * Sample RTG noise from a live generator. Used while ChunkGeneratorRTG is already on the stack,
     * so we do not go through World#getChunkProvider wrapping.
     */
    public static float sampleNoise(ChunkGeneratorRTG gen, BiomeProvider provider, int x, int z) {
        if (gen == null || provider == null) return Float.NaN;
        SAMPLING.set(SAMPLING.get() + 1);
        try {
            return heightAt(gen.getLandscape(provider, new ChunkPos(x >> 4, z >> 4)), x, z);
        } catch (Throwable t) {
            com.apocollis.aqtweaks.util.LogOnce.warn("VillageLandHelper.sampleNoise", t);
            return Float.NaN;
        } finally {
            SAMPLING.set(Math.max(0, SAMPLING.get() - 1));
        }
    }

    public static boolean isUsableHeight(float height) {
        return !Float.isNaN(height) && height > 1.0F;
    }

    private static float heightAt(ChunkLandscape landscape, int x, int z) {
        if (landscape == null || landscape.noise == null) return Float.NaN;
        int index = (x & 15) * 16 + (z & 15);
        if (index < 0 || index >= landscape.noise.length) return Float.NaN;
        return landscape.noise[index];
    }

    private static boolean isRtgLandscapeLake(World world, int x, int z) {
        if (isSamplingLandscape()) {
            return false;
        }
        Map<Long, ChunkLandscape> cache = columnLandscapeCache();
        ChunkLandscape landscape = cache != null
                ? landscapeCached(world, x, z, cache)
                : sampleLandscape(world, x, z);
        if (landscape == null) {
            return false;
        }
        int index = (x & 15) * 16 + (z & 15);
        return isLandscapeLake(landscape, index);
    }

    private static ChunkLandscape sampleLandscape(World world, int x, int z) {
        ChunkGeneratorRTG gen = currentGenerator();
        if (gen == null) {
            // On a pipeline thread the stash is the server generator: a landscape read must use the generator that
            // is running generateChunk (pushed by the mixin), so no pushed generator means no read.
            if (PipelineContext.active()) return null;
            gen = StructureVillageOverlap.findRtgGenerator(world);
        }
        if (gen == null) return null;
        SAMPLING.set(SAMPLING.get() + 1);
        try {
            BiomeProvider provider = world != null ? world.getBiomeProvider() : null;
            if (provider == null) return null;
            return gen.getLandscape(provider, new ChunkPos(x >> 4, z >> 4));
        } catch (Throwable t) {
            com.apocollis.aqtweaks.util.LogOnce.warn("VillageLandHelper.sampleLandscape", t);
            return null;
        } finally {
            SAMPLING.set(Math.max(0, SAMPLING.get() - 1));
        }
    }
}
