package org.lerchenflo.schneaggchatv3mp.games.presentation.live.jass

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.domain.live.JassEnd
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveGameId
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveEndLine
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveMatchEnd
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveWinningSide
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.live_jass_credits
import schneaggchatv3mp.composeapp.generated.resources.live_jass_rounds_played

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
                score = end.scoreOf(seat.team ?: 0),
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
        credits = stringResource(Res.string.live_jass_credits),
        picture = { LiveWinningSide(gameId = LiveGameId.JASS_LIVE, winners = winners.map { state.users[it.userId] }) },
    )
}

/** With the goal behind it when the teams had different ones: fewer points can win then. */
private fun JassEnd.scoreOf(team: Int): String = listOfNotNull(totals.getOrElse(team) { 0 }, goals.getOrNull(team)).joinToString(" / ")

@Preview
@Composable
private fun JassLiveEndPreview() {
    SchneaggchatTheme { JassLiveEnd(state = previewJassState(), end = previewJassEnd(), onAction = {}) }
}
