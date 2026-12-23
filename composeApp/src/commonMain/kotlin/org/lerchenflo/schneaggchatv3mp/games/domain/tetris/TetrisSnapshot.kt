package org.lerchenflo.schneaggchatv3mp.games.domain.tetris

import kotlinx.serialization.Serializable
import org.lerchenflo.schneaggchatv3mp.games.domain.GameDifficulty

const val TETRIS_SNAPSHOT_VERSION = 1

/** A piece; [colorArgb] is always the [savedArgb] of its [type]'s cell. */
@Serializable
data class TetrominoSnapshot(
    val type: TetrominoType,
    val rotation: Int,
    val colorArgb: Int,
)

/** Persisted mid-run Tetris state; board cells are stored as the [savedArgb] of their piece (null = empty). */
@Serializable
data class TetrisSnapshot(
    val board: List<List<Int?>>,
    val currentPiece: TetrominoSnapshot?,
    val nextPiece: TetrominoSnapshot?,
    val pieceRow: Int,
    val pieceCol: Int,
    val score: Int,
    val gameTime: Long,
)

/** How a cell is written into a save. Part of the stored format, so never change a value. */
private val TetrisCell.savedArgb: Int
    get() = when (this) {
        TetrisCell.I -> 0xFF00FFFF
        TetrisCell.J -> 0xFF0000FF
        TetrisCell.L -> 0xFFFFA500
        TetrisCell.O -> 0xFFFFFF00
        TetrisCell.S -> 0xFF00FF00
        TetrisCell.T -> 0xFFFF00FF
        TetrisCell.Z -> 0xFFFF0000
        TetrisCell.GARBAGE -> 0xFF808080
    }.toInt()

private fun cellOfSavedArgb(argb: Int): TetrisCell? = TetrisCell.entries.find { it.savedArgb == argb }

fun TetrisGame.toSnapshot() = TetrisSnapshot(
    board = board.map { row -> row.map { it?.savedArgb } },
    currentPiece = currentPiece?.toSnapshot(),
    nextPiece = nextPiece?.toSnapshot(),
    pieceRow = pieceRow,
    pieceCol = pieceCol,
    score = score,
    gameTime = elapsedMillis,
)

fun TetrisSnapshot.toGame(difficulty: GameDifficulty) = TetrisGame(
    board = board.map { row -> row.map { argb -> argb?.let(::cellOfSavedArgb) } },
    currentPiece = currentPiece?.toTetromino(),
    nextPiece = nextPiece?.toTetromino(),
    pieceRow = pieceRow,
    pieceCol = pieceCol,
    score = score,
    difficulty = difficulty,
    elapsedMillis = gameTime,
)

private fun Tetromino.toSnapshot() = TetrominoSnapshot(type = type, rotation = rotation, colorArgb = type.cell.savedArgb)

private fun TetrominoSnapshot.toTetromino() = Tetromino(type = type, rotation = rotation)
