# RTG module

Last updated: 2026-12-24.

This is the RTG module: village flatten/placement, then post-terrain structure skip/settle. Locked intent, current pipeline, and why earlier approaches were dropped. Read this before changing village flatten, spawn veto, piece retry, or shrine/house/hut land settle.

Vanilla / RTG / Geographicraft / Recurrent Complex / Charm roles: [villagegen_info.md](villagegen_info.md).

## How the parent mods work

### Realistic Terrain Generation (RTG 9.0.4)

RTG replaces the Overworld chunk generator. `ChunkGeneratorRTG.func_185932_a` roughly:

1. `getLandscape` — per-column height `noise[]`, river strength, biomes
2. `generateTerrain(primer, noise)` — stone/dirt/water from that height field
3. caves, then ravines (carve the primer)
4. `villageGenerator.generate()` — vanilla village map gen **after** land exists
5. `new LatePopulatingChunk(world, primer, cx, cz)` — constructs the chunk (overrides `Chunk.func_186030_a` to run populate through RTG's own `ChunkPresence` / `waitingChunks` late-populate queue)

RTG does not flatten under villages. Tweaks rewrites `landscape.noise` **between** (1) and (2), then **reseals pad columns after (3)** (before `new LatePopulatingChunk`) so caves/ravines cannot leave a well over a chasm.

### Vanilla `MapGenVillage`

- `func_75047_a` — can this chunk be a village start (well)?
- `func_75049_b` — create `StructureVillagePieces.Start` (well + piece list)
- `func_186125_a` (`MapGenBase.generate(World, int, int, ChunkPrimer)`) — generate into a primer/world. (`func_151539_a` is the 1.7/1.8 name and does not exist in 1.12.2.)
- Houses: `StructureVillagePieces.func_176066_d`
- `MapGenStructure.func_175797_c` — `isInsideStructure` / InControl “Village”

Pieces use AABBs. Tweaks does not replace piece types; it vetoes starts **and removes them from `structureMap`**, retries house/RC/waystone origins, omits ocean/river paths (and mostly-flooded lakes), and shapes RTG noise. Pack pipeline: [villagegen_info.md](villagegen_info.md).

### Recurrent Complex

`GenericVillageCreationHandler.buildComponent` adds RC buildings as village pieces, same start/facing as vanilla houses. Tweaks retries wet AABBs like vanilla houses.
For natural (non-village) RC structures, `RcStructureVillageOverlapHandler` listens to Forge `StructureGenerationEventLite.Suggest` and cancels natural RC structures whose bounding box intersects a village pad (`StructureVillageOverlap.overlapsVillage`). Future relocation (§16.1) re-generates the structure on nearby dry land outside the village. RC worldgen rays for subterranean structures are the Depths module (`RayMatcher`), not this file.

## Locked intent

Keep **what** villages create (vanilla pieces + Recurrent Complex, plus at most one Astral small shrine). Change **where** they may start and **how RTG land under them is shaped**.

- Do **not** pave oceans or rivers into piers or docks. 1-block ocean/river notches inside the village pad may fill when Village Shore Close Ocean is on. Do **not** place wooden docks: a path that touches ocean, or that is mostly flooded lake **outside** another kept piece's pad, is omitted, not converted to planks. Flooded swamp or lake **inside** that pad counts as dry for the path test, because flatten raises it. A path over a **river** with dry ends and short water runs becomes a **stone brick bridge** at plate Y (Village River Bridges); the river stays water under it.
- Houses, RC buildings, and waystones retry inland if they touch **ocean/river** (biome or RTG `landscape.river`). Low dry land (noise below min well Y) is **raised**, not skipped.
- **Ocean-like** (never raise, never well start unless a dry slot exists): `Type.OCEAN` or `Type.WATER` (not swamp), plus names `ocean`, `kelp` (BOP Kelp Forest `kelp_forest`), `coral`, `reef`, `atoll`, `lagoon`. Pure **BEACH** is not ocean. RTG `landscape.river` above `STRONG_RIVER` is never-raise even if the biome provider says plains.
- Wells may sit **16 blocks from the coast** (Chebyshev). Do not veto a land/beach well just because ocean is nearby beyond that. Veto if ocean-like is **closer than** `villageCoastBuffer`. Nearby **river does not** cancel a dry well. A well **in** ocean/river walks inland within `villageWaterRetryDistance`; open ocean with no dry slot is cancelled.
- In **swamp-like** biomes, pieces may stay. Plate buildings, mixed roads, **and the yards between them** (12-block component pad, overlapping). A path that is mostly lake outside another piece's pad is omitted rather than docked. Inside that pad it stays, and flatten raises the water.
- Never raise or plate ocean-like or river columns, even inside a house or road AABB, **except** 1-block ocean/river notches inside the hard pad when Village Shore Close Ocean is on. No village piece may remain on those biomes.
- A **kept** house/RC/shrine/road on flooded non-ocean land (swamp water, plains lake) gets dirt **up to plate Y for the whole 12-pad**. Pads overlap into one village footprint. Lake **outside** the pads stays water. Dry wells below `villageMinWellHeight` are **kept** and the plate is `max(raw, knob)`.
- Keep a **flat plate under dry-land roads**, including stretches with no buildings. Omit a road from the plate (and from layout) if it touches ocean/river or is mostly lake.
- The plate is the **walkable village footprint**: every surviving piece **and** a 12-block hard pad around it. Overlap is one level. It is **not** a village-wide rectangle. Empty AABB corners with no nearby piece stay hills.
- Inland plains/forest (playtest “village 2”) is the target look for non-water biomes.
- Structure detection uses the **flatten plate** (land-box AABB + component pad + Hermite falloff), Y from the **well shaft floor** through plate plus `villageBoxHeight`. Those volumes are also saved as extra `AQTVillagePlate` children on the Start (`Village.dat`) without replacing house/path/RC boxes.

## Hard constraints

- Stay on version **1.12** unless asked to bump.
- **New chunks only.** Flattening writes RTG `landscape.noise` before `generateTerrain`. Village-pad columns are resealed after caves/ravines. Existing chunks are not recarved.
- RTG jar in this pack: `RTG-1.12.2-9.0.4.jar`. RTG has **no** village terrain queue of its own (its `LatePopulatingChunk` queue is for post-terrain populate only).
- Production RTG chunk method is `func_185932_a` (`remap = false`). Injects that replace the return need `CallbackInfoReturnable<Chunk>`.
- Mixin targets use SRG names. Do not use DeferredRegister / 1.16-style registries.
- Village mixins live in **required** `mixins.aqtweaks.json` (Forge, RTG, Recurrent Complex assumed present). Astral / Cambion / Mystical hut mixins are **optional** json (`required: false`).
- Two mixins in `mixins.aqtweaks.json` target `ChunkGeneratorRTG`: village flatten **before** `generateTerrain` and pad **seal before `new LatePopulatingChunk`**; Depths Deepslate fill at **TAIL** of `generateTerrain` (Y min..-1, not Y=0). See [depths.md](depths.md). Do not merge them. (A third optional mixin, `MixinChunkGeneratorRTGMineshaftPaste`, lives in `mixins.aqtweaks.bettermineshafts.json`; see [bettermineshafts.md](bettermineshafts.md).)
- Player/world/block access in remapped Tweaks classes is direct vanilla (same as Comfort). MapGen `structureMap` internals and other protected members go through `rtg/StructureAccess` (Mixin accessors). Landscape samples still must not use raw `World.getChunkProvider()` when looking up RTG — use the stashed generator.

## Design plan (placement vs flatten)

Keep **what** villages create. Change **where** they start and **how RTG land under them is shaped**.

1. Layout village XZ **before** RTG `generateTerrain` (`layoutVillageGrid`).
2. Sample plate Y from the well via live `ChunkGeneratorRTG.getLandscape`.
3. Flatten `landscape.noise` under land boxes (houses, well, mixed/dry roads). Never write ocean/river except 1-block pad notches. Flooded swamp/lake **inside the hard pad** is raised to plate Y.
4. RTG carves from that noise. Caves and ravines then punch the primer. Tweaks reseals shore-mask columns solid up to plate Y before `new LatePopulatingChunk`. Production method `func_185932_a` (`remap = false`).
5. Populate places the same pieces. Wet houses/RC/shrine/waystone/paths retry inland; leftover ocean/river or mostly-lake paths are omitted. If layout missed, paste skips the building (including the well) when any column of the full AABB is ocean/river biome (roads exempt). Nested chunk loads during paste iterate a **snapshot** of `components` so adding pad children or a second `generateStructure` cannot CME vanilla’s `LinkedList`. Water lakes whose blob overlaps the 12-pad are skipped (lava lakes are not). After paste in a chunk, Tweaks re-checks light at torch/lamp sources so flag-2 placements actually flood.

**Bridge rule (`VillageBridgeRule`, run by `VillageBridgePrune` after layout).** A *plate* is a connected set of land boxes whose pads (`Village Component Pad`) overlap; it is built-up only if one box is a structure (not a road, not a lamp). A wet road (water in any column, from the landscape) is kept only if every water run lands directly on a plate at both sides (first and last wet column within pad + 1 of a box), is at most Village Bridge Max Span, joins two different plates that both hold a structure, and both plates are reachable from the well by land or by other kept wet roads (an island joined only by this bridge counts as reachable through it). Ocean columns, a wet end, no plate at a side, a road-only plate or the same plate on both sides drop the road. A dropped road takes plates that were joined to the village only through it; plates never joined to the village, dry roads and every other piece are left alone. `villagepatch.log` (Village Flatten Debug) logs `bridge keep`, `bridge drop reason=` and `bridge drop orphan`. Reasons: `ocean`, `wet-end`, `no-near-plate`, `no-far-plate`, `span`, `same-plate`, `no-structure`, `unreachable`. The vanilla water planks of a dropped road are never pasted, so no deck or rails appear. Approach: `VillageBridges` levels the road columns within max(8, `Village Water Bank`) slices of water (including columns the deck did not cover) and turns the plank over 1-deep water back into water, so the path meets the deck without a dip. Worldgen applies to new chunks only.

Do not recarve old chunks. Do not veto a whole village because one building was wet. Do not treat a puddle on a path as a water bridge.

## Why we flatten noise, not blocks

Vanilla villages layout **after** terrain exists. RTG order is:

1. `getLandscape` (height noise, rivers)
2. `generateTerrain(primer, noise)`
3. `villageGenerator.generate()` (pieces)

If we wait until populate, the land is already carved. So we:

1. Layout village pieces (XZ) **before** RTG carves the chunk.
2. Sample plate Y from the **well column** in RTG `landscape.noise`.
3. Rewrite `landscape.noise` under the land footprint (12-pad, fill non-ocean water).
4. Let RTG `generateTerrain` build blocks from that noise.
5. After caves/ravines, refill village-pad columns from `max(Village Plate Min Y, plate Y - Village Plate Depth)` (defaults 50 and 15) up to plate Y. Caves and ravines below that Y stay open under the village.
6. Populate still places the same pieces.

Layout must be cheap. `layoutVillageGrid` runs **once per chunk** at **RETURN** of RTG `generateLandscape` (after `BiomeAnalyzer.newRepair`, so F3 Ocean/River is already on `landscape.biome`), or at flatten if that chunk never ran landscape, for the current chunk plus the **vanilla well chunk** of each nearby village cell (spacing from the map gen, UT default 25, radius 8 chunks). Nested `getLandscape` during flatten/plate/wet samples increments `SAMPLING` so `generateLandscape` does not layout again. Flatten writes `landscape.noise` **once** before `generateTerrain` (no second `ModifyArg` pass). The well is `cellOrigin + random(0, spacing - minTown)` with seed `setRandomSeed(cellX, cellZ, 10387312)`, not the cell origin. Generating only origins almost never created the `Start`, so hill-side chunks flattened as raw RTG and buildings stepped. It does **not** call `generate()` on all 289 neighbors. Do not layout at `getNewerNoise` RETURN — biomes are unrepaired there and coasts look like Beach/Plains. Do not layout at `func_185932_a` HEAD — noise is empty there and unknown-as-wet omitted every road.

Flatten looks up `VillagePlate` records by **land-box overlap** first, via a per-seed **chunk-bucket index** (`STARTS` stays the registry). Hit → flatten that chunk (no `rememberNearby`, no start-AABB scan). Miss → `ensureStarts` only if Tweaks’ list is empty, then `rememberNearby` on that miss, then `mergeStartAabbHits` only if land boxes still miss. Queries expand by pad+falloff at lookup time so live cfg does not reindex. Seal uses land/shrine overlap only (flatten already ran this chunk). They do **not** walk every remembered town or every Start in `structureMap` on wilderness. Mixin well-walk **replaces** the Record for that **well chunk**. `forgetRejectedStarts` does **not** cache kept wells while `layoutVillageGrid` is running (layout landscape can still look dry). Layout skips that full-map forget when the grid walk added no new Starts. Inland towns are cached on populate (`relocateOrDropWetWell`) or on a later non-layout forget pass. `rememberAll` never overwrites a walked well. A chunk inside the start AABB with no land-box hit is an empty corner or omitted dock — not a hull flatten. Public `isNeverRaiseAt` does **not** read the land-box landscape ThreadLocal (that cache is only for `landBoxesOf` / `wetFraction`). RTG already caches `getLandscape`. `landBoxesOf` still omits a road only when its full AABB is flooded (`isAabbFullyFlooded`).

## File map

| File | Role |
| --- | --- |
| `rtg/VillageLandHelper.java` | Wet tests, swamp/ocean-like/river/beach, well veto, forget-once rejected Starts, coast buffer, per-column AABB wet/mostly-wet, full-AABB paste skip for non-road pieces, grid layout, live RTG noise sample, waystone inland slots, column landscape cache, stash `MapGenVillage`/RTG by World and seed+dim |
| `rtg/VillageWellCache.java` | B1 `chunkExists` cache (loadedChunk peek via `AccessorChunkProviderServer` without touching `unloadQueued`, permanent positive set, short-TTL negative map) + B2 short-TTL `startRejectReason` / `findDryWell` memo keyed by `(dimension, seed, configFingerprint)` + `StageTimer` instrumentation (`village.wellReject`, `village.findDryWell`) |
| `rtg/VillageShoreMask.java` | Hard-pad occupancy: hole fill (enclosed, cardinal channel, ≥5/8), opening, close again; occupancy rim (walls use cliff drop, not this alone) |
| `rtg/StructureLandSettle.java` | Post-terrain fill + rim. Large Astral under-fill is raw marble; Cambion uses pad 6 + falloff 12 |
| `rtg/VillageDebug.java` | `logs/villagepatch.log` in the instance folder (not `latest.log`) |
| `rtg/StructureVillageOverlap.java` | Village pad XZ then Y for post-terrain schematics (not Y=0). No `isInsideStructure` re-entry. BFS unwrap for `MapGenVillage` / RTG |
| `rtg/StructureLandSettle.java` | Fill under a placed schematic + rim slope; swamp-liquid fill; overwrite plant-like blocks |
| `mixin/bettercaves/MixinChunkGeneratorRTGVillage.java` | Stash gens on RTG construct; layout once per chunk after `generateLandscape` RETURN + flatten noise once + seal pad after caves/ravines |
| `mixin/MixinMapGenVillageSpawn.java` | Well veto (`func_75047_a`) |
| `mixin/MixinMapGenVillageStart.java` | Remember start after create (`func_75049_b`). The well block is already the dry column; this does not shift pieces |
| `mixin/MixinMapGenVillageWell.java` | Before `StructureVillagePieces.Start` is built, move that well to `resolvedWellXZ`. The Start's chunk key stays the original chunk. After layout, `isSizeableStructure` is set from non-road pieces (the well counts) without a `@Shadow` on that boolean |
| `mixin/MixinMapGenVillageWorld.java` | Push/pop `World` around village `generate` (`MapGenBase.func_186125_a`, HEAD and RETURN); unwrap RTG from wrapped chunk gens. Per-thread stack tracks which nested call pushed a generator, because layout re-enters `generate` for neighbouring well chunks |
| `rtg/VillagePieceVillagePlate.java` | Non-placing pad children saved on the Start (`AQTVillagePlate`). Houses/paths/RC stay separate |
| `mixin/MixinMapGenVillageInside.java` | Flatten plate as “inside village” on vanilla miss; hull/XZ before sample |
| `rtg/CommandAqVillage.java` | OP `/aqvillage` (level 2): TP on generated ground ~6 off the well; prefers unexplored. Miss logs provider/generator to `latest.log` |
| `mixin/MixinStructureVillagePieces.java` | House skip/retry inland on water; waystone relocates inland as the same piece; wet paths slide along their own line, then omit |
| `rtg/VillageLayoutAudit.java` | Counts only. One line per new village when village debug or perf timers are on: roads and houses placed, retried, missed, and which retry slot won |
| `rtg/VillagePlate.java` | Remembered starts, plate Y, land-box query (chunk-bucket index), stamp `AQTVillagePlate` |
| `rtg/VillageRelight.java` | After village paste, `checkLight` at emitters in placing-component AABBs ∩ clip (not Y 0..255) |
| `rtg/VillageExpander.java` | When layout ends below `Village Min Building Count`, extends roads from open ends and missing well directions to lay out more buildings inside the 112-block cap |
| `rtg/VillagePathLinker.java` | After paste, joins a road that ends in the open to the nearest other road or the well with a one-wide trodden path (L-shaped; never crosses a piece, water or the clip edge; pure function of the kept pieces) |
| `rtg/VillagePlateSnapshot.java`, `VillagePlateSnapshots.java` | Immutable copy of the plate records one flatten or seal pass reads; the inline hooks and the Chunk Steward preparer build it with the same code (server thread only) |
| `rtg/VillagePlateJobPreparer.java` | Chunk Steward job preparer for the plate passes: runs village layout for a server-thread chunk, then builds the snapshot; null for worlds without an RTG generator |
| `rtg/PipelineContext.java` | Whether the current work is a Chunk Steward pipeline job (`ChunkStewardAPI.isPipelineContext()`), the per-job snapshots, and `chunkStewardLightPending` (`ChunkStewardAPI.isLightPending`, API v6); false without Chunk Steward |
| `rtg/VillageBridges.java` | After village paste, stone brick river bridge at plate Y on road ∩ clip (revert vanilla water planks incl. 1-deep water, rails, piers; approach levels columns within `Village Water Bank` of water) |
| `rtg/VillageBridgeRule.java` | Pure rule: which wet roads stay (plates, structures, reachability); unit tested |
| `rtg/VillageBridgePrune.java` | After layout, applies the rule: drops failing wet roads and pieces joined only through them |
| `rtg/VillageRoadStamper.java` | After that, gravel on road columns whose top is a `Village Road Gravel Blocks` id with air above (BOP grass and dirt) |
| `rtg/RcStructureVillageOverlapHandler.java` | Forge listener, registered when `reccomplex` is loaded. Cancels `StructureGenerationEventLite.Suggest` when the box overlaps a village. Nothing is pasted or recorded. RC village pieces are not this event |
| `mixin/MixinStructureStartVillagePaste.java` | Snapshot `components` iterator; drop/walk ocean well at paste HEAD; populate abort on ocean/river floor (incl. well); stamp `AQTVillagePlate`; river bridges; relight clip |
| `mixin/charm/MixinASMHooksVillagePaste.java` | Charm `ASMHooks.addComponentParts` HEAD; compile-hard `ASMHooks`; no `VillageLandHelper` import. Json on jar `MixinConfigs` |
| `rtg/VillageCharmPaste.java` | Wet-paste skip body; loaded on first Charm paste, not mixin prepare |
| `mixin/reccomplex/MixinGenericVillageCreationHandler.java` | RC building skip/retry on water |
| `rtg/VillagePieceAstralSmallShrine.java` | Village component that pastes Astral `smallShrine`; AABB from pattern; path overlap OK at layout; paste skips ocean/river **biome** only; liquid-only fill (no dirt collar) |
| `rtg/VillageAstralSmallShrineHandler.java` | Forge village handler, weight 5, limit 1. Inland retry on building collision or ocean/river biome. `CommonProxy` registers only if `astralsorcery` is loaded. Piece id `AQTSmallShrine` |
| `mixin/bewitchment/MixinWorldGenCambionHome.java` | House +1 paste, skip schematic air, village skip, hole-fill 6-pad at plains Y. Optional `mixins.aqtweaks.bewitchment.json` |
| `mixin/bewitchment/MixinWorldGenCambionHomeMedium.java` | Same for medium Cambion house |
| `mixin/bewitchment/MixinWorldGenStonecircle.java` | Village skip + Chebyshev retry. No plate |
| `mixin/bewitchment/MixinWorldGenMenhir.java` | Same for menhir |
| `mixin/bewitchment/MixinWorldGenWickerman.java` | Same for wickerman; relocates spawned entities |
| `mixin/mysticalworld/MixinStructureGenerator.java` | Hut village-skip/retry + land settle; barrow skip/retry (no plate). Optional `mixins.aqtweaks.mysticalworld.json` |
| `mixin/astral/MixinWorldGenAttributeCommon.java` | Skip Astral surface shrines on village overlap. Optional `mixins.aqtweaks.astral.json` |
| `mixin/astral/MixinWorldGenAttributeStructure.java` | Settle land after `generateAsSubmergedStructure`; small shrine/ruin use walkway Y + swamp fill |
| `mixin/MixinWorldGenLakes.java` | Skip vanilla water lakes on village 12-pad. Required `mixins.aqtweaks.json`. Remap **true**, MCP `generate`; lake fluid via `block` / `field_150589_a` (no `@Shadow block` — Unimined maps that MCP name to the wrong SRG). Lava lakes are not skipped |
| `mixin/biomesoplenty/MixinGeneratorLakes.java` | Skip BOP water and quicksand lakes on village overlap. Optional `mixins.aqtweaks.biomesoplenty.json` |
| `mixin/da/MixinDaStructureStart.java` | Cancel Dungeon Additions structure starts on overworld village overlap (no retry) and time `create` / `func_75068_a` when `perfTimers` is on. Optional `mixins.aqtweaks.da.json` |
| `world/NonRtgLightFixTrigger.java`, `mixin/lighting/MixinChunkPopulateLight.java` (early json), `RtgLightFixQueue.request` | Gives non-RTG dimensions (default Atum, 17) RTG's light fix: RTG's own triggers only fire for `BiomeProviderRTG`. Requests a chunk on `ChunkEvent.Load` and, at the end of `Chunk.populate`, the chunk and its four diagonal neighbours (as RTG's `fixLightingAround` does); the queue merges repeats, waits for the four diagonal neighbours, tiers by visibility and paces with the Chunk Steward slice. The fix itself is RTG's `fixLighting(World, ChunkPos)` (no biome-provider check inside) with the same direct repair. Same caveats as RTG: scan Y 255 to 49 only, in-chunk neighbours only. Direct mode sends the repaired chunk once to players who already have it |
| `world/CommandAqLight.java` | `/aqlight` (OP): reports server-side light at the block you look at, `scan [radius]` runs RTG's column test and counts what it would repair (also what it misses: below Y 49, across chunk edges), `fix [direct\|wool] [radius] [all]` repairs on the spot. Server values only: a cell that reads right here but looks black on your client is client-stale |
| `mixin/rtg/MixinRtgFixLightingDefer.java`, `world/RtgLightFixQueue.java` | Defer and dedupe RTG's `fixLighting(World, ChunkPos)` and `fixLightingOnLoad`. Adaptive drain orders chunks by the player's view and spends spare headroom on unseen chunks. See RTG light fix queue below |
| `world/ChunkResendFilters.java` | Pure section filters (no Minecraft types) for the light resend: which chunk sections are sent in the two non-full `SPacketChunkData` packets so the client never builds a second chunk |
| `mixin/rtg/MixinRtgFixLightingRepair.java` | When `RTG Light Hack Fix` is true (default), redirects the wool place-and-remove inside `fixLighting(Chunk, int, int)` to one `World.checkLightFor(EnumSkyBlock.SKY, pos)`. False leaves the wool place-and-remove. Also records `rtg.woolRelight`. A chunk with at least one direct repair is resent once by `RtgLightFixQueue.finishColumnRepair` |
| `mixin/rtg/MixinRtgFixLightingProbe.java` | Diagnostic: times `fixLightingAround` (`rtg.fixLightingAround`) into `StageTimer`. No behaviour change |
| `perf/StageTimer.java` | Step 0 worldgen stage timer (`[AQ-PERF]` 5s summaries when `Performance Stage Timers` is on) |
| `pacing/StewardPacing.java` | Runtime headroom pacing bridge to `ChunkStewardAPI` (loaded only when `chunksteward` is present). Full TPS slice is `min(max, headroom)`; optional work pauses when behind, or when generating with under 4 ms of headroom |
| `ArcanaQuestTweaksConfig.RtgModuleConfig.surface` | `config/arcanaquesttweaks/aqtweaks_rtg.cfg` |
| `mixins.aqtweaks.json` | Required: village spawn/start/world/inside, `MixinWorldGenLakes`, `MixinStructureVillagePieces`, `MixinStructureStartVillagePaste`, `MixinChunkGeneratorRTGVillage`, `MixinGenericVillageCreationHandler` |
| `mixins.aqtweaks.charm.json` | **Required:** Charm ASM village paste skip (jar `MixinConfigs` with early json; `@Mod required-after:charm`) |

Related but separate: `MixinChunkGeneratorRTG.java` fills Deepslate below Y=0 for Depths. Do not conflate with village flatten. See [depths.md](depths.md).

### RTG light fix queue

`Defer RTG Light Fix` queues `fixLighting(World, ChunkPos)` and `fixLightingOnLoad`. A repeat request for the same chunk only refreshes the quiet timer. Chunks within `RTG Light Fix Immediate Chunks` still run inside the call. The queue replays the original method with a bypass flag, so RTG still requires the four diagonal neighbours to exist before it walks columns.

`RTG Light Fix Adaptive Slice` (default on) scores every queued chunk against the nearest player each pass. Direction is horizontal travel when the player moves faster than 0.15 blocks per tick, otherwise look direction. Tier 0 is inside the immediate radius, or inside `RTG Light Fix Near Chunks` and a `RTG Light Fix View Cone Degrees` cone (default 140). Tier 1 is the rest of that near radius. Tier 2 is everything else. Tier 0 drains first, nearest first, and may spend up to `RTG Light Fix Near Slice Ms` but never more than Chunk Steward's remaining 40 ms budget minus `RTG Light Fix Reserve Ms`. Tier 1 is capped by `RTG Light Fix Max Slice Ms` the same way. Tier 2 runs only when remaining headroom is at least `RTG Light Fix Unseen Min Headroom Ms`. A running average of recent chunk-fix times has to fit the time still left on the shared `TickSlice`. Tier 0 always gets one chunk per tick. Below 20 TPS that floor is the only start. When the slice is already full, one tier-1 chunk still runs every 20 ticks and one tier-2 chunk every 40 ticks. Off restores distance order and the fixed slices.

`RTG Light Fix Neighbourhood Trigger` runs a chunk as soon as its four diagonal neighbours are loaded and terrain-populated. Until then, tier 0 and tier 1 wait at most 10 ticks of quiet, and tier 2 waits `RTG Light Fix Unseen Settle Ticks` (80). With the adaptive slice off, near chunks still use that 10-tick cap and other chunks use `RTG Light Fix Settle Ticks`.

`[AQ-PERF]` (when stage timers are on): `rtg.lightFix.latency.t0` / `.t1` / `.t2` print the wait in ticks in the millisecond field (1 tick recorded as 1 ms). `rtg.lightFix.pending.t0` / `.t1` / `.t2` print the queue size the same way. `rtg.lightFix.budget` is milliseconds spent, with `granted=` the visible-tier cap. `.run` detail is `t0`, `t1`, or `t2`.

When `RTG Light Hack Fix` is on and a fix entry repaired at least one column, that chunk's data is sent once to players who already have the chunk, as **two non-full `SPacketChunkData` packets** (section filters `0x7FFF` and `0x8000`). A full-chunk packet (filter 65535) must not be used: the 1.12.2 client builds a second `Chunk` without unloading the first, so every tile entity (spawners, chests) exists twice and a broken block leaves an orphan ticking (doubled spawner particles in fresh Roguelike dungeons). The direct repair writes sky light on the server and sends no block-change packet, so without this send the client keeps the light from when the chunk first arrived. Wool mode already notifies the client and does not send the extra packet. `/aqlight fix direct` does not send it either. One packet per repaired chunk, shared by RTG and Atum because both use this repair.

## Current flatten algorithm

Entry: `MixinChunkGeneratorRTGVillage.aqtweaks$flattenNoise`, once, immediately before `generateTerrain`. RTG passes `landscape.noise` into that call; mutating the cached landscape is the array terrain uses. There is no second `@ModifyArg` pass.

### Footprints

- **Land boxes:** surviving houses, RC (full `.rcst` size), well, and roads that were **not omitted**. Flatten does **not** fall back to the unsnapped start AABB. A road is omitted from layout (and thus from the plate) if **any** column is ocean/river **biome** (BiomeProvider, RTG `landscape.biome`, or loaded chunk array — same as F3). RTG river *noise* on desert/mesa land does not drop the path.
- **No village-wide rectangle.** Each column uses Euclidean distance to the **nearest land component AABB** (including paths). Empty corners of the start AABB stay hills.
- **12-block component pad:** `dist ≤ villageComponentPad` (default 12) is **100% plate** at well Y, then `VillageShoreMask` (open jetties, close ocean notches/channels after). Overlapping pads fill grass between roads and houses when pieces are ≤24 blocks apart. Same rule for **flooded non-ocean** columns (swamp water, plains lakes). Inside this pad (and the shrine pad), flatten/seal skip ocean/river **biome** from provider, RTG landscape biome, or loaded chunk array (except 1-block close) — dry RTG river noise still plates. Outside the pad, `landscape.river > 0.4` still never-raise (no sand piers).
- **Outer Hermite:** `pad < dist ≤ pad + villageEdgeFalloff`. Smoothstep (`3t²−2t³`) plate → raw RTG. Default falloff **12**. Live cfg may still have **48** until edited — set it to 12 if yards still ramp.
- **Village shrine:** not a land-component pad source. 100% plate inside AABB; extra full-plate radius `smallShrinePad` (3). In town, nearby road/house 12-zones already cover the yard.
- **Building boxes:** land boxes minus roads. Used only for swamp raise ramps **outside** the hard pad. Shrine raise radius 3; others `max(xzPad, waterBank)` (16).

`distanceToBoxXZ` is 0 inside the AABB and Euclidean outside (rounded pad corners).

### Column rules (in order)

1. **Ocean-like or river biome** (provider, RTG `landscape.biome`, or loaded chunk array), **or a flooded watercourse** (`landscape.river > STRONG_RIVER` and raw noise below 62.5) → never write, except a **1-block** notch or cardinal channel inside the hard pad (enclosed, land on both cardinal sides, or ≥5 of 8 land neighbors) when Village Shore Close Ocean is on. Close runs again after Shore Smooth opening. Pure beach is **not** ocean. Ocean-like names (`kelp`, `coral`, `reef`, …) win even if the biome is also tagged BEACH. Inside the hard pad, **dry** RTG river noise on a land biome (desert/mesa) is not this skip. Flatten never writes these columns, so seal still sees them below water (`VillageLandHelper.isVillageWaterColumn`).
2. **Flooded swamp-like**, `dist ≤ pad` from a land component (or shrine pad 3) → 100% plate, at least Y 64. This is the in-between grass in swamp villages.
3. **Flooded swamp-like**, in the outer Hermite band → blend plate → original water. Water bank can ease that toward skipped ocean/river.
4. **Flooded swamp-like**, outside that, inside building raise radius → swamp-water approach ramp (not in-village yards).
5. **Flooded non-ocean (plains lake, etc.)**, `dist ≤ pad` → 100% plate (build up from the water). Lake **outside** the pad stays water.
6. **Flooded** otherwise → skip. Includes flooded beach so we do not build sand piers into ocean.
7. **Dry**, `dist ≤ pad` from a land component → 100% plate Y, then **shore mask**: opening removes 1-block jetties (raw RTG); interiors (`dist == 0`) stay plated.
8. **Dry**, in the outer Hermite band → blend plate → raw height.
9. **Dry**, in that band, near skipped water → **water bank** over `villageWaterBank` (16).

Dock water (ocean/river roads omitted from land boxes; mostly-lake roads omitted) stays water. Land within pad of a house or mixed road still plates.

After `generateTerrain`, caves and ravines can punch the plate. Before `new Chunk`, **shore-mask** columns are refilled solid from `max(Village Plate Min Y, plate Y - Village Plate Depth)` (defaults 50 and 15, capped at the plate Y) up to plate Y (stone up to Y4, dirt above; the floor is normally above Y4, so dirt). Interior plate top stays biome `topBlock` (sand, grass, …). Only `biomesoplenty:mud` is replaced with loamy grass (`biomesoplenty:grass` meta 2). Cave holes at plate Y use the biome `topBlock`. `Village Ocean Wall` (default on) writes stone brick on plated columns that **cliff**: an **unplated** 8-connected neighbor’s surface is **≥ 2** below plate Y, `y = min(sealFloor, 62) .. plateY` (allowed down to sea level Y62 so high-elevation cliffs do not float unsupported or leave cave gaps above the beach/water) including the coping. Shore-plated neighbors never count (seal refills them; the primer still has cave/ravine bites). In this chunk the neighbor height is the **flattened** `landscape.noise`, not the primer. Across the chunk edge the neighbor noise is still raw, so only a water neighbor (`isVillageWaterColumn`) counts there. Level pad rims (farm/path flush with grass) and yards stay biome top. Inland Hermite 1-block ramps are not bricked.

### Plate Y

Sampled from the live `ChunkGeneratorRTG.getLandscape` (the mixin `this`), **not** `World.getChunkProvider()`, which often is not an RTG instance and returned 0/NaN.

- Usable height: not NaN and `> 1`.
- Dry land: `max(sampled well height, villageMinWellHeight)` (default 64). Failed dry samples are still **not** floored to 64 (that made hills into sea-level mesas).
- Never-raise well that walked inland: sample the **dry** well column, not the riverbed.
- Never-raise well (ocean/river) that did not walk: skip (do not cache), except swamp → min well Y.
- Failed well sample: swamp → min well Y (and cache). Otherwise skip that village this chunk and **do not cache**. Do not sample land-box centers (that locked hill houses to a different Y than the well).
- Swamp well below min height: plate at min well height.

Cached per world seed + **well chunk** `(startChunkX, startChunkZ)` in `VillagePlate.HEIGHTS`.

### Recursion guard

`VillageLandHelper.SAMPLING` counts `getLandscape` samples (`pushSampling` / `popSampling`). `generateLandscape` must not layout villages while sampling, or flatten ↔ noise recurses. Flatten’s own `getLandscape` is sampled so it cannot re-layout. `pushColumnLandscapeCache` / `popColumnLandscapeCache` reuse landscape per chunk during `landBoxesOf` / `wetFraction` / `isOceanOrRiverFloor` (never cache a null sample). Flatten columns use the live landscape argument.

## Placement rules

### Well veto (`startRejectReason`)

Reject only if the well column (`chunkX * 16 + 2`, `chunkZ * 16 + 2`) is **never-raise** (ocean-like biome, river biome, or RTG `landscape.river` &gt; `STRONG_RIVER`) **and** there is no dry column within `villageWaterRetryDistance`. If a dry slot exists, keep the Start (structureMap key stays the original well chunk). `MixinMapGenVillageWell` builds the well and the town at that dry column (`well-before` in the log). Pieces are not shifted again after layout.

A dry land well below `villageMinWellHeight` is **not** rejected; the plate is `max(raw, knob)`.

A dry land/beach well is rejected if **ocean-like** is closer than `villageCoastBuffer` (`coast_ocean`). Nearby river does **not** cancel (`coast_river` is gone). `0` = well column only.

The veto always runs. After layout, `forgetRejectedStarts` removes only true rejects from the map and `VillagePlate`. Walked wells stay. Kept wells are **not** added to `VETTED_STARTS` during layout. At populate, `relocateOrDropWetWell` walks a still-wet remembered well inland or drops the Start (no ocean well paste, no `/locate`). `isRtgLandscapeLake` must not nested-`getLandscape` while already sampling.

If an existing `aqtweaks_rtg.cfg` still has Coast Buffer **32**, Forge keeps that saved value.

### Houses, RC, and village shrine

`isBuildingWet`: ocean/river biome (provider, RTG landscape biome, or loaded chunk array), RTG river noise above `STRONG_RIVER`, or RTG `getRiverBiome()` / river type when that overlay is on (`landscape.river > STRONG_RIVER`). Swamp-like and low dry land (noise below min well Y) are not building-wet; that land is raised to the plate. `isFloodedAt` still treats lakes as flooded. A mostly-lake path is omitted only where those columns sit outside another piece's pad.

Houses, RC pieces, shrines, and waystones walk inland (`villageWaterRetryDistance`, default 20): street slots, then toward the well, then a spiral around the well. A path that touches ocean/river, or is **at least half** wet **outside** the pad of another piece already on the start, is not given that search. It is rebuilt on its own line: steps of 4 back along the road and forward, same facing, out to the same distance. The new box has to meet the old one on that line, and it is rejected when it would run parallel to a road already placed (same axis, long sides overlap, 1 to 4 blocks apart). Pieces that wet path had already added are removed with it. After `Village Path Retry Cap` successes (default 3), further wet paths are omitted. A wet path with no dry column on its line is omitted (no lake bridge). Flooded swamp or lake within `villageComponentPad` of the well, a house, or another kept road does not count toward that half. **Exception (bridge):** with Village River Bridges on, `isBridgeablePath` keeps the path if no column is ocean, both end slices along the long axis are dry, and every water run (`isVillageWaterColumn` in any column across the width) is ≤ Village Bridge Max Span (16). At paste, `VillageBridges` (stamp inject after all pieces, so Charm-wrapped paste too) walks each road ∩ clip: vanilla water-level planks over water are turned back into water, a stone brick deck goes at `max(round(plate), water + 1)`, plants/leaves are cleared 3 above, and each outside side column that is air/liquid at deck Y gets a brick lip plus cobblestone wall rail. Piers (brick from deck − 1 to the bed) sit on the side columns every 4 blocks inside a landscape water run longer than 4; the pier plan comes from landscape so every clip agrees. Any liquid left under a kept road is decked the same way. Flatten is unchanged: river columns under the road stay water; dry banks plate. A forest path with a puddle stays. The Astral small-shrine village piece uses the same wet skip/retry. At populate, Charm `ASMHooks.addComponentParts` (and vanilla `MixinStructureStartVillagePaste` if Charm did not wrap the invoke) skips a non-road building **or well** if **any** column of the full AABB is ocean/river biome (return `true`, keep the piece). Roads stay exempt so a mixed land/water path chunk is not dropped. Leftover lakes still paste. Layout omission is the real drop. The plate does **not** follow an RC schematic into ocean/river. `landBoxesOf` / `buildingBoxesOf` drop a non-road, non-well village piece whose full AABB touches ocean/river biome (`isPasteSkippedPiece`, same test as paste skip), so no plate spur is built for a building that will not paste.

**Waystones:** `ComponentVillageWaystone` is not retried as a random house. A wet (never-raise) waystone is rebuilt inland (street, then toward the well, then a spiral around the well, all four facings). Failed wet retries are removed from the start lists. Ocean/river still never get a plate. Waystones’ own `villageChance` can still skip a village; this only keeps a rolled waystone from being deleted.

Building wet tests sample **every column** in the AABB (not stride 2). Wet tests must sample live RTG `landscape` (`VillageLandHelper.pushGenerator` during layout). `World.getChunkProvider()` is often not `ChunkGeneratorRTG`.

### Swamp-like vs ocean-like

`isOceanBiome` order (avoid treating reef as beach, or swamp as WATER-ocean):

1. Name contains `ocean`, `kelp`, `coral`, `reef`, `atoll`, or `lagoon` → ocean-like. Covers BOP **Kelp Forest** (`biomesoplenty:kelp_forest`) even when BOP itself has `canGenerateVillages=false`.
2. Pure **BEACH** (type or name `beach`) → not ocean.
3. `Type.OCEAN` → ocean-like.
4. Swamp-tagged (type or swamp names) → not ocean.
5. `Type.WATER` → ocean-like.

`isSwampLikeForRaise` is swamp names/types **and not** ocean-like/river. Names include swamp, marsh, bog, wetland, bayou, mangrove, fen, moor, peat, muskeg, plus `BiomeDictionary.Type.SWAMP`.

If a pack tags mangrove as OCEAN, it is treated as ocean (never raise). That matches “never pave ocean.”

Flooded for paths = never-raise **or** RTG lake (`noise < villageMinWellHeight`, default 64). Never-raise columns are never filled. Config `villageMinWellHeight` is live.

## Structure detection

`MixinMapGenVillageInside` treats the **flatten plate** as village for `isInsideStructure`: Euclidean pad + Hermite (`villageComponentPad + villageEdgeFalloff`, shrine pad + falloff). Y is **well shaft floor through plate + villageBoxHeight**. Inject is **RETURN** of `func_175797_c`: vanilla child boxes (houses, paths, stamped `AQTVillagePlate` AABBs) win first; `VillagePlate.startAt` runs only on a miss (unstamped yards). `startAt` cheap-rejects XZ (AABB hull, then Euclidean) before plate sample / well-floor Y, caches well-piece Y, and `rememberNearby`s at most once per query chunk. `StructureVillageOverlap` uses the same pad XZ then Y (no 9-point `isInsideStructure` fallback). After generation, Tweaks appends non-placing `AQTVillagePlate` children so `Village.dat` matches after relog. Mixin still covers towns generated before the stamp. Unsnapped well template `64..78` uses `plate - 14`. Template start Y (`minY=64 maxY=151`) is not used as the only test.

Flatten does **not** use `villageBoxXZPad` as extra 100% plate or as detection; flatten uses per-component distance (`villageComponentPad`, default 12). `villageBoxXZPad` is swamp dock-approach only. Live `villageEdgeFalloff` may still be **48** (Forge keeps saved cfg); code default is 12. `written=256 pad=0` is falloff-only blend, not a missing component pad.

## Spawn site

New worlds only. `rtg/spawnsite/`: `SpawnSiteEvents` (`WorldEvent.CreateSpawnPosition`, overworld, RTG generator, `Spawn Structure Enabled`) takes the first spawn guess, walks `SpawnSiteSearch` (grid of 16 outward to `Dry World Spawn Far Radius`, land biome first, then the share of the 44 x 49 footprint that is water or below Y63; first fully dry wins, else the driest, 400 probes at most), saves `SpawnSiteData` (`aqtweaks_spawn_site`: origin, plate Y, pad, falloff, corner radius, placed), registers the `SpawnSite` in `SpawnSites`, sets the world spawn and cancels vanilla's own spawn search. Plate Y is the median terrain height under the footprint, at least `Village Min Well Height`, or `Spawn Structure Plate Y` when set. A world without saved data (every world made before this) is never touched.

**Plate.** `SpawnSite` is pure geometry: the footprint box plus `Village Component Pad` (12) with corners rounded to `Spawn Site Corner Radius` (clamped to 3.4 x pad and half the short side of the expanded box, 34 at the default pad, so the structure corners stay on the plate); 100% plate inside, Hermite smoothstep over `Village Edge Falloff` beyond. `MixinChunkGeneratorRTGSpawnSite` (same two injection points as the village mixin, `generateTerrain` and `LatePopulatingChunk.<init>`) blends `landscape.noise` to the plate height before terrain, then seals plated columns from `max(Village Plate Min Y, plate - Village Plate Depth)` to the plate (biome top block, dirt, stone to Y4) and walls cliff columns with stone brick when `Village Ocean Wall` is on. The plate is forced: ocean, river and lake columns inside it are raised. It does not use `VillagePlate`, shore masks or bridges, and does nothing in chunks outside pad + falloff.

**Paste and spawn.** `SpawnSitePaste` runs on `FMLServerStartedEvent` (before any login): loads the footprint chunks, then `StructureGenerator.structureID(id)` (RC resolves through `StructureRegistry.get`, which includes inactive files) with `lowerCoord` (origin, plate Y - 4, origin) and rotation `R0`. Local y4 of the structure is its grass layer, so its ground sits at the plate Y. The Waystone is at local (19, 5, 24); the player stands at (20, 5, 24). `DrySpawnHooks.adjust` returns that cell for new players and no-bed respawns while a site exists.

**Keep-away.** `StructureVillageOverlap.overlapsVillage` also answers true over the site (RC natural structures and the mod pieces that use it retry elsewhere), and a village well within 112 blocks of the plate is rejected (`startRejectReason` returns `spawn_site`).

| Key (`aqtweaks_rtg.cfg`, Surface) | Default | Does |
| --- | --- | --- |
| Spawn Structure Enabled | true | Master switch for the site (new worlds only) |
| Spawn Structure File | ArcanaSpawn | RC structure id; same layout required (size and Waystone cell are fixed in `SpawnSite`) |
| Spawn Site Corner Radius | 24 | Rounded plate corners; 0 = square corners with a Euclidean pad |
| Spawn Structure Plate Y | 0 | Ground Y of the structure; 0 = median terrain height, at least the minimum well height |

**Do not regress.** Do not give the site a `VillagePlate.Record`. Keep the paste off the chunk populate path (it runs once at server start). The log lines are on the `AQTweaks-SpawnSite` logger: `Spawn site: origin ...`, `Spawn structure ... placed`.

## `/aqvillage` (OP)

Permission level **2** (same as `/locate`). Player sender only.

- `/aqvillage` — nearest **unexplored** allowed well in 16 village cells; else nearest known allowed Start.
- `/aqvillage unexplored` — unexplored only; errors if none in range.
- `/aqvillage known` — nearest already-generated allowed well.

Teleport is **on the generated ground** at that column (`world.getHeight`, skip leaves), about 6 blocks off the well. It does **not** use the well-column HEIGHTS cache (that Y can sit inside a hill or below the walkable plate). Search does not layout villages; arriving generates the chunk.

`MapGenVillage` is stashed when `ChunkGeneratorRTG` is constructed (and again on layout), keyed by World and by `seed+dimension`. Unwrap BFS walks wrapped chunk providers/generators. A miss logs one INFO line to `latest.log` (`[aqvillage] missing MapGenVillage …`) then throws. Nether/Aether still have no village generator.

## Config (`aqtweaks_rtg.cfg` → Surface)

| Name | Default | Live? | Meaning |
| --- | --- | --- | --- |
| Enable RTG Village Terrain Smoothing | true | yes | Master flatten + layout-first |
| Village Component Pad | 12 | yes | Full plate around each land component, including roads. Overlap fills yards |
| Village Edge Falloff | 12 | yes | Hermite **beyond** the component pad. Live cfg may still be **48** — set to 12 if yards ramp |
| Village Water Bank | 16 | yes | Outer-rim ease toward skipped ocean/river; 0 = old waterline cliffs |
| Village Plate Depth | 15 | yes | Blocks below the plate height the seal refills (1..255). The plate is this deep |
| Village Plate Min Y | 50 | yes | Lowest Y the seal may refill, whatever the depth. Seal floor = `max(Min Y, plate Y - Depth)`, capped at the plate Y and at least Y1. 1 = no floor. Wall bricks are allowed down to sea level (`min(sealFloor, 62)`). Examples: plate Y85 seals Y70-85, walls build Y62-85; plate Y68 seals Y53-68; plate Y64 seals Y50-64; plate Y45 seals only Y45 |
| Village Ocean Wall | true | yes | Stone brick only on plate cliffs (unplated neighbor ≥2 below plate Y; water only across a chunk edge), including coping |
| Village Shore Smooth | true | yes | Open 1-block jetties on the coastal plate; interiors stay plated |
| Village Shore Smooth Radius | 1 | yes | Chebyshev opening kernel. `0` = no opening |
| Village Shore Close Ocean | true | yes | Fill 1-block ocean/river notches and cardinal channels in the hard pad (also after opening) |
| Village Plate Slope | 0 | yes | Extra dome from box center; 0 = flat |
| Skip Water Village Pieces | true | yes | House/RC/shrine/waystone retry inland; wet paths slide along their line; omit leftover ocean/river or mostly-wet paths; paste abort |
| Village Path Retry Cap | 3 | yes | Successful path slides per village (0..16). 0 omits every wet path. Buildings do not count |
| Village River Bridges | true | yes | Keep river-crossing paths with dry ends; stone brick deck at plate Y, cobble wall rails, piers. False = omit |
| Village Bridge Max Span | 16 | yes | Longest water run a bridge path may cross |
| Village Bridge Require Both Ends | true | yes | A wet road stays only as a bridge joining two village plates that each hold a structure and are reachable from the well (see Bridge rule). Others are dropped with pieces joined only through them |
| Village Water Retry Distance | 32 | yes | How far a building walks inland, and how far a path may slide along its line |
| Reject Coastal Village Starts | true | yes | Well veto: never-raise with no dry slot; ocean coast buffer. Walk river/ocean wells inland |
| Village Min Well Height | 64 | yes | Dry well / lake plate floor. Live DEVBOX cfg already 64 |
| Village Coast Buffer | 16 | yes | Chebyshev; veto dry well if ocean-like closer than this. Nearby river does not cancel. `0` = well column only |
| Enable Village Bounding Box Detection | true | yes | Flatten 12-pad (yards + kept paths) as Village |
| Village Box XZ Pad | 8 | yes | Flatten swamp dock-approach only. Not detection |
| Village Box Height | 32 | yes | Detection Y above plate. Floor is the well shaft (~11–14 below plate) |
| Enable Village Relight | true | yes | After populate paste, `checkLight` at torches/lamps in each placing piece ∩ clip |
| Village Flatten Debug | false | yes | `logs/villagepatch.log`. Live DEVBOX must be edited off; old true is kept until changed |
| Skip Structures On Village | true | yes | Master village-AABB skip via `StructureVillageOverlap.enabled()`. Lakes, Dungeon Additions structures (cancel, no retry), MW barrows, and Bewitchment circle/menhir/wickerman skip/retry on this flag alone. Astral shrines, Cambion houses, and MW huts also need the matching `Enable * Settle` flag |
| Enable Structure Land Settle | true | yes | Fill under those structures and ramp the rim |
| Enable Astral Shrine Settle | true | yes | Village-skip + land settle for surface shrines |
| Enable Cambion House Settle | true | yes | Village-skip; house +1 (cobble on grass); skip air; pad at plains Y hole-fill only |
| Enable Astral Small Shrine Village Piece | false | yes | Allow Astral small shrines as a village building (default false; Astral shrines generate abundantly in the wild) |
| Enable Mystical Hut Settle | true | yes | Hut village-skip/retry + land settle. Barrows skip/retry when Skip Structures is on; no barrow plate |
| Structure Fill Depth | 16 | yes | Max blocks filled down under a pad |
| Structure Rim Bank | 16 | yes | Slope from large shrine / hut pad to land |
| Small Shrine Pad | 3 | yes | Buffer around small shrine/ruin settle and village shrine AABB |
| Cambion House Pad | 6 | yes | Full plate around Cambion house AABB |
| Cambion House Falloff | 12 | yes | Hermite beyond Cambion pad, raise-only |
| Defer RTG Light Fix | true | yes | Queue RTG's per-chunk `fixLighting` and `fixLightingOnLoad`, merge repeats, run once after the neighbourhood settles, paced by the Chunk Steward slice |
| RTG Light Fix Settle Ticks | 40 | yes | Quiet ticks before a queued chunk runs (priority chunks at most 10) |
| RTG Light Fix Max Slice Ms | 15 | yes | Slice per tick; one due chunk always runs |
| RTG Light Fix Near Slice Ms | 30 | yes | Slice for priority chunks |
| RTG Light Fix Near Chunks | 6 | yes | Priority distance |
| RTG Light Fix Immediate Chunks | 2 | yes | Fixed at once within this distance; -1 off |
| RTG Light Fix Max Age Ticks | 6000 | yes | Flush a queued chunk after this age |
| Non-RTG Light Fix Enable | true | yes | Run RTG's own column light fix, through the same paced queue and with the same repair, on chunks in the dimensions below that RTG does not generate |
| Non-RTG Light Fix Dimensions | `17` | yes | Dimension ids that get the fix (default Atum). RTG-generated dimensions are skipped automatically |
| RTG Light Hack Fix | `true` | yes | True (default): repair a failing column with `World.checkLightFor(SKY, pos)` instead of wool, then send that chunk once, as two non-full packets, to players who already have it. False: RTG's wool place-and-remove, which already notifies the client |
| RTG Light Fix Adaptive Slice | true | yes | View-ordered drain sized from tick headroom. Off restores distance order and the fixed slices |
| RTG Light Fix Reserve Ms | 4 | yes | Headroom left unused by the adaptive drain |
| RTG Light Fix View Cone Degrees | 140 | yes | Total width of the forward cone for the visible tier |
| RTG Light Fix Unseen Settle Ticks | 80 | yes | Quiet ticks for an unseen chunk whose diagonal neighbours are not all populated |
| RTG Light Fix Unseen Min Headroom Ms | 15 | yes | Unseen chunks wait until remaining headroom is at least this |
| RTG Light Fix Neighbourhood Trigger | true | yes | Run as soon as the four diagonal neighbours are terrain-populated |
| Verify Biome Class Cache | false | yes | Dev-only: compare each cached ocean/river/beach/swamp biome answer to the uncached computation and log the first `[AQ-VERIFY]` mismatch |
| Verify Village Snapshot | false | yes | Dev-only: compare the immutable village snapshot the flatten and seal passes read (records, boxes, well, plate heights) with the live records and a fresh plate-height resolve, and log the first `[AQ-VERIFY]` mismatch |
| Village RC Relocate Walk | 64 | yes | Blocks of walk (steps of 8) to relocate a Recurrent Complex natural structure that overlapped a village; 0 = drop only |
| Village Path Link Gap | 16 | yes | Max gap to join a road end in the open to the nearest road or well after paste; 0 = off |
| Performance Stage Timers | false | yes | Log 5s worldgen stage timing summaries (`[AQ-PERF]` in `latest.log`) for village layout, flatten, seal, paste, wellReject/findDryWell, and DA starts |
| Enable Village Well Chunk Cache | true | yes | Cache `VillageLandHelper.chunkExists` per dimension (peeks `loadedChunks` without touching `unloadQueued`, permanent positive set, short-TTL negative map) to avoid repeated `RegionFileCache` disk probes |
| Village Well Chunk Negative TTL Ticks | 200 | yes | Server-tick TTL (0..6000) for negative `chunkExists` entries; `0` disables negative caching |
| Enable Village Well Verdict Memo | true | yes | Short-TTL memoization of `startRejectReason` and `findDryWell` per `(dimension, seed, configFingerprint)`. `null` (allow) verdicts are only cached/used while no `StructureStart` exists at that well chunk |
| Village Well Verdict Memo TTL Ticks | 600 | yes | Server-tick TTL (0..6000) for `startRejectReason` and `findDryWell` memo entries |
| Verify Village Well Verdict Memo | false | yes | Dev verification: recompute `startRejectReason` / `findDryWell` on memo hits and log a one-shot `[AQ-RTG]` warning on mismatch |

With `Village Flatten Debug` or `Performance Stage Timers` on, one `village layout` line records placed, retried, missed, and hit slot. Path hits are `back` only. House hits may still be `lat`, `well`, or `spiral`. The size cap stays 112.

## Post-terrain structures (not village flatten)

Astral surface shrines, Bewitchment Cambion houses, Mystical World huts/barrows, and Dungeon Additions structures paste **after** RTG terrain. They cannot reuse village noise flatten.

- Overlap a village (real AABB / Y, not chunk origin at Y=0) → Astral, Cambion, and Overworld Dungeon Additions structures **do not place** (no retry). Huts, barrows, stone circles, menhirs, and wickermen **retry nearby** (Chebyshev step 8, up to 32); miss → skip and do not mark. Vanilla `WorldGenLakes` water and BOP water/quicksand lakes whose ~16×8 blob overlaps the 12-pad are cancelled. Lava lakes still generate.
- **Large ancient/desert shrines:** fill under the footprint with raw `astralsorcery:blockmarble` (`MarbleBlockType.RAW`), rim still biome top/filler, max depth 16, rim 16, never ocean/river. After settle, clear wood/leaves/vines in the template AABB through `maxY + 16`. Treasure caves are not settled.
- Mystical **huts:** biome fill under the footprint (min foundation Y), rim 16, never ocean/river. **Barrows:** skip/retry only, **no plate**.
- **Small shrine and small ruin:** plate Y is the generate **center / walkway**, not min foundation Y. Rim is `smallShrinePad` (3), not the 16-block large-shrine bank. In **swamp-like** biomes, water is filled up to that plate. Ocean/river still never filled. Plant-like blocks (BOP / Rustic / Farmer’s Delight, `BlockBush`, `Material.PLANTS`) are overwritten; leftover tops above the plate are cleared. Logs and leaves are not (small only).
- **Cambion houses:** paste at ground Y **+ 1** so cobble/step sit **on** the grass (`canSpawnHere` still at ground Y). Schematic **air is not placed**. Village overlap still cancels. The 6-pad stays at **plains Y**: fill air/plants/liquid up to ground Y only (no mesa). Hermite 12 raises dips toward that Y, never above. Door is one above cobble. Ocean/river never filled; swamp water in the pad may fill.
- **Village piece:** at most one Astral **small shrine** (not the ruin) via Forge `IVillageCreationHandler` (`AQTSmallShrine`), weight **5**, limit 1 (uncommon). AABB is the unrotated pattern min/max so every marble chunk intersects the piece. Layout allows overlap with the attaching **Path**; inland retry if it hits a building. Wet/omit is ocean/river **biome** only (not RTG river noise). Flatten plates its AABB with at most 3 blocks of extra full plate; nearby road/house 12-zones still own the yard. Liquid blocks get flag 3 + `neighborChanged` so lantern water flows. Ocean/river **biome** columns are not pasted; leftover lake and river-noise sand still paste. After paste, **liquid-only** fill inside the AABB (no `settlePadded` dirt collar). Wild shrines still spawn and keep pad 3; overlap skip prevents a second shrine on the same village.
- Bewitchment **stone circles / menhir / wickerman** use the same Chebyshev retry as MW barrows. No extra plate. Village Hedge Witch/Alchemist pieces are still village buildings.

Mixins: `mixins.aqtweaks.astral.json`, `mixins.aqtweaks.bewitchment.json`, `mixins.aqtweaks.mysticalworld.json`, `mixins.aqtweaks.biomesoplenty.json`, `mixins.aqtweaks.da.json` (`required: false`). Village flatten/retry mixins are in required `mixins.aqtweaks.json`.

### Structure land settle (`StructureLandSettle`)

Used after Astral surface shrines, Mystical huts, and Cambion houses place. Server-only.

- Under the footprint: biome `fillerBlock` (else dirt), except **large Astral** uses raw marble. Top of the rim (not under-structure) uses `topBlock` (else grass). Stop on non-fillable solid or on liquid unless swamp-fill is on.
- **Never write** `isNeverRaiseAt` (ocean-like / river biome **or** RTG river). Swamp-like liquid may be replaced when `fillSwampLiquid` is true (small shrine/ruin walkway Y, Cambion pad).
- **Fillable:** air, snow layer, tallgrass, flowers, double plant, lily, `Material.PLANTS` / `VINE` / `CACTUS`, `BlockBush` / `BlockReed` / `BlockVine`, `isReplaceable`. **Not fillable:** leaves, wood, rock (except large-temple foliage clear, which is a separate pass).
- After fill, plant-like blocks from plate Y through plate+3 are cleared to air. Logs/leaves stop that plant clear.
- Large temples: `clearFoliage` removes wood/leaves/vines in the template AABB through `maxY + 16`.
- Rim: Euclidean distance to the AABB, smoothstep over `structureRimBank` (16) for huts and large shrines, `smallShrinePad` (3) for small shrine/ruin, or `cambionHouseFalloff` (12) beyond the Cambion hole-fill pad toward **ground Y** (not above plains). Only raises toward plate (will not dig). `settleTemplate` uses origin Y as floor after rotation AABB.
- **Cambion River Walk-in (`walkInFromRiver`):** Bewitchment's `canSpawnHere` only checks 2 corners for height delta (<= 3) and ignores water/rivers, causing houses to generate half-submerged in rivers. When `enableCambionRiverWalkIn` is true, if a Cambion house (`cambion1` or `cambionmedium1`) outline intersects water or river biomes/noise (`isRiverOrWaterColumn`), an inland direction vector is computed pointing away from wet perimeter columns. Attempt 1 walks inland by half-width (`span / 2`). If still over water or terrain is unsuitable, Attempt 2 walks inland by full width (`span`). If still over water after 2 attempts, it places as-is.

`StructureVillageOverlap` tests real AABB/Y against remembered village starts (not chunk origin at Y=0). Treasure shrines are excluded from the Astral skip **and** settle mixins.

## Debug log

`Village Flatten Debug` writes `logs/villagepatch.log` (instance cwd), truncated each launch. Default **off** — appending every line stalls chunk gen.

Useful lines:

- `register chunk=... biome=... landBoxes=... buildings=...` — start remembered
- `layout cell=... origin=... wellChunk=... hit=yes|no` — well chunk laid out for flatten
- `veto chunk=... ocean_well|river_well|coast_ocean ...` — well rejected (open ocean / no dry slot)
- `well-before from=... to=...` — never-raise well; the town is built at the dry column
- `well-walk populate chunk=...` — populate still found the remembered well on never-raise land and shifted it
- `road-gravel clip=... columns=` — BOP grass or dirt road columns stamped to gravel
- `[AQ-RC] Canceled overlapping natural structure` — RC natural structure dropped (`latest.log`, and `villagepatch.log` when debug is on)
- `plateSample … target=64` — dry low well raised to min well height (not `flooded_well`)
- `plate Y=... landBoxes=... componentPad=... falloff=...` — per-village flatten shape
- `flatten chunk=... boxes=... dry=... wet=... written=... pad=... raised=...` — writes this chunk
- `house` / `rc` / `astral shrine` retry hit/miss
- `waystone aabb wet` / `waystone relocate hit|miss` — same gazebo moved inland
- `path aabb wet ... retrying along the path` / `path retry hit` / `path retry miss ... omitted` / `cap, omitted` — wet path slides along its line, or is dropped when the line stays wet or the village already slid 3 paths
- `village piece skip water floor` — paste refused because a clipped column is ocean/river (RC: any column of the full `.rcst` box)
- `astral` / `cambion` / `da ... skip village overlap` / `mystical hut|barrow skip|relocate` — post-terrain skip or retry
- `cambion plate at=...` — Cambion pad written
- `astral small shrine village piece at=...` — shrine pasted as a village building
- `seal chunk=... wall=` — pad reseal; `wall` is ocean-rim brick columns

`once(key)` logs a given village/chunk at most once per session.

## Design history (do not regress)

### 1. Raise everything inside the padded hull

Padded land boxes were 100% plate, and **ocean inside the pad was raised too**. Playtest: blocky sand platforms from beach/ocean villages into the sea. Inland plains looked correct.

**Fix:** never write ocean/river, even inside a piece box. Do not treat `inPad` as a license to fill water.

### 2. Floor plate Y to 64

Every `plateSample` was `raw=0.0 target=64.0`. `Reflect.getChunkGenerator` was not `ChunkGeneratorRTG` (wrapper). Failed/zero samples were floored to 64, so hills became sea-level mesas.

**Fix:** sample `getLandscape` on the live generator. Do not floor a failed dry sample to 64.

### 3. Extra 8-block pad as extra flat plate

The XZ pad made a larger mesa whose last land column was still full plate height; the next column was skipped water → 2–5 block dirt/sand cliffs (swamp `79,80,1609`, beach `5673,74,2156`). `waterFactor` also *weakened* falloff next to water, which made the cliff sharper.

**Fix:** 100% plate = unpadded land boxes. Falloff 48 to hills. Water bank 16 pulls the rim down to shore. Swamp pad is a ramp, not a cylinder.

### 4. Whole-road AABB vs per-column skip

Excluding a road that *touches* ocean drops the land half of that path from the plate. Including flooded roads in the hull lets a dock AABB plate a sand strip beside the dock.

**Current compromise:** omit **fully flooded** roads from land boxes (`isAabbFullyFlooded`); skip ocean/flooded **columns** at flatten time. Dry road-only streets still plate. See (7) for the any-column bug.

### 5. Flooded beach counted as dry

`isRtgLandscapeWet` used `World.getChunkProvider()`’s generator, which is often not RTG. Null landscape → not wet. Beach-tagged water accepted shrine and waystone AABBs on the coast.

**Fix:** push the live `ChunkGeneratorRTG` during layout and sample that. Village shrine paste also skips ocean/river liquid as a last resort.

### 6. Wet waystone became a random house

Retry called `func_176066_d` again, which picks another piece. Waystones is limit 1, so the village lost its gazebo.

**Fix:** rebuild `ComponentVillageWaystone` inland (street, well, spiral). Do not pave water.

### 7. Any-flooded road omitted from the plate

`landBoxesOf` dropped a path if **any** sampled column was flooded. At sea-level forest (`-524, 64, 5893`) that was almost every road. Houses still plated to 64; dirt paths and lamps sat one block lower.

**Fix:** omit the road only if **every** sampled column is flooded (true dock). Mixed/dry paths plate with houses. Per-column skip still leaves actual water.

### 8. WATER / coral / kelp not treated as ocean

Well veto used `Type.OCEAN` and a short name list. BOP **Coral Reef** is often `Type.WATER`, and a sand speck can be BEACH, so a well spawned in the reef (`-3452, 63, -2191`). Buildings used the same biome test and sat on water. Kelp Forest is the same class of biome.

**Fix:** ocean-like includes `Type.WATER` (not swamp) and names `kelp` / `coral` / `reef` / `atoll` / `lagoon`. Pure beach is still allowed. Coast buffer 16 vetoes a well only if ocean-like or river is closer than 16; a well 16+ from water may start. Wet buildings retry inland.

### 9. Layout generated cell origins, not wells

`layoutVillageGrid` called `generate()` on `cell * spacing`. Vanilla wells use `setRandomSeed(cellX, cellZ, 10387312)` then offset by `nextInt(distance - minTown)`. Outlying chunks generated before the well chunk had no `Start`, so flatten no-oped. Plains villages on hills stepped (`-4031` plaza vs `-3962` tower, ~7 blocks) and RC buildings kept dirt cliffs at their far face.

**Fix:** generate the seeded well chunk per nearby cell. Keep radius 8; do not scan 289 neighbors.

### 10. Per-piece plate and swamp flooded skip

100% plate was each land AABB; yards followed 48-block falloff toward raw RTG. Flooded swamp columns ignored land boxes and only raised around buildings, so mixed swamp roads pitted.

**Attempted fix:** dry 100% plate as an unpadded land **hull** (union rectangle). Flooded swamp inside a piece AABB plated. Yards that were wet but between a road and a house (inside no AABB) stayed a basin.

### 11. Union hull vs component pad

The hull flattened empty wilderness corners of the start AABB, and still left swamp grass between path and house (shot: path/farm plated, 2–3 block drop in the yard). A Hermite-only 12 from the AABB would not flatten that yard (mid-gap blend ~0.5).

**Fix:** 100% plate for `dist ≤ pad` from the nearest land component **including roads**, dry and flooded non-ocean. Default pad **12**. Hermite only beyond that pad. No village-wide rectangle. Ocean/river roads are omitted. Shrine extra full plate is 3.

### 12. Pieces generated on water (waystone + plank path)

Stride-2 layout samples treated a 5×5 gazebo on a sand speck as dry. Roads were never skipped, so vanilla turned a lake path into a wooden dock. Flatten correctly refused to pave the lake, so there was no land plate under those pieces.

**Fix:** sample every AABB column; relocate/skip wet buildings inland; wet paths retry inland then omit leftover docks; paste-abort if the surface is still liquid.

### 13. River pieces, AABB-only lake fill, caves after terrain

Swamp–river villages still pasted roads/houses on F3 River (paths only omitted at 50% wet). Flooded non-swamp fill was **AABB-only**, so yards and roads over swamp water stayed sunken. RTG caves/ravines run **after** `generateTerrain` and cut the plate (well over a chasm, floating lamps). Load-time `forget flooded_well` treated a **null** landscape as wet and dropped dry plains Starts.

**Fix:** omit any path that touches ocean/river; fill all non-ocean water inside the hard pad; reseal pad columns after caves/ravines; null landscape is **not** wet (unknown). Ocean/river biome tests still omit.

### 14. All villages well-only (`/locate` empty)

`registerVillages` at `func_185932_a` HEAD plus `isRtgLandscapeWet` treating null/nested samples as wet while the generator was on the stack omitted all four well roads on dry plains (`landBoxes=1 buildings=1`). Vanilla then skipped paste (`isSizeableStructure` false). `/aqvillage` could not see `MapGenVillage` on a wrapped chunk generator.

**Fix:** unknown landscape is dry; layout after `getNewerNoise` RETURN; unwrap nested `IChunkGenerator` to find RTG / `MapGenVillage`. New chunks only — already visited ghost wells stay empty.

### 15. River well re-register, over-veto, mud pad, `/aqvillage`

Biome provider at the well said plains while F3 was River (`landscape.river`). `flooded_well` (noise &lt; 64) plus `coast_river` vetoed ~260 cells per session; `/locate` stuck on one leftover Start. The river well then `forget` + `register` again, plate Y = riverbed 53.5, BOP mud as pad top. `/aqvillage` still missed wrapped generators.

**Fix:** never-raise = ocean/river biome **or** RTG river. Dry land below `villageMinWellHeight` (64) is kept and raised. River/ocean wells walk inland or veto only if no dry slot. Pad top is native RTG surface; `biomesoplenty:mud` becomes loamy grass (`grass` meta 2). Stash `MapGenVillage` + RTG per World for `/aqvillage`. Detection Y includes the well shaft under the plate. `/aqvillage` stands on the plate, ~6 off the well.

### 16. `rememberAll` on every non-village chunk

Flatten and seal called `VillagePlate.rememberAll` whenever `overlappingRecords` was empty. That is most chunks. Each miss walked every `structureMap` Start, then `landBoxesOf` scanned every road column and sampled RTG landscape. Cost grew with how many villages the player had already generated. TPS collapsed while flying new terrain.

**Fix:** `ensureStarts` only when Tweaks’ list is empty. Mixin well-walk **replaces** that Record. `rememberAll` / `rememberNearby` are `rememberIfAbsent`. Landscape ThreadLocal is only for `landBoxesOf`. Public `isNeverRaiseAt` is live. Populate abort uses `isNeverRaiseAt`, not biome-only.

### 17. Cambion float, barrow-in-village, dirt temple pads

Cambion Y+1 on steep RTG left air under the cobble. Barrows were not village-skipped. Large Astral settle used biome dirt; trees clipped the dome.

**Fix:** Cambion 6-pad + Hermite 12 after Y+1 paste. Hut/barrow Chebyshev retry. Large temples: raw marble under-fill + foliage clear through `maxY+16`.

### 18. Stepped hill plates / dropped chunk

Flatten returned when `overlappingRecords` was empty even if the chunk sat in the start AABB (`no-land-boxes`). A well-only or pre-walk snapshot (AABB-keyed duplicate Records after well-walk) left house chunks as raw RTG while neighbors plated to well Y — chunk-aligned stone cliffs, a forgotten 16×16 rectangle, pieces at different heights. Plate Y also fell back to a **land-box center**, so the first hillside house could cache a different village Y than the well.

**Fix:** one Record per well chunk; HEIGHTS on that key; well column only (swamp → min well Y); flatten/seal merge AABB-miss villages and rebuild unlocked boxes from the live Start once; still no hull flatten of empty AABB corners.

### 19. `forgetRejectedStarts` / `villageHits` every chunk; sliced shrine; sand ocean cliff

`layoutVillageGrid` re-ran `startRejectReason` on every Start every chunk (`findDryWell` retry 32). Flatten/seal `villageHits` always `rememberNearby` then scanned start AABBs. Flare `xnAtr3x33E`. Village shrine paste aborted a whole chunk on leftover lake. Plate-to-ocean face stayed RTG sand/stone/ore.

**Fix:** forget-once cache; land-box hit returns immediately (flatten still **refreshes unlocked** boxes once); seal does not recover; paste skip only if every clip column is never-raise; shrine AABB from pattern; stone-brick rim on never-raise-adjacent pad columns.

### 20. Desert/mesa toothed plate; Cambion trench; post-terrain collisions

RTG `landscape.river > 0.4` skipped flatten inside village pads and omitted desert paths, so 12-pads did not meet (sand islands, toothed red-sand yards). Cambion settle used `floorY = pasteY`, so the solid top sat one below cobble. Stone circles pasted through farms. BOP quicksand lakes carved village squares. Village shrine `settlePadded` wrote a dirt collar.

**Fix:** inside the component/shrine pad, skip only ocean/river biome; path omit the same; flatten refreshes unlocked Records once. Cambion `floorY = pasteY + 1`. Circle/menhir/wickerman Chebyshev retry. BOP `GeneratorLakes` quicksand skip on village overlap. Village shrine liquid-only fill, no pad.

### 21. `/aqvillage` after relog; village shrine never placed

Stash of `MapGenVillage` only ran during new-chunk layout. Relog in old terrain emptied `WeakHashMap<World>`; unwrap missed wrapped providers. Chat `No village generator on this world`. Village `AQTSmallShrine` `build` died on Path `findIntersecting`, then wet-tested RTG river noise on the large AABB, so a pick often could not place. Weight stayed 5.

**Fix:** stash at RTG construct and by seed+dim; BFS unwrap; INFO log on miss. Shrine layout allows Path overlap, retries inland on a building hit, uses biome ocean/river for wet/paste skip.

### 22. Jagged coastal plate; patchy stone brick

The 12-pad stayed 100% plate up to the ocean/river biome staircase. `Village Ocean Wall` only bricked cardinal never-raise-biome neighbors, so diagonal and beach-water faces kept RTG sand/stone/dirt.

**Fix:** `VillageShoreMask` opens 1-block jetties (piece AABBs stay plated), fills 1-block ocean/river notches in the pad, and bricks the 8-connected rim of that mask.

### 23. Cambion pad sunk or mesa

Y+1 paste stacked a ground layer above plains. Template air at y=0 punched pits. `settlePadded` dirt-filled the 6-pad as `underStructure`.

**Fix:** paste house at ground Y+1 (cobble on grass); skip schematic air; `fillHolesPadded` only raises air/liquid up to **plains Y** (pad flush, never a mesa).

### 24. Yards not Village

`isInsideStructure` used land AABBs + 8, so grass between a path and a house missed.

**Fix:** detection and `StructureVillageOverlap` use the flatten hard pad (Euclidean 12 to land boxes, shrine 3). `villageBoxHeight` default 30.

### 25. Water lakes carving the plate

Populate `WorldGenLakes` (and BOP water lakes) ran after village paste and punched 6–16 block ponds through yards and house foundations.

**Fix:** skip water lakes when the generate blob overlaps the village 12-pad (`Skip Structures On Village`). Same as BOP quicksand. Lava lakes unchanged.

### 26. `WorldGenLakes` SRG shadow under CleanroomRemapper

`remap = false` plus `@Shadow field_150589_a` failed at boot: Cleanroom 0.6.12 applies mixins to MCP-named vanilla, so the field is `block`. Mixin apply marked `WorldGenLakes` invalid; Lycanites `WorldGenOozeLakes` then crashed as a follow-on. Remap true plus `@Shadow private Block block` is also wrong: Unimined maps the generic MCP name `block` to `field_150556_a`, not `WorldGenLakes.field_150589_a`.

**Fix:** remap true and MCP `generate` (refmap `func_180709_b`). Read the fluid with a field walk (`block`, then `field_150589_a`) so Lycanites subclasses still resolve the field on the vanilla super. BOP `MixinGeneratorLakes` stays `remap = false` (mod class, SRG).

### 27. Village detection in `Village.dat`; `/aqvillage` into ground

Pad/height mixin needed this-session flatten cache, so yards missed after relog. `/aqvillage` used well-column HEIGHTS even when that Y was inside a hill.

**Fix:** append non-placing `AQTVillagePlate` children (pad + Hermite AABB, well floor through plate + box height) after layout; houses/paths/RC keep their own boxes. Mixin fallback samples plate if uncached. `/aqvillage` stands on generated surface at the stand column.

### 28. Village torches not lighting the plate

Populate placed lamps with flag 2; block light did not flood (1-block puddles, dark houses).

**Fix:** after `MapGenVillage.Start` paste for a chunk clip, `checkLight` every emitting block in **placing component AABBs ∩ clip** (skip `AQTVillagePlate`). Do not scan the full 16×16×256 populate box.

**Follow-up (2026-10-06):** that one-shot check still left unlit torches around villages, and world-generated lanterns elsewhere (a monument's sea lantern). `World.checkLight` returns `false` and does nothing until the 17-block area around the position is loaded, and the result was ignored, so emitters placed next to chunks that did not exist yet never flooded light. A manual torch fixed it because its check ran later with everything loaded. `MixinWorldCheckLight` (early json, `World.checkLight` RETURN) now hands failed server-side checks to `world/DeferredRelight`, **only for positions whose block emits light and is not a liquid** (the check also fires for every opaque block placed, which flooded the first version of the queue with thousands of plain blocks, overflowed it and dropped the lanterns, and made every retry a full flood-fill; a spark profile showed the queue itself at 0.07% of the Server thread): a per-world insertion-ordered queue (8192 max, 6000-tick age limit), 64 entries examined per world-tick end, retried only when `isAreaLoaded(pos, 17)` is true, re-entry guarded. Retries run nearest-first: of the 128 entries examined per world-tick end, those within 96 blocks (horizontal) of a player are checked first (up to 48 checks). One relight slice is shared by every dimension in the server tick (`MinecraftServer.getTickCounter()`, including the start time). At 20 TPS it is `min(Deferred Relight Max Slice Ms, headroom)` (default 8 ms) and is not raised when headroom is smaller. Below 20 TPS it is remaining time against 40 ms, which is 10 ms tighter than headroom's 50 ms average. Under half load factor the slice is 0. The 4-check/tick near floor still runs when the slice is 0. Distant emitters use leftover slice time, and still get a 1-check/20-tick floor when that slice is already used up. The same floor is the only distant work when optional work is paused (server behind, or generating with under 4 ms of headroom). A missing or stale Chunk Steward jar skips the slice clock and keeps the count caps; it does not turn the 10 ms headroom fallback into an 8 ms slice. Config `Enable Deferred Relight` (rtg cfg, surface, default true) and `Deferred Relight Max Slice Ms` (default 8). `VillageRelight` stays; the queue covers what it misses and every other generator. **Diagnostics:** `Deferred Relight Debug` (rtg cfg, default off) logs `[AQ-RELIGHT]` once a minute per world with counts of emitters lit at placement, queued, retried, expired unlit (5-minute limit) and dropped on overflow, plus `ticks`, `fullTpsTicks`, and `avgSliceMs`, and a few coordinates; use it to tell whether village torches never reach the queue, are lit and later reset, or expire waiting for neighbor chunks. New chunks only; existing dark spots still need a manual update.

### 29. Exploration TPS: plate-as-village on every spawn check

Bewitchment `isInsideStructure("Village")` (and InControl) ran `VillagePlate.startAt` at mixin HEAD for every query: `rememberNearby` plus plate sample and well-piece walk **before** XZ, for every remembered town. Wilderness misses paid that cost, then vanilla still ran. Layout also re-walked `forgetRejectedStarts` every new chunk.

**Fix:** mixin RETURN (vanilla pad/house hit first); `startAt` XZ hull then Euclidean then Y/sample; well-floor Y cached; nearby recover once per query chunk; overlap helper does not re-enter `isInsideStructure`; layout forgets rejected starts only when the grid added a Start. Detection volume unchanged.

### 30. Village plate and buildings in F3 Ocean/River

BiomeProvider on coasts still said Beach/Plains while RTG wrote Ocean/River to the chunk array. Paths stayed, the 12-pad painted a cape, houses/RC were not wet, paste required the whole clip to be water.

**Fix:** ocean/river biome from provider **or** RTG `landscape.biome` **or** a loaded chunk array. Path omit, flatten/shore skip (inside the pad), and building wet use that. Paste skips if any clipped column is ocean/river biome. River *noise* on desert still does not drop paths.

### 31. RC `.rcst` hanging off the plate into F3 River/Ocean

Flatten skipped F3 Ocean/River columns so the plate ended at the waterline. RC inns/churches still pasted: `landscape.biome` was often land, river noise on the beach shelf could sit at or under `STRONG_RIVER`, and populate skip only looked at the **chunk clip**. RC `addComponentParts` stamps the whole schematic from a dry origin chunk.

**Fix:** `isBuildingWet` also treats RTG `getRiverBiome()` / river type as a watercourse when `landscape.river > STRONG_RIVER`. Layout still retries inland (`rc aabb wet`). For `GenericVillagePiece`, paste skip tests the **full AABB**. Do not pave ocean/river under the schematic. Desert paths still ignore river *noise* alone. Swamp halls still raise.

### 32. Flatten/relight cost after many towns

`overlappingRecords` copied and scanned every remembered village for every new chunk. Relight walked Y 0..255 in the populate clip (65,536 state reads).

**Fix:** chunk-bucket index on `VillagePlate` (query nearby cells, expand pad+falloff at lookup). Relight only placing-piece clips. `STARTS` stays the registry. Empty AABB corners still do not hull-flatten.

### 33. Paths/houses on water after F3 skip; jagged wall; sand coping

Layout at `getNewerNoise` RETURN still saw Beach/Plains. Flatten after `newRepair` skipped F3 Ocean/River. Plank paths stayed (roads never paste-skip). Vanilla houses pasted from a dry origin clip. Shore Smooth left open 1-block inlets; Close Ocean only filled enclosed / 7-of-8. Rim brick stopped at `plateY-1`.

**Fix:** layout at `generateLandscape` RETURN (repaired biomes). Full-AABB paste skip for every non-road village piece. Shore close after open (cardinal channel or ≥5/8). Rim brick through `plateY`. Do not cache a null landscape sample.

### 34. Brick on level plate rims

`Village Ocean Wall` bricked every shore-mask occupancy rim, so a 12-pad ending on flat grass/swamp got a stone-brick ring (farm/path edges). Coping made the top block brick too.

**Fix:** brick only when an 8-connected neighbor surface is ≥ 2 below plate Y. Level rims keep biome `topBlock`. Cliff faces still brick through the coping.

### 35. Brick in yards; paved Land of Lakes river; empty plate spur; plank river paths

The cliff test read the **primer** after caves/ravines, before seal refilled plated neighbors, so cave bites inside yards looked like drops (brick blobs). Across a chunk edge it read the neighbor’s **raw** noise, so hill towns got brick strips on chunk lines. Inside the pad only F3 Ocean/River was skipped, so a strong-river channel labelled Land of Lakes was filled as a lake. A house/RC plated at layout but paste-skipped by the full-AABB test left a bare spur. Surviving river paths kept vanilla water-level planks.

**Fix:** cliff ignores shore-plated neighbors, uses flattened `landscape.noise` in-chunk, and counts cross-edge neighbors only when they are water. Flooded strong river (`river > STRONG_RIVER`, noise < 62.5) is never-raise inside the pad; dry desert river noise still plates. Land/building boxes drop paste-skipped pieces. River paths with dry ends and short runs are kept and bridged at plate Y (stone brick deck, cobble wall rails, piers every 4).

### 36. Repeated `RegionFileCache` disk probes and `startRejectReason` / `findDryWell` recomputation

Every `layoutVillageGrid` pass and `MapGenVillage.canSpawnStructureAtCoords` checked nearby well chunks via `VillageLandHelper.chunkExists` → `World.isChunkGeneratedAt` → `AnvilChunkLoader.isChunkGeneratedAt` → `RegionFileCache.createOrLoadRegionFile` (5.05% of Server thread in Spark). Meanwhile `startRejectReason` and `findDryWell` re-evaluated the same coastal/wet well chunks across neighbor 17×17 structure scans and `forgetRejectedStarts`.

**Fix:** `VillageWellCache` caches `chunkExists` per dimension (peeks `ChunkProviderServer.loadedChunks` via `AccessorChunkProviderServer` without touching `unloadQueued`, permanent positive `LongOpenHashSet`, short-TTL negative `Long2LongOpenHashMap` default 200 ticks) and memoizes `startRejectReason` and `findDryWell` with a short TTL (default 600 ticks) keyed by `(dimension, seed, configFingerprint)`. A `null` (allow) verdict is only cached/used while no `StructureStart` exists at that well chunk so `forgetRejectedStarts` still vets newly created starts into `VETTED_STARTS`. `StageTimer` records `village.wellReject` and `village.findDryWell` with distinct/repeat/memoHit counters when `Performance Stage Timers` is enabled.

### 37. `MixinDaStructureStart` `@Shadow` miss on `StructureStart` fields under Cleanroom

`@Shadow(remap = false)` on `field_75075_a` (`components`) and `field_75074_b` (`boundingBox`) failed at boot with `InvalidMixinException`: Cleanroom applies mixins to MCP-named vanilla where those superclass fields are `components` and `boundingBox`, not SRG. Because `mixins.aqtweaks.da.json` is `required: false`, Mixin rejected `MixinDaStructureStart` on all 14 DA structure starts and the game booted with the DA village-overlap skip and `da.init` / `da.paste` stage timers off.

**Fix:** delete the `@Shadow` fields, cast `((StructureStart) (Object) this)`, and call the public vanilla getters `getComponents()` and `getBoundingBox()` (`remapJar` remaps those invokes in the method body).

## Playtest reference (this line)

- **Wanted:** inland plains village (example `-2897, 97, -2119`) — flat plate, houses on it, blend to hills.
- **Wanted:** sea-level forest (`-524, 64, 5893`) — dirt path, lamps, and houses on the same Y.
- **Wanted:** beach/land well ~16 from water — village starts; buildings retry inland, not on the water. No oak plank path or house in F3 Ocean/River. F3 Ocean/River columns are not plate except 1-block shore-close notches.
- **Wanted:** small Astral shrine/ruin — land buffer at most 3 around the marble, not a 16-block mesa.
- **Wanted:** large Astral ancient/desert temple — raw marble under the pad, not dirt; no floating logs/leaves in or above the AABB.
- **Wanted:** new Cambion house on a slope — pad flush with plains; cobble on the grass (house +1); door +1 above cobble; air under the footprint filled.
- **Wanted:** Mystical barrow or hut next to a village — relocates or skips; barrow is not plated.
- **Wanted:** grass between a dirt path and a house is Village (`isInsideStructure`); Hermite skirt is Village; beyond pad+falloff is not. Y well floor through plate + `villageBoxHeight`. Relog still Village (pad boxes in `Village.dat`).
- **Wanted:** new village at night — path torch and fence lamp light the plate and nearby walls (not a 1-block puddle).
- **Wanted:** hill village — well, houses, RC, and path pads at **one** well Y; Hermite only outside the 12-pad; no chunk-aligned stone wall through town.
- **Wanted:** desert/mesa village — one sand plate through yards and paths; no toothed red-sand holes between houses; F3 River biome still unplated.
- **Wanted:** new Cambion house — pad flush with grass; cobble one above that; door one above cobble; no pit; no extra pad layer.
- **Wanted:** Bewitchment stone circle / menhir / wickerman next to a village — relocates or skips; farms intact.
- **Wanted:** wild BOP quicksand still generates; none inside desert village land boxes.
- **Wanted:** small water ponds still generate off the village pad; none through yards or house foundations. Lava lakes still generate.
- **Wanted:** village Astral small shrine **capable of generating** (weight 5, not every village); when it does, complete on the plate, no dirt/grass collar; true ocean/river biome columns still skip.
- **Wanted:** coastal plate — cleaner XZ outline (open 1-block sea inlets filled); stone-brick **only on 2+ cliffs** including the top block; sand/grass on level rims and interior; inland hill cliffs still dirt/stone. **No brick patches in yards/farms or along chunk lines inside town**; tall brick along river and ocean faces.
- **Wanted:** village path across a river (`10753, 91, -846` area) — stone brick bridge at plate Y, cobble wall rails, piers on longer spans, water flowing under it; no oak planks at water level. Ocean paths still omitted.
- **Wanted:** BOP village paths (e.g. Coniferous Forest, Seasonal Forest) — road columns over `biomesoplenty:grass` or `biomesoplenty:dirt` turn into matching native BOP grass paths (`variant=loamy`, `variant=sandy`, `variant=silty`) with dynamic surface Y detection; surface foliage/snow above roads cleared.
- **Wanted:** open-land villages (e.g. Shrubland, Plains, Meadow) — if initial layout finishes below `villageMinBuildingCount` (default 10), roads and houses expand outward from dead-ends and missing well branches to achieve at least 10 buildings whenever dry space permits within the 112-block cap.
- **Wanted:** no pad straight across a Land of Lakes / forest watercourse; no bare plate spur without a building.
- **Unwanted (fixed in flatten, verify on new chunks):** tiny 3-4 building villages in wide open, flat terrain with dead-ended roads; BOP villages with missing or broken paths (due to dummy Y=64..66 path bounding box or unrecognized BOP grass); beach sand piers into ocean (except 1-block enclosed notches); ocean ledges; swamp/beach vertical plate walls into water; 1-block grass pads under houses with path one lower; village well in coral reef / kelp forest / open ocean; **river well in the water** (walk inland); plains hill villages stepping instead of one pad; **chunk-aligned stone cliff / forgotten 16×16 in town**; dirt cliff at the far end of a tall RC village piece; in-village grass basins between roads and houses; oak plank path sitting in a lake; **small water pond through village foundations**; houses/roads in F3 River; well over a ravine; floating lamps after cave carve; whole pad forced to loamy grass; leftover BOP mud on the pad; **half marble shrine**; raw sand/ore ocean plate face; **toothed sand/red-sand plate in desert/mesa**; **dirt collar around village shrine**; **BOP quicksand in a village square**; **stone circle through a village farm**; **sawtooth coastal plate / mixed dirt-stone-sand ocean face**.
- Swamp villages still keep pieces in swamp water; that water **inside the 12-pad** is filled to plate Y. Open swamp **outside** the pads stays water. Ocean/river columns are never filled except 1-block pad notches.

## Likely next levers

- `Village Shore Smooth Radius` if the coast still looks toothed (try 2) or too inset (0).
- `Village Water Bank` if ramps are too short/long.
- `Village Edge Falloff`: new default is 12. Existing `aqtweaks_rtg.cfg` with 48 stays 48 until you set 12.
- Houses that sit *on* the waterline still get a flat core (100% plate under the AABB); only the skirt ramps.
- Existing instance cfg may still have Coast Buffer 32 / Water Retry 32 until changed.

## Out of scope unless asked

- Recarving old chunks
- Moving houses already sitting on hills
- Version bump
- Changing vanilla/RC piece sets beyond the small shrine
- Filling ocean/river beyond 1-block pad notches (`Village Shore Close Ocean`)
- Small ruin as a village piece
- Forcing Waystones `villageChance` so every village has a waystone

## Config key reference (keys not named elsewhere in this file)

Exact `@Config.Name` strings and code defaults, so the doc and the cfg cannot drift apart. The meaning of each group is in the sections above; the note is the first sentence of the in-game comment.

| Key | Default | Section | Note |
| --- | --- | --- | --- |
| Enable Cambion River Walk In | `true` | Surface | If a Bewitchment Cambion house attempts to generate over a river or water, walk it inland and retest outline up to two times before placing as is. |

## Doubled tile entities on the client (fix and diagnostic)

Fresh Roguelike dungeons showed doubled spawner particles even after the light-fix resend became two non-full packets. To tell a client-side duplicate tile entity from a chunk replaced without unloading: run `/aqtiles` while looking at a spawner (or `/aqtiles x y z`); it prints the count in `loadedTileEntityList`, in the tickable list, the chunk-map entry and identity hashes. With `Chunk Resend Trace=true` (`aqtweaks_client.cfg`, category `chunk trace`, default false) the client logs `[aqtweaks chunk trace]` and a stack trace whenever a chunk is loaded over an existing one. Code: `client/ClientChunkTrace`.

**Cause and fix.** The server resends the same chunk as a full-chunk packet many times while it is populated or relit (vanilla `PlayerChunkMapEntry.update` with an all-sections filter). Each full packet makes the 1.12.2 client build a new `Chunk` in `ChunkProviderClient.loadChunk` without unloading the old one, so the old chunk's tile entities stay valid in `World.loadedTileEntityList` and `tickableTileEntities`; a spawner then draws one set of flame particles per resend. `mixin.client.MixinChunkProviderClientOrphanTiles` (early json, client list, HEAD of `loadChunk`) removes the replaced chunk's tile entities from both lists and invalidates them, so `/aqtiles` shows 1 / 1. `Chunk.onUnload` is deliberately not called (it would unload the chunk's entities, which the server does not resend). Key `Fix Orphaned Client Tile Entities` (`aqtweaks_client.cfg`, category `chunk trace`, default true, needs a restart). Reducing the server's repeated full sends is not done.
