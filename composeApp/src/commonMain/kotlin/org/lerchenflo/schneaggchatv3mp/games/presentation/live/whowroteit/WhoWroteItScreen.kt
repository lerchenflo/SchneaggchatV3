package org.lerchenflo.schneaggchatv3mp.games.presentation.live.whowroteit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveGameId
import org.lerchenflo.schneaggchatv3mp.games.domain.live.WhoEnd
import org.lerchenflo.schneaggchatv3mp.games.domain.live.WhoPhase
import org.lerchenflo.schneaggchatv3mp.games.domain.live.WhoWroteItMatch
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.CenteredProgress
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LIVE_CONTENT_MAX_WIDTH
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveDoneBadge
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveEndLine
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveMatchEnd
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LivePlayerStrip
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveRoundCountdown
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveTimer
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveWatchingNote
import org.lerchenflo.schneaggchatv3mp.sharedUi.core.ActivityTitle
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.text
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.live_game_who_title
import schneaggchatv3mp.composeapp.generated.resources.live_points
import schneaggchatv3mp.composeapp.generated.resources.live_who_done
import schneaggchatv3mp.composeapp.generated.resources.live_who_recognized
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_round

/** [onBackClick] asks before it leaves a running match. */
@Composable
fun WhoWroteItRoot(onBackClick: () -> Unit, viewModel: WhoWroteItViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    WhoWroteItScreen(state = state, serverNow = viewModel::serverNow, onAction = viewModel::onAction, onBackClick = onBackClick)
}

/** First everybody writes, then everybody guesses, then the solution. */
@Composable
internal fun WhoWroteItScreen(
    state: WhoWroteItState,
    serverNow: () -> Long,
    onAction: (WhoWroteItAction) -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val match = state.match
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier.fillMaxSize()) {
        ActivityTitle(title = whoTitle(match), onBackClick = onBackClick)
        when {
            match == null -> CenteredProgress()
            match.end != null && (match.reveal == null || state.hasReadSolution) -> WhoEndView(state = state, end = match.end, onAction = onAction)
            match.phase == WhoPhase.REVEAL -> WhoSolution(state = state, match = match, serverNow = serverNow, onAction = onAction)
            else -> Box {
                RunningPhase(state = state, match = match, serverNow = serverNow, onAction = onAction)
                if (match.phase == WhoPhase.WRITE) LiveRoundCountdown(startsAt = match.startsAt, serverNow = serverNow)
            }
        }
    }
}

@Composable
private fun whoTitle(match: WhoWroteItMatch?): String {
    val name = stringResource(Res.string.live_game_who_title)
    if (match == null || match.end != null || match.rounds <= 1) return name
    return name + " · " + stringResource(Res.string.schneaggguess_round, match.round, match.rounds)
}

/** The time and who is ready stay in place while the texts below scroll. */
@Composable
private fun RunningPhase(state: WhoWroteItState, match: WhoWroteItMatch, serverNow: () -> Long, onAction: (WhoWroteItAction) -> Unit) {
    val readyUserIds = if (match.phase == WhoPhase.WRITE) match.writtenUserIds else match.doneUserIds
    val isReady = state.ownUserId in readyUserIds
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.widthIn(max = LIVE_CONTENT_MAX_WIDTH).fillMaxSize().padding(start = 16.dp, end = 16.dp, bottom = 16.dp).imePadding(),
    ) {
        LiveTimer(endsAt = match.endsAt, serverNow = serverNow, startsAt = match.startsAt, canWarn = state.isPlayer && !isReady)
        LivePlayerStrip(userIds = match.playerIds, users = state.users, isOut = { false }) { userId ->
            if (userId in readyUserIds) LiveDoneBadge(description = stringResource(Res.string.live_who_done))
        }
        when {
            match.phase == WhoPhase.GUESS -> WhoGuessing(state = state, onAction = onAction, modifier = Modifier.weight(1f))
            state.isPlayer -> WhoWriting(state = state, onAction = onAction, modifier = Modifier.weight(1f))
            else -> LiveWatchingNote()
        }
    }
}

@Composable
private fun WhoEndView(state: WhoWroteItState, end: WhoEnd, onAction: (WhoWroteItAction) -> Unit) {
    LiveMatchEnd(
        gameId = LiveGameId.WHO_WROTE_IT_LIVE,
        lines = end.standings.map { standing ->
            val user = state.users[standing.userId]
            LiveEndLine(
                place = standing.place,
                user = user,
                name = user?.name.text(),
                isOwn = standing.userId == state.ownUserId,
                score = pluralStringResource(Res.plurals.live_points, standing.points, standing.points),
                detail = pluralStringResource(Res.plurals.live_who_recognized, standing.recognized, standing.recognized),
            )
        },
        winnerNames = end.winnerIds.map { state.users[it]?.name.text() },
        isOwnWin = state.ownUserId in end.winnerIds,
        lobby = state.lobby,
        ownUserId = state.ownUserId,
        users = state.users,
        onPlayAgainClick = { onAction(WhoWroteItAction.OnPlayAgainClick) },
        onBackToLobbyClick = { onAction(WhoWroteItAction.OnBackToLobbyClick) },
    )
}

@Preview
@Composable
private fun WhoWroteItWritePreview() = WhoPreview(previewWhoState())

@Preview
@Composable
private fun WhoWroteItGuessPreview() = WhoPreview(previewWhoState(WhoPhase.GUESS))

@Preview
@Composable
private fun WhoWroteItRevealPreview() = WhoPreview(previewWhoState(WhoPhase.REVEAL))

@Preview
@Composable
private fun WhoWroteItEndPreview() {
    val state = previewWhoState()
    WhoPreview(state.copy(match = state.match?.copy(end = previewWhoEnd)))
}

@Composable
private fun WhoPreview(state: WhoWroteItState) {
    SchneaggchatTheme { WhoWroteItScreen(state = state, serverNow = { 1_000L }, onAction = {}, onBackClick = {}) }
}
