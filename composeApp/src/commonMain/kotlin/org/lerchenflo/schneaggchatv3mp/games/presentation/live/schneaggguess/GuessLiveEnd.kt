package org.lerchenflo.schneaggchatv3mp.games.presentation.live.schneaggguess

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.domain.live.GuessMatchEnd
import org.lerchenflo.schneaggchatv3mp.games.domain.live.GuessStanding
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveGameId
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LIVE_CONTENT_MAX_WIDTH
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveMatchEndButtons
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LivePlayerLine
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LivePodium
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LivePodiumPlace
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveWinnerTitle
import org.lerchenflo.schneaggchatv3mp.sharedUi.core.ConfettiBurst
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.currentAppLanguage
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.text
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.live_guess_counts

/** Who won, everyone's place, and the way back to the lobby for the next match. */
@Composable
internal fun GuessLiveEnd(state: GuessLiveState, onAction: (GuessLiveAction) -> Unit, modifier: Modifier = Modifier) {
    val match = state.match ?: return
    val end = match.end ?: return
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(modifier = Modifier.widthIn(max = LIVE_CONTENT_MAX_WIDTH).fillMaxSize()) {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.weight(1f),
            ) {
                item(key = "winner") { WinnerHeader(state = state, end = end) }
                items(match.standings, key = { it.userId }) { standing ->
                    StandingLine(state = state, standing = standing)
                }
            }
            state.lobby?.let { lobby ->
                LiveMatchEndButtons(
                    lobby = lobby,
                    ownUserId = state.ownUserId,
                    users = state.users,
                    onPlayAgainClick = { onAction(GuessLiveAction.OnPlayAgainClick) },
                    onBackToLobbyClick = { onAction(GuessLiveAction.OnBackToLobbyClick) },
                )
            }
        }
        if (state.ownUserId in end.winnerIds) ConfettiBurst(key = end)
    }
}

@Composable
private fun WinnerHeader(state: GuessLiveState, end: GuessMatchEnd) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
    ) {
        LivePodium(
            places = state.match?.standings.orEmpty().take(3).map {
                val user = state.users[it.userId]
                LivePodiumPlace(user = user, name = user?.name.text())
            },
            gameId = LiveGameId.SCHNEAGGGUESS_LIVE,
        )
        LiveWinnerTitle(winnerNames = end.winnerIds.map { state.users[it]?.name.text() }, isOwnWin = state.ownUserId in end.winnerIds)
        val region = state.region
        if (end.countsForHighscore && region != null) {
            Text(
                text = stringResource(Res.string.live_guess_counts, region.localizedName(currentAppLanguage())),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun StandingLine(state: GuessLiveState, standing: GuessStanding) {
    val user = state.users[standing.userId]
    LivePlayerLine(place = standing.place, user = user, name = user?.name.text(), isOwn = standing.userId == state.ownUserId) {
        Text(
            text = standing.score(),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Preview
@Composable
private fun GuessLiveEndPreview() {
    SchneaggchatTheme { GuessLiveEnd(state = previewGuessEndState(), onAction = {}) }
}
