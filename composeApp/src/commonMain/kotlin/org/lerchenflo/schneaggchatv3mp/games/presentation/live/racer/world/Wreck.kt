package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.world

import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.CAR_WIDTH
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.CarState
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.RAIL_X
import kotlin.math.PI
import kotlin.math.sign

internal const val FLIGHT_SECONDS = 1.15f
private const val FLIGHT_HEIGHT = 1.9f
private const val SLIDE_BACK = 9f
private const val SPINS = 1.25f
private const val FLIPS = 1f
private const val LIES_BESIDE = 1.1f

/**
 * Whoever hits an oncoming vehicle flies over the rail beside the own way, so nobody has to drive through it.
 *
 * @param isOver it lies there already, for somebody who comes back into the race later.
 */
internal class Wreck(private val from: CarState, isOver: Boolean) {
    private val side = sign(from.x).toFloat().let { if (it == 0f) 1f else it }
    private val lands = side * (RAIL_X + CAR_WIDTH / 2 + LIES_BESIDE).toFloat()
    private var passed = if (isOver) FLIGHT_SECONDS else 0f

    var x = from.x.toFloat()
        private set
    var y = 0f
        private set
    var z = toWorldZ(from.place)
        private set
    var turn = 0f
        private set
    var roll = 0f
        private set

    fun follow(seconds: Float) {
        passed = minOf(passed + seconds, FLIGHT_SECONDS)
        val share = passed / FLIGHT_SECONDS
        val slowing = share * (2 - share)
        x = from.x.toFloat() + (lands - from.x.toFloat()) * slowing
        y = 4 * share * (1 - share) * FLIGHT_HEIGHT
        z = toWorldZ(from.place) + SLIDE_BACK * slowing
        turn = -side * SPINS * 2 * PI.toFloat() * slowing
        roll = -side * FLIPS * 2 * PI.toFloat() * share
    }
}
