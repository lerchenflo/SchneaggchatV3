package org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage

import io.github.erkko68.filament.Box
import io.github.erkko68.filament.MaterialInstance
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.COURSE_NODE
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.RacerCourse
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.Shortcut
import kotlin.math.abs
import kotlin.math.sqrt

/** As in runner_lacquer.mat, enough for [COURSE_PIECE] meters. */
private const val NODES_PER_PIECE = 13
internal const val COURSE_PIECE = (NODES_PER_PIECE - 1) * COURSE_NODE

/** Of a radius: whatever stands further inside of a bend moves together, or it would come out on the other side. */
private const val ROOM_INSIDE = 0.8f

/** How far the land beside the road reaches, in meters. */
private const val LAND_ASIDE = 210f
private const val LAND_BELOW = 25f
private const val LAND_ABOVE = 75f

/** So far from the middle of the road things lean with its slope, then less and less. In meters. */
private const val SLOPED_UP_TO = 10f
private const val SLOPE_FADES_WITHIN = 8f

/**
 * Puts what is placed along a straight track onto the [road] with its bends and hills. Everything is still placed as if it ran straight towards -z, only while drawing it
 * gets onto the course. In the picture the north is -z.
 */
internal class StageCourse(private val road: RacerCourse) {

    /** Takes a pose for the straight track in [matrix], from [offset] on, onto the course. */
    fun carry(matrix: FloatArray, offset: Int = 0) {
        val aside = matrix[offset + 12]
        road.goTo(-matrix[offset + 14].toDouble(), aside.toDouble())
        val above = matrix[offset + 13]
        for (axis in 0 until 3) {
            val column = offset + axis * 4
            turn(matrix, column, right = matrix[column], up = matrix[column + 1], back = matrix[column + 2])
        }
        val right = aside - road.middle.toFloat()
        turn(matrix, offset + 12, right = right, up = above * unstretched(right), back = upright(right, above * unstretched(right)))
        matrix[offset + 12] += road.east.toFloat()
        matrix[offset + 13] += road.height.toFloat()
        matrix[offset + 14] -= road.north.toFloat()
    }

    /**
     * As [carry], but the slope of the road tilts nothing, the pose in [matrix] has its own: for a car on the open land, where another leg of a pass can be the nearest one at any time.
     * Keywords: level, pose, matrix, slope, car, land, upright
     */
    fun carryLevel(matrix: FloatArray) {
        road.goTo(-matrix[14].toDouble(), matrix[12].toDouble())
        for (axis in 0 until 3) {
            val column = axis * 4
            turn(matrix, column, right = matrix[column], up = matrix[column + 1], back = matrix[column + 2], slope = 0f)
        }
        turn(matrix, 12, right = matrix[12] - road.middle.toFloat(), up = matrix[13], back = 0f, slope = 0f)
        matrix[12] += road.east.toFloat()
        matrix[13] += road.height.toFloat()
        matrix[14] -= road.north.toFloat()
    }

    /**
     * Writes a direction of the straight track into [target], as it is at the last place of the [road]: ahead goes uphill by the [slope], to the right is always level.
     * Keywords: turn, direction, slope, road, matrix
     */
    private fun turn(target: FloatArray, offset: Int, right: Float, up: Float, back: Float, slope: Float = road.slope.toFloat()) {
        val aheadX = road.aheadEast.toFloat()
        val aheadZ = -road.aheadNorth.toFloat()
        val flat = 1f / sqrt(1f + slope * slope)
        val onwards = -(back + slope * up) * flat
        target[offset] = -aheadZ * right + aheadX * onwards
        target[offset + 1] = (up - slope * back) * flat
        target[offset + 2] = aheadX * right + aheadZ * onwards
    }

    /**
     * What to move back so that something far beside the road is straight above its place and does not lean with the slope of the road.
     * Keywords: slope, upright, land, offroad, height, shift
     */
    private fun upright(right: Float, above: Float): Float =
        -road.slope.toFloat() * above * ((abs(right) - SLOPED_UP_TO) / SLOPE_FADES_WITHIN).coerceIn(0f, 1f)

    /**
     * The share of its height that something far beside the road keeps: moved back by [upright] it would be higher than it should, and a car on the land in it or over it.
     * Keywords: slope, height, land, offroad, stretch, scale
     */
    private fun unstretched(right: Float): Float {
        val slope = road.slope.toFloat()
        return 1f + (1f / sqrt(1f + slope * slope) - 1f) * ((abs(right) - SLOPED_UP_TO) / SLOPE_FADES_WITHIN).coerceIn(0f, 1f)
    }

    private fun turned(right: Float, up: Float, back: Float): Point3 = FloatArray(3).let {
        turn(it, 0, right, up, back)
        Point3(it[0], it[1], it[2])
    }

    private val here: Point3 get() = Point3(road.east.toFloat(), road.height.toFloat(), -road.north.toFloat())

    /** Where [point] of the straight track is, seen as if the track went on straight from [from]. [aside]: of who decides whether that is on a side way. */
    fun carry(point: Point3, from: Point3 = point, aside: Float = from.x): Point3 {
        road.goTo(-from.z.toDouble(), from.x.toDouble(), watched = aside.toDouble())
        val right = point.x - road.middle.toFloat()
        val above = point.y * unstretched(right)
        return here + turned(right, above, point.z - from.z + upright(right, above))
    }

    /**
     * As [carry], but the slope of the road at [from] tilts nothing: up is up and level is level, whatever leg of a pass is the nearest one.
     * Keywords: level, upright, camera, point, slope, world
     */
    fun carryLevel(point: Point3, from: Point3): Point3 {
        road.goTo(-from.z.toDouble(), from.x.toDouble())
        return here + levelTurned(right = point.x - road.middle.toFloat(), up = point.y, onwards = from.z - point.z)
    }

    /**
     * The same as [carryLevel] for a direction.
     * Keywords: level, direction, upright, camera, slope
     */
    fun carryDirectionLevel(direction: Point3, from: Point3): Point3 {
        road.goTo(-from.z.toDouble(), from.x.toDouble())
        return levelTurned(direction.x, direction.y, onwards = -direction.z)
    }

    private fun levelTurned(right: Float, up: Float, onwards: Float): Point3 {
        val aheadX = road.aheadEast.toFloat()
        val aheadZ = -road.aheadNorth.toFloat()
        return Point3(aheadX * onwards - aheadZ * right, up, aheadX * right + aheadZ * onwards)
    }

    /** The same for a direction. */
    fun carryDirection(direction: Point3, from: Point3): Point3 {
        road.goTo(-from.z.toDouble(), from.x.toDouble())
        return turned(direction.x, direction.y, direction.z)
    }

    /** The place [onWay] meters along [way] and [aside] from its middle, positive to the right. */
    fun beside(way: Shortcut, onWay: Double, aside: Float): Point3 {
        road.goAlongWay(way, onWay)
        return here + turned(aside, 0f, 0f)
    }

    /** One meter ahead or to the right at a place of [way]. */
    fun directionOn(way: Shortcut, onWay: Double, right: Float, ahead: Float): Point3 {
        road.goAlongWay(way, onWay)
        return turned(right, 0f, -ahead)
    }

    /** How far to the right (x) and above (y) the track is [distance] ahead, for somebody [aside] at [along] who looks along it. */
    fun leadsTo(along: Double, aside: Float, distance: Double): Point3 {
        val far = carry(Point3(aside, 0f, -(along + distance).toFloat()))
        val way = far - carry(Point3(aside, 0f, -along.toFloat()))
        val aheadX = road.aheadEast.toFloat()
        val aheadZ = -road.aheadNorth.toFloat()
        val ahead = way.x * aheadX + way.z * aheadZ
        return Point3(x = -way.x * aheadZ + way.z * aheadX, y = way.y - road.slope.toFloat() * ahead, z = -ahead)
    }

    /**
     * Where the track goes to at a place, in the world, for somebody [aside] of its middle. In radians to the right, on a side way that of the side way.
     * Keywords: heading, direction, road, bend, angle, radians
     */
    fun headingAt(along: Double, aside: Float): Float {
        road.goTo(along, aside.toDouble())
        return road.heading.toFloat()
    }

    /** Lays [thing], made for [COURSE_PIECE] meters of a straight track, along the course from [from] on. It needs a [paint] of its own. */
    fun lay(thing: StageThing, mesh: StageMesh, paint: MaterialInstance, from: Int) {
        val first = from / COURSE_NODE
        val start = road.node(first)
        val places = FloatArray(NODES_PER_PIECE * 4)
        val ways = FloatArray(NODES_PER_PIECE * 4)
        repeat(NODES_PER_PIECE) { index ->
            val node = road.node(first + index)
            floatArrayOf((node.east - start.east).toFloat(), (node.height - start.height).toFloat(), (start.north - node.north).toFloat(), node.slope.toFloat()).copyInto(places, index * 4)
            floatArrayOf(node.aheadEast.toFloat(), -node.aheadNorth.toFloat(), node.bend.toFloat(), 0f).copyInto(ways, index * 4)
        }
        paint.setParameter("coursePlaces", MaterialInstance.FloatElement.FLOAT4, places, 0, NODES_PER_PIECE)
        paint.setParameter("courseWays", MaterialInstance.FloatElement.FLOAT4, ways, 0, NODES_PER_PIECE)
        paint.setParameter("courseFrom", from.toFloat())
        paint.setParameter("courseRoom", ROOM_INSIDE)
        thing.changeMesh(mesh, boundsOf(places))
        thing.stand(start.east.toFloat(), start.height.toFloat(), -start.north.toFloat())
    }

    private fun boundsOf(places: FloatArray): Box {
        fun range(axis: Int) = (0 until NODES_PER_PIECE).map { places[it * 4 + axis] }.let { it.min() to it.max() }
        val (left, right) = range(0)
        val (low, high) = range(1)
        val (far, near) = range(2)
        return Box(
            floatArrayOf((left + right) / 2, (low - LAND_BELOW + high + LAND_ABOVE) / 2, (far + near) / 2),
            floatArrayOf((right - left) / 2 + LAND_ASIDE, (high + LAND_ABOVE - low + LAND_BELOW) / 2, (near - far) / 2 + LAND_ASIDE),
        )
    }
}
