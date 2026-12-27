package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.world

import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.CarState
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.Shortcut
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.shareBetween
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.smooth
import kotlin.math.atan2

/** The road runs away from the viewer, its middle is x = 0. */
internal fun toWorldZ(place: Double): Float = -place.toFloat()

/** More than the wheels really turn, otherwise nobody sees it. */
private const val SHOWN_TURN = 1.7f

/** How far the car points aside because its driver steers. To the right is negative, as in every picture. */
internal val CarState.steeredAngle: Float get() = -atan2(sideways, speed).toFloat()

/** What is added to [angle] so that it is seen clearly, not more for one above [most]. */
internal fun shownFurther(angle: Float, most: Float): Float = (angle * (SHOWN_TURN - 1)).coerceIn(-most, most)

/** The same for a car that slides, that is how it really stands on the road. */
internal val CarState.slideAngle: Float get() = -turn.toFloat()

private const val FREE_FROM_RAIL = 4f

/**
 * From 0 to 1, how much a car leaves the road there or comes back to it: it goes straight on while the road turns away. Whoever stays in the lanes does not.
 */
internal fun Shortcut.freedomOf(place: Double, x: Double): Float {
    val aside = smooth(shareBetween((x * side).toFloat(), rail.toFloat() - FREE_FROM_RAIL, rail.toFloat()))
    val fromEnd = minOf(place - from, to - place).toFloat()
    val parts = (if (place < (from + to) / 2) leaves - from else to - joins).toFloat()
    return aside * smooth(shareBetween(fromEnd, 0f, 60f)) * (1f - smooth(shareBetween(fromEnd, parts + 20f, parts + 90f)))
}
