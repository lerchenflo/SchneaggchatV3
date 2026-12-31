package org.lerchenflo.schneaggchatv3mp.games.domain.live.racer

import kotlin.math.PI
import kotlin.math.abs

const val INDICATOR_MS = 1_500L
const val LANE_CHANGE_MS = 3_000L

/** For somebody who makes room for the light horn. */
const val QUICK_LANE_CHANGE_MS = 1_800L

/** How long a vehicle takes to move within its lane, see [Aside]. */
const val ASIDE_MS = 2_000L

/** [weight] as in [CarValues]: 1 is a normal car. */
enum class VehicleKind(val width: Double, val length: Double, val weight: Double) {
    SMALL_CAR(1.75, 4.0, 0.9),
    VAN(2.0, 5.6, 1.4),
    TRUCK(2.5, 11.0, 6.0),
    COACH(2.5, 12.5, 6.0),
    CAR_WITH_TRAILER(2.0, 8.5, 1.6),

    /** The destroyed car of a driver, whichever it was. */
    WRECK(CAR_WIDTH, 4.5, 1.0),

    /** Stands on the road with its ramp down behind it: who comes from behind drives up on it and jumps, see [rampHeightAt]. */
    RAMP_TRUCK(2.5, 11.0, 12.0),
}

/** How high the ramp of a [VehicleKind.RAMP_TRUCK] is at its front end, and how far beside its middle a car can drive on it, in meters. */
const val RAMP_TOP = 2.6
const val RAMP_HALF_WIDTH = 1.0

/** How much the ramp rises for every meter. */
val RAMP_SLOPE = RAMP_TOP / VehicleKind.RAMP_TRUCK.length

/** Changes to lane [to] at [at] and takes [lasts] for it, the indicator is on [INDICATOR_MS] before that until it is over. */
data class LaneChange(val at: Long, val to: Int, val lasts: Long = LANE_CHANGE_MS) {
    val endsAt: Long get() = at + lasts
}

/** Moves softly from [from] to [to] meters beside the middle of its lane, positive is away from the middle of the road on both sides. */
data class Aside(val at: Long, val from: Double, val to: Double) {
    fun metresAt(millis: Long): Double = from + (to - from) * smooth((millis - at).toDouble() / ASIDE_MS)
}

/**
 * Something ran into it and it is out of control from [at] on, see [slideAfter]. Within [lasts] it slides from [fromX] to [toX], meters
 * from the middle of the road and below 0 on the oncoming side, and turns from [fromTurns] to [toTurns] rounds, clockwise seen from
 * above. All that and its speed fade out evenly, then it stands there.
 */
data class Slide(val at: Long, val fromX: Double, val toX: Double, val fromTurns: Double, val toTurns: Double, val lasts: Long) {
    val endsAt: Long get() = at + lasts

    fun xAt(millis: Long): Double = fromX + (toX - fromX) * wayAt(millis)

    fun roundsAt(millis: Long): Double = fromTurns + (toTurns - fromTurns) * wayAt(millis)

    /** Of the speed at its begin. */
    fun speedLeftAt(millis: Long): Double = 1 - timeAt(millis)

    /** In seconds at the speed of its begin. */
    fun drivenAt(millis: Long): Double = lasts / 2000.0 * wayAt(millis)

    private fun timeAt(millis: Long): Double = ((millis - at).toDouble() / lasts).coerceIn(0.0, 1.0)

    private fun wayAt(millis: Long): Double = timeAt(millis).let { it * (2 - it) }
}

/**
 * A car of the traffic. It drives on with the same [speed]: at [at] its middle was at [place]. When the server changes something
 * (speed, lane), it sends the vehicle again with the same [id], anchored at a new [at].
 * [lane] is counted from the middle of the road, [look] picks the paint. [grumpy]: shows that it does not make room for a light horn.
 * [hasHazards]: in a jam or a wreck. [driverId]: whose car it was, only for a WRECK. [aside]: makes room for an emergency
 * lane, or for a light horn when there is only one lane. [slide]: begins at [at] and goes over [lane], [change] and [aside].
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
    val slide: Slide? = null,
) {
    private val hasDriver: Boolean get() = kind != VehicleKind.WRECK && kind != VehicleKind.RAMP_TRUCK && slide == null

    /**
     * The [car] and this one drive towards each other, on whatever side of the road, or it comes to a car that stands. One out of control or a wreck only stands in the way.
     * Keywords: head on, oncoming, against, direction, vehicle, closing
     */
    fun comesTowards(car: CarState, millis: Long): Boolean =
        hasDriver && velocityAt(millis).let { it * car.speed < 0 || abs(car.speed) < HARDLY_MOVES && abs(it) > HARDLY_MOVES }

    /**
     * How high the ramp is at a [place] of the road, in meters: 0 behind the truck, before it and for every other vehicle.
     * Keywords: ramp, truck, jump, height, deck
     */
    fun rampHeightAt(place: Double): Double {
        if (kind != VehicleKind.RAMP_TRUCK) return 0.0
        val along = place - (this.place - kind.length / 2)
        return if (along in 0.0..kind.length) along * RAMP_SLOPE else 0.0
    }

    private val velocity: Double get() = if (isOncoming) -speed else speed

    /** Along the road, below 0 for the oncoming ones. */
    fun velocityAt(millis: Long): Double = velocity * (slide?.speedLeftAt(millis) ?: 1.0)

    fun placeAt(millis: Long): Double = place + velocity * (slide?.drivenAt(millis) ?: ((millis - at) / 1000.0))

    fun xAt(millis: Long): Double = slide?.xAt(millis) ?: (laneXAt(millis) + (aside?.metresAt(millis) ?: 0.0) * if (isOncoming) -1 else 1)

    /** Across the road: one that stands crosswise blocks more of it. */
    fun widthAt(millis: Long): Double = extentAt(millis, across = kind.width, along = kind.length)

    fun lengthAt(millis: Long): Double = extentAt(millis, across = kind.length, along = kind.width)

    private fun extentAt(millis: Long, across: Double, along: Double): Double =
        extentOf(across, along, turn = (slide ?: return across).roundsAt(millis) * 2 * PI)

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
