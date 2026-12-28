package org.lerchenflo.schneaggchatv3mp.games.presentation.live.tarock

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TarockCard
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TarockPhase
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TarockSeat
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TarockTable
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.cards.CardBid
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.cards.CardPlace
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.cards.CardPlayer
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.cards.CardSeat
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.cards.LocalIsCardTableLow
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.cards.cardTableColor
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.cards.onCardTableColor
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.moveMillis
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.text
import schneaggchatv3mp.composeapp.generated.resources.live_jass_passed
import schneaggchatv3mp.composeapp.generated.resources.live_tarock_forehand
import schneaggchatv3mp.composeapp.generated.resources.live_tarock_partner
import schneaggchatv3mp.composeapp.generated.resources.live_tarock_player
import schneaggchatv3mp.composeapp.generated.resources.live_tarock_tricks
import schneaggchatv3mp.composeapp.generated.resources.Res

private val BADGE_SIZE = 16.dp
private val OPEN_CARD_WIDTH = 28.dp
private val LOW_TABLE_OPEN_CARD_WIDTH = 20.dp
private const val OPEN_CARDS_PER_ROW = 4
/** Flat, so the cards at the top end above the players on both sides. */
private const val TOP_OPEN_CARDS_PER_ROW = 6
private const val OPEN_CARD_OVERLAP = 0.3f

/** A player at the table: who plays, what they bid, their tricks and in an open game their cards. */
@Composable
internal fun TarockSeatView(state: TarockState, table: TarockTable, seat: TarockSeat, serverNow: () -> Long, modifier: Modifier = Modifier) {
    val isOwn = seat.userId != null && seat.userId == state.ownUserId
    val openCards = table.openHands[seat.seat]?.takeUnless { isOwn }
    CardSeat(
        player = CardPlayer(
            name = seat.name(state),
            user = state.users[seat.userId],
            isComputer = seat.userId == null,
            isConnected = seat.isConnected,
            isAway = seat.isAway,
            hiddenCards = seat.cardCount.takeUnless { isOwn || openCards != null },
            turnEndsAt = table.phaseEndsAt.takeIf { table.currentSeat == seat.seat },
        ),
        place = state.placeOf(seat.seat),
        moveMillis = state.lobby.moveMillis,
        serverNow = serverNow,
        modifier = modifier,
        badge = roleBadge(state, table, seat.seat),
    ) {
        BidBubble(table = table, seat = seat.seat)
        if (table.phase == TarockPhase.BIDDING && seat.seat == table.forehandSeat) {
            Text(text = stringResource(Res.string.live_tarock_forehand), style = MaterialTheme.typography.labelMedium, color = onCardTableColor)
        }
        if (seat.tricks > 0) {
            Text(text = stringResource(Res.string.live_tarock_tricks, seat.tricks), style = MaterialTheme.typography.labelSmall, color = onCardTableColor)
        }
        when {
            openCards == null -> Unit
            state.placeOf(seat.seat) == CardPlace.TOP -> TopOpenHand(openCards)
            else -> OpenHand(openCards, OPEN_CARDS_PER_ROW, width = if (LocalIsCardTableLow.current) LOW_TABLE_OPEN_CARD_WIDTH else OPEN_CARD_WIDTH)
        }
    }
}

/** Null for who only plays against somebody. */
private fun roleBadge(state: TarockState, table: TarockTable, seat: Int): (@Composable () -> Unit)? = when (seat) {
    table.declarerSeat -> {
        { Icon(Icons.Default.Star, contentDescription = stringResource(Res.string.live_tarock_player), tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(BADGE_SIZE)) }
    }
    state.partnerSeat -> {
        { Icon(Icons.Default.Handshake, contentDescription = stringResource(Res.string.live_tarock_partner), tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(BADGE_SIZE)) }
    }
    else -> null
}

@Composable
private fun BidBubble(table: TarockTable, seat: Int) {
    if (table.phase != TarockPhase.BIDDING) return
    val isHighest = table.highestSeat == seat
    val text = when {
        isHighest -> table.highestBid?.title
        seat in table.passedSeats -> stringResource(Res.string.live_jass_passed)
        else -> table.lastBidOf(seat)?.title
    }
    if (text != null) CardBid(text = text, isHighest = isHighest)
}

/** As big as the room beside the player allows. */
@Composable
private fun TopOpenHand(cards: List<TarockCard>) {
    BoxWithConstraints {
        val rowInCardWidths = 1 + (TOP_OPEN_CARDS_PER_ROW - 1) * (1 - OPEN_CARD_OVERLAP)
        OpenHand(cards, TOP_OPEN_CARDS_PER_ROW, width = minOf(maxWidth / rowInCardWidths, OPEN_CARD_WIDTH))
    }
}

/** Several short rows, so the cards of the players on both sides don't meet in the middle. */
@Composable
private fun OpenHand(cards: List<TarockCard>, cardsPerRow: Int, width: Dp) {
    Column(verticalArrangement = Arrangement.spacedBy(-width)) {
        cards.sortedWith(compareBy({ it.suit }, { it.rank })).chunked(cardsPerRow).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(-width * OPEN_CARD_OVERLAP)) {
                row.forEach { TarockCardImage(card = it, width = width) }
            }
        }
    }
}

@Preview
@Composable
private fun TarockSeatPreview() {
    val state = previewTarockState()
    SchneaggchatTheme {
        Row(modifier = Modifier.background(cardTableColor).padding(16.dp)) {
            state.table?.let { table -> table.seats.drop(1).forEach { TarockSeatView(state, table, it, serverNow = { 0L }) } }
        }
    }
}
