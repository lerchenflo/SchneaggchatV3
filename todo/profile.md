# Todo: Login, profile, tags, hobbies and settings

Index and rules: `todo/Todo.md`. Ids (`prof-N`) are stable: grep the id. Paths: `C/` = `composeApp/src/commonMain/kotlin/org/lerchenflo/schneaggchatv3mp/`.

## Next up

- [ ] `prof-2` **L** **Hobby groups** (user, 2026-11-29: next up after "Send unsent messages" and the chat-based migration (builds on the new chat model), `plans/HOBBIES_PLAN.md` "Follow-ups"). Public groups per hobby (e.g. a motorcycle group) that everyone with that hobby can join, so riders find each other. Interview first; open: one server-made group per hobby or groups users create with a required hobby, whether a category group (e.g. Motor) is open to everyone below it, who is admin, how users find them (hobby page, friend search, popup), whether the skill level matters, what happens when someone removes the hobby from their profile, the privacy setting (hidden hobbies), and a hobby tag on groups in general.

## P2

- [ ] `prof-8` **M** **Relationship: show the linked partner to others** (user, 2026-12-16; user, 2026-12-20: for 3.1.3, ask first how the name shows and what a tap opens). Two friends who linked each other are told "Linked with each other: the name is visible" (`tag_partner_mutual`), but nobody else sees the name: the server sends `partnerId` on a mutual link, `toProfileTags` (`C/tags/domain/ProfileTag.kt:100`) drops it, and the badge only says "Beziehung | Vergeben" (`badgeTexts` in `C/sharedUi/badges/TagBadges.kt`). Tapping the badge only opens a note.
  - Decided (user, 2026-12-16): someone who doesn't know the partner sees no name, just "Vergeben", so no server change. The friend gets no notification when they are linked.
  - Open: how it looks. In the badge ("Vergeben mit Anna") with a tap that opens the profile (a note then needs its own spot), in the badge only, or only on tap.
- [ ] `prof-9` **S** **Password manager fills and saves logins**: check on a device that login, sign-up and change password get filled and the save prompt appears. Content types are already set (`C/login/presentation/login/LoginUIElements.kt:313`, `:329`, `C/login/presentation/signup/SignUp.kt:118`, `C/settings/presentation/privacyandsecurity/ChangePasswordDialog.kt:99`). Compose saves on its own only when every autofill field has left the screen; a flow that clears the fields first or keeps them on screen never saves the new password: there call `LocalAutofillManager.current?.commit()` on success before the fields are cleared (Hufly does it through a `PasswordChanged` event). iOS: no automatic suggestion, save prompt or strong password without Associated Domains (`webcredentials:<domain>`) plus `apple-app-site-association` on the server's domain. *(user via Hufly session, 2026-12-13)*

## P3

- [ ] `prof-4` **S** After the release with `OldServerUrlMigration` is out: remove `C/datasource/preferences/OldServerUrlMigration.kt`, its entry in `C/di/createDataStore.kt` and set `Preferencemanager.PrefsKeys` back to `private`. A client that updates later than this keeps its old stored host, so the old hostnames `schneaggchatv3.lerchenflo.eu` and `schneaggchatv3test.lerchenflo.eu` must stay up until then. *(user request 2026-11-07)*
- [ ] `prof-5` **S** After the server deploy: make `sortMapUsersByPinned` and `mapSightingPush` non-null in the client's `PersonalUserSettings` and `SyncedSettings`. The server has it since commit `10cb169`. *(map setting 2026-11-05)*

## P4

- [ ] `prof-6` **S** **no code** Hobby filter in the chat selector: decide how group chats behave (hide them, event groups by their hobby tag, or groups with a member who has the hobby). The first version shows only friends. *(hobby plan `plans/HOBBIES_PLAN.md`, user 2026-11-29: separate to-do for later)*
- [ ] `prof-7` **M** **no code** **"I'm free now" mode** (user, 2026-11-29: not that important). A user says "I'm free now, I'd like to do something", optionally with a hobby tag, and other users can join and do something together. Interview first; open: who sees it (friends, hobby holders, nearby: needs the location-based notifications plan), how long it lasts, push or only a list, how joining works (chat, event, group). Not part of the hobby plan (user, 2026-11-29).
