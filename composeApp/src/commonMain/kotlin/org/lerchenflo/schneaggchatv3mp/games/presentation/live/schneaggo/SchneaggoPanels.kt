package org.lerchenflo.schneaggchatv3mp.games.presentation.live.schneaggo

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SchneaggoColor
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SchneaggoTable
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.cards.CardPanel
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.cards.CardResultLine
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveAvatar
import org.lerchenflo.schneaggchatv3mp.sharedUi.buttons.NormalButton
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.text
import schneaggchatv3mp.composeapp.generated.resources.cancel
import schneaggchatv3mp.composeapp.generated.resources.live_points
import schneaggchatv3mp.composeapp.generated.resources.live_schneaggo_call
import schneaggchatv3mp.composeapp.generated.resources.live_schneaggo_catch
import schneaggchatv3mp.composeapp.generated.resources.live_schneaggo_keep
import schneaggchatv3mp.composeapp.generated.resources.live_schneaggo_pick_color
import schneaggchatv3mp.composeapp.generated.resources.live_schneaggo_pick_player
import schneaggchatv3mp.composeapp.generated.resources.live_schneaggo_round_won
import schneaggchatv3mp.composeapp.generated.resources.Res

/** Catching is a race, more buttons than this would only cover the table. */
private const val MAX_CATCH_BUTTONS = 3

/** What a black card still needs: its color, and a jump then who is next. */
@Composable
internal fun SchneaggoPickPanel(state: SchneaggoState, table: SchneaggoTable, pick: SchneaggoPick, onAction: (SchneaggoAction) -> Unit) {
    CardPanel(buttons = { NormalButton(text = stringResource(Res.string.cancel), primary = false, onClick = { onAction(SchneaggoAction.OnCancelPickClick) }) }) {
        if (pick.color == null) {
            PanelTitle(stringResource(Res.string.live_schneaggo_pick_color))
            ColorButtons(onColorClick = { onAction(SchneaggoAction.OnColorClick(it)) })
        } else {
            PanelTitle(stringResource(Res.string.live_schneaggo_pick_player))
            TargetButtons(state = state, table = table, onTargetClick = { onAction(SchneaggoAction.OnTargetClick(it)) })
        }
    }
}

@Composable
private fun PanelTitle(text: String) {
    Text(text = text, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface, textAlign = TextAlign.Center)
}

@Composable
private fun ColorButtons(onColorClick: (SchneaggoColor) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SchneaggoColor.entries.chunked(2).forEach { colors ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                colors.forEach { color -> ColorButton(color = color, onClick = { onColorClick(color) }) }
            }
        }
    }
}

@Composable
private fun ColorButton(color: SchneaggoColor, onClick: () -> Unit) {
    Surface(onClick = onClick, color = color.cardColor, contentColor = color.onCardColor, shape = MaterialTheme.shapes.medium) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.width(120.dp).heightIn(min = 48.dp).padding(horizontal = 8.dp),
        ) {
            Icon(imageVector = color.sign, contentDescription = null)
            Text(text = stringResource(color.title), style = MaterialTheme.typography.titleMedium)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TargetButtons(state: SchneaggoState, table: SchneaggoTable, onTargetClick: (Int) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.Center, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        table.seats.filter { it.userId != state.ownUserId }.forEach { seat ->
            val user = state.users[seat.userId]
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.clip(MaterialTheme.shapes.medium).clickable { onTargetClick(seat.seat) }.width(72.dp).padding(4.dp),
            ) {
                LiveAvatar(user = user)
                Text(
                    text = user?.name.text(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** Everything that has to be quick, on the lower edge of the table so nothing moves when it comes and goes. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SchneaggoQuickButtons(state: SchneaggoState, table: SchneaggoTable, onAction: (SchneaggoAction) -> Unit, modifier: Modifier = Modifier) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), modifier = modifier) {
        if (state.options?.canCall == true) NormalButton(text = stringResource(Res.string.live_schneaggo_call), onClick = { onAction(SchneaggoAction.OnCallClick) })
        if (state.hasToDraw) NormalButton(text = drawText(table), onClick = { onAction(SchneaggoAction.OnDrawClick) })
        if (state.options?.canPass == true) NormalButton(text = stringResource(Res.string.live_schneaggo_keep), primary = false, onClick = { onAction(SchneaggoAction.OnPassClick) })
        state.catchableSeats.take(MAX_CATCH_BUTTONS).forEach { seat ->
            NormalButton(
                text = stringResource(Res.string.live_schneaggo_catch, state.nameOf(table, seat.seat)),
                destructive = true,
                onClick = { onAction(SchneaggoAction.OnCatchClick(seat.seat)) },
            )
        }
    }
}

/** Between two rounds: who won it and how everybody stands. */
@Composable
internal fun SchneaggoRoundResult(state: SchneaggoState, table: SchneaggoTable) {
    val winnerSeat = table.roundWinnerSeat ?: return
    CardPanel {
        PanelTitle(stringResource(Res.string.live_schneaggo_round_won, state.nameOf(table, winnerSeat), pluralStringResource(Res.plurals.live_points, table.roundPoints, table.roundPoints)))
        table.seats.sortedByDescending { it.points }.forEach { seat ->
            CardResultLine(title = state.nameOf(table, seat.seat), values = listOf(seat.points.toString()), isStrong = seat.userId == state.ownUserId)
        }
    }
}
