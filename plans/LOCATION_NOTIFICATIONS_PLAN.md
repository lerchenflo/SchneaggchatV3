# Location-based Notifications Plan (client)

Written 2026-12-03. Client `SchneaggchatV3`; server side and the agreed contract: `SchneaggchatV3server/docs/LOCATION_NOTIFICATIONS_SERVER_PLAN.md` (sections 1-4). Todo: `plans/Todo.md`, "Location-based notifications". Ships in the forced-update release bundle (tags, chat-based, location notifications, extended onboarding): no old fields kept, no migration path.

Paths: `C/` = `composeApp/src/commonMain/kotlin/org/lerchenflo/schneaggchatv3mp/`.

**Status:** built 2026-12-06 (client steps 1-7, commits "Location notifications 1" to "7c"; server on beta, contract confirmed). Open: translations (Todo "Translations at the end") and the device test (Todo `## Device tests`).

---

## 1. What the user gets

- **Notification areas**: up to 10 shapes the user draws on the map (no presets, any size). Each has an optional name (≤ 40 chars), an on/off switch and ticks for the features it counts for: **Radar** (police / radar sightings) and **Events** (new public events). Both are ticked on a new area.
- Per feature:
  - no area ticked for it: works as today, from everywhere (radar: every sighting; events: hobby matches at any distance);
  - ticked areas, all off: nothing for that feature (a pause);
  - the global switches stay: `mapSightingPush` (radar) and the new `publicEventPush` (events).
- **Status line per feature** under the area list: "Radar: from everywhere" / "Radar: Austria" / "Radar: all areas off"; same for events.
- **One push for a new public event** (replaces the hobby push `tag_event`): "matches your hobby X" when a hobby matches, else "New event near you"; with a named area: "... in {areaName}". Tap opens the event.
- **Radar push** gets "in {areaName}" when a named area matched.
- **Setting `publicEventPush`** in the notification settings, three choices: Off / Only my hobbies / All nearby (default All). Replaces the tag event switch.
- The live position is never used. Areas are never visible to others.

## 2. Contract (agreed with the server, 2026-12-03)

- `POST /users/settings` and the own user's `settings`:
  - `notificationAreas: [{id, name?, polygon: [{lat, long}], enabled, features: ["RADAR", "EVENTS"]}]`: `null` = keep, list = replace all, `[]` = remove all.
  - `id`: client UUID, ≤ 36 chars, unique, kept across edits. `polygon`: 3..100 points, closed implicitly, non-zero area (shoelace `abs(sum)/2 > 1e-10` deg²). ≤ 10 areas, switched-off ones count. Unknown feature → 400.
  - `publicEventPush: "OFF" | "HOBBIES" | "ALL"`; `tagEventPush` is gone.
- Push `_class: "public_event"`: `eventId`, `eventTitle`, `creatorId`, `creatorName`, `startDate` (epoch ms), `tagId?`, `tagNameEn?`, `tagNameDe?`, `tagNameIt?`, `tagNameDeAt?`, `areaName?`. APNs fallback "New event near you" / "New event in {areaName}".
- Socket `publicevent`: `event` (EventResponse), `tagId?`, `areaName?`. Replaces `tagevent`.
- Radar sighting push: unchanged plus `areaName?`.
- Point in polygon: server plan section 2 (planar, edge = inside, even-odd). The client has no use for it now; if a later screen previews "would this reach me", use exactly that algorithm.

## 3. Design

### 3.1 Domain (`C/settings/domain/`)
- `NotificationArea(id, name, polygon: List<GeoPoint>, enabled, features: Set<AreaFeature>)`, `AreaFeature { RADAR, EVENTS }`, `PublicEventPush { OFF, HOBBIES, ALL }` (wire names = server names).
- `NotificationAreaLimits`: MAX_AREAS 10, MAX_POINTS 100, MIN_POINTS 3, NAME_MAX_LENGTH 40.
- `AreaFeatureStatus` per feature (`Everywhere`, `Areas(names, unnamedCount)`, `Paused`) from the area list: pure function for the status line.
- `simplifyPolygon(points, maxPoints)`: Douglas-Peucker with a rising tolerance until ≤ 30 points (Q1: few points, easy to move; the server allows 100); drops shapes under 3 points or with zero area (caller shows "draw a bigger area"). Run code-reuse-scout (or Explore) first: `MapGeoUtils.kt` may have helpers.

### 3.2 Data
- `SyncedSettings`, `SettingsNetworkDtos.kt` (request + response), `PersonalUserSettingsMapper.kt`: `notificationAreas`, `publicEventPush` instead of `tagEventPush`.
- `SettingsRepository` / `DataStoreSettingsRepository` / `Preferencemanager.kt`: areas as one JSON string, `publicEventPush` as a string; flows + setters; saving sends the full area list (replace all), like the other synced settings.
- Remove `tagEventPush` everywhere (fakes included).

### 3.3 Push + socket (CLAUDE.md wiring checklists)
- New push type `public_event`: `DecodedNotification` + `PayloadDecoder.decode` (replaces `TagEvent`), `resolveLocalizedContent` (tag name from the local catalog by `tagId`, the payload names as fallback) and `resolveFallbackContent` (never null content), tap opens the event (`IosPushDelegateBridge.onNotificationTap`, `AndroidNotifier.launchIntent`, `MainActivity`). iOS extension: `NotificationPayload.swift` type, `NotificationService.swift` (picks `tagNameDe/It/DeAt/En` by language), `NotificationStrings.swift` en/de/it/Austrian.
- Radar push: read `areaName`, texts "... in {areaName}" in both resolvers and the iOS extension.
- Socket: `SocketConnectionMessage.PublicEvent` (`@SerialName("publicevent")`, defaults on every field), `subclass(...)` in `AppJson.kt`, branch in `handleSocketConnectionMessage` (stores the event, in-app notice like today's `tagevent`). Remove `TagEvent` / `tagevent` / `tag_event`.

### 3.4 Presentation
- **Notification areas screen** (`C/settings/presentation/notificationareas/`, MVI): list of areas (name or "Area N", on/off switch, feature ticks, edit, delete with undo snackbar), "Add area" (disabled at 10 with a hint), status lines per feature, short privacy note ("only the server sees your areas, never where you are").
- **Area editor** (same package, MVI): the shared base map (`C/sharedUi/map/BaseMap.kt`); the finger draws the outline in one stroke, the app simplifies it to few points (Q1), then every point can be dragged or removed, "redraw" starts over (Q2); name field, feature ticks, save / cancel. Saving sends the full list.
- Entries (Q3): notification settings, the Schneaggmap, the extended setup card. Settings used in several places link to each other (user, 2026-12-03): the areas screen links to the radar switch and the event push choice, and those settings link to the areas.
- `publicEventPush` three-way choice replaces the tag event switch in `NotificationSettings.kt`.
- Errors through `ErrorChannel`, success through the snackbar.

### 3.5 Wiring
- New routes (CLAUDE.md "New route"): `Route.NotificationAreas`, `Route.NotificationAreaEditor(areaId?)`; `NavKey` subclasses; `entry<...>` in `App.kt`; nav bar hidden; ViewModels in `di/Modules.kt`.

### 3.6 Extended setup
- `PrivacySetupCard.NOTIFICATION_AREAS` (`plans/PRIVACY_SETUP_PLAN.md` D10) is no longer hidden: it explains areas and opens the area editor. Built with the setup, after this feature.

### 3.7 Strings
- en/de/it in `values*/strings.xml`; nothing in `values-de-rAT` (deletions only: remove `tag_event_push*` and the `tag_event` push keys); iOS `NotificationStrings.swift` en/de/it, the Austrian table under the same rule.

## 4. Steps (≤ 5 files each, compile + review between)

1. Domain models + limits + status function + simplify (3.1).
2. Settings data: DTOs, mapper, synced settings, repository, preferences; `tagEventPush` out (3.2). Likely two steps.
3. Notification settings: `publicEventPush` choice instead of the tag event switch.
4. Push `public_event` + radar `areaName` (Android/common side), then the iOS extension (3.3).
5. Socket `publicevent` instead of `tagevent`.
6. Areas list screen + route wiring.
7. Area editor.
8. Strings, readme-changelog, Todo, device tests. No own tour step: the extended setup's tour step covers it (Q4).

## 5. Device tests (later, into `plans/Todo.md`)
- Draw an area, name it, tick only Radar: status lines; second device gets it after sync.
- Sighting inside / outside the area, all areas off (pause), no radar area (from everywhere).
- Public event with hobby match inside / outside an Events area, `HOBBIES` vs `ALL`, area name in the push (Android + iOS, de/en/it).

## 6. Open questions (answered 2026-12-03)

Q1: finger draws, simplified to few points (≤ 30). Q2: points movable. Q3: notification settings, Schneaggmap, extended setup; settings used in several places link to each other. Q4: part of the extended setup's tour step.


- **Q1** Drawing: finger draws the outline freely (simplified to ≤ 100 points), or tap corner points one by one (each point movable / removable)?
- **Q2** Editing an existing area: draw it new only, or also move its points?
- **Q3** Entry point: in the notification settings only, or also from the radar and the event push settings, and on the Schneaggmap?
- **Q4** Onboarding tour step for the new screen (own tag, only users who haven't seen it, or only in this version)?
