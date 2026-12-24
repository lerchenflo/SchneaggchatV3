package org.lerchenflo.schneaggchatv3mp.games.presentation.live.cards

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveTurnHint
import org.lerchenflo.schneaggchatv3mp.sharedUi.buttons.NormalButton
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.text
import schneaggchatv3mp.composeapp.generated.resources.live_jass_away
import schneaggchatv3mp.composeapp.generated.resources.live_jass_come_back
import schneaggchatv3mp.composeapp.generated.resources.Res

private val MAX_CARD_WIDTH = 68.dp

private val CARD_GAP = 3.dp

/** A full row may cover this share of a card, on the side without its sign. */
private const val MAX_COVERED = 0.22f
private const val LIFT_SHARE = 0.16f

/** Of a card's height, how far the second row lies below the first; the sign at the top stays free. */
private const val ROW_STEP = 0.62f
private const val BLOCKED_SHADE = 0.45f

/** Share of its height a card has to be pulled up to be played. */
private const val SWIPE_SHARE = 0.4f

/** Per second. A quick throw counts over a shorter way too. */
private val SWIPE_SPEED = 600.dp
private const val WAIT_FOR_TABLE_MILLIS = 1_000L

/** The whole hand. While some cards are [usable] the others get darker, nothing moves. */
@Composable
internal fun <T : Any> CardHand(
    cards: List<T>,
    /** A tap does something. */
    usable: Set<T>,
    /** Pulling it up plays it. */
    playable: Set<T>,
    lifted: Set<T>,
    cardRatio: Float,
    onCardClick: (T) -> Unit,
    onCardSwipeUp: (T) -> Unit,
    modifier: Modifier = Modifier,
    /** Null: always one row. Else more cards than this lie in two rows, and when both are full the hand scrolls sideways. */
    cardsPerRow: Int? = null,
    /** [shade] from 0 to 1 takes the light off the card. */
    cardPicture: @Composable (card: T, width: Dp, shade: Float) -> Unit,
) {
    BoxWithConstraints(modifier = modifier) {
        val layout = handLayout(cards.size, maxWidth, cardRatio, cardsPerRow)
        val scroll = if (layout.width > maxWidth) Modifier.horizontalScroll(rememberScrollState()) else Modifier
        Box(modifier = scroll.width(layout.width).height(layout.height)) {
            cards.zip(layout.spots).forEach { (card, spot) ->
                key(card) {
                    HandCard(
                        spot = spot,
                        cardRatio = cardRatio,
                        isLifted = card in lifted,
                        isBlocked = usable.isNotEmpty() && card !in usable,
                        onClick = { onCardClick(card) }.takeIf { card in usable },
                        onSwipeUp = { onCardSwipeUp(card) }.takeIf { card in playable },
                    ) { width, shade -> cardPicture(card, width, shade) }
                }
            }
        }
    }
}

/** [bottom]: how far above the lower edge of the hand. */
private class CardSpot(val x: Dp, val bottom: Dp, val width: Dp)

private class HandLayout(val spots: List<CardSpot>, val width: Dp, val height: Dp)

private fun handLayout(count: Int, visibleWidth: Dp, cardRatio: Float, cardsPerRow: Int?): HandLayout {
    if (cardsPerRow == null || count <= cardsPerRow) {
        return HandLayout(
            spots = rowSpots(count, visibleWidth, cardWidthOf(count, visibleWidth)),
            width = visibleWidth,
            // Always as high as the biggest card, so the table above doesn't move
            height = MAX_CARD_WIDTH / cardRatio * (1 + LIFT_SHARE),
        )
    }
    val upperCount = (count + 1) / 2
    val width = visibleWidth * maxOf(1f, upperCount / cardsPerRow.toFloat())
    val cardWidth = cardWidthOf(upperCount, width)
    val cardHeight = cardWidth / cardRatio
    return HandLayout(
        spots = rowSpots(upperCount, width, cardWidth, bottom = cardHeight * ROW_STEP) + rowSpots(count - upperCount, width, cardWidth),
        width = width,
        height = cardHeight * (1 + ROW_STEP + LIFT_SHARE),
    )
}

/** So that [count] cards fit into [width]; they cover each other a little when there are many. */
private fun cardWidthOf(count: Int, width: Dp): Dp =
    if (count == 0) MAX_CARD_WIDTH else minOf(width / (count - MAX_COVERED * (count - 1)), MAX_CARD_WIDTH)

/** Where every one of the [count] cards lies, in the middle of [width]. */
private fun rowSpots(count: Int, width: Dp, cardWidth: Dp, bottom: Dp = 0.dp): List<CardSpot> {
    // As far apart as the space allows
    val step = if (count <= 1) 0.dp else minOf(cardWidth + CARD_GAP, (width - cardWidth) / (count - 1))
    val firstX = (width - step * (count - 1) - cardWidth) / 2
    return List(count) { CardSpot(x = firstX + step * it, bottom = bottom, width = cardWidth) }
}

@Composable
private fun BoxScope.HandCard(
    spot: CardSpot,
    cardRatio: Float,
    isLifted: Boolean,
    isBlocked: Boolean,
    onClick: (() -> Unit)?,
    onSwipeUp: (() -> Unit)?,
    picture: @Composable (width: Dp, shade: Float) -> Unit,
) {
    val width by animateDpAsState(spot.width)
    val x by animateDpAsState(spot.x)
    val bottom by animateDpAsState(spot.bottom)
    val lift by animateFloatAsState(if (isLifted) LIFT_SHARE else 0f)
    val shade by animateFloatAsState(if (isBlocked) BLOCKED_SHADE else 0f)
    val pulledUp = remember { Animatable(0f) }
    Box(
        modifier = Modifier
            .align(Alignment.BottomStart)
            .offset(x = x, y = -bottom)
            .graphicsLayer { translationY = -size.height * lift - pulledUp.value }
            .swipeUp(pulledUp, distance = width / cardRatio * SWIPE_SHARE, onSwipeUp = onSwipeUp)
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

/** The card follows the finger by [pulledUp] pixels; let go after [distance] or thrown upwards it counts, else it falls back. */
@Composable
private fun Modifier.swipeUp(pulledUp: Animatable<Float, AnimationVector1D>, distance: Dp, onSwipeUp: (() -> Unit)?): Modifier {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    return draggable(
        orientation = Orientation.Vertical,
        enabled = onSwipeUp != null,
        state = rememberDraggableState { delta -> scope.launch { pulledUp.snapTo((pulledUp.value - delta).coerceAtLeast(0f)) } },
        onDragStopped = { velocity ->
            val isSwipe = with(density) { pulledUp.value >= distance.toPx() || velocity <= -SWIPE_SPEED.toPx() }
            if (isSwipe) onSwipeUp?.invoke()
            // Not in the scope of the drag: that one is cancelled when the turn ends, and the card would hang in the air
            scope.launch {
                // Then the card has left the hand, unless the move was refused
                if (isSwipe) delay(WAIT_FOR_TABLE_MILLIS)
                pulledUp.animateTo(0f)
            }
        },
    )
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
