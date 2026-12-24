# Runner (new online game) - Plan
Status: ready to build · Date: 2026-12-24 · To-do: `game-55` · For the other session, in a night run

Paths: `C/` = `composeApp/src/commonMain/kotlin/org/lerchenflo/schneaggchatv3mp/`, `L/` = `C/games/presentation/live/`.

## Goal
An online endless runner in 3D style, like Subway Surfers, but together: everybody runs on the same track at the same time and can knock the others away. Very simple to play. Most of the work goes into the look: as nice as possible, get the most out of Compose.

## Decided with the user (2026-12-24)
| # | Question | Decision |
|---|---|---|
| 1 | View | From behind, 3D style |
| 2 | Track | The server builds it from a seed and **sends the track** in pieces ahead of time, not only the seed |
| 3 | Staying close | The pack stays together: everybody runs at the same speed, whoever stumbles drops back a bit and catches up after a few seconds |
| 4 | Pushing | With **a button**, not by changing lanes. Players can run next to each other without anything happening |
| 5 | What a push does | The other one flies one lane further. An obstacle there or the edge of the track costs a life. Short pause before the next push |
| 6 | Who decides a push | The server, because everybody sees the others 0.1 to 0.2 s late |
| 7 | Size | 5 lanes, up to 8 players |
| 8 | Controls | Swipe left / right: change lanes. Up: jump. Down: duck. Plus the push button. Keys on desktop |
| 9 | Effects | The screen shakes and the phone vibrates on a push |
| 10 | Server | Only keeps everybody in sync, most of it runs on the phone |

Why not only the seed (2): computer players and pushes run on the server, so it has to know every obstacle. And two app versions could build different tracks from the same seed.

## The implementing agent decides
Figure, world, obstacles, name of the game, lives and what happens when they are gone, how a match ends and who wins, speed, collectables and power-ups, settings, computer players. No interview needed.

Starting points, all free to change:
- 3 lives, short protection after losing one, then watch. The last one running wins; the speed goes up so a match ends after 2 to 4 minutes.
- Figure: the other online games show players as a snail with the profile picture as its shell (`L/LiveSnail.kt`). Whatever it is, everybody has to see at once who is who.
- World: an own look, for example Vorarlberg with meadows, villages and tunnels. Nothing copied from Subway Surfers, neither name nor figures nor pictures.

## Is it possible? Yes
- 3D in plain Compose on all platforms is already in the app: `C/sharedUi/panorama/PanoramaView.kt` and `PanoramaProjection.kt` project a mesh with a camera and draw it with `drawVertices`. No 3D library needed.
- There is no real depth buffer: draw from back to front.
- Moving the own figure at once and letting the server check it: `L/OwnWalker.kt`, `L/schneaggio/IoScene.kt`. Obstacles are handled on the own phone, so there is no lag when jumping.
- Vibration exists (`LocalHapticFeedback`, for example `VibrateOnRockHit` in `L/schneaggio/IoLiveScreen.kt`).

## Reuse
- App: lobby, settings, chat, rematch, joining and result come with every live game. `LiveStartCountdown`, `LiveMatchEnd`, `LivePodium`, `LiveWatchingNote`, `LiveStatusBar` in `L/`. Keys as in `L/schneaggio/IoSteering.kt`.
- Structure like the newer live games: rules and state in `C/games/domain/live`, frames in `C/games/data/live`, screen in an own folder in `L/`. Projection and drawing in files of their own.
- Server: `LiveGameDefinition` and `LiveGame` in `games/live/engine`, computer players as in Schneagg.io. Pieces sent ahead of time: `docs/live-blockfall-frames.md`. Write the frames down as `docs/live-runner-frames.md`.
- Joining a running match: `docs/join-running-game-plan.md`. Short rules in the lobby: `L/LiveGameRules.kt`, `docs/live-game-rules-plan.md`.

## How it fits together
- The position along the track follows from the server time, the start and the stumbles. So only what somebody does is sent (lane, jump, duck, hit, push), not a position many times a second.
- The phone decides whether its own player hits an obstacle and reports it. The server checks it roughly. Cheating is acceptable because nothing counts for a highscore, same as in Blockfall.
- A push: the phone shows the swing at once, the server checks lane, distance and pause and tells everybody the result. The pushed player's own phone moves the figure when the answer arrives.
- Somebody who joins or reconnects gets the current state and the track from there on.

## Easy to get wrong
- **A push has to be fair:** the pushed player may just have changed lanes or jumped on their own phone. After a push the server's lane counts, and their old inputs must not undo it.
- **Which side:** with somebody on the left and on the right, it must be clear who gets pushed. Show it before the tap, for example with an arrow at the button.
- **Two players in one lane:** decide what happens when both change into the same place at the same moment. They must not stand inside each other for long.
- **Always a way through:** on every part of the track at least one lane is free or can be jumped or ducked, also at full speed. Test this with many seeds.
- **Dropped back:** the camera stays with the own player. Players behind the camera can't be seen, so they must not be able to push unseen.
- **Gestures:** a swipe counts as soon as it is long enough, not only when the finger lifts. Jumping, ducking and the button must work with two thumbs. Keep clear of the system's back swipe at the edges.
- **Speed of drawing:** no new objects per frame, no recomposition per frame (read the frame only while drawing). Aim for 60 pictures a second, also on older phones; fewer details far away.
- **Shaking:** move only the picture, not buttons or texts, and keep it short.
- Sideways, tablet and desktop: more to the left and right, not a stretched picture.
- Colors: theme colors for all of the controls. The world may have its own palette only like the other games do it (see `L/schneaggio/IoColors.kt`), readable in light and dark.

## Work loop (user: "test and build and test and build and continue")
1. Server: track, lives, pushes, computer players, frames, tests with many seeds.
2. App: a first playable version with simple blocks and the real server. Get the feeling right first: speed, jump, swipes, pushes.
3. Two apps against each other: pushes, stumbling, losing the connection, joining, rematch.
4. Then the look, round after round: play, take screenshots and recordings, look at them critically, improve, build again. Light and dark, upright and sideways. World, figures and their movement, lights and shadows, fog in the distance, particles, change of scenery, start and end.
5. At the end: texts in en / de / it (no Vori), previews, changelog, clean up test pictures.

The local play server in `.scratch/play/` exists only on the Mac; on another PC start from the server's `scripts/docker-test/` (`live_client.py`, `live_test.py`).

Building, running and tests are allowed for this in the night run (user). An emulator says little about vibration and real speed: note both as "check on a phone".

## Done when
- A whole match with 2 apps and computer players runs without errors, including rematch and joining.
- Every push looks the same on both phones after at most half a second.
- No part of the track is impossible in the test with many seeds.
- Screenshots of the final look are ready for the user, with a short list of what was not tested (iPhone, real phone, bad network).
