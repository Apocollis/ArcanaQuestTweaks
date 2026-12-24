# Combat: crits, passive shield and dual wield

Last updated: 2026-12-25. Plans `20261222-1900` (crit rework), `20261222-1730` (passive shield), `20261222-1700` (dual wield). Code: `combat/`, `shield/`, `dualwield/`; configs `aqtweaks_combat.cfg`, `aqtweaks_shield.cfg`, `aqtweaks_dualwield.cfg`.

## Crit rework (`combat/CritHandler`, `CritMath`)

`CriticalHitEvent` at LOW (other mods may still force a crit), server side, living targets only. The vanilla jump or fall crit is suppressed. Every melee hit rolls a chance by the weapon category of the weapon in the main slot (`StaminaModule.getWeaponType`; during a dual wield swing that is the offhand weapon); on success the result is ALLOW with the category multiplier, and the vanilla crit sound, particles and animation play. A sprinting hit and a hit below `Attack Ready Threshold` cannot crit (switches below). Arrow crits (a full draw) and DSS skill damage are untouched.

| Setting (`aqtweaks_combat.cfg`) | Default | Notes |
| --- | --- | --- |
| Enable Crit Rework | true | |
| `Crit Chance Light`, `Crit Chance Medium`, `Crit Chance Heavy`, `Crit Chance Unarmed` | 0.15 / 0.10 / 0.05 / 0.05 | Unarmed also covers items that are not weapons |
| `Crit Multiplier Light`, `Crit Multiplier Medium`, `Crit Multiplier Heavy`, `Crit Multiplier Unarmed` | 1.5 / 2.0 / 3.0 / 1.5 | Average gain per swing: light +7.5%, medium and heavy +10% |
| Crit Chance Cap | 0.60 | On the total chance |
| Crit Blocked While Sprinting | true | As vanilla |
| Crit Needs Full Cooldown | true | Uses `Attack Ready Threshold` of `aqtweaks_dss.cfg` |
| Allow Vanilla Jump Crit | false | True keeps it as an extra chance |
| Keen Edge Chance Per Attack Level | 0.0025 | Chance added by the Keen Edge perk per Attack level |
| Keen Edge Bonus Multiplier | 0.0 | Added to the multiplier by the perk |

## Passive shield (`shield/PassiveShield`, `mixin/armor/MixinEntityPlayerArmorPath`, `mixin/armor/MixinArmorPropertiesWear`, `shield/client/PassiveShieldHandRender`)

A shield (`Item.isShield`, plus `Shield Item Names`) in either hand and not raised cuts a hit by `Passive Shield Reduction` (0.20) at `LivingHurtEvent` HIGH, before armor. Counted: damage from an entity (melee, thrown, shot) that is not fire, explosion or magic; unblockable and absolute damage never; `Passive Shield All Damage` widens it to damage without an attacker. A shield the player may not use (Reskillable item lock, `ItemLockHelper`) gives nothing. A raised shield keeps vanilla blocking only.

Wear: a player's damage runs Forge's `ISpecialArmor.ArmorProperties.applyArmor`, which also wears the armor (`EntityPlayer.damageArmor` is never called for a player). While the reduction applied to the hit, `MixinEntityPlayerArmorPath` (`damageEntity`, around that call) wears the shield by `max(1, floor(damage / divisor))` through `damageItem` and `MixinArmorPropertiesWear` (`@ModifyConstant` on the `4.0` in `applyArmor`) makes each `ItemArmor` piece lose `damage / Passive Shield Armor Divisor` instead of `damage / 4` (at least 1): the shield counts as a fifth armor piece at divisor 5. Armor that implements `ISpecialArmor` keeps its own wear rules. A player with no armor still wears the shield. First person: the offhand shield is not drawn unless it is raised (`RenderSpecificHandEvent`, `Hide Idle Offhand Shield`). Settings in `aqtweaks_shield.cfg`: Enable Passive Shield, Passive Shield Reduction, Passive Shield All Damage, Passive Shield Needs Skill Lock Met, Passive Shield Armor Divisor, Hide Idle Offhand Shield, Shield Item Names.

## Dual wield (`dualwield/`)

Right-click with an eligible weapon in the offhand attacks. **Eligibility** (`DualWield`, `OffhandRules`): the offhand weapon is light (any player) or medium (with the Twin Blades perk, or when `Offhand Medium Needs Perk` is off); heavy never. The main hand holds a weapon no heavier than `Max Main Hand Category For Dual Wield` (medium). Categories are the stamina module's (`StaminaModule.getWeaponType`). Shields, bows, food and anything whose own use action is in `Offhand Blocked Use Actions` are excluded, except throwing weapons and parrying daggers (below). The offhand weapon replaces the shield, so a dual wielder has no block and no passive shield.

**The attack** (`OffhandAttack`, server): `PacketOffhandAttack` (id 23) carries the target (the DSS lock-on target when locked on and in reach, else the crosshair entity). The server checks eligibility, the offhand cooldown and the distance, then swaps the main and offhand stacks and their main-hand attribute modifiers, runs vanilla `attackTargetEntityWithCurrentItem` and always swaps back, so enchantments, the weapon effects, crits, the stamina cost and weapon category, Reskillable locks, the armor bypass, Slip Strike and the DSS combo (offhand hits count toward it) all see the offhand weapon. The swap counts the swing as fully charged because the offhand has its own cooldown: `20 / (weapon attack speed x pair factor)` ticks, at least `Offhand Attack Cooldown Floor Ticks` (`AccessorEntityLivingBaseSwing` exposes `ticksSinceLastSwing`).

**Speed** (`DualWieldSpeed`): a transient attack speed modifier (multiply total, fixed UUID) on the main hand while a pair is held; the offhand factor feeds its cooldown. Defaults: light+light 1.0 / 1.0, medium main + light offhand 0.9 / 1.0, light main + medium offhand 1.0 / 0.9, medium+medium 0.8 / 0.8. `DssWeaponBalance.attackPeriodTicks` divides the modifier out unless `Dual Wield Speed Affects Combo Window`. No damage or stamina multipliers: each swing pays its weapon category cost.

**Client** (`DualWieldClient`): `MouseEvent` button 1 at HIGHEST. A plain weapon: the click is cancelled and `PacketOffhandAttack` sent (id -1 when nothing is targeted: the server plays the arm swing only, no damage; a block under the crosshair keeps vanilla's right-click). A throwable or parrying dagger, with or without a target: tap (released before `Offhand Throw Hold Delay Ticks`, 6) swings, held past it starts the use (`PacketOffhandUse` id 24, then `processRightClick` for the offhand). `Offhand Dual Use Swing On Tap` off: the use starts at once through a token. On a block the click stays vanilla's, the timer still decides a hold, and a tap there does not swing. **Refusal notice** (`Dual Wield Denied Notice`): when `eligiblePair` is false and the crosshair is not on a block, `DualWield.deniedReason` (from `OffhandRules.denyReason`, the same rule as `pairAllowed`) names why and the client shows one action bar line, at most one per second (`aqtweaks.dualwield.denied.heavy_offhand`, `.main_too_heavy`, `.medium_needs_perk`); the click stays vanilla's and nothing is sent to the server. No line when either hand holds no weapon, the offhand is a throwable or parrying dagger, or its use action is blocked (bow, food). `DualUseGate` cancels `LivingEntityUseItemEvent.Start` for an offhand throwable or parry in a dual wield pair unless the client flag (client) or a token (server, 10 ticks) allows it.

**Helpers:** `DualWieldDssClient` (loaded only with Dynamic Sword Skills) reads the DSS lock-on target for the client; `SpartanBlocking` recognises Spartan Weaponry blocking weapons (parrying daggers) and only touches Spartan types when the mod is loaded.

**Parry** (`ParryStamina`, Spartan Weaponry): holding is free; every parried attack (an attacker, not fire, magic, explosion, projectile or unblockable, and one that registers outside the invulnerability half window) costs `Parry Hit Cost` (3) half-feathers at `LivingAttackEvent` HIGHEST, before Spartan's handler. If it cannot be paid the guard drops (`resetActiveHand`), the remaining usable stamina is drained (`Parry Drains Remaining Stamina`) and the hit lands. Parrying daggers are no longer classed as throwing weapons by the stamina module (that billing used to drop the parry when stamina ran low).

| Setting (`aqtweaks_dualwield.cfg`) | Default |
| --- | --- |
| Enable Dual Wield | true |
| Offhand Medium Needs Perk | true |
| Max Main Hand Category For Dual Wield | MEDIUM |
| Offhand Attack Cooldown Floor Ticks | 4 |
| Offhand Blocked Use Actions / Blocked Main Hand Use Actions | BLOCK, BOW, EAT, DRINK |
| Eligible Item Names / Blocked Item Names | empty |
| `Speed Main Medium Offhand Light Main`, `Speed Main Medium Offhand Light Offhand` | 0.9 / 1.0 (medium main + light offhand) |
| `Speed Main Light Offhand Medium Main`, `Speed Main Light Offhand Medium Offhand` | 1.0 / 0.9 (light main + medium offhand) |
| `Speed Medium Medium Main`, `Speed Medium Medium Offhand` | 0.8 / 0.8 (medium + medium) |
| Dual Wield Speed Affects Combo Window | false |
| Offhand Throw Hold Delay Ticks | 6 |
| Offhand Dual Use Swing On Tap | true |
| Dual Wield Denied Notice | true |
| Enable Parry Stamina Cost / Parry Hit Cost / Parry Drains Remaining Stamina | true / 3 / true |

Tests: `CritMathTest`, `PassiveShieldMathTest`, `OffhandRulesTest`, `PerkLayoutTest`, `LiveSparkChargeMathTest`.

## Offhand swing animation (`dualwield/client`, `mixin/client/MixinModelBipedOffhandSwing`, `PacketOffhandSwing` id 25)

Vanilla has one swing slot (`swingProgress` plus `swingingHand`), and the server's `swingArm` only informs the players tracking you, so an offhand attack that skips the local click showed no animation and could never overlap the main hand. The offhand now has its own timer, `OffhandSwingState` (entity id to ticks and duration, 6 ticks like a vanilla swing, shorter with Haste, longer with Mining Fatigue). The local client starts it when it sends an offhand attack or a miss swing; the server no longer calls `swingArm(OFF_HAND)` and instead sends `PacketOffhandSwing` to the players tracking the attacker (not to the attacker). First person: `OffhandSwingRender` cancels the offhand `RenderSpecificHandEvent` while the timer runs and draws it through `ItemRenderer.renderItemInFirstPerson` with our own progress (a flag guards the event it posts again), so the offhand arm swings with the mirrored vanilla arc. Third person: `MixinModelBipedOffhandSwing` (client list of the early json) applies vanilla's swing formula to the offhand arm and a mirrored body twist at the end of `ModelBiped.setRotationAngles` (`func_78087_a`), so sleeves and armor models follow. Both hands swing independently.

## Daggers do not throw (`mixin/spartanweaponry/MixinItemSwordBaseDaggerThrow`)

Spartan Weaponry daggers (`ItemDagger`, with the Arcana and Arcana Ex addon daggers that extend it) carry the THROWABLE property, so a right-click started a throw charge and was released as a throw, which happened by accident often; the pack's other daggers never throw. With `Daggers Can Be Thrown` false (default, `aqtweaks_dualwield.cfg`, restart) the mixin returns PASS at the head of `ItemSwordBase.func_77659_a` for any `ItemDagger`, so the click starts nothing. Parrying daggers (`ItemParryingDagger`), throwing knives, javelins, throwing axes and boomerangs are unaffected. `StaminaModule.classifyThrowing` stops counting daggers as throwing weapons (no throw-hold or release bill) unless the option is true, and a dagger in the offhand is no longer a THROW kind for dual wield, so a click attacks at once without the tap or hold delay.
