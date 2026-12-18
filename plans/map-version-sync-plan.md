# Map version sync, app part - Plan
Status: done (app 2026-12-18; waits for the server part and the user's device check) · Date: 2026-12-18 · To-do: `map-2` · Server plan: `docs/map-version-sync-plan.md` in the server repo (approved 2026-12-16, its decisions are settled here too)

## Goal
The app downloads only the spots that changed, instead of uploading its whole id + updatedAt list with
every page. Ships with 3.1.2.

## Scope / non-goals
- Only the saved spots (`map_entries`); live friend positions stay as they are.
- All spots stay on the phone, also offline. No loading by area, no radar import.
- gzip: nothing to build. The server compresses JSON answers; OkHttp (Android, desktop) and Darwin (iOS)
  ask for gzip and unpack it themselves as long as nothing sets `Accept-Encoding` (nothing does).
- Edit of a spot someone deleted meanwhile: stays as today (server's popup text; the spot goes with the
  next sync or live change).

## Decisions
| # | Question | Decision | Why | Date |
|---|---|---|---|---|
| 1 | When it lands | Built now, lands on main now | user; beta builds' map sync fails quietly against the production server until the server part is live (spots and live changes stay, changes made while offline are missed) | 2026-12-18 |
| 2 | Where the cursor lives | `SyncCursorEntity` + its queries move from the chat feature to shared `datasource/database` (`SyncCursorDao`), used by messages and map | user; features may not import each other's data code, and the next sync stream reuses it | 2026-12-18 |
| 3 | Edit of a deleted spot (404) | As today | user | 2026-12-18 |
| 4 | Device check | By hand, by the user, once the server part is on the test server | user | 2026-12-18 |
| 5 | Old `POST /map/sync`, full-reload mark, save rules | As in the server plan (removed, none, 404 / 200 no-op) | user, 2026-12-16 | 2026-12-16 |

## Reuse
- `sync_cursors` table (`C/chat/data/local/entity/SyncCursorEntity.kt`, queries `C/datasource/database/Daos.kt:344-348`):
  same table, new row `map`; no schema change, so no database version bump (a bump wipes everything).
- Transaction pattern of `RoomMessageDataSource.applySyncPage` (`C/chat/data/local/RoomMessageDataSource.kt:70`):
  rows and cursor written in one `immediateTransaction`.
- Logout: `clearAll` (`C/datasource/database/Daos.kt:683`) already clears `sync_cursors` and `map_entries` together.
- Removed when unused: `getMapEntryIdsWithChangeDates` (`Daos.kt:740`), `getMapEntryChangeIds`; `IdTimeStamp` /
  `IdChangeDate` stay (users, chats, feedback, events use them).

## Design
**Sync** (`OfflineFirstMapRepository.syncMapEntries`):
1. `since` = stored cursor `map`, 0 when missing (first start after the update).
2. `GET /map/sync?since=&page_size=400` -> `updatedEntries`, `deletedEntries`, `newVersion`, `moreEntries`.
3. One transaction per page: if `since == 0` or `newVersion < since` (server started over): empty the spot
   table first; then delete `deletedEntries`, upsert `updatedEntries` (newer-or-equal `updatedAt` only), store
   `newVersion` as the cursor.
4. Repeat with `newVersion` while `moreEntries`. A page that doesn't move the cursor forward ends the run
   (no endless loop on a server bug).
5. Error: as today, logged and returned to the sync job (shows as failed with its reason).

**Writers outside the sync** (live `mapchange` frame, answer of an own save) never touch the cursor. All three
writers upsert through one `upsertIfNewer`: a row whose `updatedAt` is older than the stored one is skipped,
so a sync page that is older than a live change can't overwrite it. Deletes always apply.

## Compatibility + migration
- After the update the cursor row is missing, so the first sync starts at 0, empties the table and loads all
  spots once (about 450 B JSON per spot, gzip makes it smaller). Deleted spots left on the phone are gone that way.
- Against a server without the new route (production until the server part is live, decision 1): the map sync
  fails with 405 every time, quietly. Server 3.1.2 must go live before or with app 3.1.2.
- Apps up to 3.1.1 can't sync the map once the server part is live (server decision).

## Security + privacy
No new data; the app no longer uploads its spot list. `since` is the app's own stored number.

## Steps
1. [x] Shared cursor - new `C/datasource/database/SyncCursorEntity.kt` (moved, with the names `messages` and `map`),
   `C/datasource/database/Daos.kt` (`SyncCursorDao` with get/upsert, out of `MessageDao`), `C/datasource/database/Database.kt`,
   `C/chat/data/local/RoomMessageDataSource.kt`, old `C/chat/data/local/entity/SyncCursorEntity.kt` deleted - compile -
   risk: message sync cursor, no behaviour change
2. [x] Remote - `MapSyncResponse` (+ `newVersion`), `MapRemoteDataSource.kt`, `KtorMapRemoteDataSource.kt` (GET with `since`, `page_size`) - compile - risk low
3. [x] Local - `MapLocalDataSource.kt`, `RoomMapDataSource.kt` (`getSyncCursor`, `applySyncPage`, `upsertIfNewer`),
   `Daos.kt` (`MapEntryDao`: `updatedAt` by ids, delete all, old id query out) - compile - risk: page transaction
4. [x] Sync + writers - `OfflineFirstMapRepository.kt`, `SocketConnectionMessage.kt` (`mapchange` through `upsertIfNewer`),
   README changelog - compile all targets + JVM tests - risk: beta map sync fails until the server is live
5. [x] Tell the server session the app part is in; delete `map-2`

Each step: review, commit on OK. Rollback: revert the step's commit.

## Done criteria + verification
- Compile desktop, Android, iOS and the tests once at the end; `grep` finds no `mapSync(entries` / `getMapEntryChangeIds`.
- gzip: `curl --compressed -sI` against the test server's `/map/sync` shows `Content-Encoding: gzip` (once the server part is there).
- By hand (user), with the server part on the test server: update with spots on the phone; add, edit and delete a
  spot on a second device, also while the phone was offline; the phone matches after the next sync.

## Open points
None.
