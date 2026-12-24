package org.lerchenflo.schneaggchatv3mp.games.presentation.live.jass

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.cards.CardHand
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.cards.CardHandNote
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.cards.LocalCardDrop
import org.lerchenflo.schneaggchatv3mp.sharedUi.buttons.NormalButton
import schneaggchatv3mp.composeapp.generated.resources.live_jass_give_hint
import schneaggchatv3mp.composeapp.generated.resources.live_jass_say_weis
import schneaggchatv3mp.composeapp.generated.resources.live_jass_swap_hint
import schneaggchatv3mp.composeapp.generated.resources.live_jass_tap_again
import schneaggchatv3mp.composeapp.generated.resources.live_jass_weis_points
import schneaggchatv3mp.composeapp.generated.resources.live_your_turn
import schneaggchatv3mp.composeapp.generated.resources.Res

/** The own cards and what to do now. */
@Composable
internal fun JassHandView(
    state: JassLiveState,
    onAction: (JassLiveAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val drop = LocalCardDrop.current
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp), modifier = modifier) {
        CardHandNote(
            isAway = state.ownSeat?.isAway == true,
            hint = turnHint(state),
            onComeBackClick = { onAction(JassLiveAction.OnComeBackClick) },
            other = if (state.ownWeisPoints > 0) {
                { SayWeis(state = state, onAction = onAction) }
            } else {
                null
            },
        )
        CardHand(
            cards = state.ownCards,
            usable = state.usableCards,
            playable = state.playableCards,
            lifted = setOfNotNull(state.selectedCard),
            cardRatio = JASS_CARD_RATIO,
            onCardClick = { onAction(JassLiveAction.OnCardClick(it)) },
            onCardPullOut = { onAction(JassLiveAction.OnCardPullOut(it, drop.spotOnTable())) },
            modifier = Modifier.fillMaxWidth(),
        ) { card, width, shade -> JassCardImage(card = card, width = width, shade = shade) }
    }
}

/** A button until it is said, then only the points. */
@Composable
private fun SayWeis(state: JassLiveState, onAction: (JassLiveAction) -> Unit) {
    if (state.saysWeis) {
        Text(
            text = stringResource(Res.string.live_jass_weis_points, state.ownWeisPoints),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
    } else {
        NormalButton(text = stringResource(Res.string.live_jass_say_weis, state.ownWeisPoints), onClick = { onAction(JassLiveAction.OnSayWeisClick) })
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
