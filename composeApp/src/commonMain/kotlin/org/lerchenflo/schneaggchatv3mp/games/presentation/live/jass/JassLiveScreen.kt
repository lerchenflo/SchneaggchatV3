package org.lerchenflo.schneaggchatv3mp.games.presentation.live.jass

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.domain.live.JassPhase
import org.lerchenflo.schneaggchatv3mp.games.domain.live.JassTable
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveBoardLayout
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveMoveTimer
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LivePopupNote
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveWatchingNote
import org.lerchenflo.schneaggchatv3mp.sharedUi.buttons.NormalButton
import org.lerchenflo.schneaggchatv3mp.sharedUi.core.ActivityTitle
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.live_game_jass_title
import schneaggchatv3mp.composeapp.generated.resources.live_jass_all_passed
import schneaggchatv3mp.composeapp.generated.resources.live_jass_away
import schneaggchatv3mp.composeapp.generated.resources.live_jass_chooses
import schneaggchatv3mp.composeapp.generated.resources.live_jass_come_back
import schneaggchatv3mp.composeapp.generated.resources.live_jass_pushed_to

/** Wider tables only put the players further apart. */
private val TABLE_MAX_WIDTH = 720.dp

/** The outer cards of the hand lean over their edge. */
private val HAND_PADDING = 8.dp

/** On a phone held sideways the hand gets more room than the table. */
private const val TABLE_SHARE = 0.4f

/** [onBackClick] asks before it leaves a running match. */
@Composable
fun JassLiveRoot(onBackClick: () -> Unit, viewModel: JassLiveViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    JassLiveScreen(state = state, serverNow = viewModel::serverNow, onAction = viewModel::onAction, onBackClick = onBackClick)
}

/** The table with all players, the own hand below, and the winners at the end. */
@Composable
internal fun JassLiveScreen(
    state: JassLiveState,
    serverNow: () -> Long,
    onAction: (JassLiveAction) -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier.fillMaxSize()) {
        ActivityTitle(title = stringResource(Res.string.live_game_jass_title), onBackClick = onBackClick)
        val end = state.match?.end
        val table = state.table
        when {
            end != null -> JassLiveEnd(state = state, end = end, onAction = onAction)
            table != null -> PlayingContent(state = state, table = table, serverNow = serverNow, onAction = onAction)
            else -> Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) { CircularProgressIndicator() }
        }
    }
}

@Composable
private fun PlayingContent(state: JassLiveState, table: JassTable, serverNow: () -> Long, onAction: (JassLiveAction) -> Unit) {
    LiveBoardLayout(
        header = {
            LiveMoveTimer(
                turnEndsAt = table.phaseEndsAt.takeIf { table.currentSeat != null },
                lobby = state.lobby,
                serverNow = serverNow,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp),
            )
            // Who plays against whom is only known after the bidding
            if (table.seats.all { it.team != null }) JassScoreBar(state = state, table = table)
        },
        controls = {
            if (state.ownSeat?.isAway == true) ComputerPlaysNote(onComeBackClick = { onAction(JassLiveAction.OnComeBackClick) })
            if (state.ownSeat == null) {
                LiveWatchingNote()
            } else {
                JassHandView(state = state, onAction = onAction, modifier = Modifier.padding(horizontal = HAND_PADDING))
            }
        },
        columnMaxWidth = TABLE_MAX_WIDTH,
        contentPadding = PaddingValues(),
        spacing = 0.dp,
        boardShare = TABLE_SHARE,
    ) {
        JassTableView(
            state = state,
            table = table,
            serverNow = serverNow,
            modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
        ) {
            when {
                table.phase == JassPhase.ROUND_DONE -> JassRoundResult(state = state, table = table)
                table.phase == JassPhase.BIDDING -> JassBiddingPanel(state = state, table = table, onAction = onAction)
                table.phase == JassPhase.PASSED_OUT -> TableNote(stringResource(Res.string.live_jass_all_passed))
                table.phase == JassPhase.LAYING_AWAY -> JassLayAwayPanel(state = state, table = table, onAction = onAction)
                table.phase == JassPhase.SWAPPING || table.phase == JassPhase.CALLING_PARTNER -> JassWishPanel(state = state, table = table, onAction = onAction)
                state.canCall -> Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    JassPartnerNote(state = state, table = table)
                    JassCallPanel(table = table, onAction = onAction)
                }
                table.phase == JassPhase.CALLING -> SomeoneElseCalls(state = state, table = table)
            }
        }
        LivePopupNote(text = turnHint(state), modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp))
    }
}

@Composable
private fun SomeoneElseCalls(state: JassLiveState, table: JassTable) {
    val caller = table.seats.find { it.seat == table.callerSeat } ?: return
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        JassPartnerNote(state = state, table = table)
        TableNote(stringResource(if (table.isPushed) Res.string.live_jass_pushed_to else Res.string.live_jass_chooses, caller.name(state)))
    }
}

@Composable
private fun TableNote(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        color = onJassTableColor,
        textAlign = TextAlign.Center,
        modifier = Modifier.widthIn(max = 180.dp),
    )
}

/** After missed moves nobody waits any more, but the seat stays the own one. */
@Composable
private fun ComputerPlaysNote(onComeBackClick: () -> Unit) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Text(
            text = stringResource(Res.string.live_jass_away),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        NormalButton(text = stringResource(Res.string.live_jass_come_back), onClick = onComeBackClick)
    }
}

@Preview
@Composable
private fun JassLiveScreenPreview() {
    SchneaggchatTheme { JassLiveScreen(state = previewJassState(), serverNow = { 0L }, onAction = {}, onBackClick = {}) }
}

@Preview
@Composable
private fun JassLiveScreenCallingPreview() {
    SchneaggchatTheme {
        JassLiveScreen(state = previewJassState(phase = JassPhase.CALLING), serverNow = { 0L }, onAction = {}, onBackClick = {})
    }
}
