package org.lerchenflo.schneaggchatv3mp.games.domain.live

import kotlinx.serialization.Serializable

enum class ChessColor { WHITE, BLACK }

enum class ChessPieceKind { KING, QUEEN, ROOK, BISHOP, KNIGHT, PAWN }

/** Why one game is over. */
enum class ChessGameEnd { CHECKMATE, TIME, RESIGNED, STALEMATE, REPETITION, FIFTY_MOVES, MATERIAL, AGREED }

/** Why the match is over. */
enum class ChessEndReason { WINS, FORFEIT, DRAW }

/** Row 0 is Black's home row, column 0 the a-file. */
@Serializable
data class ChessSquare(val row: Int, val column: Int) {
    /** As chess players call it, such as "e4". */
    val name: String get() = "${'a' + column}${CHESS_BOARD_SIZE - row}"
}

const val CHESS_BOARD_SIZE = 8

/** Keeps its [id] for the whole game, also as a promoted pawn. */
data class ChessPiece(val id: Int, val color: ChessColor, val kind: ChessPieceKind, val square: ChessSquare)

/** A move the player whose turn it is may make. [promotes]: the pawn becomes another piece. */
@Serializable
data class ChessStep(val from: ChessSquare, val to: ChessSquare, val promotes: Boolean = false)

@Serializable
data class CapturedPiece(val color: ChessColor, val kind: ChessPieceKind)

/** [clockMillis]: time left when the state was sent; while the clock runs see [ChessTable.turnEndsAt]. [goneSince]: lost connection. */
@Serializable
data class ChessSeat(
    val userId: String,
    val seat: Int,
    val color: ChessColor,
    val wins: Int = 0,
    val clockMillis: Long = 0,
    val goneSince: Long? = null,
)

/** [winnerSeat] null: a draw. [nextAt] null: it was the last game. */
@Serializable
data class ChessRoundOver(val winnerSeat: Int? = null, val reason: ChessGameEnd, val nextAt: Long? = null)

/** The running game as the server sees it; it also says which moves are allowed. */
data class ChessTable(
    val round: Int,
    val bestOf: Int,
    val turn: Int,
    val seats: List<ChessSeat>,
    /** Null while [roundOver] is set, as [turnEndsAt]. */
    val currentSeat: Int?,
    /** When the clock of [currentSeat] is at 0. */
    val turnEndsAt: Long?,
    val pieces: List<ChessPiece>,
    val moves: List<ChessStep>,
    val lastMove: ChessStep?,
    /** Whose king is attacked. */
    val checkedSeat: Int?,
    val captured: List<CapturedPiece>,
    /** Seat of who offered a draw. */
    val drawOfferedBy: Int?,
    val roundOver: ChessRoundOver?,
) {
    fun seatOf(userId: String): ChessSeat? = seats.find { it.userId == userId }
}

/** [winnerId] null: a draw. [lastGameEnd]: how the last game ended, null when somebody left. */
data class ChessEnd(val winnerId: String?, val reason: ChessEndReason, val lastGameEnd: ChessGameEnd?, val seats: List<ChessSeat>)

data class ChessMatch(
    /** Null only when the user came back into a lobby whose match is already over. */
    val table: ChessTable? = null,
    val end: ChessEnd? = null,
) : LiveMatch

/** The rounds and turns are the ones of the table the player looked at, so a double tap counts once. */
sealed interface ChessMove : LiveMove {
    data class Step(val round: Int, val turn: Int, val step: ChessStep, val promoteTo: ChessPieceKind?) : ChessMove
    data class OfferDraw(val round: Int, val turn: Int) : ChessMove
    data class AcceptDraw(val round: Int, val turn: Int) : ChessMove
    data class DeclineDraw(val round: Int, val turn: Int) : ChessMove

    /** Gives up this game; a series goes on. */
    data class Resign(val round: Int) : ChessMove
}
