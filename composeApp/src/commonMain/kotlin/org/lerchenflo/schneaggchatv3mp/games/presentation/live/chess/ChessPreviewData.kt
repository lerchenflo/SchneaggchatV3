package org.lerchenflo.schneaggchatv3mp.games.presentation.live.chess

import org.lerchenflo.schneaggchatv3mp.games.domain.live.CHESS_BOARD_SIZE
import org.lerchenflo.schneaggchatv3mp.games.domain.live.CapturedPiece
import org.lerchenflo.schneaggchatv3mp.games.domain.live.ChessColor
import org.lerchenflo.schneaggchatv3mp.games.domain.live.ChessEnd
import org.lerchenflo.schneaggchatv3mp.games.domain.live.ChessEndReason
import org.lerchenflo.schneaggchatv3mp.games.domain.live.ChessGameEnd
import org.lerchenflo.schneaggchatv3mp.games.domain.live.ChessMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.ChessPiece
import org.lerchenflo.schneaggchatv3mp.games.domain.live.ChessPieceKind
import org.lerchenflo.schneaggchatv3mp.games.domain.live.ChessSeat
import org.lerchenflo.schneaggchatv3mp.games.domain.live.ChessSquare
import org.lerchenflo.schneaggchatv3mp.games.domain.live.ChessStep
import org.lerchenflo.schneaggchatv3mp.games.domain.live.ChessTable
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveGameId
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.previewLobbyState
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.previewUsers

// Sample data for the previews of chess only

private val previewSeats = listOf(
    ChessSeat(userId = "anna", seat = 0, color = ChessColor.WHITE, wins = 1, clockMillis = 482_000),
    ChessSeat(userId = "ben", seat = 1, color = ChessColor.BLACK, wins = 0, clockMillis = 17_000),
)

/** From Black's home row down, capital letters are White's pieces. */
private val previewRows = listOf("r.bqkb.r", "ppp..ppp", "..n..n..", "...pp...", "..B.P...", ".....N..", "PPPP.PPP", "RNBQK..R")
private val previewLetters = mapOf(
    'k' to ChessPieceKind.KING,
    'q' to ChessPieceKind.QUEEN,
    'r' to ChessPieceKind.ROOK,
    'b' to ChessPieceKind.BISHOP,
    'n' to ChessPieceKind.KNIGHT,
    'p' to ChessPieceKind.PAWN,
)

private val previewPieces = previewRows.flatMapIndexed { row, letters ->
    letters.mapIndexedNotNull { column, letter ->
        val kind = previewLetters[letter.lowercaseChar()] ?: return@mapIndexedNotNull null
        val color = if (letter.isUpperCase()) ChessColor.WHITE else ChessColor.BLACK
        ChessPiece(id = row * CHESS_BOARD_SIZE + column, color = color, kind = kind, square = ChessSquare(row, column))
    }
}

internal val previewChessEnd = ChessEnd(winnerId = "anna", reason = ChessEndReason.WINS, lastGameEnd = ChessGameEnd.CHECKMATE, seats = previewSeats)

internal fun previewChessState(drawOfferedBy: Int? = null): ChessLiveState {
    val bishop = ChessSquare(4, 2)
    val targets = listOf(ChessSquare(3, 3), ChessSquare(3, 1), ChessSquare(2, 0), ChessSquare(5, 1), ChessSquare(5, 3), ChessSquare(6, 4), ChessSquare(7, 5))
    return ChessLiveState(
        ownUserId = "anna",
        lobby = previewLobbyState().lobby?.copy(gameWireId = LiveGameId.CHESS_LIVE.name),
        match = ChessMatch(
            table = ChessTable(
                round = 2,
                bestOf = 3,
                turn = 8,
                seats = previewSeats,
                currentSeat = 0,
                turnEndsAt = 482_000,
                pieces = previewPieces,
                moves = targets.map { ChessStep(from = bishop, to = it) },
                lastMove = ChessStep(from = ChessSquare(1, 3), to = ChessSquare(3, 3)),
                checkedSeat = null,
                captured = listOf(CapturedPiece(ChessColor.BLACK, ChessPieceKind.PAWN), CapturedPiece(ChessColor.WHITE, ChessPieceKind.KNIGHT)),
                drawOfferedBy = drawOfferedBy,
                roundOver = null,
            ),
        ),
        users = previewUsers,
        selected = bishop,
    )
}
