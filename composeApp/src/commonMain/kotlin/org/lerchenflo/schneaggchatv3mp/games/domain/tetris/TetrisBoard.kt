package org.lerchenflo.schneaggchatv3mp.games.domain.tetris

const val TETRIS_COLUMNS = 10
const val TETRIS_ROWS = 20

/** What fills a square of the board: a landed piece, or a row an opponent sent. */
enum class TetrisCell { I, J, L, O, S, T, Z, GARBAGE }

val TetrominoType.cell: TetrisCell
    get() = when (this) {
        TetrominoType.I -> TetrisCell.I
        TetrominoType.J -> TetrisCell.J
        TetrominoType.L -> TetrisCell.L
        TetrominoType.O -> TetrisCell.O
        TetrominoType.S -> TetrisCell.S
        TetrominoType.T -> TetrisCell.T
        TetrominoType.Z -> TetrisCell.Z
    }

/** [TETRIS_ROWS] rows of [TETRIS_COLUMNS] cells, the first one at the top; null = empty. */
typealias TetrisBoard = List<List<TetrisCell?>>

val EMPTY_TETRIS_BOARD: TetrisBoard = List(TETRIS_ROWS) { List(TETRIS_COLUMNS) { null } }

/**
 * [rows] rows with one [hole] an opponent sent. They push the board up with the first piece from
 * [fromPiece] on that clears nothing.
 */
data class TetrisGarbage(val fromPiece: Int, val rows: Int, val hole: Int)

/** The full rows are gone, everything above moved down. */
fun TetrisBoard.withoutFullRows(): TetrisBoard {
    val remaining = filterNot { row -> row.all { it != null } }
    return EMPTY_TETRIS_BOARD.take(TETRIS_ROWS - remaining.size) + remaining
}

/** Null when something was pushed out at the top. */
fun TetrisBoard.risenBy(garbage: List<TetrisGarbage>): TetrisBoard? = garbage.fold(this as TetrisBoard?) { board, sent ->
    val pushedOut = board?.take(sent.rows) ?: return null
    if (pushedOut.any { row -> row.any { it != null } }) return null
    board.drop(sent.rows) + List(sent.rows) { List(TETRIS_COLUMNS) { column -> TetrisCell.GARBAGE.takeIf { column != sent.hole } } }
}

/** Rows cleared by the player take away the oldest garbage first. */
fun List<TetrisGarbage>.weakenedBy(rows: Int): List<TetrisGarbage> {
    var left = rows
    return mapNotNull { sent ->
        val taken = minOf(left, sent.rows)
        left -= taken
        if (taken == sent.rows) null else sent.copy(rows = sent.rows - taken)
    }
}
