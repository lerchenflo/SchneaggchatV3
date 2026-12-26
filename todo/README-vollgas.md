# Vollgas: hand-over (2026-12-26)

For the agent on the other device. It continues here, the night run takes over again later. Delete this file when everything in it is on `main` and `beta`.

## Where it is

| | Where | State |
|---|---|---|
| App | `night-games-2026-12-26` | finished, the finished items are out of the to-do list |
| Server | `beta` from 23b70b23 on | race tests green; still missing there: `impact`, held light horn, faster lane changes, `lanes`, `slide` with pile-ups (the server session builds them now) |

**Don't merge the app part into `main` before the rest of the server part is on `beta`.** Then: app into `main`, delete the branch and this file, the user starts the beta release. After that `game-94` (curves, shortcuts), not before.

## What is built in it

- `game-73` health bar: `health` in the frames, own bar in the display, small bar above damaged cars, smoke below 40 %. Damage by the strength of the hit, a head-on ends the race, with little of the car hit it costs 50 and more. 0 = out.
- `game-76` cars: one shared table in `RacerCars.kt` (top speed, length, gas, steering, health, weight). `carLength()` is gone, the length is `CarValues.length`. Four bars and one line of text in the lobby, also for van and tractor.
- `game-85` buttons for left, right and hazard lights, sent to the others.
- `game-75`, `game-90` more traffic in waves, "rush hour" as a setting, jams with an emergency lane, warning in the app about 6 s before.
- `game-88`, `game-89` rules only: `WRECK` and `CAR_WITH_TRAILER` in `VehicleKind`.
- `game-72` light horn clears the lane, `game-77` faster computer drivers, `game-71` lobby texts and three computer players by default.
- **Dents (user, 2026-12-26):** players' cars get dents, scratches, dark lamps, broken glass and engine smoke from hits (`CarDamage.kt`, drawn by the material `runner_lacquer.mat`). How deep: from `strength`. Engine smoke comes from a bent front or below 40 % health. Only while the app is in the race, whoever comes back has a new looking car. App only, no traffic, no flying parts.
- **Slower after hard hits (user, 2026-12-26):** a REAR from strength 0.5 on costs 4 to 10 % of the top speed for the rest of the race, a survived head-on 10 %, never below 70 % (`powerLost` in `RacerHits.kt`, `power` in `RacerCar.kt`). A boost stays as fast as in a new car. Shared files.

## What is missing, in this order

1. **Server: the rest named above**, then `beta`, then the app part into `main`.
2. **One real race with app and server together** (emulator or phone): health bar, blinkers, jam, a car that breaks down, who leaves and comes back.
3. **Pictures** (app only): built are the trailer with two motorcycles (`TrailerShape.kt`) and the hazard lights of vehicles in a jam, both never seen on a device. Open in `game-89`: bicycles on a rack of some cars, and a trailer that follows a bit late when changing lanes. Look at how the cars move aside for the emergency lane (`game-90`).
4. **`game-64` crashes by strength: built, never seen on a device.** Skids and spins by strength, parts and glass fly, the hit vehicle is shoved, slow motion of the picture after a hard one (`Crash.kt`, `CrashMotion.kt`, `CarEnding.kt`, `RacerEffects.kt`). Whoever is out flies or rolls to the place of their `WRECK` (`wreckId`) and stays there as their own dented car with hazard lights and smoke, so the wreck of `game-88` has its picture. Look at: height of a car on its roof, the way to that place, stutter with many parts.

Built in the app on 2026-12-26, never seen on a device, **the server part is handed over to the server session**:

- **Lanes per direction**, 1 to 4, default 3 (lobby setting `lanes`, field `lanes` in `start` and `snapshot`). With one lane one overtakes on the oncoming lane, and whoever is flashed moves to the shoulder.
- **Rammed traffic loses control** (`slide` of a vehicle, `slideAfter` in `RacerHits.kt`): it slides away from the side it was hit on, spins, can end on the opposite lanes and pushes other cars the same way. The server decides, the app only shows it.
- **Traffic changes lanes a bit faster** (3 s, 1.8 s for the light horn; before 4 and 2.4 s) and turns at most about 3 degrees while doing it. That was the "stutter when changing lanes" (user).
- **Light horn shines as long as it is held** (`isOn` in `horn`), out by itself after 900 ms without news.
- Estate nearly as fast as the sports car, cars in the lobby can be swiped.
- **How hard crashes hit** (lobby setting `impact`: `NONE`, `SOFT`, `NORMAL`, `HARD`, default `NORMAL`; field `impact` in `start` and `snapshot`, missing = `HARD`). `CrashImpact` in `RacerHits.kt`. Hard is what it was before; with none everybody just drives on.

App only, built on 2026-12-26, never seen on a device: `game-83` light of the cars behind on the road (`HeadBeams.kt`, `showLightFromBehind` in `RacerShow.kt`), `game-87` crash film with airbag (`CrashFilm.kt`, 2.6 s, a tap skips it, open cars and the tractor only from outside), a button to look back (held, B on a computer), road signs "BRENNER / BRENNERO" in both directions (`SignText.kt`). The stutter of `game-66` is gone (user, on the phone).

When everything is finished: all of it into `main`, then delete the branch `night-games-2026-12-26` (user, 2026-12-26). In the same push goes the magnet of Snail Rush (`RunnerBody.kt`, shared file, the server session has it): it doesn't reach up to the coins for whoever flies any more.

## Rules to keep

- `RacerPhysics.kt`, `RacerCars.kt`, `RacerTraffic.kt`, `RacerCar.kt`, `RacerHits.kt` are the same in the app and on the server, only the package differs. A checksum test on the server compares them, so change both together.
- New cars and paints at the end of their list, their number goes over the wire. Kinds of vehicles go as text.
- Every push has to compile before. Texts in en, de and it, never in Vori.
