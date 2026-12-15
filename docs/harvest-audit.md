# Harvest and tier audit (`/aqharvest dump`)

Last updated: 2026-12-10. Read-only tool for auditing material tiers and harvest levels.

## What it does

`/aqharvest dump` (op level 2, `harvest/CommandAqHarvest`) reads the loaded registries and writes `config/arcanaquesttweaks/harvest_audit.md` and a tab-separated `harvest_audit.tsv` (same tables) through `HarvestAudit`. The numbers are the live ones after mods, CraftTweaker / ContentTweaker scripts and configs have run, which cannot be read from jars. It changes nothing in the game.

Tables (`ReportTable` formats each as markdown or tsv):

| Table | Content |
| --- | --- |
| Pack settings | Mining Expert harvest floor, whether Metallurgy is loaded, the current `Ingot Tiers` lines (client tooltip) |
| Tool materials | Per tool material name: max harvest level, durability, stone speed, enchantability, item count, mods, sword attack damage and speed; sorted by harvest level (stats are from the material's first tool) |
| Tools | Every item with a tool class or an `ItemTool` / `ItemSword` / `ItemHoe`: id, material, tool class = harvest level, durability, stone / log / dirt speed, enchantability, attack damage, attack speed (player base plus the item's flat modifiers; `-` when none) |
| Armor materials | One row per `ItemArmor` material: protection per slot and total, chestplate durability, toughness, enchantability, an example item |
| Duplicate metals | Ore dictionary `ingot*`, `nugget*`, `block*` and `dust*` names answered by more than one registry item (canonical metals should leave one) |
| Brass recipes | Recipes (vanilla registry) with an ingredient that accepts Thaumcraft alchemical brass, to plan splitting it from Metallurgy brass in the ore dictionary |
| Blocks | Block states with harvest level 1 or more, or an `ore*` ore dictionary name: block, tool, level, state count, hardness, ore names; highest level first (at most 128 states are read per block) |

## Notes

- A tool with no tool class shows `(no tool class)`; modded tools that compute a harvest level from NBT or enchantments show their default-stack value.
- Metallurgy's own tiers: `materials.json` in the Metallurgy jar (`ore_harvest_level` per metal, `tool_stats.harvest_level` per tool set). Metallurgy's ingot `Tier: N` is the ore level; the client `Ingot Tiers` tooltip list (see [client.md](client.md)) is meant to match it.
- The dump reads effective values: durability, mining speed and attribute modifiers come from the stack-level calls, and the Armor materials table is built from the piece items, so the gear stat overrides ([gear-stats.md](gear-stats.md)) show in it. A missing armor piece prints `-` and is left out of the total.
- Run it in a world (the command needs the overworld loaded). Works on a dedicated server.

## Files

- `harvest/CommandAqHarvest.java`, `harvest/HarvestAudit.java`, `harvest/ReportTable.java` (pure); registered in `ArcanaQuestTweaks.serverStarting`. Test: `ReportTableTest`.

## Tool tier overrides

A tool of tier N harvests blocks needing level N; ore and block levels are unchanged, so a tool mines one tier above itself. Metallurgy metals are set in `metallurgy_reforged/materials.json` (`tool_stats.harvest_level`). Other mods are set by `harvest/ToolTierOverrides` through `mixin/MixinItemHarvestLevel` (in `mixins.aqtweaks.early.json`: `Item` is already loaded before the late configs, so a late config fails with "loaded too early"), a RETURN inject on Forge `Item.getHarvestLevel` (tools copy the material level at construction, so the material cannot be changed later) plus `mixin/MixinItemToolHarvestLevel` on `ItemTool.getHarvestLevel`: `ItemTool` asks `Item` first (which returns -1 for material-built tools) and then falls back to its material, so the `Item` inject alone never replaced a material level. Config `aqtweaks_harvest.cfg`: `Enable Tool Tier Overrides`, `Tool Material Levels` (`materialName=level`, names as printed by the dump) and `Item Levels` (`registryId=level`, checked first). `LevelMap` parses both (pure, tested). Items that override `getHarvestLevel` themselves (some Astral, Thaumcraft, Aether, Kami tools) bypass the hook; check the dump for them.
