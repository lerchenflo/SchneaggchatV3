package org.lerchenflo.schneaggchatv3mp.games.presentation.live.chess

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.domain.live.CHESS_BOARD_SIZE
import org.lerchenflo.schneaggchatv3mp.games.domain.live.ChessColor
import org.lerchenflo.schneaggchatv3mp.games.domain.live.ChessPiece
import org.lerchenflo.schneaggchatv3mp.games.domain.live.ChessPieceKind
import org.lerchenflo.schneaggchatv3mp.games.domain.live.ChessSquare
import org.lerchenflo.schneaggchatv3mp.games.domain.live.ChessTable

private const val DARK_SQUARE_TINT = 0.45f
private const val MARK_ALPHA = 0.55f
private const val LAST_MOVE_ALPHA = 0.3f

/** The board from the side of [bottomColor]. Marked are the last move, a king in check, and where the selected piece may go. */
@Composable
internal fun ChessBoard(
    table: ChessTable,
    bottomColor: ChessColor,
    selected: ChessSquare?,
    targets: Set<ChessSquare>,
    onSquareClick: (ChessSquare) -> Unit,
    modifier: Modifier = Modifier,
) {
    val pieces = table.pieces.associateBy { it.square }
    val checkedKing = table.seats.find { it.seat == table.checkedSeat }?.let { seat -> table.pieces.find { it.color == seat.color && it.kind == ChessPieceKind.KING } }
    val squareColors = chessSquareColors()
    BoxWithConstraints(contentAlignment = Alignment.Center, modifier = modifier.fillMaxSize()) {
        val squareSize = minOf(maxWidth, maxHeight) / CHESS_BOARD_SIZE
        Box(modifier = Modifier.size(squareSize * CHESS_BOARD_SIZE).clip(MaterialTheme.shapes.small)) {
            allSquares.forEach { square ->
                val mark = when (square) {
                    selected -> MaterialTheme.colorScheme.secondary.copy(alpha = MARK_ALPHA)
                    checkedKing?.square -> MaterialTheme.colorScheme.error.copy(alpha = MARK_ALPHA)
                    table.lastMove?.from, table.lastMove?.to -> MaterialTheme.colorScheme.secondary.copy(alpha = LAST_MOVE_ALPHA)
                    else -> Color.Transparent
                }
                Square(
                    square = square,
                    piece = pieces[square],
                    color = squareColors[(square.row + square.column) % 2].let(mark::compositeOver),
                    isSelected = square == selected,
                    isTarget = square in targets,
                    size = squareSize,
                    onClick = { onSquareClick(square) },
                    modifier = Modifier.offset(x = squareSize * square.shownColumn(bottomColor), y = squareSize * square.shownRow(bottomColor)),
                )
            }
            table.pieces.forEach { piece ->
                key(piece.id) { SlidingPiece(piece = piece, bottomColor = bottomColor, squareSize = squareSize) }
            }
        }
    }
}

private val allSquares = List(CHESS_BOARD_SIZE * CHESS_BOARD_SIZE) { ChessSquare(row = it / CHESS_BOARD_SIZE, column = it % CHESS_BOARD_SIZE) }

private fun ChessSquare.shownRow(bottomColor: ChessColor): Int = if (bottomColor == ChessColor.WHITE) row else CHESS_BOARD_SIZE - 1 - row

private fun ChessSquare.shownColumn(bottomColor: ChessColor): Int = if (bottomColor == ChessColor.WHITE) column else CHESS_BOARD_SIZE - 1 - column

/** The light one first: a8 is a light square. */
@Composable
private fun chessSquareColors(): List<Color> {
    val colors = MaterialTheme.colorScheme
    return listOf(colors.surfaceContainerHighest, lerp(colors.surface, colors.primary, DARK_SQUARE_TINT)).sortedByDescending { it.luminance() }
}

@Composable
private fun Square(
    square: ChessSquare,
    piece: ChessPiece?,
    color: Color,
    isSelected: Boolean,
    isTarget: Boolean,
    size: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val description = listOfNotNull(square.name, piece?.let { stringResource(it.kind.title) }).joinToString(" ")
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .background(color)
            .clickable(onClick = onClick)
            .semantics {
                contentDescription = description
                selected = isSelected
            },
    ) {
        val dotColor = MaterialTheme.colorScheme.onSurface.copy(alpha = MARK_ALPHA)
        if (isTarget && piece == null) Box(modifier = Modifier.size(size * 0.3f).background(dotColor, CircleShape))
        // A ring around what can be captured
        if (isTarget && piece != null) Box(modifier = Modifier.fillMaxSize().padding(size * 0.03f).border(size * 0.08f, dotColor, CircleShape))
    }
}

/** Taps go through to the square below. */
@Composable
private fun SlidingPiece(piece: ChessPiece, bottomColor: ChessColor, squareSize: Dp) {
    val x by animateDpAsState(squareSize * piece.square.shownColumn(bottomColor))
    val y by animateDpAsState(squareSize * piece.square.shownRow(bottomColor))
    ChessPieceImage(kind = piece.kind, color = piece.color, size = squareSize, modifier = Modifier.offset(x = x, y = y))
}

@Preview
@Composable
private fun ChessBoardPreview() {
    val state = previewChessState()
    SchneaggchatTheme {
        state.table?.let { ChessBoard(table = it, bottomColor = ChessColor.WHITE, selected = state.selected, targets = state.targets, onSquareClick = {}) }
    }
}
