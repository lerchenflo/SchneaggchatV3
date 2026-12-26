package org.lerchenflo.schneaggchatv3mp.games.domain.live.racer

/**
 * HEAD_ON: an oncoming vehicle, the race is over. REAR: into a slower one of the own side. SCRAPE: along the side of a vehicle.
 * RAIL: along the edge of the road.
 */
enum class HitKind { HEAD_ON, REAR, SCRAPE, RAIL }

/** [vehicle] is null at the rail. */
class Hit(val at: Long, val kind: HitKind, val vehicle: Vehicle?)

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
        vehicle.isOncoming -> HitKind.HEAD_ON
        wasBeside -> HitKind.SCRAPE
        else -> HitKind.REAR
    }
}

fun isLevel(place: Double, length: Double, vehicle: Vehicle, millis: Long): Boolean =
    overlap(place - vehicle.placeAt(millis), length, vehicle.kind.length) > 0

fun gapTo(x: Double, vehicle: Vehicle, millis: Long): Double = -overlap(x - vehicle.xAt(millis), CAR_WIDTH, vehicle.kind.width)

/** What one car does to another that it touches: meters per second to add to both. */
class Ram(val pushedSideways: Double, val pushedForward: Double, val ownSideways: Double, val ownForward: Double)

const val RAM_SHARE = 1.1
const val RAM_LEAST = 1.5
const val RAM_MOST = 9.0

/**
 * Side by side the one who steers harder into the other pushes it away; from behind the front car gets faster and the other one slower.
 * Seen from the car that pushes. Null: they don't touch, or it is the other one that pushes.
 */
fun ram(own: CarState, ownLength: Double, other: CarState, otherLength: Double): Ram? {
    val sideways = overlap(own.x - other.x, CAR_WIDTH, CAR_WIDTH)
    val along = overlap(own.place - other.place, ownLength, otherLength)
    if (sideways <= 0 || along <= 0) return null
    if (sideways > along) {
        val faster = own.speed - other.speed
        if (own.place > other.place || faster <= 0) return null
        return Ram(pushedSideways = 0.0, pushedForward = faster * 0.7, ownSideways = 0.0, ownForward = -faster * 0.5)
    }
    val direction = sideOf(other.x, own.x)
    val into = (own.sideways - other.sideways) * direction
    if (into <= 0 || own.sideways * direction < -other.sideways * direction) return null
    val push = (into * RAM_SHARE).coerceIn(RAM_LEAST, RAM_MOST)
    return Ram(pushedSideways = direction * push, pushedForward = 0.0, ownSideways = -direction * push * 0.3, ownForward = 0.0)
}
