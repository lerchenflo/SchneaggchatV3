package org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggguess.game

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageBitmapConfig
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import org.lerchenflo.schneaggchatv3mp.sharedUi.map.MarkerIcon
import kotlin.math.PI
import kotlin.math.acos

private val PIN_WIDTH = 32.dp
private val PIN_HEIGHT = 42.dp
private val MARKER_BORDER_WIDTH = 2.5.dp

/** Size of the dot in the pin's head, compared with the head. */
private const val PIN_DOT_FRACTION = 0.4f

private val FLAG_DISC_SIZE = 36.dp
private val FLAG_ICON_INSET = 8.dp
private val LABEL_PADDING_HORIZONTAL = 6.dp
private val LABEL_PADDING_VERTICAL = 2.dp

/** The own guess (a pin whose tip marks the spot, anchor it at the bottom) and the photo spot (a flag on a disc). */
data class GuessMarkerIcons(val guess: MarkerIcon, val actual: MarkerIcon)

/** The light theme colour in light and dark themes: a dark border looks like a shadow (user, 2026-12-22). */
private val ColorScheme.lightOnMap: Color
    get() = if (surface.luminance() > onSurface.luminance()) surface else onSurface

/** The theme's strong red in light and dark themes, where `error` is a pale pink (user, 2026-12-22: red flag). */
private val ColorScheme.redOnMap: Color
    get() = if (error.luminance() < errorContainer.luminance()) error else errorContainer

@Composable
fun rememberGuessMarkerIcons(): GuessMarkerIcons {
    val scheme = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val flag = rememberVectorPainter(Icons.Filled.Flag)
    return remember(scheme, density, flag) {
        GuessMarkerIcons(
            guess = drawMarker(density, PIN_WIDTH, PIN_HEIGHT) {
                drawPin(
                    fill = scheme.primary,
                    border = scheme.lightOnMap,
                    dot = scheme.onPrimary,
                )
            },
            actual = drawMarker(density, FLAG_DISC_SIZE, FLAG_DISC_SIZE) {
                // Two full discs instead of a stroke, whose outer half would be cut off at the marker's edges
                drawCircle(scheme.redOnMap)
                drawCircle(scheme.lightOnMap, radius = size.minDimension / 2f - MARKER_BORDER_WIDTH.toPx())
                val inset = FLAG_ICON_INSET.toPx()
                translate(left = inset, top = inset) {
                    with(flag) {
                        draw(Size(size.width - 2 * inset, size.height - 2 * inset), colorFilter = ColorFilter.tint(scheme.redOnMap))
                    }
                }
            },
        )
    }
}

/** One small pill per text (the distance on each guess line), in the order of [texts]. */
@Composable
fun rememberDistanceLabels(texts: List<String>): List<MarkerIcon> {
    val textMeasurer = rememberTextMeasurer()
    val style = MaterialTheme.typography.labelMedium
    val background = MaterialTheme.colorScheme.surface
    val textColor = MaterialTheme.colorScheme.onSurface
    val density = LocalDensity.current
    return remember(texts, style, background, textColor, density) {
        texts.map { drawTextPill(it, textMeasurer, style, background, textColor, density) }
    }
}

/** A map pin filling the whole marker: round head, straight sides down to the tip, an even [border]. */
private fun DrawScope.drawPin(fill: Color, border: Color, dot: Color) {
    val borderWidth = MARKER_BORDER_WIDTH.toPx()
    val headRadius = size.width / 2f - borderWidth
    val head = Offset(size.width / 2f, borderWidth + headRadius)
    val tip = Offset(size.width / 2f, size.height - borderWidth)
    // Where the sides touch the head as tangents, seen from straight down
    val sideAngle = acos(headRadius / (tip.y - head.y)) * 180f / PI.toFloat()
    val outline = Path().apply {
        moveTo(tip.x, tip.y)
        arcTo(
            rect = Rect(center = head, radius = headRadius),
            startAngleDegrees = 90f + sideAngle,
            sweepAngleDegrees = 360f - 2 * sideAngle,
            forceMoveTo = false,
        )
        close()
    }
    // Half of the stroke lies under the fill
    drawPath(outline, border, style = Stroke(width = 2 * borderWidth, join = StrokeJoin.Round))
    drawPath(outline, fill)
    drawCircle(dot, radius = headRadius * PIN_DOT_FRACTION, center = head)
}

private fun drawMarker(density: Density, width: Dp, height: Dp, draw: DrawScope.() -> Unit): MarkerIcon =
    with(density) { drawMarker(density, widthPx = width.roundToPx(), heightPx = height.roundToPx(), draw) }

private fun drawTextPill(
    text: String,
    textMeasurer: TextMeasurer,
    style: TextStyle,
    background: Color,
    textColor: Color,
    density: Density,
): MarkerIcon {
    val layout = textMeasurer.measure(text, style.copy(color = textColor), density = density)
    val paddingX = with(density) { LABEL_PADDING_HORIZONTAL.toPx() }
    val paddingY = with(density) { LABEL_PADDING_VERTICAL.toPx() }
    val widthPx = (layout.size.width + 2 * paddingX).toInt()
    val heightPx = (layout.size.height + 2 * paddingY).toInt()
    return drawMarker(density, widthPx, heightPx) {
        drawRoundRect(background, cornerRadius = CornerRadius(size.height / 2f))
        drawText(layout, topLeft = Offset(paddingX, paddingY))
    }
}

private fun drawMarker(density: Density, widthPx: Int, heightPx: Int, draw: DrawScope.() -> Unit): MarkerIcon {
    val bitmap = ImageBitmap(widthPx, heightPx, ImageBitmapConfig.Argb8888, hasAlpha = true)
    CanvasDrawScope().draw(density, LayoutDirection.Ltr, Canvas(bitmap), Size(widthPx.toFloat(), heightPx.toFloat()), draw)
    val size = with(density) { DpSize(widthPx.toDp(), heightPx.toDp()) }
    return MarkerIcon(bitmap = bitmap, size = size)
}
