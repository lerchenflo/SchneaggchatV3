package org.lerchenflo.schneaggchatv3mp.games.domain.live.racer

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt

/** Between two nodes, in meters. */
const val COURSE_NODE = 10
private const val STEPS_PER_NODE = 4

/** Where a way begins and ends somebody beside its middle is moved on or back a bit, so that nothing jumps. Over so many meters. */
private const val WAY_EVENS_OUT = 60.0

/** The nearest place of the road is looked for so many meters ahead and behind. That is more than two legs of a pass. */
private const val SEARCHED_WITHIN = 880.0
private const val MOST_SEARCH_STEPS = 12
private const val FOUND_WITHIN = 1e-6
private const val HALVED_TIMES = 30

/** The same for a way, and so close to the spot is found, in meters. */
private const val WAY_SEARCH_STEPS = 8
private const val WAY_FOUND_WITHIN = 0.02

/** On the inside of a bend a search never takes longer steps than by this share of the way to its center. */
private const val LEAST_TO_CENTER = 0.15

/** On the map, in meters from the start of the road: it begins towards the north. */
class MapSpot(val east: Double, val north: Double)

/** As those of a car: [place] along the road, [x] to the right of its middle. */
class RoadSpot(val place: Double, val x: Double)

/** A place in the middle of the road, or of a way. [aheadEast] and [aheadNorth]: its direction, one meter long. [bend]: one by the radius. */
class CourseNode(
    val east: Double, val north: Double, val height: Double, val aheadEast: Double, val aheadNorth: Double, val slope: Double, val bend: Double, val heading: Double,
)

/**
 * Where the [road] with its bends, hills and [ways] lies on a map. Cars on it are counted by place and x, this puts them on the map and back. The picture draws the
 * road along it too. Everybody who asks needs one of their own: it keeps the place that was asked for last, so that asking creates no objects.
 */
class RacerCourse(private val road: RacerRoad, private val ways: List<Shortcut> = emptyList()) {

    /** The one at 0 and all ahead. Behind it the road is straight and flat. */
    private val nodes = mutableListOf(nodeAt(0, east = 0.0, north = 0.0, heading = 0.0))
    private val wayNodes = HashMap<Shortcut, List<CourseNode>>()

    // The place asked for last

    var east = 0.0
        private set
    var north = 0.0
        private set
    var height = 0.0
        private set
    var aheadEast = 0.0
        private set
    var aheadNorth = 1.0
        private set
    var slope = 0.0
        private set

    /** Where the middle of the road is, or of the way that somebody at the last place is on. In the numbers of a car. */
    var middle = 0.0
        private set

    /** To the right of the north, in radians. */
    val heading: Double get() = atan2(aheadEast, aheadNorth)

    private fun nodeAt(number: Int, east: Double, north: Double, heading: Double): CourseNode {
        val place = number.toDouble() * COURSE_NODE
        return CourseNode(east, north, road.heightAt(place), sin(heading), cos(heading), road.slopeAt(place), road.bendAt(place), heading)
    }

    /**
     * The place of the road after [number] times [COURSE_NODE] meters, below 0 behind the start.
     * Keywords: node, road, place, course, map
     */
    fun node(number: Int): CourseNode {
        if (number < 0) return CourseNode(0.0, number.toDouble() * COURSE_NODE, 0.0, 0.0, 1.0, 0.0, 0.0, 0.0)
        while (nodes.size <= number) nodes += endOf(nodes.last(), nodes.size - 1, road::bendAt).let { nodeAt(nodes.size, it.east, it.north, it.heading) }
        return nodes[number]
    }

    private class End(val east: Double, val north: Double, val heading: Double)

    /**
     * Where the road or a way leads to from the node [last] with this [number] until the next one.
     * Keywords: next, node, bend, follow, course
     */
    private fun endOf(last: CourseNode, number: Int, bendAt: (Double) -> Double): End {
        val step = COURSE_NODE.toDouble() / STEPS_PER_NODE
        var east = last.east
        var north = last.north
        var heading = last.heading
        repeat(STEPS_PER_NODE) { index ->
            val turned = bendAt(number * COURSE_NODE + (index + 0.5) * step) * step
            east += sin(heading + turned / 2) * step
            north += cos(heading + turned / 2) * step
            heading += turned
        }
        return End(east, north, heading)
    }

    /** Straight on after its end. */
    private fun nodesOf(way: Shortcut): List<CourseNode> = wayNodes.getOrPut(way) {
        val start = endOfWay(way, way.leaves, turned = way.side * way.angle, slope = way.slopeAt(0.0) ?: 0.0)
        val nodes = (0..(way.length / COURSE_NODE).toInt() + 1).runningFold(start) { last, number ->
            val along = ((number + 1.0) * COURSE_NODE).coerceAtMost(way.length)
            endOf(last, number, way::wayBendAt).let {
                CourseNode(it.east, it.north, start.height + way.heightAt(along), sin(it.heading), cos(it.heading), way.slopeAt(along) ?: 0.0, bend = 0.0, it.heading)
            }
        }
        meeting(nodes, way)
    }

    /**
     * Beside the road, where the [way] leaves it or joins it.
     * Keywords: way, shortcut, begin, end, node, beside
     */
    private fun endOfWay(way: Shortcut, place: Double, turned: Double, slope: Double = 0.0): CourseNode {
        goAlong(place, ::node)
        val turnedTo = heading + turned
        return CourseNode(east + aheadNorth * way.roadMiddle, north - aheadEast * way.roadMiddle, height, sin(turnedTo), cos(turnedTo), slope, bend = 0.0, turnedTo)
    }

    /** It ends only nearly at the road, less than a meter beside it. All of it is moved a bit so that it does. */
    private fun meeting(nodes: List<CourseNode>, way: Shortcut): List<CourseNode> {
        val end = endOfWay(way, way.joins, turned = 0.0)
        goAlong(way.length) { nodes[it.coerceIn(nodes.indices)] }
        val missingEast = end.east - east
        val missingNorth = end.north - north
        return nodes.mapIndexed { number, node ->
            val share = number * COURSE_NODE / way.length
            CourseNode(node.east + missingEast * share, node.north + missingNorth * share, node.height, node.aheadEast, node.aheadNorth, node.slope, node.bend, node.heading)
        }
    }

    /**
     * To the [place] of something at [x], on a way when somebody at [watched] is on it.
     * Keywords: go, place, road, way, map, position
     */
    fun goTo(place: Double, x: Double, watched: Double = x) {
        val way = ways.firstOrNull { it.isOnWay(place, watched) }
        if (way == null) {
            middle = 0.0
            return goAlong(place, ::node)
        }
        val along = way.alongAt(place)
        goAlongWay(way, along)
        middle = way.middle
        val isFirstHalf = along < way.length / 2
        val angle = if (isFirstHalf) way.angle else way.angleAtEnd
        val evening = smooth(1 - minOf(along, way.length - along) / minOf(WAY_EVENS_OUT, way.length / 2))
        val further = (x - middle) * way.side * sin(angle) * evening * if (isFirstHalf) 1 else -1
        // Across the way it is less than across the road, that goes on in another direction
        val nearer = (x - middle) * (cos(angle) - 1) * evening
        east += aheadEast * further + aheadNorth * nearer
        north += aheadNorth * further - aheadEast * nearer
    }

    /**
     * To the middle of the [way], [along] it in meters.
     * Keywords: go, way, shortcut, along, middle
     */
    fun goAlongWay(way: Shortcut, along: Double) {
        val nodes = nodesOf(way)
        goAlong(along) { nodes[it.coerceIn(nodes.indices)] }
        middle = 0.0
    }

    /** The same as in runner_lacquer.mat, or things would not stand on the road. */
    private inline fun goAlong(along: Double, node: (Int) -> CourseNode) {
        val number = floor(along / COURSE_NODE).toInt()
        val from = node(number)
        val to = node(number + 1)
        val share = along / COURSE_NODE - number
        val left = 1 - share
        val fromWeight = (1 + 2 * share) * left * left
        val toWeight = share * share * (3 - 2 * share)
        val fromPull = share * left * left * COURSE_NODE
        val toPull = -share * share * left * COURSE_NODE
        east = from.east * fromWeight + to.east * toWeight + from.aheadEast * fromPull + to.aheadEast * toPull
        north = from.north * fromWeight + to.north * toWeight + from.aheadNorth * fromPull + to.aheadNorth * toPull
        height = from.height * fromWeight + to.height * toWeight + from.slope * fromPull + to.slope * toPull
        val directionEast = from.aheadEast * left + to.aheadEast * share
        val directionNorth = from.aheadNorth * left + to.aheadNorth * share
        val length = sqrt(directionEast * directionEast + directionNorth * directionNorth)
        aheadEast = directionEast / length
        aheadNorth = directionNorth / length
        slope = from.slope * left + to.slope * share
    }

    /**
     * Where a car on the road or on a way is on the map.
     * Keywords: map, convert, road, position, east, north, world
     */
    fun toMap(place: Double, x: Double): MapSpot {
        goTo(place, x)
        return MapSpot(east + aheadNorth * (x - middle), north - aheadEast * (x - middle))
    }

    /**
     * The nearest place of the road, not of its ways. Looked for [around] a place, that is where the car was last. The reverse of [toMap].
     * Keywords: nearest, road, convert, map, place, search, reverse
     */
    fun toRoad(east: Double, north: Double, around: Double): RoadSpot {
        val reach = ((around - SEARCHED_WITHIN) / COURSE_NODE).toInt()..((around + SEARCHED_WITHIN) / COURSE_NODE).toInt()
        fun farFrom(number: Int): Double = node(number).let { (it.east - east) * (it.east - east) + (it.north - north) * (it.north - north) }
        var nearest = reach.minBy(::farFrom)
        // Where the search ends the road may still come nearer
        val onwards = if (nearest == reach.last) 1 else if (nearest == reach.first) -1 else 0
        while (onwards != 0 && farFrom(nearest + onwards) < farFrom(nearest)) nearest += onwards
        var place = nearest.toDouble() * COURSE_NODE
        repeat(MOST_SEARCH_STEPS) {
            val ahead = aheadOf(place, east, north)
            val x = asideOf(east, north)
            if (abs(ahead) < FOUND_WITHIN) return RoadSpot(place, x)
            place += (ahead / (1 - x * road.bendAt(place)).coerceAtLeast(LEAST_TO_CENTER)).coerceIn(-COURSE_NODE.toDouble(), COURSE_NODE.toDouble())
        }
        // Near the center of a hairpin the steps above jump to and fro
        var from = (nearest - 1.0) * COURSE_NODE
        var to = (nearest + 1.0) * COURSE_NODE
        repeat(HALVED_TIMES) {
            place = (from + to) / 2
            if (aheadOf(place, east, north) > 0) from = place else to = place
        }
        return RoadSpot(place, asideOf(east, north))
    }

    /**
     * Where a spot on the map is on a [way], [around]: about so many meters along it. The place is counted along the way and x from its middle, the course is there then. Null: it is
     * not beside the way, or closer to one of its ends than [endsAfter]. The reverse of [goTo], that moves somebody beside the middle of a way a bit near its ends.
     * Keywords: way, shortcut, convert, map, along, aside, search, reverse
     */
    fun toWay(way: Shortcut, east: Double, north: Double, around: Double, endsAfter: Double): RoadSpot? {
        var along = around
        var aside = 0.0
        repeat(WAY_SEARCH_STEPS) {
            along = along.coerceIn(0.0, way.length - WAY_FOUND_WITHIN)
            goTo(way.leaves + along * way.gain, way.middle + aside, watched = way.middle)
            val further = east - this.east - aheadNorth * aside
            val onwards = north - this.north + aheadEast * aside
            if (hypot(further, onwards) < WAY_FOUND_WITHIN) return RoadSpot(along, aside).takeIf { along in endsAfter..way.length - endsAfter }
            along += further * aheadEast + onwards * aheadNorth
            aside += further * aheadNorth - onwards * aheadEast
        }
        return null
    }

    /**
     * How far a spot on the map is ahead of a [place], in meters along the direction of the road there.
     * Keywords: ahead, distance, place, map, along
     */
    private fun aheadOf(place: Double, east: Double, north: Double): Double {
        goAlong(place, ::node)
        return (east - this.east) * aheadEast + (north - this.north) * aheadNorth
    }

    /**
     * How far a spot on the map is to the right of the place asked for last, in meters.
     * Keywords: aside, right, distance, map, across
     */
    private fun asideOf(east: Double, north: Double): Double = (east - this.east) * aheadNorth - (north - this.north) * aheadEast
}
