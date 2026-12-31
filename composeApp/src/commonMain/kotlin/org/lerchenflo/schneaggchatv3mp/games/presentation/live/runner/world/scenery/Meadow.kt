package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world.scenery

import androidx.compose.ui.graphics.Color
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world.GROUND_LENGTH
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world.TRACK_HALF
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.scenery.Blossoms
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.scenery.BothSides
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.scenery.HouseLook
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.scenery.Leaves
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.scenery.appleTree
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.scenery.cow
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.scenery.fir
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.scenery.flower
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.scenery.hayBale
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.scenery.hayCart
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.scenery.house
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.scenery.poplar
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.LightColor
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.MeshBuilder
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Point3
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.StageMood

/** Summer in a wide valley: orchards, cows and hay, high mountains behind. */
internal val Meadow = SceneLook(
    mood = StageMood(
        sun = LightColor(Color(0xFFFFF1D6), 3.6f),
        ambient = LightColor(Color(0xFFBFE0FF), 1.15f),
        ground = LightColor(Color(0xFF9DBB6A), 0.55f),
        zenith = LightColor(Color(0xFF3F8FE8)),
        horizon = LightColor(Color(0xFFCFEAFB)),
        mountains = LightColor(Color(0xFF4F78A6)),
        mountainHeight = 1f,
        clouds = 0.9f,
        hazeStart = 45f,
        hazeDensity = 0.011f,
    ),
    ground = GroundColors(
        surface = Asphalt,
        land = Color(0xFF7CC242),
        darkLand = Color(0xFF6DB437),
        road = Color(0xFF727985),
        darkRoad = Color(0xFF6B727E),
        joint = Color(0xFF5C636E),
        line = Color(0xFFFFFFFF),
        curb = Color(0xFFF1EFE8),
        darkCurb = Color(0xFFB9B7AE),
        stone = Color(0xFF9C968A),
        tuft = Color(0xFF559A2B),
    ),
    hills = 1f,
    scenery = { meadow(it) },
    gate = { flowerGate() },
)

private val CowSkins = listOf(Color(0xFFA68A6D), Color(0xFF8E7257), Color(0xFFC2AB90))
private val Muzzle = Color(0xFFE8D8C4)
private val Stalk = Color(0xFF559A2B)
private val Barn = HouseLook(wall = Color(0xFFA9713F), roof = Color(0xFFB4492C), shutters = Color(0xFF7A4A2B), shingles = Color(0xFF8E5C33), width = 7f, depth = 8f)
private val Farmhouse = HouseLook(wall = Plaster, roof = Color(0xFFC1512F), shutters = Color(0xFF3E7D4E), width = 6.6f, hasBalcony = true)

private const val POLE_DISTANCE = 15f
private const val POLE_HEIGHT = 6.4f

private fun MeshBuilder.meadow(roadside: Roadside) {
    val random = roadside.random
    roadside.spread(count = 2, radius = 5f, farthest = 24f) { standing(it, towardsRoad(it)) { house(RunnerStyle, if (random.nextBoolean()) Barn else Farmhouse) } }
    roadside.spread(count = 6, radius = 2.2f, farthest = 26f) { standing(it, size = roadside.between(0.9f, 1.4f)) { appleTree(RunnerStyle, random, Leaves.random(random)) } }
    roadside.spread(count = 6, radius = 1.4f, nearest = TRACK_HALF + 1.6f, farthest = 26f) { standing(it, roadside.turn()) { cow(RunnerStyle, CowSkins.random(random)) } }
    roadside.spread(count = 4, radius = 1f, nearest = TRACK_HALF + 1.6f, farthest = 22f) { standing(it, roadside.turn()) { hayBale(RunnerStyle) } }
    roadside.spread(count = 1, radius = 2f, farthest = 12f) { standing(it, towardsRoad(it) + 0.4f) { hayCart(RunnerStyle) } }
    roadside.spread(count = 22, radius = 2f, nearest = OPEN_HALF + 8f, farthest = 52f) { standing(it, size = roadside.between(0.9f, 1.8f)) { fir(RunnerStyle, FirGreens.random(random)) } }
    for (side in BothSides) fence(x = side * (TRACK_HALF + 1.1f))
    roadPosts()
    telegraphLine(x = -(TRACK_HALF + 1.7f))
    for (tree in 0 until 4) standing(Point3(TRACK_HALF + 2.4f, 0f, -8f - tree * POLE_DISTANCE)) { poplar(RunnerStyle, Leaves[tree % Leaves.size]) }
    repeat(30) { flower(RunnerStyle, besideFence(roadside), Blossoms.random(random), Stalk) }
}

/** Tall and near: they give the feeling of speed. */
private fun MeshBuilder.telegraphLine(x: Float) {
    repeat((GROUND_LENGTH / POLE_DISTANCE).toInt()) { number ->
        val foot = Point3(x, 0f, -(number + 0.5f) * POLE_DISTANCE)
        tube(foot, foot + Point3(0f, POLE_HEIGHT, 0f), 0.13f, 0.09f, Trunk, sides = 7)
        box(foot + Point3(0f, POLE_HEIGHT - 0.6f, 0f), 1.5f, 0.12f, 0.12f, DarkWood)
        for (side in BothSides) ellipsoid(foot + Point3(side * 0.62f, POLE_HEIGHT - 0.4f, 0f), Point3(0.07f, 0.11f, 0.07f), Muzzle, rings = 3, sides = 6)
    }
    for (side in BothSides) alongRoad(x + side * 0.62f, POLE_HEIGHT - 0.33f, width = 0.035f, height = 0.035f, Iron)
}

/** Two wooden posts with a garland between them. */
private fun MeshBuilder.flowerGate() {
    for (side in BothSides) box(Point3(side * GATE_HALF, 0f, -0.3f), 0.6f, GATE_HEIGHT + 0.6f, 0.6f, DarkWood)
    box(Point3(0f, GATE_HEIGHT, -0.3f), GATE_HALF * 2 + 1.6f, 0.6f, 0.5f, LightWood)
    val blossoms = 38
    repeat(blossoms) { number ->
        val fromMiddle = number * 2f / (blossoms - 1) - 1f
        val at = Point3(fromMiddle * GATE_HALF, GATE_HEIGHT - 1.1f * (1f - fromMiddle * fromMiddle), 0.15f)
        ellipsoid(at, Point3(0.34f, 0.3f, 0.26f), if (number % 2 == 0) Blossoms[number / 2 % Blossoms.size] else Leaves[0], rings = 4, sides = 7, glow = 0.08f)
    }
}
