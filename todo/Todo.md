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

**Release 3.1.2** (user, 2026-12-10; 3.1.1 shipped 2026-12-10): carried over from 3.1.1, it did not make it in. Also planned for 3.1.2: the Firebase Installation ID and the new-friend tag search (Next important below), and the version-based map sync (built last, shortly before the release, see the block below).

- `sync-1` · M · Every enum read from the server needs a fallback (sync.md)

After the 3.1.1 release (shipped 2026-12-10):

- `ui-1` · S · Chats → Events via the bottom navigation must not load the map (ui.md)
- `tool-1` · M · Screenshot tour (tooling.md)
- `tool-2` · M · Store screenshots also for iOS (tooling.md)
- `tool-3` · L · Automated click test on the Android emulator and the iOS simulator at the same time (tooling.md)

**Next important (user, 2026-12-10):** these three come right after 3.1.1.

- `map-1` · L · no code · Radar warner (map.md)
- `chat-3` · L · Mandatory answer for chat messages and event invites (chat.md)
- `map-2` · M · Map sync: version-based instead of id + updatedAt, plus gzip (map.md)

**Top priority** (user, 2026-11-26): these come before everything else below, top to bottom. Each still needs an interview before building.

- `prof-2` · L · Hobby groups (profile.md)
- `chat-1` · M · Chat backgrounds (chat.md)

**Next important** (user, 2026-11-17/18): the items below (the "User names by id" follow-ups are done, 2026-11-20); their order does not matter (user, 2026-11-18), the feedback contribute popup and the feedback tab badges are important. Each needs an interview before building; the open questions are listed in each item. Build one item at a time and don't commit, so the user can review (user, 2026-11-17).

- `chat-2` · M · Paste images and keyboard stickers into the chat bar (chat.md)
- `noti-1` · M · iOS: reply and "Mark as read" directly from a message notification, like Android (notifications.md)
- `noti-2` · M · Register the Firebase Installation ID (FID) instead of the FCM token (notifications.md)
- `prof-1` · M · New-friend tag search is not user-friendly (profile.md)
- `game-1` · L · New game: Honeycomb puzzle / Wabenrätsel (games.md)

## P1: data loss, crashes, privacy, broken features

### Notifications → `notifications.md`
- `noti-3` · M · A push is skipped when its message is already stored

### Login, profile, tags, settings → `profile.md`
- `prof-3` · S · Password manager autofill everywhere a password is entered

### Sync and server → `sync.md`
- `sync-2` · M · no code · Important: too many unclear socket disconnects on the server

## P2: user-visible bugs, texts, performance

### Chat, messages, media → `chat.md`
- `chat-4` · S · no code · Voice messages: error popup when recording or playback is refused?
- `chat-5` · S · Group creator (normal mode): a ticked friend looks unticked again when their chat row changes while …
- `chat-6` · S · ImagePickerKMP: once a release contains the iOS camera metadata fix (PR from the fork …
- `chat-7` · S · Poll edit: a lower `maxAnswers` drops each user's oldest votes without the warning; …
- `chat-8` · S · Unread divider below a picture, voice message or poll
- `chat-9` · M · Mute a chat: menu entry
- `chat-10` · M · `C/sharedUi/text/ComboAnnotationSources.kt:54-58` still resolves the repositories from Koin inside …
- `chat-11` · M · Poll: new dropdown entry in the create popup for a list with presets
- `chat-12` · M · A message can be marked read without being seen
- `chat-13` · L · Rebuild message sending
- `chat-14` · L · Send more things offline: highscores and everything else that needs the network today, not only …

### Notifications → `notifications.md`
- `noti-4` · M · Clicking a desktop notification does nothing: it neither brings the window to the front nor opens …
- `noti-5` · M · iOS: opening a chat clears all delivered notifications (`IosNotifier.cancelMessageNotifications` …
- `noti-6` · M · iOS: Communication Notifications, Apple's way for chat pushes

### Events → `events.md`
- `event-1` · S · Event re-link to its old group chat: client part
- `event-2` · M · Event detail: the edit pencil opens no edit popup
- `event-3` · M · Events: enter an address instead of coordinates

### Schneaggmap → `map.md`
- `map-3` · S · no code · Server README sync: the client `C/schneaggmap/README.md:33` `DateTimeDef(showNow)` row (Now button …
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
- `fb-4` · M · Feedback: push to voters when their wish is done
- `fb-5` · M · Feedback board: slot machine for random unrated features
- `fb-6` · M · Feedback board: pin specific requests, pinned entries stay on top

### Games → `games.md`
- `game-2` · S · C coding game: contrast too low
- `game-3` · S · English crossword leaderboard after the switch to generated puzzles

### App UI → `ui.md`
- `ui-2` · S · no code · User-tapped actions that fail with a 401 show no feedback any more: since 2026-10-21 …
- `ui-3` · S · A failed email verification send still arms the 2 minute throttle, because …
- `ui-4` · S · The popup queue in `App.kt` shows every event for its full duration, the same error twice takes 10 s
- `ui-5` · M · Error popup and snackbar live in `App.kt` as `Popup`s on the root window, and a code comment says a …

### Sync and server → `sync.md`
- `sync-3` · - · no code · Server push items moved
- `sync-4` · M · Server: socket push after every user/group mutation
- `sync-5` · M · `syncUsers()` writes through `AppDatabase.userDao()` directly …

### Platforms → `platforms.md`
- `plat-1` · S · iOS update checker
- `plat-2` · M · The desktop app does not scale on high-resolution screens
- `plat-3` · M · Server minimum version instead of the App Store check

### Texts and translations → `texts.md`
- `text-1` · M · no code · Review the big marketing texts in every language
- `text-2` · S · German typo: `share_location_global_info` in `values-de/strings.xml` says "AusgewähltenFreunden" …

## P3: code quality and architecture

### Chat, messages, media → `chat.md`
- `chat-15` · S · Shared content screen (`C/chat/presentation/chatdetails/sharedcontent/SharedContentScreen.kt`): …
- `chat-16` · M · One `mediaPath` for image and voice messages

### Notifications → `notifications.md`
- `noti-7` · S · no code · An unknown push `_class` now shows the generic "You have new messages" notification
- `noti-8` · S · `AndroidNotifier.cancelNotification` …

### Schneaggmap → `map.md`
- `map-6` · S · While a coordinate is picked (Schneaggmap event location, route "Verschieben"), `BaseMap` hides the …
- `map-7` · S · `LocationPickOverlay` is shared now (`C/sharedUi/map/LocationPickOverlay.kt`, used by the …

### Games → `games.md`
- `game-4` · S · Games: use the shared app language

### Login, profile, tags, settings → `profile.md`
- `prof-4` · S · After the release with `OldServerUrlMigration` is out: remove …
- `prof-5` · S · After the server deploy: make `sortMapUsersByPinned` and `mapSightingPush` non-null in the client's …

### App UI → `ui.md`
- `ui-6` · S · no code · Decide what happens to the custom type scale: `Typography` (`C/app/theme/Typography.kt:33`, Inter / …
- `ui-7` · S · Other themes still have low contrast on the sent bubble after the 2026-11-05 switch to …

### Sync and server → `sync.md`
- `sync-6` · M · no code · Open offline-first ideas from the deleted `plans/OFFLINE_FIRST_ANALYSIS.md` (2026-09; full text in …
- `sync-7` · S · Socket: CLAUDE.md wiring checklist vs `AppJson`
- `sync-8` · M · `UserLocalDataSource.upsertUser` takes the Room `UserEntity` …
- `sync-9` · M · `MessageRepository.applyPushMessage` takes `utilities.notifications.DecodedNotification.Message`, …
- `sync-10` · M · Edge case: a `BadRequest` / `Conflict` response deletes the row by local PK …
- `sync-11` · L · Two writers per table (plan R5):
- `sync-12` · L · Split `OfflineFirstMessageRepository` after the move

### Chat model and E2E → `e2e.md`
- `e2e-2` · S · no code · Decision for the user, E2E key backup (`plans/E2E_ROADMAP_PLAN.md` section 4.3 "Login secret"): the …
- `e2e-3` · S · no code · Decision for the user, E2E on iOS: the notification extension cannot decrypt, so an encrypted text …
- `e2e-4` · S · Stage 3: the push fallback banner shows the raw push text
- `e2e-5` · S · A message deleted on the server can come back as a local row when a late socket frame or answer for …
- `e2e-6` · L · Road to end-to-end encryption: `plans/E2E_ROADMAP_PLAN.md`

### Code structure → `architecture.md`
- `arch-1` · S · no code · Verify: `SwipeableCardView` collects its cards by calling `scope.content()` on every recomposition, …
- `arch-2` · S · no code · Test names: Kotlin/Native rejects `,` (and `.` `:` `;` `/` `<` `>` `[` `]`) in backtick function …
- `arch-3` · S · no code · Decide which feature packages shared code may import:
- `arch-4` · S · List section header text is copied in 3 places, each private: …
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
- `arch-19` · L · Refactor / split `GlobalViewModel`
- `arch-20` · L · Inject the global objects `SessionCache`, `SnackbarManager`, `AppLifecycleManager`, …
- `arch-21` · L · Location and media repositories
- `arch-22` · L · Global error/action events as app-level state
- `arch-23` · L · Add tests to everything

### Platforms → `platforms.md`
- `plat-4` · S · minSdk is 29 now (2026-11-27): the `SDK_INT >= Q` check in …
- `plat-5` · S · Desktop data folder logic is copied in 4 places …
- `plat-6` · M · Several KMP libraries are built against an older material3 than the app resolves (1.12.0-alpha03): …

### Docs and tooling → `tooling.md`
- `tool-4` · S · no code · Ask the user about every user-facing behavior the plan deferred for later
- `tool-5` · S · no code · `CLAUDE.md` requires a `code-reuse-scout` agent and `.claude/code-index.md`, but neither exists here
- `tool-6` · S · Code comments name plan files that were deleted on 2026-11-12 (text is in git at `ca7d0ee7`): …

## P4: docs, plans, cosmetics, games, optional

### Chat, messages, media → `chat.md`
- `chat-17` · S · `DesktopPictureManager.downscaleImage` …
- `chat-18` · S · Image picker: hide the Camera button on a device without a camera (iOS simulator, some iPads), with …
- `chat-19` · S · The "add custom answer" field of a poll inside a message bubble …
- `chat-20` · S · Sync details popup: show how many items were synced
- `chat-21` · M · Idea: save storage with received / camera images: the app keeps only a display-size copy, the …
- `chat-22` · M · Chat top bar onto `ActivityTitle`: `C/chat/presentation/chat/uielements/ChatTopBar.kt` is its own …
- `chat-23` · M · "@" jump button in a group chat (next to the scroll-down button) that jumps to the oldest unread …
- `chat-24` · M · Drafts only keep text: `saveDraft` (`C/chat/presentation/chat/ChatViewModel.kt:202`, `// todo wenn …
- `chat-25` · M · Idea: mark a chat read or unread from a long press in the chat list, ideally synced through the …
- `chat-26` · L · Idea: pin messages
- `chat-27` · L · Idea: vote that a user must change an ugly profile picture (at least 50 % of the users who chatted …
- `chat-28` · L · Idea: drunk mode

### Notifications → `notifications.md`
- `noti-9` · M · Optional from the conversation docs: publish the conversation shortcut also when the user opens or …
- `noti-10` · L · Image messages show only the text "Image" in the notification, no preview

### Events → `events.md`
- `event-4` · S · Events sort order in the top bar: `C/events/presentation/EventsScreen.kt:73` could get a sort …
- `event-5` · M · Events: show invitations better, maybe on the home screen

### Schneaggmap → `map.md`
- `map-8` · S · `LocationType.FOOD_AUSTRIAN` is in no `LocationGroup` (schneaggmap/domain/LocationData.kt:244), so …
- `map-9` · S · Friend compass: name and distance labels of friends close together lie on top of each other (store …
- `map-10` · M · Map entry info card: small summary row with the entry's ratings …
- `map-11` · L · Idea: reviews on map entries with image, text and stars, fetched live on click (label: "Cool aber …

### Chat extensions → `chat-extensions.md`
- `ext-5` · S · no code · Important (user, 2026-11-12): Group extensions: quotes have no screen yet
- `ext-6` · - · no code · - no code Group extensions plan is out of date (2026-10-29, branch `groupextensions`): …
- `ext-7` · S · Route planner, to check on a device: Google Maps directions links take up to 9 waypoints in the app …
- `ext-8` · S · Route planner: the order rules (`sortIndexUpdates`, `insertPosition`, `timeOrderPosition`, …
- `ext-9` · S · Group extensions: brief "no longer exists" flash after deleting
- `ext-10` · M · Idea: chat extension "Wichteln" (Secret Santa): assigns every member of the group someone to give a …
- `ext-11` · L · Group extension: draw together
- `ext-12` · L · Idea: chat extension "Bingo" (user, 2026-12-11): members enter bingo fields for a trip or evening …
- `ext-13` · L · Idea: chat extension "Decision maker" (user, 2026-12-11): every member adds options, then everyone …
- `ext-14` · - · - Group extensions: route reorder saves one call per moved point (2026-10-29): user decision, Int …

### Games → `games.md`
- `game-5` · L · no code · Schneagg Rodeo worlds behind doors
- `game-6` · M · Schneagg Rodeo UX update (input, portrait view, fairness): implement `plans/RODEO_UX_PLAN.md` (17 …
- `game-7` · M · Schneagg Rodeo follow-ups
- `game-8` · L · Schneagg Rodeo item shop
- `game-9` · L · Games: rewrite or align `games/` with the feature structure (low priority, games rule):
- `game-10` · L · Idea: live online Jass game, similar to Mohrajass (label: "Cool aber bruchts des wirklich")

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

### Texts and translations → `texts.md`
- `text-3` · S · Vori: `featurequiz_wake_question`, `featurequiz_wake_explanation`, `featurequiz_wake_none` missing …
- `text-4` · S · Screen reader texts: low priority, keep them cheap
- `text-5` · S · Italian own birthday text differs between platforms: `ownBirthdayBody` in …
- `text-6` · S · SchneaggaHus instructions (`games_schneaggahus_instructions`) could mention the new shapes on …
- `text-7` · M · Feature quiz: add and fix questions

### Docs and tooling → `tooling.md`
- `tool-7` · S · no code · Compose resource generator goes stale after many string edits (twice on 2026-11-16): once the …
- `tool-8` · S · no code · Build flake: one run of the five compile tasks together failed with `FileNotFoundException` for …
- `tool-9` · S · no code · `GroupDeleteDelay` went to `C/events/domain/`, not `chat/domain/`: despite the `Group*` name it is …
- `tool-10` · S · no code · Decisions to review:
- `tool-11` · M · no code · The project skill `schneaggchat-flow-stability` describes code that no longer exists: 25 …
- `tool-12` · M · no code · Plans that still name old classes and paths:

## Side quests

Done only when tokens are left over (user, 2026-11-20). Each needs an interview before building.

### Chat, messages, media → `chat.md`
- `chat-29` · L · View-once messages, Snapchat-like, devs first

### Games → `games.md`
- `game-11` · L · Schneagg.io + game sessions/lobby
