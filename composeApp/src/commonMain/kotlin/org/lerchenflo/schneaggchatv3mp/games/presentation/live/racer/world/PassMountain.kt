package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.world

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.RacerRoad
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.TightBend
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Finish
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.MeshBuilder
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.MeshShape
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Point3
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.StageCourse
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.meshShape
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.mix
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.shareBetween
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.smooth
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

/** Between two corners of the ground, in meters. */
private const val CELL = 4f
private const val ROWS = 15

/** How much of the mountain one [PassMountain.Slope] has, on the way up. */
internal const val SLOPE_DEPTH = CELL * ROWS

/** Around a tunnel a cell is cut into so many parts in both directions, so that only those inside of it are missing. */
private const val PARTS_OF_CELL = 8
private const val HALF_CELL = CELL / 2

private const val ROAD_EVERY = 5
private const val ROAD_BEFORE_START = 300
private const val ROAD_AFTER_FINISH = 420

/** The mountain goes on so far below, above and beside the road. */
private const val MORE_SLOPES = 2
private const val MORE_ASIDE = 150f

/** Only the road that is not further up or down the mountain than this decides about the height of a place, the less the further it is. */
private const val FELT_WITHIN = 100f

/** Above and below the whole road its two ends still count, so that the mountain goes on there. */
private const val END_COUNTS = 0.001f

/** From the edge of the road: level so far that no triangle of the ground cuts into the road, then it slowly becomes the mountain. */
private const val LEVEL_ASIDE = 7f
private const val BLENDS_WITHIN = 9f
private const val BELOW_ROAD = 0.35f

private const val TREES = 46
private const val TREE_ASIDE = 9f
private const val NEAR_TREE_ASIDE = 22f
private const val STEEPEST_WITH_TREES = 1f

/** Above the start of the race, in meters. */
private const val TREES_GET_RARE = 160f
private const val TREE_LINE = 380f
private const val SNOW_FROM = 330f
private const val SNOW_FULL = 520f

private const val ROCK_FROM_STEEPNESS = 0.75f
private const val ONLY_ROCK_FROM_STEEPNESS = 1.35f
private val Snow = Color(0xFFE9EEF2)

/**
 * The mountain that a road with hairpins climbs. It is made around the road, not bent along it: each leg lies beside the ones before and after it, and the
 * ground between them connects their heights. The [ways] between two legs lie on it too, see [PassWayLand]. [course]: an own one, because this is worked
 * out beside the pictures.
 */
internal class PassMountain(road: RacerRoad, private val halfRoad: Float, course: StageCourse, ways: List<PassWayLand> = emptyList()) {

    /** A place in the middle of the road. [up] and [across] are those of the mountain, [aheadUp] and [aheadAcross] the direction of the road. */
    private class RoadPoint(val up: Float, val across: Float, val height: Float, val aheadUp: Float, val aheadAcross: Float, val rise: Float, val half: Float)

    /** A place where the ground is not as high as the ways around it, see [GroundShift]. */
    private class ShiftedPoint(val up: Float, val across: Float, val shift: GroundShift)

    /** A part of the mountain, all of it as wide as needed. [trees] can be left out. */
    class Slope(val ground: MeshShape, val trees: MeshShape)

    private class Ground(val height: Float, val fromRoad: Float)

    private val directions = road.hairpins.first().let { directionsAlong(it) }
    private val upX = sin(directions)
    private val upZ = -cos(directions)
    private val points: List<RoadPoint>
    private val slopeOfPoint: Map<Int, List<RoadPoint>>
    private val ends: List<RoadPoint>
    private val shifts: List<ShiftedPoint> = ways.flatMap { it.groundShifts() }.map { ShiftedPoint(upOf(it.at), acrossOf(it.at), it) }

    /** Inside of the tunnels, see [PassWayLand.tunnelPoints]. */
    private val tunnels: List<RoadPoint> = ways.flatMap { pointsOf(it.tunnelPoints()) }

    /** The numbers of all slopes, the lowest one first. */
    val slopes: IntRange

    init {
        val end = (road.finish ?: road.hairpins.last().to).toInt() + ROAD_AFTER_FINISH
        val places = (-ROAD_BEFORE_START..end step ROAD_EVERY).map { it to course.carry(Point3(0f, 0f, -it.toFloat())) }
        points = places.zipWithNext { (_, at), (_, next) ->
            val way = next - at
            val length = hypot(way.x, way.z)
            RoadPoint(upOf(at), acrossOf(at), at.y, (way.x * upX + way.z * upZ) / length, (way.z * upX - way.x * upZ) / length, way.y / length, halfRoad)
        }
        slopeOfPoint = (points + ways.flatMap { pointsOf(it.groundPoints()) }).groupBy { numberOf(it.up) }
        ends = listOf(points.minBy { it.up }, points.maxBy { it.up })
        slopes = slopeOfPoint.keys.min() - MORE_SLOPES..slopeOfPoint.keys.max() + MORE_SLOPES
    }

    /**
     * The [ground] of a way in the numbers of the mountain.
     * Keywords: way, shortcut, points, ground, mountain
     */
    private fun pointsOf(ground: List<GroundPoint>): List<RoadPoint> = ground.map { point ->
        RoadPoint(upOf(point.at), acrossOf(point.at), point.at.y, point.ahead.x * upX + point.ahead.z * upZ, point.ahead.z * upX - point.ahead.x * upZ, point.rise, point.half)
    }

    /** Halfway between the directions of its legs. */
    private fun directionsAlong(first: TightBend): Float = first.side * HALF_TURN

    private fun upOf(at: Point3) = at.x * upX + at.z * upZ
    private fun acrossOf(at: Point3) = at.z * upX - at.x * upZ
    private fun numberOf(up: Float) = floor(up / SLOPE_DEPTH).toInt()
    private fun inWorld(up: Float, across: Float, height: Float) = Point3(up * upX - across * upZ, height, up * upZ + across * upX)

    /** On which slope the road is at this [place]. */
    fun slopeAt(place: Double): Int = numberOf(points[((place + ROAD_BEFORE_START) / ROAD_EVERY).toInt().coerceIn(points.indices)].up)

    fun slope(number: Int): Slope {
        val reach = ceil(FELT_WITHIN / SLOPE_DEPTH).toInt()
        val near = (number - reach..number + reach).flatMap { slopeOfPoint[it].orEmpty() }
        val beside = near.ifEmpty { ends }
        val first = floor((beside.minOf { it.across } - MORE_ASIDE) / CELL).toInt()
        val columns = ceil((beside.maxOf { it.across } + MORE_ASIDE) / CELL).toInt() - first + 1
        val shiftsHere = shifts.filter { it.up in (number - 1) * SLOPE_DEPTH..(number + 2) * SLOPE_DEPTH }
        val random = Random(number)
        return Slope(ground = meshShape { ground(near, shiftsHere, number, first, columns) }, trees = meshShape { trees(near, shiftsHere, number, first * CELL, columns * CELL, random) })
    }

    private fun MeshBuilder.ground(near: List<RoadPoint>, shifts: List<ShiftedPoint>, number: Int, first: Int, columns: Int) {
        // One more on every side, for how steep it is at the edges
        val heights = List(ROWS + 3) { row -> FloatArray(columns + 2) { column -> groundAt(near, shifts, number * SLOPE_DEPTH + (row - 1) * CELL, (first + column - 1) * CELL).height } }
        val colors = HashMap<Point3, Color>()
        val corners = List(ROWS + 1) { row ->
            List(columns) { column ->
                val height = heights[row + 1][column + 1]
                val steepness = hypot(heights[row + 2][column + 1] - heights[row][column + 1], heights[row + 1][column + 2] - heights[row + 1][column]) / (2 * CELL)
                inWorld(number * SLOPE_DEPTH + row * CELL, (first + column) * CELL, height).also { colors[it] = colorOf(height, steepness, first + column + number * ROWS + row) }
            }
        }
        val tunnelsHere = tunnels.filter { it.up in (number - 1) * SLOPE_DEPTH..(number + 2) * SLOPE_DEPTH }
        val opened = HashMap<Pair<Int, Int>, List<Point3>>()
        if (tunnelsHere.isNotEmpty()) for (row in 0 until ROWS) for (column in 0 until columns - 1) {
            val cell = listOf(corners[row][column], corners[row][column + 1], corners[row + 1][column + 1], corners[row + 1][column])
            if (tunnelsHere.any { it.touches(cell) }) opened[column to row] = cell
        }
        skin(columns, ROWS + 1, glow = Finish.GRASS.mark, isLeftOut = { column, row -> column to row in opened }, color = colors::getValue) { column, row -> corners[row][column] }
        opened.values.forEach { cell -> aroundTunnel(cell, cell.map(colors::getValue), tunnelsHere) }
    }

    /**
     * A [cell] of the ground without what is inside of a tunnel, else the slope would close the tunnel where it rises over it.
     * Keywords: tunnel, hole, cut, ground, cell, opening
     */
    private fun MeshBuilder.aroundTunnel(cell: List<Point3>, colors: List<Color>, tunnels: List<RoadPoint>) {
        fun spot(column: Int, row: Int): Point3 {
            val across = column / PARTS_OF_CELL.toFloat()
            val low = cell[0] + (cell[1] - cell[0]) * across
            val high = cell[3] + (cell[2] - cell[3]) * across
            return low + (high - low) * (row / PARTS_OF_CELL.toFloat())
        }
        for (row in 0 until PARTS_OF_CELL) for (column in 0 until PARTS_OF_CELL) {
            val part = listOf(spot(column, row), spot(column + 1, row), spot(column + 1, row + 1), spot(column, row + 1))
            if (tunnels.any { it.isAround(part) }) continue
            val share = (column + 0.5f) / PARTS_OF_CELL
            val color = lerp(lerp(colors[0], colors[1], share), lerp(colors[3], colors[2], share), (row + 0.5f) / PARTS_OF_CELL)
            quad(part[0], part[1], part[2], part[3], color, Finish.GRASS.mark)
        }
    }

    /**
     * Whether a whole [cell] of the ground is so near and so low that some of it may be inside of the tunnel at this point.
     * Keywords: tunnel, near, cell, ground
     */
    private fun RoadPoint.touches(cell: List<Point3>): Boolean {
        val middle = (cell[0] + cell[2]) * 0.5f
        val reach = half + HALF_CELL
        return abs(upOf(middle) - up) <= reach && abs(acrossOf(middle) - across) <= reach && isAsHighAs(cell)
    }

    /**
     * Whether the middle of a small [part] of the ground is inside of the tunnel at this point.
     * Keywords: tunnel, inside, part, ground, hole
     */
    private fun RoadPoint.isAround(part: List<Point3>): Boolean {
        val middle = (part[0] + part[2]) * 0.5f
        val further = upOf(middle) - up
        val beside = acrossOf(middle) - across
        return abs(further * aheadUp + beside * aheadAcross) <= TUNNEL_CUT_WITHIN && abs(further * aheadAcross - beside * aheadUp) <= half && isAsHighAs(part)
    }

    /**
     * Whether some of [ground] is between the floor and the roof of the tunnel at this point.
     * Keywords: tunnel, height, floor, roof, ground
     */
    private fun RoadPoint.isAsHighAs(ground: List<Point3>): Boolean = ground.maxOf { it.y } > height && ground.minOf { it.y } < height + TUNNEL_HEIGHT

    private fun colorOf(height: Float, steepness: Float, number: Int): Color {
        val grass = lerp(Meadow, HighMeadow, shareBetween(height, 40f, 260f))
        val uneven = steepness + 0.12f * sin(number * 1.9f)
        val ground = lerp(grass, Rock, shareBetween(uneven, ROCK_FROM_STEEPNESS, ONLY_ROCK_FROM_STEEPNESS))
        val snow = shareBetween(height + 30f * sin(number * 0.7f), SNOW_FROM, SNOW_FULL) * (1f - 0.7f * shareBetween(uneven, ROCK_FROM_STEEPNESS, ONLY_ROCK_FROM_STEEPNESS))
        return lerp(ground, Snow, snow)
    }

    private fun MeshBuilder.trees(near: List<RoadPoint>, shifts: List<ShiftedPoint>, number: Int, from: Float, width: Float, random: Random) = repeat(TREES) {
        val up = (number + random.nextFloat()) * SLOPE_DEPTH
        val across = from + random.nextFloat() * width
        val ground = groundAt(near, shifts, up, across)
        val steepness = hypot(groundAt(near, shifts, up + 2f, across).height - ground.height, groundAt(near, shifts, up, across + 2f).height - ground.height) / 2f
        val isTooHigh = random.nextFloat() < shareBetween(ground.height, TREES_GET_RARE, TREE_LINE)
        if (ground.fromRoad < TREE_ASIDE || steepness > STEEPEST_WITH_TREES || isTooHigh) return@repeat
        standing(inWorld(up, across, ground.height - 0.3f), turn = random.nextFloat() * 6f) {
            val height = random.between(7f, 14f)
            if (ground.fromRoad < NEAR_TREE_ASIDE) spruce(random, height) else farSpruce(random, height)
        }
    }

    /** Next to a road it is as high as that one, in between it goes from one leg to the other. The same for a place at the edge of two slopes, or there would be a gap. */
    private fun groundAt(near: List<RoadPoint>, shifts: List<ShiftedPoint>, up: Float, across: Float): Ground {
        var fromRoad = Float.MAX_VALUE
        var roadHeight = 0f
        var weights = 0f
        var sum = 0f
        fun count(point: RoadPoint, share: Float) {
            val aheadUp = up - point.up
            val aheadAcross = across - point.across
            val distance = hypot(aheadUp, aheadAcross)
            val height = point.height + point.rise * (aheadUp * point.aheadUp + aheadAcross * point.aheadAcross).coerceIn(-ROAD_EVERY.toFloat(), ROAD_EVERY.toFloat())
            if (distance - point.half < fromRoad) {
                fromRoad = distance - point.half
                roadHeight = height
            }
            val weight = (1f / (distance * distance * distance)).coerceAtMost(1f) * share
            weights += weight
            sum += height * weight
        }
        near.forEach { point -> count(point, share = 1f - smooth(shareBetween(abs(up - point.up), 0f, FELT_WITHIN))) }
        ends.forEach { point -> count(point, share = END_COUNTS) }
        val wild = smooth(shareBetween(fromRoad, LEVEL_ASIDE, LEVEL_ASIDE + BLENDS_WITHIN))
        val crags = shareBetween(fromRoad, 14f, 60f) * (4f * sin(up * 0.07f + across * 0.045f) + 2.5f * sin(across * 0.13f - up * 0.05f))
        return Ground(shifted(mix(roadHeight - BELOW_ROAD, sum / weights + crags, wild), shifts, up, across), fromRoad)
    }

    /**
     * The [height] of the ground with a gorge below a bridge or a gap, or with a hill over a tunnel.
     * Keywords: gorge, hill, pit, bridge, tunnel, ground, height
     */
    private fun shifted(height: Float, shifts: List<ShiftedPoint>, up: Float, across: Float): Float {
        var lowest = height
        var highest = height
        for (point in shifts) {
            val share = smooth(1f - shareBetween(hypot(up - point.up, across - point.across), point.shift.fullWithin, point.shift.endsAt))
            if (share <= 0f) continue
            val shifted = mix(height, point.shift.at.y, share)
            lowest = minOf(lowest, shifted)
            highest = maxOf(highest, shifted)
        }
        return if (height - lowest > highest - height) lowest else highest
    }

    private companion object {
        /** Half of the 165 degrees that every hairpin turns. */
        const val HALF_TURN = (82.5 * PI / 180).toFloat()
    }
}
