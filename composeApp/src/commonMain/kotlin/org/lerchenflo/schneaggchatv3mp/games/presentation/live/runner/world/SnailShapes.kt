package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world

import androidx.compose.ui.graphics.Color
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.stage.MeshShape
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.stage.Point3
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.stage.meshShape

// A snail on a skateboard, seen from behind; it looks towards -z

/** Where the snail stands on its board. */
internal const val BOARD_TOP = 0.25f

/** The disc with the profile picture on the back of the shell. */
internal val PicturePlace = Point3(0f, 0.64f, 0.52f)
internal const val PICTURE_PITCH = -0.3f
private const val PICTURE_RADIUS = 0.4f
private const val PICTURE_SIDES = 32

internal fun boardShape(): MeshShape = meshShape {
    box(Point3(0f, 0.18f, 0f), 0.62f, BOARD_TOP - 0.18f, 1.7f, WorldColors.board, topColor = WorldColors.boardGrip)
    for (x in listOf(-0.27f, 0.27f)) for (z in listOf(-0.55f, 0.55f)) {
        tube(Point3(x - 0.06f, 0.1f, z), Point3(x + 0.06f, 0.1f, z), 0.1f, 0.1f, WorldColors.wheel, sides = 12)
    }
}

internal fun snailShape(shell: Color): MeshShape = meshShape {
    val skin = WorldColors.snailSkin
    ellipsoid(Point3(0f, 0.11f, -0.1f), Point3(0.27f, 0.15f, 0.8f), skin)
    tube(Point3(0f, 0.11f, -0.7f), Point3(0f, 0.75f, -0.88f), 0.17f, 0.15f, skin)
    ellipsoid(Point3(0f, 0.8f, -0.9f), Point3(0.21f, 0.2f, 0.22f), skin)
    for (side in listOf(-1f, 1f)) {
        val tip = Point3(side * 0.19f, 1.35f, -0.95f)
        tube(Point3(side * 0.1f, 0.9f, -0.92f), tip, 0.035f, 0.03f, skin, sides = 6)
        ellipsoid(tip, Point3(0.09f, 0.09f, 0.09f), WorldColors.eye)
        ellipsoid(tip + Point3(0f, 0f, -0.06f), Point3(0.05f, 0.05f, 0.05f), WorldColors.pupil)
    }
    ellipsoid(Point3(0f, 0.61f, 0.05f), Point3(0.44f, 0.52f, 0.5f), shell, rings = 16, sides = 24)
}

internal class PictureDisc(val shape: MeshShape, val pictureCorners: FloatArray)

internal fun pictureDisc(): PictureDisc {
    val shape = meshShape { tube(Point3.Zero, Point3(0f, 0f, 0.08f), PICTURE_RADIUS, PICTURE_RADIUS * 0.9f, WorldColors.eye, sides = PICTURE_SIDES) }
    val corners = FloatArray(shape.cornerCount * 2) { index ->
        val across = shape.positions[index / 2 * 3 + index % 2] / (2 * PICTURE_RADIUS)
        0.5f + across
    }
    return PictureDisc(shape, corners)
}
