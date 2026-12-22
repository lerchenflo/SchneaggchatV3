package org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggahus

import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggahus.Position
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggahus.SchneaggaHusGame
import org.lerchenflo.schneaggchatv3mp.games.presentation.CommonGameAction

sealed interface SchneaggaHusAction {
    data class Common(val action: CommonGameAction) : SchneaggaHusAction
    data class OnSwitchClick(val position: Position) : SchneaggaHusAction
}

data class SchneaggaHusState(
    /** Before a run this is an idle map, shown behind the start screen. */
    val game: SchneaggaHusGame,
    val isStarted: Boolean = false,
    val isPaused: Boolean = false,
) {
    val isRunning: Boolean get() = isStarted && !game.isOver
}
