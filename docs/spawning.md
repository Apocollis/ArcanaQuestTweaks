# Spawning module (1.10)

Last updated: 2026-11-20. `MixinStructureCache` RETURN on `parseStructureData` is `cancellable = true` (Mixin 0.8 `setReturnValue`); `MixinInControlSpawnRules` in `mixins.aqtweaks.incontrol.json` intercepts In Control's `spawn.json` check/join handlers when `Spawn Rules Decide` is enabled. Cage `MixinMobSpawnerBaseLogic` is in `mixins.aqtweaks.early.json`.

Config: `config/arcanaquesttweaks/aqtweaks_spawning.cfg`. Pack lists: `config/arcanaquest/mob_overworldspawntype.json`, `mob_structurespawns.json`, `mob_spawnparties.json`, `mob_tier.json`, and `mob_spawnrules.cfg` (Tweaks does **not** ship or write these files). Always registered. Vanilla spawner mixins in **required** `mixins.aqtweaks.json`. Compile-hard InControl `1.12-3.10.4` (`after:incontrol`) plus nested McJtyTools `StructureCache`.

## Locked intent

InControl `potentialspawn.json` keeps one biome pool for surface and cave hostiles. Vanilla `WorldEntitySpawner` picks **one** `SpawnListEntry` at `WorldServer.getSpawnListEntryForTypeAt` and does **not** reroll when `spawn.json` denies that pick. Tweaks strips **surface-only** ids from cave picks and **underground-only** ids from surface picks at the **exact pick pos**.

1.12 does not loop `groupcountmin`/`groupcountmax`. After the first ticking spawn of a pack, Tweaks rolls **target ∈ [min, max]** from pack **tier** (`mob_tier.json` + `mob_spawnrules.cfg` `*_group_min`/`*_group_max`), not the vanilla 4–4 row. Per-id cfg overrides still win (e.g. feral goblin 3–5). `spawn.json` stays the safety net. Do **not** scan `potentialspawn.json` for group sizes.

After same-species fill, the first matching **spawn party** in pack JSON may place other species nearby. Cage spawners and TC portal summons never enter this path.

Vanilla hostile cap is `EnumCreatureType.MONSTER` **70**, scaled by loaded chunks (`70 * chunks / 289`). Tweaks uses cfg **Hostile Mob Cap** (default **140**) for that getter inside `findChunksForSpawning` only.

Do **not** put `seesky` / height on `potentialspawn.json`. Do **not** copy layer ids into Tweaks cfg. Do **not** treat ids in **both** JSON arrays as exclusive. Do **not** `@Overwrite` `findChunksForSpawning` or Depths’ `getRandomChunkPosition`. Do **not** hook `performWorldGenSpawning`. Do **not** mixin `World` / `WorldServer` for spawn capture. Do **not** `@Overwrite` `StructureCache.parseStructureData`.

**Out of scope:** dual-pass spawn seeds.

## How parents work

**Vanilla / Forge:** `getSpawnListEntryForTypeAt` → `getPossibleCreatures` → `PotentialSpawns` → `WeightedRandom`. Then 3 packs × 4 XZ tries (`ΔY` = 0). After a spawn, `ForgeEventFactory.getMaxSpawnPackSize` (`getMaxSpawnedInChunk()`, often 1) aborts the chunk. Hostile budget: `getMaxNumberOfCreature()` × eligible chunks / 289.

**Cage spawners:** `MobSpawnerBaseLogic.updateSpawner` decrements delay; at 0 it tries to spawn. `resetTimer()` (200–800) runs only on success or max nearby. A failed `canEntitySpawnSpawner` leaves delay at 0, so the cage retries every tick. Tweaks sets a short fail-recheck delay on that path only (HEAD started-at-zero + RETURN still zero). Decrement 1→0 returns without spawning and must not reset.

**InControl:** **adds** `potentialspawn.json` rows onto the vanilla biome list (creeper 1–2, etc.) and does **not** delete vanilla 4–4. Tweaks then keeps the **last** row per entity class so fill and WeightedRandom use InControl group counts and weights. `spawn.json` deny does not reroll. Mixins player min-distance on the same spawner (`WorldEntitySpawnerMixin`). Tweaks uses `GeneralConfiguration.MIN_PLAYER_*_SPAWN_DISTANCE` for extra members. Per-mob `maxcount` is separate from the global MONSTER cap.

`StructureCache.parseStructureData` reads `MapGenStructureData.getTagCompound()` (already the Features map) and, stock, only stores each start’s origin `ChunkX`/`ChunkZ`. Tweaks RETURN-injects chunk longs for every feature and child `BB` (`[minX,minY,minZ,maxX,maxY,maxZ]`) into a memoized `LongOpenHashSet` (fingerprint = feature count + child counts; rebuild when NBT grows). `isInStructure` is then true across Better Mineshafts (and other multi-chunk structures), so InControl `structure: Mineshaft` rules match the footprint. InControl still fills its own per-chunk Boolean map from that set; Tweaks does not shrink child BBs.

**Pack JSON** `mob_overworldspawntype.json`: `{ "surface": [...], "underground": [...] }`.

| Set | Cave pick | Surface pick |
| --- | --- | --- |
| surface − underground | **remove** | keep |
| underground − surface | keep | **remove** |
| intersection | keep | keep |
| in neither | keep | keep |

**Pack JSON** `mob_structurespawns.json`: `{ "Mineshaft": [ "minecraft:witch", … ] }` (structure **name** → entity ids). Missing file → cave exemption off. Names must match InControl / `MapGenStructureData` (vanilla `Mineshaft`, not a YUNG registry id). Cave picks still strip other surface-only ids.

**Pack JSON** `mob_spawnparties.json`: `{ "parties": [ { "id", "leaders", "chance", "when", "companions" } ] }`. Missing file → mixed groups off. Omit `when` (or omit a key) → that check is ignored (any dim / biome / time / layer / height). `time`: `night` / `day` / `both` (omit = both). First matching party only. Companions via `EntityList.createEntityByIDFromName`.

Keys are the `@SerializedName` values on `SpawnParties`:

| Key | Type | Default | Meaning |
| --- | --- | --- | --- |
| `parties` | list | — | Absent array → mixed groups off |
| `parties[].id` | string | `unnamed` | Log label only |
| `parties[].leaders` | list of entity ids | — | Ids whose first ticking spawn triggers the party. Empty → party dropped at load |
| `parties[].chance` | double 0.0–1.0 | 1.0 | Rolled after `when` matches. A failed roll stops the search — no later party runs. Outside 0..1 → party dropped |
| `parties[].when` | object | omitted = always | Rows below |
| `parties[].companions` | list | — | Empty (or all entries invalid) → party dropped at load |
| `when.dimension` | list of ints | any | Dimension id must be in the list |
| `when.layer` | `any` / `surface` / `cave` | `any` | `SpawnLayerFilter.isCavePick` at the leader pos. Unknown string → party dropped |
| `when.time` | `both` / `day` / `night` | `both` | `world.isDaytime()`. Unknown string → party dropped |
| `when.biomes` | list of biome registry ids | any | Leader-pos biome must be in the list |
| `when.minheight` | int | none | Leader `y <` this → no match |
| `when.maxheight` | int | none | Leader `y >` this → no match |
| `companions[].mob` | entity id | — | Must resolve to an `EntityLiving` class; unknown or non-living logged once and skipped |
| `companions[].min` | int | 0 | Negative clamps to 0 |
| `companions[].max` | int | 0 | Negative, or `max < min`, skips that companion. Both keys omitted = 0–0, so nothing spawns |

## How Tweaks hooks in

**Layer filter:** `SpawnTypeLists.load` and `SpawnStructureLists.load` in preInit. `SpawnLayerFilter` on `PotentialSpawns` **LOWEST**, registered in **postInit** (after InControl): strip exclusive layer ids, then **one entry per entity class** (last wins; skip the rewrite when the list has no duplicate classes). Cave pick: `Y < Cave Max Y` **and** sky light ≤ Max Cave Sky Light. If InControl is loaded, a cave strip of a **surface-only** id is skipped when `StructureCache` says the pick is in a structure that lists that id. Structure-name hits are cached per world+chunk (bounded, cleared on unload and spawn-list reload). `SpawnLayerFilter` does not import `StructureCache`; `SpawnStructureExemption` is wired from `postInit`.

**Structure cache:** optional `mixins.aqtweaks.incontrol.json` `MixinStructureCache` on `parseStructureData` RETURN (`cancellable = true` — Mixin 0.8 `setReturnValue` cancels). Helper `StructureCacheHooks.expandedChunks` unions origin + every feature/child `BB` into a cached `LongOpenHashSet` and the mixin `setReturnValue`s it. Do not `@Overwrite` parse. Do not late-mixin `World` / `WorldServer`.

**Pack fill:** `MixinWorldEntitySpawner` only. ThreadLocal entry via Redirect of `getSpawnListEntryForTypeAt` while `findChunksForSpawning` runs. Redirect `spawnEntity`: after success, `SpawnPackFiller` extras then `SpawnParties`. `SpawnPackFiller.placeNearby` scans `dy = -yRange..yRange` inside each of `Max Extra Attempts` (24) to locate valid ground. Redirect `getMaxSpawnPackSize` → **1** when fill applies. Recursion guard while filling (`filling` also blocks companion parties from stacking).

**Hostile cap:** Redirect `EnumCreatureType.getMaxNumberOfCreature()` in the same mixin. MONSTER → cfg (default 200). Other types stay vanilla 10 / 15 / 5. Do **not** call `getMaxNumberOfCreature()` from that redirect (recursion). Cage spawners and TC portals unused.

**Cage delay:** `MixinMobSpawnerBaseLogic` on `updateSpawner` in **`mixins.aqtweaks.early.json`** (jar `MixinConfigs`), not the late Tweaks json — late prepare hits `MobSpawnerBaseLogic` after it is already loaded and crashes boot. HEAD records whether delay started at 0; RETURN on the **server** sets `spawnDelay` to **Cage Fail Recheck Delay** (default 20) if it is still 0 (failed attempt). Does not call `resetTimer()` on fail. Does not reset after vanilla decrements 1→0 without spawning. Success / max nearby stay vanilla 200–800. Master off → delay can stick at 0. Does not make cultists/blazes spawn, and does not run pack fill/parties.

Range: cfg override `modid:path=min-max`, else pack **tier** for that entity id (common 2–4, uncommon 1–2, rare/elite 1, …), else the picked entry. Clamp to Group Size Cap. `1..1` skips filler (still pack-size 1). Mixed groups still run if fill is skipped.

Ids missing from `mob_tier.json` keep the picked entry (vanilla 4–4 possible).

## Potential spawn table (`spawning/PotentialSpawnTable`, `spawning/table/`)

Replaces In Control's `potentialspawn.json` rule loop with the same rows built in memory from the pack files, so the pack scripts' classification files are the single source. **On by default** (`Use Potential Spawn Table`, the shipped value); In Control stays loaded and is the fallback when it is off.

**What is built.** `SpawnTableBuilder` reproduces `regenerate_potentialspawn.py` exactly when `mob_heighttiers.json` is absent (a unit test builds the pack's files and requires equality with the script's 159-rule output): one Overworld row per mob (sorted by id) with its sorted biome list from `mob_biometypes.json` + `biome_mappings.json`, minus `disabled_mobs.json`, `mob_extraspawns.json`, nether/end/dark mobs (dark exceptions beholder, shade, darkling kept); weight, group min/max and per-player limit from `mob_tier.json` + `mob_spawnrules.cfg` (unlisted mobs are common; underground-only mobs get weight +10); `mob_types.json` `watercreature` mobs become `WATER_CREATURE` rows that need `minecraft:water` under the spawn position; Nether (-1), End (1), Beneath (10) and dimension-wide Overworld rows; `mob_structurespawns.json` rows (dimension 0 + structure); the `mob_depthsspawns.json` pool (`maxheight`, default -30); and the row that removes vanilla mobs from dimension 10. Files are read from `config/<Potential Spawn Table Directory>/` (`ArcanaQuest` is tried when `arcanaquest` is missing) with the script's lenient JSON (comments, trailing commas). Required: `disabled_mobs`, `mob_tier`, `mob_biometypes`, `mob_extraspawns`, `biome_mappings`, `mob_types`, `mob_overworldspawntype`. Optional: `mob_spawnrules.cfg` (script defaults), `mob_structurespawns`, `mob_depthsspawns`, `biome_dimensions.json`, `mob_heighttiers.json`. Unreadable files: the table is not built and In Control's rules run.

**`any` ignores `mob_extraspawns.json`.** The exclusion applies to the per-biome categories only; a mob in the `any` list of `mob_biometypes.json` gets an Overworld row whatever `mob_extraspawns.json` says (the script does the same). Keep spawner-only or party-only mobs out of `any`.

**Height tiers (`mob_heighttiers.json`, optional).** Splits listed mobs' Overworld spawns into vertical tiers (`t0`..`t4` keys, or any band names). Each band sets optional `minheight`, `maxheight`, `include_surface` (sky-visible positions pass `minheight` regardless of Y for the surface band), `override_biome` (`true` offers the mob in every Overworld biome, ignoring `mob_biometypes.json`), and tier `weightbonus`. `mobs` holds entity id strings or objects `{ "mob", "weight", "weightbonus", "groupcountmin", "groupcountmax", "maxcount" }` (`weight` overrides tier weight; `weightbonus` adds to tier + underground-only + band bonus; null fields fall back to `mob_tier.json`). Any mob in `mob_heighttiers.json` gets one Overworld row per tier it appears in instead of its normal Overworld or `mob_depthsspawns.json` rows (bypassing `mob_extraspawns.json` exclusion too), while keeping its Nether/End/Beneath rows and leaving unlisted mobs on their existing `mob_overworldspawntype.json` / `mob_depthsspawns.json` / `mob_biometypes.json` rules.

**Dimensions.** A biome category is in the Overworld unless `biome_dimensions.json` (same folder, optional) names its dimensions: `{ "atum": 17, "atum_oasis": [17] }` (a number or a list). A mob under a category gets that category's biomes in that dimension, so to put a mob in a dimension, list it under the category assigned to it; a mob under categories in two dimensions gets one row per dimension (sorted by mob, then dimension). A narrow category (one biome, one dimension) restricts a mob to that biome. Weight, group size and cap still come from the mob's tier. `nether`, `end`, `dark` and `any` keep their fixed dimensions (-1, 1, 10, 0). With no file, or no entry for a category, output is identical to the script's.

**Query.** `PotentialSpawnIndex.handle` (the `ForgeEventHandlers.onPotentialSpawns` HEAD hook) calls `PotentialSpawnTable.apply` first. One hash lookup on (dimension, biome registry id, creature type) returns the rows that can apply; then, in In Control's own order of checks, `maxheight` (`pos.getY() <= max`), `minheight` (`pos.getY() >= min`, unless `includeSurface && world.canBlockSeeSky(pos)`), water (`getBlockState(pos.down())` is `minecraft:water`), `StructureCache.isInStructure`, and In Control's per-player count (`RuleCache.getCount(world, class) < limit * getValidPlayers(world)`, the same numbers `maxcount ... perplayer` uses). All rows are checked before any entry is added, so a failure leaves the list untouched and In Control's rules handle the query. Entity classes are resolved on the first query (after the registry is complete) with `PotentialSpawnRule.fixEntityId`; a mob that cannot be found leaves its row out, as In Control does. When the table applies, `config/incontrol/potentialspawn.json` is **ignored live** unless `Potential Spawn Table Keeps In Control Rules` is on (hand-written rules; keep the generated rules out of the file or every mob is added twice). `/aqspawntable verify` diffs the table against `potentialspawn.json`, so intentional `mob_heighttiers.json` deltas will appear there.

**Commands** (`/aqspawntable`, permission 2): `(none)` = state; `reload` = reload potential-spawn table and rule files; `verify` = compare the potential-spawn table against `config/incontrol/potentialspawn.json` across every dimension/biome/creature type (`config/arcanaquesttweaks/potentialspawn_verify.txt`); `dump` = write `config/arcanaquesttweaks/potentialspawn_from_table.json`; `check` = validate `spawn_conditions.json`, `spawn_modifiers.json`, and `spawn_gear.json`; `convert` = convert `config/incontrol/spawn.json` into `config/arcanaquesttweaks/converted/` with `convert_report.txt`; `shadow [reset]` = inspect or reset `spawn_shadow.txt` condition/modifier/gear diffs; `trace on|off|all|mobs <ids>|now|file` = toggle live spawn tracing, change watched mob IDs, flush a summary immediately, or print `spawn_trace.log` stats.

## Spawn rules, shadow comparison & Stage 6 takeover (`spawning/rules/`)

Tweaks replaces In Control's `spawn.json` with three rule files under the pack directory (`spawn_conditions.json`, `spawn_modifiers.json`, `spawn_gear.json`; see [spawn-tables-format.md](spawn-tables-format.md) and [spawning-rollout.md](spawning-rollout.md)):

- **Shadow mode (`Shadow Spawn Conditions`):** `ConditionShadow` + `RuleShadow` run after In Control's handlers to compare what `ConditionTable`, `ModifierTable`, and `GearTable` would decide against In Control's real outcomes (snapshotting mob stats, potions, and gear before In Control joins, paused automatically while `Spawn Rules Decide` is on).
- **Stage 6 takeover (`Spawn Rules Decide`):** when enabled and all three rule files load cleanly, `SpawnRuleDecider` + `SpawnRuleApplier` take over conditions, stats/potions/angry modifiers, and gear loadouts in one switch (stamping `"aqtweaks:spawnrules"` once and skipping `"incontrol:onjoinaction"`). The join allow/deny decision (`SpawnRuleDecider.decideJoin`) runs from `MixinInControlSpawnRules` at the start of In Control's `onEntityJoinWorldLast` (HIGHEST), before that handler calls `RuleCache.registerSpawn`; In Control's own rules run later (LOWEST) but its cache counts a mob once registered, so a `maxcount` such as the dragons' 1 saw the joining mob itself and always failed (2026-11-28 trace: no other entity loaded, class count 1). A denied join cancels before it is counted. The `joinDecide` event handler (`HIGH`) is only a fallback and skips an event already decided; stats, potions and gear (`join`) stay at `LOWEST`. For a watched mob the spawn trace writes a `decide` line at that moment: the decision, the entities of that class really in the world, whether the joining mob is already in the entity list, In Control's class count, and for each row naming the mob the first condition it fails (`maxcount` shows the count and limit it saw). The later `join` line says whether the rules decider or something else cancelled the join; its `table` part is a re-run after the join, not the decision. `MixinInControlSpawnRules` (`mixins.aqtweaks.incontrol.json`) skips In Control's `spawn.json` check/join handlers; potential spawns, `loot.json`, experience, and summon-aid rules stay untouched.
- **Lycanites stat preservation (`LycanitesAttributeHooks`, `MixinBaseCreatureEntity`):** Lycanites `BaseCreatureEntity` calls `applyDynamicAttributes()` inside `onFirstSpawn()` (tick 1) and on level/variant changes or chunk reload (`func_70037_a` -> `refreshAttributes()`), resetting attributes to unbuffed `creatureStats` and healing to `getMaxHealth()`. `SpawnRuleApplier` persists applied `[multiply, add]` pairs in `"aqtweaks:statmods"` on `mob.getEntityData()`, and `MixinBaseCreatureEntity` (`mixins.aqtweaks.lycanitesmobs.json`, `@At("RETURN")` on `applyDynamicAttributes`) re-applies `base * m + a` without filling health (`refreshAttributes` heals afterwards, and `applyDynamicAttributes` always starts from absolute values so buffs never stack).
- **Spawn trace (`SpawnTrace`, `SpawnTraceHandler`):** writes detailed per-event decisions, shadow diffs, and 60s tallies to `config/arcanaquesttweaks/spawn_trace.log` (rolls at 8 MB to `spawn_trace.old.log`), and auto-escalates up to 50 mismatching mob IDs to full line-by-line tracing.

## Live config (`aqtweaks_spawning.cfg`)

| Knob | Default | Live? |
| --- | --- | --- |
| Enable Spawning Module | true | yes |
| Index In Control Potential Spawn Rules | true | yes |
| Shadow Spawn Conditions | false | yes (rows reload with `/aqspawntable reload`) |
| Spawn Rules Decide | `true` | yes (requires all three rule files valid) |
| Spawn Trace | `false` | yes (or `/aqspawntable trace on` until restart) |
| Spawn Trace All Mobs | `false` | yes |
| Spawn Trace Mobs | `(default: minecraft:squid, minecraft:vindication_illager, grimoireofgaia:goblin_feral, thaumcraft:cultistknight, thaumcraft:cultistcleric, crimsonrevelations:cultist_archer)` | yes |
| Spawn Trace Summary Seconds | `60` | yes (`0` disables summaries) |
| Use Potential Spawn Table | true | yes (rows reload on Tweaks cfg change or `/aqspawntable reload`) |
| Potential Spawn Table Directory | `arcanaquest` | reload |
| Potential Spawn Table Keeps In Control Rules | false | yes |
| Filter Potential Spawns | true | yes |
| Spawn Type File | `arcanaquest/mob_overworldspawntype.json` | reload on Tweaks cfg change |
| Spawn Structure File | `arcanaquest/mob_structurespawns.json` | reload on Tweaks cfg change |
| Cave Max Y | 60 | yes |
| Max Cave Sky Light | 0 | yes |
| Layer Filter Dimensions | `0` | yes (dimension ids where the cave/surface filter and the mixed-group layer skip run; add an id to opt a dimension in; `LayerFilterDimensions` parses the list, no Minecraft types) |
| Monster Only | true | yes |
| Fill Pack Size | true | yes (pack size and mixed groups apply in every dimension; only monsters when `Monster Only`) |
| Max Extra Attempts | 24 | yes |
| Pack Radius | 8 | yes |
| Y Range | 8 | yes |
| Group Size Cap | 8 | yes |
| Group Size Overrides | `grimoireofgaia:goblin_feral=3-5` | yes |
| Spawn Tier File | `arcanaquest/mob_tier.json` | reload on Tweaks cfg change |
| Spawn Rules File | `arcanaquest/mob_spawnrules.cfg` | reload on Tweaks cfg change |
| Enable Mixed Groups | true | yes |
| Spawn Parties File | `arcanaquest/mob_spawnparties.json` | reload on Tweaks cfg change |
| Hostile Mob Cap | 140 | yes |
| Cage Fail Recheck Delay | 20 | yes |
| Dry World Spawn Radius | 64 | yes (0 = off; moves a wet vanilla player spawn to the nearest dry ground, see [server.md](server.md#dry-world-spawn)) |

JSON layer / parties / structure files: edit needs **restart** (or a Tweaks cfg save to trigger reload). Override map rebuilds on Tweaks cfg change. Master off → vanilla 70 cap, no filter, no fill, no parties, no cage fail delay.

## Files

| Piece | Role |
| --- | --- |
| `spawning/SpawnTypeLists.java` | Pack JSON exclusive sets |
| `spawning/SpawnStructureLists.java` | Pack JSON structure → ids (no `StructureCache` import) |
| `spawning/SpawnStructureExemption.java` | `StructureCache.isInStructure` (InControl present) |
| `spawning/SpawnStructureHitCache.java` | Bounded world+chunk hit sets; no InControl import |
| `spawning/StructureCacheHooks.java` | Feature/child `BB` → memoized `LongOpenHashSet` |
| `spawning/SpawnLayerFilter.java` | `PotentialSpawns` LOWEST; layer strip; last-per-class (drop vanilla 4–4); structure cave keep |
| `spawning/SpawnGroupCounts.java` | Pack tier id → group min/max |
| `spawning/SpawnGroupSizes.java` | Overrides + tier range + roll target + findChunks cap |
| `spawning/SpawnPackContext.java` | ThreadLocal pack entry |
| `spawning/SpawnPackFiller.java` | Extra placements (`dy = -yRange..yRange`); InControl min-distance |
| `spawning/SpawnParties.java` | Mixed groups from pack JSON |
| `spawning/CageSpawnerHooks.java` | Cage fail-path delay (HEAD/RETURN) |
| `spawning/PotentialSpawnTable.java` | Table lookup + position tests at `PotentialSpawns`; class resolution; reload |
| `spawning/CommandAqSpawnTable.java` | `/aqspawntable` subcommands (`reload`, `verify`, `dump`, `check`, `convert`, `shadow`, `trace`) |
| `spawning/ConditionShadow.java`, `spawning/RuleShadow.java`, `spawning/LiveQuery.java` | Compare `spawn_conditions.json`, `spawn_modifiers.json`, and `spawn_gear.json` against In Control (snapshots pre-join stats/potions/gear) |
| `spawning/SpawnRuleDecider.java`, `spawning/SpawnRuleApplier.java`, `spawning/SpawnRuleTables.java`, `spawning/LycanitesAttributeHooks.java` | Stage 6 rule evaluator and applier (`"aqtweaks:spawnrules"` tag, skips `"incontrol:onjoinaction"`); persists `"aqtweaks:statmods"` for Lycanites re-application |
| `mixin/lycanitesmobs/MixinBaseCreatureEntity.java` | RETURN inject on `applyDynamicAttributes()` (`mixins.aqtweaks.lycanitesmobs.json`) to re-apply `"aqtweaks:statmods"` |
| `spawning/SpawnTrace.java`, `spawning/SpawnTraceHandler.java` | Live `spawn_trace.log` writer (8 MB rollover), 60s summaries, auto-escalation |
| `spawning/rules/*` | Plain Java: `RuleScanner`, `RuleSchema`, `RuleFileLoader`, `RuleFiles`, `SpawnJsonConverter`, `ConditionTable`/`ConditionRow`, `ModifierTable`/`ModifierPlan`, `GearTable`, `SpawnQuery`, `Decision` ([spawn-tables-format.md](spawn-tables-format.md)) |
| `spawning/table/*` | Plain Java (no Minecraft types): `SpawnTableSources`, `SpawnTableBuilder`, `SpawnRuleSpec`, `PotentialSpawnVerifier`, `LenientJson`; unit-tested in `src/test` |
| `mixin/MixinWorldEntitySpawner.java` | Capture entry, fill pack, pack-size 1, hostile cap. Do **not** mixin `WorldServer`. |
| `mixin/incontrol/MixinStructureCache.java`, `MixinStructureCacheHome.java` | RETURN inject (`cancellable = true`): memoized BB expand & player home queries (`mixins.aqtweaks.incontrol.json`) |
| `mixin/incontrol/MixinInControlSpawnRules.java` | Skips In Control `spawn.json` check/join handlers when `Spawn Rules Decide` is enabled (`mixins.aqtweaks.incontrol.json`) |
| `mixin/MixinMobSpawnerBaseLogic.java` | Cage `updateSpawner` fail delay. Remap true. `mixins.aqtweaks.early.json` |
| `spawning/IndexedSpawnRule.java`, `mixin/incontrol/MixinPotentialSpawnRuleIndex.java` | Mixed into In Control's `PotentialSpawnRule`: remembers each rule's dimension, biomes and creature type so `PotentialSpawnIndex` can skip rules that cannot match (null = unrestricted or unreadable, kept) |
| `mixin/incontrol/MixinInControlPotentialSpawns.java` | Runs In Control's potential-spawn rules through `PotentialSpawnIndex` instead of all of them |
| `spawning/rules/{CountSpec,RawRule,RuleKind,RuleProblem,RuleRow}.java` | Rule-file value types for the loader and validator ([spawn-tables-format.md](spawn-tables-format.md)): a count spec, one raw `{ ... }` block, the three file kinds, a located mistake, one validated rule |
| `ArcanaQuestTweaksConfig.SpawningModuleConfig` | `aqtweaks_spawning.cfg` |

## Do not regress

- Intersection ids on **both** layers. Unknown ids not stripped. Duplicate vanilla+InControl rows: last (InControl) kept. Lists with no duplicate classes are not rewritten. Surface-only ids stay stripped in ordinary caves; listed structure ids remain on cave picks only inside those structures. Structure-hit cache is chunk-based (same as InControl); reload/unload must drop it.
- Forest Y≥60 under leaves stays surface pool.
- Nether/End / non-MONSTER unchanged when those flags are on (layer filter / pack fill). Hostile **cap** still applies in every dim for MONSTER.
- Rare `1..1` stays singles. Feral goblin default override 3–5 until the cfg line is removed.
- Cage spawner / TC lesser portal: no pack fill, no party, unchanged cap formula (they do not use `findChunksForSpawning`). Failed cage attempts wait **Cage Fail Recheck Delay** (default 20), not 0 and not vanilla 200–800. Success still 200–800.
- Depths `getRandomChunkPosition` mixin untouched. InControl player-distance mixin still applies to vanilla tries.
- Structure `BB` expand still includes every feature and child box (dungeon rooms, village houses, mineshaft tunnels). Memoize is in-memory only, not written to Village.dat / Mineshaft.dat. `MixinStructureCache` `setReturnValue` must stay `cancellable = true` (Mixin 0.8; otherwise world-tick `CancellationException`).
- Java 21 `--release`. Stamina packets stay 0–2.

## Verify

Boot: `Loaded spawn types from …`; `Loaded structure spawns from …` when that JSON is present; `Loaded N spawn parties from …`; `Loaded pack spawn group sizes for N mobs.` when pack files present. No mixin fail on `MixinWorldEntitySpawner` / `findChunksForSpawning`, `MixinMobSpawnerBaseLogic` / `updateSpawner`, or `MixinStructureCache` / `parseStructureData`. First world ticks must not throw `parseStructureData is not cancellable`. Closed cave: dwarf/cave_spider/krake yes, Dryad/witch/Wildkin no. Better Mineshaft **non-origin** chunk: witch/vindicator/pillager can appear; ordinary closed cave away from the shaft still has no witch/illager. Night plains: creeper packs 1–2 (not 4); enderman 1; zombie/skeleton/spider 2–4 mixed not always 4. `goblin_feral` 3–5 when the first lands. Fill Pack Size off: old singles. Master off or JSON missing: no layer strip (last-per-class still runs if the module is on). Missing parties JSON: mixed groups off, no crash. Missing structure JSON: no cave exemption, no crash; BB cache mixin still runs. Natural Overworld `thaumcraft:cultistcleric`: 2–3 knights + 2–3 CR archers (CheckSpawn / crimsoncult stage can still deny). Portal / cage cleric: no party. Failed cultist/blaze cage: Delay ≈ 20 (cfg), not 0, not 200–800. Legal zombie cage still attempts after delay 1→0; success still 200–800. Hostile cap 200 lets natural MONSTER count exceed the old 70-scaled ceiling; cfg 70 restores vanilla. Animals/water/ambient caps unchanged.
