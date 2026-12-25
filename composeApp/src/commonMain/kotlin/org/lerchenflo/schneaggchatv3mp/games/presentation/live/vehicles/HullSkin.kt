package org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles

import androidx.compose.ui.graphics.Color
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Finish
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.MeshBuilder
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Point3
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/** How far towards the middle the rows of a lid lie. */
private val LidRows = listOf(0.03f, 0.08f, 0.2f, 0.45f, 0.75f, 1f)
private val ArchSteps = listOf(1.002f, 0.998f, 0.985f, 0.95f, 0.89f, 0.8f, 0.68f, 0.52f, 0.35f, 0.17f, 0f)
private val SimpleArchSteps = listOf(1.002f, 0.99f, 0.8f, 0.45f)
private const val PATCH_CORNERS = 7f
private const val PATCH_LIFT = 0.008f
private const val SIMPLE_LIFT = 2.5f

/** Around a hull and over its top. [startAt]: the share where the skin begins, higher over a wheel. */
internal fun MeshBuilder.hullSkin(
    hull: Hull,
    /** From 0 to 1, for both sides. */
    ways: List<Float>,
    shares: List<Float>,
    crown: Float,
    color: (Point3) -> Color,
    startAt: (way: Float) -> Float = { 0f },
) {
    val around = ways + ways.drop(1).dropLast(1).asReversed().map { 2f - it }
    val lid = LidRows.thinnedFor(hull.detail)
    val starts = around.map { startAt(if (it > 1f) 2f - it else it) }
    skin(columns = around.size, rows = shares.size + lid.size, isClosed = true, glow = Finish.PAINT.mark, color = color) { column, row ->
        val way = around[column]
        if (row < shares.size) hull.at(way, starts[column] + (1f - starts[column]) * shares[row]) else hull.lid(way, lid[row - shares.size], crown)
    }
}

/** Closely spread over the arches of the wheels, where the skin has to be cut exactly. */
internal fun Hull.waysOver(axles: List<Float>, arch: Float): List<Float> =
    axles.flatMap { axle -> (if (detail == Detail.FULL) ArchSteps else SimpleArchSteps).flatMap { listOf(wayAlong(axle - it * arch), wayAlong(axle + it * arch)) } }

/** The share where the skin begins so that the wheels stay free. */
internal fun Hull.startOver(way: Float, axles: List<Float>, wheelRadius: Float, arch: Float): Float {
    val place = at(way, 0.3f)
    if (abs(place.x) < abs(at(0.5f, 0.3f).x) * 0.7f) return 0f
    val away = axles.minOf { abs(place.z - it) }
    return if (away < arch) shareAt(place.z, wheelRadius + sqrt(arch * arch - away * away)).coerceAtLeast(0f) else 0f
}

/** From the upper edge ([inwards] 0) to the middle line (1). */
private fun Hull.lid(way: Float, inwards: Float, crown: Float): Point3 {
    val rim = at(way, 1f)
    val margin = minOf(abs(at(0.5f, 1f).x) * 0.6f, (rear(1f) - front(1f)) * 0.3f)
    val middle = rim.z.coerceIn(front(1f) + margin, rear(1f) - margin)
    val z = rim.z + (middle - rim.z) * inwards
    return Point3(rim.x * (1f - inwards), heightAt(z, 1f) + crown * (1f - (1f - inwards) * (1f - inwards)), z)
}

/** Something flat with round corners that lies on a hull: a window, a lamp, a gap. */
internal fun MeshBuilder.patch(
    hull: Hull,
    ways: ClosedFloatingPointRange<Float>,
    shares: ClosedFloatingPointRange<Float>,
    finish: Finish,
    color: Color,
    lift: Float = PATCH_LIFT,
    columns: Int = 12,
    rows: Int = 5,
    corners: Float = PATCH_CORNERS,
) {
    val isSimple = hull.detail == Detail.SIMPLE
    val steps = if (isSimple) (columns / 3).coerceIn(4, 10) else columns
    val levels = if (isSimple) (rows / 4).coerceAtLeast(2) else rows
    // The simple skin below is less exact
    val height = if (isSimple) lift * SIMPLE_LIFT else lift
    skin(steps, levels, glow = finish.mark, color = { color }) { column, row ->
        // Closer together at the ends, where the corners are
        val across = sin(PI.toFloat() * (column / (steps - 1f) - 0.5f))
        val upwards = (row / (levels - 1f) * 2 - 1) * (1f - abs(across).pow(corners)).coerceAtLeast(0f).pow(1 / corners)
        hull.above(
            way = ways.start + (ways.endInclusive - ways.start) * (across + 1) / 2,
            share = shares.start + (shares.endInclusive - shares.start) * (upwards + 1) / 2,
            lift = height,
        )
    }
}

/** The same on the left and on the right side. */
internal fun MeshBuilder.patches(
    hull: Hull,
    ways: ClosedFloatingPointRange<Float>,
    shares: ClosedFloatingPointRange<Float>,
    finish: Finish,
    color: Color,
    lift: Float = PATCH_LIFT,
    columns: Int = 12,
    rows: Int = 5,
    corners: Float = PATCH_CORNERS,
) {
    patch(hull, ways, shares, finish, color, lift, columns, rows, corners)
    patch(hull, -ways.endInclusive..-ways.start, shares, if (finish == Finish.LEFT_INDICATOR) Finish.RIGHT_INDICATOR else finish, color, lift, columns, rows, corners)
}

/** From [half] on the one side over the middle of the front to the other side. */
internal fun acrossFront(half: Float) = -half..half

/** The same at the rear, [from] is on the left side. */
internal fun acrossRear(from: Float) = from..2f - from

internal fun between(one: Float, other: Float) = min(one, other)..max(one, other)
