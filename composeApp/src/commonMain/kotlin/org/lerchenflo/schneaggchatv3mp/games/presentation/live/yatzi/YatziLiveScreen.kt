package org.lerchenflo.schneaggchatv3mp.games.presentation.live.yatzi

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentity
import org.lerchenflo.schneaggchatv3mp.games.domain.GamePlayer
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveGameId
import org.lerchenflo.schneaggchatv3mp.games.domain.live.YatziEnd
import org.lerchenflo.schneaggchatv3mp.games.domain.live.YatziLastTurn
import org.lerchenflo.schneaggchatv3mp.games.domain.live.YatziTable
import org.lerchenflo.schneaggchatv3mp.games.domain.yatzi.YATZI_ROLLS_PER_TURN
import org.lerchenflo.schneaggchatv3mp.games.domain.yatzi.YatziGame
import org.lerchenflo.schneaggchatv3mp.games.domain.yatzi.YatziPlayer
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LIVE_CONTENT_MAX_WIDTH
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveAvatar
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveEndLine
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveMatchEnd
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveWatchingNote
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.moveMillis
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.rememberShareOfTimeLeft
import org.lerchenflo.schneaggchatv3mp.games.presentation.yatzi.DiceArea
import org.lerchenflo.schneaggchatv3mp.games.presentation.yatzi.Scorecard
import org.lerchenflo.schneaggchatv3mp.games.presentation.yatzi.title
import org.lerchenflo.schneaggchatv3mp.sharedUi.core.ActivityTitle
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.text
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.games_yahtzee_title
import schneaggchatv3mp.composeapp.generated.resources.live_end_last_player
import schneaggchatv3mp.composeapp.generated.resources.live_member_offline
import schneaggchatv3mp.composeapp.generated.resources.live_yatzi_last_turn
import schneaggchatv3mp.composeapp.generated.resources.live_yatzi_skipped
import schneaggchatv3mp.composeapp.generated.resources.live_yatzi_time_up
import schneaggchatv3mp.composeapp.generated.resources.live_your_turn
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_total_points
import schneaggchatv3mp.composeapp.generated.resources.tictactoe_turn

/** [onBackClick] asks before it leaves a running match. */
@Composable
fun YatziLiveRoot(onBackClick: () -> Unit, viewModel: YatziLiveViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    YatziLiveScreen(state = state, serverNow = viewModel::serverNow, onAction = viewModel::onAction, onBackClick = onBackClick)
}

/** Whose turn it is, everyone's scorecard, the dice, and the winners at the end. */
@Composable
internal fun YatziLiveScreen(
    state: YatziLiveState,
    serverNow: () -> Long,
    onAction: (YatziLiveAction) -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val table = state.table
    val end = state.match?.end
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier.fillMaxSize()) {
        ActivityTitle(title = stringResource(Res.string.games_yahtzee_title), onBackClick = onBackClick)
        when {
            end != null -> YatziLiveEnd(state = state, end = end, onAction = onAction)
            table != null -> PlayingContent(state = state, table = table, serverNow = serverNow, onAction = onAction)
            else -> Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) { CircularProgressIndicator() }
        }
    }
}

@Composable
private fun PlayingContent(state: YatziLiveState, table: YatziTable, serverNow: () -> Long, onAction: (YatziLiveAction) -> Unit) {
    val game = yatziGame(state, table)
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxSize()) {
        TurnHeader(state = state, table = table, serverNow = serverNow)
        Scorecard(
            modifier = Modifier.weight(1f).padding(top = 8.dp),
            game = game,
            onCategorySelect = { onAction(YatziLiveAction.OnCategoryClick(it)) },
            isEnabled = state.isOwnTurn,
        )
        Box(modifier = Modifier.widthIn(max = LIVE_CONTENT_MAX_WIDTH)) {
            DiceArea(
                game = game,
                onToggleDie = { onAction(YatziLiveAction.OnDieClick(it)) },
                onRoll = { onAction(YatziLiveAction.OnRollClick) },
                isEnabled = state.isOwnTurn,
            )
        }
        if (!state.isPlayer) LiveWatchingNote()
    }
}

/** The table the way the offline game draws it, with the dice the user keeps right now. */
@Composable
private fun yatziGame(state: YatziLiveState, table: YatziTable): YatziGame {
    val isOwn = table.currentPlayerId == state.ownUserId
    val dice = table.dice.mapIndexed { index, die -> if (isOwn) die.copy(isKept = index in state.keptDice) else die }
    return YatziGame(
        players = table.seats.map { seat -> YatziPlayer(GamePlayer(state.users[seat.userId]?.name.text(), seat.userId), seat.scores) },
        currentPlayerIndex = table.seats.indexOfFirst { it.userId == table.currentPlayerId }.coerceAtLeast(0),
        currentRollCount = YATZI_ROLLS_PER_TURN - table.rollsLeft,
    ).let { game -> if (dice.isEmpty()) game else game.copy(dice = dice) }
}

/** Whose turn it is with the time that is left, and what happened before. */
@Composable
private fun TurnHeader(state: YatziLiveState, table: YatziTable, serverNow: () -> Long) {
    val isOwn = table.currentPlayerId == state.ownUserId
    val user = state.users[table.currentPlayerId]
    val timeLeft = rememberShareOfTimeLeft(table.turnEndsAt, state.lobby.moveMillis, serverNow)
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.widthIn(max = LIVE_CONTENT_MAX_WIDTH).padding(horizontal = 16.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            LiveAvatar(user = user, size = 40.dp)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isOwn) stringResource(Res.string.live_your_turn) else stringResource(Res.string.tictactoe_turn, user?.name.text()),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (isOwn) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    // Always one line, so the scorecard stays where it is
                    text = table.lastTurn?.let { lastTurnText(it, state.users) }.orEmpty(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        LinearProgressIndicator(progress = { timeLeft.value }, modifier = Modifier.fillMaxWidth())
        MissingPlayers(table = table, users = state.users)
    }
}

@Composable
private fun lastTurnText(lastTurn: YatziLastTurn, users: Map<String, UserIdentity>): String = stringResource(
    if (lastTurn.isByTimer) Res.string.live_yatzi_time_up else Res.string.live_yatzi_last_turn,
    users[lastTurn.userId]?.name.text(),
    stringResource(lastTurn.category.title),
    lastTurn.points,
)

/** Who lost the connection, and who gets no more turns. */
@Composable
private fun MissingPlayers(table: YatziTable, users: Map<String, UserIdentity>) {
    val skipped = table.seats.filter { it.isSkipped }.map { users[it.userId]?.name.text() }
    val gone = table.seats.filter { it.isGone && !it.isSkipped }.map { users[it.userId]?.name.text() }
    val notes = listOfNotNull(
        if (gone.isEmpty()) null else stringResource(Res.string.live_member_offline) + ": " + gone.joinToString(),
        if (skipped.isEmpty()) null else stringResource(Res.string.live_yatzi_skipped, skipped.joinToString()),
    )
    notes.forEach { Text(text = it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) }
}

@Composable
private fun YatziLiveEnd(state: YatziLiveState, end: YatziEnd, onAction: (YatziLiveAction) -> Unit) {
    LiveMatchEnd(
        gameId = LiveGameId.YATZI_LIVE,
        lines = end.standings.map { standing ->
            val user = state.users[standing.userId]
            LiveEndLine(
                place = standing.place,
                user = user,
                name = user?.name.text(),
                isOwn = standing.userId == state.ownUserId,
                score = stringResource(Res.string.schneaggguess_total_points, standing.totalScore),
            )
        },
        winnerNames = end.winnerIds.map { state.users[it]?.name.text() },
        isOwnWin = state.ownUserId in end.winnerIds,
        lobby = state.lobby,
        ownUserId = state.ownUserId,
        users = state.users,
        onPlayAgainClick = { onAction(YatziLiveAction.OnPlayAgainClick) },
        onBackToLobbyClick = { onAction(YatziLiveAction.OnBackToLobbyClick) },
        note = if (end.isByLastPlayer) stringResource(Res.string.live_end_last_player) else null,
    )
}

@Preview
@Composable
private fun YatziLiveScreenPreview() {
    SchneaggchatTheme { YatziLiveScreen(state = previewYatziState(), serverNow = { 0L }, onAction = {}, onBackClick = {}) }
}
