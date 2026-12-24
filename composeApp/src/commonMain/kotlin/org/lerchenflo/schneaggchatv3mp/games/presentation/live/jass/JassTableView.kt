package org.lerchenflo.schneaggchatv3mp.games.presentation.live.jass

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.domain.live.JassPhase
import org.lerchenflo.schneaggchatv3mp.games.domain.live.JassTable
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.cards.alignment
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.cards.CardOnTable
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.cards.CardTable

/** The players around the running trick. [overlay] lies on top, for example the choice of the trump. */
@Composable
internal fun JassTableView(
    state: JassLiveState,
    table: JassTable,
    serverNow: () -> Long,
    modifier: Modifier = Modifier,
    overlay: @Composable BoxScope.() -> Unit = {},
) {
    val isTrickOver = table.phase == JassPhase.TRICK_DONE || table.phase == JassPhase.ROUND_DONE || table.phase == JassPhase.MATCH_DONE
    CardTable(
        trick = table.trick.map { CardOnTable(card = it.card, place = state.placeOf(it.seat), spot = it.spot) },
        round = table.round,
        winnerPlace = table.lastWinnerSeat?.takeIf { isTrickOver }?.let(state::placeOf),
        cardRatio = JASS_CARD_RATIO,
        cardPicture = { card, width, cardModifier -> JassCardImage(card = card, width = width, modifier = cardModifier) },
        seats = {
            table.seats.forEach { seat ->
                JassSeatView(state = state, table = table, seat = seat, serverNow = serverNow, modifier = Modifier.align(state.placeOf(seat.seat).alignment))
            }
        },
        modifier = modifier,
        overlay = overlay,
    )
}

@Preview
@Composable
private fun JassTableViewPreview() {
    val state = previewJassState()
    SchneaggchatTheme {
        Box(modifier = Modifier.fillMaxSize()) {
            state.table?.let {
                JassTableView(state = state, table = it, serverNow = { 0L }, modifier = Modifier.fillMaxWidth().height(420.dp))
            }
        }
    }
}
