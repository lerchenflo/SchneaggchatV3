package org.lerchenflo.schneaggchatv3mp.games.presentation.crossword

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.em

private const val SOFT_HYPHEN = '\u00AD'

/** Long ones first: of two ways with equally large letters the one with fewer lines is taken. */
private val lineLengths = 16 downTo 5

/** Rough shape of the letters, to compare the ways to break a text without measuring each one. */
private const val LETTER_WIDTH = 0.54f
private const val LINE_HEIGHT = 1.08f

/** The text of a clue in as many lines as let it be largest in [box], at most [maxFontSize] (pixels). */
internal fun TextMeasurer.measureCellText(text: String, box: Size, maxFontSize: Float, density: Density): TextLayoutResult {
    fun fontSizeOf(lines: List<String>) =
        minOf(box.width / (lines.maxOf { it.length } * LETTER_WIDTH), box.height / (lines.size * LINE_HEIGHT), maxFontSize)

    val lines = lineLengths.map { breakIntoLines(text, it) }.maxBy(::fontSizeOf)
    fun measure(fontSize: Float) = measure(
        text = AnnotatedString(lines.joinToString("\n")),
        style = TextStyle(
            fontSize = with(density) { fontSize.toSp() },
            lineHeight = LINE_HEIGHT.em,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
        ),
        softWrap = false,
    )

    val fontSize = fontSizeOf(lines)
    val layout = measure(fontSize)
    val overflow = maxOf(layout.size.width / box.width, layout.size.height / box.height)
    return if (overflow > 1f) measure(fontSize / overflow) else layout
}

/** Breaks at spaces, at hyphens and where a [SOFT_HYPHEN] allows it. A part longer than [maxLength] gets a line of its own. */
internal fun breakIntoLines(text: String, maxLength: Int): List<String> {
    val lines = mutableListOf<String>()
    var line = ""
    text.split(' ').forEach { word ->
        val parts = word.split(SOFT_HYPHEN)
        var next = 0
        while (next < parts.size) {
            val separator = if (line.isEmpty() || next > 0 && line.isNotEmpty()) "" else " "
            val fitting = (parts.size - next downTo 1).firstOrNull { count ->
                val hyphen = if (next + count < parts.size) 1 else 0
                line.length + separator.length + parts.subList(next, next + count).sumOf { it.length } + hyphen <= maxLength
            }
            if (fitting == null && line.isNotEmpty()) {
                lines += line
                line = ""
                continue
            }
            val count = fitting ?: 1
            line += separator + parts.subList(next, next + count).joinToString("")
            next += count
            if (next < parts.size) {
                lines += "$line-"
                line = ""
            }
        }
    }
    if (line.isNotEmpty()) lines += line
    return lines
}
