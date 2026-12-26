package org.lerchenflo.schneaggchatv3mp.games.domain.live.racer

import org.lerchenflo.schneaggchatv3mp.games.domain.live.BlinkerSide
import kotlin.math.floor

/** In meters from the middle of the next lane, there the car has changed lanes. */
private const val ARRIVED_WITHIN = 0.6

/** What the driver has switched on, starting with [before]. The hazard lights go over the sides and stay until they are switched off. */
class BlinkerSwitch(before: BlinkerSide) {
    private var hasHazards = before == BlinkerSide.HAZARD
    private var side = if (hasHazards) BlinkerSide.OFF else before

    /** Where the car goes to with the blinker on, as in [CarState.x]. */
    private var wantedX: Double? = null

    val chosen: BlinkerSide get() = if (hasHazards) BlinkerSide.HAZARD else side

    /** The same button again switches it off. [x]: where the car is. */
    fun press(button: BlinkerSide, x: Double) {
        if (button == BlinkerSide.HAZARD) {
            hasHazards = !hasHazards
            return
        }
        side = if (button == side) BlinkerSide.OFF else button
        wantedX = when (side) {
            BlinkerSide.LEFT -> middleOfLaneAt(x - LANE_WIDTH)
            BlinkerSide.RIGHT -> middleOfLaneAt(x + LANE_WIDTH)
            BlinkerSide.OFF, BlinkerSide.HAZARD -> null
        }
    }

    /** Off by itself once the car is in the next lane. */
    fun follow(x: Double) {
        val wanted = wantedX ?: return
        val hasArrived = if (side == BlinkerSide.LEFT) x <= wanted + ARRIVED_WITHIN else x >= wanted - ARRIVED_WITHIN
        if (!hasArrived) return
        side = BlinkerSide.OFF
        wantedX = null
    }
}

private fun middleOfLaneAt(x: Double): Double = (floor(x / LANE_WIDTH) + 0.5) * LANE_WIDTH
