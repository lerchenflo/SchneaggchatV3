package org.lerchenflo.schneaggchatv3mp.games.domain.tetris

import org.lerchenflo.schneaggchatv3mp.games.domain.GameDifficulty
import org.lerchenflo.schneaggchatv3mp.games.domain.engine.RealtimeGameRules
import kotlin.random.Random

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

/** By cleared rows. */
private val LINE_SCORES = listOf(0, 100, 300, 500, 800)

/** Garbage rows a landing sends, or takes off the own ones first, by cleared rows. */
private val ATTACK_ROWS = listOf(0, 0, 1, 2, 4)

enum class TetrisMove {
    LEFT,
    RIGHT,
    ROTATE,
    HARD_DROP,
    SOFT_DROP_START,
    SOFT_DROP_END,
}

/** Where a piece came to rest; [row] and [col] of its pivot. */
data class TetrisLanding(val pieceNumber: Int, val piece: Tetromino, val row: Int, val col: Int)

data class TetrisGame(
    val board: TetrisBoard = EMPTY_TETRIS_BOARD,
    /** Null only while the next piece is not known yet. */
    val currentPiece: Tetromino? = null,
    /** How many pieces fell before the current one. */
    val pieceNumber: Int = 0,
    val lastLanding: TetrisLanding? = null,
    /** On its way from opponents, the oldest first. */
    val garbage: List<TetrisGarbage> = emptyList(),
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

/** @param pieceAt the piece with this number, null when it is not known yet. */
class TetrisEngine(
    private val pieceAt: (number: Int) -> TetrominoType?,
) : RealtimeGameRules<TetrisGame, TetrisMove> {

    constructor(random: Random = Random.Default) : this(pieceAt = { TetrominoType.entries.random(random) })

    fun newGame(difficulty: GameDifficulty): TetrisGame = resume(TetrisGame(difficulty = difficulty))

    /** Goes on with a known board and lets piece [TetrisGame.pieceNumber] fall from the top. */
    fun resume(state: TetrisGame): TetrisGame = spawnPiece(state.copy(currentPiece = null, nextPiece = null))

    /** Lands the current piece where [landing] says; null when it can't come to rest there. */
    fun replay(state: TetrisGame, landing: TetrisLanding): TetrisGame? {
        val fits = state.canPlace(landing.piece, landing.row, landing.col)
        val isResting = fits && !state.canPlace(landing.piece, landing.row + 1, landing.col)
        if (state.isOver || landing.pieceNumber != state.pieceNumber || !isResting) return null
        return lockPiece(state.copy(pieceRow = landing.row, pieceCol = landing.col), landing.piece)
    }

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
        if (state.currentPiece == null) return spawnPiece(state)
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
        val fullBoard = boardWithPiece(state, piece)
        val clearedRows = fullBoard.count { row -> row.all { it != null } }
        val landed = state.copy(
            board = fullBoard.withoutFullRows(),
            score = state.score + LINE_SCORES[clearedRows],
            currentPiece = null,
            pieceNumber = state.pieceNumber + 1,
            lastLanding = TetrisLanding(state.pieceNumber, piece, state.pieceRow, state.pieceCol),
            isSoftDropping = false,
            isSoftDropBlocked = state.isSoftDropBlocked || state.isSoftDropping,
        )
        return if (clearedRows > 0) {
            spawnPiece(landed.copy(garbage = state.garbage.weakenedBy(ATTACK_ROWS[clearedRows])))
        } else {
            riseGarbage(landed, landedPiece = state.pieceNumber)
        }
    }

    private fun riseGarbage(state: TetrisGame, landedPiece: Int): TetrisGame {
        val (due, later) = state.garbage.partition { it.fromPiece <= landedPiece }
        val board = state.board.risenBy(due) ?: return state.copy(isOver = true, nextPiece = null)
        return spawnPiece(state.copy(board = board, garbage = later))
    }

    private fun boardWithPiece(state: TetrisGame, piece: Tetromino): TetrisBoard {
        val board = state.board.map { it.toMutableList() }
        piece.getShape().forEach { (rowOffset, colOffset) ->
            val row = state.pieceRow + rowOffset
            val col = state.pieceCol + colOffset
            if (row in 0 until TETRIS_ROWS && col in 0 until TETRIS_COLUMNS) board[row][col] = piece.type.cell
        }
        return board
    }

    /** The previewed piece becomes the falling one; the game is over when there is no room for it. */
    private fun spawnPiece(state: TetrisGame): TetrisGame {
        val piece = state.nextPiece ?: pieceNumbered(state.pieceNumber) ?: return state
        if (!state.canPlace(piece, SPAWN_ROW, SPAWN_COL)) return state.copy(isOver = true, nextPiece = null)
        return state.copy(
            currentPiece = piece,
            nextPiece = pieceNumbered(state.pieceNumber + 1),
            pieceRow = SPAWN_ROW,
            pieceCol = SPAWN_COL,
        )
    }

    private fun pieceNumbered(number: Int): Tetromino? = pieceAt(number)?.let(::Tetromino)
}
