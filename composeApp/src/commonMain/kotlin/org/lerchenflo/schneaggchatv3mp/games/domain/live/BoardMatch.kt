package org.lerchenflo.schneaggchatv3mp.games.domain.live

import org.lerchenflo.schneaggchatv3mp.games.domain.fourinarow.FourInARowMove
import org.lerchenflo.schneaggchatv3mp.games.domain.fourinarow.FourInARowRound
import org.lerchenflo.schneaggchatv3mp.games.domain.tictactoe.TicTacToeMove
import org.lerchenflo.schneaggchatv3mp.games.domain.tictactoe.TicTacToeRound

/** Why a match on a board is over. */
enum class BoardEndReason { WINS, TIME, FORFEIT, RESIGNED, DRAW }

/** One of the two players. Lost connection: they have until [goneUntil] to come back. */
data class BoardSeat(val userId: String, val seat: Int, val wins: Int, val goneUntil: Long?)

/** What the server says about the running round, in the words of the same game on one phone. */
sealed interface LiveBoard {
    data class TicTacToe(val round: TicTacToeRound, val turnsUntilShift: Int?) : LiveBoard
    data class FourInARow(val round: FourInARowRound, val turnsUntilTwist: Int?) : LiveBoard
}

/** [winnerSeat] null: a draw. [nextAt] null: it was the last round. */
data class BoardRoundOver(val winnerSeat: Int?, val nextAt: Long?)

data class BoardTable(
    val round: Int,
    val bestOf: Int,
    /** Counts through all rounds of the match. */
    val turn: Int,
    val seats: List<BoardSeat>,
    /** Null while [roundOver] is set, as [turnEndsAt]. */
    val currentSeat: Int?,
    val turnEndsAt: Long?,
    val board: LiveBoard,
    val roundOver: BoardRoundOver?,
) {
    fun seatOf(userId: String): BoardSeat? = seats.find { it.userId == userId }
}

/** [winnerId] null: a draw. */
data class BoardEnd(val winnerId: String?, val reason: BoardEndReason, val seats: List<BoardSeat>)

/** Tic Tac Toe or Four in a Row for two: whoever wins more rounds wins the match. */
data class BoardMatch(
    /** Null only when the user came back into a lobby whose match is already over. */
    val table: BoardTable? = null,
    val end: BoardEnd? = null,
) : LiveMatch

/** [round] and [turn] are the ones of the table the player looked at, so a double tap counts once. */
sealed interface BoardMove : LiveMove {
    data class TicTacToe(val round: Int, val turn: Int, val move: TicTacToeMove) : BoardMove
    data class FourInARow(val round: Int, val turn: Int, val move: FourInARowMove) : BoardMove

    /** Gives up the whole match. */
    data object Resign : BoardMove
}
