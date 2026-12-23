package org.lerchenflo.schneaggchatv3mp.games.data.live

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonClassDiscriminator
import org.lerchenflo.schneaggchatv3mp.games.domain.live.CapturedPiece
import org.lerchenflo.schneaggchatv3mp.games.domain.live.ChessColor
import org.lerchenflo.schneaggchatv3mp.games.domain.live.ChessEnd
import org.lerchenflo.schneaggchatv3mp.games.domain.live.ChessEndReason
import org.lerchenflo.schneaggchatv3mp.games.domain.live.ChessGameEnd
import org.lerchenflo.schneaggchatv3mp.games.domain.live.ChessMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.ChessMove
import org.lerchenflo.schneaggchatv3mp.games.domain.live.ChessPiece
import org.lerchenflo.schneaggchatv3mp.games.domain.live.ChessPieceKind
import org.lerchenflo.schneaggchatv3mp.games.domain.live.ChessRoundOver
import org.lerchenflo.schneaggchatv3mp.games.domain.live.ChessSeat
import org.lerchenflo.schneaggchatv3mp.games.domain.live.ChessSquare
import org.lerchenflo.schneaggchatv3mp.games.domain.live.ChessStep
import org.lerchenflo.schneaggchatv3mp.games.domain.live.ChessTable

/** Chess, server to app. */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
@JsonClassDiscriminator("t")
sealed interface ChessFrame {
    @Serializable
    @SerialName("state")
    data class State(
        val round: Int,
        val bestOf: Int,
        val turn: Int,
        val seats: List<ChessSeat>,
        val currentSeat: Int? = null,
        val turnEndsAt: Long? = null,
        val pieces: List<ChessPieceDto>,
        val moves: List<ChessStep> = emptyList(),
        val lastMove: ChessStep? = null,
        val checkedSeat: Int? = null,
        val captured: List<CapturedPiece> = emptyList(),
        val drawOfferedBy: Int? = null,
        val roundOver: ChessRoundOver? = null,
    ) : ChessFrame

    @Serializable
    @SerialName("matchEnd")
    data class MatchEnd(
        val winnerId: String? = null,
        val reason: ChessEndReason,
        val roundReason: ChessGameEnd? = null,
        val seats: List<ChessSeat> = emptyList(),
    ) : ChessFrame
}

/** Chess, app to server. */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
@JsonClassDiscriminator("t")
sealed interface ChessInput {
    /** Castling is the king's move of two squares. */
    @Serializable
    @SerialName("move")
    data class Move(val round: Int, val turn: Int, val from: ChessSquare, val to: ChessSquare, val promoteTo: ChessPieceKind? = null) : ChessInput

    @Serializable
    @SerialName("offerDraw")
    data class OfferDraw(val round: Int, val turn: Int) : ChessInput

    @Serializable
    @SerialName("acceptDraw")
    data class AcceptDraw(val round: Int, val turn: Int) : ChessInput

    @Serializable
    @SerialName("declineDraw")
    data class DeclineDraw(val round: Int, val turn: Int) : ChessInput

    @Serializable
    @SerialName("resign")
    data class Resign(val round: Int) : ChessInput
}

@Serializable
data class ChessPieceDto(val id: Int, val color: ChessColor, val kind: ChessPieceKind, val row: Int, val column: Int)

fun ChessMatch?.after(frame: ChessFrame): ChessMatch {
    val before = this ?: ChessMatch()
    return when (frame) {
        is ChessFrame.State -> before.copy(table = frame.toTable(), end = null)
        is ChessFrame.MatchEnd -> before.copy(end = ChessEnd(frame.winnerId, frame.reason, frame.roundReason, frame.seats))
    }
}

fun ChessMove.toInput(): ChessInput = when (this) {
    is ChessMove.Step -> ChessInput.Move(round = round, turn = turn, from = step.from, to = step.to, promoteTo = promoteTo)
    is ChessMove.OfferDraw -> ChessInput.OfferDraw(round, turn)
    is ChessMove.AcceptDraw -> ChessInput.AcceptDraw(round, turn)
    is ChessMove.DeclineDraw -> ChessInput.DeclineDraw(round, turn)
    is ChessMove.Resign -> ChessInput.Resign(round)
}

private fun ChessFrame.State.toTable() = ChessTable(
    round = round,
    bestOf = bestOf,
    turn = turn,
    seats = seats,
    currentSeat = currentSeat,
    turnEndsAt = turnEndsAt,
    pieces = pieces.map { ChessPiece(id = it.id, color = it.color, kind = it.kind, square = ChessSquare(it.row, it.column)) },
    moves = moves,
    lastMove = lastMove,
    checkedSeat = checkedSeat,
    captured = captured,
    drawOfferedBy = drawOfferedBy,
    roundOver = roundOver,
)
