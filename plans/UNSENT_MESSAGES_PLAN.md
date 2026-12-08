# Send unsent messages in the background

Status: planned 2026-11-29 (user interview), reviewed again with the user 2026-12-08, part of 3.1.1. **Built 2026-12-08, all steps.** Open: the iOS background start on a real iPhone. Todo: `plans/Todo.md` Next up (GitHub #847, review Q3).

Paths: `C/` = `composeApp/src/commonMain/kotlin/org/lerchenflo/schneaggchatv3mp/`.

## Goal

A message sent while offline or on a slow connection goes out even if the user closes the app before it is sent, without opening the app again (user, 2026-12-08: today it only goes out on the next start).

## Today (checked 2026-11-29)

- **Sending the queue:** `sendOfflineMessages` (`C/chat/data/OfflineFirstMessageRepository.kt:661`, lock `sendOfflineLock` :653) sends every unsent row, oldest first.
  - A transient error stops the run, and everything is retried later.
  - A message rejected for good is deleted, and `onError` shows the error popup.
  - Any other error skips that chat for the rest of the run.
- **Triggers, all in-process only:**
  - The 5 s loop in `C/app/GlobalViewModel.kt:180-220`: while online it sends the queue, while offline it checks the server.
  - App resume (:162).
  - Opening a notification (:284).
  - The chat selector (`C/chat/presentation/chatselector/ChatSelectorViewModel.kt:211`).
- **Messages lost or not stored (fixed by step 1):** a new message waited for the send lock before it was stored, so a second message behind a slow send was only in memory; an image or voice file was written only after the send had failed. Closing the app in that time lost the message, or the queue dropped it because its file was missing.
- **Missing:** no WorkManager, no BGTask. When Android or iOS freezes or kills the app, a queued message waits until the next app start.
- **Double sending is safe:**
  - Every queued row has its `clientMessageId`, and the server drops duplicates.
  - Within one process, `sendOfflineLock` serialises all runs.
  - An Android worker runs in the app's process and gets the same Koin singletons, so it shares the lock.

## Decided (user, 2026-11-29, changed 2026-12-08)

| # | Decision |
|---|---|
| D1 | **Android: WorkManager, normal (not expedited) work.** No notification; in Doze it may start minutes later. It also runs after the app was swiped away. **Only while a message is waiting** (user, 2026-12-08): at once when there is internet, then again every 15 minutes until all is sent; no job when nothing is unsent. |
| D2 | **iOS: about 30 s to finish when the app goes to the background, plus a background refresh task** that iOS runs when it decides. No background URLSession. |
| D3 | **A message rejected for good: as today.** It is deleted from the chat, and the error popup shows only when the app is open, never from the background. No local notification, no "failed" state. |
| D4 | **Retry forever, as today.** A message stays queued until it is sent or rejected for good. |
| D5 | **Desktop: no change** (user, 2026-12-08). Closing the window only hides it while there is a tray icon (`jvmMain/…/main.kt:131`), so the 5 s loop keeps sending. After a real quit the messages are stored and go out on the next start; quitting does not wait for them. |
| D6 | **No network observer** (user, 2026-12-08, replaces the decision of 2026-11-29). With the app open the 5 s loop sends; on Android in the background WorkManager reacts to the network. Media go out on any network, mobile data included. |
| D7 | No server change, no new strings, no tour step (nothing visible changes). |
| D8 | **No no-op code in shared code** (user, 2026-12-08): shared code only sends and says whether messages are waiting; what starts it lives in the platform code that needs it. |

## Design

- **Store first, then send** (`C/chat/data/OfflineFirstMessageRepository.kt`): a new message's row and file are written under `storeUnsentLock` before it waits for `sendMessageLock`; with the lock held it is read again and skipped if the queue sent or dropped it meanwhile.
- **`BackgroundMessageSender`** (`C/chat/data/`, shared by Android and iOS): `sendWaitingMessages()` restores the stored session if the process is new, checks the server and runs `sendOfflineMessages` with an `onError` that only logs (D3); `hasWaitingMessages` is a flow from the database.
- **Android** (`androidMain/…/chat/data/SendWaitingMessagesWorker.kt`): `startBackgroundSending`, called in `MainApp.onCreate`, follows `hasWaitingMessages` and keeps one unique periodic WorkManager job (15 minutes, `NetworkType.CONNECTED`, policy KEEP) exactly as long as messages are waiting. The job runs at once when there is internet; the worker only calls the shared sender.
- **iOS** (`iosMain/…/chat/data/IosBackgroundSending.kt`, started in the AppDelegate of `iosApp/iosApp/iOSApp.swift`), uses the same `BackgroundMessageSender`.
  - Leaving the app while messages are waiting: `UIApplication.beginBackgroundTask` gives about 30 s. The app's own 5 s loop keeps sending in that time, so the code only waits until nothing is waiting any more or iOS calls the expiration handler.
  - Still waiting: `BGAppRefreshTaskRequest`; iOS decides when it runs. Registered with `BGTaskScheduler.register` at app start, its handler sends and submits the next request while messages remain.
  - `Info.plist`: `BGTaskSchedulerPermittedIdentifiers` with the identifier; `UIBackgroundModes` already has `fetch`.
  - Limit of iOS: after the user swipes the app away, nothing runs in the background until the next start.

## Steps (max 5 files each, review after each)

1. **Built 2026-12-08:** store first, then send (all platforms).
2. **Built 2026-12-08:** `BackgroundMessageSender` and the waiting flow.
3. **Built 2026-12-08:** Android job (WorkManager 2.12.0).
4. **Built 2026-12-08:** iOS background task when leaving the app, refresh task, `Info.plist`.

## Tested in the emulator (2026-12-08, throwaway local server)

- Online: the message arrives once, the job removes itself.
- Network off and server down, message sent, app killed in the background, both back: arrives after 3 s with the app closed, once.
- Server hangs (paused), two messages sent, process killed with `kill -9`, server goes on: both arrive after 23 s, each once.
- Network on, server down, picture sent, app killed: the next try is planned 15 minutes later.
- iOS simulator, connection cut, message sent, app left, connection back after 15 s: arrives 3 s later in the background, once; the app ends its background task and cancels the refresh task.
- iOS simulator, connection away for 50 s: iOS ends the extra time after about 26 s, the app is not killed, the message goes out once when the app is opened again. The refresh task itself only runs on a real iPhone.
- Local server from the emulator: the app can't reach `10.0.2.2` (connect timeout, the shell can); `adb reverse tcp:<port> tcp:<port>` and `http://localhost:<port>` work.

## Device tests (after building)

- **Android, app open:** airplane mode on, send a text and an image, airplane mode off. Both go out within about 10 s.
- **All, slow connection:** send a text, an image and a voice message right after each other, close the app at once. After the next start all three are in the chat and go out, none twice.
- **Android, app swiped away:** offline, send, swipe the app away, network back. It goes out (Doze may delay it). After a reboot with the queue still full, it still goes out.
- **iOS:** offline, send, home button, network back within 30 s. It goes out. Later, background refresh sends it (not timed).
- **Both:** a message to a chat you were removed from is deleted, no popup from the background; the popup shows when the app is open. No message arrives twice.
- **Desktop:** unchanged; the queue sends within 10 s of the network coming back.

## Open

- iOS: the background refresh timing is up to iOS and can't be tested reliably; only the 30 s finish is testable.
