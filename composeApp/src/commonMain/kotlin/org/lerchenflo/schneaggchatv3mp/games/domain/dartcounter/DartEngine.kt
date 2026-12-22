package org.lerchenflo.schneaggchatv3mp.games.domain.dartcounter

import org.lerchenflo.schneaggchatv3mp.games.domain.GamePlayer
import org.lerchenflo.schneaggchatv3mp.games.domain.engine.SharedDeviceGameRules
import kotlin.math.roundToLong

sealed interface DartMove {
    data class Throw(val segment: DartSegment) : DartMove
    data object UndoThrow : DartMove
}

class DartEngine : SharedDeviceGameRules<DartGame, DartMove> {

    fun newGame(
        players: List<GamePlayer>,
        countdown: Int,
        inMode: DartInMode,
        outMode: DartOutMode,
    ) = DartGame(
        inMode = inMode,
        outMode = outMode,
        countdown = countdown,
        players = players.map {
            DartPlayer(player = it, score = countdown, hasOpened = inMode != DartInMode.DOUBLE_IN)
        },
    )

    override fun apply(state: DartGame, move: DartMove): DartGame = when (move) {
        is DartMove.Throw -> throwDart(state, move.segment)
        DartMove.UndoThrow -> undoLastThrow(state)
    }

    override fun isOver(state: DartGame): Boolean = state.gameOver

    /**
     * Only a finished leg counts: each player's three-dart average over the whole leg (x100),
     * without the players who never threw.
     */
    override fun results(state: DartGame): List<Pair<GamePlayer, Long>> =
        state.players
            .filter { it.totalDartsThrown > 0 }
            .map { it.player to (state.countdown * 300.0 / it.totalDartsThrown).roundToLong() }

    /**
     * Saves written before a checkout handed over can sit on a player who already finished,
     * which used to freeze the leg for good. Hand over on restore rather than discard the save.
     */
    fun resume(game: DartGame): DartGame =
        if (!game.gameOver && game.currentPlayer.isFinished) handOver(game) else game

    /**
     * Scores one dart for the active player and advances the leg: a third dart, a checkout or a
     * bust completes the turn and hands over to the next player. Under double in a dart before the
     * first double scores nothing; the opening double itself already counts.
     */
    private fun throwDart(game: DartGame, segment: DartSegment): DartGame {
        val player = game.currentPlayer
        if (game.gameOver || player.isFinished) return game

        val dart = DartThrow(
            score = segment.base,
            isDouble = segment.isDouble,
            isTriple = segment.isTriple,
            actualScore = segment.points,
        )
        val hasOpened = player.hasOpened || segment.isDouble
        val newScore = if (hasOpened) player.score - segment.points else player.score
        val isBust = isBust(newScore, segment, game.doubleOut)

        val thrown = game.copy(
            players = game.players.mapIndexed { index, other ->
                if (index != game.currentPlayerIndex) other
                else player.copy(
                    // Bust: the whole turn is worthless, the score goes back to what it was before it
                    score = if (isBust) game.turnStartScore else newScore,
                    // Darts are counted even when they bust, and a bust keeps the player opened
                    totalDartsThrown = player.totalDartsThrown + 1,
                    isFinished = !isBust && newScore == 0,
                    hasOpened = hasOpened,
                )
            },
            dartsThisTurn = if (isBust) game.dartsThisTurn else game.dartsThisTurn + dart,
            // A bust is still a dart that was thrown: leaving it out would make an undo replay a different leg
            allThrows = game.allThrows + dart,
        )
        val turnOver = isBust || thrown.dartsLeft <= 0 || thrown.currentPlayer.isFinished
        return if (turnOver && !thrown.gameOver) handOver(thrown) else thrown
    }

    /** Under double out a leg can only be closed on a double, and 1 cannot be finished from. */
    private fun isBust(newScore: Int, segment: DartSegment, doubleOut: Boolean): Boolean = when {
        !doubleOut -> newScore < 0
        newScore == 0 -> !segment.isDouble
        else -> newScore <= 1
    }

    /** Completes the turn and moves on to the next player who has not closed their leg yet. */
    private fun handOver(game: DartGame): DartGame {
        val completedTurn = DartTurn(
            playerIndex = game.currentPlayerIndex,
            playerName = game.currentPlayer.player.name,
            scoreAtStart = game.turnStartScore,
            dartsThrown = game.dartsThisTurn,
        )
        val nextIndex = (1..game.players.size)
            .map { (game.currentPlayerIndex + it) % game.players.size }
            .firstOrNull { !game.players[it].isFinished }
            ?: game.currentPlayerIndex
        return game.copy(
            currentPlayerIndex = nextIndex,
            turnStartScore = game.players[nextIndex].score,
            turnHistory = if (game.dartsThisTurn.isEmpty()) game.turnHistory else game.turnHistory + completedTurn,
            dartsThisTurn = emptyList(),
        )
    }

    /**
     * Takes back the last dart by replaying the remaining history from the start, because a turn's
     * result cannot be reversed field by field. The replay is exact: [DartGame.allThrows] holds every
     * dart that was thrown, busts included, and each bust is derived again from the same state.
     */
    private fun undoLastThrow(game: DartGame): DartGame {
        if (!game.canUndo) return game
        val start = newGame(
            players = game.players.map { it.player },
            countdown = game.countdown,
            inMode = game.inMode,
            outMode = game.outMode,
        )
        return game.allThrows.dropLast(1).fold(start) { replayed, dart -> throwDart(replayed, dart.toSegment()) }
    }
}
