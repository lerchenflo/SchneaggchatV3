# Click test for Android and iOS, reusable for all projects - Plan
Status: first idea, side quest (only when tokens are left before the weekly limit resets) · Date: 2026-12-20 · To-do: `tool-3`

Goal: one command starts a local server, an emulator and a simulator, signs up on both, uses as many features as possible and reports every crash.

## Decided
- iOS is controlled by our own small Swift runner (tested 2026-12-20), Android by `adb` as before.
- Debug builds. Crashes that only happen in the shrunk Android release build stay hidden.
- The Android user and the iPhone user always test together (become friends, chat with each other).
- Wide first: open every screen once and use each feature's main action. Details come later.
- Started by hand. The release check reports a blocker if the last run failed or is older than the app code.
- The server runs from the code that is checked out. Apps run in English, other languages by option.
- Icon buttons without text get screen reader texts (English, German, Italian, Vori through its skill).

## Two parts
**1. Framework, own repo `~/Desktop/kmp-clicktest`** (plain Python 3.9, nothing to install, knows nothing about Schneaggchat)
- One set of commands for both platforms: tap, type, scroll, back, pick photo, allow permission, restart, screenshot.
- Finds buttons by their `strings.xml` key, also with several modules (Hufly has 12 such files).
- Creates its own emulator and simulator, so Hufly and the luca/emma logins stay untouched.
- Notices crashes (Android log, iOS crash report), saves step, screenshot and log, restarts the app, goes on.
- Starts throwaway Docker containers with own names and ports. The server's `run.sh` deletes its fixed names, so both can run at once.
- Works with one or two platforms (relisto has no iOS app) and with or without a server.

**2. Per project, a small folder `scripts/clicktest/`**
- `app.py`: app ids, build commands, text folders, screen list. `server.py`: how its server starts. `flows/`: the tests.
- A new project only writes this folder.

## Reused
- `scripts/devicetest/common.py`: its phone, settings file and check code moves into the framework. `login.py` and `offline_queue.py` then use it from there, so there is no second copy.
- The server start steps from the server's `run.sh` (copied, the server repo is not changed).
- Later: the iOS store screenshots (`tool-2`) and the screenshot tour (`tool-1`) can use the same framework.

## Steps (max 5 files each, your review after each)
1. Framework: shared commands, Android, text lookup. Check: the existing `login.py` still works.
2. Framework: iOS runner and simulator. Check: the sign-up form test from 2026-12-20 runs through it.
3. Framework: test run, crash handling, report. Check: a forced crash on each platform is reported and the run goes on.
4. Schneaggchat: local server and complete sign-up on both, including the email link (the script signs it itself).
5. Chat: friend request, text, reply, reaction, picture, voice message, poll, group.
6. Events, map, profile, all settings screens, logout and login.
7. Games, tools and every remaining screen. The report lists screens from `Route.kt` that were never opened.
8. Screen reader texts for the icon buttons the test could not find.
9. Release check reads the last result; `offline_queue.py` moves over; `tool-3` leaves the to-do list.
10. Second project as proof that it is reusable: Hufly, app start and sign-up.

## If something fails
- A crash on one phone fails that step only; the other phone goes on. If sign-up fails, the script creates the account through the server, so the rest is still tested.

## Not covered
- Ugly layouts, real push, the camera, iPad and desktop. Games and the map are only tapped by position.

## To check while building
- Android: reading the screen is slower than on iOS and misses error popups. If that hurts, Android gets a small runner too (step 3).
- iOS: whether the swipe back works in every screen, else the test taps the app's back button (step 2).
- Local network: iOS needs one extra setting, which goes only into the test copy of the app. Installing that copy worked, a real connection is untested (step 4).

## What the iOS test on 2026-12-20 showed (iOS 27.2, Xcode 27.3)
- Worked from Python: notification dialog, all sign-up steps, birthday picker, Apple's photo picker, crop screen. "Create account" was not tapped.
- The runner is a UI test project without a target app. It opens the installed app with `XCUIApplication(bundleIdentifier:)` and waits for JSON commands on a local port. It was a throwaway and is rewritten in step 2.
- Build and start it with `DEVELOPER_DIR=/Applications/Xcode.app/Contents/Developer`, `build-for-testing` once, then `test-without-building`.
- The whole screen comes from `app.snapshot()` in about 0.1 to 0.2 seconds, error popups included. System dialogs are read from `com.apple.springboard`.
- The server address is written into `Documents/prefs.preferences_pb` in the app's simulator folder before the first start.
- The test copy of the app needs `NSAllowsLocalNetworking` in its `Info.plist` and a new signature (`codesign -f -s - --preserve-metadata=entitlements`).
- A crash report shows up in `~/Library/Logs/DiagnosticReports` about 30 seconds late, and until then the app still counts as running. So wait for the report.
- Android, known since 2026-12-08: `adb reverse` plus `http://localhost:<port>`, because `10.0.2.2` does not work from the app.

## Ask before starting
- Own repo `kmp-clicktest`: name, and public or private? Idea: keep it local until step 4 works.
- Is Hufly the right second project for step 10?
