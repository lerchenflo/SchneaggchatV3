package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.tooling.preview.Preview
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RunnerMode
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.PUSH_POINTS
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.RunnerHappening
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.RunnerRace
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.live_runner_close
import schneaggchatv3mp.composeapp.generated.resources.live_runner_go
import schneaggchatv3mp.composeapp.generated.resources.live_runner_pushed
import schneaggchatv3mp.composeapp.generated.resources.live_runner_saved

private const val CALL_STAYS_MILLIS = 450L
private const val CALL_FADES_MILLIS = 220
private const val CALL_STARTS_AT_SCALE = 0.4f
private const val CALL_RISES_BY = 0.6f

/** A short word for what just happened. [number] tells two equal ones apart. */
@Immutable
internal data class RaceCall(val number: Int, val text: StringResource, val points: Int? = null)

/** The last thing the own runner did well, or what it got. */
@Composable
internal fun rememberRaceCall(race: RunnerRace, ownUserId: String, mode: RunnerMode): RaceCall? {
    var call by remember(race) { mutableStateOf<RaceCall?>(null) }
    LaunchedEffect(race, ownUserId, mode) {
        val happenings = race.happenings.reader()
        val listen = { happening: RunnerHappening ->
            callFor(happening, ownUserId, mode, number = (call?.number ?: 0) + 1)?.let { call = it }
            Unit
        }
        while (true) withFrameNanos { happenings.readNew(listen) }
    }
    return call
}

private fun callFor(happening: RunnerHappening, ownUserId: String, mode: RunnerMode, number: Int): RaceCall? = when (happening) {
    is RunnerHappening.CloseCall -> RaceCall(number, Res.string.live_runner_close)
    is RunnerHappening.Pickup -> happening.thing.item?.let { RaceCall(number, it.title) }
    is RunnerHappening.Crash -> if (happening.isSaved && happening.userId == ownUserId) RaceCall(number, Res.string.live_runner_saved) else null
    is RunnerHappening.Push -> if (happening.fromId == ownUserId && happening.toId != null && !happening.isBlocked) {
        RaceCall(number, Res.string.live_runner_pushed, points = PUSH_POINTS.takeIf { mode == RunnerMode.POINTS })
    } else {
        null
    }
    else -> null
}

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
        style = MaterialTheme.typography.displaySmall,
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
