# Backpacks module (1.10)

Last updated: 2026-12-03.

Config: `config/arcanaquesttweaks/aqtweaks_backpacks.cfg`. Handler class `backpacks/BackpackRightClickGuard.java`, registered in `CommonProxy` when `wearablebackpacks` is loaded. Matches `wearablebackpacks:backpack` by registry name; no parent types.

## Why

Wearable Backpacks keeps a worn backpack in a capability with a stack and a separate inventory (`BackpackCapability.data`). Only the mod's own equip path (place it, then sneak-break) fills the inventory. BaublesEX's `MixinBackpackHelper` maps only the stack to the bauble slot, and Baubles' own right-click equip (`EventHandlerEntity.onItemRightClick`, `baubles.cfg` `rightClick`) drops the stack into the slot, so `data` stays null. Opening it crashes the server (`ContainerBackpack.<init>`: `this.data` is null) and placing it logs `Backpack data was null when placing down equipped backpack`.

## Behaviour

`BackpackRightClickGuard` cancels `PlayerInteractEvent.RightClickItem` at HIGH priority when the held item is a backpack, so Baubles' handler (default priority, ignores cancelled events) never equips it. Placing on a block fires `RightClickBlock` and is unaffected; the sneak-break equip is unchanged. Turn off with `Block Right Click Equip=false`.

## Not covered

Shift-click into the bauble slot in the inventory screen, commands and hoppers can still fill the slot without data. A data-creation fallback (`IBackpackType.createBackpackData` plus `IBackpack.setData`) was planned as a safety net and not built; see `.plans/20261203-1700-backpack-bauble-equip-data.md`.
