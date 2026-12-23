package org.lerchenflo.schneaggchatv3mp.games.presentation.live.jass

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.domain.live.JassCard
import org.lerchenflo.schneaggchatv3mp.games.domain.live.JassPhase
import org.lerchenflo.schneaggchatv3mp.games.domain.live.JassSaidWeis
import org.lerchenflo.schneaggchatv3mp.games.domain.live.JassSeat
import org.lerchenflo.schneaggchatv3mp.games.domain.live.JassTable
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.botName
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.cards.CardBid
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.cards.CardPlayer
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.cards.CardSeat
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.cards.cardTableColor
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.moveMillis
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.text
import schneaggchatv3mp.composeapp.generated.resources.live_jass_passed
import schneaggchatv3mp.composeapp.generated.resources.live_jass_weis_points
import schneaggchatv3mp.composeapp.generated.resources.Res

/** The whole table is dealt again, so what was said about the last round is over after its second trick. */
private const val WEIS_SHOWN_TRICKS = 1

/** A player at the table with the trump they chose, their Weis and their bid. */
@Composable
internal fun JassSeatView(state: JassLiveState, table: JassTable, seat: JassSeat, serverNow: () -> Long, modifier: Modifier = Modifier) {
    val isOwn = seat.userId != null && seat.userId == state.ownUserId
    val call = table.callOf(seat.seat)
    CardSeat(
        player = CardPlayer(
            name = seat.name(state),
            user = state.users[seat.userId],
            isComputer = seat.userId == null,
            isConnected = seat.isConnected,
            isAway = seat.isAway,
            hiddenCards = seat.cardCount.takeUnless { isOwn },
            turnEndsAt = table.phaseEndsAt.takeIf { table.currentSeat == seat.seat },
        ),
        place = state.placeOf(seat.seat),
        moveMillis = state.lobby.moveMillis,
        serverNow = serverNow,
        modifier = modifier,
        badge = if (call != null) {
            { JassCallSign(call = call, size = 22.dp) }
        } else {
            null
        },
    ) {
        WeisBubble(table.weis.find { it.seat == seat.seat }?.takeIf { table.finishedTricks <= WEIS_SHOWN_TRICKS })
        BidBubble(table = table, seat = seat.seat)
    }
}

/** Name of a person or of the computer player. */
@Composable
internal fun JassSeat.name(state: JassLiveState): String =
    if (userId == null) botName(1 + state.seats.count { it.userId == null && it.seat < seat }) else state.users[userId]?.name.text()

/** What the player has said in the bidding. */
@Composable
private fun BidBubble(table: JassTable, seat: Int) {
    val steigern = table.steigern?.takeIf { table.phase == JassPhase.BIDDING || table.phase == JassPhase.PASSED_OUT } ?: return
    val isHighest = steigern.highestSeat == seat
    val text = when {
        isHighest -> steigern.highestBid?.toString()
        seat in steigern.passedSeats -> stringResource(Res.string.live_jass_passed)
        else -> null
    }
    if (text != null) CardBid(text = text, isHighest = isHighest)
}

/** First only the points, after the first trick also the cards. */
@Composable
private fun WeisBubble(weis: JassSaidWeis?) {
    AnimatedVisibility(visible = weis != null, enter = scaleIn() + fadeIn(), exit = scaleOut() + fadeOut()) {
        if (weis == null) return@AnimatedVisibility
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.background(MaterialTheme.colorScheme.surface, MaterialTheme.shapes.medium).padding(horizontal = 8.dp, vertical = 4.dp),
        ) {
            Text(
                text = stringResource(Res.string.live_jass_weis_points, weis.points),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            weis.cards.forEach { WeisCards(cards = it, cardWidth = 24.dp) }
        }
    }
}

@Composable
private fun WeisCards(cards: List<JassCard>, cardWidth: Dp) {
    Row(horizontalArrangement = Arrangement.spacedBy(-cardWidth * 0.4f)) {
        cards.forEach { JassCardImage(card = it, width = cardWidth) }
    }
}

@Preview
@Composable
private fun JassSeatViewPreview() {
    val state = previewJassState(phase = JassPhase.PLAYING)
    SchneaggchatTheme {
        Row(modifier = Modifier.background(cardTableColor).padding(16.dp)) {
            state.table?.let { table -> table.seats.forEach { JassSeatView(state, table, it, serverNow = { 0L }) } }
        }
    }
}
