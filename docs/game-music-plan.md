# Background music for the games - Plan
Status: in progress · Date: 2027-01-02

Paths: `C/` = `composeApp/src/commonMain/kotlin/org/lerchenflo/schneaggchatv3mp/`, `G/` = `C/games/presentation/`, `M/` = `C/games/domain/music/` (new).

## Goal
Every real game gets looping background music: self-composed, fast electronic tracks with build-up and drop for the fast games, calm ones for the thinking games. The app stays small, because only the notes ship and the phone computes the sound.

## Scope / non-goals
- In: solo games, online games (lobby and match), one on/off switch for all games.
- Out: sound effects (`game-70`, later; the player gets its own music output, effects will need a second one), volume slider, music outside of games, different music per game beyond the 10 tracks.
- Silent: Morse (the beeps are the game), dart counter, Jass counter, all tools.

## Decisions
| # | Question | Decision | Why | Date |
|---|---|---|---|---|
| 1 | Library | None, own small player | No fitting library: no looping stated, or extra installs on desktop | 2027-01-02 |
| 2 | Place | Inside `games/`, also the Android, iOS and desktop parts | User | 2027-01-02 |
| 3 | Form | Notes only, computed on the phone; audio files (about 0.8 MB per track) only if step 2 shows it is too slow | App size | 2027-01-02 |
| 4 | Style | Fast games: melodic electro and happy hardcore (third samples). Slow games: calm like the first samples, lower and 20% faster | User listened | 2027-01-02 |
| 5 | Number | 10 shared tracks, see "Tracks" | User | 2027-01-02 |
| 6 | Default | On | User | 2027-01-02 |
| 7 | Switch | Note icon in the games list and in the title bar of every game with music, for all games at once | User | 2027-01-02 |
| 8 | Volume | Volume keys of the phone only | Simple | 2027-01-02 |
| 9 | Silent or vibrate mode | No music | On by default, silent phones in class | 2027-01-02 |
| 10 | Other audio playing | Like other games, see "Behaviour per platform" | User | 2027-01-02 |
| 11 | Online | Lobby too, quieter than the match | User | 2027-01-02 |
| 12 | Tour step | No | User | 2027-01-02 |
| 13 | Order | App with the two finished tracks first, then the other 8 in groups to listen to | User | 2027-01-02 |

## Tracks
| # | Track | Games (solo and online) | State |
|---|---|---|---|
| 1 | Racer (electro, 145) | Brennerautobahn | composed |
| 2 | Runner (hardcore, 168) | Snail Rush, Schneagg Rodeo | composed |
| 3 | Blocks | Blockfall, tower games | open |
| 4 | Arena | Schneagg.io, Boom Grid, maze | open |
| 5 | Party | Swipe, Elements, salt game, Schneaggahus | open |
| 6 | Quiz | Feature quiz, Grid Rush, Odd one out, Categories, Who wrote it, party lobby | open |
| 7 | Cards (calm) | Jass, Tarock, Blackjack, Yatzi | sample |
| 8 | Board (calm) | Chess, Schneaggo, Tic Tac Toe, Four in a row | open |
| 9 | Words (calm) | Wordle, Crossword, Honeycomb, 2048, C Challenge | sample |
| 10 | Cosy (calm) | Schneaggguess, drawing, Undercover | open |

Until a track exists, its games play nothing. Schneaggahus, Categories, Who wrote it and C Challenge were not in the split the user saw; they are placed here by kind.

## Reuse
- `C/games/domain/GameSaveRepository.kt` + own `GameSaveSlot`, same pattern as `C/games/data/live/ChosenSettingsStore.kt`: stores the switch inside `games/`. A logout empties it, then the music is on again.
- `C/app/AppLifecycleManager.kt` `isAppInForegroundFlow`: pause in the background.
- `C/sharedUi/` `ActivityTitle(actions = ...)` and `G/live/LiveGameTitle.kt`: place of the icon. One change in `LiveGameTitle` covers all online games.
- `G/live/hud/Vibration*.kt`: pattern for platform parts inside `games/`.
- Not reused: `C/utilities/media/AudioManager.kt`. It holds one short beep in a static buffer as a system sound; music needs streaming, pausing and audio focus.
- Before step 1 the code-reuse-scout agent checks the planned functions (project rule).

## Design
- `M/Song.kt`: notes of a track and the helpers to write one (tune, chords, bass, build, drop), ported from the Python script. Tracks are written directly in Kotlin, `M/tracks/`, about 40 lines each.
- `M/Synthesizer.kt` (+ instruments, effects): plain Kotlin, no platform code. Gives 16-bit stereo at 44,100 Hz in blocks. Identical notes are computed once (about 300 of 2,000), which made it 10 times faster. The end of the track runs over into its beginning, so the loop has no seam.
- `M/GameTrack.kt`: the 10 tracks and which game has which.
- `MusicOutput` (platform part): play blocks, loop, fade, pause, and tell when the system wants silence.
- `GameMusicPlayer` (one in the app; one line in `C/di/Modules.kt`, one for the output in the Koin modules of each platform): computes the wanted track in the background, fades in, keeps one track in memory (about 11 MB), frees it a moment after the last game screen is gone, so lobby to match does not start anew.
- `PlayGameMusic(track, isQuiet)` composable: one line per game screen. `GameMusicButton()`: the icon.
- Running or paused: the music keeps playing in the game's own pause, and stops in the background.

### Behaviour per platform
| | Android | iPhone | Desktop |
|---|---|---|---|
| Own music of the user already plays | Game stays silent (`isMusicActive` before the start) | Game stays silent: category Ambient + `secondaryAudioShouldBeSilencedHint`, which Apple names for game soundtracks | Plays on top, there is no system function to ask |
| User starts music, a call or a video during the game | Audio focus lost: stop; short loss: pause and go on; short notice: the system lowers it | Notification `silenceSecondaryAudioHint` and interruptions: pause and go on | - |
| Silent mode | `ringerMode` other than normal: no music, also when switched during the game | The silent switch does it by itself with Ambient | - |
| Headphones pulled out | Pause | Ambient keeps playing, the system sets the route: pause too | - |
| Marked as | `USAGE_GAME`, content type music | Ambient | - |

Sources: developer.android.com "Manage audio focus"; Apple "ambient", "secondaryAudioShouldBeSilencedHint", Human Interface Guidelines "Playing audio". Android's pages don't say that a game must stay silent when other music plays; that part follows Apple's rule on both.

On the iPhone the audio category belongs to the whole app: voice messages set their own. It is set when the music starts and the session is given back when it stops.

## Compatibility + migration
No server, no database, no new dependency. Old versions are not affected. No migration.

## Security + privacy
No network, no permission, no user data. Only reads whether other audio plays and the ringer mode.

## Steps
0. Bring the branch up to date. *(done 2027-01-02)*
1. a) Song helpers, instruments and the two finished tracks in Kotlin (`M/`, 5 files). Check: every note compared with the approved samples. *(written 2027-01-02)*
   b) Sound generation: tones, drums, effects, mix in blocks (`M/`, about 4 files). Check: built outside of the app, WAV compared with the approved samples by ear and by measurement. The samples are kept in `~/.cache/schneaggchat-music/` until then.
2. Android output, player and a first game, Brennerautobahn (5 files). **Check on a real phone: seconds until the music starts, memory, stutter in the race.** Target: under 5 s, no lost frames. Too slow: audio files instead, back to the user.
3. Switch: storage, icon, games list, `LiveGameTitle`, texts in English, German and Italian (about 7 files because of the texts).
4. Online games: lobby quieter, match, party, result (up to 4 files).
5. Solo games, 5 screens per step, two to three steps: one line for the music, one for the icon.
6. Desktop and iPhone output (2 files). iPhone: compiles here at most, the user has to test it.
7. Changelog, feature catalog, to-dos: `game-14` goes, `game-70` keeps the sound effects.
8. Other tracks in groups, each to listen to before it goes in: 3 + 4, 5 + 6, 7 + 8, 9 + 10.

Rollback for each step: games without the one line have no music, the rest of the game doesn't know about it.

## Done criteria + verification
- Music in every game of the table, silence in Morse, counters and tools.
- Android phone: starts in under 5 s, no seam in the loop, silent mode, Spotify before and during the game, call, headphones, background, switch stays after a restart.
- iPhone: the same list, with the silent switch.
- Desktop: plays, loops, stops on closing the game.
- App size grows by less than 200 KB.

## Open points
- Computing time and memory on a real phone: measured in step 2.
- Whether iOS still sends the hint correctly after a voice message was played in the app: tested in step 6.
