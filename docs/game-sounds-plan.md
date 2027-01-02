# Sound effects for the games - Plan
Status: in progress · Date: 2027-01-02

Paths: `C/` = `composeApp/src/commonMain/kotlin/org/lerchenflo/schneaggchatv3mp/`, `G/` = `C/games/presentation/`. The background music has its own plan: `docs/game-music-plan.md`.

## Goal
Coins, jumps, pushes, crashes and wins are heard, in the style of old consoles. The app stays small: the phone computes each sound from a short description.

## Scope / non-goals
- In: all real games, action games first. Solo and online.
- Out: Morse, dart counter, Jass counter and the tools, a switch or volume slider, engine and tires of Brennerautobahn (samples after step 3).

## Decisions
| # | Question | Decision | Why | Date |
|---|---|---|---|---|
| 1 | Style | Arcade: chip sounds, sample page "A" | User listened | 2027-01-02 |
| 2 | Order | Snail Rush first and tried by the user, then the other action games, then card, board and quiz games | User | 2027-01-02 |
| 3 | Switch | None, the effects are always on; the note icon stays for the music only | User | 2027-01-02 |
| 4 | Other audio playing (Spotify) | Effects play on top | User | 2027-01-02 |
| 5 | Silent or vibrate mode, phone call | No effects | Same rule as the music | 2027-01-02 |
| 6 | Whose events | The own ones and what hits the own player, the same as the vibration | Stays clear with many players | 2027-01-02 |
| 7 | Engine and tires | Later as an own step, with samples first | User | 2027-01-02 |
| 8 | Place, form | Inside `games/`, no library, no audio files | As the music | 2027-01-02 |

## Design
- `C/games/domain/sound/`: `GameSound` (one entry per effect with its recipe), `SoundRecipe` (beeps with gliding pitch, bursts of noise), `SoundGenerator` (recipe to samples).
- `C/games/data/sound/`: `SoundOutput` per platform. Not the stream of the music: its 200 ms of buffer would be heard as a delay. Android `SoundPool`, iPhone `AVAudioEngine`, desktop `Clip`; all of them play several sounds at once. Coins in a row rise in pitch: computed as own sounds, because the desktop can't change the speed of a `Clip`.
- `G/live/hud/GameSounds.kt`: `rememberGameSounds()` beside `rememberVibrator()`, ready while the game is open. Each game maps its events to sounds right where it maps them to vibrations.

## Reuse
- `frequencyOf`, `SAMPLE_RATE`, `Sine`, `softClipped` and `LowPassFilter` of the music (`C/games/domain/music/ToneGenerator.kt`); the last three become visible for the effects instead of a copy.
- `HappeningLog` readers and the `vibrationOf` mapping of each game: a `soundOf` beside it.
- The check for a muted phone in `MusicOutput.android.kt`, shared by both.
- Temporary files for `SoundPool` like in `PictureLayerPainting.kt`; the WAV header of `IosAudioManager.kt` stays where it is, it is private and made for the beeps.
- New and only for the games: recipes, generator, the three outputs.

## Compatibility
App only, nothing for the server. No stored data, no new texts.

## Steps
1. Sounds of Snail Rush, generator, the three outputs, Snail Rush solo and online. Check: sounds compared with the samples, compile on all three. **Then the user tries it on a phone**: delay, loudness beside the music, silent mode, Spotify.
2. Samples of the new sounds for Brennerautobahn, Rodeo, Schneagg.io, Boom Grid, Schneaggman; after the user listened: built in.
3. The same for Blockfall (solo too), Tower, Swipe, Elements, Salt.
4. Card, board, word and quiz games: own turn, right, wrong, card, won, lost.
5. Engine and tires: samples, then the decision.

Rollback: each step is its own commit; a game without its mapping is silent again.

## Done when
Every real game has its effects, no delay is heard on a real phone, and a muted phone stays silent.

## Open points
- Delay on a real phone: only measurable there (step 1).
- iPhone: music and effects share the audio session, the effects must not end it when the music stops (step 1).
