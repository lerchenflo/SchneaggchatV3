package org.lerchenflo.schneaggchatv3mp.games.presentation.gridrush

import org.lerchenflo.schneaggchatv3mp.games.domain.GameDifficulty
import org.lerchenflo.schneaggchatv3mp.games.domain.gridrush.Cell
import org.lerchenflo.schneaggchatv3mp.games.domain.gridrush.GridRushGame
import org.lerchenflo.schneaggchatv3mp.games.presentation.CommonGameAction

sealed interface GridRushAction {
    data class Common(val action: CommonGameAction) : GridRushAction
    /** The screen noticed a possible day change (midnight passed or app resumed). */
    data object CheckDayChanged : GridRushAction
    data class OnDragStart(val cell: Cell) : GridRushAction
    data class OnDragMove(val cell: Cell) : GridRushAction
    data object OnDragEnd : GridRushAction
}

data class GridRushState(
    val game: GridRushGame,
    /** Difficulty of the run on screen; the global selector may have changed since. */
    val difficulty: GameDifficulty,
    val isStarted: Boolean = false,
    /** False during the free planning phase before the first tile press. */
    val clockStarted: Boolean = false,
    val isPaused: Boolean = false,
    val elapsedMillis: Long = 0L,
) {
    val isRunning: Boolean get() = isStarted && !game.isOver
}
