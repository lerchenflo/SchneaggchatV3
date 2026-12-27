package org.lerchenflo.schneaggchatv3mp.games.domain.live.racer

import kotlin.math.abs
import kotlin.math.floor

/**
 * How the road goes, chosen in the lobby. In percent: [straight] pieces and those with a [tight] bend, the others have a gentle one. NONE is flat too.
 * [tightest]: the smallest radius in meters. It must stay above 145, or nobody gets through at [HIGHEST_PACE].
 */
enum class RoadCurves(val straight: Int, val tight: Int, val tightest: Int) {
    NONE(straight = 100, tight = 0, tightest = 0),
    NORMAL(straight = 20, tight = 25, tightest = 200),
    STRONG(straight = 10, tight = 50, tightest = 150),
}

/** [side]: 1 to the right, -1 to the left. */
class TightBend(val from: Double, val to: Double, val side: Int, val radius: Int)

/** Farther than anybody gets in the longest race. Behind it the road is straight and flat. */
private const val LONGEST_ROAD = 40_000

/** Every piece of the road has room for one bend. */
private const val PIECE = 400
private const val BEFORE_BEND = 40

/** So long it takes from straight to the full bend and back, for a soft start. */
private const val BEND_STARTS = 70

/** Any car holds a gentle one at full speed without a boost, so whatever needs the brake is a [TightBend]. */
private const val GENTLE_FROM = 380
private const val GENTLE_TO = 900
private const val TIGHT_RANGE = 80
private const val STRAIGHT_BEFORE_FINISH = 200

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

/**
 * The bends and hills of a race. A phone and the server get the same from the same [seed], so everything is chosen with whole numbers. All of it stays in the
 * numbers of a straight road, `place` along it and `x` across it. [finish] is null in a race without a line.
 */
class RacerRoad(private val seed: Long, private val curves: RoadCurves, private val finish: Double?) {

    private class Bend(val from: Int, val to: Int, val radius: Int, val side: Int, val isTight: Boolean)

    private val bends: List<Bend?> = buildList {
        var turned = 0
        for (piece in 0 until LONGEST_ROAD / PIECE) add(bendIn(piece, turned)?.also { turned += it.side * turnOf(it.to - it.from, it.radius) })
    }
    private val heights: List<Int> = List(LONGEST_ROAD / HILL, ::chooseHeight)

    /** One by the radius in meters, positive to the right. 0 where the road is straight. */
    fun bendAt(place: Double): Double {
        val bend = bends.getOrNull(floor(place / PIECE).toInt()) ?: return 0.0
        return bend.side * smooth(minOf(place - bend.from, bend.to - place) / BEND_STARTS) / bend.radius
    }

    /** In meters, 0 at the start. */
    fun heightAt(place: Double): Double {
        val hill = floor(place / HILL).toInt()
        val before = heightOf(hill)
        return before + (heightOf(hill + 1) - before) * smooth(place / HILL - hill)
    }

    /** How much [heightAt] rises in a meter, below 0 downhill. */
    fun slopeAt(place: Double): Double {
        val hill = floor(place / HILL).toInt()
        val share = place / HILL - hill
        return (heightOf(hill + 1) - heightOf(hill)) * 6 * share * (1 - share) / HILL
    }

    /** The first one that starts from [place] on, up to [within] meters ahead. */
    fun nextTightBend(place: Double, within: Double): TightBend? =
        bends.firstOrNull { it != null && it.isTight && it.from >= place && it.from <= place + within }?.let { TightBend(it.from.toDouble(), it.to.toDouble(), it.side, it.radius) }

    private fun heightOf(hill: Int): Int = heights.getOrElse(hill) { 0 }

    /** [turned]: how far the road has turned before this [piece]. */
    private fun bendIn(piece: Int, turned: Int): Bend? {
        val kind = draw(piece, Choice.BEND, 100)
        if (piece == 0 || kind < curves.straight) return null
        val isTight = kind >= 100 - curves.tight
        val length = 200 + draw(piece, Choice.LENGTH, 13) * 10
        val from = piece * PIECE + BEFORE_BEND + draw(piece, Choice.FROM, PIECE - BEFORE_BEND - length + 1)
        if (finish != null && from + length > finish - STRAIGHT_BEFORE_FINISH) return null
        val radius = if (isTight) curves.tightest + draw(piece, Choice.RADIUS, TIGHT_RANGE + 1) else GENTLE_FROM + draw(piece, Choice.RADIUS, GENTLE_TO - GENTLE_FROM + 1)
        val side = if (draw(piece, Choice.SIDE, 2) == 0) -1 else 1
        val isTooFar = abs(turned + side * turnOf(length, radius)) > FARTHEST_TURNED
        return Bend(from, from + length, radius, if (isTooFar) -side else side, isTight)
    }

    private fun turnOf(length: Int, radius: Int): Int = (length - BEND_STARTS) * 1_000 / radius

    private fun chooseHeight(hill: Int): Int {
        if (curves == RoadCurves.NONE || hill <= 1 || finish != null && hill * HILL > finish - HILL) return 0
        return steepIn(hill / HILLS_TOGETHER)?.takeIf { (steep, _) -> steep == hill }?.second ?: (draw(hill, Choice.HEIGHT, 2 * GENTLE_HEIGHT + 1) - GENTLE_HEIGHT)
    }

    /** Which height is a steep one, and how high. The way down never leads into a tight bend. */
    private fun steepIn(group: Int): Pair<Int, Int>? {
        if (draw(group, Choice.IS_STEEP, 100) >= STEEP_CHANCE) return null
        val first = draw(group, Choice.STEEP, 4)
        return (0..3).map { (first + it) % 4 }.map { group * HILLS_TOGETHER + 1 + it % 2 to if (it < 2) STEEP_HEIGHT else -STEEP_HEIGHT }.firstOrNull { (hill, height) ->
            val downFrom = (if (height > 0) hill else hill - 1) * HILL
            bends.none { it != null && it.isTight && it.from - downFrom in STEEP_FROM..STEEP_TO }
        }
    }

    private enum class Choice { BEND, LENGTH, FROM, RADIUS, SIDE, HEIGHT, IS_STEEP, STEEP }

    /**
     * From 0 to below [below], always the same for a piece and [choice]. By hand (SplitMix64), because Kotlin's own Random may give other numbers
     * in another version, and the app and the server don't always have the same one.
     */
    private fun draw(piece: Int, choice: Choice, below: Int): Int {
        var bits = seed + (piece.toLong() * Choice.entries.size + choice.ordinal + 1) * -0x61c8864680b583ebL
        bits = (bits xor (bits ushr 30)) * -0x40a7b892e31b1a47L
        bits = (bits xor (bits ushr 27)) * -0x6b2fb644ecceee15L
        bits = bits xor (bits ushr 31)
        return ((bits ushr 1) % below).toInt()
    }
}
