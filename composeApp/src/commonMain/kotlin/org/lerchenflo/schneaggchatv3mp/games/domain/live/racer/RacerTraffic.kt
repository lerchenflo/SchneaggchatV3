package org.lerchenflo.schneaggchatv3mp.games.domain.live.racer

const val INDICATOR_MS = 1_500L
const val LANE_CHANGE_MS = 4_000L

/** For somebody who makes room for the light horn. */
const val QUICK_LANE_CHANGE_MS = 2_400L

/** How long a vehicle takes to move within its lane, see [Aside]. */
const val ASIDE_MS = 2_000L

enum class VehicleKind(val width: Double, val length: Double) {
    SMALL_CAR(1.75, 4.0),
    VAN(2.0, 5.6),
    TRUCK(2.5, 11.0),
    COACH(2.5, 12.5),
    CAR_WITH_TRAILER(2.0, 8.5),

    /** The destroyed car of a driver, whichever it was. */
    WRECK(CAR_WIDTH, 4.5),
}

/** Changes to lane [to] at [at] and takes [lasts] for it, the indicator is on [INDICATOR_MS] before that until it is over. */
data class LaneChange(val at: Long, val to: Int, val lasts: Long = LANE_CHANGE_MS) {
    val endsAt: Long get() = at + lasts
}

/** Moves softly from [from] to [to] meters beside the middle of its lane, positive is away from the middle of the road on both sides. */
data class Aside(val at: Long, val from: Double, val to: Double) {
    fun metresAt(millis: Long): Double = from + (to - from) * smooth((millis - at).toDouble() / ASIDE_MS)
}

/**
 * A car of the traffic. It drives on with the same [speed]: at [at] its middle was at [place]. When the server changes something
 * (speed, lane), it sends the vehicle again with the same [id], anchored at a new [at].
 * [lane] is counted from the middle of the road, [look] picks the paint. [grumpy]: shows that it does not make room for a light horn.
 * [hasHazards]: in a jam or a wreck. [driverId]: whose car it was, only for a WRECK. [aside]: makes room for an emergency lane.
 */
data class Vehicle(
    val id: Int,
    val kind: VehicleKind,
    val isOncoming: Boolean,
    val lane: Int,
    val at: Long,
    val place: Double,
    val speed: Double,
    val change: LaneChange?,
    val look: Int,
    val grumpy: Boolean = false,
    val hasHazards: Boolean = false,
    val driverId: String? = null,
    val aside: Aside? = null,
) {
    /** Along the road, below 0 for the oncoming ones. */
    val velocity: Double get() = if (isOncoming) -speed else speed

    fun placeAt(millis: Long): Double = place + velocity * (millis - at) / 1000.0

    fun xAt(millis: Long): Double = laneXAt(millis) + (aside?.metresAt(millis) ?: 0.0) * if (isOncoming) -1 else 1

    private fun laneXAt(millis: Long): Double {
        val from = laneX(lane, isOncoming)
        val turn = change ?: return from
        return from + (laneX(turn.to, isOncoming) - from) * smooth((millis - turn.at).toDouble() / turn.lasts)
    }

    fun isIndicating(millis: Long): Boolean = change?.let { millis >= it.at - INDICATOR_MS && millis < it.endsAt } == true

    /** The lanes it needs from [millis] on: two while it changes. */
    fun lanesFrom(millis: Long): Set<Int> = change.let { turn ->
        when {
            turn == null -> setOf(lane)
            millis >= turn.endsAt -> setOf(turn.to)
            else -> setOf(lane, turn.to)
        }
    }
}
