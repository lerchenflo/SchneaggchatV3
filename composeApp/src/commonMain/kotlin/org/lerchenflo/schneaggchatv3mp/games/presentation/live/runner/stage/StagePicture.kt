package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.stage

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toArgb

/** Pixels in the order the graphics chip wants them. */
internal class StagePicture(val width: Int, val height: Int, val rgba: ByteArray)

private const val OPAQUE = 255
private const val RED_SHIFT = 16
private const val GREEN_SHIFT = 8
private const val BLUE_SHIFT = 0

/** [background] is seen wherever the picture is transparent. */
internal fun ImageBitmap.toStagePicture(background: Color): StagePicture {
    val pixels = IntArray(width * height)
    readPixels(pixels)
    val behind = background.toArgb()
    val rgba = ByteArray(pixels.size * 4)
    pixels.forEachIndexed { index, argb ->
        val alpha = argb ushr 24
        fun over(shift: Int) = ((argb.part(shift) * alpha + behind.part(shift) * (OPAQUE - alpha)) / OPAQUE).toByte()
        rgba[index * 4] = over(RED_SHIFT)
        rgba[index * 4 + 1] = over(GREEN_SHIFT)
        rgba[index * 4 + 2] = over(BLUE_SHIFT)
        rgba[index * 4 + 3] = OPAQUE.toByte()
    }
    return StagePicture(width, height, rgba)
}

private fun Int.part(shift: Int): Int = (this shr shift) and 0xFF
