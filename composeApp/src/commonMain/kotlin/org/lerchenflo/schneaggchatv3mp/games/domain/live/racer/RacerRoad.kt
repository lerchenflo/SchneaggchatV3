package org.lerchenflo.schneaggchatv3mp.games.domain.live.racer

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

/** Every piece of the road has room for one bend. */
private const val PIECE = 400
private const val BEFORE_BEND = 40

/** So long it takes from straight to the full bend and back, for a soft start. */
private const val BEND_STARTS = 70.0

/** Any car holds a gentle one at full speed without a boost, so whatever needs the brake is a [TightBend]. */
private const val GENTLE_FROM = 380
private const val GENTLE_TO = 900
private const val TIGHT_RANGE = 80
private const val STRAIGHT_BEFORE_FINISH = 200

/** Between two heights of the road. The highest slope is 1.5 times the difference by this. */
private const val HILL = 300
private const val GENTLE_HEIGHT = 6
private const val STEEP_HEIGHT = 18

/** Of so many heights in a row at most one belongs to a steep hill or a deep valley. */
private const val HILLS_TOGETHER = 4
private const val STEEP_CHANCE = 80
private const val NO_BEND_AFTER_DOWNHILL = 150

/**
 * The bends and hills of a race. A phone and the server get the same from the same [seed]: everything is chosen with whole numbers, and every piece only from
 * its own number, as a race without a [finish] has no end. All of it stays in the numbers of a straight road, `place` along it and `x` across it.
 */
class RacerRoad(private val seed: Long, private val curves: RoadCurves, private val finish: Double?) {

    private class Bend(val from: Int, val length: Int, val radius: Int, val side: Int, val isTight: Boolean) {
        val to: Int get() = from + length
    }

    /** One by the radius in meters, positive to the right. 0 where the road is straight. */
    fun bendAt(place: Double): Double {
        val bend = bendOf(floor(place / PIECE).toInt()) ?: return 0.0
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
        (floor(place / PIECE).toInt()..floor((place + within) / PIECE).toInt()).firstNotNullOfOrNull { piece ->
            bendOf(piece)?.takeIf { it.isTight && it.from >= place && it.from <= place + within }
        }?.let { TightBend(it.from.toDouble(), it.to.toDouble(), it.side, it.radius) }

    private fun bendOf(piece: Int): Bend? {
        if (curves == RoadCurves.NONE || piece < 1) return null
        val kind = draw(piece, Choice.BEND, 100)
        if (kind < curves.straight) return null
        val isTight = kind >= 100 - curves.tight
        val length = 200 + draw(piece, Choice.LENGTH, 13) * 10
        val from = piece * PIECE + BEFORE_BEND + draw(piece, Choice.FROM, PIECE - BEFORE_BEND - length + 1)
        if (finish != null && from + length > finish - STRAIGHT_BEFORE_FINISH) return null
        val radius = if (isTight) curves.tightest + draw(piece, Choice.RADIUS, TIGHT_RANGE + 1) else GENTLE_FROM + draw(piece, Choice.RADIUS, GENTLE_TO - GENTLE_FROM + 1)
        return Bend(from, length, radius, side = if (draw(piece, Choice.SIDE, 2) == 0) -1 else 1, isTight)
    }

    private fun heightOf(hill: Int): Int {
        if (curves == RoadCurves.NONE || hill <= 1 || finish != null && hill * HILL > finish - HILL) return 0
        return steepOf(hill / HILLS_TOGETHER)?.takeIf { (steep, _) -> steep == hill }?.second ?: (draw(hill, Choice.HEIGHT, 2 * GENTLE_HEIGHT + 1) - GENTLE_HEIGHT)
    }

    /** Which height is a steep one, and how high. The way down never ends in a tight bend. */
    private fun steepOf(group: Int): Pair<Int, Int>? {
        if (draw(group, Choice.IS_STEEP, 100) >= STEEP_CHANCE) return null
        val first = draw(group, Choice.STEEP, 4)
        return (0..3).map { (first + it) % 4 }.map { group * HILLS_TOGETHER + 1 + it % 2 to if (it < 2) STEEP_HEIGHT else -STEEP_HEIGHT }.firstOrNull { (hill, height) ->
            val downFrom = (if (height > 0) hill else hill - 1) * HILL
            !hasTightBend(downFrom, downFrom + HILL + NO_BEND_AFTER_DOWNHILL)
        }
    }

    private fun hasTightBend(from: Int, to: Int): Boolean = (from / PIECE..to / PIECE).any { piece -> bendOf(piece)?.let { it.isTight && it.from < to && it.to > from } == true }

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
