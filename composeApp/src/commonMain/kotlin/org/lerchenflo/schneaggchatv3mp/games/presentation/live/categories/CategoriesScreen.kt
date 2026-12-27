package org.lerchenflo.schneaggchatv3mp.games.presentation.live.categories

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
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
import org.lerchenflo.schneaggchatv3mp.games.domain.live.CategoriesEnd
import org.lerchenflo.schneaggchatv3mp.games.domain.live.CategoriesMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.CategoriesPhase
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveGameId
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.CenteredProgress
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LIVE_CONTENT_MAX_WIDTH
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveDoneBadge
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveEndLine
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveGameTitle
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveMatchEnd
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LivePlayerStrip
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveRoundCountdown
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveTimer
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveWatchingNote
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.rememberIsKeyboardLeavingNoRoom
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.text
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.live_categories_unique_words
import schneaggchatv3mp.composeapp.generated.resources.live_game_categories_title
import schneaggchatv3mp.composeapp.generated.resources.live_points
import schneaggchatv3mp.composeapp.generated.resources.live_who_done
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_round

/** [onBackClick] asks before it leaves a running match. */
@Composable
fun CategoriesRoot(onBackClick: () -> Unit, viewModel: CategoriesViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    CategoriesScreen(state = state, serverNow = viewModel::serverNow, onAction = viewModel::onAction, onBackClick = onBackClick)
}

/** First everybody chooses the categories, then each round: write, vote, look at the answers. */
@Composable
internal fun CategoriesScreen(
    state: CategoriesState,
    serverNow: () -> Long,
    onAction: (CategoriesAction) -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val match = state.match
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier.fillMaxSize()) {
        LiveGameTitle(title = categoriesTitle(match), onBackClick = onBackClick)
        when {
            match == null -> CenteredProgress()
            match.end != null && (match.reveal == null || state.hasReadAnswers) -> CategoriesEndView(state = state, end = match.end, onAction = onAction)
            match.phase == CategoriesPhase.REVEAL -> CategoriesAnswers(state = state, match = match, serverNow = serverNow, onAction = onAction)
            else -> Box {
                RunningPhase(state = state, match = match, serverNow = serverNow, onAction = onAction)
                if (match.phase == CategoriesPhase.WRITE) LiveRoundCountdown(startsAt = match.startsAt, serverNow = serverNow)
            }
        }
    }
}

@Composable
private fun categoriesTitle(match: CategoriesMatch?): String {
    val name = stringResource(Res.string.live_game_categories_title)
    if (match == null || match.end != null || match.phase == CategoriesPhase.PICK) return name
    return name + " · " + stringResource(Res.string.schneaggguess_round, match.round, match.rounds)
}

/** The time and who is ready stay in place while everything below scrolls. */
@Composable
private fun RunningPhase(state: CategoriesState, match: CategoriesMatch, serverNow: () -> Long, onAction: (CategoriesAction) -> Unit) {
    val isKeyboardLeavingNoRoom by rememberIsKeyboardLeavingNoRoom()
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.widthIn(max = LIVE_CONTENT_MAX_WIDTH).fillMaxSize().padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
    ) {
        if (!isKeyboardLeavingNoRoom) {
            LiveTimer(endsAt = match.endsAt, serverNow = serverNow, startsAt = match.startsAt, canWarn = state.isPlayer && !state.isDone)
            LivePlayerStrip(userIds = match.playerIds, users = state.users, isOut = { false }) { userId ->
                if (userId in match.doneUserIds) LiveDoneBadge(description = stringResource(Res.string.live_who_done))
            }
        }
        val fill = Modifier.weight(1f)
        when {
            match.phase == CategoriesPhase.PICK -> CategoryPicker(state = state, onAction = onAction, modifier = fill)
            match.phase == CategoriesPhase.VOTE -> WordVote(state = state, match = match, onAction = onAction, modifier = fill)
            state.isPlayer -> AnswerSheet(state = state, match = match, onAction = onAction, modifier = fill)
            else -> LiveWatchingNote()
        }
    }
}

@Composable
private fun CategoriesEndView(state: CategoriesState, end: CategoriesEnd, onAction: (CategoriesAction) -> Unit) {
    LiveMatchEnd(
        gameId = LiveGameId.CATEGORIES_LIVE,
        lines = end.standings.map { standing ->
            val user = state.users[standing.userId]
            LiveEndLine(
                place = standing.place,
                user = user,
                name = user?.name.text(),
                isOwn = standing.userId == state.ownUserId,
                score = pluralStringResource(Res.plurals.live_points, standing.points, standing.points),
                detail = pluralStringResource(Res.plurals.live_categories_unique_words, standing.uniqueWords, standing.uniqueWords),
            )
        },
        winnerNames = end.winnerIds.map { state.users[it]?.name.text() },
        isOwnWin = state.ownUserId in end.winnerIds,
        lobby = state.lobby,
        ownUserId = state.ownUserId,
        users = state.users,
        onPlayAgainClick = { onAction(CategoriesAction.OnPlayAgainClick) },
        onBackToLobbyClick = { onAction(CategoriesAction.OnBackToLobbyClick) },
    )
}

@Preview
@Composable
private fun CategoriesPickPreview() = CategoriesPreview(previewCategoriesState(CategoriesPhase.PICK))

@Preview
@Composable
private fun CategoriesWritePreview() = CategoriesPreview(previewCategoriesState(CategoriesPhase.WRITE))

@Preview
@Composable
private fun CategoriesVotePreview() = CategoriesPreview(previewCategoriesState(CategoriesPhase.VOTE))

@Preview
@Composable
private fun CategoriesRevealPreview() = CategoriesPreview(previewCategoriesState(CategoriesPhase.REVEAL))

@Composable
private fun CategoriesPreview(state: CategoriesState) {
    SchneaggchatTheme { CategoriesScreen(state = state, serverNow = { 1_000L }, onAction = {}, onBackClick = {}) }
}
