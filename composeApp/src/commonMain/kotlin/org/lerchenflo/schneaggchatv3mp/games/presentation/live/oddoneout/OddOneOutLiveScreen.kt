package org.lerchenflo.schneaggchatv3mp.games.presentation.live.oddoneout

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentity
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveGameId
import org.lerchenflo.schneaggchatv3mp.games.domain.live.OddOneOutRace
import org.lerchenflo.schneaggchatv3mp.games.domain.live.OddRound
import org.lerchenflo.schneaggchatv3mp.games.domain.live.OddRoundResult
import org.lerchenflo.schneaggchatv3mp.games.domain.live.OddStanding
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LIVE_CONTENT_MAX_WIDTH
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveAvatar
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveEndLine
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveMatchEnd
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveRoundCountdown
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveWatchingNote
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.rememberShareOfTimeLeft
import org.lerchenflo.schneaggchatv3mp.games.presentation.oddoneout.OddOneOutBoard
import org.lerchenflo.schneaggchatv3mp.sharedUi.core.ActivityTitle
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.text
import org.lerchenflo.schneaggchatv3mp.utilities.format.toFixed
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.games_oddoneout_title
import schneaggchatv3mp.composeapp.generated.resources.live_guess_waiting
import schneaggchatv3mp.composeapp.generated.resources.live_odd_go
import schneaggchatv3mp.composeapp.generated.resources.live_odd_out
import schneaggchatv3mp.composeapp.generated.resources.live_odd_round_nobody
import schneaggchatv3mp.composeapp.generated.resources.live_odd_round_winner
import schneaggchatv3mp.composeapp.generated.resources.live_odd_round_won
import schneaggchatv3mp.composeapp.generated.resources.live_odd_too_slow
import schneaggchatv3mp.composeapp.generated.resources.live_odd_waiting
import schneaggchatv3mp.composeapp.generated.resources.live_round
import schneaggchatv3mp.composeapp.generated.resources.live_seconds
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_round

/** Room for two lines, so the tiles stay where they are between two rounds. */
private val STATUS_MIN_HEIGHT = 64.dp
private const val OUT_ALPHA = 0.35f

/** [onBackClick] asks before it leaves a running match. */
@Composable
fun OddOneOutLiveRoot(onBackClick: () -> Unit, viewModel: OddOneOutLiveViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    OddOneOutLiveScreen(state = state, serverNow = viewModel::serverNow, onAction = viewModel::onAction, onBackClick = onBackClick)
}

/** The tiles with everyone's points above them, and the winners at the end. */
@Composable
internal fun OddOneOutLiveScreen(
    state: OddOneOutLiveState,
    serverNow: () -> Long,
    onAction: (OddOneOutLiveAction) -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val match = state.match
    val round = match?.round
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier.fillMaxSize()) {
        ActivityTitle(title = raceTitle(match), onBackClick = onBackClick)
        when {
            match?.winnerIds != null -> RaceEnd(state, match, match.winnerIds, onAction)
            match != null && round != null -> RunningRound(state, match, round, serverNow, onAction)
            else -> Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) { CircularProgressIndicator() }
        }
    }
}

@Composable
private fun raceTitle(match: OddOneOutRace?): String {
    val round = match?.round?.takeIf { match.winnerIds == null }
    val roundText = round?.let { stringResource(Res.string.schneaggguess_round, it.number, it.count) }
    return listOfNotNull(stringResource(Res.string.games_oddoneout_title), roundText).joinToString(" · ")
}

@Composable
private fun RunningRound(
    state: OddOneOutLiveState,
    match: OddOneOutRace,
    round: OddRound,
    serverNow: () -> Long,
    onAction: (OddOneOutLiveAction) -> Unit,
) {
    val hasStarted by produceState(initialValue = serverNow() >= round.startsAt, round.number, round.startsAt) {
        value = serverNow() >= round.startsAt
        while (!value) withFrameMillis { value = serverNow() >= round.startsAt }
    }
    Box(modifier = Modifier.fillMaxSize()) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxSize()) {
            StandingsStrip(standings = match.standings, outUserIds = match.outUserIds, users = state.users, ownUserId = state.ownUserId)
            TimeBar(round = round, isRunning = hasStarted && match.result == null, serverNow = serverNow)
            RoundStatus(state = state, result = match.result)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.widthIn(max = LIVE_CONTENT_MAX_WIDTH).weight(1f).padding(8.dp),
            ) {
                if (hasStarted) {
                    LaunchedEffect(round.number) { withFrameMillis { onAction(OddOneOutLiveAction.OnGridShown(round.number)) } }
                    OddOneOutBoard(
                        grid = round.grid,
                        wrongIndex = state.wrongTapIndex,
                        // The own right tap at once, everyone else sees the tile when the round is over
                        rightIndex = round.grid.oddIndex.takeIf { match.result != null || state.ownTapIndex == it },
                        onTileClick = { onAction(OddOneOutLiveAction.OnTileClick(it)) },
                    )
                } else {
                    NextRoundPlaceholder(number = round.number)
                }
            }
            if (state.ownStanding == null) LiveWatchingNote()
        }
        // Later rounds follow within a second
        if (round.number == 1) LiveRoundCountdown(startsAt = round.startsAt, serverNow = serverNow)
    }
}

/** Everyone's points, the best first; who tapped a wrong tile fades out until the next round. */
@Composable
private fun StandingsStrip(standings: List<OddStanding>, outUserIds: Set<String>, users: Map<String, UserIdentity>, ownUserId: String) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(16.dp), contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)) {
        items(standings, key = { it.userId }) { standing ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.animateItem().alpha(if (standing.userId in outUserIds) OUT_ALPHA else 1f),
            ) {
                LiveAvatar(user = users[standing.userId], size = 36.dp)
                Text(
                    text = standing.points.toString(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (standing.userId == ownUserId) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

@Composable
private fun TimeBar(round: OddRound, isRunning: Boolean, serverNow: () -> Long) {
    val timeLeft = rememberShareOfTimeLeft(round.endsAt, round.endsAt - round.startsAt, serverNow)
    LinearProgressIndicator(
        progress = { if (isRunning) timeLeft.value else 1f },
        modifier = Modifier.widthIn(max = LIVE_CONTENT_MAX_WIDTH).fillMaxWidth().padding(horizontal = 16.dp).alpha(if (isRunning) 1f else 0f),
    )
}

@Composable
private fun RoundStatus(state: OddOneOutLiveState, result: OddRoundResult?) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.heightIn(min = STATUS_MIN_HEIGHT).padding(horizontal = 16.dp),
    ) {
        Text(
            text = if (result != null) resultText(state, result) else runningText(state),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = if (result == null && state.wrongTapIndex != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        val ownTap = result?.taps?.find { it.userId == state.ownUserId && it.isRight }?.takeIf { it.userId != result.winnerId }
        if (ownTap != null) {
            Text(
                text = stringResource(Res.string.live_odd_too_slow, reactionText(ownTap.reactionMillis)),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun runningText(state: OddOneOutLiveState): String = when {
    state.ownStanding == null -> stringResource(Res.string.live_guess_waiting)
    state.wrongTapIndex != null -> stringResource(Res.string.live_odd_out)
    state.ownTapIndex != null -> stringResource(Res.string.live_odd_waiting)
    else -> stringResource(Res.string.live_odd_go)
}

@Composable
private fun resultText(state: OddOneOutLiveState, result: OddRoundResult): String {
    val winnerId = result.winnerId ?: return stringResource(Res.string.live_odd_round_nobody)
    val reaction = reactionText(result.taps.find { it.userId == winnerId }?.reactionMillis ?: 0)
    return if (winnerId == state.ownUserId) {
        stringResource(Res.string.live_odd_round_won, reaction)
    } else {
        stringResource(Res.string.live_odd_round_winner, state.users[winnerId]?.name.text(), reaction)
    }
}

@Composable
private fun reactionText(millis: Long): String = stringResource(Res.string.live_seconds, (millis / 1000.0).toFixed(2))

/** Where the tiles appear in a moment. */
@Composable
private fun NextRoundPlaceholder(number: Int) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.aspectRatio(1f).fillMaxSize().background(MaterialTheme.colorScheme.surfaceContainer, MaterialTheme.shapes.large),
    ) {
        Text(
            text = stringResource(Res.string.live_round, number),
            style = MaterialTheme.typography.displaySmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun RaceEnd(state: OddOneOutLiveState, match: OddOneOutRace, winnerIds: Set<String>, onAction: (OddOneOutLiveAction) -> Unit) {
    LiveMatchEnd(
        gameId = LiveGameId.ODD_ONE_OUT_LIVE,
        lines = match.standings.map { standing ->
            val user = state.users[standing.userId]
            LiveEndLine(
                place = standing.place,
                user = user,
                name = user?.name.text(),
                isOwn = standing.userId == state.ownUserId,
                score = standing.points.toString(),
                detail = standing.bestReactionMillis?.let { reactionText(it) },
            )
        },
        winnerNames = winnerIds.map { state.users[it]?.name.text() },
        isOwnWin = state.ownUserId in winnerIds,
        lobby = state.lobby,
        ownUserId = state.ownUserId,
        users = state.users,
        onPlayAgainClick = { onAction(OddOneOutLiveAction.OnPlayAgainClick) },
        onBackToLobbyClick = { onAction(OddOneOutLiveAction.OnBackToLobbyClick) },
    )
}

@Preview
@Composable
private fun OddOneOutLiveScreenPreview() {
    SchneaggchatTheme { OddOneOutLiveScreen(state = previewOddOneOutState(), serverNow = { 1_000L }, onAction = {}, onBackClick = {}) }
}

@Preview
@Composable
private fun OddOneOutLiveEndPreview() {
    val state = previewOddOneOutState()
    SchneaggchatTheme {
        OddOneOutLiveScreen(state = state.copy(match = state.match?.copy(winnerIds = setOf("ben"))), serverNow = { 0L }, onAction = {}, onBackClick = {})
    }
}
