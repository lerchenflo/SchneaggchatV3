package org.lerchenflo.schneaggchatv3mp.games.presentation.live.blackjack

import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BlackjackBank
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BlackjackPhase
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BlackjackTable
import org.lerchenflo.schneaggchatv3mp.games.domain.live.blackjackValue
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.cards.cardTableColor
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.cards.CardTableNote
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.cards.onCardTableColor
import schneaggchatv3mp.composeapp.generated.resources.live_blackjack_bank
import schneaggchatv3mp.composeapp.generated.resources.live_blackjack_place_bets
import schneaggchatv3mp.composeapp.generated.resources.live_blackjack_round_even
import schneaggchatv3mp.composeapp.generated.resources.live_blackjack_round_lost
import schneaggchatv3mp.composeapp.generated.resources.live_blackjack_round_won
import schneaggchatv3mp.composeapp.generated.resources.live_blackjack_shoe
import schneaggchatv3mp.composeapp.generated.resources.live_blackjack_shuffled
import schneaggchatv3mp.composeapp.generated.resources.Res
import kotlin.math.abs

/** Some seats have no room for more: there the text grows only this far with the device's setting. */
private const val MAX_SEAT_FONT_SCALE = 1.2f

private val SHOE_WIDTH = 28.dp
private const val SHOE_RATIO = 0.62f
private const val LINE_ALPHA = 0.18f

/** The bank at the top, the others in a bow around the middle and the own seat below. */
@Composable
internal fun BlackjackTableView(state: BlackjackState, table: BlackjackTable, serverNow: () -> Long, modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier = modifier.clip(MaterialTheme.shapes.extraLarge).background(cardTableColor).padding(8.dp)) {
        val ownSeat = state.ownSeat
        val others = table.othersClockwise(ownSeat?.seat)
        val sizes = remember(maxWidth, maxHeight, others.size, ownSeat == null) { BlackjackSizes(maxWidth, maxHeight, others.size, hasOwnSeat = ownSeat != null) }
        val spots = remember { BlackjackSpots() }
        val dealing = remember { BlackjackDealing(table) }
        dealing.deal(table)

        TableLine(modifier = Modifier.matchParentSize())
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.align(Alignment.TopCenter).width(sizes.bankWidth),
        ) {
            BankView(table = table, cardWidth = sizes.bankCardWidth, dealing = dealing, spots = spots)
            CardTableNote(tableNote(state, table))
        }
        WithLimitedText(isLimited = true) {
            Box(modifier = Modifier.fillMaxWidth().height(sizes.othersHeight)) {
                others.forEachIndexed { index, seat ->
                    key(seat.seat) {
                        BlackjackSeatView(
                            state = state,
                            table = table,
                            seat = seat,
                            sizes = sizes,
                            isLeft = sizes.isLeft(index),
                            dealing = dealing,
                            spots = spots,
                            serverNow = serverNow,
                            modifier = Modifier.align(sizes.alignmentOf(index)).width(sizes.seatWidth),
                        )
                    }
                }
            }
        }
        if (ownSeat != null) {
            WithLimitedText(isLimited = sizes.isOwnBetweenOthers) {
                BlackjackOwnSeat(
                    state = state,
                    table = table,
                    seat = ownSeat,
                    sizes = sizes,
                    dealing = dealing,
                    spots = spots,
                    modifier = Modifier.align(Alignment.BottomCenter).width(sizes.ownWidth),
                )
            }
        }
        BlackjackScenes(state = state, table = table, dealing = dealing, modifier = Modifier.matchParentSize())
    }
}

/** From the seat after the own one, for who watches from the first. */
private fun BlackjackTable.othersClockwise(ownSeat: Int?) =
    if (ownSeat == null) seats else seats.filter { it.seat > ownSeat } + seats.filter { it.seat < ownSeat }

@Composable
private fun WithLimitedText(isLimited: Boolean, content: @Composable () -> Unit) {
    val density = LocalDensity.current
    val fontScale = if (isLimited) density.fontScale.coerceAtMost(MAX_SEAT_FONT_SCALE) else density.fontScale
    CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale), content = content)
}

/** The half circle on the felt. */
@Composable
private fun TableLine(modifier: Modifier = Modifier) {
    val color = onCardTableColor.copy(alpha = LINE_ALPHA)
    Canvas(modifier = modifier) {
        val margin = size.width * 0.06f
        drawArc(
            color = color,
            startAngle = 0f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(margin, -size.height * 0.75f),
            size = Size(size.width - margin * 2, size.height * 1.5f),
            style = Stroke(2.dp.toPx()),
        )
    }
}

@Composable
private fun tableNote(state: BlackjackState, table: BlackjackTable): String {
    val gained = state.ownSeat?.gained
    return when {
        table.phase == BlackjackPhase.BETTING ->
            listOfNotNull(stringResource(Res.string.live_blackjack_shuffled).takeIf { table.isShuffled && table.round > 1 }, stringResource(Res.string.live_blackjack_place_bets)).joinToString("\n")
        table.phase != BlackjackPhase.ROUND_DONE || gained == null -> ""
        gained > 0 -> stringResource(Res.string.live_blackjack_round_won, gained)
        gained < 0 -> stringResource(Res.string.live_blackjack_round_lost, abs(gained))
        else -> stringResource(Res.string.live_blackjack_round_even)
    }
}

@Composable
private fun BankView(table: BlackjackTable, cardWidth: Dp, dealing: BlackjackDealing, spots: BlackjackSpots) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = stringResource(Res.string.live_blackjack_bank), style = MaterialTheme.typography.labelLarge, color = onCardTableColor, maxLines = 1)
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            BoxWithConstraints(modifier = Modifier.weight(1f).height(cardWidth / BLACKJACK_CARD_RATIO).then(spots.bankIsHere)) {
                val layout = handsLayout(listOf(table.bank.cards.size), width = maxWidth, height = maxHeight, maxCardWidth = cardWidth)
                val hand = layout.spots.first()
                table.bank.cards.forEachIndexed { index, card ->
                    key(table.round, index) {
                        DealtCard(
                            card = card,
                            start = dealing.startOf(CardKey.OfBank(table.round, index)),
                            width = layout.cardWidth,
                            shoe = spots.shoe,
                            modifier = Modifier.offset(x = hand.x + layout.fanStep * index, y = hand.y),
                        )
                    }
                }
                val landedBank = rememberLandedBank(table, dealing)
                if (landedBank.openCards.isNotEmpty()) BankBadge(bank = landedBank, modifier = Modifier.align(Alignment.BottomCenter))
            }
            Shoe(share = table.shoeShare, modifier = spots.shoeIsHere)
        }
    }
}

/** The bank with its last card, but only once that lies open. */
@Composable
private fun rememberLandedBank(table: BlackjackTable, dealing: BlackjackDealing): BlackjackBank {
    var landed by remember(table.round) { mutableStateOf(table.bank) }
    LaunchedEffect(table.round, table.bank) {
        if (landed == table.bank) return@LaunchedEffect
        delay(dealing.landMillis)
        landed = table.bank
    }
    return landed
}

@Composable
private fun BankBadge(bank: BlackjackBank, modifier: Modifier = Modifier) {
    ValueBadge(
        text = bank.openCards.blackjackValue.text,
        look = when {
            bank.isBlackjack -> BadgeLook.GOOD
            bank.isBust -> BadgeLook.BAD
            else -> BadgeLook.CALM
        },
        style = MaterialTheme.typography.titleSmall,
        hasStar = bank.isBlackjack,
        modifier = modifier,
    )
}

/** The cards that are left lean in it, so everybody sees when it is shuffled again. */
@Composable
private fun Shoe(share: Float, modifier: Modifier = Modifier) {
    val description = stringResource(Res.string.live_blackjack_shoe)
    val wood = MaterialTheme.colorScheme.inverseSurface
    val slot = MaterialTheme.colorScheme.inverseOnSurface
    Canvas(modifier = modifier.size(SHOE_WIDTH, SHOE_WIDTH / SHOE_RATIO).semantics { contentDescription = description }) { drawShoe(share, wood, slot) }
}

private fun DrawScope.drawShoe(share: Float, wood: Color, slot: Color) {
    val corner = CornerRadius(size.width * 0.18f)
    drawRoundRect(wood, cornerRadius = corner)
    val margin = size.width * 0.18f
    val inner = Size(size.width - margin * 2, size.height - margin * 2)
    drawRoundRect(slot.copy(alpha = 0.25f), Offset(margin, margin), inner, corner / 2f)
    val filled = Size(inner.width, inner.height * share)
    drawRoundRect(cardPaperColor, Offset(margin, margin + inner.height - filled.height), filled, corner / 2f)
}
