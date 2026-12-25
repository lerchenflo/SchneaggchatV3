package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.world

import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.CarState
import kotlin.math.atan2

/** The road runs away from the viewer, its middle is x = 0. */
internal fun toWorldZ(place: Double): Float = -place.toFloat()

/** More than the wheels really turn, otherwise nobody sees it. */
private const val SHOWN_TURN = 1.7f

/** To the right is negative. */
internal val CarState.turn: Float get() = -atan2(sideways, speed).toFloat() * SHOWN_TURN
