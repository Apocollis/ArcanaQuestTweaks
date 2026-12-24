# Armor module (damage reduction curve, enchants, degradation)

Parent mods: none (vanilla `CombatRules`, `EntityLivingBase`, `ItemStack`). Replaces the Universal Tweaks "armor curve" section. Config: `config/arcanaquesttweaks/aqtweaks_armor.cfg`. Plan: `.plans/20261213-1500-damage-armor-module-takeover.md`.

## Boundary
The armor module owns the damage-reduction math. Reskillable perks and hooks never change the curves or the calculation; the Defense skill only adds flat `generic.armor` through the attribute, and the module reads it like any other armor source ([reskillable.md](reskillable.md)).

## Setup
Universal Tweaks `config/Universal Tweaks - Tweaks.cfg`, section `armor curve`, `[1] Armor Curve Toggle` must be `false` (otherwise two curves stack). The old UT formulas are reproduced here exactly:

| UT key | Now |
| --- | --- |
| `[2]` `damage*(1-MIN(MAX(armor-damage/(2+toughness/4),armor*0.2),40)/50)` | `ArmorMath.reduce` |
| `[3]` toughness `damage` | identity (no step) |
| `[4]` enchant `damage*10/(10+enchant)` | replaced (below) |
| `[5]` degradation `remaining/MAX(max,1)` | `ArmorGear.degraded` |
| `[16]-[19]` armor and toughness 0-40 | `Armor Cap`, `Toughness Cap` clamp inside the formula (the armor bar reads the raw attribute and may show more than 40) |

## Hooks (all early, `mixins.aqtweaks.early.json`)
- `armor.MixinEntityLivingBaseArmor`: `applyArmorCalculations` and `applyPotionDamageCalculations` HEAD and RETURN. HEAD fills `ArmorContext` (enchant bonus armor, enchant mode) for the hit; RETURN clears it.
- `armor.MixinEntityPlayerArmorPath`: players do not run `applyArmorCalculations`. `EntityPlayer.damageEntity` calls Forge's `ISpecialArmor.ArmorProperties.applyArmor` (which runs `CombatRules` and wears the armor); the mixin injects before that call (`beginArmorStep`: fills `ArmorContext`, so the Protection bonus armor applies to players, plus the passive shield wear hook) and after it (clears the context). Before 2026-12-24 players got no Protection bonus armor against normal hits.
- `armor.MixinArmorPropertiesWear`: `@ModifyConstant` on the `4.0` armor wear divisor in Forge's `applyArmor`, used by the passive shield ([combat.md](combat.md)).
- `armor.MixinCombatRulesArmor`: `getDamageAfterAbsorb` HEAD (cancellable) runs the curve with `totalArmor + bonus`, both clamped; `getDamageAfterMagicAbsorb` HEAD applies the enchant mode.
- `armor.MixinItemStackArmorDegradation`: `getAttributeModifiers` RETURN scales every attribute modifier of damageable worn gear by `remaining/max` (Universal Tweaks behaviour; computed on each call from the current damage, not cached, because the answer depends on the slot and the damage; an undamaged piece returns the item's own map). The gear stat overrides ([gear-stats.md](gear-stats.md)) inject into the same method at priority 900, so they replace the item's armor and toughness first and degradation scales the result.

## Enchants
Each hit reads the per-source enchant sum (`EnchantmentHelper.getEnchantmentModifierDamage`, the value vanilla passes), so Fire, Blast, Projectile and Feather Falling specialty and Bewitchment Magic Protection (1 point per level against magic) are included.
- **Armor-applicable hits:** the points become bonus armor: `points * (S * gearArmor / 25) * gearArmor`, added to the armor before the curve. `S` = `Enchant Bonus Per Point At 25 Armor` (0.02). Gear armor is the flat armor of the four worn pieces after degradation; skills, buffs and potions are not multiplied. No cap on points, no diminishing returns; the armor cap is the only bound. The vanilla enchant step then does nothing.
- **Armor-bypassing hits** (`isUnblockable`: magic, fall, drowning...): damage `* (1 - points * Bypass Reduction Per Point)`, at most 90% off. Bewitchment's own Magic Protection handler (`1 - min(20, levels)/75` on `LivingHurtEvent`) is untouched, so Magic Protection protects about twice as much as generic protection against Magic.
- **Mobs:** the same rules apply. `Apply To Mobs` off gives non-players the vanilla enchant step (cap 20 points, 4% per point).

Expected bonus armor for a full protection IV set (16 points): gear 8 gives +0.8, 14.5 gives +2.7, 19 gives +4.6, 21 gives +5.6, 24.5 gives +7.7.

## Config (`aqtweaks_armor.cfg`)
| Key | Default | Meaning |
| --- | --- | --- |
| Enable Armor Module | true | Off leaves vanilla math (only with the UT toggle back on) |
| Armor Cap | 40 | Armor clamp inside the formula |
| Toughness Cap | 40 | Toughness clamp inside the formula |
| Armor Degradation | true | Scale worn gear modifiers by remaining durability |
| Enchant Bonus Per Point At 25 Armor | 0.02 | S, share of gear armor per enchant point at 25 gear armor |
| Bypass Reduction Per Point | 0.01 | Damage removed per point on armor-bypassing hits (max 90%) |
| Apply To Mobs | true | Off gives mobs the vanilla enchant step |

## Do not regress
- Do not add curve or calculation hooks to the Reskillable module.
- Keep the module's math in `ArmorMath` (unit tested, `ArmorMathTest` compares `reduce` with the UT formula).
- Mob spawn-rule `armoradd` is flat base armor and is not multiplied.
- Verification: [verification.md](verification.md#armor-module).
