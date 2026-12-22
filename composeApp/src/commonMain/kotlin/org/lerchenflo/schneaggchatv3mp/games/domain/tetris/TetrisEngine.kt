package org.lerchenflo.schneaggchatv3mp.games.domain.tetris

import org.lerchenflo.schneaggchatv3mp.games.domain.GameDifficulty
import org.lerchenflo.schneaggchatv3mp.games.domain.engine.RealtimeGameRules
import kotlin.random.Random

const val TETRIS_COLUMNS = 10
const val TETRIS_ROWS = 20

/** Slightly below the top edge, so a new piece is visible right away. */
private const val SPAWN_ROW = 1
private const val SPAWN_COL = 4

/** The game gets faster every this many milliseconds, up to [MAX_SPEED_MULTIPLIER]. */
private const val SPEED_INCREASE_INTERVAL = 30_000L
private const val MAX_SPEED_MULTIPLIER = 3f

/** Share of the normal fall time while soft dropping: 10x faster. */
private const val SOFT_DROP_MULTIPLIER = 0.1f

/** Column shifts tried when a piece is rotated: in place first, then one off the wall to each side. */
private val WALL_KICKS = listOf(0, -1, 1)

enum class TetrisMove {
    LEFT,
    RIGHT,
    ROTATE,
    HARD_DROP,
    SOFT_DROP_START,
    SOFT_DROP_END,
}

data class TetrisGame(
    /** [TETRIS_ROWS] rows of [TETRIS_COLUMNS] cells; null = empty. */
    val board: List<List<TetrominoType?>> = List(TETRIS_ROWS) { emptyRow() },
    val currentPiece: Tetromino? = null,
    val nextPiece: Tetromino? = null,
    val pieceRow: Int = 0,
    val pieceCol: Int = 0,
    val score: Int = 0,
    val difficulty: GameDifficulty = GameDifficulty.MEDIUM,
    /** Play time so far; the falling speed grows with it. */
    val elapsedMillis: Long = 0L,
    /** Time since the current piece last fell by one row on its own. */
    val millisSinceFall: Long = 0L,
    val isSoftDropping: Boolean = false,
    /** A piece landed during a soft drop: the next one falls normally until the finger is lifted. */
    val isSoftDropBlocked: Boolean = false,
    val isOver: Boolean = false,
) {
    val isBoardEmpty: Boolean get() = board.all { row -> row.all { it == null } }

    /** Whether the piece fits at the given position on this board. */
    fun canPlace(piece: Tetromino, row: Int, col: Int): Boolean =
        piece.getShape().all { (rowOffset, colOffset) ->
            val targetRow = row + rowOffset
            val targetCol = col + colOffset

            targetRow < TETRIS_ROWS && targetCol in 0 until TETRIS_COLUMNS &&
                (targetRow < 0 || board[targetRow][targetCol] == null)
        }

    /** Row the current piece would land on if dropped straight down; null when no piece is active. */
    fun landingRow(): Int? {
        val piece = currentPiece ?: return null
        var row = pieceRow
        while (canPlace(piece, row + 1, pieceCol)) row++
        return row
    }
}

class TetrisEngine(
    private val random: Random = Random.Default,
) : RealtimeGameRules<TetrisGame, TetrisMove> {

    fun newGame(difficulty: GameDifficulty): TetrisGame = spawnPiece(TetrisGame(difficulty = difficulty))

    override fun apply(state: TetrisGame, move: TetrisMove): TetrisGame {
        if (state.isOver) return state
        return when (move) {
            TetrisMove.LEFT -> shift(state, -1)
            TetrisMove.RIGHT -> shift(state, 1)
            TetrisMove.ROTATE -> rotate(state)
            TetrisMove.HARD_DROP -> hardDrop(state)
            TetrisMove.SOFT_DROP_START -> if (state.isSoftDropBlocked) state else state.copy(isSoftDropping = true)
            TetrisMove.SOFT_DROP_END -> state.copy(isSoftDropping = false, isSoftDropBlocked = false)
        }
    }

    /** Lets the piece fall by one row once its fall time is up; [TetrisGame.elapsedMillis] is set by the caller's clock. */
    override fun tick(state: TetrisGame, deltaMillis: Long): TetrisGame {
        if (state.isOver) return state
        val millisSinceFall = state.millisSinceFall + deltaMillis
        if (millisSinceFall < fallInterval(state)) return state.copy(millisSinceFall = millisSinceFall)
        return moveDown(state.copy(millisSinceFall = 0L))
    }

    override fun isOver(state: TetrisGame): Boolean = state.isOver

    override fun score(state: TetrisGame): Long = state.score.toLong()

    private fun fallInterval(state: TetrisGame): Long {
        val interval = (baseFallInterval(state.difficulty) / speedMultiplier(state.elapsedMillis)).toLong()
        return if (state.isSoftDropping) (interval * SOFT_DROP_MULTIPLIER).toLong() else interval
    }

    private fun baseFallInterval(difficulty: GameDifficulty): Long = when (difficulty) {
        GameDifficulty.LOW -> 650L
        GameDifficulty.MEDIUM -> 500L
        GameDifficulty.HIGH -> 350L
    }

    private fun speedMultiplier(elapsedMillis: Long): Float =
        (1f + (elapsedMillis / SPEED_INCREASE_INTERVAL).toFloat()).coerceAtMost(MAX_SPEED_MULTIPLIER)

    private fun shift(state: TetrisGame, colOffset: Int): TetrisGame {
        val piece = state.currentPiece ?: return state
        val col = state.pieceCol + colOffset
        return if (state.canPlace(piece, state.pieceRow, col)) state.copy(pieceCol = col) else state
    }

    private fun moveDown(state: TetrisGame): TetrisGame {
        val piece = state.currentPiece ?: return state
        val row = state.pieceRow + 1
        return if (state.canPlace(piece, row, state.pieceCol)) state.copy(pieceRow = row) else lockPiece(state, piece)
    }

    private fun rotate(state: TetrisGame): TetrisGame {
        val rotated = state.currentPiece?.rotated() ?: return state
        val col = WALL_KICKS
            .map { state.pieceCol + it }
            .firstOrNull { state.canPlace(rotated, state.pieceRow, it) }
            ?: return state
        return state.copy(currentPiece = rotated, pieceCol = col)
    }

    private fun hardDrop(state: TetrisGame): TetrisGame {
        val piece = state.currentPiece ?: return state
        val row = state.landingRow() ?: return state
        return lockPiece(state.copy(pieceRow = row), piece)
    }

    private fun lockPiece(state: TetrisGame, piece: Tetromino): TetrisGame {
        val remainingRows = boardWithPiece(state, piece).filterNot { row -> row.all { it != null } }
        val clearedLines = TETRIS_ROWS - remainingRows.size
        return spawnPiece(
            state.copy(
                board = List(clearedLines) { emptyRow() } + remainingRows,
                score = state.score + lineScore(clearedLines),
                currentPiece = null,
                isSoftDropping = false,
                isSoftDropBlocked = state.isSoftDropBlocked || state.isSoftDropping,
            )
        )
    }

    private fun boardWithPiece(state: TetrisGame, piece: Tetromino): List<List<TetrominoType?>> {
        val board = state.board.map { it.toMutableList() }
        piece.getShape().forEach { (rowOffset, colOffset) ->
            val row = state.pieceRow + rowOffset
            val col = state.pieceCol + colOffset
            if (row in 0 until TETRIS_ROWS && col in 0 until TETRIS_COLUMNS) board[row][col] = piece.type
        }
        return board
    }

    private fun lineScore(clearedLines: Int): Int = when (clearedLines) {
        1 -> 100
        2 -> 300
        3 -> 500
        4 -> 800
        else -> 0
    }

    /** The previewed piece becomes the falling one; the game is over when there is no room for it. */
    private fun spawnPiece(state: TetrisGame): TetrisGame {
        val piece = state.nextPiece ?: randomPiece()
        if (!state.canPlace(piece, SPAWN_ROW, SPAWN_COL)) return state.copy(isOver = true, nextPiece = null)
        return state.copy(
            currentPiece = piece,
            nextPiece = randomPiece(),
            pieceRow = SPAWN_ROW,
            pieceCol = SPAWN_COL,
        )
    }

    private fun randomPiece() = Tetromino(TetrominoType.entries.random(random))
}

private fun emptyRow(): List<TetrominoType?> = List(TETRIS_COLUMNS) { null }
