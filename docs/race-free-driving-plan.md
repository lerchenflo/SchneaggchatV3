# Brennerautobahn: free driving - Plan

Status: built, app and server (2026-12-28) · Date: 2026-12-28 · Was `game-111` · App and server together

Built by the two sessions on the other PC: "Night run games todo list" (app) and "schneaggchatv3server-93" (server), directly on `beta` (server) and `main` (app): the old steering is removed completely (user, 2026-12-28). The sessions on the first PC ("Test game session" and the server session there) left the race alone until it was done.

## Goal

The user drove the race and said: "the street enforces the direction that the user drives", and that makes the hairpins "really uncool". Wanted:

- The car goes where its nose points. The road never turns it, moves it aside or turns the camera.
- The camera always looks in the direction the car drives.
- One can turn around and drive anywhere on the road, also against the race direction.
- This is the only way to drive. The current one is removed, no setting for it.
- Whoever drives in the wrong direction sees a clear sign on the screen.

## Scope

Not part of it: driving across the land beyond the rail (rails and the edges of side roads stay), jumps (`game-100`), new side roads (`game-102`), new traffic (`game-106`). Traffic itself still follows its lanes.

## Decisions of the user

- 2026-12-28: everything under "Goal".
- 2026-12-28: **the car reacts to the wheel at once** (user: changing the side took much too long). Part of the wheel turns the car right away and comes back with it (`turnAtOnceFor`, 75 % within 0.12 s; all of it within 0.08 s was too nervous). Holding the wheel turns as before, so bends are not easier. Only for people, not for computer drivers.
- 2026-12-28: **the lowest speed is 0**, everybody can stop completely, in both kinds of race.
- 2026-12-28: **hit from behind so that it slides sideways, a car can be turned around completely and then really stays in the other direction. Only with the crash setting HARD** (`CrashImpact.HARD`). Its driver has to turn back alone.
- 2026-12-27: normal players must be able to drive it, that decides every number, not how good the computer drivers are.
- 2026-12-27: the car never follows a bend by itself, however gentle. A straight wheel goes straight on, into the rail if nobody steers. No steering help.
- 2026-12-27: it stays a traffic racer (traffic, close passes, oncoming lanes). Tell the user if something is taken from Mario Kart.
- 2026-12-27: side roads stay hard to hit.

## Decided for the open points (user, 2026-12-28)

1. **"Last driver" race: a line that chases.** It starts behind the field and comes closer faster and faster. Whoever it catches is out, with a warning before that. (Step 4)
2. **Race to the finish:** once the first driver has arrived, the others have 60 more seconds. If nobody arrives, a longest time by the length of the race ends it. Whoever has not arrived is ranked by metres. (Step 4)
3. **Reverse gear: keep braking.** With the brake still pressed after standing still the car rolls back, up to about 30 km/h. No extra button. (Step 1)

## Why it is like this today

Everything is counted along the road: `place` (metres along it) and `x` (metres from its middle). `RacerCar.move` adds `speed` to `place` in every step, so the car always gets ahead along the road, whatever it does. The wheel only moves it across the lane (`steeredAfter`), a bend only pushes it outwards (`outwardsIn`). `turn` exists only while a car slides, and `turnAfter` pulls it back to the direction of the road. The camera (`RacerCamera.followTurn`) turns by at most 0.5 rad and looks into the bend by itself (`intoBend`).

## Design

**Keep `place` and `x`.** Road, traffic, hits, side roads, ranking and frames are built on them, and they do not stop anybody from driving freely: only the direction has to be the car's own.

`CarState` keeps its fields, with these meanings:

- `speed`: along the road, below 0 against the race direction. `sideways`: across it, to the right. Together they are the real velocity.
- `turn`: from the direction of the road to where the nose points, always kept, from -π to π. `turnSpeed`: how fast the nose turns in the world, without the bend of the road.
- New and only calculated: the pace (`hypot(speed, sideways)`, below 0 in reverse gear) for speed display, camera, sound and effects; `isWrongWay`; `isSliding` from the angle between nose and velocity, no longer from `turn != 0`.

One step of a car:

1. The wheel turns the nose. Turn rate = `sidewaysFor(steer, pace) / BEND_SECONDS / pace`: this is the sideways force of today, so the bends of the normal and strong roads stay about as hard as they are tuned. When slow it is limited by a smallest turning circle (about 6 m radius), so that a U-turn works on 3 lanes and with the reverse gear also on 1 lane. Keep a short delay (`STEER_DELAY`).
2. Gas, brake and boost work along the nose, hills by the part of it that points along the road.
3. Tires: velocity sideways to the nose fades quickly (about 0.1 to 0.25 s). When it is large the tires only hold a fixed force: that is a slide, one and the same rule for pushes, hits and slides. In a slide the nose swings back to where the car moves, not to the road. With HARD only up to about 90 degrees, see "Turned around".
4. The way along the road: `place += speed * seconds * gain`, with `gain = 1 / (1 - x * bend)` on the road, because the inside of a bend is shorter. Put it into `RacerShortcuts.gainAt`, the server already uses that everywhere. On a side road x counts from the middle of that way.
5. The road turns away under the car: `turn -= bend * way along the road`. This line and the `gain` are what makes the car go straight in the world. Test: with a straight wheel the path in world coordinates (`StageCourse.carry`) is a straight line, in every bend, on hairpins and at every `x`.

Goes away: `Steered`, `steeredAfter`, `outwardsIn`, `pullOf`, `pressedOutwards`, `railPressIn` and the rail press brake, `turnAfter` with `MOST_TURN`, `RacerShortcuts.directionAt` as a pull on the car, the lowest speed (`lowestAt`, `mostPaceAt`), and in the app `OtherDrive.findPush` with its helpers: the whole state is in the report now, so other cars simply go on from it.

**Side roads.** `turnBetween` stays (the numbers jump to another direction where a side road leaves), but it must also work backwards. The room at the entry stays open as today, only nobody is carried into it.

**Rails.** The velocity into the rail is gone, the one along it stays, minus friction. How hard it hit counts from the velocity across. At a flat angle the contact turns the nose along the rail, that is the push of the rail and no steering help. Straight into it the car stops and needs the reverse gear.

**Behind the start** the road goes straight back: put a barrier there (about 60 m) so that nobody drives away for ever.

**Turned around** (`turningBy`, the slide in step 3):

- HARD: a firm hit at a rear corner can turn the car by 180 degrees. Past about 90 degrees nothing brings it back: the nose goes on to the other direction and stays there, the car rolls out backwards and stops. No limit like `MOST_TURN`, and no "caught" that puts the car straight. The driver can still steer against it before that point.
- NORMAL and SOFT: weaker as today, the car slides and always comes back to the direction it moves in. NONE: nobody is turned.
- How hard the hit was decides how far it turns: a light touch must not turn anybody around, also with HARD.
- Afterwards the car stands the wrong way in the traffic. The sign shows, and it needs a short protection (the usual one after a hit), or the next car is the end at once.
- Computer drivers are turned around too and turn back by themselves.
- Tests: HARD ends at about 180 degrees and stays there, NORMAL never passes 90 degrees, a light touch turns nobody.

**Hits** (`RacerHits.kt`):

- Head on is a question of both velocities now, not only of `Vehicle.isHeadOn`: a car in the wrong direction also meets the traffic of its "own" side head on, and one that drives along with the oncoming traffic hits it from behind.
- Deadly only if both come together fast enough. A car that stands still can be hit too, also from behind.
- `ram`, `turningBy`, `slideAfter` compare velocities along and across the road, check every `speed` that was never below 0 so far.
- `LeaningCar.steersTo` becomes the sideways part of where the nose points.
- Boost for the wrong side (`isOnWrongSide`) and close passes only while driving in the race direction, else one could collect it in circles.

**Computer drivers** (server): `RacerBot` answers with a wish across the road. Translate it at one place (today `withBend`): wanted direction from the wanted sideways speed, then the wheel that turns the nose there, plus what the bend needs. They never turn around on purpose, but come back when a hit has turned them, with the reverse gear if they are stuck. Use the same function for a silent phone and for coasting over the finish line, or both would drive into the next rail.

**Server checks**: `isPossible` must allow standing still, reverse and the wrong direction, `Spare` behind goes away. Still not possible: faster than the car, through a rail, jumps. Finish line: only counts in the race direction, and only once `place` has really got there.

**Traffic flow** (`RacerFlow`): works with the first and the last driver. A driver who turns around or stands far behind must not keep all traffic alive between them and must not get an empty road right away. Traffic of the own side already brakes behind drivers (`follow`); check it with a car that stands or stands crosswise.

**Camera** (`RacerCamera`): behind the car in the direction it moves, at low speed in the direction of the nose, no limit on the angle, shortest way around when it turns. In reverse gear it stays behind the car. `intoBend` goes away, a slight look over a hill top may stay. Give `lookFrom` eye and target as seen from the car (`watched`), then both are right in a hairpin; `straightBehind` is only an estimate there. The view back shows straight back.

**Picture**: `RoadView`, `TrafficView`, `PassView`, `ShortcutView`, `BendSigns` and `RearTraffic` only show much ahead and little behind. They need the same reach for both directions, as `looksBack` does now, chosen by where the camera looks. Crosswise both are seen: check the frame rate. `CarMotion` leans by forces along and across the car, not the road.

**Wrong direction sign**: own card like `JamWarning` in `RacerHud.kt`, large, with an icon, shown while the car drives (or stands and points) against the race direction for more than about 0.7 s, gone at once when it is right again. Not in a slide, not after the finish. Colours only from the theme. Strings en, de, it; not `values-de-rAT`.

## Compatibility

App and server have to be updated together, as with every change of the shared files. No released version has this race yet. Field names in the frames stay, only their meaning gets wider (`speed` below 0, `turn` always set). Update `docs/live-racer-frames.md` in the server repo.

Same files in app and server (only the `package` line differs): `RacerPhysics.kt`, `RacerCar.kt`, `RacerCars.kt`, `RacerHits.kt`, `RacerLean.kt`, `RacerRoad.kt`, `RacerShortcuts.kt`, `RacerTraffic.kt`. New checksums in `RacerSharedFilesTest`.

## Steps

Server directly on `beta` (user, 2026-12-28), app on `main`; push both sides together, so that they fit. Compile before every push.

1. **Driving rules**: shared files, with tests for: straight in the world, stop completely, U-turn, reverse, turned around with HARD only, side road in both directions, rail at every angle. Risk: high, everything depends on it.
2. **Server**: checks, computer drivers, silent phones, traffic, tests. The simulated normal player of `RacerBalanceTest` must still get through normal and strong roads.
3. **App**: `OwnDrive`, `OtherDrive`, `PlayerContacts`, camera, picture in both directions, speed display.
4. **Rules**: wrong direction sign, end of both kinds of race (decided points 1 and 2).
5. **Finish**: numbers for hairpins, old code out, texts, frames doc, then the user drives it on the phone and the numbers are adjusted.

## Done when

- Without steering the car goes straight on in the picture, in every bend.
- In a hairpin the picture turns only as far as one steers, and a normal player gets around it.
- One can stop completely and drive on.
- With HARD a firm hit at the rear can leave a car standing the other way round, with the other settings never.
- One can turn around, drive back, see the sign, turn again and finish the race.
- Other drivers and computer drivers look calm on a second phone, no jumping back (`BAD_DRIVE`, `corrected`).
- Race tests on the server pass, app compiles for Android, iOS and desktop.
