package org.lerchenflo.schneaggchatv3mp.games.domain.live.racer

import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.tan

/** From edge to edge where a way leaves the road and joins it again, and all through a tunnel. */
const val ENTRY_WIDTH = 7.0

/** In the wood there is room for several cars side by side, each on another way past the trees. */
const val WOOD_WIDTH = 22.0

/** So long after the way has left the road its inner edge is a tip, in meters. */
private const val TIP = 40.0

/** Between the rail and the inner edge of the way. */
private const val BEHIND_RAIL = 0.5

/** So long a wood takes to get wide, and narrow again. */
private const val WIDENS = 90.0
private const val WIDENS_AFTER = 20.0
private const val NARROWS = 130.0

/** The way through a wood bends like a detour, only less. */
private const val WAY_RADIUS = 380.0
private const val WAY_BEND_STARTS = 50.0

/**
 * A bend with which every way leaves the road or comes back, and one to the other side follows. The way in is tight: whoever wants the time it saves has to
 * brake and to hit it. The way out is easy. Both lead equally far aside.
 */
private enum class WayEnd(val radius: Double, val bend: Double, val starts: Double) {
    IN(radius = 190.0, bend = 90.0, starts = 30.0),
    OUT(radius = 540.0, bend = 145.0, starts = 40.0),
}

/** Before the rail a car is still on the road, over this many meters it gets into the bend of the way. */
private const val INTO_WAY = 3.0
private const val RAIL_AGAIN_WITHIN = 30.0

/** All ways are measured in such steps. */
private const val STEP = 2.0

/** From tree to tree along the way, free at both ends. */
private const val ROW_EVERY = 100.0
private const val FREE_BEFORE_TREES = 100.0
private const val FREE_BEFORE_ROAD = 150.0

/** So many ways lead past the trees of a row. */
private const val WAYS = 3
private const val TREE_ASIDE = 12

/** In percent of the rows, there something is in the middle of one of the ways. */
private const val BLOCKED = 45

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
 * Past the hill that the road goes around, [side]: 1 to the right, -1 to the left through the oncoming traffic. Nobody gets there without steering.
 *
 * Until [leaves] the way has not left the road yet: a car is still measured on the road, whose rail is open there. From there to [joins] somebody beyond the
 * rail is measured on the way instead, x goes on from the rail and place is shared out evenly. Then the road has the car again.
 */
class Shortcut internal constructor(private val detour: Detour, val kind: ShortcutKind, val rail: Double, private val shape: WayShape) {
    val side: Int = -detour.side
    val from: Double get() = detour.from.toDouble()
    val to: Double get() = detour.to.toDouble()
    val leaves: Double get() = from + shape.leaves
    val joins: Double get() = to - shape.joins

    /** In meters from [leaves] to [joins], that is less than on the road. */
    val length: Double get() = shape.length

    /** How much faster than on the road somebody gets ahead there. */
    val gain: Double get() = (joins - leaves) / length

    /** Between the directions of the way and of the road where they part, in radians, and where they meet again. */
    val angle: Double get() = shape.angle
    val angleAtEnd: Double get() = shape.angleAtEnd

    /** The middle of the entry, in the numbers of a car. */
    val middle: Double get() = side * (rail + BEHIND_RAIL + ENTRY_WIDTH / 2)

    /** Chosen by [RacerShortcuts]. */
    var obstacles: List<Obstacle> = emptyList()
        internal set

    /** The tip between the road and the way, where the rail begins again: whoever does not hit the way in runs into it. */
    fun isAtTip(place: Double, x: Double): Boolean = isOnWay(place, x) && place < leaves + TIP && x * side < middle * side

    fun isOnWay(place: Double, x: Double): Boolean = place >= leaves && place < joins && x * side > rail

    /** One by the radius [along] the way from [leaves], positive to the right. */
    fun wayBendAt(along: Double): Double = shape.bendAt(along) * side

    fun alongAt(place: Double): Double = (place - leaves) / gain

    /** How wide the way is [along] it. It gets wider only on the side away from the road. */
    fun widthAt(along: Double): Double = when (kind) {
        ShortcutKind.TUNNEL -> ENTRY_WIDTH
        ShortcutKind.WOOD -> ENTRY_WIDTH + (WOOD_WIDTH - ENTRY_WIDTH) * minOf(smooth((along - WIDENS_AFTER) / WIDENS), smooth((length - along) / NARROWS))
    }

    /** The outer edge of the way as long as it has not left the road, from the middle of the road. */
    fun outerEdgeAt(place: Double): Double = shape.middleAt(place - from) + ENTRY_WIDTH / 2

    fun roomAt(place: Double, x: Double): RoomAcross? = when {
        place <= from || place >= to -> null
        isOnWay(place, x) -> (rail + BEHIND_RAIL).let { across(it, it + widthAt(alongAt(place))) }
        place < leaves || place > joins -> across(-rail, maxOf(rail, outerEdgeAt(place)))
        else -> null
    }

    /**
     * Beside the lanes where the rail is open: how far the way has turned there from the direction of the road, in radians and positive to the right.
     * 0 in the lanes, there nobody notices it.
     */
    fun directionAt(place: Double, x: Double): Double {
        val beforeRail = maxOf(leaves - place, place - joins)
        if (place <= from || place >= to || beforeRail <= 0) return 0.0
        val inside = rail - x * side
        val within = INTO_WAY * smooth(beforeRail / RAIL_AGAIN_WITHIN)
        val share = if (inside <= 0) 1.0 else if (inside >= within) 0.0 else smooth(1 - inside / within)
        return side * share * shape.turnedAt(place - from)
    }

    /** Both as if it was on the right. */
    private fun across(inner: Double, outer: Double) = if (side > 0) RoomAcross(inner, outer) else RoomAcross(-outer, -inner)
}

/** One end of a way as if it was on the right, seen from the end of the detour. */
private class Parting(private val end: WayEnd) {

    /** Of the way, [along] it: how far it is ahead and to the right of where it began, and how far it has turned to the right. */
    private class WayPoint(val along: Double, val ahead: Double, val aside: Double, val turned: Double)

    /** One every [STEP] ahead, until there is room for the rail between road and way. */
    private val points: List<WayPoint> = buildList {
        add(WayPoint(0.0, 0.0, 0.0, 0.0))
        while (last().aside < ENTRY_WIDTH + BEHIND_RAIL) {
            val before = last()
            val length = STEP / cos(before.turned)
            val turned = before.turned + bend(before.along + length / 2) * length
            add(WayPoint(before.along + length, before.ahead + STEP, before.aside + tan((before.turned + turned) / 2) * STEP, turned))
        }
    }

    /** Here it has left the road, in meters along that. */
    val leaves: Double = points.last().ahead
    val angle: Double = points.last().turned

    /** What is left of the two bends after that, and how far it gets ahead. */
    val rest: Double = 2 * end.bend - points.last().along
    val restAhead: Double = aheadOn(rest, turnedAtStart = angle, ::restBendAt)

    fun asideAt(ahead: Double): Double = between(ahead) { it.aside }
    fun turnedAt(ahead: Double): Double = between(ahead) { it.turned }
    fun restBendAt(along: Double): Double = bend(points.last().along + along)

    private fun between(ahead: Double, value: (WayPoint) -> Double): Double {
        val step = (ahead / STEP).coerceIn(0.0, points.size - 1.0)
        val index = floor(step).toInt().coerceAtMost(points.size - 2)
        val before = value(points[index])
        return before + (value(points[index + 1]) - before) * (step - index)
    }

    private fun bend(along: Double): Double {
        fun one(from: Double) = smooth(minOf(along - from, from + end.bend - along) / end.starts) / end.radius
        return one(0.0) - one(end.bend)
    }
}

private val WayIn = Parting(WayEnd.IN)
private val WayOut = Parting(WayEnd.OUT)

/** How far one gets ahead on [length] meters with such bends. */
private fun aheadOn(length: Double, turnedAtStart: Double = 0.0, bendAt: (Double) -> Double): Double {
    val steps = (length / STEP).toInt()
    val step = length / steps
    var ahead = 0.0
    var turned = turnedAtStart
    repeat(steps) { index ->
        val next = turned + bendAt((index + 0.5) * step) * step
        ahead += cos((turned + next) / 2) * step
        turned = next
    }
    return ahead
}

/** A way as if it was on the right, in the numbers of its detour. */
internal class WayShape(rail: Double, kind: ShortcutKind, private val size: DetourSize) {
    private val middleAtStart = rail - ENTRY_WIDTH / 2

    /** In meters along the road, from the start of the detour and from its end. */
    val leaves: Double get() = WayIn.leaves
    val joins: Double get() = WayOut.leaves
    val angle: Double get() = WayIn.angle
    val angleAtEnd: Double get() = WayOut.angle

    /** Between its ends, for every hill that the road goes around. */
    private val distance: Double = (aheadOn(size.length.toDouble()) { size.bendAt(it) } - WayIn.leaves - WayIn.restAhead - WayOut.leaves - WayOut.restAhead) / size.hills
    private val isBent = kind == ShortcutKind.WOOD
    private val hill: Double = if (isBent) bentLength(distance) else distance
    val length: Double = WayIn.rest + size.hills * hill + WayOut.rest

    /** Where the middle of the way is, [along] the road from the start of the detour and from the middle of the road. */
    fun middleAt(along: Double): Double = middleAtStart + if (along < size.length / 2) WayIn.asideAt(along) else WayOut.asideAt(size.length - along)

    /** How far it has turned to the right there from the direction of the road. */
    fun turnedAt(along: Double): Double = if (along < size.length / 2) WayIn.turnedAt(along) else -WayOut.turnedAt(size.length - along)

    /** [along] the way from [leaves] on: the rest of the bends with that it leaves, first away from the road and then back to it for every hill, and the other end. */
    fun bendAt(along: Double): Double = when {
        along < WayIn.rest -> WayIn.restBendAt(along)
        along > length - WayOut.rest -> WayOut.restBendAt(length - along)
        isBent -> wayBend((along - WayIn.rest) % hill, hill)
        else -> 0.0
    }

    /** How long a bent way is that ends [distance] meters ahead. */
    private fun bentLength(distance: Double): Double {
        var length = distance
        repeat(4) { length *= distance / aheadOn(length) { wayBend(it, length) } }
        return length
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
        Shortcut(detour, kind, rail, WayShape(rail, kind, detour.size)).also { if (kind == ShortcutKind.WOOD) it.obstacles = obstaclesOf(number, it) }
    }

    /** The one beside this [place] of the road. */
    fun at(place: Double): Shortcut? = all.firstOrNull { place > it.from && place < it.to }

    /** The first one that starts from [place] on, up to [within] meters ahead. */
    fun next(place: Double, within: Double): Shortcut? = all.firstOrNull { it.from >= place && it.from <= place + within }

    private fun wayOf(place: Double, x: Double): Shortcut? = at(place)?.takeIf { it.isOnWay(place, x) }

    /** As [Shortcut.isAtTip]. */
    fun isAtTip(place: Double, x: Double): Boolean = at(place)?.isAtTip(place, x) == true

    /** Between which edges a car at [x] is held. */
    fun roomAt(place: Double, x: Double): RoomAcross = at(place)?.roomAt(place, x) ?: RoomAcross(-rail, rail)

    /** A car at [x] gets ahead so many times as fast as its speed says. */
    fun gainAt(place: Double, x: Double): Double = wayOf(place, x)?.gain ?: 1.0

    /** As [RacerRoad.bendAt], for a car at [x]. */
    fun bendAt(place: Double, x: Double): Double = wayOf(place, x)?.let { it.wayBendAt(it.alongAt(place)) } ?: road.bendAt(place)

    /** As [Shortcut.directionAt]. */
    fun directionAt(place: Double, x: Double): Double = at(place)?.takeIf { !it.isOnWay(place, x) }?.directionAt(place, x) ?: 0.0

    /**
     * How far what a car at [x] is measured on turns away under it, in radians, when it gets from one place [to] another: where a way has left the road and
     * where it joins it again. The car itself goes on in the same direction. Else 0.
     */
    fun turnBetween(from: Double, to: Double, x: Double): Double {
        val shortcut = at(to) ?: return 0.0
        val isLeaving = from < shortcut.leaves && to >= shortcut.leaves
        val isJoining = from < shortcut.joins && to >= shortcut.joins
        return if (x * shortcut.side <= rail || !isLeaving && !isJoining) 0.0 else -shortcut.side * if (isLeaving) shortcut.angle else shortcut.angleAtEnd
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
        const val MOST_ROWS = 32
        const val MOST_IN_ROW = 4
    }
}
