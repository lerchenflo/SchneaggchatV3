# Shared 3D models for all live games - Plan
Status: built, waits for the test of the user · Date: 2026-12-31

Paths: `L/` = `composeApp/src/commonMain/kotlin/org/lerchenflo/schneaggchatv3mp/games/presentation/live/`, `D/` = `.../games/domain/live/racer/`.

## Goal
One base of 3D models for every live game. Snail Rush (`L/runner`) and the street race (`L/racer`) build houses, trees, animals and farm things from the same folder. The fields of the street race get hay bales, cows, a tractor and a hay cart, its traffic the van with a roof load, and there is a ramp truck to jump off.

## Scope / non-goals
- Not in scope: the 2D pictures of Schneagg Rodeo, new kinds of models, the tunnels (they follow the road of their own game), gates, road surfaces.
- Snail Rush looks the same afterwards.

## Decisions
| # | Question | Decision | Why | Date |
|---|---|---|---|---|
| 1 | Look | Same shapes, each game its own colors | Both keep their mood | 2026-12-31 |
| 2 | Hay bales | Burst, cost speed, no damage | user | 2026-12-31 |
| 3 | Cows | Step aside, nobody ever hits one | user | 2026-12-31 |
| 4 | Vehicles | Van with roof load, ramp truck as a jump, tractor and hay cart in the fields | user | 2026-12-31 |
| 5 | Snail Rush | May be changed now, although `game-109` reserves it | user | 2026-12-31 |
| 6 | Ramp trucks | On the right lane, reachable in every race; traffic and computer drivers go around them | user | 2026-12-31 |
| 7 | Tractor, hay cart | Tractor solid like a tree, cart bursts like a bale (step 5) | user | 2026-12-31 |
| 8 | Way of working | All steps in one go, one commit each | user | 2026-12-31 |

## Found
- Cars, van, truck, coach, trailer and ramp truck are shared already: `L/vehicles/`.
- Three house builders: `L/runner/world/scenery/SceneryParts.kt:48`, `L/racer/world/ObstacleShapes.kt:74`, `L/racer/world/Countryside.kt:18` (never called). Two churches, that of `Countryside.kt` is never called.
- Trees: `fir`, `tallFir`, `poplar`, `appleTree` in Snail Rush, `spruce`, `farSpruce`, `leafTree` in the race (`Trees.kt`).
- The tractor of `L/vehicles/` is a ride-on mower with a driver. The farm tractor of Snail Rush (`Village.kt`) is another thing, so it becomes the shared one and nothing is dropped.
- **Trap:** the last number of a corner (`glow`) means "how bright" in the material of Snail Rush, but "which finish" (`Finish`) in that of the race. A window with `glow = 0.18` would turn into chrome there.

## Reuse
- `MeshBuilder` and `standing` (`L/stage/MeshShape.kt`), `HouseLook` and `house` of Snail Rush as the one house, `rampTruck`, `CityVan`, `VehicleShape`, `RacerLand.treesOn`, `Obstacle`, `chosenFrom`, `LandShape.trees`, `FigurePool`.
- New reusable folder `L/scenery/`: `Plants.kt`, `Buildings.kt`, `Farm.kt`, `Winter.kt`, `SceneryStyle.kt`.

## Design
- **Style:** `SceneryStyle` has the colors, its `SceneryMarks` the number for windows, lamps and leaves. Each game passes its own (`RunnerStyle`: brightness, `RacerStyle`: `Finish`). Shapes never write such a number themselves.
- **House of the race:** `HouseLook` with the colors of the race, 8 x 8 m, so the box one runs into (`ObstacleKind.HOUSE`) stays right. Several looks: farm house, barn. The church only where Snail Rush has it now.
- **Hay bales:** new `ObstacleKind.HAY` and `HitKind.HAY`, placed by `RacerLand` on flat fields, the same for everybody. Trees and houses stay where they are, the bales have ids of their own. A hit works like a LOG: speed, no health. The server tells everybody about hits already, so all see it burst.
- **Cows:** app only. Placed per tile, seen near the car, they walk aside when a car comes, about 2 s before it is there. No rule, no server.
- **Tractor and hay cart:** beside some houses, inside the free yard around them.
- **Van with roof load:** some vans of the traffic, chosen by `Vehicle.look` like the cars with bicycles. App only.
- **Hay, exact:** `ObstacleKind.HAY`, `HAY_CART` (burst) and `TRACTOR` (solid, reported as TREE). Cost like a LOG, no health, no spin, also a protected car bursts one. `RacerLand.burst(id)` takes it away for the whole race. Flown over from 1.7 m on. At least 12 m from the road, none on a pass.
- **Ramp truck, exact:** `VehicleKind.RAMP_TRUCK`, 2.5 x 11 m, ramp up to 2.6 m (`Vehicle.rampHeightAt`). Who comes from behind, at most 1 m beside its middle and nearly straight, drives up (`RacerCar.followRamp`); everybody else runs into it. The told `air` is the height above the road, the ramp included. The server places them.
- **Slow phones:** nothing of it with SIMPLE and VERY_LOW, as with trees and houses today.

## Compatibility + migration
The race is not released yet, no migration. Steps 1 to 4 are app only. Steps 5 and 6 change shared files: app and server go out together. An older test app does not know `HAY`.

## Security + privacy
Nothing new is stored or sent about a person. The server checks a bale hit like every obstacle hit.

## Steps
1. **Shared plants and farm things** out of Snail Rush: `L/scenery/{SceneryStyle,Plants,Farm}.kt`, `Forest.kt`, `Meadow.kt`. Check: Snail Rush looks the same.
2. **One house:** `L/scenery/Buildings.kt`, `SceneryParts.kt`, `Village.kt`, `Snow.kt`; race: `ObstacleShapes.kt`, `Countryside.kt` deleted, `Trees.kt` moves into `Plants.kt`. In two commits, at most 5 files each.
3. **Fields of the race:** tractor, hay cart, more kinds of houses and trees (`LandShape.kt`), cows that step aside (`LandView.kt`, new `Cows.kt`). Risk: frame rate.
4. **Van with roof load** in the traffic: `Garage.kt`, `VehicleShape.kt`, `ConvoyShape.kt`.
5. **Hay bales:** shared `RacerShortcuts.kt`, `RacerLand.kt`, `RacerCar.kt`, `RacerHits.kt`; picture and bursting in the app. Server session takes the shared files and treats `HAY` like `LOG`. Risk: a wrong rule puts cars back.
6. **Ramp truck as a jump:** shared `RacerLand.kt`, `RacerCar.kt`; picture in `LandShape.kt`. Risk: highest, solid sides and front, drive up at the back.

Each step is one commit (step 2 two), rollback is going back by one.

## Done criteria + verification
- No house, tree, cow or tractor builder exists twice: `grep` over `L/`.
- Compiles for JVM, Android and iOS, the game tests pass, the server's race tests have only the known reds.
- Driving over the land on many seeds: no bale, cow or ramp truck on a road, a way, the lot, a ramp of earth or in a house; every ramp truck can be jumped with every car.
- The user looks at both games on the phone.

## Open points
(none)
