# Send unsent messages when the network changes, also in the background

Status: planned 2026-11-29 (user interview). Nothing built. Todo: `plans/Todo.md` Next up, "Send unsent messages when the network changes" (GitHub #847, review Q3).

Paths: `C/` = `composeApp/src/commonMain/kotlin/org/lerchenflo/schneaggchatv3mp/`.

## Goal

When the network comes back or changes (Wi-Fi ↔ mobile), every message that is still unsent goes out without the user opening the app again. Desktop already does this while the app runs; Android and iOS also do it while the app is in the background, and Android also after the app was killed.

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
- **Missing:** no network observer, no WorkManager, no BGTask. When Android or iOS freezes or kills the app, a queued message waits until the next app start.
- **Double sending is safe:**
  - Every queued row has its `clientMessageId`, and the server drops duplicates.
  - Within one process, `sendOfflineLock` serialises all runs.
  - An Android worker runs in the app's process and gets the same Koin singletons, so it shares the lock.

## Decided (user, 2026-11-29)

| # | Decision |
|---|---|
| D1 | **Android: WorkManager, normal (not expedited) work.** No notification; in Doze it may start minutes later. It also runs after the app was killed. |
| D2 | **iOS: about 30 s to finish when the app goes to the background, plus a background refresh task** that iOS runs when it decides. No background URLSession. |
| D3 | **A message rejected for good: as today.** It is deleted from the chat, and the error popup shows only when the app is open, never from the background. No local notification, no "failed" state. |
| D4 | **Retry forever, as today.** A message stays queued until it is sent or rejected for good. |
| D5 | **Desktop: no change.** The 5 s loop runs as long as the app is open, and Java has no portable network-change event. (Default, not objected to.) |
| D6 | **Instant send on network change while the app runs** (Android, iOS), instead of waiting up to 10 s for the loop. Media go out on any network, mobile data included. (Defaults, not objected to.) |
| D7 | No server change, no new strings, no tour step (nothing visible changes). |

## Design

- **`NetworkObserver`** (interface in `C/app/domain/` or `C/datasource/network/`, decided by the code-reuse-scout).
  - A flow that emits "network available / changed".
  - Android: `ConnectivityManager.registerDefaultNetworkCallback` (`onAvailable`, `onCapabilitiesChanged` for validated internet).
  - iOS: `nw_path_monitor` (Network framework, `platform.Network`).
  - Desktop: none (no-op flow).
  - `GlobalViewModel` collects it: on a change it checks the server right away (`appInfoRepository.testServer`), then runs `sendOfflineMessages` once it is online. The 5 s loop stays as the fallback.
- **`BackgroundSendScheduler`** (interface in domain, platform implementations through Koin).
  - Function `scheduleUnsentSend()`, called when a message stays unsent (offline or transient error in the send path) and when the app goes to the background while unsent rows exist.
  - Android: unique one-time work (`ExistingWorkPolicy.KEEP`) with `NetworkType.CONNECTED` and exponential backoff.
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

0. Run the code-reuse-scout with: `NetworkObserver`, `BackgroundSendScheduler`, the Android worker, the iOS bridge function.
1. `NetworkObserver` interface plus the Android, iOS and Desktop implementations; `GlobalViewModel` triggers the server check and the send; Koin.
2. `BackgroundSendScheduler` interface plus the Desktop no-op; call sites (send path when a message stays unsent, app background); Koin.
3. Android: version catalog entry, worker, scheduler implementation, Koin wiring, session restore on a cold start.
4. iOS: background task on backgrounding, refresh task registration and submit, `Info.plist`, Kotlin bridge.

## Device tests (after building)

- **Android, app open:** airplane mode on, send a text and an image, airplane mode off. Both go out within about 2 s.
- **Android, app swiped away:** offline, send, swipe the app away, network back. It goes out (Doze may delay it). After a reboot with the queue still full, it still goes out.
- **iOS:** offline, send, home button, network back within 30 s. It goes out. Later, background refresh sends it (not timed).
- **Both:** a message to a chat you were removed from is deleted, no popup from the background; the popup shows when the app is open. No message arrives twice.
- **Desktop:** unchanged; the queue sends within 10 s of the network coming back.

## Open

- How the stored session loads on a cold start without UI (Android worker, iOS refresh): check while building step 3.
- iOS: the background refresh timing is up to iOS and can't be tested reliably; only the 30 s finish is testable.
