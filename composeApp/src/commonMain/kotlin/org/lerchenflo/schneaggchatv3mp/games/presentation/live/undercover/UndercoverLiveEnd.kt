package org.lerchenflo.schneaggchatv3mp.games.presentation.live.undercover

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveGameId
import org.lerchenflo.schneaggchatv3mp.games.domain.live.UndercoverEnd
import org.lerchenflo.schneaggchatv3mp.games.domain.undercover.UndercoverWinner
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveEndLine
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveMatchEnd
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveWinningSide
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.text
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.live_undercover_guessed
import schneaggchatv3mp.composeapp.generated.resources.live_undercover_side_civilians
import schneaggchatv3mp.composeapp.generated.resources.live_undercover_side_undercovers
import schneaggchatv3mp.composeapp.generated.resources.live_undercover_words

/** Which side won, who was who, and both words. */
@Composable
internal fun UndercoverLiveEnd(
    state: UndercoverLiveState,
    end: UndercoverEnd,
    onAction: (UndercoverLiveAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    LiveMatchEnd(
        gameId = LiveGameId.UNDERCOVER_LIVE,
        lines = end.players.sortedBy { it.userId !in end.winnerIds }.map { player ->
            val user = state.users[player.userId]
            LiveEndLine(
                place = if (player.userId in end.winnerIds) 1 else 2,
                user = user,
                name = user?.name.text(),
                isOwn = player.userId == state.ownUserId,
                score = player.role?.let { stringResource(it.label) }.orEmpty(),
                detail = end.guesses.find { it.userId == player.userId }?.text?.let { stringResource(Res.string.live_undercover_guessed, it) },
            )
        },
        winnerNames = listOf(winnerName(state, end)),
        isOwnWin = state.ownUserId in end.winnerIds,
        lobby = state.lobby,
        ownUserId = state.ownUserId,
        users = state.users,
        onPlayAgainClick = { onAction(UndercoverLiveAction.OnPlayAgainClick) },
        onBackToLobbyClick = { onAction(UndercoverLiveAction.OnBackToLobbyClick) },
        modifier = modifier,
        note = stringResource(Res.string.live_undercover_words, end.civilianWord, end.undercoverWord),
        picture = { LiveWinningSide(gameId = LiveGameId.UNDERCOVER_LIVE, winners = end.winnerIds.map { state.users[it] }) },
    )
}

/** A right guess wins alone, else the whole side. */
@Composable
private fun winnerName(state: UndercoverLiveState, end: UndercoverEnd): String = when (end.winner) {
    UndercoverWinner.CIVILIANS -> stringResource(Res.string.live_undercover_side_civilians)
    UndercoverWinner.UNDERCOVERS -> stringResource(Res.string.live_undercover_side_undercovers)
    UndercoverWinner.MR_WHITE -> state.users[end.winnerIds.firstOrNull()]?.name.text()
}

@Preview
@Composable
private fun UndercoverLiveEndPreview() {
    SchneaggchatTheme { UndercoverLiveEnd(state = previewUndercoverState(), end = previewUndercoverEnd, onAction = {}) }
}
