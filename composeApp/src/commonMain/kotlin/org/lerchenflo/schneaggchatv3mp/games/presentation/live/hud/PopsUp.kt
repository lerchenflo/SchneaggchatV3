package org.lerchenflo.schneaggchatv3mp.games.presentation.live.hud

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val STAYS_MILLIS = 450L
private const val FADES_MILLIS = 220
private const val STARTS_AT_SCALE = 0.4f
private const val RISES_BY = 0.6f

/**
 * Jumps up, and is gone before the next obstacle. [number] is another one each time, else the same thing would not jump up again.
 * Keywords: pop up, animation, appear, jump, fade, race
 */
@Composable
internal fun PopsUp(number: Int, modifier: Modifier = Modifier, staysMillis: Long = STAYS_MILLIS, content: @Composable () -> Unit) = key(number) {
    val scale = remember { Animatable(STARTS_AT_SCALE) }
    val gone = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        launch { scale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium)) }
        delay(staysMillis)
        gone.animateTo(1f, tween(FADES_MILLIS))
    }
    if (gone.value < 1f) Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.graphicsLayer {
            scaleX = scale.value
            scaleY = scale.value
            alpha = 1f - gone.value
            translationY = -size.height * RISES_BY * gone.value
        },
    ) { content() }
}
