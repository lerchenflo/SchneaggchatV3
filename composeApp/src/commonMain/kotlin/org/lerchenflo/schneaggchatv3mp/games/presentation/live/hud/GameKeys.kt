package org.lerchenflo.schneaggchatv3mp.games.presentation.live.hud

import androidx.compose.foundation.focusable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalWindowInfo

/**
 * All keys go to the game: Tab doesn't lead out of it, and it gets them back with a click or when its window is in front again.
 * [isActive] false while something else has the keys. [onLost]: nobody will say any more that a held key was released.
 */
@Composable
internal fun Modifier.takeGameKeys(isActive: Boolean = true, onLost: () -> Unit, onKey: (KeyEvent) -> Boolean): Modifier {
    val focusRequester = remember { FocusRequester() }
    val currentOnLost by rememberUpdatedState(onLost)
    val isWindowInFront = LocalWindowInfo.current.isWindowFocused
    LaunchedEffect(focusRequester, isActive, isWindowInFront) {
        if (!isWindowInFront) currentOnLost() else if (isActive) focusRequester.requestFocus()
    }
    return this
        .onFocusChanged { if (!it.hasFocus) currentOnLost() }
        .focusRequester(focusRequester)
        .onPreviewKeyEvent { event -> isActive && (event.key == Key.Tab || onKey(event)) }
        .pointerInput(focusRequester, isActive) {
            if (!isActive) return@pointerInput
            awaitPointerEventScope {
                while (true) {
                    if (awaitPointerEvent(PointerEventPass.Initial).type == PointerEventType.Press) focusRequester.requestFocus()
                }
            }
        }
        .focusable()
}
