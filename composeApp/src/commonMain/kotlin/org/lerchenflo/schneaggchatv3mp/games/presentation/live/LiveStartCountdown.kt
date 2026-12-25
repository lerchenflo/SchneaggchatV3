package org.lerchenflo.schneaggchatv3mp.games.presentation.live

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentity
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveGameId
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveParty
import org.lerchenflo.schneaggchatv3mp.sharedUi.buttons.NormalButton
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.live_get_ready
import schneaggchatv3mp.composeapp.generated.resources.live_start_cancel

/** More would only cover each other. */
private const val MAX_RACERS = 6
private const val COUNTDOWN_MILLIS = 3000f
private val RACER_HEIGHT = 64.dp
private val NUMBER_SIZE = 120.sp

/** Below the introduction of a game. */
private val SMALL_NUMBER_SIZE = 72.sp

/** The last racer starts this far behind the first one, in widths of the track. */
private const val RACER_GAP = 0.2f

/**
 * The players' snails race through the game's scenery while the server counts down. Keeps touches
 * away from the lobby below; only the host can stop it.
 */
@Composable
internal fun LiveStartCountdown(
    gameId: LiveGameId?,
    players: List<UserIdentity?>,
    startsAt: Long,
    serverNow: () -> Long,
    onCancelClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    /** The game was drawn, so it is introduced. */
    party: LiveParty? = null,
) {
    val picture = @Composable { pictureModifier: Modifier ->
        Box(modifier = pictureModifier, contentAlignment = Alignment.BottomStart) {
            LiveScenery(gameId = gameId, modifier = Modifier.fillMaxSize())
            RaceTrack(players = players.take(MAX_RACERS), startsAt = startsAt, serverNow = serverNow)
        }
    }
    val countdown = @Composable { countdownModifier: Modifier ->
        Countdown(gameId = gameId, party = party, startsAt = startsAt, serverNow = serverNow, onCancelClick = onCancelClick, modifier = countdownModifier)
    }
    val screen = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).pointerInput(Unit) { }
    if (isWindowLowAndWide()) {
        Row(modifier = screen) {
            picture(Modifier.weight(0.5f).fillMaxHeight())
            countdown(Modifier.weight(0.5f).fillMaxHeight())
        }
    } else {
        Column(modifier = screen) {
            picture(Modifier.weight(0.5f).fillMaxWidth())
            countdown(Modifier.weight(0.5f).fillMaxWidth())
        }
    }
}

@Composable
private fun Countdown(
    gameId: LiveGameId?,
    party: LiveParty?,
    startsAt: Long,
    serverNow: () -> Long,
    onCancelClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val seconds by rememberSecondsUntil(startsAt, serverNow)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
        modifier = modifier.padding(horizontal = 24.dp, vertical = 16.dp),
    ) {
        if (party != null) {
            LivePartyGameIntro(party = party, gameId = gameId)
        } else {
            Text(
                text = stringResource(Res.string.live_get_ready),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
            )
        }
        CountdownNumber(seconds = seconds.coerceAtLeast(1), fontSize = if (party != null) SMALL_NUMBER_SIZE else NUMBER_SIZE)
        if (onCancelClick != null) {
            NormalButton(text = stringResource(Res.string.live_start_cancel), onClick = onCancelClick, primary = false, modifier = Modifier.padding(top = 8.dp))
        }
    }
}

/** Jumps in with every second. */
@Composable
private fun CountdownNumber(seconds: Int, fontSize: TextUnit) {
    val scale = remember(seconds) { Animatable(1.7f) }
    LaunchedEffect(seconds) { scale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy)) }
    Text(
        text = seconds.toString(),
        fontSize = fontSize,
        lineHeight = fontSize * 1.07f,
        fontWeight = FontWeight.Black,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.graphicsLayer {
            scaleX = scale.value
            scaleY = scale.value
        },
    )
}

@Composable
private fun RaceTrack(players: List<UserIdentity?>, startsAt: Long, serverNow: () -> Long) {
    var progress by remember(startsAt) { mutableFloatStateOf(raceProgress(startsAt, serverNow)) }
    LaunchedEffect(startsAt) {
        while (progress < 1f) withFrameMillis { progress = raceProgress(startsAt, serverNow) }
    }
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val track = constraints.maxWidth
        // The first one is drawn last, so it is in front of the others
        players.withIndex().reversed().forEach { (index, player) ->
            LiveSnail(
                user = player,
                isOut = true,
                height = RACER_HEIGHT,
                modifier = Modifier.offset { IntOffset(x = (track * (progress * 0.75f - index * RACER_GAP)).toInt(), y = 0) },
            )
        }
    }
}

/** 0 at the start of the countdown, 1 when the match begins. */
private fun raceProgress(startsAt: Long, serverNow: () -> Long): Float =
    (1f - (startsAt - serverNow()) / COUNTDOWN_MILLIS).coerceIn(0f, 1f)

@Preview
@Composable
private fun LiveStartCountdownPreview() {
    SchneaggchatTheme {
        LiveStartCountdown(
            gameId = LiveGameId.SCHNEAGGGUESS_LIVE,
            players = previewUsers.values.toList(),
            startsAt = 1400L,
            serverNow = { 0L },
            onCancelClick = {},
        )
    }
}
