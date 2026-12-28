package org.lerchenflo.schneaggchatv3mp.games.presentation.live.cards

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.rememberScrollableState
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveTurnHint
import org.lerchenflo.schneaggchatv3mp.sharedUi.buttons.NormalButton
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.text
import schneaggchatv3mp.composeapp.generated.resources.live_jass_away
import schneaggchatv3mp.composeapp.generated.resources.live_jass_come_back
import schneaggchatv3mp.composeapp.generated.resources.Res
import kotlin.math.roundToInt

private val MAX_CARD_WIDTH = 68.dp

private val CARD_GAP = 3.dp

/** A full row may cover this share of a card, on the side without its sign. */
private const val MAX_COVERED = 0.22f
private const val LIFT_SHARE = 0.16f

/** Under the mouse: enough to see which card a click takes, less than one that is lifted. */
private const val HOVER_LIFT_SHARE = 0.06f

/** Of a card's height, how far the second row lies below the first; the sign at the top stays free. */
private const val ROW_STEP = 0.62f
private const val BLOCKED_SHADE = 0.45f

/** The whole hand. While some cards are [usable] the others get darker, nothing moves. */
@Composable
internal fun <T : Any> CardHand(
    cards: List<T>,
    /** A tap does something. */
    usable: Set<T>,
    /** Pulling it out of the hand plays it. */
    playable: Set<T>,
    lifted: Set<T>,
    cardRatio: Float,
    onCardClick: (T) -> Unit,
    onCardPullOut: (T) -> Unit,
    modifier: Modifier = Modifier,
    /** Null: always one row. Else more cards than this lie in two rows, and when both are full the hand scrolls sideways. */
    cardsPerRow: Int? = null,
    /** Pulled out, but a question has to be answered first. */
    asking: T? = null,
    /** [shade] from 0 to 1 takes the light off the card. */
    cardPicture: @Composable (card: T, width: Dp, shade: Float) -> Unit,
) {
    BoxWithConstraints(modifier = modifier) {
        val layout = handLayout(cards.size, visibleWidth = maxWidth, visibleHeight = maxHeight, cardRatio, cardsPerRow)
        Box(modifier = Modifier.scrollSideways(hidden = layout.width - maxWidth).width(layout.width).height(layout.height)) {
            cards.zip(layout.spots).forEach { (card, spot) ->
                key(card) {
                    HandCard(
                        card = card,
                        spot = spot,
                        isLifted = card in lifted,
                        isBlocked = usable.isNotEmpty() && card !in usable,
                        onClick = { onCardClick(card) }.takeIf { card in usable },
                        isAsking = card == asking,
                        onPullOut = { onCardPullOut(card) }.takeIf { card in playable },
                    ) { width, shade -> cardPicture(card, width, shade) }
                }
            }
        }
    }
}

/** Unlike `horizontalScroll` it doesn't cut off what sticks out at the top, or a card pulled onto the table would disappear. */
@Composable
private fun Modifier.scrollSideways(hidden: Dp): Modifier {
    if (hidden <= 0.dp) return this
    val hiddenPixels = with(LocalDensity.current) { hidden.toPx() }
    var scrolled by remember { mutableFloatStateOf(0f) }
    val visibleStart = scrolled.coerceAtMost(hiddenPixels)
    val scrollState = rememberScrollableState { delta ->
        val before = scrolled.coerceAtMost(hiddenPixels)
        scrolled = (before - delta).coerceIn(0f, hiddenPixels)
        before - scrolled
    }
    return scrollable(scrollState, Orientation.Horizontal)
        .wrapContentWidth(Alignment.Start, unbounded = true)
        .offset { IntOffset(x = -visibleStart.roundToInt(), y = 0) }
}

/** [bottom]: how far above the lower edge of the hand. */
private class CardSpot(val x: Dp, val bottom: Dp, val width: Dp)

private class HandLayout(val spots: List<CardSpot>, val width: Dp, val height: Dp)

private fun handLayout(count: Int, visibleWidth: Dp, visibleHeight: Dp, cardRatio: Float, cardsPerRow: Int?): HandLayout {
    /** For a hand that is [heightInCards] cards high. */
    fun maxCardWidth(heightInCards: Float) = minOf(MAX_CARD_WIDTH, visibleHeight / heightInCards * cardRatio)

    if (cardsPerRow == null || count <= cardsPerRow) {
        val maxCardWidth = maxCardWidth(heightInCards = 1 + LIFT_SHARE)
        return HandLayout(
            spots = rowSpots(count, visibleWidth, cardWidthOf(count, visibleWidth, maxCardWidth)),
            width = visibleWidth,
            // Always as high as the biggest card, so the table above doesn't move
            height = maxCardWidth / cardRatio * (1 + LIFT_SHARE),
        )
    }
    val upperCount = (count + 1) / 2
    val width = visibleWidth * maxOf(1f, upperCount / cardsPerRow.toFloat())
    val cardWidth = cardWidthOf(upperCount, width, maxCardWidth(heightInCards = 1 + ROW_STEP + LIFT_SHARE))
    val cardHeight = cardWidth / cardRatio
    return HandLayout(
        spots = rowSpots(upperCount, width, cardWidth, bottom = cardHeight * ROW_STEP) + rowSpots(count - upperCount, width, cardWidth),
        width = width,
        height = cardHeight * (1 + ROW_STEP + LIFT_SHARE),
    )
}

/** So that [count] cards fit into [width]; they cover each other a little when there are many. */
private fun cardWidthOf(count: Int, width: Dp, maxCardWidth: Dp): Dp =
    if (count == 0) maxCardWidth else minOf(width / (count - MAX_COVERED * (count - 1)), maxCardWidth)

/** Where every one of the [count] cards lies, in the middle of [width]. */
private fun rowSpots(count: Int, width: Dp, cardWidth: Dp, bottom: Dp = 0.dp): List<CardSpot> {
    // As far apart as the space allows
    val step = if (count <= 1) 0.dp else minOf(cardWidth + CARD_GAP, (width - cardWidth) / (count - 1))
    val firstX = (width - step * (count - 1) - cardWidth) / 2
    return List(count) { CardSpot(x = firstX + step * it, bottom = bottom, width = cardWidth) }
}

@Composable
private fun BoxScope.HandCard(
    card: Any,
    spot: CardSpot,
    isLifted: Boolean,
    isBlocked: Boolean,
    isAsking: Boolean,
    onClick: (() -> Unit)?,
    onPullOut: (() -> Unit)?,
    picture: @Composable (width: Dp, shade: Float) -> Unit,
) {
    val width by animateDpAsState(spot.width)
    val x by animateDpAsState(spot.x)
    val bottom by animateDpAsState(spot.bottom)
    val hover = remember { MutableInteractionSource() }
    val isHovered by hover.collectIsHoveredAsState()
    val lift by animateFloatAsState(
        when {
            isLifted -> LIFT_SHARE
            isHovered && onClick != null -> HOVER_LIFT_SHARE
            else -> 0f
        },
    )
    val shade by animateFloatAsState(if (isBlocked) BLOCKED_SHADE else 0f)
    Box(
        modifier = Modifier
            .align(Alignment.BottomStart)
            .offset(x = x, y = -bottom)
            // Before the layer that lifts, else the card would rise away from the mouse at its lower edge and fall back again
            .hoverable(hover)
            .then(if (onClick != null) Modifier.pointerHoverIcon(PointerIcon.Hand) else Modifier)
            .graphicsLayer { translationY = -size.height * lift }
            .pullOutOfHand(card = card, isAsking = isAsking, onPlay = onPullOut)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                enabled = onClick != null,
                onClick = { onClick?.invoke() },
            ),
    ) {
        // Darker instead of transparent, or the card below would shine through
        picture(width, shade)
    }
}

/** What to do now, above the own hand, with [other] beside it. The space stays, so nothing moves when a note comes or goes. */
@Composable
internal fun CardHandNote(isAway: Boolean, hint: String, onComeBackClick: () -> Unit, other: (@Composable () -> Unit)? = null) {
    Box(contentAlignment = Alignment.Center, modifier = Modifier.heightIn(min = 48.dp)) {
        when {
            isAway -> ComputerPlaysNote(onComeBackClick = onComeBackClick)
            else -> Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                LiveTurnHint(text = hint)
                other?.invoke()
            }
        }
    }
}

/** After missed moves nobody waits any more, but the seat stays the own one. */
@Composable
private fun ComputerPlaysNote(onComeBackClick: () -> Unit) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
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
