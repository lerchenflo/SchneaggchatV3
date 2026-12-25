package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world.scenery

import androidx.compose.ui.graphics.Color
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.stage.LightColor
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.stage.MeshBuilder
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.stage.Point3
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.stage.StageMood
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world.GROUND_LENGTH
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world.TRACK_HALF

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

private val CopperRoof = Color(0xFF6FA893)
private val Gold = Color(0xFFF0C14B)
private val Cobble = Color(0xFFBDB4A8)
private val DarkStone = Color(0xFF8A8279)
private val Water = Color(0xFF63B7E6)
private val Tire = Color(0xFF2B2E33)
private val TractorPaint = Color(0xFF3B8C3F)
private val Awnings = listOf(Color(0xFF3E9C6A), Color(0xFF3F7FC4), Color(0xFF9B59B6))
private val Fruits = listOf(Color(0xFFE98A2B), Color(0xFF8BC34A), Color(0xFFB23A48))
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
            if (side > 0 && plot == churchPlot) standing(at + Point3(4f, 0f, 0f)) { church() } else standing(at, towardsRoad(at)) { house(Houses.random(random)) }
        }
        alongRoad(x = side * (TRACK_HALF + 2f), y = 0f, width = 3.4f, height = 0.12f, Cobble)
        repeat((GROUND_LENGTH / LAMP_DISTANCE).toInt()) { lamp -> streetLamp(Point3(side * (TRACK_HALF + 0.8f), 0f, -(lamp + 0.5f) * LAMP_DISTANCE), armTo = -side) }
    }
    for (z in listOf(-15f, -45f)) pennants(z)
    roadside.spread(count = 2, radius = 1.1f, nearest = TRACK_HALF + 0.5f, farthest = TRACK_HALF + 0.8f) { standing(it, towardsRoad(it)) { marketStand(Awnings.random(random)) } }
    roadside.spread(count = 1, radius = 1.1f, nearest = TRACK_HALF + 0.4f, farthest = TRACK_HALF + 0.7f) { if (random.nextBoolean()) standing(it) { fountain() } else standing(it) { tractor() } }
    roadside.spread(count = 12, radius = 4f, nearest = OPEN_HALF + 9f, farthest = 45f) { standing(it, towardsRoad(it)) { house(Houses.random(random)) } }
}

/** Its tower stands towards the viewer. */
private fun MeshBuilder.church() {
    standing(Point3(0f, 0f, -7f)) { house(Nave) }
    box(Point3.Zero, 3.6f, 10f, 3.6f, Plaster)
    box(Point3(0f, 10f, 0f), 4.1f, 0.35f, 4.1f, DarkStone)
    ellipsoid(Point3(0f, 11.4f, 0f), Point3(2f, 1.8f, 2f), CopperRoof, rings = 8, sides = 12)
    tube(Point3(0f, 12.7f, 0f), Point3(0f, 16f, 0f), 0.75f, 0f, CopperRoof, sides = 10)
    ellipsoid(Point3(0f, 16.1f, 0f), Point3(0.24f, 0.24f, 0.24f), Gold, rings = 5, sides = 8, glow = 0.2f)
    clock(Point3(0f, 8.2f, 1.82f))
}

private fun MeshBuilder.clock(at: Point3) {
    tube(at, at + Point3(0f, 0f, 0.08f), 1f, 1f, Iron, sides = 18)
    tube(at, at + Point3(0f, 0f, 0.12f), 0.86f, 0.86f, Plaster, sides = 18, glow = 0.1f)
    box(at + Point3(0f, 0f, 0.14f), 0.09f, 0.66f, 0.03f, Iron)
    box(at + Point3(0.22f, -0.04f, 0.14f), 0.48f, 0.09f, 0.03f, Iron)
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

private fun MeshBuilder.streetLamp(at: Point3, armTo: Float) {
    tube(at, at + Point3(0f, 3.6f, 0f), 0.09f, 0.06f, Iron, sides = 7)
    val head = at + Point3(armTo * 0.5f, 3.4f, 0f)
    tube(at + Point3(0f, 3.6f, 0f), head + Point3(0f, 0.3f, 0f), 0.05f, 0.05f, Iron, sides = 5)
    tube(head, head + Point3(0f, 0.3f, 0f), 0.26f, 0.1f, Iron, sides = 8)
    ellipsoid(head, Point3(0.19f, 0.15f, 0.19f), LampLight, rings = 4, sides = 7, glow = 0.6f)
}

private fun MeshBuilder.marketStand(awning: Color) {
    box(Point3.Zero, 2.2f, 0.85f, 1f, DarkWood, topColor = LightWood)
    for (x in BothSides) for (z in listOf(-0.6f, 0.6f)) box(Point3(x, 0f, z), 0.08f, 2.2f, 0.08f, LightWood)
    repeat(6) { stripe ->
        val left = -1.2f + stripe * 0.4f
        val right = left + 0.4f
        val color = if (stripe % 2 == 0) awning else Plaster
        quad(Point3(left, 2.05f, 0.95f), Point3(right, 2.05f, 0.95f), Point3(right, 2.6f, -0.7f), Point3(left, 2.6f, -0.7f), color)
        quad(Point3(left, 1.85f, 0.95f), Point3(right, 1.85f, 0.95f), Point3(right, 2.05f, 0.95f), Point3(left, 2.05f, 0.95f), color)
    }
    Fruits.forEachIndexed { box, fruit ->
        repeat(3) { number -> ellipsoid(Point3(-0.75f + box * 0.7f + number * 0.14f, 0.95f, 0.2f - number * 0.2f), Point3(0.17f, 0.15f, 0.17f), fruit, rings = 4, sides = 6) }
    }
}

private fun MeshBuilder.fountain() {
    tube(Point3.Zero, Point3(0f, 0.7f, 0f), 1.05f, 1.1f, DarkStone, sides = 8)
    tube(Point3(0f, 0.7f, 0f), Point3(0f, 0.74f, 0f), 0.92f, 0.92f, Water, sides = 8, glow = 0.1f)
    tube(Point3.Zero, Point3(0f, 1.7f, 0f), 0.2f, 0.16f, DarkStone, sides = 8)
    ellipsoid(Point3(0f, 1.85f, 0f), Point3(0.28f, 0.24f, 0.28f), DarkStone, rings = 5, sides = 8)
}

private fun MeshBuilder.tractor() {
    box(Point3(0f, 0.7f, 0.9f), 0.8f, 0.7f, 1.5f, TractorPaint)
    box(Point3(0f, 0.7f, -0.5f), 1.1f, 0.6f, 1.2f, TractorPaint)
    box(Point3(0f, 1.3f, -0.5f), 1.05f, 0.9f, 1.05f, Iron)
    box(Point3(0f, 2.2f, -0.5f), 1.2f, 0.12f, 1.25f, TractorPaint)
    tube(Point3(0.25f, 1.4f, 1.1f), Point3(0.25f, 2.1f, 1.1f), 0.06f, 0.06f, Tire, sides = 6)
    for (side in BothSides) {
        wheel(Point3(side * 0.75f, 0.75f, -0.6f), radius = 0.75f)
        wheel(Point3(side * 0.6f, 0.45f, 1.25f), radius = 0.45f)
        ellipsoid(Point3(side * 0.25f, 1.1f, 1.66f), Point3(0.1f, 0.1f, 0.05f), LampLight, rings = 4, sides = 6, glow = 0.4f)
    }
}

private fun MeshBuilder.wheel(middle: Point3, radius: Float) {
    fun across(half: Float) = Point3(half, 0f, 0f)
    tube(middle - across(0.15f), middle + across(0.15f), radius, radius, Tire, sides = 12)
    tube(middle - across(0.18f), middle + across(0.18f), radius * 0.45f, radius * 0.45f, Gold, sides = 8)
}

/** Two towers with a wall between them. */
private fun MeshBuilder.townGate() {
    for (side in BothSides) {
        val foot = Point3(side * (GATE_HALF + 1.4f), 0f, -1.5f)
        val top = foot + Point3(0f, GATE_HEIGHT + 2.4f, 0f)
        tube(foot, top, 1.9f, 1.8f, Plaster, sides = 14)
        tube(top, top + Point3(0f, 0.4f, 0f), 2.15f, 2.15f, DarkStone, sides = 14)
        tube(top + Point3(0f, 0.4f, 0f), top + Point3(0f, 3.4f, 0f), 2.2f, 0f, Houses[2].roof, sides = 14)
        for (floor in listOf(4f, 7.5f)) box(foot + Point3(0f, floor, 1.75f), 0.6f, 1.1f, 0.2f, Iron)
    }
    box(Point3(0f, GATE_HEIGHT, -1.5f), GATE_HALF * 2, 2f, 1.6f, Plaster)
    repeat(11) { tooth -> box(Point3((tooth - 5) * GATE_HALF / 5.6f, GATE_HEIGHT + 2f, -1.5f), 0.75f, 0.7f, 1.6f, DarkStone) }
    clock(Point3(0f, GATE_HEIGHT + 1f, -0.68f))
}
