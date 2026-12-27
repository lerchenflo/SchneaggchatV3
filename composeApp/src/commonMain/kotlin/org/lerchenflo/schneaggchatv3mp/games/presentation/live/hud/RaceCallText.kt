package org.lerchenflo.schneaggchatv3mp.games.presentation.live.hud

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.tooling.preview.Preview
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.live_runner_go

private const val CALL_STAYS_MILLIS = 450L
private const val CALL_FADES_MILLIS = 220
private const val CALL_STARTS_AT_SCALE = 0.4f
private const val CALL_RISES_BY = 0.6f

/** A short word for what just happened. [number] tells two equal ones apart. [isMinor]: happens so often that it is only said quietly. */
@Immutable
internal data class RaceCall(val number: Int, val text: StringResource, val points: Int? = null, val isMinor: Boolean = false)

/** Jumps up, and is gone before the next obstacle. */
@Composable
internal fun RaceCallText(call: RaceCall, modifier: Modifier = Modifier) = key(call.number) {
    val scale = remember { Animatable(CALL_STARTS_AT_SCALE) }
    val gone = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        launch { scale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium)) }
        delay(CALL_STAYS_MILLIS)
        gone.animateTo(1f, tween(CALL_FADES_MILLIS))
    }
    if (gone.value < 1f) ArcadeText(
        text = listOfNotNull(stringResource(call.text), call.points?.let { "+$it" }).joinToString(" "),
        style = if (call.isMinor) MaterialTheme.typography.titleLarge else MaterialTheme.typography.displaySmall,
        modifier = modifier.graphicsLayer {
            scaleX = scale.value
            scaleY = scale.value
            alpha = 1f - gone.value
            translationY = -size.height * CALL_RISES_BY * gone.value
        },
    )
}

@Preview
@Composable
private fun RaceCallTextPreview() {
    SchneaggchatTheme { RaceCallText(call = RaceCall(number = 1, text = Res.string.live_runner_go)) }
}
