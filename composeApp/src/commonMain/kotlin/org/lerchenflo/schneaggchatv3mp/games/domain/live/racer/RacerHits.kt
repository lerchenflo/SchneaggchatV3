package org.lerchenflo.schneaggchatv3mp.games.domain.live.racer

import kotlin.math.abs
import kotlin.math.roundToLong

/**
 * HEAD_ON: an oncoming vehicle, see [isDeadly]. REAR: into a slower one of the own side, or a wreck. SCRAPE: along the side of a vehicle.
 * RAIL: along the edge of the road.
 */
enum class HitKind { HEAD_ON, REAR, SCRAPE, RAIL }

/** [vehicle] is null at the rail, [strength] as in [hitStrength]. */
class Hit(val at: Long, val kind: HitKind, val vehicle: Vehicle?, val strength: Double)

/** Passed [vehicle] with [gap] meters between the sides. */
class ClosePass(val at: Long, val vehicle: Vehicle, val gap: Double)

/** With less than this of the own width in the way, an oncoming vehicle is only scraped. */
const val HEAD_ON_OVERLAP = 0.35

/** [length] is that of the own car. */
fun isTouching(x: Double, place: Double, length: Double, vehicle: Vehicle, millis: Long): Boolean =
    overlap(x - vehicle.xAt(millis), CAR_WIDTH, vehicle.kind.width) > 0 &&
        overlap(place - vehicle.placeAt(millis), length, vehicle.kind.length) > 0

/**
 * What touching [vehicle] at [millis] means. [wasBeside]: they were level a moment before, so the car came from the side. That
 * makes no difference for an oncoming one: whoever gets shoved into it is out.
 */
fun hitKind(x: Double, vehicle: Vehicle, millis: Long, wasBeside: Boolean): HitKind {
    val sideways = overlap(x - vehicle.xAt(millis), CAR_WIDTH, vehicle.kind.width)
    return when {
        sideways < HEAD_ON_OVERLAP -> HitKind.SCRAPE
        vehicle.isOncoming && vehicle.kind != VehicleKind.WRECK -> HitKind.HEAD_ON
        wasBeside -> HitKind.SCRAPE
        else -> HitKind.REAR
    }
}

fun isLevel(place: Double, length: Double, vehicle: Vehicle, millis: Long): Boolean =
    overlap(place - vehicle.placeAt(millis), length, vehicle.kind.length) > 0

fun gapTo(x: Double, vehicle: Vehicle, millis: Long): Double = -overlap(x - vehicle.xAt(millis), CAR_WIDTH, vehicle.kind.width)

const val REAR_HARDEST = 150 * KMH
const val SIDEWAYS_HARDEST = 10.0

/** Of the strength, when only the edge of the car is hit. */
const val EDGE_STRENGTH = 0.6

/**
 * 0 for a touch to 1 for the hardest hit, from how fast the two come together. A HEAD_ON is always fast, so there only counts how much
 * of the car is hit. [state]: the car just before. [vehicle] is null at the rail.
 */
fun hitStrength(kind: HitKind, state: CarState, vehicle: Vehicle?, millis: Long): Double {
    val strength = when {
        vehicle == null -> abs(state.sideways) / SIDEWAYS_HARDEST
        kind == HitKind.SCRAPE -> abs(state.sideways - sidewaysOf(vehicle, millis)) / SIDEWAYS_HARDEST
        kind == HitKind.HEAD_ON -> coveredAt(state.x, vehicle, millis)
        else -> (state.speed - vehicle.velocity) / REAR_HARDEST * (EDGE_STRENGTH + (1 - EDGE_STRENGTH) * coveredAt(state.x, vehicle, millis))
    }
    return strength.coerceIn(0.0, 1.0)
}

/** The share of the own width that is in the way of [vehicle]. */
private fun coveredAt(x: Double, vehicle: Vehicle, millis: Long): Double =
    (overlap(x - vehicle.xAt(millis), CAR_WIDTH, vehicle.kind.width) / CAR_WIDTH).coerceIn(0.0, 1.0)

/** From this strength on a HEAD_ON is the end, below it only costs much. */
const val DEADLY_FROM = 0.5

fun isDeadly(kind: HitKind, strength: Double): Boolean = kind == HitKind.HEAD_ON && strength >= DEADLY_FROM

private fun sidewaysOf(vehicle: Vehicle, millis: Long): Double = (vehicle.xAt(millis + 10) - vehicle.xAt(millis - 10)) / 0.02

/** Even the softest REAR costs this much speed. */
const val REAR_JOLT = 5 * KMH

/** Not faster than the vehicle in front, or the car would glide through it. */
fun speedAfterRear(speed: Double, vehicle: Vehicle, strength: Double, lowest: Double): Double {
    val kept = (1 - strength) * (1 - strength)
    return minOf(lowest + (speed - REAR_JOLT - lowest) * kept, vehicle.speed - REAR_JOLT).coerceAtLeast(lowest)
}

const val SPIN_FROM = 0.45

fun spinMillis(strength: Double): Long = (SPIN_MS * ((strength - SPIN_FROM) / (1 - SPIN_FROM)).coerceAtLeast(0.0)).roundToLong()

const val PROTECTED_LEAST_MS = 600L

/** From this strength on a REAR costs [LEAST_POWER_LOST] of the top speed, the hardest one costs [MOST_POWER_LOST]. */
const val HARD_FROM = 0.5
const val LEAST_POWER_LOST = 0.04
const val MOST_POWER_LOST = 0.1

/** Of the top speed, however often a car crashes. */
const val LEAST_POWER = 0.7

fun powerLost(strength: Double): Double =
    if (strength < HARD_FROM) 0.0 else LEAST_POWER_LOST + (MOST_POWER_LOST - LEAST_POWER_LOST) * (strength - HARD_FROM) / (1 - HARD_FROM)

/** Speed and sideways push after a HEAD_ON that is not the end. */
const val GRAZED_SPEED = 0.6
const val GRAZED_PUSH = 8.0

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
    val sideways = overlap(own.x - other.x, CAR_WIDTH, CAR_WIDTH)
    val along = overlap(own.place - other.place, ownCar.length, otherCar.length)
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
