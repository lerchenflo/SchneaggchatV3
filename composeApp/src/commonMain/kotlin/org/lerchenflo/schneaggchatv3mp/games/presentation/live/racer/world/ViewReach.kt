package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.world

import kotlin.math.cos

/** More across the road than this, and one sees far in both directions. As a cosine, that is about 40 degrees. */
private const val ACROSS_BELOW = 0.75f

/** Which part of the road the [RacerCamera] sees: only that is laid down and filled with traffic. */
internal enum class ViewReach {
    AHEAD, BACK, BOTH;

    /**
     * The places that are seen from [place], so [far] where one looks and so [near] behind the camera. All in meters.
     * Keywords: range, visible, ahead, behind, places, distance
     */
    fun around(place: Double, far: Double, near: Double): ClosedFloatingPointRange<Double> =
        place - (if (this == AHEAD) near else far)..place + (if (this == BACK) near else far)

    companion object {
        /**
         * For somebody who looks to the right of the road by this [angle], in radians.
         * Keywords: view, direction, angle, ahead, back, sees
         */
        fun of(angle: Float): ViewReach = cos(angle).let { if (it > ACROSS_BELOW) AHEAD else if (it < -ACROSS_BELOW) BACK else BOTH }
    }
}
