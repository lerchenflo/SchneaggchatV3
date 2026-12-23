package org.lerchenflo.schneaggchatv3mp.games.presentation.live.schneaggio

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveGameId
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveEndLine
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveMatchEnd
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
    )
}

@Preview
@Composable
private fun IoLiveEndPreview() {
    SchneaggchatTheme { IoLiveEnd(state = previewIoEndState(), names = previewIoNames, onAction = {}) }
}
