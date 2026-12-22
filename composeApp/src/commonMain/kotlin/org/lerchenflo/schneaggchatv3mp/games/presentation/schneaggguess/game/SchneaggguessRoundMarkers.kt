package org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggguess.game

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageBitmapConfig
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.painter.Painter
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

private val PIN_SIZE = 40.dp
private val FLAG_DISC_SIZE = 30.dp
private val FLAG_ICON_INSET = 6.dp
private val LABEL_PADDING_HORIZONTAL = 6.dp
private val LABEL_PADDING_VERTICAL = 2.dp

/** A slightly bigger copy of the pin behind it, so it stands out on any map. */
private const val PIN_RIM_SCALE = 1.15f

/** The own guess (a pin whose tip marks the spot, anchor it at the bottom) and the photo spot (a flag on a disc). */
data class GuessMarkerIcons(val guess: MarkerIcon, val actual: MarkerIcon)

@Composable
fun rememberGuessMarkerIcons(): GuessMarkerIcons {
    val scheme = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val pin = rememberVectorPainter(Icons.Filled.Place)
    val flag = rememberVectorPainter(Icons.Filled.Flag)
    return remember(scheme, density, pin, flag) {
        GuessMarkerIcons(
            guess = drawIconMarker(density, PIN_SIZE) {
                // The pin's tip sits at the bottom middle, so the rim grows away from it
                scale(PIN_RIM_SCALE, pivot = Offset(size.width / 2f, size.height * 0.92f)) {
                    drawTinted(pin, scheme.surface)
                }
                drawTinted(pin, scheme.primary)
            },
            actual = drawIconMarker(density, FLAG_DISC_SIZE) {
                drawCircle(scheme.tertiary)
                drawCircle(scheme.onTertiary, style = Stroke(width = 2.dp.toPx()))
                val inset = FLAG_ICON_INSET.toPx()
                translate(left = inset, top = inset) {
                    with(flag) {
                        draw(Size(size.width - 2 * inset, size.height - 2 * inset), colorFilter = ColorFilter.tint(scheme.onTertiary))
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

private fun DrawScope.drawTinted(painter: Painter, color: Color) {
    with(painter) { draw(size, colorFilter = ColorFilter.tint(color)) }
}

private fun drawIconMarker(density: Density, size: Dp, drawIcon: DrawScope.() -> Unit): MarkerIcon {
    val sizePx = with(density) { size.roundToPx() }
    return drawMarker(density, widthPx = sizePx, heightPx = sizePx, drawIcon)
}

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
