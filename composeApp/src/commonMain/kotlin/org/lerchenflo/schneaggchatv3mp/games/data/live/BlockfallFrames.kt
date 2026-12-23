package org.lerchenflo.schneaggchatv3mp.games.data.live

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonClassDiscriminator
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BlockfallBattle
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BlockfallEnd
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BlockfallFighter
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BlockfallMove
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BlockfallStanding
import org.lerchenflo.schneaggchatv3mp.games.domain.tetris.EMPTY_TETRIS_BOARD
import org.lerchenflo.schneaggchatv3mp.games.domain.tetris.TETRIS_COLUMNS
import org.lerchenflo.schneaggchatv3mp.games.domain.tetris.TETRIS_ROWS
import org.lerchenflo.schneaggchatv3mp.games.domain.tetris.TetrisBoard
import org.lerchenflo.schneaggchatv3mp.games.domain.tetris.TetrisCell
import org.lerchenflo.schneaggchatv3mp.games.domain.tetris.TetrisGarbage
import org.lerchenflo.schneaggchatv3mp.games.domain.tetris.TetrominoType

private const val GARBAGE_CELL = 'X'

/** Blockfall battle, server to app. */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
@JsonClassDiscriminator("t")
sealed interface BlockfallFrame {
    /** [pieces]: one letter each, beginning with piece 0. */
    @Serializable
    @SerialName("start")
    data class Start(val startsAt: Long, val endsAt: Long, val pieces: String, val players: List<BlockfallFieldDto>) : BlockfallFrame

    /** More pieces for the own field, beginning with number [from]. */
    @Serializable
    @SerialName("pieces")
    data class Pieces(val from: Int, val pieces: String) : BlockfallFrame

    /** After every piece that landed. */
    @Serializable
    @SerialName("board")
    data class Board(val player: BlockfallFieldDto) : BlockfallFrame

    /** Somebody sent rows to [userId]. */
    @Serializable
    @SerialName("garbage")
    data class Garbage(val userId: String, val garbage: BlockfallGarbageDto) : BlockfallFrame

    @Serializable
    @SerialName("out")
    data class Out(val userId: String) : BlockfallFrame

    /** The running match for who joins or comes back. */
    @Serializable
    @SerialName("snapshot")
    data class Snapshot(val startsAt: Long, val endsAt: Long, val players: List<BlockfallFieldDto>) : BlockfallFrame

    @Serializable
    @SerialName("matchEnd")
    data class MatchEnd(val winnerIds: List<String> = emptyList(), val standings: List<BlockfallStandingDto> = emptyList()) : BlockfallFrame
}

/** Blockfall battle, app to server. */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
@JsonClassDiscriminator("t")
sealed interface BlockfallInput {
    /** Piece [number] came to rest there; [row] and [col] of its pivot. */
    @Serializable
    @SerialName("lock")
    data class Lock(val number: Int, val rotation: Int, val row: Int, val col: Int) : BlockfallInput
}

/** [cells]: ten letters per row without the empty rows at the top, the last ten are the lowest row. */
@Serializable
data class BlockfallFieldDto(
    val userId: String,
    val next: Int = 0,
    val cells: String = "",
    val score: Int = 0,
    val lines: Int = 0,
    val pending: List<BlockfallGarbageDto> = emptyList(),
    val isOut: Boolean = false,
)

@Serializable
data class BlockfallGarbageDto(val number: Int, val rows: Int, val hole: Int)

@Serializable
data class BlockfallStandingDto(val userId: String, val place: Int, val score: Int = 0, val lines: Int = 0, val survivedMillis: Long = 0)

fun BlockfallBattle?.after(frame: BlockfallFrame): BlockfallBattle {
    val before = this ?: BlockfallBattle()
    return when (frame) {
        is BlockfallFrame.Start -> BlockfallBattle(
            startsAt = frame.startsAt,
            endsAt = frame.endsAt,
            fighters = frame.players.map { it.toFighter() },
            pieces = piecesFrom(0, frame.pieces),
        )
        is BlockfallFrame.Pieces -> before.copy(pieces = before.pieces + piecesFrom(frame.from, frame.pieces))
        is BlockfallFrame.Board -> before.withFighter(frame.player.userId) { frame.player.toFighter() }
        is BlockfallFrame.Garbage -> before.withFighter(frame.userId) { it.copy(garbage = it.garbage + frame.garbage.toGarbage()) }
        is BlockfallFrame.Out -> before.withFighter(frame.userId) { it.copy(isOut = true) }
        is BlockfallFrame.Snapshot -> before.copy(
            startsAt = frame.startsAt,
            endsAt = frame.endsAt,
            fighters = frame.players.map { it.toFighter() },
            // What was sent into the lost connection never arrived
            lostLandings = before.lostLandings + 1,
        )
        is BlockfallFrame.MatchEnd -> before.copy(
            end = BlockfallEnd(
                winnerIds = frame.winnerIds.toSet(),
                standings = frame.standings.map { BlockfallStanding(it.userId, it.place, it.score, it.lines, it.survivedMillis) },
            ),
        )
    }
}

fun BlockfallBattle.withRefusedLanding(): BlockfallBattle = copy(lostLandings = lostLandings + 1)

fun BlockfallMove.toInput(): BlockfallInput =
    BlockfallInput.Lock(number = landing.pieceNumber, rotation = landing.piece.rotation, row = landing.row, col = landing.col)

private fun BlockfallBattle.withFighter(userId: String, change: (BlockfallFighter) -> BlockfallFighter) =
    copy(fighters = fighters.map { if (it.userId == userId) change(it) else it })

private fun piecesFrom(first: Int, letters: String): Map<Int, TetrominoType> =
    letters.mapIndexedNotNull { index, letter ->
        TetrominoType.entries.find { it.name.single() == letter }?.let { first + index to it }
    }.toMap()

private fun BlockfallFieldDto.toFighter() =
    BlockfallFighter(userId, pieceNumber = next, board = boardOf(cells), score, lines, pending.map { it.toGarbage() }, isOut)

private fun BlockfallGarbageDto.toGarbage() = TetrisGarbage(fromPiece = number, rows = rows, hole = hole)

private fun boardOf(cells: String): TetrisBoard {
    val rows = cells.chunked(TETRIS_COLUMNS).takeLast(TETRIS_ROWS).map { row -> row.map(::cellOf) }
    return EMPTY_TETRIS_BOARD.drop(rows.size) + rows
}

/** Null for an empty square. */
private fun cellOf(letter: Char): TetrisCell? = when (letter) {
    GARBAGE_CELL -> TetrisCell.GARBAGE
    else -> TetrisCell.entries.find { it != TetrisCell.GARBAGE && it.name.single() == letter }
}
