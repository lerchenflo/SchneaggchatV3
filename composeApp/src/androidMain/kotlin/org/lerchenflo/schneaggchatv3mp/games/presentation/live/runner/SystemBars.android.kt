package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner

import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.LifecycleResumeEffect

/** The countdown and the race overlap, the bars only come back when neither hides them any more. */
private var hiderCount = 0

@Composable
internal actual fun HideSystemBars() {
    val window = LocalActivity.current?.window ?: return
    val view = LocalView.current
    val isFocused = LocalWindowInfo.current.isWindowFocused
    LifecycleResumeEffect(window, view) {
        val controller = WindowCompat.getInsetsController(window, view)
        hiderCount++
        controller.hideBars()
        onPauseOrDispose {
            hiderCount--
            if (hiderCount == 0) controller.showBars()
        }
    }
    // After a change of the display size a hide before the focus gets lost
    LaunchedEffect(window, view, isFocused) {
        if (isFocused) WindowCompat.getInsetsController(window, view).hideBars()
    }
}

private fun WindowInsetsControllerCompat.hideBars() {
    systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
    hide(WindowInsetsCompat.Type.systemBars())
}

private fun WindowInsetsControllerCompat.showBars() {
    show(WindowInsetsCompat.Type.systemBars())
    systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_DEFAULT
}
