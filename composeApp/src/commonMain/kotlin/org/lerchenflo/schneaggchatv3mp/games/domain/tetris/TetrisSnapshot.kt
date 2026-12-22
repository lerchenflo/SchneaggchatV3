package org.lerchenflo.schneaggchatv3mp.games.domain.tetris

import kotlinx.serialization.Serializable
import org.lerchenflo.schneaggchatv3mp.games.domain.GameDifficulty

const val TETRIS_SNAPSHOT_VERSION = 1

/** A piece; [colorArgb] is always the [savedArgb] of its [type]. */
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

/** How a piece type is written into a save. Part of the stored format, so never change a value. */
private val TetrominoType.savedArgb: Int
    get() = when (this) {
        TetrominoType.I -> 0xFF00FFFF
        TetrominoType.J -> 0xFF0000FF
        TetrominoType.L -> 0xFFFFA500
        TetrominoType.O -> 0xFFFFFF00
        TetrominoType.S -> 0xFF00FF00
        TetrominoType.T -> 0xFFFF00FF
        TetrominoType.Z -> 0xFFFF0000
    }.toInt()

private fun typeOfSavedArgb(argb: Int): TetrominoType? = TetrominoType.entries.find { it.savedArgb == argb }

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
    board = board.map { row -> row.map { argb -> argb?.let(::typeOfSavedArgb) } },
    currentPiece = currentPiece?.toTetromino(),
    nextPiece = nextPiece?.toTetromino(),
    pieceRow = pieceRow,
    pieceCol = pieceCol,
    score = score,
    difficulty = difficulty,
    elapsedMillis = gameTime,
)

private fun Tetromino.toSnapshot() = TetrominoSnapshot(type = type, rotation = rotation, colorArgb = type.savedArgb)

private fun TetrominoSnapshot.toTetromino() = Tetromino(type = type, rotation = rotation)
