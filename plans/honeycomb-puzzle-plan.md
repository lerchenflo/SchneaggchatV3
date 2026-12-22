# Honeycomb puzzle / Wabenrätsel – plan

Decisions: user, 2026-12-09 (interview). UI design left to Claude, theme colored.

## Rules

- Hex board, split into areas. An area of n cells (n = 1..5) holds every number 1..n exactly once.
- Two touching cells never hold the same number (also across areas).
- Some numbers are given; the player fills the rest. Every puzzle has exactly one solution.

## Decisions

| Topic | Decision |
|---|---|
| Puzzles | Endless random, generated on the device, exactly one solution. No daily puzzle. |
| Difficulty | 3 levels (`GameDifficulty` LOW / MEDIUM / HIGH): board size, largest area, share of given numbers |
| Aids | Conflicts marked live, hint button, undo |
| Notes | Two note kinds besides the number itself: **maybe** (several candidates per cell, small numbers) and **not here** (red, crossed small numbers). Both toggle per number. |
| Several cells | Dragging one finger selects cells, a new drag adds more, a tap selects only one; two fingers zoom and move the board. "Maybe", "not here" and clear work on all selected cells, a number only on a single one. A note is set in all of them first and removed once all have it; filled cells and too small areas are skipped (user, 2026-12-22) |
| Score | Time leaderboard per difficulty; every hint adds 30 s to the final time |
| Save | Unfinished puzzle is saved and resumed (board, entries, both note kinds, timer, hints used, undo stack not saved) |
| Names | EN "Honeycomb puzzle", DE "Wabenrätsel", IT "Puzzle a nido d'ape" |
| Tour | No tour step |

## Difficulty table (built 2026-12-09, tune by play test)

| Level | Board | Cells | Numbers | Given numbers |
|---|---|---|---|---|
| LOW | hexagon, radius 2 | 19 | 1-4 | at least 45 % |
| MEDIUM | hexagon, radius 4 | 61 | 1-5 | at least 30 % |
| HIGH | hexagon, radius 5 | 91 | 1-5 | only what uniqueness needs |

Only 1-3 on Easy is impossible: touching hex cells form triangles, so 3 numbers force one fixed pattern.

## Status (2026-12-09)

Built: domain, view model, screen, route, game list entry, leaderboard (`GameId.HONEYCOMB`, `ScoreKind.TIME_RACE`: score 0, time incl. 30 s per hint). Server hand-over sent to the server session 2026-12-09 (score 0 instead of 1 below); its contract reply is open. The Dart counter stays where it is (user).

## Domain (`C/games/domain/honeycomb/`, pure Kotlin, no Compose)

- `HexGrid.kt`: axial coordinates (`HexCell(q, r)`), the 6 neighbours, board shapes per difficulty, cell index lookup.
- `HoneycombPuzzle.kt`: puzzle model: cells, `areaOf(cell)`, area sizes, given numbers, solution.
- `HoneycombSolver.kt`: candidate bitmasks (1..area size, minus area mates and neighbours), constraint propagation (single candidate, only place in the area), backtracking on the cell with the fewest candidates; `countSolutions(limit = 2)` for the uniqueness check; `hint()` = one cell of the solution.
- `HoneycombGenerator.kt` (seeded `SplitMix64`, reuse from `games/domain`):
  1. Split the board into areas: random growth from random seeds, target size 1..max, prefer larger areas; merge leftover single cells where possible.
  2. Fill a full solution with the solver (random candidate order). No fill → new split.
  3. Dig: remove given numbers in random order, keep a removal only while `countSolutions == 1` and the share of givens stays above the level's minimum.
  4. Time-box (e.g. 2 s): on time-out return the best puzzle so far (still unique). Runs on `Dispatchers.Default`.
- `HoneycombBoardState.kt`: player state, pure: entries, maybe notes, not-here notes (bitmasks per cell), conflicts (same number in an area or in touching cells), solved check, undo stack (one step per change, also notes), hint (fills one wrong or empty cell from the solution, counts hints).
- Area coloring: greedy graph coloring of the area adjacency with 4 colors (1..4), so touching areas never share a color; stored with the puzzle.

## Presentation (`C/games/presentation/honeycomb/`, MVI)

- `HoneycombState.kt`, `HoneycombAction.kt`, `HoneycombViewModel.kt` (`GameSaveSession` for save/resume, `GameHighscoreRepository.submitScore`, timer like 2048, pause on app background), `HoneycombSnapshot.kt` (save format + `HONEYCOMB_SNAPSHOT_VERSION`).
- `HoneycombScreen.kt`: Root/Screen split; `GameStartOverlay` with `DifficultySelector`, `GameHud` (time incl. penalty, pause, stop), `GamePauseOverlay`, `GameOverOverlay` (time, hints, highscores).
- `HoneycombBoard.kt`: `Canvas` with hex cells (pointy top), hit test from tap position to axial cell, zoom to fit the width.

### UI design (Claude's choice, theme colored, no hardcoded colors)

- Area fill: the 4 area colors map to `primaryContainer`, `secondaryContainer`, `tertiaryContainer`, `surfaceVariant`; area borders thick in `onSurface`, cell borders thin in `outline`.
- Given numbers bold in `onSurface`; own entries in `primary`; selected cell with a `primary` ring; cells in conflict: `error` ring and number in `error`.
- Maybe notes: small numbers in a 3+2 layout inside the cell, `onSurfaceVariant`.
- Not-here notes: small numbers crossed out in `error`, same layout (both kinds can be in one cell; a number is never both, setting one clears the other).
- Input under the board, three rows of 1..5 (only up to the selected cell's area size enabled):
  1. **Number** (filled buttons, `primary`): enter; tap the same number again clears it.
  2. **Maybe** (outlined, `secondary`): toggle the candidate.
  3. **Not here** (outlined, `error`): toggle the red note.
- Action row: Undo, Hint (shows "+30 s"), Clear cell.
- On solve: short fill animation over the areas, then the result overlay.

## Wiring (checklist "New route" in CLAUDE.md)

- `GameId.HONEYCOMB` in `C/games/domain/Highscore.kt` (`saveKey` "honeycomb", never change).
- `Route.Honeycomb` in `app/navigation/Route.kt`; `subclass(...)` and `gameRoutes` in `NavigationState.kt` (hides the nav bar like the other games); `entry<Route.Honeycomb>` in `app/App.kt`; `viewModelOf(::HoneycombViewModel)` in `di/Modules.kt`.
- `GameScreenElement` in `GameSelectorViewModel.kt` (icon e.g. `Icons.Default.Hive` if available, else `Hexagon`).
- Strings en / de / it (title, description, rows, hint, result), Vori via `vori-translator`.
- README changelog (3.1.2 Features) and `references/feature-catalog.md`.

## Server hand-over (SchneaggchatV3server, via SendMessage or its `Todo.md`)

- New game id `HONEYCOMB`, difficulties LOW / MEDIUM / HIGH, submitted via the existing score submit.
- `score` is always 1 (solved), `timeMillis` = solve time plus 30 s per hint; lower time wins (`higherScoreWins = true, lowerTimeWins = true, maxScore = 1`, minScore 1).
- Counts for the global ranking (user to confirm).
- Older clients: the global ranking response carries no game ids, released apps are not affected. Until the server knows the id, uploads fail (400 "Unknown game id"): ship the server with 3.1.2 or first.

## Steps (max 5 files each, review after each)

1. Domain: `HexGrid.kt`, `HoneycombPuzzle.kt`, `HoneycombSolver.kt`, `HoneycombGenerator.kt` (run code reuse research first).
2. Domain: `HoneycombBoardState.kt` (entries, notes, conflicts, undo, hint) and area coloring.
3. Presentation logic: State, Action, Snapshot, ViewModel.
4. UI: `HoneycombBoard.kt`, `HoneycombScreen.kt`, strings en / de / it.
5. Wiring: `Highscore.kt`, `Route.kt`, `NavigationState.kt`, `App.kt`, `Modules.kt`.
6. Game list entry, changelog, feature catalog, server hand-over.
7. Play test by the user: generation time on a slow phone, difficulty feel, notes on a small screen.

## Open (ask before step 1 or during review)

- Count for the global ranking? (default: yes)
- Generation time on old phones: show a short "Generating..." state if over ~300 ms.
