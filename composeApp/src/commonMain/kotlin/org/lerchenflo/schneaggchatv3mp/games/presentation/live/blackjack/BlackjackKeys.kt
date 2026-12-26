package org.lerchenflo.schneaggchatv3mp.games.presentation.live.blackjack

import androidx.compose.foundation.focusable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.Modifier
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BlackjackMoveKind

/** Not Enter: a second tap on it would already bet in the next round. */
internal const val GO_ON_LETTER = "N"

/** H, S, D and P for the moves, N after the result. While betting 1 to 4 for the chips, 0 clears them and Enter bets. */
@Composable
internal fun Modifier.playBlackjackWithKeys(state: BlackjackState, onAction: (BlackjackAction) -> Unit): Modifier {
    val focusRequester = remember { FocusRequester() }
    val heldKeys = remember { mutableSetOf<Key>() }
    LaunchedEffect(focusRequester) { focusRequester.requestFocus() }
    return this.focusRequester(focusRequester)
        .onPreviewKeyEvent { event ->
            if (event.type == KeyEventType.KeyUp) heldKeys -= event.key
            val action = actionOf(event.key, state) ?: return@onPreviewKeyEvent false
            // A held key repeats itself: one hit must not become three
            if (event.type == KeyEventType.KeyDown && heldKeys.add(event.key)) onAction(action)
            true
        }
        .focusable()
}

/** The key of a move, the same in every language. */
internal val BlackjackMoveKind.letter: String
    get() = when (this) {
        BlackjackMoveKind.HIT -> "H"
        BlackjackMoveKind.STAND -> "S"
        BlackjackMoveKind.DOUBLE -> "D"
        BlackjackMoveKind.SPLIT -> "P"
    }

private fun actionOf(key: Key, state: BlackjackState): BlackjackAction? = when {
    state.ownTurn != null -> moveOf(key)?.let { BlackjackAction.OnMoveClick(it) }
    state.canBet -> state.table?.let { betActionOf(key, it.betStep) }
    state.canGoOn && key == Key.N -> BlackjackAction.OnGoOnClick
    else -> null
}

private fun moveOf(key: Key): BlackjackMoveKind? = when (key) {
    Key.H -> BlackjackMoveKind.HIT
    Key.S -> BlackjackMoveKind.STAND
    Key.D -> BlackjackMoveKind.DOUBLE
    Key.P -> BlackjackMoveKind.SPLIT
    else -> null
}

private fun betActionOf(key: Key, betStep: Int): BlackjackAction? = when (key) {
    Key.One, Key.NumPad1 -> BlackjackAction.OnChipClick(BlackjackChipKind.ONE.value(betStep))
    Key.Two, Key.NumPad2 -> BlackjackAction.OnChipClick(BlackjackChipKind.FIVE.value(betStep))
    Key.Three, Key.NumPad3 -> BlackjackAction.OnChipClick(BlackjackChipKind.TEN.value(betStep))
    Key.Four, Key.NumPad4 -> BlackjackAction.OnChipClick(BlackjackChipKind.FIFTY.value(betStep))
    Key.Zero, Key.NumPad0, Key.Backspace -> BlackjackAction.OnClearBetClick
    Key.Enter, Key.NumPadEnter -> BlackjackAction.OnBetClick
    else -> null
}
