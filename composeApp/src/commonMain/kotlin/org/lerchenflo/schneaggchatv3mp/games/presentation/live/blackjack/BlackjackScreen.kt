package org.lerchenflo.schneaggchatv3mp.games.presentation.live.blackjack

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BlackjackPhase
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BlackjackTable
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.CenteredProgress
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveBoardLayout
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveGameTitle
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveTimer
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveWatchingNote
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.moveMillis
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.rememberIsEndDue
import schneaggchatv3mp.composeapp.generated.resources.live_game_blackjack_title
import schneaggchatv3mp.composeapp.generated.resources.live_round_of
import schneaggchatv3mp.composeapp.generated.resources.Res

private const val BETTING_MILLIS = 15_000L
private const val INSURANCE_MILLIS = 8_000L
private const val RESULT_MILLIS = 5_000L

/** The last result is seen for this long before the end covers it, whatever the server does. */
private const val LAST_RESULT_MILLIS = 4_000L

private val TABLE_MAX_WIDTH = 720.dp

/** Of the width of a phone held sideways. */
private const val TABLE_SHARE = 0.6f

/** [onBackClick] asks before it leaves a running match. */
@Composable
fun BlackjackRoot(onBackClick: () -> Unit, viewModel: BlackjackViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    BlackjackScreen(state = state, hasKeyboard = viewModel.hasKeyboard, serverNow = viewModel::serverNow, onAction = viewModel::onAction, onBackClick = onBackClick)
}

/** The table with everybody around it, below it what the own player can do, and the winner at the end. */
@Composable
internal fun BlackjackScreen(state: BlackjackState, hasKeyboard: Boolean, serverNow: () -> Long, onAction: (BlackjackAction) -> Unit, onBackClick: () -> Unit, modifier: Modifier = Modifier) {
    val table = state.table
    val end = state.match?.end
    val isEndDue = rememberIsEndDue(isOver = end != null, lastMoment = table?.takeIf { it.phase == BlackjackPhase.ROUND_DONE }?.round, millis = LAST_RESULT_MILLIS)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.fillMaxSize().then(if (hasKeyboard) Modifier.playBlackjackWithKeys(state, onAction) else Modifier),
    ) {
        LiveGameTitle(title = blackjackTitle(table.takeUnless { isEndDue }), onBackClick = onBackClick)
        when {
            end != null && isEndDue -> BlackjackEndView(state = state, end = end, onAction = onAction)
            table != null -> LiveBoardLayout(
                header = { BlackjackClock(state = state, table = table, serverNow = serverNow, modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp)) },
                controls = { OwnControls(state = state, table = table, hasKeyboard = hasKeyboard, onAction = onAction) },
                columnMaxWidth = TABLE_MAX_WIDTH,
                contentPadding = PaddingValues(),
                spacing = 8.dp,
                boardShare = TABLE_SHARE,
            ) {
                BlackjackTableView(state = state, table = table, serverNow = serverNow, modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp))
            }
            else -> CenteredProgress()
        }
    }
}

@Composable
private fun blackjackTitle(table: BlackjackTable?): String = listOfNotNull(
    stringResource(Res.string.live_game_blackjack_title),
    table?.let { stringResource(Res.string.live_round_of, it.round, it.rounds) },
).joinToString(" · ")

/** Keeps its space while there is nothing to wait for. */
@Composable
private fun BlackjackClock(state: BlackjackState, table: BlackjackTable, serverNow: () -> Long, modifier: Modifier = Modifier) {
    val endsAt = state.clockEndsAt
    val wholeMillis = when (table.phase) {
        BlackjackPhase.BETTING -> BETTING_MILLIS
        BlackjackPhase.INSURANCE -> INSURANCE_MILLIS
        BlackjackPhase.PLAYING, BlackjackPhase.DEALER -> state.lobby.moveMillis
        BlackjackPhase.ROUND_DONE -> RESULT_MILLIS
    }
    LiveTimer(
        endsAt = endsAt ?: 0L,
        serverNow = serverNow,
        startsAt = endsAt?.minus(wholeMillis),
        canWarn = endsAt != null && state.hasToAct,
        modifier = modifier.alpha(if (endsAt == null) 0f else 1f),
    )
}

@Composable
private fun OwnControls(state: BlackjackState, table: BlackjackTable, hasKeyboard: Boolean, onAction: (BlackjackAction) -> Unit) {
    val seat = state.ownSeat
    if (seat == null) {
        LiveWatchingNote()
    } else {
        BlackjackControls(
            state = state,
            table = table,
            seat = seat,
            hasKeyboard = hasKeyboard,
            onAction = onAction,
            // A clicked button would take the focus with it when it goes, and then no key works any more
            modifier = (if (hasKeyboard) Modifier.focusProperties { canFocus = false } else Modifier).padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
        )
    }
}

@Preview(widthDp = 360, heightDp = 740)
@Composable
private fun BlackjackSevenSeatsPreview() = BlackjackPreview(previewBlackjackState())

@Preview(widthDp = 360, heightDp = 740)
@Composable
private fun BlackjackSevenSeatsDarkPreview() = BlackjackPreview(previewBlackjackState(), isDark = true)

@Preview(widthDp = 360, heightDp = 740, fontScale = 1.5f)
@Composable
private fun BlackjackLargeTextPreview() = BlackjackPreview(previewBlackjackState())

@Preview(widthDp = 360, heightDp = 740)
@Composable
private fun BlackjackTwoSeatsPreview() = BlackjackPreview(previewBlackjackState(seatCount = 2))

@Preview(widthDp = 360, heightDp = 740)
@Composable
private fun BlackjackTwoSeatsDarkPreview() = BlackjackPreview(previewBlackjackState(seatCount = 2), isDark = true)

@Preview(widthDp = 800, heightDp = 360)
@Composable
private fun BlackjackSidewaysPreview() = BlackjackPreview(previewBlackjackState())

@Preview(widthDp = 360, heightDp = 740)
@Composable
private fun BlackjackBettingPreview() = BlackjackPreview(previewBlackjackState(BlackjackPhase.BETTING))

@Preview(widthDp = 800, heightDp = 360)
@Composable
private fun BlackjackBettingSidewaysPreview() = BlackjackPreview(previewBlackjackState(BlackjackPhase.BETTING))

@Preview(widthDp = 360, heightDp = 740)
@Composable
private fun BlackjackInsurancePreview() = BlackjackPreview(previewBlackjackState(BlackjackPhase.INSURANCE))

@Preview(widthDp = 360, heightDp = 740)
@Composable
private fun BlackjackDealerPreview() = BlackjackPreview(previewBlackjackState(BlackjackPhase.DEALER))

@Preview(widthDp = 360, heightDp = 740)
@Composable
private fun BlackjackRoundDonePreview() = BlackjackPreview(previewBlackjackState(BlackjackPhase.ROUND_DONE))

@Preview(widthDp = 360, heightDp = 740)
@Composable
private fun BlackjackWatchingPreview() = BlackjackPreview(previewBlackjackState().copy(ownUserId = "nobody"))

@Preview(widthDp = 360, heightDp = 740)
@Composable
private fun BlackjackEndPreview() = BlackjackPreview(previewBlackjackEndState())

@Composable
private fun BlackjackPreview(state: BlackjackState, isDark: Boolean = false) {
    SchneaggchatTheme(darkTheme = isDark) {
        Surface(color = MaterialTheme.colorScheme.background) {
            BlackjackScreen(state = state, hasKeyboard = false, serverNow = { 0L }, onAction = {}, onBackClick = {})
        }
    }
}
