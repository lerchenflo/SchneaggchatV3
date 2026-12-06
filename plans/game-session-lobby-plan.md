# Notes: Game Sessions, Lobby and Live Socket (reusable for all games)

**Status:** notes and requirements only, not a detailed spec. The agent with project scope plans the implementation. First game that uses this: Schneagg.io (see `plans/schneagg-io-game-plan.md`).

---

## 1. Goal

A generic system to **pick a game, invite online players, form teams, start together, play, spectate, and finish with scores** that go to the game's highscore table. It must work for **multiple games**, not just Schneagg.io, so session handling is separated from the game rules.

---

## 2. User Flow

### Phase 1: Choose game and invite

- A screen with the list of available games (icon, name, min/max players, team support, rough duration).
- The host selects a game and sees **currently online players**, and can **invite** them. Invited players get a live invite (and the invite also reaches them when the app is in the background, see open questions).
- Invited or joined players can **suggest another game**. The suggestion is visible to everyone in the lobby. (Decision open: host decides, or players vote.)

### Phase 2: Lobby / setup (game is fixed)

- Once the game is fixed, the lobby shows the **players and the game settings** (the game defines its own settings, for Schneagg.io the create menu from the game plan).
- **Live view for everyone:** all joined players see the selected game and its settings **live while the host edits them**. Only the host can change settings; everyone else sees the same screen read-only, with changes appearing instantly (a changed setting is briefly highlighted). Players who join late get the full current state first.
- **Teams:** players can join teams **only if the game supports teams and the host allows it**. Team changes are also live for everyone. Host can also assign or shuffle teams.
- **Ready button:** every player has a **Ready** toggle. Everyone sees who is ready (checkmark next to the name) and a counter like "3/4 ready". The host's start button becomes active when everyone is ready. See section 3.
- **Spectate settings** are part of the setup (see section 5).
- Host can kick players, change settings, and start.
- **Host starts the game**: a short countdown, then **every player is placed at their start position** (the game decides the positions, e.g. slices and edge spawns for Schneagg.io).

### Phase 3: Game runs

- The normal game continues over the live socket.
- **Dead or eliminated players** can pick any player from a **bar at the bottom of the screen** to watch, or **look freely at the map**, depending on the spectate setting.

### Phase 4: End

- The game reports the results to the session layer.
- **Scores are sent to the game-specific highscore table, which is already implemented.** The session layer only calls the existing highscore service with the game id and results. (Note: nothing new to build for the table itself.)
- Result screen, then **back to the lobby** for "play again" with the same group (host can pick another game). A result card can be posted to the group chat.

---

## 3. Live Lobby Sync and Ready

### 3.1 Live settings: send the full lobby state

- The **server holds the lobby state** (game, settings, teams, ready flags, players, spectate settings) as the single source of truth. Only the host can change settings, so there are no edit conflicts.
- The host's change goes to the server, which **validates it against the game's settings schema** and then **sends the complete lobby state to every player in the session**.
- **No deltas for the lobby.** The whole lobby state is tiny (a few hundred bytes up to about 1–2 KB), and changes are rare, so sending everything every time costs almost nothing and avoids delta logic.
- Because it is always the full state, **late joiners and reconnecting players get exactly the same message** as everybody else. No special snapshot or catch-up step.
- Messages arrive in order over the socket, so a simple **version counter** is enough to drop stale messages (for example after a reconnect).
- The client **compares the new state with the previous one** to highlight what changed.
- The same mechanism covers: selected game, settings, team assignment, player list, spectate settings, game suggestions, ready flags.
- If the host changes the game, the settings screen of all players switches to the new game's settings with the defaults.

### 3.2 Ready button

- Each player (not the host's start action) has a **Ready** toggle. Bots count as always ready.
- The host sees the ready count and can start when **all are ready**. Optionally the host can start anyway (not-ready players are kicked or become spectators), see open questions.
- **Ready resets when something important changes**: game, team assignment, map or mode. Cosmetic changes don't reset it. This prevents surprises like switching settings after everyone clicked ready.
- **Start countdown:** after the host presses start there is a short countdown (about 3–5 s). During the countdown, settings are locked. If someone un-readies or leaves, the countdown is cancelled.
- Players who have not become ready for a long time can be highlighted for the host (or auto-kicked after a timeout).

---

## 4. Session Lifecycle (generic)

```
CREATED (host picked a game) → LOBBY → STARTING (countdown) → RUNNING → ENDED → LOBBY (rematch) or CLOSED
```

- A session has: id, host, game id, settings, players, teams, ready flags, spectators, state.
- **Host leaves:** either host migrates to another player or the session closes. (Decision open.)
- **Disconnect:** a player can reconnect to a running game. If they don't come back, the game decides what happens (bot takes over, or they are eliminated).
- Idle sessions and old invites **expire** automatically.
- Everything session related is kept **in memory** on the server. Only results are persisted (highscores, optionally telemetry).

---

## 5. Spectating

Settings for the host in the lobby:

| Setting | Behavior |
|---|---|
| **Off** | Dead players just see the scoreboard |
| **Teammates only** | Watch teammates (and share their view) |
| **All players** | Pick anyone from the bottom bar |
| **Free map look** | Move the camera freely over the map |

- The bottom bar shows all (or allowed) players, with team colors and alive status.
- **Info leak warning:** with fog of war, watching other players or looking freely at the whole map lets dead players **tell their teammates where enemies are**. Suggested rules: spectators of *other* teams only see through the vision of the player they watch, free look is limited to what the own team can see, or the spectator stream has a delay of several seconds. Decide with the game plan.
- Friends who are not playing could join as **pure spectators** later (open question).

---

## 6. Server Architecture

### 6.1 Second socket connection for live games

- The server needs a **second, separate WebSocket endpoint** just for live games and sessions.
- The existing socket stays untouched. Live games have very different traffic (many small messages 15–20 times per second) and different lifecycle needs.
- All users in a session get **live updates over this socket**: lobby state, ready states, invites, teams, countdown, game state, spectator info, results.

### 6.2 Reusable and game-independent

- The socket and the session layer know **nothing about specific game rules**. A game plugs in through a small interface, roughly:
  - game id, name, min/max players, supports teams, settings schema
  - `onStart(players, teams, settings)` → creates the game instance and start positions
  - `onInput(player, message)`
  - `tick()` (the game's own loop, if it has one)
  - state for a given player (so games can filter, e.g. Schneagg.io vision)
  - `onEnd()` → results for the highscore table
- **One message envelope** for everything: `{ sessionId, type, payload }`. Session messages (lobby state, invites, ready, teams, start, end) are generic. Game messages are opaque payloads that the session layer just routes to the game.
- **Game state: each game decides.** The session layer does not care what is inside a game message:
  - **Small games** (like Stack) can send the **full game state** every time.
  - **Large games** (like Schneagg.io, see section 8) send **only what changed**, filtered per player.
- **Settings schema:** each game describes its settings (type, options, defaults, which ones reset ready), so the generic lobby screen can show and live-sync them without game-specific UI code. Games can still add custom UI.
- Same idea on the **client (KMP)**: a generic session/lobby feature plus small game plugins that provide the game screen, settings and rules module.

### 6.3 Separated and removable

- **Own module/package** on the server, with its own socket endpoint, config and tests, as separated from the other code as possible.
- Dependencies **only through narrow interfaces**: authentication (validate the same login token on connect), user identity (name, avatar), online presence, and the existing highscore service. Nothing in the rest of the backend should import from the game module.
- **Goal: if nobody uses it, it can be deleted** by removing the module and the one line that registers its endpoint. No database migrations, no changes to other data models.
- Same for the client: separate module that can be removed from the app.
- Option for later: run it as **its own container** (like the push backends) if it grows or needs separate resources. Not required at the start.

### 6.4 Performance and safety notes

- One tick loop per running session, with limits for **max sessions, max players per session, and message rate per client**.
- Lobby traffic is tiny and rare, so sending the full lobby state costs almost nothing compared to the game traffic.
- Server-authoritative games: the server validates every input and every host action (only the host may change settings or start). Per-player filtered state (not one broadcast for everybody) is needed for fog of war.
- Protocol and game **version** in the handshake, so players with incompatible app versions can't join.

---

## 7. Online Players and Invites

- The invite list needs a source for **who is online**. Either the live socket itself reports presence (users connect when the app is open), or the existing socket/presence feature is used. (Open question, see below.)
- Invites arrive **live over the socket**. For users who are online but not looking at the games screen, a banner or notification is needed.
- Invites **expire** after some time and can be accepted or declined.
- The lobby shows who joined, who declined, who is still invited and who is ready.

---

## 8. Notes for the Schneagg.io Game

- Schneagg.io registers itself as the first game: settings schema = the create menu from its plan, supports teams, 2–8 players, start positions = slices and edge spawns.
- The match flow in the game plan (lobby, 5 s protection, round) maps onto the generic session states: the **game plan's lobby is replaced by this session lobby**, including the live settings view and the ready button.
- Settings that change the map (player count, map size, theme) reset ready.
- **In-game state uses changes only, not the full state.** The map can have about 12,000 tiles, and sending all of it 15–20 times per second to 8 players would be roughly 2 MB per second from the server. Instead the server sends only changed tiles and visible snails per player (this also fits the fog of war), and the client builds the map from the seed.
- Match results (winner, team scores, kills) go to the Schneagg.io highscore table through the session end step.
- Map size telemetry stays in the game module, not in the session layer.

---

## 9. Open Questions and Things to Check

1. **Online presence:** where does "online" come from, and do users need a way to hide or set "busy / do not disturb"?
2. **Invites to offline users:** only online players, or also group members who get a push notification (existing FCM backend)?
3. **Who can be invited:** everyone, friends only, or members of a group? Should a group chat have a "Start game" button that creates a session for that group?
4. **Game suggestions:** host decides, or a vote?
5. **Late join:** can players join a running game, and can non-players join as spectators?
6. **Host leaves:** migrate host or end the session?
7. **Reconnect and AFK:** time limit to come back, bot takeover or elimination?
8. **Rematch:** one tap "play again" with the same players and settings?
9. **Spectator info leak:** which of the options in section 5 do we want?
10. **When does the socket connect:** always while the app is open (needed for live invites) or only on the games screen?
11. **Where the game server runs:** home server or a VPS? Live games are sensitive to latency and short connection drops, and a proxy in front of the socket (like Cloudflare) needs sensible timeouts for WebSockets.
12. **Existing Stack game:** should it also use sessions (even solo), so every game works the same way and shares the highscore flow?
13. **Lobby chat:** quick reactions or a small chat inside the lobby, or is the group chat enough?
14. **Kick, report, block:** what moderation tools does the host need?
15. **Game list metadata:** who maintains it (hard coded in the app, or sent by the server so new games can be added without an app update)?
16. **Testing:** a headless bot client for load tests and for testing a game with fake players.
17. **Ready rules:** which setting changes reset ready, can the host force start with not-ready players (kick them or make them spectators), and is there a timeout for players who never press ready?
18. **Host-only vs shared editing:** is read-only for everyone except the host right, or should players be able to propose a setting change that the host accepts with one tap (like the game suggestions)?
