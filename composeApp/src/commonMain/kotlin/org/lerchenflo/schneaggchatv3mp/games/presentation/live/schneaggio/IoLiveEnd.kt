package org.lerchenflo.schneaggchatv3mp.games.presentation.live.schneaggio

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveGameId
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LIVE_CONTENT_MAX_WIDTH
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveMatchEndButtons
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LivePlayerLine
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LivePodium
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LivePodiumPlace
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveWinnerTitle
import org.lerchenflo.schneaggchatv3mp.sharedUi.core.ConfettiBurst
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.live_io_result_detail
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_total_points

/** Who won, and what everyone reached; also between two rounds. */
@Composable
internal fun IoLiveEnd(
    state: IoLiveState,
    names: Map<Int, String>,
    onAction: (IoLiveAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val result = state.result ?: return
    val winners = state.match?.round?.slots.orEmpty().filter { it.team == result.winnerTeam }
    val ranking = result.players.sortedByDescending { it.points }
    val isOwnWin = result.winnerTeam != null && result.winnerTeam == state.ownSlot?.team
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(modifier = Modifier.widthIn(max = LIVE_CONTENT_MAX_WIDTH).fillMaxSize()) {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.weight(1f),
            ) {
                item(key = "podium") {
                    LivePodium(
                        places = ranking.take(3).map { LivePodiumPlace(user = state.users[it.userId], name = names[it.slot].orEmpty()) },
                        gameId = LiveGameId.SCHNEAGG_IO,
                    )
                }
                item(key = "winner") {
                    LiveWinnerTitle(
                        winnerNames = winners.mapNotNull { names[it.slot] },
                        isOwnWin = isOwnWin,
                        modifier = Modifier.padding(vertical = 16.dp),
                    )
                }
                itemsIndexed(ranking, key = { _, player -> player.slot }) { index, player ->
                    LivePlayerLine(
                        place = index + 1,
                        user = player.userId?.let { state.users[it] },
                        name = names[player.slot].orEmpty(),
                        isOwn = player.slot == state.ownSlot?.slot,
                        detail = stringResource(Res.string.live_io_result_detail, player.landTiles, player.kills),
                    ) {
                        Text(
                            text = stringResource(Res.string.schneaggguess_total_points, player.points),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
            if (state.match?.end != null) {
                state.lobby?.let { lobby ->
                    LiveMatchEndButtons(
                        lobby = lobby,
                        ownUserId = state.ownUserId,
                        users = state.users,
                        onPlayAgainClick = { onAction(IoLiveAction.OnPlayAgainClick) },
                        onBackToLobbyClick = { onAction(IoLiveAction.OnBackToLobbyClick) },
                    )
                }
            }
        }
        if (isOwnWin) ConfettiBurst(key = result)
    }
}

@Preview
@Composable
private fun IoLiveEndPreview() {
    SchneaggchatTheme { IoLiveEnd(state = previewIoEndState(), names = previewIoNames, onAction = {}) }
}
