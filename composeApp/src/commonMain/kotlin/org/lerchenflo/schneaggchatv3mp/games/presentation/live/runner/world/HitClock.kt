package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world

import kotlin.math.exp

private const val CATCH_UP_SECONDS = 0.1f

/** Too short to feel late, but the road doesn't jump forward by what it was behind either. */
private const val QUICK_CATCH_UP_SECONDS = 0.035f

/** The picture stands still for a moment at a hit, so it is felt. Right after it makes up for it, the race itself never waits. */
internal class HitClock {
    private var holdSeconds = 0f
    private var behindMillis = 0f
    private var catchUpSeconds = CATCH_UP_SECONDS

    fun hold(millis: Int) {
        holdSeconds = maxOf(holdSeconds, millis / 1000f)
        catchUpSeconds = CATCH_UP_SECONDS
    }

    /** Whoever moves wants to see that at once. */
    fun goOn() {
        holdSeconds = 0f
        catchUpSeconds = QUICK_CATCH_UP_SECONDS
    }

    /** The time of the race to show when it is [now] in the race. */
    fun shownAt(now: Double, passedSeconds: Float): Double {
        if (holdSeconds > 0f) {
            holdSeconds -= passedSeconds
            behindMillis += passedSeconds * 1000
        } else {
            behindMillis *= exp(-passedSeconds / catchUpSeconds)
        }
        return now - behindMillis
    }
}
