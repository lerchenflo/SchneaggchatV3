package org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage

import io.github.erkko68.filament.Box
import io.github.erkko68.filament.MaterialInstance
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

/** How far the land beside the road reaches, in meters. */
private const val LAND_ASIDE = 210f
private const val LAND_BELOW = 25f
private const val LAND_ABOVE = 75f

/**
 * Where a track with bends and hills really leads. Everything is still placed as if it ran straight towards -z, only while drawing it is put onto the course.
 *
 * @param bendAt one by the radius at so many meters along the track, positive to the right.
 * @param heightAt in meters, and [slopeAt] how much it rises in a meter.
 */
internal class StageCourse(private val bendAt: (Double) -> Double, private val heightAt: (Double) -> Double, private val slopeAt: (Double) -> Double) {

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
        while (nodes.size <= number) nodes += nodeAfter(nodes.last(), nodes.size - 1)
        return nodes[number]
    }

    private fun nodeAfter(last: Node, number: Int): Node {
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
        return nodeAt(number + 1, x, z, heading)
    }

    // The place asked for last. Written over again and again, moving things creates no new objects
    private var x = 0.0
    private var y = 0.0
    private var z = 0.0
    private var aheadX = 0f
    private var aheadZ = -1f
    private var slope = 0f

    /** The same as in runner_lacquer.mat, or things would not stand on the road. */
    private fun goTo(along: Double) {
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
        goTo(along = -matrix[offset + 14].toDouble())
        val aside = matrix[offset + 12]
        val above = matrix[offset + 13]
        for (axis in 0 until 3) {
            val column = offset + axis * 4
            turn(matrix, column, right = matrix[column], up = matrix[column + 1], back = matrix[column + 2])
        }
        turn(matrix, offset + 12, right = aside, up = above, back = 0f)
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

    /** Where [point] of the straight track is, seen as if the track went on straight from [from]. */
    fun carry(point: Point3, from: Point3): Point3 {
        goTo(along = -from.z.toDouble())
        return Point3(x.toFloat(), y.toFloat(), z.toFloat()) + turned(point.x, point.y, point.z - from.z)
    }

    /** The same for a direction. */
    fun carryDirection(direction: Point3, from: Point3): Point3 {
        goTo(along = -from.z.toDouble())
        return turned(direction.x, direction.y, direction.z)
    }

    /** How far to the right (x) and above (y) the track is [distance] ahead, for somebody at [along] who looks along it. */
    fun leadsTo(along: Double, distance: Double): Point3 {
        goTo(along + distance)
        val farX = x
        val farY = y
        val farZ = z
        goTo(along)
        val wayX = (farX - x).toFloat()
        val wayZ = (farZ - z).toFloat()
        val ahead = wayX * aheadX + wayZ * aheadZ
        return Point3(x = -wayX * aheadZ + wayZ * aheadX, y = (farY - y).toFloat() - slope * ahead, z = -ahead)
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
