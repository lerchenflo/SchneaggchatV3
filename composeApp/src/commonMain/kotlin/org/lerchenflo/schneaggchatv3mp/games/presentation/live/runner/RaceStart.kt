package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveGameId
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.HudText
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveMessage
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveScenery
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.rememberSecondsUntil
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.text
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.go_back
import schneaggchatv3mp.composeapp.generated.resources.live_runner_go
import schneaggchatv3mp.composeapp.generated.resources.live_runner_no_3d
import schneaggchatv3mp.composeapp.generated.resources.live_runner_no_3d_hint
import kotlin.time.Duration.Companion.seconds

// What every 3D race has around its picture

private const val COUNT_UP_MILLIS = 1_100
private const val COUNTDOWN_FALLS_FROM = 2.2f

/** A device that has not shown anything by then never will. */
private val LONGEST_3D_START = 15.seconds
private val HOW_TO_MAX_WIDTH = 360.dp

/** The scenery of the lobby's countdown stays until the 3D picture is there. */
@Composable
internal fun RaceCover(gameId: LiveGameId, howTo: String) {
    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        LiveScenery(gameId = gameId, modifier = Modifier.weight(1f).fillMaxWidth())
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterVertically),
            modifier = Modifier.weight(1f).fillMaxWidth().padding(24.dp),
        ) {
            CircularProgressIndicator()
            Text(
                text = howTo,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = HOW_TO_MAX_WIDTH),
            )
        }
    }
}

@Composable
internal fun No3dMessage(onBackClick: () -> Unit) = LiveMessage(
    icon = Icons.Default.ViewInAr,
    title = stringResource(Res.string.live_runner_no_3d),
    text = stringResource(Res.string.live_runner_no_3d_hint),
    buttonText = stringResource(Res.string.go_back),
    onButtonClick = onBackClick,
)

/** Counts only while the app is seen: in the background nothing is drawn. */
@Composable
internal fun GiveUpAfterLongStart(race: Any, onFailed: () -> Unit) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(race, lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            delay(LONGEST_3D_START)
            onFailed()
        }
    }
}

/** Over the track, so everyone can already see where they start. */
@Composable
internal fun StartCountdown(startsAt: Long, howTo: String?, serverNow: () -> Long, modifier: Modifier = Modifier) {
    val seconds by rememberSecondsUntil(startsAt, serverNow)
    var hasWaited by remember { mutableStateOf(false) }
    if (seconds <= 0) {
        if (hasWaited) RaceCallText(call = RaceCall(number = 0, text = Res.string.live_runner_go), modifier = modifier)
        return
    }
    LaunchedEffect(Unit) { hasWaited = true }
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp), modifier = modifier.padding(24.dp)) {
        CountdownNumber(seconds)
        if (howTo != null) HudText(text = howTo, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.widthIn(max = HOW_TO_MAX_WIDTH))
    }
}

/** Every second falls into the picture. */
@Composable
private fun CountdownNumber(seconds: Int) {
    val scale = remember { Animatable(1f) }
    LaunchedEffect(seconds) {
        scale.snapTo(COUNTDOWN_FALLS_FROM)
        scale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
    }
    ArcadeText(
        text = seconds.toString(),
        style = MaterialTheme.typography.displayLarge,
        modifier = Modifier.graphicsLayer {
            scaleX = scale.value
            scaleY = scale.value
        },
    )
}

/** From 0 to 1, for numbers that count up to their value. */
@Composable
internal fun rememberCountUp(): State<Float> {
    val share = remember { Animatable(0f) }
    LaunchedEffect(Unit) { share.animateTo(1f, tween(COUNT_UP_MILLIS, easing = FastOutSlowInEasing)) }
    return share.asState()
}
