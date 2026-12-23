package org.lerchenflo.schneaggchatv3mp.games.presentation.live.jass

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.domain.live.JassCard
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.live_jass_give_hint
import schneaggchatv3mp.composeapp.generated.resources.live_jass_say_weis
import schneaggchatv3mp.composeapp.generated.resources.live_jass_swap_hint
import schneaggchatv3mp.composeapp.generated.resources.live_jass_tap_again
import schneaggchatv3mp.composeapp.generated.resources.live_your_turn

private val MAX_CARD_WIDTH = 68.dp

/** Of a card that can't be played now. */
private val BLOCKED_CARD_WIDTH = 28.dp
private val CARD_GAP = 3.dp

/** A full row may cover this share of a card, on the side without its sign. */
private const val MAX_COVERED = 0.22f
private const val LIFT_SHARE = 0.16f
private const val BLOCKED_SHADE = 0.45f

/** The own cards and what to do now. */
@Composable
internal fun JassHandView(
    state: JassLiveState,
    onAction: (JassLiveAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp), modifier = modifier) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.heightIn(min = 48.dp)) {
            if (state.ownWeisPoints > 0) {
                FilterChip(
                    selected = state.saysWeis,
                    onClick = { onAction(JassLiveAction.OnSayWeisChange(!state.saysWeis)) },
                    label = { Text(stringResource(Res.string.live_jass_say_weis, state.ownWeisPoints)) },
                )
            } else {
                Text(text = turnHint(state), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            }
        }
        HandCards(
            state = state,
            onCardClick = { onAction(JassLiveAction.OnCardClick(it)) },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun turnHint(state: JassLiveState): String = when {
    state.selectedCard != null && state.playableCards.isNotEmpty() -> stringResource(Res.string.live_jass_tap_again)
    state.canSwap -> stringResource(Res.string.live_jass_give_hint)
    state.canLayAway -> stringResource(Res.string.live_jass_swap_hint)
    state.isOwnTurn -> stringResource(Res.string.live_your_turn)
    else -> ""
}

/** The whole hand in one row. On the own turn the cards that can be played grow, the others shrink where they are. */
@Composable
private fun HandCards(state: JassLiveState, onCardClick: (JassCard) -> Unit, modifier: Modifier = Modifier) {
    val cards = state.ownCards
    val playable = state.usableCards
    val blocked = if (playable.isEmpty()) emptySet() else cards.toSet() - playable
    BoxWithConstraints(modifier = modifier) {
        val spots = cardSpots(cards, blocked, maxWidth)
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
                    )
                }
            }
        }
    }
}

private class CardSpot(val x: Dp, val width: Dp)

/** Where every card lies, in the middle of [width]. The cards that are not [blocked] share all the space the others leave. */
private fun cardSpots(cards: List<JassCard>, blocked: Set<JassCard>, width: Dp): List<CardSpot> {
    val free = cards.map { it !in blocked }
    val freeCount = free.count { it }
    // Only a card of the same size may lie on the edge of another one
    val isCovered = cards.indices.map { free[it] && free.getOrElse(it + 1) { false } }
    val freeSpace = width - (BLOCKED_CARD_WIDTH + CARD_GAP) * (cards.size - freeCount)
    val cardWidth = minOf(freeSpace / (freeCount - MAX_COVERED * isCovered.count { it }).coerceAtLeast(1f), MAX_CARD_WIDTH)
    // As far apart as the space allows
    val coveredStep = if (freeCount < 2) 0.dp else minOf(cardWidth + CARD_GAP, cardWidth - (cardWidth * freeCount - freeSpace) / isCovered.count { it }.coerceAtLeast(1))
    val steps = cards.indices.map { index ->
        when {
            isCovered[index] -> coveredStep
            free[index] -> cardWidth + CARD_GAP
            else -> BLOCKED_CARD_WIDTH + CARD_GAP
        }
    }
    val firstX = (width - steps.fold(-CARD_GAP, Dp::plus)) / 2
    return cards.indices.map { index ->
        CardSpot(x = steps.take(index).fold(firstX, Dp::plus), width = if (free[index]) cardWidth else BLOCKED_CARD_WIDTH)
    }
}

@Composable
private fun BoxScope.HandCard(card: JassCard, spot: CardSpot, isLifted: Boolean, isBlocked: Boolean, onClick: (() -> Unit)?) {
    val width by animateDpAsState(spot.width)
    val x by animateDpAsState(spot.x)
    val lift by animateFloatAsState(if (isLifted) LIFT_SHARE else 0f)
    val shade by animateFloatAsState(if (isBlocked) BLOCKED_SHADE else 0f)
    Box(
        modifier = Modifier
            .align(Alignment.BottomStart)
            .offset(x = x)
            .graphicsLayer { translationY = -size.height * lift }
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
