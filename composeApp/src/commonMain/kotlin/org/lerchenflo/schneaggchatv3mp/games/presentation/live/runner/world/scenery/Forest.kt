package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world.scenery

import androidx.compose.ui.graphics.Color
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world.GROUND_LENGTH
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world.TRACK_HALF
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.scenery.BothSides
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.scenery.CutWood
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.scenery.Moss
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.scenery.fern
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.scenery.fir
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.scenery.giantFir
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.scenery.logPile
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.scenery.mushroom
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.scenery.stump
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.scenery.tallFir
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.LightColor
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.MeshBuilder
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Point3
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.StageMood
import kotlin.math.sin

/** Tall firs close together, mushrooms and piles of logs. Greenish light. */
internal val Forest = SceneLook(
    mood = StageMood(
        sun = LightColor(Color(0xFFFFF4D6), 3.3f),
        ambient = LightColor(Color(0xFFC6E4D2), 1.05f),
        ground = LightColor(Color(0xFF5F7F45), 0.5f),
        zenith = LightColor(Color(0xFF58A5C4)),
        horizon = LightColor(Color(0xFFCBE6C0)),
        mountains = LightColor(Color(0xFF3F7352)),
        mountainHeight = 0.8f,
        clouds = 0.4f,
        hazeStart = 35f,
        hazeDensity = 0.015f,
    ),
    ground = GroundColors(
        surface = Earth,
        land = Color(0xFF5B8F3A),
        darkLand = Color(0xFF518233),
        road = Color(0xFF8C7565),
        darkRoad = Color(0xFF776253),
        joint = Color(0xFF55402F),
        line = Color(0xFFDCC7A0),
        curb = Color(0xFF8D6A45),
        darkCurb = Color(0xFF725236),
        stone = Color(0xFF7F8A72),
        tuft = Color(0xFF3F7A2A),
    ),
    hills = 1.3f,
    scenery = { forest(it) },
    gate = { logGate() },
)

private val DeepGreens = listOf(Color(0xFF1F6A3A), Color(0xFF2A7A3E), Color(0xFF357F35), Color(0xFF256B4A))
private val MushroomCaps = listOf(Color(0xFFD9382E), Color(0xFFE07B2E), Color(0xFFB5482F))

private const val GIANT_DISTANCE = 12f

private fun MeshBuilder.forest(roadside: Roadside) {
    val random = roadside.random
    for (side in BothSides) repeat((GROUND_LENGTH / GIANT_DISTANCE).toInt()) { number ->
        val at = Point3(side * (TRACK_HALF + 1.5f), 0f, -(number + 0.25f + (side + 1) / 4) * GIANT_DISTANCE)
        roadside.take(at, radius = 0.9f)
        // Tall and near: they give the feeling of speed
        standing(at) { giantFir(RunnerStyle, DeepGreens) }
    }
    roadside.spread(count = 2, radius = 1.9f, nearest = TRACK_HALF + 1.2f, farthest = TRACK_HALF + 2f) { standing(it) { logPile(RunnerStyle) } }
    roadside.spread(count = 7, radius = 0.9f, nearest = TRACK_HALF + 0.9f, farthest = TRACK_HALF + 4f) {
        standing(it, size = roadside.between(0.6f, 1.5f)) { mushroom(RunnerStyle, MushroomCaps.random(random)) }
    }
    roadside.spread(count = 4, radius = 0.8f, nearest = TRACK_HALF + 1f, farthest = OPEN_HALF + 3f) { standing(it) { stump(RunnerStyle) } }
    roadside.spread(count = 16, radius = 0.6f, nearest = TRACK_HALF + 0.6f, farthest = OPEN_HALF + 4f) { standing(it, roadside.turn(), roadside.between(0.7f, 1.3f)) { fern() } }
    roadside.spread(count = 26, radius = 1.7f, farthest = OPEN_HALF + 9f) { standing(it, size = roadside.between(1.3f, 2.2f)) { tallFir(RunnerStyle, DeepGreens.random(random)) } }
    roadside.spread(count = 40, radius = 1.9f, nearest = OPEN_HALF + 9f, farthest = 54f) { standing(it, size = roadside.between(1.5f, 2.6f)) { fir(RunnerStyle, DeepGreens.random(random)) } }
}

/** Two trunks with one across, and mushrooms at their feet. */
private fun MeshBuilder.logGate() {
    for (side in BothSides) {
        val foot = Point3(side * GATE_HALF, 0f, -0.5f)
        tube(foot, foot + Point3(0f, GATE_HEIGHT + 1.5f, 0f), 0.75f, 0.55f, Trunk, sides = 10)
        ellipsoid(foot + Point3(0f, 0.3f, 0f), Point3(1.2f, 0.5f, 1.1f), Moss, rings = 5, sides = 9)
        standing(foot + Point3(side * 1f, 0.2f, 0.9f), size = 2f) { mushroom(RunnerStyle, MushroomCaps[0]) }
    }
    val across = Point3(GATE_HALF + 1.6f, 0f, 0f)
    val top = Point3(0f, GATE_HEIGHT + 0.3f, -0.4f)
    tube(top - across, top + across, 0.5f, 0.5f, Trunk, sides = 10)
    for (side in BothSides) tube(top + across * side, top + across * (side * 1.02f), 0.42f, 0.42f, CutWood, sides = 10)
    repeat(9) { hanging ->
        val x = (hanging - 4) * GATE_HALF / 4.6f
        val length = 0.7f + 0.5f * sin(hanging * 2.7f)
        tube(top + Point3(x, -0.4f, 0f), top + Point3(x, -0.4f - length, 0f), 0.2f, 0f, Moss, sides = 6)
    }
}
