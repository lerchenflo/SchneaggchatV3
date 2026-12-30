# Handoff: Brennerautobahn off-road (2026-12-30)

Read this first, then `docs/race-offroad-motorcycles-plan.md`: decisions, design, contract with the server, steps. The plan is approved. Delete this file when step 4 is done.

## Where it stands (2026-12-30, second evening run)
- App `main`: local commits up to "houses to run into and fields in the valley", nothing pushed. Desktop, Android and iOS compile; 10 game tests pass. Nothing tried on a phone.
- Done: everything of the plan except tricks in the air. Land, off-road driving, `rails`, back-to-road button, trees and houses solid, ramps and jumps, shortcuts left and entered from the side, contacts and hits with vehicle widths, free ride with parking lot (poles, cones), `surface` with dirt and mixed (signs), two motorcycles with turning wheels, fields.
- Missing: tricks in the air (plan step 11, user: not important). Slower traffic on dirt is a server task, sent.
- Open: phone test, above all how jumps feel (`FALLS`, `FLIES_FROM`, `STEEPEST_CLIMB` in `RacerCar.kt`, `RAMP_*` in `RacerLand.kt`). Then decide whether the default of `rails` becomes false (server told to keep true).

## Server session
- Name "Handler file implementation", reach it with `ListAgents` + `SendMessage`. It copies the shared files from the newest commit; told up to 6c27f49bf. Its commits are not pushed to beta (needs the user's OK).

## Step 4, what to know
- The car keeps `place` and `x` off the road. Off the road it moves on the map (`CarState.straightOnMap`): `toMap`, straight on, `toRoad(around = place)`.
- Beside a shortcut `x` would mean two things, so the numbers of a way start at 1000. Reason: plan, "Design".
- `RacerCourse` and `RacerLand` keep state: every thread needs its own instance.

## Hairpin jumps
Decided 2026-12-30: progress holds. Off the road it moves only gradually, a jump of the nearest road place does not count (no sudden catch, no free skip).

## Tools
In `~/.claude/plans/race-offroad-tools/`, they run on the compiled classes without Gradle:
- `run.sh`: measures the land (`Land.java`).
- `Tiles.java`: measures the tiles of the picture, one kind of road per call. Needs the kotlin-stdlib, filament and Compose ui-graphics jars from `~/.gradle/caches/modules-2` on the classpath.
- `coursetest/`: old against new course. Only for reference, it needs the old classes, which are not kept.
