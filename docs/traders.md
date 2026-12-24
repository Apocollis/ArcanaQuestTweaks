# Wandering traders (Traders Backport)

Last updated: 2026-12-07 (day-based cooldown and lifetime, walk-away exit). Parent: Traders Backport (`traders`, `Traders-Backport-1.12.2-1.0.2.jar`, compile-hard in `libs/`).

## What Tweaks changes

The mod spawns a wandering trader (`traders:wandering_trader`) with two llamas (`traders:trader_llama`, a vanilla `EntityLlama` subclass that spits). Its natural spawner is off in the pack (`config/traders/spawning.cfg`: `tradersSpawn=false`), and Tweaks schedules traders instead:

- **Dawn, per home.** At the first tick of each game day (`TraderSchedule.dayChanged`, overworld clock, so Somnia time skips still count) every registered player home (`HomeRegistry.records()`) rolls once, if its owner is online (anywhere, any dimension) and the home is not cooling down. The first roll uses the mod's `spawnChance` (25), each failed roll adds its `spawnChanceIncrement` (25), and the cap is `traderMaxChance` (100), so a trader is guaranteed by the fourth roll. A success calls the mod's own `WanderingTraderSpawner.spawn(world, owner)`, resets the home's chance, starts a `traderHomeCooldownDays` (2) cooldown counted in dawns, so sleeping through nights does not stretch it and sends the owner "A wandering trader has arrived at your home." (chat, no sound; lang key `aqtweaks.trader.arrived`). State per owner (chance, last spawn day, last day) is `TraderSavedData` (`aqtweaks_traders`, overworld map storage).
- **Home-anchored spawn.** `MixinWanderingTraderSpawner` (`mixins.aqtweaks.traders.json`, queued only if `traders` is loaded) changes `spawn(world, player)` only while `TraderHomeAnchor` is active, which is only inside the scheduler's call: the base position is the home bed instead of the player, the village snap (48 blocks) is skipped, and the spawn-spot search radius is `traderHomeRadius` (32) instead of 48. The admin spawn command is untouched.
- **Day-based stay, then it walks away.** Vanilla sleep skips the time of day but not total ticks, so every timer here counts dawns (`TraderSchedule.dayIndex` of `getWorldTime`). `TraderLifetime` stamps each trader and trader llama on first load with `AQTraderExpireDay` (`TraderSchedule.expireDay`): a dawn spawn leaves `traderLifetimeDays` (1) dawns later; a spawn later in the day (admin command) gets one extra day, so it always stays at least a full day. `TraderLeaving` (every second, loaded worlds) sends an expired trader away unless `isTrading()` is true (a trade holds it): it walks to a spot `traderWalkAwayMin..Max` (30-40) blocks from the nearest home bed within 96 blocks (else from where it stands) and is removed with its llamas once it is 30 blocks away, when no player is within 16 blocks, or after `traderWalkAwayTimeoutTicks` (1200). Orphaned expired llamas are removed. A chunk that loads with an expired trader cancels the join (nobody to see it walk). With walk-away off the trader is removed at once.
- **Backstop.** `despawnDelay` in `config/traders/entities.cfg` is 72000 so the mod's own loaded-tick counter (which pauses while trading) never cuts a stay short.

## Pack config values (DEVBOX and ServerPack `config/traders/`)

| File | Key | Value | Why |
| --- | --- | --- | --- |
| `spawning.cfg` | `tradersSpawn` | `false` | The mod's own timer is off; Tweaks schedules |
| `entities.cfg` | `despawnDelay` | `72000` | Backstop only; Tweaks decides when a trader leaves |

## Config (`aqtweaks_traders.cfg`)

| Name | Default | Meaning |
| --- | --- | --- |
| Enable Dawn Spawn | true | Run the per-home dawn scheduler |
| Enable Home Spawn | true | Anchor scheduler spawns on the home bed |
| Trader Home Radius | 32 | Spawn-spot search radius around the bed |
| Trader Max Chance | 100 | Cap of a home's spawn chance (percent) |
| Trader Home Cooldown Days | 2 | Dawns after a spawn before the home rolls again |
| Enable Trader Notice | true | Chat line to the owner |
| Enable Trader Lifetime | true | Expiry stamp, leaving and chunk-load cleanup |
| Trader Lifetime Days | 1 | Full days a trader stays, then it leaves at the next dawn |
| Enable Trader Walk Away | true | Walk off instead of vanishing |
| Trader Walk Away Min | 30 | Blocks from the origin at which a leaving trader is removed |
| Trader Walk Away Max | 40 | Far end of the destination range (Min..Max blocks) |
| Trader Walk Away Timeout Ticks | 1200 | Removal if it has not gotten far enough |
| Trader Entity Ids | trader and llama | Entities that get the stamp |

## Files

- `traders/TraderScheduler.java`, `TraderSchedule.java` (pure), `TraderSavedData.java`, `TraderHomeAnchor.java`, `TraderLifetime.java`, `TraderLeaving.java`; `comfort/home/HomeRegistry.records()`. Only qualified homes (sheltered or furnished, see comfort.md "Claimed bed or home") get a dawn roll; a bare claimed bed does not.
- Home Watch reuses the home registry and the day math of `TraderSchedule` (`HomeWatchRules`), but rolls at midnight, not dawn: [cultist-battlemage.md](cultist-battlemage.md) (Cultist Hunt, Home Watch).
- `mixin/traders/MixinWanderingTraderSpawner.java`; `mixins.aqtweaks.traders.json`; `AQTweaksLateMixinLoader` queue gate.
- Tests: `TraderScheduleTest`.

## Do not regress

- Keep `tradersSpawn=false`; with it on the mod would also spawn traders at the player's position.
- A home's chance and cooldown advance only at dawn rolls with the owner online; an offline owner's day is skipped without raising the chance (the cooldown runs in days).
- Anchoring is active only inside `TraderScheduler`'s spawn call, so the spawn command keeps working anywhere.
- A trade in progress holds the despawn (`isTrading()`); the chunk-load cancel is the only path that ignores it.
- Keep timers in days, never total ticks: sleeping skips the time of day only.
