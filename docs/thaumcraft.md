# Thaumcraft module

Last updated: 2026-12-24.

Config: `config/arcanaquesttweaks/aqtweaks_thaumcraft.cfg`. Event handler registers only if `thaumcraft` is loaded (`CommonProxy.init`). Warp API is compile-hard (`ThaumcraftHelper` calls `ThaumcraftCapabilities.getWarp` / `IPlayerWarp` directly). Comfort and the Bewitchment ritual wrapper call it only behind `Loader.isModLoaded("thaumcraft")`, and the helper itself no-ops without TC, so TC types are never touched when it is absent. Focus mixins **compile-hard** TC **6.1 BETA26** (`libs/`); missing that jar fails compile. Optional `mixins.aqtweaks.thaumcraft.json` (`required: false`) skips at runtime if TC is absent.

Comfort homestead drain is a **different** NBT key and module ([comfort.md](comfort.md)). Bewitchment ritual warp is [bewitchment.md](bewitchment.md). Village `isInsideStructure` padding is [rtg.md](rtg.md) — not this dungeon check. Cultist cage fail delay is [spawning.md](spawning.md) (`MobSpawnerBaseLogic`), not a Thaumcraft entity mixin.

## Warp conditions overview (all sources, freezes, and sinks)

| Role | Mechanic | Owner / Trigger | Effect |
| --- | --- | --- | --- |
| Source | Dimension first visit | `ThaumcraftModule.onPlayerChangedDimension` (40t queue) | Grants `5` sticky (`NORMAL`) + `5` temporary warp once per new dimension (`VisitedDimensions`, seeded at first login). |
| Source | Periodic exposure | `ThaumcraftModule` + `ExposureRules` (every `30 s`) | Picks highest-`G` match among `underDeep`, `dungeon`, `under`, `dim:<id>`; adds `30 s` (`15 s` underground with `Spelunker` perk) to `WarpExposureBySource`; grants `G` temp warp at `300 s`. |
| Source | Bewitchment rituals | `WarpRitualWrapper` ([bewitchment.md](bewitchment.md)) | Awards configured `normal` / `temporary` / `permanent` warp on qualifying ritual execution. |
| Source | Twilight Forest Ley-Rupture | `LeyRuptureHandler` (`WarpMeter`) & `LeyOverchannel` ([twilightforest.md](twilightforest.md)) | Unsheltered surface exposure fills `WarpMeter` (`1` temp warp per 4 cycles, `1` sticky per 40; decays 1 per sheltered cycle); overchanneling casts/Aegis grants temp warp. |
| Source | Killing a villager | `VillagerKillWarp` (`LivingDeathEvent`) | The killing player's own damage on a villager or wandering trader grants `1` permanent + `2` sticky + `3` temporary warp, every kill (the sound and chat line repeat at most every `30 s`). Golem, pet, fake-player and creative kills give nothing. |
| Freeze / Mitigation | Warp Ward & Quiet Mind | `PotionWarpWard`; `MixinWarpEvents` (`ThaumcraftPerkHooks.quietMindSeverity`) | Warp Ward freezes all exposure banks without decay. Quiet Mind subtracts `round(0.35 × incident bound)` from Thaumcraft warp event severity after visor (`<= 0` cancels event). |
| Sink | Sleep sticky cleanse | `ThaumcraftModule.onPlayerWakeUp` | Sleeping `>= 6` in-game hours (`Sleep Minimum Hours`, `6000` ticks) clears `1` sticky (`NORMAL`) warp on wake. |
| Sink | Comfort Homestead & Somnia temp cleanse | `ComfortSystemHandler` (`onPlayerTick` + `applyAcceleratedWarpCleanse`, [comfort.md](comfort.md)) | Score bands 1/2/3+ add `2`/`3`/`6` progress per `30 s` (`12` clears `1` temp warp); on wake, `Sleep Comfort Temporary Warp Clear` credits skipped Somnia Case B sleep ticks (`worldSlept - playerTicks`) at the same rate. |

## Locked intent

Add pack-side warp **sources and sinks** Thaumcraft does not have: first visit to a dimension, lingering in configured dimensions / underground Y bands / Roguelike dungeons, and reducing **sticky** warp after a successful night sleep. Temporary warp during sleep is TC decay + Comfort Homestead (Somnia ticks those). Do **not** mixin `handleWarp`. Quiet Mind may mixin `checkWarpEvent` after visor, before `PacketMiscEvent` — do **not** cancel HEAD (that would skip −1 temp). Parent still **−1 TEMPORARY / 2000 ticks** while online, not Warp Ward, not wussMode.

Stamp `setMagicDamage()` on stock caster **focus HP** so Reskillable Magic drip classifies them without a `thrown` prefix (snowballs stay physical). Scale the Heal focus on `LivingHealEvent` during that cast, by `ReskillableBonuses.scaleOutgoingHeal` (drip, Blood Pact, Full Font stamp). The `heal` instruction itself is left alone so Thaumic Tweaker's redirect can stay. Full Font multiplies `ItemCaster.consumeVis` amount ×1.5 when chunk vis ≥ aura base ×0.9, then Vis Thrift; success stamps. Quiet Mind mixins `checkWarpEvent` after visor (not HEAD). Vis Thrift mixins `CasterManager.getTotalVisDiscount`. See [reskillable.md](reskillable.md).

## How the parent mod works

Thaumcraft 6 stores warp on capability `IPlayerWarp`:

| `EnumWarpType` | Tweaks index | Role |
| --- | --- | --- |
| `NORMAL` | 0 | Sticky |
| `TEMPORARY` | 1 | Decays; most Tweaks grants |
| `PERMANENT` | 2 | Research/eldritch; this module grants it only for killing a villager (`VillagerKillWarp`, 1 per kill); the ritual wrapper can too |

API (compile-hard `ThaumcraftHelper`, no reflection):

- `ThaumcraftCapabilities.getWarp(player)`
- `IPlayerWarp.get / add / reduce(EnumWarpType, int)`
- `IPlayerWarp.sync(EntityPlayerMP)` — **required** after server-side changes or the client HUD is stale

Sounds such as `thaumcraft:whispers` are TC registry names played through vanilla `SoundEvent`.

### Caster foci (BETA26)

`FocusEffect.execute` is the only HP/heal call site. Media (bolt / projectile / touch / spellbat) do not call `attackEntityFrom` / `heal` themselves.

| Effect | Living | Undead |
| --- | --- | --- |
| Fire | `fireball` + `setFireDamage` + `attackEntityFrom` | — |
| Frost / Air / Earth | `causeThrownDamage` + `attackEntityFrom` | — |
| Flux / Curse | `causeIndirectMagicDamage` + `attackEntityFrom` | already magic |
| Heal | `heal(power × potency)`, then Tweaks scales that amount on `LivingHealEvent` for the marked target | magic `attackEntityFrom` (`× 1.5`) |

Break / rift / exchange do not hit HP. Addon `FocusEffect` subclasses are not covered.

## Design plan (hooks)

Warp: `ThaumcraftModule` uses Forge events. Foci: optional mixins below.

| Event | Behavior |
| --- | --- |
| `PlayerLoggedInEvent` | If persisted `VisitedDimensions` is missing, set it to **current dim** so login is not “first visit” |
| `PlayerChangedDimensionEvent` | If `enableDimensionWarp` and dim not in the list: append, then a server-tick queue (`ThaumcraftModule.DELAYED`, due 40 server ticks later, drained on `ServerTickEvent` END; dropped on logout) awards warp |
| `PlayerWakeUpEvent` | If `enableWarpCleansing` and the player slept at least `sleepMinHours` in-game hours (world-clock delta since the first tick seen asleep; no morning or `wakeImmediately` test): reduce **sticky** if `clearNormalWarp`, credit Comfort temp-warp cleansing for skipped time if `sleepComfortTempClear` |
| `PlayerTickEvent` END every **tickSeconds × 20** (default 600 / 30s) | Exposure: highest-G match only; pause banks otherwise |

### Dimension first visit

Persisted int array `VisitedDimensions`. Amounts: `dimensionNormalWarp` (**5**) + `dimensionTempWarp` (**5**). Sync, play `dimensionEntrySound` at `dimensionEntrySoundVolume` (3.0), send `dimensionChatMessageText`. Skip award/sound/chat if both amounts are 0.

After the 2s delay, abort if the player is dead, world is null, or the player is no longer in `playerEntities` (teleport/logout). Everything runs on the server thread; there is no worker thread.

### Sleep cleanse

Not a nap: the player must have slept **at least `Sleep Minimum Hours`** (default **6**; 1 hour = 1000 ticks). The clock is `World.getWorldTime()`, so Somnia fast-forward counts, and it does not matter whether the player wakes at morning, at night, or by leaving the bed. The start is recorded by the first `PlayerTickEvent` that sees `isPlayerSleeping()` and cleared on wake, logout and dimension change; a sleep with no record (restart mid-sleep) does not qualify. Sticky reduce `normalWarpReduction` if `clearNormalWarp`.

Temporary warp: the flat `clearTempWarp` extra stays **false**. Instead `sleepComfortTempClear` (default on) credits Homestead cleansing for the time the player's own ticks missed: `uncovered = (world time slept) - (player ticks while asleep)`. Somnia's Case B skips player ticks, so Comfort's 30s scan never ran for that time; Case A ticks the player too, so `uncovered` is about 0 and nothing is counted twice. `ComfortSystemHandler.applyAcceleratedWarpCleanse` converts it at the player's band (granted band if resting, else a fresh evaluation that needs furniture): `uncovered * (2 / 3 / 6) / 600` progress added to the same `WarpCleansingProgress` counter, each 12 clears 1 temporary warp (capped at the temp warp the player has; remainder carries over, or resets to `0` if capped below `due`). Chat only if something was actually cleared and `enableChatMessage`.

### Exposure

The handler **returns immediately** unless `ticksExisted % (exposureTickSeconds × 20) == 0` (default **30s**). Dim parse, Y, `isInsideStructure`, NBT, grant, whisper only on that pass.

**Warp Ward:** if `PotionWarpWard.instance` is active, skip the pass (banks frozen). Same intent as TC `handleWarp`.

Sources this pass (G from config; skip G ≤ 0):

1. `exposureDimensionGrants` `dimId=G` if current dim matches (parsed once into an int array, re-parsed when the config array object changes).
2. If `enableUndergroundExposure`: floor Y **in [Y Min, Y Max]** → `under` G; **Y < Y Min** → `underDeep` G. Y > Y Max is not underground. Both also need **darkness**: `World.getLightFromNeighbors` at the player's eye block (combined block and sky light, as mob spawning uses) **≤ `Underground Exposure Max Light`** (default 6; 15 turns the gate off). A lit base or a pit open to daylight is not a match, so its bank does not advance (and does not decrement). Decision in `ExposureRules.undergroundKey`. Dimension and dungeon sources have no light gate.
3. If `enableDungeonExposure` and `ChunkProviderServer.isInsideStructure(..., "RoguelikeDungeon", pos)` → `dungeon` G.

There is **no Tweaks mixin** on `isInsideStructure`. Roguelike Dungeons Arcana must register that name. Village detection ([rtg.md](rtg.md)) is a different inject.

**Winner:** highest G among matches. Tie-break: `underDeep` > `dungeon` > `under` > `dim:<id>`. Only that key’s bank in persisted `WarpExposureBySource` gets **+tickSeconds** (halved to `max(1, tickSeconds / 2)` for `under` / `underDeep` when the player has `aqtweaks:spelunker` and `SpelunkerComfort.underground(player)` is true). Losing matches get +0. No source / Warp Ward: **no decrement**.

When that key **≥ grantSeconds** (300): add **that G** temporary warp, sync, optional whispers, set **that** key to 0.

Old `WarpExposureProgress` int: on first pass with a winner, add it onto that key and remove the int.

Y knobs `@Config.RangeInt` **−256..256** (Depths).

Java G defaults: Nether 7, End 9, Aether 6, TF 5, Betweenlands 8, Atum 6, Beneath 7, Emptiness 10, Aurorian 6, upper underground (−20..30) 5, deep (Y < −20) 6, dungeon 4.

### Crimson Battlemage

A caster miniboss built on these focus mixins (Touch and Bolt for mobs, player-only seek, bats and clouds). Entity, focus library, cooldowns, brain and the mixin table are in [cultist-battlemage.md](cultist-battlemage.md).

### Focus & crucible mixins

Optional `mixins.aqtweaks.thaumcraft.json`. Vanilla INVOKEs MCP + `remap = true` (Gaia rule). Helpers in `ThaumcraftFocusHooks`.

- `MixinFocusEffectExecute` — Fire / Frost / Air / Earth / Flux / Curse / Heal `execute` → `attackEntityFrom`: `setMagicDamage()`. Does **not** change the hurt float (Reskillable `LivingHurtEvent` does). Fire keeps `isFireDamage`.
- `MixinFocusEffectHeal` — Heal only. HEAD/RETURN mark the caster and the non-undead living hit. `ThaumcraftFocusHooks` scales that target's `LivingHealEvent` (Magic outgoing, Benevolent, Blood Pact, Full Font). Other heals are unchanged. Does not redirect `heal`, so Thaumic Tweaker's heal-focus redirect can apply first. With `Nerfed Heal Focus Effect` on, Tweaker applies Regeneration and this scale does not run.
- `MixinCasterManager` — `getTotalVisDiscount` RETURN: Vis Thrift +0.30. `changeFocus` / `fetchFocusFromPouch` / `addFocusToPouch`: bauble pouch offset **4 → 100** so BaublesEX slots ≥ 4 stay negative (not `mainInventory`). Does **not** rewrite the armor `4` in `getTotalVisDiscount`. Those two pouch methods **skip** `IBaublesItemHandler.setChanged`: stock BaublesEX is a no-op, and the transformed method reads missing field `player` (`NoSuchFieldError`) after the focus was already taken out of the pouch. `markDirty` still runs.
- `MixinWarpEvents` — `checkWarpEvent`: Quiet Mind subtracts `round(0.35 × incident bound)` from warp severity after visor, before `PacketMiscEvent` (`<= 0` cancels the event).
- `MixinTileCrucible` — `update` (`func_73660_a`) heat check: redirects `IBlockState.getMaterial()` to return `Material.LAVA` if the block beneath is burning `simpledifficulty:campfire` (`burning == true`), enabling Simple Difficulty campfires as crucible heat sources without hard compile coupling. Heat runs only while the crucible tank has fluid (`getFluidAmount() > 0`). Returning `LAVA` uses the stock `+1` per tick branch, cap 200. An unlit campfire is left as `Material.CIRCUITS` and cools the crucible.
- `MixinTileInfernalFurnace` — gated metals below.

Do **not** add `thrown` to Reskillable allow-prefixes. Java default prefix `fireball` is ghast/Lich only (instance cfg may still be empty).

### Infernal Furnace gated metals

CraftTweaker `furnace_gated_metals.zs` removes the vanilla furnace recipe for twenty advanced ores and their dusts (gold, silver, fifteen Metallurgy metals, moonstone, cerulean, starmetal). The Infernal Furnace helper also lists Infuscolium (ore and dust) and ten alloy dusts (astral silver, amordrine, black steel, celenegil, damascus steel, desichalkos, quicksilver, shadow steel, steel, tartarite; brass and bronze are not gated) for gating handled in the pack config; alloys never roll nuggets. The Infernal Furnace only smelts what `FurnaceRecipes` still knows, and `canSmelt` false destroys the stack. `MixinTileInfernalFurnace` (`remap = false`) redirects `FurnaceRecipes.getSmeltingResult` on `canSmelt` and `func_73660_a`, and `getSmeltingExperience` on `ejectItem`. Both vanilla invokes use MCP descriptors with `@At(remap = true)`. `canSmelt` calls `isEmpty()` on the result with no null check, so the helper returns `ItemStack.EMPTY`, never null.

`InfernalFurnaceHelper` keeps a non-empty vanilla result unchanged (iron, copper, tin, zinc, prometheum, and any cluster recipe that is still registered). Otherwise, when `Enable Infernal Furnace Gated Metals` is on, a gated ore or dust cooks to **one** ingot. Every silver input, including Embers ore and gravel ore, outputs the canonical `embers:ingot_silver` (nugget bonus `embers:nugget_silver`; the Metallurgy silver items are retired by `canonical_metals.zs`). Raw ores (Dynamic Raw Ores, ore dictionary `raw<Metal>`) also cook to one ingot with no bonus roll. Syrmorite and Octine are listed too (`thebetweenlands:items_misc:11` and `thebetweenlands:octine_ingot`): no nugget roll (no nugget), but the 2% Rare Earth roll still applies to their ores. Stardust is not an input. `dustMoonstone` and `dustCerulean` are not in the script; an empty oredict matches nothing. The Embers melter stays at 288 mB where that script added it.

`func_73660_a` returns on the client. `ejectItem` passes the input ore to `getSmeltingBonus` and the output ingot to `getSmeltingExperience`. Experience above zero is kept (Congrega cluster smelts leave `1.0` on many ingots). At zero the fallback is `1.0` for gold and `0.7` for every other gated ingot.

Bonus rolls run at RETURN of `getSmeltingBonus`, once per bellows pass, and only for gated ores. Dusts do not roll. The live `CommonInternals.smeltingBonus` list is matched the same way Thaumcraft matches it (ore-dict string, or item plus meta, wildcard `32767`). A rule that already outputs that metal's nugget skips our nugget. `thaumcraft:nuggets:3` counts as the silver nugget. A rule that already outputs Rare Earth (`thaumcraft:nuggets:10`) skips Rare Earth. A cluster item is neither. Gold and silver already have both from Thaumcraft, so this mixin adds nothing. Congrega `Register Smelting Bonus` already puts the nugget on platinum and mithril ores, and Rare Earth on the cluster oredict, so those ores gain the `0.02` Rare Earth roll only. Other gated ores roll `0.33` for their nugget and `0.02` for Rare Earth. Starmetal has no nugget in the Astral jar; the `0.33` roll drops one Stardust (`astralsorcery:itemcraftingcomponent:2`) and that drop is new. The helper returns the original array when it adds nothing, and a new array when it adds a stack.

The flag is read on each call. Off does not restore the CraftTweaker removals. `canSmelt` stays false and the Infernal Furnace destroys those stacks.

### Betweenlands furnaces (gated metals)

`furnace_gated_metals.zs` also removed the vanilla Syrmorite and Octine smelting, so the Betweenlands Sulfur, Dual Sulfur and Draeton furnaces could not smelt them. They share `thebetweenlands.common.tile.TileEntityAbstractBLFurnace`, whose private `canSmelt` and `smeltItem` each call `FurnaceRecipes.getSmeltingResult`. `mixin/betweenlands/MixinTileEntityAbstractBLFurnace` (string target, `remap = false`, `@Redirect` with `@At(remap = true)`; config `mixins.aqtweaks.betweenlandsfurnace.json`, `required: false`, queued only if `thebetweenlands` is loaded) calls `BetweenlandsFurnaceHelper.getSmeltingResult`: the vanilla result when one exists, otherwise `oreSyrmorite` / `rawSyrmorite` give `thebetweenlands:items_misc:11` and `oreOctine` / `rawOctine` give `thebetweenlands:octine_ingot`, one ingot, no bonus. No Betweenlands types are imported (no compile dependency). The vanilla furnace stays blocked. Config `aqtweaks_betweenlands.cfg`, `Enable Betweenlands Furnace Gated Metals` (true).

### Mana-Weave infusion (Thaumcraft + Botania)

An infusion altar recipe (research `MANA_REPAIR`, Infusion tab, child of `INFUSIONENCHANTMENT`, needs `THEORY;INFUSION;2`) that gives any damageable item Botania's Manasteel self-repair. Registered in `CommonProxy.init` through `ManaRepairModule.init()` only when `thaumcraft` and `botania` are both loaded and `Enable Mana Repair` is on (recipe changes need a restart).

* **Marker.** One root NBT byte `aqtweaks_mana_repair` (`ManaRepairTag`). It holds no mod types, so the early `MixinItemStackDurability` can call it.
* **Central item.** Any `isItemStackDamageable()` item not yet tagged, not a Botania `IManaUsingItem`, and not already Manasteel (`ManaRepairLogic.isManasteelItem`: Botania's ten Manasteel items, `spartanshields:shield_botania_manasteel` and the 23 `spartanweaponryarcana:<type>_manasteel` weapons, which self-repair).
* **Pedestals (8).** The central item's Manasteel cousin (armor by slot, tool by tool class; Spartan shield and weapons by name through `ManaRepairLogic.cousins`) or one `blockManasteel` when there is none; one normal Mana Tablet with at least 500,000 mana (`REQUIRED_TABLET_MANA`; a creative tablet never qualifies; consumed, no return); `runeManaB`; `manaPearl`; `manaDiamond`; `thaumcraft:salis_mundus`; two `ingotThaumium`. `InfusionManaRepairRecipe.matches` builds the ingredient list from the central item and matches it with `RecipeMatcher`; the matrix consumes the actual pedestal items. The Thaumonomicon page shows the chestplate case.
* **Essentia and instability** (constants in `ManaRepairLogic`, tune after a test): Instrumentum 30, Praemunio 30, Potentia 60, Permutatio 30; instability 9.
* **Repair.** `ManaRepairHandler` (server `PlayerTickEvent` END) repairs one durability point per tick per tagged, damaged stack while mana lasts, as Botania's Manasteel gear does: 120 mana per point for tools and weapons (`requestManaExactForTool`, which applies Botania's armor-set discount), 140 for armor (`requestManaExact`). Tools repair from any inventory slot; armor only while worn. No fake players.
* **Mitigation.** `MixinItemStackDurability` (`ItemStack.damageItem` HEAD) calls `ManaRepairTag.absorbDamage` after the Reskillable durability perks: for a tagged stack held by a server-side, non-creative player, Botania mana pays 60 per point (tools) or 70 (armor), all or nothing, and the damage is cancelled. Only `ManaRepairBotania` touches Botania types.
* **Tooltip.** `client/manarepair/ManaRepairTooltipHandler` adds one line (`aqtweaks.manarepair.tooltip`).
* **Cost note.** At Botania's price a long-lived tool repaired from empty costs six figures of mana; `Mana Repair Cost Multiplier` scales it.
* **Files.** `thaumcraft/ManaRepairLogic` (pure, tested), `ManaRepairTag`, `ManaRepairBotania`, `ManaRepairHandler`, `ManaRepairModule`, `InfusionManaRepairRecipe`; `assets/aqtweaks/research/mana_infusion.json`; lang `research.MANA_REPAIR.*`.
### Portable Vis Battery

`thaumcraft:vis_battery` is a plain block with state `CHARGE` 0 to 10, no tile entity and no item NBT; its `damageDropped` returns 0, so breaking it lost the charge, and its `ItemBlock` has no subtypes, so different charges would merge in a stack. `MixinBlockVisBattery` (`func_180651_a` HEAD) returns the state's `CHARGE` (clamped by `VisBatteryCharge.damageFor`) when `Portable Vis Battery Charge` is on; mining, explosions, middle-click and Silk Touch then keep it, and placing the item restores it (vanilla `getStateForPlacement` reads the damage). `ThaumcraftModule.enableVisBatterySubtypes()` (init, `CommonProxy`) turns on `setHasSubtypes` so charges never merge; it stays on when the drop flag is off. Client (`client/thaumcraft/VisBatteryClient`): models for damage 1 to 10 (the empty icon, or the block's `charge=N` variants with `Charged Battery Model`) and a `Stored vis: N/10` tooltip. `MixinBlockVisBatteryCreative` (`getSubBlocks`, `func_149666_a` RETURN) adds a full battery to the creative tab with `Creative Charged Batteries`; it sits in the json `client` list because Thaumcraft marks `getSubBlocks` `@SideOnly(CLIENT)` and a dedicated server strips it (in the common list the failed injection would also drop the drop-charge mixin there). Carrying moves vis between places; breaking and re-placing does not recharge it. Nothing migrates for batteries already placed.

### Deep vis crystals

`ThaumcraftWorldGenerator.generateOres` picks crystal Y with `nextInt(max(5, getTopSolidOrLiquidBlock(x, 0, z) - 5))`, so the lowest sample is 0. The method returns at once in the Nether, and `generateNether` is empty. `DeepCrystalGenerator` is a Tweaks `IWorldGenerator` registered from `CommonProxy.init` when `thaumcraft` is loaded. It runs on new Overworld chunks only (`ModConfig.CONFIG_WORLD.overworldDim`).

Skipped when `Enable Deep Vis Crystals` is off, when Thaumcraft `generateCrystals` is off, or when `BiomeHandler.getDimBlacklist(dim)` or `getBiomeBlacklist` of the biome at chunk centre Y 50 is 0 or 2 (the same values that skip the parent's ore pass).

Per chunk, at `oreDensity` 100 and scale 1.0: 8 attempts and a size budget of 64. `Deep Crystal Density Scale` multiplies both. Each attempt picks X/Z within −6..+6 of the chunk centre and Y uniform in `[Deep Crystal Min Y, Deep Crystal Max Y]` (defaults −60 and −1). The shard roll matches the parent: `nextInt(6)` (metas 0..5), and one time in three a biome tag via `getRandomBiomeTag` / `getMetaByAspect` (a null tag re-rolls 0..5). Flux is meta 6, so a flux crystal is seeded only when that tag is flux. The 3×3×3 skips a cell when `nextInt(3) == 0`. A cell is placed when it is not liquid, is air or replaceable, and `BlockUtils.isBlockTouching(..., Material.ROCK, true)`. Size is `1 + nextInt(3)`, written with `setBlockState` flag 0. Placed sizes add up and further attempts stop once the sum exceeds the budget. `BlockDeepslate` uses `Material.ROCK`, so crystals attach to deepslate cave walls.

`BlockCrystal.spreadCrystal` and the random tick have no Y clamp. Growth, vis drain and flux pollution use the chunk aura, the same pool as the surface of that chunk. Explored chunks are left as they are.

### Runic shielding HUD

Thaumic Tweaker with **Runic Shielding Overhaul** off stores the shield in vanilla absorption, so damage is absorbed before armor. `handleRunicArmor` fills `PlayerEvents.runicInfo` on the **server only** (`!isRemote`). The client cap is the same sum: `getRunicCharge` on the four armor slots and baubles, then `RunicShieldingCalculateEvent.fire` (Astral). Recharge fills up to that cap. A golden apple adds to the same number and stays when it sits above the cap.

`MixinGuiIngameForgeRunicShield` is in **`mixins.aqtweaks.early.json`** (client). A late mixin on `GuiIngameForge` is refused (`loaded too early`) and the gold hearts stay. It reports absorption 0 from `renderHealth` while the client cap is above 0, then `RunicShieldHud` draws the rune overlay. `MixinRunicShieldingHudHandler` stays in `mixins.aqtweaks.thaumcraft.json` and cancels Tweaker's ten-rune bar. Compile-hard Thaumcraft, Thaumic Tweaker, Baubles, and Astral. The early mixin class does not import those parents; `RunicShieldHud` does.

- Shield points `min(absorption, cap)` are runes (`ParticleEngine.particleTexture`, `UtilsFX.drawTexturedQuad`). The first 10 sit on the red health hearts. Further points are rows above the health stack, each on an empty heart socket.
- **Armor bar clearance (2026-11-19):** Overloaded Armor Bar clamps the absorption it reads to 20 (one row) unless its "Override for Armor shift" option is on, so it could not clear a rune row plus a gold row. While our HUD replaces the hearts `MixinOverloadedArmorBarRunic` now makes it read no absorption (`RunicShieldHud.absorptionForArmorBar`) and moves its finished Y up by the real extra rows (`armorBarShift`, a `@ModifyVariable` on the `int y` local, slot 12 in 1.0.4g, `require = 0` so a different version fails soft). The Lava Charm bar still uses `absorptionForLayout`.
- Surplus `max(0, absorption - cap)` is gold absorption hearts above those rows (full offset 144, half 153), with the same socket. The cap is computed on the client; do not read `runicInfo` there.
- Extra rows add to `left_height` so the armor bar sits above them.
- **Mantle takes over the health bar.** Mantle's `ExtraHeartRenderHandler` (always registered) cancels `RenderGameOverlayEvent.Pre(HEALTH)` and paints every heart and the gold absorption itself, so `GuiIngameForge.renderHealth` (our redirect above) and Thaumic Tweaker's `Post(HEALTH)` rune overlay never run. `MixinMantleExtraHeartRunicShield` (`mixins.aqtweaks.thaumcraft.json`, client array, target by class-name string, SRG `func_110139_bj`) applies the same three steps to Mantle's `renderHealthbar`: `RunicShieldHud.prepare` at HEAD (HEALTH event only), `absorptionForHealth` in place of both of Mantle's absorption reads (`renderHealthbar`, `renderExtraAbsorption`), `RunicShieldHud.draw` at RETURN. The vanilla mixin stays for when Mantle's handler stands aside.
- **Overloaded Armor Bar draws the armor bar.** It cancels the `ARMOR` element and places its own bar from the raw `getAbsorptionAmount()` (`ceil(absorption / 20)` rows above the health rows), ignoring `GuiIngameForge.left_height`, so runic charge drawn on the health row left an empty row under the armor bar. `MixinOverloadedArmorBarRunic` (`renderArmorBar`) and `MixinOverloadedLavaCharmRunic` (`renderLavaCharm`, `require = 0`) redirect that read to `RunicShieldHud.absorptionForLayout`: raw absorption when the rune HUD is not replacing, otherwise 20 per row actually drawn above the health row (`extraRows`: rune rows past the first, plus gold surplus rows). Both are `@Pseudo`, by name, client list of the thaumcraft json.
- Diagnostics: set `Runic HUD Debug=true` (`aqtweaks_client.cfg`, category `runic hud`, default false) to log (once per 5 s, `[aqtweaks runic HUD]`) absorption, per-slot runic charge, the computed cap, `active` and whether Gnetum is loaded. Off by default.
- Overhaul on: Tweaker's attribute and overlay stay. No cap in `runicInfo`: absorption stays gold hearts. An apple that only fills a partial shield stays runes.

### Ring models

BaublesEX `MixinItemBaubles.getModel` builds `ModelBelt` for `thaumcraft:baubles` meta 2 and 6. Every other meta gets `ModelAmulet`. `switchTex` only has textures for meta 0 and 4, so rings (meta 1, 3, 5) get `texture == null`. `ModelBauble.renderWithTexture` then calls `TextureManager.bindTexture(null)`, which throws. `BaublesRenderLayer` never pops its matrix, and later baubles in that pass are not drawn.

Client mixins in `mixins.aqtweaks.baubles.json` (`required: false`). The `getModel` hook targets `ItemBaubles` (priority 500, after BaublesEX). The texture hook targets `ModelBauble`, which lives in BaublesEX. They stay out of the Thaumcraft json.

- `MixinItemBaublesRingModel` — `getModel` HEAD: meta 1, 3, or 5 returns null. `BaublesRenderLayer` skips a null model before `pushMatrix`. Meta 0 and 4 stay amulets; 2 and 6 stay belts.
- `MixinModelBaubleNullTexture` — `renderWithTexture` HEAD: cancel when `getTexture` is null, before `bindTexture`. Models with a texture still draw. Do not cancel `ModelAmulet.render` after the bind.

### Discovery flags (research triggers)

Thaumcraft grants some research as plain flags (`m_*` exploration, `f_*` fascination): `m_deepdown` below Y 10 and `m_uphigh` high up (checked in `ConfigResearch.checkPeriodicStuff` and again, identically, in ThaumcraftFix `CommonEventHandler.onLivingTickLate`), and `m_finddesert` / `m_findocean` from ThaumcraftFix (`BiomeDictionary.hasType(HOT)` and `OCEAN`). A research stage uses a flag through `required_research`; the research page shows `research.<key>.text` as the hint and an icon chosen by the key prefix (`m_` map, `f_` flask, `c_` chest, otherwise a plain tile). Tweaks adds no research that requires its new flags yet.

- **Scorching desert fix.** ThaumcraftFix grants `m_finddesert` ("You have visited the scorching desert.") in any `HOT` biome, so savannas, mesas, jungles and the Nether counted. `MixinCommonEventHandler` redirects its `hasType` calls: HOT answers `BiomeGroups.desert` (hot + dry + sandy, never Nether, wet, jungle or swamp; `Scorching Desert Excludes Savanna` optionally drops BOP Outback, Lush Desert, Xeric Shrubland). Vanilla deserts, all Atum biomes and the three BOP deserts count. Config `Enable Scorching Desert Fix`.
- **Deep down depth.** `m_deepdown` is tested in both places against Y 10; `MixinConfigResearchDeepDown` (Thaumcraft) and `MixinCommonEventHandler` (ThaumcraftFix) swap the constant for `Deep Down Max Y` (20). Both must change together. The Auromancy gate (`UNLOCKAUROMANCY@1` known, `@2` not) is Thaumcraft's own. The hint is overridden to "Journey deep into the caverns" in `assets/thaumcraft/lang/en_us.lang` (our mod loads after Thaumcraft, so it wins; check in game).
- **New flags (`ThaumcraftTriggerTick`, every 200 ticks per player, server).** Granted once with Thaumcraft's presentation (research flag, sync, dark-purple action-bar line `got.<key>`):
  - **Biome groups** (`BiomeGroups`, pure rules on `BiomeDictionary` type names, groups overlap): `m_aq_arctic` (COLD+SNOWY), `m_aq_jungle`, `m_aq_mountain`, `m_aq_swamp`, `m_aq_badlands` (MESA, or SAVANNA not SANDY), `m_aq_boreal` (COLD not SNOWY, not VOID), `m_aq_fungal`, `m_aq_magical` (MAGICAL not COLD), `m_aq_spooky`, `m_aq_plains` (not desert plains), `m_aq_forest`. Never in Nether/End-tagged biomes. Skipped in `Biome Group Excluded Dimensions` (default the Aether, dimension 4, treated like the Nether) and for the `jeid` placeholder biome.
  - **Dimensions** (`Dimension Triggers`, `id=flag`): Aether 4 `m_aq_dim_aether`, Twilight Forest 7, Beneath 10, Atum 17, Betweenlands 20, Aurorian 424, Emptiness 14676. Atum, Aurorian and the others also fire the biome groups; the Nether and End stay Thaumcraft's `m_hellandback` / `m_endoftheworld`.
  - **Deeper:** `m_aq_deeper` in the Overworld at or below `Deeper Max Y` (-30); not gated by any research.
- **Pack biome retag** (DEVBOX BiomeTweaker script `bop_not_magical.cfg`, `config/BiomeTweaker/scripts/` and `ServerPack`): Cherry Blossom Grove, Lavender Fields and Flower Island lose `MAGICAL`; Eerie, Ominous Woods, Thaumcraft Eldritch and Twilight Dark Forest Center move from `MAGICAL` to `SPOOKY`; the Thaumic Augmentation Emptiness, Emptiness Highlands and Tainted Lands lose `SPOOKY` and `MAGICAL` (the dimension flag covers them); BOP Marsh gains `SWAMP`.
- Hints and grant lines for every flag are in `assets/aqtweaks/lang/en_us.lang` (`research.<key>.text`, `got.<key>`).

### Research trigger reference (every automatic flag)

Read from the Thaumcraft 6.1 BETA26 and ThaumcraftFix 1.1.11 jars (bytecode), plus our code. A research stage uses any of these through `required_research`. Hint text key `research.<key>.text`; grant line `got.<key>`. "TC" = Thaumcraft's own check, "Fix" = ThaumcraftFix, "AQ" = Tweaks.

"Used by" lists research entries whose stages or parents name the flag, found by searching the research JSON in the installed Thaumcraft, ThaumcraftFix (patches), Thaumic Augmentation, Thaumic Wonders, Thaumic Tweaker, Thaumic Tinkerer Reborn and ThaumcraftResearchPatcher jars (only Thaumcraft, Thaumic Augmentation and Thaumic Wonders had hits), and the DEVBOX `config/` and `scripts/` folders (no hits). Code that sets a flag is in the "Condition" column; nothing in Tweaks code requires a flag yet. "Nothing found" means no hit in those places, not a guarantee that no other mod reads the key.

**Stock Thaumcraft: periodic checks** (`ConfigResearch.checkPeriodicStuff`, in the player update, server):

| Flag | Condition | Gate | Notes | Used by |
| --- | --- | --- | --- | --- |
| `m_hellandback` | Standing in a `NETHER`-type biome | none | `got.hellandback` | Infernal Furnace (`INFERNALFURNACE`, Artifice); Thaumic Augmentation: Water focus (`FOCUS_WATER`), Arcane Terraformer (`ARCANE_TERRAFORMER`); Thaumic Wonders: Nether hedge (`TWOND_NETHER_HEDGE`) |
| `m_endoftheworld` | Standing in an `END`-type biome | none | `got.endoftheworld` | Thaumic Augmentation: Thaumostatic Harness (`THAUMOSTATIC_HARNESS`), Arcane Terraformer; Thaumic Wonders: End hedge (`TWOND_END_HEDGE`) |
| `m_deepdown` | Player Y below 10 (pack: **20**, `Deep Down Max Y`) | `UNLOCKAUROMANCY@1` known, `@2` not | Also checked by Fix; `MixinConfigResearchDeepDown` + `MixinCommonEventHandler` change both | `UNLOCKAUROMANCY` (Basics) stage requirement |
| `m_uphigh` | Player Y above 0.4 x world height | same Auromancy gate | Also checked by Fix | `UNLOCKAUROMANCY` (Basics) stage requirement |
| `m_walker` | Walk statistic above 160000 (cm) | none | Golemancy movement parts | Boots of the Traveller (`BOOTSTRAVELLER`, Infusion) |
| `m_runner` | Sprint statistic above 80000 (cm) | none | | `BOOTSTRAVELLER` |
| `m_jumper` | Jump statistic above 500 | none | | `BOOTSTRAVELLER` |
| `m_swimmer` | Swim statistic above 8000 (cm) | none | | `BOOTSTRAVELLER` |

(The statistic names are inferred from the SRG fields `field_188100_j`, `field_188102_l`, `field_75953_u`, `field_75946_m`; the thresholds are read from the code.)

**Stock Thaumcraft: damage events** (`EntityEvents.entityHurt`, `LivingHurtEvent` on the player):

| Flag | Condition | Gate | Used by |
| --- | --- | --- | --- |
| `f_onfire` | Player takes fire damage | `BASEAUROMANCY@2` known | `BASEAUROMANCY` (Basics Auromancy), Greater foci (`FOCUSGREATER`) |
| `f_arrow` | Player is hurt by an arrow | none seen | Projectile focus (`FOCUSPROJECTILE`) |
| `f_fireball` | Player is hurt by a fireball | none seen | `FOCUSPROJECTILE` |
| `f_spit` | Player is hurt by llama spit | none seen | `FOCUSPROJECTILE` |

**Stock Thaumcraft: scans** (`ConfigResearch.initScannables`, Thaumometer scan; key is granted when the scanned thing matches). Entity scans use `instanceof`, so subclasses match:

| Flag | Scan targets | Used by |
| --- | --- | --- |
| `f_toomuchflux` | A Flux Rift entity (also an `EntityFluxRift` hook) | `FLUX` (Basics) stage requirement; parent link of Flux Cleanup and Bottle of Taint |
| `f_golem` | Any `EntityGolem`, Thaumcraft golem | `UNLOCKGOLEMANCY` (Basics) |
| `f_SPIDER` | Spiders | Climber golem legs (`GOLEMCLIMBER`) |
| `f_BAT` | Bats, Fire Bats | Bat spell focus (`FOCUSSPELLBAT`, only as a parent link) |
| `f_FLY` | Bats, Parrots, Fire Bats, Taint Swarms, Wisps, Ghasts, Blazes | Flying golem legs (`GOLEMFLYER`) |
| `f_TELEPORT` | Nether portal block, two End portal blocks, Ender Pearl, Endermen | Mirror (`MIRROR`, Artifice); Thaumic Wonders: Void portal (`TWOND_VOID_PORTAL`) |
| `f_BRAIN` | Brainy Zombies, plus one scanned item and one scanned block (not identified) | Brain in a jar (`JARBRAIN`), Biothaumic mind (`MINDBIOTHAUMIC`) |
| `f_DISPENSER` | Dispenser block and item | Basic turret (`BASICTURRET`), Advanced combat golem (`GOLEMCOMBATADV`) |
| `f_MATCLAY` | Clay ball, hardened clay blocks, a clay material | Clay studs (`MATSTUDCLAY`) |
| `f_MATIRON` | Ore dictionary `oreIron`, `ingotIron`, `blockIron`, `plateIron` | Iron studs (`MATSTUDIRON`) |
| `f_MATBRASS` | `ingotBrass`, `blockBrass`, `plateBrass` | Brass studs (`MATSTUDBRASS`) |
| `f_MATTHAUMIUM` | `ingotThaumium`, `blockThaumium`, `plateThaumium` | Thaumium studs (`MATSTUDTHAUMIUM`) |
| `f_MATVOID` | `ingotVoid`, `blockVoid`, `plateVoid` | Void studs (`MATSTUDVOID`) |
| `f_arrow` | Arrow entity or arrow item (second route) | Projectile focus (`FOCUSPROJECTILE`) |
| `f_fireball` | Any fireball entity (second route) | `FOCUSPROJECTILE` |
| `f_spit` | Llama spit entity (second route) | `FOCUSPROJECTILE` |
| `f_VOIDSEED` | One scanned item (not identified; presumably the Void Seed) | `UNLOCKELDRITCH` (Basics) |

Other scan keys beginning `!` (ORE, plants, mobs, Pechwand and similar) are Thaumcraft's own scan-progress marks, not flags to depend on.

**ThaumcraftFix (`CommonEventHandler.onLivingTickLate`, every 200 ticks, static; same Auromancy gate for the depth pair):**

| Flag | Condition | Notes | Used by |
| --- | --- | --- | --- |
| `m_deepdown` | Y below 10 (pack 20) | Mirrors TC (Fix re-implements it); changed by our mixin | `UNLOCKAUROMANCY` (Basics) stage requirement |
| `m_uphigh` | Above 0.4 x world height | Mirrors TC | `UNLOCKAUROMANCY` (Basics) stage requirement |
| `m_finddesert` | Biome has `HOT` | **Changed by us** to `BiomeGroups.desert` (hot + dry + sandy; `MixinCommonEventHandler`), so savannas, mesas, jungles and the Nether no longer count. Hint `got.finddesert` | Nothing found in the installed jars and pack config |
| `m_findocean` | Biome has `OCEAN` | Unchanged | Nothing found in the installed jars and pack config |

Fix also grants research from advancements (`AdvancementResearchEventHandler.onAdvancement`: an advancement mapped by `AdvancementResearchInfo` gives the player the mapped research keys) and patches research at load (`ResearchLoadEvent`); the mappings are in its data, not read here.

**Tweaks (`m_aq_*`, `ThaumcraftTriggerTick`, every 200 ticks per player, server):**

| Flag | Condition | Used by |
| --- | --- | --- |
| `m_aq_arctic` | Cold and snowy biome (not Nether/End/Ocean/River/Beach) | Nothing yet (flag only) |
| `m_aq_jungle` | Jungle biome | Nothing yet (flag only) |
| `m_aq_mountain` | Mountain biome | Nothing yet (flag only) |
| `m_aq_swamp` | Swamp biome | Nothing yet (flag only) |
| `m_aq_badlands` | Mesa, or savanna not sandy | Nothing yet (flag only) |
| `m_aq_boreal` | Cold, not snowy (not Nether/End/Void/Ocean/River/Beach) | Nothing yet (flag only) |
| `m_aq_fungal` | Fungal biome | Nothing yet (flag only) |
| `m_aq_magical` | Magical, not cold, not Nether/End | Nothing yet (flag only) |
| `m_aq_spooky` | Spooky biome | Nothing yet (flag only) |
| `m_aq_plains` | Plains, not hot-sandy, not Nether/End/Void | Nothing yet (flag only) |
| `m_aq_forest` | Forest, not Nether/End/Void | Nothing yet (flag only) |
| `m_aq_dim_aether` / `_twilight` / `_beneath` / `_atum` / `_betweenlands` / `_aurorian` / `_emptiness` | First time in dimension 4 / 7 / 10 / 17 / 20 / 424 / 14676 (`Dimension Triggers`) | Nothing yet (flag only) |
| `m_aq_deeper` | Overworld, Y at or below `Deeper Max Y` (-30) | Nothing yet (flag only) |

Biome groups are skipped in `Biome Group Excluded Dimensions` (the Aether by default). The Nether and the End stay on TC's `m_hellandback` and `m_endoftheworld`.

## Config (`aqtweaks_thaumcraft.cfg`)

| Name | Default | Live? | Meaning |
| --- | --- | --- | --- |
| Enable Sleep Warp Cleansing | true | yes | Master sleep sink |
| Sleep Minimum Hours | 6 | yes | In-game hours slept (world clock, 1000 ticks each) before any sleep cleanse applies. 0 = any recorded sleep |
| Sleep Comfort Temporary Warp Clear | true | yes | Credit Homestead temp-warp cleansing for sleep time the player ticks missed (see Sleep cleanse) |
| Clear Normal Warp | true | yes | Reduce sticky on sleep |
| Normal Warp Reduction | 1 | yes | Per successful sleep |
| Clear Temporary Warp | false | yes | Extra temp on wake; leave off |
| Temporary Warp Reduction | 2 | yes | Unused unless Clear Temporary is on |
| Enable Sleep Chat Message | true | yes | Chat if anything cleared |
| Sleep Chat Message Text | (purple “whispers grow quieter”) | yes | |
| Enable Dimension Entry Warp | true | yes | Master first-visit source |
| Dimension Entry Normal Warp | 5 | yes | Sticky |
| Dimension Entry Temporary Warp | 5 | yes | |
| Dimension Chat Message Text | (purple “ancient whispers”) | yes | |
| Dimension Entry Sound | `thaumcraft:whispers` | yes | Empty = no sound |
| Dimension Entry Sound Volume | 3.0 | yes | |
| Enable Villager Kill Warp | true | yes | Master switch for the villager kill source |
| Villager Kill Victim Entities | `minecraft:villager`, `traders:wandering_trader` | yes | Registry names that count |
| Villager Kill Permanent Warp | 1 | yes | Per kill, never cleared by sleep or Comfort |
| Villager Kill Normal Warp | 2 | yes | Sticky, per kill |
| Villager Kill Temporary Warp | 3 | yes | Per kill |
| Count Baby Villagers | true | yes | |
| Villager Kill Message Cooldown Seconds | 30 | yes | Sound and chat only; the warp is never skipped |
| Villager Kill Sound | `thaumcraft:whispers` | yes | Empty = no sound |
| Villager Kill Sound Volume | 2.0 | yes | |
| Villager Kill Chat Message Text | (purple “spilled blood is not forgotten”) | yes | |
| Enable Warp Exposure | true | yes | Master tick source |
| Exposure Tick Seconds | 30 | yes | Pass cadence |
| Exposure Grant Seconds | 300 | yes | Bank to grant |
| Exposure Dimension Grants | `-1=7` `1=9` `4=6` `7=5` `20=8` `17=6` `10=7` `14676=10` `424=6` | yes | `id=G` not seconds |
| Enable Deep Underground Exposure | true | yes | Both Y bands |
| Underground Y Max | 30 | yes | Upper band inclusive |
| Underground Y Min | -20 | yes | Upper inclusive; below = deep |
| Underground Exposure Warp | 5 | yes | G for −20..30 |
| Deep Underground Exposure Warp | 6 | yes | G for Y < −20 |
| Underground Exposure Max Light | 6 | yes | Both Y bands need light at the player's head ≤ this. 15 = no darkness gate |
| Enable Dungeon Exposure | true | yes | `RoguelikeDungeon` |
| Dungeon Exposure Warp | 4 | yes | |
| Enable Exposure Sound | true | yes | |
| Exposure Sound Effect | `thaumcraft:whispers` | yes | |
| Exposure Sound Volume | 2.0 | yes | |
| Enable Infernal Furnace Gated Metals | true | yes | Infernal Furnace smelts the furnace-gated ores and dusts (one ingot) and may add a nugget or Rare Earth for those ores. Off does not restore the furnace recipes; the Infernal Furnace destroys those stacks |
| Enable Deep Vis Crystals | true | yes | Seed vis crystal clusters below Y 0 on new Overworld chunks. Off leaves Thaumcraft's surface pass as it is. Also skipped when Thaumcraft `generateCrystals` is off |
| Deep Crystal Min Y | -60 | yes | Inclusive low Y for a cluster centre |
| Deep Crystal Max Y | -1 | yes | Inclusive high Y for a cluster centre |
| Portable Vis Battery Charge | true | yes | A broken or picked Vis Battery keeps its charge as item damage 0 to 10 |
| Vis Battery Charge Tooltip | true | yes | Client: `Stored vis: N/10` line |
| Charged Battery Model | false | restart | Client: charged items use the block's `charge=N` variants; off keeps the empty icon |
| Creative Charged Batteries | false | yes | List a full battery beside the empty one in the creative tab |
| Deep Crystal Density Scale | 1.0 | yes | Multiplies the parent's attempt count (8) and size budget (64), both already times `oreDensity/100`. 0 places nothing |
| Enable Mana Repair | true | restart | Mana-Weave recipe, research and the per-tick repair. Tagged items keep their tag when off |
| Enable Mana Repair Damage Mitigation | true | yes | Mana pays durability damage first (60 tool / 70 armor per point at x1) |
| Mana Repair Cost Multiplier | 1.0 | yes | Scales all four Botania prices; 0 is free |
| Enable Scorching Desert Fix | true | yes | m_finddesert only in real desert biomes (needs ThaumcraftFix) |
| Scorching Desert Excludes Savanna | false | yes | Drop BOP Outback / Lush Desert / Xeric Shrubland |
| Deep Down Max Y | 20 | yes | m_deepdown depth (Thaumcraft's own is 10); both mods |
| Enable Deeper Trigger | true | yes | m_aq_deeper |
| Deeper Max Y | -30 | yes | Overworld, at or below |
| Enable Biome Group Triggers | true | yes | The m_aq_* biome flags |
| Enabled Biome Groups | all eleven ids | yes | arctic, jungle, mountain, swamp, badlands, boreal, fungal, magical, spooky, plains, forest |
| Biome Group Excluded Dimensions | 4 | yes | No biome groups here (Aether) |
| Dimension Triggers | seven `id=flag` pairs | yes | First visit flags |

## Files

- `thaumcraft/ThaumcraftModule.java`
- `thaumcraft/VillagerKillWarp.java` — `LivingDeathEvent`: a real survival player whose own damage (true source, so a golem or pet kill does not count) kills a listed victim gets permanent 1, sticky 2 and temporary 3 warp (all configurable), then sync, sound and chat line (message cooldown only; the warp is never skipped). `VillagerKillWarpRules` holds the pure rules (victim list, babies, message cooldown); `VillagerKillWarpRulesTest`.
- `thaumcraft/ThaumcraftHelper.java` — compile-hard warp wrapper, type index 0/1/2 (NORMAL / TEMPORARY / PERMANENT), `sync` only if `EntityPlayerMP`. A failing call logs once and returns 0; it no longer disables warp for the session. No generics on class literals (see below).
- `thaumcraft/ThaumcraftFocusHooks.java` — `markMagic`, heal-focus window (`beginHeal` / `endHeal`), `LivingHealEvent` scale (direct `ReskillableBonuses.scaleOutgoingHeal` behind `isModLoaded("reskillable")`)
- `thaumcraft/ThaumcraftPerkHooks.java` — Vis Thrift / Quiet Mind / Full Font stamp (`PerkAccess.has`, guarded direct `ReskillableBonuses.stampFullFont`)
- `thaumcraft/InfernalFurnaceHelper.java` — gated-metal ingot, experience fallback, and nugget / Rare Earth rolls for `MixinTileInfernalFurnace`; the Betweenlands furnaces use `betweenlands/BetweenlandsFurnaceHelper` ([Betweenlands furnaces](#betweenlands-furnaces-gated-metals))
- `thaumcraft/DeepCrystalGenerator.java` — below-Y-0 vis crystal clusters on new Overworld chunks. Compile-hard Thaumcraft. Constructed only from the `thaumcraft`-loaded gate in `CommonProxy.init`
- `mixin/thaumcraft/MixinFocusEffectExecute.java`, `MixinFocusEffectHeal.java`, `MixinCasterManager.java`, `MixinWarpEvents.java`, `MixinTileCrucible.java`, `MixinTileInfernalFurnace.java`, `MixinBlockVisBattery.java` (portable Vis Battery, common), `MixinBlockVisBatteryCreative.java` (creative tab, client list), with `thaumcraft/VisBatteryCharge.java` and `client/thaumcraft/VisBatteryClient.java`
- `thaumcraft/RunicShieldHud.java` — client gear cap, rune rows, and gold surplus. Not `@SideOnly`
- `mixin/thaumcraft/MixinGuiIngameForgeRunicShield.java` — early json client, `GuiIngameForge.renderHealth`
- `mixin/thaumcraft/MixinRunicShieldingHudHandler.java` — late thaumcraft json
- `mixin/thaumcraft/MixinOverloadedArmorBarRunic.java`, `MixinOverloadedLavaCharmRunic.java` — late thaumcraft json client, Overloaded Armor Bar row offset
- `mixins.aqtweaks.thaumcraft.json`
- `thaumcraft/BiomeGroups.java` (pure), `DepthTrigger.java` (pure), `ThaumcraftTriggerHooks.java`, `ThaumcraftTriggerTick.java`; `mixin/thaumcraft/MixinConfigResearchDeepDown.java`; `mixin/thaumcraftfix/MixinCommonEventHandler.java` (`mixins.aqtweaks.thaumcraftfix.json`); tests `BiomeGroupsTest`
- `mixin/baubles/MixinItemBaublesRingModel.java`, `MixinModelBaubleNullTexture.java` — ring skip before the null texture bind; `mixins.aqtweaks.baubles.json` client array

## Do not regress

- The `m_deepdown` depth lives in two places (Thaumcraft and ThaumcraftFix); change both mixins together.
- New flags are lower-case `m_aq_*` so the research page draws the map icon; keep them lower-case.
- Always `syncWarp` after add/reduce on the server.
- Dimension warp is **first visit only** (persisted array). Login must seed the current dim.
- Sleep qualifies by hours slept (`Sleep Minimum Hours`, default 6), never by time of day or `wakeImmediately`. Default flat sleep sink is **sticky only**; temporary warp comes from the Comfort-rate credit, not a flat amount.
- The 2s dimension-warp delay is a server-tick queue, not a thread; do not reintroduce `new Thread`.
- Exposure banks **pause** when unmatched or Warp Ward; do not −seconds. Do not fill two banks in one pass.
- Old cfg `dimId=seconds` / interval keys are dead; grants are amounts.
- Comfort `WarpCleansingProgress` is a different counter.
- History: `ThaumcraftHelper` used raw `Class` locals because `Class<?>` there crashed Forge's SideTransformer on Java 21 class files. It no longer uses reflection or class literals; keep it free of `Class<?>`.
- Focus mixin: stamp magic only on `attackEntityFrom`; do not double-scale hurt. Heal scale is the marked heal-focus target only. Do not redirect `heal` on `FocusEffectHeal`.
- Snowballs stay non-magic (`thrown` is not an allow prefix).
- Vis Thrift still injects `getTotalVisDiscount` RETURN. Focus-pouch bauble offset is only the three pouch methods.
- Runic HUD does not change recharge, vis cost, or the overhaul attribute. The health redirect stays in the early json. A late mixin on `GuiIngameForge` does not apply. Overhaul off keeps absorption for damage. The client cap is worn `TC.RUNIC` plus Astral's calculate event, not `runicInfo`. First 10 runes sit on the red hearts. Past 10 uses empty sockets above the health stack. Gold hearts are only the surplus above that cap.
- Ring skip is only `thaumcraft:baubles` meta 1, 3, and 5. Amulets (0, 4) and girdles (2, 6) keep BaublesEX models. A null texture cancels `renderWithTexture` before `bindTexture`. Do not cancel `ModelAmulet.render` after that bind.
- Infernal Furnace gated smelt returns the vanilla result when one exists. One ingot, never null. Dusts do not roll nuggets. Do not add a nugget when a `SmeltBonus` for that ore already outputs it. Flag off does not restore the removed furnace recipes.
- Deep vis crystals do not change `generateOres`. The deep pass uses the parent's shard roll, 3×3×3, rock test, attempt count and size budget. `setBlockState` flag stays 0. Flag off or `generateCrystals` off places nothing below Y 0.

## Out of scope unless asked

- Rift placement below Y 0 (Thaumcraft still uses its surface height)
- Permanent warp from dimensions/sleep/exposure (permanent warp is granted only by killing a villager, see Villager kill warp)
- Mixin into Roguelike structure lookup
- Wiring `villageMinWellHeight` or village detection into dungeon warp
