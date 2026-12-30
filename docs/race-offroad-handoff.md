# Handoff: Brennerautobahn off-road (2026-12-30)

Read this first, then `docs/race-offroad-motorcycles-plan.md`: decisions, design, contract with the server, steps. The plan is approved. Delete this file when step 4 is done.

## Where it stands
- App `main` = `fc7ef9d8c`, pushed. Server `beta` = `c0db1014`, pushed, same shared race files as the app at that commit.
- **Not committed:** everything of steps 1 to 3 (18 changed files, 3 new ones). The user has not reviewed or seen it and has not given an OK to commit.
- Copy for safety: `~/.claude/plans/race-offroad-steps1-3.patch` (changed files) and `~/.claude/plans/race-offroad-tools/RacerCourse.kt`, `RacerLand.kt` (new files, not in the patch).

| Step | State |
|---|---|
| 1 Road on the map | Built. `RacerCourse` (shared), `StageCourse` uses it. Same as the old one to 0.2 mm at 39,600 places |
| 2 Shared land | Built. `RacerLand`: height, slope, surface, trees. The fence is only a number (`FENCE_AT`), it is not drawn and holds nobody |
| 3 Picture of the land | Built without houses and fields. `LandShape` + `LandView` replace `PassMountain` + `PassView`, `Land.kt` and `ShortcutLand.kt` are deleted, `PassWayLand` draws all ways |
| 4 Cars drive on the map | Started. `RacerCar.kt`: `RaceRules.hasRails` (default true), `straightOnMap`, land slope, fence; compiles (JVM), not tried. Beside a way the rails stay |

Left of step 4: numbers of a way from 1000 on (then open the land beside ways), `hasRails` from the match (`RacerRace.kt:23`, `RacerMatch`, `RacerFrames`), lobby setting + texts, `OtherDrive` compare on the map, shared functions for the server, check driving over the edge (no jump). Step 7: progress holds on nearest-place jumps.

## Checks so far
- `:composeApp:compileKotlinJvm` passed with steps 1 to 3. After that only unused code, imports and comments were removed (`Countryside.kt`, `ShortcutView.kt`, `Surroundings.kt`, `RoadPiece.kt`). **The compile after that has not been confirmed: run it first.** Android and iOS were not compiled.
- Measured with the compiled classes: ground stays at least 14 cm below the road, map and back exact, about 10 ms per tile (worst 135 ms at tunnels), no tree at the road.
- Known: on the pass the ground is up to 1.64 m over the way of a short forest shortcut (seed 3, 6 m into it, outer edge). Not looked into, may have been like that before.
- Nobody has looked at the picture. No app tests run.

## First things to do
1. Compile: `bash ~/.claude/plans/race-offroad-tools/compile.sh` (waits up to 9 minutes for other Gradle builds, prints errors; log `/tmp/race-compile.log`).
2. The user looks at the land on the phone: frame rate, tunnels, shortcuts, pass, showroom. It works with today's server, rails as before.
3. Ask for the commit, then step 4.

## Step 4, what to know
- The car keeps `place` and `x` off the road. Only `CarState.straightOn` goes over the map: `toMap`, straight on, `toRoad(around = place)`, then `turnedBy` the difference of the headings.
- Beside a shortcut `x` would mean two things, so the numbers of a way start at 1000. Reason and details: plan, "Design".
- Off the road the slope of `StageCourse` has to fade out, else the picture moves cars sideways.
- A first version of surfaces per vehicle, `hasRails` in `RaceRules` and `slopeAhead` is in `~/.claude/plans/race-offroad-strip.patch`. It was made for the old strip: take the ideas, don't apply it. `Surface` is already in `RacerLand.kt`.
- The app side of `rails`, `hasRails`, `backOnRoad` and `corrected.protectedUntil` is not written: `data/live/RacerFrames.kt`, `domain/live/RacerMatch.kt`, `RacerRace.kt:23`, `presentation/live/LiveGameTexts.kt`.
- `RacerCourse` and `RacerLand` keep state: every thread needs its own instance.

## Server session
- Name "Games folder autonomy rules in CLAUDE.md", reach it with `ListAgents` + `SendMessage`. It built its part of the contract (not committed or pushed when it wrote) and waits for the shared files. Its tests were still running.
- Shared files that will change: `RacerShortcuts`, `RacerCars`, `RacerCar`, new `RacerCourse`, `RacerLand`. It was told not to copy them until they are final. It also needs four shared functions, listed in the plan.
- When app and shared files are ready: tell it to switch the default of `rails` to false.

## What the user said about this work
- Build the app side as far as possible until the server is needed, without a stop after each step.
- Give the server session its tasks when it has something to do.
- After step 3: pause, to switch the model.
- Spectator count during a game, hidden when 0: `game-114` in `todo/games.md`, app only, comes after the current work. Where it is shown is not decided.

## Hairpin jumps
Decided 2026-12-30: progress holds. Off the road it moves only gradually, a jump of the nearest road place does not count (no sudden catch, no free skip).

## Tools
In `~/.claude/plans/race-offroad-tools/`, they run on the compiled classes without Gradle:
- `run.sh`: measures the land (`Land.java`).
- `Tiles.java`: measures the tiles of the picture, one kind of road per call. Needs the kotlin-stdlib, filament and Compose ui-graphics jars from `~/.gradle/caches/modules-2` on the classpath.
- `coursetest/`: old against new course. Only for reference, it needs the old classes, which are not kept.
