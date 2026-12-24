# Verification

Last updated: 2026-12-24.

Manual release / smoke checklist. **No automated tests.** Harness: CurseForge **Arcana Quest DEVBOX**, remapped `ArcanaQuestTweaks-1.12.jar` in `mods/`. Algorithms and full checklists stay in module docs; this is the pack-level pass/fail.

Worldgen applies to **new chunks only**.

## Build artifact

- [ ] `.\gradlew.bat build` or `.\build_gradle.ps1` succeeds (`verifyReleaseJar`: class major 65, `VillagePlate.class`, mixin json + `mixins.aqtweaks.refmap.json`).
- [ ] Instance `mods/` has `ArcanaQuestTweaks-1.12.jar`, **not** `-dev`.
- [ ] Only one Tweaks jar (the deploy script deletes other `ArcanaQuestTweaks-*.jar`).

## Boot

- [ ] Client starts the full pack; Charm is present (`required-after:charm`). No mixin apply crash from `mixins.aqtweaks.json`, `mixins.aqtweaks.early.json`, or `mixins.aqtweaks.charm.json`. Log must not say `MixinWorldRiftLight` / `World was loaded too early`, `MixinMinecraftMouseGrab` / `Minecraft was loaded too early`, `MixinMobSpawnerBaseLogic` / `MobSpawnerBaseLogic was loaded too early`, `MixinTileEntityLockableLoot` / `TileEntityLockableLoot was loaded too early`, `MixinItemStackQualityDurability` / `MixinItemStackDurability` / `ItemStack was loaded too early`, `MixinBlockCropsSeed` / `BlockCrops was loaded too early`, `MixinASMHooksVillagePaste` / `ASMHooks was loaded too early`, `MixinWorldGenLakes` / `field_150589_a was not located` / `WorldGenLakes in invalid classes`, `empty category` / `StatsKeeperModuleConfig` / `BetterMineshaftsModuleConfig`, BM `setBoundingBox` / `func_75072_c` was not located, `MixinRPOTeleporter` / `field_85192_a was not located` in `RPOTeleporter`, `parseStructureData is not cancellable`, `StackOverflowError` / `ItemTechnomancerScribingTools` / `QualityDurability.afterSetDamage` during recipe init, or world-tick `StackOverflowError` / `QualityStamp.stampInventory` / `fillWithLoot`. Optional `mixins.aqtweaks.gaia.json` must not log `InvalidInjectionException` (vanilla INVOKEs must be MCP + `remap = true`; a miss boots anyway because `required: false`).
- [ ] Mixin log does **not** say Tweaks mixins require class version 69 (Java 21 class files).
- [ ] Known harmless log lines (do not chase): refmap warnings for `mixins.aqtweaks.solcarrot` and `mixins.aqtweaks.reskillable` (their `remap = false` targets have no refmap entry), and Reskillable `Unlockable 'aqtweaks:...' not found` errors while it parses requirements at load (the unlockables register later).
- [ ] `python scripts/config_audit.py` prints `OK 0 hard findings`; review its code-vs-DEVBOX and docs-vs-DEVBOX lists (only the quality rune id aliases are expected).
- [ ] `python scripts/check_mixin_targets.py` exits 0 (every mixin `method=` is declared on its target class). Optional-parent mixin jsons set `injectors.defaultRequire = 1`, so an injector that matches nothing now skips that mixin with a log error instead of silently doing nothing. Check `cleanmix.log` for any `aqtweaks` injection failure.
- [ ] No `[AQ-REFLECT]` lines (the class is gone). `cleanmix.log` shows APPLY audits for the `Accessor*` / `InvokerStructureStart` interfaces in `mixins.aqtweaks.vanilla.json` (a required json: a bad accessor target would fail boot).
- [ ] Wait through full JEI / ThaumicJEI / **TC6 Aspects 4 JEI** load. Title screen stays up. No `hs_err_pid*.log`.
- [ ] `python scripts/server_verify.py` (after a build) prints `OK 0 server-loaded classes need a client class`. It runs ASM's verifier over the compiled classes with the client classes removed, as a dedicated server would load them: a common class (every packet handler counts, Forge instantiates them on both sides) that passes a client object where its parent type is expected, for example `mc.world` as a `World`, fails to load there with `NoClassDefFoundError` even if that code never runs. Keep such code in a `client` package class and pass it plain values.
- [ ] Dedicated server: **not routinely tested** in this repo. If you ship a server, start one with the same mods and confirm it reaches “Done”.

### Optional-mod absences (safe)

These json files are `required: false`. Removing the parent should skip that json, not crash Tweaks:

| Remove | Expect |
| --- | --- |
| Grapple | No motor mixin; grapple stamina no-ops if not loaded |
| Dynamic Sword Skills | No skill feather gate |
| Toughness Bar | No HUD mixin; feathers still on the right; tooltip compat still runs |
| Astral Sorcery | No shrine mixins; no village `AQTSmallShrine` |
| Bewitchment | No Cambion/circle mixins; no ritual wrap (handler not registered) |
| Mystical World | No hut skip/settle |
| Dungeon Additions | No `mixins.aqtweaks.da.json`; DA structures generate as stock |
| Biomes O' Plenty | No BOP lake village skip mixin; vanilla water-lake skip still runs; hot spring comfort no-ops |
| Grimoire of Gaia | No Gaia mixins; pierce and MAGIC bolts/bombs stay parent vanilla |
| Reskillable | No per-level bonuses; stamina perk lookups no-op |
| Effortless Building | No Building place-reach / max-blocks mixin |
| Thaumcraft | No focus mixins; frost stays `thrown` / not Magic; warp handler not registered |
| Animania | No `MixinAddonHandler`; stock world-load advancement reload + Farm/Extra inject |
| Somnia Refreshed | No `MixinSomniaUtil`; stock Somnia light check behavior |
| InControl | No `MixinStructureCache`; stock origin-chunk `isInStructure` (Tweaks still loads) |
| YUNG’s Better Mineshafts | No locate/stub mixins; stock BM Y=64 `/locate Mineshaft` |
| Stats Keeper | No `LifeElixirCapHandler`; stock SK Finish refuse + vanilla consume |
| RandomPortals | No `MixinRPOTeleporter`; stock RP generate (leaves/Y≥70 fallback). Handler also off if TF missing |
| Twilight Forest | No `TfPortalLandingHandler` unless RP is also present. No `CarminiteReactorRitualHandler` unless Thaumcraft, Game Stages, Betweenlands, and ContentTweaker are also present |
| The Aether | No `AetherPortalLandingHandler` unless RP is also present |
| Quark | Helper not called; +Y stock Quark unchanged; Deepslate columns/spikes still generate |
| Chisel | No Chisel mixins; stock GUI / in-world carving |
| Recipe Stages | No `setRecipeStage` capture; Chisel gate has no CT index (fallback map also missing) |
| Game Stages | `lockedStage` no-ops; Chisel mixins still apply if Chisel is present |
| Quality Tools | No `mixins.aqtweaks.qualitytools.json`; vanilla loot/durability mixins still apply (pack ships QT); no rune recipes |
| Simple Tomb | No `mixins.aqtweaks.simpletomb.json`; stock tomb placement and vanilla giveInventory restore |
| Lycanites Mobs | No `mixins.aqtweaks.lycanitesmobs.json`; spawn-rule buffs do not apply to absent mod |
| Chunk Steward | `StewardPacing.isPresent()` false (or `LinkageError` caught on stale jar); `DeferredRelight` and `SomniaOptimizationHandler` run with stock fixed budgets |

### Do not treat as optional

Missing **RTG, Depths Update, Better Caves, CoFH World, Recurrent Complex, or IvToolkit** with the current required mixin json can **fail mixin apply** at boot. This pack always ships them (`mixins.aqtweaks.depthsupdate.json` is `required: false` with `defaultRequire: 1`, while the core Depths mixins remain in required `mixins.aqtweaks.json`). Elenai Extended and **Charm** are `@Mod` **required-after**. InControl is `@Mod` **after** and compile-hard for pack fill.

## Config

- [ ] After a Java default change, instance cfg still has the **old** value until edited (e.g. RTG Coast Buffer 32 vs 16).
- [ ] Change a live cfg in-game: stamina DSS costs refresh (`DssSkillCosts.invalidate`). Comfort JSON needs a restart (loaded in preInit). Settings vs blocks are separate files; the old combined `aqtweaks_comfort.json` is ignored.

## Worldgen (new chunks)

Seam, village world push/pop and Mineshaft locate were dead code until the 2026-10-04 target fixes; verify them on a **fresh world**.

`Village Flatten Debug` is **off** by default. Turn it on only while diagnosing; it appends every line to instance `logs/villagepatch.log` (not `latest.log`) and stalls chunk gen.

| Check | Expect | Doc |
| --- | --- | --- |
| Village generation end to end (new chunks, `/aqvillage`, coast and inland) | Same layout as before Reflect removal. With village debug on: `stamp village plate` and `seal chunk=...` lines appear, no `NullPointerException`/`ClassCastException` from `StructureAccess`. Reload the world: village Starts keep their padded boxes (the save call now works). With village debug or perf timers on, one `village layout well=` line per new village (`logs/villagepatch.log`, and `[AQ-PERF]` `village.layoutAudit` when timers are on) | [rtg.md](rtg.md) |
| New Atum pyramid | Apron sits on the dune average. The door is about 3 blocks above it (`Pyramid Door Lift`), with the stairs on the sand and the maze below the apron. Hermite slope, no sand wall into the face. The entrance walk is 6 wide and slopes from the door to the sand. Pyramids already pasted keep the ground-level door. Master switch off restores Atum's sink | [client.md](client.md) |
| Atum sandstorm (`/atumweather sandstorm`, outdoors, then in a doorway) | Looking upwind, sand fills about 50 blocks toward the gale. Storm mix is about 85% small flecks. Dust spawns only under open sky, then blows through an open doorway and stops on a wall. Under a roof the fog opens back to the clear range. Eye protection (`Eye Protection Gear Whitelist` on armor HEAD or Baubles HEAD) prevents stinging grit blindness (no air bar drain / choking; any old `AQTweaks_AtumAirDebt` tag is cleaned up); missing chest, legs, or boots takes half a heart about every 4 seconds; heavy armor, Wind Resistant gear, grounded Anchoring boots, and sneaking reduce push additively up to 100%; full resistant/Atum armor or shelter stops scour | [client.md](client.md) |
| `/atumweather sandstorm` (then `... 45`, `... 60 skipWarning`, `clear` mid-warning, `status`) | The reply confirms the warning lead; clear weather holds for `Storm Warning Seconds` while the warning dust ramps up, then the storm starts seamlessly; `45` gives a 30 s warning then a 45 s storm (not overwritten by the looming duration); `skipWarning` starts at once; `clear` stops a warning on the client immediately; `status` shows phase, strength and seconds | [client.md](client.md) |
| Atum sand accumulation (`/atumweather sandstorm 120 skipWarning`, stand in the open) | Smooth `atum:sand_layer` builds up across the loaded area to 6 layers (more with `Max Sand Layers` raised), any two neighbouring columns within 2 layers, thinner in the lee of walls and pyramids, none in oasis biomes, on cracked limestone, in roofed rooms or on shrubs, torches and crops; nothing erodes afterwards; with `Enable Sand Accumulation` false Atum's own three layer sand returns | client |
| Walk and fly into fresh terrain at 20 TPS with Chunk Steward generating | Chunks appear continuously ahead of the player. No empty band that fills in together after movement stops. Chunk Steward `dbg near` shows few loaded-unpopulated chunks near the player | [somnia.md](somnia.md) |
| Mineshaft Start / locate / entrance stub | Unchanged; no accessor errors | [bettermineshafts.md](bettermineshafts.md) |
| Thaumcraft dimension warp, sleep cleanse, exposure warp | Same awards, sound and chat; the 2-second delayed award still lands | [thaumcraft.md](thaumcraft.md) |
| Boat in water with Simple Difficulty | Temperature sample lifts as before (`MixinWorldUtil` now direct) | [temperature.md](temperature.md) |
| Sleep 6+ in-game hours with Somnia (alone, then with others), wake before morning, and leave the bed early after 6h | Sticky warp drops by `Normal Warp Reduction` each time; a sleep under 6h clears nothing; chat line shows when something cleared | [thaumcraft.md](thaumcraft.md) |
| Sleep 8 hours with temp warp and a Homestead band I / II / III bed | About 2 / 3 / 6 temp warp cleared over 8 h in Case B (none double counted in Case A where player ticks run); no Homestead means none from this credit | [comfort.md](comfort.md) |
| Boot log, bibliocraft | No `Parsing error loading recipe bibliocraft:tapemeasure`; `Skipping recipe JSON with known-missing item bibliocraft:tape` appears once | [recipes.md](recipes.md) |
| New RTG plains or hillside mineshaft | A 3×3 stone-brick collar about five blocks deep with a center hole, and a ladder down to the tunnel; no one-block plank lip on a slope; no shaft under water | [bettermineshafts.md](bettermineshafts.md) |
| Fell a tree with Tree Chopper at gathering 16+ with Lumberjack and Reforester | Extra logs roll per log; saplings roll per leaf (gathering x 0.03), never more than 64 from one tree; breaking a single log or leaf by hand still rolls; without Tree Chopper nothing changes | [reskillable.md](reskillable.md) |
| New RTG plains mineshaft, shaft built | `latest.log` has `[AQ-MINESHAFT] surface shaft hub=... target=... surfaceY=... siblings=N hubInside=...`; the ladder shaft ends inside a mineshaft tunnel or room (no stone-only shaft); when `hubInside=false` the shaft is at the nearest tunnel box, not the hub | [bettermineshafts.md](bettermineshafts.md) |
| Building 32, Normal mode: place and break a block about 2 blocks past normal reach (4.5 + 2) | Works; at Building 0 the same target is out of reach. Melee reach unchanged | [reskillable.md](reskillable.md) |
| Unlock Tunnel Sense; left-click it in the Mining skill screen; relog, die, respawn; Shift+Left-click refund and re-buy | Tile shows OFF and the tooltip says Disabled, hostiles stop pinging; still off after relog and death; re-bought perk is on; a non-toggleable perk ignores the click | [reskillable.md](reskillable.md) |
| Inventory with Patchouli's `Inventory Button Book` set | The crafting-grid book button is gone; a book tab sits between Skills and Comfort, shows the unread marker, tooltip names the book, click opens it; `Move Inventory Button To Sidebar` false restores the stock button | [patchouli.md](patchouli.md) |
| Building perks Reach I/II/III, EB non-Normal mode | No perk: reach 5; Reach I (Building 10): 20; Reach II locked until I owned, then 50; III: 100. Upgrade items not craftable, do nothing on right-click; icons show the EB item art | [reskillable.md](reskillable.md) |
| Boot with the Batch 4 jar | No `Unlockable ... not found` Reskillable errors; `cleanmix.log` has no `aqtweaks` injection failure (required jsons now fail loudly); no `quality-wear` lines in `latest.log` unless `Trace Wear` is on | [qualitytools.md](qualitytools.md) |
| Enter the Nether for the first time, then wait 2s | Dimension warp, sound and chat arrive about 2 seconds later, with no new thread | [thaumcraft.md](thaumcraft.md) |
| Die with a Simple Tomb, keep an item soulbound, respawn | Items return to their slots from the tomb; no stray grave tag on kept items | [simpletomb.md](simpletomb.md) |
| Start a break with Stone Cleaver, cancel it, then use the tool on something else | The unrelated damage is not free | [reskillable.md](reskillable.md) |
| Open a rift pair, look away and walk off, then return; go through a cross-dimension pair and come back | Rift cylinder and particles stay visible when looking away; the rift renders on return; `latest.log` has one `[AQ-PORTAL] DS tracker override` line; particles visibly thin out over the 60 s | [portal.md](portal.md) |
| Sleep with Somnia, then wake | Camera follows the mouse immediately; no attack click or Escape needed | [minemenu.md](minemenu.md) |
| Type `/ss setseason ` (with the trailing space) and press Tab | No crash report (`list1` is null); the 12 sub-season names are offered (`early_spring` ... `late_winter`) and narrow as you type, e.g. `mid` leaves the three `mid_` seasons | [compatibility-matrix.md](compatibility-matrix.md) |
| Explore new terrain, including a village and any structure with lanterns, at night | Torches, lamps and lanterns light their surroundings within a few seconds of generation, no manual torch needed; TPS and tick time unchanged while flying | [rtg.md](rtg.md) |
| Fly into an unvisited village at night (client side) | Charm perimeter torches and lanterns light their surroundings within a couple of seconds of the chunk arriving, no torch placed by hand; F3 light near them matches; FPS steady while exploring. With `Client Relight Debug` on, `[AQ-CLIENT-RELIGHT]` lines appear | [client.md](client.md) |
| Glide until feathers hit 0 | The glider retracts at the next billing tick and the player falls; feathers then regenerate. Deploying with 0 feathers is undone at the next tick | [stamina.md](stamina.md) |
| Village plate on a hill with caves below | Seal covers 15 blocks below the plate height and never goes below Y50; plate at Y64 seals Y50-64; caves open below that | [rtg.md](rtg.md) |
| Grappling Hook: plant, hang, swing, Shift+W climb, motor with and without Ember | Same bills as before (hang 1/s, swing 2/s, climb 3/s). Motor off when Ember is empty; unhook when feathers run out. No `NoSuchFieldException` / reflection warnings in the log | [stamina.md](stamina.md) |
| Open Glider with empty feathers | Glider undeploys. Without Open Glider installed, no `NoClassDefFoundError` | [stamina.md](stamina.md) |
| Village on water edge with a Waystones gazebo | Wet gazebo is rebuilt inland (`waystone relocate hit` with village debug on). Without Waystones installed, villages still generate | [rtg.md](rtg.md) |
| Sleep with warp, dimension first visit, exposure warp, ritual warp | Warp changes and syncs exactly as before; a Thaumcraft error logs once (`[AQ-TC]`) and does not disable later warp | [thaumcraft.md](thaumcraft.md) |
| Full Font, Vis Thrift, EB reach/max blocks, forage and wool perks | Unchanged behavior. With Reskillable or Animania Farm removed, no `NoClassDefFoundError` | [reskillable.md](reskillable.md) |
| Fluid-filled crucible over lit and unlit Simple Difficulty campfire | Lit: heats (cap 200); unlit: cools. Without Simple Difficulty, crucibles behave as stock | [thaumcraft.md](thaumcraft.md) |
| New Overworld chunks, fly caves from Y −60 to −1 | Vis crystal clusters sit on cave surfaces (air touching rock), mixed shard types, none inside solid stone. Surface crystals above Y 0 are unchanged. `Enable Deep Vis Crystals` = false leaves the deep band empty. With performance stage timers on, `[AQ-PERF]` includes `thaum.deepCrystals` | [thaumcraft.md](thaumcraft.md) |
| Village on a hill with caves below | Caves/ravines below Y50 stay open under the village; Y50 to plate is solid; wells and houses on solid ground; coastal brick wall reaches Y50 | [rtg.md](rtg.md) |
| `/locate Mineshaft`, TP, `/locate` again | The second locate returns a different mineshaft (not the one you stand in); with several generated, the nearer of registered vs predicted wins | [bettermineshafts.md](bettermineshafts.md) |
| Boot log | No `Mixin apply ... failed` for any `aqtweaks` json; `cleanmix.log` shows `aqtweaks$refreshMineshaftBox` on `StructureStart` | [bettermineshafts.md](bettermineshafts.md) |
| Fresh Overworld, fly new chunks | `[AQ-DEPTHS] Chunk pass: tunnel-path seam reinforce Y0-4 after BC` appears once in `latest.log`. Better Caves mouths at Y 0-4 connect to the Depths tunnels; ocean/river/beach columns keep Deepslate at Y0 (no water draining into the deep) | [depths.md](depths.md) |
| New village chunks with `/aqvillage` | Village still plates; no growth of the generator/world stacks (no repeated `pushGenerator` without pop in `villagepatch.log` with debug on); starts rejected by `rejectCoastalVillageStarts` are forgotten | [rtg.md](rtg.md) |
| `/locate Mineshaft` on a new world | Pin lands on a registered Better Mineshafts Start (Y 24 when unexplored); `cleanmix.log` shows `MixinMapGenMineshaftLocate` injected into `MapGenMineshaft`; vanilla Mineshaft generators in other dimensions unaffected | [bettermineshafts.md](bettermineshafts.md) |
| Flying new chunks (near and far from villages) | Away from villages, chat TPS stays near 20 (no growing hitch as more towns exist). A village still plates. With debug off, `villagepatch.log` stays empty | [rtg.md](rtg.md) |
| `HeightManager` array cache (`Verify HeightManager Cache` = true) | Fly new chunks across Overworld, Nether, End, Twilight Forest, Aether: zero `[AQ-DEPTHS] HeightCache mismatch` warnings in `latest.log`; Spark shows `HeightManager.get` / `isExtended` near 0% | [depths.md](depths.md) |
| Deferred paste relight (`Performance Stage Timers` = true) | Generate a High City at distance and again standing within 4 chunks (priority batch, `paste.queued ...,priority`, no single long tick): `paste.template` ends `,bulk,deferred` and is about 3 s, no multi-second "Can't keep up"; `paste.drain` lines show small `units`/`pending` falling to 0; fly the structure after `pending=0` and compare light with `Defer Template Relight` = false. Fly away before it drains and return: `paste.unloadFlush` appears and no chunk is dark. Stop the server mid-drain and reload: no dark columns | [depths.md](depths.md) |
| Gap recheck pacing + RTG light fix deferral & direct relight (`Performance Stage Timers` = true, `RTG Light Hack Fix` = true (default) for the direct relight, false for the wool baseline) | Generate a High City near and far, and fly over new and saved chunks: no single tick over a few hundred ms after generation (`Can't keep up` quiet); `[AQ-PERF]` shows `light.gap.cols` / `light.gap.skipped` and `rtg.lightFix.calls` (including `fixLightingOnLoad` enqueues), `.repeat` (merged repeats), `.run`, `.drain` small per tick, and `rtg.woolRelight` counting direct `checkLightFor` repairs without `setBlockState` spikes. Walk new terrain, then look at chunk edges, cave mouths and overhangs a minute later and inside the High City: no lasting dark or bright seams, compared with `Pace Chunk Gap Recheck` = false, `Defer RTG Light Fix` = false, and `RTG Light Hack Fix` = false. Fly away before the queue drains and return (`rtg.lightFix.unloadFlush`), stop the server mid-drain and reload: no dark chunks | [depths.md](depths.md), [rtg.md](rtg.md) |
| Non-RTG light fix and `/aqlight` (`Performance Stage Timers` = true) | Walk new Atum terrain (dimension 17) and look under overhangs and canyon walls a few seconds after chunks populate: no black cells next to lit neighbours, without a relog; `[AQ-PERF]` shows `rtg.lightFix.calls` / `.run` tagged `dim=17`. The same walk in the overworld lights a repaired chunk the player already has. `/aqlight fix direct` still does not resend, so a cell that reads right there but stays black is the command's server-only repair; `/aqlight fix wool` still updates the client by itself | [rtg.md](rtg.md) |
| RTG light-fix adaptive drain (`Performance Stage Timers` = true, `RTG Light Hack Fix` left at true) | Walk and turn through new terrain: overhangs and cave mouths ahead settle within a second or two of the chunks populating; chunks behind or far away settle later. `[AQ-PERF]` `rtg.lightFix.latency.t0` stays shorter than `.t2`, and `pending.t0` falls while `pending.t2` can linger. `RTG Light Fix Adaptive Slice` = false returns distance order and the fixed 15 / 30 ms slices | [rtg.md](rtg.md) |
| Dynamic Stealth trims (`Performance Stage Timers` = true) | In a mob-heavy area: `[AQ-PERF]` shows `ds.trackerMemoHit` well above `ds.trackerCanSee` counts; Spark `Sight.canSee` from `DSEntityTrackerEntry` and `World.getChunk` under `ImprovedRayTracing.rayTraceBlocks` drop. Walk around corners and doors with mobs near: entities appear/disappear without noticeable lag (at most 3 ticks); stealth gauge and mob detection behave the same with `Tracker Sight Memo Ticks` = 0 and 3; arcane rifts still render after a dimension change | [dynamicstealth.md](dynamicstealth.md) |
| Bulk Template Relight (`Performance Stage Timers` = true) | Visit a Dungeon Additions High City on new chunks: no multi-second stall; `[AQ-PERF]` shows `paste.template` with `,bulk` and `paste.replay cols=..`; walk the structure interior, edges and chunk borders for dark or bright patches; compare with `Bulk Template Relight` = false if in doubt | [depths.md](depths.md) |
| Biome class cache (`Verify Biome Class Cache` = true) | Fly new chunks across ocean, river, beach, swamp and inland villages: zero `[AQ-VERIFY] biome class cache mismatch` lines; Spark shows `VillageCharmPaste.shouldSkip` well below 3.6 s / 9.7 s | [rtg.md](rtg.md) |
| Village plate snapshot (`Verify Village Snapshot` = true) | Fly new chunks near villages (inland, swamp, river, ocean edge): zero `[AQ-VERIFY] village snapshot mismatch` lines; villages flatten and seal as before | [rtg.md](rtg.md) |
| RC relocation and path link | New chunks near a village with RC loaded: `[AQ-RC] Canceled` followed by `placed` (outside the village) or `Dropped`; no RC structure inside the pad. Roads that ended in grass now continue as a one-wide path to the next road or well | [rtg.md](rtg.md) |
| Village bridges (new chunks, river or beach village) | Every bridge deck meets a path at the same Y on both banks (no dip); a bridge starts on a pad and lands on a pad that has a structure, never open water, a bare bank or a road-only plate; a dropped wet road logs `bridge drop reason=` in `villagepatch.log` | [rtg.md](rtg.md) |
| Populate relight (new overworld chunks) | Handled by Chunk Steward (`features.populateHold` + `features.separateLight`, see Chunk Steward `staged-light.md`): `/chunksteward light verify 20` clean on new terrain, no `PopulateRelight.*` or `relightBlockReplay` frames in Spark, no dark canopy/emitters or long-held chunks at the view edge, and `RtgLightFixQueue` still waits on `ChunkStewardAPI.isLightPending` | [depths.md](depths.md) |
| Upper tunnel noise skip (`Verify Upper Tunnel Noise` = true) | Fly new chunks over several seeds: zero `[AQ-VERIFY] UpperTunnelNetwork mismatch` lines; Spark `UpperTunnelNetwork.forColumn` drops from 3.9 s / 5.8 s | [depths.md](depths.md) |
| RTG relight probe (`Performance Stage Timers` = true) | `[AQ-PERF]` lines include `rtg.fixLightingAround` and `rtg.woolRelight=0.0ms/N`; N per populate decides Phase 3.2 | [rtg.md](rtg.md) |
| `VillageWellCache` (`Performance Stage Timers` = true, `Verify Village Well Verdict Memo` = true) | Fly new chunks across coastal and inland villages and run `/aqvillage`: zero `[AQ-RTG] VillageWellCache` mismatch warnings in `latest.log`; `[AQ-PERF]` shows `village.wellReject` and `village.findDryWell` with high `memoHit=` counts; Spark shows `VillageLandHelper.chunkExists` / `RegionFileCache` dramatically reduced | [rtg.md](rtg.md) |
| Coastal village ocean face (new chunks) | Cleaner XZ outline (open 1-block sea inlets filled). Stone brick **only** where the plate cliffs ≥2 (including top); sand/grass on level rims; no open-water pier; inland hill cliffs not bricked | rtg |
| Village interior (new chunks) | No stone brick patches in yards/farms or along chunk lines; no pad across a Land of Lakes / forest watercourse; no bare plate spur without a building | rtg |
| Village path across a river (new chunks) | Stone brick deck at plate Y, cobble wall rails, piers on runs >4; water under it; no oak planks at water level. `villagepatch.log`: `bridge clip=` lines. Ocean paths still omitted | rtg |
| Village small shrine / waystone | Complete shrine on the plate (not half over a pond). No dirt/grass collar. F3 River/ocean columns still skipped | rtg |
| River through forest/shrubland (new chunks) | No well in the channel; no house/RC/plank dock on F3 River; land plate inland | rtg |
| RC church/inn next to river or ocean (new chunks) | Building on the plate inland; water unplated. `villagepatch.log`: `rc aabb wet` then retry hit or omit | rtg |
| Large Astral temple (new chunks) | Raw marble under the pad, not dirt; no floating logs/leaves in or above the AABB | rtg |
| Cambion house on a slope (new chunks) | Pad flush with plains; cobble on the grass; door +1 above cobble; holes under footprint filled; no mesa; village overlap still cancels | rtg |
| Mystical barrow or hut next to a village | Relocates (step 8, up to 32) or skips; barrow not plated | rtg |
| Bewitchment circle / menhir / wickerman next to a village | Relocates or skips; no extra plate | rtg |
| Dungeon Additions structure overlapping a village (new chunks) | Cancelled (no castle/tower/outpost inside the village); still generates away from villages and in Nether/End/Aether | rtg |
| Desert village (new chunks) | One sand plate through yards; no toothed red-sand holes; no BOP quicksand in land boxes | rtg |
| Village pad water pond (new chunks) | No 6–16 block water lake through yards or house foundations. Ponds still generate off the 12-pad. Lava lakes still generate | rtg |
| Inland plains (example `-2897, 97, -2119`) | Flat plate, houses on it, blend to hills | rtg |
| Sea-level forest (`-524, 64, 5893`) | Path, lamps, houses **same Y** | rtg |
| Beach ~16 from water | Village may start; buildings inland; **no** sand piers or plank bridges | rtg |
| Coral reef / kelp / ocean well (`-3452, 63, -2191`) | No village start unless a dry slot exists in retry range (`veto` `ocean_well` / `coast_ocean`) | rtg |
| Approach a new village from unloaded chunks | No `ConcurrentModificationException` in `StructureStart.generateStructure`. Relog not required. Well not sitting on ocean/river | rtg |
| Stamina after G2 (sprint / climb / grapple) | Same costs and cancel behavior as before Comfort remap; no reflection on the tick path | stamina |
| River well | Walks inland (`well-walk`); no plank dock; plate at land Y not riverbed | rtg |
| Dry plains well below Y 64 | Kept; `plateSample … target=64`; not `flooded_well` | rtg |
| Flooded plains well | Raised to min well height if not never-raise; `/locate Village` can find it | [villagegen_info.md](villagegen_info.md) |
| Dry plains village | RC paste Y ≈ plate Y; well chunk `pad>0` | villagegen_info |
| House/RC on a plains lake edge | Omitted, **or** dirt pad for the **12-block** footprint (lake beyond the pad stays water) | rtg |
| `/aqvillage` (OP) | Relog Overworld, run **before** new chunks: feet on ground ~6 off the well (`unexplored` or `known`), not inside a hill, not `No village generator on this world`. Nether still errors (INFO line in `latest.log`). Non-OP denied. | rtg |
| Village `AQTSmallShrine` (new villages) | Uncommon (weight 5). Fly several towns until one appears; then complete marble, no dirt collar, at most one. Missing shrine in some villages is OK. | rtg |
| Pad top | Native RTG surface (sand/grass). `biomesoplenty:mud` → loamy `grass:2` | rtg |
| New inland `/locate Village` | Houses and roads present; `villagepatch.log` `landBoxes` ≫ 1. Already-visited ghost wells stay empty | rtg |
| Water pieces | No waystone/house in a lake; a wet path slides along its own line or is omitted; no oak plank path over leftover open water; **no** roads/houses in F3 River or ocean | rtg |
| Swamp village plate | Well on grass, not over a ravine; roads level with houses; overlapping pads; `seal chunk=` in debug. A flooded path next to the well or a house stays on that line (`mostly_wet` under 0.50, no sideways `path retry hit`) | rtg |
| Wet path on a new meadow or grassland village | `village layout` road hits are `back` only (`lat` and `spiral` are 0). At most 3 path hits. A wet path with no dry column on its line logs `path retry miss` and is absent. No second path four blocks beside another, and no road several dozen blocks from the town | rtg |
| BOP coniferous, brushland, or steppe village (new chunks) | Road columns are gravel where the surface was BOP grass or dirt. Vanilla-grass towns still get grass path. `road-gravel` in `villagepatch.log` when debug is on | rtg |
| Coast village whose original well column is water (new chunks) | Buildings sit around the dry well, not on one side of a shifted town. Log shows `well-before`, not `well-walk chunk=` | rtg |
| RC natural structure on a new village plot | Structure does not paste. `latest.log` has `[AQ-RC] Canceled overlapping natural structure`. RC buildings that are village pieces still generate | rtg |
| Hill village (new chunks) | All pieces on **one** well Y; no chunk-border stone wall; unused AABB corners stay hills | rtg |
| Under a house at plate-4 | `isInsideStructure("Village")` true; below well floor false | rtg |
| Yard between path and house (12-pad / Hermite) | `isInsideStructure("Village")` true after new gen and after relog. Outside pad+falloff false. Plate+31 false if box height is 30 | rtg |
| Night village lamps (new chunks) | Path torch and fence lamp light the plate and nearby house walls; not a 1-block puddle | rtg |
| Below Y0 Overworld | Deepslate fill, AQ caves, Y0 mouths on land, **no** ocean drain | [depths.md](depths.md) |
| -Y caves after a perf change (new chunks) | Same seed, same chunks: tunnels, chambers, pillars, bridges, stalactites and floater cleanup unchanged. Perf work is exact-equivalence, so any visible difference is a bug | depths |
| Spark while flying new terrain | `UpperTunnelNetwork.forColumn`, `columnStrength`, `getSurfaceAltitudeForColumn` and chunk/BC `Reflect` getBlock/getMaterial well down; Tweaks no longer ~half of chunk gen. Same-seed bridges in the same places | depths |
| Fog / sky below Y0 | Dark fog ~32–52; no skybox | depths |
| Deep cave floor/ceiling (new chunks, Quark on) | Tapered Quark stone speleothems mixed with existing Deepslate columns/spikes/bridges. +Y Better Caves still have stock Quark clusters. Quark jar removed or cfg off: no deep speleothems; cave shape unchanged | depths |
| Deep cave pillars (new chunks) | Denser 20-block-cell pillars (~1.44× vs old 24). Same-seed **bridges** match the previous build; pillar sites shift. Old chunks stay sparse | depths |
| New `/locate Mineshaft` | Unexplored pin has tunnels; `isInsideStructure` true at the pin. Old generated-empty pin is skipped. New terrain rarer than every-land 0.003 (Tweaks 0.001 + spacing 4); hill openings still happen | [bettermineshafts.md](bettermineshafts.md) |

Log snippets if debug on: `veto chunk=`, `forget chunk=`, `flatten chunk=`, `seal chunk=`, `waystone relocate`, `village piece skip water floor charm`, `astral small shrine village piece`.

## Stamina

Use the full list in [stamina.md](stamina.md) **Verify**. Minimum: jump costs/blocks, melee hit spend, bow draw, climb slide when empty, grapple hang vs climb vs grounded, HUD when dodge locked. Temperature feather drain (the temperature model itself is [temperature.md](temperature.md)): while hypothermic or hyperthermic, no periodic thermia hearts, gold feathers and the Feathers potion stay off, the feather cap falls about one half-feather every 5 seconds, holds the last half-feather for one ramp, then drops to 0. At that step the death message is that Simple Difficulty source (hyperthermia, not dehydration). After the potion ends the cap returns one half-feather every 10 ticks. Hyperthermia also drops about one thirst point per 10 seconds. Slowness ramps I → III in the cold and clears when hypothermia ends. With armor + toughness + thirst: toughness **left-to-right** one row above **armor** (left); feathers above **thirst** (right), not overlapping. Hover worn armor in the Baubles screen and in the survival inventory: weight icons show, no `ConcurrentModificationException` from `TooltipEventListener.getWeight`. Iron pick tooltip: `Vanilla Tools` + harvest stars + durability + efficiency. Metallurgy pick: no duplicate Tweaks harvest line. See [client.md](client.md).

## Temperature

Full spec: [temperature.md](temperature.md). The hypothermia / hyperthermia **feather** drain is under [Stamina](#stamina) above.

- [ ] **Surface house at night, cold biome, note the season.** Thermometer outside vs inside. Inside moves halfway from the outside value toward canceling biome, time, altitude, and the current season. A heater or campfire then adds its full block bonus on top. Verify the **delta**, not an absolute number.
- [ ] **Desert noon.** Daytime shade (up to 6) is already gone under the roof before the pull. Inside is lower than outside, and a chiller still applies in full.
- [ ] **Glass roof.** A room with a plain glass or stained-glass ceiling insulates toward 12 exactly like an opaque roof, even though `canSeeSky` is true under glass. Glass panes as walls pass on collision alone.
- [ ] **Greenhouse glass.** A greenhouse of `sereneseasons:greenhouse_glass` insulates toward 14 — warmer than a plain house in winter, less cooled in summer, delta about **+1** at the default factor 0.5. Raise the ceiling above `greenhouseGlassMaxHeight` and warmth stops at the same height Serene Seasons stops fertilizing crops. Put an opaque layer between the player and the glass inside the band and it still reads as a greenhouse. At factor 1.0 plus a campfire the room can reach `HOT`.
- [ ] **Serene Seasons absent.** Pull the SS jar from the instance and boot. No crash at `DynamicModifierInsulation` registration, no `NoClassDefFoundError`, greenhouse handling silently off, standard insulation still working.
- [ ] **Enclosure.** Opaque or glass room with one air-gap side: loose mode (strictness 1) insulates, strict mode (2) does not. An open door in that side still counts as a wall. Under an oak or a cliff overhang: loose mode off (rays exhaust unwalled). Ice ceiling: insulates via the opaque branch.
- [ ] **Y 50-63 house.** Sheltered room with the feet position at Y 62 (swamp, or a floor dug one block down). Insulation still applies, scaled by whatever Simple Difficulty's own `(y-50)/14` already took off - **not zero**.
- [ ] **Below Y 50.** Biome, time, and season are already 0 from Simple Difficulty's scale, so the pull is a visible no-op. Spelunker's capability pull is unchanged and does not interact.
- [ ] **Thermometer frame cost.** Hold a thermometer and watch F3 frame time inside an opaque house (hits the `canSeeSky` short-circuit), under a glass roof (pays the upward scan), and outdoors. Repeat with several item-frame thermometers in view. All three stay flat.
- [ ] **Chunk edge.** Stand in a sheltered room within 5 blocks of an unloaded chunk border, and under a glass roof near one. No chunk-load stall and no new chunks generated by standing still.
- [ ] **Single-player, thermometer in hand, long session.** No `ConcurrentModificationException` or hang from the shelter memo. The modifier is one shared instance across the client and integrated-server threads; the two `isRemote`-selected memos are what keep that safe.
- [ ] **Boat.** Clear weather on the ocean: no wet -6. Rain on an open boat: wet applies. Submerged boat (block above is water): wet applies. Boat in a one-high water channel under stone: no lift, position stays in the water. Leave the boat and swim: wet applies. A horse in water stays wet.

## Other modules (one-line)

| Module | Smoke |
| --- | --- |
| Gaia | Melee: one physical hit, names the mob, **no MAGIC 6** (diamond must not take a flat ~3 hearts of magic). Unarmored may exceed JSON if the mob holds a sword. Hard archer: no MAGIC tip. Bolts: armor skip, Magic Protection works, death names shooter. Bomb: armor + Blast Protection, no extra 2.0, facing shield zeroes. Log: no `mixins.aqtweaks.gaia.json` injection failure. JSON `grimoireofgaia:orc` changes orc melee and bolts after restart. Default JSON HP/armor (shipped DEVBOX): orc 30/6, dwarf 60/8, feral goblin 14/4, sporeling 4/2. Deep Dwarf: `/summon aqtweaks:deep_dwarf` hostile, purple face, white/gray hair and beard, red eyes, stock gear; JSON attack 8 / HP 35 / armor 8. Deathword: ranged Gaia magic (no melee), piercing like orc bolt, wither +30 ticks stacked, summons/beacon stay. |
| Thaumcraft | First Nether visit warps after ~2s (+5 sticky +5 temp); sleep at dawn reduces **sticky** only (no extra temp); whispers ~every 5 min while exposed (30s silent score ticks). Warp Ward pauses exposure banks. Focus pouch in a BaublesEX slot ≥ 4: cycle focus onto the gauntlet, focus is not deleted, no `NoSuchFieldError` / `ClassCastException` from `fetchFocusFromPouch`. Log: no `mixins.aqtweaks.thaumcraft.json` injection failure. Fire/frost foci `isMagic=true classified=true`; Heal on self scales with Magic; snowball does not. Runic gear (overhaul off): red hearts plus runes, extra rows on empty sockets past 10, armor above those rows; gold hearts only for absorption above the gear cap. No runic gear: golden apple stays gold hearts. Mundane, apprentice, and fancy rings do not paint a second player skin; mundane and fancy amulets still render |
| Bewitchment | Listed ritual **finish** grants warp; halt does not. CraftTweaker `mods.bewitchment.SpinningWheel.addRecipe` / `removeRecipe` updates JEI and the wheel; unnamed ids are `crafttweaker:<name>` |
| Thaumcraft discovery flags | Savanna, Mesa, Jungle and Nether do not show "scorching desert"; a Desert, Atum biome or BOP Outback does. Y 20 or lower (with Auromancy researched) grants `m_deepdown` and Y -30 or lower in the Overworld grants `m_aq_deeper`. Each biome group and dimension line shows once in the action bar within ~10 s; the flag is still known after a relog. `research.m_deepdown.text` reads "Journey deep into the caverns" |
| Wandering traders | With a bed home and its owner online, a trader and two llamas appear within 32 blocks of the bed at the next dawn (chance 25 percent, +25 per miss, guaranteed by the 4th day), the owner gets "A wandering trader has arrived at your home.", the home waits 2 days, nothing spawns at an exploring player's position, and trader and llamas are gone a day later (also after leaving until the chunk unloads) |
| Comfort | Rested I in a scored room with hearth, bed, or seat, while healthy. Insight, Vigor and Fortitude match the tier. Rested stays after leaving, a hit, or an attack, and milk does not clear it. Clarity shows only while resting and only with Thaumcraft; warp still adds 2/3/6 per 30s scan and fires at 12. Hurt amount above 0 or an attack blocks re-entry for 30s / 15s. `/aqcomfort` prints the breakdown; `reload` and `families` are OP. Hot spring still applies cold resist. A saved settings file keeps its old 15/40/60 until those keys are edited; a new file uses 24/48/66 |
| Portal | Arcane Tunnel binds on air or block then opens a 60s two-way rift (cross-dim if bound elsewhere); land at dest rift XYZ after ~3s gate; Unstable Arcane Tunnel lands ~4000–6000 same dim; villagers/mobs in the box teleport; sitting pet stays; lead follows. Dark cave mid-cell lights like glowstone. Sit in an open rift: no `updateClouds` CME. Do not DS full-bypass the rift (blanks the cylinder). See [portal.md](portal.md) |
| Client | Toughness LTR above armor; iron pick shows Vanilla Tools stats; Metallurgy pick not duplicated |
| MineMenu | Reskillable, BetterQuesting, and Hwyla config: look frozen while open. Close from a corner: cursor grabbed at center, no yaw snap, next look starts from center. Inventory, Baubles, and Esc the same. MineMenu Baubles entry opens the expanded GUI once; the real Baubles key still once and does not crash. DSS Skills GUI once from MineMenu with the key unbound or assigned; space does not open it while unbound; the real key opens once and does not crash; `/dssgui` opens it. Boot: no `Minecraft was loaded too early` / `EntityRenderer was loaded too early`. See [minemenu.md](minemenu.md), [stamina.md](stamina.md) |
| Dry world spawn, ocean start | New world whose spawn is in the middle of an ocean: log shows `moved to dry ground at ... and moved the world spawn there too`, the player stands on land (a land biome, not a one-block islet), `/spawn` and a compass point there. `Dry World Spawn Far Radius=0` keeps the ocean start. A coastal spawn still moves a short way (near search) and leaves the world spawn alone. See [server.md](server.md) |
| Wet scaling | Neutral biome in Mid Spring (dry 11): water or rain reads 9 (`COLD`), not 5. Dry 20 (desert day): water reads 14. Dry 2 or colder: -8. A `tamoonwater` or hot-spring block reads the same fixed value at dry 2, 12 and 22. Open boat on clear ocean still reads dry. See [temperature.md](temperature.md) |
| Backpacks | Hold a Wearable Backpacks backpack and right-click the air: it stays in hand (not in the bauble slot). Place it on a block, then sneak-break it: it equips, opens with the key, and keeps items across a relog. With `Block Right Click Equip` false the old right-click equip returns. See [backpacks.md](backpacks.md) |
| Recipes | Pack boots without Metallurgy `generated/item/spartanweaponry` recipe spam or `Parsing error loading recipe` stacks for the 40 known-missing items and `draugr_ingot_from_block`; one-shot skip lines logged per missing item ID; new/unexpected missing items still dump |
| Reskillable | Attack 16 → +2 damage; Mining Expert wood pick drops diamond ore; stamina perks on tree; Magic school mutex holds in both directions after the LOWEST restamp; Tunnel Sense glow lasts 5 seconds; Fortify shield stamina is 0. Full list: [reskillable.md](reskillable.md) |
| Spawning | Boot log loads spawn types, structure spawns, parties, and pack group sizes. First ticks: no `parseStructureData is not cancellable`. Closed cave: dwarf/cave_spider/krake yes, Dryad/witch/Wildkin no, zombie/goblin still yes. Mineshaft non-origin chunk: witch/illager/pillager can appear; ordinary cave still no. Night surface: reverse exclusives; zombie still yes. Creeper packs 1–2 not 4; enderman 1; zombie/skeleton/spider 2–4 mixed. Default `goblin_feral=3-5`. Fill Pack Size off: old singles. Natural Overworld cleric: knights + CR archers; cage/portal cleric: no party. Failed cultist/blaze cage Delay ≈ 20 (cfg) not 0 and not 200–800; zombie cage still attempts after 1→0; success still 200–800. Hostile cap default 200. No mixin fail on `MixinWorldEntitySpawner`, `MixinMobSpawnerBaseLogic`, or `MixinStructureCache`. See [spawning.md](spawning.md) |
| Advancement | Join log: no `AddonHandler.onWorldLoad` → `ForgeHooks.loadAdvancements`. Mixin json applied. Animania animals still spawn/register. No Farm/Extra Animania advancement trees. See [advancement.md](advancement.md) |
| Better Mineshafts | `/locate Mineshaft` TPs to tunnels; new chunks use `aqtweaks_bettermineshafts.cfg` rate/spacing; log: no `mixins.aqtweaks.bettermineshafts.json` `setBoundingBox` / `func_75072_c` apply failure. See [bettermineshafts.md](bettermineshafts.md) |
| Stats Keeper | 10 hearts: elixir consumes, +1 heart, drink sound from `aqtweaks_statskeeper.cfg` (default level-up; empty = silent). 20 hearts: drink cancelled, stack remains, red action bar `Your vitality is already at its peak!`, no drink sound. Baubles/buffs above 20 hearts with unused SK additional still drink. See [statskeeper.md](statskeeper.md) |
| Twilight Forest | New Overworld→TF RandomPortals trip into a locked/hazard column lands in a safe biome **on grass** (frame bottom **on** grass, not sunk), not a landmark, not tree canopy. Return through the same sending portal stays linked. Nether RP unchanged. Rift items unchanged. Carminite ritual: incomplete Octine shell falls through to a normal reactor; missing `adamantine` refuses only on a full shell and keeps Salis Mundus; creative spends nothing; breaking one Octine mid-charge fizzles and leaves the rest; the climax does not hurt the player or neighboring blocks; drop is 5–7 `contenttweaker:phlogiston_matrix`. See [twilightforest.md](twilightforest.md) |
| Aether | New Overworld→Aether RandomPortals trip into open sky lands on island grass/dirt/holystone, not a floating Y≥70 frame. Return through the same sending portal stays linked. TF and Nether RP unchanged. See [aether.md](aether.md) |
| Game Stages | No `apprentice_builder`: chiseling a staged output (GUI and in-world) fails, red action bar, input remains. After the stage is granted, that tier chisels; higher builder tiers stay locked. Unstaged variants and crafting-table Recipe Stages unchanged. See [gamestages.md](gamestages.md) |
| Quality Tools | Crafted sword has no Quality tag. Loot chest stamps before pickup (`dark_gray` ~25% remaining, `gray` ~50%). Dawnstone: tool then rune; same-tier reroll changes Name when another same-color exists; wrong rung action bar, rune kept. Break without Salvage drops Broken with one use left; the next break destroys it. Repair 26–51% turns Broken into `gray`; past 51% restores the saved quality. Salvage uses Charm. See [qualitytools.md](qualitytools.md) |
| Simple Tomb | Death preserves main inventory, hotbar, armor, offhand, and BaublesEX slot positions. Retrieving tomb restores items to matching slots. Occupied slots displace existing item non-destructively to first available main inventory slot or player feet if inventory full. Overworld saves rolling backup to `aqtweaks_death_backups.dat`. OP command `/aqtomb list <player>` and `/aqtomb recover <player> [backupIndex] [targetPlayer]` restores backup non-destructively. See [simpletomb.md](simpletomb.md) |
| SolCarrot | Food Book Overview shows Elenai's blue feather icon and `x/10` centered above `Feathers Gained` (matching `min(milestonesAchieved, 10)` rather than `<heart> 0/0`); Config page remains absent and JEI-hidden foods stay omitted. See [stamina.md](stamina.md) |

## Edge cases

| Check | Expect | Doc |
| --- | --- | --- |
| Empty-stamina melee against a **mob** | Short-stamina hit on a zombie takes the reduced multiplier once, same as a hit on a player, then the attacker tag clears. Mobs are not exempt | [stamina.md](stamina.md) |
| Two players join on the same tick | Each ends with weight from their **own** armor. Neither is left on an emptied weight array or the other player's value | stamina |
| Cross-dimension rift trip that fails | Entity stays in the origin dimension. No teleport loop, no entity stuck in the AABB re-firing every tick, no ghost copy at the destination | [portal.md](portal.md) |
| Expert Climber with the perk unlocked, low feathers | Server permits the climb and the client does **not** slide. No rubber-band between a client-side `motionY = -0.15` and the server position | stamina, [reskillable.md](reskillable.md) |
| World A → title screen → world B on a different seed | No village plate heights carried over from A. `getRawLight` is back on its no-rift fast path (no lit cells at B's spawn) | [rtg.md](rtg.md), portal |
| Leave world / stop integrated server | No `NoClassDefFoundError: VillagePlate`. Log has no `EventSubscriptionTransformer` AIOOBE on Tweaks classes | rtg |
| Evasion perk | Purchasable at agility 16. No `trait\|elenaidodge2:dodge`. Boot may log that that row was dropped | [reskillable.md](reskillable.md) |
| Thermometer in an item frame indoors | Reads the insulated value, same as the player's own readout. Frame rate does not drop with several frames in view (shelter memo) | [temperature.md](temperature.md) |
| Greenhouse roof taller than Serene Seasons' `greenhouse_glass_max_height` | Warmth and crop fertility stop at the **same** height. Tweaks' `greenhouseGlassMaxHeight` must equal SS's key | [temperature.md](temperature.md) |
| Boat in a one-high water channel under stone | Sample stays in the water (wet applies). It is **not** lifted into the ceiling, and the player is not treated as sheltered | [temperature.md](temperature.md) |
| Serene Seasons removed from the instance | No `NoClassDefFoundError` from `DynamicModifierInsulation`. Greenhouse handling off, standard insulation unaffected | [temperature.md](temperature.md) |
| `minWorldY` | Pinned at **-64**. No cfg knob to change it; bedrock floor, CoFH `Math.max` floor, and `RayMatcher.cast` all read that constant | [depths.md](depths.md) |

## Atum storm warning

| Check | Expect | Doc |
| --- | --- | --- |
| Wait for a natural sandstorm outdoors (short clear interval in `aqtweaks_atum.cfg` helps) | About 30 s before the storm the dust flecks speed up and thicken, then the storm ramps on from that level with no jump; no fog, sound or damage change | [client.md](client.md) |
| Join, or enter Atum from a portal, 10 s before a storm | The warning picks up the remainder at once; the storm starts when the server's does | client |
| `/weather clear` in Atum | The warning never sits at full | client |
| `Enable Storm Warning` false | Behaviour as before; `Warning Resync Seconds` 0 keeps only the join sync | client |

## Twilight Forest Ley-Rupture

| Check | Expect | Doc |
| --- | --- | --- |
| `/leyrupture surge` | 30 s of warning: crickets and ambient animals go silent, a hum is audible from the first second, the edge static grows with the countdown, and columns of runes (about 30 percent) and wisps, sparks and dots begin to rise through the ground around you from the first second, about half within 18 blocks, thickening toward the surge; they start 24 blocks below you (never above Y30), pass through stone, dirt, trees and leaves, stay bright to Y50 and dissolve between Y50 and Y55; none inside a Lich Tower or other sheltered structure | twilightforest |
| Forest floor in diamond armor / full Steeleaf or Thaumium robes | 5.0 / 3.0 magic damage per hit every 4 s (a charge cycle; the shield soaks it first), hunger burn, violet-emerald edge static | twilightforest |
| Climb a tree; stand on a leaf block; go underground | The effect shrinks steadily and stops about 20 blocks above the ground (about Y50); a leaf counts the ground below; caves are full effect | twilightforest |
| Stand at Y12 (cave), Y35 and Y70 during a surge | Columns start 24 below you, never above Y30; underground you see them coming up through the cave floor; the damage and static stop about 20 blocks above the local ground (about Y50 over typical forest) | twilightforest |
| Hold or wear partly drained Thaumcraft rings, amulets, charms, the Thaumostatic Harness, a caster gauntlet with a Thaumic Augmentation vis battery (and the same in a Baubles slot) during an active surge | Their charge rises by 8 every 4 s cycle at full exposure; no aura is drained | twilightforest |
| 3 minutes exposed in proper gear / unprotected | About 135 / 225 damage over a 180 s surge (45 cycles of 3.0 / 5.0), hunger burn 0.25 a second; blindness and the like keep their 4 s beat | twilightforest |
| Inside a Lich Tower, Labyrinth, Knight Stronghold; just outside | Damage stops inside, resumes just outside; hills, hedge maze, naga courtyard are not shelter | twilightforest |
| Use a Botania rod, Astral wand, Aether staff, Twilight scepter or mount a Bewitchment broom while exposed | 3.0 recoil scaled by exposure, sparks and hiss, once per cooldown; `/leyrupture item` reports the rule | twilightforest |
| Cast a Thaumcraft focus from a gauntlet while exposed in an active surge | Overchannel: the cast has twice the power, you take 3.0 backlash damage (scaled by exposure) and gain 1 temporary warp per cast; an Aegis raise gives warp only, a doubled pool (up to 50) and another warp every 20 to 30 ticks while it stays up | twilightforest |
| Carry an Embers cartridge and a Botania mana tablet in the open | Embers +50 and mana +5,500 every 4 s cycle at full exposure (about 247,500 mana over an average surge); the scour damage keeps coming | twilightforest |
| Stay exposed for several cycles, then step out | Temporary warp +1 every 4 exposed cycles, normal warp +1 every 40; each cycle out of the surge takes one back, so 3 cycles in need 3 out to avoid the next | twilightforest |
| Wear runic armor in a surge and take a hit | The shield drops and does not refill until you shelter (Thaumcraft recharge is skipped); golden-apple absorption still works | twilightforest |
| Place a Vis Battery in the open before a surge, and carry a portable one | Each gains one level per 4 cycles (10 levels in about 40 cycles), with flux added; not under a roof, in a structure or high in the canopy (placed ones) | twilightforest |
| `/leyrupture status` inside a Dark Tower | Prints the shelter test (componentBox, fullFootprint, featureAt, regionFeature, listed) and whether it counts; damage stops inside | twilightforest |
| Active phase | A few wraiths or wolves surface 12 to 24 blocks away, glowing, no drops, and dissipate at the end | twilightforest |
| `/leyrupture biome` in the Dark Forest, Fire Swamp, Highlands, a Clearing | Intensity and extra effect differ as configured | twilightforest |
| Continuous outdoor exposure of 16 s during an active surge (geared and ungeared) | Warning ticks do not count; every 16 s of continued exposure rolls Flight 16 s + Slowfall 26 s (1) or Levitation 16 s + Slowfall 26 s (1); longer existing potions are kept; sheltering or surge end resets the counter | twilightforest |
| Startup log with modpack loaded | `[hazard-gear]` startup audit logs zero unmatched pattern warnings for default `aqtweaks_hazard_gear.cfg` entries | [hazards.md](hazards.md) |

## Nether hazards

| Check | Expect | Doc |
| --- | --- | --- |
| `/netherhazard spout` near lava | A 6 s tremor (rumble, bubbling lava, faint shake), then 3 to 6 eruptions 2 to 5 s apart, each with 3 s of bubbling first; a splash patch (centre level 4, gradient to about 3 spaces, no source) that is gone after 20 s, also after a chunk unload and a restart | [nether.md](nether.md) |
| `/netherhazard spout` on a netherrack bank next to a lava lake | 45 s of 10 to 16 eruptions 1.5 to 3.5 s apart; spouts favour lava with land near it; at each burst three landing spots glow with embers and a hiss for about 1.25 s (a sound plays if you stand on one), then the lava lands there per cell on the bank; standing still on a spot burns you, stepping off in time does not | nether |
| `/netherhazard ash` | A 30 s warning: ash wisps and cinders stir around you in the open (none inside a sealed room) and the wind rises; the rounded ash cloud arrives on the first active tick, dense in the core with a feathered rim, turning as it drifts, visible as a dark mass from outside; no dose before it starts; a sealed room stays clear | nether || Fire Resistance or a full Salamander set in a column | No damage, no ignition | nether |
| `/netherhazard ash` | A cloud grows around you, drifts, flows through a doorway and around pillars but not through a sealed room; dose gives Slowness I / Wither I-III; leaving fades it; milk clears it; Wither Ward slows the dose to a quarter | nether |
| `/netherhazard status`, `clear` | Cloud and thrown-lava counts; clear removes clouds and lava | nether |
| Several ash clouds at once (`Max Ash Clouds` 8) | Clouds still grow, fade, veer and drift without popping; the ash tick stays small in spark | nether |
| Overworld, Atum, Aurorian | Unaffected | nether |

## Aether Silver Squalls

| Check | Expect | Doc |
| --- | --- | --- |
| `/aethersquall gust` | A 5 s warning (streaming wisps, rising wind), then a 2 to 5 s gust that pushes you, heading shifting about every 2.5 s; Shift cuts the push to 25%; gliding and creative flight are pushed too | [aether.md](aether.md) |
| `/aethersquall gust` again | The heading is the same all the way from the warning wisps to the end of the gust; the active wisps move about twice as fast as the warning ones and the push is twice as strong; conductive or insulated gear does not change the push | aether || `/aethersquall lightning` outdoors in iron or Zanite | A 10 s warning (distant thunder building, static sparks on you, more in iron or gold; one action-bar line "The air crackles with static..."), then 5 to 6 salvos over 18 to 24 s: each marked block glows for about 1.75 s, then a bolt (6 damage if you stay, none if you leave the 2.5 block ring), followed by secondary bolts around it (3 damage, no slowness) and, in iron or Zanite, one extra bolt re-aimed at where you now stand; about two bolts a second; no fires; under cover you are safe | aether |
| Same storm in a full insulated set | Not locked: the marked blocks are 3 to 8 blocks from you; bolts that still reach you do 2.0 (1.0 secondary). With `Channeling Gear Whitelist` filled and a full channeling set: locked, no damage and no slowness | aether |
| Full Valkyrie/Phoenix/Obsidian/Neptune set | Bolt lands on nearby ground (Phoenix/Obsidian) or channels cleanly (Valkyrie/Neptune); push reduced additively by Elenai weight, Wind Resistant gear, grounded Anchoring boots, and sneak | aether |
| Under a roof | No push, no strike | aether |
| Open Glider, Aether parachute, grappling hook in a gust | Work as without a gust | aether |

## Moonfrost visibility and shelter

| Check | Expect | Doc |
| --- | --- | --- |
| `/aurorianweather moonfrost`, watch the 30 s warning (`Hazard Debug` on) | Snow and wind rise with no fog; the debug line shows the warning rising; the storm continues with no dip | [aurorian.md](aurorian.md) |
| Full storm | Heavy snow streaking steeply down with the wind in seven visibly different sizes and kinds (specks, flakes, pellets, soft puffs, rare chunky clumps, streaks), pulsing with gusts; a dense veil about 10 blocks away in every direction, including above and behind; no fog anywhere | aurorian |
| Walk under a tree | No change in snow or damage (the canopy is not a roof for particles, shelter or the hazards) | aurorian |
| Enter a stone-roofed room | Effects ease out and damage stops after about 2 s; the snow fades over about a second with no jump; snow shows through openings; no flake is ever visible under a roof or below a thin ceiling; a wall upwind in open sky also stops the hazards | aurorian |

## Portable Vis Battery

| Check | Expect | Doc |
| --- | --- | --- |
| Set a battery to charge 7 (`/setblock ... thaumcraft:vis_battery 7`), break it | The dropped item has damage 7; placing it gives charge 7; middle-click picks a charge-7 stack | [thaumcraft.md](thaumcraft.md) |
| Two stacks of different charge | They do not merge; equal charges do; tooltip `Stored vis: 7/10`, empty shows none | thaumcraft |
| Explosion, Silk Touch | Charge kept | thaumcraft |
| `Portable Vis Battery Charge` false | Break drops an empty battery; a stack that already has damage still places that charge | thaumcraft |
| Crafting recipe, JEI, creative tab | Empty battery crafts and shows; a full one appears with `Creative Charged Batteries` | thaumcraft |

## Hazard timeline

| Check | Expect | Doc |
| --- | --- | --- |
| `/aurorianweather moonfrost` in the Aurorian | The 30 s warning plays (fog closing, wind rising), then the storm ramps in; with `skipWarning` it starts at once | [hazards.md](hazards.md) |
| `/aurorianweather clear` | An active storm ramps down; an upcoming one is cancelled; `status` shows the event | hazards |
| Two clients, one joining 10 s into a warning | Same warning start and storm start; the late joiner picks up the remainder | hazards |
| `/time set` day and night | The event does not move | hazards |
| Server restart mid-gap | The upcoming storm is still there; an event that has passed is not replayed | hazards |

## Aurorian

| Check | Expect | Doc |
| --- | --- | --- |
| Lighting (existing world) | Outdoors F3 sky light 9; `/time set day` and `night` and many `/time add 1000` do not change the screen brightness or the moon (full, overhead); crops and saplings grow in the open; no outdoor hostile spawns on open ground | [aurorian.md](aurorian.md) |
| Lighting off (`Enable Fixed Lighting` false) | Vanilla Aurorian behavior returns, including the time-driven brightness swing | aurorian |
| `/aurorianweather moonfrost` | Wind rises, moon snow falls, storm ramps over 30 s; `status` agrees; `clear` ends it with the fade-out | aurorian |
| Open ground, no armor | Frostbite 6.0 every 4 s, rime builds while standing still, stamina regeneration about 20x slower, wind pushes (sneaking anchors) | aurorian |
| Full iron armor / full Aurorian, Arctic or Yeti set / magic armors / Cold Resistance potion | Damage 4.0 / 2.0 / 2.0 / 2.0, rime slower, regeneration 2x / 1.25x; Atum armor counts as ordinary armor | aurorian |
| Standing still | Slowness I at rime 5, Slowness III and Mining Fatigue I at 10, Slowness V at 15; walking thaws it even under Slowness V | aurorian |
| Roof, cave, upwind wall, lit campfire, Comfort room | Hazards stop and rime melts; regeneration resumes within about a second (client clamp) | aurorian |
| `/time set` during a storm; two clients | The storm does not move; both see the same state | aurorian |
| Relog or death mid-storm | No stuck regeneration delta or rime; no disconnect when the regeneration state changes | aurorian |
| Overworld, Nether, Atum | Unchanged (Atum shelter now calls `StormShelter`; behaviour the same) | aurorian |
| Snow accumulation: stand in open ground in a full storm for a few minutes | Snow layers appear across the whole loaded area (to your view distance), rising gradually, faster mid-storm; none under a roof, a canopy or beside a torch; crops, water and tall grass are left alone; two players close together do not double it | aurorian |
| Smooth snow | Any two orthogonally adjacent snow columns differ by at most 2 layers; dig a hole and it fills first | aurorian |
| Wind shadow | Behind a wall or tree line the ground stays thinner for a stretch downwind; `Snow Wind Shadow` off gives an even rate | aurorian |
| Depth | `Max Snow Layers` 16 stacks a second block on a full one and stops at 16; 8 stops at one block; later storms add nothing to full columns | aurorian |
| Burial | Stand still in a full storm: Slowness II once the snow reaches your chest, the air bar drains once your head is under and you lose health but stop at 1 heart; digging with a hand or shovel frees you; creative and spectator are unaffected; `Enable Snow Burial` off does nothing | aurorian |
| After the storm | The snow stays; a torch beside a layer clears it with no drop; a shovel drops snowballs as vanilla; quit and reload changes nothing | aurorian |

## Void Breach ritual

Needs Twilight Forest, Thaumcraft, Thaumic Augmentation and Game Stages. Creative world first. Design: [twilightforest.md](twilightforest.md) (Void Breach).

1. An incomplete casing, or stone around the reactor, with Salis Mundus in hand does not cancel the click and a ready vanilla reactor arms normally.
2. Six `thebetweenlands:octine_block` around the reactor still runs the phlogiston ritual unchanged.
3. Six Void Metal blocks, no `voidmastery`: purple and gray refusal, Salis Mundus kept, the ritual does not start.
4. `Casing Block` and `Cap Block` changes work (new shell works, old one no longer does); an Octine or air value logs one warning and uses Void Metal.
5. With `voidmastery`, survival: one Salis Mundus spent, a 10-second charge (cave rumble, low portal roar, inward purple motes). Breaking a casing block at tick 100 fizzles with no fracture and the remaining blocks stay.
6. It works away from the Dark Tower (Overworld, and another dimension). It is refused inside The Emptiness and when TA's `DisableEmptinessDimension` is true, with nothing consumed.
7. Climax: the reactor and casing vanish, the player takes no blast damage, a fracture opens at the reactor and one opens on standable ground beside the Eldritch Spire; walking through works both ways.
8. The Fracture Locator points at the new fractures.
9. Eldritch Guardians spawn around the fractures as they do around TA's natural ones.
10. A second ritual near the same spire does not stack a fracture on the first.
11. Forced failure (for example the Emptiness cannot load): the Salis Mundus drops at the reactor and the shell stays.
12. A server restart during the charge forgets the ritual: the shell stays, the Salis Mundus is spent.
| Start a Void Breach or phlogiston charge, quit to title, load another world | No stale ritual, sound or drop in the new world | twilightforest |

## Infinity Blade

Creative world. Design: [weapon.md](weapon.md).

1. Startup log has no ghost-item warning for `infinity_sword` (the old scripts are deleted) and no error for `aqtweaks:infinity_blade`.
2. `/give @p aqtweaks:infinity_blade`: the animated texture cycles in hand and inventory (not the missing-model texture).
3. The tooltip shows 18 attack damage and 1.6 attack speed. Change `Attack Damage` in `aqtweaks_weapon.cfg` and re-equip: the number changes.
4. By default the sword is unbreakable: no durability bar, no damage after hits. Set `Unbreakable` false and durability reads out of 6000; changing `Durability` applies. Anvil repair works with the configured `Repair Item`; `none` disables it.
5. `Enable Default Recipe` false (default): no crafting-grid recipe appears in JEI. True (restart): 8 Nether Stars around a Diamond Sword craft it.
6. Rarity is Epic by default; add `aqtweaks:infinity_blade=LEGENDARY` to `Custom Item Rarities` in `aqtweaks_rarity.cfg` for Legendary gold.
7. Stamina treats it as a medium weapon (swing cost like other swords).

## Rarity overhaul

Creative world with Quality Tools, Metallurgy items and JEI. Design: [rarity.md](rarity.md).

1. Startup log has no `AQTweaks-Rarity` error. If it says it could not add the rarities or recolor, Legendary and Mythic show as Epic or vanilla colors stay; report it.
2. Tooltips: a native Uncommon item is green, Rare dark aqua, Epic light purple. The same colors show in the JEI hover tooltip. The hotbar name popup stays white.
3. An iron sword enchanted with Sharpness only is Uncommon (green); with Mending it is Rare (dark aqua); with a Very Rare enchantment it is Epic. A curse-only item keeps its vanilla tier. An enchanted book keeps its own rating.
4. A genuinely Rare, Epic or Legendary item with any enchantment keeps its tier (for example an Epic item with Sharpness stays Epic).
5. Quality Tools: reforge until a gold quality (Masterwork, Vorpal) appears: Legendary gold. Green or yellow quality: Uncommon. dark_aqua quality: Rare. Red, gray or dark_gray quality: tier unchanged. The `Quality:` line keeps its own color.
6. A Common item with a Very Rare enchantment and a gold quality is Legendary (highest trait wins, no stacking).
7. `Custom Item Rarities`: `minecraft:nether_star=LEGENDARY` gives a gold name; `minecraft:dragon_egg=MYTHIC` is a rainbow name in the tooltip and in the JEI hover; a config reload applies without a restart; the override wins even over an enchanted item.
8. `Show Rarity Subtitle` true adds one line under the name at every tier (and respects `Subtitle Visibility` and `Subtitle Style`).
9. A bad color code, enchantment line, quality line or override line logs one warning each and does not crash.
10. A long Mythic item name still wraps correctly with the rainbow.
11. **Hotbar name.** With `Hotbar Name Style=ALL_TIERS`, select an Uncommon, Rare, Epic and Legendary item: the popup above the hotbar shows each tier's color (replacing any color in the name, for example the Loot Chest pink); a Mythic item is the animated rainbow; Common stays white; a renamed item keeps italics. `MYTHIC_ONLY` colors only Mythic; `OFF` is vanilla white.
11. Crafting Rune names look unchanged. `Enable Rarity Overhaul` false restores vanilla colors after a restart.
12. Spark: no visible cost from `RarityOverrides.resolve` with many enchanted items in a chest view.
| `minecraft:golden_apple:1` and a damaged enchanted tool | Rarity of subtype items unchanged; damaged gear does not change tier | rarity |
| Blocking with a shield with Unyielding (Reskillable) | Knockback resistance holds; no per-tick attribute traffic | reskillable |
| Atum sandstorm with goggles or wildcard armor | Same protection as before; stepping behind a wall stops the push at once and the debuffs within half a second | client |

## Mana-Weave infusion

Needs Thaumcraft and Botania. Creative world, then survival checks. Design: [thaumcraft.md](thaumcraft.md) (Mana-Weave).

1. Thaumonomicon, Infusion tab: the "Mana-Weaving" entry sits left of Infusion Enchantment (it needs Theory of Infusion 2); its second page shows the recipe (the chestplate case).
2. Build 8 pedestals. Put a damaged iron chestplate in the middle and on the pedestals `botania:manasteelchest`, a Mana Tablet at 500,000 mana (`/give` then fill, or a pool), a Rune of Mana, Mana Pearl, Mana Diamond, Salis Mundus, two Thaumium Ingots. The matrix accepts. Swap the tablet for one with less mana, then a creative tablet: it does not accept. Swap the chestplate for a Manasteel chestplate as the central item: it does not accept.
3. Feed essentia; the infusion completes; the chestplate keeps its damage and enchants, gains the tooltip line, and the tablet and pedestal items are gone. Check the instability (9) reads as high and note the effect.
4. A bow or shield (no cousin) needs a Manasteel Block instead of the cousin. A Spartan longbow needs `spartanweaponryarcana:longbow_manasteel`. A hoe needs the block.
5. Wear the infused chestplate (damaged) with a charged Mana Tablet in the inventory: durability rises one point per tick and the tablet drains 140 per point. Empty tablet: no repair, no error.
6. Carry an infused pickaxe in the inventory: it repairs at 120 per point from any slot. An infused chestplate in the inventory (not worn) does not repair.
7. Mine with an infused pickaxe and mana in the inventory: durability does not drop and mana falls 60 per block. With no mana the tool wears normally. Same for armor hits (70 per point).
8. Quality Tools: the wear overlay on an infused item does not desync when mana pays for a hit.
9. The Spartan Manasteel items are expected to self-repair; if one does not, report it (it needs a separate fix).
10. `Mana Repair Cost Multiplier` 0.5 halves the drain; `Enable Mana Repair` false after a restart removes the recipe.
## Tartarite Paragon

Build, deploy, then in a creative world with a Tartarite item of each kind (`metallurgy:tartarite_*`) and the metal blocks (`/give` the block named in [paragon.md](paragon.md)).

| Check | Expect | Doc |
| --- | --- | --- |
| JEI shows the recipes | Searching a Tartarite item lists Metallurgy's Paragon and the aqtweaks ones: four blocks plus the item in the plus pattern, the output tooltip showing the trait | [paragon.md](paragon.md) |
| Craft each trait on a sword | Output keeps damage, enchantments and name; tooltip header `Paragon: <metal>` and one effect line | paragon |
| Item with Metallurgy's Paragon, or a boots/other item not in the recipe list | The aqtweaks recipe does not match | paragon |
| Second craft: same trait / other trait | Same trait: no match. Other trait: the item swaps and the old trait's line disappears | paragon |
| Aurorian Steel (enchanted Tartarite pickaxe, sword, helmet, hoe) | Tooltip shows the level `[n/max]`; mining, hitting, taking damage and tilling raise it; at the maximum an enchantment gains a level | paragon |
| Fiery sword; Octine sword | Fiery: target burns 15 s with flame particles. Octine: about a quarter of hits burn for 5 s. Fire-immune targets unaffected | paragon |
| Knightmetal sword on an armored mob / a bare mob; axe on both | Sword: +2 damage on armored only. Axe: +2 on unarmored only | paragon |
| Zanite pickaxe at full durability, then worn below 20 percent left | Mining speed rises in steps (x3 at the last tier); a Zanite sword hits harder as it wears; four Zanite armor pieces raise the armor bar by half a point per tier per piece and drop it when a piece is removed | paragon |
| Gravitite sword | The target rises about a block after the hit; a player target syncs without rubber banding | paragon |
| Gravitite pickaxe / axe / shovel on a harvestable block with air above | The block lifts as a floating block, 4 durability lost; chests, bedrock and a block under another block do nothing | paragon |
| Gravitite helmet, chestplate, leggings and boots together | A jump rises about 5 blocks; with one piece missing or a different trait among them it is a normal jump | paragon |
| `Disabled Traits` = `fiery` and restart | The Fiery recipes no longer match and an existing Fiery item does nothing | paragon |
| Server and client | No errors at startup from the recipe factory; a pack without a trait's mod loads without its recipes | paragon |

## Player homes

Build, deploy, then in a creative or survival world. `/aqhome info` and `/aqcomfort` show what the home sees.

| Check | Expect | Doc |
| --- | --- | --- |
| Sleep in a bed inside a closed two-storey house (bed downstairs, hearth and chair upstairs, open stair shaft), then `/aqhome info` | After a second or two: enclosed, a cell count in the hundreds, bounds covering both floors, you inside | comfort |
| `/aqcomfort` on the upper floor and on the lower floor | Same cozy score both places; furnishings from both floors count; the old scan alone would miss one floor | comfort |
| `/aqhome list` against `/chunksteward hotspots list` (source `home`); remove a home (set spawn elsewhere); restart the server | One home hotspot per home chunk including an offline owner's; the removed home loses its hotspot within a tick; homes are hotspots again after a restart with no bed change and no new `bed` hotspot at login; log shows "Reporting player homes to Chunk Steward" once | comfort |
| A two-storey house whose attic is reached only by a ladder filling the open block; sleep downstairs, `/aqhome rescan`, `/aqhome info` | The attic is inside the bounds and its cells count; a ladder up the outside of a wall does not make the outdoors part of the home | comfort |
| A ceiling trapdoor hatch to a small enclosed attic; `/aqhome rescan`, then `/aqhome portals` | A line for the hatch with a verdict and reason (sub-fill closed with N cells, rays, far side solid, ...) | comfort |
| The attic with the ceiling trapdoor (also reachable from a big hall through another door), `/aqhome rescan`, `/aqhome info` | The attic is in the cell count and bounds; `/aqhome portals` no longer says "far side is known outside space" for its hatch | comfort |
| Infuscolium ore and a steel dust (and the other alloy dusts) in a Thaumcraft Infernal Furnace | One ingot each; the ore sometimes also a nugget; with the gated-metals toggle off they are destroyed if no furnace recipe exists | thaumcraft |
| `/effect @p somnia:sleepy 120`, then `somnia:exhausted`, then `somnia:fading`; drain feathers and watch the refill while standing still, walking and fighting | Each tier refills slower in every pace (about 1.5x, 3x, 8x of the normal time per half-feather); returns to normal when the effect ends; off with `Enable Somnia Fatigue Regen Slowdown` false | stamina |
| Hold right-click on a Rustichromia hand crank; then hit a Dawnstone Anvil with the Tinker Hammer, tapping and holding | About 1 half-feather per 10 ticks while at it; refill is at the Active pace meanwhile; at empty the crank stops turning and the hammer stops hitting; items in and out of the anvil cost nothing; creative pays nothing | stamina |
| Place or remove a hearth or chair, wait about 5 seconds | `/aqhome info` shows a new version; `/aqcomfort` score moves | comfort |
| Break the roof or open the exterior door, wait for the rebuild | Info says box with a cell cap or unloaded reason; the home still works around the bed | comfort |
| Sleep in a bed on open ground or in a cave | Box fallback around the bed | comfort |
| Restart the world, walk back within 24 blocks | Home rebuilds on its own; before that `/aqhome list` shows it as not built | comfort |
| A second player sleeps in another bed inside the same house | `/aqhome list` shows both owners on one home; the second player scores the same cozy value | comfort |
| Set spawn elsewhere (another bed, or `/spawnpoint`) | The old home is removed; `/aqhome list` no longer shows it | comfort |
| Destroy the bed, then rest near the old home | After the next rebuild the home is dropped | comfort |
| Outside every home | Comfort works as before (25x5x25 scan, shell rays) | comfort |
| A house with closed doors between rooms, bed in one room, `/aqhome info` | Enclosed (not box); all rooms in the cell count; doors line says interior verdicts (rays or fill), none for the interior doors counted as outside | comfort |
| Leave the exterior door open (and closed), rebuild with `/aqhome rescan` | Same region either way; no box fallback; the exterior door is an exterior verdict (open air or rays) | comfort |
| An underground base: bed in a room, door onto a cave or tunnel, rescan | Room only; the door verdict is by fill (or rays) as exterior; a closed side room behind another door joins | comfort |
| A house with a flower bed or farm beside a window, `/aqcomfort` inside, then break the garden | Garden pieces count while it stands (nature, decoration) and the score drops when removed; blocks of the house are not counted twice | comfort |
| A starter house roofed and walled in stairs only (no listed structure blocks), `/aqcomfort` | A roof (and wall) structure piece shows with weight about 1.0; set `structure_stairs_weight` to 0 and reload, the roof falls to the unlisted weight | comfort |
| `structure:Home` as a Music Triggers structure trigger / an In Control `structure: home` spawn rule | True inside a home, false outside; village and other structure names behave as before. In Control path is untested in the pack: confirm | comfort |
| Spark with several players resting in one large home | No tick spikes beyond a short bump when a home rebuilds | comfort |

## Structure titles (Traveler's Titles)

Build, deploy, play with Traveler's Titles installed. Docs: [titles.md](titles.md).

| Check | Expect | Doc |
| --- | --- | --- |
| Sleep in a bed in a closed house, walk out and back in | On entering the home a title `<your name>'s Home` shows in the biome title's place, one line, no subtitle. Leaving and re-entering inside 10 s shows nothing; after 10 s it shows again | [titles.md](titles.md) |
| Stand in a player home next to a waystone | Only the home title shows: no Waystones title or sound before or after it. Leave waystone range and return later: the Waystones title shows. A village next to a waystone does not suppress it | [titles.md](titles.md) |
| Another player (or a second account) enters your home | They see `<your name>'s Home` | [titles.md](titles.md) |
| Set `Show Owner Name On Homes` to false (client), rejoin | The same title reads just "Home" | [titles.md](titles.md) |
| Walk into a village, a mineshaft, a Roguelike dungeon | "Village", "Abandoned Mineshaft", "Roguelike Dungeon" | [titles.md](titles.md) |
| Enter a structure while the biome title is on screen, and in a village with a Waystones gazebo | The biome and Waystones titles are cleared or not shown; only the structure title shows; the biome title can return after you leave and cross a biome border | [titles.md](titles.md) |
| Add an unknown name to `Structure Titles Extra Names` | A modded structure with that name shows a prettified title (or a lang entry if you add one) | [titles.md](titles.md) |
| Run without Traveler's Titles on the client | No crash, no error in the log, no title | [titles.md](titles.md) |
| Set `Structure Titles Enabled` false | No packets and no titles | [titles.md](titles.md) |
| New character logs in (CSG start gear given first) | The class menu opens within about 2 s; the player cannot move, be hurt, break blocks or open containers; chat works | [starter-classes.md](starter-classes.md) |
| Pick a class | Skills raised to the plan levels, the class perk unlocked (Reskillable tab), the kit replaces the inventory, the reveal panel lists levels, perk and gear; the Scholar has FIRSTSTEPS research done | [starter-classes.md](starter-classes.md) |
| Drink Tabula Rasa (`/give @p aqtweaks:tabula_rasa`) after buying skill levels and perks | After 32 ticks the player stays in place, skills are 1, perks gone, XP back for bought levels only, the menu opens with the reawakening text; the pick gives skills and perk but no kit and no gear section; the item is gone (kept in creative) | [starter-classes.md](starter-classes.md) |
| Lock on with DSS and spam attack with a dagger, a sword and a heavy weapon (iron Spartan) | Swings land only at each weapon's cooldown (about 8 / 14 / 20 ticks), no rapid weak hits; Sword Beam and other skills still work | [stamina.md](stamina.md) |
| Basic Technique level 5, 6-hit combo with each weapon | Combo survives the slow swings; hit 4 bonus is about 3 x 1.0 / 1.6 / 3.0 before armor; setting the multipliers to 1.0 restores stock DSS | [stamina.md](stamina.md) |
| Heavy weapon against armor 20 and 30 targets | Heavy hits do about 12 and 7 damage per second of the plan's table with 25% bypass; `Enable Armor Bypass` = false lowers it | [stamina.md](stamina.md) |
| Buy Weapon Tempo (Attack 24, Melee Efficiency), lock on, chain a combo | Combo hits 3, 6, 9 and 12 cost no stamina (feathers do not drop on them), and other hits from the 3rd on are sometimes free, more often at higher Basic Technique levels; no lock-on means no free hits; icon is the iron sword with five gold ticks | [reskillable.md](reskillable.md) |
| Stand still with empty stamina, then walk, then sprint (no perks) | Refill about 10 s (still or sneaking, after about 1.5 s), about 20 s walking, about 30 s while sprinting or climbing; stops being fast again as soon as you sprint | [stamina.md](stamina.md#regen-pace) |
| Swing a sword, stop, watch the bar | Refill stays slow for about 20 ticks plus the weapon's attack period after the last swing, then speeds up; taking a hit does not slow it | [stamina.md](stamina.md#regen-pace) |
| Use a caster gauntlet or eat while sneaking | Refill is the Moving rate (20), not Resting, for about 1 s after use; raising a shield stays at Moving | [stamina.md](stamina.md#regen-pace) |
| Drink Replenishment (amplifier 0), fight | Active refill is 15 ticks (double base); Resting and Moving unchanged; the old near-instant refill is gone | [stamina.md](stamina.md#regen-pace) |
| Rested tier III, walk and sprint | Moving 15, Active 15, Resting still 10; Moonfrost storm still slows refill | [comfort.md](comfort.md) |
| Buy Marathon Runner (Agility 16), sprint, then walk | Sprint costs 1 per second and refills 1 per second (net 0); walking refills at the Resting rate; sprint and jump costs are no longer reduced | [reskillable.md](reskillable.md) |
| Buy Cardio Master (Agility 24, Marathon Runner) and fight or climb | Active refill is the Moving rate (20) | [reskillable.md](reskillable.md) |
| Quit during the menu and log in again | The menu returns; inventory and skills unchanged; no second kit | [starter-classes.md](starter-classes.md) |
| Break `csg_kit` for one class, then `/aqclass reload` | That class is gone from the menu, the others work, the log names the reason | [starter-classes.md](starter-classes.md) |
| Empty the `classes` list, then `/aqclass reload` | No lockdown, no menu, an operator gets a red chat line when a new character joins | [starter-classes.md](starter-classes.md) |
| An existing character from before the module logs in | No menu, no lockdown | [starter-classes.md](starter-classes.md) |
| `/aqclass reset <player> confirm`, `skip`, `regrant`, `info` | Each does what the page says | [starter-classes.md](starter-classes.md) |

## Armor module
Needs a launch (early mixins). Universal Tweaks `[1] Armor Curve Toggle` must be `false`.
1. Log: no mixin injection failure for `mixins.aqtweaks.early.json` (`armor.*`).
2. Plain gear: a hit on iron versus diamond gives the same damage as before the takeover (curve unchanged).
3. `/summon minecraft:zombie ~ ~ ~ {ArmorItems:[{},{},{},{id:"minecraft:iron_helmet",Count:1,tag:{ench:[{id:0,lvl:4}]}}]}` hit by a skeleton or your own test: enchanted gear takes less than plain; protection IV iron gains less than protection IV on better gear.
4. Fire Protection only: reduces fire damage, not melee. Projectile Protection: arrows only.
5. Armor-bypassing hits (magic, potion of harming, fall): protection IV set takes about 16% off; Magic Protection IV set about 34% off a magic hit.
6. Defense skill armor is not multiplied; relog shows identical values; broken (low durability) armor protects less.
7. `Apply To Mobs` off: mob enchant bonus disappears.

## Gear stats

1. Deploy with `aqtweaks_gearstats.cfg` lists empty: run `/aqharvest dump` and confirm the tables match the previous dump (no-op baseline; only the Armor materials totals can differ, since missing pieces no longer count).
2. Add one line per list (a tool material, an armor material, one item), reload: the tooltip, the dump and the item bar show the new durability; a swing or a block break shows the new damage or speed; armor shows the new points and toughness.
3. Wear a damaged piece: the armor shown scales with remaining durability (degradation applies to the overridden value).
4. A tool that overrides its own damage or speed methods (Thaumcraft elemental, Botania terrasteel) still follows its entry.
5. With `Enable Gear Stat Overrides` false every item returns to its own mod's stats.
6. Band check: after `/aqharvest dump`, run `python scripts/check_gear_bands.py config/arcanaquesttweaks/harvest_audit.tsv`; it lists pickaxes outside their tier band and armor materials that differ from the plan's targets (`scripts/build_gear_cfg.py`, `scripts/apply_metallurgy_bands.py` hold the numbers).

## Doc drift check

Run `python scripts/doc_audit.py` (stdlib only, read-only). Expect `OK 0 hard findings`. It checks: every `docs/*.md` is linked from the README and every README link resolves; every class file named in a doc (written with its package path and .java suffix) exists (history and changelog are skipped); every `Mixin*` class and non-mixin class is named in some doc; every `mixins.aqtweaks*.json` appears in the docs and names no missing class; every `Mixin*` class is registered in a json; every `@Config.Name` appears in a doc (category objects and perk layouts excepted); the README `@Mod` dependency string equals the code. The last section, table row names that are not config keys, is informational (many rows are labels). A new config key, class or mixin json without a doc line fails the check: add the line, do not add an exclusion.

## After mixin / parent bumps

Re-read mixin targets ([compatibility-matrix.md](compatibility-matrix.md) upgrade check). RC version bumps: confirm `RayMatcher.cast` `@Overwrite` still matches.

## Stamina: hold-based mining and woodcutting (2026-11-20)

| Check | Expect | Doc |
| --- | --- | --- |
| Mine stone for 10 s with a wooden, an iron and an Efficiency V pick (full stamina) | About the same stamina per second for all three (1 half-feather every 15 ticks, plus the first at the start); clearly less per block for the fast pick | stamina |
| Tap one stone block and let go, many times | Each tap pays 1 | stamina |
| Hold the button across a meadow of tall grass and flowers | Each plant costs 1 half-feather (no per-second drain); with the Forager perk nothing | stamina |
| Chop one log and a 10-log tree with an axe, with and without Lumberjack | The tree takes about ten times as long as one log (Tree Chopper) and costs about one half-feather per 15 ticks of that hold; with Lumberjack half the time and half the cost; Gathering Efficiency bills every 20 ticks | stamina, reskillable |
| Empty the usable pool while wearing heavy armor, then keep mining | Mining Fatigue III starts once usable stamina (above the armor floor) is 3 half-feathers or fewer | stamina |
| Time one log with and without Lumberjack (client and server) | The perk shortens the dig on the client too; if it does not, the break-speed bonuses need the both-sides fix noted in the plan | reskillable |
| Perk screen | Forager (Farming 1,1, cost 1, needs Farming 4) and Heartwood (Gathering 3,2, cost 3, needs Gathering 16) show with their icons | reskillable |
| Hold a shield (offhand), no quiver, no Smart HUD items | The offhand slot is right of the hotbar; the left strip is empty | client |
| Shield + quiver + 5 Smart HUD items, then set `Smart HUD Wrap = false` | Wrap on: the slots that fit on the bottom row, the rest one row up right-aligned to it, both framed, counts correct; off: one row running off the edge. With no shield or quiver the single row is stock | client |
| Press F3+T with the Stoneborn Additions pack on and a Smart HUD item shown, single and wrapped rows | Smart HUD's frames use the Stoneborn stone-brick hotbar look with seamless joins; with the pack off the stock olive frames return | client |
| Boot the pack and load a world with Lycanites Mobs | Boot log has `Furnace recipes: removed 2 empty-input entries ...`; no yellow CraftTweaker warning about `tile.air` from `foods.zs`; JEI shows propolis -> hardened clay and veswax -> 6 sugar, and both smelt in a furnace | recipes |
| Shoot a villager, iron golem and a hostile mob with a Damage-lens mana blaster, then an Explosive-lens shot, in survival | Each turns on you (golem attacks, hostile mob approaches); kills give XP and player drops; damage amounts as before; your own Explosive blast still hurts you. A spreader with a Damage lens still hurts without aggro | combat |
| Sit on a bed while not tired (then again wearing armor with `Sleep With Armor` off) | One action-bar line, `You're not tired yet. Press SHIFT to get up.`, no overlap; SHIFT gets up. With armor and armor sleep off Somnia's own message shows and there is no seat. Riding a horse or boat still shows vanilla's hint | [somnia.md](somnia.md) |
| Carry a quiver with an empty offhand | The quiver sits right beside the hotbar, level with the hotbar slots (adjust `Quiver Bottom Offset` if not) | client |
| Offhand shield, quiver and a clock or compass (Smart HUD whitelist) | Offhand, then quiver, then Smart HUD slots, no overlap; remove the shield or quiver and the later ones move back toward the hotbar | client |
| Set `Offhand Slot Side = left` | Vanilla offhand side; quiver and Smart HUD back to their own configs | client |
| Run `/aqspawntable reload`, `dump`, `verify`, `check`, and `trace on` with `mob_heighttiers.json` active | `reload` reports rebuilt row count; `check` passes with 0 problems; `verify` shows only intended `mob_heighttiers.json` deltas against legacy `potentialspawn.json`; `goblin_feral` stops below Y 30; `zoataur` spawns T0/T2 mountains; `arachne` rare T2-T4; T4 Depths pool (`beholder`, `lobber`, `ancient_golem`, `magma_cube`, `ignibus`, `minotaur`, `flesh_lich`, `bone_knight`, `cobblestone_golem`) spawns below Y -30 across biomes | [spawning.md](spawning.md) |
| Spawn a Lycanites mob (`lobber`, `beholder`, `ignibus`, `zoataur`) in a buffed tier (T2-T4) and reload its chunk | Initial tick-1 `applyDynamicAttributes()` and chunk reload retain the buffed HP/damage/armor from `aqtweaks:statmods` instead of resetting to 1.0x `creatureStats` | [spawning.md](spawning.md) |
| Generate a fresh Roguelike dungeon, stand at a spawner, run `/aqtiles` (`Fix Orphaned Client Tile Entities` = true, `Chunk Resend Trace` may stay on) | `loadedTileEntityList 1, tickable 1` at that position (before the fix 5 and 5); one set of flame particles; breaking it stops them; the trace still logs replace lines | [rtg.md](rtg.md#doubled-tile-entities-on-the-client-fix-and-diagnostic) |
| `/summon thaumcraft:cultistleader` on a lava pool, in a fire patch, on magma or cactus, and in deep water (`Praetor Hazard Escape` = true) | The Praetor teleports to a safe spot within about a quarter second each time, with no target; not from a shallow puddle; combat blinks unaffected | [cultist-battlemage.md](cultist-battlemage.md) |
| Restart with `scripts/crafttweaker/depthsupdate_oredict.zs`; `/ct oredict oreIron`; break a Depths deepslate iron ore; right-click a Prospector pick near a deepslate diamond ore | The Depths ore is listed; the drop is Dynamic Raw Ores' raw iron (not `depthsupdate:raw_iron`); the pick outlines the diamond ore | [reskillable.md](reskillable.md) |
