package org.lerchenflo.schneaggchatv3mp.games.presentation.drawing

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.tooling.preview.Preview
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.domain.drawing.Drawing
import org.lerchenflo.schneaggchatv3mp.games.domain.drawing.DrawingElement
import org.lerchenflo.schneaggchatv3mp.games.domain.drawing.DrawingKind
import org.lerchenflo.schneaggchatv3mp.games.domain.drawing.PAPER_HEIGHT
import org.lerchenflo.schneaggchatv3mp.games.domain.drawing.PAPER_INK
import org.lerchenflo.schneaggchatv3mp.games.domain.drawing.PAPER_WIDTH

private const val FADE_OUT_MILLIS = 1_000f

/** The palette by its places on the wire. Fixed, not from the theme: a drawing has to look the same on every phone. */
internal val DRAWING_COLORS = listOf(
    Color(0xFF1B1B1B),
    Color(0xFFFFFFFF),
    Color(0xFF8C8F94),
    Color(0xFF7B4A2B),
    Color(0xFFD92B2B),
    Color(0xFFF5821F),
    Color(0xFFFFD21F),
    Color(0xFF2E9E43),
    Color(0xFF45C4E8),
    Color(0xFF2456C9),
    Color(0xFF8339B5),
    Color(0xFFF277B0),
)

internal fun inkColor(place: Int): Color = DRAWING_COLORS.getOrElse(place) { DRAWING_COLORS.first() }

/**
 * The sheet of paper with everything on it, always in the same shape.
 *
 * @param fadesAfterMillis null: everything stays. Else an element is gone this long after its last change.
 * @param stroke an element still being drawn, on top of the others and in place of the one with its id.
 */
@Composable
internal fun DrawingCanvas(
    drawing: Drawing,
    modifier: Modifier = Modifier,
    fadesAfterMillis: Long? = null,
    stroke: () -> DrawingElement? = { null },
) {
    val paths = remember { ElementPaths() }
    val fading = fadesAfterMillis?.let { rememberFading(drawing, it) }
    Canvas(modifier = modifier.aspectRatio(PAPER_WIDTH / PAPER_HEIGHT.toFloat()).clip(MaterialTheme.shapes.medium)) {
        drawRect(inkColor(drawing.paper))
        val current = stroke()
        paths.forgetAllBut(drawing.elements, current)
        scale(size.width / PAPER_WIDTH, pivot = Offset.Zero) {
            drawing.elements.forEach { element ->
                if (element.id != current?.id) drawElement(element, paths.of(element), drawing.colorOf(element), alpha = fading?.alphaOf(element) ?: 1f)
            }
            if (current != null) drawElement(current, paths.of(current), drawing.colorOf(current), alpha = 1f)
        }
    }
}

private fun Drawing.colorOf(element: DrawingElement): Color = inkColor(if (element.color == PAPER_INK) paper else element.color)

private fun DrawScope.drawElement(element: DrawingElement, path: Path, color: Color, alpha: Float) {
    if (alpha <= 0f) return
    when {
        element.isFilled -> drawPath(path, color, alpha = alpha, style = Fill)
        // A path that goes nowhere is not drawn
        element.pointCount == 1 -> drawCircle(color, radius = element.width / 2f, center = element.pointAt(0), alpha = alpha)
        else -> drawPath(path, color, alpha = alpha, style = Stroke(width = element.width.toFloat(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

private fun DrawingElement.pointAt(index: Int) = Offset(points[index * 2].toFloat(), points[index * 2 + 1].toFloat())

/** Built once for every element that doesn't change any more. */
private class ElementPaths {
    private class Known(val element: DrawingElement, val path: Path)

    private val known = mutableMapOf<Int, Known>()

    fun of(element: DrawingElement): Path {
        known[element.id]?.let { if (it.element === element) return it.path }
        return element.toPath().also { known[element.id] = Known(element, it) }
    }

    /** Undone or cleared ones never come back. */
    fun forgetAllBut(elements: List<DrawingElement>, current: DrawingElement?) {
        if (known.size <= elements.size) return
        val ids = elements.mapTo(mutableSetOf()) { it.id }
        known.keys.retainAll { it in ids || it == current?.id }
    }
}

private fun DrawingElement.toPath(): Path = Path().apply {
    if (pointCount == 0) return@apply
    val start = pointAt(0)
    val end = pointAt(pointCount - 1)
    when (kind) {
        DrawingKind.PEN -> addStroke(this@toPath)
        DrawingKind.LINE -> {
            moveTo(start.x, start.y)
            lineTo(end.x, end.y)
        }
        DrawingKind.RECT -> addRect(rectBetween(start, end))
        DrawingKind.OVAL -> addOval(rectBetween(start, end))
    }
}

/** Curves from middle to middle, so no corners show where the finger was measured. */
private fun Path.addStroke(stroke: DrawingElement) {
    val start = stroke.pointAt(0)
    moveTo(start.x, start.y)
    for (index in 1 until stroke.pointCount - 1) {
        val point = stroke.pointAt(index)
        val middle = (point + stroke.pointAt(index + 1)) / 2f
        quadraticTo(point.x, point.y, middle.x, middle.y)
    }
    val end = stroke.pointAt(stroke.pointCount - 1)
    lineTo(end.x, end.y)
}

private fun rectBetween(start: Offset, end: Offset) =
    Rect(left = minOf(start.x, end.x), top = minOf(start.y, end.y), right = maxOf(start.x, end.x), bottom = maxOf(start.y, end.y))

/** Knows since when every element has been the way it is. */
private class Fading(private val frames: State<Long>, private val shownMillis: Long) {
    private class Seen(val pointCount: Int, val at: Long)

    private val seen = mutableMapOf<Int, Seen>()

    fun look(drawing: Drawing) {
        drawing.elements.forEach { element ->
            if (seen[element.id]?.pointCount != element.pointCount) seen[element.id] = Seen(element.pointCount, frames.value)
        }
    }

    fun alphaOf(element: DrawingElement): Float {
        val age = frames.value - (seen[element.id]?.at ?: frames.value)
        return (1f - (age - shownMillis) / FADE_OUT_MILLIS).coerceIn(0f, 1f)
    }
}

@Composable
private fun rememberFading(drawing: Drawing, shownMillis: Long): Fading {
    val frames = produceState(initialValue = 0L) { while (true) withFrameMillis { value = it } }
    val fading = remember(shownMillis) { Fading(frames, shownMillis) }
    LaunchedEffect(drawing) {
        // The first frame tells the time
        withFrameMillis { }
        fading.look(drawing)
    }
    return fading
}

@Preview
@Composable
private fun DrawingCanvasPreview() {
    SchneaggchatTheme { DrawingCanvas(drawing = previewDrawing) }
}
