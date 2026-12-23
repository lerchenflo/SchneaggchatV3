package org.lerchenflo.schneaggchatv3mp.games.presentation.live.blockfall

import kotlin.random.Random
import org.lerchenflo.schneaggchatv3mp.games.domain.GameDifficulty
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BlockfallBattle
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BlockfallEnd
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BlockfallFighter
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BlockfallStanding
import org.lerchenflo.schneaggchatv3mp.games.domain.live.OwnBlockfallField
import org.lerchenflo.schneaggchatv3mp.games.domain.tetris.TetrisEngine
import org.lerchenflo.schneaggchatv3mp.games.domain.tetris.TetrisGame
import org.lerchenflo.schneaggchatv3mp.games.domain.tetris.TetrisGarbage
import org.lerchenflo.schneaggchatv3mp.games.domain.tetris.TetrisMove
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.previewLobbyState
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.previewUsers

// Sample data for the previews of the Blockfall battle only

/** Some pieces next to each other, and the first garbage already in the field. */
private fun previewGame(seed: Int, pieces: Int): TetrisGame {
    val engine = TetrisEngine(Random(seed))
    val start = engine.newGame(GameDifficulty.MEDIUM).copy(garbage = listOf(TetrisGarbage(fromPiece = 1, rows = 2, hole = seed % 10)))
    return (0 until pieces).fold(start) { game, piece ->
        val direction = if (piece % 2 == 0) TetrisMove.LEFT else TetrisMove.RIGHT
        val moved = (0 until (piece * 3 + 2) % 6).fold(game) { state, _ -> engine.apply(state, direction) }
        engine.apply(moved, TetrisMove.HARD_DROP)
    }
}

private fun previewFighter(userId: String, seed: Int, pieces: Int, score: Int, isOut: Boolean = false) =
    BlockfallFighter(userId, pieceNumber = pieces, board = previewGame(seed, pieces).board, score = score, isOut = isOut)

/** Anna plays, unless [ownUserId] is somebody who only watches. */
internal fun previewBlockfallState(ownUserId: String = "anna") = BlockfallLiveState(
    ownUserId = ownUserId,
    lobby = previewLobbyState().lobby,
    match = BlockfallBattle(
        startsAt = 0L,
        endsAt = 214_000L,
        fighters = listOf(
            previewFighter("anna", seed = 1, pieces = 12, score = 700),
            previewFighter("ben", seed = 2, pieces = 14, score = 900),
            previewFighter("clara", seed = 5, pieces = 9, score = 300),
            previewFighter("david", seed = 4, pieces = 17, score = 100, isOut = true),
        ),
    ),
    ownField = OwnBlockfallField(previewGame(seed = 1, pieces = 12).copy(score = 700, garbage = listOf(TetrisGarbage(fromPiece = 14, rows = 4, hole = 2))))
        .takeIf { ownUserId == "anna" },
    users = previewUsers,
)

internal val previewBlockfallEnd = BlockfallEnd(
    winnerIds = setOf("ben"),
    standings = listOf(
        BlockfallStanding("ben", place = 1, score = 2400, lines = 21, survivedMillis = 187_000),
        BlockfallStanding("anna", place = 2, score = 1900, lines = 17, survivedMillis = 181_000),
        BlockfallStanding("clara", place = 3, score = 800, lines = 8, survivedMillis = 122_000),
        BlockfallStanding("david", place = 4, score = 100, lines = 1, survivedMillis = 61_000),
    ),
)
