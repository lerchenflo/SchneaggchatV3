package org.lerchenflo.schneaggchatv3mp.games.presentation.live.schneaggio

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoResult
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveGameId
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LIVE_CONTENT_MAX_WIDTH
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveEndLine
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveMatchEnd
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LivePlayerLine
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.rememberSecondsUntil
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.live_end_draw
import schneaggchatv3mp.composeapp.generated.resources.live_end_winner
import schneaggchatv3mp.composeapp.generated.resources.live_guess_waiting_next
import schneaggchatv3mp.composeapp.generated.resources.live_io_result_detail
import schneaggchatv3mp.composeapp.generated.resources.live_io_rounds_won
import schneaggchatv3mp.composeapp.generated.resources.live_round
import schneaggchatv3mp.composeapp.generated.resources.live_round_won
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_total_points

/** Who won, and what everyone reached. */
@Composable
internal fun IoLiveEnd(
    state: IoLiveState,
    names: Map<Int, String>,
    onAction: (IoLiveAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val result = state.result ?: return
    val winners = state.match?.round?.slots.orEmpty().filter { it.team == result.winnerTeam }
    LiveMatchEnd(
        gameId = LiveGameId.SCHNEAGG_IO,
        lines = result.players.sortedByDescending { it.points }.mapIndexed { index, player ->
            LiveEndLine(
                place = index + 1,
                user = player.userId?.let { state.users[it] },
                name = names[player.slot].orEmpty(),
                isOwn = player.slot == state.ownSlot?.slot,
                score = stringResource(Res.string.schneaggguess_total_points, player.points),
                detail = stringResource(Res.string.live_io_result_detail, player.landTiles, player.kills),
            )
        },
        winnerNames = winners.mapNotNull { names[it.slot] },
        isOwnWin = result.winnerTeam != null && result.winnerTeam == state.ownSlot?.team,
        lobby = state.lobby.takeIf { state.match?.end != null },
        ownUserId = state.ownUserId,
        users = state.users,
        onPlayAgainClick = { onAction(IoLiveAction.OnPlayAgainClick) },
        onBackToLobbyClick = { onAction(IoLiveAction.OnBackToLobbyClick) },
        modifier = modifier,
        note = roundsWonNote(state, result),
    )
}

/** Null when the match was only one round. */
@Composable
private fun roundsWonNote(state: IoLiveState, result: IoResult): String? {
    if (state.match?.round == null || state.match.round.roundsToWin == 1) return null
    val roundsWon = result.teams.find { it.team == result.winnerTeam }?.roundsWon ?: return null
    return pluralStringResource(Res.plurals.live_io_rounds_won, roundsWon, roundsWon)
}

/** Between two rounds: who won this one, and how many rounds everyone has won so far. */
@Composable
internal fun IoRoundBreak(
    state: IoLiveState,
    result: IoResult,
    names: Map<Int, String>,
    serverNow: () -> Long,
    modifier: Modifier = Modifier,
) {
    val roundsWon = result.teams.associate { it.team to it.roundsWon }
    val standings = state.standings.sortedByDescending { roundsWon[it.team] ?: 0 }
    val nextRoundIn by rememberSecondsUntil(result.nextAt ?: 0, serverNow)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
    ) {
        Text(
            text = stringResource(Res.string.live_round, state.match?.round?.round ?: 1),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = roundTitle(standings.find { it.team == result.winnerTeam }, names),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(bottom = 16.dp),
        )
        standings.forEachIndexed { index, standing ->
            LivePlayerLine(
                place = index + 1,
                user = standing.slots.first().userId?.let { state.users[it] },
                name = standing.slots.mapNotNull { names[it.slot] }.joinToString(),
                isOwn = standing.isOwn,
                detail = stringResource(Res.string.schneaggguess_total_points, standing.points),
                modifier = Modifier.widthIn(max = LIVE_CONTENT_MAX_WIDTH),
            ) {
                RoundsWon(won = roundsWon[standing.team] ?: 0, toWin = state.match?.round?.roundsToWin ?: 1)
            }
        }
        Text(
            text = stringResource(Res.string.live_guess_waiting_next, nextRoundIn),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(top = 16.dp),
        )
    }
}

/** [winner] null: a draw. */
@Composable
private fun roundTitle(winner: IoStanding?, names: Map<Int, String>): String = when {
    winner == null -> stringResource(Res.string.live_end_draw)
    winner.isOwn -> stringResource(Res.string.live_round_won)
    else -> stringResource(Res.string.live_end_winner, winner.slots.mapNotNull { names[it.slot] }.joinToString())
}

/** One dot for every round it takes to win the match. */
@Composable
private fun RoundsWon(won: Int, toWin: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(toWin) { index ->
            val color = if (index < won) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest
            Box(Modifier.size(18.dp).background(color, CircleShape))
        }
    }
}

@Preview
@Composable
private fun IoLiveEndPreview() {
    SchneaggchatTheme { IoLiveEnd(state = previewIoEndState(), names = previewIoNames, onAction = {}) }
}

@Preview
@Composable
private fun IoRoundBreakPreview() {
    val state = previewIoBreakState()
    val result = state.match?.roundResult ?: return
    SchneaggchatTheme { IoRoundBreak(state = state, result = result, names = previewIoNames, serverNow = { 0L }) }
}
