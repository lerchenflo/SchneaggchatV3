package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world

import androidx.compose.ui.graphics.Color
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.RunnerItem
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.MeshBuilder
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.MeshShape
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Point3
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.meshShape

/** Of the thing on the track and of its button. */
internal val RunnerItem.color: Color
    get() = when (this) {
        RunnerItem.MAGNET -> Color(0xFFF0287A)
        RunnerItem.SHIELD -> Color(0xFF29B6F6)
        RunnerItem.HIGH_JUMP -> Color(0xFF9B4DFF)
        RunnerItem.SLIME -> WorldColors.slime
        RunnerItem.STRONG_PUSH -> Color(0xFFFF7043)
        RunnerItem.PROPELLER -> Color(0xFF00BFA5)
        RunnerItem.DOUBLE_POINTS -> WorldColors.star
    }

/** Floats around its middle. */
internal fun itemShape(item: RunnerItem): MeshShape = meshShape {
    val color = item.color
    when (item) {
        RunnerItem.MAGNET -> {
            for (side in listOf(-1f, 1f)) {
                box(Point3(side * 0.28f, -0.1f, 0f), 0.2f, 0.5f, 0.2f, color, glow = 0.2f)
                box(Point3(side * 0.28f, 0.4f, 0f), 0.2f, 0.16f, 0.2f, WorldColors.barWhite, glow = 0.2f)
            }
            box(Point3(0f, -0.32f, 0f), 0.76f, 0.24f, 0.2f, color, glow = 0.2f)
        }
        RunnerItem.SHIELD -> {
            tube(Point3(0f, 0f, -0.08f), Point3(0f, 0f, 0.08f), 0.46f, 0.46f, color, sides = 6, glow = 0.25f)
            tube(Point3(0f, 0f, -0.1f), Point3(0f, 0f, 0.1f), 0.28f, 0.28f, WorldColors.barWhite, sides = 6, glow = 0.25f)
        }
        RunnerItem.HIGH_JUMP -> {
            tube(Point3(0f, -0.45f, 0f), Point3(0f, 0.1f, 0f), 0.16f, 0.16f, color, glow = 0.25f)
            tube(Point3(0f, 0.05f, 0f), Point3(0f, 0.55f, 0f), 0.42f, 0f, color, glow = 0.25f)
        }
        RunnerItem.SLIME -> {
            ellipsoid(Point3(0f, -0.08f, 0f), Point3(0.4f, 0.36f, 0.4f), color, glow = 0.2f)
            tube(Point3(0f, 0.15f, 0f), Point3(0f, 0.55f, 0f), 0.26f, 0f, color, glow = 0.2f)
        }
        RunnerItem.STRONG_PUSH -> {
            // A boxing glove
            ellipsoid(Point3(0.04f, 0.14f, 0f), Point3(0.42f, 0.4f, 0.36f), color, glow = 0.2f)
            ellipsoid(Point3(-0.38f, 0.02f, 0.06f), Point3(0.15f, 0.24f, 0.17f), color, glow = 0.2f)
            tube(Point3(0f, -0.34f, 0f), Point3(0f, -0.12f, 0f), 0.25f, 0.3f, color, glow = 0.2f)
            tube(Point3(0f, -0.52f, 0f), Point3(0f, -0.3f, 0f), 0.31f, 0.31f, WorldColors.barWhite, glow = 0.2f)
        }
        RunnerItem.PROPELLER -> {
            // On a cap
            ellipsoid(Point3(0f, -0.3f, 0f), Point3(0.4f, 0.36f, 0.4f), color, glow = 0.2f)
            tube(Point3(0f, -0.34f, 0f), Point3(0f, -0.26f, 0f), 0.42f, 0.42f, WorldColors.barWhite, sides = 18, glow = 0.2f)
            standing(Point3(0f, 0.02f, 0f)) { propeller() }
        }
        RunnerItem.DOUBLE_POINTS -> {
            line(color, Point3(-0.55f, 0.02f, 0f), Point3(-0.15f, -0.42f, 0f))
            line(color, Point3(-0.15f, 0.02f, 0f), Point3(-0.55f, -0.42f, 0f))
            line(
                color, Point3(0.06f, 0.24f, 0f), Point3(0.13f, 0.4f, 0f), Point3(0.3f, 0.47f, 0f), Point3(0.48f, 0.39f, 0f), Point3(0.53f, 0.2f, 0f),
                Point3(0.44f, 0.02f, 0f), Point3(0.06f, -0.42f, 0f), Point3(0.55f, -0.42f, 0f),
            )
        }
    }
}

/** Thick and round, along all [points]. */
private fun MeshBuilder.line(color: Color, vararg points: Point3) {
    points.forEach { ellipsoid(it, Point3(0.085f, 0.085f, 0.085f), color, rings = 6, sides = 8, glow = 0.3f) }
    points.toList().zipWithNext { from, to -> tube(from, to, 0.085f, 0.085f, color, sides = 8, glow = 0.3f) }
}

/** Lies on the ground under an item: its color is seen long before its shape. */
internal fun itemGlowShape(item: RunnerItem): MeshShape = meshShape {
    flatRing(innerRadius = 0.62f, outerRadius = 0.92f, item.color, glow = 0.9f)
    flatRing(innerRadius = 0f, outerRadius = 0.5f, item.color, glow = 0.45f)
}
