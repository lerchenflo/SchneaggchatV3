# Todo: Login, profile, tags, hobbies and settings

Index and rules: `todo/Todo.md`. Ids (`prof-N`) are stable: grep the id. Paths: `C/` = `composeApp/src/commonMain/kotlin/org/lerchenflo/schneaggchatv3mp/`.

## Next up

- [ ] `prof-2` **L** **Hobby groups** (user, 2026-11-29: next up after "Send unsent messages" and the chat-based migration (builds on the new chat model), `plans/HOBBIES_PLAN.md` "Follow-ups"). Public groups per hobby (e.g. a motorcycle group) that everyone with that hobby can join, so riders find each other. Interview first; open: one server-made group per hobby or groups users create with a required hobby, whether a category group (e.g. Motor) is open to everyone below it, who is admin, how users find them (hobby page, friend search, popup), whether the skill level matters, what happens when someone removes the hobby from their profile, the privacy setting (hidden hobbies), and a hobby tag on groups in general.

## P2

- [ ] `prof-9` **S** **Password manager fills and saves logins**: check on a device that login, sign-up and change password get filled and the save prompt appears. Content types are already set (`C/login/presentation/login/LoginUIElements.kt:313`, `:329`, `C/login/presentation/signup/SignUp.kt:118`, `C/settings/presentation/privacyandsecurity/ChangePasswordDialog.kt:99`). Compose saves on its own only when every autofill field has left the screen; a flow that clears the fields first or keeps them on screen never saves the new password: there call `LocalAutofillManager.current?.commit()` on success before the fields are cleared (Hufly does it through a `PasswordChanged` event). iOS: no automatic suggestion, save prompt or strong password without Associated Domains (`webcredentials:<domain>`) plus `apple-app-site-association` on the server's domain. *(user via Hufly session, 2026-12-13)*
- [ ] `prof-10` **S** **Sign-up: show which part of the password is forbidden, or which rule it breaks** (user, 2026-12-31). Today every rule in the checklist can be green and below the field stands only "Must not contain common or forbidden patterns", so nobody knows what is wrong.
  - Wanted (user): show the forbidden part itself, or the rule the password goes against. E.g. `"123" is not allowed: no three digits in a row`, `"qwerty" is not allowed: no keyboard rows`, `"test" is not allowed: too easy to guess`; for all found parts at once. Also make it a rule in the checklist (`C/sharedUi/PasswordRequirementChecklist.kt`), so it is visible before typing too, e.g. "No easy parts like 123, password or qwerty". Not the whole list of about 30 parts, that is too much to read.
  - Where: the list `FORBIDDEN_PASSWORD_PATTERNS` and `containsForbiddenPasswordPattern` in `C/utilities/format/InputValidations.kt:144` (return the found parts instead of yes/no), sign-up in `C/login/presentation/signup/SignUpViewModel.kt:121`, text `requirement_forbidden` (en, de, it; delete the Vori one when its English text changes).
  - Same message when changing the password (`C/settings/presentation/privacyandsecurity/ChangePasswordDialog.kt:62`), it uses the same text.
  - Ask the user: keep all parts? "test" also blocks normal words like "Protest" or "Greatest", and "123" is blocked in a long strong password too. The server does not check the parts, so the website's password reset still accepts them: add it there too? *(user, 2026-12-31)*

## P3

- [ ] `prof-4` **S** After the release with `OldServerUrlMigration` is out: remove `C/datasource/preferences/OldServerUrlMigration.kt`, its entry in `C/di/createDataStore.kt` and set `Preferencemanager.PrefsKeys` back to `private`. A client that updates later than this keeps its old stored host, so the old hostnames `schneaggchatv3.lerchenflo.eu` and `schneaggchatv3test.lerchenflo.eu` must stay up until then. *(user request 2026-11-07)*
- [ ] `prof-5` **S** After the server deploy: make `sortMapUsersByPinned` and `mapSightingPush` non-null in the client's `PersonalUserSettings` and `SyncedSettings`. The server has it since commit `10cb169`. *(map setting 2026-11-05)*

## P4

- [ ] `prof-6` **S** **no code** Hobby filter in the chat selector: decide how group chats behave (hide them, event groups by their hobby tag, or groups with a member who has the hobby). The first version shows only friends. *(hobby plan `plans/HOBBIES_PLAN.md`, user 2026-11-29: separate to-do for later)*
- [ ] `prof-7` **M** **no code** **"I'm free now" mode** (user, 2026-11-29: not that important). A user says "I'm free now, I'd like to do something", optionally with a hobby tag, and other users can join and do something together. Interview first; open: who sees it (friends, hobby holders, nearby: needs the location-based notifications plan), how long it lasts, push or only a list, how joining works (chat, event, group). Not part of the hobby plan (user, 2026-11-29).
