package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world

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
private val ROOF = PLATFORM_HEIGHT.toFloat()

/** The wagons are stretched a bit to fill a platform exactly. */
internal fun wagonsFor(platformLength: Double): Int = (platformLength / WAGON_LENGTH).roundToInt().coerceAtLeast(1)

/** To run on. Panels, vents and the dark gaps between the wagons show from above how fast it goes. */
internal fun trainShape(wagons: Int): MeshShape = meshShape {
    repeat(wagons) { number ->
        wagon(front = -number * WAGON_LENGTH - GAP / 2, isDark = number % 2 == 1)
        if (number > 0) bellows(middle = -number * WAGON_LENGTH)
    }
    face()
}

private fun MeshBuilder.wagon(front: Float, isDark: Boolean) {
    val length = WAGON_LENGTH - GAP
    val middle = Point3(0f, 0f, front - length / 2)
    val body = if (isDark) WorldColors.darkWagon else WorldColors.wagon
    val roof = if (isDark) WorldColors.darkWagonRoof else WorldColors.wagonRoof
    box(middle, 1.6f, FLOOR_HEIGHT, length, WorldColors.wagonBase)
    box(middle + Point3(0f, FLOOR_HEIGHT, 0f), WAGON_WIDTH, ROOF - FLOOR_HEIGHT, length, body, topColor = roof)
    box(middle + Point3(0f, 0.95f, 0f), WAGON_WIDTH + 0.04f, 0.14f, length, WorldColors.wagonStripe)
    for (side in listOf(-1f, 1f)) box(middle + Point3(side * 0.93f, ROOF, 0f), 0.14f, 0.09f, length, WorldColors.wagonStripe)
    for (end in listOf(-1f, 1f)) box(middle + Point3(0f, ROOF, end * (length / 2 - 0.1f)), WAGON_WIDTH, 0.06f, 0.2f, WorldColors.wagonEnd)
    repeat(PANELS) { panel ->
        val at = Point3(0f, 0f, front - PANEL * (panel + 0.5f))
        if (panel > 0) box(at + Point3(0f, ROOF, PANEL / 2), WAGON_WIDTH - 0.3f, 0.03f, 0.08f, WorldColors.wagonSeam)
        box(at + Point3(0f, 1.4f, 0f), WAGON_WIDTH + 0.03f, 0.6f, PANEL * 0.62f, WorldColors.wagonWindow)
        if (panel % 2 == 0) box(at + Point3(if (panel == 0) -0.6f else 0.6f, ROOF, 0f), 0.36f, 0.12f, 0.7f, WorldColors.wagonSeam)
    }
}

private fun MeshBuilder.bellows(middle: Float) = box(Point3(0f, FLOOR_HEIGHT, middle), 1.5f, ROOF - FLOOR_HEIGHT - 0.04f, GAP + 0.02f, WorldColors.wagonBase)

private fun MeshBuilder.face() {
    box(Point3(0f, 1.3f, -GAP / 2 + 0.02f), 1.5f, 0.75f, 0.06f, WorldColors.wagonWindow)
    for (x in listOf(-0.65f, 0.65f)) ellipsoid(Point3(x, 0.7f, -GAP / 2 + 0.04f), Point3(0.17f, 0.17f, 0.07f), WorldColors.window, glow = 1f)
}
