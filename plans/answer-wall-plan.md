# Answer wall - Plan
Status: in progress · Date: 2026-12-11

## Goal
Invited users must answer event invites. Many ignore badges (like 100,000 unread mails), so open
invites become a wall of cards above the bottom navigation bar on every tab screen, growing upwards
with each open invite. A card goes away only when the user answers it: Join or Not interested.
First part of to-do `chat-3` (mandatory answers); chat messages that need an answer come later and
can add their own cards to the same wall.

## Scope / non-goals
- In: event invites only (own id in `Event.invitedUsers`), all tab screens, Android / iOS / desktop.
- Not now: chat messages that need an answer (rest of `chat-3`), Maybe status, snooze, Join / Decline
  buttons on the push, host nudge with custom text, envelope / ticket look, music-player bar (the
  wall on every tab replaces it), offline queue for the answers (`sync-14`).
- No server change: per-user answers already exist (`Event.participations`, `POST /events/participation`,
  `POST /events/join`).

## Decisions
| # | Question | Decision | Why | Date |
|---|---|---|---|---|
| 1 | Scope | Events now; wall generic enough for chat messages later | smaller first step | 2026-12-11 |
| 2 | Which events | Only when the user is on the invited list, any visibility | a personal invite needs an answer | 2026-12-11 |
| 3 | Answers | Join + Not interested only; opening the event (SEEN) is no answer | forces a decision, no server change | 2026-12-11 |
| 4 | Release | 3.1.2 | user | 2026-12-11 |
| 5 | Card | Reuse `EventItem` + optional slot for 2 description lines and the buttons | reuse first | 2026-12-11 |
| 6 | Join on a group event | Stay on the current screen; the group chat shows up in the chat list | answer the next invite right away | 2026-12-11 |
| 7 | Height | No count limit, but at most about half the screen, scrolls inside | one friend with 10 invites must not cover the chats or the new-chat button | 2026-12-11 |
| 8 | Full event (`maxUsers` reached) | Drops out of the wall (comes back when a spot frees up) | Join would fail | 2026-12-11 |
| 9 | Far future events | All open invites enter right away | answers can be changed later on the event screen | 2026-12-11 |
| 10 | Tour step | None | the wall explains itself | 2026-12-11 |
| 11 | Structure | Wall + own ViewModel in `events/presentation/invitewall/`, placed by `App.kt` | features import each other's `domain/` only | 2026-12-11 |
| 12 | Where | Every screen that shows the nav bar; hidden on full-screen routes (open chat, games, map, event detail) and login / onboarding; also shown when the nav bar itself is hidden because only the chats tab is on | pressure everywhere without covering inputs or games | 2026-12-11 |
| 13 | Lock | No lock: the app stays usable | offline lockout, abuse, unreadable pushes | 2026-12-11 |
| 14 | Ended events | One repository flow of not-ended events with an exact timer to the next end; `GlobalViewModel`'s 1-minute `badgeClock` goes | one source, no polling | 2026-12-11 |
| 15 | Decline | Right away, no dialog | can be changed to Join on the event screen | 2026-12-11 |
| 16 | Demo mode | Wall shows in demo mode | store screenshots should show it | 2026-12-11 |

## Reuse
- `EventItem` (`C/events/presentation/uielements/EventItem.kt:57`): the card; gets an optional
  `bottomContent` slot (default null, the 5 existing callers stay unchanged).
- `Event.participationOf`, `statusOf`, `isFullFor` (`C/events/domain/EventParticipation.kt`): the
  answer rule builds on them. `unansweredUserIds()` is not reused: it counts SEEN as answered.
- `Event.hasEnded` (`C/events/domain/Event.kt:68`): ended filter of the new flow.
- `EventRepository.setEventParticipation` / `joinEvent` (`C/events/data/OfflineFirstEventRepository.kt:131,142`):
  the answers; server rules unchanged (group member can't dismiss, full check, access check).
- `EventDetailViewModel` (`C/events/presentation/detail/EventDetailViewModel.kt:90`): its "joined"
  rule (active member of the event's group chat) moves into a shared `Event.isJoinedBy(ownUserId, chats)`
  in `events/presentation/`, used by the detail screen and the wall. Join after success starts a
  `dataSync` like the detail screen does.
- Strings: `event_join` ("Join", group events), `event_accept` ("I'm coming", events without a group),
  `event_not_interested`. No new strings.
- Duplicate merged: `GlobalViewModel.badgeClock` (`C/app/GlobalViewModel.kt:79`) is replaced by the
  repository flow.
- Cross-feature import of `EventItem` in chat details is already to-do `arch-12`.

## Design
- **Rule** (`events/domain/EventParticipation.kt`): `Event.needsAnswerFrom(userId)` = user in
  `invitedUsers`, not the creator, own status neither ACCEPTED nor DISMISSED, and not `isFullFor(userId)`.
- **Live events** (`EventRepository.getNotEndedEventsFlow()`): the events table flow; after each
  emit it waits until the earliest end (`closeDate ?: startDate`) of the remaining events and emits
  again, so an ended event drops out at that moment. The badge count and the wall read it.
- **InviteWallViewModel**: combines not-ended events, own user id (`SessionCache.authState`) and the
  chats (`ChatRepository.getAllChatsFlow`, chat `domain/`); cards = events that `needsAnswerFrom(ownId)`
  and are not `isJoinedBy`, soonest start first. Logged out = no cards. Actions: open (navigates to
  `Route.EventDetail`), join, decline. One answer per card at a time (answering ids in the state,
  buttons disabled). Errors go to `ErrorChannel` (popup), the card stays.
  - Join: event with a group chat → `joinEvent`, then `dataSync`; without → `setEventParticipation(ACCEPTED)`.
  - Decline → `setEventParticipation(DISMISSED)`.
  - The server answers with the event, the local row updates, the card leaves by itself.
- **UI** (`InviteWall.kt`, Root + Screen + preview): column of `EventItem` cards, 2 description lines
  and the 2 buttons in the slot; tap on the card opens the event. Max height about half the window,
  scrolls inside. Nothing drawn without cards.
- **App.kt**: in the root `Scaffold` `bottomBar`, the wall sits above `BottomAppBar`; shown when
  `navigationState.showNavBar` (route based), independent of the "more than one tab" check that
  hides the bar itself. The content padding grows with it, so the chat list's floating button sits
  above the wall.

## Compatibility + migration
- No server change, no new API field, no Room change. Works with the live server (participations
  shipped before).
- On the update, every open invite of a not-ended event shows at once (decided: all events, #9).
- Older app versions: unchanged.

## Security + privacy
- No new endpoint. Join and answers go through the existing endpoints with their server checks
  (token identity, `canAccessEvent`, full check, group member can't dismiss).
- The wall only shows events already stored on the device.

## Steps
1. [x] Live events flow - `Event.kt` (`endMillis`), `EventRepository.kt`, `OfflineFirstEventRepository.kt`,
   `GlobalViewModel.kt` (badge reads the flow, `badgeClock` removed), test fake `FakeEventRepository.kt` -
   review - risk: badge stops updating when an event ends (timer) - rollback: revert the step.
2. [ ] Wall ViewModel - `EventParticipation.kt` (`needsAnswerFrom`), `events/presentation/EventMembership.kt`
   (`isJoinedBy`), `EventDetailViewModel.kt` (uses it), `invitewall/InviteWallState.kt` (state + actions,
   project convention), `invitewall/InviteWallViewModel.kt` - review - risk: detail screen's Open chat logic.
3. [ ] UI + wiring - `EventItem.kt` (slot), `invitewall/InviteWall.kt`, `app/App.kt`, `di/Modules.kt` -
   review - risk: bottom bar layout on small screens, keyboard on tab screens.
4. [ ] Finish - README changelog line (`readme-changelog`), `todo/chat.md` + `todo/Todo.md` (`chat-3` keeps
   only the chat-message part), compile JVM + Android + iOS once (no compile per step) - review.

## Done criteria + verification
- Compile `:composeApp:compileKotlinJvm`, `compileAndroidMain`, `compileKotlinIosSimulatorArm64`.
- On device, with a second account:
  - an invite shows as a card on every tab screen, not in an open chat, game, map or event detail;
  - Join on a group event: card leaves, group chat appears in the list, screen stays;
  - Join on an event without a group / Not interested: card leaves, also on the second own device;
  - an event that ends or gets full leaves the wall without a restart; the events badge drops ended events as before;
  - offline answer: error popup, card stays;
  - 6+ invites: wall stops at about half the screen and scrolls, chat list and floating button usable;
  - demo mode: wall shows (needs an open invite on the demo account for store screenshots).

## Open points
(none)
