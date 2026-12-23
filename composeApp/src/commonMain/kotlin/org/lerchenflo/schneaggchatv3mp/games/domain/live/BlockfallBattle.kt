package org.lerchenflo.schneaggchatv3mp.games.domain.live

import org.lerchenflo.schneaggchatv3mp.games.domain.tetris.EMPTY_TETRIS_BOARD
import org.lerchenflo.schneaggchatv3mp.games.domain.tetris.TetrisBoard
import org.lerchenflo.schneaggchatv3mp.games.domain.tetris.TetrisEngine
import org.lerchenflo.schneaggchatv3mp.games.domain.tetris.TetrisGame
import org.lerchenflo.schneaggchatv3mp.games.domain.tetris.TetrisGarbage
import org.lerchenflo.schneaggchatv3mp.games.domain.tetris.TetrisLanding
import org.lerchenflo.schneaggchatv3mp.games.domain.tetris.TetrominoType

/** A player's field as the server has it. */
data class BlockfallFighter(
    val userId: String,
    /** The piece that falls now; [board] is the field after the one before. */
    val pieceNumber: Int = 0,
    val board: TetrisBoard = EMPTY_TETRIS_BOARD,
    val score: Int = 0,
    val lines: Int = 0,
    val garbage: List<TetrisGarbage> = emptyList(),
    val isOut: Boolean = false,
)

data class BlockfallStanding(val userId: String, val place: Int, val score: Int, val lines: Int, val survivedMillis: Long)

data class BlockfallEnd(val winnerIds: Set<String>, val standings: List<BlockfallStanding>)

/** Everybody gets the same pieces, the last one with room wins. Times are server time. */
data class BlockfallBattle(
    val startsAt: Long = 0L,
    val endsAt: Long = 0L,
    val fighters: List<BlockfallFighter> = emptyList(),
    /** The ones known so far, by number. */
    val pieces: Map<Int, TetrominoType> = emptyMap(),
    /** Grows when the server didn't take the own landings: it refused one, or the connection was lost. */
    val lostLandings: Int = 0,
    val end: BlockfallEnd? = null,
) : LiveMatch {
    val fightersLeft: Int get() = fighters.count { !it.isOut }
}

/** The own piece came to rest. */
data class BlockfallMove(val landing: TetrisLanding) : LiveMove

/**
 * The own field. It plays on at once, without waiting for the server: [unconfirmed] landings are played
 * again on every newer field of the server, so both always end up with the same one.
 */
data class OwnBlockfallField(val game: TetrisGame, val unconfirmed: List<TetrisLanding> = emptyList()) {

    /** [newGame] is what became of [game] after a move or some time. */
    fun after(newGame: TetrisGame): OwnBlockfallField {
        val landing = newGame.lastLanding?.takeIf { it != game.lastLanding }
        return OwnBlockfallField(newGame, if (landing == null) unconfirmed else unconfirmed + landing)
    }

    fun withoutUnconfirmed() = copy(unconfirmed = emptyList())

    fun confirmedBy(fighter: BlockfallFighter, engine: TetrisEngine): OwnBlockfallField {
        val serverGame = engine.resume(
            game.copy(
                board = fighter.board,
                pieceNumber = fighter.pieceNumber,
                garbage = fighter.garbage,
                score = fighter.score,
                isOver = false,
            )
        )
        val replayed = mutableListOf<TetrisLanding>()
        var newGame = serverGame
        for (landing in unconfirmed.filter { it.pieceNumber >= fighter.pieceNumber }) {
            newGame = engine.replay(newGame, landing) ?: break
            replayed += landing
        }
        return OwnBlockfallField(newGame.withFallingPieceOf(game), replayed)
    }

    /** The piece that is falling stays where the player has it. */
    private fun TetrisGame.withFallingPieceOf(before: TetrisGame): TetrisGame {
        val piece = before.currentPiece
        val isSamePiece = pieceNumber == before.pieceNumber && currentPiece?.type == piece?.type
        if (piece == null || !isSamePiece || !canPlace(piece, before.pieceRow, before.pieceCol)) {
            return copy(isSoftDropping = false, isSoftDropBlocked = before.isSoftDropping || before.isSoftDropBlocked)
        }
        return copy(
            currentPiece = piece,
            pieceRow = before.pieceRow,
            pieceCol = before.pieceCol,
            millisSinceFall = before.millisSinceFall,
            isSoftDropping = before.isSoftDropping,
            isSoftDropBlocked = before.isSoftDropBlocked,
        )
    }
}
