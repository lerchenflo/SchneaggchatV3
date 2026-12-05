package org.lerchenflo.schneaggchatv3mp.sharedUi.text

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.text.input.TextFieldValue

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
fun rememberSyncedTextFieldState(value: String, onValueChange: (String) -> Unit): TextFieldState =
    rememberSyncedState(
        value = value,
        onValueChange = onValueChange,
        create = { TextFieldState(value) },
        read = { it.text.toString() },
        write = { state, text -> state.setTextAndPlaceCursorAtEnd(text) },
    )

/**
 * Like the [String] version, for callers that keep the selection too (e.g. suggestions at the
 * cursor): every edit and cursor move goes out as a [TextFieldValue], and any other [value]
 * replaces the field's text and selection.
 */
@Composable
fun rememberSyncedTextFieldState(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
): TextFieldState =
    rememberSyncedState(
        value = value,
        onValueChange = onValueChange,
        create = { TextFieldState(value.text, value.selection) },
        read = { TextFieldValue(it.text.toString(), it.selection) },
        write = { state, newValue ->
            state.edit {
                replace(0, length, newValue.text)
                selection = newValue.selection
            }
        },
    )

@Composable
private fun <T> rememberSyncedState(
    value: T,
    onValueChange: (T) -> Unit,
    create: () -> TextFieldState,
    read: (TextFieldState) -> T,
    write: (TextFieldState, T) -> Unit,
): TextFieldState {
    val state = remember { create() }
    val currentValue by rememberUpdatedState(value)
    val currentOnValueChange by rememberUpdatedState(onValueChange)
    // Values sent through onValueChange that have not come back as value yet, oldest first
    val pendingEchoes = remember { ArrayDeque<T>() }

    LaunchedEffect(state) {
        snapshotFlow { read(state) }.collect { fieldValue ->
            if (fieldValue != currentValue) {
                pendingEchoes.addLast(fieldValue)
                currentOnValueChange(fieldValue)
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
        if (value != read(state)) write(state, value)
    }

    return state
}
