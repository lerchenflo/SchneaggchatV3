package org.lerchenflo.schneaggchatv3mp.games.domain.live.racer

import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

/** From edge to edge where a way leaves the road and joins it again, and all through a tunnel. */
const val ENTRY_WIDTH = 8.0

/** In the wood there is room for several cars side by side, each on another way past the trees. */
const val WOOD_WIDTH = 22.0

/** Between the rail and the inner edge of the way. */
private const val BEHIND_RAIL = 0.5

/** So long a wood takes to get wide, and narrow again. */
private const val WIDENS = 90.0
private const val NARROWS = 130.0

/** The way through a wood bends like a detour, only less. */
private const val WAY_RADIUS = 280.0
private const val WAY_BEND_STARTS = 50.0
private const val STRAIGHT_AT_ENDS = 40.0

/** All ways are measured in such steps. */
private const val STEP = 2.0

/** From tree to tree along the way, free at both ends. */
private const val ROW_EVERY = 55.0
private const val FREE_BEFORE_TREES = 70.0
private const val FREE_BEFORE_ROAD = 150.0

/** So many ways lead past the trees of a row. */
private const val WAYS = 3
private const val TREE_ASIDE = 12

/** In percent of the rows, there something is in the middle of one of the ways. */
private const val BLOCKED = 55

/** In percent of those past one hill. Past two it would be too long. */
private const val TUNNEL_CHANCE = 60

enum class ShortcutKind { WOOD, TUNNEL }

/** What is in the way. Around the middle, in meters: [halfWidth] across the way and [halfLength] along it. */
enum class ObstacleKind(val halfWidth: Double, val halfLength: Double) {
    TREE(halfWidth = 0.45, halfLength = 0.45),
    LOG(halfWidth = 1.5, halfLength = 0.4),

    /** Only slows down. */
    MUD(halfWidth = 1.8, halfLength = 4.0),
}

/** [x] and [place] as those of a car. [id] is another one for every obstacle of a race. */
class Obstacle(val id: Int, val kind: ObstacleKind, val place: Double, val x: Double)

/** Between which edges a car is, from the middle of the road. */
class RoomAcross(val left: Double, val right: Double)

/**
 * Straight on where the road goes around a hill, [side]: 1 to the right, -1 to the left through the oncoming traffic.
 *
 * Until [leaves] the way has not left the road yet: a car is still measured on the road, whose rail is open there. From there to [joins] somebody beyond the
 * rail is measured on the way instead, x goes on from the rail and place is shared out evenly. Then the road has the car again.
 */
class Shortcut internal constructor(private val detour: Detour, val kind: ShortcutKind, val rail: Double, private val shape: WayShape) {
    val side: Int = -detour.side
    val from: Double get() = detour.from.toDouble()
    val to: Double get() = detour.to.toDouble()
    val leaves: Double get() = from + shape.leaves
    val joins: Double get() = to - shape.leaves

    /** In meters from [leaves] to [joins], that is less than on the road. */
    val length: Double get() = shape.length

    /** How much faster than on the road somebody gets ahead there. */
    val gain: Double get() = (joins - leaves) / length

    /** Between the directions of the way and of the road where they part, in radians. */
    val angle: Double get() = shape.angle

    /** The middle of the entry, in the numbers of a car. */
    val middle: Double get() = side * (rail + BEHIND_RAIL + ENTRY_WIDTH / 2)

    /** Chosen by [RacerShortcuts]. */
    var obstacles: List<Obstacle> = emptyList()
        internal set

    fun isOnWay(place: Double, x: Double): Boolean = place >= leaves && place < joins && x * side > rail

    /** One by the radius [along] the way from [leaves], positive to the right. */
    fun wayBendAt(along: Double): Double = shape.bendAt(along) * side

    fun alongAt(place: Double): Double = (place - leaves) / gain

    /** How wide the way is [along] it. It gets wider only on the side away from the road. */
    fun widthAt(along: Double): Double = when (kind) {
        ShortcutKind.TUNNEL -> ENTRY_WIDTH
        ShortcutKind.WOOD -> ENTRY_WIDTH + (WOOD_WIDTH - ENTRY_WIDTH) * minOf(smooth((along - STRAIGHT_AT_ENDS / 2) / WIDENS), smooth((length - along) / NARROWS))
    }

    /** The outer edge of the way as long as it has not left the road, from the middle of the road. */
    fun outerEdgeAt(place: Double): Double = shape.middleAt(minOf(place - from, to - place), rail) + ENTRY_WIDTH / 2

    fun roomAt(place: Double, x: Double): RoomAcross? = when {
        place <= from || place >= to -> null
        isOnWay(place, x) -> (rail + BEHIND_RAIL).let { across(it, it + widthAt(alongAt(place))) }
        place < leaves || place > joins -> across(-rail, maxOf(rail, outerEdgeAt(place)))
        else -> null
    }

    /** Both as if it was on the right. */
    private fun across(inner: Double, outer: Double) = if (side > 0) RoomAcross(inner, outer) else RoomAcross(-outer, -inner)
}

/** A way as if it was on the right, in the numbers of its detour. */
internal class WayShape(lanes: Int, kind: ShortcutKind, private val size: DetourSize) {
    private val rail = railX(lanes)

    /** The road from the start of the detour on: how far it is ahead and to the left of a straight line, and how far it has turned left. */
    private class RoadPoint(val ahead: Double, val aside: Double, val turned: Double) {
        /** From the middle of the road to that of the straight way, as a car counts it that goes straight on. */
        fun toWay(rail: Double): Double = rail - ENTRY_WIDTH / 2 + aside
    }

    private val road: List<RoadPoint> = buildList {
        var point = RoadPoint(0.0, 0.0, 0.0)
        while (point.toWay(rail) - ENTRY_WIDTH / 2 < rail + BEHIND_RAIL) {
            add(point)
            val turned = point.turned + this@WayShape.size.bendAt(size * STEP - STEP / 2) * STEP
            val between = (point.turned + turned) / 2
            point = RoadPoint(point.ahead + cos(between) * STEP, point.aside + sin(between) * STEP, turned)
        }
        add(point)
    }

    /** From the start of the detour, in meters along the road. */
    val leaves: Double = (road.size - 1) * STEP
    val angle: Double = road.last().turned

    /** How far the two ends of the way are apart. */
    private val distance: Double = straightDistance()
    private val bent: Double = if (kind == ShortcutKind.WOOD) size.hills * bentLength((distance - 2 * STRAIGHT_AT_ENDS) / size.hills) else 0.0
    val length: Double = if (kind == ShortcutKind.WOOD) bent + 2 * STRAIGHT_AT_ENDS else distance

    /** Where the way crosses the road, [along] the road from the start of the detour. */
    fun middleAt(along: Double, rail: Double): Double {
        val step = (along / STEP).coerceIn(0.0, road.size - 1.0)
        val index = floor(step).toInt().coerceAtMost(road.size - 2)
        val before = road[index].toWay(rail)
        return before + (road[index + 1].toWay(rail) - before) * (step - index)
    }

    /** First away from the road, then back to it, for every hill that the road goes around. */
    fun bendAt(along: Double): Double {
        val inside = along - STRAIGHT_AT_ENDS
        return if (inside <= 0 || inside >= bent) 0.0 else wayBend(inside % (bent / size.hills), bent / size.hills)
    }

    private fun straightDistance(): Double {
        val last = road.last()
        // On the way itself, not where the road is at that moment
        val start = last.ahead + sin(last.turned) * last.toWay(rail)
        var ahead = 0.0
        var turned = 0.0
        repeat((size.length / STEP).toInt()) { index ->
            val next = turned + size.bendAt((index + 0.5) * STEP) * STEP
            ahead += cos((turned + next) / 2) * STEP
            turned = next
        }
        return ahead - 2 * start
    }

    /** How long a bent way is that ends [distance] meters ahead. */
    private fun bentLength(distance: Double): Double {
        var length = distance
        repeat(4) { length *= distance / aheadOn(length) }
        return length
    }

    private fun aheadOn(length: Double): Double {
        val steps = (length / STEP).toInt()
        val step = length / steps
        var ahead = 0.0
        var turned = 0.0
        repeat(steps) { index ->
            val next = turned + wayBend((index + 0.5) * step, length) * step
            ahead += cos((turned + next) / 2) * step
            turned = next
        }
        return ahead
    }

    /** As a detour, on [length] meters: to one side, twice as long to the other one, and back. */
    private fun wayBend(along: Double, length: Double): Double {
        val first = (length + WAY_BEND_STARTS) / 4
        fun bend(from: Double, to: Double) = smooth(minOf(along - from, to - along) / WAY_BEND_STARTS) / WAY_RADIUS
        return bend(0.0, first) - bend(first, length - first) + bend(length - first, length)
    }
}

/** All shortcuts of a race with their obstacles, chosen from the seed of its [road] as the bends are. */
class RacerShortcuts(private val road: RacerRoad, lanes: Int) {
    private val rail = railX(lanes)

    val all: List<Shortcut> = road.detours.mapIndexed { number, detour ->
        val kind = if (detour.size == DetourSize.ONE_HILL && draw(number, Choice.KIND, 100) < TUNNEL_CHANCE) ShortcutKind.TUNNEL else ShortcutKind.WOOD
        Shortcut(detour, kind, rail, WayShape(lanes, kind, detour.size)).also { if (kind == ShortcutKind.WOOD) it.obstacles = obstaclesOf(number, it) }
    }

    /** The one beside this [place] of the road. */
    fun at(place: Double): Shortcut? = all.firstOrNull { place > it.from && place < it.to }

    /** The first one that starts from [place] on, up to [within] meters ahead. */
    fun next(place: Double, within: Double): Shortcut? = all.firstOrNull { it.from >= place && it.from <= place + within }

    private fun wayOf(place: Double, x: Double): Shortcut? = at(place)?.takeIf { it.isOnWay(place, x) }

    /** Between which edges a car at [x] is held. */
    fun roomAt(place: Double, x: Double): RoomAcross = at(place)?.roomAt(place, x) ?: RoomAcross(-rail, rail)

    /** A car at [x] gets ahead so many times as fast as its speed says. */
    fun gainAt(place: Double, x: Double): Double = wayOf(place, x)?.gain ?: 1.0

    /** As [RacerRoad.bendAt], for a car at [x]. */
    fun bendAt(place: Double, x: Double): Double = wayOf(place, x)?.let { it.wayBendAt(it.alongAt(place)) } ?: road.bendAt(place)

    /** Beside the road where its rail is open: whoever leaves there or comes back crosses the direction of the road. */
    fun isFree(place: Double, x: Double): Boolean = at(place)?.let { x * it.side > rail - FREE_INSIDE && !it.isOnWay(place, x) } == true

    /**
     * How far what a car at [x] is measured on turns away under it, in radians, when it gets from one place [to] another: where a way has left the road and
     * where it joins it again. Times the speed it is what the car gets sideways, because it goes straight on. Else 0.
     */
    fun turnBetween(from: Double, to: Double, x: Double): Double {
        val shortcut = at(to) ?: return 0.0
        val isLeaving = from < shortcut.leaves && to >= shortcut.leaves
        val isJoining = from < shortcut.joins && to >= shortcut.joins
        return if ((isLeaving || isJoining) && x * shortcut.side > rail) -shortcut.side * sin(shortcut.angle) else 0.0
    }

    /** Between the trees of a row there are always [WAYS] ways, something is in at most one of them. So whoever looks ahead gets through. */
    private fun obstaclesOf(number: Int, shortcut: Shortcut): List<Obstacle> {
        val rows = ((shortcut.length - FREE_BEFORE_TREES - FREE_BEFORE_ROAD) / ROW_EVERY).toInt() + 1
        val wayWidth = WOOD_WIDTH / WAYS
        return (0 until rows).flatMap { row ->
            val index = number * MOST_ROWS + row
            fun obstacle(place: Int, kind: ObstacleKind, across: Double, further: Double): Obstacle? {
                val along = FREE_BEFORE_TREES + row * ROW_EVERY + further
                if (across + kind.halfWidth > shortcut.widthAt(along)) return null
                return Obstacle(id = index * MOST_IN_ROW + place, kind, shortcut.leaves + along * shortcut.gain, x = shortcut.side * (rail + BEHIND_RAIL + across))
            }
            val trees = (1 until WAYS).map { tree ->
                val aside = (draw(index * WAYS + tree, Choice.ASIDE, 2 * TREE_ASIDE + 1) - TREE_ASIDE) / 10.0
                obstacle(tree, ObstacleKind.TREE, across = tree * wayWidth + aside, further = draw(index * WAYS + tree, Choice.FURTHER, 9) - 4.0)
            }
            val blocked = if (draw(index, Choice.IS_BLOCKED, 100) >= BLOCKED) null else {
                val way = draw(index, Choice.BLOCKED_WAY, WAYS)
                obstacle(0, ObstacleKind.entries[draw(index, Choice.OBSTACLE, ObstacleKind.entries.size)], across = (way + 0.5) * wayWidth, further = ROW_EVERY / 2)
            }
            trees.filterNotNull() + listOfNotNull(blocked)
        }
    }

    private enum class Choice { KIND, ASIDE, FURTHER, IS_BLOCKED, BLOCKED_WAY, OBSTACLE }

    /** Not the numbers that the bends come from. */
    private fun draw(number: Int, choice: Choice, below: Int): Int = chosenFrom(road.seed.inv(), number.toLong() * Choice.entries.size + choice.ordinal + 1, below)

    private companion object {
        /** In meters. */
        const val FREE_INSIDE = 1.0
        const val MOST_ROWS = 32
        const val MOST_IN_ROW = 4
    }
}
