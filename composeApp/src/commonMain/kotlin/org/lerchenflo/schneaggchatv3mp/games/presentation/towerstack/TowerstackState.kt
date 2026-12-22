package org.lerchenflo.schneaggchatv3mp.games.presentation.towerstack

import org.lerchenflo.schneaggchatv3mp.games.domain.towerstack.TowerstackGame
import org.lerchenflo.schneaggchatv3mp.games.presentation.CommonGameAction

data class TowerstackState(
    val game: TowerstackGame = TowerstackGame(),
    /** A run is on the board, running or over. */
    val isStarted: Boolean = false,
    val isPaused: Boolean = false,
) {
    val isRunning: Boolean get() = isStarted && !game.isOver
}

sealed interface TowerstackAction {
    data class Common(val action: CommonGameAction) : TowerstackAction
    data object PlacePlatform : TowerstackAction
}
