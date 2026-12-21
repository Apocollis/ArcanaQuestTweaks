# Somnia module (1.9)

Last updated: 2026-11-20.

Optional mixin layer if Somnia Refreshed is present (`mixins.aqtweaks.somnia.json`, `required: false`).
Configured via `config/arcanaquesttweaks/aqtweaks_somnia.cfg`.

## Locked intent

1. **Chunk Light Bottleneck Optimization**: Eliminate the server tick performance bottleneck caused by Somnia Refreshed's ASM light checks interacting with Depths Update's expanded chunk height (Y = -64 to 320).
   - Ensure `chunk.checkLight()` is never invoked more than once per tick for any given chunk.
   - When sleep is active, respect `disableMoodSoundAndLightCheck`.
   - When awake, prioritize backlogged chunks (`queuedLightChecks < 4096`) within player proximity ($\le 2$ chunks / ~32 blocks) to drain every tick so village houses and immediate surroundings relight within seconds without requiring a torch.
   - A chunk with `!isLightPopulated()` gets `checkLight` every tick. That first pass is what lets `PlayerChunkMap` send the chunk. It is not throttled and not skipped when Chunk Steward reports busy.
   - For chunks that are already light-populated, and are either more than 2 chunks from an awake player or whose lighting queue is idle (`>= 4096`), throttle `checkLight` to once every 20 ticks (1s) round-robin, and skip that re-check only when `StewardPacing.shouldPauseOptionalWork()` is true. That is now behind 20 TPS (`loadFactor < 1`), or generating with average headroom under 4 ms. At 20 TPS with at least 4 ms of headroom the re-check runs on its turn while chunks trickle in. This does not gate the first pass.
2. **3-Tier SMP Sleep System**:
   - **Case A (100% Sleeping)**: Full fast-forward simulation. All world, tile, entity, and player ticks accelerate together.
   - **Case B (50%–99% Sleeping)**: Time-only fast-forward. Vanilla `WorldServer.tick` already ran (`+1` world time, one fatigue recover). Tweaks adds `(caseBTimeMultiplier - 1)` extra time and fatigue so default `2.0` is **double per world tick**, not triple. Awake players and mobs stay at 20 TPS; no extra entity/tile ticks.
   - **Case C (<50% Sleeping)**: Normal daylight cycle (no time acceleration). Sleeping players rest in bed and recover fatigue slowly at 10 points per in-game hour.
3. **Calibrated Fatigue Recovery**:
   - 1 in-game hour = 1,000 ticks.
   - 10 points of fatigue recovered per in-game hour (0.01 per tick) across all sleep states, configurable via `fatigueRecoveredPerHour` (default 10.0).
   - Explicitly overrides and ignores Somnia's parent `fatigueReplenishRate`, `fasterWorldTime`, and `fasterWorldTimeMultiplier`.
4. **Morpheus-Style Notifications**:
   - Bed enter: `<Player> is now sleeping. [<sleeping>/<total> (<pct>%)]`
   - Sleep activation: `[Somnia] 1/1 (100%) of players are sleeping! Fast-forwarding the night...` (live non-spectator count, not the cfg threshold; fires when entering `SomniaState.ACTIVE`, and re-announces if sleepers drop below the threshold and re-cross)
   - Premature bed exit: `<Player> has left their bed. [<sleeping>/<total> (<pct>%)]`
   - Morning wakeup: suppressed to prevent spam.
5. **Rest on Beds & Hammocks When Not Tired**:
   - When Somnia refuses sleep because the player is not tired (`fatigue < fatigueSleepy`, producing `OTHER_PROBLEM`) or the time is not right (`NOT_POSSIBLE_NOW`), the player is mounted in a sitting posture on an invisible `EntityBedSeat`.
   - `EntityBedSeat.isValidBedOrHammockBlock` accepts blocks where `block.isBed(...)` is true or whose class name contains `BlockHammock`, `BlockSleepingBag`, or `BlockBase`, supporting vanilla beds (`+0.52`), Comforts hammocks (`+0.35`), and Comforts sleeping bags (`+0.20`).
   - Does not trigger sleeping, time acceleration, or sleep notifications. Player is mounted (`isRiding()`), which qualifies for Comfort homestead resting bonuses.
   - Sneak dismounts cleanly, block break or player logout destroys the seat entity.
   - **One message:** Somnia's "You're not tired yet" action-bar line and vanilla's "Press SHIFT to dismount" used to draw over each other. `mixin/somnia/MixinNetHandlerPlayClientBedSeat` (early json, client) shows `aqtweaks.somnia.resting` ("You're not tired yet. Press SHIFT to get up.") instead of the vanilla hint when the vehicle is `EntityBedSeat` (matched by class name); `somnia/client/RestMessageHandler` cancels Somnia's own `somnia.status.cooldown` action-bar message while this option is on, except when armor blocks sleep (no seat follows). Other mounts keep vanilla's hint.
   - Respects Somnia's armor sleeping rule (will not sit if `sleepWithArmor` is disabled and armor is equipped).
6. **Skills while resting (client, needs Reskillable):**
   - `somnia/client/SleepSkillsHandler` (registered in `ClientProxy.init` with the other Reskillable client code) adds a **Skills** button on the vanilla sleep screen (`GuiSleepMP`, button id 9157). It opens Reskillable's `GuiSkills`. **Layout (2026-12-20):** Skills and the vanilla Leave Bed button (id 1) sit side by side on the bottom row (`height - 40`), both 200 x 20, centred as a group with an 8 px gap (Skills at `width / 2 - 204`, Leave Bed at `width / 2 + 4`). The handler's `InitGuiEvent.Post` runs at LOWEST priority so it can **remove Quark's Emotes buttons** (the toggle, id 1800, and every `GuiButtonEmote`; Quark adds them to every `GuiChat`, which the sleep screen is, and the emote grid can still be open from the normal chat) on this screen only, while `Sleep Skills Button` is on; the normal chat keeps them. **Chat cap:** the sleep screen shows the normal HUD chat at its focused height, so `RenderGameOverlayEvent.Pre` for `CHAT` lowers `gameSettings.chatHeightFocused` for that one pass (`Post` and a client tick restore it, the saved option never changes) so the history's top edge stays below the reminder line (`CHAT_TOP` 58 in scaled pixels, lines that fit = `(height - 40 - 58) / (9 * chatScale)`); older lines stay reachable by scrolling.
   - **Reminder line:** while resting (`isPlayerSleeping()` or riding `EntityBedSeat`, not creative) it shows "You can afford a skill level." when an enabled skill with a level button is not capped and `experienceLevel >= PlayerSkillInfo.getLevelUpCost()` (the test Reskillable's level-up button uses, with `ConfigHandler.enableLevelUp`), and "You have unspent skill points." when any enabled skill has points. Checked once a second. It draws on the sleep screen directly under Somnia's timer at the top left (clear of the chat history), and over the hotbar with the Skills key name while sitting on a bed seat (which has no screen; Reskillable's own key opens the screen there).
   - **Screen handover:** `Minecraft.runTick` reopens `GuiSleepMP` whenever the player is asleep and no screen is open, so closing the skills screen returns to the sleep screen with no code. Vanilla closes the sleep screen on waking only if it is the current screen, so the handler closes a Reskillable screen it opened when the player stops resting. A Reskillable screen opened some other way is left alone.
   - **Still asleep, single player pauses:** the screen is client only, so the player stays asleep for Somnia's sleep count and the Case A/B/C logic while it is open (`isPlayerSleeping` is server state, and Somnia's sleep clock overlay keeps drawing). Vanilla `GuiScreen.doesGuiPauseGame` is true and Reskillable's screens do not override it, so in a single-player world not opened to LAN the game pauses while the screen is open and the night resumes when it closes. That is accepted (a single-player sleeper is always Case A, so the night passes quickly anyway). Servers and LAN worlds never pause. A mixin that kept time moving was built and removed on 2026-12-18; see the changelog if it is ever wanted.
7. **Tiredness notice (server):** `SleepyNoticeHandler` (registered by `SomniaSleepHandler.init`) checks each player once a second (`PlayerTickEvent` END, from 2 s after joining). The tier is the highest active of `somnia:sleepy` (1), `somnia:exhausted` (2), `somnia:fading` (3). When it rises above the tier already announced, one action-bar line is sent (`aqtweaks.somnia.notice.<tier>`), and a player who logs in already tired gets the line for their tier once (the record is dropped on logout). The announced tier is lowered only after 5 checks in a row below it, so Somnia refreshing or briefly dropping an effect does not repeat the line. The longer `.slow` variant ("Your stamina will recover more slowly until you rest") is used only when `StaminaRegenPace` really slows that tier: `Regen Pace` `Enable State Regen` on, `Enable Somnia Fatigue Regen Slowdown` on and that tier's multiplier above 1.0 ([stamina.md](stamina.md)).

## How the parent works

- Somnia Refreshed (`Somnia-1.0.1.jar`) redirects `Chunk.onTick` to `SomniaUtil.chunkLightCheck`.
- In `ServerTickHandler.tickStart()`, Somnia queries `SomniaState.getState(this)` and runs `doMultipliedTicking()` when `ACTIVE`.
- `SomniaState.getState()` natively required 100% sleeping and included spectators.
- In `doMultipliedTicking()`, Somnia called `doMultipliedServerTicking()` in a multiplied loop, ticking world entities and tiles at super-speed.

## Design plan

- `MixinSomniaUtil` (@Overwrite) delegates to `SomniaOptimizationHandler.chunkLightCheck(chunk)`.
- `MixinSomniaState` (@Overwrite) delegates to `SomniaSleepHandler.getState(handler)` to filter spectators, evaluate the 50% threshold, route to `ACTIVE` vs `WAITING_PLAYERS`, and broadcast activation.
- `MixinServerTickHandler` (@Inject at HEAD of `doMultipliedTicking`) intercepts multiplied ticking. During Case B, it steps `worldServer.setWorldTime` by `(caseBTimeMultiplier - 1)` (vanilla world tick already applied `+1`), recovers that extra fatigue on sleepers, syncs `SPacketTimeUpdate`, and cancels the full entity/world tick loop. During Case A (100% sleeping), it lets normal multiplied ticking proceed.
- `SomniaSleepHandler` listens to Forge `PlayerTickEvent`, `PlayerWakeUpEvent`, `PlayerLoggedOutEvent`, and `PlayerChangedDimensionEvent` for Morpheus chat notifications and state tracking.
- `SomniaSleepHandler.onPlayerSleepInBed` (`@SubscribeEvent(priority = EventPriority.LOWEST)`): intercepts `PlayerSleepInBedEvent` after Somnia's own lowest handler; when result is `NOT_POSSIBLE_NOW` or `OTHER_PROBLEM` (with Somnia fatigue active and player not tired), mounts `EntityBedSeat` on the head block.
- Missing Somnia jar → mixin config skipped gracefully (`required: false`).

## Files

| Piece | Role |
| --- | --- |
| `somnia/SomniaOptimizationHandler.java` | Core lighting check optimization, duplicate tracker, sleep check, and proximity-priority awake drain (paced via `StewardPacing` when Chunk Steward is present) |
| `somnia/SomniaSleepHandler.java` | 3-tier sleep state logic, Case B time advancement & fatigue recovery, Morpheus notifications, and bed/hammock seat mounting on non-tired sleep refusal |
| `somnia/client/SleepSkillsHandler.java` | Skills button and reminder line on the sleep screen and bed seat |
| `somnia/SleepyNoticeHandler.java` | One-time action-bar line per Somnia fatigue tier, and at login |
| `somnia/EntityBedSeat.java` | Invisible, non-colliding mount entity positioned on beds, hammocks, or sleeping bags; auto-despawns when riderless or block removed |
| `somnia/client/RenderBedSeat.java` | Client no-op renderer for `EntityBedSeat` |
| `mixin/somnia/MixinSomniaUtil.java` | `@Overwrite SomniaUtil.chunkLightCheck` |
| `mixin/somnia/MixinSomniaState.java` | `@Overwrite SomniaState.getState` |
| `mixin/somnia/MixinServerTickHandler.java` | `@Inject doMultipliedTicking` to handle Case B time-only advancement |
| `mixin/vanilla/AccessorChunk.java` | Direct accessor for `queuedLightChecks` (`field_76649_t`) on `Chunk` |
| `mixins.aqtweaks.somnia.json` | Optional late mixin config (`required: false`) |
| `mixins.aqtweaks.vanilla.json` | Required late mixin config for vanilla accessors/mixins |

## Live config (`config/arcanaquesttweaks/aqtweaks_somnia.cfg`)

| Key | Default | Type | Description |
| --- | --- | --- | --- |
| `Enable Somnia Module` | `true` | boolean | Master toggle for AQTweaks Somnia enhancements |
| `Sleep Percentage Threshold` | `0.50` | double | Percentage of non-spectator players required to activate fast-forward (0.01 - 1.0) |
| `Case B Partial Sleep Time Multiplier` | `2.0` | double | Total world-time / sleeper-fatigue rate vs one vanilla world tick during Case B (Tweaks extra = multiplier − 1) |
| `Fatigue Recovered Per In-Game Hour` | `10.0` | double | Fatigue points recovered per in-game hour (1,000 ticks) in bed |
| `Enable Sleep Notifications` | `true` | boolean | Morpheus-style chat notifications |
| `Rest on Beds When Not Tired` | `true` | boolean | Sit on beds, hammocks, and sleeping bags when Somnia detects player is not tired enough to sleep |
| `Announce Sleepiness` | `true` | boolean | One action-bar line per fatigue tier, and once at login if already tired |
| `Sleep Skills Button` | `true` | boolean | Client. Skills button on the sleep screen (needs Reskillable) |
| `Sleep Skills Reminder` | `true` | boolean | Client. Reminder line when a level is affordable or points are unspent |

## Cross-module integrations

- **Stamina regen:** while the player has `somnia:sleepy`, `somnia:exhausted` or `somnia:fading`, `StaminaRegenPace` multiplies every refill interval (x1.5 / x3 / x8 by default). Spec and config: [stamina.md](stamina.md) (Regen pace).

- **Comfort Rest Pose & Debuffs:** Mounting `EntityBedSeat` satisfies `isRiding()`, granting the Comfort `sitting` bonus (`+3.0`), while actually sleeping in bed grants `lying` (`+5.0`); Somnia's tiredness debuffs (`sleepy`, `exhausted`, `fading`) apply Comfort penalties ([comfort.md](comfort.md)).
- **Player Homes:** Waking from a bed (`PlayerWakeUpEvent`) registers or refreshes the bed-anchored Home (`HomeEvents`, [comfort.md#player-homes](comfort.md#player-homes)).
- **Warp Cleansing:** Sleeping at least `Sleep Minimum Hours` (`5` h / `5000` ticks) cleanses `-1` sticky warp and credits Case B `uncovered` sleep ticks (the extra skipped ticks minus 1) to `ComfortSystemHandler.applyAcceleratedWarpCleanse` for accelerated temporary warp cleansing ([thaumcraft.md](thaumcraft.md)).
- **Off-thread Wake Camera Fix:** `MixinMinecraftMouseGrab` marshals Somnia's off-thread `displayGuiScreen(null)` wake call back to the client thread so cursor grab resumes immediately ([minemenu.md](minemenu.md)).

## Do not regress

- Do not put Somnia mixins in **required** `mixins.aqtweaks.json`.
- Do not add `@Mod required-after:somnia`.
- Do not import Somnia classes in `ArcanaQuestTweaksConfig` or always-on event handlers.
- Do not disable Somnia's daytime / anytime sleep capability (`SleepingTimeCheckEvent` remains untouched).
- Do not check `queuedLightChecks > 0` directly for backlogs (4096 is idle). Do not use `queuedLightChecks < 4096` as an uncapped global flush every tick across all loaded chunks.
- Do not throttle or `shouldPauseOptionalWork`-skip a chunk with `!isLightPopulated()`. That first pass is required before the chunk can be sent. The 20-tick throttle and the busy skip are only for already light-populated re-checks. `DeferredRelight` retries emitter flood-fills after that and may stay paced.

## Verify

1. Build succeeds with `options.release = 21` via `build_gradle.ps1`.
2. Spark profile confirms `SomniaUtil.chunkLightCheck` stays small while flying awake. With Chunk Steward generating, fresh terrain appears continuously ahead of the player at 20 TPS. Chunks do not stay invisible and then fill in together after movement stops. Already light-populated distant chunks still wait out the 20-tick throttle. They skip a turn only when the server is behind, or when generation has left under 4 ms of headroom.
3. Sleeping with 100% players in bed runs Case A full acceleration.
4. Sleeping with $\ge 50\%$ but $< 100\%$ players in bed runs Case B: world time `+2` and sleeper fatigue `2 × (fatigueRecoveredPerHour / 1000)` per world tick; awake players stay at 20 TPS (no extra entity/tile ticks).
5. Sleeping with $< 50\%$ players in bed runs Case C (time does not speed up, resting in bed clears 10 fatigue per in-game hour).
6. Chat: bed enter `[sleeping/total (pct%)]`; activation uses the same live count (solo `1/1 (100%)`, not cfg `50%`); early bed leave `[sleeping/total (pct%)]`.
