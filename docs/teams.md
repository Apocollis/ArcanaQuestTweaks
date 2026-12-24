# FTB teams: friendly fire, team relations, notices

Package `com.apocollis.aqtweaks.ftb`; mixin `mixin/ftb/MixinForgeTeam` (`mixins.aqtweaks.ftb.json`, `required: false`, `defaultRequire` 0); config `aqtweaks_teams.cfg`. Compiled against **FTB Library 5.4.7.2** (`libs/`); everything is skipped when `ftblib` is absent. FTB Utilities is not needed to compile; its team Settings group `ftbutilities` is used for the rows when it is loaded. `TeamsModule` registers the handlers (only when FTB Library is loaded); `TeamLevels` holds the value lists for the team setting rows (names and wording come from the lang file). Tweaks declares `before:ftblib` so its handler exists when FTBLib posts `FTBLibPreInitRegistryEvent` (the Relations team action is registered there).

## How FTB models relations (read from the jars)
Relations are per player, per team: `ForgeTeam.players` maps a player to the status that team gave him. Order: ENEMY < NONE < INVITED < ALLY < MEMBER < MOD < OWNER. Every check (`isAlly`, `isEnemy`, `hasStatus`, `getHighestStatus`, FTBU claims) calls the private `ForgeTeam.getSetStatus`; `setStatus` fires no event. FTBLib's config screen (`FTBLibAPI.editServerConfig`) is reused for all our screens, so no client code is needed.

## Friendly fire (`FriendlyFireRules`, `FriendlyFireHandler`)
Team setting **Required Level for Damaging Players** (group `ftbutilities`, key `damage_players`), values **None** (default), **Ally**, **Member**. Read it as a protection level: None protects Ally and Member, Ally protects Member, Member protects nobody. Owner and Mod count as Member. Strangers and enemies are never blocked here (normal PvP rules decide).
A `LivingAttackEvent` (HIGH) on the server cancels damage when the real attacker (`getTrueSource`, so arrows, potions and spells count) and the victim are real players. The victim's team judges the attacker, and the attacker's team judges the victim (ally protection works in both directions); if either team's own setting protects, the hit is cancelled. **Enemy in either direction removes all protection.** The attacker gets an action-bar line "Friendly fire is off for <team>" at most once per 15 seconds, switchable per player ("Show Friendly Fire Messages" on the FTB player settings screen, group Arcana Quest Tweaks).

## Team relations (`RelationRules`, `RelationHooks`, `RelationsAction`, `AqTeamData`)
Each team keeps a directed level toward every other team: **None, Ally, Enemy** (team data `aqtweaks_teams`, saved in the team NBT). The state of a pair is computed from both sides: Ally + Ally = **Allied**; Ally + None = **Ally request sent / received** (no powers; never expires; pressing Ally on a request accepts it); Enemy from either side = **Enemy** for both (`Mutual Enemy` off keeps it one-way). The mixin on the return of `getSetStatus` applies it to every check: Enemy beats Ally (including a hand-made player Ally, which stays stored and returns when the player leaves the enemy team); an alliance lifts a stranger or invited player to Ally but never overrides a hand-made Enemy; members, mods and the owner of the checking team are untouched. FTB's own per-player Allies and Enemies screens still work and stay instant and one-way.
The team action **Relations** opens FTBLib's config screen: group *Your team toward other teams* (one None / Ally / Enemy row per other player team with the state in plain words; read-only below the change level) and group *Other teams toward you* (read-only: team relations other teams set toward the viewer's team, and hand-made entries other teams hold for the viewer himself; entries about teammates are never sent). The team setting **Required Level for Changing Team Relations** (`change_relations`: Owner, **Mod** default, Member) decides who may edit; the server re-checks on save. Moderators can open the Settings screen and so can change this row (FTBLib limit, accepted). Deleting a team purges its relations from every other team.

## Notices (`NoticeRules`, `NoticeStore`, `NoticeService`)
Only the affected player is told, on the action bar, with the team name only: "Team Red marked you as an Ally", "... as an Enemy", "... removed you from its list"; for team changes every member of the target team: "Team Red wants to ally with your team", "You are now allied with Team Red", "Team Red marked your team as an Enemy", "... withdrew its ally request", "... ended the alliance", "... no longer lists your team as an Enemy". Entries are kept in a world saved data (`aqtweaks_team_notices`) per player, so offline players see them on login (after 5 s, one line every 3.5 s). Each entry remembers what the player was last told, so a change undone before delivery shows nothing and repeats collapse to the latest. Teammates are not told about hand-made entries. Per-player switch "Show Team Relation Notices".

## Config (`aqtweaks_teams.cfg`)
| Key | Default | Meaning |
| --- | --- | --- |
| `Enable Team Friendly Fire Protection` | true | Master switch for the hook and the settings row |
| `Enable Team Relations` | true | Master switch for the `getSetStatus` hook, the Relations action and its setting row |
| `Mutual Enemy` | true | Enemy set by one team applies to both |
| `Team Relation Notices` | true | Master switch for the action-bar notices |

## Risks and checks
- The mixin targets a private FTBLib method (5.4.7.2). With another FTBLib version it logs and the relations layer and the notices stay off (`defaultRequire` 0); the friendly fire handler needs no mixin.
- A cancelled `LivingAttackEvent` stops damage, not effects a mod applies directly.
- Verify with two accounts: default team (members cannot hit each other, line shows once per 15 s), setting Member (they can), Ally request both ways, Enemy overriding a hand-made Ally, notices while offline, the Relations screen contents, restart persistence.
