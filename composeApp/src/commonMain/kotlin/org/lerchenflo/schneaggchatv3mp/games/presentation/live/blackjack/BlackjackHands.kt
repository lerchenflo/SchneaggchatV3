package org.lerchenflo.schneaggchatv3mp.games.presentation.live.blackjack

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BlackjackCard
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BlackjackHand
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BlackjackHandState
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BlackjackSeat
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BlackjackValue
import org.lerchenflo.schneaggchatv3mp.games.domain.live.blackjackValue
import schneaggchatv3mp.composeapp.generated.resources.live_game_blackjack_title
import schneaggchatv3mp.composeapp.generated.resources.Res

/** Of a card that the next one of its hand leaves free: the corner with its rank. */
private const val FAN_STEP = 0.5f
private const val HAND_GAP_SHARE = 0.25f
private const val MAX_ROWS = 2
private val ROW_GAP = 4.dp
private const val BADGE_APPEARS_MILLIS = 150
private const val BADGE_JUMP_SCALE = 1.35f

/** Enough for a sign and five digits in the smallest text. */
private val MIN_BADGE_WIDTH = 40.dp

/** The upper left corner of a hand and its width. */
internal class HandSpot(val x: Dp, val y: Dp, val width: Dp)

internal class HandsLayout(val cardWidth: Dp, val spots: List<HandSpot>) {
    val cardHeight: Dp get() = cardWidth / BLACKJACK_CARD_RATIO
    val fanStep: Dp get() = cardWidth * FAN_STEP
    val handGap: Dp get() = cardWidth * HAND_GAP_SHARE
}

/** Hands with so many cards beside each other, or in two rows when that leaves the cards bigger. */
internal fun handsLayout(cardCounts: List<Int>, width: Dp, height: Dp, maxCardWidth: Dp): HandsLayout =
    (1..MAX_ROWS.coerceAtMost(cardCounts.size.coerceAtLeast(1)))
        .map { rowCount -> handRows(cardCounts, rowCount, width, height, maxCardWidth) }
        .maxBy { it.cardWidth }

private fun handRows(cardCounts: List<Int>, rowCount: Int, width: Dp, height: Dp, maxCardWidth: Dp): HandsLayout {
    if (cardCounts.isEmpty()) return HandsLayout(maxCardWidth, emptyList())
    val rows = cardCounts.chunked((cardCounts.size + rowCount - 1) / rowCount)
    val rowHeight = (height - ROW_GAP * (rows.size - 1)) / rows.size
    val widestRow = rows.maxOf { it.widthInCards() }
    val cardWidth = minOf(maxCardWidth, rowHeight * BLACKJACK_CARD_RATIO, width / widestRow)
    val cardHeight = cardWidth / BLACKJACK_CARD_RATIO
    val top = (height - cardHeight * rows.size - ROW_GAP * (rows.size - 1)) / 2
    val spots = rows.flatMapIndexed { rowIndex, row ->
        var x = (width - cardWidth * row.widthInCards()) / 2
        row.map { cardCount ->
            val handWidth = cardWidth * fanWidthInCards(cardCount)
            HandSpot(x = x, y = top + (cardHeight + ROW_GAP) * rowIndex, width = handWidth).also { x += handWidth + cardWidth * HAND_GAP_SHARE }
        }
    }
    return HandsLayout(cardWidth, spots)
}

private fun fanWidthInCards(cardCount: Int): Float = 1f + FAN_STEP * (cardCount - 1).coerceAtLeast(0)

private fun List<Int>.widthInCards(): Float = sumOf { fanWidthInCards(it).toDouble() }.toFloat() + HAND_GAP_SHARE * (size - 1)

/** All hands of a player with their value, as large as the room allows. [badgeStyle] for the value. */
@Composable
internal fun BlackjackHands(
    seat: BlackjackSeat,
    dealing: BlackjackDealing,
    spots: BlackjackSpots,
    maxCardWidth: Dp,
    badgeStyle: TextStyle,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier = modifier) {
        val layout = handsLayout(seat.hands.map { it.cards.size }, width = maxWidth, height = maxHeight, maxCardWidth = maxCardWidth)
        if (seat.hands.size > 1) seat.currentHand?.let(layout.spots::getOrNull)?.let { CurrentHandFrame(spot = it, layout = layout) }
        // All in one list, so a card that a split puts into another hand slides there
        val cards = seat.hands.zip(layout.spots).flatMap { (hand, spot) -> hand.cards.mapIndexed { index, card -> Triple(card, spot, index) } }
        cards.forEach { (card, spot, index) ->
            key(card.id) {
                PlayerCard(card = card, x = spot.x + layout.fanStep * index, y = spot.y, width = layout.cardWidth, dealing = dealing, spots = spots)
            }
        }
        // One hand alone has room at its sides, several would cover each other's badges
        val badgeMaxWidth = layout.spots.takeIf { it.size > 1 }?.let { spots -> maxOf(spots.first().width + layout.handGap, MIN_BADGE_WIDTH) } ?: Dp.Unspecified
        seat.hands.zip(layout.spots).forEachIndexed { index, (hand, spot) ->
            key(index) {
                Box(contentAlignment = Alignment.BottomCenter, modifier = Modifier.offset(x = spot.x, y = spot.y).size(spot.width, layout.cardHeight)) {
                    HandBadge(hand = hand, start = hand.cards.lastOrNull()?.let { dealing.startOf(CardKey.OfPlayer(it.id)) }, style = badgeStyle, maxWidth = badgeMaxWidth)
                }
            }
        }
    }
}

@Composable
private fun CurrentHandFrame(spot: HandSpot, layout: HandsLayout) {
    val margin = 3.dp
    Box(
        modifier = Modifier
            .offset(x = spot.x - margin, y = spot.y - margin)
            .size(spot.width + margin * 2, layout.cardHeight + margin * 2)
            .border(margin, MaterialTheme.colorScheme.primary, RoundedCornerShape(layout.cardWidth * 0.15f)),
    )
}

@Composable
private fun PlayerCard(card: BlackjackCard, x: Dp, y: Dp, width: Dp, dealing: BlackjackDealing, spots: BlackjackSpots) {
    val shownX by animateDpAsState(x)
    val shownY by animateDpAsState(y)
    val shownWidth by animateDpAsState(width)
    DealtCard(
        card = card,
        start = dealing.startOf(CardKey.OfPlayer(card.id)),
        width = shownWidth,
        shoe = spots.shoe,
        modifier = Modifier.offset(x = shownX, y = shownY),
    )
}

/** The value of the hand, and once the round is over what it brought. Waits for the last card of a deal, see [BlackjackDealing.startOf]. */
@Composable
private fun HandBadge(hand: BlackjackHand, start: Int?, style: TextStyle, maxWidth: Dp) {
    val shown = remember { Animatable(if (start == null) 1f else 0f) }
    LaunchedEffect(Unit) { shown.animateTo(1f, tween(BADGE_APPEARS_MILLIS, delayMillis = start ?: 0)) }
    val gained = hand.gained
    val look = when (hand.state) {
        BlackjackHandState.PLAYING, BlackjackHandState.STANDING -> BadgeLook.CALM
        BlackjackHandState.PUSH -> BadgeLook.EVEN
        BlackjackHandState.BLACKJACK, BlackjackHandState.WON -> BadgeLook.GOOD
        BlackjackHandState.BUST, BlackjackHandState.LOST -> BadgeLook.BAD
    }
    ValueBadge(
        text = if (gained == null) hand.cards.blackjackValue.text else signedChips(gained),
        look = look,
        style = style,
        hasStar = hand.state == BlackjackHandState.BLACKJACK,
        // A long number may be wider than two small cards
        modifier = Modifier.wrapContentWidth(unbounded = true).widthIn(max = maxWidth).graphicsLayer { alpha = shown.value },
    )
}

internal enum class BadgeLook { CALM, EVEN, GOOD, BAD }

/** Jumps a little when it changes. */
@Composable
internal fun ValueBadge(text: String, look: BadgeLook, style: TextStyle, modifier: Modifier = Modifier, hasStar: Boolean = false) {
    val firstText = remember { text }
    val scale = remember { Animatable(1f) }
    LaunchedEffect(text) {
        if (text != firstText) scale.snapTo(BADGE_JUMP_SCALE)
        scale.animateTo(1f)
    }
    val scheme = MaterialTheme.colorScheme
    val (color, contentColor) = when (look) {
        BadgeLook.CALM -> scheme.surface to scheme.onSurface
        BadgeLook.EVEN -> scheme.secondaryContainer to scheme.onSecondaryContainer
        BadgeLook.GOOD -> scheme.primary to scheme.onPrimary
        BadgeLook.BAD -> scheme.error to scheme.onError
    }
    Surface(
        color = color,
        contentColor = contentColor,
        shape = MaterialTheme.shapes.small,
        shadowElevation = 2.dp,
        modifier = modifier.graphicsLayer {
            scaleX = scale.value
            scaleY = scale.value
        },
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 5.dp)) {
            if (hasStar) {
                val size = with(LocalDensity.current) { style.fontSize.toDp() }
                Icon(imageVector = Icons.Default.Star, contentDescription = stringResource(Res.string.live_game_blackjack_title), modifier = Modifier.size(size))
            }
            Text(text = text, style = style, fontWeight = FontWeight.Bold, maxLines = 1, autoSize = shrinkToFit(style.fontSize))
        }
    }
}

/** "8/18" while an ace can count both. */
internal val BlackjackValue.text: String get() = if (low == points) points.toString() else "$low/$points"

internal fun signedChips(amount: Int): String = when {
    amount > 0 -> "+$amount"
    // The real minus is as wide as the plus
    amount < 0 -> "−${-amount}"
    else -> "±0"
}
