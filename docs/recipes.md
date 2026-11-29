# Recipes (Forge CraftingHelper) (1.9)

Last updated: 2026-09-10.

No dedicated cfg. Small loader fix, not a gameplay module. Mixin lives in **required** `mixins.aqtweaks.json` (`MixinCraftingHelperFindFiles`). Forge is always present; this is not optional. Mixin json `compatibilityLevel` is **JAVA_21**.

## Locked intent

Skip broken recipe JSON under paths containing `generated/item/spartanweaponry` and `draugr_ingot_from_block`, as well as recipes referencing any of the 40 known-missing item IDs from pack boot logs (Bibliocraft, Reliquary, Depths Update, DA, AutoOreDictConv, HammerX, Lycanites Mobs, Nether's Delight Legacy) so Forge does not dump 197 `Parsing error loading recipe` stack traces.

Do not blanket-skip unknown items via registry lookups (new unknown items must still dump so pack changes stay visible). Do not mixin extra Forge internals. Do not inject a lambda into `CraftingHelper`.

## How the parent works

Forge `CraftingHelper.findFiles(ModContainer, base, preprocessor, processor, defaultUnfoundRoot, visitAllFiles)` walks a mod jar/dir (e.g. `assets/.../recipes`) and runs `processor` on each file. Signature (remap false):

`findFiles(Lnet/minecraftforge/fml/common/ModContainer;Ljava/lang/String;Ljava/util/function/Function;Ljava/util/function/BiFunction;ZZ)Z`

Forge logs errors inside its own processor (`CraftingHelper.java:726`), so wrapping `processor.apply` in try/catch cannot prevent error spam. Files must be skipped before invoking the processor.

## Design plan

`MixinCraftingHelperFindFiles` `@ModifyVariable` on the `BiFunction` processor (`HEAD`, `argsOnly`, ordinal 0). The mixin only `return RecipeJsonSkip.wrapProcessor(processor, base)`.

`RecipeJsonSkip.wrapProcessor`:

If `processor` is null, or `base` is null, or `base` does **not** contain `/recipes`, return the original processor.

Otherwise wrap (lambda lives in Tweaks, not Forge): if `file` is a `Path` and `shouldSkip(path)` → return `Boolean.TRUE` (Forge treats that as handled) **without** calling the real processor. Else `processor.apply(root, file)`.

`RecipeJsonSkip.shouldSkip`:

1. `SKIP_CONTAINS`:
   - `generated/item/spartanweaponry` (logs once per JVM at INFO: `Skipping Metallurgy recipe JSON under {needle}`)
   - `draugr_ingot_from_block` (skips `da:draugr_ingot_from_block` with unknown type `da:crafting_shaped` without IO)
2. If the file ends with `.json`:
   - Reads UTF-8 content via `Files.readString(file, StandardCharsets.UTF_8)`. IO failure returns `false` (delegated to Forge).
   - Checks for `"<id>"` for any entry in `SKIP_ITEMS` (40 known missing items).
   - If matched, logs once per missing item ID at INFO (`Skipping recipe JSON with known-missing item {}`) via a thread-safe set and returns `true`.

Unqualified ids: a mod's own recipes may write `"item": "tape"`, which Forge resolves to `<modid>:tape`. For files under `.../assets/<modid>/recipes/`, entries of the skip list in that namespace also match the quoted bare path (`"tape"`). Without this, `bibliocraft:tapemeasure` (which reads `"tape"`) was parsed and logged a stack trace.

Also skipped: `assets/effortlessbuilding/recipes/reach_upgrade*` while `Disable EB Reach Upgrade Items` is on (replaced by the Reach I/II/III perks).

Keep the `/recipes` gate so unrelated `findFiles` walks are untouched.

## Files

- `mixin/MixinCraftingHelperFindFiles.java` (invoke-static only)
- `recipe/RecipeJsonSkip.java` (`shouldSkip`, `wrapProcessor`)

## Do not regress

- Return `Boolean.TRUE` for skips (handled), not `false` (which can look like failure).
- Do not drop the `/recipes` `base` check.
- Do not put a lambda in the mixin body.
- Do not make this mixin `required: false`; it targets Forge.
- Do not skip all unknown items dynamically via registry lookup; keep the explicit allowlist so unexpected broken recipes remain visible.

## Out of scope unless asked

- Fixing the Metallurgy generator itself
- Modifying Forge `CraftingHelper` bytecode directly

## Furnace recipes with an empty input

`FurnaceRecipeRepair.run()` is the first call in `CommonProxy.init` (after `RegistryEvent.Register<Item>`, before CraftTweaker's furnace actions and default-loader scripts). It removes every `FurnaceRecipes.getSmeltingList()` entry whose key `isEmpty()` and logs the count and the result stacks (first 10). Cause: Lycanites Mobs `ItemManager.loadItems` calls `GameRegistry.addSmelting(Block, ...)` for `propolis` and `veswax` in preInit, before the ItemBlocks exist, so the key is `Items.AIR` and `furnace.all` in `foods.zs` warned on world load.

If `lycanitesmobs` is loaded it then registers `lycanitesmobs:propolis` -> 1x `minecraft:hardened_clay` and `lycanitesmobs:veswax` -> 6x `minecraft:sugar` (0.5 xp each) by registry name, skipping a block that is missing, has no item, or already has a furnace recipe. No config, no Lycanites import. The sweep runs again, silently unless it finds something, at three later points: a client resource-reload listener registered in `ClientProxy.preInit` (before CraftTweaker's own, which is added in its `init`, so it runs first when the scripts load), `FMLLoadCompleteEvent` and `FMLServerAboutToStartEvent`. A `WARN` line names the phase if an empty entry was back (the 2026-11-27 follow-up: the first build's init sweep worked, but CraftTweaker still reported the entry on world join, and the log could not say why). CraftTweaker runs its default-loader scripts (`foods.zs`) in its own init, ahead of ours and with no ordering we can add (`before:crafttweaker` makes a mod-sort dependency cycle and crashes at boot), so `run()` is also a `LOWEST` priority `RegistryEvent.Register<Item>` handler registered in `CommonProxy.preInit`: it fires after every mod's items exist and before any init (2026-11-28 follow-up). The init pass also logs the furnace store class (LoliASM replaces it). The sweep is not unit tested: it needs `ItemStack`, which the test classpath does not bootstrap.
