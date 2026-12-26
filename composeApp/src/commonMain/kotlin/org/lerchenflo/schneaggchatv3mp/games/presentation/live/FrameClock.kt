package org.lerchenflo.schneaggchatv3mp.games.presentation.live

import kotlin.math.abs

/** Further away than this the shown time jumps to the true one, e.g. after the app was in the background. */
private const val MAX_DRIFT_MILLIS = 150
private const val DRIFT_PER_FRAME = 0.05
private const val NANOS_PER_MILLI = 1_000_000L

/**
 * The server's time of a frame. It goes on by the time between two frames, so whatever moves by it moves
 * evenly, and drifts to the true time instead of jumping there.
 */
internal class FrameClock(private val serverNow: () -> Long) {
    private var lastFrame: Long? = null
    private var shown = 0.0

    /** Milliseconds with their fraction: on a display with 120 Hz whole ones would make every step up to 8 % too long or too short. */
    fun exactTimeAt(frameNanos: Long): Double {
        val trueTime = serverNow().toDouble()
        val expected = lastFrame?.let { shown + (frameNanos - it).toDouble() / NANOS_PER_MILLI } ?: trueTime
        val error = trueTime - expected
        lastFrame = frameNanos
        shown = if (abs(error) > MAX_DRIFT_MILLIS) trueTime else expected + error * DRIFT_PER_FRAME
        return shown
    }

    fun timeAt(frameMillis: Long): Long = exactTimeAt(frameMillis * NANOS_PER_MILLI).toLong()
}
