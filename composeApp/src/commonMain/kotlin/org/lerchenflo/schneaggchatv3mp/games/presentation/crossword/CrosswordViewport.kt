package org.lerchenflo.schneaggchatv3mp.games.presentation.crossword

import androidx.compose.animation.core.animate
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.util.lerp
import org.lerchenflo.schneaggchatv3mp.games.domain.crossword.CrosswordGame
import org.lerchenflo.schneaggchatv3mp.games.domain.crossword.CrosswordPuzzle
import kotlin.math.floor

private const val MAX_ZOOM = 1.8f
private const val WHEEL_ZOOM_STEP = 1.1f

/** So much of the cells around the current word stays visible, as a share of a cell. */
private const val SURROUNDINGS = 0.3f

/** Zoom differences below this are only rounding. */
private const val ZOOM_TOLERANCE = 1.01f

/** Which part of the grid is visible and how big. [readableCellSize]: from there on the clues in the cells can be read. */
@Stable
internal class CrosswordViewport(private val puzzle: CrosswordPuzzle, private val readableCellSize: Float) {
    var cellSize by mutableFloatStateOf(0f)
        private set

    /** Where the top left corner of the grid is. */
    var offset by mutableStateOf(Offset.Zero)
        private set
    var viewSize by mutableStateOf(Size.Zero)
        private set

    private var moveNumber = 0

    private val wholeGridCellSize: Float get() = minOf(viewSize.width / puzzle.cols, viewSize.height / puzzle.rows)
    private val zoomedInCellSize: Float get() = readableCellSize.coerceIn(wholeGridCellSize, maxCellSize())
    private val hasCluesInGrid = puzzle.clues.any { it.clueCell != null }
    val isWholeGridShown: Boolean get() = cellSize <= wholeGridCellSize * ZOOM_TOLERANCE

    fun resize(size: Size) {
        viewSize = size
        if (cellSize > 0f) zoomTo(cellSize.coerceIn(wholeGridCellSize, maxCellSize()), offset)
    }

    fun cellAt(position: Offset): Int? {
        val col = floor((position.x - offset.x) / cellSize).toInt()
        val row = floor((position.y - offset.y) / cellSize).toInt()
        return if (row in 0 until puzzle.rows && col in 0 until puzzle.cols) row * puzzle.cols + col else null
    }

    fun dragAndZoom(centroid: Offset, pan: Offset, zoom: Float) {
        moveNumber++
        val newCellSize = (cellSize * zoom).coerceIn(wholeGridCellSize, maxCellSize())
        zoomTo(newCellSize, centroid - (centroid - offset) * (newCellSize / cellSize) + pan)
    }

    /** Moves the grid as little as possible so that the current word can be seen, the first time without a move. */
    suspend fun showCurrentWord(game: CrosswordGame) {
        if (viewSize == Size.Zero) return
        if (cellSize == 0f) {
            // Puzzles saved before the clues stood in the grid have nothing to read in it
            zoomTo(if (hasCluesInGrid) zoomedInCellSize else wholeGridCellSize, Offset.Zero)
            offset = offsetShowing(game, cellSize)
        } else {
            moveTo(cellSize, offsetShowing(game, cellSize))
        }
    }

    suspend fun showWholeGrid() = moveTo(wholeGridCellSize, Offset.Zero)

    suspend fun zoomIn(game: CrosswordGame) {
        val target = zoomedInCellSize
        moveTo(target, offsetShowing(game, target))
    }

    private fun maxCellSize() = maxOf(readableCellSize * MAX_ZOOM, wholeGridCellSize)

    private suspend fun moveTo(targetCellSize: Float, targetOffset: Offset) {
        val number = ++moveNumber
        val startCellSize = cellSize
        val startOffset = offset
        val target = inBounds(targetOffset, targetCellSize)
        if (startOffset == target && startCellSize == targetCellSize) return
        animate(0f, 1f) { progress, _ ->
            // A finger on the grid or a newer move has taken over
            if (number != moveNumber) return@animate
            cellSize = lerp(startCellSize, targetCellSize, progress)
            offset = lerp(startOffset, target, progress)
        }
    }

    private fun zoomTo(newCellSize: Float, newOffset: Offset) {
        cellSize = newCellSize
        offset = inBounds(newOffset, newCellSize)
    }

    private fun inBounds(offset: Offset, cellSize: Float) = Offset(
        x = axisInBounds(offset.x, puzzle.cols * cellSize, viewSize.width),
        y = axisInBounds(offset.y, puzzle.rows * cellSize, viewSize.height),
    )

    /** A grid smaller than the view stands in its middle. */
    private fun axisInBounds(offset: Float, gridLength: Float, viewLength: Float): Float =
        if (gridLength <= viewLength) (viewLength - gridLength) / 2 else offset.coerceIn(viewLength - gridLength, 0f)

    /** The selected cell counts more than the whole word when both have no room. */
    private fun offsetShowing(game: CrosswordGame, cellSize: Float): Offset {
        val clue = game.currentClue ?: return offset
        val keepsCenter = if (this.cellSize > 0f) cellSize / this.cellSize else 1f
        val viewCenter = Offset(viewSize.width / 2, viewSize.height / 2)
        val start = viewCenter - (viewCenter - offset) * keepsCenter
        val word = cellsRect(listOfNotNull(clue.clueCell, clue.cells.first(), clue.cells.last()), cellSize)
        val selected = cellsRect(listOf(game.selectedCell), cellSize)
        return inBounds(shiftedToShow(selected, shiftedToShow(word, start)), cellSize)
    }

    private fun cellsRect(cells: List<Int>, cellSize: Float): Rect {
        val cols = cells.map { it % puzzle.cols }
        val rows = cells.map { it / puzzle.cols }
        return Rect(
            left = (cols.min() - SURROUNDINGS) * cellSize,
            top = (rows.min() - SURROUNDINGS) * cellSize,
            right = (cols.max() + 1 + SURROUNDINGS) * cellSize,
            bottom = (rows.max() + 1 + SURROUNDINGS) * cellSize,
        )
    }

    private fun shiftedToShow(cells: Rect, offset: Offset) = Offset(
        x = axisShiftedToShow(cells.left, cells.right, offset.x, viewSize.width),
        y = axisShiftedToShow(cells.top, cells.bottom, offset.y, viewSize.height),
    )

    private fun axisShiftedToShow(start: Float, end: Float, offset: Float, viewLength: Float): Float = when {
        start + offset < 0f || end - start > viewLength -> -start
        end + offset > viewLength -> viewLength - end
        else -> offset
    }
}

/** Drag with one finger, zoom with two or the mouse wheel, tap a cell. */
internal fun Modifier.crosswordGestures(viewport: CrosswordViewport, onCellTapped: (Int) -> Unit): Modifier = this
    .onSizeChanged { viewport.resize(it.toSize()) }
    .pointerInput(viewport) {
        detectTransformGestures { centroid, pan, zoom, _ -> viewport.dragAndZoom(centroid, pan, zoom) }
    }
    .pointerInput(viewport, onCellTapped) {
        detectTapGestures { position -> viewport.cellAt(position)?.let(onCellTapped) }
    }
    .pointerInput(viewport) {
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent()
                val change = event.changes.firstOrNull() ?: continue
                if (event.type != PointerEventType.Scroll || change.scrollDelta.y == 0f) continue
                val zoom = if (change.scrollDelta.y < 0) WHEEL_ZOOM_STEP else 1 / WHEEL_ZOOM_STEP
                viewport.dragAndZoom(change.position, Offset.Zero, zoom)
                change.consume()
            }
        }
    }
