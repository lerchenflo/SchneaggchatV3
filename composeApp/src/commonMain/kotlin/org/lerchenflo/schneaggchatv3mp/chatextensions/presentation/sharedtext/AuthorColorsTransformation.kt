package org.lerchenflo.schneaggchatv3mp.chatextensions.presentation.sharedtext

import androidx.compose.foundation.text.input.OutputTransformation
import androidx.compose.foundation.text.input.TextFieldBuffer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import org.lerchenflo.schneaggchatv3mp.chatextensions.domain.TextWriterRun

/** Strength of a writer's color behind their text, light enough to keep the text readable in light and dark mode. */
const val AUTHOR_COLOR_ALPHA = 0.35f

/**
 * Etherpad style author colors: paints a light background in each writer's color behind the
 * text they wrote. [writerRuns] cover the text the field shows; writers missing in [colorOf] stay plain.
 *
 * One instance for the whole life of the text field, so both are read each time instead of passed
 * as values: the field restarts its keyboard connection for every new transformation, and the runs
 * change with every keystroke, so fast typing would lose letters.
 */
class AuthorColorsTransformation(
    private val writerRuns: () -> List<TextWriterRun>,
    private val colorOf: () -> Map<String, Color>,
) : OutputTransformation {

    override fun TextFieldBuffer.transformOutput() {
        val colors = colorOf()
        var start = 0
        for ((length1, writtenBy) in writerRuns()) {
            if (start >= length) break
            val end = minOf(start + length1, length)
            colors[writtenBy]?.let { color ->
                addStyle(SpanStyle(background = color.copy(alpha = AUTHOR_COLOR_ALPHA)), start, end)
            }
            start = end
        }
    }
}
