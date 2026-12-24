# Gear stat overrides

Last updated: 2026-12-13. Parent: vanilla (`ItemStack`, `ItemTool`, `ItemArmor`); applies to every mod's gear. Tweaks cfg: `config/arcanaquesttweaks/aqtweaks_gearstats.cfg`.

The pack bands gear by tier (set totals for armor and toughness, pickaxe durability, efficiency, sword damage and speed). Metallurgy, the Embers metal tools, The Aurorian and a few End Expansion weapons have their own stat configs and are edited there (`metallurgy_reforged/materials.json`, `Embers/tool.cfg`, `theaurorian.cfg`, `End Expansion/item_config.cfg`). Everything else has no config, and tool and armor materials are copied into each item when it is constructed, so patching a material later does nothing. This module replaces the value where it is read.

## What it changes

`mixin/gear/MixinItemStackGearStats` (`mixins.aqtweaks.early.json`, `priority = 900`) injects at RETURN on three `ItemStack` methods, so items that override the `Item` methods themselves are covered too:

| Method | Stat | Rule |
| --- | --- | --- |
| `getMaxDamage` | durability | Item entry gives the item's own maximum. An armor material entry gives the chestplate value and each piece follows the vanilla ratio 11 : 16 : 15 : 13 (head, chest, legs, feet). Undamageable items are untouched. |
| `getDestroySpeed` | tool efficiency | A speed above 1 (the tool is effective on that block) is multiplied by target divided by the tool's own efficiency (`mixin/gear/AccessorItemTool`), so ineffective blocks stay at 1. Only `ItemTool` items. |
| `getAttributeModifiers` | attack damage, attack speed, armor, toughness | The flat (operation 0) modifiers of the attribute are scaled in proportion so the shown value hits the target (attack damage is 1 plus the modifiers, attack speed 4 plus the modifiers); an item with none gets one added. Armor gets its piece value, toughness its per-piece value. The inject runs before the armor module's degradation, so degradation scales the new values. Modifiers from stack NBT are left alone. |

Harvest level is not here: it stays with `MixinItemHarvestLevel` and `aqtweaks_harvest.cfg` ([harvest-audit.md](harvest-audit.md)).

## Config (`aqtweaks_gearstats.cfg`, category General)

| Key | Default | Note |
| --- | --- | --- |
| Enable Gear Stat Overrides | `true` | When false, every item keeps the stats its own mod gives it. |
| Tool Materials | empty list | `toolMaterialName=durability,efficiency,damage,speed`. Blank field keeps the item's own value. Names as printed by `/aqharvest dump` (Tool materials). `damage` and `speed` apply to swords of the material only (full sword damage as the dump prints it; attacks per second); axes, pickaxes and hoes keep their own, set per item in `Items`. |
| Armor Materials | empty list | `armorMaterialName=setArmor,setToughness,chestplateDurability`. `setArmor` is split over the four pieces in the ratio of the material's own per-slot values (remainder to the chestplate, `GearMath.split`); `setToughness` is divided by four; piece durability follows 11 : 16 : 15 : 13. |
| Items | empty list | `itemRegistryId=durability,efficiency,damage,speed,pieceArmor,pieceToughness`, checked before the material. For items that share a material with items at another tier and for sets with missing pieces (a robe set with no boots lists each piece). `pieceArmor` and `pieceToughness` are for that one piece. |

`GearStatMap` parses the lines (pure, tested); a changed config rebuilds the lookup. The numbers to put in these lists come from the stat bands plan (`.plans/20261210-2200-metallurgy-stat-bands.md`) and are filled in the pack config, not in code.

## Dump

`/aqharvest dump` reads effective values: the Tools table uses the stack-level durability, mining speed and attribute calls, and the Armor materials table is built from the piece items (armor per slot, `-` for a missing piece, chestplate durability, toughness per piece), so the totals are the worn pieces' real armor and a material's unused slots no longer count.

## Files

| Piece | Role |
| --- | --- |
| `gear/GearMath.java`, `gear/GearStatMap.java` | Pure: armor split, piece durability, scale factor, target sum; config line parser (`GearMathTest`) |
| `gear/GearStats.java` | Minecraft side: per-item resolve (item id, then tool or armor material) with a cache, the three hooks |
| `gear/ArmorMaterialNames.java` | The armor material's name on both sides: `ArmorMaterial.getName()` is client-only and missing on a dedicated server (NoSuchMethodError), so the private name field is read instead (used by `GearStats` and `HarvestAudit`) |
| `mixin/gear/MixinItemStackGearStats.java`, `mixin/gear/AccessorItemTool.java` | The `ItemStack` injects and the `ItemTool` efficiency accessor (early json) |
| `harvest/HarvestAudit.java` | Effective-value dump |

## Do not regress

- The hooks live on `ItemStack`, not on `Item`: items that override `getMaxDamage`, `getDestroySpeed` or `getAttributeModifiers` themselves must still be covered.
- The attribute inject stays at priority 900 so it runs before `armor.MixinItemStackArmorDegradation`.
- Items whose damage or armor is not read through attributes (hit-time special damage, shields) are not changed; stacks whose NBT carries `AttributeModifiers` show those instead.
- No parent mod types in the early mixin or in `GearStats`; materials are read through vanilla `ItemArmor`, `ItemTool`, `ItemSword`, `ItemHoe`.

## Verify

See [verification.md](verification.md) under *Gear stats*.
