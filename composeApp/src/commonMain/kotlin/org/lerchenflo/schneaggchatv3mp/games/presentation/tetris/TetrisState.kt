package org.lerchenflo.schneaggchatv3mp.games.presentation.tetris

import org.lerchenflo.schneaggchatv3mp.games.domain.tetris.TetrisGame
import org.lerchenflo.schneaggchatv3mp.games.domain.tetris.TetrisMove
import org.lerchenflo.schneaggchatv3mp.games.presentation.CommonGameAction

data class TetrisState(
    val game: TetrisGame = TetrisGame(),
    /** A run is on the board, running or over. */
    val isStarted: Boolean = false,
    val isPaused: Boolean = false,
) {
    val isRunning: Boolean get() = isStarted && !game.isOver
}

sealed interface TetrisAction {
    data class Common(val action: CommonGameAction) : TetrisAction
    data class Move(val move: TetrisMove) : TetrisAction
}
