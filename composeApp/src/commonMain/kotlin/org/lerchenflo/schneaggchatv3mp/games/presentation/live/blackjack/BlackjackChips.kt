package org.lerchenflo.schneaggchatv3mp.games.presentation.live.blackjack

import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.cards.onCardTableColor

/** What a bet is made of, from the smallest chip to the biggest. [steps]: how many of the smallest one it is worth. */
internal enum class BlackjackChipKind(private val steps: Int) {
    ONE(1),
    FIVE(5),
    TEN(10),
    FIFTY(50);

    /** Every match has its own [betStep], it follows the chips everybody begins with. */
    fun value(betStep: Int): Int = steps * betStep
}

/** More chips would only make the stack higher. */
private const val MAX_STACK_SIZE = 5
private const val STACK_STEP_SHARE = 0.18f
private val MIN_TEXT_SIZE = 8.dp
private const val NOTCHES = 6
private const val NOTCH_DEGREES = 26f

/** Of the width of a chip. More than [SHORT_VALUE_LENGTH] digits have to be smaller to stay clear of the notches. */
private const val VALUE_SHARE = 0.3f
private const val LONG_VALUE_SHARE = 0.25f
private const val SHORT_VALUE_LENGTH = 3

private class ChipColors(val chip: Color, val ink: Color)

@Composable
private fun colorsOf(kind: BlackjackChipKind): ChipColors {
    val scheme = MaterialTheme.colorScheme
    return when (kind) {
        BlackjackChipKind.ONE -> ChipColors(scheme.secondary, scheme.onSecondary)
        BlackjackChipKind.FIVE -> ChipColors(scheme.tertiary, scheme.onTertiary)
        BlackjackChipKind.TEN -> ChipColors(scheme.primary, scheme.onPrimary)
        BlackjackChipKind.FIFTY -> ChipColors(scheme.inverseSurface, scheme.inverseOnSurface)
    }
}

/** Only a big chip has room for its [value]. */
@Composable
internal fun BlackjackChip(kind: BlackjackChipKind, size: Dp, modifier: Modifier = Modifier, value: Int? = null) {
    val colors = colorsOf(kind)
    Box(contentAlignment = Alignment.Center, modifier = modifier.size(size)) {
        Canvas(modifier = Modifier.matchParentSize()) { drawChip(colors) }
        if (value != null) {
            val text = value.toString()
            // Like the numbers on the cards it belongs to the picture
            val fontSize = with(LocalDensity.current) { (size * if (text.length > SHORT_VALUE_LENGTH) LONG_VALUE_SHARE else VALUE_SHARE).toSp() }
            Text(text = text, color = colors.ink, fontSize = fontSize, lineHeight = fontSize, fontWeight = FontWeight.Black, maxLines = 1, softWrap = false)
        }
    }
}

private fun DrawScope.drawChip(colors: ChipColors) {
    val radius = size.minDimension / 2
    val edge = radius * 0.24f
    drawCircle(colors.chip, radius)
    val ring = Size(size.width - edge, size.height - edge)
    repeat(NOTCHES) { index ->
        drawArc(
            color = colors.ink,
            startAngle = index * 360f / NOTCHES - NOTCH_DEGREES / 2,
            sweepAngle = NOTCH_DEGREES,
            useCenter = false,
            topLeft = Offset(edge / 2, edge / 2),
            size = ring,
            style = Stroke(edge),
        )
    }
    // Else two chips of one color on top of each other would be one blot
    drawCircle(colors.ink, radius * 0.97f, style = Stroke(radius * 0.06f))
}

/** The [amount] in as few chips as possible, the biggest at the bottom. */
private fun chipsFor(amount: Int, betStep: Int): List<BlackjackChipKind> {
    var rest = amount
    val chips = BlackjackChipKind.entries.asReversed().flatMap { kind ->
        val value = kind.value(betStep)
        val count = rest / value
        rest %= value
        List(count.coerceAtMost(MAX_STACK_SIZE)) { kind }
    }
    return chips.ifEmpty { listOf(BlackjackChipKind.ONE) }.take(MAX_STACK_SIZE)
}

/** Always as high as the highest stack, so nothing beside it moves. */
@Composable
internal fun BlackjackChipStack(amount: Int, betStep: Int, chipSize: Dp, modifier: Modifier = Modifier) {
    val step = chipSize * STACK_STEP_SHARE
    Box(contentAlignment = Alignment.BottomCenter, modifier = modifier.width(chipSize).height(chipSize + step * (MAX_STACK_SIZE - 1))) {
        chipsFor(amount, betStep).forEachIndexed { index, kind -> BlackjackChip(kind = kind, size = chipSize, modifier = Modifier.offset(y = -step * index)) }
    }
}

/** A number of chips in one line. Smaller where it would not fit, a number that is cut off would be a wrong one. */
@Composable
internal fun BlackjackChipCount(chips: Int, style: TextStyle, modifier: Modifier = Modifier) {
    Text(text = chips.toString(), style = style, fontWeight = FontWeight.Bold, color = onCardTableColor, maxLines = 1, autoSize = shrinkToFit(style.fontSize), modifier = modifier)
}

/** For text of one line that has to be seen as a whole. It only gets smaller than [MIN_TEXT_SIZE] for who has set all texts that small. */
@Composable
internal fun shrinkToFit(maxFontSize: TextUnit, minSize: Dp = MIN_TEXT_SIZE): TextAutoSize {
    // As a length: with the largest text of the device it may shrink further
    val minFontSize = with(LocalDensity.current) { minSize.toSp() }
    return TextAutoSize.StepBased(minFontSize = if (minFontSize < maxFontSize) minFontSize else maxFontSize, maxFontSize = maxFontSize)
}

@Preview
@Composable
private fun BlackjackChipsPreview() {
    SchneaggchatTheme {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Bottom,
            modifier = Modifier.background(MaterialTheme.colorScheme.surface, CircleShape).padding(16.dp),
        ) {
            BlackjackChipKind.entries.forEach { BlackjackChip(kind = it, size = 48.dp, value = it.value(betStep = 100)) }
            BlackjackChipStack(amount = 780, betStep = 10, chipSize = 28.dp)
            BlackjackChipStack(amount = 5, betStep = 10, chipSize = 16.dp)
        }
    }
}
