# View-once messages (chat-29) - Plan
Status: draft · Date: 2026-12-21

## Goal
Snapchat-like sending: images, text, voice (and files once `chat-35` exists) can be sent "view once".
The receiver opens it once, then it is gone from the app, and the server deletes it 1 h later.
Plus a general new feature: a "heard" status for every voice message.

## Summary: what happens
- **Sending:**
  - Anyone can mark an image, text or voice message "view once": a tick next to "Full quality" for images, and a marker in the input bar for text and voice (look decided in the mockup).
  - The marker goes back to off after each send. Files (chat-35) are view-once by default.
  - Optional quick snap button (setting, off by default): the photo goes out at once as view-once.
- **Before opening:**
  - Receiver: the image shows pixelated or as a Snapchat-like box. Text is blurred in the bubble. Voice is covered.
  - The content is already downloaded but not shown.
  - The push, the chat list preview, gallery auto-save, the shared content tab and chat search never show the content.
- **Opening:**
  - A tap needs a connection; offline gives a snackbar.
  - The server records the open (`openedAt` on the reader entry), and only then does the app show it:
    - image in the normal viewer
    - text unblurred in the bubble
    - voice playable inline, with free replay while the chat is open
  - Copy works only while the message is open.
- **After opening:**
  - Closing the viewer or leaving the chat deletes the local content, and a greyed "Photo · opened" stub stays.
  - A crash or kill counts as viewed.
  - The user's other devices show the stub at once and delete their copy when they sync.
- **Sender:** sees their own content until it is opened (in groups, until every current member opened it; shows "opened by x/y"), then the stub. The sender may edit text until the first open, and may delete it. No push when it is opened.
- **Server:**
  - 1 h after the last needed open, it empties the text, deletes the file and marks the message expired. Every client syncs the stub.
  - Never opened: deleted after the normal 60 days.
  - Replies and reactions stay, and a reply quote shows "View-once photo/message".
- **Voice "heard" (every voice message):**
  - A normal voice message counts as heard when played to the end; offline, this goes through the offline queue.
  - A view-once voice message counts as heard on its first play tap.
  - Shown as the mic icon colour for the sender, "played" in the long-press reader list, and an unplayed dot for the receiver.
- **Old apps (3.1.2 and older):** they show view-once messages as normal messages (accepted).

## Scope / non-goals
- In 3.1.3: all types (image, text, voice) for all users at once. No dev-only phase.
- Files: only the generic flag here. `chat-35` (Send documents) sets `viewOnce = true` by default for files.
- Not in 3.1.3: group mode "first opener only" (follow-up todo), screenshot blocking or detection, a push to the sender when the message is opened, a timer.
- Old apps (3.1.2 and older) show view-once messages as normal messages: the leak is accepted.

## Decisions
| # | Question | Decision | Why | Date |
|---|---|---|---|---|
| 1 | Goal | Snap-like sending for images and files, deleted from the server shortly after viewing | user | 2026-12-21 |
| 2 | Who, which types | Everyone, all types in 3.1.3 (replaces "devs only") | user | 2026-12-21 |
| 3 | Files | Flag only. View-once is the default for files (chat-35) | chat-35 not planned yet | 2026-12-21 |
| 4 | Seen trigger | Per-message "opened" event (replaces "seen = chat read"): image/text = opened, voice = played | user | 2026-12-21 |
| 5 | Data | `openedAt` (nullable) on the existing reader entry. Opening also sets `readAt` if missing | one list, same sync path as read receipts | 2026-12-21 |
| 6 | Message flag | `viewOnce: Boolean` on the normal message, no new type | earlier decision + name | 2026-12-21 |
| 7 | Server deletion | 1 h after the (last) open: text emptied, file deleted, message marked expired with a new version. The stub, reactions and replies stay | grace for slow download | 2026-12-21 |
| 8 | Never opened | Normal 60-day retention, also for view-once text | user | 2026-12-21 |
| 9 | Groups | "Everyone once" only. The 1 h starts when all current members have opened it (members who left stop counting). The sender sees "opened by 3/5" | first-opener later | 2026-12-21 |
| 10 | Sending: text/voice marker | Decided in the mockup (toggle vs long-press) | user | 2026-12-21 |
| 11 | Sending: image marker | "View once" tick next to "Full quality" (`SendContentInput.kt:93`) | earlier decision | 2026-12-09 |
| 12 | Toggle after send | Back to off. Files stay on by default | user | 2026-12-21 |
| 13 | Quick snap button | Setting for everyone, off by default. Camera → photo sent at once as view-once | GitHub #920 | 2026-12-21 |
| 14 | Image cover | Pixelated thumbnail with a "view once" label, or a Snapchat box: decided in the mockup | user | 2026-12-21 |
| 15 | Text | Blurred in the bubble. A tap (after the server OK) unblurs it in place, and it is gone when the chat is left | user | 2026-12-21 |
| 16 | Blur on Android 10/11 | `Modifier.blur` needs API 31. The fallback is decided in the mockup (show the warning there) | minSdk 29 | 2026-12-21 |
| 17 | Timer | None: visible until closed / chat left | user | 2026-12-21 |
| 18 | Voice view-once | Inline in the bubble. Free replay and seek while the chat is open, gone when the chat is left | user | 2026-12-21 |
| 19 | Voice heard (all voice msgs) | Counts when played to the end. Shown as the mic icon colour in the sender's bubble, "played" in the long-press reader list, and an unplayed dot for the receiver | user | 2026-12-21 |
| 20 | Heard offline | Through the offline queue | normal voice plays offline | 2026-12-21 |
| 21 | After view | "Opened" stub bubble ("Photo · opened") | the conversation stays readable | 2026-12-21 |
| 22 | Sender's view | Content while unopened, stub once seen (groups: by all) | earlier decision | 2026-12-21 |
| 23 | Content fetch | Prefetched like now. Shown only after the server confirms "opened" | fast open | 2026-12-21 |
| 24 | Offline | Opening needs a connection. Offline tap → snackbar "View-once needs a connection" | user | 2026-12-21 |
| 25 | Several devices | Opened anywhere = opened everywhere (synced via `openedAt`) | user | 2026-12-21 |
| 26 | Client cleanup | The client deletes local content (text, image, voice file) as soon as it sees `openedAt`/expired in a sync, so an offline device that synced earlier does not keep it | user | 2026-12-21 |
| 27 | Opened then killed | Counts as viewed: on restart the stub shows and the local content is deleted | user | 2026-12-21 |
| 28 | Allowed actions | Reply (the quote shows "View-once photo/message"), reactions, sender delete, sender edit of text until the first open | user | 2026-12-21 |
| 29 | Copy / search | Copy only while opened. Chat search skips view-once messages | user | 2026-12-21 |
| 30 | Never show content in | Push (title only, no content), chat list preview, gallery auto-save, shared content tab | user | 2026-12-21 |
| 31 | Image viewer | Keep all normal tools (zoom, download). Remove only if users complain | user | 2026-12-21 |
| 32 | Screenshots | No protection | user | 2026-12-21 |
| 33 | Open push to sender | None, stub status only | user | 2026-12-21 |
| 34 | Old rule "leaving without tap deletes" | Dropped: unopened stays covered until opened/expired | user | 2026-12-21 |
| 35 | Old apps | Accept the leak | users must update | 2026-12-21 |
| 36 | Migration | Real Room migration (a new migration rule is waiting uncommitted on another device). Not destructive | user | 2026-12-21 |
| 37 | Tour | Step with its own tag on the view-once toggle, shown the first time the toggle appears | user | 2026-12-21 |
| 38 | Release order | Server first. The server deploys before the 3.1.3 release | user | 2026-12-21 |
| 40 | View-once voice "opened" | First play tap: open call → play after OK, counts as opened + heard at once. Normal voice counts at end | play needs server OK | 2026-12-21 |
| 39 | Mockups | The first UI step decides #10, #14, #16 | user | 2026-12-21 |

## Reuse
- `Message.mediaExpired` (`chat/domain/Message.kt:66`) plus server `MediaRetentionService` (60 days): reused for the view-once wipe (the expired flag, the version bump, "never download again").
- `MessageReader` / server `Reader {userId, readAt}`: gets `openedAt`. The long-press `ReaderRow.kt` shows it.
- Offline queue (`offlinequeue/domain/QueuedAction.kt`): new `MessageChange` for "voice heard".
- `ImageViewerDialog` unchanged (zoom + download stay).
- `copyToClipboard` in `ChatMessageItem.kt:86`: gated on "opened".
- `ReceivedImageGallerySaver.kt`, `SharedContentViewModel`, `OfflineFirstChatListRepository` preview, `MessageSearchResult`, `NotificationContentResolver.kt:49`: each gets a view-once check.
- New reusable pieces: `Message.isViewOnceCovered(ownId)` / `isViewOnceConsumed()` in `chat/domain/Message.kt` (one rule, used by the bubble, preview, copy, search, gallery and shared content). A generic `PixelatedImage` or cover composable in `sharedUi/` (per mockup).

## Design
- **API (client → server)**
  - send: `viewOnce: Boolean`
  - new "open" call per message (server designs the endpoint, client sends messageId). Online only, and the client shows the content only on success.
  - "heard" for voice: the same call, queued offline. The server tells view-once and normal voice apart by `viewOnce`.
- **API (server → client)**
  - message: `viewOnce`
  - reader: `openedAt` (epoch ms, null if not opened)
  - expired flag (reuse `mediaExpired`, or a separate `contentExpired` if the server prefers) with an empty `content`
- **Server timing:** 1 h after the last needed open (direct: the receiver; group: all current members), wipe content + file and bump the version. If never opened: 60 days.
- **Client flow (receiver)**
  1. Covered bubble.
  2. Tap.
  3. Offline: snackbar. Online: open call.
  4. OK: show (image viewer / unblur text / voice playable).
  5. Close or leave the chat: delete the local content and show the stub.
  6. A sync with `openedAt` from another device: delete the local content and show the stub.
- **Sender:** own content until the open count is complete, then the stub. Groups show "opened by x/y".
- **Push:** the server sends no content for `viewOnce` (the client resolver also falls back to "View-once photo/message"). The iOS extension tables need the new texts.

## Compatibility + migration
- Old apps: see view-once as normal messages (accepted). They ignore `viewOnce` and `openedAt` (`ignoreUnknownKeys`). After the 1 h wipe they see the empty or expired message like the 60-day case.
- Room: a real migration, not destructive. It adds `viewOnce` (messages) and `openedAt` (readers), and follows the migration pattern from the other device's uncommitted change.
- Server: stored messages without the fields read as `viewOnce=false`, `openedAt=null`.

## Security + privacy
- Server: only chat members may open. A user can't "open" their own message. Members who join later don't see older messages (`createdVersion` rule). Edit is refused after the first open. The opener id comes from the token only.
- The wipe really deletes the file from storage and empties `content`. Nothing stays in logs (`Message.toString` already hides the text).
- The client never draws the real text before a successful open (on every platform, including the blur fallback).

## Steps
0. Server handover: section in `~/Desktop/SchneaggchatV3server/Todo.md` (behaviour, fields, edge cases, release order). Wait for the server's contract.
1. Mockups (`screen-mockups` skill): image cover, text/voice marker in the input, the blur fallback for Android 10/11 (with the warning). The user decides; the decisions go into the table.
2. Domain + Room: `Message.kt`, `MessageReader.kt`, `MessageEntity.kt`, `MessageReaderEntity.kt`, `MessageEntityMapper.kt`. Check: the mappers are complete.
3. DTO + migration: `MessageNetworkDtos.kt`, `MessageResponseMapper.kt`, `Database.kt` (version + migration), the reader mapper.
4. Data: send with `viewOnce`, the open call (remote + repository), the heard queue action, the local content wipe on opened/expired (`OfflineFirstMessageRepository.kt`, `KtorMessageRemoteDataSource.kt`, `QueuedAction.kt` + handler).
5. Send UI: the image tick, the text/voice marker per the mockup, reset after send (`SendContentInput.kt`, chat VM/state).
6. Receive UI: covered bubble (image/text/voice), tap flow, offline snackbar, stub, "opened by x/y", leave-chat cleanup (`MessageContent.kt`, chat VM, new cover composable).
7. Voice heard (all voice messages): played-to-end event, mic colour, unplayed dot, "played" in `ReaderRow.kt`.
8. Hide content: push resolver + iOS `NotificationStrings.swift`, chat list preview, gallery saver, shared content, copy gate, search skip, reply quote.
9. Quick snap: setting + camera button.
10. Tour step (own tag), strings en/de/it, README changelog, `chat-29` → done, follow-up todos (first opener, chat-35 default).

Each step: max 5 files, compile check when not on a laptop, user review.

## Done criteria + verification
- Device test, 2 accounts + a second own device:
  - image, text and voice view-once in direct chat and in a group
  - an offline tap
  - the other device shows the stub
  - after 1 h the server file is gone
  - an old app version shows the message normally
  - voice "heard" for normal voice messages, offline included
- Push, chat list, gallery, shared content and search never show the content.

## Open points
- Server contract (endpoint, the exact name of the expired flag, group open counting): after the handover.
- The migration pattern from the other device's uncommitted changes: pull it first.
- Mockup decisions #10, #14, #16.
- Do old apps choke on the wiped, empty view-once message? Check what 3.1.2 shows for empty content + `mediaExpired`.
