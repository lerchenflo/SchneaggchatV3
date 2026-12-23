package org.lerchenflo.schneaggchatv3mp.games.presentation.live.jass

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.domain.live.JassPhase
import org.lerchenflo.schneaggchatv3mp.games.domain.live.JassTable
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.cards.CardGameLayout
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.cards.CardTableNote
import org.lerchenflo.schneaggchatv3mp.sharedUi.core.ActivityTitle
import schneaggchatv3mp.composeapp.generated.resources.live_game_jass_title
import schneaggchatv3mp.composeapp.generated.resources.live_jass_all_passed
import schneaggchatv3mp.composeapp.generated.resources.live_jass_chooses
import schneaggchatv3mp.composeapp.generated.resources.live_jass_pushed_to
import schneaggchatv3mp.composeapp.generated.resources.Res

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
        ActivityTitle(isTitleScrollable = false, title = stringResource(Res.string.live_game_jass_title), onBackClick = onBackClick)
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
    CardGameLayout(
        turnEndsAt = table.phaseEndsAt.takeIf { table.currentSeat != null },
        lobby = state.lobby,
        serverNow = serverNow,
        isPlaying = state.ownSeat != null,
        // Who plays against whom is only known after the bidding
        score = { if (table.seats.all { it.team != null }) JassScoreBar(state = state, table = table) },
        hand = { JassHandView(state = state, onAction = onAction, modifier = it) },
    ) { tableModifier ->
        JassTableView(state = state, table = table, serverNow = serverNow, modifier = tableModifier) {
            when {
                table.phase == JassPhase.ROUND_DONE -> JassRoundResult(state = state, table = table)
                table.phase == JassPhase.BIDDING -> JassBiddingPanel(state = state, table = table, onAction = onAction)
                table.phase == JassPhase.PASSED_OUT -> CardTableNote(stringResource(Res.string.live_jass_all_passed))
                table.phase == JassPhase.LAYING_AWAY -> JassLayAwayPanel(state = state, table = table, onAction = onAction)
                table.phase == JassPhase.SWAPPING || table.phase == JassPhase.CALLING_PARTNER -> JassWishPanel(state = state, table = table, onAction = onAction)
                state.canCall -> Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    JassPartnerNote(state = state, table = table)
                    JassCallPanel(table = table, onAction = onAction)
                }
                table.phase == JassPhase.CALLING -> SomeoneElseCalls(state = state, table = table)
            }
        }
    }
}

@Composable
private fun SomeoneElseCalls(state: JassLiveState, table: JassTable) {
    val caller = table.seats.find { it.seat == table.callerSeat } ?: return
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        JassPartnerNote(state = state, table = table)
        CardTableNote(stringResource(if (table.isPushed) Res.string.live_jass_pushed_to else Res.string.live_jass_chooses, caller.name(state)))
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
