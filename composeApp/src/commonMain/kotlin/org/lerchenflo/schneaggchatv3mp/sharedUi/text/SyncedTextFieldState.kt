package org.lerchenflo.schneaggchatv3mp.sharedUi.text

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow

/**
 * A [TextFieldState] for the text fields that take a state, while the text itself stays in the
 * caller's state ([value] + [onValueChange], one action per edit as before).
 *
 * Every edit goes out through [onValueChange]. A [value] that comes back as the echo of an edit
 * is ignored, so fast typing never jumps back to an older text. Any other [value] (cleared after
 * sending, a restored draft, a ViewModel that trims or limits the text) replaces the field's text
 * with the cursor at the end. A ViewModel that ignores an edit leaves the field showing it until
 * [value] changes.
 */
@Composable
fun rememberSyncedTextFieldState(value: String, onValueChange: (String) -> Unit): TextFieldState {
    val state = rememberTextFieldState(initialText = value)
    val currentValue by rememberUpdatedState(value)
    val currentOnValueChange by rememberUpdatedState(onValueChange)
    // Texts sent through onValueChange that have not come back as value yet, oldest first
    val pendingEchoes = remember { ArrayDeque<String>() }

    LaunchedEffect(state) {
        snapshotFlow { state.text.toString() }.collect { text ->
            if (text != currentValue) {
                pendingEchoes.addLast(text)
                currentOnValueChange(text)
            }
        }
    }

    LaunchedEffect(value) {
        val echoIndex = pendingEchoes.indexOf(value)
        if (echoIndex >= 0) {
            repeat(echoIndex + 1) { pendingEchoes.removeFirst() }
            return@LaunchedEffect
        }
        pendingEchoes.clear()
        if (value != state.text.toString()) state.setTextAndPlaceCursorAtEnd(value)
    }

    return state
}
