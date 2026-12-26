package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.world

import androidx.compose.ui.graphics.Color
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.MeshBuilder
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Point3
import kotlin.math.hypot

/** As shares of the height of a letter. */
private const val STROKE = 0.15f
private const val LETTER_GAP = 0.2f

/** How a letter is drawn without lifting the pen, from 0 (bottom) to 1 (top). */
private class Letter(val width: Float, vararg val lines: List<Pair<Float, Float>>)

/** Only the letters that stand on a sign. */
private val Letters = mapOf(
    'B' to Letter(
        0.56f,
        listOf(0.4f to 0.52f, 0f to 0.52f, 0f to 1f, 0.38f to 1f, 0.52f to 0.89f, 0.52f to 0.64f, 0.4f to 0.52f, 0.56f to 0.4f, 0.56f to 0.12f, 0.42f to 0f, 0f to 0f, 0f to 0.52f),
    ),
    'E' to Letter(0.52f, listOf(0.52f to 1f, 0f to 1f, 0f to 0f, 0.52f to 0f), listOf(0f to 0.51f, 0.44f to 0.51f)),
    'I' to Letter(0f, listOf(0f to 0f, 0f to 1f)),
    'N' to Letter(0.58f, listOf(0f to 0f, 0f to 1f, 0.58f to 0f, 0.58f to 1f)),
    'R' to Letter(0.56f, listOf(0f to 0f, 0f to 1f, 0.42f to 1f, 0.56f to 0.88f, 0.56f to 0.6f, 0.42f to 0.48f, 0f to 0.48f), listOf(0.3f to 0.48f, 0.58f to 0f)),
    'T' to Letter(0.6f, listOf(0f to 1f, 0.6f to 1f), listOf(0.3f to 1f, 0.3f to 0f)),
    'X' to Letter(0.6f, listOf(0f to 0f, 0.6f to 1f), listOf(0f to 1f, 0.6f to 0f)),
)

/** Flat capital letters to be read from +z, with [middle] in the middle of their bottom line. As high as [height], or lower so that they fit into [width]. */
internal fun MeshBuilder.signText(text: String, middle: Point3, width: Float, height: Float, color: Color) {
    val letters = text.map(Letters::getValue)
    val wide = letters.sumOf { it.width.toDouble() }.toFloat() + (LETTER_GAP + STROKE) * (letters.size - 1)
    val size = minOf(height, width / (wide + STROKE))
    var x = -wide / 2
    for (letter in letters) {
        for (line in letter.lines) for ((from, to) in line.zipWithNext()) {
            stroke(middle + Point3(x + from.first, from.second, 0f) * size, middle + Point3(x + to.first, to.second, 0f) * size, STROKE * size, color)
        }
        x += letter.width + LETTER_GAP + STROKE
    }
}

/** A bit longer at both ends, so that the corners of a letter are closed. */
private fun MeshBuilder.stroke(from: Point3, to: Point3, thickness: Float, color: Color) {
    val way = to - from
    val half = thickness / 2 / hypot(way.x, way.y)
    val along = way * (half * 0.9f)
    val aside = Point3(-way.y, way.x, 0f) * half
    quad(from - along - aside, to + along - aside, to + along + aside, from - along + aside, color)
}
