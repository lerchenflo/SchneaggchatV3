package org.lerchenflo.schneaggchatv3mp.games.data.live

import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonClassDiscriminator
import kotlinx.serialization.json.JsonContentPolymorphicSerializer
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.jsonObject
import org.lerchenflo.schneaggchatv3mp.games.domain.fourinarow.BoardTwist
import org.lerchenflo.schneaggchatv3mp.games.domain.fourinarow.Disc
import org.lerchenflo.schneaggchatv3mp.games.domain.fourinarow.FourInARowConfig
import org.lerchenflo.schneaggchatv3mp.games.domain.fourinarow.FourInARowMove
import org.lerchenflo.schneaggchatv3mp.games.domain.fourinarow.FourInARowRound
import org.lerchenflo.schneaggchatv3mp.games.domain.fourinarow.GridCell
import org.lerchenflo.schneaggchatv3mp.games.domain.fourinarow.PowerDisc
import org.lerchenflo.schneaggchatv3mp.games.domain.fourinarow.TwistKind
import org.lerchenflo.schneaggchatv3mp.games.domain.fourinarow.UsedPower
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BoardEnd
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BoardEndReason
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BoardMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BoardMove
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BoardRoundOver
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BoardSeat
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BoardTable
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveBoard
import org.lerchenflo.schneaggchatv3mp.games.domain.tictactoe.BoardShift
import org.lerchenflo.schneaggchatv3mp.games.domain.tictactoe.Cell
import org.lerchenflo.schneaggchatv3mp.games.domain.tictactoe.TicTacToeConfig
import org.lerchenflo.schneaggchatv3mp.games.domain.tictactoe.TicTacToeMark
import org.lerchenflo.schneaggchatv3mp.games.domain.tictactoe.TicTacToeMove
import org.lerchenflo.schneaggchatv3mp.games.domain.tictactoe.TicTacToeRound

private const val PLAYERS = 2

/** Tic Tac Toe and Four in a Row, server to app; they only differ in the [State.board]. */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
@JsonClassDiscriminator("t")
sealed interface BoardFrame {
    @Serializable
    @SerialName("state")
    data class State(
        val round: Int,
        val bestOf: Int,
        val turn: Int,
        val seats: List<BoardSeatDto>,
        val currentSeat: Int? = null,
        val turnEndsAt: Long? = null,
        @Serializable(with = LiveBoardDtoSerializer::class) val board: LiveBoardDto,
        val roundOver: BoardRoundOverDto? = null,
    ) : BoardFrame

    @Serializable
    @SerialName("matchEnd")
    data class MatchEnd(
        val winnerId: String? = null,
        val reason: BoardEndReason,
        val seats: List<BoardSeatDto> = emptyList(),
    ) : BoardFrame
}

/** Tic Tac Toe and Four in a Row, app to server. */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
@JsonClassDiscriminator("t")
sealed interface BoardInput {
    /** Tic Tac Toe sends [row] and [column], Four in a Row the [column] and maybe the [power] of the disc. */
    @Serializable
    @SerialName("move")
    data class Move(
        val round: Int,
        val turn: Int,
        val kind: BoardMoveKind,
        val column: Int,
        val row: Int? = null,
        val power: PowerDisc? = null,
    ) : BoardInput

    @Serializable
    @SerialName("resign")
    data object Resign : BoardInput
}

enum class BoardMoveKind { PLACE, BOMB, DROP, POP_OUT }

@Serializable
data class BoardSeatDto(val userId: String, val seat: Int, val wins: Int = 0, val goneUntil: Long? = null)

@Serializable
data class BoardRoundOverDto(val winnerSeat: Int? = null, val nextAt: Long? = null)

@Serializable
sealed interface LiveBoardDto

@Serializable
data class TicTacToeBoardDto(
    val marks: List<BoardPieceDto>,
    val bombsUsed: Set<Int> = emptySet(),
    val turnsUntilShift: Int? = null,
    val winLine: List<Cell> = emptyList(),
    val lastPlacedId: Long? = null,
    val lastBomb: Cell? = null,
    val lastShift: BoardShift? = null,
) : LiveBoardDto

@Serializable
data class FourInARowBoardDto(
    val discs: List<BoardPieceDto>,
    val usedPowers: List<UsedPowerDto> = emptyList(),
    val turnsUntilTwist: Int? = null,
    val winLine: List<GridCell> = emptyList(),
    val lastDroppedId: Long? = null,
    val lastBlast: GridCell? = null,
    val lastAnvilColumn: Int? = null,
    val lastTwist: BoardTwistDto? = null,
    val lastSkippedSeat: Int? = null,
) : LiveBoardDto

/** A mark or a disc; only a disc can be a [joker]. */
@Serializable
data class BoardPieceDto(val id: Long, val seat: Int, val row: Int, val column: Int, val joker: Boolean = false)

@Serializable
data class UsedPowerDto(val seat: Int, val power: PowerDisc)

/** [row] and [forward] are missing when the whole board flips. */
@Serializable
data class BoardTwistDto(val kind: TwistKind, val row: Int? = null, val forward: Boolean? = null)

/** The boards carry no type of their own, but only one of them has marks. */
object LiveBoardDtoSerializer : JsonContentPolymorphicSerializer<LiveBoardDto>(LiveBoardDto::class) {
    override fun selectDeserializer(element: JsonElement): DeserializationStrategy<LiveBoardDto> =
        if ("marks" in element.jsonObject) TicTacToeBoardDto.serializer() else FourInARowBoardDto.serializer()
}

/** The match after [frame]. [settings] are the ones of the lobby: the frames don't repeat which twists are on. */
fun BoardMatch?.after(frame: BoardFrame, settings: Map<String, String>): BoardMatch {
    val before = this ?: BoardMatch()
    return when (frame) {
        is BoardFrame.State -> before.copy(table = frame.toTable(settings), end = null)
        is BoardFrame.MatchEnd -> before.copy(end = BoardEnd(frame.winnerId, frame.reason, frame.seats.map { it.toSeat() }))
    }
}

fun BoardMove.toInput(): BoardInput = when (this) {
    is BoardMove.TicTacToe -> when (move) {
        is TicTacToeMove.Place -> BoardInput.Move(round, turn, BoardMoveKind.PLACE, row = move.cell.row, column = move.cell.column)
        is TicTacToeMove.Bomb -> BoardInput.Move(round, turn, BoardMoveKind.BOMB, row = move.cell.row, column = move.cell.column)
    }
    is BoardMove.FourInARow -> when (move) {
        is FourInARowMove.Drop -> BoardInput.Move(round, turn, BoardMoveKind.DROP, column = move.column, power = move.power)
        is FourInARowMove.PopOut -> BoardInput.Move(round, turn, BoardMoveKind.POP_OUT, column = move.column)
        FourInARowMove.Skip -> error("Only the server passes a turn")
    }
    BoardMove.Resign -> BoardInput.Resign
}

private fun BoardFrame.State.toTable(settings: Map<String, String>) = BoardTable(
    round = round,
    bestOf = bestOf,
    turn = turn,
    seats = seats.map { it.toSeat() },
    currentSeat = currentSeat,
    turnEndsAt = turnEndsAt,
    board = when (board) {
        is TicTacToeBoardDto -> LiveBoard.TicTacToe(board.toRound(this, settings), board.turnsUntilShift)
        is FourInARowBoardDto -> LiveBoard.FourInARow(board.toRound(this, settings), board.turnsUntilTwist)
    },
    roundOver = roundOver?.let { BoardRoundOver(it.winnerSeat, it.nextAt) },
)

/** The board plays its one-shot effects once per count; the server's turn stays the same when the last move ends a round. */
private val BoardFrame.State.turnCount: Int get() = if (roundOver == null) turn else turn + 1

private val BoardFrame.State.isDraw: Boolean get() = roundOver != null && roundOver.winnerSeat == null

private fun TicTacToeBoardDto.toRound(state: BoardFrame.State, settings: Map<String, String>) = TicTacToeRound(
    config = TicTacToeConfig(
        playerCount = PLAYERS,
        vanishing = settings.isOn("vanishing"),
        gravity = settings.isOn("gravity"),
        bombs = settings.isOn("bombs"),
        chaos = settings.isOn("chaos"),
    ),
    startingPlayer = 0,
    currentPlayer = state.currentSeat ?: 0,
    marks = marks.map { TicTacToeMark(id = it.id, owner = it.seat, cell = Cell(it.row, it.column)) },
    turnCount = state.turnCount,
    bombsUsed = bombsUsed,
    winner = state.roundOver?.winnerSeat,
    winLine = winLine,
    draw = state.isDraw,
    lastPlacedId = lastPlacedId,
    lastBombCell = lastBomb,
    lastShift = lastShift,
)

private fun FourInARowBoardDto.toRound(state: BoardFrame.State, settings: Map<String, String>) = FourInARowRound(
    config = FourInARowConfig(
        playerCount = PLAYERS,
        powerDiscs = settings.isOn("powerDiscs"),
        boardTwist = settings.isOn("boardTwist"),
        popOut = settings.isOn("popOut"),
    ),
    startingPlayer = 0,
    currentPlayer = state.currentSeat ?: 0,
    discs = discs.map { Disc(id = it.id, owner = it.seat, cell = GridCell(it.row, it.column), joker = it.joker) },
    turnCount = state.turnCount,
    usedPowers = usedPowers.map { UsedPower(it.seat, it.power) }.toSet(),
    winnerSide = state.roundOver?.winnerSeat,
    winLine = winLine,
    draw = state.isDraw,
    lastDroppedId = lastDroppedId,
    lastBlast = lastBlast,
    lastAnvilColumn = lastAnvilColumn,
    lastTwist = lastTwist?.let { BoardTwist(kind = it.kind, row = it.row ?: 0, forward = it.forward ?: true) },
    lastSkippedPlayer = lastSkippedSeat,
)

private fun BoardSeatDto.toSeat() = BoardSeat(userId = userId, seat = seat, wins = wins, goneUntil = goneUntil)

private fun Map<String, String>.isOn(key: String): Boolean = this[key].toBoolean()
