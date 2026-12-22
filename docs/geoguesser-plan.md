# Schneaggguess (geo guesser) - Plan
Status: approved, server contract agreed 2026-12-21 · Date: 2026-12-21

## Handoff: where it stands (2026-12-22)
Everything is on `main`, the last code commit is `04df0848`. All steps are built (decisions up to 97). Desktop compiled with the last commit; Android and iOS up to the panel in the corner, the last layout tweaks (shared Kotlin only) not.

**Server first**: the app calls `GET /games/schneaggguess/daily/guesses` and knows the level `TOWN`. Both are on the server's `beta`; until that version runs, the daily shows no guesses of others and there are no towns.

**Still to test**
- Daily: switch All / Friends on the round result and the end screen (decision 91).
- Selector: zoom in past 11.5, tap a town and the municipality around it (decision 92).
- Region list from the file: map at once after an app restart, offline and after a logout (decision 93).
- After the last round the map zooms on to the end screen without starting again (decision 81; log: only one "Rendered the first map frame" per game).
- Phones: no blink when the map moves after Guess, loading cover before each photo.

**Open**
- `game-14` music, `game-15` best players of a region easier to see (both wait for the user's choice), `game-13` daily on the Schneaggmap: `todo/games.md`.
- The server session plans about 20 more European countries, the other continents and USA, Canada, Brazil, Japan, Australia: existing levels, no app change expected, but the region list gets bigger.

## Goal
Bring V2's geo guesser ("Schneaggguess") to V3 on Android, iOS and desktop: guess where a street photo was taken, 5 rounds, points by distance, highscores. Regions are picked on a map that starts at Vorarlberg; zooming changes the region level. A daily challenge gives everyone the same 5 Vorarlberg photos.

## Scope / non-goals
- In: single player, 5 rounds; fixed regions on a selector map; daily challenge; region conquest colours; king of the region; everyone's pins in the daily (decision 91); end-of-game map; perfect-guess badge; photo credit link; resume after restart.
- Not now: live multiplayer (maybe later), chat challenge links, daily streak, drawing your own regions, hints, unlocking smaller regions, postcard album, share result, recap stats, onboarding tour step, daily layer on the Schneaggmap (todo item for after the release).

## Decisions
| # | Question | Decision | Why | Date |
|---|---|---|---|---|
| 1 | Platforms | Android, iOS, desktop; one shared implementation, no native Street View | Google has no Street View for desktop | 2026-12-21 |
| 2 | Image source | Mapillary API v4, any photo (not only 360°) | free, open licence (CC-BY-SA), allowed to show in our own UI | 2026-12-21 |
| 3 | Photo view | Plain photo as Mapillary delivers it, no cropping; fitted to the screen, pinch / mouse wheel zoom, drag while zoomed | user | 2026-12-21 |
| 4 | Mapillary token | Only on the server; the server picks photos and sends photo URL + position + photographer | token never in the app, swappable without an app release | 2026-12-21 |
| 5 | Photo download | Phone loads the photo directly from Mapillary's image server (`fbcdn.net`); privacy note in the game description | random photos, low risk; no server traffic | 2026-12-21 |
| 6 | Cheating | Positions come with the photos, the app scores itself | simple; accepted that it is cheatable | 2026-12-21 |
| 7 | Mode | Single player, 5 rounds; time is measured, no limit | like V2 | 2026-12-21 |
| 8 | Scoring | `5000 · e^(−10 · d / D)`, D = diagonal of the region's bounding box; 5000 within 25 m; max 25,000 per game; ties broken by time | GeoGuessr-style (community formula, not official) | 2026-12-21 |
| 9 | Region levels | World → Europe → Austria → Vorarlberg → 4 districts → municipalities; the selector starts at Vorarlberg; zooming in/out shows the next level's outlines; tapping a region selects it | user | 2026-12-21 |
| 10 | First region set | World, Europe, Austria, Vorarlberg, the 4 districts (Bregenz, Dornbirn, Feldkirch, Bludenz), about 10 bigger municipalities (Dornbirn, Bregenz, Feldkirch, Lustenau, Hohenems, Bludenz, Hard, Rankweil, Götzis, Mäder) | not too extreme at first; more regions are added on the server without an app release | 2026-12-21 |
| 11 | Region data | Built-in outlines: a one-time script turns OpenStreetMap admin boundaries into simplified outlines stored on the server; the server serves the region list + outlines, the app caches them | the server needs them for random points too; one copy | 2026-12-21 |
| 12 | Outline source | OpenStreetMap (ODbL, credit "© OpenStreetMap contributors") | covers every level | 2026-12-21 |
| 13 | Daily challenge | Same 5 photos for everyone per day, always from Vorarlberg; once per day: **starting the daily uses it up** (server-side, all devices); quitting resumes the same attempt; a daily not finished never reaches any board (unplayed rounds count 0 only on the device; server decision, user 2026-12-21); afterwards the daily card shows your result and the end-of-game map | restart would reveal the photos | 2026-12-21 |
| 14 | Region leaderboards | One board per region, **all time only**; shown on the selector map (region sheet: leaderboard + Play) | matches the king and the conquest colour | 2026-12-21 |
| 15 | Region conquest | A region's outline colour = your best score there: grey = never played, bronze ≥ 10,000, silver ≥ 17,500, gold ≥ 22,500 | user | 2026-12-21 |
| 16 | King of the region | Profile picture of the region's all-time #1 shown on its outline | stable, hard to take | 2026-12-21 |
| 17 | Friends' pins | Daily only: after you guessed a round, the result map also shows the guesses of friends who already played that round: profile picture pin, dotted line to the real spot, points and metres | everyone has the same photos only in the daily | 2026-12-21 |
| 18 | Global ranking | Schneaggguess is ONE board: each player's best game from any region or the daily | regions must not dominate the ranking | 2026-12-21 |
| 19 | Shared leaderboard dialog | One board (best game from any region or the daily) with the usual periods: daily / weekly / yearly / all time; the daily challenge result is shown on its card | no second 'daily'; region boards are on the map | 2026-12-21 |
| 20 | Name | "Schneaggguess" in every language | V2 name | 2026-12-21 |
| 21 | Round layout | Photo fills the screen; a small map in a corner grows when tapped (desktop: on hover); Guess button under it | user | 2026-12-21 |
| 22 | Resume | Game is saved and resumes after restart; if the saved photo URLs have expired, the saved game is dropped and a new one starts | photo URLs expire after about 30 days | 2026-12-21 |
| 23 | End of game | One map with all 5 real spots, your guesses, lines between them and points per round | user | 2026-12-21 |
| 24 | Perfect guess | 5000-point round (within 25 m): confetti and 'Perfect!' on the round result; no stored counter | user | 2026-12-21 |
| 25 | Photo credit | Photographer's name under the photo; tap opens the photo on mapillary.com | CC-BY-SA credit | 2026-12-21 |
| 26 | Tour step | None | user | 2026-12-21 |
| 27 | Release | 3.1.3, live (no in-dev flag); the server ships first | user | 2026-12-21 |
| 28 | Region list | The selector map plus a button that opens a searchable list of all regions (World included), grouped by level | World has no outline to tap; small municipalities are hard to hit | 2026-12-21 |
| 29 | Guess area | Guesses only inside the played region's outline; taps outside are ignored (World: anywhere) | user | 2026-12-21 |
| 30 | Time | Per round from 'photo visible' until 'Guess' is tapped, summed over 5 rounds; paused while the app is in the background, a photo is loading, or the result screen is open | fair tiebreaker | 2026-12-21 |
| 31 | Thin coverage | The server checks Mapillary coverage when a region is added and only lists regions where it finds photos | the app never gets an empty region | 2026-12-21 |
| 32 | Photo load error | The round waits with a 'Retry' button; the time doesn't run; the game stays saved | offline / server down | 2026-12-21 |
| 33 | Daily reset | 00:00 Europe/Vienna for everyone | everyone shares the same day | 2026-12-21 |
| 34 | Daily ranking | After you played, the daily card shows today's daily ranking (everyone, friends highlighted) | the shared dialog has no daily-challenge board | 2026-12-21 |
| 35 | Daily rounds | Each daily guess is uploaded right after its round (round, position, points, time), in order; resuming on another device continues after the last uploaded round; the daily **total is uploaded once after round 5** through the normal score upload (server decision, user 2026-12-21) | friends' pins after each round, resume | 2026-12-21 |
| 36 | Daily vs Vorarlberg | A daily result also counts on the Vorarlberg region board (king, conquest colour) | user | 2026-12-21 |
| 38 | Photo size | `thumb_2048` (about 250 KB per photo) | sharper zoom (server decision, user 2026-12-21) | 2026-12-21 |
| 39 | Mapillary down | Server answers 503 → the round shows the Retry button (decision 32) | server decision | 2026-12-21 |
| 37 | Pictures of non-friends | King and leaderboard pictures follow the existing profile picture visibility rules; a hidden picture shows the initial letter | privacy rules already in place | 2026-12-21 |
| 40 | Build order | Domain → data layer (real calls against the contract, no fake) → navigation skeleton → selector → round; live from the start, no in-dev flag | server not reachable yet, UI first | 2026-12-21 |
| 41 | Screens | Two routes: selector (`Route.Schneaggguess`) and game; back from the game returns to the selector | user | 2026-12-21 |
| 42 | Resume entry | An unfinished region game shows a 'Continue' card on top of the selector (region, round x/5); starting another region drops it after a confirm | user | 2026-12-21 |
| 43 | Leaving a round | Back leaves at once, no dialog; the game stays saved (the daily resumes the same attempt anyway) | user | 2026-12-21 |
| 44 | Games list | In the daily games section on top | it has a daily challenge and daily boards | 2026-12-21 |
| 45 | Daily first | Opening Schneaggguess while today's daily is not finished goes straight into the daily (so opening the game uses the daily up, decision 13); once it is finished today, opening shows the selector and region games work as planned (random photos in the picked region) | user | 2026-12-21 |
| 47 | 360° photos | Panoramas (Mapillary spherical / equirectangular, 2:1) open in a look-around view: drag turns left / right / up / down, pinch / mouse wheel zooms; you stay at the photo spot (no walking to other photos). Flat photos keep decision 3 | user | 2026-12-21 |
| 48 | Photo pool | The server picks panoramas first and tops up with flat photos where a region has too few (Vorarlberg, the daily and the districts are panorama-only in practice; Mäder flat only) | user (server session) | 2026-12-21 |
| 49 | Panorama release | Ships with 3.1.3, built after step 6 and before texts (step 8) | user | 2026-12-21 |
| 50 | Panorama drawing | One shared implementation: a textured sphere mesh drawn with Compose `Canvas.drawVertices` + `ImageShader` (GPU, no new library; Android supports it hardware-accelerated from API 29 = minSdk) | real 3D on every platform, one code path | 2026-12-21 |
| 51 | Panorama field | `panorama: Boolean` on every photo (true = 360° 2:1), missing = false | user (server already built it) | 2026-12-21 |
| 52 | Panorama size | Server starts with `thumb_2048` (2048×1024); the app decodes any panorama to at most 4096×2048, so the server can switch to the original without an app release if it looks too soft on the device test | user | 2026-12-21 |
| 53 | Compass | Round needle button in a top corner on both photo kinds; panorama: turns as you look around, tap animates the view to north; flat photo: shows north relative to the photo, display only; hidden when the photo has no `compassAngle` | user | 2026-12-21 |
| 54 | 360° hint | Small '360°' chip in a corner of every panorama round; no tour step (decision 26) | user | 2026-12-21 |
| 55 | Panorama fallback | `panorama` true but the image is not 2:1 → shown as a flat photo, the round works normally | user | 2026-12-21 |
| 56 | Panorama start view | Image centre (camera direction), horizon level, ~75° vertical view; zoom ~30°-100°; up / down stops just before straight up / down (constants, tuned after the device test) | user | 2026-12-21 |
| 57 | Photo download | Coil with `coil-network-ktor3` (own Ktor client, never the app's auth token): caching and downscaling on every platform; Coil had no network module, so https photos could not load at all | user | 2026-12-21 |
| 58 | Compass look | MapLibre's needle (`CompassDefaults.needlePainter()` and its content description) in a small button like the map's compass (`MapLocateButton`); shared `sharedUi/buttons/CompassButton.kt` | user (reuse the MapLibre compass; its button only works inside a map) | 2026-12-21 |
| 59 | Bitmap for drawing | `PictureManager.toImageBitmap(coil3.Image)` per platform + `PictureManager.loadRemoteImageBitmap` (Coil, cache, downscale) in `sharedUi/picture/` | user (reuse PictureManager, keep the Coil type) | 2026-12-21 |
| 60 | Daily card | Compact card under the title (above a region 'Continue' card): finished = points + own rank in today's ranking ('rank 3/42', rank left out while the total still waits), running = round x/5 with Continue; refreshed whenever the selector is shown again | user | 2026-12-22 |
| 61 | Daily result view | Tapping the card opens the daily in the game screen (existing end-of-game map + rounds), today's ranking below the rounds | reuse, no second result screen (user) | 2026-12-22 |
| 62 | Friends in the daily ranking | Not highlighted for now (decision 34 narrowed): only the own row stands out, as on every board | user | 2026-12-22 |
| 63 | King pictures: which | Only the regions of the zoom level on screen; name + picture through `UserIdentityRepository` like group members (friends from the users table, strangers looked up and cached) | hundreds of municipalities, one lookup per king | 2026-12-22 |
| 64 | King marker look | Round picture + pill with the king's name and best score (the Schneaggmap user marker drawing) | user | 2026-12-22 |
| 65 | King without picture | Hidden or missing picture: a crown drawn in code in theme colours | Material icons have no crown (user) | 2026-12-22 |
| 66 | King marker position | Computed in the app: a point inside the region's largest outline part (centre, else middle of the widest inside stretch) | no server change (user) | 2026-12-22 |
| 67 | Friends' pins: no picture | A friend with a hidden or missing picture shows the app's avatar placeholder (person icon) | same placeholder as everywhere else in the app | 2026-12-22 |
| 68 | Friends' pins: where | On the round result and also on the end-of-game map (all rounds, reloaded at game over so rounds from before a resume show too) | see where friends guessed over the whole daily | 2026-12-22 |
| 69 | Friends' pins: offline | While the own guess waits in the offline queue the round shows no friends' pins and no hint | the server answers only after the own guess; keeps the screen calm | 2026-12-22 |
| 70 | Friends' pins: line | Friends' dotted lines are thinner and in another theme colour than the own line | the own result stays the main thing | 2026-12-22 |
| 71 | Mini map hover | A mouse over the guess panel (map + Guess button) opens the map on every platform (touch never hovers); it shrinks 0.5 s after the mouse left; a tap still pins it open with the close button | no jumping when the mouse slips out for a moment, no platform check | 2026-12-22 |
| 72 | Privacy note + credits | On the game explain screen (shared `GameStartOverlay`) over the selector each time it opens: how to play, privacy note (photos load from Mapillary / Meta, Meta sees the IP), credits (Mapillary CC BY-SA, © OpenStreetMap contributors ODbL, Natural Earth); tap anywhere closes it, no info button to reopen | the short games list description has no room for it (user) | 2026-12-22 |
| 73 | Round + selector tweaks | A touch on the photo closes the opened guess map; the guess map starts fitted to the region with a 4 dp margin (more zoomed in); an unfinished daily opens only after the explain screen is closed | user feedback | 2026-12-22 |
| 74 | Daily entry in the selector | The daily card is gone: a calendar icon (Today) in the selector's top bar opens today's daily, with a dot while it isn't played to the end (no points / rank text any more) | the card looked bad (user) | 2026-12-22 |
| 75 | Result map look | Own guess = pin (tip on the spot), photo spot = flag on a disc, dotted line between them with the distance as a small pill in its middle; friends' lines dotted and thinner; Next round is a `NormalButton` | clearer, like common geo guess games (user) | 2026-12-22 |
| 76 | Desktop guess map | Works like GeoGuessr's: small map bottom right, opens to a fixed size (4 widths, 560 dp at first, never the whole window) while the mouse is over it; buttons above it for bigger, smaller and keep open; size and keep open stay for the whole game. The small map is the opened one scaled down, so both show the same area. Mobile unchanged (replaces 71 on desktop) | opening over the whole screen was too much (user) | 2026-12-22 |
| 77 | Desktop Guess button | As wide as the map, theme colour; says 'Place your pin on the map' until a guess is placed | user | 2026-12-22 |
| 78 | Desktop Space key | Space confirms the guess and goes to the next round | easy to play, like GeoGuessr (user) | 2026-12-22 |
| 79 | Guess pin look | Plain pin in the theme colour with an even light border, on every platform (before: a bigger dark copy behind it that looked like a cut-off shadow) | user | 2026-12-22 |
| 80 | Round start | Only the loading spinner until the photo is there, the guess map appears together with it | the map flashed before the photo and looked like it showed the answer (user) | 2026-12-22 |
| 81 | One map per game | The same running map moves from the guess panel to the round result, the end of the game and the next round, on every platform (phones: check for a blink when it moves) | starting a new map made the result come late (user) | 2026-12-22 |
| 82 | Result line + spot look | Dashed line in the theme's error colour with an `onError` edge instead of dots (they didn't show), same dash as the route planner; the photo spot is a flag on a disc with the pin's light border, no longer cut off (changes 75) | user | 2026-12-22 |
| 83 | Photo preload | The next round's photo loads in the background once the current one is there (all platforms); never more than one ahead | the next round starts at once, quitting wastes at most one photo (user) | 2026-12-22 |
| 84 | Desktop result + status box | Like GeoGuessr: a box top right with region, round and points (title bar shows only the game name, compass moves to the bottom left); the round result has the map with a bar below: distance, points counting up with a progress bar, Next button. End of the game and mobile unchanged | user | 2026-12-22 |
| 85 | Result zoom | The running map zooms from the guess to the result in 1.2 s instead of jumping, until the line between guess and photo spot takes up half of the map, also for a guess a few metres off (this map zooms in to 22 instead of 20) | zoom effect without a new map; the first version always kept 4 km in view, so a 14 m guess zoomed out (user) | 2026-12-22 |
| 86 | Selector levels | Each level splits into the next one half a zoom level earlier (3 / 6 / 8.5 / 10) | user | 2026-12-22 |
| 87 | Daily in the selector | Replaces the calendar icon of decision 74: wide screens (from 840 dp) show a panel at the right side with the daily, today's whole ranking and a button to play / continue / see the result; narrow ones a bar at the bottom with the top 3, a tap opens the whole ranking | more prominent (user) | 2026-12-22 |
| 88 | Selector hint | 'Tap a region to play. Zoom in for smaller areas.' on the map each time the screen opens, until a region is picked | new players did not know what to do (user) | 2026-12-22 |
| 89 | End-of-game rounds | A table: round, distance and points in fixed columns, total below the points; rounds, today's ranking and the buttons share one width; from 840 dp they are a 400 dp panel right of the map, below that they are under it (daily: the map gets 40 % of the height) | rows of different length looked bad, the map was only a strip above the long list (user) | 2026-12-22 |
| 90 | End-of-game buttons | 'Back to map' (region selector) and 'Restart' (same region, new photos); the daily has only 'Back to map', it is played once per day (decision 13) | user | 2026-12-22 |
| 91 | Daily pins of everyone | Replaces 'friends only' of decisions 17 and 68: the daily's result maps show the guesses of all players, with a switch Friends / All; still only after the own guess of that round. `GET /games/schneaggguess/daily/guesses` replaces `/daily/friends` (same fields; friends first, then the best, at most 50 per round); the app finds the friends itself. The switch is on the map, shown once there are guesses of others | the ranking lists everyone, the map showed nobody (user) | 2026-12-22 |
| 92 | Towns | New level TOWN below the municipalities (10 towns, e.g. Dornbirn without Ebnit and the mountains; server session): shown from zoom 11.5 on top of the municipalities, which stay; a municipality whose town is shown has no king picture there; own group in the region list | user (server session) | 2026-12-22 |
| 93 | Region list on the device | Kept as a file (`SchneaggguessRegionFile`): the selector shows it at once and asks the server for a newer one at every opening, a game start uses it without asking; stays on a logout | not loaded again after every app start or login (user) | 2026-12-22 |
| 94 | Daily bar on phones | Changes the bar of decision 87: small, at the top of the map; still the top 3, plus the own place when it is further down | took too much of the screen (user) | 2026-12-22 |
| 95 | Selector outlines | The level a tap selects has strong lines (3 dp), the next smaller level shows as faint 1 dp lines without taps; never more than one level below, so the world view stays light | see where zooming in leads (user) | 2026-12-22 |
| 96 | Daily corner on phones | Replaces the bar of decision 94: about a sixth of the screen in the top right corner, no gap to the edges; own points, top 3 plus the own place, button; the map hint moves to the bottom | bar was still too big, the map should stay visible (user) | 2026-12-22 |
| 97 | Hint goes away | Changes decision 88: the map hint disappears with the first tap on the map, a region, the daily corner or the hint itself; it is back the next time the screen opens | user | 2026-12-22 |
| 98 | Region colours show the place | Replaces decisions 15 and 46: 1st gold, 2nd silver, 3rd bronze (same metal colours), from 4th on the theme's `primary`, last of 4 or more players `error`, not played `outline`; the region sheet says 'place 3 of 12'. Overview has `myRank` and `playerCount` | how you compare counts, not the points (user) | 2026-12-22 |
| 99 | Map view per step | The running map keeps its state, but guess, round result and end screen each get a new view | a moved view kept its old size on Android and looked stretched | 2026-12-22 |
| 100 | Daily pins of others: small | Changes decisions 67 and 91: only a 28 dp picture and a thin line; a tap opens name and points (no distance), one at a time, a tap on it or the map closes it; also on the end screen | the boxes covered the map with 2 players, up to 50 are possible (user) | 2026-12-22 |
| 101 | One round on the end map | A tap on a round in the end screen's list shows only that round on the map, a tap on the total shows all again (the start) | the map was too full (user) | 2026-12-22 |
| 102 | Daily announces itself | Dialog before the daily's first round (same photos for everyone, once a day), the round time starts after it; while playing the title says 'Daily 2/5' | the unfinished daily opens by itself, nobody noticed it was the daily (user) | 2026-12-22 |
| 103 | Guess button on phones | Full-width button in a bar below the photo instead of a small one on it | easier to hit (user) | 2026-12-22 |
| 104 | Panorama start zoom | Changes decision 56: starts zoomed out completely, 110° over the longer side of the view, zoom only goes in (to 35°) | too much turning to look around (user) | 2026-12-22 |
| 105 | End screen on phones | Sheet over the map: closed only the total and the buttons, pulled up the rounds and the ranking in one scrolling list; a tap on a round closes it | the details took more than half of the screen (user) | 2026-12-22 |
| 106 | End of a game | Says "New record! Place N" with confetti, else the own best; the daily says today's place. Read from the region's top 20 after the upload | a record passed without a word (user, test game) | 2026-12-22 |
| 107 | Own score rows | Outline in the main color instead of a fill, in the rankings of all games too | looked like the play button (user) | 2026-12-22 |
| 108 | Start screen | 3 short lines, opaque; colors, privacy and sources behind an info button | too much text, buttons shone through (user) | 2026-12-22 |
| 109 | Round result on phones | The points bar of the desktop, counting up | too plain (user) | 2026-12-22 |
| 110 | Photos | The server leaves out photos by "trekviewed" (logo) and those with snow but no road; hiking trails and cycle paths stay. A region is listed from 50 photos (was 100) | nearly impossible to guess (user) | 2026-12-22 |
| 111 | Unfinished game | Card "You were just playing here" at the bottom right above the hint, slides down when the hint goes | easier to reach and to understand (user) | 2026-12-22 |
| 112 | Button without a guess | Says "Place your pin on the map" and opens the map on a tap | a gray "Guess" didn't say what to do (user) | 2026-12-22 |
| 46 | Conquest colours | Fixed metal colours, the same in every theme: bronze `#CD7F32`, silver `#A8A9AD`, gold `#E6B422`; never played / below bronze = theme `outline` | user (fixed colours approved) | 2026-12-21 |

## Reuse
- `C/games/domain/Highscore.kt:13` `GameId`: new `SCHNEAGGGUESS(daily = true)` and its `leaderboard` spec (`:149`).
- `C/games/data/GameHighscoreRepository.kt` `submitScore` / `getHighscores`: score upload through the existing queue, extended with the region board (see Design).
- `C/games/data/GameSaveRepository.kt` + `C/games/presentation/GameSaveSession.kt`: resume (decision 22).
- `C/sharedUi/map/BaseMap.kt:183` `BaseMap`: selector map, mini guess map, result and end-of-game maps (`onMapClick` gives the guess position).
- `C/schneaggmap/presentation/uielements/SnailTrailLayers.kt`, `C/chatextensions/presentation/route/RouteMapLayers.kt`: patterns for line and polygon layers (outlines, guess lines).
- `C/sharedUi/map/MapAttributionBar.kt`: OpenStreetMap credit on the maps.
- `C/utilities/geo/MapUtils.kt:22` `distanceMeters`, `:50` `formatDistance`: scoring and result text.
- `C/sharedUi/ExtensionFunctions.kt:162` `Modifier.zoomable(ZoomState)`: photo zoom.
- Coil (`coil3-coil-compose`): photo loading.
- `C/games/presentation/GameSelectorViewModel.kt:219` pattern: games list entry.
- Duplicates merged: none found.
- New reusable pieces: `pointInPolygon` / bounding-box diagonal in `C/utilities/geo/` (useful for notification areas and the map later); a region outline map layer in `C/sharedUi/map/` (filled outline coloured per region, tap → region).

`C/` = `composeApp/src/commonMain/kotlin/org/lerchenflo/schneaggchatv3mp/`.

## Design
**Flow:** the app loads regions → the player picks a region (or the daily) → the app asks the server to start a game → the server returns 5 photos with their positions → the phone loads the photos from Mapillary → the player guesses each round on the map → the app scores → daily: each round's guess is uploaded right away (decision 35) → after round 5 the app uploads the game score.

**Server contract (agreed 2026-12-21; server plan `SchneaggchatV3server/docs/schneaggguess-plan.md`, built 2026-12-22, ships before 3.1.3).** Every route needs the token. `day` = epoch millis of 00:00 Europe/Vienna. Region ids: `world`, `europe`, `AT`, `AT-8` (Vorarlberg), `AT-8-80x` (districts), `AT-8-80xyy` (municipalities); a region is listed only with ≥ 100 photos.
1. `GET /games/schneaggguess/regions?version=` → `{version, regions: [{id, parentId?, level, names{en,de,it}, outline: MultiPolygon [[[[lon,lat]]]] or null (World: guess anywhere), diagonalMeters: Long}] | null}`; `regions` null when the version matches; cache list + version. `version` is a String (first 16 hex chars of a SHA-256, sent back unchanged; server session 2026-12-21).
2. `POST /games/schneaggguess/start {regionId}` → `{regionId, photos: [5 × {imageId, url, lat, long, photographer, mapillaryUrl, urlExpiresAt, panorama, compassAngle?}]}` (`panorama: Boolean`, decision 51; `compassAngle: Double?` = degrees clockwise from true north of the photo's centre direction, for a panorama the image's horizontal centre, 0 ≤ angle < 360, null = no compass; Mapillary `computed_compass_angle`, else `compass_angle`; same in the daily and a resumed attempt; confirmed by the server session 2026-12-21, centre convention checked on the Bregenz test panorama: 157.06°); skips your last 50 photos there. 404 unknown region, 429 > 60 starts/hour, 503 Mapillary.
3. `POST /games/schneaggguess/daily/start` → `{day, regionId: "AT-8", photos, guesses: [{round, lat, long, points, timeMillis}], scoreSubmitted}`; first call of the day uses it up, later calls (any device) return the same attempt. 429, 503.
4. `POST /games/schneaggguess/daily/guess {day, round 1-5, lat, long, points 0-5000, timeMillis}` → saved guess; same guess again = 200. 400 out of range, 404 no attempt, 409 day over / round not next / round already guessed differently.
5. `GET /games/schneaggguess/daily/guesses?day=&round=` (decision 91, replaced `/daily/friends`) → `[{userId, lat, long, points, timeMillis}]`; 403 before you guessed that round.
6. `GET /games/schneaggguess/daily/ranking?day=` → `{day, entries: [{rank, userId, username, score, timeMillis, achievedAt}]}`; finished dailies only.
7. `GET /games/schneaggguess/overview` → `[{regionId, myBestScore?, myBestTimeMillis?, myRank?, playerCount, topUserId?, topScore?}]`; dailies count for `AT-8`.
8. `POST /games/upsert {gameId: "SCHNEAGGGUESS", score, timeMillis, + exactly one of regionId | dailyDay}`; daily stored as `AT-8`; a daily total is accepted after midnight once; **409 = already submitted → treat as done**. 400 neither/both, unknown region, bad day, difficulty not MEDIUM, score > 25,000. `upsertbatch` refuses the game.
9. `GET /games/highscores?gameid=SCHNEAGGGUESS&period=` → overall board; `&regionId=` (period ALL_TIME) → region board. Global ranking unchanged, one board.
Credits: outlines © OpenStreetMap contributors (ODbL), Europe from Natural Earth (public domain), photos Mapillary CC-BY-SA with photographer.
User ids (king, friends' pins) resolve through the existing user lookup (`C/chat/data/OfflineFirstUserIdentityRepository.kt`). The server confirmed 2026-12-21: `POST /users/lookup` returns non-friends too (with picture visibility); a deleted king comes back in `deletedUserIds` → neutral placeholder (no picture, no name), no retry. Friends' pins never name deleted users.

**What the client asked the server for** (original proposal, kept for reference) (handed over to `SchneaggchatV3server`; the server designs its side and replies with the contract it built, so the field names below are a proposal):
- **Region list:** only regions with enough photos (decision 31); `id`, `parentId`, `level` (WORLD / CONTINENT / COUNTRY / STATE / DISTRICT / MUNICIPALITY), names (en / de / it), simplified outline (polygon or multipolygon), `diagonalMeters`. Changes rarely; the app caches it.
- **Start game:** input `regionId` or daily. Output: 5 photos, each with `imageId`, `url`, `lat`, `long`, `photographer`, `mapillaryUrl`, `urlExpiresAt`. Daily: the same 5 photos for everyone that day (Vorarlberg, day from 00:00 Europe/Vienna); the first start uses the daily up for that user on every device, and a later start returns the same attempt to resume (decision 13).
- **Score upload:** the existing upsert with game `SCHNEAGGGUESS` plus a board for the region or the daily; a daily result also counts on the Vorarlberg board (decision 36). The global ranking counts one board per user: their best game from any board (decision 18). The shared dialog reads that same overall board with the usual periods (decision 19).
- **Region overview** (for the selector map): per region, the requester's best score (conquest colour) and the all-time #1 (`userId`, score) for the king.
- **Daily ranking:** today's daily scores of all players, for the daily card (decision 34).
- **Daily guesses:** upload your guess right after each round (`round`, `lat`, `long`, `points`, `timeMillis`); the daily total is the sum of the rounds, unplayed rounds count 0 (decision 35); the start-game answer for a resumed daily says which rounds are already done (with their guesses); fetch friends' guesses for a round, only for the caller's accepted friends who already guessed that round, and only after the caller has guessed it.
- **Photo picking (server side):** random point in the region outline → Mapillary search around it → retry until the photo's position (`computed_geometry`, else `geometry`) is inside the outline; fresh photo URLs on every start, never stored long-term (they expire).

**Panorama view (decisions 47-56).** `sharedUi/panorama/`: pure math (sphere mesh, yaw / pitch rotation, perspective projection into `Vertices` with texture coordinates in image pixels; triangles behind the camera are skipped) and a composable that draws an `ImageBitmap` with `Canvas.drawVertices` + `ImageShader`, with drag / pinch / wheel gestures and an exposed view direction (yaw) for the compass. Reusable for other 360° photos later. The photo view picks it when `panorama` is true and the decoded image is 2:1, else the flat view. Compass bearing = `compassAngle` + yaw; needle rotation = −bearing; "face north" animates yaw to −`compassAngle`. The round time starts when the panorama image is decoded, as for a flat photo.

**Client structure** (`games/` feature):
- `domain/schneaggguess/`: region, photo and game models, scoring (`pointsFor(distance, diagonal)`, perfect radius 25 m), conquest tier, round and game state logic.
- `data/`: remote data source + DTOs + repository for regions, game start, region overview, daily guesses; in-memory region cache for the app session.
- `presentation/schneaggguess/`: selector (map with outlines per zoom level, conquest colours, king pictures, region sheet with leaderboard and Play, searchable region list, daily card), round screen (photo + mini map + Guess), round result (line, distance, points, friends' pins in the daily), end-of-game map, perfect-guess badge.

## Compatibility + migration
- New game: older app versions don't know `SCHNEAGGGUESS` and simply don't show it. The server must not break older clients' leaderboard and global ranking calls (new board field optional, MEDIUM / empty by default).
- No local data migration: only a new game save slot.
- The server ships before 3.1.3.

## Security + privacy
- The Mapillary token stays only on the server.
- Phones contact `fbcdn.net` (Meta) directly; the game description gets a short privacy note.
- Friends' pins: only accepted friends, only after you guessed that round yourself, caller identity only from the token (server side).
- Scores are computed by the client and can be faked (accepted, decision 6). The server should still reject anything above 25,000.

## Steps
1. ~~**Server hand-over**~~ - done 2026-12-21, contract above.
2. ~~**Domain**~~ - done 2026-12-21. `Highscore.kt` (`GameId` + leaderboard spec), `domain/schneaggguess/` models + scoring, `utilities/geo/` point-in-polygon + diagonal - compile - rollback: revert the files.
3. ~~**Data layer**~~ - done 2026-12-21 (score upload with `regionId` / `dailyDay` included). DTOs, remote data source, repository, DI in `di/Modules.kt` - compile.
4. **Region selector** - mostly done 2026-12-21: outline layer (`sharedUi/map/RegionOutlineLayers.kt`), level per zoom, conquest colours, region sheet (best score, region board, Play), region list with search, daily opens first (decision 45). Daily card done 2026-12-22 (decisions 60-62), king pictures done 2026-12-22 (decisions 63-66). Step 4 done.
5. **Round screen + result** - mostly done 2026-12-21: zoomable photo + credit + retry, growing guess map (tap), Guess only inside the region, round time, result map with line, distance and points. Friends' pins in the daily done 2026-12-22 (decisions 17, 67-70). Desktop hover for the map done 2026-12-22 (decisions 21, 71). Step 5 done.
6. **End of game + badge + upload + resume** - end-of-game map, perfect-guess badge, score and daily guess upload, game save with URL expiry check - compile. Done 2026-12-21: end-of-game map + round list, score upload (also for a finished daily the server has no total for), perfect badge + confetti, region game save (own non-daily slot `schneaggguess_region`, resumes with the round time so far, dropped when finished or URLs expired), time paused while the app is in the background, Continue card + confirm before another region drops the saved game, daily guesses through the offline queue (sent in one chain with the daily total, 2026-12-22).
7. ~~**Wiring**~~ - done 2026-12-21: `Route.Schneaggguess` + `Route.SchneaggguessGame(regionId?)`, back stack, App entries, games list (daily section), DI.
9. ~~**Panorama data**~~ - done 2026-12-21: `panorama` + `compassAngle` on `SchneaggguessPhoto` (saved games decode with defaults), DTO + mapper.
10. ~~**Panorama renderer**~~ - done 2026-12-21 (emulator demo with the test panorama), - `sharedUi/panorama/` projection math + view composable (image decode capped at 4096×2048, gestures), not wired yet - compile - risk: Android hardware `drawVertices` with an image shader, verify on device.
11. ~~**Panorama in the round**~~ - built 2026-12-21, device test in a real round waits for the server: - photo view picks panorama or flat (2:1 check), '360°' chip, compass needle (both kinds, tap → north in panoramas), EN / DE / IT strings - contrast check, compile, device test with the server session's test photos.
Order: 6 → 9 → 10 → 11 → 8.
8. **Texts + changelog** - EN / DE / IT strings (game description with the privacy note and the Mapillary / OSM credit), delete changed keys from `values-de-rAT`, README changelog - contrast check, compile. Done 2026-12-22 (decision 72); changelog bullet already in README; Vori texts left for `vori-translator`.

Every step: at most 5 files, compile check (when not on a laptop), stop for review.

## Done criteria + verification
- A game in a region and the daily can be played start to finish on Android, iOS and desktop.
- Scores show on the region sheet, in the shared dialog (one overall board, all periods), on the daily card (today's ranking) and in the global ranking (one board).
- Conquest colours and king pictures match the server data.
- The others' pins appear only after you guessed the round; the switch narrows them to friends (decision 91).
- The daily can't be restarted after it was started (also not on another device); it resumes instead.
- Guesses outside the region are ignored; the time only runs while the photo is visible.
- Closing the app mid-game resumes the game; expired photo URLs drop it.
- A 360° round looks around on Android, iOS and desktop; straight lines stay straight; the compass points north (check on the Bregenz test panorama); a non-2:1 panorama shows flat.
- Device test by the user.

## Open points
- Server: Mapillary batch URL fetch and search box limits unchecked (internal); which municipalities reach 50 photos is known only after the first pool run, so the app shows only what `/regions` lists.
- Mapillary access test 2026-12-21 (token in server `.env`, `Authorization: OAuth` header works): Mäder centre had photos; only 1 of 5 random points in Vorarlberg had photos within about 500 m, so the server needs a photo pool or larger searches (sent to the server session); `computed_geometry` filled 10 of 10; photo URL loads without the token. Coverage of the other first-set regions: the server checks it (decision 31).
- The scoring formula is the community version, not official GeoGuessr (decided anyway).
- Size: this is L work for 3.1.3, with the server shipping first.
