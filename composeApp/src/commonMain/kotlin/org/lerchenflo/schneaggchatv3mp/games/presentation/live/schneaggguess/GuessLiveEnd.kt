package org.lerchenflo.schneaggchatv3mp.games.presentation.live.schneaggguess

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveGameId
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveEndLine
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveMatchEnd
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.currentAppLanguage
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.text
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.live_guess_counts

/** Everyone's place, and which ranking the match counts for. */
@Composable
internal fun GuessLiveEnd(state: GuessLiveState, onAction: (GuessLiveAction) -> Unit, modifier: Modifier = Modifier) {
    val match = state.match ?: return
    val end = match.end ?: return
    val region = state.region?.takeIf { end.countsForHighscore }
    LiveMatchEnd(
        gameId = LiveGameId.SCHNEAGGGUESS_LIVE,
        lines = match.standings.map { standing ->
            val user = state.users[standing.userId]
            LiveEndLine(
                place = standing.place,
                user = user,
                name = user?.name.text(),
                isOwn = standing.userId == state.ownUserId,
                score = standing.score(),
            )
        },
        winnerNames = end.winnerIds.map { state.users[it]?.name.text() },
        isOwnWin = state.ownUserId in end.winnerIds,
        lobby = state.lobby,
        ownUserId = state.ownUserId,
        users = state.users,
        onPlayAgainClick = { onAction(GuessLiveAction.OnPlayAgainClick) },
        onBackToLobbyClick = { onAction(GuessLiveAction.OnBackToLobbyClick) },
        modifier = modifier,
        note = region?.let { stringResource(Res.string.live_guess_counts, it.localizedName(currentAppLanguage())) },
    )
}

@Preview
@Composable
private fun GuessLiveEndPreview() {
    SchneaggchatTheme { GuessLiveEnd(state = previewGuessEndState(), onAction = {}) }
}
