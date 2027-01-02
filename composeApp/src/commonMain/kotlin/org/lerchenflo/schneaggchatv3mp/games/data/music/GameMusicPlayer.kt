package org.lerchenflo.schneaggchatv3mp.games.data.music

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.IO
import kotlinx.coroutines.channels.produce
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.lerchenflo.schneaggchatv3mp.app.AppLifecycleManager
import org.lerchenflo.schneaggchatv3mp.app.ApplicationScope
import org.lerchenflo.schneaggchatv3mp.games.domain.GameDifficulty
import org.lerchenflo.schneaggchatv3mp.games.domain.GameSaveRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.music.GAME_MUSIC_SWITCH_VERSION
import org.lerchenflo.schneaggchatv3mp.games.domain.music.GameMusic
import org.lerchenflo.schneaggchatv3mp.games.domain.music.GameMusicSlot
import org.lerchenflo.schneaggchatv3mp.games.domain.music.GameMusicSwitch
import org.lerchenflo.schneaggchatv3mp.games.domain.music.GameTrack
import kotlin.time.Duration.Companion.seconds

private const val FULL_LOUDNESS = 0.7f
private const val QUIET_LOUDNESS = 0.3f

/** Bars computed before they are needed. Computing everything at once would take power from the start of the game. */
private const val BARS_AHEAD = 2

/** So long a paused track can go on where it was, then its memory is freed. */
private val KEPT_AFTER_STOP = 30.seconds

/**
 * Plays the [GameTrack] the newest screen asks for in a loop, through the [MusicOutput] of the platform. One for the whole app:
 * the music goes on without a break when a lobby becomes a match.
 */
class GameMusicPlayer(
    private val saves: GameSaveRepository,
    applicationScope: ApplicationScope,
) : GameMusic {
    private class Request(val screen: Any, val track: GameTrack?, val loudness: Float)

    private val output = newMusicOutput()
    private val requests = MutableStateFlow(emptyList<Request>())
    private var sound: TrackSound? = null

    private val storedSwitch: Flow<Boolean> =
        saves.observe(GameMusicSlot, GameMusicSwitch.serializer(), GAME_MUSIC_SWITCH_VERSION).map { (it?.data ?: GameMusicSwitch()).isOn }

    override val isOn: StateFlow<Boolean> = storedSwitch.stateIn(applicationScope, SharingStarted.Eagerly, GameMusicSwitch().isOn)

    init {
        applicationScope.launch(Dispatchers.IO) {
            heardTrack().collectLatest { track ->
                if (track != null) {
                    playWhileAllowed(track)
                } else {
                    delay(KEPT_AFTER_STOP)
                    sound = null
                }
            }
        }
    }

    override fun setOn(isOn: Boolean) =
        saves.saveAsync(GameMusicSlot, GameMusicSwitch.serializer(), GAME_MUSIC_SWITCH_VERSION, GameDifficulty.MEDIUM, GameMusicSwitch(isOn))

    override fun play(screen: Any, track: GameTrack?, isQuiet: Boolean) {
        val request = Request(screen, track, loudness = if (isQuiet) QUIET_LOUDNESS else FULL_LOUDNESS)
        requests.update { all -> if (all.any { it.screen === screen }) all.map { if (it.screen === screen) request else it } else all + request }
    }

    override fun stop(screen: Any) = requests.update { all -> all.filterNot { it.screen === screen } }

    /**
     * Gives the track that should be heard, null while the music is off, the app in the background or no game open.
     * Keywords: track, wanted, switch, foreground, flow
     */
    private fun heardTrack(): Flow<GameTrack?> =
        combine(requests, storedSwitch, AppLifecycleManager.isAppInForegroundFlow) { all, isOn, isInForeground ->
            all.lastOrNull()?.track?.takeIf { isOn && isInForeground }
        }.distinctUntilChanged()

    private suspend fun playWhileAllowed(track: GameTrack) {
        val sound = soundOf(track)
        output.prepare()
        try {
            output.isSilenced.collectLatest { isSilenced -> if (!isSilenced) loop(sound) }
        } finally {
            output.release()
        }
    }

    private fun soundOf(track: GameTrack): TrackSound =
        sound?.takeIf { it.track == track } ?: TrackSound(track, track.newSong()).also { sound = it }

    /**
     * Plays the [sound] from its position on until it is cancelled, then fades out. Ends early when the device doesn't take it.
     * Keywords: loop, play, music, fade, bars
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    private suspend fun loop(sound: TrackSound) = withContext(Dispatchers.IO) {
        val bars = produce(Dispatchers.Default, capacity = BARS_AHEAD) {
            var bar = sound.position
            while (true) {
                send(sound.samplesOf(bar))
                bar = sound.barAfter(bar)
            }
        }
        // The first bar is ready before the device is opened, else it would run empty
        var samples = bars.receive()
        if (!output.start()) {
            bars.cancel()
            return@withContext
        }
        val fader = Fader()
        var played = 0
        try {
            while (true) {
                while (played < samples.size) {
                    ensureActive()
                    val count = minOf(Fader.CHUNK_SAMPLES, samples.size - played)
                    if (!output.write(fader.faded(samples, played, count, wantedLoudness()), count)) return@withContext
                    played += count
                }
                sound.position = sound.barAfter(sound.position)
                samples = bars.receive()
                played = 0
            }
        } catch (e: CancellationException) {
            fadeOut(fader, samples, from = played)
            throw e
        } finally {
            bars.cancel()
            output.stop()
        }
    }

    private fun wantedLoudness(): Float = requests.value.lastOrNull()?.loudness ?: 0f

    /**
     * Plays the rest of a bar on its way to silence.
     * Keywords: fade, out, stop, silence, music
     */
    private fun fadeOut(fader: Fader, samples: ShortArray, from: Int) {
        var played = from
        val end = minOf(samples.size, from + FADE_OUT_SAMPLES)
        while (played < end) {
            val count = minOf(Fader.CHUNK_SAMPLES, end - played)
            if (!output.write(fader.faded(samples, played, count, target = 0f), count)) return
            played += count
        }
    }

    private companion object {
        /** A quarter of a second in stereo. */
        const val FADE_OUT_SAMPLES = 22_050
    }
}
