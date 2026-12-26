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

/** H, S, D and P for the moves. While betting 1 to 4 for the chips, 0 clears them and Enter bets. After a round Enter goes on. */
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
    state.canBet -> betActionOf(key, state.table?.chipValues.orEmpty())
    state.canGoOn -> BlackjackAction.OnGoOnClick.takeIf { key == Key.Enter || key == Key.NumPadEnter }
    else -> null
}

private fun moveOf(key: Key): BlackjackMoveKind? = when (key) {
    Key.H -> BlackjackMoveKind.HIT
    Key.S -> BlackjackMoveKind.STAND
    Key.D -> BlackjackMoveKind.DOUBLE
    Key.P -> BlackjackMoveKind.SPLIT
    else -> null
}

private fun betActionOf(key: Key, chipValues: List<Int>): BlackjackAction? = when (key) {
    Key.One, Key.NumPad1 -> chipValues.action(0)
    Key.Two, Key.NumPad2 -> chipValues.action(1)
    Key.Three, Key.NumPad3 -> chipValues.action(2)
    Key.Four, Key.NumPad4 -> chipValues.action(3)
    Key.Zero, Key.NumPad0, Key.Backspace -> BlackjackAction.OnClearBetClick
    Key.Enter, Key.NumPadEnter -> BlackjackAction.OnBetClick
    else -> null
}

private fun List<Int>.action(index: Int) = getOrNull(index)?.let(BlackjackAction::OnChipClick)
