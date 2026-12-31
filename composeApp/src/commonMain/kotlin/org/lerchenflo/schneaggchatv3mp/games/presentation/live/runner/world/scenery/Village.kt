package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world.scenery

import androidx.compose.ui.graphics.Color
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world.GROUND_LENGTH
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world.TRACK_HALF
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.scenery.BothSides
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.scenery.HouseLook
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.scenery.church
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.scenery.clock
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.scenery.farmTractor
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.scenery.fountain
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.scenery.house
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.scenery.marketStand
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.scenery.streetLamp
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.LightColor
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.MeshBuilder
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Point3
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.StageMood

/** Wooden houses close to the road, a church, a market. Late afternoon light. */
internal val Village = SceneLook(
    mood = StageMood(
        sun = LightColor(Color(0xFFFFDFAE), 3.9f),
        ambient = LightColor(Color(0xFFD6E2F5), 1.05f),
        ground = LightColor(Color(0xFFBCA78A), 0.6f),
        zenith = LightColor(Color(0xFF4A97E0)),
        horizon = LightColor(Color(0xFFFBE8CC)),
        mountains = LightColor(Color(0xFF6E83AC)),
        mountainHeight = 0.9f,
        clouds = 0.7f,
        hazeStart = 45f,
        hazeDensity = 0.012f,
    ),
    ground = GroundColors(
        surface = Cobbles,
        land = Color(0xFF93BC5C),
        darkLand = Color(0xFF86AF52),
        road = Color(0xFFA39A92),
        darkRoad = Color(0xFF867D77),
        joint = Color(0xFF6A625D),
        line = Color(0xFFFFF6E4),
        curb = Color(0xFFE6E0D6),
        darkCurb = Color(0xFFC9C1B4),
        stone = Color(0xFF9C968A),
        tuft = null,
    ),
    hills = 0.5f,
    scenery = { village(it) },
    gate = { townGate() },
)

private val Cobble = Color(0xFFBDB4A8)
private val Awnings = listOf(Color(0xFF3E9C6A), Color(0xFF3F7FC4), Color(0xFF9B59B6))
private val Houses = listOf(
    HouseLook(wall = Color(0xFFB78A5C), roof = Color(0xFFB4492C), shutters = Color(0xFF3E7D4E), shingles = Color(0xFF9A6F45), hasBalcony = true),
    HouseLook(wall = Color(0xFF9C9183), roof = Color(0xFF7E4436), shutters = Color(0xFFB5443A), shingles = Color(0xFF827768), width = 7f, floors = 3),
    HouseLook(wall = Plaster, roof = Color(0xFFC1512F), shutters = Color(0xFF3F6FA8), floors = 3, hasBalcony = true),
    HouseLook(wall = Color(0xFFF2D7A0), roof = Color(0xFF9C4A35), shutters = Color(0xFF7A5230), width = 6.6f),
    HouseLook(wall = Color(0xFFC79A6B), roof = Color(0xFF8A4B38), shutters = Color(0xFFF7EFE0), shingles = Color(0xFFAA7E50), width = 7f, hasBalcony = true),
)
private val Nave = HouseLook(wall = Plaster, roof = Color(0xFF8A4B38), shutters = Plaster, width = 8f, floors = 2, depth = 12f)
private const val PLOT = 10f
private const val LAMP_DISTANCE = 12f
private const val PENNANTS = 22
private val PennantColors = listOf(Color(0xFFE5533D), Color(0xFFFFFFFF), Color(0xFF3F7FC4), Color(0xFFF2B632))

private fun MeshBuilder.village(roadside: Roadside) {
    val random = roadside.random
    val plots = (GROUND_LENGTH / PLOT).toInt()
    val churchPlot = random.nextInt(1, plots - 1)
    for (side in BothSides) {
        repeat(plots) { plot ->
            val at = Point3(side * (OPEN_HALF + 4f + random.nextFloat() * 1.2f), 0f, -(plot + 0.5f) * PLOT)
            roadside.take(at, radius = 5f)
            if (side > 0 && plot == churchPlot) standing(at + Point3(4f, 0f, 0f)) { church(RunnerStyle, Nave) } else standing(at, towardsRoad(at)) { house(RunnerStyle, Houses.random(random)) }
        }
        alongRoad(x = side * (TRACK_HALF + 2f), y = 0f, width = 3.4f, height = 0.12f, Cobble)
        repeat((GROUND_LENGTH / LAMP_DISTANCE).toInt()) { lamp -> streetLamp(RunnerStyle, Point3(side * (TRACK_HALF + 0.8f), 0f, -(lamp + 0.5f) * LAMP_DISTANCE), armTo = -side) }
    }
    for (z in listOf(-15f, -45f)) pennants(z)
    roadside.spread(count = 2, radius = 1.1f, nearest = TRACK_HALF + 0.5f, farthest = TRACK_HALF + 0.8f) { standing(it, towardsRoad(it)) { marketStand(RunnerStyle, Awnings.random(random)) } }
    roadside.spread(count = 1, radius = 1.1f, nearest = TRACK_HALF + 0.4f, farthest = TRACK_HALF + 0.7f) { if (random.nextBoolean()) standing(it) { fountain(RunnerStyle) } else standing(it) { farmTractor(RunnerStyle) } }
    roadside.spread(count = 12, radius = 4f, nearest = OPEN_HALF + 9f, farthest = 45f) { standing(it, towardsRoad(it)) { house(RunnerStyle, Houses.random(random)) } }
}

/** Between the houses high over the road. */
private fun MeshBuilder.pennants(z: Float) {
    val half = OPEN_HALF + 0.4f
    fun onString(number: Int): Point3 {
        val fromMiddle = number * 2f / PENNANTS - 1f
        return Point3(fromMiddle * half, GATE_HEIGHT - 1.6f * (1f - fromMiddle * fromMiddle), z)
    }
    repeat(PENNANTS) { number ->
        val left = onString(number)
        val right = onString(number + 1)
        val tip = (left + right) * 0.5f - Point3(0f, 0.75f, 0f)
        quad(tip, right, left, left, PennantColors[number % PennantColors.size], glow = 0.08f)
        tube(left, right, 0.03f, 0.03f, Iron, sides = 4)
    }
}

/** Two towers with a wall between them. */
private fun MeshBuilder.townGate() {
    for (side in BothSides) {
        val foot = Point3(side * (GATE_HALF + 1.4f), 0f, -1.5f)
        val top = foot + Point3(0f, GATE_HEIGHT + 2.4f, 0f)
        tube(foot, top, 1.9f, 1.8f, Plaster, sides = 14)
        tube(top, top + Point3(0f, 0.4f, 0f), 2.15f, 2.15f, RunnerStyle.stone, sides = 14)
        tube(top + Point3(0f, 0.4f, 0f), top + Point3(0f, 3.4f, 0f), 2.2f, 0f, Houses[2].roof, sides = 14)
        for (floor in listOf(4f, 7.5f)) box(foot + Point3(0f, floor, 1.75f), 0.6f, 1.1f, 0.2f, Iron)
    }
    box(Point3(0f, GATE_HEIGHT, -1.5f), GATE_HALF * 2, 2f, 1.6f, Plaster)
    repeat(11) { tooth -> box(Point3((tooth - 5) * GATE_HALF / 5.6f, GATE_HEIGHT + 2f, -1.5f), 0.75f, 0.7f, 1.6f, RunnerStyle.stone) }
    clock(RunnerStyle, Point3(0f, GATE_HEIGHT + 1f, -0.68f))
}
