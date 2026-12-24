# Quality Tools module

Last updated: 2026-12-24. Vanilla loot/durability mixins in `mixins.aqtweaks.early.json`.

Loot stamp, wear/Broken overlays, Dawnstone rune upgrades. Tweaks cfg: `config/arcanaquesttweaks/aqtweaks_qualitytools.cfg`. Mixins: vanilla loot/durability in **`mixins.aqtweaks.early.json`** (jar `MixinConfigs`; pack ships QT). QT + Embers targets in optional `mixins.aqtweaks.qualitytools.json`. Soft `@Mod` `after:qualitytools` (not `required-after`). Embers already `after:`.

## Locked intent

- One live QT `Quality` compound. Tweaks stash `aqtweaks.QualityBase` = last earned **kept** quality (`red` / `yellow` / `green` / `dark_aqua` (`blue` alias) / `gold`). `red` is a real trait, not a wear overlay.
- Pack quality JSON contract (per type): exactly **one** `dark_gray` = Broken; exactly **one** `gray` = wear. Tweaks looks those up by color.
- Wear/Broken never write QualityBase. `red` **does**.
- No QT living-update first stamp. Craft, `/give`, JEI, trades stay untagged until loot/drop/equipment hooks or a rune.
- World loot and drops stamp **before** pickup (`generateQualityTag(stack, false)`). First-gen `dark_gray` starts at **25%** remaining durability; first-gen `gray` at **50%**. Already-worse damage is kept. `red` is not forced to a fraction.
- Wear (default ≤20% remaining): unique `gray` only. **Never** if live is `dark_gray`. Wear never applies `dark_gray`.
- Repair: Broken at **≥ 26% and < 51%** remaining becomes wear `gray` (QualityBase kept). Wear, or Broken repaired in one step **past 51%**, clears that stamp and restores QualityBase (including `red`) or `normal`. Exactly 51% does neither. Do **not** strip `red`.
- Lethal damage: apply unique `dark_gray`, leave **one use** (`max - 1`), drop the stack, keep QualityBase, play `ENTITY_ITEM_BREAK` at volume 0.5 / pitch 1.5±0.15 — **except** `charm:salvage`, which Charm already salvages. Tweaks does not cancel that destroy, does not stamp Broken, and does not drop a second copy. A later hit that spends the last use of an already Broken tool is a real destroy. Wear still applies. Do not mixin Charm.
- Dawnstone Anvil: **strict** ladder, no skip: `red` → white (`normal`) → `yellow` → `green` → `dark_aqua` (or `blue` for backwards compatibility) → `gold`. Common does the first two hammers. Uncommon/Rare/Legendary are yellow→green, green→`dark_aqua` (`blue`), `dark_aqua` (`blue`)→gold. The **same** rune also rerolls that tier’s color (Common yellow, Uncommon green, Rare `dark_aqua`/`blue`, Legendary gold), equal chance among other Names of that color (weight unused). **One rune consumed** per success. Place the **tool/gear first** (slot 0), then the rune (slot 1), same as stock repair. Unwritten Rune (`sccraftingrunes:itemmatbag`) is never matched.
- Do not compile-hard `sccraftingrunes`; cfg defaults are registry names.
- Do not cancel all of `CommonEventHandler.onLivingUpdate` (attribute reapply must stay).
- Do not globally no-op `generateQualityTag(..., false)` (chest/drop stamping uses it).
- Reforging Station: still sync QualityBase after `reforgeTool` if the station exists.

## How the parents work

Quality Tools `1.0.7` (`qualitytools`, `QualityTools-1.0.7_for_1.12.2.jar`) stores `Quality` `{Name, Color, Slots, AttributeModifiers}`. `normal` writes **no** tag. `QualityToolsHelper.generateQualityTag(stack, boolean)`: `false` = first apply (stock living-update lambda); `true` = `TileEntityReforgingStation.reforgeTool`. Apply API is `ConfigLoader.qualityTypes` + `QualityType.itemMatches` / `QualityEntry`. Tweaks `matchingType` prefers a matching type that lists the live quality Name, else overlapping `Quality.Slots`, else first `itemMatches` (QT `baubles_trinket` matches every `IBauble`).

Embers `1.26.1` `DawnstoneAnvilRecipe.getResult` copies recipe output stacks, not input NBT. `TileEntityDawnstoneAnvil.getResult` **empties both slots first**, then asks the recipe. Leftover runes must be written back onto slot 1 inside `getResult`, not returned as a second output (those eject as item entities). `RecipeRegistry.getDawnstoneAnvilRecipe` returns the first `matches`. Tweaks recipes are inserted at index 0.

Charm Salvage (`charm:salvage`) listens to `PlayerDestroyItemEvent` after destroy. Tweaks’ `attemptDamageItem` mixin runs **before** that. Cancelling destroy would skip Charm.

Vanilla `TileEntityLockableLoot.fillWithLoot` materializes loot on first access (player or hopper).

Upgrade runes are SeriousCreeper Crafting Runes (`sccraftingrunes:common_mat` / `uncommon_mat` / `rare_mat` / `legendary_mat`, the shipped values). Cfg also accepts the `item*mat` paths as aliases.

## Algorithms

**Stamp (first gen, `false` only)**  
If untagged and `isQualityItem`: `generateQualityTag(stack, false)`. Then pre-damage `dark_gray` to 25% remaining / `gray` to 50% (`setItemDamage`; keep worse). Copy kept live colors to QualityBase. Server: `fillWithLoot` RETURN **only if `lootTable` was set at HEAD**, via `getItems()` (never `getStackInSlot` — that re-enters `fillWithLoot`); `PlayerContainerEvent.Open` (skip player inventory, crafting matrix/result, merchant); `EntityJoinWorld` `EntityItem`; living equipment except players.

**Skip living-update stamp**  
`@Redirect` only the `generateQualityTag` invoke in `CommonEventHandler`’s inventory lambda when the module is enabled.

**Wear / break** (`ItemStack.attemptDamageItem`, server, quality-capable; not creative when a player is present):  
- `isQualityItem` is the JSON whitelist **or** an existing Quality tag (including blank `Quality:{}`). Do not cache while `qualityTypes` is null or empty; never cache false.  
- Lethal + `charm:salvage`: do not cancel, do not Broken, do not Tweaks-drop.  
- Else lethal **with a player**: cancel destroy; item damage `max - 1` (one use left; `max == 1` stays at 0); save QualityBase if empty and live is not gray/Broken; unique `dark_gray`; drop; clear the stack; `ENTITY_ITEM_BREAK`. Vanilla `damageItem` may then write `itemDamage = 0`; the `damageItem` RETURN inject puts `max - 1` back only for that kept Broken stack.
- Else lethal **with a null player** (typical armor `attemptDamageItem`): same stamp + one use left; **leave the piece in the slot** (no drop). Skip the client thread (`FMLCommonHandler` effective side).
- Already `dark_gray` and the hit would destroy: do not cancel. Vanilla removes the stack.
- Missing `dark_gray`: log once, let vanilla destroy.
- Else remaining/max ≤ `lowDurability`, not Broken, no wear-flag: at most one roll per `wearCheckIntervalTicks` (40) when a player/world is present; null-player armor skips that interval and uses the mixin `Random`. Success p = `(damage/max) × (wearDurabilityRef / max(1, max/2)) × wearChance`, then clamp to `[wearChanceFloor, wearChanceCeiling]` (defaults 0.05–0.50) unless `wearChance` is 0. Then unique `gray`. Missing `gray`: log once.  
- `setItemDamage`: **quality items only** (`isQualityItem`). Leaving the low band clears the wear-flag only. Remaining **> `clearWear`** (0.51) restores QualityBase if live is gray or Broken. Remaining **≥ `brokenToGray` and < `clearWear`** (0.26) turns Broken into unique `gray` and leaves QualityBase. The one-use break write does not run this. Use the `damage` argument; do not call `getItemDamage()` from the RETURN inject (items such as CR Technomancer Scribing Tools write NBT in `getDamage` and re-enter `setItemDamage`). Re-entry is ThreadLocal-guarded.

**Rune anvil**

| Rune | ID | From (exact kept) | To |
| --- | --- | --- | --- |
| Common | `sccraftingrunes:common_mat` | `red` | strip Quality, clear QualityBase |
| Common | same | `normal` | `yellow` + QualityBase |
| Common | same | `yellow` | reroll `yellow` + QualityBase |
| Uncommon | `sccraftingrunes:uncommon_mat` | `yellow` | `green` + QualityBase |
| Uncommon | same | `green` | reroll `green` + QualityBase |
| Rare | `sccraftingrunes:rare_mat` | `green` | `dark_aqua` (`blue`) + QualityBase |
| Rare | same | `dark_aqua` / `blue` | reroll `dark_aqua` (`blue`) + QualityBase |
| Legendary | `sccraftingrunes:legendary_mat` | `dark_aqua` / `blue` | `gold` + QualityBase |
| Legendary | same | `gold` | reroll `gold` + QualityBase |

Rune apply is **unweighted**. Same-color reroll skips the live quality Name when another entry of that color exists. Step-up (e.g. green→dark_aqua) uses the full next-color pool (`QualityNbt.colorMatches` treats `dark_aqua` and `blue` interchangeably for backwards compatibility). `gray` / `dark_gray` refuse every rune except Common when QualityBase is `red` (gray overlay still counts as red→white). Failed match (quality gear in slot 0 + configured rune in slot 1, `matches` false): action bar `chat.aqtweaks.quality.rune_mismatch`, 40-tick cooldown, rune not consumed. No message for stock repair, empty slots, Unwritten Rune, rune-first placement, or auto-hammers with no nearby player.

JEI: a few example bottoms (iron sword/pick/chestplate). Missing rune item → that recipe does not register.

**Reforge (`true`)**  
Kept live color → QualityBase; `gray` / `dark_gray` / `normal` → clear QualityBase.

## Quality on mobs

Quality Tools writes its `Quality.AttributeModifiers` onto a stack but its living-update handler only applies them to players, so a mob wearing a Quality item would get the bare item. The Crimson Battlemage family wears Quality gear (the NBT carries the live `Quality` compound and the `aqtweaks.QualityBase` stash exactly as `/ct hand` prints them), so `thaumcraft/battlemage/GearAttributes.applyQuality` reads each worn stack's `Quality.AttributeModifiers` and applies them to the mob's attribute map: an attribute the mob does not have (attack speed, PotionCore's magic shielding, jump height, step height, magic damage unless PotionCore registers them) is skipped and logged once, and a modifier whose UUID is already present is never stacked. See [cultist-battlemage.md](cultist-battlemage.md).

## Files

| Piece | Role |
| --- | --- |
| `qualitytools/QualityToolsModule.java` | Bus: container open, entity join; postInit anvil recipes if `embers` |
| `qualitytools/QualityNbt.java` | QualityBase / wear-flag / color apply |
| `qualitytools/QualityStamp.java` | First-gen stamp + pre-damage |
| `qualitytools/QualityDurability.java` | Wear / break / restore (`>51%` restores `QualityBase`, `26–51%` Broken→`gray` wear); Salvage skip |
| `qualitytools/QualityRuneAnvilRecipe.java` | Dawnstone recipes (Embers import only here + register) |
| `mixin/MixinTileEntityLockableLoot.java` | `fillWithLoot` stamp when loot actually generated. `mixins.aqtweaks.early.json` |
| `mixin/MixinItemStackQualityDurability.java` | `attemptDamageItem` + `setItemDamage`, and `damageItem` HEAD and RETURN (a flag so a dark-gray tool keeps one use inside `damageItem`; `MixinItemStackDurability` clears it when its HEAD cancels `damageItem`, because the RETURN hook then does not run). `mixins.aqtweaks.early.json` |
| `mixin/qualitytools/MixinCommonEventHandler.java` | Skip living-update stamp |
| `mixin/qualitytools/MixinTileEntityReforgingStation.java` | Sync QualityBase after reforge |
| `mixin/qualitytools/MixinTileEntityDawnstoneAnvil.java` | Failed-rune action bar |
| `mixins.aqtweaks.qualitytools.json` | `required: false` |
| `ArcanaQuestTweaksConfig.QualityToolsModuleConfig` | `aqtweaks_qualitytools.cfg` |

Vanilla durability/loot mixins FQCN into `QualityStamp` / `QualityDurability` (compile-hard QT; no parent `import` on the mixin class). Do not import QT from `CommonProxy` or `ArcanaQuestTweaksConfig`. Pack ships Quality Tools.

## Live config (`config/arcanaquesttweaks/aqtweaks_qualitytools.cfg`)

| Category / Key | Type | Default | Description |
| --- | --- | --- | --- |
| `general` / `Enable Quality Tools Module` | bool | true | Master switch. False: living-update stamp is not skipped; Tweaks wear/break/runes/loot stamp off |
| `general` / `Low Durability` | double | 0.20 | Wear at or below this remaining/max |
| `general` / `Broken To Wear` | double | 0.26 | Broken becomes `gray` at or above this, while still below Clear Wear |
| `general` / `Clear Wear` | double | 0.51 | Past this, `gray` or Broken restores QualityBase. Exactly this ratio does neither |
| `general` / `Wear Chance` | double | 1.0 | Multiplier on used × (ref / (max/2)). 0 disables wear |
| `general` / `Wear Chance Floor` | double | 0.05 | Minimum p when Wear Chance > 0 |
| `general` / `Wear Chance Ceiling` | double | 0.50 | Maximum p when Wear Chance > 0 |
| `general` / `Wear Durability Ref` | int | 250 | Hardness term: ref / (max/2). Vanilla iron tool max |
| `general` / `Wear Check Interval Ticks` | int | 40 | Minimum ticks between wear rolls on one stack |
| `general` / `Trace Wear` | bool | false | Info-logs one `quality-wear ...` line per durability check (`latest.log` spam; debug only) |
| `general` / `Common Rune` | string | `sccraftingrunes:common_mat` | red→white, white→yellow, yellow reroll; `itemcommonmat` alias |
| `general` / `Uncommon Rune` | string | `sccraftingrunes:uncommon_mat` | yellow→green, green reroll; `itemuncommonmat` alias |
| `general` / `Rare Rune` | string | `sccraftingrunes:rare_mat` | green→dark_aqua (blue), dark_aqua (blue) reroll; `itemraremat` alias |
| `general` / `Legendary Rune` | string | `sccraftingrunes:legendary_mat` | dark_aqua (blue)→gold, gold reroll; `itemlegendarymat` alias |

## Pack instance (not this repo)

Quality JSON must keep **one** `dark_gray` and **one** `gray` per type. **`Quailities/tools.json` currently has `gray` (chipped) but no `dark_gray`** — add that or tool breaks cannot stamp Broken. Optional: weight 0 on those two so loot never rolls them (Tweaks still applies them). Shields/fishing need a `dark_aqua` (or `blue`) entry before Rare/Legendary match. `contenttweaker:reforge_rune` stays the Reforging Station material until that station is removed.

## Wear trace

`Trace Wear` (general, default false) enables one INFO `quality-wear ...` line per durability check. When off, `QualityDurability.trace` returns before reading NBT, and the call sites skip their formatting. Turn it on only while diagnosing wear and break.

## Rarity (read-only)

The [rarity overhaul](rarity.md) reads the stack's root NBT `Quality.Color` (the color name Quality Tools stores when it rolls a quality) and maps it to an item tier (green and yellow Uncommon, dark_aqua Rare, gold Legendary by default). It never writes Quality Tools data and does not import its classes. The `Quality:` tooltip line keeps the color Quality Tools gives it; the rarity color is only on the name line. The DEVBOX quality JSON uses `dark_aqua` (was `blue`) so Rare qualities match the Rare tier.

## Do not regress

- Do not `@Mod required-after:qualitytools`.
- Do not cancel all of `onLivingUpdate`.
- Do not mixin Charm; Salvage and Tweaks-Broken are mutually exclusive on the lethal hit.
- Do not consume Unwritten Rune / `itemmatbag` (`mat_bag`).
- Do not skip rungs (Common cannot turn `red` or `yellow` into `green` in one hammer). Same-tier reroll is not a skip.
- Do not use QT loot weights on Dawnstone runes. Same-tier reroll must not keep the current Name when another same-color entry exists.
- Do not stamp `ContainerPlayer` crafting slots or merchant trades.
- Do not put QT or Embers types on `CommonProxy` / `ArcanaQuestTweaksConfig`.
- Do not put `MixinTileEntityLockableLoot` / `MixinItemStackQualityDurability` in late `mixins.aqtweaks.json`.
- Do not cache `isQualityItem` while `qualityTypes` is null or empty; never cache a false miss.
- Do not require a live Quality tag (or a player) before wear/Broken; armor often calls `attemptDamageItem` with a null damager.
- Do not treat the one-use Broken write as a repair, and do not put that bar back after a real destroy of an already Broken tool.
- Do not call `getItemDamage()` from `setItemDamage` RETURN. Do not run wear/restore on non-quality items.
- Do not call `getStackInSlot` from `fillWithLoot` RETURN. Nested `fillWithLoot` (loot table already null) must not stamp.

## Verify

1. Craft a sword: no Quality in chest/hotbar.
2. Open a loot chest: `dark_gray` ~25% remaining, `gray` ~50%; pickup does not reroll.
3. Dawnstone: tool first, then the next rune; same rune again rerolls that color and changes Name when the pool has another entry (e.g. bauble Graceful → Athletic). Wrong rune: action bar, rune not consumed. Second Common after red→white → yellow.
4. Wear below 20%: stone/iron ~50% per eligible 40-tick damage hit; diamond pick ~0.29 at 90% used. Crafted untagged sword/shovel still eligible. QualityBase unchanged. Broken repaired to 26–51% becomes `gray`. `gray`, or Broken repaired past 51%, restores the saved quality. `Wear Chance` 0 never stamps. Armor with a null damager stamps in-slot (Broken stays equipped with one use left).
5. Break without Salvage: drop `dark_gray` at `damage == max - 1`; QualityBase intact; Salvage-matching sound. Spending that last use destroys the stack. Break with Salvage: Charm drop at 0 durability; no Tweaks second copy.
6. Boot without `qualitytools`: Tweaks mixin json for QT classes skipped; vanilla loot/durability mixins still apply (NCDFE if those helpers run — pack ships QT).
7. `.\build_gradle.ps1`: Java 21, QT + Embers jars in `libs/`.
