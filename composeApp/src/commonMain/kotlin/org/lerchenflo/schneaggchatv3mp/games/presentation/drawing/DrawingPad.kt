package org.lerchenflo.schneaggchatv3mp.games.presentation.drawing

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntSize
import kotlin.math.abs
import kotlin.math.roundToInt
import org.lerchenflo.schneaggchatv3mp.games.domain.drawing.Drawing
import org.lerchenflo.schneaggchatv3mp.games.domain.drawing.DrawingElement
import org.lerchenflo.schneaggchatv3mp.games.domain.drawing.DrawingKind
import org.lerchenflo.schneaggchatv3mp.games.domain.drawing.MAX_DRAWING_POINTS
import org.lerchenflo.schneaggchatv3mp.games.domain.drawing.PAPER_HEIGHT
import org.lerchenflo.schneaggchatv3mp.games.domain.drawing.PAPER_WIDTH

/** The others see a stroke in pieces while it is drawn. */
private const val PIECE_MILLIS = 60L
private const val MAX_PIECE_POINTS = 100

/** On the grid of the paper; closer points say nothing new. */
private const val MIN_STEP = 3

/** The element under the finger. The canvas shows it at once, [onPiece] gets what the others don't know yet. */
private class PadStroke {
    var element by mutableStateOf<DrawingElement?>(null)
        private set
    private var lastId = 0
    private var givenPoints = 0
    private var givenAt = 0L
    private var room = 0
    private var isHeld = false

    fun begin(drawing: Drawing, tool: DrawingTool, point: PaperPoint, at: Long) {
        lastId = maxOf(lastId, drawing.lastId) + 1
        room = MAX_DRAWING_POINTS - drawing.pointCount
        givenPoints = 0
        givenAt = at
        isHeld = true
        element = DrawingElement(
            id = lastId,
            kind = tool.kind,
            color = tool.ink,
            width = tool.width,
            isFilled = tool.isFilled,
            points = listOf(point.x, point.y),
        )
    }

    fun moveTo(point: PaperPoint) {
        val drawn = element ?: return
        element = when {
            drawn.kind != DrawingKind.PEN -> drawn.copy(points = drawn.points.take(2) + listOf(point.x, point.y))
            drawn.pointCount >= room || point.isCloseTo(drawn.points) -> return
            else -> drawn.copy(points = drawn.points + listOf(point.x, point.y))
        }
    }

    fun giveWhenDue(at: Long, onPiece: (DrawingElement) -> Unit) {
        if (element?.kind == DrawingKind.PEN && at - givenAt >= PIECE_MILLIS) {
            givenAt = at
            give(onPiece)
        }
    }

    fun end(onPiece: (DrawingElement) -> Unit) {
        isHeld = false
        // A shape that was only tapped has no size
        if (element?.let { it.kind != DrawingKind.PEN && it.pointCount < 2 } == true) element = null else give(onPiece)
    }

    /** From now on [drawing] has all of it. */
    fun leaveTo(drawing: Drawing) {
        if (!isHeld && drawing.lastId >= lastId) element = null
    }

    private fun give(onPiece: (DrawingElement) -> Unit) {
        val drawn = element ?: return
        drawn.points.drop(givenPoints * 2).chunked(MAX_PIECE_POINTS * 2).forEach { onPiece(drawn.copy(points = it)) }
        givenPoints = drawn.pointCount
    }
}

private data class PaperPoint(val x: Int, val y: Int) {
    fun isCloseTo(points: List<Int>): Boolean = abs(points[points.size - 2] - x) + abs(points.last() - y) < MIN_STEP
}

/**
 * A [DrawingCanvas] to draw on with one finger. Nothing on it stays unless the drawing it is given has it after [onPiece].
 *
 * @param isMirrored what the finger draws left appears right.
 * @param onHoldChange true while an element is under the finger: nothing else may change the drawing then.
 * @param canBegin false: no new element, but the current one can be finished.
 */
@Composable
internal fun DrawingPad(
    drawing: Drawing,
    tool: DrawingTool,
    onPiece: (DrawingElement) -> Unit,
    modifier: Modifier = Modifier,
    isMirrored: Boolean = false,
    canBegin: Boolean = true,
    fadesAfterMillis: Long? = null,
    onHoldChange: (Boolean) -> Unit = {},
) {
    val stroke = remember { PadStroke() }
    val currentDrawing by rememberUpdatedState(drawing)
    val currentTool by rememberUpdatedState(tool)
    val currentCanBegin by rememberUpdatedState(canBegin)
    val currentOnPiece by rememberUpdatedState(onPiece)
    val currentOnHoldChange by rememberUpdatedState(onHoldChange)
    LaunchedEffect(drawing) { stroke.leaveTo(drawing) }
    Box(
        modifier = modifier.pointerInput(isMirrored) {
            awaitEachGesture {
                val down = awaitFirstDown()
                if (!currentCanBegin) return@awaitEachGesture
                down.consume()
                stroke.begin(currentDrawing, currentTool, down.position.onPaper(size, isMirrored), down.uptimeMillis)
                currentOnHoldChange(true)
                try {
                    while (true) {
                        val change = awaitPointerEvent().changes.find { it.id == down.id } ?: break
                        change.positions().forEach { stroke.moveTo(it.onPaper(size, isMirrored)) }
                        change.consume()
                        stroke.giveWhenDue(change.uptimeMillis, currentOnPiece)
                        if (!change.pressed) break
                    }
                } finally {
                    stroke.end(currentOnPiece)
                    currentOnHoldChange(false)
                }
            }
        },
    ) {
        DrawingCanvas(drawing = drawing, fadesAfterMillis = fadesAfterMillis, stroke = { stroke.element })
    }
}

/** Also what a fast finger did between two frames. */
private fun PointerInputChange.positions(): List<Offset> = historical.map { it.position } + position

private fun Offset.onPaper(shown: IntSize, isMirrored: Boolean): PaperPoint {
    val left = (x / shown.width * PAPER_WIDTH).roundToInt().coerceIn(0, PAPER_WIDTH)
    return PaperPoint(
        x = if (isMirrored) PAPER_WIDTH - left else left,
        y = (y / shown.height * PAPER_HEIGHT).roundToInt().coerceIn(0, PAPER_HEIGHT),
    )
}
