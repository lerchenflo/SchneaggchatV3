package org.lerchenflo.schneaggchatv3mp.games.presentation.live.chess

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import org.lerchenflo.schneaggchatv3mp.games.domain.live.ChessSeat
import org.lerchenflo.schneaggchatv3mp.games.domain.live.ChessTable
import org.lerchenflo.schneaggchatv3mp.games.presentation.formatGameTime
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveAvatar
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.rememberSecondsUntil
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.text
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.live_member_offline

private val AVATAR_SIZE = 36.dp
private val CAPTURED_SIZE = 18.dp

/** Neighbours overlap, so all 15 pieces of a side fit. */
private val CAPTURED_STEP = 11.dp
private const val LOW_CLOCK_SECONDS = 20

/** One player beside the board: name, won games, the captured pieces and the clock. */
@Composable
internal fun ChessPlayerRow(state: ChessLiveState, table: ChessTable, seat: ChessSeat, serverNow: () -> Long, modifier: Modifier = Modifier) {
    val isActive = table.currentSeat == seat.seat || table.roundOver?.winnerSeat == seat.seat
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = if (isActive) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
        ) {
            LiveAvatar(user = state.users[seat.userId], size = AVATAR_SIZE)
            Column(modifier = Modifier.weight(1f)) {
                val name = state.users[seat.userId]?.name.text()
                Text(
                    text = if (table.bestOf > 1) "$name · ${seat.wins}" else name,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (seat.goneSince != null) {
                    Text(text = stringResource(Res.string.live_member_offline), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                } else {
                    CapturedPieces(table = table, seat = seat)
                }
            }
            ChessClock(table = table, seat = seat, serverNow = serverNow)
        }
    }
}

/** What [seat] has taken from the other one, the strongest first. Keeps its height while there is nothing. */
@Composable
private fun CapturedPieces(table: ChessTable, seat: ChessSeat) {
    Row(horizontalArrangement = Arrangement.spacedBy(CAPTURED_STEP - CAPTURED_SIZE), modifier = Modifier.height(CAPTURED_SIZE)) {
        table.captured.filter { it.color != seat.color }.sortedBy { it.kind.ordinal }.forEach {
            ChessPieceImage(kind = it.kind, color = it.color, size = CAPTURED_SIZE)
        }
    }
}

/** Only runs for who has to move. */
@Composable
private fun ChessClock(table: ChessTable, seat: ChessSeat, serverNow: () -> Long) {
    val turnEndsAt = table.turnEndsAt.takeIf { table.currentSeat == seat.seat }
    val secondsLeft = if (turnEndsAt != null) {
        val seconds by rememberSecondsUntil(turnEndsAt, serverNow)
        seconds
    } else {
        ((seat.clockMillis + 999) / 1000).toInt()
    }
    Text(
        text = formatGameTime(secondsLeft * 1000L),
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        color = if (secondsLeft <= LOW_CLOCK_SECONDS) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
    )
}

@Preview
@Composable
private fun ChessPlayerRowPreview() {
    val state = previewChessState()
    SchneaggchatTheme { state.table?.let { ChessPlayerRow(state = state, table = it, seat = it.seats.first(), serverNow = { 0L }) } }
}
