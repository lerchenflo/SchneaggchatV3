package org.lerchenflo.schneaggchatv3mp.games.presentation.live.board

import org.lerchenflo.schneaggchatv3mp.games.domain.fourinarow.Disc
import org.lerchenflo.schneaggchatv3mp.games.domain.fourinarow.FourInARowConfig
import org.lerchenflo.schneaggchatv3mp.games.domain.fourinarow.FourInARowRound
import org.lerchenflo.schneaggchatv3mp.games.domain.fourinarow.GridCell
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BoardEnd
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BoardEndReason
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BoardMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BoardSeat
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BoardTable
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveBoard
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveGameId
import org.lerchenflo.schneaggchatv3mp.games.domain.tictactoe.Cell
import org.lerchenflo.schneaggchatv3mp.games.domain.tictactoe.TicTacToeConfig
import org.lerchenflo.schneaggchatv3mp.games.domain.tictactoe.TicTacToeMark
import org.lerchenflo.schneaggchatv3mp.games.domain.tictactoe.TicTacToeRound
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.previewLobbyState
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.previewUsers

// Sample data for the previews of the two board games only

private val previewSeats = listOf(
    BoardSeat(userId = "anna", seat = 0, wins = 1, goneUntil = null),
    BoardSeat(userId = "ben", seat = 1, wins = 0, goneUntil = null),
)

internal val previewBoardEnd = BoardEnd(winnerId = "anna", reason = BoardEndReason.RESIGNED, seats = previewSeats)

private fun previewState(gameId: LiveGameId, board: LiveBoard) = BoardLiveState(
    ownUserId = "anna",
    lobby = previewLobbyState().lobby?.copy(gameWireId = gameId.name),
    match = BoardMatch(
        table = BoardTable(
            round = 2,
            bestOf = 3,
            turn = 9,
            seats = previewSeats,
            currentSeat = 0,
            turnEndsAt = 20_000,
            board = board,
            roundOver = null,
        ),
    ),
    users = previewUsers,
)

internal fun previewTicTacToeState(): BoardLiveState {
    val cells = listOf(Cell(1, 1), Cell(0, 0), Cell(2, 0), Cell(0, 2))
    val round = TicTacToeRound(
        config = TicTacToeConfig(playerCount = 2, bombs = true, chaos = true),
        startingPlayer = 0,
        marks = cells.mapIndexed { index, cell -> TicTacToeMark(id = index.toLong(), owner = index % 2, cell = cell) },
    )
    return previewState(LiveGameId.TIC_TAC_TOE_LIVE, LiveBoard.TicTacToe(round, turnsUntilShift = 2))
}

internal fun previewFourInARowState(): BoardLiveState {
    val cells = listOf(GridCell(5, 3), GridCell(4, 3), GridCell(5, 2), GridCell(5, 1), GridCell(3, 3), GridCell(5, 4))
    val round = FourInARowRound(
        config = FourInARowConfig(playerCount = 2, powerDiscs = true, popOut = true),
        startingPlayer = 0,
        discs = cells.mapIndexed { index, cell -> Disc(id = index.toLong(), owner = index % 2, cell = cell) },
    )
    return previewState(LiveGameId.FOUR_IN_A_ROW_LIVE, LiveBoard.FourInARow(round, turnsUntilTwist = null))
}
