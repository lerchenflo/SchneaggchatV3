package org.lerchenflo.schneaggchatv3mp.games.presentation.live.hud

import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.focus.FocusRequester

private const val FOCUS_TRIES = 3

/**
 * Compose throws when whatever had the focus before is gone from the screen already, such as a part of the lobby when a match begins.
 * Then it forgets that one, and the next try works.
 *
 * @return whether it didn't throw.
 */
internal fun FocusRequester.requestFocusSafely(focusManager: FocusManager): Boolean = try {
    requestFocus()
    true
} catch (_: IllegalStateException) {
    forgetFocus(focusManager)
    false
}

/** For whoever asks only once. */
internal suspend fun FocusRequester.requestFocusUntilSafe(focusManager: FocusManager) {
    repeat(FOCUS_TRIES) {
        if (requestFocusSafely(focusManager)) return
        withFrameNanos {}
    }
}

/** It is forgotten before Compose tells the parents of the lost one, and only that part throws again. */
private fun forgetFocus(focusManager: FocusManager) {
    try {
        focusManager.clearFocus(force = true)
    } catch (_: IllegalStateException) {
    }
}
