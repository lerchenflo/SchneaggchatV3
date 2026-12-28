package org.lerchenflo.schneaggchatv3mp.games.domain.live.racer

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.sign
import kotlin.math.sin

// This file, RacerCars.kt, RacerTraffic.kt, RacerCar.kt, RacerHits.kt, RacerLean.kt and RacerRoad.kt are the same in the app and on the server (only the package differs),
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

/**
 * Pressed against the rail harder than [RAIL_PRESS] in a bend, in meters per second each second, the car loses its grip and slows down by
 * [RAIL_PRESS_BRAKE] for [RAIL_PRESS_MS] from then on, however soft crashes are: whoever does not brake for a sharp bend must not be faster.
 */
const val RAIL_PRESS = 12.0

/** The same in a hairpin: nobody gets around it along the rail. */
const val HAIRPIN_RAIL_PRESS = 4.0
const val RAIL_PRESS_BRAKE = 34.0
const val RAIL_PRESS_MS = 1_100L

/** In a hairpin so much longer for every meter per second above [HAIRPIN_HOLDS], up to [LONGEST_PRESS_MS]. */
private const val HAIRPIN_PRESS_MS = 80
private const val LONGEST_PRESS_MS = 3_000L
private const val HAIRPIN_HOLDS = 38 * KMH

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

/** What a slope adds in a second, for each meter it falls in a meter. */
const val GRAVITY = 9.81

/**
 * What the pedals do in one second at this [speed], [topSpeed] is that of the gas. The brake wins over the gas. [slope] as in [RacerRoad.slopeAt], it
 * counts neither for the brake nor for a boost.
 */
fun accelerationAt(speed: Double, hasGas: Boolean, hasBrake: Boolean, isBoosting: Boolean, car: CarValues, topSpeed: Double = car.topSpeed, slope: Double = 0.0): Double = when {
    hasBrake -> -BRAKE_FORCE
    isBoosting -> BOOST_FORCE
    speed > topSpeed -> -OVER_TOP_BRAKE
    hasGas -> car.gas * (GAS_FORCE * (1 - (speed / topSpeed) * (speed / topSpeed)) + GAS_AT_TOP) - GRAVITY * slope
    else -> -ROLL_OUT - AIR_DRAG * speed * speed - GRAVITY * slope
}

/** On a road without hairpins, see [RaceRules.lowestAt]. */
fun lowestSpeed(millis: Long, isPaceRising: Boolean): Double =
    if (isPaceRising) (MIN_SPEED + PACE_PER_MINUTE * millis / 60_000).coerceIn(MIN_SPEED, HIGHEST_PACE) else MIN_SPEED

/**
 * Never below [lowest]. Gas alone ends at the top speed of the [car], and one that is faster comes down to it, not below.
 * [power]: what hard hits have left of the top speed, from 0 to 1. A boost is always as fast as in a new car.
 */
fun speedAfter(
    speed: Double, seconds: Double, hasGas: Boolean, hasBrake: Boolean, isBoosting: Boolean, car: CarValues, lowest: Double = MIN_SPEED, power: Double = 1.0, slope: Double = 0.0,
): Double {
    val topSpeed = maxOf(car.topSpeed * power, lowest)
    val next = speed + accelerationAt(speed, hasGas, hasBrake, isBoosting, car, topSpeed, slope) * seconds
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

/** No bend is driven by itself: the wheel has to hold this many seconds of the pull to the outside. More makes every bend harder. */
const val BEND_SECONDS = 0.45

/** Nobody gets faster than this to the outside. */
private const val MOST_OUTWARDS = 24.0

/** One by the radius: from the first on a bend is a hairpin and pulls more than its radius says, from the second on by all of [HAIRPIN_PULL]. */
private const val HAIRPIN_FROM = 1 / 50.0
private const val HAIRPIN_FULL = 1 / 30.0
private const val HAIRPIN_PULL = 1.4

/** No hairpin pulls more than one with this radius in meters: about 35 to 40 km/h hold in all of them, however wide the road is. */
private const val HARDEST_HAIRPIN = 17.0

/** What a [bend] (see [RacerRoad.bendAt]) feels like for the tires. */
private fun pullOf(bend: Double): Double {
    val tightness = abs(bend)
    if (tightness <= HAIRPIN_FROM) return bend
    val pull = 1 + (HAIRPIN_PULL - 1) * smooth((tightness - HAIRPIN_FROM) / (HAIRPIN_FULL - HAIRPIN_FROM))
    return sign(bend) * minOf(tightness * pull, 1 / HARDEST_HAIRPIN)
}

/** The sideways speed that the wheel has to make up for in a bend, to the outside. [bend] as in [RacerRoad.bendAt]. */
fun outwardsIn(bend: Double, speed: Double): Double = -BEND_SECONDS * speed * speed * pullOf(bend)

/** How much of the pull to the outside the wheel does not hold, in meters per second each second. 0: it is turned enough. */
fun pressedOutwards(steer: Double, speed: Double, bend: Double, car: CarValues, control: Double = 1.0): Double =
    ((abs(outwardsIn(bend, speed)) - sidewaysFor(steer, speed, car) * control * sign(bend)) / BEND_SECONDS).coerceAtLeast(0.0)

/** How hard the car may be pressed against the rail in this [bend]. */
fun railPressIn(bend: Double): Double = if (abs(bend) > HAIRPIN_FROM) HAIRPIN_RAIL_PRESS else RAIL_PRESS

/** How long a car that is pressed too hard against the rail at this [speed] slows down. */
fun railPressMillis(bend: Double, speed: Double): Long =
    if (abs(bend) > HAIRPIN_FROM) (RAIL_PRESS_MS + ((speed - HAIRPIN_HOLDS).coerceAtLeast(0.0) * HAIRPIN_PRESS_MS).toLong()).coerceAtMost(LONGEST_PRESS_MS) else RAIL_PRESS_MS

/** Sideways speeds of a car whose tires hold. [wheel]: across its lane. [drift]: because the road has turned and the car has not. */
data class Steered(val wheel: Double = 0.0, val drift: Double = 0.0) {
    val sideways: Double get() = wheel + drift
}

/**
 * [before] is what it is [seconds] earlier. The car never follows a bend by itself, however gentle it is: with a straight wheel it goes straight on. The wheel
 * first turns the car with the road, and what is left of it back from where it drifts. Only the rest gets it across the lane. [control]: of the steering.
 */
fun steeredAfter(before: Steered, steer: Double, speed: Double, bend: Double, car: CarValues, seconds: Double, control: Double = 1.0): Steered {
    val wheel = sidewaysFor(steer, speed, car) * control
    val outwards = outwardsIn(bend, speed)
    val across = if (wheel * outwards >= 0) wheel else if (abs(wheel) > abs(outwards)) wheel + outwards else 0.0
    val notHeld = outwards + wheel - across
    val drift = (before.drift + notHeld / BEND_SECONDS * seconds).coerceIn(-MOST_OUTWARDS, MOST_OUTWARDS)
    val turnedBack = if (across * drift < 0) minOf(abs(drift), abs(across) / BEND_SECONDS * seconds) else 0.0
    return Steered(across + (before.wheel - across) * exp(-seconds / STEER_DELAY), drift - sign(drift) * turnedBack)
}

// ── A car that slides ──

/** Nobody turns farther than this away from the direction of the road, in radians: 100 degrees. */
const val MOST_TURN = 1.75

/** In radians and seconds. The wheel turns the car while it slides, a wheel turned the wrong way much less. */
const val SLIDE_STEERING = 6.0
const val SLIDE_WRONG_WAY = 0.3

/** The car comes back by itself, slowly. */
const val SLIDE_ALIGNS = 3.0
const val SLIDE_FADES = 2.0

/** What the tires take off in a second when the car stands across. */
const val SLIDE_BRAKES = 9.0

/** Sideways: what the wheel still does, and how much of the speed goes to where the car points. */
const val SLIDE_CONTROL = 0.3
const val SLIDE_FOLLOWS_NOSE = 0.05

/** As good as straight again. */
private const val STRAIGHT = 0.03
private const val HARDLY_TURNS = 0.3

/** [turn]: from the direction of the road to where the car points, in radians and positive to the right. [turnSpeed]: how fast that changes, in a second. */
class Turning(val turn: Double, val turnSpeed: Double)

/**
 * A sliding car [seconds] later, for short steps like [RacerCar.STEP_MS]. Whoever steers to the other side than the car points catches it: as soon as it
 * is straight the tires hold again, and both numbers are 0. [bend] as in [RacerRoad.bendAt]: the road turns away under the car.
 */
fun turnAfter(turn: Double, turnSpeed: Double, steer: Double, speed: Double, bend: Double, seconds: Double): Turning {
    val isWrongWay = steer * (if (turn == 0.0) turnSpeed else turn) > 0
    val byWheel = SLIDE_STEERING * steer.coerceIn(-1.0, 1.0) * if (isWrongWay) SLIDE_WRONG_WAY else 1.0
    val nextSpeed = turnSpeed + (byWheel - SLIDE_ALIGNS * sin(turn) - SLIDE_FADES * turnSpeed) * seconds
    val next = turn + (nextSpeed - speed * bend) * seconds
    val isCaught = turn * next < 0 || abs(next) < STRAIGHT && abs(nextSpeed) < HARDLY_TURNS
    return when {
        isCaught -> Turning(0.0, 0.0)
        abs(next) > MOST_TURN -> Turning(MOST_TURN * sign(next), 0.0)
        else -> Turning(next, nextSpeed)
    }
}

/** What is left of the [speed] of a sliding car, on top of [speedAfter]. */
fun speedInSlide(speed: Double, turn: Double, seconds: Double, lowest: Double): Double = (speed - SLIDE_BRAKES * abs(sin(turn)) * seconds).coerceAtLeast(lowest)

/** Instead of [sidewaysFor] while the car slides. */
fun sidewaysInSlide(steer: Double, speed: Double, turn: Double, car: CarValues): Double = sidewaysFor(steer, speed, car) * SLIDE_CONTROL + speed * SLIDE_FOLLOWS_NOSE * sin(turn)

/** Of something that is turned: how much room it takes in one direction. Straight it is [across], and [along] when it stands crosswise. */
fun extentOf(across: Double, along: Double, turn: Double): Double = if (turn == 0.0) across else hypot(across * cos(turn), along * sin(turn))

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
