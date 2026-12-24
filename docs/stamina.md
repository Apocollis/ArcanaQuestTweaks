# Stamina module

Last updated: 2026-12-24.

Config: `config/arcanaquesttweaks/aqtweaks_stamina.cfg`. Compile against **Elenai Dodge 2 Extended** (`ElenaiDodge2Extended-1.12.2-1.1.3.jar`). Forge modid is still `elenaidodge2`.

This is the tweak layer over Elenai’s feather pool. Elenai owns the regen timer, dodge, weight lists, absorption, and HUD. Tweaks **spends and gates** feathers for mobility, combat, and tools. Costs in cfg are **half-feathers** (Elenai’s unit). `20` ticks = 1 second.

Creative and spectator players are skipped everywhere. Spectator is not billed; creative `hasEnoughStamina` is always true.

## Regen pace

Elenai counts regeneration on the **client**: a timer resets to `Regeneration Rate + regenModifier` (30 + modifier by default, ticks per half-feather), then the client adds a feather and tells the server. `StaminaRegenPace` sets the server-side modifier so the interval follows what the player is doing. Costs are unchanged. Elenai's own `Regeneration Rate` stays 30 (its config says to change it only at full feathers).

| State | Interval | When |
| --- | --- | --- |
| Resting | 10 | Standing still or sneaking for `Rest Settle Ticks` (15) after the Active cooldown, with no item use in the last 20 ticks and no raised shield |
| Moving | 20 | Anything in between: walking, jumping, right-click item use, eating and drinking, a raised shield |
| Active | 30 | Sprint, climb (ladder, vine, rope, ledge), glide, swim, grapple, bow or throw hold, mining hold, melee swing |

- **Order:** Active, then Moving, then Resting. After the last Active action the player stays Active for `Active Linger Ticks` (15); the settle time for Resting counts from the end of that. A melee swing keeps Active for `Combo Base Grace Ticks` (20, the DSS level-0 grace; rank is not included) plus the weapon's attack period (`DssWeaponBalance.attackPeriodTicks`). Taking damage never counts.
- **Rested (Comfort):** the Vigor interval (25 / 20 / 15) caps every state: `min(state interval, Vigor)`. Rested no longer applies its own modifier; `RestedBonuses` only undoes a delta an older build wrote (`AQTVigorDelta`).
- **Replenishment (Elenai potion):** `MixinReplenishmentPotion` cancels the potion's own modifier. While active, only the Active state is capped at `Replenishment Active Interval` (15) minus `Replenishment Step Per Level` (5) per amplifier, floor `Replenishment Minimum Interval` (5): amplifier 0 / I / II = 15 / 10 / 5, higher stays at 5.
- **Marathon Runner:** sprinting and jumping are Moving, not Active (never worse than Active would be with Replenishment); plain walking on the ground refills at the Resting rate. Sprint stays 1 per second, so net sprint stamina is 0. Sprint and jump costs are not reduced.
- **Cardio Master:** Active uses the Moving interval (`min(Active, Moving)`). Needs Marathon Runner.
- **Somnia fatigue** (Sleepiness, Exhaustion, Fading: `somnia:sleepy`, `somnia:exhausted`, `somnia:fading`) multiplies the final interval of every pace after Vigor, Replenishment, Cardio Master and Marathon Runner have been applied (worst active tier wins; never faster than the base; rounded up). Defaults x1.5 / x3 / x8, so Fading Resting 10 becomes 80 and Active 30 becomes 240. Net sprint stamina with Marathon Runner is therefore negative at any tier. Rested Vigor and Replenishment still help because they lower the interval before it is multiplied. No Somnia import: the effects are read by registry id. Only active with `Enable State Regen`.
- A one-time action-bar line tells the player when each tier starts, and says regen is slower only when this rule applies ([somnia.md](somnia.md), item 7).
- **Moonfrost** keeps its own additive slowdown (and stacks with the Somnia multiplier; no floor). Hypothermia and hyperthermia do not touch regen (they cap max stamina).
- **Thirst-on-regen** is unchanged per feather; a full refill costs the same thirst in less time.
- A faster state applies at once (the clamp mixin); a slower one applies from the next feather.
- Config: `aqtweaks_stamina.cfg` category `Regen Pace` (`Enable State Regen`, `Enable Somnia Fatigue Regen Slowdown` true, `Somnia Sleepiness Interval Multiplier` 1.5, `Somnia Exhaustion Interval Multiplier` 3.0, `Somnia Fading Interval Multiplier` 8.0, `Resting Interval` 10, `Moving Interval` 20, `Active Interval` 30, `Active Linger Ticks` 15, `Rest Settle Ticks` 15, `Rest Speed Threshold` 0.003, `Item Use Linger Ticks` 20, `Combo Base Grace Ticks` 20, `Mining Counts As Active`, `Grapple Counts As Active`, `Melee Swing Counts As Active`, `Shield Hold Counts As` `MOVING` / `ACTIVE` / `RESTING_ALLOWED`, and the three Replenishment values).
- Tests: `StaminaRegenMathTest`.

## Locked intent

Spend Elenai feathers for jump, sprint, melee, bow, throwing, climb, ledge mantle, shield, mine, glider, grapple, and DSS skills. Gate those actions when the pool cannot pay. Do **not** replace Elenai regen, dodge, or the feather icon sheet. Do **not** post `SpendFeatherEvent`. The layered HUD keeps Extended’s one row; Tweaks only replaces the red and brown tints (see HUD).

Optional parents: Grapple motor Ember, Open Glider undeploy, Reskillable stamina perks (`Melee`, `Ranged`, `Shield`, `Adrenaline`, `Climber`, `Marathon Runner`, `Cardio Master`, `Evasion`, `Power Attack`, `Armor Mastery`, `Mining Efficiency`, `Gathering Efficiency`, `Forager`, `Heartwood`, `Lumberjack`), starter class perks (`Hold the Line`, `Steady Draw`, `Fleetfoot`, `Vein Rhythm`), Spice of Life: Carrot Edition (`mixins.aqtweaks.solcarrot.json`), and Simple Difficulty thirst on feather regen and hypothermia / hyperthermia feather drain.

## Hard constraints

- Stay on version **1.12** unless asked to bump.
- Hard `@Mod` dependency: `required-after:elenaidodge2`. Soft: `after:grapplemod;after:embers`.
- Grapple mixin `mixins.aqtweaks.grapple.json`, DSS mixin `mixins.aqtweaks.dss.json`, and feather-color mixin `mixins.aqtweaks.elenaidodge.json` are late, **`required: false`**. Toughness Bar HUD is the [client module](client.md).
- Packets 0–2 register on **SERVER** in `CommonProxy.preInit`. Each handler is an inner class on its own packet type — `PacketSyncClimbingInput.Handler` (0), `PacketLedgeClimb.Handler` (1), `PacketSyncGrappleInput.Handler` (2) — all `Side.SERVER`. `StaminaModuleClient` only **sends**; there is no client-side handler.
- Spend only via `StaminaFeathers.decreaseFeathers` (`FeathersHelper.decreaseFeathers` plus `CUpdateAbsorptionMessage`). Never post `SpendFeatherEvent` ourselves. The hazard drains (Aether squall, Atum storm, Aurorian Moonfrost) use it too; only the max-lowering steps (`StaminaMaxSync`, the Simple Difficulty zero cap) call the helper directly and send their own sync.
- Compile jar is Extended **1.1.3**, not 1.1.0 (HUD internals differ).

## How the parent mods work

### Elenai Dodge 2 Extended

Feather pool (`getFeatherLevel`), absorption capability, regen, dodge trait, `DodgeGui`, armor weight list `ModConfig.common.weights.weights` (`item=value` per slot), Lightweight enchantment, `half` feather rounding. Join handlers apply weight from that list — Tweaks briefly empties the array so those handlers do not stamp weight before Tweaks’ Armor Mastery path.

`SpendFeatherEvent` exists in Extended. Tweaks must **not** post it; spend only through `StaminaFeathers.decreaseFeathers`. That wrapper calls `FeathersHelper.decreaseFeathers` then sends `CUpdateAbsorptionMessage` so gold feathers (`elenaidodge2:feathers`) update on the HUD. The helper only syncs the regular bar.

### Grappling Hook Mod v13 (`grapplemod`)

Physics are **client** (`grappleController.updatePlayerPos`). `onInputUpdate` copies `moveForward` to `playerforward` then **zeros** vanilla forward — never classify climb from vanilla input. `PlayerMovementMessage` syncs pos/motion, not `onGround`. Server hooked set is `grapplemod.attached`.

Default binds: Shift+W climb, Shift+S descend, unbound dedicated climbup/down, motor on until Shift for Motor Hook. Unbound keys (keycode **0**) are ignored.

### Embers

Portable Ember via `EmberInventoryUtil.getEmberTotal` / `removeEmber` (jar in hand → bulb bauble → cartridge / `IInventoryEmberCell`). Tweaks binds those methods by reflection (`EmberMotorHelper`). If Embers is loaded but the util class is missing, motor stays disabled while `motorRequiresEmber` is true.

### Dynamic Sword Skills

`SkillActive.trigger(World, EntityPlayer, boolean)` returns whether the skill started. Stock skills also call `addExhaustion`. Tweaks gates HEAD, spends RETURN if true, optionally no-ops exhaustion.

DSS swing speed, combo window, combo bonus and armor bypass (plan `20261122-0327`, config `aqtweaks_dss.cfg`, `DssWeaponConfig`): DSS's own limiter is a flat tick count (`dss.config.server.general.baseSwingSpeed`, 0 in this pack), so lock-on swings had no weapon speed. `MixinDSSClientEvents` (client) cancels `DSSClientEvents.performComboAttack` at HEAD until `getCooledAttackStrength(0)` reaches `Attack Ready Threshold` (0.9). Skills, lock-on and special attacks are unaffected, and `DSSPlayerInfo.canAttack` is left alone because `SwordBeam.canUse` reads it. `MixinCombo` (`Combo.add` RETURN) sets `comboTimer = timeLimit + attack period ticks` (`20 / attack speed`, DSS's own grace is `20 + 2 x level`), so slow weapons keep combos; the client copy built from `UpdateComboPacket` still ticks the old timer, so the HUD may end a combo early (display only). `MixinDSSCombatEvents` redirects the single `LivingHurtEvent.setAmount` in `DSSCombatEvents.onHurt` (DSS adds +1 damage per combo hit already landed, before armor) and scales that bonus by `DssWeaponBalance.comboBonusMultiplier`: weapon category from `StaminaModule.getWeaponType` of the main hand, defaults light 1.0, medium 1.6, heavy 3.0, unclassified 1.0 (tuned so perked light, medium and heavy tie at about 17.5 damage per second on iron Spartan weapons; see the plan). `HeavyArmorBypass` (common handler, registered after `StaminaModule`): for direct player melee hits `LivingHurtEvent` at LOWEST measures the armor-only loss (`CombatRules.getDamageAfterAbsorb`, target armor and toughness) and `LivingDamageEvent` at LOWEST adds back the share by category (heavy 0.25, medium 0.10, light 0). Config: `Enforce Weapon Attack Speed`, `Attack Ready Threshold`, `Scale Combo Window By Attack Speed`, `Scale Combo Bonus By Weapon Category`, `Combo Bonus Multiplier Light/Medium/Heavy/Unclassified`, `Enable Armor Bypass`, `Armor Bypass Light/Medium/Heavy`.

`aqtweaks_dss.cfg` settings:

| Setting | Default | Notes |
| --- | --- | --- |
| Enforce Weapon Attack Speed | true | Lock-on swings wait for the weapon cooldown |
| Attack Ready Threshold | 0.9 | 0.5 to 1.0 |
| Scale Combo Window By Attack Speed | true | Adds the weapon attack period to the combo timer |
| Scale Combo Bonus By Weapon Category | true | |
| Combo Bonus Multiplier Light | 1.0 | |
| Combo Bonus Multiplier Medium | 1.6 | |
| Combo Bonus Multiplier Heavy | 3.0 | |
| Combo Bonus Multiplier Unclassified | 1.0 | Items the stamina module does not class as weapons |
| Enable Armor Bypass | true | |
| Armor Bypass Light | 0.0 | Share of armor reduction ignored |
| Armor Bypass Medium | 0.10 | |
| Armor Bypass Heavy | 0.25 | |

**Slip Strike (DSS Dodge as an Elenai dodge upgrade, plan `20261222-1500`; reshaped 2026-12-22: a dodge opens a 20-tick strike window, the first melee hit decides it: on the DSS locked-on target it gets bonus damage plus a crit chance bonus (`CritHandler.slipStrikeCritBonus`, read before the hit), anything else ends the window; the strike opens a 40-tick slip-out window whose next dodge is repriced by a `SpendFeatherEvent` listener, a multiplier falling from `Slip Out Cost Multiplier` at level 1 to free at the max level, and that dodge opens no strike window. `SlipStrike`, `SlipStrikeMath`).** DSS Dodge's own double tap on the movement keys fired together with Elenai's dodge, and Elenai's dodge already has invincibility frames. `MixinDodge` (client, `mixins.aqtweaks.dss.json`) makes `Dodge.isKeyListener` and `keyPressed` return false, so the skill never activates by keys (`Dodge Uses Movement Keys` restores that). `stamina/SlipStrike` (registered in `CommonProxy.init` when DSS is loaded) listens to Elenai's `DodgeEvent.ServerDodgeEvent` at LOWEST: for a player who has learned Dodge (level 1 or more) it opens a counter window of `Slip Strike Window Ticks` (20). The next direct player melee `LivingHurtEvent` (HIGH, `"player"` damage type, the true source is the attacker) inside the window multiplies the damage by `1 + Slip Strike Bonus + Slip Strike Bonus Per Level x (level - 1)` (default +25% at level 1, +10% per extra level) and closes the window; one hit per dodge. With `Slip Strike Keeps Combo` the dodge restarts a running DSS combo timer through `ComboRefresh`, implemented on `Combo` by `MixinCombo` (same value as `MixinCombo.add`). The window map is per player UUID, server thread only, cleared on logout. Maths in `SlipStrikeMath` (unit tested). The skill name and description are replaced by `assets/dynamicswordskills/lang/en_us.lang` in the Tweaks jar (Tweaks loads after DSS). The `dynamicswordskills:dodge` stamina cost line is no longer used.

| Setting (`aqtweaks_dss.cfg`) | Default | Notes |
| --- | --- | --- |
| Slip Strike Enabled | true | |
| Slip Strike Window Ticks | 20 | 1 second; the first melee hit decides it (locked-on target only) |
| Slip Strike Bonus | 0.25 | Level 1 damage bonus |
| Slip Strike Bonus Per Level | 0.10 | Each level above 1 |
| Slip Strike Crit Bonus | 0.30 | Extra crit chance at level 1, added to the weapon's chance before the cap |
| Slip Strike Crit Bonus Per Level | 0.05 | Each level above 1 |
| Slip Out Window Ticks | 40 | After the strike, the next dodge is cheaper |
| Slip Out Cost Multiplier | 0.5 | Share of the dodge cost at level 1; even steps to 0 at the max level |
| Slip Strike Keeps Combo | true | |
| Dodge Uses Movement Keys | false | Restart after change; true restores the stock overlapping behaviour |

Skills GUI key (`keys[KEY_SKILLS_GUI]`, default P) is handled in `DSSKeyHandler.onKeyPressed` via `Keyboard.getEventKey()`, not `KeyBinding.isPressed()`. Key code 0 is unbound. LWJGL character events also use key 0, so an unbound bind matches space. `MixinDSSKeyHandler` cancels `onKeyPressed` for key 0. A non-zero skills key sets a flag and DSS sends `OpenGuiPacket(0)`. Tweaks polls `isPressed()` on the client tick and sends the same packet only when that flag is clear (MineMenu sets `pressTime` without a matching event key). Do not call `Keyboard.isKeyDown`. Client command `/dssgui` sends the same packet.

### Open Glider

Deployed / gliding flags. Tweaks `OpenGliderHelper.isGliding` = deployed and not ground/water/lava. Empty feathers → `OpenGliderHelper.undeploy`, which clears the server capability **and** sends Open Glider's `PacketClientGliding(false)` to the player: gliding movement runs on the client from its own flag, so the capability setters alone left the player gliding while billing stopped and feathers regenerated.

### Reskillable / Simple Difficulty

Perk lookup is `ReskillableUnlockHelper.hasUnlockable` (compile-hard Reskillable API, delegated from `PerkAccess.has`). Thirst is `addThirstExhaustion` on SD’s thirst cap. Both no-op if the mod is absent. Linear Attack/Defense/… bonuses are **not** this cfg; see [reskillable.md](reskillable.md) (`aqtweaks_reskillable.cfg`).

## Design plan (spend and gate)

1. Client may predict motion (ledge, climb slide, grapple motor GET).
2. Server is authority for feathers. Packets carry climb jump, ledge request, grapple mode/motor/grounded.
3. `hasEnoughStamina` → `decreaseFeathers` or cancel/slide/detach/undeploy/reset hand.
4. Failures that still allow the vanilla action (mining break, melee hit) drain remaining usable feathers and/or apply a one-shot damage penalty.

## Feather accounting

`StaminaFeathers.hasEnoughStamina(player, cost)` (same model as Elenai spend):

1. Creative always passes.
2. Absorption feathers cover as much of `cost` as they can.
3. Remainder must fit in **usable regular feathers** = `getFeatherLevel − weight` (client uses `ClientStorage.dodges`).
4. Resulting regular pool must stay ≥ 0 **and** ≥ weight.

`StaminaFeathers.getWeight`:

1. If Elenai **Weight** potion is active, return Elenai’s cap (`ClientStorage.weight` / `FeathersHelper.getWeight`, typically 200). Do not recompute from armor or apply Mastery.
2. Sum Elenai weight list for equipped armor (one match per slot).
3. Subtract Lightweight enchantment levels.
4. Subtract Endurance: `(amplifier + 1) × 4` (I = 4, II = 8) when `ENDURANCE_EFFECT` is active.
5. If Elenai `half` is false, round down to even (`floor(w/2)*2`).
6. Armor Mastery: if Reskillable flag on and perk unlocked, subtract `round(armorPieces × armorMasteryReductionPerPiece)` (default 1 per piece), floor 0.

Mastery stacks **after** Endurance. Client `SWeightMessage` uses this combined value; skip that overwrite while Weight potion is active so crushing weight stays 200.

This jar **registers** `aqtweaks:armor_mastery` and `aqtweaks:mining_efficiency` with the other stamina-tree traits in [reskillable.md](reskillable.md). Delete pack `scripts/crafttweaker/stamina_perks.zs` so CompatSkills does not register the same ids twice.

On join (`EntityJoinWorldEvent`): **HIGHEST** backup + clear Elenai’s weight array for `EntityPlayerMP`; **LOWEST** restore. That window is so Elenai’s join handler does not apply weight first. Client tick restores `ClientStorage.weightValues` if emptied and clears `ArmorTickEventListener.previousArmor` so weight re-evaluates. Armor Mastery also sends Elenai `SWeightMessage` when `ClientStorage.weight` disagrees (`ClientTickEvent` END LOWEST).

Armor tooltips: `MixinTooltipEventListener` replaces `TooltipEventListener.getWeight`. Stock appends `ClientStorage.weightValues` onto a static `ArrayList` and `clear`s it during the walk, so a nested tooltip throws `ConcurrentModificationException` (Baubles `GuiPlayerExpanded` hover). The mixin splits that string locally. A matching `item=weight` returns `floor(weight)`. Otherwise `(damageReduceAmount / 2) * 1.8` with integer division, then floor. `weightValues == null` still returns 1. Construct's Armory is not called (this pack has no `conarm`). Join blank/restore of the config array is unchanged. Icons stay on.

Respawn: `PlayerRespawnEvent` → `FeathersHelper.increaseFeathers(player, getMaxFeatherLevel(player))` (caps at max, `CUpdateDodgeMessage` only). Do **not** call `fillFeathers` (that also runs `updateClientConfig` and can overflow `CUpdateConfigMessage` on this pack’s weight list). Do not set the pool by hand.

### Maximum feathers sync (`StaminaMaxSync`)

Elenai stores no maximum: `Utils.getMaxDodges(player)` posts a `MaxFeathersEvent` every call and returns the result. Contributors are recomputed from live state: SolCarrot milestones (`StaminaModule.onMaxFeathers`, `min(milestones * 2, 20)`), Rested Fortitude (`RestedBonuses.onMaxFeathers`) and the Simple Difficulty temperature penalty (`SimpleDifficultyModule.onMaxFeathers`, subtracts, floor 1). Nothing stores the maximum in NBT.

`StaminaMaxSync.sync(EntityPlayerMP)` is the one mid-game way to push a changed maximum: `getMaxDodges`, lower current feathers with `FeathersHelper.decreaseFeathers` if above it (a spend: paid from absorption first, can be cancelled by a `SpendFeatherEvent` listener, does nothing in creative or spectator), then message 4 `PacketTemperatureMax`. It never raises current feathers. Do **not** call `FeathersHelper.syncMaxFeathers` mid-game: it ends with `Utils.updateClientConfig`, the full `CUpdateConfigMessage` with the armor weight list (blank at join because of the join window above, full mid-game), which overflows on this pack and disconnects the player with "A fatal error has occurred, this connection is terminated". Callers: Rested tier change (`RestedBonuses.reconcile`, Fortitude), the temperature module (non-lethal paths; the `penalty >= getBaseDodges()` branches keep their own `PacketTemperatureMax(0)`), and the SolCarrot milestone listener.

`network/ChannelErrorLogger` (installed from `FMLLoadCompleteEvent` on every registered channel, both sides) logs any exception raised while decoding or handling a mod packet, with the channel name, and passes it on unchanged. Forge reports such a failure as the "fatal error" disconnect and the pack never wrote the matching line. Search the log for `Exception on network channel`. `RestedBonuses.reconcile` also writes `[AQ-STAMINA]` lines for a Vigor delta change or a Fortitude tier change (tier, max, feathers after the clamp, world time); remove them once the cause of the disconnect is confirmed fixed.

### SOL Carrot (milestones & Food Book)

- **Milestone sockets (`SolCarrotHelper`, `StaminaModule`):** `MaxFeathersEvent` adds `+min(milestones * 2, 20)` half-feathers capped at room. `SolCarrotHelper.feathersGained` / `maxFeathers` (`MAX_FEATHERS = 10`) expose the same cap as whole feathers (`x/10`). Because Elenai only evaluates `MaxFeathersEvent` on demand, `StaminaModule.onFoodFinished` (`LivingEntityUseItemEvent.Finish`, `EventPriority.LOW`, after AppleCore `FoodEvent.FoodEaten` inside `ItemFood.onItemUseFinish`) compares `SolCarrotHelper.milestonesAchieved(player)` against entity data `AQTSolCarrotMilestones` and calls `StaminaMaxSync.sync(player)` whenever it changed. When a new milestone is earned (`now > old`) and `AQTSolCarrotMilestones` already exists, `onFoodFinished` immediately fills the unlocked socket (`FeathersHelper.increaseFeathers(player, min(now * 2, 20) - min(old * 2, 20))`) so the newly unlocked feather starts full instead of empty.
- **Stage sockets (`gamestages/StageFeatherBonuses`):** a second `MaxFeathersEvent` contributor adds the `Stage Feather Bonuses` (half-feathers per spine stage held, +10 feathers across the six stages) on top of the SolCarrot sockets. It reads `AqGameStages.hasStage` (client copy on the client) and respects the same room cap. A stage added or removed calls `StaminaMaxSync.sync`, and a gain fills the new sockets. See [gamestages.md](gamestages.md).
- **Fallback & login seeding:** On login and respawn, `StaminaModule` seeds `AQTSolCarrotMilestones` if readable (syncing only if a previously stored count changed). If SolCarrot's capability is temporarily unreadable, `SolCarrotHelper.milestonesAchieved` returns `SolCarrotHelper.UNREADABLE` (`-1`, logged once) rather than `0`, so `onMaxFeathers` retains `AQTSolCarrotMilestones` instead of stripping earned sockets (while a genuine `0` reduces max feathers).
- **Food Book cleanliness (`mixins.aqtweaks.solcarrot.json`, late client mixin gated on `solcarrot`):**
  - `MixinGuiFoodBook`: strips `ConfigInfoPage` at RETURN of `initPages` so foods are not partitioned by nutrition level and the book flows directly from stats into the food lists.
  - `MixinFoodItemStacks`: filters JEI-blacklisted items from `FoodItemStacks.getAllFoods()` at RETURN via `mezz.jei.Internal.getHelpers().getIngredientBlacklist()`, hiding disabled pack items from the Food Book.
  - `MixinStatListPage` + `AccessorPage`: at RETURN of `StatListPage.<init>`, reads `Page.mainStack` via `AccessorPage`, replaces SolCarrot's red heart (`GuiFoodBook.heartImage`) and `0/0` count (when `heartsPerMilestone` is 0) with Elenai's `9x9` blue full feather (`HudTextures.getIcons()`, UV `(34, 0, 9, 9)`) and `SolCarrotHelper.feathersGained` / `maxFeathers` (`x/10`), then calls `mainStack.updateFrames()` to keep the row centered.
  - Pack `config/solcarrot.cfg`: `I:"Minimum Food Value"=0` lets 0-hunger drinks and teas count toward food diversity milestones.

## Files

| Piece | Role |
| --- | --- |
| `ArcanaQuestTweaksConfig.StaminaModuleConfig` | All knobs → `aqtweaks_stamina.cfg`. `DssSkillCosts.invalidate()` on any `aqtweaks` cfg change |
| `stamina/StaminaModule.java` | Server spend/gate; SolCarrot milestone sync and immediate fill; starter & Reskillable stamina perk hooks |
| `stamina/StaminaMaxSync.java` | Safe mid-game max-feathers clamp + `PacketTemperatureMax` sync (`never` calls `syncMaxFeathers`) |
| `stamina/SolCarrotHelper.java` | Guarded SolCarrot milestone and whole-feather count helper (`UNREADABLE = -1`, `MAX_FEATHERS = 10`) |
| `stamina/WorkstationBilling.java` | Server `RightClickBlock` (HIGH, via `StaminaModule`): hand crank and Tinker Hammer on the Dawnstone Anvil, billed with `MiningHold` sessions (one each), denied at empty stamina, marks the player Active (`StaminaRegenPace.markWorkstation`). Blocks and hammer matched by registry name, no mod import; skips creative, spectator, fake players and sneaking clicks with an item |
| `stamina/MiningHold.java`, `stamina/MiningBilling.java` | Dig-session state machine and hold billing on `LeftClickBlock` + server dig ticks |
| `stamina/StaminaPerks.java` | Perk spend reductions + Adrenaline |
| `reskillable/ForagerBlocks.java`, `reskillable/StarterClassPerks.java`, `reskillable/StarterPerkMath.java` | Plant classification (`Forager`) and starter class perks (`Hold the Line`, `Steady Draw`, `Fleetfoot`, `Vein Rhythm`) |
| `stamina/StaminaModuleClient.java` | HUD if dodge locked; climb fall + jump packet; ledge FSM; grapple `InputUpdateEvent` LOWEST |
| `stamina/ElenaiFeatherHudColors.java` | Blue / green / gold draw for Extended’s layered bar |
| `mixin/MixinPlayerInteractionManagerMining.java` | Server dig tick hook (`updateBlockRemoving`) for `MiningBilling`; `mixins.aqtweaks.early.json` |
| `mixin/elenaidodge/MixinDodgeGui.java` | Client cancel of `renderLayeredBar` and `renderBaseWeightBar`. `mixins.aqtweaks.elenaidodge.json` |
| `mixin/elenaidodge/MixinCUpdateRegenHandler.java` | Client: clamp Elenai's running regen timer when a new modifier arrives, so a faster state applies at once |
| `mixin/elenaidodge/MixinReplenishmentPotion.java` | Cancels `func_111185_a` / `func_111187_a` so the Replenishment potion no longer changes the regen modifier itself (common) |
| `stamina/StaminaRegenPace.java` | State-based refill: resolves Resting / Moving / Active every 5 ticks and applies the difference to Elenai's regen modifier (`AQTPaceDelta`) |
| `stamina/StaminaRegenMath.java` | Pure interval rules (states, Rested cap, Replenishment, Cardio Master, Marathon sprint) and the melee swing window |
| `mixin/elenaidodge/MixinTooltipEventListener.java` | Client replace of `getWeight`. Local split of `weightValues`; static list unused |
| `mixin/solcarrot/MixinGuiFoodBook.java` | Remove `ConfigInfoPage` nutrition partition from food book. `mixins.aqtweaks.solcarrot.json` |
| `mixin/solcarrot/MixinFoodItemStacks.java` | Filter JEI-blacklisted items from `getAllFoods()`. `mixins.aqtweaks.solcarrot.json` |
| `mixin/solcarrot/MixinStatListPage.java`, `mixin/solcarrot/AccessorPage.java` | Client replace of Overview heart icon and `0/0` count with Elenai blue feather and `x/10`. `mixins.aqtweaks.solcarrot.json` |
| `stamina/GrappleClientInput.java` | Climb / descend / swing / motor / grounded from Grapple keys + controller |
| `stamina/PacketSyncClimbingInput` | Channel **0** — climb jump held |
| `stamina/PacketLedgeClimb` | Channel **1** — mantle request (empty payload) |
| `stamina/PacketSyncGrappleInput` | Channel **2** — mode, motor, grounded |
| `stamina/EmberMotorHelper.java` | Compile-hard Ember total/remove (`EmberInventoryUtil`); `hasEmber` true if Ember not required or Embers absent |
| `stamina/DssSkillCosts.java` | `registry_name=N` map |
| `stamina/DssSkillsGuiClient.java` | Client tick `isPressed()` → `OpenGuiPacket(0)` when DSS did not already send; client `/dssgui`. Imports `DSSKeyHandler` and `OpenGuiPacket`. Registered from `ClientProxy` |
| `mixin/dss/MixinDSSKeyHandler.java` | Cancel `onKeyPressed` for key 0. Mark a real skills-key press. Client array of `mixins.aqtweaks.dss.json` |
| `stamina/StaminaFeathers.java` | Elenai feathers (including absorption HUD sync after spend), weight, ropes, `hasEnoughStamina` |
| `stamina/GrappleHelper.java` | Compile-hard Grappling Hook: controller, customization, `isGrappling`, `detach`. Guarded by `isModLoaded("grapplemod")` |
| `stamina/OpenGliderHelper.java` | Compile-hard Open Glider: `isGliding`, `undeploy`. Guarded by `isModLoaded("openglider")` |
| `mixin/grapple/MixinGrappleController.java` | Class-target mixin on `grappleController`; Redirect `GrappleCustomization.motor` GET in `updatePlayerPos` (direct field read, `@Shadow entity`) |
| `mixin/dss/MixinSkillActive.java` | Gate/spend/exhaustion on `trigger` |
| `mixin/dss/MixinDSSClientEvents.java` | Client: `performComboAttack` waits for the weapon's attack cooldown |
| `mixin/dss/MixinCombo.java` | `Combo.add` RETURN: combo timer = DSS grace + weapon attack period |
| `mixin/dss/MixinDSSCombatEvents.java` | Redirects `setAmount` in `onHurt`: scales DSS's flat combo bonus by weapon category |
| `stamina/DssWeaponBalance.java` | Category multipliers, bypass share, attack period ticks |
| `stamina/HeavyArmorBypass.java` | Adds back a share of armor reduction on player melee hits |

## Default costs (half-feathers)

Tune in cfg unless noted. Interval `20` = once per second.

| Action | Enable | Cost | Interval | Empty / fail |
| --- | --- | --- | --- | --- |
| Jump | `enableJumpCost` | 1 | per jump | If below `jumpThreshold` (1): `motionY = 0` |
| Sprint | `enableSprintCost` | 1 | 20 | If below `sprintThreshold` (2): `setSprinting(false)` + sprint key up |
| Melee light | `enableAttackCost` | 2 | connecting hit | Drain remaining usable; next hurt × `0.8` |
| Melee medium | | 3 | | remaining; × `0.5` |
| Melee heavy | | 4 | | remaining; × `0.3` |
| Bow draw | `enableBowCost` | 2 | on `UseItem.Start` | Cancel draw |
| Bow hold | | 1 | 20, once (`UseItem.Tick`) | Cancel / reset active hand |
| Throw hold | `enableThrowingCost` | bow hold cost | bow interval × **2** | Reset active hand |
| Throw release | | 1 | `UseItem.Stop` | Cancel throw |
| Ladder climb | `enableClimbCost` | 1 | 20 | `fallOnDepleted`: slide `motionY = -0.15` |
| Vine climb | | 3 | 20 | same |
| Rope climb | `enableRopeCost` | 3 | 20 | same; option off = free on ropes |
| Climb cling | | same cost | interval × **2** | same |
| Climb slide down | | 0 | — | attached |
| Ledge mantle | `enableLedgeClimb` | 2 grab, +1 at 15/23/31 | while airborne | Empty extra: drop. Lip = collision-list maxY (fences 1.5) |
| Shield hold | `enableShieldCost` | 1 | 20 after first tick | Lower shield |
| Hand crank (`rustichromia:crank`) | `Enable Hand Crank Cost` | `Hand Crank Cost` 1 | session start, then every `Hand Crank Interval Ticks` (10) | Click denied: the crank does not turn |
| Dawnstone anvil hammer (`embers:tinker_hammer` on `embers:dawnstone_anvil`) | `Enable Dawnstone Anvil Cost` | `Dawnstone Anvil Hit Cost` 1 | session start, then every `Dawnstone Anvil Interval Ticks` (10) | Click denied: no hit; item in and out is free |
| Mine (real block, hardness above 0) | `enableMiningCost` | `Mine Hold Cost` 1 | at the start of a dig session and every `Mine Hold Interval Ticks` (15); Mining / Gathering Efficiency 20 | Drain remaining usable; **block still breaks** |
| Mine plant (hardness exactly 0) | | `Plant Break Cost` 1 | per break, flat | Same; **Forager** makes plants free |
| Mining Fatigue III | | — | while **usable** stamina (feathers above the armor weight floor plus absorption) ≤ **3** | Duration **40**, amp 2, ambient; re-apply when remaining ≤ **20** |
| Glider | `enableGliderCost` | 1 | 20 | Undeploy |
| Grapple climb | `enableGrappleCost` | 3 | 20 | Detach |
| Grapple swing | | 2 | 20 | Detach |
| Grapple hang | | 1 | 20 | Detach |
| Grapple descend | | 0 | — | Stay attached |
| Grapple grounded, no motor packet | | 0 | — | Stay attached |
| Motor pull | `motorRequiresEmber` | hang stamina **+ Ember 40 / s** | 20 | Empty Ember: motor off, stay hooked. Empty feathers: detach |
| DSS skill | `enableSkillCost` | 0 unless listed | successful `trigger` | Skill does not start |

DSS default list is every stock skill `=0`. Change `Skill Costs` in cfg; no rebuild. Missing ids use `defaultSkillCost` (0).

## Event map (server unless noted)

| Event | Handler | What happens |
| --- | --- | --- |
| `EntityJoinWorldEvent` HIGHEST/LOWEST | `StaminaModule` | Clear/restore Elenai weight array for `EntityPlayerMP` (nested-join depth). Throw release is billed on `ItemUseStop`, not join |
| `TickEvent.PlayerTickEvent` END | `StaminaRegenPace.Events` | Pace counters every tick; resolve and apply every 5 ticks. Also `RightClickItem`, `LivingEntityUseItemEvent.Start` (item use), login and logout |
| `TickEvent.PlayerTickEvent` START | `StaminaModule` | Throw hold, climb, ledge extras, grapple, glider, sprint (with `Fleetfoot`), shield, mining fatigue, thirst-on-regen; clears legacy `StaminaTweaksBowTicks` |
| `LivingJumpEvent` | | Spend jump or zero `motionY` |
| `AttackEntityEvent` | | Melee spend or drain + `StaminaTweaksAttackPenalty`; full-bar Power Attack on medium/heavy |
| `PlayerInteractEvent.LeftClickEmpty` | | Intended air-swing spend; Forge fires this **client-side**, and the handler returns on `isRemote` → **air swings do not spend** |
| `LivingAttackEvent` HIGH | | Evasion: living attacker, dodge-cost spend, cancel, dodge sound, 30s CD |
| `LivingHurtEvent` | | If **attacker** has Power Attack or empty-stamina penalty NBT, multiply damage then clear. If **victim** is a player, `StaminaPerks.tryAdrenaline` |
| `LivingEntityUseItemEvent.Start` | | Bow (`ItemBow`) draw cost or cancel (waived with `Steady Draw`). Throwing weapons are not billed here unless they are `ItemBow` |
| `LivingEntityUseItemEvent.Tick` | | Bow-hold spend on `ticksUsed % interval` cadence (single bow-hold billing path; `Steady Draw` delays hold start until full draw) |
| `LivingEntityUseItemEvent.Stop` | | Throw release or cancel |
| `BlockEvent.BreakEvent` | | Plant breaks only (flat cost; real blocks are billed by the hold) |
| `PlayerInteractEvent.LeftClickBlock` | | Start of a dig (`MiningBilling.onStartDig`, also for instant breaks); no melee block-punch bill |
| `PlayerInteractionManager.updateBlockRemoving` (mixin) | `MixinPlayerInteractionManagerMining` | One touch per server tick while a dig is active (`MiningBilling.onDigTick`) |
| `PlayerRespawnEvent` | | `increaseFeathers` to max (not `fillFeathers`) |
| `TickEvent.PlayerTickEvent` START (client, local) | `StaminaModuleClient` | Weight restore; climb jump packet + client slide; ledge state machine; sprint cancel |
| `InputUpdateEvent` LOWEST (client) | | Grapple packet |
| `InputUpdateEvent` NORMAL (client) | | Ledge land-pause: clear jump/forward/strafe while `LedgeClimbRecoverUntil`. Climb: clear jump/sneak when empty so vanilla doesn’t keep climbing |
| `TickEvent.ClientTickEvent` END LOWEST | | Armor Mastery: sync reduced weight via Elenai `SWeightMessage` |
| `RenderGameOverlayEvent.Post` | | Feather HUD if dodge trait locked |

## Subsystems

### HUD

If `Utils.dodgeTraitUnlocked`, Elenai’s `DodgeGui` draws. If not, Tweaks calls the **same** Extended `DodgeGui.renderFeathers` / `renderAbsorptionFeathers` on `FOOD` (or `ALL` when `compatHud`). Do not fork old 1.1.0 icons. Respect `ModConfig.client.hud.hud` and creative/spectator.

`MixinDodgeGui` cancels the two private draws and `ElenaiFeatherHudColors` paints them. Extended's `getBlockedBaseLayerAmount` is `clamp(weight - max(0, dodges - 20), 0, cap)`, so bonus stamina absorbed weight and a full bar with light armor reported nothing blocked, took the layered path, and lost both the iron and the green. `MixinDodgeGui` injects at its head and returns the armor weight itself (`clamp(weight, 0, cap)`), so any weight above 0 always takes Extended's weight bar (`getBlockedBaseLayerAmount > 0`). The iron slots at the right end are fixed by the weight; the usable total is still `dodges - weight` (Extended's own spend rule), so the blue slots left of the iron are full whenever stamina is above the base row. Bonus stamina above 20 (`ClientStorage.dodges - 20`, first layer, up to 20 half-feathers) draws as green tint sprites from the left slot to the right over the blue feathers, and where it reaches an iron slot that slot is split, the left 4 px green and the rest iron, so neither the bonus nor the blocked part is hidden. The weight bar fills from the right with iron at the right end, as Extended draws it. Placement, patron V shift, healing, flash, and `right_height` stay in Extended’s public methods. Default sheet is Extended `textures/gui/icons.png` (`featherHudTextureStyle = extended`).

| Layer | Half-feathers | Draw |
| --- | --- | --- |
| 0 | 1–20 | Painted blue, no tint. Full UV 34, half UV 25. Empty sockets stay the dark outline. |
| 1+ | 21+ | Green `(0, 1, 0)` on the light tint sprites (full UV 43, half UV 52), including the empty sockets. No third color. |
| Absorption | clamped to 20 | Painted gold, white tint. Full UV 88, half UV 79. No empty sockets. No brown palette. |

Armor weight still uses `renderBaseWeightBar`. Usable icons on that bar are the blue pair. Blocked slots stay the untinted gray iron sprites on `v + 9`. Outlines are not tinted red.

**Right column:** feathers stay on Forge `right_height` (above hunger / Simple Difficulty thirst). Do not mixin `DodgeGui` to move them.

Toughness Bar overlay (armor column, LTR) is the [client module](client.md), not this cfg.

### Jump

`LivingJumpEvent`, server. Enough for `jumpThreshold` → spend `jumpCost`. Else `motionY = 0`. Threshold and cost can differ (defaults both 1).

### Sprint

`Sprint` replaces Universal Tweaks `UTED2Sprinting`. Server: while `isSprinting`, NBT `StaminaTweaksSprintTicks` counts up; once past `Fleetfoot` free ticks (if active), at `sprintInterval` spend `sprintCost` if `hasEnoughStamina(cost)`, else cancel sprint. Below `sprintThreshold` cancel immediately (no spend). Timer resets when not sprinting. Client: same threshold → `setSprinting(false)` and sprint key up. Creative/spectator skipped. Armor Mastery / Endurance apply via `StaminaFeathers.getWeight`. Keep UT sprint consumption and requirement at 0 (leave UT interval at 20 so `% 0` cannot throw if their handler still runs).

### Melee

`getWeaponType` order: empty stack → **LIGHT**; custom registry lists (exact `modid:item_id`); path keywords (dagger/parrying_dagger/rapier/knife light; saber/katana/longsword/mace/spear medium; greatsword/battleaxe/hammer/warhammer/halberd/pike/glaive/lance/scythe/staff heavy); `ItemSword` → medium; `ItemAxe` → heavy; else **NONE** (no cost). Unarmed punches are LIGHT.

**Connecting hit** (`AttackEntityEvent`): enough → spend; else drain remaining usable (regular−weight + absorption) and stash multiplier on attacker NBT. `LivingHurtEvent` applies it once then clears.

**Air swings and block punches:** neither bills melee stamina (`LeftClickEmpty` fires client-side only; `LeftClickBlock` routes exclusively to `MiningBilling.onStartDig`).

### Bow and throwing

Bow: draw on `Start` if `ItemBow`. Hold on `UseItemEvent.Tick` only (`ticksUsed % interval == 0`, from the start of the draw — or from `ticksUsed > Steady Draw Full Draw Ticks` with `Steady Draw` — skipping throwing weapons). `handleServerBowDrawing` clears legacy `StaminaTweaksBowTicks` rather than billing a second hold timer. Empty hold cancels the use / resets the hand.

Throwing weapons: class/registry keywords (`throwingweapon`, javelin, throwing_knife/axe, dagger). Aiming hold uses **bow hold cost** at `bowHoldInterval × throwingHoldIntervalMultiplier` (default half rate), **player tick only**. Release spends `throwingReleaseCost` or cancels.

### Climbing (ladders / vines / ropes)

Server: `isOnLadder`. Block at feet: registry contains `rope` → rope; else `BlockVine` or simple class name contains `vine` → vine; else ladder. Standing on the ground in the cell (`onGround`) is free. Off the ground: `dy > 0.02` or the jump packet (`StaminaTweaksClimbJumpInput`) is ascending; sneak or `|dy| ≤ 0.02` is cling; sliding down without sneak is free. With enough stamina the server also sets `motionY = 0.2` while ascending by jump and `motionY = 0` while clinging by sneak.

On interval: if enough, spend; **always reset the timer** even if spend fails (avoids latching). Then `fallOnDepleted` may set `motionY = -0.15` unless the player is on the ground and not pushing into the climbable (`onGround && !collidedHorizontally`; pushing in keeps the push so vanilla's +0.2 wall lift cannot become a bounce), ledge state is 1, or `ticksExisted` ≤ `StaminaTweaksLedgeClimbGrace`.

Client: while on a climbable, send `PacketSyncClimbingInput` (jump held). Off the ground, with enough stamina (or a free climbable, or `Enable Climbing Stamina Cost` off): **Shift** sets `motionY = 0` (holds position even with W pressed into the wall, where vanilla would climb) and **Space** sets `motionY = 0.2` (climbs ladders and vines with or without a wall behind them; vanilla only climbs by pushing into a wall). Sneak wins if both are held. Empty (and `fallOnDepleted`): slide locally at -0.15 and `InputUpdateEvent` clears jump/sneak so the grip fails. Mantle intent (jump+forward) and the grounded exemption (`onGround && !collidedHorizontally`) skip the slide, the input clearing and the new climb/hold.

### Ledge climb (Tweaks-owned)

**Client FSM:** airborne, not water/lava/riding, hold jump + forward ≥ 5 ticks, `motionY ≤ 0`, wall 0.7 along look at heights 0.4/0.7/1.0/1.3/1.6. Lip is **`addCollisionBoxToList` maxY** (dirt 1.0, fence/wall **1.5** — not the 1.0 outline AABB), or the block **above** the wall if that has collision and two air blocks above it (fence on dirt). Rise with **Y only** (no XZ into the post). `fallDistance = 0`. When feet reach the lip (or Y stops increasing), set Y to `lipTop + 0.1` and XZ to the **nearest point on that collision** (near face, not block center). Then suppress jump + WASD for `ledgeClimbLandPauseTicks` (default 8) so held W+space does not hop or run off. Abort (keys / water / empty extra) does not pause.

**Server packet:** grab spend `ledgeClimbCost` (default **2**, Expert Climber). Sets state 1, grace `ticksExisted + 60`, mantle ticks 0. If not enough, **does nothing**.

**Client grab:** same `hasEnoughStamina` check before the packet and before state 1. Empty stamina does not rise or snap.

**Server tick** while state 1: `fallDistance = 0`. Extras +1 at ticks **15 / 23 / 31**. Empty extra: clear state, `motionY = -0.15`. Land/water/ride clears state (grace still blocks ladder slide).

### Shield / glider / mining

Shield: `isActiveItemStackBlocking`; first tick arms timer (no spend); then spend each interval or `resetActiveHand`. A raised Aegis focus (see [thaumcraft-additions.md](thaumcraft-additions.md)) counts as blocking but is skipped here (it pays vis), unless `Aegis Uses Stamina Shield Cost` is on.

Glider: empty → `undeployGlider`.

Mining and woodcutting (hold billing, plan 20261120-1700). Real blocks (hardness above 0) are billed by how long the player keeps digging, not per break:
- **Session and interval (`MiningHold`, pure, tested):** the first dig activity after more than `Mine Session Gap Ticks` (10) of quiet starts a session and pays `Mine Hold Cost` (1 half-feather) at once; every later interval of `Mine Hold Interval Ticks` (15) pays again. The timer is not reset by moving to the next block, so a faster tool, which breaks blocks sooner, pays less per block (about 1.33 half-feathers per second whatever the tool). Tapping single blocks pays every tap.
- **Where it hooks (`MiningBilling`):** the server `LeftClickBlock` event (the start of a dig, also for blocks that break instantly) and `MixinPlayerInteractionManagerMining`, a per-tick hook on `PlayerInteractionManager.updateBlockRemoving` that fires while the server's dig flag (`isDestroyingBlock`) is set. No client code or packet. Creative, spectators and fake players pay nothing.
- **Plants:** a block of hardness exactly 0 (grass, flowers, crops, saplings, torches) never starts a session; it costs a flat `Plant Break Cost` (1) in the `BreakEvent`. The **Forager** perk (Farming, `ForagerBlocks.isPlant`: bushes, plantables, plant or vine material, fully grown pumpkins and melons, plus `Forager Free Blocks`) makes plants free, also hardness-above-0 ones such as cactus.
- **Perks:** Mining Efficiency bills non-forage blocks every `Mining Efficiency Interval Ticks` (20); Gathering Efficiency bills forage blocks (logs, leaves, gravel, mushrooms; `ReskillableBonuses.isForageBlock`) every `Gathering Efficiency Interval Ticks` (20). Neither changes the flat plant cost. Perks that shorten the dig now lower the bill: Lumberjack (logs twice as fast), the Reskillable mining level, Vein Rhythm, Haste, Efficiency, Obsidian Smasher.
- **Trees:** Tree Chopper's `BreakSpeed` handler divides the speed by the tree's log count, so the first log's hold, and therefore the bill, grows with tree size; the axe-click swing charge no longer applies to blocks (`LeftClickBlock` bills only through `MiningBilling`; attacks still bill).
- **Fatigue:** Mining Fatigue III applies while **usable** stamina (`MiningHold.usable`: regular feathers minus the armor weight floor plus absorption feathers) is at or below `Mining Fatigue Feather Threshold` (3). Before 2026-11-20 it compared the raw feather count, which a heavily armored player could never reach (the weight floor stops spending first), so armor hid an empty pool.
- Break is never cancelled; when a payment cannot be made the usable remainder is drained.

### Starter & Reskillable class perk hooks in `StaminaModule`

In addition to the 12 stamina-tree Reskillable perks listed in the config tables below (`Melee`, `Ranged`, `Shield`, `Adrenaline`, `Climber`, `Marathon Runner`, `Cardio Master`, `Evasion`, `Power Attack`, `Armor Mastery`, `Mining Efficiency`, `Gathering Efficiency`, `Forager`), `StaminaModule` integrates three starter-class stamina perks (full class spec in [starter-classes.md](starter-classes.md) and [reskillable.md](reskillable.md)):
- **Hold the Line** has no stamina part (it replaced Riposte, which reset the shield hold timer on a parry).
- **Steady Draw** (`StaminaModule.onItemUseStart`, `StaminaModule.onItemUseTick`, `StarterPerkMath.billsBowHold`): waives initial bow-draw cost on `UseItemEvent.Start` and delays bow-hold stamina billing until `ticksUsed > Steady Draw Full Draw Ticks` (`20` ticks).
- **Fleetfoot** (`StaminaModule`, `StarterPerkMath.freeSprintTick`, `StarterPerkMath.sprintFreeStartArmed`): waives sprint-interval stamina drain for the first `60` continuous sprint ticks (`Fleetfoot Free Sprint Ticks`), requiring `40` non-sprinting ticks (`Fleetfoot Free Sprint Rearm Ticks`) to re-arm.

### Simple Difficulty thirst

Each server player tick, if `enableThirstCost` and regular feathers increased vs `StaminaTweaksPrevFeathers`, add thirst exhaustion `diff × thirstExhaustionPerFeather` (default 0.25; 4.0 exhaustion ≈ 1 thirst point). Then store current feathers. First tick only seeds the key.

### Simple Difficulty thermia feather drain

This section is the **feather** consequence of body temperature. How that temperature is calculated — indoor insulation, glass and greenhouse roofs, boat wetness, the dampened modifier set — is [temperature.md](temperature.md).

`SimpleDifficultyModule` (registered only when `simpledifficulty` is loaded) replaces periodic `SDDamageSources.HYPOTHERMIA` / `HYPERTHERMIA` ticks while `enableTemperatureEffects` and `disableThermiaDamage` are on. Cold resist and heat resist stay Simple Difficulty's: the hooks key off `SDPotions.hypothermia` and `SDPotions.hyperthermia`.

Server `PlayerTickEvent` **START**. Creative, spectator, and dead players are skipped.

`Utils.getMaxDodges` posts `MaxFeathersEvent`. The handler subtracts `exposureTicks / rampTicks` (default ramp 100, one half-feather about every 5 seconds) from the max while that potion is active. It does not call `getMaxDodges`. The event clamp keeps the max at least 1, so `Math.max(1, maximum - penalty)` matches it. Elenai regen already stops at that max. Do not call `FeathersHelper.syncMaxFeathers` or `Utils.updateClientConfig`: both send `CUpdateConfigMessage` with the full weights list, which overflows on this pack.

When the penalty integer changes, and gold is already 0, `FeathersHelper.decreaseFeathers` drops regular feathers that sit above the new max. Message 4 `PacketTemperatureMax` writes `ClientStorage.maxDodges` (the HUD cap). `DodgeGui` reads that field. When `penalty >= Utils.getBaseDodges()` the unclamped cap would be below 1: drain the remaining regular feathers, send message 4 with 0, then the lethal hit below.

When the potion ends, exposure ticks and the stored penalty stay. Every 10 ticks without that potion, the penalty drops by one half-feather and message 4 sends the clamped max (or 0 while the penalty is still at least `getBaseDodges()`). A new exposure continues from the ticks that were not cleared. Slowness still clears when hypothermia ends. The thirst drip stops when hyperthermia ends. Turning `enableTemperatureEffects` off still clears both caps immediately.

Both potions, every tick: set Elenai absorption to 0 when it is above 0, remove `elenaidodge2:feathers` if that potion is active, and send `CUpdateAbsorptionMessage` only when one of those changed. Do not post `SpendFeatherEvent`. Do not `IDodges.set`.

At `penalty >= Utils.getBaseDodges()` there is no grace. The event cannot represent 0, so this step drains the last half-feather, sends HUD cap 0, sets `aqt_lethal_freeze` or `aqt_lethal_heat`, calls `attackEntityFrom` with that Simple Difficulty source for `maxHealth × 2` (the source bypasses armor), then clears the flag. `LivingAttackEvent` HIGH cancels every other hypothermia / hyperthermia hit. Dehydration is not the heat kill.

Hypothermia also ramps `MobEffects.SLOWNESS` (ambient, no particles, 60 ticks). Amplifier is `min(maxAmp, exposureTicks / rampTicks)` with max 2 and ramp 200. Reapply only when the effect is missing, the amplifier is lower, or the duration is ≤ 20. `aqt_hypothermia_slowness` stores the amplifier Tweaks applied. When the potion ends, remove slowness only if it is still that ambient effect with duration ≤ 60.

Hyperthermia also adds `hyperthermiaThirstExhaustionPerSecond` (default 0.4) once per second through `SDCapabilities.getThirstData`. That is one thirst point per 10 seconds. Feather-regen thirst in `StaminaModule` is unchanged.

### Grapple stamina and motor Ember

Client `InputUpdateEvent` **LOWEST** (after Grapple zeros forward) → `GrappleClientInput` → `PacketSyncGrappleInput` on change + **10-tick** heartbeat.

| Packet mode | Meaning |
| --- | --- |
| 0 `NEUTRAL` | Hang (or swing via speed). Motor pulling also reports 0 |
| 1 `CLIMB` | Shift+W / bound climb-up; uses controller `playerforward` |
| 2 `DESCEND` | Shift+S / bound climb-down |
| 3 `SWING` | 3D speed ≥ `grappleSwingSpeedThreshold` (default **0.35**) |

`GrappleLastCostMode` stores the **billed** mode, which is not the packet mode:

| Value | Billed as |
| --- | --- |
| 0 | Hang |
| 1 | Climb |
| 3 | Swing |
| **10** | Motor hang (`motorUsesHangCost`) |
| −1 | Nothing billed — descend, grounded without motor, or grapple cost off |

Swing is sticky **3 ticks in / 15 out**. Hang↔swing does **not** reset the 20-tick bill (`hangSwingSwap`). Climb/motor/descend **do** reset the timer when cost mode changes. Climb is never inferred from Y.

Grounded = client `onGround` or controller `ongroundtimer > 0`. **Grounded and motor packet false:** free, timers cleared. **Motor packet true:** hang stamina + Ember even if `onGround` (wall, leaving ground). Client `isMotorPulling` already requires Ember, so empty Ember should send motor false.

Ember: server `removeEmber` every `motorEmberInterval` for `motorEmberCost` (**40**). Client mixin Redirects `motor` GET: false unless `hasEmber` (or flag off). Empty Ember does not unhook. Empty feathers detach on climb/swing/hang/motor; **not** on descend or grounded-without-motor.

`motorUsesHangCost`: motor bills hang rate, not climb/swing.

### Dynamic Sword Skills

Mixin `SkillActive.trigger`: HEAD cancel (return false) if cost > 0 and not enough feathers; RETURN spend if trigger returned true; Redirect `addExhaustion` no-op when `enableSkillCost && replaceHungerExhaustion`. Client/creative/spectator skipped. Skill id is `getUnlocalizedName()` (e.g. `swordbeam`), then `getRegistryName()` if present. Cost: exact `skillCosts` key, then `dynamicswordskills:` + name, then compare with `_` stripped (`sword_beam` = `swordbeam`); else `defaultSkillCost`.

`DssSkillsGuiClient` registers from `ClientProxy` init. `@Mod` is `after:dynamicswordskills` (pack ships the jar). `MixinDSSKeyHandler` is in `mixins.aqtweaks.dss.json` **client** (`required: false`). It cancels `onKeyPressed` when the key is 0, and marks a real skills-key press. `ClientTickEvent` END polls `DSSKeyHandler.keys[KEY_SKILLS_GUI].isPressed()`. If true and the hardware flag is clear, `PacketDispatcher.sendToServer(new OpenGuiPacket(0))`. `isPressed()` still runs on a hardware press so `pressTime` is consumed and a second packet is not sent. `/dssgui` is a client command (`ClientCommandHandler`, permission 0) that sends the same packet. No cfg knob. Skill-cost mixins stay `required: false`.

## Config (`aqtweaks_stamina.cfg`)

All live unless noted. Nested Forge categories.

| Name | Default | Meaning |
| --- | --- | --- |
| Enable Jump Stamina Cost | true | |
| Jump Feather Cost | 1 | |
| Jump Threshold | 1 | Min to allow jump |
| Enable Sprint Stamina Cost | true | Replaces Universal Tweaks Elenai sprint spend |
| Sprint Feather Cost | 1 | Per interval while `isSprinting` |
| Sprint Tick Interval | 20 | Per-player sprint ticks, not `ticksExisted % N` |
| Sprint Threshold | 2 | `hasEnoughStamina` to start/keep (Tweaks weight + absorption) |
| Enable Bow Stamina Cost | true | Draw + hold |
| Bow Draw Cost | 2 | |
| Bow Hold Tick Interval | 20 | |
| Bow Hold Cost | 1 | Also throw-hold cost |
| Enable Throwing Weapon Stamina Cost | true | |
| Throwing Hold Interval Multiplier | 2 | × bow interval |
| Throwing Release Cost | 1 | |
| Enable DSS Skill Stamina Cost | true | |
| Replace Hunger Exhaustion | true | Skip DSS `addExhaustion` |
| Default Skill Cost | 0 | Unknown skill ids |
| Skill Costs | stock skills `=0` | `id=N` lines |
| Enable Climbing Stamina Cost | true | Ladder/vine; ropes have their own flag |
| Ladder/Vine/Rope interval | 20 | |
| Ladder / Vine / Rope cost | 1 / 3 / 3 | |
| Enable Rope Climb Cost | true | Off = ropes free |
| Cling Interval Multiplier | 2 | |
| Fall on Stamina Depleted | true | Slide + clear climb keys |
| Enable Melee Attack Cost | true | |
| Light/Medium/Heavy cost | 2 / 3 / 4 | Raised from 1 / 2 / 4 on 2026-11-22 so per-second drain is close across classes (cost x swings per second); Melee Efficiency subtracts 1; Weapon Tempo makes some DSS combo hits free (see the DSS section) |
| Light/Medium/Heavy damage multiplier | 0.8 / 0.5 / 0.3 | Empty-stamina hit |
| Custom weapon lists | empty | Exact registry ids |
| Enable Grapple Stamina Cost | true | |
| Climb/Swing/Hold interval | 20 | |
| Climb/Swing/Hold cost | 3 / 2 / 1 | |
| Grapple Swing Speed Threshold | 0.35 | |
| Motor Uses Hang Cost | true | |
| Motor Requires Ember | true | Ignored if Embers missing (`hasEmber` true) |
| Motor Ember Tick Interval | 20 | |
| Motor Ember Cost | 40 | One standard pulse |
| Enable Glider Stamina Cost | true | |
| Glider interval / cost | 20 / 1 | |
| Enable Shield Stamina Cost | true | |
| Shield interval / cost | 20 / 1 | |
| Enable Mining Stamina Cost | true | Hold billing + plant cost + fatigue |
| Enable Hand Crank Cost / Hand Crank Cost / Hand Crank Interval Ticks | true / 1 / 10 | Category `Workstations`: hand crank billing |
| Enable Dawnstone Anvil Cost / Dawnstone Anvil Hit Cost / Dawnstone Anvil Interval Ticks | true / 1 / 10 | Category `Workstations`: Tinker Hammer on the Dawnstone Anvil |
| Workstation Session Gap Ticks / Workstations Count As Active | 10 / true | Category `Workstations`: a pause longer than the gap starts a new paid session; billed clicks put the player in the Active regen pace |
| Mine Hold Interval Ticks / Mine Hold Cost / Mine Session Gap Ticks | 10 / 1 / 10 | Real-block billing: one payment of the cost at the start of each interval; a quiet gap longer than the third starts a new session |
| Plant Break Cost | 1 | Flat cost of a hardness 0 block; Forager makes it 0 |
| Forager Free Blocks | (empty) | Extra plant registry names (wildcards) for Forager |
| Mining Fatigue Feather Threshold | 3 | **Usable** half-feathers (after armor weight, plus absorption) at or below which Mining Fatigue III applies |
| Enable Reskillable Perks | true | Gates **all** stamina perk lookups (`StaminaPerks.unlocked`, Armor Mastery in `getWeight`, Mining and Gathering Efficiency intervals, Forager) |
| Armor Mastery Perk ID | `aqtweaks:armor_mastery` | Tweaks registers |
| Armor Mastery Reduction | 1.0 | Per armor piece |
| Mining Efficiency Perk ID | `aqtweaks:mining_efficiency` | Tweaks registers |
| Mining Efficiency Interval Ticks | 20 | Billing interval for non-forage blocks with Mining Efficiency (base 15; 25% less) |
| Melee / Ranged / Shield / Adrenaline / Climber / Marathon Runner / Cardio Master / Evasion / Power Attack perk ids | `aqtweaks:…` | Tweaks registers these |
| Melee / Climber reduction | 1 | Half-feathers, floor 0 |
| Ranged draw reduction / hold interval × | 1 / 1.5 | Draw 2→1; hold 20→30 |
| Shield hold interval × | 2 | 20→40 |
| Adrenaline threshold / restore / cooldown | 3 / 20 / 400 ticks | Half-feathers; 20s; CD potion |
| Evasion cooldown | 600 ticks | 30s; spend is Elenai dodge cost |
| Power Attack extra / medium × / heavy × | 2 / 1.5 / 2.0 | Full bar; not light |
| Enable Thirst Cost | true | Regen → SD exhaustion |
| Thirst Exhaustion Per Feather | 0.25 | Per half-feather gained |
| Enable Temperature Effects | true | Hypothermia / hyperthermia feather drain |
| Disable Thermia Damage | true | Cancels stock thermia ticks; zero-stamina kill still uses those sources |
| Hypothermia slowness / max amp / ramp | true / 2 / 200 ticks | Slowness I, then one step per 10s, cap III |
| Hypothermia max-stamina ramp / lethal | 100 ticks / true | One half-feather of cap per 5s; kill when the penalty reaches the Elenai base. After the potion ends, one half-feather returns per 10 ticks |
| Hyperthermia thirst per second | 0.4 | One thirst point per 10s |
| Hyperthermia max-stamina ramp / lethal | 100 ticks / true | Same cap and 10-tick recovery; kill with the hyperthermia source |

The seven `indoorInsulation*` / `greenhouseGlass*` keys also live in this file (`StaminaModuleConfig.simpleDifficulty`) but belong to the temperature model: [temperature.md](temperature.md).
| Enable Ledge Climbing | true | Client FSM + packet |
| Ledge Climb Cost | 2 | Grab (short mantle) |
| Ledge Climb Extra Cost | 1 | Each extra interval |
| Ledge Climb Extra After Ticks | 7 | First extra at 15 |
| Ledge Climb Extra Interval | 8 | Then 23, 31 |
| Ledge Climb Max Extra Spends | 3 | Total 5 with grab 2 |
| Ledge Climb Land Pause Ticks | 8 | After successful snap; 0 off |

## Entity NBT keys (`StaminaTweaks*`)

Also `AQTSolCarrotMilestones` (last SolCarrot milestone count applied to the maximum, entity data) and, for Rested, `AQTVigorDelta` / `AQTFortitudeTier` (see [comfort.md](comfort.md)).

| Key | Side | Use |
| --- | --- | --- |
| `PrevFeathers` | server | Thirst-on-regen |
| `aqt_hypothermia_ticks` / `aqt_hypothermia_slowness` / `aqt_hypo_max_penalty` / `aqt_hypo_recover_ticks` | server | Cold exposure, owned slowness amplifier, last cap step, ticks toward the next half-feather restored |
| `aqt_hyperthermia_ticks` / `aqt_hyper_thirst_ticks` / `aqt_hyper_max_penalty` / `aqt_hyper_recover_ticks` | server | Heat exposure, thirst drip, last cap step, ticks toward the next half-feather restored |
| `aqt_lethal_freeze` / `aqt_lethal_heat` | server | Set only for the zero-stamina thermia hit |
| `SprintTicks` | server | Sprint interval counter |
| `AQTPaceDelta` | server | Regen modifier applied by `StaminaRegenPace` (interval minus Elenai's rate); removed at 0 |
| `AttackPenalty` | server | Empty-stamina melee damage multiplier until next hurt |
| `BowTicks` / `ThrowTicks` | server | Hold timers |
| `ClimbPrevY` / `LadderTicks` / `ClimbJumpInput` | server | Climb dy + cling timer; jump from packet 0 |
| `GrappleTicks` / `GrappleEmberTicks` / `GrappleMode` / `GrappleMotor` / `GrappleGrounded` / `GrappleLastCostMode` / `GrappleSwingStreak` / `GrappleIsSwing` | server | Grapple bill |
| `GrappleClientSent*` | client | Packet debounce |
| `GliderTicks` | server | Glider bill |
| `ShieldActive` / `ShieldTicks` | server | Shield bill |
| `AdrenalineUntil` | server | Ticks-existed deadline for Adrenaline |
| `EvasionUntil` | server | Ticks-existed deadline for Evasion |
| `PowerAttack` | server | Full-bar melee damage multiplier until next hurt |
| `LedgeClimbState` / `LedgeClimbGrace` / `LedgeClimbHeldTicks` / `LedgeClimbTargetY` / `LedgeClimbLipX` / `LedgeClimbLipY` / `LedgeClimbLipZ` / `LedgeClimbLastY` / `LedgeMantleTicks` / `LedgeExtraSpends` | both | Mantle FSM; finish on nearest lip collision XZ; extras are server |
| `LedgeClimbRecoverUntil` | client | `ticksExisted` deadline; suppress jump/WASD after snap |
| `LastJumpInput` | client | Climb packet edge when leaving ladder |

## Tuning vs code

| Change | How |
| --- | --- |
| Any numeric cost / interval / enable flag | `aqtweaks_stamina.cfg`, reload or restart |
| DSS per-skill costs | cfg `Skill Costs` lines `dynamicswordskills:id=N` |
| Weapon exceptions | cfg custom registry lists |
| New spend **state** (new mode, new packet field) | Java + packet + this doc |
| New parent mod hook | Compile-hard helper behind `isModLoaded`, or late mixin `required: false` |

Rebuild (`.\build_gradle.ps1`) only for code/mixin/packet changes.

## Design history (do not regress)

### 1. `SpendFeatherEvent`

Posting Elenai’s spend event double-spent with Extended. **Fix:** only `decreaseFeathers`.

### 2. HUD fork of 1.1.0 icons

Wrong UV / missing absorption on Extended. **Fix:** call Extended `DodgeGui` when dodge is locked. Colors are item 14, not a second icon sheet.

### 3. Grapple climb from vanilla `moveForward`

Grapple zeros forward after copying to `playerforward`. Classifying from vanilla input never saw climb. **Fix:** read controller after Grapple’s `InputUpdateEvent` (LOWEST).

### 4. Pendulum apex as hang

Speed near zero at the top of a swing reset hang/swing timers and under-billed. **Fix:** sticky swing 3/15; hang↔swing does not reset the bill.

### 5. Motor Ember client-only or unhook on empty Ember

Motor kept pulling with an empty jar, or unhooked when Ember ran out. **Fix:** mixin gates `motor` GET; server consumes Ember; empty Ember leaves the hook.

### 6. Elenai join weight vs Armor Mastery

Elenai applied full weight on join before Tweaks’ reduction. **Fix:** empty the weight array HIGHEST, restore LOWEST; client `SWeightMessage`.

### 7. Climb slide fighting ledge mantle

Empty-stamina slide cancelled the mantle. **Fix:** grace ticks + jump packet + client mantleIntent skip.

### 8. Respawn `fillFeathers` config packet overflow

`fillFeathers` also calls `Utils.updateClientConfig`, which writes the full weights array as one UTF-8 string (`CUpdateConfigMessage`). This pack’s `S:"Weights Override"` is large enough to throw `EncoderException` on Respawn (join is usually safe because Tweaks empties that array HIGHEST→LOWEST around Elenai’s join sync). **Fix:** refill with `increaseFeathers(max)` only.

### 9. Armor Mastery overwrote Endurance

Tweaks `ClientTickEvent` END LOWEST wrote `StaminaFeathers.getWeight` (armor + Lightweight + Mastery, no Endurance) into `ClientStorage.weight` and `SWeightMessage`, after Elenai had already subtracted Endurance. **Fix:** Endurance in `getWeight` before half rounding and Mastery; do not overwrite while Weight potion owns 200.

### 10. Absorption HUD stale after Tweaks spend

`FeathersHelper.decreaseFeathers` spends gold feathers first but only sends `CUpdateDodgeMessage`. Native dodge also sends `CDodgeEffectsMessage` with absorption. Tweaks spends looked frozen until the potion snapped off. **Fix:** `StaminaFeathers.decreaseFeathers` sends `CUpdateAbsorptionMessage` after the helper.

### 11. Ledge target was always +1.0; mantle was a flat cost

Fence/wall collision is 1.5; stopping at `wallY+1.2` stuck inside. Dirt+fence failed the two-air check. **Fix:** lip = collision maxY, or the block above if it is the lip. Grab 2, extras at 15/23/31 (cap 5). Server clears mantle state on land so extras do not run for the whole grace window.

### 12. Fence mantle never cleared the lip

Sideways `dx/dz * 0.005` pushed the AABB into the 1.5-tall post before feet were above it, so `posY >= lipTop + 0.2` never fired. Airborne ticks still added `fallDistance`. **Fix:** rise on Y only; finish at `lipTop + 0.1` on the nearest collision XZ (not block center); `fallDistance = 0` on both sides while state is 1.

### 13. Fence lip used the 1.0 outline AABB

`getCollisionBoundingBox` on fences/walls is the selection box (1.0). Entity collision is `addCollisionBoxToList` at 1.5. Snap at `+1.1` stayed inside the post. **Fix:** lip = collision-list maxY. Dirt cubes still 1.0.

### 14. Red feathers and brown absorption

Extended layer 0 multiplies the light-gray sprites by pure red, so a half feather is a dark sliver. Absorption does the same with a dark brown tint; the painted gold pair is only used on the fifth layer. **Fix:** `MixinDodgeGui` keeps the one-row layout. Layer 0 is the painted blue pair. Layer 1 and above is green on the light sprites. Absorption is the painted gold pair, clamped to 20.

## Config key reference (keys not named elsewhere in this file)

Exact `@Config.Name` strings and code defaults, so the doc and the cfg cannot drift apart. The meaning of each group is in the sections above; the note is the first sentence of the in-game comment.

| Key | Default | Section | Note |
| --- | --- | --- | --- |
| Ladder Climb Tick Interval | `20` | Climbing | Ticks between feather consumption while ascending ladders (20 ticks = 1 second) |
| Ladder Climb Cost | `1` | Climbing | Stamina cost (in half-feathers) per ascend interval on ladders |
| Vine Climb Tick Interval | `20` | Climbing | Ticks between feather consumption while ascending vines (20 ticks = 1 second) |
| Vine Climb Cost | `3` | Climbing | Stamina cost (in half-feathers) per ascend interval on vines |
| Rope Climb Tick Interval | `20` | Climbing | Ticks between feather consumption while ascending ropes (20 ticks = 1 second) |
| Light Weapons Cost | `2` | Weapons | Feather cost (in half-feathers) for light weapons |
| Light Weapons Damage Multiplier | `0.8` | Weapons | Damage multiplier applied if attacking without enough feathers |
| Light Weapons Custom List | `{}` | Weapons | List of registry names of custom items to treat as light weapons (e.g. |
| Medium Weapons Cost | `3` | Weapons | Feather cost (in half-feathers) for medium weapons |
| Medium Weapons Damage Multiplier | `0.5` | Weapons | Damage multiplier applied if attacking without enough feathers |
| Medium Weapons Custom List | `{}` | Weapons | List of registry names of custom items to treat as medium weapons |
| Heavy Weapons Cost | `4` | Weapons | Feather cost (in half-feathers) for heavy weapons |
| Heavy Weapons Damage Multiplier | `0.3` | Weapons | Damage multiplier applied if attacking without enough feathers |
| Heavy Weapons Custom List | `{}` | Weapons | List of registry names of custom items to treat as heavy weapons |
| Grapple Climb Tick Interval | `20` | Grapple | Ticks between feather consumption while reeling in / climbing the rope (20 ticks = 1 second) |
| Grapple Climb Cost | `3` | Grapple | Stamina cost (in half-feathers) per climb interval |
| Grapple Swing Tick Interval | `20` | Grapple | Ticks between feather consumption while swinging (20 ticks = 1 second) |
| Grapple Swing Cost | `2` | Grapple | Stamina cost (in half-feathers) per swing interval |
| Grapple Hold Tick Interval | `20` | Grapple | Ticks between feather consumption while hanging still (20 ticks = 1 second) |
| Grapple Hold Cost | `1` | Grapple | Stamina cost (in half-feathers) per hold interval. |
| Glider Glide Tick Interval | `20` | Glider | Ticks between feather consumption while gliding (20 ticks = 1 second) |
| Glider Glide Cost | `2` | Glider | Stamina cost (in half-feathers) consumed per glide interval |
| Shield Hold Tick Interval | `20` | Shield | Ticks between feather consumption while holding a shield raised (20 ticks = 1 second) |
| Shield Hold Cost | `1` | Shield | Stamina cost (in half-feathers) consumed per hold interval |
| Gathering Efficiency Interval Ticks | `20` | Reskillable | Billing interval for forage blocks with Gathering Efficiency (base 15; 25% less) |
| Gathering Efficiency Perk ID | `aqtweaks:gathering_efficiency` | Reskillable |  |
| Melee Efficiency Perk ID | `aqtweaks:melee_efficiency` | Reskillable |  |
| Melee Efficiency Reduction | `1` | Reskillable | Subtracted from light/medium/heavy melee costs (half-feathers). |
| Weapon Tempo Perk ID | `aqtweaks:weapon_tempo` | Reskillable |  |
| Weapon Tempo Free Hit Interval | `3` | Reskillable | Every Nth hit of a live DSS combo is free (2 to 10) |
| Weapon Tempo Bonus Chance Per Level | `0.05` | Reskillable | Chance per Basic Technique level for the other hits from the 3rd on to be free (0 to 0.1); level 10 = 50% |
| Ranged Efficiency Perk ID | `aqtweaks:ranged_efficiency` | Reskillable |  |
| Ranged Draw Reduction | `1` | Reskillable | Subtracted from bow draw cost (half-feathers). |
| Ranged Hold Interval Multiplier | `1.5` | Reskillable | Multiplies bow hold interval (and throw hold, which uses bow interval). |
| Shield Efficiency Perk ID | `aqtweaks:shield_efficiency` | Reskillable |  |
| Shield Hold Interval Multiplier | `2.0` | Reskillable | Multiplies shield hold interval. |
| Adrenaline Perk ID | `aqtweaks:adrenaline` | Reskillable |  |
| Adrenaline Threshold | `3` | Reskillable | Proc when regular feathers (half-feathers) are below this. |
| Adrenaline Restore | `20` | Reskillable | Set regular feathers to this (half-feathers), capped at max. |
| Adrenaline Cooldown Ticks | `400` | Reskillable | Ticks after a proc before it can fire again. |
| Expert Climber Perk ID | `aqtweaks:expert_climber` | Reskillable |  |
| Expert Climber Reduction | `1` | Reskillable | Subtracted from ladder/vine/rope/cling, ledge, and grapple climb/swing/hang (half-feathers). |
| Marathon Runner Perk ID | `aqtweaks:marathon_runner` | Reskillable | Sprint and jump refill as Moving; walking refills at the Resting rate. No cost reduction. |
| Cardio Master Perk ID | `aqtweaks:cardio_master` | Reskillable | Active counts as Moving for refill. |
| Evasion Perk ID | `aqtweaks:evasion` | Reskillable |  |
| Evasion Cooldown Ticks | `600` | Reskillable | Ticks after a successful evade. |
| Power Attack Perk ID | `aqtweaks:power_attack` | Reskillable |  |
| Power Attack Extra Spend | `2` | Reskillable | Extra half-feathers on a full-bar medium/heavy hit. |
| Power Attack Medium Multiplier | `1.5` | Reskillable |  |
| Power Attack Heavy Multiplier | `2.0` | Reskillable |  |
| Hypothermia Slowness | `true` | SimpleDifficulty |  |
| Hypothermia Max Slowness Amplifier | `2` | SimpleDifficulty | 0 is Slowness I. |
| Hypothermia Slowness Ramp Ticks | `200` | SimpleDifficulty | Exposure ticks per slowness amplifier step. |
| Hypothermia Max Stamina Ramp Ticks | `100` | SimpleDifficulty | Exposure ticks per half-feather of max stamina lost. |
| Hypothermia Lethal At Zero Max Stamina | `true` | SimpleDifficulty |  |
| Hyperthermia Thirst Exhaustion Per Second | `0.4` | SimpleDifficulty | Passive thirst exhaustion each second while hyperthermic. |
| Hyperthermia Max Stamina Ramp Ticks | `100` | SimpleDifficulty | Exposure ticks per half-feather of max stamina lost while hyperthermic. |
| Hyperthermia Lethal At Zero Max Stamina | `true` | SimpleDifficulty |  |

## Do not regress

- Spend only via `StaminaFeathers.decreaseFeathers`, except the temperature cap clamp in `SimpleDifficultyModule`. That calls `FeathersHelper.decreaseFeathers` only after absorption is already 0, and only for feathers above the reduced max, or for the remaining feathers on the step where `penalty >= Utils.getBaseDodges()`. Never `FeathersHelper.syncMaxFeathers` or `Utils.updateClientConfig`. Never post `SpendFeatherEvent`. Never `IDodges.set`. Gold HUD must update via `CUpdateAbsorptionMessage`. The feather cap HUD is message 4 writing `ClientStorage.maxDodges`. Do not call `getMaxDodges` from the `MaxFeathersEvent` handler.
- HUD placement is Extended `DodgeGui` on the right column, not a 1.1.0 icon fork. Layer 0 stays the painted blue pair (UV 34 / 25). Past 20 stays green on UV 43 / 52, with no third color. Absorption stays the painted gold pair (UV 88 / 79), clamped to 20, with no brown tint. Weight-blocked icons stay the gray `v + 9` row. Respawn = `increaseFeathers` to max, never `fillFeathers`.
- Compile jar **Extended 1.1.3**. Grapple, DSS, and Toughness Bar mixins stay `required: false`.
- Do not move Elenai feathers off the hunger/thirst column. Toughness Bar (when the flag is on) uses `left_height + 10` so it clears Overloaded Armor Bar’s unreserved armor row, then PUT `+ 10`.
- DSS skill ids: `getUnlocalizedName()` first, not `getRegistryName()`. `sword_beam` in cfg must match `swordbeam`.
- Grapple climb/descend: controller `playerforward` after Grapple’s `InputUpdateEvent`, not vanilla `moveForward`.
- Do not treat pendulum upswing as climb. Hang↔swing must not reset the stamina timer.
- Motor Ember on **both** sides (server consume + client mixin). Empty Ember must not unhook. Empty stamina must not unhook on descend or grounded-without-motor.
- `hasEnoughStamina` must keep absorption-then-usable-after-weight. Armor Mastery must affect `getWeight` and the client `SWeightMessage` sync. Endurance `(amp+1)×4` must still apply with Mastery; Weight potion 200 must not be overwritten.
- Sprint uses Tweaks `hasEnoughStamina` and a sprint-only interval. Keep Universal Tweaks **Sprinting Feather Consumption** and **Requirement** at **0** so feathers are not billed twice. Hunger sprint threshold is a different UT tweak.
- Ledge grace / jump packet must keep `fallOnDepleted` from cancelling a mantle. Mantle lip uses **collision-list** maxY (fence/wall 1.5, not the 1.0 outline). Grab 2 + extras cap 5. Client and server both refuse the grab when stamina is short. Server mantle state must clear on land. Fence/wall rise is Y-only then finish on the nearest lip collision XZ (not block center); `fallDistance` must stay 0 while climbing. Successful land pauses jump/WASD (`ledgeClimbLandPauseTicks`); abort does not.
- Mining break is never cancelled. Fatigue uses **usable** stamina (armor floor respected).
- Armor weight tooltips read a local split of `ClientStorage.weightValues`. Do not iterate or clear `TooltipEventListener.weights`. Do not call `ConstructsArmory`. Join blank/restore of the config weight array stays. `hud.tooltips` stays on.

## Verify

**Combat / tools:** jump costs 1 and blocks at 0; sprint 1/s and stops below 2 usable (Tweaks weight); Feathers potion gold icons drop on Tweaks spend like a dodge; sword 2, axe 4, dagger 1; empty-hand punch is light **on a hit**; short-stamina **hit** deals reduced damage once; bow 2 on draw + 1/s hold (ticks once per interval; free draw & delayed hold with Steady Draw); throw hold slower than bow, 1 on release; shield 1/s then drops; mining bills by hold (1 half-feather at session start + 1 per 15t, or 20t with Mining/Gathering Efficiency), plants flat 1 (free with Forager); Fatigue III at **usable** stamina ≤ 3 half-feathers (after armor weight, plus absorption); glider 1/s then folds; DSS with cost > 0 spends and blocks when empty; hunger not also drained if replace exhaustion is on. MineMenu keybind entry for Skills GUI opens the DSS menu once with the key unbound or assigned. Space does not open it while the bind is unbound. The real P key opens it once and does not crash. `/dssgui` opens it with no key.

**Climb / ledge:** ladder 1/s up, cling half rate, slide free; empty slides; jump+forward mantle 2 short / up to 5 long; empty stamina does not start a mantle; fences/walls use 1.5-high lip and finish on the near collision (not block center); no fall-damage charge while holding; ~0.4s land pause so held W+space does not hop off; does not fight slide.

**Grapple:** plant on ground = 0; Shift+W = 3/s; hang = 1/s; pendulum = 2/s through the apex; Shift+S = 0; motor = hang + 40 Ember/s from jar/cartridge/bulb; empty Ember = motor off, still hooked; empty feathers = unhook except descend / grounded.

**HUD:** dodge-locked and dodge-unlocked both show one row on the **right** above thirst. The first 20 half-feathers are blue, including a readable half. Past 20 the filled icons turn green. Feathers potion gold is a gold row, including a gold half, and does not add a second color. Heavy armor grays blocked icons and leaves usable ones blue. Toughness placement is [client.md](client.md).

## Out of scope unless asked

- Billing air swings (would need a server-bound swing packet)
- Recarving / worldgen (stamina has none)
