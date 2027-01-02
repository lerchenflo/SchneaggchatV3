# Todo

Collected follow-ups, deferred work, open decisions and ideas, so no thought gets lost. **This file is only the index**: one line per item (`id` · effort · title). The full item (details, file:line, where it came from) lives in `todo/<topic>.md`; find it with `grep -n '<id>' todo/<topic>.md` (or the topic file's section) instead of reading every file.

## Rules

- **New item**: append it to the matching priority section of its topic file with the next free id of that file (`- [ ] \`<prefix>-N\` **S|M|L** ...`, ends with where it came from: source + date, file:line), and add its index line here under the same priority and topic. Ids are never reused or renumbered.
- **Done or rejected**: delete the item from its topic file and its line here, in the same change (git history keeps it). No Done section (user, 2026-12-11). No device test lists either.
- **Priority** (the user's sorting): **Next up** = picked by the user, above everything; **P1** data loss, crashes, privacy, broken features; **P2** user-visible bugs, texts, performance; **P3** code quality and architecture, no visible effect; **P4** docs, plans, cosmetics, games, optional ideas; **Side quests** = only when tokens are left over, never picked as next todo unless the user asks (user, 2026-11-20).
- **Effort**: **S** one focused change, under an hour; **M** a few hours, several files, or a decision first; **L** a project of its own that needs a plan. **no code**: the next step is a check, a decision, a doc or server work.
- Inside a priority and topic: no-code items first, then by effort.
- Paths in items: `C/` = `composeApp/src/commonMain/kotlin/org/lerchenflo/schneaggchatv3mp/`.

Topic files: `chat.md` (Chat, messages, media), `notifications.md` (Notifications), `events.md` (Events), `map.md` (Schneaggmap), `chat-extensions.md` (Chat extensions), `feedback.md` (Feedback), `games.md` (Games), `profile.md` (Login, profile, tags, settings), `ui.md` (App UI), `sync.md` (Sync and server), `e2e.md` (Chat model and E2E), `architecture.md` (Code structure), `platforms.md` (Platforms), `texts.md` (Texts and translations), `tooling.md` (Docs and tooling).

## Next up (picked by the user, 2026-11-08)

When the user says "pick next todo", never start on your own: interview the user first (which item, commit first?), offering the open items of this section first, top to bottom. Items keep their effort tag; their priority section is where they came from (P2).

**Next** (user, 2026-12-30):

- `chat-35` · L · Send documents: **in work on the first PC, not for the other one** (user, 2026-12-31) (chat.md)

**For the session on the other PC** (user, 2026-12-31): the open points of the games. Leave the driving of Brennerautobahn as it is until the user approves `game-122`. The 11 files in `C/games/domain/live/racer/` that the server has too must stay the same on both sides.

- `game-114` · S · Live games: number of spectators during a game, hidden when it is 0 (games.md)
- `game-129` · L · New game like Hitster: hear a song, sort it by year; first an own song database, then any Spotify playlist by link, scraped for now (games.md)
- `game-124` · S · Online games: no more warning "This game is not open anymore" when coming back to the app (games.md)
- `game-127` · M · Schneaggguess: horizon is crooked in some 360° photos when turning around, app + server (games.md)
- `game-128` · M · Schneaggguess: sharper photos by default, zoom in further, app + server (games.md)
- `game-126` · S · Schneaggguess: text of the button "Show result" in the daily challenge view is cut off (games.md)
- `game-125` · M · Search field for the games, also finds them by keywords such as the known game they are like (games.md)
- `game-117` · S · no code · Brennerautobahn: how do players learn wheelies, tricks, driver's view, driving off the road (games.md)
- `game-118` · S · no code · Brennerautobahn: guard rails on or off by default (games.md)
- `game-121` · M · Schneaggguess: fewer photos of pure nature, server work, for 3.1.3 (games.md)
- `game-123` · S · Jass: the hard computer player must never lead its last trump, server work (games.md)
- `game-119` · M · Brennerautobahn: tune the computer drivers, server work (games.md)
- `game-19` · M · Online games: what the release needs, tour step and real game invites on Android and iPhone (games.md)
- `game-47` · S · Vori texts of the live games (468 missing), together with the user (games.md)

**Release 3.1.3** (user, 2026-12-19/20; 3.1.2 shipped 2026-12-20): all of it goes into this version.

- `plat-11` · M · Arch Linux: the app in the AUR (platforms.md)
- `chat-35` · L · Send documents (chat.md)
- `chat-29` · L · View-once messages and media (chat.md)
- `chat-41` · M · Quick snap button: setting under Appearance, off by default; camera, text and drawings on top, sent as view once to this chat, built with `chat-29` (chat.md)
- `chat-30` · L · Live activity in chats: who is typing, recording a voice message, creating a poll; right after `chat-29`, interview first, app + server (chat.md)
- `chat-48` · S · Chat list shows when a group gets deleted, e.g. "5 days", on its picture (chat.md)
- `chat-40` · M · "Heard" mark for all voice messages, app + server (chat.md)
- `chat-2` · M · Paste images, videos, files and keyboard stickers into the chat bar on all platforms, after `chat-35` and `chat-29`; tested here first, then an own library (chat.md)
- `chat-44` · M · Links show title and picture of the page, setting to turn it off (on by default) (chat.md)
- `game-121` · M · Schneaggguess: fewer photos of pure nature, on the other PC (games.md)
- `arch-27` · M · Fix all compile warnings from the dependency bumps (architecture.md)
- `chat-43` · L · One viewer for every kind of file, sending videos, PDF and HTML with preview; after `chat-35` (chat.md)

After the 3.1.1 release (shipped 2026-12-10):

- `tool-1` · M · Screenshot tour (tooling.md)
- `tool-2` · M · Store screenshots also for iOS (tooling.md)

**Next important (user, 2026-12-10):** these come right after 3.1.1 (`map-2` moved up to Important, 2026-12-13).

- `map-1` · L · no code · Radar warner (map.md)
- `chat-3` · L · Mandatory answer for chat messages; event invites done as the answer wall (chat.md)

**Important** (user, 2026-12-12): needs a plan with the user first.

- `arch-19` · L · Important: split or remove `GlobalViewModel` (architecture.md)

**Side quests, next up** (user, 2026-12-23): the first ones to take when tokens are left over. Each needs an interview before building.

- `ext-5` · S · Quotes: add from the chat (chat-extensions.md)
- `ext-13` · L · Chat extension "Decision maker": add options, swipe left/right, shared ranking (chat-extensions.md)

**Night run** (user, 2026-12-23): work an agent can do alone, top to bottom. Starts only when the user says "start the night run" (that is the OK for all items here, no interview per item).

**Next night, for the other session** (user, 2026-12-24), the user gives the start and more instructions:

- `game-24` · M · Online games: look at what is still unseen on an emulator (games.md)
- `tool-15` · S · Clean up after the night of 2026-12-23 (tooling.md)

How: start from the newest `main` (server: `beta`, or `live-chat` while that isn't merged), work on an own branch per item, small commits, compile before each. No push to `main` or `beta`, no merge into them. No questions in the night: decide, note it, go on. Changes outside `games/` only where needed, listed in the summary. Ask about the 90 % usage stop at the start. Never touch the real phone, production, or Hufly on the emulators. Helpers for local servers and the build queue: `.scratch/play/` (`server.sh`, `heavy.sh`; only on the Mac, not in git). At the end: finished items out of the list, a short summary of what is done and what is not.

Not for the night, needs the user: `game-19` (server release, proxy, real push, iPhone), `game-20`, `game-21`, and Salt! with friends (`game-22`).

**Top priority** (user, 2026-11-26): these come before everything else below, top to bottom. Each still needs an interview before building.

- `prof-2` · L · Hobby groups (profile.md)
- `chat-1` · M · Chat backgrounds (chat.md)

**Next important** (user, 2026-11-17/18): the items below (the "User names by id" follow-ups are done, 2026-11-20); their order does not matter (user, 2026-11-18), the feedback contribute popup and the feedback tab badges are important. Each needs an interview before building; the open questions are listed in each item. Build one item at a time and don't commit, so the user can review (user, 2026-11-17).

- `noti-1` · M · iOS: reply and "Mark as read" directly from a message notification, like Android (notifications.md)

## For the other session: games and birthday presents (user, 2026-12-24)

The "Test game session" now only builds the app side of what the server session sends it. Everything else about the games is for the other session, top to bottom; interview the user before each item, except where it says otherwise.

**From playing the new games** (user, 2026-12-26): the user plays them and says what to improve. These come first, no interview needed, start right away; ask only when something in an item is unclear.

How it works (user, 2026-12-26, app repo): the user tests on the phone, the "Test game session" looks into it and pushes the points to `main` as items here. The other session pulls `main` often, builds the fixes and pushes them to `main` right away (this replaces "no push to `main`" of the night run for these items). The user builds straight from `main` onto the phone, so it must compile before every push. Finished items out of the list in the same push.

- `game-70` · M · Sound for the live games, Snail Rush first: ask the user before (games.md)

After that:

1. `game-47` · S · Vori texts of the live games (468 missing)

Not now (user, 2026-12-24): `game-20` highscores, `game-21` start from a chat.

## P1: data loss, crashes, privacy, broken features

### Notifications → `notifications.md`
- `noti-3` · M · A push is skipped when its message is already stored

### Sync and server → `sync.md`
- `sync-2` · M · no code · Important: too many unclear socket disconnects on the server
- `sync-15` · M · Important: load all older messages in the background after the initial sync
- `sync-13` · M · Important: load the older media files (older than 7 days, before the server deletes them at 60) in the background

## P2: user-visible bugs, texts, performance

### Chat, messages, media → `chat.md`
- `chat-31` · M · Share a group's old messages with new members, app part (waits for the user's go) (chat.md)
- `chat-39` · M · Voice messages keep playing after leaving the chat, with a player bar at the top
- `chat-40` · M · "Heard" mark for all voice messages
- `chat-4` · S · no code · Voice messages: error popup when recording or playback is refused?
- `chat-6` · S · ImagePickerKMP: bump once a release contains the iOS white-edge fix (PR from the fork) (chat.md)
- `chat-7` · S · Poll edit: removing a sub poll and adding a new one on the same option in one edit is a 400 …
- `chat-9` · M · Mute a chat: menu entry
- `chat-10` · M · `C/sharedUi/text/ComboAnnotationSources.kt:54-58` still resolves the repositories from Koin inside …
- `chat-11` · M · Poll: new dropdown entry in the create popup for a list with presets
- `chat-12` · M · A message can be marked read without being seen
- `chat-13` · L · Rebuild message sending

### Notifications → `notifications.md`
- `noti-4` · M · Clicking a desktop notification does nothing: it neither brings the window to the front nor opens …
- `noti-5` · M · iOS: opening a chat clears all delivered notifications (`IosNotifier.cancelMessageNotifications` …
- `noti-6` · M · iOS: Communication Notifications, Apple's way for chat pushes
- `noti-11` · S · Reaction notifications show in which chat the reaction was sent

### Events → `events.md`
- `event-1` · S · Event re-link to its old group chat: client part
- `event-2` · M · Event detail: the edit pencil opens no edit popup
- `event-3` · M · Events: enter an address instead of coordinates
- `event-7` · S · no code · Old event categories `games-tech` and `meetup` still in the tag catalog
- `event-8` · S · Answer wall: the three buttons of an invite break into two lines in Vori
- `event-9` · S · A group chat added to an existing event gets no picture

### Schneaggmap → `map.md`
- `map-4` · M · Map: quick "seen now" reaction for police and radar
- `map-5` · L · In-app navigation (turn-by-turn)

### Chat extensions → `chat-extensions.md`
- `ext-1` · S · no code · Shared text: verify the server contract
- `ext-2` · M · no code · Shared text: two saves at almost the same moment can lose one edit
- `ext-3` · S · Chat extensions: edit buttons inside a read-only direct chat
- `ext-4` · L · Route planner phase 2, rest

### Feedback → `feedback.md`
- `fb-1` · S · no code · Seed text: "Unterumfragen" (README special features) has no own seed; it falls under …
- `fb-2` · S · Feedback sync known limits (server): a username change does not move `updatedAt`, so `creatorName` …
- `fb-3` · S · Feedback board: "To do" filter for admins, a simple list of what really needs to be done
- `fb-4` · M · Feedback: push to voters when their wish is done, and for new comments (creator + commenters)
- `fb-5` · M · Feedback board: slot machine for random unrated features
- `fb-6` · M · Feedback board: pin specific requests, pinned entries stay on top

### Games → `games.md`
- `game-3` · S · Crossword leaderboard after the change of the puzzles

### Login, profile, tags, settings → `profile.md`
- `prof-9` · S · Password manager fills and saves logins (profile.md)
- `prof-10` · S · Sign-up: show which part of the password is forbidden, or which rule it breaks (profile.md)

### App UI → `ui.md`
- `ui-2` · S · no code · User-tapped actions that fail with a 401 show no feedback any more: since 2026-10-21 …
- `ui-5` · M · Error popup and snackbar live in `App.kt` as `Popup`s on the root window, and a code comment says a …
- `ui-13` · S · Floating buttons with text have no name for screen readers
- `ui-14` · S · Bottom sheets that open half take no taps after being pulled up

### Sync and server → `sync.md`
- `sync-5` · M · `syncUsers()` writes through `AppDatabase.userDao()` directly …

### Login, profile, tags, settings → `profile.md`

### Platforms → `platforms.md`
- `plat-1` · S · iOS update checker
- `plat-2` · M · The desktop app does not scale on high-resolution screens
- `plat-3` · M · Server minimum version instead of the App Store check

### Texts and translations → `texts.md`
- `text-1` · M · no code · Review the big marketing texts in every language

## P3: code quality and architecture

### Chat, messages, media → `chat.md`

### Notifications → `notifications.md`
- `noti-7` · S · no code · An unknown push `_class` now shows the generic "You have new messages" notification

### Schneaggmap → `map.md`
- `map-6` · S · While a coordinate is picked (Schneaggmap event location, route "Verschieben"), `BaseMap` hides the …
- `map-7` · S · `LocationPickOverlay` is shared now (`C/sharedUi/map/LocationPickOverlay.kt`, used by the …
- `map-13` · L · MapLibre Compose 0.22 migration, after 3.1.2 (plan first)

### Games → `games.md`

### Login, profile, tags, settings → `profile.md`
- `prof-4` · S · After the release with `OldServerUrlMigration` is out: remove …
- `prof-5` · S · After the server deploy: make `sortMapUsersByPinned` and `mapSightingPush` non-null in the client's …

### App UI → `ui.md`
- `ui-6` · S · no code · Decide what happens to the custom type scale: `Typography` (`C/app/theme/Typography.kt:33`, Inter / …

### Sync and server → `sync.md`
- `sync-4` · S · no code · Re-check: group change and message sync at the same moment
- `sync-6` · M · no code · Open offline-first ideas from the deleted `plans/OFFLINE_FIRST_ANALYSIS.md` (2026-09; full text in …
- `sync-7` · S · Socket: CLAUDE.md wiring checklist vs `AppJson`
- `sync-8` · M · `UserLocalDataSource.upsertUser` takes the Room `UserEntity` …
- `sync-9` · M · `MessageRepository.applyPushMessage` takes `utilities.notifications.DecodedNotification.Message`, …
- `sync-11` · L · Two writers per table (plan R5):
- `sync-12` · L · Split `OfflineFirstMessageRepository` after the move
- `sync-15` · L · Move sending messages into the offline queue, one queue instead of two

### Chat model and E2E → `e2e.md`
- `e2e-2` · S · no code · Decision for the user, E2E key backup (`plans/E2E_ROADMAP_PLAN.md` section 4.3 "Login secret"): the …
- `e2e-3` · S · no code · Decision for the user, E2E on iOS: the notification extension cannot decrypt, so an encrypted text …
- `e2e-4` · S · Stage 3: the push fallback banner shows the raw push text
- `e2e-5` · S · A message deleted on the server can come back as a local row when a late socket frame or answer for …
- `e2e-6` · L · Road to end-to-end encryption: `plans/E2E_ROADMAP_PLAN.md`
- `e2e-7` · M · no code · Rework the end-to-end encryption plan before implementing it

### Code structure → `architecture.md`
- `arch-1` · S · no code · Verify: `SwipeableCardView` collects its cards by calling `scope.content()` on every recomposition, …
- `arch-3` · S · no code · Decide which feature packages shared code may import:
- `arch-5` · S · `composeApp/src/jvmTest/.../chat/ChatLoadingBenchmark.kt` calls itself a "temporary benchmark" but …
- `arch-6` · S · Hardcoded `.flowOn(Dispatchers.Default)` in ViewModels:
- `arch-7` · S · Domain-to-domain imports the move created: `C/events/domain/Event.kt` imports …
- `arch-8` · S · `ErrorEvent` (`C/app/domain/ErrorChannel.kt`) is UI-shaped: it carries `UiText`
- `arch-9` · S · Nothing forces a caller to use a returned `DataResult`: a bare `repository.write()` call compiles …
- `arch-10` · S · `DataResult<D, E : DataError>`: `E` is `DataError` at every use, and the bound rules out feature …
- `arch-11` · M · Service locator calls via `KoinPlatform.getKoin()` outside ViewModels:
- `arch-12` · M · Cross-feature `presentation/` imports, candidates for `sharedUi/`:
- `arch-13` · M · Cross-feature `data/` imports:
- `arch-14` · M · Composables still resolve platform services themselves (not data-layer classes, so outside the …
- `arch-15` · M · Logging types in `app/`: the Room entity doubles as the domain model:
- `arch-16` · M · taptarget library: drop the custom `CompositionLocal`
- `arch-17` · M · Stable error codes from the server (e.g
- `arch-18` · L · Move UI code out of the domain models (marked "Phase 7 at the latest", not covered by the Phase 7 …
- `arch-20` · L · Inject the global objects `SessionCache`, `SnackbarManager`, `AppLifecycleManager`, …
- `arch-21` · L · Location and media repositories
- `arch-22` · L · Global error/action events as app-level state
- `arch-23` · L · Add tests to everything
- `arch-28` · L · A small set of shared UI components (about 10 to 15), one button everywhere
- `arch-29` · L · Split `composeApp` into several Gradle modules

### Platforms → `platforms.md`
- `plat-6` · M · Several KMP libraries are built against an older material3 than the app resolves (1.12.0-alpha03): …

### Docs and tooling → `tooling.md`
- `tool-5` · S · no code · `CLAUDE.md` requires a `code-reuse-scout` agent and `.claude/code-index.md`, but neither exists here

## P4: docs, plans, cosmetics, games, optional

### Chat, messages, media → `chat.md`
- `chat-18` · S · Image picker: hide the Camera button on a device without a camera (iOS simulator, some iPads), with …
- `chat-19` · S · The "add custom answer" field of a poll inside a message bubble …
- `chat-45` · S · Image picker library: iOS `loadBytes()` may return 2-3x more pixels than its limit, scale 0.0 (chat.md)
- `chat-46` · S · Caption edited while its file or picture uploads is lost, the old one wins (chat.md)
- `chat-47` · S · Logout does not stop a running upload, its answer can land in the emptied database (chat.md)
- `chat-22` · M · Chat top bar onto `ActivityTitle`: `C/chat/presentation/chat/uielements/ChatTopBar.kt` is its own …
- `chat-23` · M · "@" jump button in a group chat (next to the scroll-down button) that jumps to the oldest unread …
- `chat-24` · M · Drafts only keep text: `saveDraft` (`C/chat/presentation/chat/ChatViewModel.kt:202`, `// todo wenn …
- `chat-25` · M · Idea: mark a chat read or unread from a long press in the chat list, ideally synced through the …
- `chat-26` · L · Idea: pin messages
- `chat-27` · L · Idea: vote that a user must change an ugly profile picture (at least 50 % of the users who chatted …
- `chat-28` · L · Idea: drunk mode
- `chat-30` · L · Live activity in chats ("typing…", voice, poll) + setting to hide your online status
- `chat-38` · M · Message bubbles of the games chat (small corner, picture and name on the first message) in the normal chat too
- `chat-42` · M · Messages with an expiry date
- `chat-49` · M · Keep a view-once picture: receiver saves it, sender sees it, it becomes a normal picture

### Notifications → `notifications.md`
- `noti-9` · M · Optional from the conversation docs: publish the conversation shortcut also when the user opens or …
- `noti-10` · L · Image messages show only the text "Image" in the notification, no preview

### Events → `events.md`
- `event-4` · S · Events sort order in the top bar: `C/events/presentation/EventsScreen.kt:73` could get a sort …
- `event-5` · M · Events: show invitations better, maybe on the home screen

### Schneaggmap → `map.md`
- `map-9` · S · Friend compass: name and distance labels of friends close together lie on top of each other (store …
- `map-10` · M · Map entry info card: small summary row with the entry's ratings …
- `map-11` · L · Idea: reviews on map entries with image, text and stars, fetched live on click (label: "Cool aber …

### Chat extensions → `chat-extensions.md`
- `ext-7` · S · Route planner, to check on a device: Google Maps directions links take up to 9 waypoints in the app …
- `ext-8` · S · Route planner: the order rules (`sortIndexUpdates`, `insertPosition`, `timeOrderPosition`, …
- `ext-10` · M · Idea: chat extension "Wichteln" (Secret Santa): assigns every member of the group someone to give a …
- `ext-11` · L · Group extension: draw together
- `ext-12` · L · Idea: chat extension "Bingo" (user, 2026-12-11): members enter bingo fields for a trip or evening …

### Games → `games.md`
- `game-14` · M · Schneaggguess background music
- `game-15` · S · Schneaggguess: best players of a region easier to see
- `game-19` · M · with the release · Online games: what the release needs (server first, proxy, tour step, real push)
- `game-20` · M · Online games: highscores
- `game-21` · M · Online games: start and join from a chat (plan first)
- `game-22` · M · Salt!, the online game with an impostor: test with friends, look of the rooms
- `game-47` · S · Vori texts of the live games (468 missing)
- `game-56` · S · Schneaggman: two of the four ghosts look the same (user decides on a color) (games.md)
- `game-98` · L · Optional, not now, only when the user says so: new online game like Splatoon, the players pee the colour on the ground, teams, bridges, app and server together (games.md)
- `game-110` · S · no code · Brennerautobahn: hairpins at 60 km/h, look again with the user once drifting is tested (games.md)
- `game-116` · S · Brennerautobahn: the road of a free ride ends after 120 km (games.md)
- `game-122` · M · **Wait for the user's OK** · Brennerautobahn: lower jumps, above all in a drift, better handling off the road (games.md)
- `game-120` · M · Optional: Brennerautobahn: very steep ground between two close legs of a hairpin (games.md)
- `game-101` · L · Not now, decide with the user first: Brennerautobahn: catch-up motorcycle and gadgets (games.md)
- `game-93` · L · Optional, not now: Brennerautobahn: roadblocks that close one lane, app and server together (games.md)

### Login, profile, tags, settings → `profile.md`
- `prof-6` · S · no code · Hobby filter in the chat selector: decide how group chats behave (hide them, event groups by their …
- `prof-7` · M · no code · "I'm free now" mode

### App UI → `ui.md`
- `ui-8` · M · Bottom navigation: Feedback as an optional screen

### Platforms → `platforms.md`
- `plat-7` · S · no code · Due March 2027 (user, 2026-11-20): switch the app icon back from winter to default
- `plat-8` · S · Old V3 debug launcher pictures are dead files: …
- `plat-9` · S · Desktop icon has almost no border: the logo fills 976 of 1024 px in …
- `plat-10` · L · In-app updater for desktop
- `plat-12` · M · Android: native crash right after opening the app, seen once, cause open (platforms.md)

### Texts and translations → `texts.md`
- `text-4` · S · Screen reader texts: low priority, keep them cheap
- `text-6` · S · SchneaggaHus instructions (`games_schneaggahus_instructions`) could mention the new shapes on …
- `text-7` · M · Feature quiz: add and fix questions

### Docs and tooling → `tooling.md`
- `tool-7` · S · no code · Compose resource generator goes stale after many string edits (twice on 2026-11-16): once the …
- `tool-11` · M · no code · The project skill `schneaggchat-flow-stability` describes code that no longer exists: 25 …
- `tool-12` · M · no code · Plans that still name old classes and paths:
- `tool-13` · S · Demo seed: set the app settings through the preferences file, not by tapping (tooling.md)
- `tool-14` · S · Contrast checker crashes on `colors = if (...) cardColors(...) else cardColors()` (tooling.md)
- `tool-16` · S · Debug app on Android 17 can't reach a test server in the local network (tooling.md)

## Side quests

Done only when tokens are left over (user, 2026-11-20). Each needs an interview before building.

### App UI → `ui.md`
- `ui-11` · L · Design system: paddings, corners etc. in one place; all buttons via `NormalButton`, then more shared UI items

### Docs and tooling → `tooling.md`
- `tool-3` · L · Click test for Android and iOS, reusable for all projects
