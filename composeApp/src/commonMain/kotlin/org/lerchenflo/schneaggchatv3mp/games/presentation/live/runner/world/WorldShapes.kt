package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world

import androidx.compose.ui.graphics.Color
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.BLOCK_HEIGHT
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.HIGH_BAR_TOP
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.LANES
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.LANE_WIDTH
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.LOW_HEIGHT
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.PLATFORM_HEIGHT
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.stage.MeshBuilder
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.stage.MeshShape
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.stage.Point3
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.stage.meshShape
import kotlin.random.Random

// Everything stands on y = 0 and begins at z = 0, away from the viewer it goes on to -z

internal const val LANE = LANE_WIDTH.toFloat()
internal const val TRACK_HALF = LANE * LANES / 2
internal const val GROUND_LENGTH = 60f

private const val STRIP = 3f
private const val MEADOW_HALF = 90f
private const val BAR_DEPTH = 0.3f
private const val THING_WIDTH = 1.9f

internal fun groundShape(): MeshShape = meshShape {
    repeat((GROUND_LENGTH / STRIP).toInt()) { strip ->
        val near = -strip * STRIP
        val isDark = strip % 2 == 1
        floor(-MEADOW_HALF, -TRACK_HALF, near, if (isDark) WorldColors.darkGrass else WorldColors.grass)
        floor(TRACK_HALF, MEADOW_HALF, near, if (isDark) WorldColors.darkGrass else WorldColors.grass)
        floor(-TRACK_HALF, TRACK_HALF, near, if (isDark) WorldColors.darkRoad else WorldColors.road)
        for (line in 1 until LANES) box(Point3(-TRACK_HALF + line * LANE, 0f, near - STRIP * 0.3f), 0.12f, 0.03f, STRIP / 2, WorldColors.roadLine)
    }
    for (side in listOf(-1f, 1f)) box(Point3(side * (TRACK_HALF + 0.15f), 0f, -GROUND_LENGTH / 2), 0.3f, 0.22f, GROUND_LENGTH, WorldColors.curb)
}

private fun MeshBuilder.floor(left: Float, right: Float, near: Float, color: Color) {
    val far = near - STRIP
    quad(Point3(left, 0f, near), Point3(right, 0f, near), Point3(right, 0f, far), Point3(left, 0f, far), color)
}

/** Firs, houses and a fence on both sides, as long as a piece of ground. */
internal fun meadowShape(random: Random): MeshShape = meshShape {
    fun beside(from: Float, to: Float) = Point3(
        x = (if (random.nextBoolean()) 1 else -1) * (from + random.nextFloat() * (to - from)),
        y = 0f,
        z = -random.nextFloat() * GROUND_LENGTH,
    )
    repeat(26) { fir(at = beside(8.5f, 42f), size = 0.8f + random.nextFloat() * 0.9f, color = WorldColors.firs.random(random)) }
    repeat(3) { house(at = beside(12f, 22f)) }
    for (side in listOf(-1f, 1f)) fence(x = side * (TRACK_HALF + 1.1f))
}

private fun MeshBuilder.fir(at: Point3, size: Float, color: Color) {
    tube(at, at + Point3(0f, 1.2f * size, 0f), 0.22f * size, 0.16f * size, WorldColors.trunk)
    repeat(3) { tier ->
        val bottom = at + Point3(0f, (0.9f + tier) * size, 0f)
        tube(bottom, bottom + Point3(0f, 1.7f * size, 0f), (1.6f - tier * 0.4f) * size, 0f, color, sides = 9)
    }
}

private fun MeshBuilder.house(at: Point3) {
    box(at, 5f, 3.2f, 6f, WorldColors.wall)
    box(at + Point3(0f, 3.2f, 0f), 6f, 0.2f, 7f, WorldColors.roofEdge)
    val ridge = 2.2f
    val eaves = at + Point3(0f, 3.4f, 0f)
    quad(eaves + Point3(-3f, 0f, 3.5f), eaves + Point3(0f, ridge, 3.5f), eaves + Point3(0f, ridge, -3.5f), eaves + Point3(-3f, 0f, -3.5f), WorldColors.roof)
    quad(eaves + Point3(3f, 0f, -3.5f), eaves + Point3(0f, ridge, -3.5f), eaves + Point3(0f, ridge, 3.5f), eaves + Point3(3f, 0f, 3.5f), WorldColors.roof)
    for (column in -1..1) box(at + Point3(column * 1.5f, 1.2f, 3.02f), 0.8f, 1f, 0.06f, WorldColors.window, glow = 0.25f)
}

private fun MeshBuilder.fence(x: Float) = repeat((GROUND_LENGTH / STRIP).toInt()) { post ->
    val at = Point3(x, 0f, -post * STRIP)
    box(at, 0.14f, 0.9f, 0.14f, WorldColors.fencePost)
    box(at + Point3(0f, 0.55f, -STRIP / 2), 0.07f, 0.14f, STRIP, WorldColors.fence)
}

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
    stripes(bottom = top * 0.48f, height = top * 0.52f, count = 4, first = WorldColors.gateYellow, second = WorldColors.gateBlack)
}

private fun MeshBuilder.stripes(bottom: Float, height: Float, count: Int, first: Color, second: Color) {
    val width = THING_WIDTH / count
    repeat(count) { stripe ->
        val x = -THING_WIDTH / 2 + width * (stripe + 0.5f)
        box(Point3(x, bottom, -0.5f), width, height, BAR_DEPTH, if (stripe % 2 == 0) first else second, glow = 0.12f)
    }
}

/** To dodge. One meter long, longer ones are stretched. */
internal fun crateShape(): MeshShape = meshShape {
    val height = BLOCK_HEIGHT.toFloat()
    box(Point3(0f, 0f, -0.5f), THING_WIDTH, height, 1f, WorldColors.crate, topColor = WorldColors.crateTop)
    for (band in listOf(0.15f, 0.75f)) box(Point3(0f, height * band, -0.5f), THING_WIDTH + 0.06f, 0.2f, 1.04f, WorldColors.crateBand)
}

/** To run on. One meter long, longer ones are stretched. */
internal fun wagonShape(): MeshShape = meshShape {
    val top = PLATFORM_HEIGHT.toFloat()
    box(Point3(0f, 0f, -0.5f), 1.6f, 0.35f, 1f, WorldColors.wagonBase)
    box(Point3(0f, 0.35f, -0.5f), 2f, top - 0.35f, 1f, WorldColors.wagon, topColor = WorldColors.wagonRoof)
    box(Point3(0f, 1.5f, -0.5f), 2.04f, 0.16f, 1f, WorldColors.wagonStripe)
}

internal fun wagonFaceShape(): MeshShape = meshShape {
    box(Point3(0f, 1.25f, 0.02f), 1.5f, 0.75f, 0.06f, WorldColors.wagonBase)
    for (x in listOf(-0.65f, 0.65f)) ellipsoid(Point3(x, 0.8f, 0.04f), Point3(0.17f, 0.17f, 0.07f), WorldColors.window, glow = 1f)
}

internal fun rampShape(length: Float): MeshShape = meshShape {
    val top = PLATFORM_HEIGHT.toFloat()
    val half = THING_WIDTH / 2
    val nearLeft = Point3(-half, 0f, 0f)
    val nearRight = Point3(half, 0f, 0f)
    val topLeft = Point3(-half, top, -length)
    val topRight = Point3(half, top, -length)
    val farLeft = Point3(-half, 0f, -length)
    val farRight = Point3(half, 0f, -length)
    quad(nearLeft, nearRight, topRight, topLeft, WorldColors.ramp)
    quad(nearRight, farRight, topRight, topRight, WorldColors.crateBand)
    quad(farLeft, nearLeft, topLeft, topLeft, WorldColors.crateBand)
    repeat(3) { arrow ->
        val share = 0.2f + arrow * 0.25f
        fun onRamp(x: Float, at: Float) = Point3(x, top * at + 0.02f, -length * at)
        quad(onRamp(-0.6f, share), onRamp(0f, share + 0.09f), onRamp(0f, share + 0.15f), onRamp(-0.6f, share + 0.06f), WorldColors.rampArrow)
        quad(onRamp(0f, share + 0.09f), onRamp(0.6f, share), onRamp(0.6f, share + 0.06f), onRamp(0f, share + 0.15f), WorldColors.rampArrow)
    }
}

internal fun coinShape(): MeshShape = meshShape {
    tube(Point3(0f, 0f, -0.06f), Point3(0f, 0f, 0.06f), 0.36f, 0.36f, WorldColors.coin, sides = 20, glow = 0.12f)
    tube(Point3(0f, 0f, -0.075f), Point3(0f, 0f, 0.075f), 0.25f, 0.25f, WorldColors.coinMiddle, sides = 20, glow = 0.12f)
}

internal fun slimeShape(): MeshShape = meshShape {
    ellipsoid(Point3(0f, 0f, -0.75f), Point3(0.95f, 0.09f, 0.75f), WorldColors.slime)
    ellipsoid(Point3(-0.3f, 0.05f, -0.6f), Point3(0.28f, 0.07f, 0.2f), WorldColors.slimeShine)
    ellipsoid(Point3(0.4f, 0.04f, -1f), Point3(0.18f, 0.07f, 0.14f), WorldColors.slimeShine)
}

/** Points down at whom a push would hit. */
internal fun targetShape(): MeshShape = meshShape {
    tube(Point3(0f, 0f, 0f), Point3(0f, 0.45f, 0f), 0f, 0.32f, WorldColors.target, sides = 4, glow = 0.8f)
}
