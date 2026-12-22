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
    /** Since when the open pause runs; stays set until the loop has taken it out of the play time. */
    private var pausedSince: Long? = null

    val isRunning: Boolean get() = job?.isActive == true

    /** Starts (or restarts) the clock at [fromElapsedMillis], e.g. the time of a restored run. */
    fun start(fromElapsedMillis: Long = 0L) {
        job?.cancel()
        elapsed = fromElapsedMillis
        startedAt = now() - fromElapsedMillis
        pausedSince = null
        job = scope.launch {
            while (isActive) {
                if (isPaused()) {
                    if (pausedSince == null) pausedSince = now()
                    delay(PAUSE_POLL_MILLIS.milliseconds)
                    continue
                }
                pausedSince?.let { startedAt += now() - it }
                pausedSince = null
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

    /**
     * Exact play time, not only that of the last tick. Right after a resume the loop may not have
     * taken the pause out yet: until then this stays at the time the pause began.
     */
    fun elapsedNow(): Long {
        val pauseStart = pausedSince
        return when {
            !isRunning -> elapsed
            pauseStart != null -> pauseStart - startedAt
            isPaused() -> elapsed
            else -> now() - startedAt
        }
    }

    private fun now() = Clock.System.now().toEpochMilliseconds()

    private companion object {
        const val PAUSE_POLL_MILLIS = 32L
    }
}
