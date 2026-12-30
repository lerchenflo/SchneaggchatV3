# Brennerautobahn: hand-over (2026-12-26)

For the agent on the other device. It continues here, the night run takes over again later. Delete this file when everything in it is on `main` and `beta`.

## The night run is finished (user, 2026-12-27)

That session starts nothing new and has no branch with open work, everything of it is on `main` (app) and `beta` (server). The other device can change any file. Last things it built:

- **Display of Brennerautobahn:** rank, way and health in one block at the top (`RacerTopBar.kt`), rarely used buttons fold away behind "...", the health bar changes its color and shakes, an arrow when the rank changes, "Close!" small at the edge.
- **Stack Tower in 3D**, offline and online: bars from two directions, the server's part belongs to it (new frames), so the server first, then the app. An unfinished tower saved by an older version is lost once.
- Tried on an emulator, not on a real phone and not on a desktop.

The rest of the display list is built too (2026-12-28), the desktop layout was never seen on a desktop. Curved roads (`game-94`) are built, see "Curves, hills and shortcuts".

## Where it is

| | Where | State |
|---|---|---|
| App | `main` | everything is in it, the branch `night-games-2026-12-26` is gone (user, 2026-12-26) |
| Server | `beta` 9f50965d | everything is in it: `impact`, held light horn, lane changes in 3 s, `lanes`, `slide` with pile-ups. Live tests 671 of 671. Messages, settings and shared files compared with the app on 2026-12-26: no difference. Not deployed yet |

**The two items the beta waited for are done** (2026-12-27): `game-95` (smooth pushing) and `game-97` (Stadt-Land-Fluss) are on `main`, their server parts on `beta`. Checked on the emulator with the new server, not yet with two real phones. The server has to be released before the app.

`game-94` (curves, hills, sliding, shortcuts) is part of 3.1.3 after all (user, 2026-12-27: the beta waits for it). App and server have to go out together. `game-98` (new game like Splatoon) is only an idea for later: do not start it before the user says so.

The 3D library is Filament 0.11.1 now (0.10.1 crashed on iOS). Changed `.mat` files have to be compiled with the matc of Filament 1.81.0, see `compile.sh`.

## Curves, hills and shortcuts (2026-12-27)

- The race still calculates a straight road (`place`, `x`), only the picture is bent (`StageCourse.kt`). The road comes from `road` (seed) and `curves` of the match, `RacerRoad.kt` and `RacerShortcuts.kt` are shared files.
- **The car never follows the road, not even in a small bend: a straight phone drives straight on, into the rail if nobody steers. Nothing may interfere with the steering (user, 2026-12-27, the most important rule).** `steeredAfter` in `RacerPhysics.kt`. `BEND_SECONDS` in `RacerPhysics.kt` is the one number for how strong a bend pulls outwards. Numbers are made for normal people, not for the computer drivers (user).
- Drifting (user, 2026-12-29): handbrake while really turned in, or full gas in a sharp slow turn. Steering in turns the car farther across, steering a bit against it holds the drift, with the phone straight or without gas it ends (user test). Lobby setting `drift`, on by default. Nobody spins by the own drift, computer drivers don't drift. `driftedOn` in `RacerPhysics.kt`, `CarState.drift`. It fills the boost and ends with a small push.
- Traffic setting `NONE` (user, 2026-12-30): only the drivers are on the road, `hasTraffic` false in `start` and `snapshot`. The boost fills by itself in about 25 s, drifting on top, the wrong side gives nothing (`roadFillFor` in `RacerPhysics.kt`).
- A phone held level always drives straight on, however it was held at the start. The halves of the screen are the pedals, left brake and right gas (user, 2026-12-29).
- Shortcuts have rails instead of free driving in the land (user, 2026-12-29), none on bridges, over gaps and inside of tunnels.
- Hills: slower uphill, faster downhill, never above the top speed.
- "Strong" also has sharp bends (55 to 80 m radius, about 140 to 170 km/h since the stronger grip of 2026-12-29, `isSharp`), only in a race with a finish. The display warns before them.
- Shortcuts leave a straight piece of the road in one single bend that the driver has to steer into, nobody gets there without steering (user). Their signs must not get bigger, they are side routes (user): a wood with trees, logs and mud, or a tunnel. Some skip two bends. How often they come decides the user after playing.
- The way in is hard to hit, the gain is moderate, whoever tries and misses it loses time (user): a tight bend (`WayEnd.IN`), about 130 to 145 km/h, the tip beside it (`isAtTip`) takes the grip for about a second. The way out is easy.
- Setting "none": straight, flat, no shortcuts.
- Before the start the camera comes in one single way from far behind and a bit above (user).
- Signs over the road: Austrian blue "BRENNER", next to it Italian brown "BRENNERO" (user).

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

1. Server: done, on `beta`.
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

The magnet of Snail Rush (`RunnerBody.kt`, shared file) is on both sides.

## Rules to keep

- `RacerPhysics.kt`, `RacerCars.kt`, `RacerTraffic.kt`, `RacerCar.kt`, `RacerHits.kt` are the same in the app and on the server, only the package differs. A checksum test on the server compares them, so change both together.
- New cars and paints at the end of their list, their number goes over the wire. Kinds of vehicles go as text.
- Every push has to compile before. Texts in en, de and it, never in Vori.
