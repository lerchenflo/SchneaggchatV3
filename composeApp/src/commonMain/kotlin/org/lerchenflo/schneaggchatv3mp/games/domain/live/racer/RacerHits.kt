package org.lerchenflo.schneaggchatv3mp.games.domain.live.racer

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.roundToLong
import kotlin.math.sign
import kotlin.math.sqrt

/**
 * HEAD_ON: an oncoming vehicle, see [isDeadly]. REAR: into a slower one of the own side, a wreck, or one out of control. SCRAPE: along the side of a vehicle.
 * RAIL: along the edge of the road or of a shortcut. TREE and LOG: something that stands or lies on a shortcut.
 */
enum class HitKind { HEAD_ON, REAR, SCRAPE, RAIL, TREE, LOG, HAY }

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

/** [vehicle] is only there when it was one, [obstacle] with a TREE, LOG or HAY. [strength] as in [hitStrength] or [obstacleStrength]. */
class Hit(val at: Long, val kind: HitKind, val vehicle: Vehicle?, val strength: Double, val obstacle: Obstacle? = null) {
    val id: Int? get() = vehicle?.id ?: obstacle?.id
}

/** Passed [vehicle] with [gap] meters between the sides. */
class ClosePass(val at: Long, val vehicle: Vehicle, val gap: Double)

/** Slower than this a car as good as stands. */
const val HARDLY_MOVES = 3.0

/** With less than this of the own width in the way, an oncoming vehicle is only scraped. */
const val HEAD_ON_OVERLAP = 0.35

/** [length] is that of the own car. */
fun isTouching(x: Double, place: Double, length: Double, vehicle: Vehicle, millis: Long): Boolean =
    overlap(x - vehicle.xAt(millis), CAR_WIDTH, vehicle.widthAt(millis)) > 0 &&
        overlap(place - vehicle.placeAt(millis), length, vehicle.lengthAt(millis)) > 0

/**
 * What touching [vehicle] at [millis] means. [wasBeside]: they were level a moment before, so the car came from the side.
 * Keywords: hit, kind, crash, head on, rear, scrape, collision
 */
fun hitKind(car: CarState, vehicle: Vehicle, millis: Long, wasBeside: Boolean, width: Double = CAR_WIDTH): HitKind {
    val sideways = overlap(car.x - vehicle.xAt(millis), width, vehicle.widthAt(millis))
    val isPassing = wasBeside && abs(car.speed) < HARDLY_MOVES
    return when {
        sideways < HEAD_ON_OVERLAP -> HitKind.SCRAPE
        vehicle.comesTowards(car, millis) && !isPassing -> HitKind.HEAD_ON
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
 * Keywords: hit, strength, crash, hard, closing, speed
 */
fun hitStrength(kind: HitKind, state: CarState, vehicle: Vehicle?, millis: Long, width: Double = CAR_WIDTH): Double {
    val strength = when {
        vehicle == null -> abs(state.sideways) / SIDEWAYS_HARDEST
        kind == HitKind.SCRAPE -> abs(state.sideways - sidewaysOf(vehicle, millis)) / SIDEWAYS_HARDEST
        kind == HitKind.HEAD_ON -> (abs(state.speed - vehicle.velocityAt(millis)) / HEAD_ON_HARDEST).coerceAtMost(1.0) * coveredAt(state.x, vehicle, millis, width)
        else -> abs(state.speed - vehicle.velocityAt(millis)) / REAR_HARDEST * (EDGE_STRENGTH + (1 - EDGE_STRENGTH) * coveredAt(state.x, vehicle, millis, width))
    }
    return strength.coerceIn(0.0, 1.0)
}

/**
 * How fast a car goes into a rail, in meters per second. Pressed on along it through a bend it counts as [RAIL_PRESS_SECONDS] of that pressure.
 * [state]: the car just before.
 * Keywords: rail, wall, speed, into, press, bend, sideways
 */
fun speedIntoRail(state: CarState, values: CarValues, shortcuts: RacerShortcuts): Double =
    maxOf(abs(state.sideways), shortcuts.railPressureOn(state, values) * RAIL_PRESS_SECONDS)

/**
 * As [hitStrength], for a hit into the rail.
 * Keywords: rail, wall, hit, strength, press, bend
 */
fun railStrength(state: CarState, values: CarValues, shortcuts: RacerShortcuts): Double = (speedIntoRail(state, values, shortcuts) / SIDEWAYS_HARDEST).coerceIn(0.0, 1.0)

/** The share of the own width that is in the way of [vehicle]. */
private fun coveredAt(x: Double, vehicle: Vehicle, millis: Long, own: Double): Double =
    (overlap(x - vehicle.xAt(millis), own, vehicle.widthAt(millis)) / own).coerceIn(0.0, 1.0)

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

fun isAgainst(state: CarState, car: CarValues, obstacle: Obstacle, gain: Double): Boolean =
    overlap(state.x - obstacle.x, state.widthOf(car), 2 * obstacle.kind.halfWidth) > 0 && overlap((state.place - obstacle.place) / gain, state.lengthOf(car), 2 * obstacle.kind.halfLength) > 0

/** How deep a car is inside of an obstacle, [across] the road and [along] it in meters. Below 0 there is a gap. */
class ObstacleDepth(val across: Double, val along: Double) {
    /** The car touches it with its side, not with its front or rear. */
    val isBeside: Boolean get() = across < along
}

/**
 * How deep a [car] at [state] is inside of an [obstacle] on the road or on the open land.
 * Keywords: depth, inside, obstacle, house, overlap, wall
 */
fun depthIn(state: CarState, car: CarValues, obstacle: Obstacle): ObstacleDepth = ObstacleDepth(
    across = overlap(state.x - obstacle.x, state.widthOf(car), 2 * obstacle.kind.halfWidth),
    along = overlap(state.place - obstacle.place, state.lengthOf(car), 2 * obstacle.kind.halfLength),
)

/**
 * How fast a [car] drives into the wall of a [house], in meters per second. Along the wall or away from it 0.
 * Keywords: house, wall, speed, into, hit, solid
 */
fun speedIntoHouse(state: CarState, car: CarValues, house: Obstacle): Double =
    (if (depthIn(state, car, house).isBeside) -state.sideways * sideOf(state.x, house.x) else -state.speed * sideOf(state.place, house.place)).coerceAtLeast(0.0)

/**
 * 0 to 1, from the speed and how much of the [obstacle] is in the way of the [car], at a house from the speed into its wall. [state]: the car just before.
 * Keywords: obstacle, tree, log, house, strength, hit, speed
 */
fun obstacleStrength(state: CarState, car: CarValues, obstacle: Obstacle): Double {
    if (obstacle.kind == ObstacleKind.HOUSE) return (speedIntoHouse(state, car, obstacle) / REAR_HARDEST).coerceIn(0.0, 1.0)
    val width = 2 * obstacle.kind.halfWidth
    val covered = (overlap(state.x - obstacle.x, car.width, width) / minOf(car.width, width)).coerceIn(0.0, 1.0)
    return (abs(state.speed) / REAR_HARDEST * (OBSTACLE_EDGE_STRENGTH + (1 - OBSTACLE_EDGE_STRENGTH) * covered)).coerceIn(0.0, 1.0)
}

/**
 * The speed after a tree was hit with this [strength], 0 to 1, with the sign it had before.
 * Keywords: tree, crash, speed, slower, shortcut
 */
fun speedAfterTree(speed: Double, strength: Double, impact: CrashImpact): Double = speed + (speed * (1 - strength) * (1 - strength) - speed) * impact.share

/**
 * The speed after a log or a bale was driven over with this [strength], 0 to 1, with the sign it had before.
 * Keywords: log, hay, bump, speed, slower, shortcut
 */
fun speedAfterLog(speed: Double, strength: Double, impact: CrashImpact): Double = speed * (1 - LOG_COSTS * strength * impact.share)

/**
 * The speed after [seconds] in mud, never slower than [MUD_SPEED].
 * Keywords: mud, speed, slower, brake, shortcut
 */
fun speedInMud(speed: Double, seconds: Double): Double = if (abs(speed) <= MUD_SPEED) speed else sign(speed) * (MUD_SPEED + (abs(speed) - MUD_SPEED) * exp(-MUD_BRAKES * seconds))

/**
 * After a HARD one not faster than the vehicle in front, or the car would glide through it.
 * Keywords: rear, crash, speed, slower, vehicle, behind
 */
fun speedAfterRear(car: CarState, vehicle: Vehicle, strength: Double, millis: Long, impact: CrashImpact): Double {
    // Towards the vehicle, so that it is the same in both directions
    val direction = sideOf(vehicle.placeAt(millis), car.place)
    val own = car.speed * direction
    val other = vehicle.velocityAt(millis) * direction
    if (own <= other) return car.speed
    val isHitFromBehind = own < 0
    val after = if (isHitFromBehind) other - REAR_JOLT else minOf((own - REAR_JOLT) * (1 - strength) * (1 - strength), other - REAR_JOLT).coerceAtLeast(0.0)
    return (own + (after - own) * impact.share) * direction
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

/**
 * Sideways away from [vehicle], as fast as it takes to get out of its way.
 * Keywords: head on, push, sideways, away, survive, room
 */
fun pushAfterHeadOn(state: CarState, vehicle: Vehicle, width: Double, millis: Long): Double =
    sideOf(state.x, vehicle.xAt(millis)) * sqrt(2 * SLIDE_GRIP * (GRAZED_GAP - gapTo(state.x, vehicle, millis, width)).coerceAtLeast(0.0))

/**
 * The speed after a HEAD_ON that was not the end, with this [strength], 0 to 1.
 * Keywords: head on, crash, speed, slower, survive
 */
fun speedAfterHeadOn(speed: Double, strength: Double, impact: CrashImpact): Double = speed + (speed * (1 - strength) * (1 - strength) - speed) * impact.share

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
 * [gain]: see [RacerShortcuts.wayGainAt].
 * Keywords: ram, push, cars, collision, shove, weight, drivers
 */
fun ram(own: CarState, other: CarState, ownCar: CarValues, otherCar: CarValues, gain: Double = 1.0): Ram? {
    val heavier = (ownCar.weight / otherCar.weight).coerceIn(1 / WEIGHT_MOST, WEIGHT_MOST)
    val sideways = overlap(own.x - other.x, own.widthOf(ownCar), other.widthOf(otherCar))
    val along = overlap((own.place - other.place) / gain, own.lengthOf(ownCar), other.lengthOf(otherCar))
    if (sideways <= 0 || along <= 0) return null
    if (sideways > along) {
        // Towards the other car, so that it is the same in both directions
        val towards = sideOf(other.place, own.place)
        val closing = (own.speed - other.speed) * towards
        val isOtherHarder = -other.speed * towards > own.speed * towards
        if (closing <= 0 || isOtherHarder) return null
        return Ram(pushedSideways = 0.0, pushedForward = towards * closing * (0.7 * heavier).coerceAtMost(1.0), ownSideways = 0.0, ownForward = -towards * closing * 0.5 / heavier)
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

/** Only with a HARD crash: enough to turn the car around. */
const val MOST_TURNING_HARD = 7.5

/** The same car can't be turned again before. */
const val TURNED_PAUSE_MS = 2_000L

/**
 * How fast [other] starts to turn when [own] rams it at a rear corner, positive to the right: its rear goes away from the one who hits. 0: it is only
 * pushed. By [CrashImpact.damageShare], so with NONE nobody is turned. [gain]: see [RacerShortcuts.wayGainAt].
 * Keywords: turn, spin, rear, corner, ram, slide, radians, around
 */
fun turningBy(own: CarState, other: CarState, ownCar: CarValues, otherCar: CarValues, impact: CrashImpact, gain: Double = 1.0): Double {
    // Where its rear is: it may drive against the race
    val ahead = if (cos(other.turn) < 0) -1 else 1
    val behind = (other.place - own.place) / gain * ahead / ((ownCar.length + otherCar.length) / 2)
    if (impact.damageShare == 0.0 || behind < REAR_CORNER_FROM || other.isSliding) return 0.0
    val direction = sideOf(other.x, own.x)
    val into = (own.sideways - other.sideways) * direction
    val faster = (own.speed - other.speed) * ahead
    val isAtCorner = overlap(own.x - other.x, ownCar.width, otherCar.width) < CORNER_WIDTH
    if (!isAtCorner || into < TURNS_FROM_SIDEWAYS && faster < TURNS_FROM_FASTER) return 0.0
    val strength = maxOf((into - TURNS_FROM_SIDEWAYS) / (TURNS_HARDEST - TURNS_FROM_SIDEWAYS), (faster - TURNS_FROM_FASTER) / (TURNS_FASTEST - TURNS_FROM_FASTER)).coerceIn(0.0, 1.0)
    val heavier = (ownCar.weight / otherCar.weight).coerceIn(1 / WEIGHT_MOST, WEIGHT_MOST)
    val most = if (impact == CrashImpact.HARD) MOST_TURNING_HARD else MOST_TURNING
    return -direction * ahead * minOf(most, (LEAST_TURNING + (most - LEAST_TURNING) * strength) * heavier) * impact.damageShare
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
 * The same for a car of a driver and for another vehicle that slides into this one, so one crash can lead to the next. A wreck and a ramp truck stay where they are.
 */
fun slideAfter(vehicle: Vehicle, striker: Striker, millis: Long, lanes: Int): Vehicle? {
    if (vehicle.kind == VehicleKind.WRECK || vehicle.kind == VehicleKind.RAMP_TRUCK) return null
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
