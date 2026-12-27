package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.world

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.ENTRY_WIDTH
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.Shortcut
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.ShortcutKind
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Finish
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.MeshBuilder
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.MeshShape
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Point3
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.SideWay
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.StageCourse
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.meshShape
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.mix
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.smooth
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

private val Gravel = Color(0xFF7D776B)
private val Dirt = Color(0xFF6E5A42)
private val Rut = Color(0xFF55442F)

/** Between two cuts across the land, in meters. */
private const val CUT_EVERY = 10.0

/** So many cuts are drawn in one go, what is not in the picture is left out. */
private const val CUTS_TOGETHER = 12

/** The piece of the road behind the last whole one of a detour has its own land. */
private const val ENDS_BEFORE = 10.0

/** Along the way, where it goes straight on: after it has left the road, and before it comes back. */
private const val TUNNEL_BEGINS = 125.0
private const val TUNNEL_ENDS_BEFORE = 190.0
internal val Shortcut.inTunnel: ClosedFloatingPointRange<Double> get() = TUNNEL_BEGINS..length - TUNNEL_ENDS_BEFORE
private const val BANK_HEIGHT = 0.9f
private const val HILL_HEIGHT = 24f
private const val HILL_RISES_WITHIN = 75f

/** From either edge of the land between road and way, closer together where that is narrow. */
private val FromRoad = listOf(0f, 1.6f, 6f, 14f)
private val FromWay = listOf(22f, 10f, 4f, 1.2f, 0f)
private const val NARROW_BELOW = 50f

/** Across the way, as shares of its width. */
private val AcrossWay = listOf(0f, 0.16f, 0.3f, 0.5f, 0.7f, 0.84f, 1f)

/**
 * A cut across the land where the road goes around it: from the road over the way to the outside. [roof]: how high the hill is over a tunnel, 0 where there is none.
 * [slope]: from 0 to 1, how much of a hill is already beside the way before a tunnel. [bank]: the same for the low one beside every way.
 */
internal class LandCut(val place: Double, val along: Double, val road: Point3, val inner: Point3, val outer: Point3, val outwards: Point3, val roof: Float, val slope: Float, val bank: Float) {
    /** Between the road and the way, 0 where they have not parted yet. */
    val between: Float get() = (inner - road).length
}

/** The land around a [shortcut], all of it in the world itself and seen from where its detour begins. Works on a [course] of its own, away from the main thread. */
internal class ShortcutLand(private val shortcut: Shortcut, private val way: SideWay, private val course: StageCourse) {
    val origin: Point3 = course.carry(Point3(0f, 0f, toWorldZ(shortcut.from)))
    private val side = shortcut.side
    private val end = shortcut.to - ENDS_BEFORE

    /** Its ends in meters along the way, null for a wood. */
    val tunnel: ClosedFloatingPointRange<Double>? = if (shortcut.kind == ShortcutKind.TUNNEL) shortcut.inTunnel else null

    // ── Places ──

    /** [across]: outwards from the inner edge of the way. */
    fun onWay(along: Double, across: Float, y: Float = 0f): Point3 = course.beside(way, along, side * (across - ENTRY_WIDTH.toFloat() / 2)) - origin + Point3(0f, y, 0f)

    fun ahead(along: Double): Point3 = course.directionOn(way, along, right = 0f, ahead = 1f)

    private fun onRoad(place: Double, aside: Double): Point3 = course.carry(Point3((side * aside).toFloat(), 0f, toWorldZ(place)), aside = 0f) - origin

    private fun roofAt(along: Double): Float = tunnel?.takeIf { along in it }?.let {
        PORTAL_ROOF + ROOF_RISES * smooth((minOf(along - it.start, it.endInclusive - along) / ROOF_WITHIN).toFloat().coerceIn(0f, 1f))
    } ?: 0f

    /** The way itself still lies beside the road there, only open to one side. */
    private fun cutAtRoad(place: Double): LandCut {
        val edge = onRoad(place, shortcut.rail)
        val along = if (place < shortcut.leaves) 0.0 else shortcut.length
        val bank = smooth((minOf(place - shortcut.from, end - place) / 50).toFloat().coerceIn(0f, 1f))
        return LandCut(place, along, edge, edge, onRoad(place, maxOf(shortcut.rail, shortcut.outerEdgeAt(place))), course.directionOn(way, along, side.toFloat(), 0f), roof = 0f, slope = 0f, bank)
    }

    private fun slopeBeforeTunnel(along: Double): Float =
        tunnel?.let { smooth((1 - maxOf(it.start - along, along - it.endInclusive) / SLOPE_WITHIN).toFloat().coerceIn(0f, 1f)) } ?: 0f

    /** So that a tunnel does not begin in a wall of grass. */
    private fun slopeAt(cut: LandCut, fromWay: Float): Float = PORTAL_ROOF * cut.slope * smooth(((fromWay - 1f) / 5f).coerceIn(0f, 1f))

    private fun cutOnWay(along: Double, roof: Float = roofAt(along)): LandCut {
        val place = shortcut.leaves + along * shortcut.gain
        val width = shortcut.widthAt(along).toFloat()
        return LandCut(place, along, onRoad(place, shortcut.rail), onWay(along, 0f), onWay(along, width), course.directionOn(way, along, side.toFloat(), 0f), roof, slopeBeforeTunnel(along), bank = 1f)
    }

    /** At both ends of a tunnel there are two at the same place, below its hill and on top of it. */
    private val cuts: List<LandCut> = buildList {
        generateSequence(shortcut.from) { it + CUT_EVERY }.takeWhile { it < shortcut.leaves }.forEach { add(cutAtRoad(it)) }
        val steps = (shortcut.length / CUT_EVERY).toInt()
        val ends = tunnel?.let { listOf(it.start, it.endInclusive) }.orEmpty()
        val onWay = (0..steps).map { it * shortcut.length / steps }.filter { along -> ends.none { abs(it - along) < CUT_EVERY / 3 } }
        (onWay + ends).sorted().forEach { along ->
            when (along) {
                tunnel?.start -> { add(cutOnWay(along, roof = 0f)); add(cutOnWay(along)) }
                tunnel?.endInclusive -> { add(cutOnWay(along)); add(cutOnWay(along, roof = 0f)) }
                else -> add(cutOnWay(along))
            }
        }
        generateSequence(end) { it - CUT_EVERY }.takeWhile { it > shortcut.joins }.toList().reversed().forEach { add(cutAtRoad(it)) }
    }

    // ── How high it is ──

    /** [fromWay] meters from the way towards the road. */
    private fun heightBetween(cut: LandCut, fromWay: Float): Float {
        val width = cut.between
        val fromRoad = width - fromWay
        val hill = HILL_HEIGHT * smooth((minOf(fromWay, fromRoad) / HILL_RISES_WITHIN).coerceIn(0f, 1f)) * (1f + 0.18f * sin(cut.place.toFloat() * 0.031f + fromRoad * 0.05f))
        if (cut.roof > 0f) return hill * 0.5f + cut.roof * smooth(fromRoad / width)
        return hill + maxOf(bankAt(fromWay), slopeAt(cut, fromWay) * smooth((fromRoad / 12f).coerceAtMost(1f))) * (width / 8f).coerceAtMost(1f)
    }

    /** [out] meters from the way or the road. At both ends of the detour as beside any other piece of the road. */
    private fun heightOutside(cut: LandCut, out: Float): Float {
        val land = landHeight(side.toFloat(), out, z = -(cut.place - shortcut.from).toFloat())
        if (cut.roof > 0f) return mix(cut.roof, land, smooth((out / 90f).coerceIn(0f, 1f)))
        return (if (out == 0f) 0f else land) + maxOf(bankAt(out) * cut.bank, slopeAt(cut, out) * smooth(((90f - out) / 90f).coerceAtLeast(0f)))
    }

    private fun bankAt(distance: Float): Float = BANK_HEIGHT * smooth((distance / 1.2f).coerceIn(0f, 1f))

    private fun placeBetween(cut: LandCut, fromWay: Float): Point3 {
        val width = cut.between.coerceAtLeast(0.01f)
        val flat = cut.inner + (cut.road - cut.inner) * (fromWay / width)
        return flat + Point3(0f, heightBetween(cut, fromWay), 0f)
    }

    private fun placeOutside(cut: LandCut, out: Float): Point3 = cut.outer + cut.outwards * out + Point3(0f, heightOutside(cut, out), 0f)

    // ── Drawing ──

    fun shapes(random: Random): List<MeshShape> = cuts.windowed(CUTS_TOGETHER + 1, CUTS_TOGETHER, partialWindows = true).filter { it.size > 1 }.map { part ->
        meshShape {
            way(part)
            between(part)
            outside(part)
            if (tunnel == null) woods(part, random) else treesOnHill(part, random)
            if (part.any { it.roof > 0f }) roof(part.filter { it.roof > 0f })
        }
    } + listOfNotNull(tunnel?.let { meshShape { tunnel(this@ShortcutLand, it) } })

    /** From left to right for somebody who looks at it from the road outwards. */
    private fun MeshBuilder.strip(cuts: List<LandCut>, rows: Int, color: (Point3) -> Color, at: (cut: LandCut, row: Int) -> Point3) {
        if (cuts.size < 2) return
        val ordered = if (side > 0) cuts.reversed() else cuts
        skin(ordered.size, rows, glow = Finish.GRASS.mark, color = color) { column, row -> at(ordered[column], row) }
    }

    private fun MeshBuilder.way(cuts: List<LandCut>) {
        val open = cuts.filter { it.roof == 0f }
        // Colored by the row, so every row is drawn as a strip of its own
        for ((from, to) in AcrossWay.zipWithNext()) for (part in open.withoutGaps()) {
            val isRut = shortcut.kind == ShortcutKind.WOOD && (from == 0.16f || from == 0.7f)
            val color = if (shortcut.kind == ShortcutKind.TUNNEL) Gravel else if (isRut) Rut else Dirt
            strip(part, rows = 2, color = { color }) { cut, row -> mixed(cut.inner, cut.outer, if (row == 0) from else to) }
        }
    }

    /** The part inside of a tunnel is missing. */
    private fun List<LandCut>.withoutGaps(): List<List<LandCut>> {
        val gap = zipWithNext().indexOfFirst { (one, next) -> next.place - one.place > 4 * CUT_EVERY }
        return if (gap < 0) listOf(this) else listOf(take(gap + 1), drop(gap + 1))
    }

    private fun mixed(from: Point3, to: Point3, share: Float) = from + (to - from) * share

    private fun MeshBuilder.between(cuts: List<LandCut>) {
        // With the last one where they have not parted yet, or there would be a gap
        val parted = cuts.filterIndexed { index, _ -> (index - 1..index + 1).any { (cuts.getOrNull(it)?.between ?: 0f) > 0.01f } }
        val rows = FromRoad.size + 2 + FromWay.size
        strip(parted, rows, color = ::groundColor) { cut, row -> placeBetween(cut, fromWayOf(row, cut.between)) }
    }

    /** From the road to the way. */
    private fun fromWayOf(row: Int, width: Float): Float {
        val scale = (width / NARROW_BELOW).coerceAtMost(1f)
        val last = width - FromRoad.last() * scale
        val first = FromWay.first() * scale
        return when {
            row < FromRoad.size -> width - FromRoad[row] * scale
            row < FromRoad.size + 2 -> mix(last, first, (row - FromRoad.size + 1) / 3f)
            else -> FromWay[row - FromRoad.size - 2] * scale
        }
    }

    private fun MeshBuilder.outside(cuts: List<LandCut>) =
        strip(cuts, LandRows.size + 1, color = ::groundColor) { cut, row -> placeOutside(cut, if (row == 0) 0f else LandRows[row - 1]) }

    private fun MeshBuilder.roof(cuts: List<LandCut>) =
        strip(cuts, rows = 3, color = ::groundColor) { cut, row -> mixed(cut.inner, cut.outer, row / 2f) + Point3(0f, cut.roof + if (row == 1) 0.8f else 0f, 0f) }

    private fun groundColor(point: Point3): Color {
        if (shortcut.kind == ShortcutKind.TUNNEL) return Meadow
        return lerp(WoodFloor, Meadow, smooth(((point.y - 14f) / 14f).coerceIn(0f, 1f)))
    }

    private fun MeshBuilder.woods(cuts: List<LandCut>, random: Random) {
        for ((cut, next) in cuts.zipWithNext()) {
            if (cut.bank < 0.9f) continue
            val width = cut.between
            repeat(2) { outside(cut, next, random, random.between(2.8f, 5f), random.between(8f, 13f)) }
            repeat(3) { outside(cut, next, random, random.between(6f, 26f), random.between(10f, 18f)) }
            repeat(4) { outside(cut, next, random, random.between(26f, 120f), random.between(9f, 16f), isFar = true) }
            if (width > 9f) repeat(2) { between(cut, next, random, random.between(2.8f, minOf(5f, width - 4f)), random.between(8f, 13f)) }
            if (width > 20f) repeat(3) { between(cut, next, random, random.between(6f, minOf(26f, width - 4f)), random.between(10f, 18f)) }
            if (width > 40f) repeat((width / 22f).toInt()) { between(cut, next, random, random.between(26f, width - 5f), random.between(9f, 16f), isFar = true) }
        }
    }

    private fun MeshBuilder.treesOnHill(cuts: List<LandCut>, random: Random) {
        for ((cut, next) in cuts.zipWithNext()) {
            if (cut.bank < 0.9f || next.place == cut.place) continue
            repeat(3) { outside(cut, next, random, random.between(12f, 130f), random.between(9f, 16f), isFar = true) }
            if (cut.between > 40f) repeat((cut.between / 30f).toInt()) { between(cut, next, random, random.between(12f, cut.between - 5f), random.between(9f, 16f), isFar = true) }
        }
    }

    private fun MeshBuilder.outside(cut: LandCut, next: LandCut, random: Random, out: Float, height: Float, isFar: Boolean = false) =
        tree(mixed(placeOutside(cut, out), placeOutside(next, out), random.nextFloat()), random, height, isFar)

    private fun MeshBuilder.between(cut: LandCut, next: LandCut, random: Random, fromWay: Float, height: Float, isFar: Boolean = false) {
        if (next.between < fromWay + 3f) return
        tree(mixed(placeBetween(cut, fromWay), placeBetween(next, fromWay), random.nextFloat()), random, height, isFar)
    }

    private fun MeshBuilder.tree(at: Point3, random: Random, height: Float, isFar: Boolean) = standing(at - Point3(0f, 0.2f, 0f), turn = random.between(0f, 2 * PI.toFloat())) {
        when {
            isFar -> farSpruce(random, height)
            random.nextInt(5) == 0 -> leafTree(random, height * 0.75f, isNear = false)
            else -> spruce(random, height)
        }
    }

    private companion object {
        const val PORTAL_ROOF = 7.6f
        const val SLOPE_WITHIN = 32.0
        const val ROOF_RISES = 26f
        const val ROOF_WITHIN = 140.0
    }
}
