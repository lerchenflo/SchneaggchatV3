package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world.scenery

import androidx.compose.ui.graphics.Color
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.stage.MeshBuilder
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.stage.Point3
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world.GROUND_LENGTH
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world.STRIP
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world.STRIPS
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world.TRACK_HALF

// Used by more than one scene

/** Who runs through a gate never touches it: posts beside the road, high enough for a jump from a roof. */
internal const val GATE_HALF = TRACK_HALF + 1.2f
internal const val GATE_HEIGHT = 9f

internal val Trunk = Color(0xFF7A5230)
internal val DarkWood = Color(0xFF8A5F38)
internal val LightWood = Color(0xFFB98452)
internal val Plaster = Color(0xFFF7EFE0)
internal val LampLight = Color(0xFFFFE3A0)
internal val Iron = Color(0xFF3B4148)
internal val Snowy = Color(0xFFF7FAFE)
internal val FirGreens = listOf(Color(0xFF2E7D38), Color(0xFF388A3C), Color(0xFF43963F))
private val Reflector = Color(0xFFFF7A2F)
private val WindowLight = Color(0xFFFFD98A)
private val WindowFrame = Color(0xFFFFFFFF)

internal val BothSides = listOf(-1f, 1f)

internal class HouseLook(
    val wall: Color,
    val roof: Color,
    val shutters: Color,
    /** Rows of wooden shingles, null for plaster. */
    val shingles: Color? = null,
    val width: Float = 6f,
    val floors: Int = 2,
    val depth: Float = 7f,
    val hasBalcony: Boolean = false,
)

private const val FLOOR_HEIGHT = 2.7f
private const val POST_DISTANCE = 7.5f
private const val RIDGE_SHARE = 0.42f

/** The gable with door and windows looks towards the viewer. */
internal fun MeshBuilder.house(look: HouseLook) {
    val height = look.floors * FLOOR_HEIGHT
    val front = look.depth / 2
    box(Point3.Zero, look.width, height, look.depth, look.wall)
    look.shingles?.let { color ->
        repeat(look.floors * 4) { row -> box(Point3(0f, 0.55f + row * FLOOR_HEIGHT / 4, 0f), look.width + 0.08f, 0.09f, look.depth + 0.08f, color) }
    }
    gable(look, height)
    val columns = (look.width / 2.2f).toInt()
    repeat(look.floors) { floor ->
        repeat(columns) { column ->
            val x = (column - (columns - 1) / 2f) * 2f
            val at = Point3(x, floor * FLOOR_HEIGHT + 1f, front)
            if (floor == 0 && column == columns / 2) door(Point3(x, 0f, front)) else window(at, look.shutters)
        }
    }
    if (look.hasBalcony) balcony(Point3(0f, FLOOR_HEIGHT, front), look.width * 0.86f)
}

private fun MeshBuilder.gable(look: HouseLook, height: Float) {
    val half = look.width / 2
    val ridge = look.width * RIDGE_SHARE
    val front = look.depth / 2
    for (side in BothSides) quad(
        Point3(-half * side, height, front * side), Point3(half * side, height, front * side),
        Point3(0f, height + ridge, front * side), Point3(0f, height + ridge, front * side), look.wall,
    )
    val over = 0.55f
    val slope = ridge / half
    val eave = Point3(half + over, height - over * slope, front + over)
    val top = Point3(0f, height + ridge, front + over)
    for (side in BothSides) {
        fun corner(point: Point3, z: Float, lift: Float) = Point3(point.x * side, point.y + lift, z * point.z)
        val lifted = 0.24f
        val near = if (side > 0) 1f else -1f
        quad(corner(eave, near, lifted), corner(eave, -near, lifted), corner(top, -near, lifted), corner(top, near, lifted), look.roof)
        quad(corner(top, near, 0f), corner(top, -near, 0f), corner(eave, -near, 0f), corner(eave, near, 0f), DarkWood)
        quad(corner(eave, near, 0f), corner(eave, -near, 0f), corner(eave, -near, lifted), corner(eave, near, lifted), DarkWood)
        for (end in BothSides) {
            val bottom = if (side * end > 0) listOf(eave, top) else listOf(top, eave)
            quad(corner(bottom[1], end, 0f), corner(bottom[0], end, 0f), corner(bottom[0], end, lifted), corner(bottom[1], end, lifted), DarkWood)
        }
    }
}

private fun MeshBuilder.window(at: Point3, shutters: Color) {
    box(at + Point3(0f, -0.06f, 0f), 0.92f, 1.22f, 0.1f, WindowFrame)
    box(at, 0.74f, 1.06f, 0.16f, WindowLight, glow = 0.18f)
    for (side in BothSides) box(at + Point3(side * 0.68f, -0.04f, 0f), 0.36f, 1.16f, 0.14f, shutters)
}

private fun MeshBuilder.door(at: Point3) {
    box(at, 1.2f, 2.1f, 0.14f, DarkWood)
    box(at + Point3(0f, 1.3f, 0f), 0.6f, 0.5f, 0.2f, WindowLight, glow = 0.18f)
}

private fun MeshBuilder.balcony(at: Point3, width: Float) {
    box(at + Point3(0f, 0f, 0.6f), width, 0.14f, 1.2f, DarkWood)
    box(at + Point3(0f, 0.14f, 1.15f), width, 0.75f, 0.1f, LightWood)
    repeat((width / 0.42f).toInt()) { flower ->
        val x = -width / 2 + 0.25f + flower * 0.42f
        ellipsoid(at + Point3(x, 0.95f, 1.2f), Point3(0.2f, 0.16f, 0.18f), Blossoms[flower % 2], rings = 3, sides = 6, glow = 0.05f)
    }
}

internal val Blossoms = listOf(Color(0xFFE8456B), Color(0xFFFFF3F0), Color(0xFFFFD23F), Color(0xFF8F6BE0))

/** About 1.6 wide to every side and 4.6 high. */
internal fun MeshBuilder.fir(color: Color, snow: Color? = null) {
    tube(Point3.Zero, Point3(0f, 1.2f, 0f), 0.22f, 0.16f, Trunk, sides = 6)
    repeat(3) { tier ->
        val bottom = Point3(0f, 0.9f + tier, 0f)
        val radius = 1.6f - tier * 0.4f
        tube(bottom, bottom + Point3(0f, 1.7f, 0f), radius, 0f, color, sides = 9)
        if (snow != null) tube(bottom + Point3(0f, 0.66f, 0f), bottom + Point3(0f, 1.76f, 0f), radius * 0.68f, 0f, snow, sides = 9)
    }
}

/** At the edge of the road: near and always equally far apart, so they show how fast it goes. */
internal fun MeshBuilder.roadPosts() = repeat((GROUND_LENGTH / POST_DISTANCE).toInt()) { number ->
    for (side in BothSides) {
        val foot = Point3(side * (TRACK_HALF + 0.55f), 0f, -(number + 0.5f) * POST_DISTANCE)
        box(foot, 0.16f, 0.95f, 0.1f, Plaster)
        box(foot + Point3(0f, 0.62f, 0f), 0.17f, 0.2f, 0.11f, Iron)
        box(foot + Point3(0f, 0.66f, 0.06f), 0.09f, 0.12f, 0.02f, Reflector, glow = 0.6f)
    }
}

/** A long thing beside the road. In pieces, since only corners follow the bent world. */
internal fun MeshBuilder.alongRoad(x: Float, y: Float, width: Float, height: Float, color: Color) = repeat(STRIPS) { number ->
    box(Point3(x, y, -(number + 0.5f) * STRIP), width, height, STRIP, color)
}

internal fun MeshBuilder.fence(x: Float, post: Color = DarkWood, rail: Color = LightWood) = repeat(STRIPS) { number ->
    val at = Point3(x, 0f, -number * STRIP)
    box(at, 0.14f, 0.9f, 0.14f, post)
    for (height in listOf(0.35f, 0.65f)) box(at + Point3(0f, height, -STRIP / 2), 0.07f, 0.12f, STRIP, rail)
}

internal fun MeshBuilder.flower(at: Point3, color: Color, stalk: Color) {
    val top = at + Point3(0f, 0.38f, 0f)
    tube(at, top, 0.025f, 0.02f, stalk, sides = 4)
    ellipsoid(top, Point3(0.13f, 0.08f, 0.13f), color, rings = 3, sides = 6, glow = 0.05f)
}

internal fun besideFence(roadside: Roadside): Point3 =
    Point3(roadside.side() * (TRACK_HALF + roadside.between(0.5f, 2.7f)), 0f, -roadside.between(0f, GROUND_LENGTH))
