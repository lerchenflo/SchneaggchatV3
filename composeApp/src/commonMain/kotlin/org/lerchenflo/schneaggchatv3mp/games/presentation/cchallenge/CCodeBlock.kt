package org.lerchenflo.schneaggchatv3mp.games.presentation.cchallenge

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.lerchenflo.schneaggchatv3mp.app.theme.readableOn

/** Monospace style shared by the code block and the answer options. */
internal val CodeTextStyle = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 13.sp, lineHeight = 20.sp)

/** Marks a whole row of a [CCodeBlock] with a background. */
internal enum class CLineMark { HIGHLIGHT, WRONG, EMPTY_SLOT }

/** One row of a [CCodeBlock]. */
internal class CCodeRow(
    val text: String,
    /** Shown in the gutter; null hides the number (e.g. lines still to be ordered). */
    val number: Int? = null,
    val mark: CLineMark? = null,
    val onClick: (() -> Unit)? = null,
)

/**
 * Read-only C code with theme-colored syntax highlighting. Scrolls sideways instead of
 * wrapping, so indentation stays meaningful on narrow phones. Marked rows have one text
 * color, because the syntax colors are not readable on the mark backgrounds.
 */
@Composable
internal fun CCodeBlock(
    rows: List<CCodeRow>,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val syntaxColors = remember(colors) { colors.codeSyntaxColors() }
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = colors.surfaceVariant,
        contentColor = syntaxColors.plain,
    ) {
        BoxWithConstraints {
            val minWidth = maxWidth
            Column(
                modifier = Modifier
                    .horizontalScroll(rememberScrollState())
                    .widthIn(min = minWidth)
                    .width(IntrinsicSize.Max)
                    .padding(vertical = 8.dp)
            ) {
                rows.forEach { row ->
                    CodeRow(
                        row = row,
                        background = row.mark?.background(colors),
                        syntaxColors = row.mark?.let { CSyntaxColors(it.textColor(colors)) } ?: syntaxColors,
                    )
                }
            }
        }
    }
}

@Composable
private fun CodeRow(row: CCodeRow, background: Color?, syntaxColors: CSyntaxColors) {
    val highlighted = remember(row.text, syntaxColors) { highlightC(row.text, syntaxColors) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (background != null) Modifier.background(background) else Modifier)
            .then(if (row.onClick != null) Modifier.clickable(onClick = row.onClick) else Modifier)
            .padding(end = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = row.number?.toString().orEmpty(),
            style = CodeTextStyle,
            color = syntaxColors.muted,
            modifier = Modifier
                .width(32.dp)
                .padding(end = 8.dp),
            textAlign = TextAlign.End,
        )
        Text(
            text = highlighted,
            style = CodeTextStyle,
            color = syntaxColors.plain,
            softWrap = false,
        )
    }
}

private data class CSyntaxColors(
    val plain: Color,
    val keyword: Color = plain,
    val text: Color = plain,
    val number: Color = plain,
    /** Comments and line numbers. */
    val muted: Color = plain,
)

private fun ColorScheme.codeSyntaxColors(): CSyntaxColors {
    // Some themes have see-through variant colors, contrast needs the color that is really shown
    val background = surfaceVariant.compositeOver(surface)
    val plain = onSurfaceVariant.compositeOver(background)
    fun readable(color: Color) = color.compositeOver(background).readableOn(background, textColor = plain)
    return CSyntaxColors(
        plain = plain,
        keyword = readable(primary),
        text = readable(tertiary),
        number = readable(secondary),
        muted = readable(outline),
    )
}

private fun CLineMark.background(colors: ColorScheme): Color = when (this) {
    CLineMark.HIGHLIGHT -> colors.primaryContainer
    CLineMark.WRONG -> colors.errorContainer
    CLineMark.EMPTY_SLOT -> colors.surfaceContainerHighest
}

private fun CLineMark.textColor(colors: ColorScheme): Color = when (this) {
    CLineMark.HIGHLIGHT -> colors.onPrimaryContainer
    CLineMark.WRONG -> colors.onErrorContainer
    CLineMark.EMPTY_SLOT -> colors.onSurfaceVariant
}

private val C_KEYWORDS = setOf(
    "int", "long", "double", "float", "char", "void", "const", "unsigned",
    "return", "if", "else", "for", "while", "do", "switch", "case", "default", "break", "continue",
)

// Comments, (possibly unterminated) string and char literals, numbers and words
private val C_TOKEN = Regex("""//.*|"(?:\\.|[^"\\])*"?|'(?:\\.|[^'\\])*'?|\b\d+\b|\b[A-Za-z_]\w*\b""")

private fun highlightC(line: String, colors: CSyntaxColors): AnnotatedString = buildAnnotatedString {
    if (line.trimStart().startsWith("#")) {
        withStyle(SpanStyle(color = colors.number)) { append(line) }
        return@buildAnnotatedString
    }
    var last = 0
    C_TOKEN.findAll(line).forEach { match ->
        append(line.substring(last, match.range.first))
        val token = match.value
        val style = when {
            token.startsWith("//") -> SpanStyle(color = colors.muted)
            token.startsWith("\"") || token.startsWith("'") -> SpanStyle(color = colors.text)
            token.first().isDigit() -> SpanStyle(color = colors.number)
            token in C_KEYWORDS -> SpanStyle(color = colors.keyword, fontWeight = FontWeight.SemiBold)
            else -> null
        }
        if (style != null) withStyle(style) { append(token) } else append(token)
        last = match.range.last + 1
    }
    append(line.substring(last))
}
