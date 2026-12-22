package org.lerchenflo.schneaggchatv3mp.games.presentation.honeycomb

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import org.lerchenflo.schneaggchatv3mp.games.domain.honeycomb.HexBoard
import org.lerchenflo.schneaggchatv3mp.games.domain.honeycomb.HexCell
import org.lerchenflo.schneaggchatv3mp.games.domain.honeycomb.HoneycombBoard
import org.lerchenflo.schneaggchatv3mp.games.domain.honeycomb.neighbourPositions
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

private val SQRT3 = sqrt(3f)

/** Centre angle (degrees, y down) of the edge towards each neighbour of [neighbourPositions], same order. */
private val EDGE_ANGLES = floatArrayOf(0f, -60f, -120f, 180f, 120f, 60f)

/** Where the small note numbers 1..5 sit in a cell, as a share of the hex size: 3 on top, 2 below. */
private val NOTE_POSITIONS = listOf(
    Offset(-0.45f, -0.28f), Offset(0f, -0.28f), Offset(0.45f, -0.28f),
    Offset(-0.23f, 0.3f), Offset(0.23f, 0.3f),
)

/** Colors of one board drawing, all from the theme. */
private class BoardColors(
    val areas: List<Color>,
    val cellLine: Color,
    val areaLine: Color,
    val given: Color,
    val entered: Color,
    val conflict: Color,
    val selected: Color,
    val maybe: Color,
    val notHere: Color,
)

/**
 * The honeycomb board: theme-colored areas with thick borders, numbers and both kinds of notes.
 * A tap selects one cell, dragging one finger paints over several ([onCellsPaint] once it is lifted).
 * Two fingers zoom and move the board (for the big boards on a phone).
 */
@Composable
fun HoneycombBoardView(
    board: HoneycombBoard,
    selectedCells: Set<Int>,
    onCellTap: (Int) -> Unit,
    onCellsPaint: (Set<Int>) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val colors = remember(colorScheme) {
        BoardColors(
            // The container colors of some themes are nearly the same: tint the surface with the accents instead
            areas = listOf(colorScheme.primary, colorScheme.tertiary, colorScheme.secondary, colorScheme.inverseSurface)
                .map { it.copy(alpha = AREA_TINT).compositeOver(colorScheme.surface) },
            cellLine = colorScheme.outline.copy(alpha = 0.5f),
            areaLine = colorScheme.onSurface,
            given = colorScheme.onSurface,
            entered = colorScheme.onSurface,
            conflict = colorScheme.error,
            selected = colorScheme.primary,
            maybe = colorScheme.onSurfaceVariant,
            notHere = colorScheme.error,
        )
    }
    val textMeasurer = rememberTextMeasurer()
    var scale by remember { mutableFloatStateOf(1f) }
    var pan by remember { mutableStateOf(Offset.Zero) }
    // Under the finger right now; dropped when a second finger turns the drag into a zoom
    var paintedCells by remember { mutableStateOf(emptySet<Int>()) }
    val currentOnCellTap by rememberUpdatedState(onCellTap)
    val currentOnCellsPaint by rememberUpdatedState(onCellsPaint)

    Box(
        modifier = modifier.pointerInput(board.puzzle.radius) {
            detectTwoFingerTransform { panChange, zoomChange ->
                scale = (scale * zoomChange).coerceIn(1f, MAX_ZOOM)
                pan = if (scale == 1f) Offset.Zero else pan + panChange
            }
        }
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    translationX = pan.x
                    translationY = pan.y
                }
                .pointerInput(board.puzzle.radius) {
                    detectTapOrPaint(
                        hexBoard = board.puzzle.board,
                        radius = board.puzzle.radius,
                        onTap = { currentOnCellTap(it) },
                        onPaintChange = { paintedCells = it },
                        onPaintEnd = { currentOnCellsPaint(it) },
                    )
                }
        ) {
            val layout = HexLayout.fit(board.puzzle.radius, size)
            drawBoard(board, selectedCells + paintedCells, layout, colors, textMeasurer)
        }
    }
}

private suspend fun PointerInputScope.detectTwoFingerTransform(onTransform: (pan: Offset, zoom: Float) -> Unit) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false)
        do {
            val event = awaitPointerEvent()
            if (event.changes.count { it.pressed } >= 2) {
                onTransform(event.calculatePan(), event.calculateZoom())
                event.changes.forEach { it.consume() }
            }
        } while (event.changes.any { it.pressed })
    }
}

/**
 * One finger: a tap calls [onTap], a drag reports the cells painted so far to [onPaintChange] and all
 * of them to [onPaintEnd] when the finger is lifted. A second finger ends it without a result.
 */
private suspend fun PointerInputScope.detectTapOrPaint(
    hexBoard: HexBoard,
    radius: Int,
    onTap: (Int) -> Unit,
    onPaintChange: (Set<Int>) -> Unit,
    onPaintEnd: (Set<Int>) -> Unit,
) {
    awaitEachGesture {
        val down = awaitFirstDown()
        val layout = HexLayout.fit(radius, Size(size.width.toFloat(), size.height.toFloat()))
        var lastPosition = down.position
        var isPainting = false
        var painted = emptySet<Int>()
        try {
            while (true) {
                val event = awaitPointerEvent()
                val change = event.changes.firstOrNull { it.id == down.id }
                if (change == null || change.isConsumed || event.changes.count { it.pressed } > 1) return@awaitEachGesture
                if (!change.pressed) {
                    change.consume()
                    if (isPainting) onPaintEnd(painted) else hexBoard.indexOf(layout.cellAt(down.position))?.let(onTap)
                    return@awaitEachGesture
                }
                if ((change.position - down.position).getDistance() > viewConfiguration.touchSlop) isPainting = true
                if (isPainting) {
                    change.consume()
                    painted = painted + layout.cellsBetween(lastPosition, change.position).mapNotNull { hexBoard.indexOf(it) }
                    lastPosition = change.position
                    onPaintChange(painted)
                }
            }
        } finally {
            onPaintChange(emptySet())
        }
    }
}

/** Pixel geometry of a pointy-top hex board fitted into the canvas. */
private class HexLayout(val hexSize: Float, val origin: Offset) {

    fun centerOf(cell: HexCell): Offset = Offset(
        origin.x + hexSize * SQRT3 * (cell.q + cell.r / 2f),
        origin.y + hexSize * 1.5f * cell.r,
    )

    fun corner(center: Offset, angleDegrees: Float, inset: Float = 0f): Offset {
        val radians = angleDegrees * PI.toFloat() / 180f
        val distance = hexSize - inset
        return Offset(center.x + distance * cos(radians), center.y + distance * sin(radians))
    }

    /** The cell under [position], by rounding the fractional cube coordinates. */
    fun cellAt(position: Offset): HexCell {
        val x = (position.x - origin.x) / hexSize
        val y = (position.y - origin.y) / hexSize
        val q = SQRT3 / 3f * x - y / 3f
        val r = 2f / 3f * y
        val s = -q - r
        var roundedQ = q.roundToInt()
        var roundedR = r.roundToInt()
        val roundedS = s.roundToInt()
        val qDiff = abs(roundedQ - q)
        val rDiff = abs(roundedR - r)
        val sDiff = abs(roundedS - s)
        if (qDiff > rDiff && qDiff > sDiff) roundedQ = -roundedR - roundedS
        else if (rDiff > sDiff) roundedR = -roundedQ - roundedS
        return HexCell(roundedQ, roundedR)
    }

    /** Every cell on the straight line, so a fast swipe leaves no gaps. */
    fun cellsBetween(start: Offset, end: Offset): Set<HexCell> {
        val steps = ceil((end - start).getDistance() / (hexSize / 2f)).toInt().coerceAtLeast(1)
        return (0..steps).mapTo(mutableSetOf()) { step -> cellAt(start + (end - start) * (step / steps.toFloat())) }
    }

    companion object {
        fun fit(radius: Int, canvas: Size): HexLayout {
            val byWidth = canvas.width / (SQRT3 * (2 * radius + 1))
            val byHeight = canvas.height / (3f * radius + 2f)
            return HexLayout(min(byWidth, byHeight), Offset(canvas.width / 2f, canvas.height / 2f))
        }
    }
}

private fun DrawScope.drawBoard(
    board: HoneycombBoard,
    selectedCells: Set<Int>,
    layout: HexLayout,
    colors: BoardColors,
    textMeasurer: TextMeasurer,
) {
    val puzzle = board.puzzle
    val cells = puzzle.board.cells
    val thinLine = layout.hexSize * 0.04f
    val thickLine = layout.hexSize * 0.12f

    cells.forEachIndexed { index, cell ->
        val center = layout.centerOf(cell)
        val hexPath = hexPath(layout, center)
        drawPath(hexPath, colors.areas[puzzle.areaColors[puzzle.areaOf[index]]])
        drawPath(hexPath, colors.cellLine, style = Stroke(width = thinLine))
    }
    // Area borders after all fills, so no neighbouring fill covers them
    cells.forEachIndexed { index, cell ->
        val center = layout.centerOf(cell)
        val neighbourByDirection = cell.neighbourPositions().map { puzzle.board.indexOf(it) }
        neighbourByDirection.forEachIndexed { direction, neighbour ->
            if (neighbour == null || puzzle.areaOf[neighbour] != puzzle.areaOf[index]) {
                val angle = EDGE_ANGLES[direction]
                drawLine(colors.areaLine, layout.corner(center, angle - 30f), layout.corner(center, angle + 30f), thickLine, StrokeCap.Round)
            }
        }
    }
    cells.forEachIndexed { index, cell ->
        val center = layout.centerOf(cell)
        if (index in selectedCells) {
            drawPath(hexPath(layout, center, inset = thickLine * 1.2f), colors.selected, style = Stroke(width = thickLine))
        }
        val number = board.numbers[index]
        if (number != 0) {
            val color = when {
                index in board.conflicts -> colors.conflict
                board.isLocked(index) -> colors.given
                else -> colors.entered
            }
            val weight = if (puzzle.isGiven(index)) FontWeight.Bold else FontWeight.Medium
            drawCentered(textMeasurer, number.toString(), center, TextStyle(fontSize = (layout.hexSize * 0.95f).toSp(), fontWeight = weight), color)
        } else {
            drawNotes(textMeasurer, board.maybeNotes[index], board.notHereNotes[index], center, layout.hexSize, colors)
        }
    }
}

private fun DrawScope.drawNotes(
    textMeasurer: TextMeasurer,
    maybe: Int,
    notHere: Int,
    center: Offset,
    hexSize: Float,
    colors: BoardColors,
) {
    val style = TextStyle(fontSize = (hexSize * 0.38f).toSp(), fontWeight = FontWeight.Medium)
    NOTE_POSITIONS.forEachIndexed { slot, position ->
        val number = slot + 1
        val bit = 1 shl number
        val spot = Offset(center.x + position.x * hexSize, center.y + position.y * hexSize)
        when {
            maybe and bit != 0 -> drawCentered(textMeasurer, number.toString(), spot, style, colors.maybe)
            notHere and bit != 0 -> {
                drawCentered(textMeasurer, number.toString(), spot, style, colors.notHere)
                val half = hexSize * 0.14f
                drawLine(colors.notHere, Offset(spot.x - half, spot.y + half), Offset(spot.x + half, spot.y - half), hexSize * 0.05f, StrokeCap.Round)
            }
        }
    }
}

/** The color goes to drawText, not into [style] (same as the crossword board). */
private fun DrawScope.drawCentered(textMeasurer: TextMeasurer, text: String, center: Offset, style: TextStyle, color: Color) {
    val measured = textMeasurer.measure(AnnotatedString(text), style)
    drawText(
        textLayoutResult = measured,
        color = color,
        topLeft = Offset(center.x - measured.size.width / 2f, center.y - measured.size.height / 2f),
    )
}

private fun hexPath(layout: HexLayout, center: Offset, inset: Float = 0f): Path = Path().apply {
    for (corner in 0 until 6) {
        val point = layout.corner(center, 60f * corner - 30f, inset)
        if (corner == 0) moveTo(point.x, point.y) else lineTo(point.x, point.y)
    }
    close()
}

private const val MAX_ZOOM = 3f

/** How strongly an accent color tints an area. */
private const val AREA_TINT = 0.45f
