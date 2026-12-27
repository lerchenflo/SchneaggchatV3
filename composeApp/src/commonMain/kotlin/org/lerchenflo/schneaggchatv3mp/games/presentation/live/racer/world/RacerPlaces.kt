package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.world

import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.CarState
import kotlin.math.atan2

/** The road runs away from the viewer, its middle is x = 0. */
internal fun toWorldZ(place: Double): Float = -place.toFloat()

/** More than the wheels really turn, otherwise nobody sees it. */
private const val SHOWN_TURN = 1.7f

/** How far the car points aside because its driver steers. To the right is negative, as in every picture. */
internal val CarState.steeredAngle: Float get() = -atan2(sideways, speed).toFloat() * SHOWN_TURN

/** The same for a car that slides, that is how it really stands on the road. */
internal val CarState.slideAngle: Float get() = -turn.toFloat()
