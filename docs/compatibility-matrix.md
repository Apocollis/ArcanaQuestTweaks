# Compatibility matrix (1.9)

Last updated: 2026-10-19.

This is the compile / mixin-apply / runtime contract. Module behavior lives in the per-module docs. Do not treat “required vs optional” as one bit.

Gradle compiles **every jar in `libs/`** (`fileTree`). Those jars are **gitignored** (`lib/`, `libs/`, `*.jar` except `gradle/wrapper/gradle-wrapper.jar`). There is **no hash pin** yet. `build_gradle.ps1` copies only a subset from DEVBOX and **skips missing files**. A green build can still be the wrong set. See [build-and-release.md](build-and-release.md).

`libs/` must hold **only** jars listed in the Parents table below. An unlisted jar silently joins the compile classpath and lets code import a parent this contract never promised. `build_gradle.ps1` deletes the stale names it knows about on every run; anything else that turns up in `libs/` has to be removed by hand.

## Role columns

| Role | Meaning |
| --- | --- |
| `@Mod` | `required-after` / `after` / omitted on `ArcanaQuestTweaks` |
| Mixin apply | Late json `required: true` → missing target **crashes load**. `required: false` → skip that json |
| Compile | Java `import` of parent types (or mixin class target). String `@Mixin(targets = "...")` does **not** need the jar to compile |
| Runtime | `Loader.isModLoaded`, potion/registry lookup, or class-name prefix. Missing → feature no-ops (unless mixin apply already crashed) |
| Copy | Listed in `build_gradle.ps1` `$deps` (copy **if** the file exists in DEVBOX `mods`) |

## CurseForge relations (file page)

Compile-hard = Java `import` or a mixin **class** target (not a string target). Set those as relations on the Tweaks Curse file so the launcher can pull the right mods. **Required** here means Forge `@Mod required-after` (Tweaks refuses to load). Everything else compile-hard is **Optional** on Curse unless you choose to mark the worldgen stack Required too — missing RTG / Depths / Better Caves / CoFH World / Recurrent Complex still **crashes mixin apply**.

Do **not** list string-target / structure-name parents as compile dependencies.

### Required

| Curse / modid | Why |
| --- | --- |
| Elenai Dodge 2 **Extended** (`elenaidodge2`) | Stamina `FeathersHelper` |
| Charm (`charm`) | Village paste `ASMHooks` |

Use Extended 1.1.3, not Elenai 1.1.0.

### Optional (compile-hard)

| Curse / modid | Why |
| --- | --- |
| Thaumic Augmentation (`thaumicaugmentation`) | Void Breach ritual (`EntityDimensionalFracture`, `FractureUtils`, `CapabilityFractureLocations`, `FractureLocatorSearchManager`, `ChunkGeneratorEmptiness`, `TADimensions`) |
| Botania (`botania`) | Druid / Mana Veil compile; Mana-Weave infusion (`ManaItemHandler`, `ItemManaTablet`, `IManaUsingItem`) |
| Embers (`embers`) | Dawnstone rune recipes + Artificer mixins |
| Dynamic Sword Skills + Sword Skills API (`dynamicswordskills`) | Skill / sword-beam mixins |
| Grappling Hook (`grapplemod`) | `GrappleHelper`, `GrappleClientInput`, motor Ember mixin |
| Open Glider (`openglider`) | `OpenGliderHelper` |
| Waystones (`waystones`) | `WaystoneBridge` village gazebo relocate |
| Tree Chopper (`treechopper`) | `MixinTreeHandler` (felling player for harvest perks) |
| Reskillable (`reskillable`) | Per-level bonuses |
| Effortless Building (`effortlessbuilding`) | Building reach |
| Simple Difficulty (`simpledifficulty`) | Canteen / thirst util mixins, campfire neighbor mixin, `WorldUtil` boat lift, dynamic insulation modifier |
| Grimoire of Gaia (`grimoireofgaia`) | Entity / projectile mixins |
| Thaumcraft (`thaumcraft`) | Focus / caster mixins, runic shielding HUD |
| Thaumic Tweaker (`thaumictweaker`) | Runic shielding HUD |
| Rustic (`rustic`) | Iron Gut `FluidBooze` |
| Bewitchment (`bewitchment`) | Ritual, Cambion, spinning wheel |
| CraftTweaker (`crafttweaker`) | Zen spinning-wheel |
| Realistic Terrain Generation (`rtg`) | Required mixin json |
| Depths Update (`depthsupdate`) | Required mixin json + optional `mixins.aqtweaks.depthsupdate.json` (`HeightManager` cache) |
| YUNG’s Better Caves (`bettercaves`) | Required mixin json |
| CoFH World (`cofhworld`) | Required mixin json |
| Recurrent Complex (`reccomplex`) | Required mixin json (needs IvToolkit at runtime; not a Tweaks `import`) |
| Astral Sorcery (`astralsorcery`) | Shrine mixins |
| Mystical World (`mysticalworld`) | Hut mixins |
| InControl (`incontrol`) | `StructureCache` / spawn distances (nested McJtyTools is **not** a Curse project) |
| Animania Base (`animania`) | Advancement + Rancher (Farm addon jar is not its own Curse mod) |
| Somnia (`somnia`) | Sleep mixins |
| YUNG’s Better Mineshafts (`bettermineshafts`) | Locate / placement mixins |
| Stats Keeper (`stats_keeper`) | Elixir handler |
| RandomPortals (`randomportals`) | TF + Aether landing mixin |
| Twilight Forest (`twilightforest`) | TF landing handler |
| The Aether (`aether_legacy`) | Aether landing handler |
| Quark (`quark`) | Speleothems (compile also needs AutoRegLib on the classpath; Tweaks does not `import` ARL) |
| Chisel (`chisel`) | Game-stage chisel GUI |
| Game Stages (`gamestages`) | Stage lookup |
| Recipe Stages (`recipestages`) | `setRecipeStage` capture |
| Quality Tools (`qualitytools`) | Living-update / reforge / Dawnstone mismatch; rarity overhaul reads `Quality.Color` NBT only (no import) |
| Simple Tomb (`simpletomb`) | Tomb slot mapping, non-destructive displacement, admin backups |
| Chunk Steward (`chunksteward`) | Server tick headroom pacing API (`ChunkStewardAPI` via `pacing/StewardPacing` holder) |
| SolCarrot (`solcarrot`) | Food book mixins (`MixinGuiFoodBook`, `MixinFoodItemStacks`) |
| Comforts (`comforts`) | Bed/hammock block classification for `EntityBedSeat` |
| Had Enough Items (`hadenoughitems`) | JEI blacklist checks for `MixinFoodItemStacks` |
| SauriaLib 3 (`geckolib3`) | `IAnimatable`, `AnimatedGeoModel`, `GeoEntityRenderer`, `GeoLayerRenderer` for `EntityNamelessVessel` and `EntityNamelessOne` |

### Not compile-hard (do not set as Tweaks compile deps)

Toughness Bar, Biomes O’ Plenty, Dungeon Additions, LibraryEx, GeographiCraft: string mixin only (`@Shadow` on the string target needs no jar) — `isModLoaded` / `required: false` json. Roguelike Arcana: structure **name** only; Roguelike jar must **not** sit in `libs/`.

## Toolchain (not CurseForge jars)

| Piece | Pin in repo today |
| --- | --- |
| Game | Minecraft **1.12.2** |
| Mappings | MCP **stable_39** / 1.12 |
| Loader | Compile: Cleanroom **0.5.7-alpha** (`build.gradle` `cleanroom.loader`). Pack runtime (DEVBOX): Cleanroom **0.6.13-alpha** |
| MixinBooter / Fugue | Pack: `!mixinbooter-11.18.jar`, `+Fugue-0.24.4.jar` (not in Tweaks `libs/` copy list). Fugue **0.25+ requires Cleanroom 0.7.3-alpha+**. On 0.6.x FML throws `MissingModsException`, and the client then crashes in Music Triggers' `MusicTicker` mixin with `NoClassDefFoundError` on an Impossible Library class (red herring: normal mod jars never loaded). Bump Cleanroom before Fugue |
| Unimined | Gradle plugin **1.4.17-kappa** |
| Java | Toolchain **25**; `--release 21` class files; deploy script sets `JAVA_HOME` to Zulu 25 |
| Remap | `defaultRemapJar = true` → ship `ArcanaQuestTweaks-1.10.jar`, not `-dev` |

## Parents

Jar names below are from the **Arcana Quest DEVBOX** instance on 2026-08-20 unless noted. Copy-list names that differ are called out.

| Modid | Jar (DEVBOX) | `@Mod` | Mixin apply | Compile | Runtime | Copy | Doc | Mixins / notes |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| `elenaidodge2` | `ElenaiDodge2Extended-1.12.2-1.1.3.jar` | **required-after** | optional `mixins.aqtweaks.elenaidodge.json` | **yes** (`FeathersHelper`, HUD, `ClientStorage`, `TooltipEventListener`) | hard | **yes** | [stamina.md](stamina.md) | Compile **Extended 1.1.3**, not 1.1.0. `MixinDodgeGui` recolors feathers. `MixinTooltipEventListener` replaces `getWeight` with a local split of `weightValues` |
| `toughnessbar` | `toughnessbar-2.4.jar` | omitted | optional `mixins.aqtweaks.toughnessbar.json` | no (string target) | client HUD | **no** | [client.md](client.md) | `MixinEventHandlerClient` → `EventHandlerClient.onRenderArmorToughnessEvent`. Armor column, left-to-right |
| `grapplemod` | `grappling_hook_mod-1.12.2-v13.jar` | after | optional `mixins.aqtweaks.grapple.json` | **yes** (`grapplemod`, `grappleController`, `GrappleCustomization`, `ClientProxyClass`) | yes | **yes** | stamina | `MixinGrappleController` → `grappleController.updatePlayerPos` (`GrappleCustomization.motor` redirect, `@Shadow entity`). Server/query side goes through `stamina/GrappleHelper` behind `isModLoaded`; client keys in `GrappleClientInput` |
| `embers` | `embers-1.26.1.jar` | after | optional `mixins.aqtweaks.qualitytools.json` (Dawnstone `onHit`) + `mixins.aqtweaks.embers.json` | **yes** (`DawnstoneAnvilRecipe`, `EmberInventoryUtil`, stamper/mixer/melter tiles) | yes | **yes** | stamina, [qualitytools.md](qualitytools.md), [reskillable.md](reskillable.md) | Stamina still uses `EmberInventoryUtil` via `EmberMotorHelper` Reflect; Artificer mixins `removeEmber` and Foundry extra ticks. Quality rune recipes compile-hard the anvil API |
| `dynamicswordskills` | `1.12.2-DynamicSwordSkills-6.0.1.jar` (+ `SwordSkillsApi-1.1.0`) | after | optional `mixins.aqtweaks.dss.json` | **yes** (`EntitySwordBeam`, `SkillActive`, `DSSKeyHandler`, `PacketDispatcher`, `OpenGuiPacket`) | yes | **yes** | stamina, [reskillable.md](reskillable.md) | `MixinSkillActive` → `SkillActive.trigger`. `MixinEntitySwordBeam` stamps magic + unblockable on impact. `MixinDSSKeyHandler` (client) cancels `onKeyPressed` for key 0 and marks a real skills-key press. `ClientProxy` always registers the skills-GUI tick and `/dssgui` (imports DSS; pack ships the jar). Compiles Elenai for spend |
| `baubles` | `BaublesEX-1.12.2-2.3.7.jar` | after | optional `mixins.aqtweaks.baubles.json` | **yes** (`KeyBindings`, `PacketHandler`, `PacketOpen`, `ClientEventHandler`, `ModelBauble`) | yes | **yes** | [minemenu.md](minemenu.md), [thaumcraft.md](thaumcraft.md) | Client tick sends `PacketOpen(EXPANSION)` when `isPressed()` and Baubles did not already send. `MixinClientEventHandler` marks `onKeyInput`'s `sendToServer`. Do not call `Keyboard.isKeyDown`. `MixinItemBaublesRingModel` returns null from `ItemBaubles.getModel` for `thaumcraft:baubles` meta 1, 3, and 5. `MixinModelBaubleNullTexture` cancels `renderWithTexture` when `getTexture` is null, before `bindTexture`. Focus pouch offset stays in the Thaumcraft mixins |
| `atum` | `Atum-1.12.2-2.0.20.jar` | omitted | `mixins.aqtweaks.atum.json` (**required** when queued: world provider, pyramid start and ruin generators, client fog) | **yes** (`WorldProviderAtum`, `ChunkGeneratorAtum`, `MapGenPyramid`, `MapGenRuin`, `AtumBlocks`, `AtumConfig`) | yes | **yes** | [client.md](client.md) | Queued by `AQTweaksLateMixinLoader` only when `atum` is loaded. Fog, dust, sandstorm gameplay and the pyramid plateau |
| `dsurround` | `DynamicSurroundings-1.12.2-3.6.3.jar` | omitted | optional `mixins.aqtweaks.dsurround.json` | **yes** (`DustJetEffect`) | client | **yes** | [client.md](client.md) | `MixinDustJetEffect`. Queued only when `dsurround` is loaded |
| `orelib` | `OreLib-1.12.2-3.6.0.1.jar` | omitted | — | **yes** (`IBlockAccessEx`, the Dynamic Surroundings dependency) | client | **yes** | [client.md](client.md) | Compile support for the `dsurround` mixin only; not otherwise used |
| `theaurorian` | `theaurorian-1.12.2-1.2.jar` | after | `mixins.aqtweaks.aurorian.json` (late, `required: false`, queued when loaded) | **yes** (`AurorianWorldProvider`) | yes | **yes** | [aurorian.md](aurorian.md) | Fixed moonlit lighting and the Moonfrost storm. The sky-light mixin in the early json recognises the provider by class name (no import). Paragon: `AurorianSteelParagonTrait` compile-hard on `AurorianSteelHelper` ([paragon.md](paragon.md)) |
| `openglider` | `OpenGlider-1.12.1-1.1.0.jar` | omitted | — | **yes** (`GliderHelper` API) | yes | **yes** | stamina | Undeploy when empty, via `stamina/OpenGliderHelper` behind `isModLoaded` |
| `reskillable` | `Reskillable-1.12.2-1.13.1.jar` | after | — | **yes** (`reskillable` package only) | yes | **yes** | [reskillable.md](reskillable.md), stamina | Per-level bonuses compile-hard. Registers Tweaks traits except `armor_mastery` / `mining_efficiency`. Stamina effects use Reflect for perk **ids** |
| `effortlessbuilding` | `effortlessbuilding-1.12.2-2.16.jar` | after | optional `mixins.aqtweaks.effortlessbuilding.json` | **yes** (`ReachHelper` mixin) | yes | **yes** | [reskillable.md](reskillable.md) | `MixinReachHelper` → `getMaxReach` (Reach I/II/III perks), `getPlacementReach`, `getMaxBlocksPlacedAtOnce` RETURN |
| `simpledifficulty` | `SimpleDifficulty-1.12.2-0.3.9.jar` | omitted | optional `mixins.aqtweaks.simpledifficulty.json` | **yes** (`ThirstUtilInternal`, `ItemCanteen`, `SDItems`, `TemperatureCapability`, `BlockCampfire`, `WorldUtil`, `TemperatureRegistry`, `ITemperatureModifier`, `ITemperatureDynamicModifier`) | yes | **yes** | stamina, [temperature.md](temperature.md), comfort, [reskillable.md](reskillable.md) | Water Collector: dirty-drink skip, canteen purify, glass-bottle fill. Cinder Ward / Astral Warmth clamp `setTemperatureLevel` after `tickUpdate`. `MixinBlockCampfire`: the six `BlockCampfire` `setBlockState` calls OR in flag 1 (`flags \| 1`) to notify neighbor blocks. Thirst potions still runtime ids for Comfort. `MixinTileCrucible` does not add a Simple Difficulty compile dependency. `DynamicModifierInsulation` registers a dynamic temperature modifier from the `SimpleDifficultyModule` constructor for surface indoor insulation; `MixinWorldUtil` lifts `getSidedBlockPos` one block for a player riding a boat over water. Serene Seasons greenhouse glass is read by **registry name** (`ForgeRegistries.BLOCKS` behind `Loader.isModLoaded`), so Serene Seasons is **not** a compile parent and has no jar in `libs/` |
| `grimoireofgaia` | `GrimoireOfGaia3-1.12.2-1.7.2.jar` | after | optional `mixins.aqtweaks.gaia.json` | **yes** (Gaia entity/projectile classes) | yes | **yes** | [grimoire-of-gaia.md](grimoire-of-gaia.md) | Melee/assist skip instant damage; MAGIC bolts → `causeIndirectMagicDamage`; bomb explosion; skip archer tip. Vanilla INVOKEs MCP + `remap = true` |
| `thaumcraft` | `Thaumcraft-1.12.2-6.1.BETA26.jar` | after | optional `mixins.aqtweaks.thaumcraft.json` plus early `MixinGuiIngameForgeRunicShield` | **yes** (focus effect classes, `ItemCaster`, `AuraHandler`, `PlayerEvents`, `UtilsFX`, `ParticleEngine`, `TileInfernalFurnace`) | yes | **yes** | [thaumcraft.md](thaumcraft.md) | Warp uses compile-hard `ThaumcraftHelper` (direct capability calls). `MixinFocusEffectExecute` stamps `setMagicDamage` on Fire/Frost/Air/Earth/Flux/Curse/Heal `attackEntityFrom`. `MixinFocusEffectHeal` scales `heal`. `MixinItemCaster.consumeVis` Full Font. `MixinTileCrucible`: burning `simpledifficulty:campfire` reports `Material.LAVA` under a crucible that already holds fluid. `MixinTileInfernalFurnace` smelts CraftTweaker-gated ores and dusts to one ingot and adds a nugget or Rare Earth only when that ore has no matching bonus yet. Runic HUD sums `getRunicCharge` on the client (`runicInfo` is server-only). The health redirect is early because `GuiIngameForge` is already loaded for late mixins. Vanilla INVOKE MCP + `remap = true`. Pack also has Fix / ResearchPatcher |
| `thaumicaugmentation` | `ThaumicAugmentation-1.12.2-2.1.14.jar` | after | — | **yes** (`EntityDimensionalFracture`, `FractureUtils`, `CapabilityFractureLocations`, `FractureLocatorSearchManager`, `ChunkGeneratorEmptiness`, `TADimensions`) | yes (`Loader.isModLoaded` guard) | **yes** | [twilightforest.md](twilightforest.md) | Carminite Reactor Void Breach ritual spawns and links an `EntityDimensionalFracture` pair between the reactor site and an Eldritch Spire in The Emptiness (`TACompat`). No Thaumic Augmentation mixin |
| `thaumictweaker` | `thaumictweaker-1.3.4.jar` | omitted | mixin in `mixins.aqtweaks.thaumcraft.json` | **yes** (`RunicShieldingHandler`, `RunicShieldingHudHandler`, `ConfigOverhaulsTT`) | yes | **yes** | [thaumcraft.md](thaumcraft.md) | Overhaul off keeps absorption. `MixinRunicShieldingHudHandler` cancels the ten-rune bar. Overhaul on leaves Tweaker's attribute HUD. Heal-focus scaling does not redirect `heal`; Tweaker's redirect stays. `Nerfed Heal Focus Effect` false keeps the instant heal |
| `rustic` | `rustic-1.2.0.jar` | omitted | optional `mixins.aqtweaks.rustic.json` | **yes** (`FluidBooze`, `PotionFeather`, fruit leaves) | yes | **yes** | [reskillable.md](reskillable.md) | Iron Gut cancels `inebriate` (tipsy). Slow Fall and Orchard compile-hard the potion and leaf blocks. Not Rustichromia |
| `potioncore` | `PotionCore-1.9_for_1.12.2.jar` | omitted | — | **yes** (`PotionBrokenMagicShield`) | yes | **yes** | [reskillable.md](reskillable.md) | Aura Breaker applies Broken Magic Shield III |
| `lycanitesmobs` | `lycanitesmobs-1.12.2-2.0.8.10.jar` | omitted | — | **yes** (`PotionEffects`) | yes | **yes** | [reskillable.md](reskillable.md) | Bleeding Edge applies `lycanitesmobs:bleed`; furnace recipes for propolis and veswax restored by registry name (`FurnaceRecipeRepair`) |
| `fantasticlib` | `FantasticLib-1.12.2.070.jar` | omitted | mixin `MixinImprovedRayTracing` in `mixins.aqtweaks.dss.json` | **yes** (`ImprovedRayTracing`) | yes | **yes** | [dynamicstealth.md](dynamicstealth.md) | Library of Dynamic Stealth; compile-only for the ray trace chunk cache |
| `dynamicstealth` | `DynamicStealth-1.12.2.120.jar` | omitted | mixin lives in `mixins.aqtweaks.dss.json` | **yes** (`Sight`, `StealthAttackEvent`, `Attributes`) | yes | **yes** | [reskillable.md](reskillable.md) | Opportunistic redirects `canSee`. Awareness cancels `StealthAttackEvent`. Taunt and Low Profile edit threat generation. Dark Vision makes `hasNightvision` true. `MixinDSEntityTrackerEntry` (also in the dss json) overrides `DSEntityTrackerEntry.func_180233_c` for `aqtweaks:arcane_rift` only: tracked when in range and the player's chunk is watched, no sight test ([portal.md](portal.md)) |
| `playerrevive` | `PlayerRevive_v1.2.40_mc1.12.2.jar` | omitted | optional `mixins.aqtweaks.playerrevive.json` | **yes** (`Revival`) | yes | **yes** | [reskillable.md](reskillable.md) | Fast Revive adds helper progress in `tick` |
| `prospectus` | `prospectus-1.8.jar` | omitted | optional `mixins.aqtweaks.prospectus.json` | **yes** (`ItemProspector`, `Prospectus.isStackWhitelisted`) | skip json if absent | **yes** | [reskillable.md](reskillable.md) | Prospector replaces pick accuracy and outlines the blocks that click counted. Radius and chat text stay Prospectus |
| `farmersdelight` | `FarmersDelightLegacy-1.1.7.jar` | omitted | — | **yes** (`BlockTomatoVine`) | yes | **yes** | [reskillable.md](reskillable.md) | Orchard fruit. Tomato vines skip Bountiful and the farming drip |
| `extradelight` | `extra-delight-legacy-1.1.6.jar` | omitted | — | **yes** (`BlockOrchardLeaves`) | yes | **yes** | [reskillable.md](reskillable.md) | Orchard fruit on Extra Delight orchard leaves |
| `simpletomb` | `simpletomb-1.12.2-1.0.0.jar` | after | optional `mixins.aqtweaks.simpletomb.json` | **yes** (`TileEntityTomb`, `PlayerTombEvents`, `ConfigTomb`, `MessageType`) | yes | **yes** | [simpletomb.md](simpletomb.md) | Captures death inventory slots, restores vanilla + Baubles on tomb open, non-destructive displacement to main/feet, writes rolling death backups to Overworld WorldSavedData, /aqtomb admin recovery command |
| `botania` | `Botania r1.10-364.4.jar` | omitted | optional `mixins.aqtweaks.botania.json` | **yes** (`ManaItemHandler`, `SubTileGenerating`) | yes | **yes** | [reskillable.md](reskillable.md) | Druid mana thrift + Grove `addMana`. Mana Veil `requestManaExact`. No separate Botania module doc |
| `bewitchment` | `bewitchment-1.12.2-0.0.22.65.jar` | after | optional `mixins.aqtweaks.bewitchment.json` | **yes** (`Ritual`, `SpinningWheelRecipe`, Cambion worldgen, `MagicPower`, `ItemPoppet`) | yes | **yes** | [bewitchment.md](bewitchment.md), [rtg.md](rtg.md), [reskillable.md](reskillable.md) | Ritual wrap needs TC at register time. Cambion worldgen is RTG. Witch-school mixins and Stitch recipe compile-hard this jar. CT Spinning Wheel Zen class compile-hards this jar |
| `crafttweaker` | `CraftTweaker2-1.12-4.1.20.715.jar` | omitted | — | **yes** (`@ZenRegister`, `CraftTweakerMC`, `IAction`) | CT annotation scan + `@ModOnly("bewitchment")` | **yes** | [bewitchment.md](bewitchment.md) | `mods.bewitchment.SpinningWheel`. No Tweaks mixin. Not `required-after`. Do not import the Zen class from always-on bus handlers |
| `rtg` | `RTG-1.12.2-9.0.3.jar` | omitted | **required** json + optional `mixins.aqtweaks.bettermineshafts.json` | **yes** (`ChunkGeneratorRTG`) | pack always | **yes** | [rtg.md](rtg.md), [depths.md](depths.md), [bettermineshafts.md](bettermineshafts.md) | `MixinChunkGeneratorRTG` + `MixinChunkGeneratorRTGVillage` + `MixinChunkGeneratorRTGMineshaftPaste` |
| `depthsupdate` | `depthsupdate-1.12.2-1.0.0-a12.jar` | omitted | **required** json + optional `mixins.aqtweaks.depthsupdate.json` | **yes** (`CaveNoiseGenerator`, `HeightManager`, `HeightContext` imports) | pack always | **yes** | depths | `MixinDepthsCaveNoiseGenerator`; `MixinCaveNoiseGenerator` string-targets the same class; `MixinHeightManager` (`mixins.aqtweaks.depthsupdate.json`, `required: false`) caches `HeightManager.get(int)` and `isExtended(int)` in a dimension-indexed array (`-64..191`) |
| `bettercaves` | `bettercaves-1.12.2-2.0.4.jar` | omitted | **required** json | **yes** (`FastNoise`, BC classes) | pack always | **yes** | depths | Depths-pass, carver utils, flatten bedrock, surface altitude |
| `cofhworld` | `CoFHWorld-1.12.2-1.4.0.1-universal.jar` | omitted | **required** json | **yes** | pack always | **yes** | depths | `MixinDistributionUniform` `Math.max` redirect |
| `reccomplex` | `RecurrentComplexVolts-1.12.2-2.0.0.9.jar` | omitted | **required** json | **yes** | pack always | **yes** | depths, rtg | `MixinRayMatcher` **@Overwrite**; `MixinGenericVillageCreationHandler`. Needs `IvToolkit-1.3.3-1.12.jar` (copied) |
| `astralsorcery` | `astralsorcery-1.12.2-1.10.27.jar` | omitted | optional `mixins.aqtweaks.astral.json` | **yes** if that json compiles against AS | skip json if absent | **yes** | rtg, [reskillable.md](reskillable.md), [depths.md](depths.md) (Cave Illuminator) | Shrine skip/settle; village piece only if loaded. Astromancer mixins `ActiveCraftingTask` / `AbstractAltarRecipe` |
| `mysticalworld` | `mysticalworld-1.12.2-1.11.0.jar` | omitted | optional `mixins.aqtweaks.mysticalworld.json` | **yes** (`StructureGenerator`) | skip json if absent | **yes** | rtg | Huts only, not barrows. Pack also has `mysticallib` |
| `roguelike` / Arcana | DEVBOX `RoguelikeDungeons-Arcana-2.5.3.jar` | omitted | — | no | `isInsideStructure("RoguelikeDungeon")` | **no** | thaumcraft | No Tweaks mixin on that method. Compile = no, so the jar must **not** sit in `libs/`; the script deletes `RoguelikeDungeons-Arcana-1.12.2-2.5.0.jar` there. That name never matched the DEVBOX file (`2.5.3`) anyway |
| `biomesoplenty` | `BiomesOPlenty-1.12.2-7.0.1.2445-universal.jar` | omitted | optional `mixins.aqtweaks.biomesoplenty.json` | no (string target) | yes | **no** | comfort, rtg | Hot spring block; kelp/coral biome names; `MixinGeneratorLakes` skips village water/quicksand |
| `da` | `unseens_dungeon_additions-1.7.5.jar` | omitted | optional `mixins.aqtweaks.da.json` | no (string target) | skip json if absent | **yes** | rtg | `MixinDaStructureStart` cancels the 14 structure `Start.func_75068_a` pastes on Overworld village overlap and times `create` / `func_75068_a` when `perfTimers` is on. Copied to `libs/` so `check_mixin_targets.py` can verify `func_75068_a` |
| `charm` | `Charm-1.12.2-1.4.1.jar` | **required-after** | **required** `mixins.aqtweaks.charm.json` (jar `MixinConfigs`) | **yes** (`ASMHooks`) | hard | **yes** | rtg | `MixinASMHooksVillagePaste` → `svenhjol.charm.base.ASMHooks`. Return `true` to skip wet paste without dropping the piece. Curse / pack prerequisite. |
| Forge | (Cleanroom) | — | **required** json | yes | always | — | [recipes.md](recipes.md) | `MixinCraftingHelperFindFiles`. Metallurgy/Spartan jars are runtime recipe trees, not Tweaks compile deps |
| InControl | `incontrol-1.12-3.10.4.jar` | **after** | optional `mixins.aqtweaks.incontrol.json` + vanilla spawner in **required** json | **yes** (`GeneralConfiguration`, nested `StructureCache`) | pack always | **yes** | [spawning.md](spawning.md) | Layer filter `PotentialSpawns` LOWEST then last-per-class. Pack fill: `MixinWorldEntitySpawner` only (not `WorldServer`). `MixinStructureCache` expands feature/child `BB` chunks. Compile-hard `mcjty.tools.cache.StructureCache` via extracted `mcjtytools-1.12-0.0.21.jar` (nested in InControl, not a Curse parent). Do not import `PotentialSpawnRule` (`RuleBase` not in `libs/`). InControl’s own player-distance mixin stays |
| `sereneseasons` | `SereneSeasons-1.12.2-1.2.18-universal.jar` | omitted | optional `mixins.aqtweaks.sereneseasons.json` | **yes** (`SSCommand`, `Season.SubSeason`) | yes | **yes** | [README.md](README.md) | `MixinSSCommand` RETURN on `func_184883_a` (`getTabCompletions`): `/ss setseason <TAB>` completes the sub-season names, other positions an empty list. Stock returns null past the first argument, which made `MinecraftServer.getTabCompletions` throw |
| `treechopper` | `TreeChopper-1.12.2-1.2.4.jar` | omitted | optional `mixins.aqtweaks.treechopper.json` | **yes** (`TreeHandler`) | yes | **yes** | [reskillable.md](reskillable.md) | `TreeHandler.DestroyTree` fells with `World.destroyBlock(pos, true)`, which raises `HarvestDropsEvent` with no harvester; `MixinTreeHandler` records the felling player in `HarvestActor` so Lumberjack, Reforester and the other harvest perks apply to felled trees |
| `waystones` | `Waystones_1.12.2-4.1.0.jar` | omitted | — | **yes** (`ComponentVillageWaystone.buildComponent`) | yes | **yes** | rtg | Relocate same gazebo through `rtg/WaystoneBridge` behind `isModLoaded`. Piece detection stays a class-name check (`isWaystonePiece`). Tweaks does not mixin Waystones |
| `patchouli` | `Patchouli-1.0-28.jar` | `libs/` (copied by `build_gradle.ps1`) | none | **yes** (`GuiButtonInventoryBook`, `Book`, `EntryDisplayState`, `GuiBook.drawMarking`) | client only | `after:patchouli` | [patchouli.md](patchouli.md) | Inventory guidebook button moved to a 32x28 sidebar tab |
| `travelerstitles` | `TravelersTitles-1.12.2-1.1.0.jar` | omitted | optional `mixins.aqtweaks.travelerstitles.json` (client; queued only when loaded) | **yes** (`TitleRenderer`, `TitleRenderManager`, `TTConfig`, `ConfigBiomes`, `WaystonesCompat`) | client only | **yes** | [titles.md](titles.md) | Structure title hook: own `TitleRenderer` from the biome title settings; mixin stops `updateBiomeTitle` / `updateWaystoneTitle` while a structure title shows. The hook class loads only when the mod is present |
| `animania` | `animania-1.12.2-base-2.0.3.28.jar` + Farm `animania-1.12.2-farm-1.0.2.28.jar` | omitted | optional `mixins.aqtweaks.animania.json` | **yes** (`AddonHandler`, Farm animal bases for Rancher) | yes | **yes** | [advancement.md](advancement.md), [reskillable.md](reskillable.md) | `MixinAddonHandler` cancels `onWorldLoad`. `MixinGenericAIMate` + `AnimaniaModule` Rancher clocks. Farm is a non-mod addon; Extra not compile |
| `somnia` | `Somnia-1.0.1.jar` | omitted | optional `mixins.aqtweaks.somnia.json` | **yes** (`SomniaUtil`) | yes | **yes** | [somnia.md](somnia.md) | `MixinSomniaUtil` `@Overwrite` `chunkLightCheck`; `SomniaOptimizationHandler` proximity-priority drain (<4096 within 2 chunks drains 1t, else 20t and skips when Chunk Steward reports busy) & fixes duplicate calls |
| `bettermineshafts` | `BetterMineshaftsForge-1.12.2-2.2.1.jar` | omitted | optional `mixins.aqtweaks.bettermineshafts.json` | **yes** (`MapGenBetterMineshaft`, `VerticalEntrance`, `MineshaftVariantSettings`) | skip json if absent | **yes** | [bettermineshafts.md](bettermineshafts.md) | Locate pin; stub failed openings; Tweaks rate/spacing/Y (local settings copy); RTG 9 mineshaft paste hook |
| `stats_keeper` | `StatsKeeper-1.12.2-3.1.13.jar` | after | — | **yes** (`IHealth`, `SKCapabilities`, `SKHealthConfig`) | yes | **yes** | [statskeeper.md](statskeeper.md) | Bus handler cancels `contenttweaker:life_elixir` drink at SK cap. No mixin. ContentTweaker is registry-name only |
| `randomportals` | `randomportals-cleanroom0.1.0.jar` | after | optional `mixins.aqtweaks.randomportals.json` | **yes** (`NetherPortalEvent`, `RPOTeleporter`, `RPOConfig`) | yes | **yes** | [twilightforest.md](twilightforest.md), [aether.md](aether.md) | `MixinRPOTeleporter` TF + Aether island on `isValidPortalPosition` + `findTopLeft`. Do not shadow `Teleporter.world`. Handlers need TF / Aether |
| `metallurgy` | `Metallurgy-4-Reforged-1.4.1.jar` (not in `libs/`) | after | — | **no** (registry names `metallurgy:tartarite_*` only) | yes | **no** | [paragon.md](paragon.md) | Tartarite Paragon absorption of other metals: `ParagonEventHandler` and the `aqtweaks:paragon_shaped` recipes load only when it is present. Betweenlands (`thebetweenlands`, after) is also not a compile dependency: Octine uses the ore name `blockOctine` |
| `twilightforest` | `twilightforest-1.12.2-3.15.1.jar` | after | — | **yes** (`TFTeleporter`, `TFWorld`, `BlockTFTowerDevice`, `TowerDeviceVariant`) | yes | **yes** | [twilightforest.md](twilightforest.md) | Portal landing handler only if RandomPortals is also loaded. Carminite ritual handler when Thaumcraft, Game Stages, Betweenlands, and ContentTweaker are also loaded. No TF mixin |
| `aether_legacy` | `aether-1.12.2-v1.5.4.1.jar` | after | — | **yes** (`BlocksAether`) | yes | **yes** | [aether.md](aether.md) | Bus handler only if RP is also loaded. Mixin json still references Aether types. Paragon: `GravititeParagonTrait` compile-hard on `EntityFloatingBlock`; Zanite and Gravitite recipes use ore names ([paragon.md](paragon.md)) |
| `quark` | `Quark-r1.6-179.jar` | omitted | — | **yes** (`BlockSpeleothem`, `Speleothems`) | yes | **yes** | [depths.md](depths.md) | Primer speleothems in the lower cavern. No Quark mixin. Handler class is only invoked after `Loader.isModLoaded("quark")` |
| `autoreglib` | `AutoRegLib-1.3-32.jar` | omitted | — | **yes** (Quark `BlockMod` super) | Quark runtime | **yes** | [depths.md](depths.md) | Compile-only for Quark `BlockSpeleothem`. Tweaks does not import ARL types |
| `chisel` | `Chisel-MC1.12.2-1.0.2.45.jar` | after | optional `mixins.aqtweaks.chisel.json` | **yes** (`SlotChiselSelection`, `ItemChisel`, `ICarvingVariation`) | skip json if absent | **yes** | [gamestages.md](gamestages.md) | `MixinSlotChiselSelection` HEAD on `craft`; `MixinItemChisel` RETURN on `canChisel`. Not Chisels and Bits |
| `gamestages` | `GameStages-1.12.2-2.0.123.jar` | after | — | **yes** (`GameStageHelper`) | yes | **yes** | [gamestages.md](gamestages.md) | Compile-hard on the Chisel hook nested lookup only. No Game Stages mixin |
| `recipestages` | `recipestages-2.0.1.jar` | after | optional `mixins.aqtweaks.recipestages.json` | **yes** (`Recipes.setRecipeStage`, `Recipes.recipes`) | skip json if absent | **yes** | [gamestages.md](gamestages.md) | Capture CT `IIngredient` pairs. Needs CraftTweaker already on the classpath |
| `qualitytools` | `QualityTools-1.0.7_for_1.12.2.jar` | after | optional `mixins.aqtweaks.qualitytools.json` | **yes** (`QualityToolsHelper`, `QualityType`, `CommonEventHandler`, `TileEntityReforgingStation`) | skip QT-class json if absent; vanilla loot/durability mixins still apply (pack ships QT) | **yes** | [qualitytools.md](qualitytools.md) | Living-update stamp skip; reforge QualityBase. Vanilla `MixinTileEntityLockableLoot` + `MixinItemStackQualityDurability` are in **`mixins.aqtweaks.early.json`**. Crafting Runes are registry-name only — do not put `craftingrunes-1.1.jar` in `libs/` |
| `chunksteward` | `ChunkSteward-1.1.jar` | after | — | **yes** (`ChunkStewardAPI` in `pacing/StewardPacing` and `rtg/PipelineContext`) | yes (`Loader.isModLoaded` + `LinkageError` / API version guard) | **yes** | [README.md](README.md), [rtg.md](rtg.md), [somnia.md](somnia.md) | `StewardPacing` paces `DeferredRelight` and `SomniaOptimizationHandler`; `PipelineContext` reads `isPipelineContext`, `currentJobContext`, `registerJobPreparer` (API v3), and `isLightPending` (API v6) |
| `solcarrot` | `solcarrot-1.12.2-1.8.4.jar` | omitted | optional `mixins.aqtweaks.solcarrot.json` | **yes** (`FoodItemStacks`, `FoodList`, `ProgressInfo`, `UIElement`, `UIImage`, `UILabel`, `UIStack`, `Localization`) | yes | **yes** | [stamina.md](stamina.md) | `MixinGuiFoodBook` removes `ConfigInfoPage`; `MixinFoodItemStacks` filters JEI-blacklisted items from `getAllFoods()`; `MixinStatListPage` replaces the Overview heart icon and `0/0` count with Elenai's blue feather and `x/10` (`SolCarrotHelper`) |
| `comforts` | `comforts-1.12.2-1.4.1.3.jar` | omitted | — | **yes** (`BlockHammock`, `BlockSleepingBag`) | yes | **yes** | [somnia.md](somnia.md) | `EntityBedSeat` checks bed vs hammock vs sleeping bag for sitting height offsets |
| `hadenoughitems` | `HadEnoughItems_1.12.2-4.37.3.jar` | omitted | — | **yes** (`mezz.jei.Internal`) | yes | **yes** | [stamina.md](stamina.md) | `MixinFoodItemStacks` filters blacklisted food ingredients via `Internal.getHelpers().getIngredientBlacklist()` |
| `libraryex` | `LibraryEx-1.12.2-1.2.2.jar` | omitted | optional `mixins.aqtweaks.libraryex.json` | no (string target) | skip json if absent | **no** | [README.md](README.md) | `MixinEntityHelper` redirects `Map.computeIfAbsent` inside `EntityHelper.getEntityLocation` and synchronizes on the cache map so concurrent client/server entity ticks do not throw `ConcurrentModificationException` |
| `geographicraft` | `Geographicraft-1.12.2-1.0.jar` | omitted | optional `mixins.aqtweaks.geographicraft.json`, queued only if loaded (`shouldMixinConfigQueue`) | no (string target) | `Loader.isModLoaded` at queue time | **no** | [server.md](server.md), [villagegen_info.md](villagegen_info.md) | `MixinDimensionManager` redirects `Biome.func_185359_l` (client-only `getBiomeName`) in `DimensionManager.salvageSpawn` to the registry name so dedicated servers do not crash on first spawn. Not in `libs/`; no Curse relation |
| `geckolib3` | `SauriaLib 3-3.2.1-beta.jar` | after | — | **yes** (`IAnimatable`, `AnimationFactory`, `AnimationController`, `AnimatedGeoModel`, `GeoEntityRenderer`, `GeoLayerRenderer`) | yes (`Loader.isModLoaded` guard) | **yes** | [weapon.md](weapon.md) | Stage 1 (`EntityNamelessVessel`) and Stage 2 (`EntityNamelessOne`) Emptiness boss entities and client renderers. All `software.bernie.geckolib3.*` imports live behind `Loader.isModLoaded("geckolib3")` so `Infinity Blade` still registers without it |
| MineMenu (no jar) | — | omitted | `MixinMinecraftMouseGrab` in **early** json client; `GuiMouseGrab` subscribes to Cleanroom `MouseTurnEvent` | no | always (vanilla client) | — | [minemenu.md](minemenu.md) | Skip mouse look while a screen is open or look is suppressed via `MouseTurnEvent`. Re-grab and drain DX/DY on the outermost `displayGuiScreen` return to a null screen. Do not late-mixin `Minecraft` |

Vanilla `MapGenVillage` / `MapGenCaves` / `WorldGenLakes` / `ChunkProviderServer` / `RenderGlobal` / `EntityRenderer` / `WorldEntitySpawner` / `MobSpawnerBaseLogic` are Forge/vanilla, not extra jars. Cleanroom 0.7+ mouse look suppression is handled by `GuiMouseGrab` subscribing to Cleanroom's `MouseTurnEvent` (`MixinEntityRendererMouse` was removed). `MixinMinecraftMouseGrab` re-grabs on GUI close (early client json) — do not late-mixin `Minecraft`. `MixinWorldGenLakes` skips water (not lava) on the village pad. `MixinWorldEntitySpawner` fills pack sizes (late json). `MixinMobSpawnerBaseLogic` applies cage fail-recheck delay (early json) — do not late-mixin `MobSpawnerBaseLogic`, `World`, or `WorldServer`.

## `build_gradle.ps1` copy list vs contract

**Copied if present:** Elenai Extended 1.1.3, Bewitchment, CraftTweaker **1.12-4.1.20.715**, CoFH World, Better Caves, RC 2.0.0.9, IvToolkit, RTG 9.0.3, Astral 1.10.27, Mystical World 1.11.0, Grimoire of Gaia 1.7.2, Reskillable 1.13.1, Effortless Building 2.16, Thaumcraft 6.1 BETA26, Thaumic Tweaker **1.3.4**, Thaumic Augmentation **2.1.14**, InControl **1.12-3.10.4**, Animania Base **2.0.3.28**, Animania Farm **1.0.2.28**, Somnia **1.0.1**, Better Mineshafts **1.12.2-2.2.1**, Stats Keeper **1.12.2-3.1.13**, RandomPortals **cleanroom0.1.0**, Dynamic Sword Skills **6.0.1** + SwordSkillsApi **1.1.0**, Simple Difficulty **0.3.9**, Rustic **1.2.0**, Twilight Forest **1.12.2-3.15.1**, The Aether **1.12.2-v1.5.4.1**, Quark **r1.6-179**, AutoRegLib **1.3-32**, Charm **1.12.2-1.4.1**, Chisel **MC1.12.2-1.0.2.45**, Game Stages **1.12.2-2.0.123**, Recipe Stages **2.0.1**, Quality Tools **1.0.7_for_1.12.2**, Embers **1.26.1**, Botania **r1.10-364.4**, BaublesEX **1.12.2-2.3.7** (`IBaublesItemHandler.setChanged` redirect; stale **2.3.5** is still deleted), Atum **2.0.20**, Dynamic Surroundings **3.6.3**, OreLib **3.6.0.1**, The Aurorian **1.2**, and SauriaLib 3 **3.2.1-beta**. After InControl copy, the script **extracts** nested `META-INF/libraries/mcjtytools-1.12-0.0.21.jar` to `libs/` for compile-hard `StructureCache`. Also copies Prospectus **1.8**, Simple Tomb **1.0.0**, Chunk Steward **1.1**, Depths Update **a12**, SolCarrot **1.8.4**, Comforts **1.4.1.3**, and Had Enough Items **4.37.3**. **Deletes** from `libs/`: `ElenaiDodge2-1.12.2-1.1.0.jar`, `RecurrentComplexVolts-1.12.2-2.0.0.7.jar`, `RoguelikeDungeons-Arcana-1.12.2-2.5.0.jar`, `BaublesEX-1.12.2-2.3.5.jar`, `WearableBackpacks-RLCraft-1.12.2-3.2.7.jar`, `RTG-1.12.2-7.3.3.6.jar`, `ChunkSteward-0.3.jar`.

**Not copied (string-target only):** BOP.

**DEVBOX vs copy filename:** Roguelike on disk is `RoguelikeDungeons-Arcana-2.5.3.jar`, while the script's name is `...-1.12.2-2.5.0.jar`. That mismatch used to make the copy silently skip; the same name is now on the **delete** list instead, so a `2.5.3` jar dropped into `libs/` by hand still has to be pulled out by hand.

## Upgrade check (every parent bump)

1. Diff mixin targets (SRG names, `@Overwrite` body — especially `RayMatcher.cast` and `HeightManager.get` / `isExtended`).
2. Re-run [verification.md](verification.md) rows for that module.
3. Worldgen: **new chunks only**.
4. Forge cfg files in the instance **keep old values**; Java default changes do not migrate.

Hash pinning of `libs/` is a follow-up (`proceed and pin`), not this doc pass.
