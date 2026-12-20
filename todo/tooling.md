# Todo: Docs, plans, build, store screenshots, agent tooling

Index and rules: `todo/Todo.md`. Ids (`tool-N`) are stable: grep the id. Paths: `C/` = `composeApp/src/commonMain/kotlin/org/lerchenflo/schneaggchatv3mp/`.

## Next up

- [ ] `tool-1` **M** **Screenshot tour** (user, 2026-12-08: after 3.1.1, interview first). The demo data for it is up to date, see `storeassets/demo/HOW-TO-RECREATE.md`.
- [ ] `tool-2` **M** **Store screenshots also for iOS** (user, 2026-12-08: next up): the screenshot tool (`storeassets/demo/`, `capture_store_shots.py`) only does Android. Same screens and demo data in the iOS simulator. Open: how the demo data gets into the iOS app (Android: the database is replaced through adb) and which iPhone / iPad sizes the App Store needs. Fits together with the screenshot tour above.

## P3

- [ ] `tool-5` **S** **no code** `CLAUDE.md` requires a `code-reuse-scout` agent and `.claude/code-index.md`, but neither exists here. Add them or drop the rule. *(review of the DataResult migration 2026-11-05)*

- [ ] `tool-13` **S** **Demo seed: set the app settings through the preferences file, not by tapping** (user, 2026-12-13; source: seed run on Pixel_10_Pro collided with a Hufly session on the same emulator, `storeassets/demo/capture_store_shots.py` `developer_settings()` / `pin_vanessa()` / `skip_tour()` / `restore_server()`). With the app stopped, write `files/prefs.preferences_pb` (plain DataStore, run-as `--user`) directly: `server_url` (dead URL / test server), `demo_mode`, `developer_settings`, `pinned_chats` (vanessa), `onboarding_seen` / `onboarding_seen_tour_tags`. Faster, and no taps that can land in another app. `own_id` stays unreadable (encrypted secure prefs), so `OWN_USER` stays for the user detection. Also fixes: a second `--seed-only` run stops with "version text not found" (2026-12-14), because the answer wall of the first run covers the lower half of the settings and `open_developer_settings()` swipes on the wall (`capture_store_shots.py:189`).

## P4

- [ ] `tool-7` **S** **no code** Compose resource generator goes stale after many string edits (twice on 2026-11-16): once the generated collectors lost their functions (`Unresolved reference '_collectCommonMainString0Resources'`, fixed with `generateResourceAccessorsForCommonMain --rerun`), once the generated accessors pointed de-rAT items at `values-de-rAT/strings.xml` instead of the converted `.cvr` and the Android app crashed at start with `MissingResourceException: Missing resource with path: values-de-rAT/strings.xml` (fixed by deleting `composeApp/build`). Third time 2026-11-19: after a duplicate-key failure in `convertXmlValueResourcesForCommonMain`, the JVM compile failed with `Unresolved reference '_collectCommonMainString0Resources'`; fixed by deleting `composeApp/build/generated/compose/resourceGenerator`. Likely an incremental race with the IDE regenerating while Gradle builds. Watch for it; report to Compose Multiplatform if it can be reproduced. *(feature quiz session)*
  - Merged: **no code** Local build crashed on start with `MissingResourceException: Missing resource with path: values-de/strings.xml` (2026-12-07, Android debug): the generated accessors in `composeApp/build/generated/compose/resourceGenerator` pointed to `strings.xml` instead of `strings.commonMain.cvr`, came back after every change of `values/strings.xml` while Android Studio was open (about 15 s later, probably its Kotlin Multiplatform plugin, not confirmed), and the next Gradle build compiled them as they were, without an error. Fix: wait half a minute after the change, delete that folder and build again. Open: confirm the writer, and check the paths before every store build (`pre-release-check`).
- [ ] `tool-11` **M** **no code** The project skill `schneaggchat-flow-stability` describes code that no longer exists: 25 `AppRepository` mentions (`SKILL.md` 2, `references/known-flows.md` 11, `references/known-gaps.md` 12; Phase 8 deleted `AppRepository`), and the token-refresh hop map (`references/known-flows.md:94-116`, section 3) still describes the old `RefreshResult` / 5-second `Cooldown` design instead of `AuthSessionManager` (`RefreshOutcome`, backoff). Re-anchor the hop maps to the current classes. *(skill ref fix 2026-10-29)*
- [ ] `tool-12` **M** **no code** Plans that still name old classes and paths:
  - `EVENT_RSVP_PLAN.md` (:139, :148, :171, :193) still says "nothing implemented yet" and names `AppRepository`, but the feature looks implemented as `EventRepository.setEventParticipation` (`C/events/data/OfflineFirstEventRepository.kt:123`); mark the plan done or re-point it. *(Phase 8)*
  - `plans/EVENT_RSVP_PLAN.md:138, :193` still names `NetworkUtils`. *(NetworkUtils split)*
  - `plans/EVENT_RSVP_PLAN.md:21-22, :46, :133` still names `requestResponseDataClasses/`, `data/dtos/` or the `*Dto` entities. *(DTO move)*

## Side quest

- [ ] `tool-3` **L** **Click test for Android and iOS, reusable for all projects** (user, 2026-12-08; side quest since 2026-12-20: only when tokens are left before the weekly limit resets). One command starts a local server, an emulator and a simulator, signs up on both, uses as many features as possible and reports every crash. First idea with decisions and steps: `plans/click-test-plan.md`. Controlling the iOS simulator from Python is tested and works. Start on Android: `scripts/devicetest/`.
