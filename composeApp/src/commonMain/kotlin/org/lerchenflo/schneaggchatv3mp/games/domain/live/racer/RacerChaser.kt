package org.lerchenflo.schneaggchatv3mp.games.domain.live.racer

/**
 * LAST_DRIVER: a line that starts at [place] behind the field with [speed] and gets faster by [gain] in every second, so that the race ends. Whoever it catches
 * is out. In meters, seconds and since the start of the race: the phones draw it with the same formula.
 */
data class RacerChaser(val place: Double, val speed: Double, val gain: Double) {

    /**
     * In meters along the road, so many [millis] after the start of the race.
     * Keywords: line, chase, place, time, millis, formula
     */
    fun placeAt(millis: Long): Double = (millis.coerceAtLeast(0) / 1000.0).let { place + speed * it + gain * it * it / 2 }

    companion object {
        private const val STARTS_AT = -300.0

        /**
         * The usual driver gets about 5 minutes far, on a pass nobody is as fast. With no traffic to slow them down good drivers would never be caught there, so
         * without [hasTraffic] it gets faster sooner.
         * Keywords: line, chase, road, pass, speed, create, traffic
         */
        fun on(road: RacerRoad, hasTraffic: Boolean = true): RacerChaser = when {
            road.hairpins.isEmpty() -> RacerChaser(STARTS_AT, speed = 60 * KMH, gain = 40 * KMH / 60)
            hasTraffic -> RacerChaser(STARTS_AT, speed = 30 * KMH, gain = 15 * KMH / 60)
            else -> RacerChaser(STARTS_AT, speed = 30 * KMH, gain = 25 * KMH / 60)
        }
    }
}
