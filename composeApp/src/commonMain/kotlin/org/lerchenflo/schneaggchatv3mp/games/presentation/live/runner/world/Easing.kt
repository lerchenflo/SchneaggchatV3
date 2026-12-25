package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world

import kotlin.math.exp

/** Runs after its goal, quicker the further away it is. The same on a slow and on a fast display. */
internal class Follower(private val seconds: Float, start: Float = 0f) {
    var value = start
        private set

    fun follow(goal: Float, passedSeconds: Float): Float {
        value += (goal - value) * (1f - exp(-passedSeconds / seconds))
        return value
    }

    fun jumpTo(goal: Float) {
        value = goal
    }
}

internal fun mix(from: Float, to: Float, share: Float): Float = from + (to - from) * share

/** 0 up to [from], 1 from [to] on. */
internal fun shareBetween(value: Float, from: Float, to: Float): Float = ((value - from) / (to - from)).coerceIn(0f, 1f)
