# Jass counter - Plan
Status: done (not compiled, device test open) · Date: 2026-12-21

## Goal
Score keeper for Jass at the table, like the dart counter: teams, round entry with the 157 logic, Weis/Stöck, round history, target score, wins on the leaderboard.

## Scope / non-goals
- In: generic Jass counter, any number of teams and players per team, 1..n decks, resume after restart, edit/delete rounds, wins upload.
- Not now: trump multipliers, Jasstafel (Z/tally) view, Schneider/Bergpreis, onboarding tour step, in-dev flag (ships live).

## Decisions
| # | Question | Decision | Why | Date |
|---|---|---|---|---|
| 1 | Variant | Generic Jass counter | fits many house rules | 2026-12-21 |
| 2 | Teams / players | Unlimited teams, unlimited players per team | 2 decks, "twice as much terror" | 2026-12-21 |
| 3 | Team setup | Team cards; "+ Team"; each card opens the existing `PlayerSelector`; name defaults to member names, editable | reuse | 2026-12-21 |
| 4 | Team rules | Start needs ≥2 teams, ≥1 player each; a player is in one team only | leaderboard needs members | 2026-12-21 |
| 5 | Round total | Deck count in setup: round = 157 × decks, Match = 257 × decks | | 2026-12-21 |
| 6 | Input mode | Auto or free, chosen in setup | | 2026-12-21 |
| 7 | Auto mode | Once all teams but one have trick points, the last empty one is filled live with round total minus the others and labelled "auto"; typing into it makes it a normal field. "Match" on a team: it gets the Match value, all others 0 trick points | user sees it was calculated | 2026-12-21 |
| 8 | Free mode | Trick points per team typed freely, no 157 check | | 2026-12-21 |
| 9 | Weis / Stöck | Per team per round: preset buttons +20 / +50 / +100 / +150 / +200 (tap several times) plus a free value | | 2026-12-21 |
| 9b | Stöck + info | Stöck is its own toggle per team (+20); small info (i) buttons next to "Weis" and "Stöck" open a short explanation (Weis: 3 Blatt 20, 4 Blatt 50, 5 Blatt 100, 4 of a kind 100, 4 Nines 150, 4 Unders 200; Stöck: King + Ober of trump = 20) | users who don't know the rules | 2026-12-21 |
| 10 | Multipliers | None for now | user: not needed | 2026-12-21 |
| 11 | Target | Setup presets 1000 / 1500 / 2500 / 3000 + free value | | 2026-12-21 |
| 12 | Game end | Checked after a round is saved: a team ≥ target → highest total wins; tie at the top → play on. Editing/deleting that round reopens the game | | 2026-12-21 |
| 13 | Display | Large total per team + list of all rounds | | 2026-12-21 |
| 14 | Extras | Edit/delete any round, resume after restart, leaderboard | | 2026-12-21 |
| 15 | Leaderboard | Wins: every member of the winning team +1 (like `FOUR_IN_A_ROW`) | | 2026-12-21 |
| 16 | Release order | Server first: new `JASS_COUNTER` handed over via `SchneaggchatV3server/Todo.md`, server deployed before this app version ships | | 2026-12-21 |
| 16b | One-player-one-team | Picking players for a team removes them from other teams; each team card has its own picker instance (`koinViewModel(key = "jass_team_<id>")`) | keeps every team's selection | 2026-12-21 |
| 17 | Launch | Live, no tour step | | 2026-12-21 |

## Reuse
- `games/presentation/PlayerSelector/PlayerSelectorScreen.kt:60` `PlayerSelector` - members of one team (friends + local players).
- `games/presentation/GameSaveSession.kt:21` - resume after restart (`persist(snapshot)` without difficulty).
- `games/presentation/HighscoreUploadController.kt:60` `offer(MEDIUM, winners to 1)` - wins upload; local players are skipped by it.
- `games/presentation/GameOverOverlay.kt`, `GameOptionSwitchRow.kt` - game over + setup switches.
- `games/domain/GamePlayer.kt` - team members.
- New: none outside `jasscounter/`; team setup stays Jass-specific until a second game needs free teams.

## Design
- `games/domain/jasscounter/JassRules.kt`: `ROUND_POINTS_PER_DECK = 157`, `MATCH_POINTS_PER_DECK = 257`, `WEIS_PRESETS = [20, 50, 100, 150, 200]`, target presets.
- `games/domain/jasscounter/JassGame.kt` (pure Kotlin, no Compose):
  - `JassConfig(decks, target, inputMode: AUTO|FREE)`, `JassTeam(name, players: List<GamePlayer>)`, `JassTeamRound(trickPoints, weisPoints, hasStoeck, isMatch)`, `JassRound(entries: List<JassTeamRound>)` (index = team index).
  - functions: `roundTotal(config)`, `matchPoints(config)`, `autoFill(entries)` (rest for the single empty team), `teamTotals(rounds)`, `winnerIndex(totals, target)` (null on none or top tie).
- `games/presentation/jasscounter/`: `JassCounterState.kt` (State, Action, UI rows), `JassCounterViewModel.kt` (setup, round add/edit/delete, game over, upload, save), `JassCounterSnapshot.kt` (@Serializable config + teams + rounds, version 1; totals derived), `JassRoundDraft.kt` (typed round, auto fill, parsing), `JassCounterScreen.kt` (Root/Screen, dialogs), `JassSetupContent.kt` (teams, decks, target, input mode), `JassGameContent.kt` (scoreboard + history), `JassRoundSheet.kt` (round entry/edit sheet, Weis/Stöck info dialogs).
- `GameId.JASS_COUNTER(sharedDevice = true)` in `games/domain/Highscore.kt`, leaderboard `WIN_COUNT`, `BoardAxis.NONE`, board `MEDIUM` (added to the `UNDERCOVER, TIC_TAC_TOE, FOUR_IN_A_ROW` branch).
- Server (handover only): `JASS_COUNTER` with `sumsWins = true`, `maxScore = 1`, `countsForGlobalRanking = false`, `higherScoreWins = true`; score always 1, timeMillis 0, difficulty MEDIUM.

## Compatibility + migration
- New game, no old data. Snapshot version 1.
- Old clients never see `JASS_COUNTER` (global ranking off). Server agent confirms nothing else lists game ids to old clients.
- Upload to a server without `JASS_COUNTER` fails -> server deploy first (decision 16).

## Security + privacy
- Upload uses the existing highscore endpoint; only friends with an account are uploaded, local player names stay on the device.

## Steps
1. [x] Domain + GameId + server handover - `JassRules.kt`, `JassGame.kt`, `Highscore.kt`, `SchneaggchatV3server/Todo.md` - compile JVM - review.
2. [x] ViewModel + state + snapshot + DI - `JassCounterState.kt`, `JassCounterViewModel.kt`, `JassCounterSnapshot.kt`, `di/Modules.kt` - compile - review.
3. [x] Setup UI + strings - `JassCounterScreen.kt`, `JassSetupContent.kt`, `strings.xml` en/de/it - compile, contrast check - review.
4. [x] Round sheet + scoreboard/history - `JassRoundSheet.kt`, `JassCounterScreen.kt`, `strings.xml` en/de/it - compile, contrast check - review.
5. [x] Wiring - `Route.kt`, `NavigationState.kt` (subclass + nav bar hidden like DartCounter), `App.kt`, `GameSelectorViewModel.kt` + README changelog - compile - review, user tests on device.

## Done criteria + verification
- Compiles (JVM + Android). User plays a game on device: 2 and 3 teams, auto fill, Match, Weis presets, edit/delete round, app kill + resume, game end, upload (after server deploy).

## Open points
- Server contract (server session, commit c0cdd51 on beta): 403 for non-friends, so only you + friends are uploaded (picker only offers those).
- Chat game links: key `jasscounter` added in `sharedUi/text/ComboAnnotationSources.kt`.
