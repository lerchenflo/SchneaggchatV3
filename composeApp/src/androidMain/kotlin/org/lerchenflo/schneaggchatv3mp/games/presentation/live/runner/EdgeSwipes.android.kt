package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner

import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.ui.Modifier

/** Android only gives away the lowest 200 dp of each side, which is where the thumbs are. */
internal actual fun Modifier.keepSwipesFromBackGesture(): Modifier = systemGestureExclusion()
