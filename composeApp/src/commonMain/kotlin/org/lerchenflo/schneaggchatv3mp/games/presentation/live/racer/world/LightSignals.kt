package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.world

import kotlin.math.abs
import kotlin.math.sign

private const val FLASH_MILLIS = 130L
private const val FLASH_EVERY_MILLIS = 230L
private const val FLASHES = 2
private const val BLINK_MILLIS = 340L

/** Twice shortly after each other. [since]: when the driver flashed the lights, null: never. */
internal fun isFlashing(now: Long, since: Long?): Boolean {
    val passed = now - (since ?: return false)
    return passed in 0 until FLASHES * FLASH_EVERY_MILLIS && passed % FLASH_EVERY_MILLIS < FLASH_MILLIS
}

/** [passed]: since the indicator was switched on, it begins with light. */
internal fun isBlinkOn(passed: Long): Boolean = passed / BLINK_MILLIS % 2 == 0L

/** In meters per second, slower is only keeping the lane. */
private const val MOVES_ASIDE_FROM = 2.0
private const val KEPT_ON_MILLIS = BLINK_MILLIS * 2

/** The indicators of a computer driver: on towards the side it moves to, and a moment longer. */
internal class LaneChangeSignal {
    private var side = 0
    private var onSince = 0L
    private var lastMovedAt = 0L

    /** [sideways]: its speed to the right. Returns -1 for left, 1 for right, 0 when no lamp is lit. */
    fun litSide(sideways: Double, now: Long): Int {
        val movesTo = if (abs(sideways) > MOVES_ASIDE_FROM) sign(sideways).toInt() else 0
        if (movesTo != 0) lastMovedAt = now
        if (movesTo != 0 && movesTo != side) {
            side = movesTo
            onSince = now
        }
        if (now - lastMovedAt > KEPT_ON_MILLIS) side = 0
        return if (isBlinkOn(now - onSince)) side else 0
    }
}
