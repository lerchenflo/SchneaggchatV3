package org.lerchenflo.schneaggchatv3mp.sharedUi

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/**
 * Whether a text field may show its error yet. Hidden while the user types; shown once they pause
 * or leave the field, so nobody gets an error for a half-typed value.
 */
@Stable
class DelayedFieldError {
    var canShow by mutableStateOf(false)
        private set

    private var hadFocus = false

    /** Call from the field's onFocusChanged: leaving the field shows the error right away. */
    fun onFocusChanged(hasFocus: Boolean) {
        if (hadFocus && !hasFocus) canShow = true
        hadFocus = hasFocus
    }

    internal fun hide() {
        canShow = false
    }

    internal fun show() {
        canShow = true
    }
}

/**
 * Every change of [value] hides the error again and restarts the timer; after [pause] without
 * typing the error may show.
 */
@Composable
fun rememberDelayedFieldError(value: String, pause: Duration = 1.seconds): DelayedFieldError {
    val delayedError = remember { DelayedFieldError() }
    LaunchedEffect(value) {
        delayedError.hide()
        delay(pause)
        delayedError.show()
    }
    return delayedError
}
