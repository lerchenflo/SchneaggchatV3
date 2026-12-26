package org.lerchenflo.schneaggchatv3mp.games.presentation.live.blackjack

import androidx.compose.animation.core.animateIntAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.Icons
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BlackjackPhase
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BlackjackSeat
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BlackjackTable
import org.lerchenflo.schneaggchatv3mp.games.domain.live.computerNumberOf
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.cards.CardPlayer
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.cards.onCardTableColor
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.cards.SeatPicture
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.rememberShareOfTimeLeft
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.text
import schneaggchatv3mp.composeapp.generated.resources.live_blackjack_has_bet
import schneaggchatv3mp.composeapp.generated.resources.live_blackjack_no_chips
import schneaggchatv3mp.composeapp.generated.resources.live_blackjack_out
import schneaggchatv3mp.composeapp.generated.resources.live_blackjack_sits_out
import schneaggchatv3mp.composeapp.generated.resources.live_blackjack_you_sit_out
import schneaggchatv3mp.composeapp.generated.resources.live_rules_blackjack_insurance
import schneaggchatv3mp.composeapp.generated.resources.Res

private val AVATAR_SIZE = 28.dp
private val RING_SIZE = 34.dp
private val SMALL_CHIP_SIZE = 12.dp
private val MIN_SHIELD_SIZE = 14.dp
private val OWN_CHIP_SIZE = 18.dp
private val DRAFT_CHIP_SIZE = 44.dp

/** Between two other seats. */
private val NARROW_OWN_CHIP_SIZE = 14.dp
private val NARROW_DRAFT_CHIP_SIZE = 28.dp
private const val OUT_ALPHA = 0.45f

/** Beside cards with the weight 1: a name and five digits have to fit. */
private const val FLAT_HEADER_WEIGHT = 1.4f

/** Another player, small: who it is, the cards and the bet. On a low table the cards lie beside the rest, towards the middle. */
@Composable
internal fun BlackjackSeatView(
    state: BlackjackState,
    table: BlackjackTable,
    seat: BlackjackSeat,
    sizes: BlackjackSizes,
    isLeft: Boolean,
    dealing: BlackjackDealing,
    spots: BlackjackSpots,
    serverNow: () -> Long,
    modifier: Modifier = Modifier,
) {
    val header = @Composable { SeatHeader(state = state, table = table, seat = seat, serverNow = serverNow) }
    val bet = @Composable { BetOnTable(table = table, seat = seat, dealing = dealing, spots = spots, chipSize = SMALL_CHIP_SIZE, textStyle = MaterialTheme.typography.labelMedium) }
    val cards = @Composable { cardsModifier: Modifier -> SeatCards(table = table, seat = seat, sizes = sizes, dealing = dealing, spots = spots, modifier = cardsModifier) }
    val seatModifier = modifier.alpha(if (seat.isOut) OUT_ALPHA else 1f)
    if (sizes.hasFlatSeats) {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically, modifier = seatModifier.height(sizes.seatHeight)) {
            if (!isLeft) cards(Modifier.weight(1f).fillMaxHeight())
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(FLAT_HEADER_WEIGHT)) {
                header()
                bet()
            }
            if (isLeft) cards(Modifier.weight(1f).fillMaxHeight())
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp), horizontalAlignment = Alignment.CenterHorizontally, modifier = seatModifier) {
            header()
            cards(Modifier.fillMaxWidth().height(sizes.smallCardWidth / BLACKJACK_CARD_RATIO))
            bet()
        }
    }
}

@Composable
private fun SeatCards(table: BlackjackTable, seat: BlackjackSeat, sizes: BlackjackSizes, dealing: BlackjackDealing, spots: BlackjackSpots, modifier: Modifier = Modifier) {
    Box(contentAlignment = Alignment.Center, modifier = modifier) {
        if (seat.hands.isEmpty()) SeatNote(table = table, seat = seat)
        BlackjackHands(
            seat = seat,
            dealing = dealing,
            spots = spots,
            maxCardWidth = sizes.smallCardWidth,
            badgeStyle = MaterialTheme.typography.labelMedium,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@Composable
private fun SeatHeader(state: BlackjackState, table: BlackjackTable, seat: BlackjackSeat, serverNow: () -> Long) {
    val user = state.users[seat.userId]
    val player = CardPlayer(
        name = user?.name.text(),
        user = user,
        isComputer = computerNumberOf(seat.userId) != null,
        isConnected = seat.isConnected,
        isAway = seat.isAway,
        hiddenCards = null,
        turnEndsAt = seat.moveEndsAt,
    )
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(RING_SIZE)) {
            if (player.turnEndsAt != null) {
                val timeLeft = rememberShareOfTimeLeft(player.turnEndsAt, state.clockMillis, serverNow)
                CircularProgressIndicator(progress = { timeLeft.value }, strokeWidth = 3.dp, modifier = Modifier.size(RING_SIZE))
            }
            SeatPicture(player = player, size = AVATAR_SIZE)
            if (table.hasPlaces) PlaceBadge(place = seat.place, modifier = Modifier.align(Alignment.BottomEnd).offset(x = 2.dp, y = 2.dp))
        }
        Column(modifier = Modifier.weight(1f, fill = false)) {
            Text(text = player.name, style = MaterialTheme.typography.labelMedium, color = onCardTableColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
            ChipCount(chips = seat.chips, style = MaterialTheme.typography.labelMedium)
        }
    }
}

/** Before the first result everybody is first. */
private val BlackjackTable.hasPlaces: Boolean get() = round > 1 || phase == BlackjackPhase.ROUND_DONE

@Composable
private fun PlaceBadge(place: Int, modifier: Modifier = Modifier) {
    val isFirst = place == 1
    Surface(
        shape = CircleShape,
        color = if (isFirst) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
        contentColor = if (isFirst) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
        modifier = modifier,
    ) {
        Text(
            text = place.toString(),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(min = 15.dp).padding(horizontal = 2.dp),
        )
    }
}

/** Counts up or down to the new number. */
@Composable
private fun ChipCount(chips: Int, style: TextStyle) {
    val shownChips by animateIntAsState(chips)
    BlackjackChipCount(chips = shownChips, style = style)
}

/** Where the cards will lie: who has already bet, how much stays secret. */
@Composable
private fun SeatNote(table: BlackjackTable, seat: BlackjackSeat) {
    when {
        seat.isOut -> TableText(stringResource(Res.string.live_blackjack_out))
        table.phase == BlackjackPhase.BETTING && seat.hasBet -> Icon(
            imageVector = Icons.Default.Check,
            contentDescription = stringResource(Res.string.live_blackjack_has_bet),
            tint = onCardTableColor,
        )
        table.phase != BlackjackPhase.BETTING && seat.isSittingOut -> TableText(stringResource(Res.string.live_blackjack_sits_out))
    }
}

@Composable
private fun TableText(text: String, style: TextStyle = MaterialTheme.typography.labelMedium) {
    Text(text = text, style = style, color = onCardTableColor, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
}

/** Keeps its height without a bet, so nothing moves. */
@Composable
private fun BetOnTable(table: BlackjackTable, seat: BlackjackSeat, dealing: BlackjackDealing, spots: BlackjackSpots, chipSize: Dp, textStyle: TextStyle) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.heightIn(min = chipSize * 1.8f)) {
        if (seat.chipsOnTable > 0) {
            key(table.round) {
                BlackjackBetChips(
                    bet = seat.chipsOnTable,
                    gained = seat.gained,
                    betStep = table.betStep,
                    isNew = remember { dealing.isUnderWay },
                    bank = spots.bank,
                    chipSize = chipSize,
                    textStyle = textStyle,
                )
            }
        }
        if ((seat.insurance ?: 0) > 0) InsuranceSign(size = maxOf(chipSize, MIN_SHIELD_SIZE))
    }
}

/** Stays until the next round, so it is clear where the chips went. */
@Composable
private fun InsuranceSign(size: Dp) {
    Icon(
        imageVector = Icons.Default.Shield,
        contentDescription = stringResource(Res.string.live_rules_blackjack_insurance),
        tint = onCardTableColor,
        modifier = Modifier.size(size),
    )
}

/** The own cards as large as they go, and the own chips below them. While everybody bets the bet lies where the cards come. */
@Composable
internal fun BlackjackOwnSeat(state: BlackjackState, table: BlackjackTable, seat: BlackjackSeat, sizes: BlackjackSizes, dealing: BlackjackDealing, spots: BlackjackSpots, modifier: Modifier = Modifier) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp), modifier = modifier) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth().height(sizes.ownCardsHeight)) {
            if (seat.hands.isEmpty()) OwnBetOrNote(state = state, table = table, seat = seat, isNarrow = sizes.isOwnBetweenOthers)
            BlackjackHands(
                seat = seat,
                dealing = dealing,
                spots = spots,
                maxCardWidth = sizes.ownCardWidth,
                badgeStyle = MaterialTheme.typography.titleMedium,
                modifier = Modifier.fillMaxSize(),
            )
        }
        OwnChipsLine(table = table, seat = seat, isNarrow = sizes.isOwnBetweenOthers, dealing = dealing, spots = spots)
    }
}

/** The own chips and the bet. Between two flat seats large numbers may reach a little further than the own cards. */
@Composable
private fun OwnChipsLine(table: BlackjackTable, seat: BlackjackSeat, isNarrow: Boolean, dealing: BlackjackDealing, spots: BlackjackSpots) {
    val chipSize = if (isNarrow) NARROW_OWN_CHIP_SIZE else OWN_CHIP_SIZE
    val textStyle = if (isNarrow) MaterialTheme.typography.labelLarge else MaterialTheme.typography.titleMedium
    Row(
        horizontalArrangement = Arrangement.spacedBy(if (isNarrow) 6.dp else 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.wrapContentWidth(unbounded = true),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            if (table.hasPlaces) PlaceBadge(place = seat.place)
            BlackjackChip(kind = BlackjackChipKind.TEN, size = chipSize)
            ChipCount(chips = seat.chips, style = textStyle)
        }
        BetOnTable(table = table, seat = seat, dealing = dealing, spots = spots, chipSize = chipSize, textStyle = textStyle)
    }
}

@Composable
private fun OwnBetOrNote(state: BlackjackState, table: BlackjackTable, seat: BlackjackSeat, isNarrow: Boolean) {
    val isBetting = table.phase == BlackjackPhase.BETTING
    when {
        seat.isOut -> TableText(stringResource(Res.string.live_blackjack_no_chips), MaterialTheme.typography.titleMedium)
        isBetting && seat.placedBet != 0 -> OwnBet(amount = state.shownBet, isPlaced = seat.placedBet == state.shownBet, betStep = table.betStep, isNarrow = isNarrow)
        else -> TableText(stringResource(Res.string.live_blackjack_you_sit_out), MaterialTheme.typography.titleMedium)
    }
}

/** Grows with every chip; the check stands for a bet the server knows. */
@Composable
private fun OwnBet(amount: Int, isPlaced: Boolean, betStep: Int, isNarrow: Boolean) {
    if (amount == 0) return
    Row(
        horizontalArrangement = Arrangement.spacedBy(if (isNarrow) 4.dp else 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.wrapContentWidth(unbounded = true),
    ) {
        BlackjackChipStack(amount = amount, betStep = betStep, chipSize = if (isNarrow) NARROW_DRAFT_CHIP_SIZE else DRAFT_CHIP_SIZE)
        BlackjackChipCount(chips = amount, style = if (isNarrow) MaterialTheme.typography.titleMedium else MaterialTheme.typography.headlineSmall)
        if (isPlaced) Icon(imageVector = Icons.Default.Check, contentDescription = stringResource(Res.string.live_blackjack_has_bet), tint = onCardTableColor)
    }
}
