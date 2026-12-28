package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world

import androidx.compose.ui.graphics.Color
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.LANES
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world.scenery.GroundColors
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world.scenery.Land
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world.scenery.TUNNEL_HALF
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world.scenery.floor
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.MeshBuilder
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.MeshShape
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Point3
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.meshShape
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

internal const val GROUND_LENGTH = 60f

/** One row of slabs. */
internal const val STRIP = 3f
internal const val STRIPS = (GROUND_LENGTH / STRIP).toInt()

/** Where the land bends, from the road outwards. */
private val LandColumns = listOf(TRACK_HALF, 13f, 18f, 24f, 31f, 39f, 50f, 68f, 95f)
private const val CURB_WIDTH = 0.3f
private const val PEBBLES = 60
private const val STONES = 16
private const val TUFTS = 70

/** The width of one of so many [lanes] while the track is still built for [LANES] of them, see [forLanes]. */
internal fun laneOf(lanes: Int): Float = TRACK_HALF * 2 / lanes

/** The road with [land] on both sides, or up to the walls. Everything small on it is there to feel the speed. */
internal fun groundShape(colors: GroundColors, land: Land?, lanes: Int, random: Random): MeshShape = meshShape {
    repeat(STRIPS) { strip ->
        val near = -strip * STRIP
        val landColor = if (strip % 2 == 1) colors.darkLand else colors.land
        if (land != null) landStrip(land, near, landColor) else floorToWalls(near, landColor)
        colors.surface(this, near, colors, lanes, random)
        for (line in 1 until lanes) box(Point3(-TRACK_HALF + line * laneOf(lanes), 0f, near - STRIP * 0.4f), 0.16f, 0.03f, STRIP * 0.55f, colors.line, glow = colors.lineGlow)
        curbs(near, colors)
    }
    repeat(PEBBLES) { stone(onRoad(random), size = 0.03f + random.nextFloat() * 0.04f, colors.stone, random) }
    if (land != null) repeat(STONES) { stone(besideRoad(random, upTo = 5f), size = 0.12f + random.nextFloat() * 0.25f, colors.stone, random) }
    if (colors.tuft != null) repeat(TUFTS) { tuft(besideRoad(random, upTo = 2.5f), colors.tuft, random) }
}

private fun MeshBuilder.landStrip(land: Land, near: Float, color: Color) = LandColumns.zipWithNext().forEach { (inner, outer) ->
    val far = near - STRIP
    quad(land.pointAt(inner, near), land.pointAt(outer, near), land.pointAt(outer, far), land.pointAt(inner, far), color)
    quad(land.pointAt(-outer, near), land.pointAt(-inner, near), land.pointAt(-inner, far), land.pointAt(-outer, far), color)
}

private fun MeshBuilder.floorToWalls(near: Float, color: Color) {
    floor(-TUNNEL_HALF, -TRACK_HALF, near, near - STRIP, color)
    floor(TRACK_HALF, TUNNEL_HALF, near, near - STRIP, color)
}

private fun MeshBuilder.curbs(near: Float, colors: GroundColors) = repeat(2) { half ->
    val middle = near - STRIP * (0.25f + half * 0.5f)
    val color = if (half == 0) colors.curb else colors.darkCurb
    for (side in listOf(-1f, 1f)) box(Point3(side * (TRACK_HALF + CURB_WIDTH / 2), 0f, middle), CURB_WIDTH, 0.22f, STRIP / 2, color)
}

private fun onRoad(random: Random) = Point3((random.nextFloat() * 2 - 1) * TRACK_HALF, 0f, -random.nextFloat() * GROUND_LENGTH)

private fun besideRoad(random: Random, upTo: Float): Point3 {
    val side = if (random.nextBoolean()) 1 else -1
    return Point3(side * (TRACK_HALF + CURB_WIDTH + 0.1f + random.nextFloat() * upTo), 0f, -random.nextFloat() * GROUND_LENGTH)
}

private fun MeshBuilder.stone(at: Point3, size: Float, color: Color, random: Random) =
    ellipsoid(at, Point3(size, size * 0.6f, size * (0.8f + random.nextFloat() * 0.6f)), color, rings = 4, sides = 7)

private fun MeshBuilder.tuft(at: Point3, color: Color, random: Random) = repeat(3) { blade ->
    val angle = blade * 2.1f + random.nextFloat()
    val lean = Point3(cos(angle) * 0.14f, 0.3f + random.nextFloat() * 0.25f, sin(angle) * 0.14f)
    tube(at, at + lean, 0.05f, 0f, color, sides = 4)
}
