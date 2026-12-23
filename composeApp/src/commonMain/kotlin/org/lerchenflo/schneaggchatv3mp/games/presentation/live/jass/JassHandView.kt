package org.lerchenflo.schneaggchatv3mp.games.presentation.live.jass

import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LivePopupNote
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.domain.live.JassCard
import org.lerchenflo.schneaggchatv3mp.sharedUi.buttons.NormalButton
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.live_jass_away
import schneaggchatv3mp.composeapp.generated.resources.live_jass_come_back
import schneaggchatv3mp.composeapp.generated.resources.live_jass_give_hint
import schneaggchatv3mp.composeapp.generated.resources.live_jass_say_weis
import schneaggchatv3mp.composeapp.generated.resources.live_jass_swap_hint
import schneaggchatv3mp.composeapp.generated.resources.live_jass_tap_again
import schneaggchatv3mp.composeapp.generated.resources.live_your_turn

private val MAX_CARD_WIDTH = 68.dp

private val CARD_GAP = 3.dp

/** A full row may cover this share of a card, on the side without its sign. */
private const val MAX_COVERED = 0.22f
private const val LIFT_SHARE = 0.16f
private const val BLOCKED_SHADE = 0.45f

/** Share of its height a card has to be pulled up to be played. */
private const val SWIPE_SHARE = 0.4f

/** Per second. A quick throw counts over a shorter way too. */
private val SWIPE_SPEED = 600.dp
private const val WAIT_FOR_TABLE_MILLIS = 1_000L

/** The own cards and what to do now. The space above them stays, so nothing moves when a note comes or goes. */
@Composable
internal fun JassHandView(
    state: JassLiveState,
    onAction: (JassLiveAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp), modifier = modifier) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.heightIn(min = 48.dp)) {
            if (state.ownSeat?.isAway == true) {
                ComputerPlaysNote(onComeBackClick = { onAction(JassLiveAction.OnComeBackClick) })
            } else if (state.ownWeisPoints > 0) {
                FilterChip(
                    selected = state.saysWeis,
                    onClick = { onAction(JassLiveAction.OnSayWeisChange(!state.saysWeis)) },
                    label = { Text(stringResource(Res.string.live_jass_say_weis, state.ownWeisPoints)) },
                )
            } else {
                LivePopupNote(text = turnHint(state))
            }
        }
        HandCards(
            state = state,
            onCardClick = { onAction(JassLiveAction.OnCardClick(it)) },
            onCardSwipeUp = { onAction(JassLiveAction.OnCardSwipeUp(it)) },
            modifier = Modifier.fillMaxWidth(),
        )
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

/** What to do now, empty while the others play. */
@Composable
private fun turnHint(state: JassLiveState): String = when {
    state.selectedCard != null && state.playableCards.isNotEmpty() -> stringResource(Res.string.live_jass_tap_again)
    state.canSwap -> stringResource(Res.string.live_jass_give_hint)
    state.canLayAway -> stringResource(Res.string.live_jass_swap_hint)
    state.canMove -> stringResource(Res.string.live_your_turn)
    else -> ""
}

/** The whole hand in one row. On the own turn the cards that can't be played get darker, nothing moves. */
@Composable
private fun HandCards(
    state: JassLiveState,
    onCardClick: (JassCard) -> Unit,
    onCardSwipeUp: (JassCard) -> Unit,
    modifier: Modifier = Modifier,
) {
    val cards = state.ownCards
    val playable = state.usableCards
    val blocked = if (playable.isEmpty()) emptySet() else cards.toSet() - playable
    BoxWithConstraints(modifier = modifier) {
        val spots = cardSpots(cards.size, maxWidth)
        // Always as high as the biggest card, so the table above doesn't move
        Box(modifier = Modifier.fillMaxWidth().height(MAX_CARD_WIDTH / JASS_CARD_RATIO * (1 + LIFT_SHARE))) {
            cards.zip(spots).forEach { (card, spot) ->
                key(card) {
                    HandCard(
                        card = card,
                        spot = spot,
                        isLifted = card == state.selectedCard,
                        isBlocked = card in blocked,
                        onClick = { onCardClick(card) }.takeIf { card in playable },
                        onSwipeUp = { onCardSwipeUp(card) }.takeIf { card in state.playableCards },
                    )
                }
            }
        }
    }
}

private class CardSpot(val x: Dp, val width: Dp)

/** Where every one of the [count] cards lies, in the middle of [width]; they cover each other a little when there are many. */
private fun cardSpots(count: Int, width: Dp): List<CardSpot> {
    if (count == 0) return emptyList()
    val cardWidth = minOf(width / (count - MAX_COVERED * (count - 1)), MAX_CARD_WIDTH)
    // As far apart as the space allows
    val step = if (count == 1) 0.dp else minOf(cardWidth + CARD_GAP, (width - cardWidth) / (count - 1))
    val firstX = (width - step * (count - 1) - cardWidth) / 2
    return List(count) { CardSpot(x = firstX + step * it, width = cardWidth) }
}

@Composable
private fun BoxScope.HandCard(
    card: JassCard,
    spot: CardSpot,
    isLifted: Boolean,
    isBlocked: Boolean,
    onClick: (() -> Unit)?,
    onSwipeUp: (() -> Unit)?,
) {
    val width by animateDpAsState(spot.width)
    val x by animateDpAsState(spot.x)
    val lift by animateFloatAsState(if (isLifted) LIFT_SHARE else 0f)
    val shade by animateFloatAsState(if (isBlocked) BLOCKED_SHADE else 0f)
    val pulledUp = remember { Animatable(0f) }
    Box(
        modifier = Modifier
            .align(Alignment.BottomStart)
            .offset(x = x)
            .graphicsLayer { translationY = -size.height * lift - pulledUp.value }
            .swipeUp(pulledUp, distance = width / JASS_CARD_RATIO * SWIPE_SHARE, onSwipeUp = onSwipeUp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                enabled = onClick != null,
                onClick = { onClick?.invoke() },
            ),
    ) {
        // Darker instead of transparent, or the card below would shine through
        JassCardImage(card = card, width = width, shade = shade)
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
            if (isSwipe) {
                onSwipeUp?.invoke()
                // Then the card has left the hand, unless the move was refused
                delay(WAIT_FOR_TABLE_MILLIS)
            }
            pulledUp.animateTo(0f)
        },
    )
}

@Preview
@Composable
private fun JassHandViewPreview() {
    SchneaggchatTheme { JassHandView(state = previewJassState(), onAction = {}) }
}

@Preview
@Composable
private fun JassHandViewLeadingPreview() {
    val state = previewJassState()
    val hand = state.hand ?: return
    val leading = state.copy(match = state.match?.copy(hand = hand.copy(playable = hand.cards.toSet())), selectedCard = null)
    SchneaggchatTheme { JassHandView(state = leading, onAction = {}) }
}
