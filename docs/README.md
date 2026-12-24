# Arcana Quest Tweaks — Architecture

This directory is the design and engineering spec for `aqtweaks` **1.12**. Read the index, then the module file for the system you are changing. Worldgen applies to **new chunks only**.

**Ops (reproduce / ship):** [compatibility-matrix.md](compatibility-matrix.md) · [build-and-release.md](build-and-release.md) · [verification.md](verification.md) · [changelog.md](changelog.md) · [history/2026-10-code-review-cleanup.md](history/2026-10-code-review-cleanup.md)

Mod: `aqtweaks`. Minecraft 1.12.2 / CleanroomMC / Forge. Stay on **1.12** unless asked to bump.

**Always compile as Java 21.** Gradle toolchain may be JDK 25, but `JavaCompile` must keep `options.release = 21` (class major 65). Do not emit Java 22+ bytecode. Mixin/Fugue will refuse class version 66+. Details: [build-and-release.md](build-and-release.md).

`aqtweaks` is a **tweak layer** for the **Arcana Quest pack**, not a standalone optional-mod product. The pack is expected to ship required parents (DEVBOX + `libs/`). If you need a parent class or method, **compile-hard** (`import` + jar on the classpath). Do not add `Reflect` wrappers just to avoid a compile dependency. If compile-hard gains nothing, keep `Loader.isModLoaded`. Mixin json `required: false` only skips that json at **load** if the jar is missing; it does not forbid compiling against it. Curse relations: [compatibility-matrix.md](compatibility-matrix.md#curseforge-relations-file-page).

Parent mods still own their systems. Tweaks listens to Forge events, calls public APIs (`FeathersHelper`, Thaumcraft warp caps, Bewitchment `Ritual`), or mixins parent methods when events are not enough. Vanilla members are called directly everywhere, including inside `remap = false` mixin bodies — see below.

## Module docs

Each file covers: what Tweaks changes, how the **parent mod** implements the feature, how Tweaks hooks it, algorithms, live config, files/mixins, and do-not-regress rules.

| Module | Parent mod(s) | Doc |
| --- | --- | --- |
| Questing | Better Questing Unofficial + Game Stages: the `aqtweaks:gamestage` task type | [questing.md](questing.md) |
| Stamina | Elenai Dodge 2 Extended, Grappling Hook, Dynamic Sword Skills, Embers, Reskillable, Simple Difficulty, Spartan Weaponry | [stamina.md](stamina.md) |
| Temperature | Simple Difficulty + optional Serene Seasons (greenhouse glass by registry name) | [temperature.md](temperature.md) |
| Armor | Vanilla (`CombatRules`, `EntityLivingBase`, `ItemStack`); replaces the Universal Tweaks armor curve: curve, relative enchants, bypass reduction, degradation | [armor.md](armor.md) |
| Reskillable | Reskillable + optional Effortless Building, Botania, Bewitchment, Astral, Embers, Simple Difficulty | [reskillable.md](reskillable.md) |
| Grimoire of Gaia | Grimoire of Gaia (`gaia`) | [grimoire-of-gaia.md](grimoire-of-gaia.md) |
| Thaumcraft | Thaumcraft 6 | [thaumcraft.md](thaumcraft.md) |
| Thaumcraft Additions | Thaumcraft 6 (new content owned by this pack: Shock and Aegis focus effects, Stun) | [thaumcraft-additions.md](thaumcraft-additions.md) |
| Wandering traders | Traders Backport (`traders`): dawn spawn per player home with rising chance (guaranteed), home-anchored spawn mixin, one-game-day life that also ends in unloaded chunks, owner notice | [traders.md](traders.md) |
| Gear stats | Vanilla `ItemStack` hooks for every mod's gear: durability, tool efficiency, attack damage and speed, armor and toughness overrides from `aqtweaks_gearstats.cfg` | [gear-stats.md](gear-stats.md) |
| Harvest audit | `/aqharvest dump`: live listing of tool / armor materials, tool harvest levels and block harvest requirements (read-only) | [harvest-audit.md](harvest-audit.md) |
| Crimson Battlemage | Thaumcraft 6 (four caster miniboss entities: library, casting, defence, blink and rift, phases, drops, Swarm Mage and Bombardier variants, and the Crimson Praetor ability layer; includes the tuning key reference) | [cultist-battlemage.md](cultist-battlemage.md) |
| Bewitchment | Bewitchment + Thaumcraft | [bewitchment.md](bewitchment.md) |
| Comfort | Vanilla + optional Thaumcraft, Simple Difficulty, Biomes O' Plenty; includes the player home areas (bed-anchored cached regions, `structure:home`, Hearthkeeper) | [comfort.md](comfort.md) |
| Structure titles | Traveler's Titles (client) + Roguelike Dungeons optional; server tracker is Tweaks-owned | [titles.md](titles.md) |
| Starter classes | Reskillable + CustomStartingGear; class perks in [reskillable.md](reskillable.md) | [starter-classes.md](starter-classes.md) |
| Combat | Crit rework, passive shield, dual wield (Spartan Weaponry, Dynamic Sword Skills, Reskillable optional) | [combat.md](combat.md) |
| Portal | Tweaks-owned (no parent) | [portal.md](portal.md) |
| Dynamic Stealth cost | Dynamic Stealth + FantasticLib | [dynamicstealth.md](dynamicstealth.md) |
| Twilight Forest | RandomPortals + Twilight Forest; Ley-Rupture hazard (`WarpMeter`, charging, overchanneling, updraft); Carminite phlogiston ritual (Thaumcraft, Game Stages, Betweenlands, ContentTweaker); Void Breach ritual (Thaumcraft, Thaumic Augmentation, Game Stages) | [twilightforest.md](twilightforest.md) |
| Aether | RandomPortals + The Aether (`aether_legacy`); wind gusts and lightning storms with shared `Stun` | [aether.md](aether.md) |
| Depths | Depths Update, YUNG's Better Caves, RTG, CoFH World, Recurrent Complex, optional Quark | [depths.md](depths.md) |
| RTG | Realistic Terrain Generation + vanilla `MapGenVillage` + Recurrent Complex + Astral / Bewitchment Cambion / Mystical World huts; spawn structure site (new worlds) | [rtg.md](rtg.md) |
| Village gen (pack pipeline) | Vanilla + RTG + Geographicraft + Recurrent Complex + Charm + Tweaks overlay | [villagegen_info.md](villagegen_info.md) |
| Client | Toughness Bar (optional), tooltip lines for non-Metallurgy tools, default world type (RTG), Atum underground fog, Comfort/Hazard HUDs & overlays | [client.md](client.md) |
| MineMenu | Vanilla client mouse grab (MineMenu, Reskillable, Hwyla screens) | [minemenu.md](minemenu.md) |
| Backpacks | Blocks Baubles' right-click equip of Wearable Backpacks backpacks (null inventory data crash) | [backpacks.md](backpacks.md) |
| Spawning | Vanilla `PotentialSpawns` + pack `mob_overworldspawntype.json` + shadow/decider/trace (`SpawnRules` & Stage 6 `Spawn Rules Decide` takeover) | [spawning.md](spawning.md) |
| Spawning rollout (In Control replacement) | Tweaks-read rule files + potential-spawn table; staged takeover | [spawn-tables-format.md](spawn-tables-format.md) (file format) · [spawning-rollout.md](spawning-rollout.md) (staged test runbook) · [spawning-handoff.md](spawning-handoff.md) (state and resume prompt) |
| Recipes | Forge `CraftingHelper` (Metallurgy / Spartan JSON) | [recipes.md](recipes.md) |
| Advancement | Animania Base (Farm / Extra addon JSON via Base handler) | [advancement.md](advancement.md) |
| FTB teams | Friendly fire protection, team-to-team relations (None/Ally/Enemy), relation notices (FTBLib mixin, team settings, Relations action) | [teams.md](teams.md) |
| Somnia | Somnia Refreshed (off-thread relight, 3-tier SMP Case A/B/C, Comfort & Warp Cleansing integration, wake camera fix) | [somnia.md](somnia.md) |
| Stats Keeper | Stats Keeper (`stats_keeper`) | [statskeeper.md](statskeeper.md) |
| Game Stages | Game Stages + Recipe Stages + Chisel | [gamestages.md](gamestages.md) |
| Patchouli | Patchouli inventory book tab (client) | [patchouli.md](patchouli.md) |
| Quality Tools | Quality Tools + Embers (Dawnstone) + Crafting Runes (registry names) | [qualitytools.md](qualitytools.md) |
| Better Mineshafts | YUNG’s Better Mineshafts + RTG locate | [bettermineshafts.md](bettermineshafts.md) |
| Simple Tomb | Simple Tomb death drop slot restore, displacement, Baubles, and admin backups | [simpletomb.md](simpletomb.md) |
| Server | Dedicated-server fixes for client-only calls in parents: GeographiCraft spawn salvage, `/mde tpx` Nether teleport | [server.md](server.md) |
| Paragon | Metallurgy Tartarite Paragon absorbing Aurorian Steel, Fiery, Octine, Knightmetal, Zanite, Gravitite (Aurorian, Twilight Forest, Betweenlands, Aether) | [paragon.md](paragon.md) |
| Additions (Weapon & Bosses) | Optional SauriaLib 3 (`geckolib3`) + Thaumcraft for `aqtweaks:nameless_vessel` and `aqtweaks:nameless_one`; Infinity Blade (`aqtweaks:infinity_blade`) has no parent | [weapon.md](weapon.md) |
| Rarity | Six-tier rarity colors, enchantment and Quality Tools rarity, config overrides, Mythic rainbow tooltip | [rarity.md](rarity.md) |
| Hazards | Shared server hazard timeline and event packet (Moonfrost is channel 0) | [hazards.md](hazards.md) |
| Nether | Lava spout events and withering ash clouds (hazard channels 1 and 2) | [nether.md](nether.md) |
| Aurorian | The Aurorian: fixed moonlit lighting and the Moonfrost storm (Elenai Dodge regen, Simple Difficulty effects) | [aurorian.md](aurorian.md) |
| Dimension hazards | Overview: Atum sandstorm, Aurorian Moonfrost, Nether spouts/ash, Aether gusts/lightning, Twilight Forest Ley-Rupture, Betweenlands decay, Beneath darkness hunt (Lycanites config) | [dimension-hazards.md](dimension-hazards.md) |
| Compatibility / jars | Compile vs mixin vs runtime vs copy script | [compatibility-matrix.md](compatibility-matrix.md) |
| Build / deploy | `gradlew build` vs `build_gradle.ps1` | [build-and-release.md](build-and-release.md) |
| Release smoke | Boot, optional absences, worldgen, stamina | [verification.md](verification.md) |

Astral surface shrines, Bewitchment Cambion houses, and Mystical World thatch huts are **not** separate modules. They are post-terrain structure settle/skip under [rtg.md](rtg.md). Ritual warp is [bewitchment.md](bewitchment.md). Cambion **worldgen** is RTG.

### Shared helpers (`util/`, `compat/`)

| Class | Use it for |
| --- | --- |
| `util/LogOnce` | `LogOnce.warn(site, t)` in a catch that falls back on purpose: the fallback stays, and the first failure of each call site logs one WARN with the stack. Use it wherever a fault is not expected (a parent API that is `required-after`, a vanilla call); a catch that is the normal path (a reflection probe for an optional class) gets a one-line comment instead. Thread-safe. |
| `util/AiTaskReport` | Used by `MixinEntityAITasks`: logs and resets an AI task that throws, instead of crashing the tick. |
| `compat/BaubleTypeNames` | Pure name match for the BaublesEX legacy bauble types (tested without Baubles). |
| `compat/crafttweaker/CTBewitchmentSpinningWheel` | CraftTweaker `mods.bewitchment.SpinningWheel` handler for the pack scripts. |

`weather/Wildcard` (case-insensitive registry-name match with `*` wildcards, no regex) is shared by the hazard gear lists, the Moonfrost and nether gas rules and the Twilight Forest arcane item classifier; see [hazards.md](hazards.md).

Shared helper `util/LogOnce` in worldgen: the silent fallbacks in RTG village worldgen (`VillageLandHelper`, `VillagePlate`, `VillageRelight`, `VillageRoadStamper`, `StructureAccess`, `StructureVillageOverlap`, `CommandAqVillage`), `depths/PrimerAccess` and `simpledifficulty/DynamicModifierInsulation` keep their fallback but log one WARN (with the stack) the first time each call site fails.

## How modules load

### `@Mod` vs real parents

`ArcanaQuestTweaks` declares:

`required-after:elenaidodge2;required-after:charm;after:incontrol;after:grimoireofgaia;after:thaumcraft;after:bewitchment;after:grapplemod;after:dynamicswordskills;after:baubles;after:embers;after:qualitytools;after:reskillable;after:effortlessbuilding;after:stats_keeper;after:randomportals;after:twilightforest;after:da;after:ee;after:aether_legacy;after:metallurgy;after:theaurorian;after:thebetweenlands;after:chisel;after:gamestages;after:recipestages;after:simpletomb;after:chunksteward;after:thaumicaugmentation;after:geckolib3;after:patchouli;before:ftblib`

That is **not** the full parent list. Soft parents that Tweaks mixins or events against, without `after:` / `required-after:`:

| Parent | Used by | If missing |
| --- | --- | --- |
| RTG, Depths Update, Better Caves, CoFH World, Recurrent Complex | Depths + RTG mixins in **required** `mixins.aqtweaks.json` (plus optional `mixins.aqtweaks.depthsupdate.json` for `HeightManager` cache) | Required json can fail apply; this pack always ships them |
| Astral Sorcery | Optional mixin json + village shrine handler | Mixin config `required: false`; handler not registered |
| Mystical World | Optional mixin json | No hut skip/settle |
| Dungeon Additions | Optional mixin json (`mixins.aqtweaks.da.json`) | No DA village overlap skip |
| Simple Difficulty, Biomes O' Plenty | Comfort potions / hot spring; Water Collector (SD mixins + bus handler); BOP optional mixin skips village water/quicksand lakes | Those benefits no-op; SD/BOP mixin json skipped; campfire neighbor mixin and crucible heat spoof are skipped with that json / when campfire block is absent (Thaumcraft still loads; unlit or missing campfire does not heat a crucible); vanilla water-lake skip still runs |
| Rustic | Iron Gut `FluidBooze.inebriate` | Mixin json skipped; tipsy applies as stock |
| Roguelike Dungeons Arcana | Thaumcraft dungeon warp via `isInsideStructure("RoguelikeDungeon")` | Dungeon exposure never matches |
| Reskillable | Per-level bonuses + stamina perk id lookup | Module not registered; stamina `hasUnlockable` no-ops |
| Effortless Building | Building skill place-reach / max blocks | Mixin json skipped; Building drip unused |
| InControl | Spawning layer filter + pack fill + structure BB cache (compile-hard min-distance and `StructureCache`) | Missing jar fails compile; pack always ships it |
| Animania | Advancement: skip Base world-load reload + Farm/Extra inject. Rancher clocks if Reskillable | Mixin json skipped; Animania advancements load as stock; no Rancher |
| YUNG’s Better Mineshafts | Locate pin + failed-entrance stub + Tweaks rate/spacing/Y | Mixin json skipped; stock BM Y=64 locate |
| Stats Keeper | Elixir of Vitality drink cancel at SK cap | Handler not registered; vanilla + SK consume/refuse as stock |
| RandomPortals + Twilight Forest | TF landing safety + grass pads | Landing handler not registered; RP mixin json skipped; stock RP 1:1 landings |
| Twilight Forest + Thaumcraft + Thaumic Augmentation + Game Stages | Carminite Reactor Void Breach ritual | `CarminiteReactorVoidBreachHandler` not registered; inactive reactor right-click stays Twilight Forest's |
| Twilight Forest + Thaumcraft + Game Stages + Betweenlands + ContentTweaker | Carminite Reactor phlogiston ritual | `CarminiteReactorRitualHandler` not registered; inactive reactor right-click stays Twilight Forest's |
| RandomPortals + Aether | Island landing | Handler not registered; mixin still compiles Aether types if RP json applies |
| Chisel + Game Stages + Recipe Stages | Chisel output gated on Recipe Stages | Mixin json skipped; stock Chisel; crafting-table stages unchanged |
| Quality Tools | Loot stamp, wear/Broken, Dawnstone runes | Optional json skipped; vanilla early mixins still apply (pack ships QT); handler not registered |
| Quark | Depths lower-cavern speleothem primer decor | Helper not called; +Y stock Quark unchanged; Deepslate columns/spikes still generate |
| Simple Tomb | Death drop origin slot restore + Baubles + admin backup | Module not registered; mixin json skipped; stock Simple Tomb behavior |
| Chunk Steward | Server tick headroom pacing (pacing/StewardPacing -> ChunkStewardAPI) for DeferredRelight and SomniaOptimizationHandler | StewardPacing.isPresent() false (or LinkageError caught on stale jar); falls back to unpaced fixed budgets |

#### Init (`CommonProxy` / `ClientProxy`)

**preInit**

- `ArcanaQuestTweaksConfig.normalizePinned()` — forces `DepthsModuleConfig.general.minWorldY` to `DEPTHS_FLOOR_Y` (`-64`) even if an instance cfg was hand-edited; `RarityModule.init()`.
- Register `SimpleNetworkWrapper` messages `0`–`20`: `0`–`2` (stamina climb/ledge/grapple, SERVER), `3` (prospector marks, CLIENT), `4` (temperature feather cap, CLIENT), `5`–`7` (Comfort status/catalog/placed, CLIENT), `8` (Moonfrost state, CLIENT), `9` (HazardEvent, CLIENT), `10` (SpoutTelegraph, CLIENT), `11` (AshCloud, CLIENT), `12` (AetherBoltTelegraph, CLIENT), `13` (LeyExposure, CLIENT), `14` (SplashTelegraph, CLIENT), `15` (AegisShield, CLIENT), `16` (StructureTitle, CLIENT), `17` (OpenStarterClassGui, CLIENT), `18` (SelectStarterClass, SERVER), `19` (StarterClassResult, CLIENT), `20` (StarterRevealDone, SERVER).
- `AdditionsConfigMigration.migrateLegacyWeaponConfig`, `ComfortConfigLoader.load`, `GaiaDamageConfig.load`, `SpawnTypeLists.load`, `SpawnStructureLists.load`, `SpawnParties.load`, `SpawnGroupCounts.load`, `PotentialSpawnTable.load`, `ConditionShadow.reload` from the Forge config directory.
- `PortalModule.preInit` (`ForgeChunkManager` callback); `ParagonModule.preInit`. Item/entity register via `RegistryEvent` (not init).
- `MapGenStructureIO.registerStructureComponent(VillagePieceVillagePlate.class, "AQTVillagePlate")` — **unconditional**. The Astral `AQTSmallShrine` piece is registered in init only if `astralsorcery` is loaded.
- If `reskillable`: `ReskillablePerkRegistry.preInit()` (Unlockable `RegistryEvent`).

**init (common)**

- First: `FurnaceRecipeRepair.run()` (removes empty-input furnace recipes, restores Lycanites propolis and veswax; [recipes.md](recipes.md)).
- Always: `PipelineContext.registerPreparer` (Chunk Steward API v3), `Hazards.Handler`, `ParagonModule.init()`, `StaminaModule`, `GaiaDamageHandler` (Gaia JSON bases), `StunHandler`, `ComfortSystemHandler`, `HomeEvents`, `StructureTitleTracker`, `RestedBonuses`, `VillageLandHelper.Events`, `NetherHazards.register()`.
- If `thaumcraft`: `ThaumcraftModule`, `ThaumcraftModule.enableVisBatterySubtypes()`, `StudiousModule.init()`, `ThaumcraftFocusHooks` (plus `warnNerfedHealFocus()`), `DeepCrystalGenerator.register()`, `ThaumAdditionsModule.init()`; plus `ManaRepairModule.init()` if `botania` is also loaded.
- If `bewitchment`: `BewitchmentRegistryHandler` (ritual wrap still no-ops unless Thaumcraft is also loaded; [bewitchment.md](bewitchment.md)).
- If `astralsorcery`: `VillageAstralSmallShrineHandler.register()` (structure piece id `AQTSmallShrine`).
- If `reskillable`: `ReskillableModule`, `RespiteHandler`, `PerkToggleEvents`, `PerkWishlist`, `StarterClassPerks`; `StarterModule.register()` if `customstartinggear`; `PerkStealth` if `dynamicstealth`.
- If `somnia`: `SomniaSleepHandler.init()`.
- If `stats_keeper`: `LifeElixirCapHandler` (elixir drink cancel at SK max health; level-up sound on a successful drink).
- If `randomportals` **and** `twilightforest`: `TfPortalLandingHandler` (TF dest biome/landmark/grass landing; [twilightforest.md](twilightforest.md)).
- If `twilightforest`, `thaumcraft`, `thaumicaugmentation`, and `gamestages`: `CarminiteReactorVoidBreachHandler` (Salis Mundus on a Void Metal-cased inactive reactor opens a permanent fracture pair to The Emptiness; [twilightforest.md](twilightforest.md)).
- If `twilightforest`, `thaumcraft`, `gamestages`, `thebetweenlands`, and `contenttweaker`: `CarminiteReactorRitualHandler` (Salis Mundus on an Octine-shelled inactive reactor; [twilightforest.md](twilightforest.md)).
- If `randomportals` **and** `aether_legacy`: `AetherPortalLandingHandler` (Aether island snap; [aether.md](aether.md)).
- If `reccomplex`: `RcStructureVillageOverlapHandler`.
- If `atum`: `AtumStormGameplayHandler`, `AtumWeatherSync`, `AtumSandHandler`.
- If `aether_legacy`: `AetherChannels.register()`.
- If `twilightforest`: `LeyChannels.register()`.
- If `theaurorian`: `HazardChannels.register(MoonfrostState.CHANNEL)`, `MoonfrostHandler`, `MoonfrostSnowHandler`.
- If `qualitytools`: `QualityToolsModule` (loot/drop stamp). `postInit` registers Dawnstone rune recipes when `embers` is also loaded. See [qualitytools.md](qualitytools.md).
- If `simpledifficulty`: `SimpleDifficultyModule`. Its constructor also registers `DynamicModifierInsulation` with `TemperatureRegistry` once (surface indoor insulation; see [temperature.md](temperature.md)).
- If `animania`: `AnimaniaModule`.
- Game Stages / Chisel: no bus handler (mixins only; [gamestages.md](gamestages.md)).
- If `simpletomb`: `SimpleTombModule`.

**init (client)**

- `ClientProxy.preInit` registers entity renderers: `EntityArcaneRift`, `EntityBedSeat` (Somnia), `GaiaDeepDwarfClient` (if `grimoireofgaia` + `enableDeepDwarf`), `BattlemageClient` (if `thaumcraft` + `enableBattlemage`), `NamelessBossClient` (if `geckolib3` + `thaumcraft`).
- `ClientProxy.init` registers: `StaminaModuleClient`, `DssSkillsGuiClient` (if `dynamicswordskills`), `BaublesMenuClient` (if `baubles`), `DepthsFogHandler`, `TravelersTitlesStructureHook` (if `travelerstitles`), `AtumFogHandler`/`AtumOutdoorDustEmitter`/`AtumSoundFilter` (if `atum`), `AurorianSnowEmitter`/`AurorianSoundFilter`/`AurorianFrostOverlay` (if `theaurorian`), `HazardDebugHud`, `SpoutEffects`/`SpoutTremor`/`AshCloudRenderer`/`AshFogHandler` (Nether), `AetherSquallClient`/`AetherBoltEffects`/`AetherStormWarning` (if `aether_legacy`), `ParagonTooltipHandler` (if `metallurgy`), `AegisClientState`/`AegisShieldRenderer` (if `thaumcraft` + `enableAegisFocus`), `ManaRepairTooltipHandler` (if `thaumcraft` + `botania`), `LeyRuptureClient`/`LeyRuptureVignette` (if `twilightforest`), `RarityTooltipHandler`, `ClientModule`, `GuiMouseGrab`, `ProspectorOutline`, `ComfortHud`, `ComfortTooltips`, `ComfortToggleButton`, `PerkToggleClient` (if `reskillable`), `PatchouliInventoryTabHandler` (if `patchouli`). Item models register on `ModelRegistryEvent`.

**postInit, loadComplete, serverStarting, serverStopping**

- `postInit`: disables `effortlessbuilding:reach_upgrade1..3` creative tabs if `disableReachUpgradeItems`, calls `QualityToolsModule.postInit()`, enables `SpawnLayerFilter.enableStructureExemption()` and registers `ConditionShadow`, `RuleShadow`, `SpawnRuleDecider`, `SpawnTraceHandler` when `incontrol` is loaded, and always registers `SpawnLayerFilter`.
- `loadComplete`: `ChannelErrorLogger.installAll()` and `HazardGearAudit.run()`.
- `serverStarting`: `/aqvillage`, `/aqnether` (`CommandNetherHazard`), `/aqaether` (`CommandAetherSquall`, if `aether_legacy`), `/aqley` (`CommandLeyRupture`, if `twilightforest`), `/aqlight` (`CommandAqLight`), `/aqspawntable` (`CommandAqSpawnTable`), `/aqcomfort`, `/aqhome`, `/aqclass` (`CommandAqClass`, if `reskillable` + `customstartinggear`), `/aqtomb` (`CommandAqTomb`, if `simpletomb`), `/aqaurorian` (`CommandAurorianWeather`, if `theaurorian`).
- `serverStopping`: flushes `PasteRelightQueue.flushAll()` and `RtgLightFixQueue.flushAll()`.

### MixinBooter: early vs late

Vanilla `World`, `MobSpawnerBaseLogic`, `TileEntityLockableLoot`, `ItemStack`, `BlockCrops`, `ChunkProviderServer`, `PlayerInteractionManager`, client `Minecraft`, client `ChunkProviderClient`, and `GuiIngameForge` are already loaded when late mixins prepare. Any new mixin on one of these goes in **`mixins.aqtweaks.early.json`**:

- **Client:** `client.MixinItemHighlightTip` (`Item.getHighlightTip`, hotbar name by rarity, [rarity.md](rarity.md)), `MixinMinecraftMouseGrab` (`displayGuiScreen`), `thaumcraft.MixinGuiIngameForgeRunicShield` (`GuiIngameForge.renderHealth`), `hud.MixinGuiIngameOffhandSide` (`GuiIngame.renderHotbar`, offhand slot to the right; [client.md](client.md#hotbar-side)), `somnia.MixinNetHandlerPlayClientBedSeat` (`NetHandlerPlayClient.handleSetPassengers`, one action-bar line on the bed seat; [somnia.md](somnia.md)). `client.MixinChunkProviderClientOrphanTiles` (`ChunkProviderClient.loadChunk` HEAD, drops the replaced chunk's tile entities; [rtg.md](rtg.md#doubled-tile-entities-on-the-client-fix-and-diagnostic)). Common: `explosion.MixinExplosionBurstOwner` (`Explosion.getExplosivePlacedBy`, a Botania mana burst's shooter is credited; [reskillable.md](reskillable.md)).
- **Common:** `MixinWorldRiftLight`, `MixinWorldProviderDrySpawn` (dry player spawn, [server.md](server.md#dry-world-spawn)), `MixinWorldFixedSkylight` (Aurorian sky-light fix), `MixinWorldCheckLight`, `lighting.MixinChunkBulkRelight`, `lighting.MixinChunkGapRecheck`, `lighting.MixinChunkPopulateLight`, `lighting.MixinTemplateBulkRelight`, `MixinBlockRiftLight`, `MixinMobSpawnerBaseLogic`, `MixinTileEntityLockableLoot`, `MixinItemStackQualityDurability`, `MixinItemStackDurability`, `MixinItemStackRarity`, `MixinItemRarity`, `MixinItemHarvestLevel`, `MixinItemToolHarvestLevel` ([harvest-audit.md](harvest-audit.md)), `MixinBlockCropsSeed`, `MixinEntityCreeperPowered`, `armor.MixinEntityLivingBaseArmor`, `armor.MixinCombatRulesArmor`, `armor.MixinItemStackArmorDegradation` ([armor.md](armor.md)), `gear.MixinItemStackGearStats`, `gear.AccessorItemTool` ([gear-stats.md](gear-stats.md)), `MixinTileEntityEndGateway` (End gateway use grants `ee_end_gateway`, [gamestages.md](gamestages.md)), `MixinChunkProviderServerHome` ([comfort.md](comfort.md#player-homes)), `MixinPlayerInteractionManagerMining` ([stamina.md](stamina.md#mining--herbalism)).

Charm village paste (`mixins.aqtweaks.charm.json`, `required: true`) is on the same jar `MixinConfigs` so Charm `ASMHooks` is mixed before Charm’s transformer defines it. MixinBooter 11 reads `MixinConfigs` from the jar manifest (set in `build.gradle`). Do not register these json files from `AQTweaksLateMixinLoader`. Missing either fails load. Charm is `@Mod required-after` (Curse / pack prerequisite).

### MixinBooter late loader

`AQTweaksLateMixinLoader` returns these 45 configs (MixinBooter / Fugue). Charm paste is **not** here — it is on jar `MixinConfigs` with the early json. Its `shouldMixinConfigQueue(String)` override gates 11 configs conditionally when their target parent mod is loaded (`geographicraft`, `atum`, `theaurorian`, `dsurround`, `mdecore`, `solcarrot`, `travelerstitles`, `spartanweaponry`, `smarthud`, `reskillable`, `lycanitesmobs`); other late configs rely on `required: false` alone.

| File | `required` | Module | If parent jar missing |
| --- | --- | --- | --- |
| `mixins.aqtweaks.json` | **true** | Depths, RTG villages, Recipes, Nether ash fog | Load fails |
| `mixins.aqtweaks.vanilla.json` | **true** | Vanilla-only: `AccessorMapGenBase`, `AccessorMapGenStructure`, `AccessorMapGenVillage`, `AccessorStructureComponent`, `AccessorVillageStart`, `AccessorChunk`, `AccessorChunkProviderServer`, `InvokerStructureStart`, `MixinEntityAITasks` (logs & resets AI task NPEs via `util/AiTaskReport`), `MixinEntityGhastAIFireballAttack` | Load fails |
| `mixins.aqtweaks.grapple.json` | false | Stamina | Skip |
| `mixins.aqtweaks.dss.json` | false | Stamina (incl. `MixinCombo`, `MixinDSSCombatEvents`, client `MixinDSSClientEvents`) | Skip |
| `mixins.aqtweaks.elenaidodge.json` | false | Stamina feather colors + armor tooltip weight | Skip |
| `mixins.aqtweaks.baubles.json` | false | MineMenu + Thaumcraft ring models (client); BaublesEX custom slot type fallback (common; `BaubleTypeNames` is the pure name matching for it) | Skip |
| `mixins.aqtweaks.toughnessbar.json` | false | Client HUD | Skip |
| `mixins.aqtweaks.astral.json` | false | RTG shrines + Reskillable Astromancer altar + Cave Illuminator below Y 0 ([depths.md](depths.md)) | Skip |
| `mixins.aqtweaks.bewitchment.json` | false | RTG Cambion + circle/menhir/wickerman; Reskillable Witch drain/Hearth/Stitch | Skip |
| `mixins.aqtweaks.mysticalworld.json` | false | RTG Mystical huts | Skip |
| `mixins.aqtweaks.biomesoplenty.json` | false | RTG BOP water/quicksand village skip | Skip |
| `mixins.aqtweaks.da.json` | false | RTG Dungeon Additions village overlap skip | Skip |
| `mixins.aqtweaks.atum.json` | **true** when queued | Atum fog (client), pyramid plateau, `/atumweather` warning (`MixinAtumWeatherCommand`), forced storm duration & sand-loop switch (`MixinWorldProviderAtum`). Queued only if `atum` is loaded | Not queued |
| `mixins.aqtweaks.aurorian.json` | false | The Aurorian: fixed moon phase and celestial angle (`MixinAurorianWorldProvider`). Queued only if `theaurorian` is loaded | Not queued |
| `mixins.aqtweaks.depthsupdate.json` | false | Depths: `MixinHeightManager` dimension-indexed `HeightCache` for `HeightManager.get(int)` and `isExtended(int)` | Skip |
| `mixins.aqtweaks.gaia.json` | false | Grimoire of Gaia drop pierce + recast bolts/bombs + Deathword ranged | Skip |
| `mixins.aqtweaks.effortlessbuilding.json` | false | Reskillable Building EB place reach + max blocks | Skip |
| `mixins.aqtweaks.thaumcraft.json` | false | Thaumcraft focus HP magic flag + Heal scale + runic shielding HUD + Infernal Furnace gated metals + Vis Battery drops + `m_deepdown` depth (`MixinConfigResearchDeepDown`) | Skip |
| `mixins.aqtweaks.animania.json` | false | Advancement: cancel Animania `onWorldLoad` | Skip |
| `mixins.aqtweaks.somnia.json` | false | Somnia: chunk light fix, 3-tier SMP sleep (Case A/B/C), Case B 2x time, fatigue tuning, chat notifications & wake camera fix | Skip |
| `mixins.aqtweaks.incontrol.json` | false | Spawning: `MixinInControlPotentialSpawns`, `MixinInControlSpawnRules` (Stage 6 takeover), `MixinPotentialSpawnRuleIndex`, `MixinStructureCache`, `MixinStructureCacheHome` | Skip |
| `mixins.aqtweaks.lycanitesmobs.json` | false | Spawning: `MixinBaseCreatureEntity` re-applies `aqtweaks:statmods` after `applyDynamicAttributes` ([spawning.md](spawning.md)). Queued only if `lycanitesmobs` is loaded | Not queued |
| `mixins.aqtweaks.thaumcraftfix.json` | false | Thaumcraft discovery flags: `MixinCommonEventHandler` on ThaumcraftFix (scorching desert rule, deep-down depth); the Thaumcraft half is `MixinConfigResearchDeepDown` in `mixins.aqtweaks.thaumcraft.json` ([thaumcraft.md](thaumcraft.md)). Queued only if `thaumcraftfix` and `thaumcraft` are loaded | Not queued |
| `mixins.aqtweaks.traders.json` | false | Wandering traders: `MixinWanderingTraderSpawner` anchors scheduler spawns on the home bed ([traders.md](traders.md)). Queued only if `traders` is loaded | Not queued |
| `mixins.aqtweaks.bettermineshafts.json` | false | Better Mineshafts locate pin + entrance stub + Tweaks placement + RTG 9 mineshaft paste hook (`MixinChunkGeneratorRTGMineshaftPaste`) | Skip |
| `mixins.aqtweaks.randomportals.json` | false | TF grass pad + Aether island pad on RP generate | Skip |
| `mixins.aqtweaks.chisel.json` | false | Game Stages: Chisel GUI + `canChisel` | Skip |
| `mixins.aqtweaks.recipestages.json` | false | Game Stages: capture `setRecipeStage` | Skip |
| `mixins.aqtweaks.qualitytools.json` | false | Quality Tools living-update skip, reforge base, Dawnstone mismatch | Skip |
| `mixins.aqtweaks.simpledifficulty.json` | false | Reskillable Water Collector + Cinder/Astral temp clamp + campfire neighbor notify + boat position lift (`MixinWorldUtil`) | Skip |
| `mixins.aqtweaks.playerrevive.json` | false | Reskillable Fast Revive | Skip |
| `mixins.aqtweaks.rustic.json` | false | Reskillable Iron Gut | Skip |
| `mixins.aqtweaks.botania.json` | false | Reskillable Druid mana thrift + Grove | Skip |
| `mixins.aqtweaks.embers.json` | false | Reskillable Artificer Ember thrift + Foundry Pulse | Skip |
| `mixins.aqtweaks.prospectus.json` | false | Reskillable Prospector pick accuracy + ore outline | Skip |
| `mixins.aqtweaks.sereneseasons.json` | false | `MixinSSCommand`: `/ss setseason <TAB>` lists sub-seasons without null NPE | Skip |
| `mixins.aqtweaks.treechopper.json` | false | Reskillable harvest perks on Tree Chopper trees (`MixinTreeHandler`) | Skip |
| `mixins.aqtweaks.simpletomb.json` | false | Simple Tomb: origin slot mapping + Baubles + non-destructive restore | Skip |
| `mixins.aqtweaks.libraryex.json` | false | `MixinEntityHelper`: synchronize `ENTITY_RESOURCE_LOCATION_CACHE` lookup | Skip |
| `mixins.aqtweaks.geographicraft.json` | false | Server: `MixinDimensionManager` redirects client-only `Biome.getBiomeName` ([server.md](server.md)). Queued only if `geographicraft` is loaded | Not queued |
| `mixins.aqtweaks.dsurround.json` | false | Dynamic Surroundings fog & weather hooks. Queued only if `dsurround` is loaded | Not queued |
| `mixins.aqtweaks.mdecore.json` | false | Server: `MixinTeleportHelper` fixes `/mde tpx` teleport crash and Nether bedrock displacement ([server.md](server.md)). Queued only if `mdecore` is loaded | Not queued |
| `mixins.aqtweaks.solcarrot.json` | false | SolCarrot: client removes `ConfigInfoPage`, filters JEI-hidden foods, and renders the Elenai feather icon + `x/10` on `StatListPage` ([stamina.md](stamina.md)). Queued only if `solcarrot` is loaded | Not queued |
| `mixins.aqtweaks.reskillable.json` | false | Perk toggling in the skill screen: `MixinGuiSkillInfo` (client, `remap = false`, SRG `func_73864_a` click hook, icon and tooltip redirects). Queued only if `reskillable` is loaded | Not queued |
| `mixins.aqtweaks.travelerstitles.json` | false | Structure titles: `MixinTitleRenderManagerStructure`. Queued only if `travelerstitles` is loaded | Not queued |
| `mixins.aqtweaks.spartanweaponry.json` | false | Client `MixinHudQuiverAmmo`: quiver HUD right of the hotbar ([client.md](client.md#hotbar-side)). Queued only if `spartanweaponry` is loaded | Not queued |
| `mixins.aqtweaks.smarthud.json` | false | Client `MixinSmartHudSlotRenderer`: Smart HUD slots on the right, moved out by the offhand and quiver ([client.md](client.md#hotbar-side)). Queued only if `smarthud` is loaded | Not queued |
| `mixins.aqtweaks.arcanearchives.json` | false | `MixinGCTRecipe`, `MixinGCTOutputSlot`: Gem Cutter's Table stage gate, string target ([gamestages.md](gamestages.md)). Queued only if `arcanearchives` and `gamestages` are loaded | Not queued |
| `mixins.aqtweaks.betweenlandsfurnace.json` | false | `MixinTileEntityAbstractBLFurnace`: Sulfur, Dual Sulfur and Draeton furnaces smelt Syrmorite and Octine, string target ([thaumcraft.md](thaumcraft.md)). Queued only if `thebetweenlands` is loaded | Not queued |
| `mixins.aqtweaks.twilightforest.json` | false | `MixinTFCommonProxy`, `MixinTFClientProxy`, `MixinStructureClearedTrigger`, `MixinTrophyPedestalTrigger`: Twilight Forest advancement aliases and progress triggers ([gamestages.md](gamestages.md)). Queued only if `twilightforest` and `gamestages` are loaded | Not queued |
| `mixins.aqtweaks.ee.json` | false | `MixinEeCommonProxy`, `MixinEeClientProxy`: End Expansion advancement aliases ([gamestages.md](gamestages.md)). Queued only if `ee` and `gamestages` are loaded | Not queued |
| `mixins.aqtweaks.dastages.json` | false | `MixinDaCommonProxy`, `MixinDaClientProxy`: Dungeon Additions advancement aliases ([gamestages.md](gamestages.md)). Queued only if `da` and `gamestages` are loaded | Not queued |
| `mixins.aqtweaks.patchouli.json` | false | `MixinClientAdvancements` (client): `gamestage:` and aliased advancements in Patchouli entries ([patchouli.md](patchouli.md)). Queued only if `patchouli` and `gamestages` are loaded | Not queued |

`mixins.aqtweaks.json` contents (package `com.apocollis.aqtweaks.mixin`):

- Client: `MixinRenderGlobal` (Depths hide sky), `MixinGuiCreateWorld`, `MixinEntityRendererLight` (Dark Vision lightmap lift on `updateLightmap`; [reskillable.md](reskillable.md)), `MixinEntityRendererFog` (Nether ash fog). (MineMenu mouse look suppression is handled by `GuiMouseGrab` subscribing to Cleanroom's `MouseTurnEvent`; [minemenu.md](minemenu.md)).
- Common: `depthsupdate.MixinDepthsCaveNoiseGenerator`, `cofh.MixinDistributionUniform`, `reccomplex.MixinRayMatcher`, `reccomplex.MixinGenericVillageCreationHandler`, Better Caves / RTG village mixins listed in [depths.md](depths.md) and [rtg.md](rtg.md), `MixinStructureVillagePieces`, `MixinStructureStartVillagePaste`, `MixinWorldGenLakes`, `MixinMapGenVillageInside/Spawn/Start/World`, `MixinCraftingHelperFindFiles`, `MixinWorldEntitySpawner`. Charm paste: `mixins.aqtweaks.charm.json` on jar `MixinConfigs`. The Depths Y 0-4 seam pass is `SeamReinforcer`, called from `MixinChunkGeneratorRTG` at RETURN of `generateChunk`.

Two mixins target `ChunkGeneratorRTG` in that required json. Their order comes from injection points, not from this list:

1. `MixinChunkGeneratorRTG` — Depths Deepslate fill at **TAIL** of `generateTerrain` (Y -64..-1, not Y=0).
2. `MixinChunkGeneratorRTGVillage` — layout-first + flatten `landscape.noise` **before** `generateTerrain`.

Safe sequence: flatten noise → RTG carves 0–255 → fill sub-zero solid. Do not conflate the two mixins.

### Config files (`config/arcanaquesttweaks/`)

Forge `@Config` on nested classes in `ArcanaQuestTweaksConfig` (plus JSON configs listed below).

| File | Class |
| --- | --- |
| `aqtweaks_stamina.cfg` | `StaminaModuleConfig` |
| `aqtweaks_titles.cfg` | `StructureTitlesConfig` |
| `aqtweaks_client.cfg` | `ClientModuleConfig` |
| `aqtweaks_atum.cfg` | `AtumModuleConfig` |
| `aqtweaks_aurorian.cfg` | `AurorianModuleConfig` |
| `aqtweaks_somnia.cfg` | `SomniaModuleConfig` |
| `aqtweaks_grimoireofgaia.cfg` | `GrimoireOfGaiaConfig` |
| `aqtweaks_thaumadditions.cfg` | `ThaumAdditionsConfig` |
| `aqtweaks_dss.cfg` | `DssWeaponConfig` |
| `aqtweaks_battlemage.cfg` | `BattlemageConfig` |
| `aqtweaks_thaumcraft.cfg` | `ThaumcraftConfig` |
| `aqtweaks_bewitchment.cfg` | `BewitchmentConfig` |
| `aqtweaks_depths.cfg` | `DepthsModuleConfig` |
| `aqtweaks_rtg.cfg` | `RtgModuleConfig` |
| `aqtweaks_portal.cfg` | `PortalModuleConfig` |
| `aqtweaks_twilightforest.cfg` | `TwilightForestModuleConfig` |
| `aqtweaks_aether.cfg` | `AetherModuleConfig` |
| `aqtweaks_hazard_gear.cfg` | `HazardGearConfig` |
| `aqtweaks_qualitytools.cfg` | `QualityToolsModuleConfig` |
| `aqtweaks_statskeeper.cfg` | `StatsKeeperModuleConfig` |
| `aqtweaks_betweenlands.cfg` | `BetweenlandsFurnaceConfig` |
| `aqtweaks_gamestages.cfg` | `GameStagesModuleConfig` |
| `aqtweaks_gearstats.cfg` | `GearStatsModuleConfig` |
| `aqtweaks_harvest.cfg` | `HarvestModuleConfig` |
| `aqtweaks_spawning.cfg` | `SpawningModuleConfig` |
| `aqtweaks_reskillable.cfg` | `ReskillableModuleConfig` |
| `aqtweaks_patchouli.cfg` | `PatchouliModuleConfig` |
| `aqtweaks_bettermineshafts.cfg` | `BetterMineshaftsModuleConfig` |
| `aqtweaks_dynamicstealth.cfg` | `DynamicStealthPerfConfig` |
| `aqtweaks_minemenu.cfg` | `MineMenuModuleConfig` |
| `aqtweaks_backpacks.cfg` | `BackpacksModuleConfig` |
| `aqtweaks_nether.cfg` | `NetherModuleConfig` |
| `aqtweaks_paragon.cfg` | `ParagonModuleConfig` |
| `aqtweaks_additions.cfg` | `AdditionsModuleConfig` |
| `aqtweaks_rarity.cfg` | `RarityModuleConfig` |
| `gaia_mob_damage.json` | `GaiaDamageConfig` (not `@Config`) |
| `aqtweaks_comfort_settings.json` | `ComfortConfigLoader` (not `@Config`) |
| `aqtweaks_starter_classes.json` | `StarterClassRegistry` / `StarterSettings` (not `@Config`) |
| `cultist_battlemages.json` | `FocusLibrary` / `LibraryMigration` (not `@Config`) |
