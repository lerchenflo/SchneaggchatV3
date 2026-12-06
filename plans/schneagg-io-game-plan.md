# Feature Plan: Schneagg.io (Live Multiplayer Game)

## Goal

A simple, addictive live multiplayer game inside a group chat. It keeps the core of paper.io: every player is a snail 🐌 that claims territory by leaving a slime trail and closing loops. On top of that it is a **team battle royale**: a Fortnite-style zone pulls everyone toward the center from the first seconds, so the fun starts immediately and nobody waits around collecting points. Switch the zone off and the same game becomes **Classic Territory**, a relaxed paper.io-style mode. The map is split into Catan-style **regions** that are placed fairly and give points, and terrain changes what you can see.

**Guiding principles:**
- **Fun from second one:** no calm phase, no shop, no waiting. The zone starts moving almost immediately.
- Simple UI: players and points top left, held extra top right, kill feed bottom left
- Short rounds (about 3 minutes) that make you want "one more round"
- **Teams are the default.** Spawns, terrain and distances are exactly fair for every team
- The base paper.io drawing stays the core of the game; everything else supports it
- The chat is the stage: matches start, end and get talked about in the group
- The server decides everything; the client only sends input and draws
- No sound for now: haptics and visuals do the job sound would do

---

## 1. Match Flow

```
Lobby (15 s) → Spawn protection (5 s) → Round with zone (about 3 min) → Result card in chat
```

1. Someone taps **"Start match"** in a group and picks settings in the create menu (section 2). A lobby message appears in the chat and others can join for 15 seconds.
2. Empty slots are filled with bots, so a match works with 2 to 8 players. The map is generated for the final player count (section 5).
3. Every team spawns at the **edge** of the map in neighboring slices. Everyone is **protected for the first 5 seconds**, then the round is live.
4. Leaving your own land draws a **slime trail**. Getting back to your own or a teammate's land closes the loop and claims everything inside it.
5. If an enemy crosses your trail while you're outside your land, you're out.
6. The **zone closes in from early on** and pushes all teams toward the center (section 6). Land outside the zone is frozen but still counts for points.
7. The round ends when **one team is left alive**, or when the timer runs out. Then the team with the highest score wins.
8. A result card is posted to the chat: *"🐌 Team Blue won 2v2 (score 31, 4 kills)"*.

**With the zone off (Classic Territory):** the same flow, but nobody is pushed together. Respawn is on by default, so the round always runs until the timer ends, and the highest score wins (section 6.1).

**Optional: best of 3.** With "Rounds: best of 3", the first team to win 2 rounds wins the match. A short 5-second break (just a scoreboard, no shop) sits between rounds.

**Why it's addictive:** every trip outside your land is a gamble between greed and safety, the zone keeps everyone moving toward each other, the center forces fights, and you play with and against your friends.

---

## 2. Create Menu (Match Settings)

Good defaults, so most groups just tap "Start".

| Setting | Options | Default |
|---|---|---|
| **Mode** | Teams / Solo | Teams |
| **Teams** | Auto / 2 / 3 / 4 teams | Auto (balanced by player count) |
| **Team assignment** | Random / Pick in lobby | Random |
| **Zone** | Shrink to center and stop / Close completely / **Off (Classic Territory)** | Shrink to center and stop |
| **Round length** | 2 / 3 / 4 / 5 min | 3 min (5 min with zone Off) |
| **Rounds** | 1 / Best of 3 | 1 |
| **Respawn** | Off / Free respawn / Teammate revive (later) | Off (Free respawn when zone is Off) |
| **Fog of war** | On / Off | On |
| **Extras** | On / Off | On |
| **Map** | Random theme / specific theme / group map | Random theme |
| **Map size** | Auto / Small / Large | Auto (see section 7) |
| **Fill with bots** | On / Off | On |

When the zone is switched to **Off**, the menu pre-selects the Classic Territory defaults (Free respawn, 5 min), and the player can still change every setting.

The lobby message in the chat shows the settings, e.g. *"🐌 Flo started a match: 2v2, zone stops at center, 3 min. Join!"* or *"🐌 Flo started Classic Territory: 2v2, 5 min. Join!"*

---

## 3. Team Mode (default)

### 3.1 Team Setup

- Team sizes **2v2 up to 4v4**, plus **3 or 4 teams** (2v2v2, 2v2v2v2)
- Uneven numbers are filled with bots, so teams are always the same size
- Every team has a **base color**, and each teammate gets a shade of it (e.g. team blue: light blue, blue, dark blue)

### 3.2 Team Rules

- **Shared territory:** you can close a loop on any teammate's land, and claimed land counts for the team.
- **No friendly fire:** you can't cut a teammate's trail, and crossing it doesn't hurt anyone.
- **Shared vision:** you see what your teammates see (section 8), which makes scouting a team job.
- **Region ownership is per team:** a region belongs to the team holding more than 50% of it.
- **Score:** every player earns points, and the **team score** is the sum.
- **Dead players** spectate their teammates and share their view until the round ends (or until they respawn or are revived, depending on the Respawn setting, section 3.4). Rounds are short, so waiting is brief.
- A team is out when **all its members are dead**.

### 3.3 Fair Team Spawns

- Teammates spawn in **neighboring slices**, so they start next to each other and share a border.
- Teams are spread **evenly around the map**, e.g. in 2v2 team A has slices 1–2 and team B has slices 3–4.
- Because every slice is identical (section 5.2), every team gets exactly the same terrain and distances.

### 3.4 Respawn Setting

| Option | Behavior | Priority |
|---|---|---|
| **Off** | Dead is dead until the round ends. True battle royale | v1 |
| **Free respawn** | Respawn after a few seconds at a team spawn point inside the zone | v1 |
| **Teammate revive** | A dead snail drops its shell 🐚 where it died. A teammate who touches it within 20 s brings them back at the nearest team land | Later |

**Teammate revive (later, as a setting):**
- The shell is visible to the dead player's team and shown on the minimap with a countdown ring.
- Enemies can destroy a shell by touching it, which turns the revive into a small fight over the spot.
- Option to limit it to one revive per player per round.
- A team is only out when all members are dead **and** no shell is left.
- The shell is lost when the zone closes over it.

---

## 4. Extras (max. 3 types)

Small one-time bonuses that lie on the map. There is no shop and no resource system.

| Extra | Effect | Where it spawns |
|---|---|---|
| ❤️ **Extra life** | Passive. If your trail gets cut, you survive once: you lose the trail but keep your land | Fields and villages (near home) |
| 💨 **Boost** | Tap to get a speed burst for about 5 s | Hills |
| 🔦 **Lantern** | Tap to see through forest and fog for about 10 s | Forests |

### Rules

- You can hold **one extra at a time**; picking up another replaces it.
- Extras **expire about 30–40 s after pickup**, even if unused. A ring around the icon top right shows the time left.
- Uncollected extras **vanish after about 60 s** and respawn at another spot after a delay, so nobody can hoard them.
- Spawn spots are defined **once per slice** and rotated for everyone, so every team has the same chances. A few spots sit on slice borders, so neighbors fight over them.
- Extras are picked up by **driving over them**. Nothing to tap, no detour needed.
- When you die, your held extra **drops** where you died, so fights are worth it.

---

## 5. Map Generation and Balance

### 5.1 Scaling by Player Count

The map grows with the number of players, so every player always has about the same amount of space.

- Base: roughly the same number of tiles per player, e.g. **~1,500 tiles per player** (starting value, to be tested)
- Map shape: **round or hexagonal**, so every edge spawn has the same distance to the center
- Radius: `R = sqrt(playerCount × tilesPerPlayer × sizeModifier / π)`
- `sizeModifier` is 1.0 by default and is tuned from test matches (section 7)

| Players | Approx. tiles (modifier 1.0) | Approx. radius |
|---|---|---|
| 2 | 3,000 | 31 |
| 4 | 6,000 | 44 |
| 6 | 9,000 | 54 |
| 8 | 12,000 | 62 |

Bots count as players for map size, so a match with 2 people and 2 bots plays on a 4-player map.

### 5.2 Slice Symmetry (the fairness trick)

The map is split into **one slice per player**, like slices of a pizza, plus a shared center.

1. Generate **one slice** with the terrain generator.
2. **Rotate it** for every other player.
3. Optionally mirror every second slice and swap tile types for equal-value ones, so the map doesn't look copy-pasted.

Every player gets exactly the same distances, terrain, extra spawns and values. In team mode, teams get neighboring slices (section 3.3).

### 5.3 Rings: Edge → Center

| Ring | Contents | Value | Feel |
|---|---|---|---|
| **Outer ring (home)** | Spawn, home area, grass, 1 small field | Low | Safe start, little to gain |
| **Middle ring** | Forest, village, hill, mountain, river with a bridge | Medium | First fights with neighbors |
| **Center** | Castle / landmark, surrounded by houses | High | Everyone is pushed here by the zone |

### 5.4 Regions (Catan-Style Grid)

On top of the tile grid, the map is divided into **regions** (larger hex areas, roughly 8×8 to 12×12 tiles each).

- Each region has **one type**: forest, village, field, hill, mountain, lake or center landmark
- A team (or player) **owns a region** when it holds more than 50% of its claimable tiles
- Owned regions give **points** (section 9)
- The region type decides which **terrain rules** apply (section 8) and which **extra** spawns there (section 4)
- Regions are drawn with soft borders and an icon, so the grid is readable without extra UI

### 5.5 Fair Placement Rules

The generator must follow these rules, like a balanced Catan board:

- Each slice has the **same number of each region type**
- The **distance from spawn** to the nearest forest, village, field and hill is the same for every player
- **No two high-value regions next to each other** (like Catan's rule that 6 and 8 must not touch)
- **Mountains and lakes never block** a path to the center; there's always at least one open route
- **Shared regions** on slice borders exist on both sides equally, so neighbors fight over the same value
- The **center** is equally far from every spawn
- Each generation uses a **seed**, so a map can be replayed or shared as a daily map

### 5.6 Terrain Effects (tile level)

| Element | Effect | Priority |
|---|---|---|
| **Mountain** ⛰️ | Can't be passed; creates lanes and chokepoints. The land around it is high ground (section 8) | v1 |
| **House** 🏠 | Inside villages; worth bonus points | v1 |
| **Forest** 🌲 | Small view radius, trails inside are hidden (section 8) | v1 |
| **Field** 🥬 | Plain terrain, spawns extra life | v1 |
| **Hill** | Slower uphill, faster downhill; high ground; spawns boosts | v1 |
| **Center landmark** 🏰 | Big point bonus, widest view | v1 |
| **River** 🌊 | Carries you in one direction; only crossable at bridges | v2 |
| **Bridge** | The only river crossing; a deadly bottleneck | v2 |

### 5.7 Map Themes (Vorarlberg)

Themes change the look and the terrain mix, while the balancing rules stay the same:

- **Bodensee:** lake in the center ring, harbor villages, wind that pushes snails
- **Bregenzerwald:** lots of forest and hills, all about sneaking
- **Alpine pass:** narrow valleys between mountains, very aggressive
- **Dornbirn city:** many villages, high-value fights
- **Rhine:** a river ring around the center with one bridge per slice

### 5.8 Map Editor (later)

- A simple editor where you paint **one slice**; the game rotates it for the player count automatically, so user-made maps are fair by design
- Saved as JSON, shared into a group: *"Flo made a new map: Hard Kirchdorf"*

---

## 6. The Zone (Battle Royale) and Classic Territory

The zone is the engine of the battle royale mode. It starts early and moves everyone toward the center, so there's no waiting. With the zone off, the game turns into Classic Territory.

### 6.1 Zone Settings

| Setting | Behavior | Priority |
|---|---|---|
| **Shrink to center and stop** (default) | Shrinks in phases and **stops** at the size of the center ring. The round ends by last team alive or timer | v1 |
| **Close completely** | Shrinks to nothing at the end of the round, for a guaranteed finish | v1 |
| **Off = Classic Territory** | No zone. A relaxed paper.io-style game, see below | v1 |

### 6.1a Classic Territory (zone Off)

Implemented from day one: it is simply the same game with the zone switched off, so it costs almost no extra work and gives casual groups a calmer way to play.

- **No zone**, so nobody is pushed together and there are no frozen regions or new homes.
- **Free respawn** by default, so nobody sits out. The round always runs until the timer ends (default 5 min).
- **Winner:** the team (or player) with the highest score when the timer ends. Land percentage is shown prominently in the HUD.
- Regions, points, teams, extras and fog all work as in battle royale. Fog and extras can be switched off for a purer paper.io feel.
- Kills still count for points, and respawning is only possible at team land.
- The result card says *"Classic Territory"* so it's clear which mode was played.

### 6.2 Timeline (example: 3-minute round)

| Time | What happens |
|---|---|
| 0–5 s | Spawn protection, everyone can claim land and run |
| 10 s | First warning: dashed line shows the next circle |
| 15–45 s | **Phase 1:** zone shrinks to ~70% of the map radius |
| 60–90 s | **Phase 2:** shrinks to ~50% |
| 105–135 s | **Phase 3:** shrinks to the center ring (~30%) and **stops** (or keeps closing in "Close completely") |
| 135–180 s | Final fight in the center, then the timer ends the round |

Times scale with round length and map size. Phase durations are calculated so that a snail can walk from the map edge to the center before the final phase ends. Needs testing (section 7).

### 6.3 Rules

- **Outside the zone = instant death.** No damage over time, so the rule is simple and clear.
- Any **trail outside the zone dissolves** right away.
- The zone is always **centered on the map center**, so every spawn is affected equally.
- With respawn on, respawns happen only inside the zone.

### 6.4 Frozen Land (Keeping Progress)

- Land outside the zone is **frozen**: the owner keeps it, nobody can claim it anymore, and it **still counts for points**.
- This creates a real decision: bank outer regions early, or rush toward the center to claim the high-value regions first.

### 6.5 New Home at the Zone Border

- A team with **no land left inside the zone** gets a **small new home** (e.g. 5×5 tiles) at the zone border, **inside its own slice**, when a shrink phase ends. This keeps loops closable in the endgame.

### 6.6 Feel

- The next circle is shown as a **dashed line** 10–15 s before each shrink, plus a timer in the top center
- Outside the zone the screen edges tint red and the phone **vibrates in a pulse**
- Frozen land is drawn slightly faded or icy, so it's clear it can't change anymore

---

## 7. Map Size Modifier and Testing

The map size is **calculated from the player count**, but the right numbers are unknown until we play. So the formula has a tunable `sizeModifier`, and we collect data from test matches to settle the final values.

### 7.1 How It Works

- `R = sqrt(playerCount × tilesPerPlayer × sizeModifier / π)`
- Create menu setting **Map size**: Auto = 1.0, Small = 0.8, Large = 1.25 (values to be adjusted)
- In the test phase, the modifier is visible in the lobby; later it can be hidden or removed
- Zone phase timing follows the map radius, so a bigger map means a bigger zone and longer walks
- Classic Territory (zone off) may end up needing its own, larger base size, since nobody is pushed together. Track it separately in the telemetry.

### 7.2 What to Log per Match (telemetry)

| Metric | Why |
|---|---|
| Player count, map radius, modifier, round length, zone mode | Context |
| Time until the first contact between teams | Map too big if this is very late |
| Time of the first elimination | Same |
| How many players are alive at 50% of the round | Map too big if everyone is still alive |
| How the round ended (last team vs timer) | Timer endings may mean the map is too big or the zone too slow |
| Share of land claimed before the zone froze it | Shows how much "banking" happens |
| **Quick vote after the match:** too big / just right / too small | Direct player feedback |

### 7.3 Tuning Process

1. Start with `tilesPerPlayer = 1500` and modifier 1.0.
2. Play at least **10 matches per player count** (2, 4, 6, 8), mixing Small / Auto / Large, and separately for zone Off.
3. Compare the metrics and the votes per size.
4. Bake the best values into the base formula (it may turn out not to be linear in player count, so use a small lookup table per player count if needed).
5. Keep the modifier as a setting for later (e.g. for "big battle" modes), but with the tuned value as the new 1.0.

---

## 8. Vision and Fog of War

What you can see depends on the terrain. This adds hiding, scouting and ambushes, and gives forests and mountains a real purpose.

### 8.1 Rules

| Terrain | What you see |
|---|---|
| **Normal land** | Medium radius (~12 tiles) |
| **Forest** 🌲 | Small radius (~4 tiles). Your trail in the forest is hidden from other players |
| **High ground** ⛰️ | Large radius (~22 tiles). High ground = hills and the land around a mountain |
| **Center landmark** 🏰 | Widest radius (~30 tiles) |
| **Your own and your team's land** | Always visible |

(All values are starting points to be tuned in playtests.)

- Outside your vision the map is **dimmed**. Enemy snails and trails there are hidden.
- Land you've seen stays on the map as a **greyed memory**, so you can still plan.
- **Teams share vision**, so one player on a hill can scout for the whole team.
- 🔦 **Lantern** lets you see through forest for about 10 s.
- **The zone helps visibility:** vision radius grows as the zone shrinks, so the final fight is fully visible and never feels unfair.
- The **Fog of war** setting can be switched off in the create menu.

### 8.2 Risks

- Fog can be frustrating on a small phone screen. Keep the normal radius generous and keep forests the only really blind places. Test this early.

---

## 9. Scoring

Points decide the winner when the timer ends. If one team is left alive earlier, it wins immediately.

| Source | Points |
|---|---|
| Owned outer-ring region | 1 per region |
| Owned middle-ring region | 2 per region |
| Owned village | +1 bonus |
| Owned center landmark | 5 |
| Eliminating a player | 1 |

- Points are counted **continuously** (e.g. every 10 s you get the points for regions you hold), so holding the center for a long time pays off and last-second grabs matter less.
- Frozen land outside the zone keeps counting for its owner.
- Tie-break: the team with more land in the center ring.
- In team mode, the team score is the sum of its players' points.

---

## 10. In-Game HUD

Fortnite-style layout, minimal and readable on a phone. The map fills the screen, and steering works anywhere.

```
┌───────────────────────────────────────────────┐
│ 🟦 Team Blue   23     ⏱ 1:42  ·  3 teams     │
│  ● Flo        14      Zone in 0:15    [❤️ 0:28]│
│  ● Lukas       9                              │
│ 🟥 Team Red    19                             │
│  ● Anna       12                              │
│  ● 🤖 Max      7                              │
│                                               │
│                    (map)                      │
│                                               │
│ 🐌 Flo  ✂️  Anna                      ┌─────┐ │
│ 🌀 Max caught by the zone             │ map │ │
│ 🏰 Team Blue took the castle          └─────┘ │
│ 🧂 Lukas  ✂️  Max                              │
└───────────────────────────────────────────────┘
```

- **Top left: players and points.** All players grouped by team with team colors, team total on top, sorted by points. Eliminated players are greyed out. Tap to collapse to team totals.
- **Top center:** round timer, number of teams alive, zone countdown or warning. In Classic Territory: round timer and land percentage per team instead.
- **Top right: held extra.** Icon with a ring showing the time left before it expires. Boost and lantern are tap buttons, extra life is passive and shows as an icon.
- **Bottom left: kill feed.** Fortnite-style, newest at the bottom, each line fades after about 5 s, max 4–5 lines.
- **Bottom right: minimap.** Small map showing the zone circle, your team and what you currently see. With teammate revive (later), dropped shells show up here with a countdown ring.

### Kill Feed Events

| Event | Example |
|---|---|
| Trail cut | 🐌 Flo ✂️ Anna |
| Zone death | 🌀 Max caught by the zone |
| Zone warning | ⚠️ Zone closing in 15 s |
| Zone phase | 🌀 Zone phase 2 |
| Region taken | 🏰 Team Blue took the castle |
| Self-crash | 💥 Lukas hit his own trail |
| Extra | ❤️ Anna saved by an extra life |
| Team out | 🟥 Team Red eliminated · 2 teams left |
| New home | 🏠 Team Red got a new home |
| Revive (later) | 🐚 Flo revived Lukas |

Names are shown in team colors. A summary of the same events can go into the group chat after the match.

---

## 11. Social and Chat Hooks

- **Lobby message** in the chat with the match settings and a "Join" button
- **Result card** after every match: winner, team scores, kills, MVP, castle captures, and the mode played
- **Rivalries:** who eliminated whom how often, e.g. *"Flo vs. Lukas: 12–9"*
- **Team stats:** which duos win most often together in a group
- **Replay clip:** the best 5 seconds of a match (big claim, close escape, last team standing), posted to the chat
- **Spectate:** eliminated players and anyone in the chat can watch live
- **Bots named after offline members:** *"🤖 Lukas (sleeping)"*

---

## 12. Progression (cosmetic only, to stay fair)

- Shell skins, trail colors and slime patterns, unlocked through wins and streaks
- **"Map painted"** stat: total area ever claimed
- **"Castle captures"** stat: how often you took the center
- Monthly season ranking per group
- Daily win streaks

---

## 13. Feel Without Sound

- **Haptics** instead of sound:
  - Danger vibration when an enemy is close to your trail
  - Short pulse when closing a loop, a stronger one when taking over a region
  - Pulsing vibration while outside the next zone circle
  - Short buzz when picking up an extra, a different one when it is about to expire
- **Closing-loop animation:** the claimed area fills with a wave in your color. This is the core reward moment and worth the effort.
- **Region takeover:** the region's icon flips to your team color with a small flag
- **Fake 3D look:** mountains and houses drawn with shadows or a slight side view, so the map feels like a diorama or a Catan board
- Icy look for frozen land, animated water, slime that glistens

---

## 14. More Mode Ideas (v2)

The default is **Team Battle Royale**, and **Classic Territory** (zone off) is in v1. **Teammate revive** is planned as a setting (section 3.4) rather than a separate mode. These are further ideas that reuse the same map, slices and drawing. Not part of v1.

| Mode | Idea | Effort |
|---|---|---|
| 🏰 **King of the Hill** | No zone. Teams fight over the center landmark, and the first team to hold it for a total of 60 s wins. Short, intense, easy to explain | Low |
| 🎯 **Domination** | 5 key regions (the center and one per ring). Holding 3 or more makes your team score ticks. First to 100 wins. Fights spread across the map instead of only the center | Medium |
| 🌊 **Flood (region zone)** | Instead of a circle, whole regions flood from the outside in, with a warning per region (Bodensee theme: the lake rises). Very Catan-like, and clearer than a circle on a hex map | Medium |
| 🗓️ **Daily Challenge** | Same seed for everyone each day, solo against bots, ranked in the group | Low |

**Suggested first v2 mode:** King of the Hill. It needs almost no new systems (the center, teams and fog already exist), and it plays very differently from the zone mode.

---

## 15. Technical Design

### Architecture

- **Server-authoritative.** The server runs the simulation and decides collisions, claims, the zone, region ownership, extras, vision, teams, respawns and scores. The client sends only steering input and extra use.
- **Tick rate:** 15–20 ticks per second on the server. Scoring runs on a slower timer (e.g. every 10 s).
- **Vision-filtered state:** the server sends each team only what it can see (snails, trails, tile changes inside vision). This saves bandwidth and **stops cheating** by reading hidden data. Remembered (greyed) tiles are kept on the client.
- **Match state machine:** `LOBBY → COUNTDOWN → ROUND → (BREAK → ROUND ...) → MATCH_END`
- **Transport:** WebSocket, either through the existing group extensions backend or a separate live game backend (Spring Boot, own Docker container like the push backends).

### Shared Game Rules (KMP module)

Put the game rules in a shared Kotlin Multiplatform module, e.g. `:game-core`:
- Map generator (seeded, slice-based, with fair placement rules, extra spawn spots and team slice assignment)
- Movement and speed (including terrain modifiers)
- Trail collision (with team rules: no friendly fire)
- Claiming enclosed areas (flood fill from outside; team land counts as your own)
- Region ownership (> 50% of tiles, per player or team)
- Zone schedule from settings, round duration and map size; zone death check, frozen tiles, new home placement (skipped when the zone is off)
- Respawn rules (off, free respawn, later: shell drop and revive)
- Vision radius per terrain and the visibility test
- Extras: spawn, pickup, expiry and effects
- Tile types, region types and their rules

The **server** uses it to decide what really happened. The **client** uses the same code to predict your own snail's movement and to **generate the map locally from the seed**, so the full map never has to be sent over the network.

### Client Rendering

- **Plain Compose `Canvas` is enough** for v1: tiles, regions, trails and snails are a few `drawRect`/`drawPath` calls per frame. Draw the static terrain once into a cached bitmap and only draw ownership, fog, the zone and snails on top each frame.
- **Fog:** a dimming layer with a soft circle cut-out around visible areas.
- **HUD** as normal Compose UI layered over the Canvas (player list, kill feed, extra button, minimap).
- Frame loop with `withFrameNanos` (60–120 fps).
- **Interpolation:** render other players slightly in the past and blend between the last two server states.
- **Prediction:** move your own snail immediately on input, then correct it when the server state arrives.
- **Camera:** follows your snail, slightly zoomed out (`translate` + `scale` on the Canvas).

### Library Reference: Kubriko

- Repository: https://github.com/pandulapeter/kubriko
- Kubriko is a **2D-only** game engine for Kotlin Multiplatform / Compose. Real 3D is not possible; depth has to be faked (isometric sprites, shadows, parallax, shaders).
- Plugins (published on Maven Central): physics, collision, particles, shaders, sprites, audio playback, gamepad / keyboard / pointer input, persistence and serialization. No multiplayer plugin.
- Platforms: Android, iOS, Desktop (Windows, Linux, macOS) and Web (Kotlin/Wasm, still in beta).
- **Decision:** not needed for v1. The server handles collisions and rules, so physics and collision plugins would go unused. Kubriko becomes worth adding later for **particles** (slime effects, region takeover, extra pickups) and **shaders** (fog, glowing trails, water, zone edge), plus its game loop and camera.

### Protocol Sketch

```kotlin
// Client → Server
@Serializable sealed interface ClientMsg {
    @Serializable data class CreateMatch(val groupId: String, val settings: MatchSettings) : ClientMsg
    @Serializable data class Join(val matchId: String, val preferredTeam: Int? = null) : ClientMsg
    @Serializable data class Steer(val tick: Long, val direction: Float) : ClientMsg // angle in radians
    @Serializable data class UseExtra(val tick: Long) : ClientMsg // BOOST or LANTERN; extra life is passive
    @Serializable data class MapSizeVote(val matchId: String, val vote: SizeVote) : ClientMsg // TOO_SMALL, JUST_RIGHT, TOO_BIG
}

// Server → Client
@Serializable sealed interface ServerMsg {
    @Serializable data class Lobby(val settings: MatchSettings, val players: List<PlayerInfo>, val startsAt: Long) : ServerMsg
    @Serializable data class RoundStart(
        val round: Int,
        val mapSeed: Long,
        val mapTheme: MapTheme,
        val playerCount: Int,            // client generates the same map from seed + count + modifier
        val sizeModifier: Float,
        val players: List<PlayerInfo>,   // includes team and spawn slice index
        val startsAt: Long,
        val durationMs: Long             // zone schedule is derived from this + settings + map size
    ) : ServerMsg
    @Serializable data class State(
        val tick: Long,
        val snails: List<SnailState>,         // only visible ones (plus teammates)
        val changedTiles: List<TileChange>,   // only visible tile changes
        val regionOwners: List<RegionOwner>?, // only when something changed
        val zone: ZoneState?,                 // null when the zone is off or nothing changed
        val pickups: List<PickupState>,       // visible extras on the map
        val shells: List<ShellState>,         // dropped shells for revive (later), only for the owning team
        val held: HeldExtra?,                 // your own extra and time left
        val scores: List<PlayerScore>?,       // for the top-left list, only when changed
        val feed: List<FeedEvent>             // TRAIL_CUT, ZONE_DEATH, ZONE_WARNING, ZONE_PHASE, REGION_TAKEN, SELF_CRASH, EXTRA_USED, TEAM_OUT, NEW_HOME, REVIVED ...
    ) : ServerMsg
    @Serializable data class RoundEnd(val round: Int, val results: List<PlayerResult>, val teamResults: List<TeamResult>) : ServerMsg
    @Serializable data class MatchEnd(val results: List<PlayerResult>, val teamResults: List<TeamResult>) : ServerMsg
}
```

### Data Model

```kotlin
@Serializable
data class MatchSettings(
    val mode: GameMode = GameMode.TEAMS,          // TEAMS, SOLO
    val teamCount: Int? = null,                   // null = auto
    val teamAssignment: TeamAssignment = TeamAssignment.RANDOM,
    val zone: ZoneMode = ZoneMode.SHRINK_AND_STOP, // SHRINK_AND_STOP, CLOSE_COMPLETELY, OFF (= Classic Territory)
    val roundLengthSec: Int = 180,                // 300 as the default when zone is OFF
    val rounds: Int = 1,                          // 1 or best of 3
    val respawn: RespawnMode = RespawnMode.OFF,   // OFF, FREE, TEAMMATE_REVIVE (later); FREE is the default when zone is OFF
    val fog: Boolean = true,
    val extras: Boolean = true,
    val map: MapChoice = MapChoice.RandomTheme,
    val sizeModifier: Float = 1.0f,               // Auto = 1.0, Small = 0.8, Large = 1.25
    val fillWithBots: Boolean = true
)

@Serializable
enum class RespawnMode { OFF, FREE, TEAMMATE_REVIVE }

@Serializable
data class ShellState(           // dropped on death when TEAMMATE_REVIVE is on (later)
    val playerId: String,
    val position: Point,
    val expiresAt: Long
)

@Serializable
data class Team(val id: Int, val color: Long, val playerIds: List<String>, val slices: List<Int>)

@Serializable
enum class TileType { GRASS, MOUNTAIN, HOUSE, FOREST, HILL, RIVER, BRIDGE, FIELD, LANDMARK }

@Serializable
enum class RegionType { HOME, FOREST, VILLAGE, FIELD, HILL, MOUNTAIN, LAKE, CENTER }

@Serializable
enum class Ring { OUTER, MIDDLE, CENTER }

@Serializable
data class Region(
    val id: Int,
    val type: RegionType,
    val ring: Ring,
    val slice: Int?,          // null for the shared center
    val tileIndices: List<Int>
)

@Serializable
enum class ExtraType { EXTRA_LIFE, BOOST, LANTERN }

@Serializable
data class PickupState(val id: Int, val type: ExtraType, val position: Point, val expiresAt: Long)

@Serializable
data class HeldExtra(val type: ExtraType, val expiresAt: Long)

@Serializable
data class ZoneState(
    val phase: Int,
    val currentRadius: Float,
    val nextRadius: Float,
    val shrinkStartsAt: Long,
    val shrinkEndsAt: Long
)

@Serializable
data class MatchTelemetry(            // stored per match for map size tuning (section 7)
    val playerCount: Int,
    val mapRadius: Float,
    val sizeModifier: Float,
    val roundLengthSec: Int,
    val zoneMode: ZoneMode,
    val firstContactAtSec: Int?,
    val firstEliminationAtSec: Int?,
    val aliveAtHalfTime: Int,
    val endedBy: RoundEndReason,      // LAST_TEAM or TIMER
    val landClaimedBeforeFreezePct: Float,
    val votes: Map<SizeVote, Int>
)

@Serializable
data class MapDefinition(       // for daily maps and the map editor
    val id: String,
    val name: String,
    val theme: MapTheme,
    val slice: SliceTemplate,   // one slice, rotated per player
    val createdBy: String?      // null for built-in maps
)
```

- MongoDB: map definitions, match results, telemetry, team stats, rivalries, stats and cosmetics per user/group
- Match state (tiles, regions, extras, shells, zone, frozen tiles, scores) lives only in memory on the game server while a match runs

---

## 16. Open Questions

- [ ] Run through the group extensions backend or a separate live game server?
- [ ] Starting values for `tilesPerPlayer`, region size and vision radii (tune with section 7 data)
- [ ] Zone phase timing: does a snail reach the center in time on every map size?
- [ ] Classic Territory: does it need a bigger base map size than the battle royale, since nobody is pushed together?
- [ ] Respawn default Off is true battle royale. Is waiting 1–3 minutes as a spectator acceptable until teammate revive exists?
- [ ] Teammate revive: shell lifetime (20 s?), once per player per round, can enemies destroy shells?
- [ ] Should frozen land count fully for points, or reduced (e.g. 50%) to reward the center fight more?
- [ ] Max player count: 8 (current plan) or up to 12–16 for bigger battles?
- [ ] Best of 3: same map every round or a new seed?
- [ ] Should replay clips be rendered on the server (GIF/video) or replayed in the app from recorded state?
- [ ] Allow playing against bots alone, outside of groups?

---

## 17. Suggested Rollout

1. **v1:** create menu, **team battle royale** (2v2 to 4v4 and 3–4 teams, Solo), **Classic Territory (zone off) with free respawn**, slice-based map scaled to player count with **size modifier and telemetry**, edge spawns, rings, regions with points, **zone from early on (stop / close completely)**, frozen land and new homes, **fog of war with forest and high ground**, **3 extras** (extra life, boost, lantern), HUD (players top left, extra top right, kill feed bottom left, minimap), closing-loop and region-takeover animations, haptics, result card in the chat
2. **v2:** **teammate revive as a respawn setting**, second mode (King of the Hill first, then Domination / Flood), hills / rivers / bridges, Vorarlberg map themes, rivalries and team stats, spectate, crown bounty
3. **Later:** map editor (one slice), replay clips, daily challenge, cosmetics and seasons, bigger player counts, Kubriko for particles and shaders
