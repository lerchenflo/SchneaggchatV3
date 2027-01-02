package org.lerchenflo.schneaggchatv3mp.games.domain.live.racer

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/** Between two corners of the ground, in meters. */
const val LAND_CELL = 4

/** The ramps of earth: in this many percent of the squares of this size there is one. All in meters. Their length and drop are whole cells of the ground, or it would cut off their top. */
private const val RAMP_SQUARE = 60.0
private const val RAMPS_IN_PERCENT = 60
private const val RAMP_LONG = 3.0 * LAND_CELL
private const val RAMP_DROP = 1.0 * LAND_CELL
private const val RAMP_WIDE = 8.0
private const val RAMP_HIGH = 2.4
private const val RAMPS_FROM_ROAD = 16.0
private const val RAMPS_BEGIN_WITHIN = 8.0
private const val RAMP_SEED = 0x7A3BL

/** The parking lot of a free ride, behind the start: so long, and so far to each side of the middle of the road. In meters. */
const val LOT_LENGTH = 240.0
const val LOT_HALF = 50.0

/** The place of the first row at the start of a free ride, near the far end of the lot: so everybody has it in front of them. The other rows stand behind. */
const val LOT_START = -LOT_LENGTH + 25

/** The fence behind the start stands so far behind the middle of a car that can't get any further, in meters. */
const val FENCE_BEHIND_CAR = 3.0
private const val LOT_LEVEL_ASIDE = 8.0
private const val LOT_BLENDS_WITHIN = 30.0

/** From the edge of the road: there stands the fence, and there the ground ends. */
const val FENCE_AT = 150.0
const val LAND_ENDS = 165.0

/**
 * Everything of a road within this many meters decides about the height of a place, the less the further it is. Up to [FELT_FULLY_WITHIN] only by its distance: fading earlier, two legs of a
 * pass would leave a wall in the middle between them instead of an even slope.
 */
private const val FELT_WITHIN = 250.0
private const val FELT_FULLY_WITHIN = 150.0

/** In square meters: closer than about 30 m the nearest road counts much more, so that the land beside it begins as high as it is. */
private const val NEAR_COUNTS_MORE = 1000.0

/** The points of the road and of the ways are kept in squares of this size. */
private const val SQUARE = 60
private const val POINT_EVERY = 5
private const val BEFORE_START = 300
private const val AFTER_FINISH = 420

/** From the edge of the road: level so far that no triangle of the ground cuts into the road, then it slowly becomes the land. */
private const val LEVEL_ASIDE = 6.0
private const val BLENDS_WITHIN = 5.0
private const val BLENDS_WITHIN_ON_PASS = 14.0
private const val BELOW_ROAD = 0.35

/** From the edge of the road, in meters, and how high the verge is there. */
val VERGE = listOf(0.0 to 0.0, 1.5 to -0.02, 2.3 to -0.25)

/** The hills beside an ordinary road, higher where it goes around one. */
private const val HILLS_RISE = 11.0
private const val HILLS_IN_DETOUR = 2.0
private const val DETOUR_HILLS_WITHIN = 90.0

private const val STEP_ON_WAY = 2.0
private const val GORGE_FROM = 14.0
private const val GORGE_DEPTH = 13.0
private const val HOLE_DEPTH = 5.0
private const val HILL_FROM = 9.0
private const val HILL_HEIGHT = 9.0

/** Of the hill over the tunnel of an ordinary road: its lowest height, how much it rises, and within how many meters from the ends. */
private const val OVER_TUNNEL = 8.4
private const val OVER_TUNNEL_RISES = 26.0
private const val OVER_TUNNEL_WITHIN = 140.0
private const val HILL_REACHES = 48.0
private const val HILL_KEEPS_FROM_ROAD = 10.0

/** The dirt track beside the road, in meters from its edge. It swings to both sides. */
private const val TRACK_MIDDLE = 15.0
private const val TRACK_SWINGS = 3.0
private const val TRACK_REPEATS = 170.0
private const val TRACK_HALF = 2.6

/** The land is split into squares of so many meters, each with its own trees and a picture of its own. */
const val LAND_TILE = 120
private const val TREES_TRIED = 60

/** Some tiles have one house. All but the percent in meters. */
private const val FIRST_HOUSE = 100_000_000
private const val HOUSES_IN_PERCENT = 18
private const val HOUSE_FROM_ROAD = 40.0
private const val HOUSE_YARD = 12.0
private const val STEEPEST_WITH_HOUSE = 0.2
private const val HOUSE_SEED = 0x51CDL

/** What stands beside some houses: to the sides of it, so far in both directions, in meters. */
private const val FIRST_TRACTOR = 150_000_000
private const val FIRST_HAY_CART = 300_000_000
private const val YARD_THINGS_AT = 7.0
private const val YARD_THINGS_IN_PERCENT = 55
private const val STEEPEST_IN_YARD = 0.25

/** Bales of hay: nearly always in a field of wheat, now and then on a meadow. The distances are in meters. */
private const val FIRST_HAY = 200_000_000
private const val BALES_TRIED = 14
private const val BALES_IN_WHEAT_PERCENT = 90
private const val BALES_ON_MEADOW_PERCENT = 22
private const val STEEPEST_WITH_BALES = 0.14
private const val HAY_FROM_ROAD = 12.0
private const val BALE_FROM_TREE = 3.5
private const val BALE_FROM_BALE = 4.0
private const val HAY_SEED = 0x3A1EL

/** A field is so many cells of the ground wide and long. One square in so many is one, only where the land is lower and flatter than this. */
private const val FIELD_CELLS = 12
private const val FIELDS_ONE_IN = 3
private const val FIELDS_UP_TO = 40.0
private const val FIELDS_FLAT = 0.2

/** The ids of the trees, houses and other things of the land begin here, those of the obstacles on the ways are lower. */
const val FIRST_TREE = 1_000_000
private const val TILES_ACROSS = 1024
private const val TREE_FROM_ROAD = 24.0
private const val TREE_FROM_ROAD_ON_PASS = 9.0
private const val STEEPEST_WITH_TREES = 0.9

/** For the slope: the height is compared so many meters before and behind, about the length of a car. */
private const val SLOPE_STEP = 1.5

/** What grows on a square of flat land. */
enum class Field { WHEAT, PLOUGHED, RAPE }

/**
 * What is under a vehicle. It takes [grip] and [speed] away from one that is made for the street, as shares of what it has on asphalt. A car that is faster than it can drive
 * there loses [slows] of its speed, in meters per second in a second.
 */
enum class Surface(val grip: Double, val speed: Double, val slows: Double = OVER_TOP_BRAKE) {
    ASPHALT(grip = 0.0, speed = 0.0),
    DIRT(grip = 0.45, speed = 0.40),
    GRASS(grip = 0.48, speed = 0.55, slows = 11.0),
}

/**
 * The land around a [road] with its [ways], in the numbers of a map as [RacerCourse] has them. [edge]: from the middle of the road to where it ends. A car drives on
 * it as the picture shows it, because both ask here. It keeps what it has worked out, so only one thread may ask it, see [RaceRules.land].
 */
class RacerLand(private val road: RacerRoad, private val ways: List<Shortcut>, private val edge: Double, private val hasLot: Boolean = false) {

    /** The middle of the road or of a way. [aheadEast] and [aheadNorth]: its direction, 0 where it does not count. [half] its width, [hills]: how high the land beside it gets. */
    private class Point(
        val east: Double, val north: Double, val height: Double, val aheadEast: Double, val aheadNorth: Double, val rise: Double, val half: Double, val place: Double, val hills: Double, val isRoad: Boolean,
    )

    /** Here the ground is as high as [height], also so many meters around it, and farther away it becomes the usual one until [endsAt]. */
    private class Shift(val east: Double, val north: Double, val height: Double, val fullWithin: Double, val endsAt: Double)

    /** Of the ground. [fromRoad]: to the edge of the nearest road or way, endless where there is none near. [place]: of the nearest road. [toFence]: how far the fence around the land is away, below 0 behind it. */
    class Corner(val height: Double, val fromRoad: Double, val place: Double, val toFence: Double)

    private val isPass = road.curves == RoadCurves.EXTREME
    private val course = RacerCourse(road)
    private val points = HashMap<Long, MutableList<Point>>()
    private val shifts = HashMap<Long, MutableList<Shift>>()
    private val corners = HashMap<Long, Corner>()
    private val trees = HashMap<Long, List<Obstacle>>()

    /** Hay that somebody has driven into, by its id. */
    private val burst = HashSet<Int>()

    init {
        val end = (road.finish?.toInt() ?: LONGEST_ROAD) + AFTER_FINISH
        for (place in -BEFORE_START..end step POINT_EVERY) addRoad(place.toDouble())
        ways.filter { it.from < end }.forEach(::addWay)
    }

    // ── Where road and ways are ──

    private fun keyOf(east: Int, north: Int): Long = (east.toLong() shl 32) or (north.toLong() and 0xffffffffL)

    private fun squareOf(meters: Double): Int = floor(meters / SQUARE).toInt()

    private fun add(point: Point) {
        points.getOrPut(keyOf(squareOf(point.east), squareOf(point.north))) { mutableListOf() } += point
    }

    private fun add(shift: Shift) {
        shifts.getOrPut(keyOf(squareOf(shift.east), squareOf(shift.north))) { mutableListOf() } += shift
    }

    private fun addRoad(place: Double) {
        course.goTo(place, x = 0.0)
        add(Point(course.east, course.north, course.height, course.aheadEast, course.aheadNorth, course.slope, edge, place, hillsAt(place), isRoad = true))
    }

    private fun hillsAt(place: Double): Double {
        if (isPass) return 0.0
        val inDetour = ways.maxOfOrNull { smooth(minOf(place - it.from, it.to - place) / DETOUR_HILLS_WITHIN) } ?: 0.0
        return 1 + (HILLS_IN_DETOUR - 1) * inDetour
    }

    /**
     * All of [from] to [to] in steps of at most [step], with both ends.
     * Keywords: steps, range, along, split
     */
    private fun steps(from: Double, to: Double, step: Double): List<Double> {
        val count = ceil((to - from) / step).toInt().coerceAtLeast(1)
        return (0..count).map { from + (to - from) * it / count }
    }

    /** The middle of a [way] as it is wide there, from the middle between its rails. */
    private fun asideOn(way: Shortcut, along: Double): Double = way.side * (way.innerEdgeAt(along) + (way.widthAt(along) - ENTRY_WIDTH) / 2)

    private fun addWay(way: Shortcut) {
        for (place in steps(way.from, way.leaves, 4.0) + steps(way.joins, way.to, 4.0)) {
            course.goTo(place, x = 0.0)
            val aside = way.side * (way.outerEdgeAt(place) - ENTRY_WIDTH / 2)
            add(Point(course.east + course.aheadNorth * aside, course.north - course.aheadEast * aside, course.height, 0.0, 0.0, 0.0, ENTRY_WIDTH / 2, place, hillsAt(place), isRoad = false))
        }
        for (along in steps(0.0, way.length, STEP_ON_WAY)) {
            val aside = asideOn(way, along)
            val place = way.leaves + along * way.gain
            course.goAlongWay(way, along)
            add(
                Point(
                    course.east + course.aheadNorth * aside, course.north - course.aheadEast * aside, course.height, course.aheadEast, course.aheadNorth, way.slopeAt(along) ?: 0.0,
                    way.widthAt(along) / 2, place, hillsAt(place), isRoad = false,
                ),
            )
        }
        addShifts(way)
    }

    /**
     * Where the ground is not as high as the [way]: a gorge below a bridge, a hole at a jump, and the hill over a tunnel.
     * Keywords: gorge, hole, hill, bridge, jump, tunnel, ground
     */
    private fun addShifts(way: Shortcut) {
        fun shift(along: Double, higher: Double, fullWithin: Double, endsAt: Double, aside: Double = 0.0) {
            course.goAlongWay(way, along)
            add(Shift(course.east + course.aheadNorth * aside, course.north - course.aheadEast * aside, course.height + higher, fullWithin, endsAt))
        }
        when (way.kind) {
            ShortcutKind.BRIDGE -> steps(GORGE_FROM, way.length - GORGE_FROM, 3.0).forEach { shift(it, -GORGE_DEPTH, fullWithin = 3.0, endsAt = 11.0) }
            ShortcutKind.DARK_TUNNEL -> way.tunnel?.let { tunnel -> steps(tunnel.start + HILL_FROM, tunnel.endInclusive - HILL_FROM, 2.0).forEach { shift(it, HILL_HEIGHT, fullWithin = 3.5, endsAt = 9.0) } }
            ShortcutKind.TUNNEL -> way.tunnel?.let { tunnel ->
                steps(tunnel.start + HILL_FROM, tunnel.endInclusive - HILL_FROM, 4.0).forEach { along ->
                    val inside = minOf(along - tunnel.start, tunnel.endInclusive - along)
                    // Never wider than the way out of it is long, or the hill would bury that
                    shift(along, OVER_TUNNEL + OVER_TUNNEL_RISES * smooth(inside / OVER_TUNNEL_WITHIN), fullWithin = minOf(inside / 2 - LAND_CELL, ENTRY_WIDTH), endsAt = minOf(inside - LAND_CELL, HILL_REACHES))
                }
            }
            else -> way.jump?.let { gap ->
                val middle = (gap.from + gap.to) / 2
                val half = way.widthAt(middle) / 2
                steps(-half, half, 2.5).forEach { shift(middle, -HOLE_DEPTH, fullWithin = 1.5, endsAt = 5.5, aside = asideOn(way, middle) + it) }
            }
        }
    }

    // ── How high it is ──

    private inline fun <Kept> forEachNear(kept: HashMap<Long, MutableList<Kept>>, east: Double, north: Double, within: Double, use: (Kept) -> Unit) {
        for (column in squareOf(east - within)..squareOf(east + within)) for (row in squareOf(north - within)..squareOf(north + within)) kept[keyOf(column, row)]?.forEach(use)
    }

    /**
     * The corner of the ground after so many times [LAND_CELL] meters to the east and to the north.
     * Keywords: corner, ground, height, grid, land
     */
    fun corner(east: Int, north: Int): Corner = corners.getOrPut(keyOf(east, north)) { cornerAt(east.toDouble() * LAND_CELL, north.toDouble() * LAND_CELL) }

    /** Next to a road it is as high as that one, in between it goes from one leg to the other. */
    private fun cornerAt(east: Double, north: Double): Corner {
        var fromAny = Double.MAX_VALUE
        var fromRoad = Double.MAX_VALUE
        var beside = 0.0
        var place = 0.0
        var weights = 0.0
        var sum = 0.0
        var hills = 0.0
        forEachNear(points, east, north, FELT_WITHIN) { point ->
            val further = east - point.east
            val onwards = north - point.north
            val squared = further * further + onwards * onwards
            if (squared >= FELT_WITHIN * FELT_WITHIN) return@forEachNear
            val distance = sqrt(squared)
            val height = point.height + point.rise * (further * point.aheadEast + onwards * point.aheadNorth).coerceIn(-POINT_EVERY.toDouble(), POINT_EVERY.toDouble())
            if (distance - point.half < fromAny) {
                fromAny = distance - point.half
                beside = height
            }
            if (point.isRoad && distance - point.half < fromRoad) {
                fromRoad = distance - point.half
                place = point.place
            }
            val weight = minOf(1.0, (1 + NEAR_COUNTS_MORE / squared) / squared) * (1 - smooth((distance - FELT_FULLY_WITHIN) / (FELT_WITHIN - FELT_FULLY_WITHIN)))
            weights += weight
            sum += height * weight
            hills += point.hills * weight
        }
        // Behind the start it goes across the land, where nobody gets any further
        val toFence = minOf(FENCE_AT - fromRoad, if (place < 0) north - (if (hasLot) RacerCar.BEHIND_LOT else RacerCar.BEHIND_START) + FENCE_BEHIND_CAR else FENCE_AT)
        if (weights == 0.0) return Corner(beside, fromAny, place, toFence)
        val wild = smooth((fromAny - LEVEL_ASIDE) / if (isPass) BLENDS_WITHIN_ON_PASS else BLENDS_WITHIN)
        val land = sum / weights + if (isPass) passCrags(east, north, fromAny) else hillsAt(east, north, fromAny) * hills / weights + crags(east, north, fromAny)
        val height = (beside - BELOW_ROAD) * (1 - wild) + land * wild
        // Only between the road and the fence, a ramp that reaches farther gets lower there
        val ramps = smooth(minOf(fromAny - RAMPS_FROM_ROAD, FENCE_AT - RAMPS_FROM_ROAD - fromAny) / RAMPS_BEGIN_WITHIN)
        val ramped = if (ramps > 0) height + rampAt(east, north) * ramps else height
        return Corner(levelledForLot(shifted(ramped, east, north, fromRoad), east, north), fromAny, place, toFence)
    }

    /**
     * How much a ramp of earth raises the ground here. Many squares of the land have one: up over its length to the north, the south, the east or the west, then a sharp drop.
     * Keywords: ramp, jump, land, bump, height, offroad
     */
    private fun rampAt(east: Double, north: Double): Double {
        val column = floor(east / RAMP_SQUARE).toInt()
        val row = floor(north / RAMP_SQUARE).toInt()
        fun chosen(choice: Int, below: Int) = chosenFrom(road.seed xor RAMP_SEED, keyOf(column, row) * 4 + choice, below)
        if (chosen(0, 100) >= RAMPS_IN_PERCENT) return 0.0
        // On a corner of the ground, so its foot and its top are too
        fun onCorner(meters: Double) = floor(meters / LAND_CELL) * LAND_CELL
        val further = east - onCorner((column + 0.3 + chosen(1, 40) / 100.0) * RAMP_SQUARE)
        val onwards = north - onCorner((row + 0.3 + chosen(2, 40) / 100.0) * RAMP_SQUARE)
        val direction = chosen(3, 4)
        val aside = abs(if (direction < 2) further else onwards)
        // From its foot to its top
        val up = (if (direction < 2) onwards else further) * (if (direction % 2 == 0) 1 else -1) + RAMP_LONG - LAND_CELL
        if (aside >= RAMP_WIDE || up <= 0 || up >= RAMP_LONG + RAMP_DROP) return 0.0
        val climbed = if (up <= RAMP_LONG) up / RAMP_LONG else 1 - (up - RAMP_LONG) / RAMP_DROP
        return RAMP_HIGH * climbed * smooth((RAMP_WIDE - aside) / LAND_CELL)
    }

    /** Around the parking lot the ground is level and slowly becomes the land. The lot lies behind the start, where the road goes straight north. */
    private fun levelledForLot(height: Double, east: Double, north: Double): Double {
        if (!hasLot) return height
        val outside = hypot(maxOf(0.0, abs(east) - LOT_HALF), maxOf(0.0, maxOf(north, -LOT_LENGTH - north)))
        val share = smooth((outside - LOT_LEVEL_ASIDE) / LOT_BLENDS_WITHIN)
        return -BELOW_ROAD * (1 - share) + height * share
    }

    private fun hillsAt(east: Double, north: Double, fromRoad: Double): Double {
        val rise = ((fromRoad - 5) / 90).coerceIn(0.0, 1.6)
        return HILLS_RISE * rise * rise * (1 + 0.45 * sin(north * 0.052 + east * 0.017) + 0.25 * sin(east * 0.071 - north * 0.043))
    }

    private fun crags(east: Double, north: Double, fromRoad: Double): Double =
        ((fromRoad - 90) / 60).coerceIn(0.0, 1.0) * (4 * sin(north * 0.045 + east * 0.03) + 1.5 * sin(north * 0.08 - east * 0.07))

    private fun passCrags(east: Double, north: Double, fromRoad: Double): Double =
        ((fromRoad - 14) / 46).coerceIn(0.0, 1.0) * (4 * sin(north * 0.05 + east * 0.03) + 1.5 * sin(east * 0.09 - north * 0.04))

    /**
     * The [height] of the ground with a gorge below a bridge or a gap, or with a hill over a tunnel. A hill never gets onto the road.
     * Keywords: gorge, hill, pit, bridge, tunnel, ground, height
     */
    private fun shifted(height: Double, east: Double, north: Double, fromRoad: Double): Double {
        var lowest = height
        var highest = height
        forEachNear(shifts, east, north, HILL_REACHES) { shift ->
            val distance = hypot(east - shift.east, north - shift.north)
            val share = smooth(1 - (distance - shift.fullWithin) / (shift.endsAt - shift.fullWithin))
            val moved = height + (shift.height - height) * if (shift.height > height) share * smooth(fromRoad / HILL_KEEPS_FROM_ROAD) else share
            lowest = minOf(lowest, moved)
            highest = maxOf(highest, moved)
        }
        return if (height - lowest > highest - height) lowest else highest
    }

    /**
     * How high the ground is, in meters above the start of the road. Between the corners it is the same two triangles that the picture has.
     * Keywords: height, ground, land, map, terrain
     */
    fun heightAt(east: Double, north: Double): Double {
        val column = floor(east / LAND_CELL).toInt()
        val row = floor(north / LAND_CELL).toInt()
        val further = east / LAND_CELL - column
        val onwards = north / LAND_CELL - row
        val here = corner(column, row).height
        val across = corner(column + 1, row + 1).height
        return if (further >= onwards) corner(column + 1, row).height.let { here + (it - here) * further + (across - it) * onwards }
        else corner(column, row + 1).height.let { here + (it - here) * onwards + (across - it) * further }
    }

    /**
     * The trees, the house with what stands beside it and the bales on the tile after so many times [LAND_TILE] meters to the east and to the north. They are the same for everybody. Their place is that to the north and
     * their x that to the east, as for a car on a straight road to the north.
     * Keywords: trees, forest, house, hay, tractor, tile, land, obstacles, seed
     */
    fun treesOn(east: Int, north: Int): List<Obstacle> = trees.getOrPut(keyOf(east, north)) {
        val first = FIRST_TREE + tileNumber(east, north) * TREES_TRIED
        val house = houseOn(east, north)
        val standing = listOfNotNull(house) + (0 until TREES_TRIED).mapNotNull { index ->
            fun chosen(choice: Int, below: Int) = chosenFrom(road.seed.inv(), (first + index) * 3L + choice, below)
            val x = (east + chosen(0, 10_000) / 10_000.0) * LAND_TILE
            val place = (north + chosen(1, 10_000) / 10_000.0) * LAND_TILE
            Obstacle(first + index, ObstacleKind.TREE, place, x).takeIf { (house == null || hypot(x - house.x, place - house.place) > HOUSE_YARD) && hasRoomForTree(x, place) && chosen(2, 100) < 55 + 45 * sin(x * 0.021) * sin(place * 0.017) }
        }
        standing + house?.let(::besideHouse).orEmpty() + balesOn(east, north, standing)
    }

    private fun tileNumber(east: Int, north: Int): Int = (east + TILES_ACROSS / 2) * TILES_ACROSS + north + TILES_ACROSS / 2

    /**
     * A tractor and a cart full of hay at two corners of a [house], or only one of them, or none.
     * Keywords: tractor, cart, hay, yard, house, farm, land
     */
    private fun besideHouse(house: Obstacle): List<Obstacle> {
        val number = house.id - FIRST_HOUSE
        fun chosen(choice: Int, below: Int) = chosenFrom(road.seed xor HAY_SEED, number * 4L + choice, below)
        val corner = chosen(0, 4)
        return listOf(Triple(ObstacleKind.TRACTOR, FIRST_TRACTOR, corner), Triple(ObstacleKind.HAY_CART, FIRST_HAY_CART, (corner + 1 + chosen(1, 3)) % 4)).mapIndexedNotNull { index, (kind, first, at) ->
            val x = house.x + if (at % 2 == 0) YARD_THINGS_AT else -YARD_THINGS_AT
            val place = house.place + if (at < 2) YARD_THINGS_AT else -YARD_THINGS_AT
            Obstacle(first + number, kind, place, x).takeIf { chosen(2 + index, 100) < YARD_THINGS_IN_PERCENT && hasRoomForTree(x, place) && steepnessAt(x, place) < STEEPEST_IN_YARD }
        }
    }

    /**
     * The bales on a tile, never close to what is [standing] there. A pass has none, its meadows are too steep.
     * Keywords: hay, bales, field, wheat, meadow, tile, land
     */
    private fun balesOn(east: Int, north: Int, standing: List<Obstacle>): List<Obstacle> {
        if (isPass) return emptyList()
        val bales = mutableListOf<Obstacle>()
        for (index in 0 until BALES_TRIED) {
            val id = FIRST_HAY + tileNumber(east, north) * BALES_TRIED + index
            fun chosen(choice: Int, below: Int) = chosenFrom(road.seed xor HAY_SEED, id * 3L + choice, below)
            val x = (east + chosen(0, 10_000) / 10_000.0) * LAND_TILE
            val place = (north + chosen(1, 10_000) / 10_000.0) * LAND_TILE
            val percent = when (fieldAt((x / LAND_CELL).roundToInt(), (place / LAND_CELL).roundToInt())) {
                Field.WHEAT -> BALES_IN_WHEAT_PERCENT
                null -> BALES_ON_MEADOW_PERCENT
                else -> 0
            }
            if (chosen(2, 100) >= percent || !hasRoomFor(x, place, HAY_FROM_ROAD, STEEPEST_WITH_BALES)) continue
            if (standing.any { hypot(x - it.x, place - it.place) < if (it.kind == ObstacleKind.HOUSE) HOUSE_YARD else BALE_FROM_TREE } || bales.any { hypot(x - it.x, place - it.place) < BALE_FROM_BALE }) continue
            bales += Obstacle(id, ObstacleKind.HAY, place, x)
        }
        return bales
    }

    /**
     * What grows around the corner of the ground after so many times [LAND_CELL] meters to the east and to the north, null for a meadow.
     * Keywords: field, wheat, rape, plough, meadow, crop, land
     */
    fun fieldAt(east: Int, north: Int): Field? {
        val number = east.floorDiv(FIELD_CELLS) * 100_003L + north.floorDiv(FIELD_CELLS)
        val field = Field.entries.getOrNull(chosenFrom(road.seed, number, FIELDS_ONE_IN * Field.entries.size)) ?: return null
        fun height(a: Int, b: Int) = corner(east + a, north + b).height
        val steepness = hypot(height(1, 0) - height(-1, 0), height(0, 1) - height(0, -1)) / (2 * LAND_CELL)
        return field.takeIf { height(0, 0) < FIELDS_UP_TO && steepness < FIELDS_FLAT }
    }

    /**
     * Somebody has driven into the hay with this [id]: it is gone for everybody in the race.
     * Keywords: hay, bale, burst, gone, remove, hit
     */
    fun burst(id: Int) {
        burst += id
    }

    fun hasBurst(id: Int): Boolean = id in burst

    /** Some tiles have a house, where the land is flat enough and far enough from the road. */
    private fun houseOn(east: Int, north: Int): Obstacle? {
        val number = tileNumber(east, north)
        fun chosen(choice: Int, below: Int) = chosenFrom(road.seed xor HOUSE_SEED, number * 3L + choice, below)
        if (chosen(0, 100) >= HOUSES_IN_PERCENT) return null
        val x = (east + (20 + chosen(1, 60)) / 100.0) * LAND_TILE
        val place = (north + (20 + chosen(2, 60)) / 100.0) * LAND_TILE
        if (!hasRoomForTree(x, place) || corner((x / LAND_CELL).roundToInt(), (place / LAND_CELL).roundToInt()).fromRoad < HOUSE_FROM_ROAD) return null
        val half = ObstacleKind.HOUSE.halfWidth
        if (listOf(-half, half).any { a -> listOf(-half, half).any { b -> rampAt(x + a, place + b) > 0 } }) return null
        if (steepnessAt(x, place) > STEEPEST_WITH_HOUSE) return null
        return Obstacle(FIRST_HOUSE + number, ObstacleKind.HOUSE, place, x)
    }

    private fun hasRoomForTree(east: Double, north: Double): Boolean = hasRoomFor(east, north, if (isPass) TREE_FROM_ROAD_ON_PASS else TREE_FROM_ROAD, STEEPEST_WITH_TREES)

    /**
     * Whether something can stand on the land there, at least [fromRoad] meters beside it and where the ground is less steep than [steepest]: not on the lot, not on a ramp, and inside of the fence.
     * Keywords: room, place, free, land, tree, cow, hay, flat
     */
    fun hasRoomFor(east: Double, north: Double, fromRoad: Double, steepest: Double): Boolean {
        if (hasLot && abs(east) < LOT_HALF + LOT_LEVEL_ASIDE && north in -LOT_LENGTH - LOT_LEVEL_ASIDE..LOT_LEVEL_ASIDE) return false
        val here = corner((east / LAND_CELL).roundToInt(), (north / LAND_CELL).roundToInt())
        if (here.fromRoad < fromRoad) return false
        if (rampAt(east, north) > 0) return false
        return here.fromRoad < FENCE_AT && steepnessAt(east, north) < steepest
    }

    /**
     * How much the ground rises for every meter in its steepest direction.
     * Keywords: slope, steepness, ground, flat, land
     */
    private fun steepnessAt(east: Double, north: Double): Double =
        MapSpot(east, north).let { hypot(slopeTowards(it, heading = 0.0), slopeTowards(it, heading = PI / 2)) }

    // ── For a car ──

    /**
     * How high a car at [x] stands above the road next to it, in meters. 0 on the road, then comes the verge and then the ground.
     * Keywords: lift, height, verge, ground, land, car, offroad
     */
    fun liftAt(place: Double, x: Double): Double {
        val outwards = abs(x) - edge
        if (outwards <= 0) return 0.0
        val spot = course.toMap(place, x)
        val ground = heightAt(spot.east, spot.north) - course.height
        return if (outwards >= VERGE.last().first) ground else maxOf(ground, vergeAt(outwards))
    }

    private fun vergeAt(outwards: Double): Double {
        val (from, to) = VERGE.zipWithNext().first { outwards <= it.second.first }
        return from.second + (to.second - from.second) * (outwards - from.first) / (to.first - from.first)
    }

    /**
     * How much the ground rises at a spot of the map for every meter towards a [heading], in radians to the right of the north.
     * Keywords: slope, steep, ground, uphill, land, heading
     */
    fun slopeTowards(spot: MapSpot, heading: Double): Double {
        val east = SLOPE_STEP * sin(heading)
        val north = SLOPE_STEP * cos(heading)
        return (heightAt(spot.east + east, spot.north + north) - heightAt(spot.east - east, spot.north - north)) / (2 * SLOPE_STEP)
    }

    /**
     * What is under a car at [x]. On a pass the slopes are too steep for a dirt track.
     * Keywords: surface, ground, dirt, grass, asphalt, offroad, track
     */
    fun surfaceAt(place: Double, x: Double): Surface {
        val outwards = abs(x) - edge
        return when {
            outwards <= 0 -> Surface.ASPHALT
            outwards <= VERGE.last().first || !isPass && abs(outwards - trackMiddleAt(place)) <= TRACK_HALF -> Surface.DIRT
            else -> Surface.GRASS
        }
    }

    /**
     * How far the middle of the dirt track is from the edge of the road, in meters.
     * Keywords: dirt, track, path, middle, offroad, beside
     */
    private fun trackMiddleAt(place: Double): Double = TRACK_MIDDLE + TRACK_SWINGS * sin(place / TRACK_REPEATS * 2 * PI)
}
