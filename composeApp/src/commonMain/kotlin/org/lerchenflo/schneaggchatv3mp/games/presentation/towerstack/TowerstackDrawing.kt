package org.lerchenflo.schneaggchatv3mp.games.presentation.towerstack

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color

// Colors and times of the tower, for the game alone and online. The blocks are in TowerView and TowerCollapse

/** Until a piece that was cut off is out of the picture. */
internal const val CUT_FALL_MILLIS = 1_500

private const val FIRST_HUE = 195f
private const val HUE_STEP = 17f

/** Runs from 0 to 1 once for every new [cause] in [millis]. */
@Composable
internal fun rememberFall(cause: Any?, millis: Int): Animatable<Float, *> {
    val fall = remember(cause) { Animatable(0f) }
    LaunchedEffect(cause) { if (cause != null) fall.animateTo(1f, tween(millis, easing = LinearEasing)) }
    return fall
}

/** Goes around the color circle in small steps the higher the tower gets. */
internal fun towerColor(level: Int): Color = Color.hsl((FIRST_HUE + level * HUE_STEP) % 360f, saturation = 0.68f, lightness = 0.56f)
