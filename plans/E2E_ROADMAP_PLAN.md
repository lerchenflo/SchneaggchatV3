# E2E Roadmap Plan (client)

One file for everything that leads to end-to-end encryption. Written 2026-11-12, reviewed and restructured 2026-11-13 (section 5 lists what the review changed and why). All code references re-verified 2026-11-12 (client `main` at `ca7d0ee7`, server branch `beta` at `3b7b349`).

Replaces and deletes: `E2E_ENCRYPTION_PLAN.md` (v1), `E2E_ENCRYPTION_PLAN_V2.md`, `CHAT_BASED_MIGRATION_PLAN.md`, `MESSAGE_SEND_SYNC_REBUILD_PLAN.md`, `OFFLINE_FIRST_ANALYSIS.md`. Their text is in git history (last commit that has them: `ca7d0ee7`).

Server side: `SchneaggchatV3server/docs/E2E_ROADMAP_SERVER_PLAN.md`. This file is the client side plus the shared design.

Paths: `C/` = `composeApp/src/commonMain/kotlin/org/lerchenflo/schneaggchatv3mp/`, `A/` = `composeApp/src/androidMain/kotlin/org/lerchenflo/schneaggchatv3mp/`, `I/` = `composeApp/src/iosMain/kotlin/org/lerchenflo/schneaggchatv3mp/`, `T/` = `composeApp/src/jvmTest/kotlin/org/lerchenflo/schneaggchatv3mp/`, `S/` = `SchneaggchatV3server/src/main/kotlin/com/lerchenflo/schneaggchatv3server/`.

---

## 0. Order (fixed, do not reorder)

| Stage | What | Repos | Ships alone | Depends on |
|---|---|---|---|---|
| **1a** | The message sync cursor becomes a stored value of its own (today it is `MAX(version)` over the message table) | client | yes | - |
| **1b** | One inbound message handler: every message from the server is decoded, merged and stored in one class, with one merge rule. One codec interface is the seam for the message text | client | yes | 1a |
| **1c** | One message notifier: socket and push decide in one place whether a message shows a notification | client | yes | 1b |
| **2a** | The client uses one `chatId` everywhere inside the app. Server and wire format stay as they are today; one small file translates | client | yes | 1b, 1c |
| **2b** | Wire switch: `chatId` on the wire, `chats` collection, DIRECT chats become real chats, backfill | client + server, one release | no (both at once) | 2a |
| **2c** | Chat features that need 2b: history visibility toggle, read-only chat after leaving | client | yes | 2b |
| **3** | End-to-end encryption (rewritten 2026-12-28, phases in section 4.7) | client + server | each phase | 2b |

Why this order (user, 2026-11-12): after stage 1 the migration and the encryption each touch one place per direction instead of ten. Stage 2 must be done before stage 3 because the crypto layer needs one member list and one `membershipVersion` per chat (section 3.9).

Why the steps are cut like this (review 2026-11-13, details in section 5): every step that can be built and released without the other repo is its own step, so each one can be compiled, started and tested against today's server. Only 2b needs both repos at once, and after 2a it is small.

Rules for the agent that executes a stage:

1. Do one stage (or one step of it) per session. Do not start a stage before the one above it is merged.
2. Before writing any new class, function or mapper: run the `code-reuse-scout` agent with the names listed in that stage (project rule in `CLAUDE.md`).
3. Follow the architecture skills named in `CLAUDE.md` (`android-data-layer`, `android-di-koin`, `android-navigation`, `android-presentation-mvi`).
4. After every step: run the compile check `./gradlew :composeApp:compileKotlinJvm` (only if the machine is not a laptop, see `CLAUDE.md`). At the end of every stage also run `:composeApp:compileAndroidMain` and `:composeApp:compileKotlinIosSimulatorArm64`. After every step the app must compile and work; if a step cannot be finished that way, stop and ask the user.
5. Tests: the project rule is "no tests and no test runs unless the user asks". At the start of each stage ask the user once (AskUserQuestion) whether the test classes listed for that stage may be run before the first step (baseline) and after the last step. Stage 3 Phase 1 is the exception: it is not done without its tests (section 4.5).
6. Line numbers in this file are from 2026-11-12. If a line number does not match, find the place by the function name given next to it. Never guess.
7. If a step is unclear or the code does not look like this file says: stop and ask the user. Do not pick a default.
8. Server work is never done from this repo. The server agent works from the server plan file; the wire contract in section 2.2 is what both sides follow.
9. Every finished step is a good commit point. Tell the user; commit only when the user asks.
10. Every database version bump is destructive (`C/datasource/database/CreateDatabase.kt:12`): the client loads everything again and messages that are still queued unsent are lost. This is true for every bump today. The bumps of this plan are in 1a, 2a (two), 2b and stage 3 Phase 1; the open decision about the unsent queue is in `todo/Todo.md`.

---

## 1. Stage 1: stored sync cursor, one inbound handler, one notifier (client only)

No server change. One database version bump (1a). Nothing changes that the user sees, except the fixes marked **behaviour change**.

### 1.1 Where a server message enters the client today (verified 2026-11-12)

A `MessageResponse` (`C/datasource/network/dto/MessageNetworkDtos.kt:7`) or a push payload is read at these places. Each one copies `content` on its own. With E2E each one would need its own decrypt call.

| # | Entry | File and line | What it does today |
|---|---|---|---|
| 1 | Sync page | `C/chat/data/OfflineFirstMessageRepository.kt:770-801` (`syncMessages`) | Batch lookup by id, fallback by `clientMessageId`, `toDomainMessage(version = response.version)`, one `upsertMessages` |
| 2 | Socket `MessageChange` | `C/datasource/network/socket/SocketConnectionMessage.kt:241-267` | Single lookup by id, fallback `clientMessageId`, `toDomainMessage(version = existing?.version ?: 0)`, delete / skip older poll / upsert |
| 3 | Send response | `OfflineFirstMessageRepository.kt:553-594` (`sendMessageForResult`) | Builds a `Message` by hand from the response (no reactions, no systemEvent), forces `localPK` and `clientMessageId` |
| 4 | Edit response | `OfflineFirstMessageRepository.kt:234-243` (`editMessage`) | Copies `content`, `changeDate`, `edited` onto the stored row |
| 5 | Stuck-edit retry | `OfflineFirstMessageRepository.kt:261-266` (`retryStuckEdit`) | Same as 4 plus `sent = true` |
| 6 | Reaction response | `OfflineFirstMessageRepository.kt:286-297` (`reactToMessage`) | Copies `reactions`, `changeDate` |
| 7 | Poll responses (vote, delete option, edit poll) | `OfflineFirstMessageRepository.kt:324-335` (`storePollResponse`) | Copies `poll`, `changeDate`, `edited`, skips if stored row is newer |
| 8 | Push, provisional row | `OfflineFirstMessageRepository.kt:848-889` (`applyPushMessage`), called from `A/utilities/notifications/AppFirebaseMessagingService.kt:95` and `I/utilities/notifications/IosPushDelegateBridge.kt:37, :58` | Builds a TEXT row from `DecodedNotification.Message.content` |
| 9 | Push, notification text | `C/utilities/notifications/NotificationContentResolver.kt:55-91` (`resolveMessage`), fallback `:241-260` (`resolveFallbackContent`) | Uses `decoded.content` as the notification body |
| 10 | Socket, notification text | `C/utilities/notifications/MessageNotificationMapper.kt:15-49` (`Message.toNotificationContent`), fallback `SocketConnectionMessage.kt:701-721` | Uses `message.content` after entry 2 stored it |
| 11 | iOS Notification Service Extension | `iosApp/SchneaggchatNotificationServiceExtension/NotificationService.swift` | Swift, own process, reads the payload itself. Not part of stage 1; under E2E it shows a generic text (section 4.6) |

The only mapper is `MessageResponse.toDomainMessage` (`C/chat/data/remote/dto/MessageResponseMapper.kt:9-47`); entries 1 and 2 use it, entries 3-7 do not.

Text leaves the client at three places (needed for step 1b.8): send TEXT `OfflineFirstMessageRepository.kt:488-495`, edit `:226-229`, stuck-edit retry `:256`. The image caption (`:499-506`) stays plaintext in E2E v2.

### 1.2 Stage 1a: the sync cursor becomes a stored value

Today the cursor of `/messages/sync` is not stored. It is computed as `MAX(version)` over the message table (`C/datasource/database/Daos.kt:357-358`, read at `OfflineFirstMessageRepository.kt:745`). Three problems follow from that:

- Every writer outside the sync must store a wrong `version` on purpose so it does not move the cursor (`OfflineFirstMessageRepository.kt:589-591`, `:886`, `SocketConnectionMessage.kt:255-258`). So `version` cannot be used to see which of two copies of a message is newer.
- A sync page that holds only deletions moves nothing: the envelope's `newVersion` is used inside the loop (`:811-814`) but never stored, so the next sync fetches the same deletions again.
- Stage 2b loads older messages of a chat (backfill). An old message can carry a high `version` (somebody reacted to it yesterday). Stored as it is, it would move `MAX(version)` past messages of other chats that were never fetched: silent message loss.

After 1a the cursor is one row in its own table, written in the same transaction as the page it belongs to.

Run `code-reuse-scout` first with: `SyncCursorEntity` (one stored sync cursor per stream), `MessageLocalDataSource.getMessageSyncCursor` (read the stored cursor), `MessageLocalDataSource.applySyncPage` (store one sync page and its cursor in one transaction).

- [x] **1a.1** Run `code-reuse-scout` (list above).
- [x] **1a.2** New entity `C/chat/data/local/entity/SyncCursorEntity.kt`: `@Entity(tableName = "sync_cursors") data class SyncCursorEntity(@PrimaryKey val name: String, val version: Long)`. One row is used: `name = "messages"` (constant `MESSAGE_SYNC_CURSOR` in the same file).
- [x] **1a.3** `Daos.kt`, in `MessageDao`: `@Query("SELECT version FROM sync_cursors WHERE name = :name") suspend fun getSyncCursor(name: String): Long?` and `@Upsert suspend fun upsertSyncCursor(cursor: SyncCursorEntity)`. In `AllDatabaseDao`: `@Query("DELETE FROM sync_cursors") suspend fun clearSyncCursors()` and call it in `clearAll()` (`Daos.kt:554`). **This call is mandatory**: a cursor that survives a cleared message table makes the client skip its whole history. Register the entity in `Database.kt:24`, version 93 -> 94.
- [x] **1a.4** `MessageLocalDataSource` + `RoomMessageDataSource`: add `suspend fun getMessageSyncCursor(): Long` (0 when there is no row) and `suspend fun applySyncPage(deletedIds: List<String>, messages: List<Message>, newCursor: Long)`. `applySyncPage` runs in **one** transaction (`database.useWriterConnection { it.immediateTransaction { ... } }`, same pattern as `RoomMessageDataSource.kt:143-156`): delete the ids, upsert the messages, upsert the cursor. Remove `getLastSyncedMessageVersion` from the DAO, the interface and the implementation.
- [x] **1a.5** `syncMessages` (`OfflineFirstMessageRepository.kt:743-819`): `since = messageLocalDataSource.getMessageSyncCursor()`; per page one `applySyncPage(deletedMessages, <mapped messages>, messageSyncResponse.data.newVersion)` instead of `deleteMessages` (`:766`) plus `upsertMessages` (`:788`). The loop line `since = newVersion` (`:814`) stays.
- [x] **1a.6** Remove `Index(value = ["version"])` from `MessageEntity` (it only served `MAX(version)`). Do not touch the writers that store `existing?.version ?: 0L`; stage 1b changes them.
- [x] **1a.7** Fix the comments that explain `MAX(version)`: `OfflineFirstMessageRepository.kt:589-590`, `:721-724`, `:763-765`, `:843-846`, `SocketConnectionMessage.kt:255-257`. Done (checked 2026-12-05): the comments were rewritten with stage 1b (`MessageHandler`); the only `MAX(version)` left is the note in `SyncCursorEntity.kt` saying why the cursor is stored.
- [x] **1a.8** Check: `grep -rn "getLastSyncedMessageVersion\|MAX(version)" composeApp/src` prints nothing. Tests when the user allows it: `MessageSendTest`, `MessageSendEchoDedupTest`, `OfflineMessageQueueTest`, `MessagePushApplyTest`, `DefaultDataSyncCoordinatorTest`.
- [ ] **1a.9** Manual check by the user: fresh login loads all chats; kill the app in the middle of the first sync and start it again, the sync continues and no chat is missing; logout and login as another user loads that user's messages.

User-facing: one full reload of all data after the update (as with every database version bump).

### 1.3 Stage 1b: `MessageContentCodec` and `InboundMessageProcessor`

Two new files in `C/chat/data/`.

**`MessageContentCodec.kt`**: the seam between message transport and message text. Stage 1 binds the pass-through implementation; stage 3 binds the encrypting one. Nothing else in the client reads `MessageResponse.content` or writes a text to the server.

```kotlin
/** The only place message text is turned into what the server sees, and back. E2E replaces the binding (plans/E2E_ROADMAP_PLAN.md section 4). */
interface MessageContentCodec {
    /** Text to store for a server message. [stored] is the row the client has now, null for a new message. */
    suspend fun decode(response: MessageResponse, stored: Message?): String

    /** Text of a pushed message. Null when it cannot be read yet; the sync brings the message then. */
    suspend fun decodePush(push: DecodedNotification.Message): String?

    /** What is sent to the server as `content` for [text]. Called by send, edit and the stuck-edit retry. */
    suspend fun encode(text: String, receiverId: String, isGroup: Boolean): String
}

/** Plain text in, plain text out. */
class PlainMessageContentCodec : MessageContentCodec {
    override suspend fun decode(response: MessageResponse, stored: Message?): String = response.content
    override suspend fun decodePush(push: DecodedNotification.Message): String? = push.content.ifBlank { null }
    override suspend fun encode(text: String, receiverId: String, isGroup: Boolean): String = text
}
```

Stage 2a changes `encode` to take `chatId`. Stage 3 widens the return types (section 4.5, P1.2).

**`InboundMessageProcessor.kt`**: the only class that turns a `MessageResponse` or a message push into a stored `Message`. No interface (one implementation; tests use the real class on the in-memory database, as `T/testutil/SendPathFixture.kt` does for the repository).

```kotlin
/**
 * @param message the message as it is stored now (or as it would be, when [applied] is false)
 * @param previous the stored message before this change, null when there was none
 * @param applied false when nothing was written (the stored copy is as new or newer, or there was no row to update)
 */
data class InboundResult(val message: Message, val previous: Message?, val applied: Boolean)

class InboundMessageProcessor(
    private val messageLocalDataSource: MessageLocalDataSource,
    private val codec: MessageContentCodec,
    private val logger: Logger,
) {
    /** One page of /messages/sync: deletions, updates and the new cursor in one transaction. */
    suspend fun applySyncPage(page: MessageSyncResponse, ownId: String): List<InboundResult>

    /** A message that arrived on the socket. */
    suspend fun applySocket(response: MessageResponse, ownId: String): InboundResult

    /** The server's answer to a send. [pendingLocalPK] is the row that was sent. */
    suspend fun applySendResponse(response: MessageResponse, ownId: String, pendingLocalPK: Long): InboundResult

    /** The server's answer to an edit, a reaction or a poll change. Never creates a row. */
    suspend fun applyWriteResponse(response: MessageResponse, ownId: String): InboundResult

    suspend fun delete(messageIds: List<String>)

    /** Stores a provisional row for a pushed TEXT message, or applies a pushed reaction. */
    suspend fun applyPush(push: DecodedNotification.Message)
}
```

**One merge rule for every caller** (private function, all four `apply*` functions use it):

1. Hold `writeLock` (a `Mutex` in the processor) from the lookup to the write. No network call inside the lock. This makes "read the stored row, decide, write" one step for sync, socket and HTTP responses; today they interleave.
2. Find the stored row: by `messageId`; if there is none, by `response.clientMessageId` (only own messages carry one); `applySendResponse` then falls back to the row with `pendingLocalPK`. `applySyncPage` does the first two lookups for the whole page with the two batch queries (`getMessageEntitiesByIds`, `getMessageEntitiesByClientMessageIds`).
3. **Stale check**: a stored row with `stored.version >= response.version` already holds this server state or a newer one. Write nothing, return `applied = false`. The server gives every change of a message a new, higher `version` (`S/message/MessageService.kt`, every write runs in `versionCounterService.withVersion`), and every `MessageResponse` carries it (`S/message/messagemodel/MessageMapper.kt:23`). Rows that never came from the server (pending send, provisional push row) have `version = 0` and always lose.
4. No stored row: `applyWriteResponse` writes nothing (`applied = false`): the row was deleted in the meantime and an answer to an own edit must not bring it back. The other three insert.
5. Build the message with `MessageResponse.toDomainMessage`: `existingLocalPK`, `existingPictureUrl`, `existingAudioPath`, `existingClientMessageId` from the stored row (as today), `version = response.version` (**the real one, for every caller**), `content = codec.decode(response, stored)`.
6. Write: `applySyncPage` calls `messageLocalDataSource.applySyncPage` (stage 1a) once for the page; the others call `upsertMessage`.

`toDomainMessage` gets one new parameter `content: String = this.content`, so the processor passes the decoded text and nothing else builds a `Message` from a `MessageResponse`.

**Behaviour changes** (all are fixes; tell the user in the summary):
- The stale check uses `version` for every caller. Before, only poll updates were protected, by `lastChanged`; a late socket frame or HTTP answer could put an older reaction or edit state back, and no later sync repaired it.
- Socket, send and write answers store the real `version` (possible since 1a).
- Send, edit, reaction and poll answers store every field of the response, not only the two or three fields they copied before.
- Lookup and write are one locked step.

Run `code-reuse-scout` first with: `MessageContentCodec.decode` / `decodePush` / `encode` (seam for message text), `InboundMessageProcessor.applySyncPage` / `applySocket` / `applySendResponse` / `applyWriteResponse` (merge server messages into Room), `InboundMessageProcessor.applyPush` (provisional row from a push), `InboundMessageProcessor.delete`, `SocketMessageChangeHandler.handle` (socket branch for a changed message).

Steps:

- [x] **1b.1** Run `code-reuse-scout` (list above).
- [x] **1b.2** Add parameter `content: String = this.content` to `toDomainMessage` (`MessageResponseMapper.kt:9`) and use it at `:20`.
- [x] **1b.3** Create `MessageContentCodec.kt` and `InboundMessageProcessor.kt` as specified. `previous` in the result is the stored row mapped with `toMessage()` (`C/chat/data/local/entity/MessageEntityMapper.kt`).
- [x] **1b.4** Koin (`C/di/Modules.kt`, next to `RoomMessageDataSource` `:244`): `single<MessageContentCodec> { PlainMessageContentCodec() }` and `singleOf(::InboundMessageProcessor)`. Add both as constructor parameters of `OfflineFirstMessageRepository` (`Modules.kt:247-248`, class at `OfflineFirstMessageRepository.kt:85-94`).
- [x] **1b.5** Replace the six repository entries of section 1.1. After each one the compile check must pass.
  - Entry 1, `syncMessages` `:759-814`: per page `val results = inbound.applySyncPage(messageSyncResponse.data, ownId)` (it sorts the updates by `version`, as today's `:770`). Keep the media id collection (`:803-809`), now over `results.filter { it.applied }`, and the loop line `since = newVersion`. Remove the lookup and mapping code `:766-801`.
  - Entry 3, send response `:558-594`: `inbound.applySendResponse(serverrequest.data, ownId, localpkintern)`. Keep the media download and the `unsent_` file cleanup `:596-603` (they run whether or not `applied` is true). Keep `withContext(ioDispatcher)`.
  - Entry 4, `editMessage` `:234-243`: `inbound.applyWriteResponse(response, ownId)`. `ownId` comes from `SessionCache.requireLoggedIn()?.userId` as in `syncMessages:738`.
  - Entry 5, `retryStuckEdit` `:260-271`: on success call `applyWriteResponse`. If the result is `applied = false`, still write `existing.copy(sent = true)`, otherwise the row blocks the offline queue forever.
  - Entry 6, `reactToMessage` `:286-297`: `applyWriteResponse`.
  - Entry 7, `storePollResponse` `:324-335`: body becomes `inbound.applyWriteResponse(response, ownId)`.
- [x] **1b.6** Push row (entry 8): move the body of `applyPushMessage` (`:848-889`) and `applyPushReaction` (`:892-903`) into `InboundMessageProcessor.applyPush`. The text of the row comes from `codec.decodePush(push)`; null means no row. `MessageRepository.applyPushMessage` stays in the interface and only delegates, so the three callers and `T/chat/data/MessagePushApplyTest.kt` stay unchanged.
- [x] **1b.7** **Built differently (user, 2026-12-04: one handler, no handler class per path):** no `SocketMessageChangeHandler` class. The branch in `handleSocketConnectionMessage` is short glue in the order below (store through the processor, notify, ack, media, reactions); the notification code moved to plain functions in `C/chat/data/MessageNotifications.kt` (`showMessageNotification`, `notifyNewReactions`). A deleted message is only deleted (no notification, ack or media). Original text: Socket (entry 2): new file `C/chat/data/SocketMessageChangeHandler.kt`, class `SocketMessageChangeHandler(inbound: InboundMessageProcessor, messageRepository: MessageRepository, socketConnectionManager: SocketConnectionManager, ...)` with `suspend fun handle(change: SocketConnectionMessage.MessageChange, ownId: String)`. Move the whole branch `SocketConnectionMessage.kt:241-350` into it, in this order (the order matters, see the comments at `:273` and `:317`):
  1. `deleted` -> `inbound.delete(listOf(id))`, else `inbound.applySocket(change.message, ownId)`.
  2. New message, not SYSTEM: notification (today's code `:272-315`; replaced by the notifier in 1c).
  3. New message, not deleted: send `MessageAck` (`:320-324`). Must run even if step 2 threw.
  4. New message, not SYSTEM: media download (`:327-336`).
  5. Not new, not deleted, `applied` and `previous != null`: reaction notification (`notifyNewReactions`, `:646-698`, moves along).
  The branch in `handleSocketConnectionMessage` becomes one line: `KoinPlatform.getKoin().get<SocketMessageChangeHandler>().handle(socketMessage, ownId)` (this function resolves all its dependencies that way, `:223-233`). Register the handler in `Modules.kt`. `handleSocketConnectionMessage` no longer needs `MessageLocalDataSource` (`:225`).
- [x] **1b.8** Outbound: use `codec.encode(text, empfaenger, gruppe)` at the three places where text leaves the client: send TEXT (`:492`), edit (`:228`), stuck-edit retry (`:256`; it needs the row's `receiverId` and `groupMessage`). The image caption (`:503`) does not go through it.
- [x] **1b.9** Fixtures (edit only): `T/testutil/SendPathFixture.kt` builds the repository; pass a `PlainMessageContentCodec` and an `InboundMessageProcessor` on the same local data source.
- [x] **1b.9b** Leftover `MAX(version)` comments from 1a (left there to keep 1a-2 at 5 files): `SocketConnectionMessage.kt:273` (moves with the branch in 1b.7); `MessageSendTest.kt` done in 1b-2 (its `version == 0` pin now expects the real version, planned behaviour change). Also done in 1b-2: `toDomainMessage` sets `readByMe = true` for own messages (as the pending row; every unread query filters `myMessage = 0` anyway).
- [x] **1b.10** Check: `grep -rn "toDomainMessage" composeApp/src` shows only the mapper file and `InboundMessageProcessor.kt`. `grep -rn "\.content" C/chat/data/OfflineFirstMessageRepository.kt` shows no `response.content` / `serverrequest.data.content` / `result.data.content` any more. `grep -rn "existing?.version" composeApp/src` prints nothing.
- [x] **1b.10b** **One handler (user, 2026-12-04):** (built; older steps below and above still say `InboundMessageProcessor`, read it as `MessageHandler`) rename `InboundMessageProcessor` to `MessageHandler`, the one door for message data in both directions and the only caller of `MessageContentCodec`. Add `encodeOutgoing(text, receiverId, isGroup)`; the repository's three `codec.encode` calls use it and the repository loses its `codec` parameter. Socket ack, media and banners stay at the call sites (no cycle with `MessageRepository`, tests need no socket). Files: `MessageHandler.kt`, `OfflineFirstMessageRepository.kt`, `Modules.kt`, `T/testutil/SendPathFixture.kt`.
- [x] **1b.11** (2026-12-04: the 5 classes pass; the marking-codec test is `T/chat/data/MessageCodecSeamTest.kt` (user OK), 34/34 with it; `FakeMessageServer` serves `/messages/edit`, `SendPathFixture` takes a codec) Tests when the user allows it: the classes of 1a.8 must pass unchanged. If the user allows new tests: one test class that binds a marking codec (`decode` returns `"dec(" + content + ")"`, `encode` returns `"enc(" + text + ")"`) and asserts for each of the six entries and the push row that the stored text went through `decode`, and for send, edit and stuck-edit retry that the request text went through `encode`. This test proves the seam that stage 3 depends on.
- [ ] **1b.12** Manual check by the user, on two devices of one account plus one other account: send, edit, react, vote in a poll, delete; each change shows on all three devices without restart. Send while offline, then go online. Receive with the app closed (push), open the chat.

### 1.4 Stage 1c: `MessageNotifier`

Today two code paths decide about a message notification and they differ:

| | Socket path (`SocketConnectionMessage.kt:272-315`, `:646-721`) | Android push path (`AppFirebaseMessagingService.kt:125-166`) |
|---|---|---|
| Sender and group name | from Room (`:278-282`) | from the payload (`senderName`, `groupName`) |
| Open-chat check | `OpenChatTracker.isSeen`, then a launched `isSeenAfterConfirmDelay` (`:290-305`) | blocking `isSeenAfterConfirmDelay` (`:152-153`) |
| Already handled check | none | "message is already stored" (`:136-141`) |
| Fallback | `showFallbackMessageNotification` (`:701-721`) | `resolveFallbackContent` (`NotificationContentResolver.kt:241`) |
| Reactions | diff of stored vs new (`notifyNewReactions`) | `resolveReaction` (`NotificationContentResolver.kt:93`) |

**Changed (user, 2026-12-04): no `MessageNotifier` class.** The notification code stays plain functions in `C/chat/data/MessageNotifications.kt` (from 1b.7); `onPush` becomes a function there too, called after `MessageHandler.applyPush`. Original text: **New file** `C/chat/data/MessageNotifier.kt` (it reads the user and group local data sources, so it belongs to the chat data layer). Run `code-reuse-scout` first with: `MessageNotifier.onSocketMessage`, `MessageNotifier.onSocketReactions`, `MessageNotifier.onPush`, `IncomingMessageNotification` (one model both paths map into).

```kotlin
/** What both paths know about a message that may need a notification. */
data class IncomingMessageNotification(
    val msgId: String, val chatId: String, val isGroup: Boolean,
    val senderId: String, val senderName: String, val groupName: String?,
    val messageType: MessageType, val text: String, val sendDate: Long, val reaction: Boolean,
)

class MessageNotifier(userLocalDataSource, groupLocalDataSource, codec: MessageContentCodec, applicationScope, logger) {
    /** Socket: returns at once, the open-chat confirm delay runs in the app scope. */
    suspend fun onSocketMessage(message: Message)
    suspend fun onSocketReactions(previous: Message, current: Message, ownId: String)
    /** Push: returns after the notification is posted or skipped (the push service blocks on it). */
    suspend fun onPush(decoded: DecodedNotification.Message)
}
```

One private function does the work for both: resolve names (payload value first, Room second), open-chat check (`awaitSeenCheck` true for push, false for socket), build `NotificationContent` (reuse `Message.toNotificationContent` and `reactionNotificationContent`), show, and on any exception show the plain fallback. The push text comes from `codec.decodePush(decoded)`; when it is null the notification shows the generic "new message" text.

Steps:

- [x] **1c.1** (2026-12-04: skipped, the step moved existing code; the reuse targets named above were used: `Message.toNotificationContent`, `reactionNotificationContent`, `resolveFallbackContent`) Run `code-reuse-scout`.
- [x] **1c.2** (2026-12-04, built differently: no class, no `IncomingMessageNotification`; socket banners stay `showMessageNotification` / `notifyNewReactions` in `MessageNotifications.kt`, nothing to register) Create `MessageNotifier.kt`, move the socket code (`SocketMessageChangeHandler` steps 2 and 5 from 1b.7, the old `:272-315`, `:646-721`) into `onSocketMessage` / `onSocketReactions`. Register in `Modules.kt`.
- [x] **1c.3** (2026-12-04: `showPushMessageNotification(push, messageHandler, markHandled)` in `MessageNotifications.kt`. It stores through `MessageHandler.applyPush` first, like the socket path, and that returns `PushResult(alreadyStored, text)`: the banner text comes out of the codec inside the handler. The launched store after the banner in the push service is gone. Without a session nothing is stored and a TEXT banner shows the generic text. `resolveMessage` / `resolveReaction` deleted, `resolveLocalizedContent` returns null for messages) Push: `AppFirebaseMessagingService.showNotification` (`:125-166`): for `DecodedNotification.Message` call `messageNotifier.onPush(decoded)`; every other type keeps today's code. `resolveMessage` and `resolveReaction` in `NotificationContentResolver.kt` are then only called from the notifier; move them or make them internal to it. Keep `resolveLocalizedContent` for the other types. Keep the `handled` flag logic (`:79-85`): `onPush` must not throw after it posted.
- [x] **1c.4** (2026-12-04: one builder `messageFallbackContent` in `NotificationContentResolver.kt`, used by `resolveFallbackContent` and the socket; the socket fallback now also shows "Sender @ Group" and the "Tap to see more" body for non-text. A private never-throws wrapper `showFallbackMessageNotification` stays for the socket) Fallback: one fallback builder for both paths (keep `resolveFallbackContent`, delete `showFallbackMessageNotification`).
- [x] **1c.5** (2026-12-04, user: keep the stored check; it is now `PushResult.alreadyStored`, looked up under the handler lock) **Ask the user before building this step.** Replace the "already stored" skip (`AppFirebaseMessagingService.kt:136-141`) by an in-memory registry of message ids this process already notified, claimed by both paths inside `MessageNotifier`. This is the open item in `todo/Todo.md` ("A push is skipped when its message is already stored"); the user wanted it done together with the server notification refactor (server `docs/UNIFIED_NOTIFICATIONS_PLAN.md`, built on `beta`). If the user says no, keep the stored-check inside `onPush` unchanged.
- [x] **1c.6** (2026-12-04: message banners are posted only in `MessageNotifications.kt`; the push service keeps the generic and the fallback banner; the 1a.8 classes and `MessageCodecSeamTest` pass, 34/34) Check: `grep -rn "showLocalNotification\|NotificationManager.showNotification(message" composeApp/src` shows no message notification outside `MessageNotifier.kt` (other types still use it). iOS foreground and drain (`IosPushDelegateBridge.kt:28-64`) only store rows; iOS notifications are shown by the system, no change.

Result of stage 1: message text passes through `MessageContentCodec` in both directions (`decode`, `decodePush`, `encode`), every server message is stored by `InboundMessageProcessor`, every message notification is decided in `MessageNotifier`, and the sync cursor is a stored value. Stages 2 and 3 name these places.

---

## 2. Shared design for stage 2 (chat-based addressing)

Migrates both repos from `Message.receiverId` (user id or group id) + `groupMessage` to `Message.chatId` + a `chats` collection with type `DIRECT | GROUP` and an explicit member list. The wire switch is one release for client and server (phase 2b), no backwards compatibility, no dual-format endpoints. Before it, phase 2a moves the client's own code to `chatId` on today's wire format (section 3.0).

Old versions: not supported on any release (user, 2026-11-05, server `Todo.md`): Play forces the update on Android, iOS shows an update popup. No server min-version gate is added (D5).

### 2.1 Target data model

Server collections (the server plan has the full list with indexes):

```
chats        _id (GROUP: old group id unchanged. DIRECT: new id), type DIRECT|GROUP,
             pairKey (DIRECT only, "<smallerHex>:<largerHex>", unique),
             name, description, profilePicUpdatedAt, expiresAt, creatorId (GROUP only),
             createdAt, updatedAt, deleted, membershipVersion (Long), historyVisibility FULL|SINCE_JOIN
chatmembers  chatId, userId, joinedAt, joinedAtVersion, role MEMBER|ADMIN, color, muted (private)
messages     chatId, senderId (null = SYSTEM message), createdVersion (immutable), ... ; receiverId and groupMessage removed
```

Rules baked in:
- GROUP chat id = old group id. Events, group pictures and group extensions keep their keys.
- DIRECT chats are created only by the server (at friendship accept and by the migration), found by `pairKey`. The client never creates one.
- All SYSTEM messages have `senderId = null`; the actor is in `systemEvent.actorId`.
- DIRECT chat and friendship: the chat outlives the friendship. Removed / declined / blocked: chat stays, sending is refused by the server (`CHAT_NOT_FRIENDS`), the chat is hidden in the list (D1) and comes back on re-friend with the same id. `membershipVersion` is not bumped on these changes (contract change 2026-12-04, it stays 0 on DIRECT chats).

Client Room (database `C/datasource/database/Database.kt:26`, version 93 before this plan; destructive migration, the client re-syncs):

```
ChatEntity (replaces GroupEntity, table "chats")
  id, type, partnerUserId? (DIRECT: the other member),
  name?, profilePictureUrl?, description?, expiresAt?, createDate, updatedAt, profilePicUpdatedAt,
  membershipVersion, historyVisibility, muted (own flag),
  membershipState ACTIVE|LEFT   (LEFT = removed or left: read-only, history kept, D8)
ChatHistoryEdgeEntity (table "chat_history_edges", section 2.3)
  chatId (key), edge (oldest createdVersion of the loaded gap-free range), complete
ChatMemberEntity (replaces GroupMemberEntity, table "chat_members")  unique {chatId, userId}, index {userId}
  chatId, userId, joinDate, admin, color, memberName
MessageEntity
  + chatId (indexed), + createdVersion, senderId nullable; - receiverId, - groupMessage
  indexes: {chatId, sendDate}; {readByMe, myMessage, chatId, msgType, sent, sendDate}; id, sent, clientMessageId unchanged (the `version` index is removed in stage 1a)
```

`UserEntity.notisMuted` moves to `ChatEntity.muted`. `UserEntity` also holds non-friend co-members (the server sends them through `/users/sync`, section 2.2).

### 2.2 Wire contract (names the client sends and reads)

These names are the proposal. The server agent builds its side and replies with the final contract; the client follows the reply.

| Call | Change |
|---|---|
| `MessageRequest`, `ImageMessageRequest`, `AudioMessageRequest`, `PollMessageRequest` (`C/chat/data/remote/dto/MessageNetworkDtos.kt:9-52`) | `receiverId` + `groupMessage` -> `chatId` |
| `MessageResponse` (`C/datasource/network/dto/MessageNetworkDtos.kt:7-30`) | `receiverId` + `groupMessage` -> `chatId`; `senderId` nullable; new `createdVersion: Long` |
| `POST /messages/setread` | `chatId`, `timestamp` (no `group`) |
| `POST /chats/sync` (replaces `/groups/sync`) | request: list of `{id, timeStamp}` as today; response: `updatedChats: List<ChatResponse>`, `leftChats: List<String>`, `deletedChats: List<String>` |
| `ChatResponse` (replaces `GroupResponse`, `C/datasource/network/dto/GroupNetworkDtos.kt`) | `id, type, name?, description?, updatedAt, profilePicUpdatedAt, createdAt, creatorId?, expiresAt?, membershipVersion, historyVisibility, ownMuted, members: [{userId, joinedAt, role, color, memberName}]` |
| `/chats/create`, `/chats/{id}/profilepic`, `/chats/{id}/setname`, `setdescription`, `setprofilepic`, `setexpiry`, `setmuted`, `sethistoryvisibility`, `/chats/changemembers`, `/chats/delete` | replace `/groups/*` |
| `GET /chats/{id}/messages?beforeVersion=&limit=` | new: backfill of older messages of one chat, newest first by `createdVersion` |
| `/users/sync` | also returns users who share a chat with me (as the simple user shape) |
| Wake request | `chatId` instead of user id / group id |
| `PinnedChat` in user settings (`C/datasource/network/dto/SettingsNetworkDtos.kt`) | `{chatId, pinTimePoint}` (no `group`) |
| Socket `groupchange` | -> `chatchange` `{chat: ChatResponse, deleted}` |
| `EventResponse.groupId` | -> `chatId` |
| Push `_class = message` (`C/utilities/notifications/PayloadDecoder.kt:99-113`) | drop `receiverId`, `groupMessage`, `groupId`, `groupName`; add `chatId`, `chatType`, `chatName` (empty for DIRECT). Same for the wake push (`groupId`, `groupName` -> `chatId`, `chatName`) |

Group extensions keep `ownerType = GROUP` and `ownerId` (D11); `ownerId` is the chat id.

**Final contract (server reply 2026-12-03, `SchneaggchatV3server/docs/E2E_ROADMAP_SERVER_PLAN.md` section 2; wins over the table above where they differ):**
- Routes: `/chats/create`, `/chats/sync`, `/chats/profilepic/{id}`, `/chats/setprofilepic`, `/chats/settings`, `/chats/changemembers`, `/chats/delete`, `GET /chats/{id}/messages`. No single set-routes.
- `/chats/create` stays multipart: `name`, `memberlist` (comma-separated ids), `description`, `profilepic` (file), `membersCanAdd` ("true"/"false"), optional `historyVisibility` `FULL` | `SINCE_JOIN` (default `SINCE_JOIN`, the creator may pick; user decision). `expiresAt` only via settings.
- `/chats/settings` (JSON) `{chatId, name?, description?, expiresAt?, clearExpiresAt?, membersCanAdd?, muted?, historyVisibility?}`, null = keep. `muted`: any member, both types, own row. `name` / `description`: any member, GROUP only. `expiresAt` / `clearExpiresAt` / `membersCanAdd` / `historyVisibility`: admins, GROUP only.
- `ChatResponse.members`: `{userId, joinedAt, role, color}`, no names (the client resolves them via `/users/lookup`).
- Socket `chatchange` `{chat, deleted, left}`: `left = true` when the own user left or was removed (same as `leftChats`).
- Errors: the plain-text body is exactly the code: `CHAT_NOT_FOUND` 404, `CHAT_NOT_MEMBER` 403 (send / settings / backfill / setread / react / vote / edit / delete by a non-member), `CHAT_NOT_FRIENDS` 403 (DIRECT without an ACCEPTED friendship), `CHAT_DIRECT_NOT_ALLOWED` 400, `CHAT_ADMIN_ONLY` 403. Validation errors stay free text.
- Backfill: `beforeVersion` exclusive on `createdVersion`, omitted = newest; `limit` default 50, max 200; only visible messages; LEFT -> 403 `CHAT_NOT_MEMBER`. User decision (2026-12-03): the gap is accepted: a LEFT chat's read-only history may miss the messages sent between the last sync and the leave or removal; no `leftAtVersion`, no backfill after leaving.
- `/messages/sync`: request and paging unchanged; covers only chats I'm a member of at request time.
- DIRECT with a removed / blocked friend stays in `/chats/sync` (never in `leftChats`); no `canSend`, the client derives it from the friendship.
- Push `chatName` is `""` for DIRECT, always present.
- `/users/sync` co-members: `{id, username, updatedAt, profilePicUpdatedAt, tags, friendShipStatus, requesterId}` (picture and tags filtered by the owner's visibility; nickname, location, last seen and wake never).
- `/messages/setread` `{chatId, timestamp}`: `timestamp` = read time (epoch ms, ±1 min else server time), marks every visible unread message of the chat; `readers: [{userId, readAt}]` unchanged.
- DIRECT system messages: `senderId = null`, actor in `systemEventResponse.actorId`; only `FRIENDSHIP_ACCEPTED` (after the `chatchange`) and `WAKE_SENT`.
- Event chats are `type GROUP`; `EventResponse.chatId` / `previousChatId`; membersCanAdd in an event's chat only invites to the event; admins add directly; joining the event adds to the chat.

**Contract changes (server session, user-approved 2026-12-04; win over everything above):**
- `historyVisibility` is fixed at create: only `/chats/create` takes it (default `SINCE_JOIN`); `/chats/settings` has no `historyVisibility` field. Migrated groups and DIRECT chats are `FULL`. `ChatResponse.historyVisibility` stays, read-only. So no admin toggle (2c.1 and D10 are gone); the group creator picks it when creating.
- A DIRECT chat is writable only while the friendship (`/users/sync` `friendShipStatus`) is ACCEPTED; the server checks the same (`CHAT_NOT_FRIENDS`). Unfriend, block, unblock and re-accept don't touch the chat: no `membershipVersion` bump, no `chatchange`; the client reacts to the friendship change. `membershipVersion` counts only real member changes of GROUP chats (join, leave, remove, account deletion) and stays 0 on DIRECT chats. Re-accept reuses the same DIRECT chat.
- Account deletion keeps DIRECT chats: both member rows stay (always exactly 2 members, the deleted user's id included). The deleted user's messages become tombstones (`deleted = true`, content gone, version bumped) and arrive through `/messages/sync`. `/users/lookup` finds no user for that id: show it as a deleted account. GROUP chats: the deleted user leaves as before (`membershipVersion` +1).
- Unchanged (user confirmed): read receipts stay a `readers` list per message; the backfill stays.
- Robustness rule: a message or socket frame with an unknown `chatId` runs `/chats/sync` first, then is applied (already section 2.3).
- **Message sync (server session, user-approved 2026-12-04, section 2.3 has the client rules):** new `GET /messages/initial` -> `{cursor, messages}`; load on scroll for every chat (`beforeVersion` paging, `limit` default 50, max 200); `/messages/sync` answers `{updatedMessages, newVersion, moreMessages}` (no `deletedMessages`, deletions are tombstone rows); new socket frame `messageschange {messages}` (at most 200 full rows, no alert, no ack; setread and account-deletion tombstones); rejoin = fresh chat (own `joinedAt` changed); HTTP gzip for JSON.
- Server answers to the client check (2026-12-04, contract final): migrated messages get `createdVersion` = rank 1..N by `sendDate` (tie by id), the counter is raised to at least N, so every later `createdVersion` is higher (an unchanged migrated message may have `createdVersion` > `version`; harmless, its stream rows always have `version` > every rank). `DELETE /messages/delete` answers the tombstone `MessageResponse`. Every write answer (send text / image / audio / poll, edit, poll edit, react, vote, delete poll option, delete) is the full `MessageResponse` with `version` and `createdVersion`. `/messages/setread` answers nothing; every member's devices get the rows through `messageschange`, the reader's own devices included. Every change also goes to the changing user's own devices (F12). Insert sets `createdVersion == version`; every later change gets a higher `version`. `/messages/sync` reads the safe watermark before the member list.
- Adding members (F5): admins and members add only their own ACCEPTED friends, else `CHAT_NOT_FRIENDS` 403 (admins included); event join is the one way a non-friend enters a GROUP chat. The add dialog hides non-friends for admins too.
- Account deletion (F8): GROUP chats left, DIRECT chats kept, all friendships deleted, messages become tombstones (sync and `messageschange`), own events deleted (`eventchange` deleted, their chat stays a normal GROUP chat), removed from other events' participant and invite lists (`eventchange`).
- Every join writes the member row before the "joined" system message, so the new member always sees its own join message (also `SINCE_JOIN`).
- Mute: `/chats/settings {chatId, muted}` bumps `chat.updatedAt` (other own devices get `ownMuted` through `/chats/sync`); `chatchange` only to the muting user's devices; no push to muted members.
- Deleted account: the server keeps a read-only DIRECT chat for the partner. **User, 2026-12-04: hidden** (D1 applies: no ACCEPTED friendship).

### 2.3 Sync and backfill

Final rules (server session, user decisions 2026-12-04, server plan section 1.3 "Sync and backfill"; meant as the last redesign of message sync, "rock solid"). They replace the earlier `upperBound` backfill and the rule "no backfill after an empty database".

- **One merge rule for every row** (initial load, sync, backfill, socket, HTTP answers): upsert by id, the higher `version` wins, an equal version keeps the stored row. This is the stale check of stage 1b (`InboundMessageProcessor`), so there is one place for it.
- **Deletions are tombstone rows**: `deleted = true`, `content` `""`, `pollResponse` null, `reactions` empty, new `version`; in `/messages/sync` `updatedMessages` (`deletedMessages` is gone) and in `messagechange` / `messageschange`. The client keeps the tombstone hidden (`MessageEntity.deleted` exists), also when it never had the message, so a stale backfill or initial copy can never bring it back. The local media file is deleted.
- **Cursor**: moves only with a `/messages/sync` page or the initial answer, in the same transaction as its messages (stage 1a). Socket frames, pushes, backfill pages and HTTP answers never move it.
- **Initial load** `GET /messages/initial` -> `{cursor, messages}` (newest 100 visible messages per chat I'm a member of, tombstones excluded). Runs when there is no cursor row (fresh install, login, destructive bump; `clearAll` clears the cursor). Order: `/chats/sync`, then the initial load, then `/messages/sync`. Unknown `chatId`s in the answer: `/chats/sync` first, then one transaction: messages, cursor and an edge for every ACTIVE chat (oldest `createdVersion` of its rows; fewer than 100 rows or none = complete). Own longer request timeout (the answer can be large; gzip is done by OkHttp and Darwin, no client change). No media download for initial rows; media loads when a row is shown.
- **Load on scroll, one rule for every chat**: per chat a lower edge in its own table `chat_history_edges` (`chatId` key, `edge` = oldest `createdVersion` of the gap-free range, `complete`). Own table so `/chats/sync` upserts never overwrite it; cleared in `clearAll`, on chat delete and on rejoin.
  - Shown: not deleted and `createdVersion >= edge`, plus local rows (`createdVersion = 0`: pending send, push row). The same filter for the chat list's last message, unread counts, search and shared content.
  - Unread: a chat whose shown rows are all unread and whose history is not complete shows "N+" (after the initial load "100+").
  - Scrolling up past the edge loads `GET /chats/{id}/messages?beforeVersion=<edge>&limit=50`. The page is applied in one transaction only if the stored edge is still the one the request started from (else it is dropped: rejoin or delete happened meanwhile). New edge = oldest `createdVersion` of the page; fewer rows than `limit` = complete.
  - A chat that appears later (new, joined, rejoined) while a cursor exists: edge = cursor + 1, set while holding `messageSyncLock` (no sync page in flight). Everything newer comes from the stream; the first page (`beforeVersion = edge`) loads right away so the chat list has its last message. Same result as the server's "first page without `beforeVersion`", and it also covers a sync page that raced the join (its messages lie below the edge and come from the backfill).
  - A row below the edge (change to an old message) is stored hidden: no media, no notification, until the backfill reaches it.
  - Jump to a message that is not shown (reply quote, search hit, notification): load pages until it is found or the history is complete.
- **New message** (notification, ack, media): no stored row and `version == createdVersion` (the insert frame). A change to an old message whose row is not stored is not new.
- **`messageschange {messages}`** (socket, at most 200 rows): the merge rule for every row; no notification, no ack. Wiring checklist "New socket message".
- **Rejoin = fresh chat**: the own member row's `joinedAt` in the chat response differs from the stored one, or the chat was `LEFT` and is ACTIVE again: delete the chat's server rows and treat it as a chat that appears later (edge = cursor + 1). Catches leave and rejoin while offline.
- **Unknown `chatId`** (any row, socket frame or push): `/chats/sync` first; still unknown: drop the row.
- Removed or left member: no sync, no backfill, no access by id. Locally the chat becomes `membershipState = LEFT`. A fresh install does not get left chats back (gap accepted 2026-12-03).
- Visibility for a member (server rule): `historyVisibility == FULL` or `message.createdVersion > member.joinedAtVersion`.
- Long offline: `/messages/sync` pages through every waiting change, however many; each page is one transaction, so a kill in the middle continues where it stopped.
- Search, shared content (pictures, links) and chat-detail counts see only loaded messages. Since 3.1.3 the full history of every active chat loads in the background while the app is open, online and on Wi-Fi (200 per page, one page per second, newest chat first; user, 2026-12-21, replaces the 2026-12-04 decision "no background loading"); until it is done, the newest 100 per chat after a fresh install, more after scrolling up.

### 2.4 Decisions

| # | Question | Decision |
|---|---|---|
| D1 | DIRECT chat with a non-friend (removed/blocked) | Hidden, as today. Messages stay; chat reappears on re-friend. Sending blocked by the server. (2026-10-10) |
| D2 | Default `historyVisibility` for new groups | `SINCE_JOIN`; the creator may pick `FULL` at create, never changed afterwards. Migrated groups and DIRECT chats are `FULL`. (2026-10-10, changed 2026-12-04) |
| D3 | Group metadata edits | Any member, as today. (2026-10-10) |
| D4 | DM to group conversion | Not supported; "add person" from a DM creates a new GROUP chat. (2026-10-10) |
| D5 | Server min-version gate | No. Old versions are unsupported anyway (2026-11-05). |
| D6 | Mute | Per chat member (`chatmembers.muted`, private). Server skips push, client skips the local notification. (2026-10-10) |
| D7 | Group deletion | Server deletes messages and media. (2026-10-10) |
| D8 | Removed/left group member | History stays read-only on the device (`LEFT`); wiped on group deletion, or by the user with "Delete chat" in the details (this device only; user 2026-12-05). (2026-10-10) |
| D9 | Self-DM legacy messages | Deleted as orphans by the server migration. (2026-10-10) |
| D10 | Who may flip `historyVisibility` | Nobody after create (2026-12-04; was: admins only, 2026-10-10). |
| D11 | Group extensions | Keep `ownerType GROUP` + `ownerId`; `ownerId` equals the chat id, no data change. The reserved `FRIENDSHIP` type later means the DIRECT chat id. (2026-11-12) |
| D12 | E2E key granularity | Per account, although the server has a device registry now. (2026-11-12) |
| D13 | Order | Pipeline first, then chat-based addressing, then E2E (user, 2026-11-12). Cut into 1a-1c and 2a-2c by the review of 2026-11-13, section 0. |

---

## 3. Stage 2: client steps

Stage 2 runs in three phases: 2a, 2b, 2c. Sections 3.1-3.7 ("Block A-G") are the inventory of every file that changes and what it looks like at the end of 2b. Section 3.0 says which part of each block is done in which phase.

How to find every place: after stage 2b these commands must print nothing outside `games/` (the counts are from 2026-11-12, 91 files):

```bash
grep -rEn "receiverId|groupMessage|isGroupMessage|isThisChatMessage|chatTargetId|EXTRA_GROUP_CHAT" composeApp/src androidApp/src iosApp --include="*.kt" --include="*.swift"
grep -rEn "\bgruppe\b|\bempfaenger\b|isGroup\b|groupChat\b" composeApp/src androidApp/src --include="*.kt"
grep -rEn "GroupEntity|GroupMemberEntity|GroupWithMembers|GroupResponse|GroupLocalDataSource|RoomGroupDataSource|/groups/" composeApp/src --include="*.kt"
```

### 3.0 Phases

Why two phases for one migration (review 2026-11-13): done in one go, the client does not compile from the first edit to the last (about 90 files), and it cannot be started until the new server exists. In 2a the whole client moves to `chatId` while server and wire stay as they are, so every step compiles, runs against today's server and can be released. 2b is then a small change at the edge of the client.

#### Phase 2a: `chatId` inside the client (client only, today's server)

**User, 2026-12-03: phase 2a is skipped.** Everything ships in one forced release (tags, chat-based, location notifications, extended onboarding), so after stage 1 the client goes straight to the new wire (2b) without `LegacyChatAddressing.kt`. The steps below stay as the inventory of what changes; their legacy parts are not built. Unsent messages lost on the Room bumps: accepted (user, 2026-12-03).

Target of 2a: `receiverId`, `groupMessage`, `gruppe`, `empfaenger` and `isGroup` exist only in the wire DTOs, the DTO mappers, the `Ktor*RemoteDataSource` implementations, `PayloadDecoder`, the Room group tables and the new file below. Everything else uses `chatId` and `Chat.type`.

New file `C/chat/domain/LegacyChatAddressing.kt` (pure functions, deleted in 2b):

```kotlin
/** Chat ids while the server still addresses by receiver id + group flag. Deleted in stage 2b. */
const val LEGACY_DIRECT_PREFIX = "direct-"

/** A GROUP chat id is the group id. A DIRECT chat id is "direct-<partner user id>". */
fun legacyDirectChatId(partnerUserId: String): String = LEGACY_DIRECT_PREFIX + partnerUserId

fun legacyChatId(senderId: String, receiverId: String, groupMessage: Boolean, ownId: String): String =
    if (groupMessage) receiverId else legacyDirectChatId(if (senderId == ownId) receiverId else senderId)

data class LegacyTarget(val receiverId: String, val groupMessage: Boolean)

fun legacyTarget(chatId: String): LegacyTarget =
    if (chatId.startsWith(LEGACY_DIRECT_PREFIX)) LegacyTarget(chatId.removePrefix(LEGACY_DIRECT_PREFIX), groupMessage = false)
    else LegacyTarget(chatId, groupMessage = true)
```

Why the prefix: in 2b a DIRECT chat gets a real id that is not the partner's user id. With the prefix, code that uses a chat id as a user id fails already in 2a (the user is not found), while today's server is still there to test against. The partner of a DIRECT chat is always read from `Chat.partnerUserId`, never from the id. `legacyTarget` is called only in the files named in the target of 2a.

In 2a a DIRECT chat is not stored. `ChatRepository` builds it from the partner's `User` (id `legacyDirectChatId(user.id)`, `type = DIRECT`, `partnerUserId = user.id`, name and picture of the user); a GROUP chat is built from the group tables as today. In 2b the same repository functions read the new `chats` table; their callers do not change.

Steps (each one compiles and runs against today's server; ask the user to try the named flows after each step):

- [x] *(skipped, user 2026-12-03)* **2a.1 Renames only, no behaviour change**: `Group` -> `Chat` (new fields `type: ChatType = GROUP`, `partnerUserId: String? = null`), `GroupMember` -> `ChatMember`, `GroupMemberAction` -> `ChatMemberAction`, `GroupRepository` -> `ChatRepository` with the function names of Block A, `OfflineFirstGroupRepository` -> `OfflineFirstChatRepository`, `FakeGroupRepository` -> `FakeChatRepository`. Room entities, DAOs and DTOs keep their `Group*` names until 2b. Use the IDE-style rename (every caller changes with it).
- [x] *(skipped, user 2026-12-03)* **2a.2 Add the new key next to the old one**: create `LegacyChatAddressing.kt`. `Message.chatId` and `MessageEntity.chatId` (index `{chatId, sendDate}`), filled in `MessageResponse.toDomainMessage`, in the four `MessageEntity(...)` builders of the send (`OfflineFirstMessageRepository.kt:387-466`) and in `InboundMessageProcessor.applyPush`. New functions next to the old ones, with the names of Blocks A and B: `getMessagesByChatIdFlow(chatId, limit)` and the other `chatId` queries in `MessageDao`, `MessageLocalDataSource`, `MessageRepository`; `ChatRepository.getChatByIdFlow` / `getChatById` for DIRECT ids (built from the user); `ChatRepository.getDirectChatIdForUser(userId)` (returns `legacyDirectChatId(userId)` when the user is stored); `ChatListItem.chatId`, `type`, `partnerUserId`. `MessageRepository.sendMessage(chatId, ...)` and the other write functions with `chatId` call `legacyTarget(chatId)` at the remote data source call. `MessageContentCodec.encode(text, chatId)`. Database version +1.
- [x] *(skipped, user 2026-12-03)* **2a.3 Navigation and chat screen** (Block E, first two items): `Route.Chat(chatId, highlightMessageId)`, `OpenChatTracker`, `AppLifecycleManager`, `GlobalViewModel`, `ChatViewModel` and its screen files. All 17 `Route.Chat(` call sites change in this step; a caller that still holds `(id, isGroup)` builds the id with `if (isGroup) id else legacyDirectChatId(id)` for now. Try: open a DIRECT and a GROUP chat, send, receive, mark read, jump to a message.
- [x] *(skipped, user 2026-12-03)* **2a.4 Details, shared content, chat list, new chat** (Block E, items three and four). Try: chat list order, unread counts, pinning, search, details of both chat types, creating a group.
- [x] *(skipped, user 2026-12-03)* **2a.5 Other features that open or name a chat** (Block E, item five; `C/events/` and `C/groupextensions/` uses of the renamed classes).
- [x] *(skipped, user 2026-12-03)* **2a.6 Notifications** (Block F without the payload change): `DecodedNotification.Message.chatId` is computed in `PayloadDecoder` with `legacyChatId` from the old payload fields and replaces `chatTargetId`; `MessageNotifier`, `MessageNotificationMapper`, `NotificationContent`, Android notifier and receivers, `MainActivity`, `IosPushDelegateBridge` use it. Notification id = `chatId.hashCode().absoluteValue`; cancel all message notifications once on the first start after the update. Try: push with the app closed, reply and mark-as-read from the notification, tap opens the right chat.
- [x] *(skipped, user 2026-12-03)* **2a.7 Preferences**: `Draft(chatId, text)` (convert stored drafts once with `if (group) chatId else legacyDirectChatId(chatId)`); pinned chats are mapped at the settings DTO boundary (the server keeps `{chatId, group, pinTimePoint}` until 2b).
- [x] *(skipped, user 2026-12-03)* **2a.8 Remove the old key**: delete `Message.receiverId`, `Message.groupMessage`, `isGroupMessage()`, `isThisChatMessage()`, the old DAO queries and repository functions with `gruppe`, the two old message indexes, every temporary `if (isGroup) ... legacyDirectChatId(...)` of 2a.3, and `content` from `Message.toString` (privacy flaw F21). `MessageEntity` drops `receiverId` and `groupMessage`; the offline queue gets its target from `legacyTarget(chatId)`. Tests and fakes (Block G). Database version +1.
- [x] *(skipped, user 2026-12-03)* **2a.9 Check**: the first two greps above print matches only in the files named in the target of 2a. `grep -rn "legacyTarget(\|legacyDirectChatId(\|legacyChatId(" composeApp/src androidApp/src` prints only those files. All three compile checks pass.

2a is released on its own. User-facing: one full reload of all data.

#### Phase 2b: wire switch (client and server, one release)

Precondition: 2a is released. The server with its stage 2 runs on the test server (`BASE_SERVER_URL_TEST`, `C/constants.kt:5`) with a migrated copy of the production data, and the server agent has replied with the final contract for section 2.2. The client is built against that server, never against a server that does not exist yet.

- [x] **2b.1 Network** (Block C): DTOs, `MessageResponseMapper` (`chatId`, `createdVersion`, nullable `senderId` come from the wire), remote data sources on `/chats/*`, socket `ChatChange`.
- [x] **2b.2 Room** (Block B): `ChatEntity`, `ChatMemberEntity` replace the group tables; `MessageEntity.createdVersion`; `senderId` nullable. Database version +1.
- [x] **2b.3 Repositories** (Block D): `syncChats` on `/chats/sync`, DIRECT chats come from the server, initial load, load on scroll, tombstones and rejoin (section 2.3), the unknown-chat rule in `InboundMessageProcessor`, mute through `/chats/settings` (the mute switch exists today as a local flag `notisMuted` on user and group). A chat I left is stored with `membershipState = LEFT` and is **not** shown in the chat list yet (same as today, where it disappears); 2c shows it.
- [x] **2b.4 Notifications** (Block F, payload part): new push fields, iOS extension.
- [x] **2b.5** Delete `LegacyChatAddressing.kt`. Drafts keyed by a `direct-` id are dropped. Cancel all message notifications once on the first start after the update.
- [ ] **2b.6 Check and release**: section 3.8.

#### Phase 2c: features on top (client only, after 2b is live)

- [ ] ~~**2c.1** `historyVisibility` toggle for admins in the chat details (D10).~~ Gone (contract change 2026-12-04): fixed at create; the group creator picks it in the group creator.
- [x] **2c.2** A `LEFT` chat is shown in the chat list, read-only, with a disabled composer (D8). Done 2026-12-05 (`5f0f60c1`..3d): left groups in the chat list with an exit icon, never a share target; a notice instead of the composer; messages only copy and details (no reply, reaction, vote, edit, delete); details read-only, the ⋮ only "Delete chat" (this device only, with confirm; user 2026-12-05, extends D8).

New strings go to `values/`, `values-de/`, `values-it/` (never `values-de-rAT`).

### 3.1 Block A: domain models

**Built 2026-12-04 (stage 2b step 1, user: one block per step; the client does not compile until the last block).** Differences to the list below: `loadOlderMessages(chatId)` and `isChatHistoryCompleteFlow(chatId)` live in `MessageRepository` (they load and show messages), not in `ChatRepository`. `getCommonChats` is `getCommonGroupChats` (GROUP chats only). Mute is `ChatRepository.setMuted(chatId, muted)`; `changeGroupSettings` keeps name, description, `membersCanAdd`. `createGroup` takes `historyVisibility`. `ChatMember.joinDate` is epoch ms (`Long`). `ChatListItem.id` is the chat id; a plain user row (member pickers, birthdays) still carries the user id there, the user is always read from `partnerUserId` (`User.toChatListItem(chatId = null)`). `MessageSearchResult` drops `isGroup`. `Message.isAboutUser` takes the `chatType`. Also moved in this step: `Event.chatId` (`getEventFlowForChat`, `getEventChatIdsFlow`, `chatIds()`, `detachEvent(chatId)`), `ChatListRepository.setPinnedChat(chatId, pinned)`, `SettingsRepository.getDraft(chatId)` / `saveDraft(chatId, text)`, `UserRepository.sendWake(chatId, reason)`.


- [x] `C/chat/domain/Message.kt`: remove `receiverId` (`:43`), `groupMessage` (`:49`), `isGroupMessage()` (`:76`), `isThisChatMessage()` (`:83-98`); add `chatId: String`, `createdVersion: Long = 0`; `senderId: String?`. Remove `content` from `toString` (`:100-131`, privacy flaw F21).
- [x] `C/chat/domain/Group.kt` -> `Chat.kt`: `Chat(id, type: ChatType, partnerUserId?, name?, ..., membershipVersion, historyVisibility, muted, membershipState, members)`. New enums `ChatType { DIRECT, GROUP }`, `HistoryVisibility { FULL, SINCE_JOIN }`, `MembershipState { ACTIVE, LEFT }`. `GroupMember` -> `ChatMember`, `GroupMemberAction` -> `ChatMemberAction`.
- [x] `C/chat/domain/ChatListItem.kt`: `isGroup` -> `type` + `partnerUserId`. `ChatListSearch.kt`, `MessageSearchResult.kt`, `FriendRequestState.kt`: same.
- [x] `C/chat/domain/GroupRepository.kt` (`:17-67`) -> `ChatRepository`: same functions renamed (`getAllChatsFlow`, `getChatByIdFlow`, `getChatById`, `getChatMembers`, `getCommonChats`, `syncChats`, `getProfilePicturesForChatIds`, `fetchMissingChatPictures`, `createGroup`, the `change*` functions, `deleteChat`), plus `suspend fun getDirectChatIdForUser(userId: String): String?`, `suspend fun setMuted(chatId, muted)`, `suspend fun loadOlderMessages(chatId: String)` (one backfill page below the edge, section 2.3). No `setHistoryVisibility` (fixed at create).
- [x] `C/chat/domain/MessageRepository.kt`: every function with `(…, gruppe: Boolean)` loses that parameter and takes `chatId` (`:18-41`, `:104-125`, `:163`, `:174-179`); `getMessagesByUserIdFlow` -> `getMessagesByChatIdFlow`; `empfaenger` -> `chatId`; `deleteMessagesForGroups` -> `deleteMessagesForChats`.

### 3.2 Block B: Room

**Built 2026-12-04 (stage 2b step 2).** Database version 108 (destructive). One SQL filter `SHOWN_MESSAGE` in `Daos.kt` (not deleted, and `createdVersion` 0 or at/above the chat's edge) is used by the chat screen, chat list, unread counts, mentions, search inputs, shared content and the media job. `ChatEntity` has no `memberName` (the server sends no names). Edge writes live in `MessageLocalDataSource`: `applyInitialLoad` (messages, cursor, edges in one transaction), `startChatHistory`, `restartChatHistory` (rejoin: deletes sent rows and their readers, keeps pending sends), `applyHistoryPage` (only if the stored edge is still the expected one), `isHistoryCompleteFlow`. `applySyncPage` lost `deletedIds` (tombstones are rows). `ChatLocalDataSource.markChatLeft`, `getUnknownChatIds`, `getDirectChatIdForUser`. `UserEntity` / `User` lost `notisMuted`. `EventEntity.chatId`.


- [x] `C/chat/data/local/entity/`: `GroupEntity.kt` -> `ChatEntity.kt`, `GroupMemberEntity.kt` -> `ChatMemberEntity.kt`, `relations/GroupWithMembers.kt` -> `ChatWithMembers.kt`, `GroupEntityMapper.kt` -> `ChatEntityMapper.kt` (fields in section 2.1). `MessageEntity.kt`: fields and the index list (`:15-37`) per section 2.1; rewrite the index comments. `MessageEntityMapper.kt`, `relations/MessageWithReaders.kt`, `ChatAggregate.kt`: `chatId`.
- [x] `C/datasource/database/Database.kt:24-26`: entity list, version + 1. `C/datasource/database/Daos.kt`:
  - `getChatAggregatesFlow` (`:169-182`), `getLastMessagePerChatFlow` (`:195-210`): `GROUP BY chatId`, no CASE, no `ownId` parameter if it is no longer needed.
  - `getMessagesByUserIdFlow` (`:227-244`) -> `getMessagesByChatIdFlow(chatId, limit)`; `getMessageCountSince` (`:250`), `getOldestUnreadSendDate` (`:262`), `getMessagesByUserId` (`:273`), image/type/count/link flows (`:281-341`): `WHERE chatId = :chatId`.
  - `deleteMessagesForGroup` (`:360`) -> `deleteMessagesForChat`; `deleteReadersForGroupMessages` (`:431`) -> `deleteReadersForChatMessages`.
  - `getImageMessages` / `getAudioMessages` (`:373`, `:377`): `chatId IN (SELECT id FROM chats)`.
  - `getUnreadChatCountFlow` (`:393-406`): join `chats`; DIRECT chats count only while the partner is an ACCEPTED friend (D1); `LEFT` chats do not count.
  - `GroupDao` (`:437-493`) -> `ChatDao` on `chats` / `chat_members`; add `getDirectChatIdForUser(partnerUserId)`. `AllDatabaseDao` `clearGroups` / `clearGroupMembers` (`:531-535`) and `clearAll` (`:554`).
  - `EventDao.getEventFlowByGroupId` (`:632`) -> `getEventFlowByChatId`.
- [x] `C/chat/data/local/`: `GroupLocalDataSource.kt` + `RoomGroupDataSource.kt` -> `ChatLocalDataSource` + `RoomChatDataSource`; `MessageLocalDataSource.kt` (`:40-61`, `:83-86`) + `RoomMessageDataSource.kt`: `chatId` signatures.
- [x] Wiring checklist "New stored field" in `CLAUDE.md`: entity, both entity mappers, DTO mapper, a `TypeConverter` for the three new enums (`C/datasource/database/RoomTypeConverters.kt`), version bump.

### 3.3 Block C: network

**Built 2026-12-04 (stage 2b step 3).** Field names checked against the server code. `ChatResponse` / `ChatMemberResponse` (`role` MEMBER/ADMIN, `joinedAt` epoch ms, no names), `ChatSyncResponse(updatedChats, leftChats, deletedChats)`, `ChatMemberActionRequest(action, chatId, userId)`, `ChatSettingsRequest` with `muted`. `ChatResponse.toChat(ownId, existing)` finds the DIRECT partner. `InitialMessagesResponse(cursor, messages)`; `initialMessages()` gets its own 120 s timeout (`ServerClient.safeGet(requestTimeoutMillis)`). `getChatMessages(chatId, beforeVersion, limit)` on `GET /chats/{id}/messages`. `deleteMessage` answers the tombstone row (`MessageResponse`). `setread?chatid=&timestamp=`. `PinnedChat(chatId, pinTimePoint)` (class in `Preferencemanager.kt`). `EventJoinResponse(chat, event)`. Socket: `messagechange` with `deleted` carries the tombstone row and is merged (no local delete); `messageschange` -> `MessageHandler.applySocketBatch`; `chatchange` -> `ChatResponseWriter.write / markLeft / delete`. Both new names are block D work (`ChatResponseWriter` in `chat/data`, like `UserResponseWriter`: upsert, member prefetch, picture, edge + first page of a new or rejoined chat). Recap DTOs stay on `groupId` (server unchanged there).


- [x] DTOs: `C/chat/data/remote/dto/MessageNetworkDtos.kt:9-52`, `C/datasource/network/dto/MessageNetworkDtos.kt:7-30`, `C/datasource/network/dto/GroupNetworkDtos.kt` -> `ChatNetworkDtos.kt` (`ChatResponse`, `ChatMemberResponse`), `C/chat/data/remote/dto/GroupNetworkDtos.kt` + `GroupResponseMapper.kt` -> chat versions, `C/chat/data/remote/dto/UserNetworkDtos.kt` (wake request), `C/datasource/network/dto/SettingsNetworkDtos.kt` (`PinnedChat`), `C/datasource/network/dto/EventNetworkDtos.kt` (`chatId`), `C/datasource/network/dto/NotificationNetworkDtos.kt`.
- [x] `C/chat/data/remote/dto/MessageResponseMapper.kt:25-31`: `chatId`, `createdVersion`, nullable `senderId` (`myMessage = senderId == ownId`).
- [x] `C/chat/data/remote/MessageRemoteDataSource.kt:21-44` + `KtorMessageRemoteDataSource.kt`: `chatId` instead of `empfaenger` + `gruppe`; `setMessagesRead(chatId, timeStamp)`; new `getChatMessages(chatId, beforeVersion, limit)`. Remove the two `println` of requests (`KtorMessageRemoteDataSource.kt:66, :138`, flaw F21).
- [x] `C/chat/data/remote/GroupRemoteDataSource.kt` + `KtorGroupRemoteDataSource.kt` -> `ChatRemoteDataSource` + `KtorChatRemoteDataSource` on `/chats/*`. `UserRemoteDataSource.kt` + `KtorUserRemoteDataSource.kt`: wake by `chatId`.
- [x] Socket: `SocketConnectionMessage.GroupChange` (`SocketConnectionMessage.kt:80-82`) -> `ChatChange` with `@SerialName("chatchange")`; handler branch (`:483-497`) upserts the chat; a chat that is new locally or rejoined gets its edge and first page (section 2.3). New `MessagesChange` (`@SerialName("messageschange")`, `messages` with a default) through the merge rule. Wiring checklist "New socket message" in `CLAUDE.md`: `subclass(...)` in `C/datasource/network/AppJson.kt`.

### 3.4 Block D: repositories

**Built 2026-12-04/05 (stage 2b step 4).** `MessageHandler` (tombstones keep no text or media path and delete the local file; rows of an unknown chat run one `/chats/sync` outside the lock, still unknown = dropped; `applyInitialLoad`, `applyHistoryPage`, `applySocketBatch`, `startChatHistory` / `restartChatHistory` under the write lock; a push of an unknown chat stores nothing, no chat sync in the push path, the banner must not wait; `applySocket` returns null for a dropped row, so the socket sends no ack and the server's push shows the banner). `ChatHistoryLoader` (backfill, 50 per page), `ChatResponseWriter` (`write`, `writeAndLoad`, rejoin check), `ChatPictureDownloader`, `OfflineFirstChatRepository` (a LEFT chat is sent to `/chats/sync` with timestamp 0, so a rejoin always comes back), `OfflineFirstMessageRepository` on `chatId` (initial load when the cursor is 0; media only for new or stored rows), coordinator (chat job before message job), events on `chatId`. Chat list (user, 2026-12-04: "as efficient as possible"): one query `ChatDao.getChatListRowsFlow` (chat, partner user columns, counters, mention, event flag) + last message + pins, `distinctUntilChanged` (a friend's location tick no longer rebuilds the list); `ChatAggregate` and the separate aggregate / mention queries are gone. Also: wake by `chatId`; drafts `Draft(chatId, string)` under the new key `chat_drafts`; drafts from before are not read (user, 2026-12-05: no backwards compatibility, all old drafts gone); DI (`MessageHandler` gets `ChatRepository` lazily). `PictureManager.getProfilePicFilePath(id, gruppe)` has no caller, left as it is.

- [x] `C/chat/data/InboundMessageProcessor.kt`: map `chatId`; before storing, if a `chatId` is unknown locally call `chatRepository.syncChats()` once per batch (section 2.3). `applyPush`: `chatId` from the payload (replaces `OfflineFirstMessageRepository.kt:876-877`).
- [x] `C/chat/data/OfflineFirstMessageRepository.kt`: `sendMessage` / `sendVoiceMessage` / `sendMessageForResult` (`:349-611`) take `chatId`; the four `MessageEntity(...)` builders (`:387-466`) set `chatId`; `sendOfflineMessages` chat key (`:638`) = `queued.chatId`; `setAllChatMessagesRead(chatId, timestamp)` (`:922`), `markChatReadInBackground` (`:948`); read wrappers (`:98-123`); `deleteMessagesForChats` (`:206`).
- [x] `C/chat/data/OfflineFirstGroupRepository.kt` -> `OfflineFirstChatRepository.kt`: `syncGroups` -> `syncChats` on `/chats/sync`: `updatedChats` upsert, `leftChats` -> `membershipState = LEFT` (keep messages), `deletedChats` -> delete chat, its messages, readers and its group extensions (`GroupExtensionDao.deleteForOwners`, `Daos.kt:652`). Rejoin check (own `joinedAt`) and the edge of new chats per section 2.3. New `loadOlderMessages`. `getDirectChatIdForUser`.
- [x] `C/app/data/DefaultDataSyncCoordinator.kt`: group job (`:164-171`) -> chat job; it must finish before the message job starts using chat ids, or the unknown-chat rule above covers it. The purge after the jobs (`:293`) uses `deletedChats` only.
- [x] `C/chat/data/OfflineFirstChatListRepository.kt`: `getChatListFlow` (`:76`) = chats + aggregates, DIRECT rows join the partner `UserEntity` and show only while ACCEPTED (D1), `LEFT` GROUP chats shown read-only (phase 2c; hidden in 2b); `getMessageSearchFlow` (`:164`) reads `message.chatId`; delete `chatKey()` (`:254`); `setPinnedChat(chatId, pinned)` (`:240`).
- [x] `C/chat/data/OfflineFirstUserRepository.kt`: `sendWake(chatId, reason)`. `C/events/`: `groupId` -> `chatId` in `data/local/entity/EventEntity.kt`, `EventEntityMapper.kt`, `data/local/EventLocalDataSource.kt`, `RoomEventDataSource.kt`, `data/OfflineFirstEventRepository.kt`, `data/remote/dto/EventNetworkDtos.kt`, `EventResponseMapper.kt`, `domain/Event.kt`, `domain/EventRepository.kt`.
- [x] `C/groupextensions/`: no key change (D11). Only replace uses of `Group` / `GroupRepository` by `Chat` / `ChatRepository` in `data/OfflineFirstGroupExtensionRepository.kt`, `presentation/GroupExtensionViewModel.kt`, `presentation/split/SplitViewModel.kt`, `SplitMembers.kt`, `editor/SplitExpenseEditorViewModel.kt`.
- [x] `C/datasource/preferences/Preferencemanager.kt`: `PinnedChat(chatId, pinTimePoint)` (`:478`), `Draft(chatId, text)` (`:495-519`); drafts are converted in 2a.7, the direct ones are dropped in 2b.5. `C/settings/` wrappers follow.
- [x] `C/utilities/PictureManager.kt` + `AndroidPictureManager.kt`, `IosPictureManager.kt`, `DesktopPictureManager.kt`: keep the group picture path for GROUP chats; a DIRECT chat shows the partner's user picture.
- [x] `C/di/Modules.kt`: renamed classes (`:241`, `:244-248`), ViewModel parameters (`ChatViewModel` `:388`, `ChatDetailsViewmodel` `:408`, `SharedContentViewModel` `:471`).

### 3.5 Block E: navigation and presentation

**Built 2026-12-05 (stage 2b step 5).** Routes, `OpenChatTracker` and `NotificationOpenData` take a `chatId` only. Auto-read waits `OpenChatTracker.AUTO_READ_DELAY` (500 ms), notification suppression keeps `SEEN_CONFIRM_DELAY` (1.5 s). The chat screen reads its chat (`getChatByIdFlow`): type, members (colors) and partner come from there; the bubbles learn "group chat" from `SenderInfo.inGroupChat` (sender name, own-name highlight, reply label). Scrolling to the top with every stored message on screen loads one server page (`loadOlderMessages`); a chat with fewer stored messages than one window asks once at open (a first page that failed offline). Failures there are only logged. Chat details read the chat first and use `partnerUserId` for every user action (nickname, description, remove friend, tags, map). Starting from a user: `ChatRepository.directChatRoute(userId)` (`C/app/navigation/DirectChatRoute.kt`) opens the DIRECT chat or, without one, the user popup (birthdays, events birthday, map); the user popup's message / info buttons do nothing while the friend's chat is not synced yet. A tapped notification whose id is no stored chat is tried as a user id (old notification), else the chat list stays. Group creator sends the picked rows' `partnerUserId`s and `historyVisibility = SINCE_JOIN` (server default until 2c lets the creator pick). Pins on the map: pinned DIRECT chats pin their partner. Group extensions read `ChatRepository`. No mute UI exists yet (`ChatRepository.setMuted` is ready).

- [x] Auto-read delay 500 ms (user, 2026-12-05): the open chat's mark-read waits 500 ms (`ChatViewModel.kt:947` uses `OpenChatTracker.SEEN_CONFIRM_DELAY` now); notification suppression keeps 1.5 s (`OpenChatTracker.isSeenAfterConfirmDelay`, home-swipe protection). Two constants in `OpenChatTracker`.
- [x] `C/schneaggmap/presentation/SchneaggmapViewModel.kt:490`: pinned friends were `pinnedChats.filterNot { it.group }.map { it.chatId }` (user ids); pins are chat ids now, map DIRECT chats to their `partnerUserId`.

- [x] `C/app/navigation/Route.kt`: `Chat(chatId, highlightMessageId)` (`:18`), `ChatDetails(chatId)` (`:43`), `ChatSharedContent(chatId, …)` (`:47`). `C/app/App.kt` entries, `C/app/OpenChatTracker.kt` (`OpenChat(chatId)`, all four functions lose `isGroup`), `C/app/AppLifecycleManager.kt` (`notifyNotificationOpened(chatId, …)`), `C/app/GlobalViewModel.kt`.
- [x] Chat screen: `C/chat/presentation/chat/ChatViewModel.kt`, `ChatScreen.kt`, `ChatState.kt`, `MessageDisplayMapper.kt`, `uielements/ChatTopBar.kt`, `messagecomposables/content/MessageContent.kt`, `messagecomposables/options/RepliedMessagePreview.kt`, `options/ReactionView.kt`, `C/sharedUi/buttons/UserButton.kt`: "is group" comes from `chat.type`. A `LEFT` chat disables the composer (phase 2c).
- [x] Details: `chatdetails/ChatDetailsViewmodel.kt`, `ChatDetails.kt`, `Composables.kt`, `sharedcontent/SharedContentViewModel.kt`, `SharedContentScreen.kt`, `birthdays/BirthdaysViewModel.kt`. Mute goes through the server (D6, phase 2b). The `historyVisibility` toggle for admins (D10) is phase 2c. New strings go to `values/`, `values-de/`, `values-it/` (never `values-de-rAT`).
- [x] Chat list and new chat: `chatselector/ChatSelectorViewModel.kt`, `ChatSelector.kt`, `MessageChatSelector.kt`, `newchat/NewChatViewModel.kt`, `GroupCreatorViewModel.kt`, `GroupCreator.kt`.
- [x] Places that start from a user and need a chat: resolve with `getDirectChatIdForUser` (null = show the "not friends" hint): `C/schneaggmap/presentation/SchneaggmapViewModel.kt`, `C/events/presentation/EventsViewModel.kt`, `events/presentation/detail/EventDetailViewModel.kt`, `EventDetailScreen.kt`, `events/presentation/uielements/EventEditPopup.kt`, `EventsState.kt`, `birthdays/BirthdaysViewModel.kt`, and the mention / combo text sources (find with the grep above).
- [x] Preview fixtures: `messagecomposables/MessageViewWithActions.kt`, `content/poll/PollPreviewData.kt`.

### 3.6 Block F: notifications

- [x] `C/utilities/notifications/PayloadDecoder.kt`: `DecodedNotification.Message(msgId, senderName, messageType, chatId, chatType, chatName, content, senderId, reaction, sendDate, answerId)`; delete `chatTargetId` (`:30`); wake payload `chatId`, `chatName` (`:55-61`). Wiring checklist "New push type" in `CLAUDE.md` applies to the changed fields.
- [x] `C/chat/data/MessageNotifier.kt`, `C/utilities/notifications/MessageNotificationMapper.kt` (`:16`, `:30`), `NotificationContentResolver.kt`, `NotificationContent.kt` (`groupChat` field): `chatId` directly; notification id = `chatId.hashCode().absoluteValue`. Skip the notification when `ChatEntity.muted` (D6).
- [x] Android: `A/utilities/notifications/AndroidNotifier.kt` (35 places), `ReplyReceiver.kt`, `MarkAsReadReceiver.kt` (drop `EXTRA_GROUP_CHAT`), `AppFirebaseMessagingService.kt`, `androidApp/src/main/kotlin/org/lerchenflo/androidApp/MainActivity.kt`. Notifications posted before the update carry old user ids: on open, if the id is no known chat try `getDirectChatIdForUser(id)`, else open the chat list. Cancel all message notifications once on the first start after the update.
- [x] iOS: `iosApp/SchneaggchatNotificationServiceExtension/NotificationPayload.swift`, `NotificationService.swift` (title fallback uses `groupMessage`), `NotificationStrings.swift` if texts change; `I/utilities/notifications/IosPushDelegateBridge.kt:66-80`.

**Built 2026-12-05 (stage 2b step 6).** Push `message`: `chatId`, `chatType` (unreadable: GROUP when `chatName` is set), `chatName`; `wake`: `chatId`, `chatName` (group wake = name set). Banners key on `chatId` (id = `chatId.hashCode().absoluteValue`); a muted chat gets none (socket, push and reactions; a failed chat read shows the banner). The socket drops a message whose chat is still unknown after a chat sync without ack, so the server push shows it. Android conversation picture: the group's, for DIRECT the partner's; a reply reads "group conversation" from the shown notification. All notifications are cleared once on the first start after the update (`pre_chat_notifications_cleared`). iOS extension reads the same fields.

### 3.7 Block G: tests and fakes (edit only)

`composeApp/src/commonTest/.../fakes/FakeMessageRepository.kt` (34 places), `FakeChatListRepository.kt`, `FakeGroupRepository.kt` -> `FakeChatRepository.kt`, `FakeUserRepository.kt`, `FakeSettingsRepository.kt`, `FakePictureManager.kt`, `testutil/TestModels.kt`, `testutil/GlobalStateReset.kt`; ViewModel tests under `commonTest/.../chat/presentation/`; `T/testutil/SendPathFixture.kt`, `FakeMessageServer.kt`, `T/chat/data/*Test.kt`, `T/chat/ChatLoadingBenchmark.kt`, `T/chat/presentation/newchat/GroupCreatorViewModelTest.kt`.

**Built 2026-12-05 (stage 2b step 7).** Fakes on chats (`FakeGroupRepository` -> `FakeChatRepository`), test models `testGroup` (GROUP chat), `testDirectChat`, `testMessage(chatId)`. `SendPathFixture` stores the DIRECT chat `CHAT_ID` up front (messages of an unknown chat are dropped); `FakeMessageServer` serves `/messages/initial` from its sync page queue (first sync of an empty database). The chat list test seeds chat rows (`c-<partner>`). `ChatLoadingBenchmark` compares whole history vs window on the chat query. Unused `PictureManager.getProfilePicFilePath` removed; the chat details flag is `isGroupChat`. All compile checks pass (jvm, android, androidApp, ios, ios tests), `:composeApp:jvmTest` passes; the three greps print only `TagGroupEntity` (tags, unrelated).

### 3.8 Done criteria and release of stage 2b

- The three greps at the top of section 3 print nothing outside `games/`. Checked 2026-12-05: nothing, except grep 3 matching `TagGroupEntity` (tag catalog groups, not chats).
- Compile checks pass: `:composeApp:compileKotlinJvm`, `:composeApp:compileAndroidMain`, `:composeApp:compileKotlinIosSimulatorArm64`.
- **Extended release test (user, 2026-12-04, "really important")**: the new client build against the test server (`BASE_SERVER_URL_TEST`) with a migrated copy of production (server plan section 3 point 3; the server adds a Docker API test and a migration test). Needs two accounts, the first one on two devices (Android and iOS), plus desktop. Cases:
  - fresh install: initial load (newest 100 per chat, a migrated chat with old reactions shows its newest messages in order), scroll up loads older pages, kill the app in the middle and start again;
  - send, edit, react, vote, delete in a DIRECT and a GROUP chat, every change shows on the other devices without restart, a deleted message never comes back;
  - read receipts: reading on one device clears the unread badge on the reader's second device;
  - join a group with a long history (first page, then older pages on scroll);
  - leave and rejoin a group, once online and once while offline (fresh chat, `SINCE_JOIN` shows only from the rejoin on);
  - unfriend and re-friend (the chat hides, then the same chat comes back; sending blocked in between);
  - account deletion of a partner (direct chat hidden, the partner's messages gone in groups);
  - push with the app closed on Android and iOS, reply and mark as read from the notification.
- **Message access test (user, 2026-12-04: "100% sure no user can access another user's messages", every edge case covered)**: part of the extended release test, must pass before the release. Each case is tried with real requests (forged ids, other users' chat and message ids, a third account that is in none of the chats) and must return nothing (`CHAT_NOT_MEMBER` / `CHAT_NOT_FOUND`, empty lists), never a message, its text, media, poll, reactions or readers. The server side belongs in its Docker API test (server plan section 3); the client side is tried on devices.
  - Server, read paths: `/messages/sync` and `/messages/initial` deliver only chats I'm a member of right now (never another pair's DIRECT chat, never a chat I left or was removed from, never a deleted chat); backfill `GET /chats/{id}/messages` for a foreign, left or deleted chat; image and audio fetch by message id of a foreign chat, after leaving, of a deleted message; any answer that echoes a message.
  - Server, `SINCE_JOIN`: nothing created before my join through sync, initial load, backfill, media fetch, `answerId` quote, or a later change of an old message (reaction, read, edit, vote, tombstone: visibility uses `createdVersion`, never `version`); rejoin shows nothing sent while I was out.
  - Server, write paths by message id in a foreign or invisible chat: edit, delete, react, vote, poll edit, delete poll option, setread, send with a foreign `answerId`; refused, and the error never carries the message.
  - Server, live delivery: `messagechange`, `messageschange`, `chatchange` and pushes reach only current members (and the acting user's own devices); none after leave, removal, chat delete or account deletion; muted members get no push but still nothing foreign.
  - Server, chat membership edges: event chats (an invite is no membership until the join), adding non-friends (`CHAT_NOT_FRIENDS`), DIRECT chat after unfriend / block (both stay members, read-only, no third party), account deletion (tombstones, no content left, the deleted account's token is dead), group extensions and pinned chats of foreign chats, a random or guessed chat id.
  - Server, migration: on the production copy every user sees exactly the messages they saw before the migration, no more (self-DM orphans gone, every old direct message in the right pair's chat, group messages only for members).
  - Client: logout and login as another user on the same device shows nothing of the first user (messages, media files, drafts, notifications, sync cursor and edges cleared); pushes for the logged-out account are not shown; a notification tap after a user switch opens nothing foreign.
- Old client check: start the last released version (2a) against the migrated test server. It may show errors, but it must not crash in a loop, must not lose its login, and its update prompt must still appear. Old versions are unsupported (D5), but they must fail in a safe way.
- User-facing changelog line (the user adds it): chats reload once after the update; drafts are cleared.
- ~~Open before the build: the unsent-queue decision in `todo/Todo.md`.~~ Decided (user, 2026-12-03): accept the loss.

Release order (one maintenance window, as short as possible):

1. Submit Android and iOS and wait until **both** are approved and held: Play "managed publishing", App Store "manually release this version". Do not let either store release on its own.
2. Server: backup, then deploy. Its migration runs before it serves and can take minutes (the server plan measures this in the dry run).
3. Release both store versions and the desktop build at once.
4. Run the smoke test against production with the released builds.

There is no way back after step 3: new messages exist only in the new format. The way back before step 3 is in the server plan (section 1.4).

### 3.9 What stage 2 gives stage 3

One mechanism for every chat, no DM branch in the crypto layer:
- One member list and one `membershipVersion` per chat: a change of it is the trigger for a new chat key (section 4.6).
- One server rule for chat keys: creator and recipient are both members of `chatId`.

---

## 4. Stage 3: end-to-end encryption

Rewritten 2026-12-28 with the user. It replaces the version of 2026-11-12/13 (git history), which was built on the curve P-256, had a ratchet per sender and wrote the message protocol by hand. Status: **draft, the user reads it first, nothing may be built yet.**

**Goal**: the server cannot read message text, encryption survives quantum computers and is meant to hold for many years, and the user notices nothing of it: type the password, everything else happens by itself.

**Rule for every step** (user, 2026-12-28): everything is post-quantum, and nothing is used that is likely to break. No protection may depend on RSA, Diffie-Hellman or an elliptic curve. Allowed: ML-KEM-1024, ML-DSA-87, AES-256, SHA-2 and SHA-3 with HMAC and HKDF, Argon2id. Anything else needs the user's decision first. And: **as simple as possible**, one method per job, no second lock, nothing that is only nice to have.

### 4.0 What is protected, and against whom

| Adversary | Protected | Not protected |
|---|---|---|
| Somebody who steals the server database or its backups | Message text, private keys | Everything in 4.9. Weak passwords can be guessed offline, Argon2id only makes it slow and expensive |
| Somebody who records the traffic today and has a quantum computer later | Message text | Everything in 4.9 |
| The server itself, acting against its users | Message text, as long as nobody ignores a "key changed" line in the chat; no silent fall back to plaintext | It can add a member (visible as a system message), hold back messages, guess weak passwords |
| Somebody with an unlocked device | Nothing | Room holds plaintext, the device holds the keys |
| A removed chat member | Messages after the removal | Messages before it |

### 4.1 Decisions

| Question | Decision | By |
|---|---|---|
| What is encrypted | Text first. The message format is made so that pictures, voice messages and files can follow without a new design | user, 2026-12-28 |
| Post-quantum | **Everything**, highest levels: ML-KEM-1024 and ML-DSA-87. No elliptic curve anywhere, also not as a second lock (too heavy). Known price: if somebody finds a flaw in ML-KEM, nothing else protects the chat keys; the version numbers allow a change | user, 2026-12-28 |
| Library | `crypto-kmp` by Vitor Pamplona. Missing methods go to him as pull requests in his structure (section 4.4). No Kotlin bindings, no native library in Xcode. Own copy only if he refuses | user, 2026-12-28 |
| Key backup | Protected by the account password. No recovery code: a weak password is the user's own risk | user, 2026-12-28 |
| New device | The keys install themselves after the login. No approval from another device, no extra step | user, 2026-12-28 |
| Login | The phone makes a login key from the password and sends only that. The server hashes it again and compares | user, 2026-12-28 |
| People who are logged in already | The app asks once for the password after the update | user, 2026-12-28 |
| Where the keys are | The own user entry has the public key and the encrypted private key (null until the first start) | user, 2026-12-28 |
| Notifications on iOS | Show the text, built before sending is on for everybody | user, 2026-12-28 |
| Old messages for new members | Whoever adds somebody decides. Event chats stay fully readable | user, 2026-12-28 |
| Start | After 3.1.3 is released. The library can start earlier, on the user's word | user, 2026-12-28 |
| Keys per account, not per device | Unchanged (2026-11-12), and it is what makes the automatic setup possible | user |
| Existing messages | Stay plaintext on the server. `encryptionVersion`: 0 = plaintext, 2 = this format | plan |
| Local storage | Room holds plaintext as today; search and reply previews do not change | plan |

### 4.2 The keys in plain words

1. **Password** → Argon2id on the phone (slow on purpose) → **master key** → HKDF makes two keys that cannot be calculated from each other:
   - **login key**: sent to the server, which stores only a bcrypt hash of it;
   - **backup key**: never leaves the phone.
2. **Private key** = one random secret of 32 bytes per account. All private keys are derived from it (HKDF, one label each): the ML-KEM-1024 pair and the ML-DSA-87 pair. The server gets it only encrypted with the backup key.
3. **Chat key**: 32 random bytes per chat, the same for all members. Messages are encrypted with it. Each member gets it encrypted with their public key.
4. **New phone**: it loads its encrypted copies of the chat keys (about 1.6 KB each) and opens them with the private key. No second list on the server.

### 4.3 Flows

**Login**
1. The app asks the server for the salt and the Argon2id settings of the account. For an unknown name the server answers with a stable made-up salt, so the call does not tell which names exist. The app refuses settings below its own minimum, so the server cannot make the hash weak.
2. Argon2id, then login key and backup key. The login key is sent.
3. The server answers with the tokens; the own user entry (`SelfUserResponse`) has `publicKey` and `encryptedPrivateKey`.
4. `encryptedPrivateKey` is null: the phone makes the secret, encrypts it and uploads it with the public key. The server stores it **only if it still has none** and answers `409` otherwise; the phone then loads the other one. Two devices can log in at the same moment.
5. It is not null: the phone decrypts it, checks that `publicKey` really belongs to it, and loads its copies of the chat keys.

**Migration of an account** (user, 2026-12-28: the new login comes first, is out alone for a longer time, and only then the rest follows)
- At the first password entry in the new app, on the login screen or on the "enter your password once" screen, the app sends the old password one last time together with the new salt and login key. The server checks the password, stores the new hash and deletes the old one. It stays the **same password**, nobody has to choose a new one.
- The salt call says whether the account is still on the old login, so the app knows when to send the password.
- The phone keeps the backup key in its secure storage from this moment on. Phase 3b makes the keys with it, so nobody is asked a second time. Deleted at a logout by the user and when another user logs in.
- From then on app versions before this release cannot log in to the account. A phone that is logged in with an old version stays logged in.
- **Breaking change, accepted** (user, 2026-12-28): old versions show "wrong password" for a switched account (`toLoginErrorEvent` maps every unknown error to it). Nothing is prepared for it in 3.1.3. The login screen of the new version gets an info button: old app versions and the old login do not work any more, and what to do. Expected in about 2 months, details when the coding starts.
- The server counts the accounts on the old login. The user decides when it is turned off, no fixed date.

**People who are logged in already**: after the update a screen asks once for the password and says why in one sentence. It can be closed and comes back at the next start. A wrong password does not log anybody out.

**People who are logged out** (user, 2026-12-28: an info on the login screen; the refresh token ends after 30 days, `JwtService.refreshTokenValidityMs`, so everybody who does not open the app that long lands there):
- As long as the old login is on: a short info that the login got better, that the normal password still works, and where to reset a forgotten one. Logging in switches the account. No reset needed.
- After the old login is turned off: an account that never switched can only get in by a password reset. The login screen says exactly that and leads to the reset. Before that, the server writes these accounts an email.
- To check: this answer tells that the account exists, as "name already exists" at the sign-up does today. Same limits for the call as for the login.

**Password change**: the phone encrypts the same secret with the new backup key and sends it in the same request as the new login key. Both are stored together or not at all. All messages stay readable.

**Password reset by email**: the server never had the backup key, so the stored private key cannot be opened with the new password. Today a reset also logs out every device (`UserService.resetPassword` → `deviceSessions.endAll`), and a logout deletes all secure entries on the phone (`Preferencemanager.clearSessionCredentials`). So the new rule is:
- Logged out **by the server**: the phone keeps the secret, bound to this user id. At the next login of the same user it encrypts it with the new password and uploads it. Nothing is lost.
- Logged out **by the user**, or another user logs in: the secret is deleted.
- No phone has the secret any more: the app says that old encrypted messages cannot be read, makes new keys, and the other people see "key changed".

### 4.4 The library first

Details: the plan "add the missing methods to crypto-kmp by pull request" (`README.local.md` in the local clone of the fork `lerchenflo/crypto-kmp`, not committed there). Needed and missing today: ML-KEM-1024, ML-DSA-87, ML-KEM-1024 in his HPKE (draft-ietf-hpke-pq, KEM id `0x0042`), Argon2id. Already there: AES-256-GCM, HKDF, HMAC, SHA-2/3, HPKE, random numbers.
His next release is built with Kotlin 2.5, the app is on 2.4.21: the app needs Kotlin 2.5 first. `dev.whyoleg.cryptography` leaves the catalog, no code uses it.

### 4.5 Formats (opaque strings for the server)

Every format starts with a version number, so one method can be replaced later without a new design.
- **Public key** (`publicKey`): ML-KEM-1024 key and ML-DSA-87 key, together about 4.2 KB. The user entries of others carry only its hash; the app loads a key once with `GET /keys/{userId}` and again when the hash changes. Otherwise every user sync gets much bigger.
- **Encrypted private key**: AES-256-GCM with the backup key, bound to the user id.
- **Chat key record**: chat id, key id, `membershipVersion`, creator, a hash of the chat key, and the creator's signature over all of it (ML-DSA-87). Stored once per key. Next to it, one encrypted copy per member: HPKE with ML-KEM-1024, HKDF-SHA384 and AES-256-GCM, bound to chat, key id and recipient.
- **Message** (`encryptionVersion = 2`): key id, a random nonce, ciphertext; the signature is a field of its own. Encrypted with the chat key itself (AES-256-GCM), nothing has to be counted. The encrypted part is bound to chat, sender and key id. Inside it are also a random message id and an edit number, so the server can neither show an old message again nor bring back the text before an edit.
- **Signature of a message**: ML-DSA-87 on every message and every edit, 4.6 KB (user, 2026-12-28: everything post-quantum). The server stores it in its own field and sends it with the message, but never in a push, which has room for 4 KB only. A push text is safe without it: only members of the chat have the chat key, so nobody else can make a text that opens. The app checks the signature when the message arrives by sync or socket and stores only the result, not the signature. Wrong signature: placeholder, never the text. Cost: about 0.5 GB on the server per 100,000 messages, still far less than pictures.

### 4.6 Rules for chat keys

- A chat becomes encrypted when every member has a public key. It stays encrypted for ever (`chats.encrypted`), text is never sent as plaintext into it again.
- A new chat key is made by whoever writes first after `membershipVersion` changed (join, leave, removal, block). No change by time. The server keeps one key per chat and `membershipVersion` period; a second one at the same time gets `409` and the phone uses the first.
- A message with an old `membershipVersion` is answered with `409`: sync the chat, get or make the new key, send again once.
- New member with old messages allowed: the phone of the person who adds them encrypts all earlier chat keys of this chat for them. Not allowed: they get only the new key. This replaces the chat-wide `historyVisibility` for encrypted chats (see `SchneaggchatV3server/docs/group-history-sharing-plan.md`).
- A key is missing when a message arrives: the sync never waits. The message is stored as it is with a placeholder and decrypted as soon as the key is there.
- The key of a contact changes: a line in the chat ("The key of … has changed"), nothing to confirm.

### 4.7 Steps

Every phase is its own release and has its own review. Max 5 files per step.

- [ ] **Phase 0, Argon2id** in the library (section 4.4), then Kotlin 2.5 in the app. Measure it on a real older Android phone, a real iPhone and desktop. Goal: at most about one second on the slowest phone, never below 19 MB of memory and 2 rounds (the lowest OWASP recommendation, to be checked again then). The result sets the settings for new accounts.
- [ ] **Phase 1, new login** (first release; server and app, section 4.3 "Migration of an account"). Server first: salt call, login key next to the old password, count of the accounts on the old login; changes nothing for apps in use. App: login, sign-up, password change, "enter your password once" screen, info on the login screen, backup key in the secure storage. The password reset has to be decided before this (4.10). Then it stays out for a longer time; the user decides by the count when it goes on.
- [ ] **Phase 2, rest of the library**: ML-KEM-1024, its HPKE addition, ML-DSA-87. Can run while Phase 1 is out. Then a throwaway trial of all methods on real devices, the same bytes everywhere.
- [ ] **Phase 3, server for the keys** (server plan, section 6, has to be reworked too): `publicKey` / `encryptedPrivateKey`, chat key records with one copy per member, signature field on messages, limits for all of them. Changes nothing for apps in use.
- [ ] **Phase 3b, keys in the app**: make, store and load the keys without asking for the password (backup key from Phase 1); lock the secret again at a password change; keep it after a logout by the server. No message is encrypted yet. Out for a while so that most people have keys.
- [ ] **Phase 4, reading**: an encrypting implementation of `MessageContentCodec` (`C/chat/data/MessageContentCodec.kt`, used only by `MessageHandler`), placeholder and later decryption, push text on Android, push text in the iOS notification extension (Swift with Apple's CryptoKit; the chat keys lie in a shared keychain, the app group exists already), lock symbol, "key changed" line. Fixes `e2e-4` and `e2e-5`.
- [ ] **Phase 5, writing**: first with a switch in the developer settings, then for everybody. Before "for everybody": the independent check (4.8), and every app version that cannot read encrypted text is shut out (minimum version, `plat-3`), otherwise it shows unreadable characters.
- [ ] **Phase 6, extras**: compare security numbers in the chat details; pictures, voice messages and files.

New database fields need a real migration (`Database.kt`, `CreateDatabase.kt`, `DatabaseMigrationTest`), no reset of the local data.

### 4.8 Tests and checks

- Fixed test data for every format in 4.5, the same bytes on Android, iOS and desktop, and for the Swift part too.
- Everything that must fail: wrong key, changed text, changed sender, message moved to another chat, repeated message, wrong signature, missing signature, swapped public key.
- By hand: login, wrong password, sign-up, password change with two devices, reset by email with and without a logged-in phone, two devices at the same moment, joining and leaving a group, offline sending.
- **Independent check** of 4.2 to 4.6 and of the code by a person who did not write it, before Phase 5 is on for everybody. The library had no such check either (nothing found on 2026-12-28).

### 4.9 What the server still sees

Who writes with whom and when, chat members, read receipts, reactions, polls, pictures and captions (until Phase 6), the length of a text, push tokens. All chat keys of an account can be opened with its password, for ever: that is the price for "a new phone reads everything by itself".

### 4.10 Open points

1. **Password reset** (user, 2026-12-28: decided later, not important now; has to be settled before Phase 1, the new login): suggestion: the email has a code, and the new password is typed in the app. The app has the calculation already, the website form goes. Alternatives: the website stays (the server sees the new password once), or Argon2id in the browser.
2. **Yearly recap**: everything taken from message text has to be counted on the phone or goes (already in the server's `Todo.md`, due January 2027).
3. **Connection to the server**: TLS protects what end-to-end encryption does not (login key, names, times). To be checked in Phase 1: post-quantum key exchange (X25519MLKEM768) on the server, and which Android, iOS and Java versions use it. Message texts do not depend on it.
4. **Admin page and default account** (`chefdev`, `defaultaccount.password`): suggestion: they stay on the old scheme.

---

## 5. Review 2026-11-13: what changed and why

Rows 6 to 10 are about the old stage 3, which section 4 replaced on 2026-12-28.

The first version of this plan (2026-11-12) was reviewed against the code with the question "would a professional do it this way". Decisions the user made (section 2.4, the order of the stages, one release for the wire switch, no support for old versions) were kept.

| # | Change | Why |
|---|---|---|
| 1 | New stage 1a: stored sync cursor | The cursor was `MAX(version)` of the message table. Every other writer had to store a wrong version, and the backfill of stage 2 would have lost messages. |
| 2 | Stage 1b: one merge rule by `version` instead of a table of rules per source; one lock | Simpler to build, and it closes the case where a late answer puts an older state back. |
| 3 | Stage 1b: `MessageContentCodec` interface instead of three private functions in two classes | Stage 3 swaps one binding and does not edit the handler or the repository. A marking codec can prove in a test that every path uses it. |
| 4 | Stage 2 cut into 2a (client only, today's server), 2b (wire switch), 2c (features) | In one go the client would not compile over about 90 files and could not be started before the new server exists. |
| 5 | 2b is built against the test server with migrated data; release with both stores held; old-client check | The first real test must not be the release. |
| 6 | Stage 3: login key instead of the password | The password goes to the server at every login, so the server could open a backup that is wrapped with it. |
| 7 | Stage 3: an encrypted chat never falls back to plaintext; key-change warning before sending is on; lock indicator | Without them the server can get plaintext or swap keys unseen, which the goal of stage 3 excludes. |
| 8 | Stage 3: no signed-prekey rotation; own inbound session copy; outbound sessions are never restored; random nonce, associated data and replay rule spelled out | Less protocol to get wrong; the first plan left these open. |
| 9 | Stage 3: spike P1.0, tests and an independent review as part of the work; sending first behind a developer switch | Hand-written crypto must be proven on all three platforms and read by a second reviewer before all users depend on it. |
| 10 | The claim "no X25519 / Ed25519 in the library" corrected | Version 0.6.0 has them; P-256 stays because of old Android versions. |
