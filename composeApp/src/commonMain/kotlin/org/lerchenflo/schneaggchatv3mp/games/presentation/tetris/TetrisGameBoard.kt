package org.lerchenflo.schneaggchatv3mp.games.presentation.tetris

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.random.Random
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.domain.GameDifficulty
import org.lerchenflo.schneaggchatv3mp.games.domain.tetris.EMPTY_TETRIS_BOARD
import org.lerchenflo.schneaggchatv3mp.games.domain.tetris.TETRIS_COLUMNS
import org.lerchenflo.schneaggchatv3mp.games.domain.tetris.TETRIS_ROWS
import org.lerchenflo.schneaggchatv3mp.games.domain.tetris.TetrisBoard
import org.lerchenflo.schneaggchatv3mp.games.domain.tetris.TetrisCell
import org.lerchenflo.schneaggchatv3mp.games.domain.tetris.TetrisEngine
import org.lerchenflo.schneaggchatv3mp.games.domain.tetris.TetrisGame
import org.lerchenflo.schneaggchatv3mp.games.domain.tetris.TetrisGarbage
import org.lerchenflo.schneaggchatv3mp.games.domain.tetris.TetrisMove
import org.lerchenflo.schneaggchatv3mp.games.domain.tetris.Tetromino
import org.lerchenflo.schneaggchatv3mp.games.domain.tetris.TetrominoType
import org.lerchenflo.schneaggchatv3mp.games.domain.tetris.cell
import org.lerchenflo.schneaggchatv3mp.games.domain.tetris.risenBy

/** The colors of the original pieces, the same in every theme; [garbage] is the only one that follows it. */
private fun TetrisCell.color(garbage: Color): Color = when (this) {
    TetrisCell.I -> Color.Cyan
    TetrisCell.J -> Color.Blue
    TetrisCell.L -> Color(0xFFFFA500) // Orange
    TetrisCell.O -> Color.Yellow
    TetrisCell.S -> Color.Green
    TetrisCell.T -> Color.Magenta
    TetrisCell.Z -> Color.Red
    TetrisCell.GARBAGE -> garbage
}

/** The landed pieces, over the whole canvas. */
private fun DrawScope.drawCells(board: TetrisBoard, borderColor: Color, garbageColor: Color) {
    val cell = Size(size.width / TETRIS_COLUMNS, size.height / TETRIS_ROWS)
    board.forEachIndexed { rowIndex, row ->
        row.forEachIndexed { colIndex, filled ->
            if (filled != null) {
                val topLeft = Offset(colIndex * cell.width, rowIndex * cell.height)
                drawRect(color = filled.color(garbageColor), topLeft = topLeft, size = cell)
                drawRect(color = borderColor, topLeft = topLeft, size = cell, style = Stroke(width = 1.dp.toPx()))
            }
        }
    }
}

/** Only the landed pieces, for the boards of others. */
@Composable
internal fun TetrisBoardPicture(board: TetrisBoard, modifier: Modifier = Modifier) {
    val colorScheme = MaterialTheme.colorScheme
    Canvas(
        modifier = modifier
            .aspectRatio(TETRIS_COLUMNS.toFloat() / TETRIS_ROWS)
            .background(colorScheme.surface)
            .border(1.dp, colorScheme.outlineVariant),
    ) {
        drawCells(board, borderColor = colorScheme.surface, garbageColor = colorScheme.outline)
    }
}

/**
 * Shows the piece that will spawn next. All pieces are drawn on the same
 * 4-cell grid so they keep a consistent scale instead of the I piece
 * appearing smaller than the O piece.
 */
@Composable
internal fun NextPiecePreview(
    piece: Tetromino,
    modifier: Modifier = Modifier,
    size: Dp = 64.dp,
) {
    val backgroundColor = MaterialTheme.colorScheme.scrim.copy(alpha = 0.6f)
    val cellBorderColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
    val garbageColor = MaterialTheme.colorScheme.outline

    Canvas(
        modifier = modifier
            .size(size)
            .background(backgroundColor, RoundedCornerShape(8.dp))
            .padding(6.dp)
    ) {
        val shape = piece.getShape()
        val minRow = shape.minOf { it.first }
        val maxRow = shape.maxOf { it.first }
        val minCol = shape.minOf { it.second }
        val maxCol = shape.maxOf { it.second }

        val cell = minOf(this.size.width, this.size.height) / 4f
        // Center the piece's bounding box inside the preview
        val originX = (this.size.width - (maxCol - minCol + 1) * cell) / 2f
        val originY = (this.size.height - (maxRow - minRow + 1) * cell) / 2f

        shape.forEach { (rOffset, cOffset) ->
            val topLeft = Offset(
                originX + (cOffset - minCol) * cell,
                originY + (rOffset - minRow) * cell
            )
            drawRect(
                color = piece.type.cell.color(garbageColor),
                topLeft = topLeft,
                size = Size(cell, cell)
            )
            drawRect(
                color = cellBorderColor,
                topLeft = topLeft,
                size = Size(cell, cell),
                style = Stroke(width = 1.dp.toPx())
            )
        }
    }
}

/** Axis a drag gesture has committed to, so horizontal swipes never trigger the soft drop. */
private enum class DragAxis { Undecided, Horizontal, Vertical }

@Composable
internal fun TetrisGameBoard(
    game: TetrisGame,
    onMove: (TetrisMove) -> Unit,
) {
    // Determine cell size based on screen width/height available
    // Tetris board is 10x20

    val colorScheme = MaterialTheme.colorScheme
    val boardBackgroundColor = colorScheme.surface
    val cellBorderColor = colorScheme.onSurface.copy(alpha = 0.2f)
    val ghostHighlightColor = colorScheme.onSurface
    val currentPieceBorderColor = colorScheme.onSurface.copy(alpha = 0.5f)
    val gridLineColor = colorScheme.onSurface.copy(alpha = 0.3f)
    val garbageColor = colorScheme.outline

    Canvas(
        modifier = Modifier
            .aspectRatio(TETRIS_COLUMNS.toFloat() / TETRIS_ROWS)
            .fillMaxSize()
            .background(boardBackgroundColor)
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { onMove(TetrisMove.ROTATE) },
                    onLongPress = { onMove(TetrisMove.HARD_DROP) }
                )
            }
            .pointerInput(Unit) {
                // One cell of travel moves the piece one cell, so it follows the
                // finger like in the original Tetris app.
                val cellWidth = (size.width.toFloat() / TETRIS_COLUMNS).coerceAtLeast(1f)
                // A gesture locks onto an axis once it has moved a small fraction of a
                // cell in a clear direction. Without this, the vertical drift of a
                // left/right swipe would start the soft drop and speed the game up.
                val axisLockThreshold = cellWidth / 7f

                var horizontalAccumulator = 0f
                var verticalAccumulator = 0f
                var axis = DragAxis.Undecided
                var hasHardDroppedInCurrentDrag = false

                detectDragGestures(
                    onDragStart = {
                        horizontalAccumulator = 0f
                        verticalAccumulator = 0f
                        axis = DragAxis.Undecided
                        hasHardDroppedInCurrentDrag = false
                    },
                    onDragEnd = {
                        onMove(TetrisMove.SOFT_DROP_END)
                    },
                    onDragCancel = {
                        // Without this the soft drop would stay latched on and the
                        // game would keep running at 10x speed.
                        onMove(TetrisMove.SOFT_DROP_END)
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        horizontalAccumulator += dragAmount.x
                        verticalAccumulator += dragAmount.y

                        if (axis == DragAxis.Undecided) {
                            val absHorizontal = abs(horizontalAccumulator)
                            val absVertical = abs(verticalAccumulator)
                            if (absHorizontal >= axisLockThreshold && absHorizontal > absVertical) {
                                axis = DragAxis.Horizontal
                                verticalAccumulator = 0f
                            } else if (absVertical >= axisLockThreshold && absVertical > absHorizontal) {
                                axis = DragAxis.Vertical
                                horizontalAccumulator = 0f
                            }
                        }

                        when (axis) {
                            DragAxis.Horizontal -> {
                                while (horizontalAccumulator >= cellWidth) {
                                    onMove(TetrisMove.RIGHT)
                                    horizontalAccumulator -= cellWidth
                                }
                                while (horizontalAccumulator <= -cellWidth) {
                                    onMove(TetrisMove.LEFT)
                                    horizontalAccumulator += cellWidth
                                }
                            }
                            // Dragging back up above the start point releases the soft drop again
                            DragAxis.Vertical -> {
                                if (hasHardDroppedInCurrentDrag) return@detectDragGestures

                                val timeDelta = change.uptimeMillis - change.previousUptimeMillis
                                val yVelocity = if (timeDelta > 0) dragAmount.y / timeDelta else 0f
                                val fastSwipeThreshold = cellWidth * 0.025f

                                if (yVelocity > fastSwipeThreshold) {
                                    onMove(TetrisMove.SOFT_DROP_END)
                                    onMove(TetrisMove.HARD_DROP)
                                    hasHardDroppedInCurrentDrag = true
                                } else if (verticalAccumulator > 0f) {
                                    onMove(TetrisMove.SOFT_DROP_START)
                                } else {
                                    onMove(TetrisMove.SOFT_DROP_END)
                                }
                            }
                            DragAxis.Undecided -> Unit
                        }
                    }
                )
            }
    ) {
        val cellWidth = size.width / TETRIS_COLUMNS
        val cellHeight = size.height / TETRIS_ROWS

        drawCells(game.board, cellBorderColor, garbageColor)

        // Draw ghost piece: outline where the current piece would land
        game.currentPiece?.let { piece ->
            val landingRow = game.landingRow() ?: return@let
            if (landingRow == game.pieceRow) return@let // Piece already at its landing spot

            piece.getShape().forEach { (rOffset, cOffset) ->
                val drawRow = landingRow + rOffset
                val drawCol = game.pieceCol + cOffset

                if (drawRow >= 0) {
                    // Lighter, washed-out version of the falling piece's color
                    val ghostColor = lerp(piece.type.cell.color(garbageColor), ghostHighlightColor, 0.55f)
                    drawRect(
                        color = ghostColor.copy(alpha = 0.35f),
                        topLeft = Offset(drawCol * cellWidth, drawRow * cellHeight),
                        size = Size(cellWidth, cellHeight)
                    )
                    drawRect(
                        color = ghostColor.copy(alpha = 0.7f),
                        topLeft = Offset(drawCol * cellWidth, drawRow * cellHeight),
                        size = Size(cellWidth, cellHeight),
                        style = Stroke(width = 2.dp.toPx())
                    )
                }
            }
        }

        // Draw Current Piece
        game.currentPiece?.let { piece ->
            piece.getShape().forEach { (rOffset, cOffset) ->
                val drawRow = game.pieceRow + rOffset
                val drawCol = game.pieceCol + cOffset

                if (drawRow >= 0) { // Don't draw if above board (shouldn't really happen but safety)
                    drawRect(
                        color = piece.type.cell.color(garbageColor),
                        topLeft = Offset(drawCol * cellWidth, drawRow * cellHeight),
                        size = Size(cellWidth, cellHeight)
                    )
                    drawRect(
                        color = currentPieceBorderColor,
                        topLeft = Offset(drawCol * cellWidth, drawRow * cellHeight),
                        size = Size(cellWidth, cellHeight),
                        style = Stroke(width = 2.dp.toPx())
                    )
                }
            }
        }

        // Draw Grid Lines (Optional, but helps visualization)
        for (i in 0..TETRIS_COLUMNS) {
            drawLine(
                color = gridLineColor,
                start = Offset(i * cellWidth, 0f),
                end = Offset(i * cellWidth, size.height)
            )
        }
        for (i in 0..TETRIS_ROWS) {
            drawLine(
                color = gridLineColor,
                start = Offset(0f, i * cellHeight),
                end = Offset(size.width, i * cellHeight)
            )
        }
    }
}

@Preview
@Composable
private fun TetrisGameBoardPreview() {
    val engine = TetrisEngine(Random(1))
    val game = (1..5).fold(engine.newGame(GameDifficulty.MEDIUM)) { game, _ -> engine.apply(game, TetrisMove.HARD_DROP) }
    SchneaggchatTheme { TetrisGameBoard(game = game, onMove = {}) }
}

@Preview
@Composable
private fun TetrisBoardPicturePreview() {
    val board = EMPTY_TETRIS_BOARD.risenBy(listOf(TetrisGarbage(fromPiece = 0, rows = 3, hole = 4))) ?: return
    SchneaggchatTheme { TetrisBoardPicture(board = board, modifier = Modifier.width(80.dp)) }
}

@Preview
@Composable
private fun NextPiecePreviewPreview() {
    SchneaggchatTheme { NextPiecePreview(piece = Tetromino(TetrominoType.T)) }
}
