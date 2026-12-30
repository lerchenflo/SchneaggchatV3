package org.lerchenflo.schneaggchatv3mp.games.domain.live.racer

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.round
import kotlin.math.sign
import kotlin.math.sin

// This file, RacerCars.kt, RacerTraffic.kt, RacerCar.kt, RacerHits.kt, RacerLean.kt and RacerRoad.kt are the same in the app and on the server (only the package differs),
// so that a phone and the server see the same race. Meters, meters per second, and milliseconds since the start of the race.
// Sideways 0 is the line in the middle of the road: positive is the own side, negative the side of the oncoming traffic.
// A car goes where its nose points. The road never turns or moves it: it only turns away under the car, see [RacerCar].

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

const val GAS_FORCE = 14.0
/** What is left of the gas right below the top speed. */
const val GAS_AT_TOP = 0.6
const val ROLL_OUT = 1.6
const val AIR_DRAG = 0.0006
const val BRAKE_FORCE = 20.0

/** Who keeps the brake pressed after standing still rolls back, up to this fast. */
const val REVERSE_SPEED = 30 * KMH
const val REVERSE_FORCE = 4.0
const val BOOST_FORCE = 22.0
/** After a boost, back to the top speed. */
const val OVER_TOP_BRAKE = 5.0

/** How far to the side the wheel gets the car when it is turned fully, see [turnRateFor]: at [FULL_GRIP_SPEED], and at [FAST_GRIP_SPEED] or faster. */
const val SIDEWAYS_MOST = 9.5
const val SIDEWAYS_FAST = 15.2
const val FAST_GRIP_SPEED = 200 * KMH

/** Slower than this the wheel gets it less far. Any lower and turning the wheel fully would already make a car slide, see [SLIDES_FROM_TURNING]. */
const val FULL_GRIP_SPEED = 65 * KMH

/** How fast the car follows the wheel: after this many seconds about two thirds of the way. */
const val STEER_DELAY = 0.12

/** Along the rail, in a second. Below [RAIL_BRAKES_FULLY_FROM] less and less of it, or the gas would hardly get a slow car away from there. */
const val RAIL_BRAKE = 6.0
const val RAIL_BRAKES_FULLY_FROM = 50 * KMH

/** Of the speed into the rail, so much is lost along it too. */
const val RAIL_FRICTION = 0.4

/** Of what a rail has to hold in a bend, see [railPressure]: so much of it slows the car down. With every [CrashImpact], or not braking would be free. */
const val RAIL_PRESS_BRAKE = 2.0

/** Without damage only the speed can pay for it. */
const val RAIL_PRESS_BRAKE_UNHARMED = 12.0

/** And so long it gets no gas afterwards. */
const val RAIL_PRESS_NO_GAS_MS = 1_500L

/** In meters per second in a second: less than this is only leaning, and costs no health. */
const val RAIL_PRESS_FROM = 2.0

/** Pressed on hurts like a hit with the speed that the pressure gives a car in so many seconds. */
const val RAIL_PRESS_SECONDS = 1.6

/** The rail turns the nose along itself, so fast in radians per second. Only nearly straight into it (steeper than 80 degrees) the car stops and needs the reverse gear. */
const val RAIL_TURNS = 5.0
const val RAIL_TURNS_UP_TO = 1.4

/** Slower than this it also does so right beside the rail, or the gas would push the car back into it again and again. */
const val RAIL_FREES_BELOW = 40 * KMH

const val SPIN_MS = 900L
/** Of the steering during a spin. */
const val SPIN_CONTROL = 0.4
const val PROTECTED_MS = 1_500L
/** So much longer at most, for a car that is still inside a vehicle when the protection ends. */
const val PROTECTED_INSIDE_MS = 1_000L

const val BOOST_MS = 3_000L
const val CLOSE_PASS_GAP = 0.8
const val CLOSE_PASS_SPEED = 120 * KMH
const val CLOSE_PASS_FILL = 0.15
const val CLOSE_ONCOMING_FILL = 0.25
/** In a jam there are many on both sides: all of it together is about one boost. */
const val CLOSE_JAM_FILL = 0.02
/** For every second on the wrong side with at least [CLOSE_PASS_SPEED]. */
const val WRONG_SIDE_FILL = 0.08
/** For every second on a road without traffic, wherever the car is: nobody can be passed there, and the wrong side is no risk. */
const val EMPTY_ROAD_FILL = 0.04

/**
 * How much of the boost the road gives in a second at this [speed], from 0 to 1, without close passes and drifting. [hasTraffic]: other vehicles drive in this race.
 * Keywords: boost, fill, wrong side, empty road, traffic, second
 */
fun roadFillFor(isOnWrongSide: Boolean, speed: Double, hasTraffic: Boolean): Double = when {
    !hasTraffic -> EMPTY_ROAD_FILL
    isOnWrongSide && speed >= CLOSE_PASS_SPEED -> WRONG_SIDE_FILL
    else -> 0.0
}

const val HORN_REACH = 90.0

/** The middle of a lane, 0 is the one next to the middle of the road. */
fun laneX(lane: Int, isOncoming: Boolean = false): Double = ((lane + 0.5) * LANE_WIDTH).let { if (isOncoming) -it else it }

/** From 0 to 1 with a soft start and end. */
fun smooth(share: Double): Double = share.coerceIn(0.0, 1.0).let { it * it * (3 - 2 * it) }

/**
 * Something that is 0, gets to 1 [within] some meters with a soft start, and goes back to 0 at the end of its [length] in the same way.
 * [RacerRoad] and the ways of [RacerShortcuts] climb with it.
 */
class SoftStretch(val length: Double, private val within: Double) {
    /** All of it together, see [sumTo]. */
    val sum: Double get() = length - within

    /**
     * From 0 to 1, so many meters [along] it.
     * Keywords: soft, share, ramp, stretch, slope
     */
    fun at(along: Double): Double = smooth(minOf(along, length - along) / within)

    /**
     * All of [at] added up from the start until [along], in meters.
     * Keywords: sum, integral, height, stretch, slope
     */
    fun sumTo(along: Double): Double = when {
        along <= 0 -> 0.0
        along >= length -> sum
        along > length / 2 -> sum - sumFromEnd(length - along)
        else -> sumFromEnd(along)
    }

    private fun sumFromEnd(meters: Double): Double {
        val share = (meters / within).coerceAtMost(1.0)
        return if (share < 1) within * share * share * share * (1 - share / 2) else meters - within / 2
    }
}

/** What a slope adds in a second, for each meter it falls in a meter. */
const val GRAVITY = 9.81

/**
 * What the pedals do in one second at this [speed], [topSpeed] is that of the gas. The brake wins over the gas. [slope] as in [RacerRoad.slopeAt], it
 * counts neither for the brake nor for a boost. [mostGas]: more than this the tires can't bring onto the ground, in meters per second in a second.
 * Keywords: acceleration, gas, brake, boost, slope, traction, speed
 */
fun accelerationAt(speed: Double, hasGas: Boolean, hasBrake: Boolean, isBoosting: Boolean, car: CarValues, topSpeed: Double = car.topSpeed, slope: Double = 0.0, mostGas: Double = Double.MAX_VALUE): Double = when {
    hasBrake -> -BRAKE_FORCE
    isBoosting -> BOOST_FORCE
    speed > topSpeed -> -OVER_TOP_BRAKE
    hasGas -> minOf(car.gas * (GAS_FORCE * (1 - (speed / topSpeed) * (speed / topSpeed)) + GAS_AT_TOP), mostGas) - GRAVITY * slope
    else -> -ROLL_OUT - AIR_DRAG * speed * speed - GRAVITY * slope
}

/**
 * Along the nose, below 0 backwards. Gas alone ends at the top speed of the [car], and one that is faster comes down to it, not below.
 * [power]: what hard hits have left of the top speed, from 0 to 1. A boost is always as fast as in a new car. [slope] in the direction of the nose.
 * The handbrake locks the rear wheels, so gas and boost do nothing then. [mostGas] as in [accelerationAt]. [canRoll]: without a pedal the car rolls down a slope, also backwards.
 * Keywords: speed, gas, brake, boost, reverse, hill, accelerate, seconds
 */
fun forwardAfter(forward: Double, seconds: Double, controls: Controls, isBoosting: Boolean, car: CarValues, power: Double = 1.0, slope: Double = 0.0, mostGas: Double = Double.MAX_VALUE, canRoll: Boolean = false): Double {
    val isFree = canRoll && !isBoosting && !controls.hasGas && !controls.hasBrake && !controls.hasHandbrake
    if (isFree && forward < ROLLS_FREE_UP_TO && GRAVITY * abs(slope) > ROLLS_FROM) return rolledAfter(forward, seconds, slope)
    val topSpeed = car.topSpeed * power
    // Beside a rail a tiny rest of the speed never goes away, that is standing too
    if (forward < 0 || forward < STANDS && controls.hasBrake) return backwardsAfter(forward, seconds, controls, car, slope)
    val isLocked = controls.hasHandbrake && !controls.hasBrake
    val next = forward + (if (isLocked) -HANDBRAKE_FORCE else accelerationAt(forward, controls.hasGas, controls.hasBrake, isBoosting, car, topSpeed, slope, mostGas)) * seconds
    return when {
        isBoosting -> minOf(next, car.boostSpeed)
        // Also the end of rolling out: the reverse gear comes in the next step
        next < 0 -> 0.0
        forward <= topSpeed -> minOf(next, topSpeed)
        controls.hasBrake -> next
        else -> maxOf(next, topSpeed)
    }
}

/** A car that nobody holds rolls from this pull on, in meters per second in a second, up to this fast forwards and never faster than this backwards, in meters per second. */
private const val ROLLS_FROM = 0.4
private const val ROLLS_FREE_UP_TO = 6.0
private const val ROLLS_BACK_AT_MOST = 12.0

/** What the tires of a car made for the land bring onto it at most, in meters per second in a second. A street car has less of it, see [CarValues.gripOn]. */
const val TRACTION = 1.6 * GRAVITY

/**
 * The speed along the nose of a slow car that nobody holds, after so many [seconds] on a [slope].
 * Keywords: roll, slope, downhill, backwards, neutral, stand
 */
private fun rolledAfter(forward: Double, seconds: Double, slope: Double): Double {
    val direction = if (forward != 0.0) sign(forward) else -sign(slope)
    return (forward + (-GRAVITY * slope - ROLLS_FROM * direction) * seconds).coerceAtLeast(-ROLLS_BACK_AT_MOST)
}

/**
 * In the reverse gear, or after a hit that has turned the car around: then it is faster than the gear and rolls out.
 * Keywords: reverse, gear, backwards, speed, gas, brake, roll
 */
private fun backwardsAfter(forward: Double, seconds: Double, controls: Controls, car: CarValues, slope: Double): Double = when {
    controls.hasGas && !controls.hasBrake -> forward + (car.gas * (GAS_FORCE + GAS_AT_TOP) + BRAKE_FORCE / 2 - GRAVITY * slope) * seconds
    forward < -REVERSE_SPEED -> minOf(forward + OVER_TOP_BRAKE * seconds, -REVERSE_SPEED)
    controls.hasBrake -> maxOf(forward - REVERSE_FORCE * seconds, -REVERSE_SPEED)
    else -> minOf(forward + 2 * ROLL_OUT * seconds, 0.0)
}

/**
 * Sideways speed that the wheel turned by [steer], -1 to 1, gives a car within [BEND_SECONDS].
 * Keywords: steer, wheel, sideways, grip, tires, speed, bend
 */
fun sidewaysFor(steer: Double, speed: Double, car: CarValues): Double {
    val fast = ((speed - FULL_GRIP_SPEED) / (FAST_GRIP_SPEED - FULL_GRIP_SPEED)).coerceIn(0.0, 1.0)
    val most = if (speed < FULL_GRIP_SPEED) SIDEWAYS_MOST * speed / FULL_GRIP_SPEED else SIDEWAYS_MOST + (SIDEWAYS_FAST - SIDEWAYS_MOST) * fast
    return car.steering * steer.coerceIn(-1.0, 1.0) * most
}

const val BEND_SECONDS = 0.45

/** Nobody turns in a smaller circle, in meters. */
const val SMALLEST_CIRCLE = 6.0

/**
 * In radians per second, positive to the right: how fast the wheel turned by [steer] turns the nose of a car that drives [forward]. Backwards the other way
 * around. The force to the side stays the same however tight the bend is, so whoever is too fast for it goes on to the outside.
 * Keywords: steer, wheel, turn, rate, radians, nose, circle
 */
fun turnRateFor(steer: Double, forward: Double, car: CarValues): Double {
    val pace = abs(forward)
    if (pace < STANDS) return 0.0
    val mostInCircle = pace / SMALLEST_CIRCLE
    return (sidewaysFor(steer, pace, car) / BEND_SECONDS / pace).coerceIn(-mostInCircle, mostInCircle) * sign(forward)
}

/** Of the way to the side that [sidewaysFor] gives, so much comes at once, see [turnAtOnceFor]. With all of it the car is nervous. */
const val AT_ONCE_SHARE = 0.75

/** After this many seconds about two thirds of it are there. */
const val AT_ONCE_SECONDS = 0.12

/**
 * In radians, positive to the right: how far the wheel turned by [steer] turns a car that drives [forward] right away, on top of [turnRateFor]. It is turned back
 * with the wheel. Without it a driver who changes sides would first have to undo the whole last turn. A bend is no easier with it: held still it adds nothing.
 * Keywords: steer, wheel, at once, direct, angle, reaction, counter steer
 */
fun turnAtOnceFor(steer: Double, forward: Double, car: CarValues): Double =
    if (forward <= 0) 0.0 else AT_ONCE_SHARE * asin((sidewaysFor(steer, forward, car) / maxOf(forward, START_SPEED)).coerceIn(-0.5, 0.5))

/**
 * The fastest that holds in a [bend] (one by its radius) with the wheel turned by [steer] at most.
 * Keywords: fastest, speed, bend, limit, hold, tires, radius
 */
fun paceFor(bend: Double, car: CarValues, steer: Double = 1.0): Double {
    val tightness = abs(bend)
    if (tightness * car.boostSpeed <= turnRateFor(steer, car.boostSpeed, car)) return car.boostSpeed
    var slow = 0.0
    var fast = car.boostSpeed
    repeat(20) {
        val pace = (slow + fast) / 2
        if (tightness * pace <= turnRateFor(steer, pace, car)) slow = pace else fast = pace
    }
    return slow
}

/**
 * How hard a car is pressed against the outer rail of a [bend] (one by its radius), in meters per second in a second: what the bend needs and the tires don't
 * hold, also with the wheel turned fully. 0 when they hold it. At the rail a fast car has only [SIDEWAYS_MOST], or going along it would be cheaper than braking.
 * Keywords: rail, wall, press, bend, outside, force, tires
 */
fun railPressure(bend: Double, speed: Double, car: CarValues): Double {
    val pace = abs(speed)
    val holds = minOf(pace * turnRateFor(1.0, pace, car), car.steering * SIDEWAYS_MOST / BEND_SECONDS)
    return (pace * abs(bend * speed) - holds).coerceAtLeast(0.0)
}

/** Slower than this a car stands. */
const val STANDS = 0.05

// ── Tires ──

/** What a car goes sideways to its nose fades to a third in this many seconds, as long as the tires hold. Longer, and the wheel alone would make a fast car slide. */
const val TIRES_SECONDS = 0.06

/** Faster sideways to the nose, or turning faster than a wheel can turn it, and the car slides. In meters and radians per second. */
const val SLIDES_FROM = 2.8
const val SLIDES_FROM_TURNING = 1.5

/** What the tires still take off in a second while the car slides sideways. */
const val SLIDE_GRIP = 16.0

/** In radians and seconds. The wheel turns the nose while the car slides, a wheel turned the wrong way much less. */
const val SLIDE_STEERING = 6.0
const val SLIDE_WRONG_WAY = 0.3

/** The nose swings back to where the car moves, not to the road. */
const val SLIDE_ALIGNS = 3.0
const val SLIDE_FADES = 2.0

/** Farther than this nobody is turned away from where the car moves, except with a HARD crash, in radians: 85 degrees. */
const val MOST_SLIDE = 1.48

/**
 * What is left of the speed across the nose, [aside] in meters per second, so many [seconds] later.
 * Keywords: tires, grip, sideways, slide, fade, drift
 */
fun asideAfter(aside: Double, seconds: Double): Double =
    if (abs(aside) <= SLIDES_FROM) aside * exp(-seconds / TIRES_SECONDS) else aside - sign(aside) * SLIDE_GRIP * seconds

/**
 * How fast the nose turns [seconds] later. While the tires hold it follows the wheel. In a slide it swings back to where the car moves; [canTurnAround]: past
 * 90 degrees nothing brings it back any more, then it goes on until the car rolls backwards. [offCourse]: from where the car moves to where the nose points.
 * Keywords: turn, speed, slide, spin, steer, nose, around, radians
 */
fun turnSpeedAfter(turnSpeed: Double, wheel: Double, steer: Double, offCourse: Double, isSliding: Boolean, canTurnAround: Boolean, seconds: Double): Double {
    if (!isSliding) return wheel + (turnSpeed - wheel) * exp(-seconds / STEER_DELAY)
    val isTurnedAround = canTurnAround && abs(offCourse) > PI / 2
    val isWrongWay = steer * (if (abs(offCourse) < 0.01) turnSpeed else offCourse) > 0
    val byWheel = if (isTurnedAround) 0.0 else SLIDE_STEERING * steer.coerceIn(-1.0, 1.0) * if (isWrongWay) SLIDE_WRONG_WAY else 1.0
    val aligns = SLIDE_ALIGNS * sin(offCourse) * if (isTurnedAround) -1 else 1
    val next = turnSpeed + (byWheel - aligns - SLIDE_FADES * turnSpeed) * seconds
    return if (!canTurnAround && abs(offCourse) >= MOST_SLIDE && next * offCourse > 0) 0.0 else next
}

// ── Drift ──
// The handbrake breaks the rear wheels loose, but only for a driver who has turned in. From then on it is up to the wheel: into the bend the car turns farther
// across, a bit against it the drift is held, and with the wheel straight or without gas the tires get hold of the road again. In a drift the driver has the car
// under control, that is the difference to a slide.

/** The locked rear wheels slow the car down, in meters per second in a second. */
const val HANDBRAKE_FORCE = 7.0

/** Slower, or with the wheel turned less, the handbrake only brakes: nobody drifts without wanting to. */
const val DRIFT_FROM_SPEED = 20 * KMH
const val DRIFT_FROM_STEER = 0.4
const val DRIFT_ENDS_SPEED = 9 * KMH

/** Full gas in a really sharp turn breaks the rear wheels loose too, only between these speeds and after so many seconds. Only for people, see [RacerCar]. */
const val GAS_SLIDE_FROM_SPEED = 15 * KMH
const val GAS_SLIDE_UNTIL_SPEED = 60 * KMH
const val GAS_SLIDE_STEER = 0.9
const val GAS_SLIDE_AFTER = 0.6

/** How far across a car can stand in a drift, in radians: 40 degrees. Farther it looks like sliding sideways and not like driving. */
private const val DRIFT_WIDEST = 0.7

/** Less than this far across (10 degrees) the gas alone doesn't keep the rear wheels loose. A short tap of the handbrake is no drift. */
private const val DRIFT_LOOSE_FROM = 0.17

/** The wheel turned fully into the bend turns the car so much farther across in a second, with the handbrake and with the gas alone. In radians. */
private const val DRIFT_OPENS_WITH_HANDBRAKE = 1.5
private const val DRIFT_OPENS_WITH_GAS = 0.6

/** The wheel has to be turned this far for that. With the gas alone more, or nobody would get out of a drift in a bend that goes on. Below it counts as straight. */
private const val DRIFT_OPENS_FROM_STEER = 0.3
private const val DRIFT_OPENS_WITH_GAS_FROM_STEER = 0.5
private const val DRIFT_WIDEST_SECONDS = 0.15

/**
 * The wheel against the bend holds the drift from the first to the last of these, in between fully. A hand is never quite still, so less than the first one is
 * straight and ends the drift. Beyond the last one it holds less and less, or nobody would get into the next bend.
 */
private const val DRIFT_HELD_FROM = 0.2
private const val DRIFT_HELD_FULLY_FROM = 0.35
private const val DRIFT_HELD_UNTIL = 0.75

/** The farther against the bend, the less across a drift is held, in radians: from 31 degrees down to 17. That is how a driver makes the bend wider. */
private const val DRIFT_HELD_ANGLE = 0.55
private const val DRIFT_HELD_LESS = 0.25
private const val DRIFT_HELD_LESS_FROM = 0.35
private const val DRIFT_HELD_LEAST_FROM = 0.7
private const val DRIFT_HELD_SECONDS = 0.5

/** How the car straightens up again, see [closingAfter]: with the wheel straight, without gas, and without gas from [DRIFT_FAR_ACROSS] radians (34 degrees) on. */
private const val DRIFT_CLOSES_SECONDS = 0.4
private const val DRIFT_CLOSES_WITHOUT_GAS_SECONDS = 0.22
private const val DRIFT_CLOSES_FAR_ACROSS_SECONDS = 0.4
private const val DRIFT_FAR_ACROSS = 0.6
private const val DRIFT_CLOSES_AT_LEAST = 0.4
private const val DRIFT_NOSE_SECONDS = 0.05

/** Of what the tires hold in a bend, so much is left as soon as the rear wheels are loose, and so much more far across. */
private const val DRIFT_LEAST_HOLD = 0.75
private const val DRIFT_HOLD_MORE = 0.3
private const val DRIFT_FULL_ANGLE = 0.55
private const val DRIFT_HOLD_BY_WHEEL_IN = 0.15
private const val DRIFT_HOLD_BY_WHEEL_AGAINST = 0.3
private const val DRIFT_CIRCLES_AT_MOST = 2.0

/** With gas the car gets to the speed that fits the angle: slow and in a tight circle far across, fast and wide with a small angle. */
private const val DRIFT_SLOW = 50 * KMH
private const val DRIFT_FAST = 115 * KMH
private const val DRIFT_FAST_ANGLE = 0.25
private const val DRIFT_LEAST_ANGLE = 0.17
private const val DRIFT_GAS = 7.0
private const val DRIFT_SLOWS = 6.0
private const val DRIFT_SPEED_SECONDS = 0.35
private const val DRIFT_ROLL_OUT = 6.0

/** A drift is over when the tires would hold: less aside than [SLIDES_FROM], and then turning slower than [SLIDES_FROM_TURNING]. */
private const val DRIFT_ENDS_ASIDE = 2.6
private const val DRIFT_ENDS_TURNING = 1.2

/** Of the boost for every second of a drift, but only from this speed on along the race, or one could collect it in circles. */
const val DRIFT_FILL = 0.12
const val DRIFT_FILL_FROM = 50 * KMH

/** With gas a drift gets only so much faster than the car was when it began, in meters per second. */
const val DRIFT_GAINS = 10 * KMH

/**
 * To which side a drift begins now, 1 to the right and -1 to the left, 0: none. [steer] is what the ground leaves of the wheel.
 * Keywords: drift, start, handbrake, e-brake, side, rear, loose
 */
fun driftFrom(state: CarState, controls: Controls, steer: Double): Int = when {
    !controls.hasHandbrake || state.isDrifting || state.isSliding || state.forward < DRIFT_FROM_SPEED || abs(steer) < DRIFT_FROM_STEER -> 0
    else -> sign(steer).toInt()
}

/**
 * How fast a car turns farther across in a drift, in radians per second, below 0: it straightens up. [angle] is how far across it stands now, the wheel is turned
 * [into] the bend, from -1 (against it) to 1. [isBreakingLoose]: the handbrake, or the gas in a sharp slow turn, keeps the rear wheels loose.
 * Keywords: drift, angle, wheel, counter steer, hold, open, close, across
 */
fun driftOpening(angle: Double, into: Double, controls: Controls, isBreakingLoose: Boolean): Double {
    val isHeld = controls.hasGas && !controls.hasBrake || controls.hasHandbrake
    val isLoose = isBreakingLoose || angle >= DRIFT_LOOSE_FROM
    val opensFrom = if (controls.hasHandbrake) DRIFT_OPENS_FROM_STEER else DRIFT_OPENS_WITH_GAS_FROM_STEER
    return when {
        !isHeld -> -closingAfter(angle, if (angle < DRIFT_FAR_ACROSS) DRIFT_CLOSES_WITHOUT_GAS_SECONDS else DRIFT_CLOSES_FAR_ACROSS_SECONDS)
        !isLoose -> -closingAfter(angle, DRIFT_CLOSES_SECONDS)
        into > opensFrom -> minOf(into * if (controls.hasHandbrake) DRIFT_OPENS_WITH_HANDBRAKE else DRIFT_OPENS_WITH_GAS, (DRIFT_WIDEST - angle) / DRIFT_WIDEST_SECONDS)
        else -> -closingAgainst(angle, against = -into)
    }
}

/**
 * How fast a car straightens up that needs about so many [seconds] for it, in radians per second. At the end not slower and slower, or it would never be over.
 * Keywords: drift, close, straighten, grip, tires, end
 */
private fun closingAfter(angle: Double, seconds: Double): Double = angle.coerceAtLeast(0.0) / seconds + DRIFT_CLOSES_AT_LEAST

/**
 * The same with gas and the wheel turned [against] the bend, 0: straight. Held well it only gets down to the angle that fits the wheel.
 * Keywords: drift, hold, counter steer, angle, wheel, gas
 */
private fun closingAgainst(angle: Double, against: Double): Double {
    val held = shareBetween(against, DRIFT_HELD_FROM, DRIFT_HELD_FULLY_FROM) * (1 - shareBetween(against, DRIFT_HELD_UNTIL, 1.0))
    val heldAngle = DRIFT_HELD_ANGLE - DRIFT_HELD_LESS * shareBetween(against, DRIFT_HELD_LESS_FROM, DRIFT_HELD_LEAST_FROM)
    return maxOf((1 - held) * closingAfter(angle, DRIFT_CLOSES_SECONDS), held * (angle - heldAngle).coerceAtLeast(0.0) / DRIFT_HELD_SECONDS)
}

/**
 * How far [value] is on the way between two others, from 0 to 1.
 * Keywords: share, between, range, clamp, progress
 */
private fun shareBetween(value: Double, from: Double, to: Double): Double = ((value - from) / (to - from)).coerceIn(0.0, 1.0)

/**
 * How much of what the tires hold at most bends the way of a drifting car, below 0 to the other side. Right at the start it is what the wheel asks for, so the
 * car goes on in its bend instead of straight on. Then the [angle] counts, and a bit the wheel turned [into] the bend.
 * Keywords: drift, bend, radius, force, side, hold, tires
 */
private fun driftHold(angle: Double, into: Double): Double {
    val loose = shareBetween(angle, 0.0, DRIFT_LOOSE_FROM)
    val byAngle = DRIFT_LEAST_HOLD + DRIFT_HOLD_MORE * shareBetween(angle, DRIFT_LOOSE_FROM, DRIFT_FULL_ANGLE)
    return (1 - loose) * into + loose * byAngle * (1 + into * if (into > 0) DRIFT_HOLD_BY_WHEEL_IN else DRIFT_HOLD_BY_WHEEL_AGAINST)
}

/**
 * The speed a car with gas gets to while it drifts [angle] radians across, in meters per second.
 * Keywords: drift, speed, angle, circle, gas, fast
 */
private fun driftPaceFor(angle: Double): Double =
    DRIFT_SLOW * (DRIFT_FAST / DRIFT_SLOW).pow((DRIFT_HELD_ANGLE - angle.coerceAtLeast(DRIFT_LEAST_ANGLE)) / (DRIFT_HELD_ANGLE - DRIFT_FAST_ANGLE))

/**
 * What a drift adds to the speed in a second, [angle] radians across. It never gets faster than [mostSpeed].
 * Keywords: drift, accelerate, gas, brake, handbrake, speed, force
 */
private fun driftAcceleration(pace: Double, angle: Double, controls: Controls, mostSpeed: Double): Double = when {
    controls.hasBrake -> -BRAKE_FORCE / 2
    controls.hasHandbrake -> -HANDBRAKE_FORCE
    controls.hasGas -> ((minOf(mostSpeed, driftPaceFor(angle)) - pace) / DRIFT_SPEED_SECONDS).coerceIn(-DRIFT_SLOWS, DRIFT_GAS)
    else -> -ROLL_OUT - DRIFT_ROLL_OUT * sin(angle).coerceAtLeast(0.0)
}

/**
 * The [car] so many [seconds] later in its drift, it does not move on yet. The side of the drift is 0 as soon as the tires hold again. [steer] is what the ground
 * leaves of the wheel, [grip] what it leaves of the tires, [mostSpeed] is the top speed or that of the boost.
 * Keywords: drift, step, angle, course, nose, circle, counter steer, tires
 */
fun CarState.driftedOn(controls: Controls, steer: Double, grip: Double, mostSpeed: Double, car: CarValues, seconds: Double): CarState {
    val angle = offCourse * drift
    val into = steer.coerceIn(-1.0, 1.0) * drift
    val before = hypot(speed, sideways)
    val isPowerSlide = controls.hasGas && into >= GAS_SLIDE_STEER && before <= GAS_SLIDE_UNTIL_SPEED
    val opens = driftOpening(angle, into, controls, isBreakingLoose = controls.hasHandbrake || isPowerSlide)
    val bends = drift * (driftHold(angle, into) * grip * turnRateFor(1.0, before, car)).coerceIn(-DRIFT_CIRCLES_AT_MOST, DRIFT_CIRCLES_AT_MOST)
    val pace = (before + driftAcceleration(before, angle, controls, mostSpeed) * seconds).coerceAtLeast(0.0)
    val turns = turnSpeed + (bends + drift * opens - turnSpeed) * (1 - exp(-seconds / DRIFT_NOSE_SECONDS))
    val course = atan2(sideways, speed) + bends * seconds
    val next = copy(speed = pace * cos(course), sideways = pace * sin(course), turn = wrapped(turn + turns * seconds), turnSpeed = turns)
    val holds = opens < 0 && (angle <= 0 || abs(next.aside) < DRIFT_ENDS_ASIDE)
    return if (holds || pace < DRIFT_ENDS_SPEED) next.copy(turnSpeed = turns.coerceIn(-DRIFT_ENDS_TURNING, DRIFT_ENDS_TURNING), drift = 0) else next
}

/**
 * The same direction between -PI and PI, for an [angle] in radians.
 * Keywords: angle, radians, normalize, wrap, direction
 */
fun wrapped(angle: Double): Double = angle - 2 * PI * round(angle / (2 * PI))

/**
 * How a car on the road has to turn the wheel to get [sideways] across the road, [bend] is that under the car. Also after a hit that has turned it a little.
 * Keywords: steer, wheel, keep, lane, bend, sideways, autopilot, straight
 */
fun wheelFor(state: CarState, sideways: Double, bend: Double, car: CarValues): Double {
    val pace = abs(state.forward)
    val most = turnRateFor(1.0, pace, car)
    if (most == 0.0) return 0.0
    val wanted = asin((sideways / maxOf(pace, abs(sideways), 1.0)).coerceIn(-0.9, 0.9))
    return ((bend * state.speed + wrapped(wanted - state.turn) / POINTS_THERE_SECONDS) / most * sign(state.forward)).coerceIn(-1.0, 1.0)
}

private const val POINTS_THERE_SECONDS = 0.3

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
