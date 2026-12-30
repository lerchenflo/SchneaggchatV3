# Handoff: Brennerautobahn off-road (2026-12-30)

Read this first, then `docs/race-offroad-motorcycles-plan.md`: decisions, design, contract with the server, steps. The plan is approved. Delete this file when step 4 is done.

## Where it stands (2026-12-30, evening run)
- App `main`: local commits up to "app side of the free ride", nothing pushed. Desktop compile passes; Android and iOS not compiled. Nothing tried on a phone.
- Done: land of all roads; off-road driving (map, slope, fence, ways from 1000, slow and slippery per car, solid trees, barrier behind start); `rails` setting with texts; cars and camera on the land; back-to-road button; shared functions for the server (`groundOf`, `metresBetween`, `seenFrom`, `treesNear`); app side of mode FREE (`joined`, `left`, no damage) and texts of `surface`.
- Missing: `PlayerContacts`/lean using `seenFrom`; leaving or entering a way from its side; bumps, ramps, jumps (step 6); changing the car while driving in a free ride (button); parking lot (13); dirt and mixed road, picture and physics (14); motorcycles (8 to 11); houses and fields (step 3 rest).
- Server session: builds `surface`, free ride and "counted progress holds off the road"; copies shared files from b4e48898b.
- User: do not ask, decide yourself, keep working until the weekly limit.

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
