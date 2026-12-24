package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.stage

import androidx.compose.ui.graphics.ImageBitmap

/** Pixels in the order the graphics chip wants them. */
internal class StagePicture(val width: Int, val height: Int, val rgba: ByteArray)

internal fun ImageBitmap.toStagePicture(): StagePicture {
    val pixels = IntArray(width * height)
    readPixels(pixels)
    val rgba = ByteArray(pixels.size * 4)
    pixels.forEachIndexed { index, argb ->
        rgba[index * 4] = (argb shr 16).toByte()
        rgba[index * 4 + 1] = (argb shr 8).toByte()
        rgba[index * 4 + 2] = argb.toByte()
        rgba[index * 4 + 3] = (argb shr 24).toByte()
    }
    return StagePicture(width, height, rgba)
}
