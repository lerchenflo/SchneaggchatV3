package org.lerchenflo.schneaggchatv3mp.games.presentation.live

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveLobby
import org.lerchenflo.schneaggchatv3mp.games.presentation.formatGameTime
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.live_guess_time_left
import schneaggchatv3mp.composeapp.generated.resources.live_seconds
import schneaggchatv3mp.composeapp.generated.resources.live_time_cut

/** From here on the time left is red and beats with every second. */
private const val LOW_TIME_SECONDS = 10

/** Or of a short round only the last part, else all of it would be red. */
private const val LOW_TIME_SHARE = 0.4f
private const val BEAT_SCALE = 1.25f

/** A few seconds less are no news. */
private const val MIN_CUT_MILLIS = 3_000L
private const val ALARM_SHOWN_MILLIS = 1_600L
private const val ALARM_FLIES_MILLIS = 350
private const val ALARM_PULSE_SCALE = 1.15f

/** Further away than this the shown time jumps to the true one, e.g. after the app was in the background. */
private const val MAX_DRIFT_MILLIS = 150
private const val DRIFT_PER_FRAME = 0.05

/**
 * The time of a round or a move, the same in every live game: at the top, the seconds and a bar that runs
 * out. [values] stand beside the seconds with the bar below them, without any the bar is in the same line.
 */
@Composable
internal fun LiveTimer(
    endsAt: Long,
    serverNow: () -> Long,
    modifier: Modifier = Modifier,
    /** Null: the bar is full when it is first shown. */
    startsAt: Long? = null,
    /** False while nobody has to hurry. */
    canWarn: Boolean = true,
    values: (@Composable RowScope.() -> Unit)? = null,
) {
    val seconds by rememberSecondsUntil(endsAt, serverNow)
    // Of the first end: when the time is cut, the bar jumps
    val wholeMillis = remember(startsAt ?: endsAt) { (endsAt - (startsAt ?: serverNow())).coerceAtLeast(1) }
    val isLow = canWarn && seconds <= minOf(LOW_TIME_SECONDS, (wholeMillis / 1000 * LOW_TIME_SHARE).toInt())
    val shareLeft = rememberShareOfTimeLeft(endsAt, wholeMillis, serverNow)
    val barColor by animateColorAsState(if (isLow) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
    val bar = @Composable { barModifier: Modifier ->
        LinearProgressIndicator(
            progress = { shareLeft.value },
            color = barColor,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
            drawStopIndicator = {},
            modifier = barModifier.height(6.dp),
        )
    }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = modifier.fillMaxWidth()) {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
            LiveStatusValue(
                icon = Icons.Default.Timer,
                description = stringResource(Res.string.live_guess_time_left),
                text = formatGameTime(seconds * 1000L),
                isWarning = isLow,
                modifier = Modifier.beating(if (isLow) seconds else 0),
            )
            if (values == null) bar(Modifier.weight(1f)) else values()
        }
        if (values != null) bar(Modifier.fillMaxWidth())
    }
}

/** [LiveTimer] of a move; keeps its space while nobody has to move. */
@Composable
internal fun LiveMoveTimer(turnEndsAt: Long?, lobby: LiveLobby?, serverNow: () -> Long, modifier: Modifier = Modifier) {
    LiveTimer(
        endsAt = turnEndsAt ?: 0,
        serverNow = serverNow,
        startsAt = turnEndsAt?.minus(lobby.moveMillis),
        canWarn = turnEndsAt != null,
        modifier = modifier.alpha(if (turnEndsAt == null) 0f else 1f),
    )
}

/** The server's time, new with every frame. */
@Composable
internal fun rememberServerFrames(serverNow: () -> Long): State<Long> = produceState(initialValue = serverNow()) {
    val clock = FrameClock(serverNow)
    while (true) withFrameMillis { value = clock.timeAt(it) }
}

/**
 * The server's time of a frame. It goes on by the time between two frames, so whatever moves by it moves
 * evenly, and drifts to the true time instead of jumping there.
 */
internal class FrameClock(private val serverNow: () -> Long) {
    private var lastFrame: Long? = null
    private var shown = 0.0

    fun timeAt(frameMillis: Long): Long {
        val trueTime = serverNow()
        val expected = lastFrame?.let { shown + (frameMillis - it) } ?: trueTime.toDouble()
        val error = trueTime - expected
        lastFrame = frameMillis
        shown = if (abs(error) > MAX_DRIFT_MILLIS) trueTime.toDouble() else expected + error * DRIFT_PER_FRAME
        return shown.toLong()
    }
}

/** One beat for every new value of [seconds], none at 0. */
@Composable
private fun Modifier.beating(seconds: Int): Modifier {
    val scale = remember { Animatable(1f) }
    LaunchedEffect(seconds) {
        if (seconds > 0) scale.snapTo(BEAT_SCALE)
        scale.animateTo(1f, tween(durationMillis = 500))
    }
    return graphicsLayer {
        scaleX = scale.value
        scaleY = scale.value
    }
}

private data class TimeCut(val millis: Long, val newEndsAt: Long)

/**
 * Lies over a game whose time can suddenly get shorter: then the new time jumps up big and red in the
 * middle and flies to the [LiveTimer]. Never takes a touch, the game goes on below it.
 */
@Composable
internal fun LiveTimeCutAlarm(
    /** Another round: a new [endsAt] is no cut. */
    round: Int,
    endsAt: Long,
    serverNow: () -> Long,
    /** False for who has nothing left to do in this round. */
    isAffected: Boolean,
    modifier: Modifier = Modifier,
) = key(round) {
    var lastEndsAt by remember { mutableLongStateOf(endsAt) }
    var cut by remember { mutableStateOf<TimeCut?>(null) }
    LaunchedEffect(endsAt) {
        val millis = lastEndsAt - endsAt
        lastEndsAt = endsAt
        if (isAffected && millis >= MIN_CUT_MILLIS) cut = TimeCut(millis, endsAt)
    }
    Box(contentAlignment = Alignment.Center, modifier = modifier.fillMaxSize()) {
        cut?.let { AlarmClock(cut = it, serverNow = serverNow, onGone = { cut = null }) }
    }
}

@Composable
private fun AlarmClock(cut: TimeCut, serverNow: () -> Long, onGone: () -> Unit) {
    val seconds by rememberSecondsUntil(cut.newEndsAt, serverNow)
    val scale = remember(cut) { Animatable(0f) }
    val flight = remember(cut) { Animatable(0f) }
    val haptic = LocalHapticFeedback.current
    LaunchedEffect(cut) {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        scale.animateTo(ALARM_PULSE_SCALE, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        scale.animateTo(1f)
        delay(ALARM_SHOWN_MILLIS)
        flight.animateTo(1f, tween(ALARM_FLIES_MILLIS, easing = FastOutLinearInEasing))
        onGone()
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .graphicsLayer {
                val shrunk = scale.value * (1f - 0.8f * flight.value)
                scaleX = shrunk
                scaleY = shrunk
                translationY = -flight.value * size.height * 1.5f
                alpha = 1f - flight.value * 0.7f
            }
            .background(MaterialTheme.colorScheme.error, MaterialTheme.shapes.extraLarge)
            .padding(horizontal = 32.dp, vertical = 16.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(imageVector = Icons.Default.Timer, contentDescription = null, tint = MaterialTheme.colorScheme.onError, modifier = Modifier.size(44.dp))
            Text(
                text = stringResource(Res.string.live_seconds, seconds.toString()),
                style = MaterialTheme.typography.displayMedium,
                fontWeight = FontWeight.Black,
                color = MaterialTheme.colorScheme.onError,
            )
        }
        Text(
            text = stringResource(Res.string.live_time_cut, (cut.millis / 1000).toInt()),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onError,
        )
    }
}

@Preview
@Composable
private fun LiveTimerPreview() {
    SchneaggchatTheme {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            LiveTimer(endsAt = 74_000, serverNow = { 0L }, startsAt = -30_000) { Text("3/4") }
            LiveTimer(endsAt = 8_000, serverNow = { 0L }, startsAt = -22_000)
        }
    }
}

@Preview
@Composable
private fun AlarmClockPreview() {
    SchneaggchatTheme { AlarmClock(cut = TimeCut(millis = 52_000, newEndsAt = 30_000), serverNow = { 0L }, onGone = {}) }
}
