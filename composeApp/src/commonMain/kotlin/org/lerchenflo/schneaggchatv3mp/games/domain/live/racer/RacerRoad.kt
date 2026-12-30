package org.lerchenflo.schneaggchatv3mp.games.domain.live.racer

import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.sign

/**
 * How the road goes, chosen in the lobby. In percent: [straight] pieces and those with a [tight] bend, the others have a gentle one. NONE is flat too.
 * [tightest]: the smallest radius of those in meters.
 * [sharp]: how many of the tight ones are sharp instead, only in a race with a finish: nobody can brake enough for them at that pace.
 * EXTREME is another road: up a mountain pass, see [RacerRoad.hairpins].
 */
enum class RoadCurves(val straight: Int, val tight: Int, val tightest: Int, val sharp: Int) {
    NONE(straight = 100, tight = 0, tightest = 0, sharp = 0),
    NORMAL(straight = 20, tight = 25, tightest = 200, sharp = 0),
    STRONG(straight = 10, tight = 50, tightest = 150, sharp = 30),
    EXTREME(straight = 0, tight = 0, tightest = 0, sharp = 0),
}

/** [side]: 1 to the right, -1 to the left. [isSharp]: only whoever brakes hard before it stays on the road. */
class TightBend(val from: Double, val to: Double, val side: Int, val radius: Int, val isSharp: Boolean)

/** Farther than anybody gets in the longest race, and more than half an hour of a free ride at full speed. Behind it the road is straight and flat, without any land. */
internal const val LONGEST_ROAD = 120_000

/** Every piece of the road has room for one bend. */
private const val PIECE = 400
private const val BEFORE_BEND = 40

/** So long it takes from straight to the full bend and back, for a soft start. */
private const val BEND_STARTS = 70

/** Turning the wheel is enough for a gentle one, also at full speed. Whatever needs the brake is a [TightBend]. */
private const val GENTLE_FROM = 380
private const val GENTLE_TO = 900
private const val TIGHT_RANGE = 80
private const val STRAIGHT_BEFORE_FINISH = 200

/** A sharp one: its radius in meters, how far it turns in thousandths of a radian (63 to 90 degrees), and room to brake before it. */
private const val SHARP_FROM = 55
private const val SHARP_RANGE = 25
private const val SHARP_TURN_FROM = 1_100
private const val SHARP_TURN_RANGE = 470
private const val BEFORE_SHARP = 180

/** In thousandths of a radian, 100 degrees: never farther away from the direction at the start, or one part of the land would lie over another one. */
private const val FARTHEST_TURNED = 1_745

/** Between two heights of the road. The highest slope is 1.5 times the difference by this, and it changes by 6 times the difference by the square of it. */
private const val HILL = 480
private const val GENTLE_HEIGHT = 9
private const val STEEP_HEIGHT = 29

/** Of so many heights in a row at most one belongs to a steep hill or a deep valley. */
private const val HILLS_TOGETHER = 3
private const val STEEP_CHANCE = 80

/** From the top of a steep hill: before this it is not steep yet, and at the other one it has been gentle again for 150 m. In between no tight bend starts. */
private const val STEEP_FROM = 60
private const val STEEP_TO = 570

/** Between the rails of two legs of a pass that lie side by side there are twice so many meters, where they are closest. */
private const val BESIDE_LEGS = 8

/** In meters: smaller than this, and nobody would get around at the lowest speed. */
private const val SMALLEST_HAIRPIN = 17

/** 165 degrees, in thousandths of a radian. Seen by the driver it is all the way around, and the legs move apart so that the one above is not right over the one below. */
private const val HAIRPIN_TURN = 2_880

/** The same in radians, from a leg until the middle of the hairpin. */
internal const val HALF_HAIRPIN = HAIRPIN_TURN / 2_000.0
private const val HAIRPIN_STARTS = 16
private const val FIRST_HAIRPIN = 320
private const val SHORTEST_LEG = 150
private const val LEG_STEP = 10
private const val LEG_STEPS = 11
private const val AFTER_LAST_HAIRPIN = 120

/** A hairpin without a way beside it can be wider, by none, one or two of these in meters. */
private const val WIDER_HAIRPIN = 8

/** In percent of the legs: a bend to one side and right after it one back, so that not every turn goes to the other side. Such a leg is longer by [LONGER_FOR_BENDS]. */
private const val LEG_BENDS_CHANCE = 65
private const val LEG_BEND_RADIUS = 50
private const val LEG_BEND_LENGTH = 38
private const val LONGER_FOR_BENDS = 100

/** They stay so far away from a hairpin, and from one with a way. All in meters. */
private const val LEG_BENDS_FROM_HAIRPIN = 60
private const val LEG_BENDS_FROM_WAY = 150

/** In percent of every second hairpin: there a way leads from the leg below it to the one above. */
private const val PASS_WAY_CHANCE = 80

/** Both legs of such a hairpin are longer by this, so that the way and its sign have room. */
private const val LONGER_FOR_WAY = 40

/** Beside a way the road climbs less, or the way between both legs would be too steep for any car. In between it changes within so many meters. */
private const val PASS_SLOPE_AT_WAY = 0.045
private const val SLOPE_CHANGES_WITHIN = 40.0

/** The pass goes over a top and through a valley in turn, always in a hairpin with an even number: those have no way. So many of them lie between two such, and up to so many pairs more. */
private const val HAIRPINS_UNTIL_TOP = 4
private const val PAIRS_MORE = 2

/** Within so many meters the road goes over from climbing to falling. Less than the shortest hairpin is long. */
private const val OVER_TOP_WITHIN = 60.0

/** The pass climbs or falls this much in a meter, everywhere after the start. */
private const val PASS_SLOPE = 0.13
private const val PASS_STARTS_AT = 60.0
private const val PASS_GETS_STEEP = 100.0

/** Also flat. */
val STRAIGHT_ROAD = RacerRoad(seed = 0, RoadCurves.NONE, finish = null)

/**
 * How the road goes around the hills of a detour: how long each of its bends is, every other one goes to the other side. In the end the road goes on as if
 * it had been straight. The same at the front and at the back, with [DETOUR_STRAIGHT] meters at both ends: there a way leaves it. [hills] is also how often a way straight on can bend away from the road and back.
 */
enum class DetourSize(val hills: Int, private vararg val bends: Int) {
    ONE_HILL(hills = 1, 290, 510, 290),
    TWO_HILLS(hills = 2, 320, 435, 300, 435, 320);

    /** From where to where, from the start of the detour on. */
    val turns: List<IntRange> = bends.runningFold(DETOUR_STRAIGHT, Int::plus).zipWithNext { from, to -> from..to }
    val length: Int = bends.sum() + 2 * DETOUR_STRAIGHT

    /** One by the radius so many meters after the start, positive to the [Detour.side]. */
    fun bendAt(along: Double): Double = turns.withIndex().sumOf { (index, turn) ->
        sideOf(index) * smooth(minOf(along - turn.first, turn.last - along) / BEND_STARTS) / DETOUR_RADIUS
    }

    /** 1 or -1: whether the bend with this number goes to the [Detour.side]. */
    fun sideOf(turn: Int): Int = if (turn % 2 == 0) 1 else -1
}

/** [side]: of its first bend, the shortcut is on the other one. */
class Detour(val from: Int, val side: Int, val size: DetourSize) {
    val to: Int get() = from + size.length
}

/** Where a way of the [kind] leaves the leg before a [hairpin] and comes back to the one after it, on the inner side of both. [RacerShortcuts] makes a [Shortcut] of it. */
class PassWay(val hairpin: TightBend, val kind: ShortcutKind) {
    val from: Double get() = hairpin.from - kind.beforeHairpin
    val to: Double get() = hairpin.to + kind.beforeHairpin
}

private const val DETOUR_RADIUS = 180

/** The road goes straight on where a shortcut leaves it, so only whoever steers gets there. */
private const val DETOUR_STRAIGHT = 120

/** Of so many pieces in a row at most one has one that starts there, in the first where it fits. */
private const val DETOUR_EVERY = 4
private const val DETOUR_AT = 3
private const val DETOUR_CHANCE = 85
private const val TWO_HILLS_CHANCE = 35
private const val FREE_AFTER_DETOUR = 300

/** As [FARTHEST_TURNED]: turned farther than this, the next bend leads back, so that there is room for a detour. */
private const val TURNS_BACK_FROM = 400

/** All begin at a multiple of this, then the pictures of one fit for all others. */
private const val DETOUR_GRID = 120

/**
 * The bends and hills of a race. A phone and the server get the same from the same [seed], so everything is chosen with whole numbers. All of it stays in the
 * numbers of a straight road, `place` along it and `x` across it. [finish] is null in a race without a line. [lanes] decide how wide the hairpins are.
 */
class RacerRoad(val seed: Long, val curves: RoadCurves, val finish: Double?, lanes: Int = NORMAL_LANES) {

    /** It is level where a detour is, that is on a mountain or in a valley. */
    private class Plateau(val hills: IntRange, val height: Int)

    private class Bend(val from: Int, val to: Int, val radius: Int, val side: Int, val isTight: Boolean, val isSharp: Boolean = false, val starts: Int = BEND_STARTS)

    val detours: List<Detour>

    /**
     * Only of an EXTREME road, in the order of the road: it goes up and down a mountain in legs, with a turn of the same angle after each, to the right and to
     * the left in turn. So its direction swings between two values, and no leg ever crosses another one. Many legs have two smaller bends that cancel each other out.
     */
    val hairpins: List<TightBend>

    /** The shortcuts between two legs of an EXTREME road, never at two hairpins in a row. */
    val passWays: List<PassWay>

    /** Those that are in each piece, the ones of a detour lie across the pieces. */
    private val bends: List<List<Bend>>

    init {
        val detours = mutableListOf<Detour>()
        val found = if (curves == RoadCurves.EXTREME) passBends(lanes) else bendsAndDetours(detours)
        this.detours = detours
        hairpins = if (curves == RoadCurves.EXTREME) found.filter { it.isSharp }.map(::tightBend) else emptyList()
        passWays = hairpins.dropLast(1).withIndex().filter { (number, _) -> hasWay(number) }.map { (number, hairpin) -> PassWay(hairpin, PASS_KINDS[draw(number, Choice.SHORTCUT_KIND, PASS_KINDS.size)]) }
        bends = List(LONGEST_ROAD / PIECE) { piece -> found.filter { it.to > piece * PIECE && it.from < (piece + 1) * PIECE } }
    }

    /** From each top of a pass to the valley after it. */
    private val downhill: List<Downhill> = findDownhill()
    private val gentleParts: List<GentlePart> = passWays.map { GentlePart(it, direction = passDirectionAt((it.hairpin.from + it.hairpin.to) / 2)) }
    private val plateaus: List<Plateau> = findPlateaus()
    private val heights: List<Int> = List(LONGEST_ROAD / HILL, ::chooseHeight)

    /** One by the radius in meters, positive to the right. 0 where the road is straight. */
    fun bendAt(place: Double): Double {
        val near = bends.getOrNull(floor(place / PIECE).toInt()) ?: return 0.0
        return near.sumOf { it.side * smooth(minOf(place - it.from, it.to - place) / it.starts) / it.radius }
    }

    /** In meters, 0 at the start. */
    fun heightAt(place: Double): Double {
        if (curves == RoadCurves.EXTREME) return passHeightAt(place)
        val hill = floor(place / HILL).toInt()
        val before = heightOf(hill)
        return before + (heightOf(hill + 1) - before) * smooth(place / HILL - hill)
    }

    /** How much [heightAt] rises in a meter, below 0 downhill. */
    fun slopeAt(place: Double): Double {
        if (curves == RoadCurves.EXTREME) return PASS_SLOPE * (smooth((place - PASS_STARTS_AT) / PASS_GETS_STEEP) + passDirectionAt(place) - 1) - gentleParts.sumOf { it.slopeAt(place) }
        val hill = floor(place / HILL).toInt()
        val share = place / HILL - hill
        return (heightOf(hill + 1) - heightOf(hill)) * 6 * share * (1 - share) / HILL
    }

    /** The first one that starts from [place] on, up to [within] meters ahead. */
    fun nextTightBend(place: Double, within: Double): TightBend? =
        (floor(place / PIECE).toInt()..floor((place + within) / PIECE).toInt()).firstNotNullOfOrNull { piece ->
            bends.getOrNull(piece)?.firstOrNull { it.isTight && it.from >= place && it.from <= place + within }
        }?.let(::tightBend)

    private fun tightBend(bend: Bend) = TightBend(bend.from.toDouble(), bend.to.toDouble(), bend.side, bend.radius, bend.isSharp)

    /**
     * All bends of a pass, one after the other: the hairpins, and the smaller ones in the legs between them.
     * Keywords: pass, hairpins, bends, legs, order, road
     */
    private fun passBends(lanes: Int): List<Bend> {
        val narrowest = maxOf(SMALLEST_HAIRPIN, ceil(railX(lanes)).toInt() + BESIDE_LEGS)
        val firstSide = if (draw(0, Choice.SIDE, 2) == 0) -1 else 1
        val last = (finish ?: LONGEST_ROAD.toDouble()) - AFTER_LAST_HAIRPIN
        val bends = mutableListOf<Bend>()
        var number = 0
        var from = FIRST_HAIRPIN
        while (true) {
            val radius = narrowest + if (hasWay(number)) 0 else WIDER_HAIRPIN * draw(number, Choice.RADIUS, 3)
            val hairpin = Bend(from, from + HAIRPIN_STARTS + HAIRPIN_TURN * radius / 1_000, radius, if (number % 2 == 0) firstSide else -firstSide, isTight = true, isSharp = true, HAIRPIN_STARTS)
            if (hairpin.to > last) return bends
            bends += hairpin
            number++
            val hasBends = draw(number, Choice.BEND, 100) < LEG_BENDS_CHANCE
            from = hairpin.to + legBefore(number) + if (hasBends) LONGER_FOR_BENDS else 0
            if (hasBends) bends += legBends(number, hairpin.to, from).filter { it.to <= last }
        }
    }

    /** How long the leg before the hairpin with this [number] is, in meters. */
    private fun legBefore(number: Int): Int = SHORTEST_LEG + draw(number, Choice.LENGTH, LEG_STEPS) * LEG_STEP + if (hasWay(number) || hasWay(number - 1)) LONGER_FOR_WAY else 0

    /**
     * Two bends in the leg [from] one hairpin [to] the next one, which has this [number]: to one side, and back.
     * Keywords: leg, bends, pass, side, between, hairpin
     */
    private fun legBends(number: Int, from: Int, to: Int): List<Bend> {
        val earliest = from + if (hasWay(number - 1)) LEG_BENDS_FROM_WAY else LEG_BENDS_FROM_HAIRPIN
        val latest = to - 2 * LEG_BEND_LENGTH - if (hasWay(number)) LEG_BENDS_FROM_WAY else LEG_BENDS_FROM_HAIRPIN
        val first = earliest + draw(number, Choice.FROM, latest - earliest + 1)
        val side = if (draw(number, Choice.STEEP, 2) == 0) -1 else 1
        fun bend(start: Int, side: Int) = Bend(start, start + LEG_BEND_LENGTH, LEG_BEND_RADIUS, side, isTight = true, starts = HAIRPIN_STARTS)
        return listOf(bend(first, side), bend(first + LEG_BEND_LENGTH, -side))
    }

    /** The sum of all slopes up to [place]. */
    private fun passHeightAt(place: Double): Double {
        val share = ((place - PASS_STARTS_AT) / PASS_GETS_STEEP).coerceIn(0.0, 1.0)
        val whileItGetsSteep = PASS_GETS_STEEP * share * share * share * (1 - share / 2)
        val fallen = 2 * downhill.sumOf { it.stretch.sumTo(place - it.from) }
        return PASS_SLOPE * (whileItGetsSteep + (place - PASS_STARTS_AT - PASS_GETS_STEEP).coerceAtLeast(0.0) - fallen) - gentleParts.sumOf { it.heightAt(place) }
    }

    /** Its soft ends lie in the hairpins of the top and of the valley. */
    private class Downhill(val from: Double, to: Double) {
        val stretch = SoftStretch(to - from, OVER_TOP_WITHIN)
    }

    /**
     * Where a pass goes down. Behind the last top it does so to the end of the road.
     * Keywords: pass, top, valley, down, hill, hairpin
     */
    private fun findDownhill(): List<Downhill> {
        val turns = generateSequence(0) { it + HAIRPINS_UNTIL_TOP + 2 * draw(it, Choice.HEIGHT, PAIRS_MORE + 1) }.drop(1).takeWhile { it < hairpins.size }.map { hairpins[it].from }.toList()
        return turns.chunked(2).map { Downhill(it.first(), to = it.getOrNull(1)?.plus(OVER_TOP_WITHIN) ?: (2.0 * LONGEST_ROAD)) }
    }

    /**
     * 1 where a pass climbs, -1 where it falls, in between on a top and in a valley.
     * Keywords: pass, up, down, direction, slope
     */
    private fun passDirectionAt(place: Double): Double = 1 - 2 * downhill.sumOf { it.stretch.at(place - it.from) }

    /** Beside a way: how much less the pass climbs or falls there than elsewhere. [direction]: 1 where it climbs, -1 where it falls. */
    private class GentlePart(way: PassWay, private val direction: Double) {
        private val from = way.from - SLOPE_CHANGES_WITHIN
        private val stretch = SoftStretch(way.to + SLOPE_CHANGES_WITHIN - from, SLOPE_CHANGES_WITHIN)

        fun slopeAt(place: Double): Double = direction * (PASS_SLOPE - PASS_SLOPE_AT_WAY) * stretch.at(place - from)
        fun heightAt(place: Double): Double = direction * (PASS_SLOPE - PASS_SLOPE_AT_WAY) * stretch.sumTo(place - from)
    }

    /**
     * Whether a way leads past the hairpin with this [number], unless it is the last one.
     * Keywords: pass, hairpin, shortcut, way, chance
     */
    private fun hasWay(number: Int): Boolean = number % 2 == 1 && draw(number, Choice.HAS_SHORTCUT, 100) < PASS_WAY_CHANCE

    private fun bendsAndDetours(detours: MutableList<Detour>): List<Bend> {
        var turned = 0
        return (0 until LONGEST_ROAD / PIECE).flatMap { piece ->
            if (detours.isNotEmpty() && piece * PIECE < detours.last().to) return@flatMap emptyList()
            detourIn(piece, turned, detours.lastOrNull())?.let { return@flatMap bendsOf(it.also(detours::add)) }
            listOfNotNull(bendIn(piece, turned)?.also { turned += it.side * turnOf(it.to - it.from, it.radius) })
        }
    }

    private fun heightOf(hill: Int): Int = heights.getOrElse(hill) { 0 }

    private fun detourIn(piece: Int, turned: Int, last: Detour?): Detour? {
        val group = (piece - DETOUR_AT) / DETOUR_EVERY
        val first = group * DETOUR_EVERY + DETOUR_AT
        if (curves == RoadCurves.NONE || piece < DETOUR_AT || last != null && last.from >= first * PIECE) return null
        if (draw(first, Choice.HAS_SHORTCUT, 100) >= DETOUR_CHANCE) return null
        val from = (piece * PIECE + BEFORE_BEND + DETOUR_GRID - 1) / DETOUR_GRID * DETOUR_GRID
        val side = if (draw(piece, Choice.SIDE, 2) == 0) -1 else 1
        val isBig = draw(first, Choice.SHORTCUT_KIND, 100) < TWO_HILLS_CHANCE
        return listOfNotNull(DetourSize.TWO_HILLS.takeIf { isBig }, DetourSize.ONE_HILL).map { Detour(from, side, it) }.firstOrNull { detour ->
            val isTooFar = abs(turned) + detour.size.turns.first().run { turnOf(this.last - this.first, DETOUR_RADIUS) } > FARTHEST_TURNED
            !isTooFar && detour.to <= (finish ?: (LONGEST_ROAD - PIECE).toDouble()) - FREE_AFTER_DETOUR
        }
    }

    private fun bendsOf(detour: Detour): List<Bend> = detour.size.turns.mapIndexed { index, turn ->
        Bend(detour.from + turn.first, detour.from + turn.last, DETOUR_RADIUS, detour.side * detour.size.sideOf(index), isTight = true)
    }

    /** [turned]: how far the road has turned before this [piece]. */
    private fun bendIn(piece: Int, turned: Int): Bend? {
        val kind = draw(piece, Choice.BEND, 100)
        if (piece == 0 || kind < curves.straight) return null
        val isTight = kind >= 100 - curves.tight
        val isSharp = finish != null && kind >= 100 - curves.sharp
        val radius = when {
            isSharp -> SHARP_FROM + draw(piece, Choice.RADIUS, SHARP_RANGE + 1)
            isTight -> curves.tightest + draw(piece, Choice.RADIUS, TIGHT_RANGE + 1)
            else -> GENTLE_FROM + draw(piece, Choice.RADIUS, GENTLE_TO - GENTLE_FROM + 1)
        }
        val length = if (isSharp) BEND_STARTS + (SHARP_TURN_FROM + draw(piece, Choice.LENGTH, SHARP_TURN_RANGE + 1)) * radius / 1_000 else 200 + draw(piece, Choice.LENGTH, 13) * 10
        val before = if (isSharp) BEFORE_SHARP else BEFORE_BEND
        val from = piece * PIECE + before + draw(piece, Choice.FROM, PIECE - before - length + 1)
        if (finish != null && from + length > finish - STRAIGHT_BEFORE_FINISH) return null
        val side = if (abs(turned) > TURNS_BACK_FROM) -turned.sign else if (draw(piece, Choice.SIDE, 2) == 0) -1 else 1
        val isTooFar = abs(turned + side * turnOf(length, radius)) > FARTHEST_TURNED
        return Bend(from, from + length, radius, if (isTooFar) -side else side, isTight, isSharp)
    }

    private fun turnOf(length: Int, radius: Int): Int = (length - BEND_STARTS) * 1_000 / radius

    /** Without a gap between them they are one. */
    private fun findPlateaus(): List<Plateau> {
        val together = mutableListOf<IntRange>()
        for (detour in detours) {
            val hills = detour.from / HILL..(detour.to + HILL - 1) / HILL
            val before = together.lastOrNull()?.takeIf { hills.first <= it.last + 1 }
            if (before == null) together += hills else together[together.lastIndex] = before.first..hills.last
        }
        return together.map { Plateau(it, heightOver(it)) }
    }

    private fun heightOver(hills: IntRange): Int {
        val first = if (draw(hills.first, Choice.STEEP, 2) == 0) STEEP_HEIGHT else -STEEP_HEIGHT
        return listOf(first, -first).firstOrNull { height -> mayLeadDown(from = if (height > 0) hills.last else hills.first - 1) } ?: gentleHeight(hills.first)
    }

    private fun chooseHeight(hill: Int): Int {
        if (curves == RoadCurves.NONE || hill <= 1) return 0
        if (finish != null && hill * HILL > finish - HILL) return plateaus.lastOrNull()?.takeIf { it.hills.last * HILL > finish - HILL }?.height ?: 0
        plateaus.firstOrNull { hill in it.hills }?.let { return it.height }
        return steepIn(hill / HILLS_TOGETHER)?.takeIf { (steep, _) -> steep == hill }?.second ?: gentleHeight(hill)
    }

    private fun gentleHeight(hill: Int): Int = draw(hill, Choice.HEIGHT, 2 * GENTLE_HEIGHT + 1) - GENTLE_HEIGHT

    /** Which height is a steep one, and how high. */
    private fun steepIn(group: Int): Pair<Int, Int>? {
        if (draw(group, Choice.IS_STEEP, 100) >= STEEP_CHANCE) return null
        val first = draw(group, Choice.STEEP, 4)
        return (0..3).map { (first + it) % 4 }.map { group * HILLS_TOGETHER + 1 + it % 2 to if (it < 2) STEEP_HEIGHT else -STEEP_HEIGHT }.firstOrNull { (hill, height) ->
            plateaus.none { hill in it.hills.first - 1..it.hills.last + 1 } && mayLeadDown(from = if (height > 0) hill else hill - 1)
        }
    }

    /** Whether it may be steep [from] this hill to the next one: no steep way down leads into a tight bend. */
    private fun mayLeadDown(from: Int): Boolean = bends.none { near -> near.any { it.isTight && it.from - from * HILL in STEEP_FROM..STEEP_TO } }

    private enum class Choice { BEND, LENGTH, FROM, RADIUS, SIDE, HEIGHT, IS_STEEP, STEEP, HAS_SHORTCUT, SHORTCUT_KIND }

    private fun draw(piece: Int, choice: Choice, below: Int): Int = chosenFrom(seed, piece.toLong() * Choice.entries.size + choice.ordinal + 1, below)
}

/**
 * From 0 to below [below], always the same for a [seed] and a [number]. By hand (SplitMix64), because Kotlin's own Random may give other numbers
 * in another version, and the app and the server don't always have the same one.
 */
fun chosenFrom(seed: Long, number: Long, below: Int): Int {
    var bits = seed + number * -0x61c8864680b583ebL
    bits = (bits xor (bits ushr 30)) * -0x40a7b892e31b1a47L
    bits = (bits xor (bits ushr 27)) * -0x6b2fb644ecceee15L
    bits = bits xor (bits ushr 31)
    return ((bits ushr 1) % below).toInt()
}
