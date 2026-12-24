# Join a running online game - Plan
Status: approved · Date: 2026-12-24 · To-do: `game-45`

## Goal
Whoever opens an online game that is already running can only watch today, and is left out again when the players start a rematch. With a tap on "Join" they take over a computer player and play on for it under their own name, or play along from the next match on.

## Scope / non-goals
- In: all 15 online games with computer players: Schneagg.io, Jass, Tarock, Schneaggman, Schneaggguess, Word Guess, Odd One Out, Swipe, Yatzi, Boom Grid, Blockfall, Stack Tower, chess, Tic Tac Toe, Four in a Row.
- Out: Undercover, Who wrote it? and Salt! (no computer players), new seats in a running match, choosing the computer player, high scores.
- Unchanged: a player who lost the connection or left comes back to their own seat; `respawn` = `BOT` in Schneagg.io.

## Decisions
| # | Question | Decision | Why | Date |
|---|---|---|---|---|
| 1 | Who may join | Lobby setting: nobody / viewers who have not played in this match (default) / everybody who watches | user: who was thrown out was just bad, but the host can choose | 2026-12-24 |
| 2 | Which computer player | The middle one of the ranking of those still in | user | 2026-12-24 |
| 3 | Teams | First the team with the fewest people, then its middle computer player | user | 2026-12-24 |
| 4 | When | From the next round in Schneaggguess, Word Guess, Odd One Out and Swipe, else at once | user: viewers know more than players in a running round | 2026-12-24 |
| 5 | Games without computer players | No Join button | user | 2026-12-24 |
| 6 | What goes over | Seat, points, cards, land, team and turn of the computer player | user: "continue playing for this bot as your user" | 2026-12-24 |
| 7 | High scores | Nothing to do, matches with computer players don't count today | found in `RunningMatch` | 2026-12-24 |
| 8 | Next match | Whoever is in the session can play the next match, no matter if they came to watch or to play. Not by itself: they get a Join button on the result, before the next match starts | user | 2026-12-24 |

## Reuse
- `LiveGamesScreen.kt` (where the running game is shown): the bar with the button goes below the match, once for all games. No game screen changes.
- Settings screen: draws every setting the server sends; only the texts are new (`LiveGameTexts.kt`).
- `welcome.features`, as for `voteKick`: without the feature there is no button.
- `NormalButton`, `LiveWatchingNote` stay as they are.
- Server: `BotIds`, `BotDriver`, `Presence.back`, `LiveGame.onArrive` (full state for everybody after a change), the seat change of Schneagg.io's `BOT_TAKEN`.

## Design
### Behaviour
- The button shows while a match runs, the setting allows it for this user and a computer player is still in the game. Else there is none.
- A tap in a game of decision 4: the bar says "You play from the next round on", a second tap takes it back. If no computer player is left by then, the user keeps watching and is told so.
- The computer player's name is replaced by the user's in the ranking, the seats and the result.
- Two taps at the same moment: each gets another computer player, or the later one the message that none is left.
- Whoever has joined is a player of the lobby from then on, also in the next match, and counts for the vote to kick.
- Whoever joins, leaves and comes back has played in this match: they get their seat back like everybody.
- On the result everybody who watched has "Join" where the players have "Play again". A tap makes them a player who is ready for the rematch; it also works while the countdown of the rematch runs. Nobody waits for a viewer who does not tap, they go on watching.
- This button is there in all 18 games and does not depend on the setting of decision 1, which is only for a running match. Without a free seat a computer player makes room; if people have all the seats, the button is off and says so.
- In the lobby nothing changes: there a viewer already switches to playing.
- In the middle of a computer player's turn the user gets the rest of its time, at least 10 seconds.

### Contract (proposal, the server session decides and answers with what it built)
- Feature `joinMatch` in `welcome`.
- Setting `joinRunning`: `NOBODY`, `NEW_VIEWERS` (default), `EVERYONE`; can be changed without resetting ready. Only in games with computer players.
- App sends `joinMatch` { `join`: Boolean }, false takes a waiting join back.
- After a match (`ENDED`) and in the countdown of the rematch the same `joinMatch` makes a viewer a player who wants the rematch. Today `rematch` refuses viewers and `startRematch` leaves them out.
- App reads, for its own user: whether joining is possible right now, and whether it waits for the next round.
- After a takeover every app gets the lobby (role `PLAYER`) and the full state of the match again, with the user id in place of the computer player's.

## Compatibility + migration
Released 3.1.2 has no online games. 3.1.3 beta builds without the feature never send it and get the full state like after a reconnect. Nothing is stored.

## Security + privacy
The server checks everything again: member of this lobby, watches, setting, a free computer player. The user id comes from the connection only. Hidden cards of the seat are sent only to who has it now.

## Steps
1. Server (server session): contract, setting, takeover in the engine, then the games one after the other, tests
2. App: frames, repository, lobby fields - `LiveServerFrame.kt`, `LiveClientFrame.kt`, `LiveLobbyMappers.kt`, `SocketLiveGamesRepository.kt`, `LiveGamesRepository.kt`, `LiveLobby.kt` - compile
3. App: bar with button and preview, setting texts - `LiveGamesScreen.kt`, `LiveMatchEndParts.kt` (button on the result), `LiveGamesState.kt`, `LiveGamesViewModel.kt`, `LiveGameTexts.kt`, `strings.xml` - compile, contrast check
4. App: check every game that remembers who the own player is (15 view models), fix what does not follow the change - at most 5 files per step
5. German and Italian texts, to-do, Vori later with the skill

Rollback: revert the step's commit; without the feature in `welcome` the button never shows.

## Done criteria + verification
- Server tests: takeover in each of the 15 games, decisions 1 to 4, two joins at once, no computer player left, a viewer who joins the rematch, one who does not.
- With phone and emulator: join Schneagg.io, Jass, Schneaggguess and chess in the middle of a match and play it to the end; watch a match and join the rematch.

## Open points
None.
