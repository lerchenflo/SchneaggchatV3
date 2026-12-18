# Remove migration code for old app versions - Plan
Status: done (app 2026-12-18; server part built by the server session, not deployed yet) · Date: 2026-12-18 · To-do: `arch-24`

## Goal
Less code to keep alive: remove app code that only exists for installs older than 3.1.1, and let
the server drop what only apps 3.1.0 or older need. Ships with 3.1.2.

## Scope / non-goals
- In: one-time data fixes in the app that every 3.1.1 install already ran; app fallbacks for
  servers older than 3.1.2 (logic only); handover to the server session for its old-app support.
- Not in: server one-time DB migrations; anything added for the step 3.1.1 -> 3.1.2 (stays until a
  later release); a minimum app version / forced update (user: no); the iOS language seed at start
  (`iosMain/.../di/initKoin.kt:43`, from 3.0.16; `C/app/App.kt:191` writes the same on every UI start, so it is redundant, but it was not on the approved list); version-only tour tag
  `ABOUT_ME` (`C/app/onboarding/onboardingtour.kt:142`: removing the entry would start its steps
  again for everyone); defensive `lastShown == 0L` in `C/chat/presentation/chatselector/ChatSelectorViewModel.kt:430`
  (also covers a sync that has not landed yet).

## Decisions
| # | Question | Decision | Why | Date |
|---|---|---|---|---|
| 1 | Which kinds | App one-time data fixes, app old-server fallbacks, server old-app support; not server one-time DB fixes | user | 2026-12-18 |
| 2 | Cut | Only what 3.1.1 already ran | code for 3.1.1 -> 3.1.2 has not run anywhere yet | 2026-12-18 |
| 3 | Release | With 3.1.2 | user | 2026-12-18 |
| 4 | One-time fixes | All four go: old push key, old notifications, stuck edit repair (keeps a 3-line guard), old server address | user; see risk below | 2026-12-18 |
| 5 | Old-server fallbacks | Logic only: two push fallbacks go, field defaults stay with a new comment | a missing field without a default fails the whole answer | 2026-12-18 |
| 6 | Server cut | The server drops support for apps 3.1.0 or older only; 3.1.1 apps keep working fully | no forced update, 3.1.1 stays in use after the 3.1.2 server goes live | 2026-12-18 |
| 7 | Minimum app version | No to-do | user | 2026-12-18 |

## Reuse
Nothing new is built. Removal only; no duplicates found near the change.

## Design
What goes, per item (all shipped in 3.1.1 or earlier, checked with `git log -S` against tag `v3.1.1`):

| Item | Added in | Code | What an install that jumps from before that version straight to 3.1.2 loses |
|---|---|---|---|
| Old notifications cleared | 3.1.0 | `clearPreChatNotificationsOnce` (`C/app/GlobalViewModel.kt:507`, call `:158`, stray KDoc `:498`); `isPreChatNotificationsCleared` / `setPreChatNotificationsCleared` in `SettingsRepository`, `DataStoreSettingsRepository`, `Preferencemanager` (key `pre_chat_notifications_cleared`), `FakeSettingsRepository`; user-id fallback of `resolveNotifiedChatId` (`C/app/GlobalViewModel.kt:521`, current notifications always carry the chat id); comment `C/app/AppLifecycleManager.kt:86` | Old notifications stay until swiped away; tapping one opens nothing |
| Old push key | 3.0.17 | `legacyEncryptionKey` in `C/datasource/preferences/Preferencemanager.kt:61,73,110`; iOS `SharedNotificationDefaults.purgeLegacyEncryptionKey` + call in `initKoin.kt:45` | The unused old key stays on the phone |
| Stuck edit repair | 3.0.18 | `retryStuckEdit` (`C/chat/data/OfflineFirstMessageRepository.kt:324`, call `:752`) | Nothing: a 3-line guard stays (a queued row with a server id is marked sent), so no duplicate message is sent |
| Old server address | 3.0.19 | `C/datasource/preferences/OldServerUrlMigration.kt` (deleted), `C/di/createDataStore.kt:11` | **The app can never reach the server again** (old host has no DNS): 3.0.18 and older stored the URL on every logout and on a server switch. Fix for such a user: reinstall. User decision, accepted |
| Push fallback: own id as requester | 3.0.18 | `C/utilities/notifications/NotificationContentResolver.kt:137` | Nothing with a 3.1.2 server |
| Push fallback: birthday without user id | 3.0.20_beta | `C/utilities/notifications/NotificationContentResolver.kt:276` | Nothing with a 3.1.2 server |

Field defaults that stay (comment changes from "older server" to "missing field"):
`canWakeThisFriend` (`C/datasource/network/dto/UserNetworkDtos.kt:79`), `mediaExpired`
(`C/datasource/network/dto/MessageNetworkDtos.kt:33`), `canEdit` x2
(`C/feedback/data/remote/dto/FeedbackNetworkDtos.kt:55,88`).

The old preference keys (`pre_chat_notifications_cleared`, the old drafts key) stay as unused
entries in the preferences file; DataStore ignores unknown keys.

## Compatibility + migration
- 3.1.1 installs: nothing changes for them.
- Installs older than 3.1.1 that jump to 3.1.2: lose what the table says; worst case (3.0.18 or
  older with a stored URL) needs a reinstall. Accepted by the user.
- No database version change, no API change in the app.
- Server: the server session removes only what apps 3.1.0 or older need, after it lists it.

## Security + privacy
No new data flows. The old push key stays on jumping installs only; it is no longer used for anything.

## Steps
1. [x] Old notifications - `GlobalViewModel.kt`, `SettingsRepository.kt`, `DataStoreSettingsRepository.kt`, `Preferencemanager.kt`, `FakeSettingsRepository.kt` - compile - risk low
2. [x] Old push key + comment - `Preferencemanager.kt`, `iosMain/.../initKoin.kt`, `iosMain/.../SharedNotificationDefaults.kt`, `AppLifecycleManager.kt` - compile incl. iOS - risk low
3. [x] Old server address + stuck edit - `OldServerUrlMigration.kt` (deleted), `createDataStore.kt`, `OfflineFirstMessageRepository.kt` - compile - risk: unsent queue path, test send offline
4. [x] Old-server fallbacks - `NotificationContentResolver.kt`, `UserNetworkDtos.kt`, `MessageNetworkDtos.kt`, `FeedbackNetworkDtos.kt` - compile - risk low
5. [x] Server handover (SendMessage to the server session, else server `Todo.md`): drop support for apps 3.1.0 or older only, list first; then delete `arch-24`

Each step: review, commit on OK. Rollback: revert the step's commit.

## Server contract (server session, 2026-12-18)
- Nothing changes for apps 3.1.1 and 3.1.2 in normal use; the app needs no change.
- Removed: `games` in `GET /recap` (only apps 3.0.17 and older read it); the old push token storage per user.
  A token now lives only on the login of its phone: phones not opened since 2026-11-21 at the latest get pushes again
  once opened; `POST /users/setnotificationtoken` answers 404 for an access token without a device (admin page only).
- Kept for 3.1.1: `/auth/logout` with `notificationToken` / `isAndroid`, feedback `isNotNeeded` and `premium`
  on edit, `messageack`, `messagechange` with `newMessage = false` for the own new message.
- `requesterId` in the friend request push is always the other user, `birthdayUserId` is always set.
- Release order: the 3.1.2 server goes live before or together with the app (step 4 relies on it).

## Done criteria + verification
- Compile desktop, Android, iOS (`compileKotlinIosSimulatorArm64`) and the JVM tests once at the end.
- `grep` finds no reference to the removed functions and keys.
- On a device: send a message offline and back online (step 3 touches the unsent path).

## Open points
None.
