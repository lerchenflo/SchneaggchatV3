package org.lerchenflo.schneaggchatv3mp.games.domain.gridrush

import org.lerchenflo.schneaggchatv3mp.games.domain.GameDifficulty
import org.lerchenflo.schneaggchatv3mp.games.domain.engine.ScoredGameRules
import kotlin.math.abs
import kotlin.math.max

private const val FULL_CLEAR_BONUS = 500
private const val EFFICIENCY_BONUS_PER_MOVE = 100

/** Logical tile colors; the screen maps them to actual render colors. */
enum class GridTileColor { A, B, C, D, E }

data class Cell(
    val row: Int,
    val col: Int,
)

data class GridRushGame(
    /** rows x cols grid, row 0 is the top; null = empty cell */
    val board: List<List<GridTileColor?>>,
    val parMoves: Int,
    val score: Int = 0,
    val movesUsed: Int = 0,
    /** Cells of the drag currently in progress, in drag order */
    val dragPath: List<Cell> = emptyList(),
    val isOver: Boolean = false,
    /** The whole board was cleared; a run can also end in a dead end. */
    val won: Boolean = false,
) {
    val rows: Int get() = board.size
    val cols: Int get() = board[0].size

    /** A chain only clears when it contains at least two tiles */
    val dragValid: Boolean get() = dragPath.size >= 2
}

sealed interface GridRushMove {
    data class StartChain(val cell: Cell) : GridRushMove
    data class ExtendChain(val cell: Cell) : GridRushMove
    data object DropChain : GridRushMove
    data object ClearChain : GridRushMove
}

class GridRushEngine : ScoredGameRules<GridRushGame, GridRushMove> {

    /** The daily board of [epochDay]: starting again on the same day gives the same board. */
    fun newGame(epochDay: Long, difficulty: GameDifficulty): GridRushGame {
        val generated = generateDailyBoard(epochDay, difficulty)
        return GridRushGame(board = generated.board, parMoves = generated.parMoves)
    }

    override fun apply(state: GridRushGame, move: GridRushMove): GridRushGame {
        if (state.isOver) return state
        return when (move) {
            is GridRushMove.StartChain -> startChain(state, move.cell)
            is GridRushMove.ExtendChain -> extendChain(state, move.cell)
            GridRushMove.DropChain -> state.copy(dragPath = emptyList())
            GridRushMove.ClearChain -> clearChain(state)
        }
    }

    override fun isOver(state: GridRushGame): Boolean = state.isOver

    override fun score(state: GridRushGame): Long = state.score.toLong()

    private fun startChain(state: GridRushGame, cell: Cell): GridRushGame {
        if (state.board.getOrNull(cell.row)?.getOrNull(cell.col) == null) return state
        return state.copy(dragPath = listOf(cell))
    }

    private fun extendChain(state: GridRushGame, cell: Cell): GridRushGame {
        val path = state.dragPath
        return when {
            path.isEmpty() || cell == path.last() -> state
            // Dragging back onto the previous cell removes the last one (undo by backtracking)
            path.size >= 2 && cell == path[path.size - 2] -> state.copy(dragPath = path.dropLast(1))
            isValidExtension(state.board, path, cell) -> state.copy(dragPath = path + cell)
            else -> state
        }
    }

    private fun clearChain(state: GridRushGame): GridRushGame {
        if (!state.dragValid) return state.copy(dragPath = emptyList())
        val board = removeChain(state.board, state.dragPath)
        val movesUsed = state.movesUsed + 1
        val won = isBoardEmpty(board)
        val bonus = if (won) FULL_CLEAR_BONUS + EFFICIENCY_BONUS_PER_MOVE * max(0, state.parMoves - movesUsed) else 0
        return state.copy(
            board = board,
            dragPath = emptyList(),
            score = state.score + chainScore(state.dragPath.size) + bonus,
            movesUsed = movesUsed,
            won = won,
            isOver = won || !hasAnyValidChain(board),
        )
    }
}

/** Points for clearing a chain of [n] tiles. */
private fun chainScore(n: Int): Int = n * (n - 1) * 10

/** Whether [next] may be appended to [path]: adjacent, same color, unused, non-empty. */
private fun isValidExtension(board: List<List<GridTileColor?>>, path: List<Cell>, next: Cell): Boolean {
    if (path.isEmpty()) return false
    if (next.row !in board.indices || next.col !in board[0].indices) return false
    val color = board[path.first().row][path.first().col] ?: return false
    val last = path.last()
    return abs(next.row - last.row) + abs(next.col - last.col) == 1 &&
            board[next.row][next.col] == color &&
            next !in path
}

/** Removes the chain cells and lets the remaining tiles fall down per column. */
private fun removeChain(board: List<List<GridTileColor?>>, path: List<Cell>): List<List<GridTileColor?>> {
    val rows = board.size
    val cols = board[0].size
    val result = Array(rows) { row -> Array(cols) { col -> board[row][col] } }
    path.forEach { cell -> result[cell.row][cell.col] = null }
    for (col in 0 until cols) {
        val stack = (0 until rows).mapNotNull { row -> result[row][col] }
        for (row in 0 until rows) {
            val fromBottom = rows - 1 - row
            result[row][col] = if (fromBottom < stack.size) stack[stack.size - 1 - fromBottom] else null
        }
    }
    return result.map { it.toList() }
}

private fun isBoardEmpty(board: List<List<GridTileColor?>>): Boolean =
    board.all { row -> row.all { it == null } }

/** True while any two orthogonally adjacent tiles share a color (a 2-chain is always clearable). */
private fun hasAnyValidChain(board: List<List<GridTileColor?>>): Boolean {
    for (row in board.indices) {
        for (col in board[row].indices) {
            val color = board[row][col] ?: continue
            if (row + 1 < board.size && board[row + 1][col] == color) return true
            if (col + 1 < board[row].size && board[row][col + 1] == color) return true
        }
    }
    return false
}
