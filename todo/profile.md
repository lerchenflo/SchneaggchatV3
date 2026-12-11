# Todo: Login, profile, tags, hobbies and settings

Index and rules: `todo/Todo.md`. Ids (`prof-N`) are stable: grep the id. Paths: `C/` = `composeApp/src/commonMain/kotlin/org/lerchenflo/schneaggchatv3mp/`.

## Next up

- [ ] `prof-1` **M** **New-friend tag search is not user-friendly** (user, 2026-12-09: in 3.1.2, interview on the fix first). Two surprises: (1) a looking-for entry matches by its linked tags alone (server `TagService.matchesSearch`, `SchneaggchatV3server/.../tags/TagService.kt:278`), so "Date + Female" also finds a man whose entry is "Date · Female"; (2) the search only sees tags shown to strangers (server `ProfileAccessService.tagVisibility`, `.../user/ProfileAccessService.kt:113`), and the seeded defaults hide them (gender and looking-for FRIENDS_AND_GROUPS, relationship FRIENDS, server `seed/tags.json`). So "Date + Female + Single" finds only people who made all three public, and the empty list gives no reason. The dating hint (`tags/domain/LookingFor.kt:37` `needsFindableHint`) only checks looking-for visibility and the picture, not gender. Open: hint on an empty result, other defaults, simpler match rule, warning also for gender. Probably needs the server.
- [ ] `prof-2` **L** **Hobby groups** (user, 2026-11-29: next up after "Send unsent messages" and the chat-based migration (builds on the new chat model), `plans/HOBBIES_PLAN.md` "Follow-ups"). Public groups per hobby (e.g. a motorcycle group) that everyone with that hobby can join, so riders find each other. Interview first; open: one server-made group per hobby or groups users create with a required hobby, whether a category group (e.g. Motor) is open to everyone below it, who is admin, how users find them (hobby page, friend search, popup), whether the skill level matters, what happens when someone removes the hobby from their profile, the privacy setting (hidden hobbies), and a hobby tag on groups in general.

## P3

- [ ] `prof-4` **S** After the release with `OldServerUrlMigration` is out: remove `C/datasource/preferences/OldServerUrlMigration.kt`, its entry in `C/di/createDataStore.kt` and set `Preferencemanager.PrefsKeys` back to `private`. A client that updates later than this keeps its old stored host, so the old hostnames `schneaggchatv3.lerchenflo.eu` and `schneaggchatv3test.lerchenflo.eu` must stay up until then. *(user request 2026-11-07)*
- [ ] `prof-5` **S** After the server deploy: make `sortMapUsersByPinned` and `mapSightingPush` non-null in the client's `PersonalUserSettings` and `SyncedSettings`. The server has it since commit `10cb169`. *(map setting 2026-11-05)*

## P4

- [ ] `prof-6` **S** **no code** Hobby filter in the chat selector: decide how group chats behave (hide them, event groups by their hobby tag, or groups with a member who has the hobby). The first version shows only friends. *(hobby plan `plans/HOBBIES_PLAN.md`, user 2026-11-29: separate to-do for later)*
- [ ] `prof-7` **M** **no code** **"I'm free now" mode** (user, 2026-11-29: not that important). A user says "I'm free now, I'd like to do something", optionally with a hobby tag, and other users can join and do something together. Interview first; open: who sees it (friends, hobby holders, nearby: needs the location-based notifications plan), how long it lasts, push or only a list, how joining works (chat, event, group). Not part of the hobby plan (user, 2026-11-29).
