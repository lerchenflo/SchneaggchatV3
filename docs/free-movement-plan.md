# Free movement in Salt! and Schneaggman - Plan
Status: done, played on the emulator with a local server · Date: 2026-12-24

## Goal
Walking feels bad: the server moves everybody tile by tile (Salt! 210 ms, Schneaggman 190 ms) and the app only sends a direction, so every start, stop and turn waits for the network and the next tile. Afterwards the own snail reacts at once.

## Scope / non-goals
- App + server, both games. The mini games of Salt! stay as they are.
- No change to rules, maps, points, settings, reach and times.

## Decisions
| # | Question | Decision | Date |
|---|---|---|---|
| 1 | Salt! | free in all directions, slides along walls | user, 2026-12-24 |
| 2 | Schneaggman | stays in the middle of the corridor; starts, stops and turns around at once anywhere, corners taken smoothly | user, 2026-12-24 |
| 3 | Old beta apps | not supported, both sides switch together | user, 2026-12-24 |
| 4 | Server part | handed over to the server session | user, 2026-12-24 |
| 5 | Who decides where a snail is | the app for its own one, the server checks speed and walls and puts it back if wrong | follows from 1 and 2 |
| 6 | Sight, slime, stations, bell, report, salting distance | still by the tile, the one the middle of the snail is on | user, 2026-12-24 |

## Reuse
- App: `steerWithTouch` / `steerWithKeys` (`games/presentation/live/schneaggio/IoSteering.kt`) already give an angle. `Maze`, `MazePosition` (`games/domain/live/MazeMatch.kt`) stay.
- Pattern of Schneagg.io: the app predicts its own snail, the others are played back late from positions with a time (`OwnSnailPrediction.kt`, `SnailPlayback.kt`).
- New and shared by both games: playback of timed positions (`games/domain/live/`).

## Design
Position = middle of the snail in tiles, the middle of a tile is a whole number (column, row), as in `MazePosition`.

**App -> server** (both games, replaces `walk` and `turn`): `move { t, x, y, seq }`, Schneaggman also `round`. About every 50 ms while moving and once on stopping. `seq` counts up.

**Server -> app**: positions of the others with their time (replaces `steps`), and to the owner only when a position is refused: where the snail really is, with the last `seq`. The app jumps there and goes on.

**Salt! walking in the app**: 1 tile in 210 ms, radius 0.35 tiles against walls, x and y are tried one after the other, which gives the sliding. MIRROR turns the angle around in the app, as today.

**Schneaggman walking in the app**: along the middle line of the corridors. The wanted direction stays wanted until it is possible; turning around at once. Speeds as today (runner 190, ghost 200, scared 320 ms a tile), tunnel and house door as today.

**Server checks**: not in or through a wall, not faster than the speed allows plus some reserve for a shaky network. Nobody moves before the start, in a meeting, while caught or during a break.

## Steps
1. Server: contract + code + tests (server session), answers with field names.
2. App: walking and playback in `domain/live`, without UI.
3. App: Salt! frames, view model, board.
4. App: Schneaggman frames, view model, board.
5. Emulator against the local server, also with the slow connection from the developer settings.

## Done criteria
Start, stop and turn are visible in the next frame; no jumping back on a normal connection; walking through walls or too fast is refused; bots work.

## Open points
None from the user. The server decides reserve and send interval.
