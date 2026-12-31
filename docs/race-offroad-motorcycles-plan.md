# Brennerautobahn: off-road, motorcycles, free ride - Plan
Status: in progress (approved 2026-12-30, step 1) · Date: 2026-12-30 · App and server together

## Goal
Drive off the road too, next to the street on dirt and grass. Two motorcycles, an enduro and a supermoto, in the same race as the cars: motorcycles are better on dirt, cars better on the street. A free ride to learn driving and drifting, with a big parking lot. It is about fun, not about balance (user).

## Scope / non-goals
- Part of it: the whole land drivable on every road, also the pass, setting for the rails, two motorcycles with wheelies and tricks, free ride with parking lot, setting for the kind of road.
- Not now: computer drivers on the land, the catch-up motorcycle and gadgets (`game-101`).

## Decisions
All by the user, 2026-12-30.

| # | Question | Decision |
|---|---|---|
| 1 | How far from the road | Anywhere on the map at once, with a real position on it. No strip first (changed by the user, 2026-12-30) |
| 2 | Rails | Lobby setting, off by default. On = the race as before |
| 3 | End of the land | A wooden fence, solid like the rail. It stands about 150 m beside the road, as far as the mountain is drawn today |
| 4 | Cars off the road | Allowed, but slow and slippery, the off-roader copes best |
| 5 | Trees and rocks | Solid, as on the shortcuts |
| 6 | Mountain pass | Follows the rails setting like every road. Without rails one can drive between the hairpins (changed with decision 1) |
| 7 | Motorcycles | Enduro and supermoto. Same controls as the cars, own feel: lean, turn quicker, accelerate harder, narrow, easier to hurt. Plus wheelies and tricks in the air that fill the boost |
| 8 | Hard crash on a motorcycle | The rider falls off and gets back on after about 2 s, with less health |
| 9 | Free ride | Open end, no damage, nobody is out, no ranking. Join and leave at any time, change the vehicle there. Traffic off, can be switched on |
| 10 | Parking lot | A big one in the free ride, to drift |
| 11 | Kind of road | Setting: asphalt, mixed (long dirt stretches in between), dirt (only a dirt track, no asphalt and no lanes) |
| 12 | Computer drivers | Ride motorcycles too, stay on the road or the track, come back from the land when pushed there |
| 13 | Order | Land + rails, motorcycles, free ride + parking lot, kinds of road |
| 14 | Release | 3.1.3 waits for all of it |
| 15 | Tour step | None |
| 16 | Does cutting across the land count in a race | Yes. The nearest place of the road counts, whoever finds the better line wins |
| 17 | Stuck off the road | Whoever hardly moves there for 3 s gets a button that puts the vehicle back on the nearest road, standing |

## What was found
- `place` (along the road) and `x` (across it) only work near the road. On the inside of a bend they fold up, between two hairpins they are ambiguous. So off the road a car needs a position on the map.
- The driving itself does not care: a map is for it the same as a straight road to the north, without bends. `RacerCar` can drive there with the same code, only the questions about room, slope and ground get another answer.
- `StageCourse` (only the picture, only the app) already works out where every meter of the road lies on the map. The server has nothing like it.
- `PassMountain` already builds a ground around the road that connects all heights, without bending it. All other roads have bent pieces of land, that fold in tight bends.
- Traffic, computer drivers, leaning and the line behind the drivers count along the road. They can stay as they are, because they never leave it.

## Reuse
- The way of the road on the map moves out of `StageCourse` into the shared files, the picture asks it too. No second one.
- The height of the ground moves out of `PassMountain.groundAt` into the shared files and serves every road. `landHeight` and the bent land in `world/Land.kt` go away.
- `RacerCar`, drift, boost, hits: unchanged code, on the map too.
- `Obstacle`, `ObstacleKind` (tree, log, mud) and `chosenFrom` for the same places on every phone and on the server.
- `supermoto()` in `vehicles/SupermotoShape.kt` for both motorcycles. `VehicleShape`, `DriverFigure`, `CarMotion` (lean), `CrashFilm` stay the base.
- Joining a running match: `joinRunningSetting`, `canJoin` as in the other games (server).
- Already written once and dropped with the strip, to be taken over: `Surface`, `CarValues.offRoad`, `gripOn`, `speedOn`, `RaceRules.hasRails`, `slopeAhead`.

## Design
**Where a car is.** `place` and `x` stay the only position, on the road and off it. Off the road a step of the car is worked out on the map: position to the map (`RacerCourse.toMap`), straight on there, back to the nearest place of the road (`toRoad`). `x` may be 150 m then. So the messages get no new position fields, and ranking, finish, camera, traffic and signs work as they are. Only `CarState.straightOn` changes. On the road the code of today runs. (Simpler than the second kind of position in the first draft.)

What to watch:
- Between two legs of a pass the nearest place jumps by some 100 m while the car stands at the same spot on the map. The camera has to take over the direction (it does already with `headingAt`), `OtherDrive.JUMPS_FROM` and the server check have to compare on the map.
- `StageCourse` tilts everything with the slope of the road. With a height of 30 m above or below the road that moves a car sideways in the picture. So off the road the slope has to fade to 0 within about 8 m of the edge, and the car takes its tilt from the ground.
- Hits between two cars off the road: seen from the one car, the other one put there over the map.

- Beside a shortcut `place` and `x` would mean two things: the way itself, or the land next to it. So the numbers of a way move far out: its `x` begins at 1000 instead of at the rail (`Shortcut.rail` as the begin of its numbers), and a car changes by that much at `leaves` and `joins`. Whatever compares two `x` (`OtherDrive`, server check) has to know it.
- Without rails a car leaves a way over its edge onto the land, except in a tunnel (walls) and on a bridge (falls). From the land it gets onto a way when it is within its width, or it would drive up the hill instead of into the tunnel.

**Shared files.** `RacerCourse` (done): the road on the map, there and back. `RacerLand` (height, slope, surface written; things and fence open).
- Height: corners every 4 m, worked out when asked for and kept. A corner takes the heights of all road points within 170 m, weighted by 1 / distance³ as in `PassMountain.groundAt`, level up to 7 m beside the road, blended within 9 m. Between corners it is the same two triangles as `MeshShape.skin` draws (here, next, next above / here, next above, above).
- Ordinary roads add the hills of `landHeight` by the distance from the road, higher inside of a detour. The pass only has crags.
- The first 2.6 m are the verge of `RoadPiece.verge`, the ground there is whichever of both is higher.
- Ways: `groundPoints`, `groundShifts` and `tunnelPoints` move there from `PassWayLand`, also for the wood and the tunnel of ordinary roads. The hill over a tunnel grows with the distance from its ends, or it would bury the way.
- Things: trees, rocks, houses, bales as `Obstacle` with `place` = north and `x` = east, chosen per 120 m of the road with `chosenFrom`. So `isAgainst` works unchanged for a car on the map.
- A dirt track goes along both sides of the road, about 14 m from its edge.
- Every thread needs its own instance (the course keeps the last place, the corners are kept in a map).

**Picture.** `PassMountain` and `PassView` become the land of every road: tiles of 120 m instead of slopes, in the world itself. Cells under the dirt track are drawn with 5 x 5 corners, so its edge is clean. Trees, houses and fields per piece of the road, standing on the shared height. `land`, `plainLand`, `trees` and the houses leave `roadPiece`, and `ShortcutLand` only draws the way, the tunnel and its frame. The showroom (`GarageShow`) uses the road pieces too and needs the land as well.

**Hills.** Gravity pulls down the slope along the nose and sideways. Steep ground is hard for cars and possible for the enduro.

**Order in a race.** The nearest place of the road counts, for the ranking, the finish and the line behind the drivers.

**Vehicle values** (`CarValues`): new `width` and how well it does on each surface (grip and top speed). The constant `CAR_WIDTH` becomes the value of the vehicle in hits, leaning and gaps. First numbers, to be tuned while driving:

| | Asphalt | Dirt | Grass |
|---|---|---|---|
| Cars | 100 % | 55 % | 40 % |
| Off-roader, tractor | 100 % | 80 % | 65 % |
| Supermoto | 95 % | 85 % | 65 % |
| Enduro | 80 % | 100 % | 90 % |

**Jumps.** The land has bumps and a few ramps. A vehicle leaves the ground when the ground falls away faster than it does; in the air no steering, gas or brake, as on the shortcuts.

**Motorcycles.** Models 7 (supermoto) and 8 (enduro). Wheelie: full gas from slow, a brake or too long ends it. Trick: a button in the air, only from a certain height; landing in the middle of one is a fall. Both fill the boost, the server counts the same rules. Fall: 2 s without control, then standing, protected, with less health. The rider is an own figure that flies off.

**Free ride.** `RacerMode.FREE`: no finish, no chasing line, no ranking, no damage. Ends when nobody is left. The start is a parking lot: a flat asphalt area of about 200 by 100 m on a straight piece, with light poles and a few cones. The race road goes on from there.

**Kind of road.** Setting `surface` (ASPHALT, MIXED, DIRT). On dirt there are no lanes, no lines and no traffic, because the traffic needs its lanes. Mixed: dirt stretches of 300 to 600 m from the seed, a sign before them, traffic drives on slowly.

**Server.** Same shared files, two more. No new position fields. The new setting for the rails goes into `start` and `snapshot` as `hasRails`, missing means true. `isPossible` compares two places off the road on the map: not farther than the speed allows, and inside of `roomAt`. Traffic ignores drivers on the land until they come back. Computer drivers steer back to the road or the track.

## Compatibility + migration
No released app has this race, and 3.1.3 waits. So no old clients and no stored data to care about. New fields get defaults, new enum values are only sent when chosen.

## Security + privacy
No personal data, no new endpoint. The server still checks every report: place, speed, room, tricks and boost are counted there too, a phone can't claim them. Joining a free ride follows the lobby rules that exist (blocked users, lobby closed).

## Contract with the server (part A, built there 2026-12-30, not pushed)
- Lobby setting `rails` (bool, default true until app and shared files are ready, then false). `hasRails` in `start` and `snapshot`.
- Client frame `{"t":"backOnRoad","epoch":<int>,"at":<ms>}`, both required. Accepted without rails, off the road and not on a shortcut, less than 3 m from one spot for 2.5 s, every 3 s at most. Else silently ignored.
- Answer: `corrected` with epoch + 1 and the new field `protectedUntil` (server time in ms or null, from now on in every `corrected`). Take `x` from the frame: it can be the emergency lane, and `place` up to 60 m behind.
- The server still refuses an `x` beyond the rail until the shared files are in.
- Shared functions the server needs from the app: (1) `metresBetween(a, b)` for two car states, on the map when one is off the road. (2) The other car as seen from the own one, as a `CarState` in its numbers, so that ram, `turningBy`, leaning and overlap stay as they are. (3) The obstacles near a car, on the land or on a way. (4) Whether a car is on the road, on a way or on the land.
- Proposed by the server, fits the plan: drivers off the road are left out of traffic, horn, jams and hunts, and count there with their last place on the road. No close passes or head-on hits while off the road. A silent phone off the road rolls out and stands. No wreck off the road.
- To ask the user: the chasing line can catch somebody at once when their nearest place jumps back by 100 m between two hairpins.

## Steps
Each step can be driven and is reviewed on its own, at most 5 app files plus texts. The server part goes to the server session with every step.

**A. The map**

Built and accepted by the user on 2026-12-31. Open points: `game-116` to `game-120` in `todo/games.md`.
State on 2026-12-30: steps 1 and 2 built, step 3 built without houses and fields, compiled, nobody has looked at it yet. The server session has the contract for `hasRails` (`start`, `snapshot`, lobby setting `rails`) and the client frame `backOnRoad`, and waits for the shared files.
Still open in step 3: villages, farms and fields as solid things (`house` and `church` in `Countryside.kt` wait for it), the light at the seams of two tiles, less land on slow devices, more trees (about 17 per tile now).
Next is step 4: `CarState.straightOn` over the map, numbers of a way from 1000 on, `hasRails` in `RaceRules`, surfaces per vehicle (first version: `~/.claude/plans/race-offroad-strip.patch`).

1. `RacerCourse`: the way of the road on the map, there and back. `StageCourse` uses it. Nothing to see. Check: there and back on many seeds, and the picture lies where it did.
2. `RacerLand`: height, surface, trees, fence. `PassMountain` draws with it. Check: the pass looks as before.
3. The same ground for all other roads, with houses, fields and trees. Rails still on. **You look at it.** Risk: frame rate, and the look of the land changes.
4. Cars drive on the map: changing over, slopes, room, setting `rails` with texts. Server checks. Risk: high, everything stands on it.
5. Picture: car tilted by the ground, camera over hills, others on the land, dust and tracks.
6. Hits between cars on the land, trees and rocks, bumps, ramps and jumping.
7. Ranking and finish from the land, button back to the road. **You test: driving anywhere with the cars, also on the pass.**

**B. Motorcycles**
8. Width and surface values per vehicle in the shared files (no visible change yet).
9. Supermoto and enduro to choose, with rider, lean and turning fork. Sound.
10. Fall and getting back on.
11. Wheelie and tricks, boost for them. Computer drivers ride them. **You test.**

**C. Free ride**
12. Mode FREE on the server, joining and leaving, changing the vehicle while driving.
13. Parking lot, picture and physics. **You test.**

**D. Kinds of road**
14. Setting `surface`: dirt track and mixed, signs, traffic only where there are lanes. **You test.**
15. Tune numbers, delete old code, texts (Vori by the user), frames doc on the server.

Rollback: a step is one commit. With rails on and asphalt the race has to stay as it is today, that is checked after every step.

## Done criteria + verification
- Rails on + asphalt: the same race as today, the race tests of the server pass.
- One can leave the road at every spot except on bridges and in tunnels, drive anywhere up to the fence and come back, also between two hairpins.
- Crossing the edge of the road is not felt: no jump in place, speed or direction.
- The picture and the driving fit: no vehicle floats or sinks into the ground.
- The enduro is clearly faster on the land than every car, the sports car clearly faster on asphalt.
- A second phone shows others on the land, falling, jumping and doing a wheelie without jumping back.
- A free ride can be joined and left at any time.
- Frame rate on the user's phone not visibly worse than today.

## Open points
None. All numbers are first guesses and get tuned while driving.

