package org.lerchenflo.schneaggchatv3mp.games.presentation.morse

import org.lerchenflo.schneaggchatv3mp.games.domain.morse.MorseGame
import org.lerchenflo.schneaggchatv3mp.games.presentation.CommonGameAction

data class MorseState(
    val game: MorseGame = MorseGame(),
)

sealed interface MorseAction {
    /** Start, stop, pause and leave of the challenge; stopping goes back to free practice. */
    data class Common(val action: CommonGameAction) : MorseAction

    /** The screen became visible: get the tone ready so the first press beeps without delay. */
    data object PrepareTone : MorseAction
    data object KeyDown : MorseAction

    /** The key is no longer held, also when the press was cancelled. */
    data object KeyUp : MorseAction

    /** A press was completed after [heldMillis]. */
    data class KeyPressed(val heldMillis: Long) : MorseAction
    data object ClearCode : MorseAction
}
