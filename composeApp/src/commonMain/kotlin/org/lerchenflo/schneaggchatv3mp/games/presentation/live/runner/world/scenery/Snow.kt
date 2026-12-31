package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world.scenery

import androidx.compose.ui.graphics.Color
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world.GROUND_LENGTH
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world.TRACK_HALF
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.scenery.BothSides
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.scenery.DarkGlass
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.scenery.HouseLook
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.scenery.Snowy
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.scenery.Steel
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.scenery.fir
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.scenery.gondola
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.scenery.house
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.scenery.snowCannon
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.scenery.snowman
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.LightColor
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.MeshBuilder
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Point3
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.StageMood

/** A piste between snowy firs, with a lift, a snow cannon and huts. Clear cold light. */
internal val Snow = SceneLook(
    mood = StageMood(
        sun = LightColor(Color(0xFFFFF3DF), 2.7f),
        ambient = LightColor(Color(0xFFC4DDFF), 1.0f),
        ground = LightColor(Color(0xFFB3C8E6), 0.6f),
        zenith = LightColor(Color(0xFF4F97E0)),
        horizon = LightColor(Color(0xFFE0EEFB)),
        mountains = LightColor(Color(0xFF7FA3D0)),
        mountainHeight = 1.35f,
        clouds = 0.8f,
        hazeStart = 35f,
        hazeDensity = 0.013f,
    ),
    ground = GroundColors(
        surface = PackedSnow,
        land = Color(0xFFEFF4FA),
        darkLand = Color(0xFFDFE8F3),
        road = Color(0xFFC3D4E8),
        darkRoad = Color(0xFFB4C8E0),
        joint = Color(0xFF93AFCF),
        line = Color(0xFF5C8CC8),
        curb = Color(0xFFFFFFFF),
        darkCurb = Color(0xFFCBDAEA),
        stone = Color(0xFFDCE6F2),
        tuft = null,
    ),
    hills = 1.5f,
    scenery = { piste(it) },
    gate = { startGate() },
)

private val ColdGreens = listOf(Color(0xFF2B6B52), Color(0xFF34735A), Color(0xFF2F6448))
private val NetRed = Color(0xFFE0483E)
private val Cabin = listOf(Color(0xFFD9483B), Color(0xFFF2B632), Color(0xFF3F7FC4))
private val Banner = Color(0xFF3F7FC4)
private val Hut = HouseLook(wall = Color(0xFF9A6A3E), roof = Snowy, shutters = Color(0xFFB5443A), shingles = Color(0xFF835830), width = 6f, floors = 1, depth = 6f)
private const val LIFT_X = -(OPEN_HALF + 5f)
private const val LIFT_HEIGHT = 9.5f
private const val FLAG_DISTANCE = 10f

private fun MeshBuilder.piste(roadside: Roadside) {
    val random = roadside.random
    lift(roadside)
    roadside.spread(count = 2, radius = 4f, farthest = 20f) { standing(it, towardsRoad(it)) { house(RunnerStyle, Hut) } }
    roadside.spread(count = 1, radius = 1f, nearest = TRACK_HALF + 1.4f, farthest = TRACK_HALF + 2.4f) { standing(it, towardsRoad(it)) { snowCannon(Cabin[1]) } }
    roadside.spread(count = 2, radius = 0.8f, nearest = TRACK_HALF + 1.4f, farthest = OPEN_HALF + 3f) { standing(it, towardsRoad(it) * 0.6f) { snowman() } }
    roadside.spread(count = 14, radius = 1.8f, farthest = OPEN_HALF + 12f) { standing(it, size = roadside.between(1f, 1.8f)) { fir(RunnerStyle, ColdGreens.random(random), Snowy) } }
    roadside.spread(count = 26, radius = 1.9f, nearest = OPEN_HALF + 12f, farthest = 54f) { standing(it, size = roadside.between(1.2f, 2.2f)) { fir(RunnerStyle, ColdGreens.random(random), Snowy) } }
    roadside.spread(count = 14, radius = 1f, nearest = TRACK_HALF + 1.2f, farthest = 30f) { ellipsoid(it, Point3(1.3f, 0.45f, 1f), Snowy, rings = 5, sides = 9) }
    for (side in BothSides) {
        net(side * (TRACK_HALF + 0.9f))
        repeat((GROUND_LENGTH / FLAG_DISTANCE).toInt()) { number -> flag(Point3(side * (TRACK_HALF + 0.6f), 0f, -(number + 0.5f) * FLAG_DISTANCE), Cabin[number % 2 * 2]) }
    }
}

/** Like the gates of a slalom, higher than the snails: they give the feeling of speed. */
private fun MeshBuilder.flag(foot: Point3, color: Color) {
    tube(foot, foot + Point3(0f, 4.6f, 0f), 0.07f, 0.05f, color, sides = 6)
    box(foot + Point3(0f, 3.1f, 0f), 0.06f, 1.3f, 1.5f, color)
}

/** The red net beside a piste. */
private fun MeshBuilder.net(x: Float) {
    val fields = 15
    val length = GROUND_LENGTH / fields
    repeat(fields) { field ->
        val z = -(field + 0.5f) * length
        tube(Point3(x, 0f, -field * length), Point3(x, 1.2f, -field * length), 0.05f, 0.05f, NetRed, sides = 5)
        for (height in listOf(0.3f, 0.65f, 1f)) box(Point3(x, height, z), 0.04f, 0.08f, length, NetRed)
    }
}

private fun MeshBuilder.lift(roadside: Roadside) {
    val foot = Point3(LIFT_X, 0f, -GROUND_LENGTH / 2)
    roadside.take(foot, radius = 1f)
    tube(foot, foot + Point3(0f, LIFT_HEIGHT + 0.6f, 0f), 0.45f, 0.3f, Steel, sides = 9)
    box(foot + Point3(0f, LIFT_HEIGHT + 0.3f, 0f), 5f, 0.3f, 0.5f, Steel)
    for (side in BothSides) {
        val x = LIFT_X + side * 2.2f
        alongRoad(x, LIFT_HEIGHT, width = 0.07f, height = 0.07f, DarkGlass)
        repeat(3) { number -> standing(Point3(x, LIFT_HEIGHT, -(number + 0.3f + 0.25f * (side + 1)) * 20f)) { gondola(Cabin[number]) } }
    }
}

/** Like at the start of a ski race. */
private fun MeshBuilder.startGate() {
    for (side in BothSides) {
        box(Point3(side * GATE_HALF, 0f, -0.4f), 0.9f, GATE_HEIGHT, 0.9f, Banner)
        repeat(4) { band -> box(Point3(side * GATE_HALF, 1f + band * 2f, -0.4f), 0.96f, 0.5f, 0.96f, Snowy) }
    }
    box(Point3(0f, GATE_HEIGHT, -0.4f), GATE_HALF * 2 + 1.4f, 1.8f, 0.9f, Banner)
    box(Point3(0f, GATE_HEIGHT + 1.8f, -0.4f), GATE_HALF * 2 + 1.7f, 0.3f, 1.2f, Snowy)
    val fields = 14
    repeat(fields) { field ->
        val x = (field - (fields - 1) / 2f) * GATE_HALF * 2 / fields
        box(Point3(x, GATE_HEIGHT + 0.25f + 0.65f * (field % 2), 0.02f), GATE_HALF * 2 / fields, 0.65f, 0.1f, Snowy)
    }
}
