package org.lerchenflo.schneaggchatv3mp.games.domain.live.racer

import kotlin.math.abs
import kotlin.math.sign

// This file, RacerCars.kt, RacerTraffic.kt, RacerCar.kt and RacerHits.kt are the same in the app and on the server (only the package differs),
// so that a phone and the server see the same race. Meters, meters per second, and milliseconds since the start of the race.
// Sideways 0 is the line in the middle of the road: positive is the own side, negative the side of the oncoming traffic.

/** Lanes for each direction: chosen in the lobby, from one to [MOST_LANES]. */
const val NORMAL_LANES = 3
const val MOST_LANES = 4
const val LANE_WIDTH = 3.5
const val SHOULDER_WIDTH = 1.4

/** The rails are this far from the middle. */
fun railX(lanes: Int): Double = lanes * LANE_WIDTH + SHOULDER_WIDTH

/** The same for every car somebody drives, however it looks. The lengths are in [CarValues]. */
const val CAR_WIDTH = 1.85

const val KMH = 1 / 3.6
const val START_SPEED = 80 * KMH

/** Slow enough to stay behind a jam. */
const val MIN_SPEED = 20 * KMH

/** In a race without a line the lowest speed rises by this every minute, up to [HIGHEST_PACE], so that it comes to an end. */
const val PACE_PER_MINUTE = 35 * KMH
const val HIGHEST_PACE = 160 * KMH

const val GAS_FORCE = 8.0
/** What is left of the gas right below the top speed. */
const val GAS_AT_TOP = 0.6
const val ROLL_OUT = 1.6
const val AIR_DRAG = 0.0006
const val BRAKE_FORCE = 12.0
const val BOOST_FORCE = 14.0
/** After a boost, back to the top speed. */
const val OVER_TOP_BRAKE = 5.0

/** Sideways at [START_SPEED] and at the top speed with the wheel turned fully. Slower than that the car turns by the same angle. */
const val SIDEWAYS_SLOW = 6.0
const val SIDEWAYS_FAST = 9.5
/** How fast the car follows the wheel: after this many seconds about two thirds of the way. */
const val STEER_DELAY = 0.12

const val RAIL_BRAKE = 6.0

const val SPIN_MS = 900L
/** Of the steering during a spin. */
const val SPIN_CONTROL = 0.4
const val PROTECTED_MS = 1_500L
/** So much longer at most, for a car that is still inside a vehicle when the protection ends. */
const val PROTECTED_INSIDE_MS = 1_000L

/** A push fades to a third in this many seconds. */
const val PUSH_FADE = 0.25

const val BOOST_MS = 3_000L
const val CLOSE_PASS_GAP = 0.8
const val CLOSE_PASS_SPEED = 120 * KMH
const val CLOSE_PASS_FILL = 0.15
const val CLOSE_ONCOMING_FILL = 0.25
/** In a jam there are many on both sides: all of it together is about one boost. */
const val CLOSE_JAM_FILL = 0.02
/** For every second on the wrong side with at least [CLOSE_PASS_SPEED]. */
const val WRONG_SIDE_FILL = 0.08

const val HORN_REACH = 90.0

/** The middle of a lane, 0 is the one next to the middle of the road. */
fun laneX(lane: Int, isOncoming: Boolean = false): Double = ((lane + 0.5) * LANE_WIDTH).let { if (isOncoming) -it else it }

/** From 0 to 1 with a soft start and end. */
fun smooth(share: Double): Double = share.coerceIn(0.0, 1.0).let { it * it * (3 - 2 * it) }

/** What the pedals do in one second at this [speed], [topSpeed] is that of the gas. The brake wins over the gas. */
fun accelerationAt(speed: Double, hasGas: Boolean, hasBrake: Boolean, isBoosting: Boolean, car: CarValues, topSpeed: Double = car.topSpeed): Double = when {
    hasBrake -> -BRAKE_FORCE
    isBoosting -> BOOST_FORCE
    speed > topSpeed -> -OVER_TOP_BRAKE
    hasGas -> car.gas * (GAS_FORCE * (1 - (speed / topSpeed) * (speed / topSpeed)) + GAS_AT_TOP)
    else -> -ROLL_OUT - AIR_DRAG * speed * speed
}

/** Nobody drives slower than this at [millis], the same for everybody. */
fun lowestSpeed(millis: Long, isPaceRising: Boolean): Double =
    if (isPaceRising) (MIN_SPEED + PACE_PER_MINUTE * millis / 60_000).coerceIn(MIN_SPEED, HIGHEST_PACE) else MIN_SPEED

/**
 * Never below [lowest]. Gas alone ends at the top speed of the [car], and one that is faster comes down to it, not below.
 * [power]: what hard hits have left of the top speed, from 0 to 1. A boost is always as fast as in a new car.
 */
fun speedAfter(
    speed: Double, seconds: Double, hasGas: Boolean, hasBrake: Boolean, isBoosting: Boolean, car: CarValues, lowest: Double = MIN_SPEED, power: Double = 1.0,
): Double {
    val topSpeed = maxOf(car.topSpeed * power, lowest)
    val next = speed + accelerationAt(speed, hasGas, hasBrake, isBoosting, car, topSpeed) * seconds
    return when {
        isBoosting -> minOf(next, car.boostSpeed)
        speed <= topSpeed -> minOf(next, topSpeed)
        hasBrake -> next
        else -> maxOf(next, topSpeed)
    }.coerceAtLeast(lowest)
}

/** Sideways speed for a wheel turned by [steer], -1 to 1. */
fun sidewaysFor(steer: Double, speed: Double, car: CarValues): Double {
    val share = (speed - START_SPEED) / (car.topSpeed - START_SPEED)
    val most = if (speed < START_SPEED) SIDEWAYS_SLOW * speed / START_SPEED else SIDEWAYS_SLOW + (SIDEWAYS_FAST - SIDEWAYS_SLOW) * share.coerceAtMost(1.0)
    return car.steering * steer.coerceIn(-1.0, 1.0) * most
}

/** How far two things overlap whose middles are [distance] apart. Negative: the gap between them. */
fun overlap(distance: Double, sizeA: Double, sizeB: Double): Double = (sizeA + sizeB) / 2 - abs(distance)

/** To which side of [other] something at [x] is: -1 or 1. */
fun sideOf(x: Double, other: Double): Double = sign(x - other).let { if (it == 0.0) 1.0 else it }

/** How much a close pass of [vehicle] fills the boost. */
fun closePassFill(vehicle: Vehicle): Double = when {
    vehicle.aside != null -> CLOSE_JAM_FILL
    vehicle.isOncoming -> CLOSE_ONCOMING_FILL
    else -> CLOSE_PASS_FILL
}
