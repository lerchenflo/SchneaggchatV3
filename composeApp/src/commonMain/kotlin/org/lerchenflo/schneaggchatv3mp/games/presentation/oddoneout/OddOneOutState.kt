package org.lerchenflo.schneaggchatv3mp.games.presentation.oddoneout

import org.lerchenflo.schneaggchatv3mp.games.domain.oddoneout.OddOneOutGame
import org.lerchenflo.schneaggchatv3mp.games.presentation.CommonGameAction

sealed interface OddOneOutAction {
    data class Common(val action: CommonGameAction) : OddOneOutAction
    data class OnTileTapped(val index: Int) : OddOneOutAction
}

data class OddOneOutState(
    /** Null on the start screen. */
    val game: OddOneOutGame? = null,
    val isPaused: Boolean = false,
)
