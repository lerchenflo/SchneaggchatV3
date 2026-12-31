package org.lerchenflo.schneaggchatv3mp.games.presentation.live.rodeo

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveGameId
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RodeoEnd
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RodeoMatch
import org.lerchenflo.schneaggchatv3mp.games.presentation.formatGameTime
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.CenteredProgress
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.HudSpectatorCount
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveEndLine
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveGameTitle
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveMatchEnd
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveRoundCountdown
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveTimer
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.isLowAndWide
import org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggrodeo.FrameClock
import org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggrodeo.RodeoCounters
import org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggrodeo.RodeoPeopleUi
import org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggrodeo.RodeoPlayArea
import org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggrodeo.SchneaggRodeoAction
import org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggrodeo.SchneaggRodeoFrame
import org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggrodeo.SchneaggRodeoState
import org.lerchenflo.schneaggchatv3mp.sharedUi.core.BackButton
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.text
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.games_schneaggrodeo_title
import schneaggchatv3mp.composeapp.generated.resources.live_points
import schneaggchatv3mp.composeapp.generated.resources.live_rodeo_end_detail

/** Two lines of numbers and the ranking need more room above the track than the solo game's. */
private val TOP_BAR_HEIGHT = 136.dp

/** On the track of a phone held sideways, below those two lines. */
private val BANNER_TOP_ON_TRACK = 112.dp

/** [onBackClick] asks before it leaves a running match. */
@Composable
fun RodeoLiveRoot(onBackClick: () -> Unit, viewModel: RodeoLiveViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    // Not delegated: the canvas reads them in the draw phase, so a new frame only redraws
    val frame = viewModel.frame.collectAsStateWithLifecycle()
    val people = viewModel.people.collectAsStateWithLifecycle()
    FrameClock(
        running = state.isRiding && state.match?.end == null,
        onFrame = { viewModel.onAction(RodeoLiveAction.OnRide(SchneaggRodeoAction.OnFrame(it))) },
    )
    RodeoLiveScreen(
        state = state,
        frame = { frame.value },
        people = { people.value },
        serverNow = viewModel::serverNow,
        showKeyHints = viewModel.showKeyHints,
        onAction = viewModel::onAction,
        onBackClick = onBackClick,
    )
}

/** The own ride with the others beside it, the ranking for who is out, and the winners at the end. */
@Composable
internal fun RodeoLiveScreen(
    state: RodeoLiveState,
    frame: () -> SchneaggRodeoFrame,
    people: () -> RodeoPeopleUi,
    serverNow: () -> Long,
    showKeyHints: Boolean,
    onAction: (RodeoLiveAction) -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val match = state.match
        val run = state.run
        val isRideShown = match != null && match.end == null && run != null && state.isRiding
        // The track needs the whole height of a phone held sideways, like in the solo game
        val isTitleHidden = isRideShown && isLowAndWide
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxSize()) {
            if (!isTitleHidden) LiveGameTitle(title = stringResource(Res.string.games_schneaggrodeo_title), onBackClick = onBackClick)
            when {
                match == null -> CenteredProgress()
                match.end != null -> RodeoEndView(state = state, end = match.end, onAction = onAction)
                run != null && state.isRiding -> Box(modifier = Modifier.weight(1f)) {
                    OwnRide(state, match, run, frame, people, serverNow, showKeyHints, isTitleHidden, onAction)
                    LiveRoundCountdown(startsAt = match.startsAt, serverNow = serverNow)
                }
                else -> Box(modifier = Modifier.weight(1f)) {
                    RodeoWatching(state = state, match = match, serverNow = serverNow)
                    LiveRoundCountdown(startsAt = match.startsAt, serverNow = serverNow)
                }
            }
        }
        if (isTitleHidden) BackButton(onBackClick = onBackClick, modifier = Modifier.align(Alignment.TopStart))
    }
}

@Composable
private fun OwnRide(
    state: RodeoLiveState,
    match: RodeoMatch,
    run: SchneaggRodeoState,
    frame: () -> SchneaggRodeoFrame,
    people: () -> RodeoPeopleUi,
    serverNow: () -> Long,
    showKeyHints: Boolean,
    isCompactLandscape: Boolean,
    onAction: (RodeoLiveAction) -> Unit,
) {
    RodeoPlayArea(
        state = run,
        frame = frame,
        people = people,
        showKeyHints = showKeyHints,
        isCompactLandscape = isCompactLandscape,
        onAction = { onAction(RodeoLiveAction.OnRide(it)) },
        topBarHeight = TOP_BAR_HEIGHT,
        bannerTopOnTrack = BANNER_TOP_ON_TRACK,
        topBar = { barModifier ->
            RodeoLiveTopBar(state = state, match = match, run = run, isWithoutTitle = isCompactLandscape, serverNow = serverNow, onAction = onAction, modifier = barModifier)
        },
        banners = {
            state.incoming?.let { IncomingRavensBanner(senderName = state.users[it.fromId]?.name.text()) }
            RidersOutOfSight(state = state)
        },
    )
}

/**
 * Snails and time in the first line, everybody and the own ravens in the second one. [isWithoutTitle]: who watches is told here instead of in the title bar.
 * Keywords: rodeo, top bar, snails, time, ranking, ravens, spectators
 */
@Composable
private fun RodeoLiveTopBar(
    state: RodeoLiveState,
    match: RodeoMatch,
    run: SchneaggRodeoState,
    isWithoutTitle: Boolean,
    serverNow: () -> Long,
    onAction: (RodeoLiveAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = modifier.fillMaxWidth()) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            RodeoCounters(run)
            LiveTimer(endsAt = match.endsAt, serverNow = serverNow, startsAt = match.startsAt, modifier = Modifier.weight(1f))
            if (isWithoutTitle) HudSpectatorCount()
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            RodeoRanking(state = state, match = match, onTargetClick = { onAction(RodeoLiveAction.OnSendRavensClick(it)) }, modifier = Modifier.weight(1f))
            if (match.isAttackOn) {
                SendRavensButton(charges = match.charges, isEnabled = state.canSendRavens, onClick = { onAction(RodeoLiveAction.OnSendRavensClick(null)) })
            }
        }
    }
}

@Composable
private fun RodeoEndView(state: RodeoLiveState, end: RodeoEnd, onAction: (RodeoLiveAction) -> Unit) {
    LiveMatchEnd(
        gameId = LiveGameId.SCHNEAGG_RODEO_LIVE,
        lines = end.standings.map { standing ->
            val user = state.users[standing.userId]
            LiveEndLine(
                place = standing.place,
                user = user,
                name = user?.name.text(),
                isOwn = standing.userId == state.ownUserId,
                score = pluralStringResource(Res.plurals.live_points, standing.score, standing.score),
                detail = stringResource(Res.string.live_rodeo_end_detail, formatGameTime(standing.seconds * 1000L), standing.sent),
            )
        },
        winnerNames = end.winnerIds.map { state.users[it]?.name.text() },
        isOwnWin = state.ownUserId in end.winnerIds,
        lobby = state.lobby,
        ownUserId = state.ownUserId,
        users = state.users,
        onPlayAgainClick = { onAction(RodeoLiveAction.OnPlayAgainClick) },
        onBackToLobbyClick = { onAction(RodeoLiveAction.OnBackToLobbyClick) },
    )
}

@Preview
@Composable
private fun RodeoLiveScreenPreview() = RodeoLivePreview(previewRodeoLiveState)

@Preview(widthDp = 880, heightDp = 400)
@Composable
private fun RodeoLiveScreenSidewaysPreview() = RodeoLivePreview(previewRodeoLiveState)

@Preview
@Composable
private fun RodeoLiveScreenOutPreview() = RodeoLivePreview(previewRodeoLiveState.copy(run = null))

@Preview
@Composable
private fun RodeoLiveScreenEndPreview() = RodeoLivePreview(previewRodeoLiveState.copy(match = previewRodeoLiveState.match?.copy(end = previewRodeoEnd)))

@Composable
private fun RodeoLivePreview(state: RodeoLiveState) {
    SchneaggchatTheme {
        RodeoLiveScreen(
            state = state,
            frame = { SchneaggRodeoFrame() },
            people = { RodeoPeopleUi() },
            serverNow = { 60_000L },
            showKeyHints = false,
            onAction = {},
            onBackClick = {},
        )
    }
}
