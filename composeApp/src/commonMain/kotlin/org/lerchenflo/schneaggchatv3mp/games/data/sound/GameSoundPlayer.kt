package org.lerchenflo.schneaggchatv3mp.games.data.sound

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.lerchenflo.schneaggchatv3mp.app.ApplicationScope
import org.lerchenflo.schneaggchatv3mp.games.domain.sound.GameSound
import org.lerchenflo.schneaggchatv3mp.games.domain.sound.GameSounds
import org.lerchenflo.schneaggchatv3mp.games.domain.sound.samplesOf
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource

/** So soon after the last one a sound counts as the next in a row. */
private val ROW_PAUSE = 600.milliseconds

private val LONGEST_SOUND = 2.seconds

/** Computes the sounds of the open game and plays them through the [SoundOutput] of the platform. One for the whole app. */
class GameSoundPlayer(private val applicationScope: ApplicationScope) : GameSounds {
    private class Row(val step: Int, val at: TimeSource.Monotonic.ValueTimeMark)

    private val screens = MutableStateFlow(emptyMap<Any, Set<GameSound>>())
    private val loaded = MutableStateFlow(emptyMap<Pair<GameSound, Int>, LoadedSound>())

    /** One at a time, and not on the main thread: some devices take milliseconds to start a sound. */
    private val playing = Dispatchers.IO.limitedParallelism(1)
    private val rows = mutableMapOf<GameSound, Row>()

    init {
        applicationScope.launch(Dispatchers.Default) {
            screens.map { open -> open.values.flatten().toSet() }.distinctUntilChanged().collectLatest { sounds ->
                if (sounds.isNotEmpty()) keepReady(sounds)
            }
        }
    }

    override fun open(screen: Any, sounds: Set<GameSound>) = screens.update { it + (screen to sounds) }

    override fun close(screen: Any) = screens.update { it - screen }

    override fun play(sound: GameSound) {
        applicationScope.launch(playing) { loaded.value[sound to nextStepOf(sound)]?.play() }
    }

    /**
     * Loads the [sounds] and holds them until it is cancelled.
     * Keywords: sound, effect, load, release, ready
     */
    private suspend fun keepReady(sounds: Set<GameSound>) {
        val output = newSoundOutput()
        try {
            for (sound in sounds) {
                sound.steps.forEachIndexed { step, raisedBy ->
                    currentCoroutineContext().ensureActive()
                    output.load(name = "${sound.name}_$step", samplesOf(sound, raisedBy))?.let { ready -> loaded.update { it + ((sound to step) to ready) } }
                }
            }
            awaitCancellation()
        } finally {
            loaded.value = emptyMap()
            releaseAfterLastSound(output)
        }
    }

    /**
     * Closes the [output] once its last sound is over, a win is still heard on the next screen.
     * Keywords: release, close, sound, output, end
     */
    private fun releaseAfterLastSound(output: SoundOutput) {
        applicationScope.launch(playing) {
            delay(LONGEST_SOUND)
            output.release()
        }
    }

    /**
     * Counts up while a sound comes again and again, and stays on the highest step.
     * Keywords: row, streak, coin, pitch, step
     */
    private fun nextStepOf(sound: GameSound): Int {
        val last = rows[sound]?.takeIf { it.at.elapsedNow() < ROW_PAUSE }
        val step = if (last == null) 0 else (last.step + 1).coerceAtMost(sound.steps.lastIndex)
        rows[sound] = Row(step, TimeSource.Monotonic.markNow())
        return step
    }
}
