package org.lerchenflo.schneaggchatv3mp.games.domain.live

import kotlin.math.exp

/** How far the shown place was from the true one [since] late news came. After [millis] about a third is left. */
class FadingOffset(private val start: Double, private val since: Long, private val millis: Double) {
    fun at(now: Long): Double = start * exp(-(now - since).coerceAtLeast(0) / millis)
}
