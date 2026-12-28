package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world.scenery

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world.LANE
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world.STRIP
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world.TRACK_HALF
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world.laneOf
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.MeshBuilder
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Point3
import kotlin.random.Random

/** Draws one strip of road that begins at a z and goes over all lanes. */
internal typealias RoadSurface = MeshBuilder.(near: Float, colors: GroundColors, lanes: Int, random: Random) -> Unit

/** Flat drawings lie this far over the road, so they don't flicker with it. */
private const val DRAWN_ON = 0.012f
private const val JOINT_WIDTH = 0.09f
private const val CRACKED_SHARE = 0.1f
private const val PATCHED_SHARE = 0.12f
private const val ROOTED_SHARE = 0.16f
private const val COBBLES_ACROSS = 3
private const val COBBLES_AHEAD = 4

internal fun MeshBuilder.floor(left: Float, right: Float, near: Float, far: Float, color: Color, y: Float = 0f, glow: Float = 0f) =
    quad(Point3(left, y, near), Point3(right, y, near), Point3(right, y, far), Point3(left, y, far), color, glow)

private fun leftOf(lane: Int, lanes: Int) = -TRACK_HALF + lane * laneOf(lanes)

private fun GroundColors.anyRoad(random: Random) = lerp(road, darkRoad, random.nextFloat())

/** One dark band, mended here and there. */
internal val Asphalt: RoadSurface = { near, colors, lanes, random ->
    floor(-TRACK_HALF, TRACK_HALF, near, near - STRIP, if (random.nextBoolean()) colors.road else colors.darkRoad)
    repeat(lanes) { lane ->
        val from = Point3(leftOf(lane, lanes) + laneOf(lanes) * (0.2f + random.nextFloat() * 0.4f), DRAWN_ON, near - 0.3f)
        when {
            random.nextFloat() < PATCHED_SHARE -> floor(from.x, from.x + 0.9f, from.z, from.z - 1.6f, colors.joint, y = DRAWN_ON)
            random.nextFloat() < CRACKED_SHARE -> crack(from, colors.joint, random)
        }
    }
}

internal val Cobbles: RoadSurface = { near, colors, lanes, random ->
    floor(-TRACK_HALF, TRACK_HALF, near, near - STRIP, colors.joint)
    val width = laneOf(lanes) / COBBLES_ACROSS
    val length = STRIP / COBBLES_AHEAD
    val gap = 0.035f
    repeat(COBBLES_AHEAD) { row ->
        // Every other row begins half a stone further to the side
        val shift = if (row % 2 == 0) 0f else width / 2
        repeat(lanes * COBBLES_ACROSS + row % 2) { stone ->
            val left = (-TRACK_HALF + stone * width - shift).coerceAtLeast(-TRACK_HALF)
            val right = (-TRACK_HALF + (stone + 1) * width - shift).coerceAtMost(TRACK_HALF)
            val front = near - row * length
            floor(left + gap, right - gap, front - gap, front - length + gap, colors.anyRoad(random), y = DRAWN_ON)
        }
    }
}

/** Large slabs, their joints flash past. */
internal val Concrete: RoadSurface = { near, colors, lanes, random ->
    repeat(lanes) { lane ->
        floor(leftOf(lane, lanes), leftOf(lane, lanes) + laneOf(lanes), near, near - STRIP, colors.anyRoad(random))
        if (random.nextFloat() < CRACKED_SHARE) crack(Point3(leftOf(lane, lanes) + laneOf(lanes) * 0.5f, DRAWN_ON, near - 0.2f), colors.joint, random)
    }
    floor(-TRACK_HALF, TRACK_HALF, near, near - JOINT_WIDTH, colors.joint, y = DRAWN_ON)
}

/** With the ruts of carts and roots growing across. */
internal val Earth: RoadSurface = { near, colors, lanes, random ->
    floor(-TRACK_HALF, TRACK_HALF, near, near - STRIP, colors.anyRoad(random))
    repeat(lanes) { lane ->
        for (rut in listOf(0.3f, 0.7f)) {
            val middle = leftOf(lane, lanes) + laneOf(lanes) * rut
            floor(middle - 0.13f, middle + 0.13f, near, near - STRIP, colors.darkRoad, y = DRAWN_ON)
        }
        if (random.nextFloat() < ROOTED_SHARE) root(Point3(leftOf(lane, lanes) + laneOf(lanes) * 0.1f, 0f, near - random.nextFloat() * STRIP), colors.joint, random)
    }
}

/** Freshly groomed, with the tracks of skis. */
internal val PackedSnow: RoadSurface = { near, colors, lanes, random ->
    floor(-TRACK_HALF, TRACK_HALF, near, near - STRIP, colors.anyRoad(random))
    repeat(lanes) { lane ->
        for (track in listOf(0.36f, 0.46f, 0.6f, 0.7f)) {
            val left = leftOf(lane, lanes) + laneOf(lanes) * track
            floor(left, left + 0.07f, near, near - STRIP, colors.joint, y = DRAWN_ON)
        }
    }
}

private fun MeshBuilder.crack(from: Point3, color: Color, random: Random) {
    var at = from
    repeat(4) {
        val next = at + Point3(random.nextFloat() * 0.6f - 0.3f, 0f, -0.35f - random.nextFloat() * 0.25f)
        val half = Point3(0.025f, 0f, 0f)
        quad(at - half, at + half, next + half, next - half, color)
        at = next
    }
}

private fun MeshBuilder.root(from: Point3, color: Color, random: Random) {
    var at = from
    repeat(3) { part ->
        val next = at + Point3(LANE * 0.27f, 0f, random.nextFloat() * 0.5f - 0.25f)
        tube(at, next, 0.09f - part * 0.02f, 0.07f - part * 0.02f, color, sides = 5)
        at = next
    }
}
