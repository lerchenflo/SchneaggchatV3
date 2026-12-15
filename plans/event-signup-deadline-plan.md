# Event sign-up deadline (Anmeldeschluss) - Plan
Status: in progress · Date: 2026-12-12

## Goal
The host can close sign-up for an event before it starts. Until then invitees decide (the answer wall
asks them); after it only the people who are going and the creator still see the event. Maybes are
resolved at the deadline.

## Scope / non-goals
- In: optional deadline per event, hidden event for everyone not going after it, Maybe resolution,
  2 pushes on existing push types, wall timing. Client + server. Release 3.1.2, server and clients
  updated together (user, 2026-12-12).
- Not now: new push types, backward compatibility for pushes, host nudge, waiting list.

## Decisions
| # | Question | Decision | Why | Date |
|---|---|---|---|---|
| 1 | Field | New optional `signupDeadline` (epoch millis, null = none); `closeDate` stays the event's end | renaming `closeDate` breaks released apps | 2026-12-12 |
| 2 | Allowed time | Before the start; the host can set, move or remove it any time | user | 2026-12-12 |
| 3 | After the deadline | Only going users + creator see the event (server access rule, also public / friends-only events); joining and Maybe are closed, stepping out stays possible | user | 2026-12-12 |
| 4 | At the deadline | Going stay; Maybes become going in the order they answered until `maxUsers` is reached, the rest become Not interested; no answer (none or SEEN) becomes Not interested | user: accepted people first, then earliest Maybe | 2026-12-12 |
| 5 | Maybe → going on a group event | The server also adds them to the event's group chat | going = member everywhere (answer wall decision 23) | 2026-12-12 |
| 6 | Deadline moved later after it passed | The event is open again until the new deadline; answers already resolved stay | user: access comes back | 2026-12-12 |
| 7 | Hiding on the device | The app hides the event exactly at the deadline (exact timer); the server's sync removes it | no joinable event that the server refuses | 2026-12-12 |
| 8 | Answer wall | With a deadline a Maybe card comes back 2 days before the deadline instead of the start; no Maybe inside that window; after the deadline no card | same rule, earlier moment | 2026-12-12 |
| 9 | Push before | 1 day before the deadline to everyone still open (no answer, SEEN, Maybe); none when the deadline is set less than a day ahead | user | 2026-12-12 |
| 10 | Push after | To the resolved Maybes only: "you're going" or "not on the list" | user | 2026-12-12 |
| 11 | Push types | Reuse: event reminder push + field `signupDeadline`; event update push + change kinds `SIGNED_UP` and `NOT_SIGNED_UP`. No backward compatibility for pushes | user | 2026-12-12 |
| 12 | Tour step | None | optional field next to start / end | 2026-12-12 |

## Reuse
- `closeDate` path: entity, mappers, DTOs, `EventRepository.upsertEvent` parameter, optional picker in
  `EventEditPopup` (`hasCloseDate` switch, `C/events/presentation/uielements/EventEditPopup.kt:183`).
- Exact-timer flow (`OfflineFirstEventRepository.getNotEndedEventsFlow`): the same idea hides events at
  their deadline.
- `Event.maybeEndsAt` / `canAnswerMaybe` / `needsAnswerFrom` (`C/events/domain/EventParticipation.kt`):
  get the deadline, so wall, detail screen and ViewModel follow without extra code.
- Pushes: `DecodedNotification.EventReminder`, `EventUpdate` + `EventUpdateChange`, tap handling,
  iOS `NotificationService.swift` cases - all exist.

## Design
- **Model**: `Event.signupDeadline: Long?`; `Event.isSignupClosed(nowMillis)`; `maybeEndsAt()` =
  (`signupDeadline ?: startDate`) - 2 days; `needsAnswerFrom` is false once sign-up is closed.
- **Visibility**: `Event.isVisibleTo(userId, nowMillis)` = no deadline passed, or creator, or going.
  The repository's event flows drop invisible events and wake at the next deadline, so every screen
  (events, map, wall, badge) hides them at the same moment.
- **Edit popup**: optional "Sign-up ends" date + time under start / end; must be before the start
  (error text, save disabled).
- **Detail screen / card**: shows the deadline; after it no Join / Maybe button, "Not interested" stays.
- **Pushes** (client reads): event reminder payload with `signupDeadline` set → "Sign-up for X ends
  on <date>. Are you coming?" (fits open invites and Maybes); event update payload with `SIGNED_UP` → "You got a
  place, you're going!" (no group chat hint, the push doesn't say whether there is a group), `NOT_SIGNED_UP` → "X is full, you're not on the list".

## Server contract (to hand over, server designs its side)
- Event response and upsert request: `signupDeadline` (epoch millis or null). Refuse a deadline at or after
  the start with 400.
- Access after the deadline: creator + ACCEPTED only (sync removes the event for others); join, ACCEPTED
  and MAYBE refused with 400 "Sign-up is closed"; DISMISSED allowed.
- Resolution at the deadline as in decision 4 + 5, then event update push `SIGNED_UP` / `NOT_SIGNED_UP`
  to the former Maybes (same payload shape as today, `changes` holds the new name) and the usual
  `EventChange` socket message.
- Reminder push 1 day before the deadline (decision 9): the event reminder payload + `signupDeadline`.
- Moving the deadline later re-opens the event with the normal access rules.

- Server contract agreed 2026-12-12 (server builds it after plan approval there): `signupDeadline` in response
  and upsert (missing or null = no deadline, user 2026-12-12); unresolved Maybes keep access until the resolution job ran; deadline >= start → 400 "Sign-up deadline must be before the start";
  a past deadline is allowed and closes sign-up at once; after it join / ACCEPTED / MAYBE → 400 "Sign-up is closed",
  DISMISSED and SEEN stay allowed, an admin add to the group chat still makes someone going; resolution job within
  ~1 minute after the deadline; event change alert with `changes` `SIGNED_UP` / `NOT_SIGNED_UP`; event reminder push
  with `signupDeadline` set (null on start reminders), `leadMinutes` 1440, to open invitees and every Maybe.

## Compatibility + migration
- Apps before 3.1.2 ignore `signupDeadline`. The new app always sends it (null = no deadline), an older
  one leaves the field out, which also means no deadline: an edit in an app before 3.1.2 removes it (user,
  2026-12-12, old apps are cut off). Pushes: no compatibility (decision 11).
- Room: new column, destructive migration + full re-sync as always.

## Security + privacy
- Access after the deadline is enforced on the server; the client only hides earlier. Nobody else sees
  who was resolved beyond the participation list that is visible today.

## Steps
0. [x] Server handover: contract sent to the server session (2026-12-12). Reply 2026-12-12: built as agreed,
   API test passes, commits on the server's beta branch (must go live with or before 3.1.2). New on the server:
   no 1-day reminder for members of the event's group chat (they count as going); `eventchange` frames follow
   the access rule (after the deadline only creator + going, plus everyone who saw it before on an edit, plus
   the former Maybes at the resolution); push data has `signupDeadline` "" on start reminders (app reads it as
   null); the iOS APNs fallback text is generic, the extension renders `SIGNED_UP` / `NOT_SIGNED_UP` / the
   sign-up reminder itself. No app change needed.
1. [x] Field - `Event.kt`, `EventEntity.kt`, `EventEntityMapper.kt`, `Database.kt` (version 113),
   `datasource/network/dto/EventNetworkDtos.kt` (event response).
2. [x] Sending it - `events/data/remote/dto/EventNetworkDtos.kt` (event request), `EventResponseMapper.kt`,
   `EventRepository.kt`, `OfflineFirstEventRepository.kt` (upsert parameter), `FakeEventRepository.kt`.
3. [x] 3a Rules + hiding - `Event.kt` (`evaluateOverTime`, the shared exact timer, also used by the
   not-ended flow and the answer wall; user: no own file), `EventParticipation.kt`, `OfflineFirstEventRepository.kt`,
   `EventInvitesViewModel.kt`.
   [x] 3b Editing - `EventsViewModel.kt` (passes it on save), `EventEditPopup.kt` (switch + picker), `values/strings.xml`.
4. [x] 4a Showing it - `EventDetailScreen.kt`, `EventItem.kt`, `values/strings.xml`.
   [x] 4b Pushes shared + Android - `PayloadDecoder.kt`, `EventUpdateChange.kt`, `NotificationContentResolver.kt`,
   `EventNotificationContent.kt`, `values/strings.xml`.
5. [x] Reminder over the socket - `SocketConnectionMessage.kt` (`signupDeadline` in `EventReminder`); pushes iOS - `NotificationPayload.swift`, `NotificationService.swift`, `NotificationStrings.swift`
   (en/de/it; the Vori table only through `vori-translator`).
6. [x] Finish - de/it strings, changelog, compile JVM + Android + iOS (OK, 2026-12-12), then answer wall step 7
   (store shots, `plans/answer-wall-plan.md`).

## Done criteria + verification
- Compile on all 3 platforms; server API test.
- On device with 2 accounts (short deadline, e.g. 5 minutes):
  - edit popup refuses a deadline after the start;
  - a Maybe card comes back 2 days before the deadline (set the deadline 2 days + few minutes ahead);
  - at the deadline the event disappears for a declined / unanswered user at once, stays for going + creator;
  - Maybes become going up to `maxUsers` (earliest first), group event: in the chat; the rest declined; both
    get the matching push;
  - 1-day push arrives for open invitees; join after the deadline shows the server's error;
  - moving the deadline later brings the event back.

## Open points
(none)
