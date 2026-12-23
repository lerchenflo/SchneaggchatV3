package org.lerchenflo.schneaggchatv3mp.games.presentation.live.jass

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.domain.live.JassCard
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.live_jass_say_weis
import schneaggchatv3mp.composeapp.generated.resources.live_jass_tap_again
import schneaggchatv3mp.composeapp.generated.resources.live_your_turn

private val MAX_CARD_WIDTH = 84.dp
private const val CARD_SHARE_OF_WIDTH = 0.24f

/** Cards never lie further apart than this share of their width. */
private const val MAX_CARD_STEP = 0.8f
private const val LIFT_SHARE = 0.22f
private const val DEGREES_PER_CARD = 1.5f
private const val DROP_PER_CARD = 0.009f
private const val BLOCKED_SHADE = 0.45f

/** The own cards and what to do now. */
@Composable
internal fun JassHandView(state: JassLiveState, onAction: (JassLiveAction) -> Unit, modifier: Modifier = Modifier) {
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
        CardFan(state = state, onCardClick = { onAction(JassLiveAction.OnCardClick(it)) }, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun turnHint(state: JassLiveState): String = when {
    state.selectedCard != null && state.playableCards.isNotEmpty() -> stringResource(Res.string.live_jass_tap_again)
    state.isOwnTurn -> stringResource(Res.string.live_your_turn)
    else -> ""
}

/** All cards side by side as in a hand, overlapping as much as the width needs. */
@Composable
private fun CardFan(state: JassLiveState, onCardClick: (JassCard) -> Unit, modifier: Modifier = Modifier) {
    val cards = state.ownCards
    val playable = state.playableCards
    BoxWithConstraints(modifier = modifier) {
        val cardWidth = minOf(maxWidth * CARD_SHARE_OF_WIDTH, MAX_CARD_WIDTH)
        val gaps = (cards.size - 1).coerceAtLeast(1)
        val step = minOf((maxWidth - cardWidth) / gaps, cardWidth * MAX_CARD_STEP)
        val firstX = (maxWidth - cardWidth - step * (cards.size - 1)) / 2
        val cardHeight = cardWidth / JASS_CARD_RATIO
        Box(modifier = Modifier.fillMaxWidth().height(cardHeight * (1.1f + LIFT_SHARE)), contentAlignment = Alignment.BottomStart) {
            cards.forEachIndexed { index, card ->
                key(card) {
                    HandCard(
                        card = card,
                        width = cardWidth,
                        x = firstX + step * index,
                        fromMiddle = index - (cards.size - 1) / 2f,
                        isLifted = card == state.selectedCard,
                        // Only on the own turn some cards are out of question
                        isBlocked = playable.isNotEmpty() && card !in playable,
                        onClick = { onCardClick(card) }.takeIf { card in playable },
                    )
                }
            }
        }
    }
}

@Composable
private fun HandCard(card: JassCard, width: Dp, x: Dp, fromMiddle: Float, isLifted: Boolean, isBlocked: Boolean, onClick: (() -> Unit)?) {
    val animatedX by animateDpAsState(x)
    val lift by animateFloatAsState(if (isLifted) LIFT_SHARE else 0f)
    val shade by animateFloatAsState(if (isBlocked) BLOCKED_SHADE else 0f)
    Box(
        modifier = Modifier
            .offset(x = animatedX)
            .graphicsLayer {
                transformOrigin = TransformOrigin(0.5f, 1f)
                rotationZ = fromMiddle * DEGREES_PER_CARD
                translationY = size.height * (fromMiddle * fromMiddle * DROP_PER_CARD - lift)
            }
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
