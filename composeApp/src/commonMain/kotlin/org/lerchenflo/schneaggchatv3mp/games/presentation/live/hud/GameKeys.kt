package org.lerchenflo.schneaggchatv3mp.games.presentation.live.hud

import androidx.compose.foundation.focusable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalWindowInfo
import kotlinx.coroutines.delay

/** How long the keys can be gone at most while the window is in front. */
private const val KEY_CHECK_MILLIS = 250L

/** All keys go to the game: Tab doesn't lead out of it. The rest is as in [keepGameKeys]. */
@Composable
internal fun Modifier.takeGameKeys(isActive: Boolean = true, onLost: () -> Unit, onKey: (KeyEvent) -> Boolean): Modifier = this
    .onPreviewKeyEvent { event -> isActive && (event.key == Key.Tab || onKey(event)) }
    .keepGameKeys(isActive, onLost)

/**
 * The game gets the keys by itself, also when its window is in front again: no click is needed.
 * [isActive] false while something else has the keys. [onLost]: nobody will say any more that a held key was released.
 */
@Composable
internal fun Modifier.keepGameKeys(isActive: Boolean = true, onLost: () -> Unit = {}): Modifier {
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    var hasKeys by remember { mutableStateOf(false) }
    val currentOnLost by rememberUpdatedState(onLost)
    val isWindowInFront = LocalWindowInfo.current.isWindowFocused
    LaunchedEffect(focusRequester, isActive, isWindowInFront) {
        if (!isWindowInFront) currentOnLost()
        if (!isWindowInFront || !isActive) return@LaunchedEffect
        focusRequester.requestFocusSafely(focusManager)
        while (true) {
            giveKeysToWindowContent()
            if (!hasKeys) focusRequester.requestFocusSafely(focusManager)
            delay(KEY_CHECK_MILLIS)
        }
    }
    return this
        .onFocusChanged {
            hasKeys = it.hasFocus
            if (!it.hasFocus) currentOnLost()
        }
        .focusRequester(focusRequester)
        .pointerInput(focusRequester, isActive) {
            if (!isActive) return@pointerInput
            awaitPointerEventScope {
                while (true) {
                    // The release too: a clicked button took them, and the space bar would click it again
                    val type = awaitPointerEvent(PointerEventPass.Initial).type
                    if (type == PointerEventType.Press || type == PointerEventType.Release) focusRequester.requestFocusSafely(focusManager)
                }
            }
        }
        .focusable()
}

/** Desktop: the window can be in front while none of its parts hears the keys, and Compose doesn't notice. */
internal expect fun giveKeysToWindowContent()
