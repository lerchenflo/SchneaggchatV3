package org.lerchenflo.schneaggchatv3mp.games.presentation.live.jass

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.pluralStringResource
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.domain.live.JassEnd
import org.lerchenflo.schneaggchatv3mp.games.domain.live.JassSeat
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveGameId
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveEndLine
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveMatchEnd
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveScenery
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveSnail
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.SCENERY_SHAPE
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.live_jass_rounds_played

private val WINNERS_HEIGHT = 200.dp

/** The winning partners side by side, everyone with the points of their team. */
@Composable
internal fun JassLiveEnd(state: JassLiveState, end: JassEnd, onAction: (JassLiveAction) -> Unit, modifier: Modifier = Modifier) {
    val winners = end.seats.filter { it.team == end.winnerTeam }
    LiveMatchEnd(
        gameId = LiveGameId.JASS_LIVE,
        lines = end.seats.sortedBy { it.team != end.winnerTeam }.map { seat ->
            LiveEndLine(
                place = if (seat.team == end.winnerTeam) 1 else 2,
                user = state.users[seat.userId],
                name = seat.name(state),
                isOwn = seat.userId == state.ownUserId,
                score = end.totals.getOrElse(seat.team) { 0 }.toString(),
            )
        },
        winnerNames = winners.map { it.name(state) },
        isOwnWin = winners.any { it.userId == state.ownUserId },
        lobby = state.lobby,
        ownUserId = state.ownUserId,
        users = state.users,
        onPlayAgainClick = { onAction(JassLiveAction.OnPlayAgainClick) },
        onBackToLobbyClick = { onAction(JassLiveAction.OnBackToLobbyClick) },
        modifier = modifier,
        note = pluralStringResource(Res.plurals.live_jass_rounds_played, end.rounds, end.rounds),
        picture = { Winners(state = state, winners = winners) },
    )
}

@Composable
private fun Winners(state: JassLiveState, winners: List<JassSeat>) {
    LiveScenery(gameId = LiveGameId.JASS_LIVE, modifier = Modifier.fillMaxWidth().height(WINNERS_HEIGHT).clip(SCENERY_SHAPE)) {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp)) {
            winners.forEach { LiveSnail(user = state.users[it.userId], isOut = true, height = 80.dp) }
        }
    }
}

@Preview
@Composable
private fun JassLiveEndPreview() {
    SchneaggchatTheme { JassLiveEnd(state = previewJassState(), end = previewJassEnd(), onAction = {}) }
}
