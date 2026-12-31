package org.lerchenflo.schneaggchatv3mp.games.domain.live.racer

import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/** From edge to edge where a way leaves the road and joins it again, and all through a tunnel. */
const val ENTRY_WIDTH = 7.0

/** In the wood there is room for several cars side by side, each on another way past the trees. */
const val WOOD_WIDTH = 22.0

/** Between the rail and the inner edge of the way. */
private const val BEHIND_RAIL = 0.5

/** With the land open the numbers of a way begin so far behind the rail, or x would mean the way and the land beside it. */
private const val WAY_NUMBERS_APART = 1000.0

/** So far beyond its outer edge somebody is still in the mouth of a way. */
private const val MOUTH_SPARE = 1.0

/** Along the way through a hill, where it goes straight on: after it has left the road, and before it comes back. A dark tunnel is this far from both ends of its way. */
private const val TUNNEL_BEGINS = 125.0
private const val TUNNEL_ENDS_BEFORE = 190.0
private const val DARK_TUNNEL_WITHIN = 5.0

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
    OUT(radius = 540.0, bend = 145.0, starts = 40.0);

    /** One by the radius [along] it, positive away from the road. */
    fun bendAt(along: Double): Double {
        fun one(from: Double) = smooth(minOf(along - from, from + bend - along) / starts) / radius
        return one(0.0) - one(bend)
    }
}

/** A way on a pass leaves the road in a wide bend and gets tighter then, both in meters, until it is halfway between the directions of both legs. */
private const val PASS_WAY_LEAVES = 28.0
private const val PASS_WAY_TIGHTEST = 14.0
private const val PASS_WAY_TIGHT_FROM = 21.0
private const val PASS_WAY_STARTS = 8.0
private const val PASS_WAY_CHANGES = 6.0
private const val PASS_WAY_NARROWS = 8.0

/** Of a way that is a bridge, both ends are on the ground for so long. */
private const val BRIDGE_BEGINS = 7.0

/** So long the bends at one end are, to turn that far. */
private const val PASS_WAY_BENDS = PASS_WAY_TIGHT_FROM + PASS_WAY_CHANGES + PASS_WAY_TIGHTEST * (HALF_HAIRPIN - (PASS_WAY_TIGHT_FROM - PASS_WAY_STARTS / 2 + PASS_WAY_CHANGES / 2) / PASS_WAY_LEAVES)

/**
 * One by the radius where a way leaves a leg of the pass, [along] it.
 * Keywords: bend, radius, pass, way, leave
 */
private fun passWayBend(along: Double): Double {
    val tighter = smooth((along - PASS_WAY_TIGHT_FROM) / PASS_WAY_CHANGES)
    val radiusShare = (1 - tighter) / PASS_WAY_LEAVES + tighter / PASS_WAY_TIGHTEST
    return radiusShare * smooth(along / PASS_WAY_STARTS) * smooth((PASS_WAY_BENDS - along) / PASS_WAY_CHANGES)
}


/** So close to the middle of the circle nobody gets, not even in a hairpin. */
private const val MOST_INSIDE = 0.15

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

/**
 * What a shortcut is. WOOD and TUNNEL lead past the hills of a [Detour], the others from one leg of a mountain pass to the next one, see [PassWay].
 * There [narrowest] is their width in meters between both ends, [grip] what the wheel still does, [beforeHairpin] how far from the hairpin they
 * leave the road, and [hasJumps] whether some of them have a [WayJump].
 */
enum class ShortcutKind(internal val narrowest: Double = ENTRY_WIDTH, internal val grip: Double = 1.0, internal val beforeHairpin: Int = 0, internal val hasJumps: Boolean = false) {
    WOOD,
    TUNNEL,
    GRAVEL(narrowest = 6.0, grip = 0.85, beforeHairpin = 80),
    FOREST(narrowest = 13.0, grip = 0.95, beforeHairpin = 130, hasJumps = true),
    BRIDGE(narrowest = 4.4, beforeHairpin = 130, hasJumps = true),
    DARK_TUNNEL(narrowest = 5.0, beforeHairpin = 130);

    /** Past both edges there is nothing. */
    val canFall: Boolean get() = this == BRIDGE
    val isOnPass: Boolean get() = this in PASS_KINDS
}

internal val PASS_KINDS = listOf(ShortcutKind.GRAVEL, ShortcutKind.FOREST, ShortcutKind.BRIDGE, ShortcutKind.DARK_TUNNEL)

/** The ramp before a gap: how long and how high it is, and how much more than the way it rises at its end. */
private const val RAMP_LENGTH = 4.5
const val RAMP_HEIGHT = 0.8
private const val RAMP_RISES = 0.3

/** Of the gap itself, in meters. */
private const val GAP = 7.0

/** So far below the way a car that was too slow has fallen. */
private const val FALLEN_BELOW = 1.5
private const val HITS_FAR_EDGE = 0.4

/** So long everybody sees a car fall, then it stands on the road again where the shortcut began. */
const val FALL_MS = 1_200L

/** The slowest that gets over a gap, in meters per second: about 33 km/h. */
val JUMP_SPEED: Double = GAP * sqrt(GRAVITY / (2 * (RAMP_HEIGHT + RAMP_RISES * GAP)))

/**
 * A gap in a [Shortcut] with a ramp before it, [from] and [to] in meters along the way. Nobody steers, brakes or gets faster over it, so only the speed
 * decides: whoever has [JUMP_SPEED] lands right behind it, whoever is slower falls short.
 */
class WayJump(middle: Double) {
    val from: Double = middle - GAP / 2
    val to: Double = middle + GAP / 2
    val rampFrom: Double get() = from - RAMP_LENGTH

    fun isOver(along: Double): Boolean = along > from && along < to

    /**
     * How high above the way a car is [along] it: on the ramp, or flying with this [speed]. Below 0 it falls.
     * Keywords: jump, height, fly, ramp, gap, air
     */
    fun heightAt(along: Double, speed: Double): Double {
        if (along <= rampFrom || along >= to) return 0.0
        if (along <= from) return ((along - rampFrom) / RAMP_LENGTH).let { RAMP_HEIGHT * it * it }
        val flown = along - from
        val pace = speed.coerceIn(STANDS, JUMP_SPEED)
        return RAMP_HEIGHT + RAMP_RISES * flown - GRAVITY * flown * flown / (2 * pace * pace)
    }

    /**
     * Whether a car with this [speed] is over the gap and won't get out of it any more. Also one that rolls back into it.
     * Keywords: jump, fall, gap, short, slow
     */
    fun isFallen(along: Double, speed: Double): Boolean =
        isOver(along) && speed < JUMP_SPEED && (to - along < HITS_FAR_EDGE || heightAt(along, speed) < -FALLEN_BELOW)
}

/**
 * How a way on a pass climbs: [rise] meters on its [length], at both ends as steep as the road there, [slopeAtEnds].
 */
internal class WayClimb(private val length: Double, private val rise: Double, private val slopeAtEnds: Double) {
    private val stretch = SoftStretch(length, STEEP_WITHIN)
    private val steeper = (rise - slopeAtEnds * length) / stretch.sum

    fun slopeAt(along: Double): Double = slopeAtEnds + steeper * stretch.at(along)
    fun heightAt(along: Double): Double = slopeAtEnds * along + steeper * stretch.sumTo(along)

    private companion object {
        const val STEEP_WITHIN = 8.0
    }
}

/** What is in the way. Around the middle, in meters: [halfWidth] across the way and [halfLength] along it. */
enum class ObstacleKind(val halfWidth: Double, val halfLength: Double) {
    TREE(halfWidth = 0.45, halfLength = 0.45),
    LOG(halfWidth = 1.5, halfLength = 0.4),

    /** Only slows down. */
    MUD(halfWidth = 1.8, halfLength = 4.0),

    /** Only on the open land. */
    HOUSE(halfWidth = 4.0, halfLength = 4.0),

    /** Stands beside a house, as solid as a tree. */
    TRACTOR(halfWidth = 0.9, halfLength = 1.6),

    /** A round bale. Like the cart full of hay it bursts and only costs speed. */
    HAY(halfWidth = 0.75, halfLength = 0.75),
    HAY_CART(halfWidth = 0.9, halfLength = 1.4);

    val isHay: Boolean get() = this == HAY || this == HAY_CART
}

/** What can lie on a way. */
val ON_WAYS = listOf(ObstacleKind.TREE, ObstacleKind.LOG, ObstacleKind.MUD)

/** [x] and [place] as those of a car. [id] is another one for every obstacle of a race. */
class Obstacle(val id: Int, val kind: ObstacleKind, val place: Double, val x: Double)

/** Between which edges a car is, from the middle of the road. */
class RoomAcross(val left: Double, val right: Double)

/**
 * Past the hill that the road goes around, or past the hairpin of a pass, [side]: 1 to the right, -1 to the left through the oncoming traffic. Nobody gets there without steering.
 *
 * Until [leaves] the way has not left the road yet: a car is still measured on the road, whose rail is open there. From there to [joins] somebody beyond the
 * rail is measured on the way instead, x goes on from the rail and place is shared out evenly. Then the road has the car again.
 */
class Shortcut internal constructor(val from: Double, val to: Double, val side: Int, val kind: ShortcutKind, val rail: Double, private val shape: WayShape, private val climb: WayClimb? = null, private val isOpen: Boolean = false) {
    /** From here on x counts on the way. With the rails that is the rail. */
    private val wayFrom: Double = if (isOpen) rail + WAY_NUMBERS_APART else rail

    val leaves: Double get() = from + shape.leaves
    val joins: Double get() = to - shape.joins

    /** In meters from [leaves] to [joins], that is less than on the road. */
    val length: Double get() = shape.length

    /** How much faster than on the road somebody gets ahead there. */
    val gain: Double get() = (joins - leaves) / length

    /** Between the directions of the way and of the road where they part, in radians, and where they meet again. */
    val angle: Double get() = shape.angle
    val angleAtEnd: Double get() = shape.angleAtEnd

    /** The middle of the entry, in the numbers of a car on the way. */
    val middle: Double get() = side * (wayFrom + BEHIND_RAIL + ENTRY_WIDTH / 2)

    /** The same in the numbers of the road, where the entry really is. */
    val roadMiddle: Double get() = side * (rail + BEHIND_RAIL + ENTRY_WIDTH / 2)

    /**
     * The x of something [across] meters behind the rail beside the way, in the numbers of a car.
     * Keywords: across, way, x, number, obstacle
     */
    internal fun xOnWay(across: Double): Double = side * (wayFrom + BEHIND_RAIL + across)

    /**
     * Whether x is where the way leaves the road or joins it, in the numbers of the road.
     * Keywords: mouth, entry, way, road, beside
     */
    private fun isAtEntry(place: Double, x: Double): Boolean =
        x * side > rail && (!isOpen || x * side <= outerEdgeAt(place) + MOUTH_SPARE)

    /**
     * The x of a car that gets from the place [before] to [after]: the numbers change where the way has left the road and where it joins it again.
     * Keywords: x, numbers, change, leave, join, convert
     */
    internal fun xAfter(before: Double, after: Double, x: Double): Double {
        if (!isOpen) return x
        val wasOn = before >= leaves && before < joins
        val isOn = after >= leaves && after < joins
        return when {
            !wasOn && isOn && isAtEntry(if (before < leaves) leaves else joins, x) -> x + side * WAY_NUMBERS_APART
            wasOn && !isOn && x * side > wayFrom -> x - side * WAY_NUMBERS_APART
            else -> x
        }
    }

    /**
     * Whether a car at [x] that passes where the way has left the road goes along the way.
     * Keywords: takes, way, turn, entry, car
     */
    internal fun takes(place: Double, x: Double): Boolean = x * side > wayFrom || isAtEntry(place, x)

    /** Chosen by [RacerShortcuts]. */
    var obstacles: List<Obstacle> = emptyList()
        internal set

    /** Only on a pass. */
    var jump: WayJump? = null
        internal set

    /** How steep the way is, null: as steep as the road beside it. */
    fun slopeAt(along: Double): Double? = climb?.slopeAt(along)

    /** In meters above where the way leaves the road. */
    fun heightAt(along: Double): Double = climb?.heightAt(along) ?: 0.0

    /** Where the way is a bridge, in meters along it. There is ground at both ends. */
    val bridge: ClosedFloatingPointRange<Double>? = if (kind.canFall) BRIDGE_BEGINS..length - BRIDGE_BEGINS else null

    /** Between the ends of its tunnel, in meters along the way. */
    val tunnel: ClosedFloatingPointRange<Double>? = when (kind) {
        ShortcutKind.TUNNEL -> TUNNEL_BEGINS..length - TUNNEL_ENDS_BEFORE
        ShortcutKind.DARK_TUNNEL -> DARK_TUNNEL_WITHIN..length - DARK_TUNNEL_WITHIN
        else -> null
    }

    fun isOnWay(place: Double, x: Double): Boolean = place >= leaves && place < joins && x * side > wayFrom

    /** One by the radius [along] the way from [leaves], positive to the right. */
    fun wayBendAt(along: Double): Double = shape.bendAt(along) * side

    fun alongAt(place: Double): Double = (place - leaves) / gain

    /** How wide the way is [along] it. It gets wider only on the side away from the road. */
    fun widthAt(along: Double): Double = when (kind) {
        ShortcutKind.TUNNEL -> ENTRY_WIDTH
        ShortcutKind.WOOD -> ENTRY_WIDTH + (WOOD_WIDTH - ENTRY_WIDTH) * minOf(smooth((along - WIDENS_AFTER) / WIDENS), smooth((length - along) / NARROWS))
        else -> ENTRY_WIDTH + (kind.narrowest - ENTRY_WIDTH) * smooth(minOf(along, length - along) / PASS_WAY_NARROWS)
    }

    /**
     * The edge of the way next to the road, in meters from where it is at both ends. A way that gets narrow does so from both sides.
     * Keywords: edge, inner, narrow, way, width
     */
    fun innerEdgeAt(along: Double): Double = if (kind.isOnPass) ((ENTRY_WIDTH - widthAt(along)) / 2).coerceAtLeast(0.0) else 0.0

    /** The outer edge of the way as long as it has not left the road, from the middle of the road. */
    fun outerEdgeAt(place: Double): Double = shape.middleAt(place - from) + ENTRY_WIDTH / 2

    fun roomAt(place: Double, x: Double): RoomAcross? = when {
        place <= from || place >= to -> null
        isOnWay(place, x) -> alongAt(place).let { along -> (wayFrom + BEHIND_RAIL + innerEdgeAt(along)).let { across(it, it + widthAt(along)) } }
        place < leaves || place > joins -> across(-rail, maxOf(rail, outerEdgeAt(place)))
        else -> null
    }

    /** Both as if it was on the right. */
    private fun across(inner: Double, outer: Double) = if (side > 0) RoomAcross(inner, outer) else RoomAcross(-outer, -inner)
}

/** One end of a way as if it was on the right, seen from where it leaves the road: [length] meters with these bends, one by the radius [along] it. */
private class Parting(length: Double, private val bend: (along: Double) -> Double) {
    constructor(end: WayEnd) : this(2 * end.bend, end::bendAt)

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
    val rest: Double = length - points.last().along
    val restAhead: Double = aheadOn(rest, turnedAtStart = angle, ::restBendAt)

    fun asideAt(ahead: Double): Double = between(ahead) { it.aside }
    fun restBendAt(along: Double): Double = bend(points.last().along + along)

    private fun between(ahead: Double, value: (WayPoint) -> Double): Double {
        val step = (ahead / STEP).coerceIn(0.0, points.size - 1.0)
        val index = floor(step).toInt().coerceAtMost(points.size - 2)
        val before = value(points[index])
        return before + (value(points[index + 1]) - before) * (step - index)
    }
}

private val WayIn = Parting(WayEnd.IN)
private val WayOut = Parting(WayEnd.OUT)
private val PassWayEnd = Parting(PASS_WAY_BENDS, ::passWayBend)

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

/** How a way leads, as if it was on the right. A [Shortcut] measures with it. */
internal interface WayShape {
    /** In meters along the road, from its start and from its end. */
    val leaves: Double
    val joins: Double
    val angle: Double
    val angleAtEnd: Double
    val length: Double

    /** Where the middle of the way is, [along] the road from the start and from the middle of the road. */
    fun middleAt(along: Double): Double

    /** One by the radius [along] the way, from where it has left the road. */
    fun bendAt(along: Double): Double
}

/**
 * From one leg of a pass to the next one, past its [way]'s hairpin on the inner side: the same at both ends, with a straight piece in between. [road] is only
 * asked for its bends.
 */
internal class PassWayShape(rail: Double, way: PassWay, road: RacerRoad) : WayShape {
    private val middleAtStart = rail - ENTRY_WIDTH / 2
    private val lengthOfRoad = way.to - way.from
    override val leaves: Double get() = PassWayEnd.leaves
    override val joins: Double get() = PassWayEnd.leaves
    override val angle: Double get() = PassWayEnd.angle
    override val angleAtEnd: Double get() = PassWayEnd.angle

    /** Seen from halfway between the directions of both legs: the road gets this far until the middle of its hairpin, and the way without its straight piece. */
    private val roadGets = aheadOn(lengthOfRoad / 2, -HALF_HAIRPIN) { road.bendAt(way.from + it) * way.hairpin.side }
    private val bendsGet = aheadOn(PASS_WAY_BENDS, -HALF_HAIRPIN, ::passWayBend) + middleAtStart * sin(HALF_HAIRPIN)
    override val length: Double = 2 * (PassWayEnd.rest + (roadGets - bendsGet).coerceAtLeast(0.0))

    override fun middleAt(along: Double): Double = middleAtStart + PassWayEnd.asideAt(minOf(along, lengthOfRoad - along))

    override fun bendAt(along: Double): Double = minOf(along, length - along).let { if (it < PassWayEnd.rest) PassWayEnd.restBendAt(it) else 0.0 }
}

/** Past the hills of a detour. */
internal class DetourWayShape(rail: Double, kind: ShortcutKind, private val size: DetourSize) : WayShape {
    private val middleAtStart = rail - ENTRY_WIDTH / 2
    override val leaves: Double get() = WayIn.leaves
    override val joins: Double get() = WayOut.leaves
    override val angle: Double get() = WayIn.angle
    override val angleAtEnd: Double get() = WayOut.angle

    /** Between its ends, for every hill that the road goes around. */
    private val distance: Double = (aheadOn(size.length.toDouble()) { size.bendAt(it) } - WayIn.leaves - WayIn.restAhead - WayOut.leaves - WayOut.restAhead) / size.hills
    private val isBent = kind == ShortcutKind.WOOD
    private val hill: Double = if (isBent) bentLength(distance) else distance
    override val length: Double = WayIn.rest + size.hills * hill + WayOut.rest

    override fun middleAt(along: Double): Double = middleAtStart + if (along < size.length / 2) WayIn.asideAt(along) else WayOut.asideAt(size.length - along)

    /** The rest of the bends with that it leaves, first away from the road and then back to it for every hill, and the other end. */
    override fun bendAt(along: Double): Double = when {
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
class RacerShortcuts(private val road: RacerRoad, lanes: Int, private val isOpen: Boolean = false, private val hasLot: Boolean = false) {
    private val rail = railX(lanes)
    private val fence = rail + FENCE_AT

    val all: List<Shortcut> = road.detours.mapIndexed(::pastDetour) + road.passWays.mapIndexed(::onPass)

    private fun pastDetour(number: Int, detour: Detour): Shortcut {
        val kind = if (detour.size == DetourSize.ONE_HILL && draw(number, Choice.VARIANT, 100) < TUNNEL_CHANCE) ShortcutKind.TUNNEL else ShortcutKind.WOOD
        val shape = DetourWayShape(rail, kind, detour.size)
        return Shortcut(detour.from.toDouble(), detour.to.toDouble(), side = -detour.side, kind, rail, shape, isOpen = isOpen).also { if (kind == ShortcutKind.WOOD) it.obstacles = obstaclesOf(number, it) }
    }

    private fun onPass(number: Int, way: PassWay): Shortcut {
        val shape = PassWayShape(rail, way, road)
        val leaves = way.from + shape.leaves
        val climb = WayClimb(shape.length, rise = road.heightAt(way.to - shape.joins) - road.heightAt(leaves), slopeAtEnds = road.slopeAt(leaves) * cos(shape.angle))
        return Shortcut(way.from, way.to, way.hairpin.side, way.kind, rail, shape, climb, isOpen).also {
            if (way.kind.hasJumps && draw(number, Choice.VARIANT, 100) < JUMP_CHANCE) it.jump = WayJump(it.length / 2)
            it.obstacles = obstaclesOnPass(number, it)
        }
    }

    /**
     * What is in the way on a pass: trees in a forest that has no jump, and something that has fallen onto the old gravel road.
     * Keywords: obstacles, trees, log, pass, forest, gravel
     */
    private fun obstaclesOnPass(number: Int, shortcut: Shortcut): List<Obstacle> {
        val isMirrored = draw(number, Choice.BLOCKED_WAY, 2) == 0
        fun obstacle(index: Int, kind: ObstacleKind, further: Double, share: Double): Obstacle {
            val along = shortcut.length / 2 + further
            val across = shortcut.innerEdgeAt(along) + shortcut.widthAt(along) * if (isMirrored) 1 - share else share
            return Obstacle(number * MOST_ROWS * MOST_IN_ROW + index, kind, shortcut.leaves + along * shortcut.gain, shortcut.xOnWay(across))
        }
        return when {
            shortcut.kind == ShortcutKind.GRAVEL -> listOf(obstacle(0, ObstacleKind.LOG, further = 0.0, share = 0.24))
            shortcut.kind != ShortcutKind.FOREST || shortcut.jump != null -> emptyList()
            else -> FOREST_TREES.mapIndexed { index, (further, share) -> obstacle(index, ObstacleKind.TREE, further, share) }
        }
    }

    /**
     * Whether a way and not the road or the land has a car at [x].
     * Keywords: way, holds, car, position
     */
    fun holds(place: Double, x: Double): Boolean = wayOf(place, x) != null

    /**
     * As [Shortcut.xAfter], for the way beside these places.
     * Keywords: x, numbers, change, shortcut, convert
     */
    fun xAfter(before: Double, after: Double, x: Double): Double = (at(after) ?: at(before))?.xAfter(before, after, x) ?: x

    /** The one beside this [place] of the road. */
    fun at(place: Double): Shortcut? = all.firstOrNull { place > it.from && place < it.to }

    /** The first one that starts from [place] on, up to [within] meters ahead. */
    fun next(place: Double, within: Double): Shortcut? = all.firstOrNull { it.from >= place && it.from <= place + within }

    private fun wayOf(place: Double, x: Double): Shortcut? = at(place)?.takeIf { it.isOnWay(place, x) }

    /**
     * As [railPressure], for a car at a rail: only at the outer one of the bend it is in, else 0.
     * Keywords: rail, wall, press, bend, outside, force, state
     */
    fun railPressureOn(state: CarState, values: CarValues): Double {
        // The bends of the road are far from the fence
        if (isLand(state.place, state.x)) return 0.0
        val bend = bendAt(state.place, state.x)
        val room = roomAt(state.place, state.x)
        val isAtRight = state.x > (room.left + room.right) / 2
        return if (isAtRight == (bend < 0)) railPressure(bend, state.speed, values) else 0.0
    }

    /**
     * As [RacerRoad.slopeAt], for a car at [x]: a way on a pass is steeper than the road.
     * Keywords: slope, steep, climb, way, hill
     */
    fun slopeAt(place: Double, x: Double): Double = wayOf(place, x)?.let { it.slopeAt(it.alongAt(place)) } ?: road.slopeAt(place)

    /**
     * What is left of the steering under a car at [x], 1 on the road.
     * Keywords: grip, gravel, steer, tires, way
     */
    fun gripAt(place: Double, x: Double): Double = wayOf(place, x)?.kind?.grip ?: 1.0

    /**
     * Whether the car is over the gap of a [WayJump], where nothing that its driver does counts.
     * Keywords: jump, air, fly, gap, over
     */
    fun isInAir(place: Double, x: Double): Boolean = wayOf(place, x)?.let { it.jump?.isOver(it.alongAt(place)) } == true

    /**
     * How high above the way a car is, in meters: on the ramp before a gap or over it. 0 everywhere else.
     * Keywords: jump, height, ramp, air, lift
     */
    fun liftOf(state: CarState): Double = wayOf(state.place, state.x)?.let { it.jump?.heightAt(it.alongAt(state.place), state.speed) } ?: 0.0

    /**
     * Whether nothing holds a car beside the way: a bridge has no rails.
     * Keywords: bridge, rail, open, edge, free
     */
    fun isWithoutRails(place: Double, x: Double): Boolean = wayOf(place, x)?.let { it.bridge?.contains(it.alongAt(place)) } == true

    /**
     * Whether a car has fallen off a way: its middle is past the edge of a bridge, or it was too slow for a jump.
     * Keywords: fall, bridge, edge, jump, off
     */
    fun isFallen(state: CarState): Boolean {
        val way = at(state.place)?.takeIf { it.kind.isOnPass && it.isOnWay(state.place, state.x) } ?: return false
        val along = way.alongAt(state.place)
        if (way.jump?.isFallen(along, state.speed) == true) return true
        val room = way.roomAt(state.place, state.x) ?: return false
        return way.bridge?.contains(along) == true && (state.x < room.left || state.x > room.right)
    }

    /**
     * Between which edges a car at [x] is held. With the land open and no way that has the car it is the fence.
     * Keywords: room, rail, fence, edge, held
     */
    fun roomAt(place: Double, x: Double): RoomAcross =
        if (hasLot && !isOpen && place < 0) RoomAcross(-LOT_HALF, LOT_HALF) else if (isLand(place, x)) RoomAcross(-fence, fence) else at(place)?.roomAt(place, x) ?: RoomAcross(-rail, rail)

    private fun isLand(place: Double, x: Double): Boolean = isOpen && !holds(place, x)

    /**
     * So many meters of the road pass for every meter on the way at [x], 1 on the road itself. Between two cars or to a tree there are fewer meters than their places say.
     * Keywords: gain, way, shortcut, meters, distance, place, scale
     */
    fun wayGainAt(place: Double, x: Double): Double = wayOf(place, x)?.gain ?: 1.0

    /**
     * A car at [x] gets ahead so many times as fast as its speed says: on a way because it is shorter than the road, and on the inside of a bend.
     * Keywords: gain, place, inside, bend, faster, shortcut, way
     */
    fun gainAt(place: Double, x: Double): Double {
        val way = wayOf(place, x)
        return wayGainAt(place, x) * insideOf(bendAt(place, x), x - (way?.middle ?: 0.0))
    }

    /**
     * By how much the road, or the way, turns to the right under a car at [x] for every meter that it drives along it, in radians.
     * Keywords: bend, turn, road, meter, radians, heading
     */
    fun turnsFor(place: Double, x: Double): Double = bendAt(place, x).let { it * insideOf(it, x - (wayOf(place, x)?.middle ?: 0.0)) }

    /**
     * How many times as long the middle is as the line this far [aside] of it.
     * Keywords: inside, bend, radius, shorter, factor
     */
    private fun insideOf(bend: Double, aside: Double): Double = 1 / (1 - aside * bend).coerceAtLeast(MOST_INSIDE)

    /** As [RacerRoad.bendAt], for a car at [x]. */
    fun bendAt(place: Double, x: Double): Double = wayOf(place, x)?.let { it.wayBendAt(it.alongAt(place)) } ?: road.bendAt(place)

    /**
     * How far what a car at [x] is measured on turns away under it, in radians, when it gets from one place [to] another: where a way has left the road and
     * where it joins it again. The car itself goes on in the same direction. Else 0.
     * Keywords: turn, shortcut, leave, join, angle, radians
     */
    fun turnBetween(from: Double, to: Double, x: Double): Double {
        val shortcut = at(to) ?: at(from) ?: return 0.0
        // On the open land beside its ends a car keeps the numbers of the road, so nothing turns away under it
        if (if (isOpen) shortcut.xAfter(from, to, x) == x else !shortcut.takes(to, x)) return 0.0
        fun passes(place: Double) = if (from < place && to >= place) 1 else if (from >= place && to < place) -1 else 0
        return -shortcut.side * (passes(shortcut.leaves) * shortcut.angle + passes(shortcut.joins) * shortcut.angleAtEnd)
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
                return Obstacle(id = index * MOST_IN_ROW + place, kind, shortcut.leaves + along * shortcut.gain, x = shortcut.xOnWay(across))
            }
            val trees = (1 until WAYS).map { tree ->
                val aside = (draw(index * WAYS + tree, Choice.ASIDE, 2 * TREE_ASIDE + 1) - TREE_ASIDE) / 10.0
                obstacle(tree, ObstacleKind.TREE, across = tree * wayWidth + aside, further = draw(index * WAYS + tree, Choice.FURTHER, 9) - 4.0)
            }
            val blocked = if (draw(index, Choice.IS_BLOCKED, 100) >= BLOCKED) null else {
                val way = draw(index, Choice.BLOCKED_WAY, WAYS)
                obstacle(0, ON_WAYS[draw(index, Choice.OBSTACLE, ON_WAYS.size)], across = (way + 0.5) * wayWidth, further = ROW_EVERY / 2)
            }
            trees.filterNotNull() + listOfNotNull(blocked)
        }
    }

    /** VARIANT: past a hill a tunnel or a wood, on a pass with a jump or without one. */
    private enum class Choice { VARIANT, ASIDE, FURTHER, IS_BLOCKED, BLOCKED_WAY, OBSTACLE }

    /** Not the numbers that the bends come from. */
    private fun draw(number: Int, choice: Choice, below: Int): Int = chosenFrom(road.seed.inv(), number.toLong() * Choice.entries.size + choice.ordinal + 1, below)

    private companion object {
        const val MOST_ROWS = 32
        const val MOST_IN_ROW = 4

        /** In percent of the ways that can have one. */
        const val JUMP_CHANCE = 60

        /** From the middle of the way, in meters, and as a share of its width. */
        val FOREST_TREES = listOf(-8.0 to 0.3, 0.0 to 0.72, 8.0 to 0.3)
    }
}
