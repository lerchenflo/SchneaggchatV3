package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.world

import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Spring

private const val SWINGS_PER_SECOND = 0.65f
private const val DAMPING = 0.28f

/** In radians, about 10 degrees. Also behind a car that goes round it doesn't fold up. */
private const val MOST_BENT = 0.18f

/** A trailer turns a bit later than its car and sways for a moment. */
internal class TrailerSwing(carTurn: Float) {
    private val spring = Spring(SWINGS_PER_SECOND, DAMPING, start = carTurn)

    /** Where the trailer looks while the car looks to [carTurn], both in radians. */
    fun follow(carTurn: Float, seconds: Float): Float = spring.follow(carTurn, seconds).coerceIn(carTurn - MOST_BENT, carTurn + MOST_BENT)
}
