package org.lerchenflo.schneaggchatv3mp.games.domain.live.racer

import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.roundToLong

/**
 * HEAD_ON: an oncoming vehicle, see [isDeadly]. REAR: into a slower one of the own side, a wreck, or one out of control. SCRAPE: along the side of a vehicle.
 * RAIL: along the edge of the road or of a shortcut. TREE and LOG: something that stands or lies on a shortcut.
 */
enum class HitKind { HEAD_ON, REAR, SCRAPE, RAIL, TREE, LOG }

/**
 * How much a crash costs, chosen in the lobby: [share] of the speed, control and boost that a HARD one takes away, [damageShare] of the
 * health and the top speed. NONE slows down like a NORMAL one, but the car stays whole. [deadlyFrom]: the strength from which on a
 * HEAD_ON is the end, null for never.
 */
enum class CrashImpact(val share: Double, val deadlyFrom: Double?, val damageShare: Double = share) {
    NONE(share = 0.65, deadlyFrom = null, damageShare = 0.0),
    SOFT(share = 0.35, deadlyFrom = null),
    NORMAL(share = 0.65, deadlyFrom = 0.75),
    HARD(share = 1.0, deadlyFrom = 0.5),
}

/** [vehicle] is only there when it was one, [obstacle] with a TREE or LOG. [strength] as in [hitStrength] or [obstacleStrength]. */
class Hit(val at: Long, val kind: HitKind, val vehicle: Vehicle?, val strength: Double, val obstacle: Obstacle? = null) {
    val id: Int? get() = vehicle?.id ?: obstacle?.id
}

/** Passed [vehicle] with [gap] meters between the sides. */
class ClosePass(val at: Long, val vehicle: Vehicle, val gap: Double)

/** With less than this of the own width in the way, an oncoming vehicle is only scraped. */
const val HEAD_ON_OVERLAP = 0.35

/** [length] is that of the own car. */
fun isTouching(x: Double, place: Double, length: Double, vehicle: Vehicle, millis: Long): Boolean =
    overlap(x - vehicle.xAt(millis), CAR_WIDTH, vehicle.widthAt(millis)) > 0 &&
        overlap(place - vehicle.placeAt(millis), length, vehicle.lengthAt(millis)) > 0

/**
 * What touching [vehicle] at [millis] means. [wasBeside]: they were level a moment before, so the car came from the side. That
 * makes no difference for an oncoming one: whoever gets shoved into it is out.
 */
fun hitKind(x: Double, vehicle: Vehicle, millis: Long, wasBeside: Boolean, width: Double = CAR_WIDTH): HitKind {
    val sideways = overlap(x - vehicle.xAt(millis), width, vehicle.widthAt(millis))
    return when {
        sideways < HEAD_ON_OVERLAP -> HitKind.SCRAPE
        vehicle.isHeadOn -> HitKind.HEAD_ON
        wasBeside -> HitKind.SCRAPE
        else -> HitKind.REAR
    }
}

fun isLevel(place: Double, length: Double, vehicle: Vehicle, millis: Long): Boolean =
    overlap(place - vehicle.placeAt(millis), length, vehicle.lengthAt(millis)) > 0

/** [width] is that of the own car, more while it slides. */
fun gapTo(x: Double, vehicle: Vehicle, millis: Long, width: Double = CAR_WIDTH): Double = -overlap(x - vehicle.xAt(millis), width, vehicle.widthAt(millis))

const val REAR_HARDEST = 150 * KMH
const val SIDEWAYS_HARDEST = 10.0

/** How fast the two come together in the hardest HEAD_ON. */
const val HEAD_ON_HARDEST = 160 * KMH

/** Of the strength, when only the edge of the car is hit. */
const val EDGE_STRENGTH = 0.6

/**
 * 0 for a touch to 1 for the hardest hit, from how fast the two come together, and how much of the car is hit.
 * [state]: the car just before. [vehicle] is null at the rail.
 */
fun hitStrength(kind: HitKind, state: CarState, vehicle: Vehicle?, millis: Long): Double {
    val strength = when {
        vehicle == null -> abs(state.sideways) / SIDEWAYS_HARDEST
        kind == HitKind.SCRAPE -> abs(state.sideways - sidewaysOf(vehicle, millis)) / SIDEWAYS_HARDEST
        kind == HitKind.HEAD_ON -> ((state.speed - vehicle.velocityAt(millis)) / HEAD_ON_HARDEST).coerceAtMost(1.0) * coveredAt(state.x, vehicle, millis)
        else -> (state.speed - vehicle.velocityAt(millis)) / REAR_HARDEST * (EDGE_STRENGTH + (1 - EDGE_STRENGTH) * coveredAt(state.x, vehicle, millis))
    }
    return strength.coerceIn(0.0, 1.0)
}

/** The share of the own width that is in the way of [vehicle]. */
private fun coveredAt(x: Double, vehicle: Vehicle, millis: Long): Double =
    (overlap(x - vehicle.xAt(millis), CAR_WIDTH, vehicle.widthAt(millis)) / CAR_WIDTH).coerceIn(0.0, 1.0)

/** The end at once, a weaker HEAD_ON only costs much. */
fun isDeadly(kind: HitKind, strength: Double, impact: CrashImpact): Boolean =
    kind == HitKind.HEAD_ON && impact.deadlyFrom != null && strength >= impact.deadlyFrom

private fun sidewaysOf(vehicle: Vehicle, millis: Long): Double = (vehicle.xAt(millis + 10) - vehicle.xAt(millis - 10)) / 0.02

/** Even the softest REAR costs this much speed. */
const val REAR_JOLT = 5 * KMH

// ── Obstacles on a shortcut ──

/** Of the strength, when only the edge of an obstacle is hit. */
const val OBSTACLE_EDGE_STRENGTH = 0.4

/** Sideways away from a tree. */
const val TREE_PUSH = 6.0

/** Of the speed, for the hardest hit. */
const val LOG_COSTS = 0.4

/** In mud a car slows down to this, by this share of what it is faster in a second. */
const val MUD_SPEED = 80 * KMH
const val MUD_BRAKES = 1.5

fun isAgainst(state: CarState, car: CarValues, obstacle: Obstacle): Boolean =
    overlap(state.x - obstacle.x, state.widthOf(car), 2 * obstacle.kind.halfWidth) > 0 && overlap(state.place - obstacle.place, state.lengthOf(car), 2 * obstacle.kind.halfLength) > 0

/** 0 to 1, from the speed and how much of the [obstacle] is in the way. [state]: the car just before. */
fun obstacleStrength(state: CarState, obstacle: Obstacle): Double {
    val width = 2 * obstacle.kind.halfWidth
    val covered = (overlap(state.x - obstacle.x, CAR_WIDTH, width) / minOf(CAR_WIDTH, width)).coerceIn(0.0, 1.0)
    return (state.speed / REAR_HARDEST * (OBSTACLE_EDGE_STRENGTH + (1 - OBSTACLE_EDGE_STRENGTH) * covered)).coerceIn(0.0, 1.0)
}

fun speedAfterTree(speed: Double, strength: Double, lowest: Double, impact: CrashImpact): Double =
    speed + (lowest + (speed - lowest) * (1 - strength) * (1 - strength) - speed) * impact.share

fun speedAfterLog(speed: Double, strength: Double, lowest: Double, impact: CrashImpact): Double =
    (speed * (1 - LOG_COSTS * strength * impact.share)).coerceAtLeast(lowest)

fun speedInMud(speed: Double, seconds: Double): Double = if (speed <= MUD_SPEED) speed else MUD_SPEED + (speed - MUD_SPEED) * exp(-MUD_BRAKES * seconds)

/** After a HARD one not faster than the vehicle in front, or the car would glide through it. */
fun speedAfterRear(speed: Double, vehicle: Vehicle, strength: Double, lowest: Double, millis: Long, impact: CrashImpact): Double {
    val kept = (1 - strength) * (1 - strength)
    val braked = minOf(lowest + (speed - REAR_JOLT - lowest) * kept, vehicle.velocityAt(millis) - REAR_JOLT).coerceAtLeast(lowest)
    return speed + (braked - speed) * impact.share
}

const val SPIN_FROM = 0.45

fun spinMillis(strength: Double, impact: CrashImpact): Long =
    (SPIN_MS * ((strength - SPIN_FROM) / (1 - SPIN_FROM)).coerceAtLeast(0.0) * impact.share).roundToLong()

const val PROTECTED_LEAST_MS = 600L

/** From this strength on a REAR costs [LEAST_POWER_LOST] of the top speed, the hardest one costs [MOST_POWER_LOST]. */
const val HARD_FROM = 0.5
const val LEAST_POWER_LOST = 0.04
const val MOST_POWER_LOST = 0.1

/** Of the top speed, however often a car crashes. */
const val LEAST_POWER = 0.7

fun powerLost(strength: Double): Double =
    if (strength < HARD_FROM) 0.0 else LEAST_POWER_LOST + (MOST_POWER_LOST - LEAST_POWER_LOST) * (strength - HARD_FROM) / (1 - HARD_FROM)

/** After a HEAD_ON that is not the end, there is so much room between the two. */
const val GRAZED_GAP = 0.3

/** Sideways away from [vehicle], as fast as it takes to get out of its way. */
fun pushAfterHeadOn(state: CarState, vehicle: Vehicle, width: Double, millis: Long): Double =
    sideOf(state.x, vehicle.xAt(millis)) * (GRAZED_GAP - gapTo(state.x, vehicle, millis, width)) / PUSH_FADE

fun speedAfterHeadOn(speed: Double, strength: Double, lowest: Double, impact: CrashImpact): Double =
    speed + (lowest + (speed - lowest) * (1 - strength) * (1 - strength) - speed) * impact.share

fun protectedMillis(strength: Double): Long = PROTECTED_LEAST_MS + ((PROTECTED_MS - PROTECTED_LEAST_MS) * strength).roundToLong()

/** What one car does to another that it touches: meters per second to add to both. */
class Ram(val pushedSideways: Double, val pushedForward: Double, val ownSideways: Double, val ownForward: Double)

const val RAM_SHARE = 1.1
const val RAM_LEAST = 1.5
const val RAM_MOST = 9.0

/** A heavy car pushes harder and is pushed less, but not without an end. */
const val WEIGHT_MOST = 1.4

/**
 * Side by side the one who steers harder into the other pushes it away; from behind the front car gets faster and the other one slower.
 * Seen from the car that pushes, [ownCar] and [otherCar] count by their weight and length. Null: they don't touch, or it is the other one that pushes.
 */
fun ram(own: CarState, other: CarState, ownCar: CarValues, otherCar: CarValues): Ram? {
    val heavier = (ownCar.weight / otherCar.weight).coerceIn(1 / WEIGHT_MOST, WEIGHT_MOST)
    val sideways = overlap(own.x - other.x, own.widthOf(ownCar), other.widthOf(otherCar))
    val along = overlap(own.place - other.place, own.lengthOf(ownCar), other.lengthOf(otherCar))
    if (sideways <= 0 || along <= 0) return null
    if (sideways > along) {
        val faster = own.speed - other.speed
        if (own.place > other.place || faster <= 0) return null
        return Ram(pushedSideways = 0.0, pushedForward = faster * (0.7 * heavier).coerceAtMost(1.0), ownSideways = 0.0, ownForward = -faster * 0.5 / heavier)
    }
    val direction = sideOf(other.x, own.x)
    val into = (own.sideways - other.sideways) * direction
    if (into <= 0 || own.sideways * direction < -other.sideways * direction) return null
    val push = (into * RAM_SHARE).coerceIn(RAM_LEAST, RAM_MOST)
    return Ram(pushedSideways = direction * push * heavier, pushedForward = 0.0, ownSideways = -direction * push * 0.3 / heavier, ownForward = 0.0)
}

/** Behind the middle of the other car by this much of the way to the very end: there a push turns it. */
const val REAR_CORNER_FROM = 0.35

/** In meters per second: a firm push from the side, or clearly faster and not straight from behind. Softer ones only push. */
const val TURNS_FROM_SIDEWAYS = 3.5
const val TURNS_FROM_FASTER = 8.0
const val TURNS_HARDEST = 9.0
const val TURNS_FASTEST = 25.0

/** From behind, at most so many meters of the width may meet. */
const val CORNER_WIDTH = 0.9

/** In radians per second that the car starts to turn with. */
const val LEAST_TURNING = 2.5
const val MOST_TURNING = 4.5

/** The same car can't be turned again before. */
const val TURNED_PAUSE_MS = 2_000L

/**
 * How fast [other] starts to turn when [own] rams it at a rear corner, positive to the right: its rear goes away from the one who hits. 0: it is only
 * pushed. By [CrashImpact.damageShare], so with NONE nobody is turned.
 */
fun turningBy(own: CarState, other: CarState, ownCar: CarValues, otherCar: CarValues, impact: CrashImpact): Double {
    val behind = (other.place - own.place) / ((ownCar.length + otherCar.length) / 2)
    if (impact.damageShare == 0.0 || behind < REAR_CORNER_FROM || other.isSliding) return 0.0
    val direction = sideOf(other.x, own.x)
    val into = (own.sideways - other.sideways) * direction
    val faster = own.speed - other.speed
    val isAtCorner = overlap(own.x - other.x, CAR_WIDTH, CAR_WIDTH) < CORNER_WIDTH
    if (!isAtCorner || into < TURNS_FROM_SIDEWAYS && faster < TURNS_FROM_FASTER) return 0.0
    val strength = maxOf((into - TURNS_FROM_SIDEWAYS) / (TURNS_HARDEST - TURNS_FROM_SIDEWAYS), (faster - TURNS_FROM_FASTER) / (TURNS_FASTEST - TURNS_FROM_FASTER)).coerceIn(0.0, 1.0)
    val heavier = (ownCar.weight / otherCar.weight).coerceIn(1 / WEIGHT_MOST, WEIGHT_MOST)
    return -direction * minOf(MOST_TURNING, (LEAST_TURNING + (MOST_TURNING - LEAST_TURNING) * strength) * heavier) * impact.damageShare
}

/** Something that runs into a vehicle. [velocity]: along the road, below 0 for the oncoming ones, [sideways]: to the right. */
class Striker(val x: Double, val place: Double, val velocity: Double, val sideways: Double, val weight: Double, val width: Double, val length: Double)

/** [state]: the car just before it hit. */
fun strikerOf(state: CarState, values: CarValues) = Striker(state.x, state.place, state.speed, state.sideways, values.weight, state.widthOf(values), state.lengthOf(values))

fun strikerOf(vehicle: Vehicle, millis: Long) = Striker(
    vehicle.xAt(millis), vehicle.placeAt(millis), vehicle.velocityAt(millis), sidewaysOf(vehicle, millis), vehicle.kind.weight, vehicle.widthAt(millis), vehicle.lengthAt(millis),
)

/** Weaker than this, in meters per second, a driver keeps control. A push from the side counts more than one along the road. */
const val CONTROL_LOST_FROM = 6.5
const val SIDEWAYS_COUNTS = 3.0

/** How much of a hit along the road pushes aside, when it is at a corner. */
const val CORNER_PUSH = 0.35

/** Rounds for each meter per second at the very end or corner of the vehicle. */
const val ROUNDS_PER_PUSH = 0.14
const val MOST_ROUNDS = 1.75

/** Meters per second that the tires take off in a second, and how long a slide lasts at least and at most. */
const val SLIDE_BRAKE = 7.0
const val SHORTEST_SLIDE_MS = 1_200L
const val LONGEST_SLIDE_MS = 5_000L

/**
 * What [vehicle] does after [striker] ran into it at [millis]: it is pushed away from it. Hit from the right it slides to the left, and
 * it turns around the end or the corner that was hit. Null: its driver keeps control, or the two don't come closer.
 * The same for a car of a driver and for another vehicle that slides into this one, so one crash can lead to the next.
 */
fun slideAfter(vehicle: Vehicle, striker: Striker, millis: Long, lanes: Int): Vehicle? {
    if (vehicle.kind == VehicleKind.WRECK) return null
    val passedOn = striker.weight / (striker.weight + vehicle.kind.weight)
    val x = vehicle.xAt(millis)
    val place = vehicle.placeAt(millis)
    val velocity = vehicle.velocityAt(millis)
    // From -1 to 1: where it is hit, seen from its middle
    val hitAside = ((striker.x - x) / ((striker.width + vehicle.widthAt(millis)) / 2)).coerceIn(-1.0, 1.0)
    val hitAlong = ((striker.place - place) / ((striker.length + vehicle.lengthAt(millis)) / 2)).coerceIn(-1.0, 1.0)
    val pushedAside: Double
    val pushedAlong: Double
    val rounds: Double
    if (abs(hitAside) > abs(hitAlong)) {
        val away = -sideOf(striker.x, x)
        val push = (striker.sideways - sidewaysOf(vehicle, millis)) * away * passedOn
        if (push <= 0) return null
        pushedAside = away * push
        pushedAlong = 0.0
        rounds = pushedAside * hitAlong * ROUNDS_PER_PUSH
    } else {
        val away = -sideOf(striker.place, place)
        val push = (striker.velocity - velocity) * away * passedOn
        if (push <= 0) return null
        pushedAside = -hitAside * push * CORNER_PUSH
        pushedAlong = away * push
        rounds = -hitAside * pushedAlong * ROUNDS_PER_PUSH
    }
    if (hypot(pushedAside * SIDEWAYS_COUNTS, pushedAlong) < CONTROL_LOST_FROM) return null
    val direction = if (vehicle.isOncoming) -1 else 1
    val speed = ((velocity + pushedAlong) * direction).coerceAtLeast(0.0)
    val sideways = sidewaysOf(vehicle, millis) + pushedAside
    val lasts = (hypot(speed, sideways) / SLIDE_BRAKE * 1000).roundToLong().coerceIn(SHORTEST_SLIDE_MS, LONGEST_SLIDE_MS)
    val edge = railX(lanes) - vehicle.kind.width / 2
    val fromTurns = vehicle.slide?.roundsAt(millis) ?: 0.0
    return vehicle.copy(
        at = millis,
        place = place,
        speed = speed,
        change = null,
        aside = null,
        hasHazards = true,
        slide = Slide(
            at = millis,
            fromX = x,
            toX = (x + sideways * lasts / 2000).coerceIn(-edge, edge),
            fromTurns = fromTurns,
            toTurns = fromTurns + rounds.coerceIn(-MOST_ROUNDS, MOST_ROUNDS),
            lasts = lasts,
        ),
    )
}
