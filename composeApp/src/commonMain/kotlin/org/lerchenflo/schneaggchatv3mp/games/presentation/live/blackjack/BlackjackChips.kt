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
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BlackjackTable

/** In steps of the bets, from the smallest chip to the biggest. */
private val ChipSteps = listOf(1, 5, 10, 50)
private const val PREVIEW_STEP = 10

/** What a bet is made of, from the smallest chip to the biggest. */
internal val BlackjackTable.chipValues: List<Int> get() = chipValuesFor(betStep)

private fun chipValuesFor(betStep: Int): List<Int> = ChipSteps.map { it * betStep }

/** More chips would only make the stack higher. */
private const val MAX_STACK_SIZE = 5
private const val STACK_STEP_SHARE = 0.18f
private const val NOTCHES = 6
private const val NOTCH_DEGREES = 26f

private class ChipColors(val chip: Color, val ink: Color)

@Composable
private fun chipColorsOf(steps: Int): ChipColors {
    val scheme = MaterialTheme.colorScheme
    return when {
        steps >= 50 -> ChipColors(scheme.inverseSurface, scheme.inverseOnSurface)
        steps >= 10 -> ChipColors(scheme.primary, scheme.onPrimary)
        steps >= 5 -> ChipColors(scheme.tertiary, scheme.onTertiary)
        else -> ChipColors(scheme.secondary, scheme.onSecondary)
    }
}

/** Its color depends on how many times the [betStep] it is worth. [hasValue]: only a big chip has room for its number. */
@Composable
internal fun BlackjackChip(value: Int, betStep: Int, size: Dp, modifier: Modifier = Modifier, hasValue: Boolean = false) {
    val colors = chipColorsOf(steps = value / betStep)
    Box(contentAlignment = Alignment.Center, modifier = modifier.size(size)) {
        Canvas(modifier = Modifier.matchParentSize()) { drawChip(colors) }
        if (hasValue) {
            // Like the numbers on the cards it belongs to the picture
            val fontSize = with(LocalDensity.current) { (size * 0.3f).toSp() }
            Text(text = value.toString(), color = colors.ink, fontSize = fontSize, lineHeight = fontSize, fontWeight = FontWeight.Black, maxLines = 1, softWrap = false)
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
private fun chipsFor(amount: Int, betStep: Int): List<Int> {
    var rest = amount
    val values = chipValuesFor(betStep)
    val chips = values.asReversed().flatMap { value ->
        val count = rest / value
        rest %= value
        List(count.coerceAtMost(MAX_STACK_SIZE)) { value }
    }
    return chips.ifEmpty { listOf(values.first()) }.take(MAX_STACK_SIZE)
}

/** Always as high as the highest stack, so nothing beside it moves. */
@Composable
internal fun BlackjackChipStack(amount: Int, betStep: Int, chipSize: Dp, modifier: Modifier = Modifier) {
    val step = chipSize * STACK_STEP_SHARE
    Box(contentAlignment = Alignment.BottomCenter, modifier = modifier.width(chipSize).height(chipSize + step * (MAX_STACK_SIZE - 1))) {
        chipsFor(amount, betStep).forEachIndexed { index, value -> BlackjackChip(value = value, betStep = betStep, size = chipSize, modifier = Modifier.offset(y = -step * index)) }
    }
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
            chipValuesFor(PREVIEW_STEP).forEach { BlackjackChip(value = it, betStep = PREVIEW_STEP, size = 48.dp, hasValue = true) }
            BlackjackChipStack(amount = 780, betStep = PREVIEW_STEP, chipSize = 28.dp)
            BlackjackChipStack(amount = 5, betStep = PREVIEW_STEP, chipSize = 16.dp)
        }
    }
}
