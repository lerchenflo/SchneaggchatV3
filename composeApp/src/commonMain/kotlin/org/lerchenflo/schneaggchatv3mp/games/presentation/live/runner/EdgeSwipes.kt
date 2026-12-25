package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner

import androidx.compose.ui.Modifier

/** A swipe that starts at the border of the screen steers, instead of asking whether to leave the race. */
internal expect fun Modifier.keepSwipesFromBackGesture(): Modifier
