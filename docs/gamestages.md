# Game Stages module

Last updated: 2026-12-24.

Optional Chisel gate when Recipe Stages has staged the **output** item. Tweaks cfg: `config/arcanaquesttweaks/aqtweaks_gamestages.cfg`. Mixins: `mixins.aqtweaks.chisel.json` and `mixins.aqtweaks.recipestages.json` (`required: false`). Soft `@Mod` `after:chisel;after:gamestages;after:recipestages` (not `required-after`).

## Locked intent

Stop players from chiseling (GUI or in-world) into a block whose item is Recipe-Staged unless `GameStageHelper.hasStage(player, stage)` is true. Notify on the action bar. Pack stages are `apprentice_builder`, `experienced_builder`, and `master_builder` (`scripts/crafttweaker/recipe_stages_building.zs`).

Do **not** empty Chisel variant slots (that would hide the output and skip the message). Do **not** mixin AutoChisel. Do **not** mixin Chisels and Bits. Do **not** change crafting-table Recipe Stages.

## How the parents work

Recipe Stages (`recipestages`, `recipestages-2.0.1.jar`) `Recipes.setRecipeStage(String, IIngredient)` records outputs then wraps matching Forge `IRecipe`s. Public `Recipes.recipes` is `Map<String, List<IRecipe>>`. Many `chisel:*` variants have **no** crafting-table recipe, so they never appear in that map.

Chisel (`chisel`, `Chisel-MC1.12.2-1.0.2.45.jar`) `SlotChiselSelection.craft` calls `IChiselItem.canChisel`. Stock `ItemChisel.canChisel` only checks the chisel stack is non-empty. `ChiselMode` also calls `canChisel` for in-world left-click. Hitech GUI still uses `SlotChiselSelection`. `InventoryChiselSelection.updateItems` only fills variant slots.

Game Stages (`gamestages`, `GameStages-1.12.2-2.0.123.jar`) `GameStageHelper.hasStage(player, stage)`.

## Design plan

Compile-hard Chisel, Game Stages, Recipe Stages, and CraftTweaker `IIngredient` / `CraftTweakerMC`. Keep those imports off `CommonProxy` and `ArcanaQuestTweaksConfig`. No bus handler.

1. `MixinRecipesSetRecipeStage` `@Inject` HEAD on `Recipes.setRecipeStage(String, IIngredient)` → `GameStagesRecipeIndex.add`.
2. `GameStagesRecipeIndex.matchingStages`: captured ingredients that `matches` the output (CT wildcard `:*` works), cached per item id+meta (cleared on each capture). Fallback: `Recipes.recipes` outputs via `OreDictionary.itemMatches` / `ItemStack.areItemsEqual`. Allowlist is applied in `GameStagesChiselHooks`.
3. `GameStagesChiselHooks.lockedStage`: module enable, not FakePlayer, both `gamestages` and `recipestages` loaded, then `GameStageHelper.hasStage`. Nested `Lookup` so missing Game Stages does not load `GameStageHelper` until the check runs.
4. `MixinSlotChiselSelection` HEAD on `craft`: if locked, return `ItemStack.EMPTY`. Notify only when `simulate == false` and server.
5. `MixinItemChisel` RETURN on `canChisel`: if variation output locked, return false and notify (in-world path). 40-tick cooldown per player.

Allowlist default is the three builder stages. Empty allowlist (all entries blank) = every captured / mapped stage.

Missing Chisel → chisel json skipped. Missing Recipe Stages → capture mixin skipped; Chisel mixins no-op the index. Missing Game Stages → `lockedStage` returns null.

## Files

| Piece | Role |
| --- | --- |
| `gamestages/GameStagesRecipeIndex.java` | CT ingredient capture + `Recipes.recipes` fallback |
| `gamestages/GameStagesChiselHooks.java` | Stage check, notify, allowlist |
| `mixin/chisel/MixinSlotChiselSelection.java` | GUI craft deny |
| `mixin/chisel/MixinItemChisel.java` | `canChisel` deny (in-world) |
| `mixin/recipestages/MixinRecipesSetRecipeStage.java` | Capture `setRecipeStage` |
| `ArcanaQuestTweaksConfig.GameStagesModuleConfig` | Nested `general`; `aqtweaks_gamestages.cfg` |
| `assets/aqtweaks/lang/en_us.lang` | `chat.aqtweaks.gamestages.chisel_locked` |

## Live config (`config/arcanaquesttweaks/aqtweaks_gamestages.cfg`)

| Category / Key | Type | Default | Description |
| --- | --- | --- | --- |
| `general` / `Enable Game Stages Module` | boolean | `true` | When false, Chisel is not gated. |
| `general` / `Chisel Stage Allowlist` | string[] | `apprentice_builder`, `experienced_builder`, `master_builder` | Only these Recipe Stages apply to Chisel. Empty = all captured stages. |

In-game Tweaks GUI syncs without a restart. Hand-edit of the cfg file on a dedicated server needs a restart.

## Do not regress

- Do not put Game Stages / Recipe Stages / Chisel types on `CommonProxy` or `ArcanaQuestTweaksConfig`.
- Do not `@Mod required-after` those three.
- Do not hide `InventoryChiselSelection` variant slots.
- Do not mixin AutoChisel or Chisels and Bits.
- Do not notify on the `craft` simulate path.
- Do not spam the action bar (`NOTIFY_COOLDOWN_TICKS` = 40).
- Do not put string/primitive fields on a `@Config(..., category = "")` class. Nest them under `general`.
- Do not treat CraftTweaker scripts in the pack instance as Tweaks source.

## Dimension visit stages

`gamestages/DimensionVisitStages` (registered when `gamestages` is loaded) grants a stage the first time a player enters a dimension, on `PlayerChangedDimensionEvent` (target dimension), and re-checks on login and respawn so a player already standing in the dimension is not missed. Grant is `hasStage` then `addStage` then `syncPlayer`; fake players are ignored. Config (`aqtweaks_gamestages.cfg`, `General`): `Enable Dimension Visit Stages` (true) and `Dimension Visit Stages` (`dimensionId=stage`): 424 `visited_aurorian`, 17 `visited_atum`, 10 `visited_beneath`, -1 `visited_nether`, 4 `visited_aether`, 7 `visited_twilight_forest`, 1 `visited_end`, 20 `visited_betweenlands`, 14676 `visited_emptiness` (all of them feed the `crossed` composite). Parsing is `StageMaps` (pure, tested).

## Progression helper (`AqGameStages`, rules, announcements, bonuses)

Config: `aqtweaks_gamestages.cfg`, category `Progression` (`GameStagesModuleConfig.progression`). Design and the finalized stage list: the helper plan (`.plans/20261121-1505-gamestages-helper-and-dimensions.md`, section 8).

- **Switches:** `Enable Progression Rules` (true) turns all rule tables, composites, advancement aliases, announcements and bonuses on or off; `Announcement Sound` (`aqtweaks:spine_stage`), `Announcement Sound Volume` (1.0) and `Announcement Sound Min Gap Ticks` (320) set the shared sound.
- **The spine (2026-12-14):** `awakened`, `crossed` (first time in any other dimension), `hunted` (the Void Blossom of the Beneath, the Aegyptian Colossus and Warlord of Atum and the Great Wyrk of the Aurorian defeated: the Cult notices; hunting parties and natural cult spawns begin), `empowered` (`hunted` plus the Knight of Burning Flame of the Nether and the Sun Spirit of the Aether defeated: extermination protocol, elite surface mobs), `harmonized` (`tf_merge`), `resonant`, `ascendant`. The spawn tables use these names; the old `elite`, `crimsoncult` and `dragon` stages are gone. Health bonuses 2, 2, 4, 6, 8, 8, 10 (20 hearts), feather bonuses 2, 2, 2, 2, 4, 4, 4 (10 feathers). [cultist-battlemage.md](cultist-battlemage.md) for the Cultist Hunt.
- **`nameless_one_defeated`** is granted by a `Kill Rules` line (`aqtweaks:nameless_one`) when the Emptiness final boss (Stage 2, The Nameless One) is killed, with the usual boss kill share (48 blocks); the Vessel does not grant it. Plan `20261219-1700`.
- **`gamestages/AqGameStages`** (compile-hard on `gamestages`; only call it when the mod is loaded): `hasStage` (server reads stage data, client reads the synced copy), `hasAnyStage`, `hasAllStages`, `grantStage(player, stage, announce)` (first grant only, syncs, ignores fake players), `revokeStage`, `sync`. `announce = false` raises a silent depth so the announcer stays quiet.
- **`ProgressionRules`** (pure, tested) and **`ProgressionStageRegistry`** (cached by config array identity). Tables: `Kill Rules` (entity id), `Obtain Rules` (item id; pickup, crafted, smelted, and a 2 second inventory scan), `Consume Rules`, `Event Rules` (Twilight Forest `STRUCTURE_CLEARED` names plus `@trophy_pedestal` and `@end_gateway`), `Biome Rules`, `Composite Rules` (`stage=all(a,b)` or `any(a,b)`), `Stage Prerequisites`, `Advancement Aliases`, `Research Stage Triggers`. Defaults hold the finalized list: the seven spine stages (`awakened`, `crossed`, `hunted`, `empowered`, `harmonized`, `resonant`, `ascendant`), 13 `tf_*`, 22 `ee_*`, 17 `da_*`, the realm bosses, the seven Elemental Eyes. The seven blueprint stages (`astral_altar`, `runic_altar`, `arcane_infusion`, `ember_alchemy`, `occult_circles`, `kami_ichor`, `voidmastery`) have no rule here: the pack grants them when a blueprint is read.
- **`ProgressionTriggerHandler`** (registered when `gamestages` is loaded): `LivingDeathEvent` credits the killer and every non-fake player within `Boss Kill Share Radius` (48); `Enforce Prerequisites` (true) makes a rule wait for its prerequisites (the Twilight Forest boss order: Naga, Lich, then Hydra and Ice Queen, then Ur-Ghast). Any `GameStageEvent.Added` re-checks the composites, and login re-checks them silently.
- **Advancement aliases:** Twilight Forest, End Expansion and Dungeon Additions check advancements through `doesPlayerHaveAdvancement` / `doesPlayerHaveXAdvancement`, and this pack disables advancements. `mixins.aqtweaks.twilightforest.json` (`MixinTFCommonProxy`, `MixinTFClientProxy`, `MixinStructureClearedTrigger`, `MixinTrophyPedestalTrigger`), `mixins.aqtweaks.ee.json` (`MixinEeCommonProxy`, `MixinEeClientProxy`) and `mixins.aqtweaks.dastages.json` (`MixinDaCommonProxy`, `MixinDaClientProxy`) answer those checks from `ProgressionStageRegistry.hasBridgedAdvancement` (null for an unaliased advancement, so the mod's own check runs). All are `required: false`, queued only when the mod and `gamestages` are loaded. The early `MixinTileEntityEndGateway` (`teleportEntity` RETURN) calls the `@end_gateway` rule. End Expansion's own locks need `Disable Mod Progression Locking=true` in `End Expansion/general_config.cfg` (the label is inverted: true keeps the locks on). `end_expansion_v1.3.jar` is copied to `libs/` by `build_gradle.ps1`.
- **`StageAnnouncer`:** on a live `GameStageEvent.Added` for a stage in `Stage Announcements` (`stage=title|subtitle|chat|sound`), sends a title packet, a subtitle, a chat line and a custom sound packet to that player only. Login catch-up and `grantStage(..., false)` are silent. The shared sound is `aqtweaks:spine_stage` (`assets/aqtweaks/sounds/spine_stage.ogg`, streamed in `sounds.json`); a second announcement sound within `Announcement Sound Min Gap Ticks` (320) is skipped so the 15 second track never layers.
- **`StageHealthBonuses`:** `Stage Health Bonuses` (`stage=hitPoints`, 2 = one heart): a saved-off max-health modifier with a fixed id per stage, reconciled on login, respawn and every stage added or removed; a live grant heals by the bonus. Defaults `awakened` 2, `crossed` 2, `hunted` 4, `empowered` 6, `harmonized` 8, `resonant` 8, `ascendant` 10 (+20 hearts across the seven spine stages).
- **`StageFeatherBonuses`:** `Stage Feather Bonuses` (`stage=halfFeathers`, 2 = one feather): a `MaxFeathersEvent` contributor recomputed from the stages held; after a stage is added or removed it calls `StaminaMaxSync.sync`, and a gain fills the new sockets with `FeathersHelper.increaseFeathers`. Defaults 2, 2, 2, 2, 4, 4, 4 in the same stage order (+10 feathers). See [stamina.md](stamina.md).
- **`ResearchStageTriggers`** (needs `thaumcraft`): `ResearchEvent.Research` fires at the start of every research advance, before anything changes, once per stage of the research. It only queues the player; the completion check (`knowsResearchStrict`) runs at the end of the same server tick. Default `UNLOCKALCHEMY=awakened`. Login grants silently for players who already finished it. Do not map the same key in `Stage To Thaumcraft Research`.
- **`gamestages/client/AqGameStagesClient`** (client; registered when `gamestages` is loaded): `registerSyncListener`, `isInitialSyncCompleted` (reset on `ClientDisconnectionFromServerEvent`, not on dimension change), for the Patchouli plan.
- The Carminite Reactor (Phlogiston) ritual requires `harmonized` (it was `adamantine`).

## Stage research bridge

`gamestages/StageResearchBridge` (compile-hard on `gamestages` and `thaumcraft`; `CommonProxy` registers it only when both are loaded) grants Thaumcraft research keys from Game Stages. Config (`aqtweaks_gamestages.cfg`, `General`): `Enable Stage Research Bridge` (true), `Stage To Thaumcraft Research` (`stage=researchKey` lines, a stage may list several keys, **default empty**; the pack adds rows with hidden `!` keys, for example `arcane_infusion=!aq_arcane_infusion`) and `Revoke Research On Stage Removed` (false). On `PlayerLoggedInEvent` every mapped stage the player already holds is granted (so a key mapped later is picked up on next login); `GameStageEvent.Added` grants live; `GameStageEvent.Removed` removes the keys only when revoke is on. Grants use `ThaumcraftApi.internalMethods.completeResearch`, which goes through `ResearchManager.progressResearch`: a key with no registered research entry is granted outright, and a registered one needs its parent research (a missing parent logs a warning from `AQTweaks-GameStages` and is not granted). Knowledge is synced with `IPlayerKnowledge.sync`. Fake players are ignored. `StageMaps.parseMulti` (pure, tested) parses the lines. The reverse direction (research grants a stage) is not built yet; it is designed in the helper plan.

## Gem Cutter's Table gate

Arcane Archives Legacy's Gem Cutter recipes made by CraftTweaker are plain `GCTRecipe`s whose `craftable(player, tile)` is always true, so recipe conditions do nothing. `mixin/arcanearchives/MixinGCTRecipe` (string target, `remap = false`, `@Shadow getRecipeOutput`) injects at HEAD of `craftable` and returns false when `GemCutterStageGate.locked(player, output)`: the output's registry id has an entry in `Gem Cutter Stage Gates` and the player lacks that stage (`clientHasStage` on the client, `hasStage` on the server). The container and GUI both call `craftable`, so one hook covers both sides. Defaults: `contenttweaker:portal_key_aurorian/atum/beneath/nether/aether` need the matching `visited_*`, `portal_key_twilight` needs `visited_twilight_forest`. A second mixin, `MixinGCTOutputSlot` (the table's output slot, `canTakeStack` at RETURN), shows a red action-bar message ("This key can't be created until you've traveled to the Nether.", `chat.aqtweaks.gamestages.gem_cutter_locked`; the dimension name comes from `GemCutterStageGate.dimensionName`, at most every 2 seconds) on the server when the player cannot take a gated output. Toggle `Enable Gem Cutter Stage Gate`. Config file `mixins.aqtweaks.arcanearchives.json` (`required: false`, queued only if `arcanearchives` and `gamestages` are loaded). No Arcane Archives jar is needed to compile.

## Verify

1. Build succeeds with `options.release = 21` (skipped this change unless asked).
2. No `apprentice_builder`: chiseling a staged output (GUI and in-world) fails, red action bar, input not consumed.
3. `/gamestage add @p apprentice_builder`: that tier’s variants chisel; higher tiers still locked.
4. Unstaged variants still chisel.
5. Crafting-table Recipe Stages unchanged.
6. Strip Chisel or Recipe Stages: Tweaks still loads; matching json skipped.
