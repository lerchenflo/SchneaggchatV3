package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world

import androidx.compose.ui.graphics.Color
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.RunnerItem
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.stage.MeshShape
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.stage.Point3
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.stage.meshShape

/** Of the thing on the track and of its button. */
internal val RunnerItem.color: Color
    get() = when (this) {
        RunnerItem.MAGNET -> Color(0xFFE53935)
        RunnerItem.SHIELD -> Color(0xFF29B6F6)
        RunnerItem.HIGH_JUMP -> Color(0xFFAB47BC)
        RunnerItem.SLIME -> WorldColors.slime
        RunnerItem.STRONG_PUSH -> Color(0xFFFF7043)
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
            box(Point3(0f, -0.3f, 0f), 0.6f, 0.55f, 0.55f, color, glow = 0.2f)
            box(Point3(-0.4f, -0.12f, 0.05f), 0.2f, 0.3f, 0.3f, color, glow = 0.2f)
            box(Point3(0f, -0.48f, 0f), 0.5f, 0.18f, 0.45f, WorldColors.barWhite, glow = 0.2f)
        }
    }
}
