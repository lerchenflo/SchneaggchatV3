# Solo Snail Rush - Plan
Status: done · Date: 2026-12-28 · To-do: solo part of `game-109` (`todo/games.md`)

Paths: `C/` = `composeApp/src/commonMain/kotlin/org/lerchenflo/schneaggchatv3mp/`, `R/` = `C/games/presentation/live/runner/`, `D/` = `C/games/domain/live/runner/`, `S/` = the server's `games/live/runner/`.

## Goal
Snail Rush alone, without a lobby and without internet: run, dodge, collect, first crash ends it, beat the high score.

## Scope / non-goals
- In: own card in the games list, run on 3 lanes, pause, game over with high scores, server accepts the scores.
- Not in: other snails, pushing, slime, choices before the run, saved runs, tour step, sound, `game-112`, Vori texts.
- The online game stays exactly as it is.

## Decisions
| # | Question | Decision | Date |
|---|---|---|---|
| 1 | Who builds it | This session; server part goes to the running server session | 2026-12-28 |
| 2 | Run ends | First crash. A shield still saves once | 2026-12-28 |
| 3 | Others on the road | Nobody | 2026-12-28 |
| 4 | Rules | Always 3 lanes, fixed. Own speed since 2026-12-31: starts at 13 m/s, 26 m/s after 1.5 min, then faster and faster without a top speed, so no run lasts forever. The patterns stay as hard as with NORMAL. Online matches keep their speeds. No old high scores to care for | 2026-12-28, changed 2026-12-31 |
| 5 | Track | Built on the phone, works offline | 2026-12-28 |
| 6 | Score | 1 per metre + 10 per coin, double points item doubles coins | 2026-12-28 |
| 7 | Leaving | App in the background pauses, short countdown to go on. Leaving the screen ends the run without a score, nothing saved | 2026-12-28 |
| 8 | Tour step | No | 2026-12-28 |
| 9 | Checksum test | Also in the app, for all 5 shared files | 2026-12-28 |
| 10 | Way of working | `games/` in one go; everything outside it stops for a diff review; then push app to `main`, server to `beta` | 2026-12-28 |
| 11 | Open local files | versionCode 50, Gradle memory and the E2E plan are pushed too, own commits | 2026-12-28 |

Follows from these: items are magnet, shield, high jump, propeller, double points (slime and strong push need others). Bumping into the side of a truck only slows down, as online.

## Reuse
- `RunnerRace`, `OwnRun`, `RunnerBody`, `TrackWindow` (`D/`): as they are. `RunnerRace` only needs a `RunnerMatch` and somebody who answers its moves.
- `RunnerScene`, steering, `RunnerEffects`, `StartCountdown`, `RaceCover`, `No3dMessage`, `HideSystemBars`: as they are, or a small parameter.
- `GameStartOverlay`, `GamePauseOverlay`, `GameOverOverlay`, `GameScoreSubmitter`: as in every single game. Scores made offline are sent later by the offline queue.
- `S/RunnerTrack.kt`, `S/RunnerPatterns.kt`: copied unchanged, then shared files like the other three.
- Not reused: `RunnerLiveViewModel` and `RunnerLiveScreen`, they are about lobby, watching and results.

## Design
- `SoloMatch` (new, `D/`): takes the place of the server for one runner. Builds the track ahead, answers crash, slip, coins and items, and hands out a new `RunnerMatch` each time. Points mode, one life, no drawing, no clock of its own.
- `SoloSpeed` (in `SoloMatch.kt`): the speed of the solo run, a `SpeedCurve` like the three of the lobby, but with an infinite top speed and unknown to the lobby and the server. `RunnerRace` runs in steps of at most 0.75 m then, so nothing is skipped at any speed.
- `SnailRushViewModel`: keeps the race, a clock that stands still in a pause, and sends the score once at the end.
- `SnailRushScreen`: the 3D picture with points, metres, coins, running effects and a pause button; start, pause and game over on top. A play online button on the start screen, as in Schneagg Rodeo.
- `RunnerScene` gets a way to stand still, otherwise its clock drifts on for a moment in a pause.
- `GameId.SNAIL_RUSH`, one board (`MEDIUM`, `BoardAxis.NONE`), points first, run time (without pauses and countdown) as tiebreaker.

## Server (handed to the server session)
- `Game` gets `SNAIL_RUSH`: higher score wins, counts for the global ranking. Limits: at first at most 26 points per second from metres, since 2026-12-31 more and more (56 after 5 min, on average over the run 35 by then), which the limit below still has room for; coins with magnet and double points up to about 390 per second for a moment. Suggestion: `maxPointsPerSecond = 450`, `maxScore = 2_000_000`.
- `RunnerSharedFilesTest`: add `RunnerTrack` and `RunnerPatterns`; the checksum has to leave out `import` lines as well as `package`, their imports name the package. Same rule and same sums in the app.
- Push to `beta`.

## Compatibility + migration
- No database change, no migration, no new frames. Released apps are not touched.
- An older server refuses the unknown game id, so the server has to be live before an app release.

## Security + privacy
- Same endpoint and rights as every single game, the player comes from the login. A score made on the phone can be faked, as in the other single games; the limits above only stop absurd ones.

## Steps
1. **Server session**: hand over the part above, compare checksums and the game id with its answer.
2. **`games/`, rules** (one go): `RunnerTrack.kt`, `RunnerPatterns.kt`, `Random.chance`, `SoloMatch.kt`, `Highscore.kt`.
3. **`games/`, screen** (same go): `SnailRushViewModel.kt`, `SnailRushScreen.kt`, `SnailRushState.kt`, small parameters in `RunnerScene.kt` / `RunnerHud.kt`, card and icon in `GameScreenElement.kt` / `GameSelectorScreen.kt`.
4. **Outside, wiring** (review): `Route.kt`, `NavigationState.kt` (polymorphic module, `gameRoutes`), `App.kt`, `Modules.kt`, `ComboAnnotationSources.kt`.
5. **Outside, texts** (review): `strings.xml` in en / de / it, README changelog, to-do `game-109`, `RunnerSharedFilesTest` in `jvmTest`.
6. Compile desktop, Android and iOS once, run only the checksum test. Then commit and push.

Risk: the runner files are shared with the online game, so changes there only add parameters with defaults. Rollback: revert the commits, nothing is stored.

## Done criteria + verification
- Compiles on all three platforms, checksums equal on both sides.
- On a phone (user): run, crash, shield, propeller, pause and going on, app in the background, no internet, score shows up in the list.

## Open points
None.
