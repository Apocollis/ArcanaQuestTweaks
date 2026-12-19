# Questing (Better Questing)

Better Questing Unofficial 4.3.2 and BQUTweaker have no Game Stages support. Tweaks adds one task type so a quest can ask for a stage.

## Game Stage task (`aqtweaks:gamestage`)

- **What it does:** completes for a player who holds the named stage (`AqGameStages.hasStage`, the same check as [gamestages.md](gamestages.md)). Checked on BQ's task tick and on `detect`, so a player picks it up within a few seconds of logging in or opening the quest.
- **One stage per task.** "All of several stages" is several of these tasks in one quest (BQ requires all tasks). There is no "any of".
- **Stage names** are trimmed and lowercased (`StageNames`, tested). The editor field takes the name as typed.
- **Progress** is a set of completed player uuids saved through `writeProgressToNBT` (the `TaskCheckbox` pattern). Stages are not revoked in this pack, so a completed task stays complete.
- **Editor:** in the BQ quest editor add a task, pick "Game Stage", open its editor, type the stage and press Back (sends the quest edit packet as BQ's own editors do).
- **Registration:** `FactoryTaskGameStage.register()` in `CommonProxy.init`, gated on `betterquesting` and `gamestages`, on both sides.
- **Portability:** a quest file naming `aqtweaks:gamestage` does not load without Tweaks. Fine for the pack.

Files: `questing/TaskGameStage`, `FactoryTaskGameStage`, `StageNames`, `questing/client/PanelTaskGameStage`, `GuiEditTaskGameStage`; lang keys `aqtweaks.task.gamestage.*`. Compile: BQ jar in `libs/`, `lwjgl_util` compile-only.

## Do not regress
- `TaskGameStage` must not construct or return client screens itself; it calls `client/TaskGameStageGuis`. Returning a `GuiEditTaskGameStage` as a `GuiScreen` makes the verifier load `GuiScreen` when `TaskGameStage` loads, which crashes a dedicated server (`NoClassDefFoundError: net/minecraft/client/gui/GuiScreen`, 2026-12-16).
- The BQ-importing classes are only constructed behind the `CommonProxy` gate.
- Keep the editor's save packet the same shape as BQ's (`questID`, `config`, `action` 0).
