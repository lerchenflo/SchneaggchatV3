package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world

import androidx.compose.ui.graphics.Color
import kotlin.math.abs
import kotlin.math.sign
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.BLOCK_HEIGHT
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.HIGH_BAR_TOP
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.LANES
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.LANE_WIDTH
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.LOW_HEIGHT
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.PLATFORM_HEIGHT
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.MeshBuilder
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.MeshShape
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Point3
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.meshShape
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// Everything stands on y = 0 and begins at z = 0, away from the viewer it goes on to -z

internal const val LANE = LANE_WIDTH.toFloat()

/** Of a track with [LANES] lanes. The world is built for that one, see [forLanes]. */
internal const val TRACK_HALF = LANE * LANES / 2

/** The same with a wider or narrower track: whatever stands beside it moves, and what lies on it or leads over it is stretched. */
internal fun MeshShape.forLanes(lanes: Int): MeshShape {
    if (lanes == LANES) return this
    val stretch = lanes.toFloat() / LANES
    val aside = TRACK_HALF * (stretch - 1)
    val moved = positions.copyOf()
    for (corner in 0 until cornerCount) {
        val x = positions[corner * 3]
        moved[corner * 3] = if (abs(x) < TRACK_HALF) x * stretch else x + sign(x) * aside
    }
    return MeshShape(moved, normals, colors, indices)
}

private const val BAR_DEPTH = 0.3f
private const val RING_SIDES = 32
private const val RING_HEIGHT = 0.06f
private const val WIND_LENGTH = 7f
private const val SWIRL_TURNS = 1.8f
private const val THING_WIDTH = 1.9f

/** Closely over a snail in its shell. */
private const val HIGH_BAR_BOTTOM = 1.35f

/** To jump over. */
internal fun lowBarShape(): MeshShape = meshShape {
    val height = LOW_HEIGHT.toFloat()
    for (side in listOf(-1f, 1f)) box(Point3(side * 0.75f, 0f, -0.5f), 0.14f, height * 0.9f, 0.5f, WorldColors.gateBlack)
    stripes(bottom = height * 0.5f, height = height * 0.5f, count = 5, first = WorldColors.barRed, second = WorldColors.barWhite)
}

/** To duck under. */
internal fun highBarShape(): MeshShape = meshShape {
    val top = HIGH_BAR_TOP.toFloat()
    for (side in listOf(-1f, 1f)) box(Point3(side * (THING_WIDTH / 2), 0f, -0.5f), 0.14f, top, 0.14f, WorldColors.gateBlack)
    val low = HIGH_BAR_BOTTOM + 0.8f
    val high = top - 0.45f
    stripes(bottom = HIGH_BAR_BOTTOM, height = low - HIGH_BAR_BOTTOM, count = 4, first = WorldColors.gateYellow, second = WorldColors.gateBlack)
    stripes(bottom = high, height = top - high, count = 4, first = WorldColors.gateYellow, second = WorldColors.gateBlack)
    // Open between the two, or nobody would see what comes behind it
    for (side in listOf(-1f, 1f)) tube(Point3(side * THING_WIDTH / 2, high, -0.5f), Point3(0f, low, -0.5f), 0.045f, 0.045f, WorldColors.gateBlack, sides = 6)
}

private fun MeshBuilder.stripes(bottom: Float, height: Float, count: Int, first: Color, second: Color) {
    val width = THING_WIDTH / count
    repeat(count) { stripe ->
        val x = -THING_WIDTH / 2 + width * (stripe + 0.5f)
        box(Point3(x, bottom, -0.5f), width, height, BAR_DEPTH, if (stripe % 2 == 0) first else second, glow = 0.12f)
    }
}

/** Two on top of each other, to dodge. One meter long, longer ones are stretched. */
internal fun crateShape(): MeshShape = meshShape {
    val lower = BLOCK_HEIGHT.toFloat() * 0.54f
    crate(bottom = 0f, height = lower, x = 0f, width = THING_WIDTH)
    crate(bottom = lower, height = BLOCK_HEIGHT.toFloat() - lower, x = 0.06f, width = THING_WIDTH - 0.24f)
}

private fun MeshBuilder.crate(bottom: Float, height: Float, x: Float, width: Float) {
    box(Point3(x, bottom, -0.5f), width, height, 1f, WorldColors.crate, topColor = WorldColors.crateTop)
    for (band in listOf(0.12f, 0.74f)) box(Point3(x, bottom + height * band, -0.5f), width + 0.06f, 0.2f, 1.04f, WorldColors.crateBand)
}

internal fun rampShape(length: Float): MeshShape = meshShape {
    val top = PLATFORM_HEIGHT.toFloat()
    val half = THING_WIDTH / 2
    val nearLeft = Point3(-half, 0f, 0f)
    val nearRight = Point3(half, 0f, 0f)
    val topLeft = Point3(-half, top, -length)
    val topRight = Point3(half, top, -length)
    quad(nearLeft, nearRight, topRight, topLeft, WorldColors.ramp)
    for (side in listOf(-1f, 1f)) {
        // A beam along the slope, higher towards the top, and the posts that carry it
        val out = side * (half + 0.02f)
        val beam = listOf(Point3(out, 0f, 0f), Point3(out, top - 0.4f, -length), Point3(out, top + 0.04f, -length), Point3(out, 0.06f, 0f))
        (if (side > 0) beam else beam.reversed()).let { (a, b, c, d) -> quad(a, b, c, d, WorldColors.steel) }
        for (share in listOf(0.4f, 0.7f, 0.98f)) box(Point3(side * (half - 0.06f), 0f, -length * share), 0.14f, top * share - 0.05f, 0.14f, WorldColors.steel)
    }
    for (share in listOf(0.7f, 0.98f)) box(Point3(0f, top * share * 0.45f, -length * share), 2 * half, 0.1f, 0.1f, WorldColors.steel)
    repeat(3) { arrow ->
        val share = 0.2f + arrow * 0.25f
        fun onRamp(x: Float, at: Float) = Point3(x, top * at + 0.02f, -length * at)
        quad(onRamp(-0.6f, share), onRamp(0f, share + 0.09f), onRamp(0f, share + 0.15f), onRamp(-0.6f, share + 0.06f), WorldColors.rampArrow)
        quad(onRamp(0f, share + 0.09f), onRamp(0.6f, share), onRamp(0.6f, share + 0.06f), onRamp(0f, share + 0.15f), WorldColors.rampArrow)
    }
}

internal fun coinShape(): MeshShape = meshShape {
    tube(Point3(0f, 0f, -0.06f), Point3(0f, 0f, 0.06f), 0.36f, 0.36f, WorldColors.coin, sides = 20, glow = 0.12f)
    tube(Point3(0f, 0f, -0.075f), Point3(0f, 0f, 0.075f), 0.27f, 0.27f, WorldColors.coinMiddle, sides = 20, glow = 0.12f)
    for (side in listOf(-1f, 1f)) swirl(side)
}

/** Like on the shell of a snail, on one side of a coin. */
private fun MeshBuilder.swirl(side: Float) {
    val steps = 18
    fun onCoin(step: Int, width: Float): Point3 {
        val angle = step * SWIRL_TURNS * 2 * PI.toFloat() / steps
        val radius = 0.03f + 0.17f * step / steps + width
        return Point3(side * radius * cos(angle), radius * sin(angle), side * 0.085f)
    }
    repeat(steps) { step ->
        quad(onCoin(step, 0f), onCoin(step, 0.05f), onCoin(step + 1, 0.05f), onCoin(step + 1, 0f), WorldColors.coinSwirl, glow = 0.12f)
    }
}

internal fun slimeShape(): MeshShape = meshShape {
    ellipsoid(Point3(0f, 0f, -0.75f), Point3(0.95f, 0.09f, 0.75f), WorldColors.slime)
    ellipsoid(Point3(-0.3f, 0.05f, -0.6f), Point3(0.28f, 0.07f, 0.2f), WorldColors.slimeShine)
    ellipsoid(Point3(0.4f, 0.04f, -1f), Point3(0.18f, 0.07f, 0.14f), WorldColors.slimeShine)
}

internal fun slimeDropShape(): MeshShape = meshShape {
    ellipsoid(Point3.Zero, Point3(0.11f, 0.11f, 0.11f), WorldColors.slime, rings = 6, sides = 8, glow = 0.1f)
}

/** Points down at somebody. */
internal fun arrowShape(color: Color): MeshShape = meshShape {
    tube(Point3(0f, 0f, 0f), Point3(0f, 0.45f, 0f), 0f, 0.32f, color, sides = 4, glow = 0.3f)
}

/** Lies around a board. */
internal fun ringShape(): MeshShape = meshShape {
    flatRing(innerRadius = 0.86f, outerRadius = 1f, WorldColors.followed, glow = 0.35f, wide = 0.72f, deep = 1.15f)
}

/** On the ground. [wide] and [deep] make it longer to one side. */
internal fun MeshBuilder.flatRing(innerRadius: Float, outerRadius: Float, color: Color, glow: Float, wide: Float = 1f, deep: Float = 1f) {
    fun onRing(side: Int, radius: Float): Point3 {
        val angle = side * 2 * PI.toFloat() / RING_SIDES
        return Point3(radius * wide * cos(angle), RING_HEIGHT, radius * deep * sin(angle))
    }
    repeat(RING_SIDES) { side ->
        quad(onRing(side + 1, innerRadius), onRing(side + 1, outerRadius), onRing(side, outerRadius), onRing(side, innerRadius), color, glow = glow)
    }
}

/** A bit of dust, or of snow. */
internal fun dustShape(): MeshShape = meshShape {
    ellipsoid(Point3.Zero, Point3(0.12f, 0.09f, 0.12f), WorldColors.dust, rings = 6, sides = 10)
}

/** Begins at zero and goes on ahead. */
internal fun windShape(): MeshShape = meshShape {
    box(Point3(0f, 0f, -WIND_LENGTH / 2), 0.05f, 0.05f, WIND_LENGTH, WorldColors.wind, glow = 0.2f)
}
