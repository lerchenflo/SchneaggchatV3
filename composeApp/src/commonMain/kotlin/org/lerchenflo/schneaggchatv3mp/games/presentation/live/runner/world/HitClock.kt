package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world

import kotlin.math.exp

private const val CATCH_UP_SECONDS = 0.1f

/** The picture stands still for a moment at a hit, so it is felt. Right after it makes up for it, the race itself never waits. */
internal class HitClock {
    private var holdSeconds = 0f
    private var behindMillis = 0f

    fun hold(millis: Int) {
        holdSeconds = maxOf(holdSeconds, millis / 1000f)
    }

    /** Whoever moves wants to see that at once. */
    fun goOn() {
        holdSeconds = 0f
        behindMillis = 0f
    }

    /** The time of the race to show when it is [now] in the race. */
    fun shownAt(now: Long, passedSeconds: Float): Long {
        if (holdSeconds > 0f) {
            holdSeconds -= passedSeconds
            behindMillis += passedSeconds * 1000
        } else {
            behindMillis *= exp(-passedSeconds / CATCH_UP_SECONDS)
        }
        return now - behindMillis.toLong()
    }
}
