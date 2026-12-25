package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world

import androidx.compose.ui.graphics.Color
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.PLATFORM_HEIGHT
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.stage.MeshBuilder
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.stage.MeshShape
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.stage.Point3
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.stage.meshShape
import kotlin.math.roundToInt

/** With the gap to the next one. */
internal const val WAGON_LENGTH = 9f
private const val GAP = 0.5f
private const val WAGON_WIDTH = 2f
private const val FLOOR_HEIGHT = 0.35f
private const val PANELS = 4
private const val PANEL = (WAGON_LENGTH - GAP) / PANELS
private const val LIGHT_CONE = 9f
private val ROOF = PLATFORM_HEIGHT.toFloat()

/** What somebody on the ground sees of a train first: a way up, a wall, or a train that comes towards them. */
internal enum class TrainFront(val wagon: Color, val otherWagon: Color) {
    RAMP(WorldColors.wagon, WorldColors.darkWagon),
    WALL(WorldColors.wagon, WorldColors.darkWagon),
    ONCOMING(WorldColors.engine, WorldColors.darkEngine),
}

/** The wagons are stretched a bit to fill a platform exactly. */
internal fun wagonsFor(platformLength: Double): Int = (platformLength / WAGON_LENGTH).roundToInt().coerceAtLeast(1)

/** To run on. Panels, vents and the dark gaps between the wagons show from above how fast it goes. */
internal fun trainShape(wagons: Int, front: TrainFront): MeshShape = meshShape {
    repeat(wagons) { number ->
        wagon(front = -number * WAGON_LENGTH - GAP / 2, body = if (number % 2 == 0) front.wagon else front.otherWagon, isDark = number % 2 == 1)
        if (number > 0) bellows(middle = -number * WAGON_LENGTH)
    }
    when (front) {
        TrainFront.RAMP -> Unit
        TrainFront.WALL -> closedFront()
        TrainFront.ONCOMING -> face()
    }
    if (front != TrainFront.RAMP) edge(z = -GAP / 2 - 0.15f)
    edge(z = -wagons * WAGON_LENGTH + GAP / 2 + 0.15f)
    tailLights(z = -wagons * WAGON_LENGTH + GAP / 2)
}

private fun MeshBuilder.wagon(front: Float, body: Color, isDark: Boolean) {
    val length = WAGON_LENGTH - GAP
    val middle = Point3(0f, 0f, front - length / 2)
    val roof = if (isDark) WorldColors.darkWagonRoof else WorldColors.wagonRoof
    box(middle, 1.6f, FLOOR_HEIGHT, length, WorldColors.wagonBase)
    box(middle + Point3(0f, FLOOR_HEIGHT, 0f), WAGON_WIDTH, ROOF - FLOOR_HEIGHT, length, body, topColor = roof)
    box(middle + Point3(0f, 0.95f, 0f), WAGON_WIDTH + 0.04f, 0.14f, length, WorldColors.wagonStripe)
    for (side in listOf(-1f, 1f)) box(middle + Point3(side * 0.93f, ROOF, 0f), 0.14f, 0.09f, length, WorldColors.wagonStripe)
    for (end in listOf(-1f, 1f)) box(middle + Point3(0f, ROOF, end * (length / 2 - 0.1f)), WAGON_WIDTH, 0.06f, 0.2f, WorldColors.wagonSeam)
    repeat(PANELS) { panel ->
        val at = Point3(0f, 0f, front - PANEL * (panel + 0.5f))
        if (panel > 0) box(at + Point3(0f, ROOF, PANEL / 2), WAGON_WIDTH - 0.3f, 0.03f, 0.08f, WorldColors.wagonSeam)
        box(at + Point3(0f, 1.4f, 0f), WAGON_WIDTH + 0.03f, 0.6f, PANEL * 0.62f, WorldColors.wagonWindow)
        if (panel % 2 == 0) box(at + Point3(if (panel == 0) -0.6f else 0.6f, ROOF, 0f), 0.36f, 0.12f, 0.7f, WorldColors.wagonSeam)
    }
}

private fun MeshBuilder.bellows(middle: Float) = box(Point3(0f, FLOOR_HEIGHT, middle), 1.5f, ROOF - FLOOR_HEIGHT - 0.04f, GAP + 0.02f, WorldColors.wagonBase)

/** Where the roof really ends: whoever runs up there has to jump. */
private fun MeshBuilder.edge(z: Float) {
    box(Point3(0f, ROOF, z), WAGON_WIDTH + 0.06f, 0.1f, 0.3f, WorldColors.wagonEnd, glow = 0.25f)
    for (x in listOf(-0.75f, -0.25f, 0.25f, 0.75f)) box(Point3(x, ROOF, z), 0.22f, 0.11f, 0.32f, WorldColors.wagonBase)
}

private fun MeshBuilder.tailLights(z: Float) {
    for (x in listOf(-0.75f, 0.75f)) box(Point3(x, 0.8f, z - 0.02f), 0.2f, 0.14f, 0.06f, WorldColors.barRed, glow = 0.8f)
}

/** No way up: two buffers and a stop sign that is as wide as the train. */
private fun MeshBuilder.closedFront() {
    val z = -GAP / 2
    box(Point3(0f, FLOOR_HEIGHT, z + 0.02f), WAGON_WIDTH - 0.1f, ROOF - FLOOR_HEIGHT - 0.05f, 0.05f, WorldColors.wagonBase)
    tube(Point3(0f, 1.45f, z + 0.04f), Point3(0f, 1.45f, z + 0.12f), 0.78f, 0.78f, WorldColors.barWhite, sides = 24, glow = 0.1f)
    tube(Point3(0f, 1.45f, z + 0.04f), Point3(0f, 1.45f, z + 0.15f), 0.7f, 0.7f, WorldColors.barRed, sides = 24, glow = 0.15f)
    box(Point3(0f, 1.31f, z + 0.16f), 0.95f, 0.28f, 0.04f, WorldColors.barWhite, glow = 0.15f)
    for (x in listOf(-0.6f, 0.6f)) tube(Point3(x, 0.45f, z), Point3(x, 0.45f, z + 0.35f), 0.12f, 0.2f, WorldColors.wagonSeam, sides = 12)
}

/** A round nose with a grim look, two lamps and their light on the road. */
private fun MeshBuilder.face() {
    val z = -GAP / 2
    ellipsoid(Point3(0f, 1.2f, z), Point3(0.97f, 1.05f, 0.75f), WorldColors.engine, rings = 12, sides = 20)
    ellipsoid(Point3(0f, 1.25f, z + 0.12f), Point3(0.74f, 0.72f, 0.72f), WorldColors.engineFace, rings = 12, sides = 20)
    for (side in listOf(-1f, 1f)) {
        ellipsoid(Point3(side * 0.28f, 1.5f, z + 0.72f), Point3(0.17f, 0.19f, 0.1f), WorldColors.eye)
        ellipsoid(Point3(side * 0.25f, 1.48f, z + 0.8f), Point3(0.07f, 0.09f, 0.06f), WorldColors.pupil)
        tube(Point3(side * 0.08f, 1.63f, z + 0.82f), Point3(side * 0.46f, 1.78f, z + 0.7f), 0.045f, 0.045f, WorldColors.pupil, sides = 6)
        tube(Point3(side * 0.72f, 0.72f, z + 0.3f), Point3(side * 0.72f, 0.72f, z + 0.62f), 0.2f, 0.24f, WorldColors.wagonStripe, sides = 14)
        ellipsoid(Point3(side * 0.72f, 0.72f, z + 0.62f), Point3(0.2f, 0.2f, 0.08f), WorldColors.window, glow = 1f)
        lightOnRoad(side * 0.6f, from = z + 0.8f)
    }
    ellipsoid(Point3(0f, 1.25f, z + 0.86f), Point3(0.12f, 0.12f, 0.12f), WorldColors.wagonEnd)
    box(Point3(0f, 0.92f, z + 0.76f), 0.5f, 0.07f, 0.08f, WorldColors.pupil)
}

private fun MeshBuilder.lightOnRoad(x: Float, from: Float) = quad(
    Point3(x - 0.25f, 0.02f, from), Point3(x - 0.55f, 0.02f, from + LIGHT_CONE), Point3(x + 0.55f, 0.02f, from + LIGHT_CONE), Point3(x + 0.25f, 0.02f, from),
    WorldColors.window, glow = 0.12f,
)
