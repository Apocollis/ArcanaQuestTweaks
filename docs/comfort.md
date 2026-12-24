# Comfort module

Last updated: 2026-12-24. Player homes (cached whole-build scoring) added.

JSON (two files under `config/arcanaquesttweaks/`):

- `aqtweaks_comfort_settings.json` — thresholds, promote, pet value, entry furniture, combat cooldowns, penalties, bonuses
- `aqtweaks_comfort_blocks.json` — `category_limits` and `categories`

Always registered. No parent “Comfort mod” — Tweaks-owned, with optional hooks into other mods’ potions and warp.

The old combined `aqtweaks_comfort.json` is **not** loaded. Leave it on disk until you have copied `categories` / `category_limits` into the blocks file.

There is no Forge `@Config` for comfort and no mixin into those mods. Missing mods skip that benefit.

## Locked intent

A homestead rest loop: scan nearby cozy blocks and tamed pets, add potion bonuses and a small sitting or lying bonus, subtract player-state penalties, then grant **Rested** (registry `aqtweaks:homestead`). Rested lingers after the player leaves. While they are resting at home it is held at full duration, and **Hearthside** (registry `aqtweaks:clarity`, class `PotionClarity`) shows the at-home temporary-warp cleanse when Thaumcraft is loaded. Hearthside ends with the resting state. Also grants Simple Difficulty **cold resist** while standing in Biomes O' Plenty hot spring water.

Category caps stay. Repeats of one family decay. Penalties **do not** have a global cap. A cave and a garden both count. There is no roof gate. The shell tag only changes structure decay, and `non_shell_weight` can discount blocks the rays did not hit. A new settings file uses thresholds **15 / 40 / 60** (the shipped DEVBOX values). A file that already has the three threshold keys keeps those numbers.

## How parent/vanilla pieces work

| Source | What it provides | Tweaks use |
| --- | --- | --- |
| Vanilla | Sleep, sneak, ride, potions, food, health, `EntityTameable` | Rest detection, pet scan, hunger/health penalties |
| Tweaks | `PotionHomestead` | Shown as Rested. Registry `aqtweaks:homestead`. Icon `homestead_icon.png`. Max health +2 half-hearts per tier. Milk does not clear it |
| Tweaks | `PotionClarity` | Shown as Hearthside. At-home warp indicator. Registry `aqtweaks:clarity`. Not applied without Thaumcraft |
| Lang | `en_us.lang` | `effect.aqtweaks.rested=Rested` (`PotionHomestead.getName`), `effect.aqtweaks.hearthside=Hearthside` (`PotionClarity.getName`); the old `homestead` and `clarity` keys are kept. A resource pack lang (ContentTweaker) can override a key, which is why the display keys were renamed |
| Thaumcraft | Temp warp capability | Same `ThaumcraftHelper.reduceWarp` as the TC module; progress NBT `WarpCleansingProgress` (not `WarpExposureProgress`) |
| Simple Difficulty | thirst, body temp, `cold_resist` / `heat_protection` / `cold_protection` / `heat_resist` | `SimpleDifficultyHelper` (guarded compile-hard) for thirst/temp; potions by resource name — null-safe |
| Somnia | `somnia:sleepy` / `exhausted` / `fading` | default rows in `penalties.effects` |
| Farmer's Delight | `farmersdelight:comfort` | default row in `bonuses.effects` |
| Extra Alchemy | `extraalchemy:effect.learning` | Not granted unless a `rested.potions_*` row names it. A row with `learning: true` is removed on granted II/III |
| Soot | `soot:experience_boost` | Not granted unless a `rested.potions_*` row names it |
| Elenai Dodge 2 | `FeathersHelper`, `MaxFeathersEvent` | Vigor interval and Fortitude max feathers. Compile-hard. A `rested.potions_*` entry can still apply `endurance` / `replenishment` by name |
| Biomes O' Plenty | `biomesoplenty:hot_spring_water` | Block at feet or head |

## Design plan (rest loop)

Server only. Furnishings scan on `TickEvent.PlayerTickEvent` **END**, every **600 ticks** (30s), staggered by `(ticksExisted + entityId) % 600`. Bonuses, penalties, the rest pose and the ladder refresh every **40 ticks** in a home context (cached scan has entry furniture, or Rested is active). A cached scan older than **1200 ticks** is refreshed first. Eating and waking refresh immediately. Entry is checked on the 2s pass (the cached scan can be up to 30s old), and also on eating and waking. Hurt, attack, lost furniture, or score below I end the **resting** state at once and do **not** remove Rested. Clarity is removed at once.

1. If NBT `AQTComfortResting` is false: player must pass `isPlayerResting`; not be inside the hurt or attack cooldown; the scan must include a block in `entry_require_categories` (default hearth / bedding / seating); **effective** score ≥ Rested I → set tag, starting granted band `max(1, min(RestedBonuses.restedTier(player), eval.scoreBand))` (preserves lingering Rested tier up to the current score band), stamp `AQTComfortBandSince`, apply that tier.
2. If already resting: **do not** require sneak/sleep/still. Below I, or no required furniture in range → clear the tag and the ladder NBT. Do **not** remove Rested. Remove Clarity. A configured potion entry counts down; a `learning` entry is removed only when the granted band becomes II or III.
3. Granted band promotes **one step** after `promote_ticks_2` or `promote_ticks_3` (default 1200 / 60s) while the score still supports the next band. Demote **immediately** while resting if the score cannot support the granted band.
4. `LivingHurtEvent` on a player (amount **> 0**) ends the resting state and stamps `AQTComfortHurtAt`. Re-entry is blocked for `damage_cooldown_ticks` (default **600** / 30s). Amount 0 does nothing. Missing tag is eligible (do not treat `0` as a stamp).
5. `AttackEntityEvent` ends the resting state and stamps `AQTComfortAttackAt`. Re-entry is blocked for `attack_cooldown_ticks` (default **300** / 15s). Melee attack event only, not projectiles. Entry waits until **both** cooldowns expire. Rested is not removed.

`isPlayerResting` (entry only):

- Sleeping in a bed, **or**
- **`isRiding()`** (mounts, boats, minecarts, chairs that use riding — not a sit-pose check), **or**
- Sneaking, **or**
- Nearly stationary: `motionX² + motionZ² < 0.001` (Y motion ignored).

## Scoring

Scan **25×5×25** (3,125 cells) from the player position: horizontal radius **±12 inclusive**, **dy -2..+2**. Skip unloaded blocks. Look up each block’s registry id in `COZY_BLOCKS`. This is the scan outside any registered home. Inside a home the whole home is scored instead, see [Player homes](#player-homes).

Pets: `EntityTameable` in a ±16 box around the player **block** (`getPosition()`, inclusive +1 on the far edge). Count if `isTamed()` and `ownerId` equals the player. Each pet adds `pet_comfort_value` under category `pets`.

Per category: group by family, sort weight descending, then sum `weight × decay^index` for the top **N** (`category_limits`, default 1 if missing). Default decay is 0.6. `repeat_decay_overrides` can set a category (structure 0.5, pets 1.0). Same block id in two categories cannot happen; last apply wins if the JSON repeats an id. The shell tag (roof, wall, window, floor) is taken on this scan. It changes which structure blocks share a decay group. It does not reject a room.

Then add **all** active `bonuses.effects` amounts and the sitting or lying bonus. Then subtract formula penalties plus **all** active `penalties.effects` (no global cap):

| Source | Formula |
| --- | --- |
| Temperature (SD) | 1.5 per body-temp point outside 11–14; **0** if heat potions while hot or cold potions/resist while cold |
| Thirst (SD) | `(20 − thirst) × 0.75` |
| Hunger | `(20 − food) × 0.5` |
| Health | `(1 − hp/baseMax) × 15`. Fortitude's own max-health bonus is taken out of `baseMax` first, and the ratio is clamped at 1 |
| Potion effects | sum of `penalties.effects` whose potion is active (defaults: Somnia sleepy 10, exhausted 25, fading 40) |

`bonuses.effects` default is `farmersdelight:comfort` **+10**. Duplicate potion rows stack. Somnia only leaves one fatigue effect on the player, so those three rows do not stack in play.

`effective_score = max(0, cozy + bonuses − penalties)`.

Thresholds are floats in JSON. A **new** file uses 15 / 40 / 60, the same as the shipped DEVBOX file. A file that already stores the three keys keeps those numbers. They set the **maximum** band the score allows. Warp and the native bonuses use the **granted** band:

| Granted | After | Rested | At home |
| --- | --- | --- | --- |
| I | immediately when score ≥ I | 5 min, Insight +10%, Vigor 25 ticks, Fortitude +1 heart / +1 feather | Clarity, +2 warp / 30s |
| II | 60s at I while score ≥ II | 10 min, +20%, 20 ticks, +2 / +2 | Clarity, +3 warp |
| III | 60s at II while score ≥ III | 15 min, +30%, 15 ticks, +3 / +3 | Clarity, +6 warp |

Rested duration is held full while resting and then counts down. Vigor is the interval 25 / 20 / 15 ticks per half-feather (base 30). It is not a flat modifier any more: `StaminaRegenPace` caps every refill state (Resting 10, Moving 20, Active 30) at that interval, see [stamina.md](stamina.md#regen-pace). `AQTVigorDelta` is only read once to undo a delta an older build applied. On the Comfort tab hover box, this is displayed as the time required to restore 10 full feathers: `Vigor: restores 10 feathers in Xs (base 30s)` (25s for Tier I, 20s for Tier II, 15s for Tier III). Fortitude health is the potion attribute (`+2` half-hearts times amplifier + 1). Fortitude stamina is `MaxFeathersEvent.addMaximum` and does not refill. On a tier change `reconcile` pushes the new maximum with `StaminaMaxSync.sync` (lowers current feathers if above it, then `PacketTemperatureMax`), never `FeathersHelper.syncMaxFeathers`, which resends the full Elenai config packet and disconnected the player mid-game ([stamina.md](stamina.md)). Insight multiplies XP orbs and keeps the fraction in `AQTInsightXpCarry`. Native potion lists ship empty. A `rested.potions_*` row is refreshed while that band is held and then counts down.

All `PotionEffect`s use ambient **true**, particles **false**. No regen, saturation, or SD thermals from Rested. Milk does not clear Rested. Death does. The placement burst is a world particle, not a potion particle.

### `/aqcomfort` (OP)

`ArcanaQuestTweaks.serverStarting` registers `CommandAqComfort` (perm **2**, player only) next to `/aqvillage`. No args scans. `reload` and `families` are the other forms.

Runs the same 25×5×25 scan as the 30s tick, **applies** the ladder immediately (entry still needs rest pose, furniture, score, and no combat cooldown), then prints:

- resting tag, rest pose, furniture gate, score band vs granted, hurt/attack remaining ticks, ticks until promote (or `-`)
- cozy / bonus / penalty / effective
- capped cozy **by category**
- each active `bonuses.effects` row
- temp, thirst, hunger, health, plus each active `penalties.effects` row

Non-OP denied. Console without a player errors.

### Warp cleanse math

Only if `thaumcraft` is loaded **and** the player is resting (Clarity would be showing). Progress is persisted NBT `WarpCleansingProgress`. Each **600-tick** scan adds **2 / 3 / 6** (granted I / II / III). The 40-tick pass does not add progress. If the counter is **≥ 12**, reduce 1 temporary warp (`ThaumcraftHelper` type **1**) if any, `syncWarp`, and set the counter to **0** (remainder discarded; a firing with 0 temp warp still spends the bar). During Somnia sleep, `applyAcceleratedWarpCleanse` converts Case B `uncoveredTicks` (`>= 600`) at `(uncoveredTicks * perScan) / 600` (using granted band I/II/III, or evaluated score band if not currently resting), carries remainder `% 12` forward on `WarpCleansingProgress`, or resets remainder to `0` if temporary warp reached 0 (`cleared < due`). Losing the resting state does **not** clear the counter and does remove Clarity. Stored values **> 12** are treated as 0 once.

Time to 1 temp warp at the 30s interval:

- I: +2 → 6 scans → **180s**
- II: +3 → 4 scans → **120s**
- III: +6 → 2 scans → **60s**

Comfort drain is **temporary warp only**. Sleep in the Thaumcraft module is **sticky only** by default; temp during a Somnia night is this Rested bar plus TC decay. See [thaumcraft.md](thaumcraft.md).

### Hot springs (separate tick)

`PlayerTickEvent` **START**, every **20 ticks**. Feet or the block above: `biomesoplenty:hot_spring_water`. Apply `simpledifficulty:cold_resist` for **200 ticks**, amp 0, ambient, no particles. Independent of Rested.

## JSON schema

Gson. Unknown fields ignored. Failure of **one** file uses in-memory defaults for that file only.

Both files load in `ComfortConfigLoader.load` from preInit. `/aqcomfort reload` reads them again. A cfg save in the in-game GUI does not.

**Chunk Steward hotspots (API 7).** `comfort/home/HomeHotspots` reports the exact home chunks of every dimension (the bed's chunk per `HomeRecord`, offline owners included) through `PipelineContext.setHomeHotspots`, and turns Chunk Steward's own bed guessing off with `setHomeHotspotsManaged(true)`. `HomeRegistry.establish`, `removeOwner`, the "bed is gone" drop and `load` only set a flag; the overworld tick sends once, for every registered dimension (empty arrays where there are no homes, so a removed home loses its hotspot). Chunk Steward keeps the reported state across its session reset. Off when `home_enabled` or `home_register_chunksteward_hotspots` is false, or Chunk Steward is older than API 7 (logged once; its bed detection stays on). Chunk Steward gives each home its own radius (`stage2.homeRadius`, 30).

**Settings** (`aqtweaks_comfort_settings.json`):

```json
{
  "pet_comfort_value": 3.0,
  "threshold_homestead_1": 15.0,
  "threshold_homestead_2": 40.0,
  "threshold_homestead_3": 60.0,
  "promote_ticks_2": 1200,
  "promote_ticks_3": 1200,
  "scan_radius": 12,
  "scan_dy": 2,
  "repeat_decay": 0.6,
  "repeat_decay_overrides": { "structure": 0.5, "pets": 1.0 },
  "band_min_categories": null,
  "band_require_2": [],
  "band_require_3": [],
  "structure_decay_key": "role_family",
  "non_shell_weight": 1.0,
  "unlisted_structure_weight": 0.25,
  "structure_stairs_weight": 1.0,
  "natural_blocks": [],
  "families": {},
  "vigor_base_interval": 30,
  "damage_cooldown_ticks": 600,
  "attack_cooldown_ticks": 300,
  "entry_require_categories": ["hearth", "bedding", "seating"],
  "rest_bonus": {
    "enabled": true,
    "sitting": 3.0,
    "lying": 5.0,
    "grace_ticks": 600,
    "ignore_vehicles": []
  },
  "clarity": {
    "require_temp_warp": false,
    "duration_ticks": 900
  },
  "rested": {
    "duration_1": 6000, "duration_2": 12000, "duration_3": 18000,
    "insight_1": 0.10, "insight_2": 0.20, "insight_3": 0.30,
    "vigor_1": 25, "vigor_2": 20, "vigor_3": 15,
    "stamina_1": 2, "stamina_2": 4, "stamina_3": 6,
    "potions_1": [], "potions_2": [], "potions_3": []
  },
  "penalties": {
    "enabled": true,
    "temperature": {
      "enabled": true,
      "comfort_min": 11,
      "comfort_max": 14,
      "per_point_outside": 1.5,
      "heat_ignore_potions": [
        "simpledifficulty:heat_protection",
        "simpledifficulty:heat_resist"
      ],
      "cold_ignore_potions": [
        "simpledifficulty:cold_protection",
        "simpledifficulty:cold_resist"
      ]
    },
    "thirst": { "enabled": true, "per_missing_point": 0.75 },
    "hunger": { "enabled": true, "per_missing_point": 0.5 },
    "health": { "enabled": true, "per_missing_fraction": 15.0 },
    "effects": [
      { "enabled": true, "potion": "somnia:sleepy", "amount": 10.0 },
      { "enabled": true, "potion": "somnia:exhausted", "amount": 25.0 },
      { "enabled": true, "potion": "somnia:fading", "amount": 40.0 }
    ]
  },
  "bonuses": {
    "enabled": true,
    "effects": [
      { "enabled": true, "potion": "farmersdelight:comfort", "amount": 10.0 }
    ]
  }
}
```

The four formula penalties are their own objects under `penalties`. A missing object uses the defaults below; `penalties.enabled` false skips all of them. Player-home settings (`home_*`) are listed under [Player homes](#player-homes).

| Object | Key | Default | Meaning |
| --- | --- | --- | --- |
| (root) | `pet_comfort_value` | 3.0 | Cozy value per owned tamed pet (`±16` box) |
| (root) | `threshold_homestead_1` / `2` / `3` | 15.0 / 40.0 / 60.0 | Minimum effective score per band (existing files keep their stored keys) |
| (root) | `promote_ticks_2` / `promote_ticks_3` | 1200 / 1200 | Resting ticks needed to promote I→II and II→III |
| (root) | `scan_radius` / `scan_dy` | 12 / 2 | Outside-home scan box (`25×5×25`) |
| (root) | `repeat_decay` | 0.6 | Geometric repeat multiplier per family inside a category |
| (root) | `repeat_decay_overrides` | `{"structure": 0.5, "pets": 1.0}` | Per-category repeat decay override |
| (root) | `band_min_categories` / `band_require_2` / `band_require_3` | `null` / `[]` / `[]` | Optional category count and required categories for bands II/III |
| (root) | `structure_decay_key` | `"role_family"` | Shell/family grouping mode for `structure` category repeats |
| (root) | `non_shell_weight` / `unlisted_structure_weight` / `structure_stairs_weight` | 1.0 / 0.25 / 1.0 | Shell-ray discount and fallback weights for structure blocks |
| (root) | `natural_blocks` / `families` | `[]` / `{}` | Unlisted natural exclusions and custom block family groups |
| (root) | `vigor_base_interval` | 30 | Baseline Elenai regen ticks used to calculate Vigor reductions and tooltips |
| (root) | `damage_cooldown_ticks` | 600 | After amount > 0 hurt, skip resting **entry** this many ticks |
| (root) | `attack_cooldown_ticks` | 300 | After `AttackEntityEvent`, skip resting **entry** this many ticks |
| (root) | `entry_require_categories` | `hearth`, `bedding`, `seating` | Scan must include a cozy block in one of these; empty list = no furniture gate |
| `rest_bonus` | `enabled` / `sitting` / `lying` / `grace_ticks` / `ignore_vehicles` | true / 3.0 / 5.0 / 600 / `[]` | Rest pose bonus when riding/sitting or sleeping; lingers `grace_ticks` |
| `clarity` | `require_temp_warp` / `duration_ticks` | false / 900 | Hearthside indicator gate and duration |
| `rested` | `duration_1/2/3`, `insight_1/2/3`, `vigor_1/2/3`, `stamina_1/2/3`, `potions_1/2/3` | 6000/12000/18000; 0.10/0.20/0.30; 25/20/15; 2/4/6; `[]` | Per-tier Rested duration, XP bonus, Vigor target interval, Fortitude half-feathers, and extra potions |
| `penalties.temperature` | `enabled` | true | Off = body temp never costs |
| `penalties.temperature` | `comfort_min` / `comfort_max` | 11 / 14 | Free band |
| `penalties.temperature` | `per_point_outside` | 1.5 | Per body-temp point past the band |
| `penalties.temperature` | `heat_ignore_potions` | SD `heat_protection`, `heat_resist` | Any active while **hot** → penalty 0 |
| `penalties.temperature` | `cold_ignore_potions` | SD `cold_protection`, `cold_resist` | Any active while **cold** → penalty 0 |
| `penalties.thirst` | `enabled` / `per_missing_point` | true / 0.75 | `(20 − thirst) × per_missing_point` |
| `penalties.hunger` | `enabled` / `per_missing_point` | true / 0.5 | `(20 − food) × per_missing_point` |
| `penalties.health` | `enabled` / `per_missing_fraction` | true / 15.0 | `(1 − hp/maxHp) × per_missing_fraction` |

**Legacy aliases.** Read only when `effects` is absent on that object; `effects` always wins.

| Legacy key | Shape | Replaced by |
| --- | --- | --- |
| `penalties.somnia` | `enabled`, `sleepy_potion` / `sleepy`, `exhausted_potion` / `exhausted`, `fading_potion` / `fading` | `penalties.effects` |
| `bonuses.farmers_delight_comfort` | one `{ enabled, potion, amount }` | `bonuses.effects` |

`penalties.somnia` with `enabled: false` and no `effects` yields **no** potion penalties. Neither `effects` nor the legacy key present → built-in defaults (the three Somnia rows / Farmer's Delight +10).

**Blocks** (`aqtweaks_comfort_blocks.json`):

```json
{
  "category_limits": { "hearth": 1, "crafting": 1, "pets": 2 },
  "categories": {
    "hearth": { "farmersdelight:stove": 4.0 },
    "crafting": { "minecraft:crafting_table": 3.0 }
  }
}
```

`categories` maps category name → (block id → weight). Limits and category names must match; a category with blocks but no limit uses **1**.

### Default limits

| Category | Limit |
| --- | --- |
| hearth | 1 |
| crafting | 1 |
| bedding | 1 |
| seating | 2 |
| lighting | 3 |
| study | 2 |
| decoration | 4 |
| nature | 3 |
| structure | 8 |
| pets | 2 |

`pet_comfort_value` default **3.0**.

### Default blocks (rebuild content)

| Category | Id | Weight |
| --- | --- | --- |
| hearth | `farmersdelight:stove` | 4 |
| crafting | `minecraft:crafting_table` | 3 |
| bedding | `comforts:hammock` | 3.5 |
| bedding | `minecraft:bed` | 3 |
| bedding | `comforts:sleeping_bag` | 2 |
| seating | `bibliocraft:seat` | 3 |
| lighting | `saltmod:salt_lamp` | 2 |
| lighting | `fancylamps:gothic_lamp` | 2 |
| lighting | `rustic:iron_lantern` | 2 |
| study | `bibliocraft:bookcase` | 1.5 |
| study | `inspirations:bookshelf` | 1.5 |
| decoration | `minecraft:carpet` | 1 |
| decoration | `minecraft:standing_banner` | 1.5 |
| decoration | `minecraft:wall_banner` | 1.5 |
| nature | `minecraft:flower_pot` | 1.5 |
| nature | `minecraft:red_flower` | 1 |
| nature | `minecraft:yellow_flower` | 1 |
| structure | `rustic:slate_chiseled` | 1 |
| structure | `earthworks:block_plaster` | 1 |
| structure | `earthworks:block_adobe` | 1 |
| structure | `earthworks:block_cob` | 1 |

Missing pack blocks simply never match; they do not crash.

## Player homes

The 25×5×25 scan only sees two blocks above and below the player, so a multi-storey build loses its other floors. A **home** is a cached region: the connected interior of a build, any number of floors, scored once and reused. Code in `comfort/home/`.

**Establish.** Automatic. Sleeping in a bed (wake) or setting spawn at a bed (`PlayerSetSpawnEvent`) registers a home anchored on that bed for that player. A bed is any block whose `isBed` is true (`HomeBeds`): vanilla, Hay Bed, Cosmetic Beds, Betweenlands and Aether beds. Comforts hammocks and sleeping bags never count; Comforts cancels the spawn event for them and our handlers run at LOW priority. Setting spawn anywhere else, or clearing it, removes their home. One home per player. `/aqhome rescan` and `/aqhome info` are the OP tools.

**Region.** A sliced flood fill (`HomeFiller`, pure) from the cells beside the bed through every passable cell: air, plants, torches, ladders and the like (`WorldProbe.passable` also counts any `Block.isLadder` block as open: a 1.12 ladder keeps a thin collision slab, so a collision-only test would wall off the level above a ladder shaft). Doors, fence gates and trapdoors are **portals** (see Doors below), whatever their open or closed state. Stairs and slabs are solid but a staircase's headroom connects the floors. The solid blocks touching the region (walls, floors, roof and furnishings) are kept as the **boundary** with a roof / wall / floor role (glass counts as window) so the structure decay key works as before. The fill stops at `home_max_cells` (12000), at an unloaded block, or with no open cell beside the bed; then the region is a **box** around the bed (`home_fallback_radius` 12 horizontally, 6 down and 8 up). The fill never loads a chunk and runs `home_fill_cells_per_tick` (400) cells per tick.

**Doors (portals).** Every door, fence gate and trapdoor the fill reaches is judged once, by the cell on its far side, in three layers. The state of the door (open or closed) never matters, so an exterior door left open does not leak the fill into the world, and a closed interior door does not split the house.
1. **Open sky:** in a dimension with skylight, if the far cell is rain-exposed (nothing that blocks movement or liquid above it; glass and leaves count as cover) the door leads outside.
2. **Rays:** rays go from the far cell through passable cells, `home_door_ray_range` (16) blocks. Rays pointing back at the door, and into the floor unless the portal is a hatch going down, are skipped (they are always blocked), so 11 of the 26 directions are tested for a door in a wall. A ray escapes when it covers the full range or reaches open sky. If at least `home_door_exterior_fraction` (0.70) escape, the door leads outside.
3. **Sub-fill:** everything else (the clear-interior share of `home_door_interior_fraction` 0.30 and below, and the ambiguous middle) is confirmed by a speculative flood from the far cell with a budget of `home_door_probe_cells` (3000), counted inside `home_max_cells`. If it closes within the budget its cells and walls join the home along with the door cell; if it runs out, hits the cell cap, reaches an unloaded block or joins known outside space, the door is a wall and nothing it found is kept. Nested doors inside a sub-fill use the same test and share what is left of the budget. A rebuild judges at most `home_max_doors` (24) doors; later ones count as outside. A two-high door is one verdict. A door entered along its panel or whose far side is solid is just a wall from that side.
A sub-fill that fails (too big, or joins outside space) marks its cells as outside space, except pockets that closed on their own inside it: an attic behind a hatch reached first from a big hall is still judged on its own when the bed room reaches its hatch. Known limits: a doorless archway or open wall to the outdoors still leaks (box fallback); a hall larger than the budget behind a door reads as outside; a tunnel that closes within the budget is interior. `/aqhome info` prints how the doors were judged.

**Cache.** Only the bed anchor is saved (`HomeSavedData`, one global `aqtweaks_homes` file: owner UUID, last-known name, dimension, bed, hearthkeeper flag). The region is rebuilt the first time a player comes within `home_trigger_range` (24) of the bed after a restart. The cozy furnishing list of a region version is cached on the area and shared by everyone resting in it; each player's pets are added per scan.

**Occupancy.** A player is in a home when their feet block or the block above is a region cell (box: inside the bounds). Cost is a bounds test and a binary search. When the player enters, leaves or the home version changes, the 40-tick state pass rescans at once instead of waiting for the 30s scan.

**Scoring inside a home.** Every furnishing in the region and its boundary counts at its full value, up to the unchanged category limits and decay. Entry furniture anywhere in the home satisfies the entry gate. Thresholds are unchanged. The score is the cached home **plus the live scan**: the 25×5×25 scan (with shell rays) still runs around the player on its 30 s cadence, and every block it finds that the home does not already hold (interior cell, boundary block, or inside a box, compared by block position) is added, so garden, farm, pond and decoration just outside the walls still count. Category limits and decay apply to the merged list. Outside every home the live scan runs alone, exactly as before.

**Stairs as structure.** A block that is not listed under `categories.structure` counts as a structure piece at `unlisted_structure_weight` (0.25) unless it is natural (ores, stone and the like). Any `BlockStairs` instance (vanilla and modded) not listed explicitly counts at `structure_stairs_weight` (default 1.0; 0 turns the rule off and stairs fall back to the unlisted weight). It uses the same role (roof, wall, floor, window) and `role_family` decay as other structure blocks and the same structure limit (8), in homes and in the live scan.

**Invalidation.** `BlockEvent.PlaceEvent`, `BreakEvent` and `ExplosionEvent.Detonate` mark a home dirty when the position is inside its bounds widened by one (box: exact bounds). A dirty home rebuilds on the next touch once `home_rebuild_quiet_ticks` (100, 5 s) have passed with no block change inside it, so a build in progress does not rescan on every placement; it rebuilds anyway after `home_rebuild_max_defer_ticks` (1200) of constant edits, and never more often than every `home_rebuild_cooldown_ticks` (100). While someone is near, a home also rebuilds every `home_recheck_minutes` (10), which catches pistons and other mods. During a rebuild the old region keeps answering. A rebuild that finds the bed gone drops the home.

**Claimed bed or home.** Sleeping in a bed or setting spawn there only claims it. When the build has been filled the area is judged (`HomeQualifier`): it is a home if it is **sheltered** (the fill closed, not a box) or holds at least `home_min_pieces` (3) comfort pieces, the bed not counted (`home_qualify_mode` `either`; `both` needs both). Pieces are blocks the comfort list gives a category other than `structure` (`ComfortSystemHandler.countHomeFurnishings`), counted over the region and its boundary, or the whole box. A claimed bed is invisible to Comfort home scoring, the dawn trader scheduler, Chunk Steward hotspots, titles and `structure:home`; it is judged again on every rebuild, so a home that stops qualifying drops back to claimed on the next rebuild. Saves from before this check load as homes and are judged at their first rebuild. The owner gets one action-bar line per bed when it is not a home yet (`aqtweaks.home.notyet*`). A fill that ends as a box also tells the owner where it is open: `HomeFiller` remembers the first sky-exposed cell it reaches, so the reason reads "open to the sky near x y z" (approximate), or "too large or too open to close" in caves and oversized halls; the line is sent once per change (`home_leak_message`) and `/aqhome info` shows it.

**Shared homes.** A second player whose bed is inside a ready filled region joins that area and shares its region and cache. A second bed inside a region that finishes later is merged in. Box homes are never joined.

**Structure record.** `HomeRegistry.structureAt(world, pos)` returns a structure-shaped record: id, type `home`, display name from `home_name_format` (`%s's Home`), owner UUID, owner last-known name (refreshed at login and on sleep), dimension, bounds, `hearthkeeper`, `box`. It is the one lookup for a later title display and for spawn rules. The Hearthkeeper perk keeps the record's `hearthkeeper` flag current through `HomeRegistry.setHearthkeeper(uuid, bool)`, see [Hearthkeeper hooks](#hearthkeeper-hooks-homesteader-class-perk).

**`structure:home` for other mods.** Two mixins answer the name `Home` (case-insensitive) from the registry:
- `MixinChunkProviderServerHome` (early json) on `ChunkProviderServer.isInsideStructure(world, name, pos)`. Vanilla's structure test, used by Music Triggers' structure trigger.
- `MixinStructureCacheHome` (`mixins.aqtweaks.incontrol.json`) on `mcjty.tools.cache.StructureCache.isInStructure`. In Control's `structure` rule does **not** use vanilla's test: it reads the world's saved `MapGenStructureData` per structure name. Verified in `mcjtytools-1.12-0.0.21` (`libs/`); the DEVBOX `mods` folder has no mcjtytools jar by filename (it may be nested in the In Control jar, which has no `mcjty/tools` classes either), so confirm in game that an In Control `structure: home` rule matches.

**Settings** (`aqtweaks_comfort_settings.json`, all optional): `home_enabled` true, `home_register_chunksteward_hotspots` true (report every home to Chunk Steward as a stage 2 hotspot; see below), `home_max_cells` 12000, `home_fill_cells_per_tick` 400, `home_recheck_minutes` 10, `home_rebuild_cooldown_ticks` 100, `home_fallback_radius` 12, `home_fallback_down` 6, `home_fallback_up` 8, `home_trigger_range` 24, `home_name_format` `%s's Home`, `home_door_ray_range` 16, `home_door_exterior_fraction` 0.70, `home_door_interior_fraction` 0.30, `home_door_probe_cells` 3000, `home_max_doors` 24, `home_rebuild_quiet_ticks` 100, `home_rebuild_max_defer_ticks` 1200, `home_leak_message` true, `home_qualify_mode` `either`, `home_min_pieces` 3; and, top level for stairs, `structure_stairs_weight` 1.0.

**`/aqhome`** (OP 2): `info` (the home you stand in, else your own: whether it is a home or a claimed bed, sheltered yes or no, comfort pieces counted, owners, mode enclosed or box and why, cells, boundary count, bounds, version, age, dirty, how the doors were judged), `rescan` (rebuild now, ignores the cooldown), `list` (claimed beds are marked), `portals` (one line per door, gate or trapdoor verdict with the reason, capped at 32, from the last build; also the new "far side solid" counter for a portal whose far cell has a collision box). `/aqcomfort` still prints the score.

### Hearthkeeper hooks (Homesteader class perk)

The starter-class perk Hearthkeeper (`aqtweaks:hearthkeeper`, Building; see [reskillable.md](reskillable.md)) adds to the Comfort score and to Rested. Server side, `comfort/HearthkeeperHooks.java` (pure numbers in `HearthkeeperMath`):

- **Open Hearth, in `finishEval`:** `bonusTotal` gets `HearthkeeperHooks.scoreBonus(player, cozy.score)`. A player who is not a Homesteader gets `Open Hearth Visitor Bonus` (8) when any other player holding the perk is within `Open Hearth Range` (16 blocks, same dimension; spectators and the dead do not count). A Homesteader gets a diminishing bonus for the other players near them: 6, 4, 3, 2, then 1 each, capped at 15. A Homesteader does not also get the visitor bonus. It only adds score; the entry rules (furniture, rest pose, combat cooldown) are untouched.
- **Home box, same call:** inside a home area (the cached region from [Player homes](#player-homes)) whose `HomeRecord.hearthkeeper` flag is set, anyone resting gets `Home Box Score Bonus` (15%) of their cozy score added. It works while the owner is offline because the flag is stored with the record.
- **Carry the Warmth, in `applyComfortBenefits`:** the Rested duration refreshed while resting in such a home is `Carry the Warmth Extra` (0.5) longer. While resting the duration is held at that value and it counts down once the player stops, so the extra time shows as a longer lingering Rested (chosen over scaling the countdown: no per-tick work).
- **Flag at establish:** a new home record reads the flag from the owner's perk the moment it is created (`HomeRegistry.establish`), so a Homesteader who sets a new bed has the home box straight away.
- **Flag upkeep:** the comfort state pass (every 40 ticks) calls `HearthkeeperHooks.syncFlag`, which sets the owner's record flag from `PerkAccess` (covers login, sleeping in the bed and the perk being granted, within about two seconds).
- Numbers: `aqtweaks_reskillable.cfg`, Starter Home Perks.

## Files

- `comfort/ComfortSystemHandler.java` — 30s furnishing scan, 2s state pass, decay, shell tag, lingering Rested, Clarity, hot springs
- `comfort/ComfortFamilies.java` — family id and `/aqcomfort families`
- `comfort/ShellSampler.java` — roof / wall / window / floor tag
- `comfort/HearthkeeperHooks.java`, `HearthkeeperMath.java` — Hearthkeeper perk bonuses
- `comfort/StructureWeights.java` — pure weight of an unlisted structure block (stairs use `structure_stairs_weight`, others `unlisted_structure_weight`)
- `comfort/RestedBonuses.java` — Insight, Vigor, Fortitude
- `comfort/PotionHomestead.java`, `comfort/PotionClarity.java`
- `comfort/ComfortFeedback.java` and `PacketComfortStatus`, `PacketComfortCatalog`, `PacketComfortPlaced`
- `comfort/ComfortHud.java`, `ComfortTooltips.java`, `ComfortToast.java`, `ComfortToggleButton.java`, `ComfortClientState.java` — client only
- `comfort/CommandAqComfort.java` — `/aqcomfort`, `reload`, `families`
- `comfort/home/` — `HomeBeds` (what counts as a bed), `HomeQualifier` (pure shelter-or-furnished rule), `HomeRegion` (cell set, bounds), `HomeFiller` (sliced flood fill), `HomeRegistry`, `HomeArea`, `HomeRecord`, `HomeStructure`, `HomeSavedData`, `HomeEvents`, `HomeConfig`, `HomeNames`, `WorldProbe`, `PortalStats`, `CommandAqHome` (`/aqhome`)
- `mixin/MixinChunkProviderServerHome.java` (early json), `mixin/incontrol/MixinStructureCacheHome.java` — answer `structure:Home`
- `comfort/ComfortSettings.java`, `ComfortBlocks.java`, `ComfortConfigLoader.java`
- `assets/aqtweaks/lang/en_us.lang`
- `assets/aqtweaks/textures/gui/homestead_icon.png`, `clarity_icon.png` (placeholder copy)

## Config key reference (keys not named elsewhere in this file)

Exact `@Config.Name` strings and code defaults, so the doc and the cfg cannot drift apart. The meaning of each group is in the sections above; the note is the first sentence of the in-game comment.

| Key | Default | Section | Note |
| --- | --- | --- | --- |
| Panel Offset X | `0` | Comfort | Pixels added to the panel position after `Panel Anchor` (client cfg). |
| Panel Offset Y | `0` | Comfort | Pixels added to the panel position after `Panel Anchor` (client cfg). |
| Toggle Offset X | `0` | Comfort | Pixels added to the Comfort inventory tab position (client cfg). |
| Toggle Offset Y | `0` | Comfort | Pixels added to the Comfort inventory tab position (client cfg). |

## Do not regress

- Potion effects stay ambient, particles off (`true, false`). The placement burst is a separate world particle.
- Rested does **not** apply regen, saturation, or SD heat/cold protection. Hot-spring `cold_resist` stays on its own tick.
- A `rested.potions_*` entry counts down when rest ends. A `learning` entry is removed on granted II/III.
- Keep category caps. Blocks JSON without `crafting` gets limit 1 and `minecraft:crafting_table`; a player-defined `crafting` key is not overwritten. Combined `aqtweaks_comfort.json` is ignored.
- Comfort warp NBT is `WarpCleansingProgress`. Do not wipe it when rest ends. Adds are 2/3/6 on the 600-tick scan only, and only while Clarity would be active. Fire at ≥ 12.
- The cleanse calls compile-hard `ThaumcraftHelper`, only behind `thaumcraftLoaded()`.
- Thermals and cold resist look up potions by name so Simple Difficulty absence never classloads SD.
- Entry requires the loose rest pose **and** entry furniture. Continuing rest allows walking while that furniture stays in the scan.
- Hurt amount > 0, attack, lost furniture, and score below I end the resting state and do **not** remove Rested. Amount 0 does nothing.
- `isRiding()` is the entry sit check. The score bonus rejects living mounts, boats and minecarts.
- `AQTVigorDelta` is legacy: `reconcile` removes it once. Vigor itself is applied by `StaminaRegenPace`. Do not call `FeathersHelper.getRegenModifier` on the server.
- Shell rays run on the furnishing scan, not the 40-tick pass.
- A home never loads a chunk and never fills more than `home_fill_cells_per_tick` cells in a tick. Outside every home the old scan is unchanged; do not make the home region a roof gate or lower the category caps.
- Only the bed anchor is saved. Do not persist regions.
- Rested, Insight, Vigor and Fortitude show on the Comfort tab hover box (`ComfortTooltips.tabLines`), read from the player's Rested effect and the last comfort packet. When in a comfort area (`ComfortClientState.present`), it also shows the complete Comfort score breakdown: effective score vs tier thresholds, the Cozy + Bonus - Penalty formula, promotion timer, gating warnings (missing furniture, combat cooldowns), cozy furnishings breakdown by category (with capped score and counted/limit), active bonuses (sitting and potion bonuses), and active penalties (temperature, thirst, hunger, health, negative potions). The Hearthside line shows while resting at home with Thaumcraft loaded as `* Hearthside: At Home (Cleansing warp - <rate>)` (1 warp per 3 min for Tier I, 1 warp per 2 min for Tier II, 1 warp per min for Tier III). Do not hover-box the vanilla effect column: its row order is not under our control (other mods load `InventoryEffectRenderer` first, so a mixin there cannot apply).

## Out of scope unless asked

- Draining normal/permanent warp from the rest loop
- Turning the shell tag into a roof gate
