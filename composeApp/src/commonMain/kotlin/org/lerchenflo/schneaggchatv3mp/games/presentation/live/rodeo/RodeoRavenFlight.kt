package org.lerchenflo.schneaggchatv3mp.games.presentation.live.rodeo

import org.lerchenflo.schneaggchatv3mp.games.domain.live.RodeoAttack
import org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggrodeo.RodeoRavenUi
import org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggrodeo.engine.HORSE_X
import kotlin.math.sin

private const val FLIGHT_SECONDS = 1.4f
private const val FLOCK_SIZE = 3
private const val FLOCK_SPACING = 7f
private const val START_HEIGHT = 52f
private const val END_HEIGHT = 26f
/** So far beyond the edge that nothing of a raven shows yet. */
private const val OUTSIDE = 10f

/** The ravens of [attack] coming in from where their sender rides, until they join the ones behind the horse. */
internal class RodeoRavenFlight(val attack: RodeoAttack, private val isFromAhead: Boolean) {
    private var seconds = 0f

    val hasArrived: Boolean get() = seconds >= FLIGHT_SECONDS

    fun step(dt: Float) {
        seconds += dt
    }

    fun ui(worldWidth: Float): List<RodeoRavenUi> = List(FLOCK_SIZE) { index ->
        val share = (seconds / FLIGHT_SECONDS).coerceIn(0f, 1f)
        val startX = if (isFromAhead) worldWidth + OUTSIDE + index * FLOCK_SPACING else -OUTSIDE - index * FLOCK_SPACING
        val endX = HORSE_X - OUTSIDE - index * FLOCK_SPACING
        RodeoRavenUi(
            x = startX + (endX - startX) * share,
            height = START_HEIGHT + (END_HEIGHT - START_HEIGHT) * share + 2f * sin(seconds * 5f + index),
            flap = sin(seconds * 16f + index * 2.1f),
            tiltDeg = 10f,
            facingLeft = isFromAhead,
        )
    }
}
