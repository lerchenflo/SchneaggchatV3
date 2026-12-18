# Offline queue - Plan
Status: done (device test on Android 2026-12-16) · Date: 2026-12-12 (approved 2026-12-12) · To-do: `sync-14`

Paths: `C/` = `composeApp/src/commonMain/kotlin/org/lerchenflo/schneaggchatv3mp/`.

## Goal
A change made without internet counts at once on this device and is sent by itself when the connection is
back. First case: answering event invites, where a card has to leave the answer wall right away. Today only
messages can wait; every other change fails with an error, and a setting changed offline never reaches the server.

## Scope / non-goals
- **In:** answers and changes (event answers, reactions, poll votes, message edits and deletes, read state, mute,
  settings, profile, friend requests, sharing permissions) and game highscores.
- **Not now:** sending messages (keeps its own queue, #3), creating new things offline (events, map places, list
  items, groups, feedback: they need a local id until the server answers).
- **Never:** login, password, searches, username (may be taken), waking a friend (wrong hours later), admin actions.

## Decisions
| # | Question | Decision | Why | Date |
|---|---|---|---|---|
| 1 | Approach | One table of waiting actions (what the user did, not the raw request) | a `sent` field can't say what changed and touches every table and query; the raw request can't show the change before it is sent | 2026-12-12 |
| 2 | Where | A table in the existing database, no second file (user) | an update needs internet, and with internet the queue empties itself; the answer and the waiting action live in one database. Accepted: an update that changes the database drops what still waits (rare, mostly an iPhone with the app swiped away) | 2026-12-12 |
| 3 | Messages | Left out for now (user) | their queue works; moving them in is its own to-do (`sync-15`) | 2026-12-12 |
| 4 | Showing the change | Tables keep only what the server said; waiting actions are laid on top when reading, in the repository | queries stay as they are, a sync can't overwrite the change, undoing means deleting the action | 2026-12-12 |
| 5 | Join offline | Shows "You're going" like online; refused later: error message, the answer is removed (user) | user | 2026-12-12 |
| 6 | Waiting mark | None (user) | these changes are almost never refused | 2026-12-12 |
| 7 | Error when refused later | Only where it matters: event answers, edited messages, friend requests, profile, settings. Silent: reactions, votes, read state, opened events (user) | a message about an old reaction confuses | 2026-12-12 |
| 8 | Two devices | Last arrival wins, no headers (user, changed) | two devices with one offline and two different answers are rare; a check needs a server field on every queued request (headers) or a sync before each send | 2026-12-12 |
| 9 | Logout | A small info line in the logout dialog, always shown: unsent messages and changes will be lost (user, changed) | logging out is rare; checking whether something waits was not worth 4 more files | 2026-12-13 |
| 10 | Order | Events first, release 3.1.2 waits for them (user); then chat changes, settings and profile, highscores | a mistake costs least there | 2026-12-12 |
| 11 | Same thing changed twice while waiting | The newer action replaces the waiting one; "opened" never replaces an answer | only the last choice matters | 2026-12-12 |
| 12 | Tour step | None | nothing new to tap | 2026-12-12 |
| 13 | Part B scope | Reactions, poll votes on existing options, message edit and delete; not read state and mute (user) | read state is sent again when the chat opens; mute is rare | 2026-12-13 |
| 14 | New poll option offline | Online only, as today (user) | it needs the server's id; a resend could create it twice | 2026-12-13 |
| 15 | Delete refused later | Error popup, the message shows again (user) | the user would think it is gone | 2026-12-13 |
| 16 | Reactions on the server | Server 3.1.2 (commit acbb458, 2026-12-13): `ReactionRequest.add: Boolean` required, no toggle any more (user, server side: apps 3.1.1 and older get 400 on reactions). Repeats are 200 no-ops with the unchanged message: reaction, delete (403 if the caller lost access meanwhile), edit with the same text, vote on an existing option (also after the poll closed) | a resend must not toggle the reaction off or show a false refusal | 2026-12-13 |
| 17 | Part C scope | Friend requests only: send, accept, decline, cancel (user) | the rest is rare or needs internet anyway | 2026-12-13 |
| 18 | Accept offline | The request leaves the list at once, the new chat comes when the server took it (user) | the chat id comes from the server | 2026-12-13 |
| 19 | Remove friend, sharing, profile, picture, e-mail | Online only (user) | rare and final; picture too big to wait; e-mail needs the mail | 2026-12-13 |
| 20 | Repeated decline on the server | Handed over 2026-12-13: decline / cancel with nothing pending answers 200 without change (user) | a resend after a lost answer showed a false error | 2026-12-13 |
| 21 | Part D scope | Own scores of all single-player games and the Rodeo friend scores; the shared-phone upload (Undercover, Tic-Tac-Toe, Four in a row) stays online only (user) | those games count wins, a repeat would count twice; they have retry / skip buttons | 2026-12-14 |
| 22 | Day / week board of an offline game | The day it reaches the server (user) | no server change | 2026-12-14 |

## Reuse
- Error rules: `isTransient()` (`C/app/domain/DataError.kt`) and `rejectsMessageForGood()` (private in
  `C/chat/data/OfflineFirstMessageRepository.kt`), which moves to `DataError.kt` so both queues share it.
- Triggers: the four places that already call `sendOfflineMessages` (three in `C/app/GlobalViewModel.kt`, one in
  `C/chat/presentation/chatselector/ChatSelectorViewModel.kt`) and the background sending on Android and iOS
  (`C/chat/data/BackgroundMessageSender.kt`). Nothing new starts the queue.
- Remote and local data sources and `ChatResponseWriter` stay as they are.
- New and reusable: the package `C/offlinequeue/`. A new action needs its class, `handles` + `send` in its feature's repository and one overlay function (no sender class per feature, user 2026-12-12).
- Not copied: the locks and busy-wait of the message queue.

## Design

### Table `queued_actions`
`id` (random UUID), `target` (e.g. `event:<id>`), `payload` (the action as JSON),
`createdAt`, `attempts`, `refusal` (server's reason, null while waiting). Cleared on logout with every other table.

### Parts
- `offlinequeue/domain/QueuedAction.kt`: sealed, serializable list of everything that works offline. First entry
  `EventAnswer(eventId, eventTitle, status, joinsGroup, answeredAt)`; the title is stored for the error message, the time
  is shown in the participation overview while it waits.
- `offlinequeue/domain/OfflineQueue.kt`: `submit(action)`, the flow of waiting actions, `sendWaiting()`; and
  `QueuedActionSender`, implemented by the feature's repository: online and offline run the same send code. The queue
  loads its senders lazily (`lazy { getAll() }`, like `MessageHandler`'s lazy `ChatRepository`), so no dependency cycle.
- `offlinequeue/data/RoomOfflineQueue.kt`: the only class that sends.

### Flow
1. `submit` stores the action, replacing a waiting one for the same thing. The screen changes at once.
2. Known offline: done, it waits. Otherwise it is sent right away and the caller gets the result, so a refusal
   while online shows the same error as today.
3. Sending: one run at a time, oldest first.
   - Sent: the sender stores the server's answer, then the action is removed (no transaction: a crash in between
     only sends it again, which changes nothing, since every queued request ignores a repeat).
   - No connection, rate limit, session or server trouble: the run stops, everything keeps waiting.
   - Refused for good: the change is undone. If a caller waits, it shows the error. If not, the reason is kept
     and shown at the next chance the app is open, then deleted (silent kinds are deleted at once, #7).
   - Unclear error: the action is skipped for this run; after 10 attempts it counts as refused.
   - An answer that can't be read counts as sent; the next sync brings the row.

### Events
- `getAllEventsFlow()` and `getEventFlowForChat()` lay the own waiting answer over the event before anything else
  runs, so wall, list, detail screen, map and calendar follow without changes.
- `setEventParticipation` and `joinEvent` submit. `joinEvent` returns no chat id while waiting: the event screen
  then stays open instead of opening the group chat.
- Offline past the sign-up deadline: the event stays visible as "going" until the server refuses.

## Server contract (parts B and D, handed over at their start)
- No headers. Whatever arrives last wins (#8).
- **Part A (events): no server change.** A repeated answer or join already changes nothing. The sign-up deadline
  counts at arrival, not at the tap (the server already does this).
- A field only on requests where a repeat breaks something, each decided in its part:
  - reaction (part B): explicit add / remove instead of the toggle (server `MessageService.kt:638`: the same emoji
    again removes it, so a repeat after a lost answer would undo the reaction);
  - highscore (part D): nothing needed (#21, #22), the server keeps the best result and the shared-phone upload stays online.
- Poll votes (`selected: true/false`), edits, deletes, read state, mute and settings already ignore a repeat.

## Compatibility + migration
- Database version 114; the local database is rebuilt as with every change. The store demo seed
  (`storeassets/demo/`) has to accept 114.
- An action an app version can't read any more is deleted and logged.

## Security + privacy
- Actions go through the existing endpoints with the user's token; the server checks rights at arrival.
- No message content is stored twice.
- Logout (also a session that ends by itself) deletes what is waiting; the logout dialog says so (#9).

## Steps
**Part A: events, for 3.1.2**
1. [x] Table, action and interface - `QueuedAction.kt`, `OfflineQueue.kt`, `QueuedActionEntity.kt`, `Daos.kt`, `Database.kt`.
2. [x] Sending - `RoomOfflineQueue.kt`, `QueuedActionEntityMapper.kt`, `DataError.kt` (`rejectsForGood`), `OfflineFirstMessageRepository.kt` (only the moved rule), `Modules.kt`.
3. [x] Overlay and lazy senders - `EventParticipation.kt` (`withWaitingAnswer`), `QueuedAction.kt` (answer time for the
   participation overview), `OfflineQueue.kt`, `RoomOfflineQueue.kt`, `Modules.kt`.
4. [x] Repository sends through the queue and is the event sender - `OfflineFirstEventRepository.kt`, `EventRepository.kt`,
   `Modules.kt` (bound as `QueuedActionSender`), `EventDetailViewModel.kt` (no chat id while waiting: the screen stays),
   `FakeEventRepository.kt`.
5. [x] A waiting join shows as going - `Event.kt` (`ownJoinWaiting`, not stored), `EventParticipation.kt` (`withWaitingAnswer`
   sets it, `isJoinedBy` counts it, so the invite list drops the event too), `EventDetailScreen.kt` ("You're going" instead of
   "Open chat" while the group isn't there), `OfflineFirstEventRepository.kt`.
6. [x] Send on reconnect - `GlobalViewModel.kt` (app resume, the 5 s online check, opened from a notification). Not in the
   chat list refresh: the 5 s check already covers it, and its test would need a fake queue.
7. [x] Show late refusals - `OfflineQueue.kt` (refusals flow + dismiss), `RoomOfflineQueue.kt`, `Daos.kt`, `GlobalViewModel.kt`
   (popup through the error channel), `strings.xml`.
8. [x] Send with the app closed - `BackgroundSender.kt` (was `BackgroundMessageSender`; messages, then actions; the job
   runs while either waits), `SendWaitingMessagesWorker.kt` (class, work name and iOS task id unchanged: stored by name),
   `IosBackgroundSending.kt`, `Modules.kt`.
9. [x] Logout info line - `PrivacyAndSecuritySettings.kt`, `strings.xml`.
10. [x] German and Italian texts, changelog (+ feature quiz to-do, server seed to-do), `answer-wall-plan.md`.
11. [x] Demo seed for database 114 (also clears `queued_actions`) - `seed_demo_data.py`, `apply_demo_data.sh`, `HOW-TO-RECREATE.md`.

**Part B: chat changes** (reactions, poll votes, message edit and delete) · interview 2026-12-13, decisions #13-#16.
- Actions: `Reaction(messageId, chatId, content, add, reactedAt)` (target `reaction:<message>:<content>`, silent),
  `PollVote(messageId, chatId, optionId, selected, votedAt)` (target `vote:<message>:<option>`, silent),
  `MessageEdit(messageId, chatId, content)` and `MessageDelete(messageId, chatId)` (both target `message:<id>`, error
  popup when refused later; a delete replaces a waiting edit, an edit never replaces a waiting delete).
- Overlay: one domain function lays the own waiting changes over a message (reaction added / removed, own vote set,
  new text + edited, hidden when deleted), used in the message flows of the chat screen. The chat list preview keeps
  the server's last message until it is sent (rare: an offline edit or delete of the newest message).
- Unchanged: edits of a message that is not sent yet stay local as today; a new custom poll option needs internet (#14).
1. [x] Actions, overlay and late refusal texts - `QueuedAction.kt` (`MessageReaction`, `PollOptionVote`, `MessageEdit`,
   `MessageDelete`), `Message.kt` (`withWaiting*`), `Poll.kt` (`withOwnVote`), `GlobalViewModel.kt` (popup for edit and delete,
   none for the silent kinds), `strings.xml`. Together, since new kinds break the exhaustive `when` of the popup.
2. [x] Message repository through the queue, it is the sender; overlay in the message flows - `OfflineFirstMessageRepository.kt`,
   `Modules.kt`, maybe `MessageRepository.kt` / `FakeMessageRepository.kt`.
3. [x] Reaction `add` field, always sent (server 3.1.2 requires it, decision #16); the caller decides add or remove
   from the own reactions - `MessageNetworkDtos.kt`, `KtorMessageRemoteDataSource.kt`, `MessageRemoteDataSource.kt`.
4. [x] German and Italian texts, changelog.
**Part C: friend requests** · interview 2026-12-13, decisions #17-#20.
- Action `FriendRequest(userId, userName, approve)` (target `friend:<user>`, error popup when refused later):
  approve = send a request or accept theirs (`/users/addfriend`), false = decline theirs or cancel mine (`/users/denyfriend`).
- Overlay `User.withWaitingFriendRequest`: accept -> ACCEPTED (the request leaves the list, the chat comes with the
  next sync; the user popup already waits for an unsynced chat), send -> PENDING sent by me, decline/cancel -> DECLINED.
  Used in the user repository's reads; the pending requests list reads through it.
- Unchanged, online only: remove friend, sharing + wake, profile texts, tags, picture, e-mail, privacy settings.
1. [x] Action, overlay, late refusal texts - `QueuedAction.kt`, `User.kt`, `GlobalViewModel.kt`, `strings.xml`.
2. [x] User repository through the queue, it is the sender; overlay in its reads; pending list through it -
   `OfflineFirstUserRepository.kt`, `UserRepository.kt`, `OfflineFirstChatListRepository.kt` (+ its test), `Modules.kt`.
3. [x] German and Italian texts, changelog, seed + quiz to-dos.
**Part D: highscores** · interview 2026-12-14, decisions #21-#22 · no server change.
- Action `GameScore(playId, game, difficulty, score, timeMillis, friendId?)` (target `score:<playId>`, so every result
  waits on its own; silent). Nothing is laid over the leaderboards, they need internet anyway.
1. [x] Action, highscore repository through the queue and as its sender, changelog, seed + quiz to-dos -
   `QueuedAction.kt`, `GameHighscoreRepository.kt`, `GlobalViewModel.kt`, `Modules.kt`.

Risk: steps 1 to 4 change nothing for messages; step 6 touches their background sending. Rollback: one commit per step.

## Done criteria + verification (part A)
- Compile desktop, Android and iOS once at the end.
- On a device with a second account:
  - offline, answer Join, Maybe and Not interested on the wall: the cards leave at once and stay away after a restart;
  - back online: the answers arrive once, a joined event's group chat appears;
  - offline Join on an event that fills up meanwhile: one error with the event's name, the event shows no answer;
  - Maybe offline, Not interested on a second device, back online: Not interested stays (needs the server);
  - app closed on Android after an offline answer: it is sent without opening the app;
  - logout with something waiting warns, without anything waiting it looks as today;
  - sending messages offline works as before.

## Open points
None.
