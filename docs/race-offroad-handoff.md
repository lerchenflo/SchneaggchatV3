# Handoff: Brennerautobahn off-road (2026-12-30)

Read this first, then `docs/race-offroad-motorcycles-plan.md`: decisions, design, contract with the server, steps. The plan is approved. Delete this file when step 4 is done.

## Where it stands (2026-12-30, evening)
- Built and on the test version (app `d0e069e28`, server beta `f2431f2e`): everything of the plan except tricks in the air, wheelies with a balance point, drift as in a kart game, driver's view, rolling down slopes, more kinds of bends on the pass, jumps from the land over the road, 120 km of road in a free ride.
- Next version, app and server together: the pass goes up and down, a free ride starts standing, the height of a jump is sent (`air`), nobody steers through a car beside them, one `RacerLand` for all cars of a race (`RaceRules.land`). Also tricks in the air (`Trick`, `CarState.trick`, sent as the number `trick`) and drifts in every tight corner: steering against one goes nearly straight, loose ground no longer weakens the wheel twice.
- Since 2026-12-31 also: hay, cows, tractors, vans with crates and ramp trucks (`docs/shared-3d-models-plan.md`). Shared files as of app `a54219cc8`. The server places the ramp trucks and must call `RacerLand.burst` when it accepts a HAY hit.
- After the user has driven it and accepted the driving: tune the computer drivers (server), decide the default of `rails`, look again at `game-110`.
- App and server must always go out together when a shared race file changed: another road or other physics on one side puts cars back.

## Server session
- Name "Handler file implementation", reach it with `ListAgents` + `SendMessage`. Only the app session changes the shared race files, only the server session its own files. It copies from commits, never from the working tree.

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
