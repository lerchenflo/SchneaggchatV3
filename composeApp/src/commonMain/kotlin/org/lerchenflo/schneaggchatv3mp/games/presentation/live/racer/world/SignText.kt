package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.world

import androidx.compose.ui.graphics.Color
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.MeshBuilder
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Point3
import kotlin.math.hypot

/** As shares of the height of a letter. */
private const val STROKE = 0.15f
private const val LETTER_GAP = 0.2f
private const val LINE_EVERY = 1.4f

/** How a letter is drawn without lifting the pen, from 0 (bottom) to 1 (top). */
private class Letter(val width: Float, vararg val lines: List<Pair<Float, Float>>)

/** Only the letters that stand on a sign. */
private val Letters = mapOf(
    'B' to Letter(
        0.56f,
        listOf(0.4f to 0.52f, 0f to 0.52f, 0f to 1f, 0.38f to 1f, 0.52f to 0.89f, 0.52f to 0.64f, 0.4f to 0.52f, 0.56f to 0.4f, 0.56f to 0.12f, 0.42f to 0f, 0f to 0f, 0f to 0.52f),
    ),
    'E' to Letter(0.52f, listOf(0.52f to 1f, 0f to 1f, 0f to 0f, 0.52f to 0f), listOf(0f to 0.51f, 0.44f to 0.51f)),
    'N' to Letter(0.58f, listOf(0f to 0f, 0f to 1f, 0.58f to 0f, 0.58f to 1f)),
    'O' to Letter(0.58f, listOf(0.14f to 0f, 0f to 0.14f, 0f to 0.86f, 0.14f to 1f, 0.44f to 1f, 0.58f to 0.86f, 0.58f to 0.14f, 0.44f to 0f, 0.14f to 0f)),
    'R' to Letter(0.56f, listOf(0f to 0f, 0f to 1f, 0.42f to 1f, 0.56f to 0.88f, 0.56f to 0.6f, 0.42f to 0.48f, 0f to 0.48f), listOf(0.3f to 0.48f, 0.58f to 0f)),
)

/** Flat capital letters to be read from +z, [lines] below each other around [middle]. As high as [height], or lower so that they fit into [width]. */
internal fun MeshBuilder.signText(lines: List<String>, middle: Point3, width: Float, height: Float, color: Color) {
    val size = minOf(height, width / lines.maxOf { wideOf(it) + STROKE })
    lines.forEachIndexed { number, line -> signLine(line, middle + Point3(0f, ((lines.size - 1) / 2f - number) * LINE_EVERY * size, 0f), size, color) }
}

private fun wideOf(line: String) = line.sumOf { Letters.getValue(it).width.toDouble() }.toFloat() + (LETTER_GAP + STROKE) * (line.length - 1)

private fun MeshBuilder.signLine(line: String, middle: Point3, size: Float, color: Color) {
    var x = -wideOf(line) / 2
    for (letter in line.map(Letters::getValue)) {
        fun at(point: Pair<Float, Float>) = middle + Point3(x + point.first, point.second - 0.5f, 0f) * size
        for (pen in letter.lines) for ((from, to) in pen.zipWithNext()) stroke(at(from), at(to), STROKE * size, color)
        x += letter.width + LETTER_GAP + STROKE
    }
}

/** A bit longer at both ends, so that the corners of a letter are closed. */
internal fun MeshBuilder.stroke(from: Point3, to: Point3, thickness: Float, color: Color) {
    val way = to - from
    val half = thickness / 2 / hypot(way.x, way.y)
    val along = way * (half * 0.9f)
    val aside = Point3(-way.y, way.x, 0f) * half
    quad(from - along - aside, to + along - aside, to + along + aside, from - along + aside, color)
}
