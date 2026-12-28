# Brennerautobahn: shortcuts on the mountain pass - Plan
Status: built, app and server (2026-12-28), numbers not yet judged by the user in a real race · Date: 2026-12-28 · Was `game-102` and `game-100`

## Goal
With the curves EXTREME there is no shortcut today. The pass gets some that are really hard and exciting: the harder the way, the more time it saves, and a mistake costs more than it could have won.

## Scope / non-goals
- Only the mountain pass (EXTREME). The shortcuts of the other roads stay as they are.
- No new lobby setting. The jumps (`game-100`) were built together with it.
- Computer drivers stay on the road at first.

## Decisions
| # | Question | Decision | Who, when |
|---|---|---|---|
| 1 | Which kinds | Steep forest, narrow bridge without rails, dark tunnel, old gravel road: all four | user, 2026-12-28 |
| 2 | Falling off the bridge or down the slope | Back on the road where the shortcut began, standing still and with some damage. With the crash setting HARD: out of the race | user, 2026-12-28 |
| 3 | Getting in | Hard to hit, nobody gets into one without steering | user, 2026-12-27 |

## What is built
- A way belongs to one hairpin (every other one, about 80 of 100 of them, never the last). It leaves the leg before the hairpin through a gap in the inner rail, turns tightly, crosses the slope between the two legs and joins the next leg. Nobody gets in without steering.
- The dark tunnel goes under the same slope, not below a third leg as proposed: two legs further there was no way that is not absurdly steep.
- The legs beside a way are 40 m longer and the pass climbs less there, so that a way is 0.30 to 0.44 steep at its steepest and not 0.9.

| Kind | Width | Grip | Begins before the hairpin | Fall |
|---|---|---|---|---|
| Gravel road | 6 m | 85 % | 80 m | no |
| Forest | 13 m | 95 % | 130 m | only in the gap of a jump |
| Bridge | 4.4 m | 100 % | 130 m | over the edge, no rails |
| Dark tunnel | 5 m | 100 % | 130 m | no |

- **Jumps**: some bridges and forests have a gap of 7 m with a ramp before it. It takes about 33 km/h, a car that drives the way well has 40 to 47 km/h. In the air there is no steering, gas or brake.
- **Saved time, calculated and not driven**: about 6 s on the gravel road, about 10 s on the others.
- **Fall**: the phone sends `fell` (`epoch`, `at`), the server answers everybody `fell` (`userId`, `at`, `epoch`, `x`, `place`, `protectedUntil`, `health`, `isOut`). The car goes on after `FALL_MS` in the outer lane where the way began, standing, protected, 30 points of damage times `damageShare`. HARD: out. A `fell` where nobody can fall is answered with `corrected`.
- `place` runs 5 to 7 times as fast on a way as the meters driven. Distances to cars and trees there are divided by `RacerShortcuts.wayGainAt`.

## Design (first proposal)
The legs of the pass lie beside each other and the road turns by 165 degrees between them. A way leaves one leg through a gap in the rail and joins a later one.

| Kind | From - to | What makes it hard | What a mistake costs |
|---|---|---|---|
| Old gravel road | a leg to the next one | little grip, bends tighter than the hairpin | sliding into the bank, little time |
| Steep forest | a leg to the next one, straight up the slope | trees close together, steep: slower without a run-up | crash into a tree, or sliding back down |
| Narrow bridge | a leg to the next one, over a gorge | one car wide, no rails | falling (decision 2) |
| Dark tunnel | a leg to the one after the next, under the leg between | narrow, unlit, steep, only the own headlights | crash into the wall |

- Chosen from the seed like everything else on the road: app and server get the same ones. Never two ways at the same hairpin, none before the first and after the last one.
- A sign before each one shows its kind, as today.
- The lowest picture quality shows only the way itself: its ground, edges, trees that can be hit and the tunnel walls.

## Reuse
- `Shortcut`, `RacerShortcuts`, `ShortcutKind`: the measuring of a way (`place` shared out evenly, `x` from the rail on) stays. New: a way that belongs to a hairpin instead of a `Detour`.
- `ShortcutView`, `ShortcutLand`, `StageCourse.SideWay`: picture of a way. New: its own height, because it is steeper than the road.
- `PassMountain` / `PassView`: the slope needs a gap where a way goes.
- Free driving: grip, gravity and the free direction of the car come from there.

## Compatibility
Same race files in app and server (`RacerShortcuts`, `RacerRoad`), so both go out together, like free driving. One new thing the server tells: that somebody fell, and where they go on.

## Steps
1. Geometry: small calculation of lengths, slopes and saved time of the four kinds on many seeds, then fix the numbers. Check: every way saves time when driven well.
2. Shared rules: ways at hairpins, kinds, width, grip, slope, falling. App and server.
3. Picture of gravel road and forest, gap in rail and slope.
4. Picture of bridge and tunnel, the fall.
5. Server: fall, damage, placing back, HARD. Tests.
6. Emulator round with every kind, then app `main` and server `beta` together.

## Open points
- Whether the saved time and the difficulty feel right: only the user can say after driving.
