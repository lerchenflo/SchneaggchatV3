package org.lerchenflo.schneaggchatv3mp.games.presentation.live.board

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BoardSeat
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BoardTable
import org.lerchenflo.schneaggchatv3mp.games.presentation.PlayerSymbol
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveAvatar
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.moveMillis
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.rememberSecondsUntil
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.rememberShareOfTimeLeft
import org.lerchenflo.schneaggchatv3mp.games.presentation.playerColor
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.text
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.live_member_offline
import schneaggchatv3mp.composeapp.generated.resources.live_seconds

private val AVATAR_SIZE = 40.dp
private val RING_SIZE = 50.dp

/** Both players side by side with the rounds they won; around whose turn it is the time runs down. */
@Composable
internal fun BoardPlayers(state: BoardLiveState, table: BoardTable, serverNow: () -> Long, modifier: Modifier = Modifier) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = modifier.fillMaxWidth()) {
        state.seatsInOrder.forEach { seat ->
            BoardPlayerCard(state = state, table = table, seat = seat, serverNow = serverNow, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun BoardPlayerCard(state: BoardLiveState, table: BoardTable, seat: BoardSeat, serverNow: () -> Long, modifier: Modifier = Modifier) {
    val isActive = table.currentSeat == seat.seat || table.roundOver?.winnerSeat == seat.seat
    val borderColor by animateColorAsState(
        targetValue = if (isActive) playerColor(seat.seat) else MaterialTheme.colorScheme.outlineVariant,
        label = "playerBorder",
    )
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(if (isActive) 2.dp else 1.dp, borderColor),
        modifier = modifier,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(8.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                val turnEndsAt = table.turnEndsAt.takeIf { table.currentSeat == seat.seat }
                if (turnEndsAt != null) {
                    val timeLeft = rememberShareOfTimeLeft(turnEndsAt, state.lobby.moveMillis, serverNow)
                    CircularProgressIndicator(progress = { timeLeft.value }, color = playerColor(seat.seat), modifier = Modifier.size(RING_SIZE))
                }
                LiveAvatar(user = state.users[seat.userId], size = AVATAR_SIZE, modifier = Modifier.padding((RING_SIZE - AVATAR_SIZE) / 2))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = state.users[seat.userId]?.name.text(),
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                PlayerSymbol(player = seat.seat, modifier = Modifier.padding(top = 4.dp).size(18.dp))
                if (seat.goneUntil != null) GoneNote(goneUntil = seat.goneUntil, serverNow = serverNow)
            }
            Text(text = seat.wins.toString(), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        }
    }
}

/** How long the match waits for a player whose connection is lost. */
@Composable
private fun GoneNote(goneUntil: Long, serverNow: () -> Long) {
    val seconds by rememberSecondsUntil(goneUntil, serverNow)
    Text(
        text = stringResource(Res.string.live_member_offline) + " · " + stringResource(Res.string.live_seconds, seconds.toString()),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.error,
    )
}

@Preview
@Composable
private fun BoardPlayersPreview() {
    val state = previewTicTacToeState()
    SchneaggchatTheme { state.table?.let { BoardPlayers(state = state, table = it, serverNow = { 0L }) } }
}
