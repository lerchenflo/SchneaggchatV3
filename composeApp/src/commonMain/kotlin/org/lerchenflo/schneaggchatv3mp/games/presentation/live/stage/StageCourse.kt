package org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage

import io.github.erkko68.filament.Box
import io.github.erkko68.filament.MaterialInstance
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.sqrt

/** Between two nodes, in meters. */
private const val NODE_EVERY = 10
private const val STEPS_PER_NODE = 4

/** As in runner_lacquer.mat, enough for [COURSE_PIECE] meters. */
private const val NODES_PER_PIECE = 13
internal const val COURSE_PIECE = (NODES_PER_PIECE - 1) * NODE_EVERY

/** Of a radius: whatever stands further inside of a bend moves together, or it would come out on the other side. */
private const val ROOM_INSIDE = 0.8f

/** Where a side way begins and ends somebody beside its middle is moved on or back a bit, so that nothing jumps. Over so many meters. */
private const val SIDE_WAY_EVENS_OUT = 60f

/** How far the land beside the road reaches, in meters. */
private const val LAND_ASIDE = 210f
private const val LAND_BELOW = 25f
private const val LAND_ABOVE = 75f

/**
 * A way that leaves the track [from] here and comes back [to] there, on its right [side] (1) or left one (-1). Whoever is further than [beyond] beside the middle
 * of the track is on it.
 *
 * @param middle where its own middle is beside that of the track.
 * @param length its own one in meters, it is shorter than the track.
 * @param angle in radians, between the directions of both where it leaves, and [angleAtEnd] where it comes back.
 * @param bendAt one by the radius at so many meters along it, positive to the right.
 */
internal class SideWay(val from: Double, val to: Double, val side: Int, val beyond: Float, val middle: Float, val length: Double, val angle: Double, val angleAtEnd: Double, val bendAt: (Double) -> Double) {
    fun alongAt(place: Double): Double = (place - from) * length / (to - from)
}

/**
 * Where a track with bends and hills really leads. Everything is still placed as if it ran straight towards -z, only while drawing it is put onto the course.
 *
 * @param bendAt one by the radius at so many meters along the track, positive to the right.
 * @param heightAt in meters, and [slopeAt] how much it rises in a meter.
 */
internal class StageCourse(
    private val bendAt: (Double) -> Double,
    private val heightAt: (Double) -> Double,
    private val slopeAt: (Double) -> Double,
    private val sideWays: List<SideWay> = emptyList(),
) {

    /** [aheadX] and [aheadZ]: the direction, one meter long. */
    private class Node(val x: Double, val y: Double, val z: Double, val aheadX: Double, val aheadZ: Double, val slope: Double, val bend: Double, val heading: Double)

    /** The one at 0 and all ahead. Behind it the track is straight and flat. */
    private val nodes = mutableListOf(nodeAt(0, x = 0.0, z = 0.0, heading = 0.0))

    private fun nodeAt(number: Int, x: Double, z: Double, heading: Double): Node {
        val along = number.toDouble() * NODE_EVERY
        return Node(x, heightAt(along), z, sin(heading), -cos(heading), slopeAt(along), bendAt(along), heading)
    }

    private fun node(number: Int): Node {
        if (number < 0) return Node(0.0, 0.0, -number.toDouble() * NODE_EVERY, 0.0, -1.0, 0.0, 0.0, 0.0)
        while (nodes.size <= number) nodes += endOf(nodes.last(), nodes.size - 1, bendAt).let { nodeAt(nodes.size, it.x, it.z, it.heading) }
        return nodes[number]
    }

    private class End(val x: Double, val z: Double, val heading: Double)

    private val sideNodes = HashMap<SideWay, List<Node>>()

    /** Level, and straight on after its end. */
    private fun nodesOf(way: SideWay): List<Node> = sideNodes.getOrPut(way) {
        val start = endOfWay(way, way.from, turned = way.side * way.angle)
        val nodes = (0..(way.length / NODE_EVERY).toInt() + 1).runningFold(start) { last, number ->
            endOf(last, number, way.bendAt).let { Node(it.x, start.y, it.z, sin(it.heading), -cos(it.heading), 0.0, 0.0, it.heading) }
        }
        meeting(nodes, way)
    }

    /** Beside the track, where the [way] leaves it or joins it. */
    private fun endOfWay(way: SideWay, place: Double, turned: Double): Node {
        goAlong(place, ::node)
        val heading = atan2(aheadX, -aheadZ) + turned
        return Node(x - aheadZ * way.middle.toDouble(), y, z + aheadX * way.middle.toDouble(), sin(heading), -cos(heading), 0.0, 0.0, heading)
    }

    /** It ends only nearly at the track, less than a meter beside it. All of it is moved a bit so that it does. */
    private fun meeting(nodes: List<Node>, way: SideWay): List<Node> {
        val end = endOfWay(way, way.to, turned = 0.0)
        goAlong(way.length) { nodes[it.coerceIn(nodes.indices)] }
        val missingX = end.x - x
        val missingZ = end.z - z
        return nodes.mapIndexed { number, node ->
            val share = number * NODE_EVERY / way.length
            Node(node.x + missingX * share, node.y, node.z + missingZ * share, node.aheadX, node.aheadZ, 0.0, 0.0, node.heading)
        }
    }

    /** Where the way from the node [last] with this [number] leads to until the next one. */
    private fun endOf(last: Node, number: Int, bendAt: (Double) -> Double): End {
        val step = NODE_EVERY.toDouble() / STEPS_PER_NODE
        var x = last.x
        var z = last.z
        var heading = last.heading
        repeat(STEPS_PER_NODE) { index ->
            val turned = bendAt(number * NODE_EVERY + (index + 0.5) * step) * step
            x += sin(heading + turned / 2) * step
            z -= cos(heading + turned / 2) * step
            heading += turned
        }
        return End(x, z, heading)
    }

    // The place asked for last. Written over again and again, moving things creates no new objects
    private var x = 0.0
    private var y = 0.0
    private var z = 0.0
    private var aheadX = 0f
    private var aheadZ = -1f
    private var slope = 0f

    /** Where the middle of the way is that somebody at the last place is on. */
    private var middle = 0f

    private fun wayAt(along: Double, aside: Float): SideWay? {
        if (sideWays.isEmpty() || abs(aside) <= sideWays.first().beyond) return null
        return sideWays.firstOrNull { along >= it.from && along < it.to && aside * it.side > 0 }
    }

    /** To the place [along] the track of something [aside], on a side way when [watched] is beyond the edge of the track. */
    private fun goTo(along: Double, aside: Float, watched: Float = aside) {
        val way = wayAt(along, watched)
        middle = way?.middle ?: 0f
        if (way == null) return goAlong(along, ::node)
        val nodes = nodesOf(way)
        val onWay = way.alongAt(along)
        goAlong(onWay) { nodes[it.coerceIn(nodes.indices)] }
        val evening = smooth(1f - (minOf(onWay, way.length - onWay).toFloat() / SIDE_WAY_EVENS_OUT).coerceIn(0f, 1f)) * if (onWay < way.length / 2) 1 else -1
        val further = (aside - middle) * way.side * sin(if (onWay < way.length / 2) way.angle else way.angleAtEnd).toFloat() * evening
        x += aheadX * further
        z += aheadZ * further
    }

    /** The same as in runner_lacquer.mat, or things would not stand on the road. */
    private inline fun goAlong(along: Double, node: (Int) -> Node) {
        val number = floor(along / NODE_EVERY).toInt()
        val from = node(number)
        val to = node(number + 1)
        val share = along / NODE_EVERY - number
        val left = 1 - share
        val fromWeight = (1 + 2 * share) * left * left
        val toWeight = share * share * (3 - 2 * share)
        val fromPull = share * left * left * NODE_EVERY
        val toPull = -share * share * left * NODE_EVERY
        x = from.x * fromWeight + to.x * toWeight + from.aheadX * fromPull + to.aheadX * toPull
        y = from.y * fromWeight + to.y * toWeight + from.slope * fromPull + to.slope * toPull
        z = from.z * fromWeight + to.z * toWeight + from.aheadZ * fromPull + to.aheadZ * toPull
        val directionX = from.aheadX * left + to.aheadX * share
        val directionZ = from.aheadZ * left + to.aheadZ * share
        val length = sqrt(directionX * directionX + directionZ * directionZ)
        aheadX = (directionX / length).toFloat()
        aheadZ = (directionZ / length).toFloat()
        slope = (from.slope * left + to.slope * share).toFloat()
    }

    /** Takes a pose for the straight track in [matrix], from [offset] on, onto the course. */
    fun carry(matrix: FloatArray, offset: Int = 0) {
        val aside = matrix[offset + 12]
        goTo(along = -matrix[offset + 14].toDouble(), aside)
        val above = matrix[offset + 13]
        for (axis in 0 until 3) {
            val column = offset + axis * 4
            turn(matrix, column, right = matrix[column], up = matrix[column + 1], back = matrix[column + 2])
        }
        turn(matrix, offset + 12, right = aside - middle, up = above, back = 0f)
        matrix[offset + 12] += x.toFloat()
        matrix[offset + 13] += y.toFloat()
        matrix[offset + 14] += z.toFloat()
    }

    /** Writes a direction of the straight track into [target], as it is at the place of the last [goTo]: ahead goes uphill, to the right is always level. */
    private fun turn(target: FloatArray, offset: Int, right: Float, up: Float, back: Float) {
        val flat = 1f / sqrt(1f + slope * slope)
        val onwards = -(back + slope * up) * flat
        target[offset] = -aheadZ * right + aheadX * onwards
        target[offset + 1] = (up - slope * back) * flat
        target[offset + 2] = aheadX * right + aheadZ * onwards
    }

    private fun turned(right: Float, up: Float, back: Float): Point3 = FloatArray(3).let {
        turn(it, 0, right, up, back)
        Point3(it[0], it[1], it[2])
    }

    private val here: Point3 get() = Point3(x.toFloat(), y.toFloat(), z.toFloat())

    /** Where [point] of the straight track is, seen as if the track went on straight from [from]. [aside]: of who decides whether that is on a side way. */
    fun carry(point: Point3, from: Point3 = point, aside: Float = from.x): Point3 {
        goTo(along = -from.z.toDouble(), from.x, watched = aside)
        return here + turned(point.x - middle, point.y, point.z - from.z)
    }

    /** The same for a direction. */
    fun carryDirection(direction: Point3, from: Point3): Point3 {
        goTo(along = -from.z.toDouble(), from.x)
        return turned(direction.x, direction.y, direction.z)
    }

    /** The place [onWay] meters along [way] and [aside] from its middle, positive to the right. */
    fun beside(way: SideWay, onWay: Double, aside: Float): Point3 {
        val nodes = nodesOf(way)
        goAlong(onWay) { nodes[it.coerceIn(nodes.indices)] }
        return here + turned(aside, 0f, 0f)
    }

    /** One meter ahead or to the right at a place of [way]. */
    fun directionOn(way: SideWay, onWay: Double, right: Float, ahead: Float): Point3 {
        val nodes = nodesOf(way)
        goAlong(onWay) { nodes[it.coerceIn(nodes.indices)] }
        return turned(right, 0f, -ahead)
    }

    /** How far to the right (x) and above (y) the track is [distance] ahead, for somebody [aside] at [along] who looks along it. */
    fun leadsTo(along: Double, aside: Float, distance: Double): Point3 {
        val far = carry(Point3(aside, 0f, -(along + distance).toFloat()))
        val way = far - carry(Point3(aside, 0f, -along.toFloat()))
        val ahead = way.x * aheadX + way.z * aheadZ
        return Point3(x = -way.x * aheadZ + way.z * aheadX, y = way.y - slope * ahead, z = -ahead)
    }

    /** How much further to the right somebody [aside] looks in the end who goes on straight [from] one place [to] another, only by getting onto a side way or off it. */
    fun turnsBetween(from: Double, to: Double, aside: Float): Float {
        if (from > to) return -turnsBetween(to, from, aside)
        return sideWays.filter { aside * it.side > it.beyond }.sumOf { way -> way.side * ((if (way.from > from && way.from <= to) way.angle else 0.0) + if (way.to > from && way.to <= to) way.angleAtEnd else 0.0) }.toFloat()
    }

    /**
     * Where somebody is who stands [distance] meters straight behind another one, below 0 before them: the place along the track, and how much further to the
     * right. The other one is [aside] at a [place] and looks [turned] to the right, in radians.
     */
    fun straightBehind(place: Double, aside: Float, turned: Float, distance: Float): Pair<Double, Float> {
        val way = sideWays.firstOrNull { aside * it.side > it.beyond && place >= it.from && place - distance <= it.to }
        val isOnWay = way != null && place < way.to
        val gainOnWay = way?.let { (it.to - it.from) / it.length } ?: 1.0
        // Outside of a bend it takes more than a meter to get one further
        val gainOnTrack = 1 / (1 - aside * bendAt(place))
        val ownGain = if (isOnWay) gainOnWay else gainOnTrack
        // As far as one end of the way that may lie in between
        val near = if (way == null || distance < 0) distance else minOf(distance, ((place - if (isOnWay) way.from else way.to) / ownGain / cos(turned)).toFloat())
        val far = distance - near
        val turnedThere = turned + (way?.let { it.side * if (isOnWay) it.angle else it.angleAtEnd } ?: 0.0)
        return Pair(
            place - near * cos(turned) * ownGain - far * cos(turnedThere) * if (isOnWay) gainOnTrack else gainOnWay,
            -near * sin(turned) - far * sin(turnedThere).toFloat(),
        )
    }

    /** Lays [thing], made for [COURSE_PIECE] meters of a straight track, along the course from [from] on. It needs a [paint] of its own. */
    fun lay(thing: StageThing, mesh: StageMesh, paint: MaterialInstance, from: Int) {
        val first = from / NODE_EVERY
        val start = node(first)
        val places = FloatArray(NODES_PER_PIECE * 4)
        val ways = FloatArray(NODES_PER_PIECE * 4)
        repeat(NODES_PER_PIECE) { index ->
            val node = node(first + index)
            floatArrayOf((node.x - start.x).toFloat(), (node.y - start.y).toFloat(), (node.z - start.z).toFloat(), node.slope.toFloat()).copyInto(places, index * 4)
            floatArrayOf(node.aheadX.toFloat(), node.aheadZ.toFloat(), node.bend.toFloat(), 0f).copyInto(ways, index * 4)
        }
        paint.setParameter("coursePlaces", MaterialInstance.FloatElement.FLOAT4, places, 0, NODES_PER_PIECE)
        paint.setParameter("courseWays", MaterialInstance.FloatElement.FLOAT4, ways, 0, NODES_PER_PIECE)
        paint.setParameter("courseFrom", from.toFloat())
        paint.setParameter("courseRoom", ROOM_INSIDE)
        thing.changeMesh(mesh, boundsOf(places))
        thing.stand(start.x.toFloat(), start.y.toFloat(), start.z.toFloat())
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
