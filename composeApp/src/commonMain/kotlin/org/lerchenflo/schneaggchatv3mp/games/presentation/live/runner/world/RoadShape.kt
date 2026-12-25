package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.LANES
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.stage.MeshBuilder
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.stage.MeshShape
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.stage.Point3
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.stage.meshShape
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

internal const val GROUND_LENGTH = 60f

/** One row of slabs. */
internal const val STRIP = 3f
internal const val STRIPS = (GROUND_LENGTH / STRIP).toInt()

private const val MEADOW_HALF = 90f
private const val CURB_WIDTH = 0.3f
private const val JOINT_WIDTH = 0.09f

/** Flat drawings lie this far over the road, so they don't flicker with it. */
private const val DRAWN_ON = 0.012f
private const val CRACKED_SHARE = 0.14f
private const val PEBBLES = 60
private const val STONES = 16
private const val TUFTS = 70

/** The road of slabs with the meadow on both sides. Everything small on it is there to feel the speed. */
internal fun groundShape(random: Random): MeshShape = meshShape {
    repeat(STRIPS) { strip ->
        val near = -strip * STRIP
        val grass = if (strip % 2 == 1) WorldColors.darkGrass else WorldColors.grass
        floor(-MEADOW_HALF, -TRACK_HALF, near, near - STRIP, grass)
        floor(TRACK_HALF, MEADOW_HALF, near, near - STRIP, grass)
        repeat(LANES) { lane -> slab(left = -TRACK_HALF + lane * LANE, near, random) }
        floor(-TRACK_HALF, TRACK_HALF, near, near - JOINT_WIDTH, WorldColors.roadJoint, y = DRAWN_ON)
        for (line in 1 until LANES) box(Point3(-TRACK_HALF + line * LANE, 0f, near - STRIP * 0.4f), 0.12f, 0.03f, STRIP / 2, WorldColors.roadLine)
        curbs(near)
    }
    repeat(PEBBLES) { stone(onRoad(random), size = 0.03f + random.nextFloat() * 0.04f, random) }
    repeat(STONES) { stone(besideRoad(random, upTo = 5f), size = 0.12f + random.nextFloat() * 0.25f, random) }
    repeat(TUFTS) { tuft(besideRoad(random, upTo = 2.5f), random) }
}

private fun MeshBuilder.floor(left: Float, right: Float, near: Float, far: Float, color: Color, y: Float = 0f) =
    quad(Point3(left, y, near), Point3(right, y, near), Point3(right, y, far), Point3(left, y, far), color)

private fun MeshBuilder.slab(left: Float, near: Float, random: Random) {
    floor(left, left + LANE, near, near - STRIP, lerp(WorldColors.road, WorldColors.darkRoad, random.nextFloat()))
    if (random.nextFloat() < CRACKED_SHARE) crack(from = Point3(left + LANE * (0.2f + random.nextFloat() * 0.6f), DRAWN_ON, near - 0.2f), random)
}

private fun MeshBuilder.crack(from: Point3, random: Random) {
    var at = from
    repeat(4) {
        val next = at + Point3(random.nextFloat() * 0.6f - 0.3f, 0f, -0.35f - random.nextFloat() * 0.25f)
        val half = Point3(0.025f, 0f, 0f)
        quad(at - half, at + half, next + half, next - half, WorldColors.roadJoint)
        at = next
    }
}

private fun MeshBuilder.curbs(near: Float) = repeat(2) { half ->
    val middle = near - STRIP * (0.25f + half * 0.5f)
    val color = if (half == 0) WorldColors.curb else WorldColors.darkCurb
    for (side in listOf(-1f, 1f)) box(Point3(side * (TRACK_HALF + CURB_WIDTH / 2), 0f, middle), CURB_WIDTH, 0.22f, STRIP / 2, color)
}

private fun onRoad(random: Random) = Point3((random.nextFloat() * 2 - 1) * TRACK_HALF, 0f, -random.nextFloat() * GROUND_LENGTH)

private fun besideRoad(random: Random, upTo: Float): Point3 {
    val side = if (random.nextBoolean()) 1 else -1
    return Point3(side * (TRACK_HALF + CURB_WIDTH + 0.1f + random.nextFloat() * upTo), 0f, -random.nextFloat() * GROUND_LENGTH)
}

private fun MeshBuilder.stone(at: Point3, size: Float, random: Random) =
    ellipsoid(at, Point3(size, size * 0.6f, size * (0.8f + random.nextFloat() * 0.6f)), WorldColors.stone, rings = 4, sides = 7)

private fun MeshBuilder.tuft(at: Point3, random: Random) = repeat(3) { blade ->
    val angle = blade * 2.1f + random.nextFloat()
    val lean = Point3(cos(angle) * 0.14f, 0.3f + random.nextFloat() * 0.25f, sin(angle) * 0.14f)
    tube(at, at + lean, 0.05f, 0f, WorldColors.tuft, sides = 4)
}
