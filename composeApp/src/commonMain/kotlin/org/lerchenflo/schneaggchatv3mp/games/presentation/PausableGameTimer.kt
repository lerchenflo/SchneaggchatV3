package org.lerchenflo.schneaggchatv3mp.games.presentation

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds

/**
 * Run clock of a game: time spent paused does not count. [onTick] gets the elapsed time every
 * [tickMillis] while the run is not paused.
 */
class PausableGameTimer(
    private val scope: CoroutineScope,
    private val tickMillis: Long = 32L,
    private val isPaused: () -> Boolean,
    private val onTick: (elapsedMillis: Long) -> Unit,
) {
    private var job: Job? = null
    private var startedAt = 0L
    private var elapsed = 0L

    val isRunning: Boolean get() = job?.isActive == true

    /** Starts (or restarts) the clock at [fromElapsedMillis], e.g. the time of a restored run. */
    fun start(fromElapsedMillis: Long = 0L) {
        job?.cancel()
        elapsed = fromElapsedMillis
        startedAt = now() - fromElapsedMillis
        job = scope.launch {
            while (isActive) {
                startedAt += awaitResume(isPaused = isPaused)
                elapsed = now() - startedAt
                onTick(elapsed)
                delay(tickMillis.milliseconds)
            }
        }
    }

    /** Freezes the clock; [elapsedNow] keeps the final time. */
    fun stop() {
        elapsed = elapsedNow()
        job?.cancel()
        job = null
    }

    /** Exact play time, not only that of the last tick. */
    fun elapsedNow(): Long = if (isRunning && !isPaused()) now() - startedAt else elapsed

    private fun now() = Clock.System.now().toEpochMilliseconds()
}
