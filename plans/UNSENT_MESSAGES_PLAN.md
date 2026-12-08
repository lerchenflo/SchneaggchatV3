# Send unsent messages in the background

Status: planned 2026-11-29 (user interview), **reviewed again with the user 2026-12-08**, part of 3.1.1. Step 1 built 2026-12-08. Todo: `plans/Todo.md` Next up (GitHub #847, review Q3).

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

## Design

- **Store first, then send** (`C/chat/data/OfflineFirstMessageRepository.kt`): a new message's row and file are written under `storeUnsentLock` before it waits for `sendMessageLock`; with the lock held it is read again and skipped if the queue sent or dropped it meanwhile.
- **`BackgroundSendScheduler`** (interface in domain, platform implementations through Koin).
  - Function `scheduleUnsentSend()`, called when a new message is stored, so the job exists before the app can be closed, and when the app goes to the background while unsent rows exist.
  - Android: unique one-time work (`ExistingWorkPolicy.KEEP`) with `NetworkType.CONNECTED` and a linear backoff that gives about 15 minutes between tries (check the exact WorkManager behaviour while building).
  - iOS: submits a `BGAppRefreshTaskRequest`.
  - Desktop: no-op.
- **Android worker** (`CoroutineWorker`, `KoinComponent`, in `androidMain`):
  - Restores the stored session if the process just started cold (check how `AuthSessionManager` / `SessionCache` load it on a cold start without UI).
  - Runs `sendOfflineMessages` with an `onError` that only logs (D3).
  - Returns `Result.retry()` while unsent rows remain after a transient error, `success()` when the queue is empty.
  - Dependency `androidx.work:work-runtime-ktx` through `gradle/libs.versions.toml`.
- **iOS:**
  - `UIApplication.beginBackgroundTask` when the scene goes to the background while unsent rows exist (`iosApp/iosApp/iOSApp.swift`); a Kotlin bridge function runs `sendOfflineMessages` and ends the task when done or when iOS calls the expiration handler.
  - `BGTaskScheduler.register` for one refresh identifier at app start; its handler calls the same bridge and submits the next request while rows remain.
  - `Info.plist`: `BGTaskSchedulerPermittedIdentifiers` with the identifier, and `UIBackgroundModes` `fetch`.

## Steps (max 5 files each, review after each)

1. **Built 2026-12-08:** store first, then send (all platforms).
2. `BackgroundSendScheduler` interface plus the Desktop no-op; call sites (message stored, app goes to the background); Koin.
3. Android: version catalog entry, worker, scheduler implementation, Koin wiring, session restore on a cold start.
4. iOS: background task on backgrounding, refresh task registration and submit, `Info.plist`, Kotlin bridge.

## Device tests (after building)

- **Android, app open:** airplane mode on, send a text and an image, airplane mode off. Both go out within about 10 s.
- **All, slow connection:** send a text, an image and a voice message right after each other, close the app at once. After the next start all three are in the chat and go out, none twice.
- **Android, app swiped away:** offline, send, swipe the app away, network back. It goes out (Doze may delay it). After a reboot with the queue still full, it still goes out.
- **iOS:** offline, send, home button, network back within 30 s. It goes out. Later, background refresh sends it (not timed).
- **Both:** a message to a chat you were removed from is deleted, no popup from the background; the popup shows when the app is open. No message arrives twice.
- **Desktop:** unchanged; the queue sends within 10 s of the network coming back.

## Open

- How the stored session loads on a cold start without UI (Android worker, iOS refresh): check while building step 3.
- iOS: the background refresh timing is up to iOS and can't be tested reliably; only the 30 s finish is testable.
