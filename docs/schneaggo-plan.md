# Schneaggo - Plan
Status: in progress · Date: 2026-12-24 · To-do: `game-47`

## Goal
A new online card game in the style of the well-known "get rid of your cards" games: match color or sign, make the others draw, call out at your last card. Easy to learn, for 2 up to 50 players, with computer players.

## Scope / non-goals
- In: online game with lobby, bots, settings, chat, vote to kick, info text, join in place of a bot (`docs/join-running-game-plan.md`).
- Out: solo game without a connection, teams, high scores, tour step, doubting a +4, swapping hands with 7 and 0, UNO name, logo or card design (trademark of Mattel).

## Decisions
| # | Question | Decision | Why | Date |
|---|---|---|---|---|
| 1 | Name | Schneaggo, called out at the last card | user | 2026-12-24 |
| 2 | Stacking | Lobby setting, on by default. +2 on +2, +4 on +2 and +4, never +2 on +4. Who can't or doesn't add draws the sum and loses the turn | user | 2026-12-24 |
| 3 | Throwing in | Lobby setting, off by default. Exactly the same card (color and sign, no black cards), any time before the next move; play goes on after whoever threw it in | user | 2026-12-24 |
| 4 | End | The first without cards wins the round and gets points for the cards of the others. 1, 3 or 5 rounds, most points win | user | 2026-12-24 |
| 5 | Players | 2 to 50, bots included; see how it plays | user | 2026-12-24 |
| 6 | Last card | Button "Schneaggo!". Who forgets it can be caught by anybody until the next player has moved | user | 2026-12-24 |
| 7 | Penalty | Lobby setting 0 to 10 cards, default 2. 0 switches the button and the catching off | user | 2026-12-24 |
| 8 | +4 | Always playable, no doubting | user | 2026-12-24 |
| 9 | Drawing | One card, may be played at once if it fits, else the next player goes. Also allowed for who could play | user | 2026-12-24 |
| 10 | Schneagg cards | Four different black cards, one of each per deck, lobby setting, on by default (see "The deck") | user | 2026-12-24 |
| 11 | Playing a Schneagg card | Always, except on a running +2/+4 sum; the player picks the next color | user | 2026-12-24 |
| 12 | Last card of a hand | Any card; a last +2 or +4 still makes the next player draw before the points are counted, the same for "everybody draws" and "hunt" | user | 2026-12-24 |
| 13 | Other players | One scrolling row on top for every number of players, follows the turn, arrow for the direction | user | 2026-12-24 |
| 14 | Big hand | Sorted by color, one row up to about 10 cards, then two, then it scrolls sideways | user | 2026-12-24 |
| 15 | Card colors | Red, green, blue, pink (first orange, teal, purple, pink), the same in every theme, no extra sign for the color; +2 and +4 black, the +2 with its color in the frame and behind the signs; the four Schneagg cards gold | user, exception to "no fixed colors" | 2026-12-24 |
| 16 | Time for a move | Lobby setting 10 / 15 / 30 s, default 15. After 2 missed moves in a row the computer plays until the person is back | user | 2026-12-24 |
| 17 | Tour step | None, the info button in the lobby explains the game | user | 2026-12-24 |
| 18 | Server | The server session builds it after this plan is approved | user | 2026-12-24 |
| 19 | When | Start now | user | 2026-12-24 |

Proposed with the plan, approved by the user 2026-12-24:

| # | Question | Decision |
|---|---|---|
| P1 | Rounds, default | 3 (1 is the quick game for big groups) |
| P2 | Points | Number cards their number, colored special cards 20, black cards 50 |
| P3 | Decks | No draw pile: every card dealt or drawn is random, as likely as in the 112-card deck (108 without Schneagg cards), and never runs out (user, in the server session 2026-12-24; replaces one deck per 8 players) |
| P4 | Start | 7 cards each; the first open card is always a number. A drawn player begins, later the winner of the round |
| P5 | Two players | Reverse works like skip |
| P6 | A throw-in while a sum runs | Adds to the sum like a normal card |
| P7 | Whole hands passed on | Always to the left (next seat clockwise), whatever the direction is. Nobody has to call out for a hand they were given |
| P8 | Time runs out | The computer draws a card and passes; for who is away it plays normally and calls out |
| P9 | Bots | Usually call out and catch, but forget it now and then, so people have a chance. 2.5 s for every move (user, in the server session 2026-12-24) |

## The deck
112 cards, 108 without the Schneagg cards.

| Card | Per deck | Effect |
|---|---|---|
| 0 | 1 per color | - |
| 1 to 9 | 2 per color | - |
| Skip | 2 per color | The next player loses the turn |
| Reverse | 2 per color | The direction turns |
| +2 | 2 per color | The next player draws 2 or adds to it |
| Color wish | 4 | Pick the color |
| +4 | 4 | Pick the color, the next player draws 4 or adds a +4 |
| Schneagg: everybody draws | 1 | Everybody else draws 1 card |
| Schneagg: pass on | 1 | Everybody gives the whole hand to the left |
| Schneagg: jump | 1 | Pick who is next, everybody in between is skipped |
| Schneagg: hunt | 1 | The next player draws until the picked color comes, 10 cards at most, and loses the turn |

## Reuse
Live parts are in `composeApp/src/commonMain/kotlin/org/lerchenflo/schneaggchatv3mp/games/presentation/live` (`L`).

- `L/LiveRoundParts.kt:327` `LivePlayerStrip`: the row of players. It already follows whose turn it is; the card count goes in its `badge`.
- `L/cards/CardGameLayout.kt:42, :73` `CardGameLayout`, `CardPanel`: page and the panel to pick a color or player.
- `L/cards/CardHand.kt:168` `CardHandNote`: hint and "the computer plays for you".
- `L/cards/CardTable.kt:59` `cardTableColor`, `onCardTableColor`: the felt. `CardTable` itself has places for 5 seats at most and stays as it is.
- `L/LiveMatchEndParts.kt:96` `LiveMatchEnd`, `L/LiveTimer.kt:121` `LiveMoveTimer`, `L/LiveGameTitle.kt:35`.
- `L/LiveGameRules.kt`: info text, only a new entry.
- Settings `rounds`, `moveSeconds`, `botCount` have their texts and the bot slider already.
- Server, read only: `games/live/cards/CardMatch.kt` (steps, time limit, bots, away players). Today only the seat whose turn it is may move; catching and throwing in need more.

Extended for everybody: `CardHand` (`L/cards/CardHand.kt:65`) can lay its cards in two rows and scroll. Jass and Tarock have 16 cards at most and must look exactly as before.

New: Schneaggo's domain, frames, screen and the cards, drawn in code (no image files). Nothing of it is made generic, no other game needs it.

## Design
### Screen
Title with round and chat, player row with direction arrow, in the middle draw pile and played cards with the color to play and the running sum, then the "Schneaggo!" and "Caught!" buttons, below the own hand.

- A tap lifts a card, a second tap plays it, as in Jass. Or pull it out: straight up first, from half a card on it follows the finger anywhere; let go above the hand it is played and flies on from there. Black cards open the color panel first; "jump" then the list of players.
- The same card is in the deck several times, so every card has its own `id`.
- "Schneaggo!" can be pressed with two cards left on the own turn, or right after the card before the last was played.

### Contract (proposal; the server session decides and answers with what it built)
- Game id `SCHNEAGGO_LIVE`, 2 to 50 seats, one person is enough with bots.
- Settings: `rounds` 1/3/5, `moveSeconds` 10/15/30, `stacking` (true), `throwIn` (false), `schneaggCards` (true), `penaltyCards` "0" to "10" ("2"), `botCount`.
- Card: `id`, `color` (`ORANGE`, `TEAL`, `PURPLE`, `PINK`, null for black; the app shows them as red, green, blue, pink), `kind` (`NUMBER`, `SKIP`, `REVERSE`, `DRAW_TWO`, `WISH`, `DRAW_FOUR`, `ALL_DRAW`, `PASS_ON`, `JUMP`, `HUNT`), `number` only for `NUMBER`.
- `state`, to everybody: `step`, `round`, `rounds`, `phase` (`PLAYING`, `ROUND_DONE`, `MATCH_DONE`), `phaseEndsAt`, `seats` (`seat`, `userId`, `cardCount`, `points`, `goneSince`, `isAway`, `hasCalled`, `isCatchable`), `currentSeat`, `isClockwise`, `topCard`, `color`, `drawSum`, `lastMove` (`seat`, `kind` = `PLAYED`, `THROWN_IN`, `DREW`, `PASSED` or `CAUGHT`, `card`, `drawnCount`, `targetSeat`; for the animation), `roundWinnerSeat`, `roundPoints`.
- `hand`, only to its owner: `step`, `cards`, `playable` (ids), `throwable` (ids), `canDraw`, `canPass`, `canCall`.
- `userId` of a seat is never null, bots have their own id as in the other games with `botCount`.
- `matchEnd`: `places` with `userId`, `place`, `points`.
- App sends `play` {`step`, `cardId`, `color`?, `targetSeat`?}, `throwIn` {`step`, `cardId`}, `draw` {`step`}, `pass` {`step`}, `call`, `catch` {`seat`}, `back`.
- `call` and `catch` send a new `state` with the same `step`: the running move stays valid.
- With 50 seats a state is roughly 4 to 5 KB (estimate) and goes to everybody once per move. Drawing is one step, not one per card.

## Compatibility + migration
An app without the game shows it as "another game" that needs an update (`LiveGameId.ofWireId` gives null). A server without it does not offer it, so app and server can ship in any order. Nothing is stored, no migration.

## Security + privacy
- Other hands never leave the server, only their number of cards. A card somebody else draws is never named.
- The server checks every move: own seat from the connection, card in the hand, allowed now, seat to jump to exists, target of a catch really catchable.
- Two throw-ins or catches at the same moment: the first one at the server counts, the later one is refused without a message.
- Frames for catching and throwing in come outside the own turn: the usual limit per connection has to hold for them.

## Steps
App, at most 5 changed files each; one compile per bigger batch, not per step.

1. Server (server session): contract, rules, bots, tests - it answers with the fields it built
2. App: domain and frames - `SchneaggoMatch.kt`, `SchneaggoFrames.kt` (new), `SocketLiveGamesRepository.kt` (sending) - low risk
3. App: the cards - `SchneaggoCardFace.kt`, `SchneaggoColors.kt` (new) with previews - contrast check in every theme
4. App: big hand - `CardHand.kt` - risk: Jass and Tarock hands, compare their previews before and after
5. App: screen - `SchneaggoScreen.kt`, `SchneaggoTableView.kt`, `SchneaggoViewModel.kt`, `SchneaggoState.kt`, `SchneaggoPreviewData.kt` (new)
6. App: wiring, all at once because every `when` over the game id has to know it - `LiveGameId.kt`, `SocketLiveGamesRepository.kt` (receiving), `LiveGamesScreen.kt` (screen, chat), `Modules.kt`, `LiveScenery.kt`, `LiveGameTexts.kt`, `strings.xml`
7. App: panels, "Schneaggo!" and "Caught!" buttons, result - `SchneaggoPanels.kt` (new), `SchneaggoScreen.kt`, `strings.xml`
8. App: movement of played, drawn and passed cards, vibration when caught - `SchneaggoTableView.kt`, `SchneaggoScreen.kt`
9. App: info text - `LiveGameRules.kt`, `strings.xml`
10. German and Italian texts, changelog, to-do; Vori later with the skill

Rollback: revert the commit of the step. Without step 6 the game can't be opened.

## Done criteria + verification
- Server tests: every card, stacking, throwing in, catching, 2 and 50 players, a match of bots to its end.
- Compile for desktop and Android; iOS on a Mac.
- Played on phone and emulator: 2 people, 2 people with bots, 50 seats with bots; upright, sideways, light and dark; a hand of 30 cards; leaving and coming back.

## Open points
None.
