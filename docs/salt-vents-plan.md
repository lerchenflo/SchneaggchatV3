# Vents in Salt! - Plan
Status: done, played on the emulator with a local server (going in, choosing a room, lid, pause). Decisions 1-4 by the user, 2026-12-24; details derived from them · Date: 2026-12-24 · Builds on `docs/free-movement-plan.md`

## Goal
The impostor can disappear into a vent and come out in another room.

## Scope / non-goals
- App + server. Snails and ghosts can't use vents. No other change to rules, map walls or tasks.

## Decisions
| # | Question | Decision | Date |
|---|---|---|---|
| 1 | Connections | two groups with 4 rooms each, mixed across the farm | user, 2026-12-24 |
| 2 | Hiding | up to 4 s inside; whoever has not chosen a vent by then comes out of a random one of the group | user, 2026-12-24 |
| 3 | Traces | whoever has the vent in sight sees the lid move, going in and coming out; the slime ends at the vent | user, 2026-12-24 |
| 4 | Limits | 15 s pause after coming out; lobby setting "Vents", on by default | user, 2026-12-24 |

Details that follow from it:
- Groups: rooms 1, 3, 5, 7 and rooms 2, 4, 6, 8 (numbers of the stations), one vent per room, not on a station and not in a doorway.
- Getting in: only on the tile of the vent, only while playing, not when out. Getting out at the same vent is a choice too, the random one is always another vent.
- Inside: nobody sees the impostor, who can only choose a vent (no salting, no report, no bell, no sabotage). They see the surroundings of the vent they went into.
- A meeting ends the stay, everybody is back at the start afterwards as always.
- An impostor who leaves the match inside is out as always.

## Design (contract of the server session, 2026-12-24)
- Lobby setting `vents`: Boolean, default true, resets ready.
- Map: a floor sign for each group, `V` and `W`. Without the setting they are not in the map.
- App -> server: `ventIn {}`, `ventOut { tile }`; the vent they went into is allowed too.
- Server -> app, only to the impostor: `vent { tile, until }` while inside, then `put` at the new vent and `ventAt { at }`. `ventAt` (nullable) also in `start`, `back` and `snapshot`; `snapshot.vent { tile, until }` for who is inside.
- Server -> app, to who has the tile in sight: `lid { tile }`, going in and coming out.
- A meeting ends the stay without a frame of its own.
- App: button "Into the vent" on a vent; inside a panel with the four rooms and the seconds left. Buttons instead of tapping on the map, so the surroundings stay in sight.

## Steps
1. Server: contract, rules, setting, tests.
2. App: frames, match, drawing of vents and lid, button "Vent", choice of the vent on the map with the 4 s, setting and rules texts (en, de, it).
3. Emulator with two impostors and watchers.

## Security + privacy
The server checks role, tile, pause and group. Nobody but the impostor learns who used a vent; `lid` has no player in it.

## Open points
None.
