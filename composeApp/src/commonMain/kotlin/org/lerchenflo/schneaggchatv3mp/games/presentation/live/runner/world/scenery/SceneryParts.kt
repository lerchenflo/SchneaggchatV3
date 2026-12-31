package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world.scenery

import androidx.compose.ui.graphics.Color
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world.GROUND_LENGTH
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world.STRIP
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world.STRIPS
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world.TRACK_HALF
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.scenery.BothSides
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.scenery.SceneryMarks
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.scenery.SceneryStyle
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.MeshBuilder
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Point3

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
internal val FirGreens = listOf(Color(0xFF2E7D38), Color(0xFF388A3C), Color(0xFF43963F))
private val Reflector = Color(0xFFFF7A2F)

/** Bright and simple. The material of the stage takes the marks as how much a surface glows. */
internal val RunnerStyle = SceneryStyle(
    trunk = Trunk, darkWood = DarkWood, lightWood = LightWood, plaster = Plaster, iron = Iron, stone = Color(0xFF8A8279), tire = Color(0xFF2B2E33),
    hay = Color(0xFFE2C15F), hayEnd = Color(0xFFF0D788), brass = Color(0xFFF0C14B), pane = Color(0xFFFFD98A), lamp = LampLight,
    marks = SceneryMarks(leaves = 0f, petals = 0.05f, brass = 0.1f, water = 0.1f, pane = 0.18f, lamp = 0.6f),
)

private const val POST_DISTANCE = 7.5f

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

internal fun besideFence(roadside: Roadside): Point3 =
    Point3(roadside.side() * (TRACK_HALF + roadside.between(0.5f, 2.7f)), 0f, -roadside.between(0f, GROUND_LENGTH))
