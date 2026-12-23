package org.lerchenflo.schneaggchatv3mp.games.presentation.live.board

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BoardEnd
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BoardEndReason
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveGameId
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveEndLine
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveMatchEnd
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.text
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.live_end_forfeit
import schneaggchatv3mp.composeapp.generated.resources.live_end_resigned
import schneaggchatv3mp.composeapp.generated.resources.live_end_time

/** Who won, how many rounds each, and why when it was not on the board. */
@Composable
internal fun BoardLiveEnd(state: BoardLiveState, end: BoardEnd, onAction: (BoardLiveAction) -> Unit, modifier: Modifier = Modifier) {
    val loserName = end.seats.find { it.userId != end.winnerId }?.let { state.users[it.userId] }?.name.text()
    LiveMatchEnd(
        gameId = state.lobby?.gameId ?: LiveGameId.TIC_TAC_TOE_LIVE,
        lines = end.seats.sortedByDescending { it.userId == end.winnerId }.map { seat ->
            val user = state.users[seat.userId]
            LiveEndLine(
                place = if (end.winnerId == null || seat.userId == end.winnerId) 1 else 2,
                user = user,
                name = user?.name.text(),
                isOwn = seat.userId == state.ownUserId,
                score = seat.wins.toString(),
            )
        },
        winnerNames = listOfNotNull(end.winnerId).map { state.users[it]?.name.text() },
        isOwnWin = end.winnerId == state.ownUserId,
        lobby = state.lobby,
        ownUserId = state.ownUserId,
        users = state.users,
        onPlayAgainClick = { onAction(BoardLiveAction.OnPlayAgainClick) },
        onBackToLobbyClick = { onAction(BoardLiveAction.OnBackToLobbyClick) },
        modifier = modifier,
        note = when (end.reason) {
            BoardEndReason.RESIGNED -> stringResource(Res.string.live_end_resigned, loserName)
            BoardEndReason.FORFEIT -> stringResource(Res.string.live_end_forfeit, loserName)
            BoardEndReason.TIME -> stringResource(Res.string.live_end_time, loserName)
            BoardEndReason.WINS, BoardEndReason.DRAW -> null
        },
    )
}

@Preview
@Composable
private fun BoardLiveEndPreview() {
    SchneaggchatTheme { BoardLiveEnd(state = previewTicTacToeState(), end = previewBoardEnd, onAction = {}) }
}
