package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world

import kotlin.math.PI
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

private const val LONGEST_SPRING_STEP = 1f / 120

/**
 * Hangs on its goal like on a spring and swings a bit further. [swings]: how often per second. [damping]: with 1 it
 * just comes to rest, with less it swings back and forth.
 */
internal class Spring(private val swings: Float, private val damping: Float, start: Float = 0f) {
    var value = start
        private set
    private var speed = 0f

    fun follow(goal: Float, passedSeconds: Float): Float {
        val pull = 2 * PI.toFloat() * swings
        var left = passedSeconds
        while (left > 0f) {
            val step = minOf(left, LONGEST_SPRING_STEP)
            speed += ((goal - value) * pull * pull - speed * 2 * damping * pull) * step
            value += speed * step
            left -= step
        }
        return value
    }

    fun push(speed: Float) {
        this.speed += speed
    }
}

internal fun mix(from: Float, to: Float, share: Float): Float = from + (to - from) * share

/** 0 up to [from], 1 from [to] on. */
internal fun shareBetween(value: Float, from: Float, to: Float): Float = ((value - from) / (to - from)).coerceIn(0f, 1f)

/** Begins and ends slowly. */
internal fun smooth(share: Float): Float = share * share * (3f - 2f * share)
