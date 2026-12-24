package org.lerchenflo.schneaggchatv3mp.games.presentation.live.schneaggio

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.offset
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoPose
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoRound
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.CenteredProgress
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveGameTitle
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveGetReady
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.rememberSecondsUntil
import org.lerchenflo.schneaggchatv3mp.sharedUi.buttons.NormalButton
import org.lerchenflo.schneaggchatv3mp.sharedUi.core.BackButton
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.text
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.live_game_io_title
import schneaggchatv3mp.composeapp.generated.resources.live_io_back_soon
import schneaggchatv3mp.composeapp.generated.resources.live_io_bot
import schneaggchatv3mp.composeapp.generated.resources.live_io_how_to
import schneaggchatv3mp.composeapp.generated.resources.live_io_loading
import schneaggchatv3mp.composeapp.generated.resources.live_io_team_mates
import schneaggchatv3mp.composeapp.generated.resources.live_io_watch_next
import schneaggchatv3mp.composeapp.generated.resources.live_io_watching

private const val NANOS_PER_MILLI = 1_000_000.0

private val MINIMAP_SIZE = 84.dp

/** [onBackClick] asks before it leaves a running match. */
@Composable
fun IoLiveRoot(onBackClick: () -> Unit, viewModel: IoLiveViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    IoLiveScreen(state = state, serverNow = viewModel::serverNow, onAction = viewModel::onAction, onBackClick = onBackClick)
}

/** The board over the whole screen with time, scores and minimap on it, and the winners at the end. */
@Composable
internal fun IoLiveScreen(
    state: IoLiveState,
    serverNow: () -> Long,
    onAction: (IoLiveAction) -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val match = state.match
    val round = match?.round
    val names = snailNames(state)
    if (match != null && round != null && state.result == null) {
        RunningRound(state, match, round, names, serverNow, onAction, onBackClick, modifier)
        return
    }
    Column(modifier = modifier.fillMaxSize()) {
        LiveGameTitle(title = stringResource(Res.string.live_game_io_title), onBackClick = onBackClick)
        Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
            when {
                match?.roundResult != null && state.isRoundBreak -> IoRoundBreak(state = state, result = match.roundResult, names = names, serverNow = serverNow)
                match != null && state.result != null -> IoLiveEnd(state = state, names = names, onAction = onAction)
                else -> CenteredProgress(text = stringResource(Res.string.live_io_loading))
            }
        }
    }
}

@Composable
private fun snailNames(state: IoLiveState): Map<Int, String> {
    val botName = stringResource(Res.string.live_io_bot)
    val players = state.match?.round?.slots?.associate { it.slot to it.userId }
        ?: state.result?.players.orEmpty().associate { it.slot to it.userId }
    return players.mapValues { (slot, userId) -> if (userId == null) "$botName ${slot + 1}" else state.users[userId]?.name.text() }
}

/** The board fills the whole screen, also behind the bars of the system; everything else lies on it. */
@Composable
private fun RunningRound(
    state: IoLiveState,
    match: IoMatch,
    round: IoRound,
    names: Map<Int, String>,
    serverNow: () -> Long,
    onAction: (IoLiveAction) -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ownSlot = state.ownSlot?.slot
    val colors = rememberIoColors(slots = round.slots, ownTeam = state.ownSlot?.team)
    val scene = remember(round.startsAt, ownSlot) { IoScene(round, ownSlot) }
    val ground = remember(round.map) { IoGroundOutlines(round.map) }
    val landOutlines = remember(round.map) { IoLandOutlines(round.map.size, round.slots) }
    val land = remember(landOutlines, match.land) { landOutlines.of(match.land) }
    var steerAngle by remember(scene) { mutableStateOf<Double?>(null) }
    val steer = remember(scene, onAction) {
        { angle: Double ->
            steerAngle = angle
            onAction(IoLiveAction.OnSteer(angle))
        }
    }
    // Before the new land is drawn, or it would be seen for one frame before it is filled
    SideEffect { scene.onMatch(match) }
    VibrateOnRockHit(scene.effects)
    FrameLoop(scene = scene, state = state, round = round, steerAngle = { steerAngle }, serverNow = serverNow, onDrive = { pose -> if (ownSlot != null) onAction(IoLiveAction.OnDrive(ownSlot, pose)) })

    val input = if (state.isWatching) {
        // The button below does the same, for everyone who doesn't find the tap
        Modifier.clickable(interactionSource = null, indication = null) { onAction(IoLiveAction.OnWatchNextClick) }
    } else {
        Modifier.steerWithTouch(steer, boardTilt = BOARD_TILT).useExtraWithKey { onAction(IoLiveAction.OnUseExtraClick) }.steerWithKeys(steer)
    }
    Box(modifier = modifier.fillMaxSize().then(input)) {
        IoBoard(
            match = match,
            ground = ground,
            land = land,
            scene = scene,
            colors = colors,
            // The own snail is the one in the middle, a name would only hide the way ahead
            names = names - setOfNotNull(ownSlot),
            ownSlot = ownSlot,
            users = state.users,
            serverNow = serverNow,
            modifier = Modifier.behindSystemBars(WindowInsets.systemBars),
        )
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(modifier = Modifier.weight(1f).padding(start = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    HudSurface(shape = CircleShape) { BackButton(onBackClick = onBackClick, contentPadding = PaddingValues(0.dp)) }
                    state.ownSlot?.let { own ->
                        val share = remember(match.land) { match.landShare(own.team) }
                        IoOwnLand(share = share, kills = match.scores[own.slot]?.kills ?: 0, color = colors.snail(own.slot))
                    }
                }
                IoTimeLeft(round = round, serverNow = serverNow)
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.TopEnd) {
                    IoStandings(standings = state.standings, colors = colors, names = names)
                }
            }
            IoFeed(feed = match.feed, names = names)
        }
        IoMinimap(
            match = match,
            ground = ground,
            land = land,
            colors = colors,
            ownSlot = ownSlot,
            serverNow = serverNow,
            modifier = Modifier.align(Alignment.BottomStart).padding(12.dp).size(MINIMAP_SIZE),
        )
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.align(Alignment.BottomCenter).padding(start = MINIMAP_SIZE, end = MINIMAP_SIZE, bottom = 16.dp),
        ) {
            if (state.isWatching) {
                WatchingBar(watchedName = state.watchedSlot?.let { names[it] }.orEmpty(), onNextClick = { onAction(IoLiveAction.OnWatchNextClick) })
            } else if (match.snails.isNotEmpty() && !state.isOwnSnailAlive) {
                HudText(text = stringResource(Res.string.live_io_back_soon), style = MaterialTheme.typography.titleLarge)
            }
        }
        state.ownExtra?.let { held ->
            IoExtraButton(
                held = held,
                serverNow = serverNow,
                onClick = { onAction(IoLiveAction.OnUseExtraClick) },
                modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
            )
        }
        StartCountdown(
            round = round,
            isPlayer = ownSlot != null,
            teamMateNames = state.teamMates.mapNotNull { names[it.slot] },
            serverNow = serverNow,
            modifier = Modifier.align(Alignment.Center),
        )
    }
}

/** The app keeps every screen between the bars of the system, this reaches out behind them. */
private fun Modifier.behindSystemBars(bars: WindowInsets): Modifier = layout { measurable, constraints ->
    val left = bars.getLeft(this, layoutDirection)
    val top = bars.getTop(this)
    val placeable = measurable.measure(
        constraints.offset(horizontal = left + bars.getRight(this, layoutDirection), vertical = top + bars.getBottom(this))
    )
    layout(constraints.maxWidth, constraints.maxHeight) { placeable.place(-left, -top) }
}

@Composable
private fun VibrateOnRockHit(effects: IoEffects) {
    val haptic = LocalHapticFeedback.current
    LaunchedEffect(effects.rockHits) {
        if (effects.rockHits > 0) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    }
}

/** Moves [scene] with every frame of the display, whether the server has sent something or not. */
@Composable
private fun FrameLoop(
    scene: IoScene,
    state: IoLiveState,
    round: IoRound,
    steerAngle: () -> Double?,
    serverNow: () -> Long,
    onDrive: (IoPose) -> Unit,
) {
    val currentState by rememberUpdatedState(state)
    LaunchedEffect(scene) {
        var lastFrame = withFrameNanos { it }
        while (true) {
            withFrameNanos { now ->
                val isDriving = serverNow() in round.startsAt..round.endsAt
                scene.advance(
                    frameMillis = (now - lastFrame) / NANOS_PER_MILLI,
                    steerAngle = steerAngle(),
                    isDriving = isDriving,
                    hasLantern = currentState.hasLantern,
                    watchedSlot = currentState.watchedSlot,
                )
                if (isDriving) scene.ownPose?.let { onDrive(it) }
                lastFrame = now
            }
        }
    }
}

@Composable
private fun WatchingBar(watchedName: String, onNextClick: () -> Unit) {
    HudText(text = stringResource(Res.string.live_io_watching, watchedName), style = MaterialTheme.typography.titleMedium)
    NormalButton(text = stringResource(Res.string.live_io_watch_next), onClick = onNextClick, primary = false)
}

/** Over the board, so everyone can already see where they start. */
@Composable
private fun StartCountdown(round: IoRound, isPlayer: Boolean, teamMateNames: List<String>, serverNow: () -> Long, modifier: Modifier = Modifier) {
    val seconds by rememberSecondsUntil(round.startsAt, serverNow)
    if (seconds <= 0) return
    // The own snail waits between the two
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(120.dp),
        modifier = modifier.padding(24.dp),
    ) {
        HudSurface {
            LiveGetReady(seconds, modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp))
        }
        if (isPlayer) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (teamMateNames.isNotEmpty()) {
                    HudText(text = stringResource(Res.string.live_io_team_mates, teamMateNames.joinToString()), style = MaterialTheme.typography.titleMedium)
                }
                HudText(text = stringResource(Res.string.live_io_how_to), style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}

/** Readable on every ground of the board. */
@Composable
private fun HudText(text: String, style: TextStyle) {
    HudSurface {
        Text(text = text, style = style, textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
    }
}

@Preview
@Composable
private fun IoLiveScreenPreview() {
    SchneaggchatTheme { IoLiveScreen(state = previewIoState(), serverNow = { 60_000L }, onAction = {}, onBackClick = {}) }
}
