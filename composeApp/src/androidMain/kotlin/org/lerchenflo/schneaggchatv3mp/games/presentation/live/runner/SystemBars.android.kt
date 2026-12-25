package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner

import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.LifecycleResumeEffect

@Composable
internal actual fun HideSystemBars() {
    val window = LocalActivity.current?.window ?: return
    val view = LocalView.current
    LifecycleResumeEffect(window, view) {
        val controller = WindowCompat.getInsetsController(window, view)
        val behaviorBefore = controller.systemBarsBehavior
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
        onPauseOrDispose {
            controller.show(WindowInsetsCompat.Type.systemBars())
            controller.systemBarsBehavior = behaviorBefore
        }
    }
}
