package org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage

import androidx.compose.ui.graphics.Color

internal const val PICTURE_RADIUS = 0.4f
private const val PICTURE_SIDES = 32

internal class PictureDisc(val shape: MeshShape, val pictureCorners: FloatArray)

/** Round, with a picture on its front. */
internal fun pictureDisc(): PictureDisc {
    val shape = meshShape { tube(Point3.Zero, Point3(0f, 0f, 0.08f), PICTURE_RADIUS, PICTURE_RADIUS * 0.9f, Color.White, sides = PICTURE_SIDES) }
    val corners = FloatArray(shape.cornerCount * 2) { index ->
        val across = shape.positions[index / 2 * 3 + index % 2] / (2 * PICTURE_RADIUS)
        0.5f + across
    }
    return PictureDisc(shape, corners)
}
