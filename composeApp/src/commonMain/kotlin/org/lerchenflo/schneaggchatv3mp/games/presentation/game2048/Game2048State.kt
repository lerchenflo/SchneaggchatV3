package org.lerchenflo.schneaggchatv3mp.games.presentation.game2048

import org.lerchenflo.schneaggchatv3mp.games.domain.game2048.Game2048Game
import org.lerchenflo.schneaggchatv3mp.games.domain.game2048.MoveDirection
import org.lerchenflo.schneaggchatv3mp.games.presentation.CommonGameAction

data class Game2048State(
    val game: Game2048Game = Game2048Game(),
    /** A run is on the board, running or over. */
    val isStarted: Boolean = false,
    val isPaused: Boolean = false,
    val elapsedMillis: Long = 0L,
) {
    val isRunning: Boolean get() = isStarted && !game.isOver
    val acceptsMoves: Boolean get() = isRunning && !isPaused
}

sealed interface Game2048Action {
    data class Common(val action: CommonGameAction) : Game2048Action
    data class Move(val direction: MoveDirection) : Game2048Action
}
