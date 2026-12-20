# Event pins on the map and one event sheet - Plan
Status: built, look approved by the user in the app, device tests open · Date: 2026-12-20

## Goal
Event pins on the Schneaggmap look friendlier and say more at a glance; a tap no longer leaves the map.
Mock-up (private): https://claude.ai/artifact/ATRMLn5A8GPe8t4cEJSWbF

## Decisions (user, 2026-12-20)
| Question | Decision |
|---|---|
| Pin look | Rounded tile in a fixed color per category with the white category icon; 17 categories share 8 colors |
| How soon | Time tag on the pin in words (9 d, tomorrow, 3 h, now); amber in the last 24 hours, green while running |
| Not joined | Same size and visibility as joined, only without the tick: the user should join or dismiss |
| Maybe | Own look: white tile, dashed edge and icon in the category color, "?" badge (Claude's pick) |
| Not interested | Shown again at 25 % (today hidden from the map) |
| Event list and event screen | Category icon on the category color too, instead of the theme's green |
| Event group picture | Same category color instead of the creator's theme; only new events, existing pictures stay |
| Tap | One bottom sheet for an event everywhere (map, route planner, list, chat links, group chat, answer wall, notifications); replaces the short map sheet and the full event screen of 2026-11-08 |
| Opening | Half height: what, when, how far, who, main button. Pulled up: all details, Maybe and "Not interested" at the bottom. Opening it counts as seen |
| Back from the chat or map | The screen below the sheet, not the event again |
| Files | No new code files: everything lives in the existing ones |
| Buttons | Only the shared `NormalButton` (user: few shared components, one button everywhere) |

## Why a sheet is fine again
The edit popup was a ModalBottomSheet until 2026-08-27 (1fc94318): rebuilt on the way back from the map's
location picker it stayed visible but ignored taps. The cause was never proven. So:
- every navigation to another screen closes open sheets first, on all tabs (`NavigationState.closePopups`)
- on the Schneaggmap a pin does nothing while a location is being picked; creating and editing stays its own popup (Dialog)
- still close to the old situation, needs a test: a notification tap opens the events tab and the sheet right after each other

## Steps
1. [x] Category colors, pin drawing, group picture, list and event screen: `EventCategory.kt`, `EventMarker.kt`, `EventTypeBitmap.kt`, `EventItem.kt`, `EventDetailScreen.kt`
2. [x] Use the new pin: `EventMarker.kt`, `MapContentLayers.kt`, the previews in chat details, event detail and edit popup
3. [x] Data: own answer per event instead of `joinedEventIds`, dismissed events at 25 %, ended events gone without waiting for the server: `MapLayersSource.kt`, `MapLayersData.kt`
4. [x] Time tag: `timeUntilText` in `LeadTimeText.kt`, `rememberNowMillis` in `DateFormatter.kt`, drawing in `EventMarker.kt`
5. [x] One event sheet: `EventDetailScreen.kt`, `Route.EventDetail` as bottom sheet, `closePopups` in `NavigationState.kt`
6. [ ] Done: German and Italian texts, changelog, compile (desktop, Android, iOS). Open: tour step (ask), device test

## Verification
Compile once at the end. On Android and iPhone: every pin state in a light and a dark theme, Night city style,
pin -> sheet -> pull up -> chat or map -> back -> tap a pin again, notification tap on an event (app closed and open),
pick a location with event pins around.

## Open points
- Night city style draws letters instead of pins: does it get the Maybe, dismissed and time tag look too?
