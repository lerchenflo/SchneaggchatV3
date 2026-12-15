# Answer wall - Plan
Status: in progress · Date: 2026-12-11

## Goal
Invited users must answer event invites. Many ignore badges (like 100,000 unread mails), so open
invites become a wall of cards above the bottom navigation bar on every tab screen except the events, growing upwards
with each open invite. A card goes away only when the user answers it: Join, Maybe or Not interested
(a Maybe card comes back 2 days before the start for the final answer).
First part of to-do `chat-3` (mandatory answers); chat messages that need an answer come later and
can add their own cards to the same wall.

## Scope / non-goals
- In: event invites only (own id in `Event.invitedUsers`), all tab screens except the events (#26), Android / iOS / desktop.
- Not now: chat messages that need an answer (rest of `chat-3`), snooze, Join / Decline
  buttons on the push, host nudge with custom text, envelope / ticket look, music-player bar (the
  wall on the other tabs replaces it), offline queue for the answers (`sync-14`).
- Server: per-user answers exist (`Event.participations`, `POST /events/participation`, `POST /events/join`);
  only the new status `MAYBE` is server work, handed over in `SchneaggchatV3server/Todo.md`
  ("Events: MAYBE answer", 2026-12-11).

## Decisions
| # | Question | Decision | Why | Date |
|---|---|---|---|---|
| 1 | Scope | Events now; wall generic enough for chat messages later | smaller first step | 2026-12-11 |
| 2 | Which events | Only when the user is on the invited list, any visibility | a personal invite needs an answer | 2026-12-11 |
| 3 | Answers | Join, Maybe, Not interested; opening the event (SEEN) is no answer (Maybe added 2026-12-11, replaces "Join + Not interested only") | user | 2026-12-11 |
| 4 | Release | 3.1.2 | user | 2026-12-11 |
| 5 | Card | Reuse `EventItem` + optional slot for 2 description lines and the buttons | reuse first | 2026-12-11 |
| 6 | Join on a group event | Stay on the current screen; the group chat shows up in the chat list | answer the next invite right away | 2026-12-11 |
| 7 | Height | No count limit, but at most about half the screen, scrolls inside | one friend with 10 invites must not cover the chats or the new-chat button | 2026-12-11 |
| 8 | Full event (`maxUsers` reached) | Drops out of the wall (comes back when a spot frees up) | Join would fail | 2026-12-11 |
| 9 | Far future events | All open invites enter right away | answers can be changed later on the event screen | 2026-12-11 |
| 10 | Tour step | None | the wall explains itself | 2026-12-11 |
| 11 | Structure | Generic `AnswerWall` container in `sharedUi/answerwall/` (height cap, scroll); each feature brings its own section + ViewModel (events: `events/presentation/invites/EventInvites*`; chat messages later); `App.kt` puts the sections in | wall must also hold messages later; features import each other's `domain/` only | 2026-12-11 |
| 12 | Where | Every screen that shows the nav bar; hidden on full-screen routes (open chat, games, map, event detail) and login / onboarding; also shown when the nav bar itself is hidden because only the chats tab is on | pressure everywhere without covering inputs or games | 2026-12-11 |
| 13 | Lock | No lock: the app stays usable | offline lockout, abuse, unreadable pushes | 2026-12-11 |
| 14 | Ended events | One repository flow of not-ended events with an exact timer to the next end; `GlobalViewModel`'s 1-minute `badgeClock` goes | one source, no polling | 2026-12-11 |
| 15 | Decline | Right away, no dialog | can be changed to Join on the event screen | 2026-12-11 |
| 16 | Demo mode | Wall shows in demo mode | store screenshots should show it | 2026-12-11 |
| 17 | Maybe on the wall | The card leaves and comes back 2 days before the start, then without Maybe; inside the last 2 days Maybe is not offered | no loophole | 2026-12-11 |
| 18 | Maybe on a group event | Records the answer only, no group chat; a member of the group chat can't answer Maybe (server) | joining the chat is the accept | 2026-12-11 |
| 19 | Maybe and older apps | `MAYBE` goes into `participations`; apps before 3.1.2 can't read it and lose their events sync until they update. Risk accepted by the user (update only partly forced: Android back skips, iOS Skip, desktop banner) | user | 2026-12-11 |
| 20 | Position | Pinned above the nav bar (not inside the chat list scroll view) | a scrolling list item gets ignored | 2026-12-11 |
| 21 | Maybe elsewhere | Also on the event detail screen (button) and in the participation overview (own Maybe group) | own answer must be changeable everywhere | 2026-12-11 |
| 22 | Store screenshots | Demo seed fills the wall with 3 cards, so it shows that there is more to scroll: open invites (Join / Maybe / Not interested) and one Maybe that came back for the final answer (user, 2026-12-12); own shot `09-antwortwand`; the other shots are taken first without the invites, because answering needs a server and the shots run against a dead URL (found 2026-12-12); listed as a big feature | user | 2026-12-11 |
| 23 | Maybe user added to the group chat by an admin | Becomes going (server rule: joined = going) | consistent everywhere | 2026-12-12 |
| 24 | Creator answers Maybe | Server refuses (400); client never offers it | the creator is always going | 2026-12-12 |
| 25 | Maybe on a full event | Not allowed (server 400 "Event is full" when full for that user; client hides the button); a going user may still switch to Maybe; an existing Maybe stays when the event fills up | no maybe for a spot that isn't there | 2026-12-12 |
| 26 | Events tab | No event invites on the wall there; only the event section is hidden, a later chat section can still show | the tab lists the same events already (user) | 2026-12-12 |
| 27 | Look | Own panel in the bottom bar's color; heading "Needs your attention" as a full-width strip in the primary color, fixed while the cards scroll, gone when nothing is open | the cards lay on the page without a visible start; a thin edge was hardly visible (user) | 2026-12-12 |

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
  in `events/domain/EventParticipation.kt` (user: no own file), used by the detail screen and the wall. Join after success starts a
  `dataSync` like the detail screen does.
- Strings: `event_join` ("Join", group events), `event_accept` ("I'm coming", events without a group),
  `event_not_interested`. New: Maybe button and the Maybe status label (en, then de/it at the end).
- Duplicate merged: `GlobalViewModel.badgeClock` (`C/app/GlobalViewModel.kt:79`) is replaced by the
  repository flow.
- Cross-feature import of `EventItem` in chat details is already to-do `arch-12`.

## Design
- **Rule** (`events/domain/EventParticipation.kt`): `Event.needsAnswerFrom(userId, nowMillis)` = user in
  `invitedUsers`, not the creator, own status neither ACCEPTED nor DISMISSED, not `isFullFor(userId)`,
  and for MAYBE only from 2 days before the start. Maybe is offered only before that point.
- **Live events** (`EventRepository.getNotEndedEventsFlow()`): the events table flow; after each
  emit it waits until the earliest end (`closeDate ?: startDate`) of the remaining events and emits
  again, so an ended event drops out at that moment. The badge count and the wall read it.
- **EventInvitesViewModel**: combines not-ended events, own user id (`SessionCache.authState`) and the
  chats (`ChatRepository.getAllChatsFlow`, chat `domain/`); cards = events that `needsAnswerFrom(ownId)`
  and are not `isJoinedBy`, soonest start first. Logged out = no cards. Actions: open (navigates to
  `Route.EventDetail`), join, decline. One answer per card at a time (answering ids in the state,
  buttons disabled). Errors go to `ErrorChannel` (popup), the card stays. It also wakes at the next
  "Maybe comes back" moment (same exact-timer idea as the events flow).
  - Join: event with a group chat → `joinEvent`, then `dataSync`; without → `setEventParticipation(ACCEPTED)`.
  - Maybe → `setEventParticipation(MAYBE)`; Decline → `setEventParticipation(DISMISSED)`.
  - The server answers with the event, the local row updates, the card leaves by itself.
- **UI**: `AnswerWall` (shared container: max height about half the window, scrolls inside, nothing
  drawn without content) holds `EventInvitesRoot` (Root + Screen + preview): `EventItem` cards, 2
  description lines and the buttons in the slot; tap on the card opens the event.
- **App.kt**: in the root `Scaffold` `bottomBar`, `AnswerWall { EventInvitesRoot() }` sits above `BottomAppBar`; shown when
  `navigationState.showNavBar` (route based), independent of the "more than one tab" check that
  hides the bar itself. The content padding grows with it, so the chat list's floating button sits
  above the wall.

## Compatibility + migration
- No Room change (the status is stored inside the event row's JSON list). New enum value `MAYBE`
  needs the server change first (server Todo.md); until then the server rejects it.
- Apps before 3.1.2 lose their events sync once a `MAYBE` entry appears (decision 19, risk accepted).
- Server contract built 2026-12-12 (server commit `9acf17e` on beta, API test passed, not deployed yet): `MAYBE` in `participations[].status`, set via `POST /events/participation`; 400 plain text for a group member ("You joined this event, leave the group chat first"), the creator ("You created this event, you are always going") and a full event ("Event is full"); `/events/join` or an admin adding the user to the group chat turns MAYBE into ACCEPTED; SEEN never overwrites MAYBE. Must be deployed before 3.1.2 ships.
- On the update, every open invite of a not-ended event shows at once (decided: all events, #9).

## Security + privacy
- No new endpoint. Join and answers go through the existing endpoints with their server checks
  (token identity, `canAccessEvent`, full check, group member can't dismiss).
- The wall only shows events already stored on the device.

## Steps
1. [x] Live events flow - `Event.kt` (`endMillis`), `EventRepository.kt`, `OfflineFirstEventRepository.kt`,
   `GlobalViewModel.kt` (badge reads the flow, `badgeClock` removed), test fake `FakeEventRepository.kt`.
2. [x] Wall ViewModel - `EventParticipation.kt` (`needsAnswerFrom`, `isJoinedBy`), `EventDetailViewModel.kt`,
   `invites/EventInvitesState.kt` (state + actions, project convention), `invites/EventInvitesViewModel.kt`.
3. [x] UI + wiring - `EventItem.kt` (slot), `sharedUi/answerwall/AnswerWall.kt`, `invites/EventInvites.kt`,
   `app/App.kt`, `di/Modules.kt` - risk: bottom bar layout on small screens, keyboard on tab screens.
4. [x] Maybe on the wall - `EventParticipation.kt` (`MAYBE`, comeback rule, icon / label), `values/strings.xml`,
   `EventInvitesState.kt`, `EventInvitesViewModel.kt` (timer, action), `EventInvites.kt` (button).
5. [x] Maybe on the event screen - `EventDetailState.kt`, `EventDetailViewModel.kt`, `EventDetailScreen.kt`,
   `EventParticipationOverview.kt`, other exhaustive `when`s the compile finds.
6. [x] Finish - de/it strings, README changelog line (`readme-changelog`), `todo/chat.md` + `todo/Todo.md`
   (`chat-3` keeps only the chat-message part), compile JVM + Android + iOS once - review. Server must be
   live with `MAYBE` before the release.

7. [x] 7a Store seed + capture - `storeassets/demo/seed_demo_data.py` (3 cards: two open invites and one come-back
   Maybe; the nine later events no longer count as open invites), `apply_demo_data.sh` (`WALL=0`),
   `capture_store_shots.py` (second seeding with the wall, shot `09-antwortwand` last), `HOW-TO-RECREATE.md`,
   `storeassets/listing/de.txt` (the wall as one of the big features) (user, 2026-12-11).
   7c [x] Look + events tab (#26, #27) - `AnswerWall.kt`, `EventInvites.kt`, `App.kt`, en/de/it strings; seen on the emulator.
   [ ] 7b Take the shots on the emulator, then the store image in `render_store_images.sh` (caption + callout,
   measured on the new shot).

## Done criteria + verification
- Compile `:composeApp:compileKotlinJvm`, `compileAndroidMain`, `compileKotlinIosSimulatorArm64`.
- On device, with a second account:
  - an invite shows as a card on every tab screen except the events, not in an open chat, game, map or event detail;
  - Join on a group event: card leaves, group chat appears in the list, screen stays;
  - Join on an event without a group / Not interested: card leaves, also on the second own device;
  - Maybe: card leaves, comes back 2 days before the start without the Maybe button; inside the last 2 days no Maybe;
  - Maybe on a group event: not added to the group chat;
  - an event that ends or gets full leaves the wall without a restart; the events badge drops ended events as before;
  - offline answer: card leaves at once, the answer goes out when the connection is back (offline queue, `offline-queue-plan.md`);
  - 6+ invites: wall stops at about half the screen and scrolls, chat list and floating button usable;
  - demo mode: wall shows (needs an open invite on the demo account for store screenshots).

## Open points
(none)
