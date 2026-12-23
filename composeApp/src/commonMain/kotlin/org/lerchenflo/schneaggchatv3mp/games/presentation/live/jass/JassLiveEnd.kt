package org.lerchenflo.schneaggchatv3mp.games.presentation.live.jass

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.pluralStringResource
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.domain.live.JassEnd
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveGameId
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LIVE_CONTENT_MAX_WIDTH
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveMatchEndButtons
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LivePlayerLine
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveScenery
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveSnail
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveWinnerTitle
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.SCENERY_SHAPE
import org.lerchenflo.schneaggchatv3mp.sharedUi.core.ConfettiBurst
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.live_jass_rounds_played

private val WINNERS_HEIGHT = 200.dp

/** The winning partners side by side, everyone with the points of their team, and the way back to the lobby. */
@Composable
internal fun JassLiveEnd(state: JassLiveState, end: JassEnd, onAction: (JassLiveAction) -> Unit, modifier: Modifier = Modifier) {
    val winners = end.seats.filter { it.team == end.winnerTeam }
    val isOwnWin = winners.any { it.userId == state.ownUserId }
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(modifier = Modifier.widthIn(max = LIVE_CONTENT_MAX_WIDTH).fillMaxSize()) {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.weight(1f),
            ) {
                item(key = "winners") {
                    LiveScenery(gameId = LiveGameId.JASS_LIVE, modifier = Modifier.fillMaxWidth().height(WINNERS_HEIGHT).clip(SCENERY_SHAPE)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp)) {
                            winners.forEach { LiveSnail(user = state.users[it.userId], isOut = true, height = 80.dp) }
                        }
                    }
                }
                item(key = "title") {
                    LiveWinnerTitle(winnerNames = winners.map { it.name(state) }, isOwnWin = isOwnWin, modifier = Modifier.padding(top = 8.dp))
                }
                item(key = "rounds") {
                    Text(
                        text = pluralStringResource(Res.plurals.live_jass_rounds_played, end.rounds, end.rounds),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    )
                }
                items(end.seats.sortedBy { it.team != end.winnerTeam }, key = { it.seat }) { seat ->
                    LivePlayerLine(
                        place = if (seat.team == end.winnerTeam) 1 else 2,
                        user = state.users[seat.userId],
                        name = seat.name(state),
                        isOwn = seat.userId == state.ownUserId,
                    ) {
                        Text(
                            text = end.totals.getOrElse(seat.team) { 0 }.toString(),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
            state.lobby?.let { lobby ->
                LiveMatchEndButtons(
                    lobby = lobby,
                    ownUserId = state.ownUserId,
                    users = state.users,
                    onPlayAgainClick = { onAction(JassLiveAction.OnPlayAgainClick) },
                    onBackToLobbyClick = { onAction(JassLiveAction.OnBackToLobbyClick) },
                )
            }
        }
        if (isOwnWin) ConfettiBurst(key = end)
    }
}

@Preview
@Composable
private fun JassLiveEndPreview() {
    SchneaggchatTheme { JassLiveEnd(state = previewJassState(), end = previewJassEnd(), onAction = {}) }
}
