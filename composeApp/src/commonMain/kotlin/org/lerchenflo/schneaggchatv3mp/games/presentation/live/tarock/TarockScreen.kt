package org.lerchenflo.schneaggchatv3mp.games.presentation.live.tarock

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.map
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TarockCard
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TarockPhase
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TarockTable
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.cards.alignment
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.cards.CardGameLayout
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.cards.CardHand
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.cards.CardHandNote
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.cards.CardOnTable
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.cards.CardPlace
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.cards.CardTable
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.cards.LocalCardDrop
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.cards.onCardTableColor
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.CenteredProgress
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveGameTitle
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.text
import schneaggchatv3mp.composeapp.generated.resources.live_game_tarock_title
import schneaggchatv3mp.composeapp.generated.resources.live_jass_tap_again
import schneaggchatv3mp.composeapp.generated.resources.live_round_of
import schneaggchatv3mp.composeapp.generated.resources.live_tarock_talon_card
import schneaggchatv3mp.composeapp.generated.resources.live_your_turn
import schneaggchatv3mp.composeapp.generated.resources.Res

/** Beside the trick, where no seat is. */
private val TALON_CARD_SPOT = BiasAlignment(0.6f, 0.55f)
private val TALON_CARD_WIDTH = 34.dp

/** [onBackClick] asks before it leaves a running match. */
@Composable
fun TarockRoot(onBackClick: () -> Unit, viewModel: TarockViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    TarockScreen(state = state, serverNow = viewModel::serverNow, onAction = viewModel::onAction, onBackClick = onBackClick)
}

/** The table with all four players, the own hand below, and the winner at the end. */
@Composable
internal fun TarockScreen(state: TarockState, serverNow: () -> Long, onAction: (TarockAction) -> Unit, onBackClick: () -> Unit, modifier: Modifier = Modifier) {
    val table = state.table
    val end = state.match?.end
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier.fillMaxSize()) {
        LiveGameTitle(title = tarockTitle(table.takeIf { end == null }), onBackClick = onBackClick)
        when {
            end != null -> TarockLiveEnd(state = state, end = end, onAction = onAction)
            table != null -> CardGameLayout(
                turnEndsAt = table.phaseEndsAt.takeIf { table.currentSeat != null },
                lobby = state.lobby,
                serverNow = serverNow,
                isPlaying = state.ownSeat != null,
                score = { TarockScoreBar(state = state, table = table) },
                hand = { TarockHandView(state = state, onAction = onAction, modifier = it) },
                table = { TarockTableView(state = state, table = table, serverNow = serverNow, onAction = onAction, modifier = it) },
            )
            else -> CenteredProgress()
        }
    }
}

@Composable
private fun tarockTitle(table: TarockTable?): String =
    listOfNotNull(stringResource(Res.string.live_game_tarock_title), table?.let { stringResource(Res.string.live_round_of, it.round, it.rounds) }).joinToString(" · ")

/** While hands lie open, the players on both sides move down: the cards of the one at the top need the room above them. */
private fun CardPlace.alignmentAt(table: TarockTable): Alignment = when {
    table.openHands.isEmpty() -> alignment
    this == CardPlace.LEFT -> CardPlace.LOW_LEFT.alignment
    this == CardPlace.RIGHT -> CardPlace.LOW_RIGHT.alignment
    else -> alignment
}

@Composable
private fun TarockTableView(state: TarockState, table: TarockTable, serverNow: () -> Long, onAction: (TarockAction) -> Unit, modifier: Modifier = Modifier) {
    val isTrickOver = table.phase == TarockPhase.TRICK_DONE || table.phase == TarockPhase.ROUND_DONE || table.phase == TarockPhase.MATCH_DONE
    CardTable(
        trick = table.trick.map { CardOnTable(card = it.card, place = state.placeOf(it.seat), spot = it.spot) },
        round = table.round,
        winnerPlace = table.lastWinnerSeat?.takeIf { isTrickOver }?.let(state::placeOf),
        cardRatio = TAROCK_CARD_RATIO,
        cardPicture = { card, width, cardModifier -> TarockCardImage(card = card, width = width, modifier = cardModifier) },
        seats = {
            table.seats.forEach { seat ->
                TarockSeatView(state = state, table = table, seat = seat, serverNow = serverNow, modifier = Modifier.align(state.placeOf(seat.seat).alignmentAt(table)))
            }
        },
        modifier = modifier,
    ) {
        table.talonCard?.takeIf { table.phase == TarockPhase.PLAYING || table.phase == TarockPhase.TRICK_DONE }?.let { TalonCard(it, Modifier.align(TALON_CARD_SPOT)) }
        when (table.phase) {
            TarockPhase.BIDDING -> TarockBiddingPanel(state = state, table = table, onAction = onAction)
            TarockPhase.CALLING_KING -> TarockCallingPanel(state = state, table = table, onAction = onAction)
            TarockPhase.CHOOSING_TALON -> TarockTalonPanel(state = state, table = table, onAction = onAction)
            TarockPhase.LAYING_AWAY -> TarockLayAwayPanel(state = state, table = table, onAction = onAction)
            TarockPhase.ANNOUNCING -> TarockAnnouncePanel(state = state, table = table, onAction = onAction)
            TarockPhase.ROUND_DONE -> table.result?.let { TarockRoundResult(state = state, table = table, result = it) }
            TarockPhase.PLAYING, TarockPhase.TRICK_DONE, TarockPhase.MATCH_DONE -> Unit
        }
    }
}

@Composable
private fun TalonCard(card: TarockCard, modifier: Modifier = Modifier) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier) {
        TarockCardImage(card = card, width = TALON_CARD_WIDTH)
        Text(text = stringResource(Res.string.live_tarock_talon_card), style = MaterialTheme.typography.labelSmall, color = onCardTableColor)
    }
}

/** The own cards and what to do now. */
@Composable
private fun TarockHandView(state: TarockState, onAction: (TarockAction) -> Unit, modifier: Modifier = Modifier) {
    val drop = LocalCardDrop.current
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp), modifier = modifier) {
        CardHandNote(isAway = state.ownSeat?.isAway == true, hint = turnHint(state), onComeBackClick = { onAction(TarockAction.OnComeBackClick) })
        CardHand(
            cards = state.ownCards,
            usable = state.usableCards,
            playable = state.playableCards,
            lifted = setOfNotNull(state.selectedCard),
            cardRatio = TAROCK_CARD_RATIO,
            onCardClick = { onAction(TarockAction.OnCardClick(it)) },
            onCardPullOut = { onAction(TarockAction.OnCardPullOut(it, drop.spotOnTable())) },
            modifier = Modifier.fillMaxWidth(),
        ) { card, width, shade -> TarockCardImage(card = card, width = width, shade = shade) }
    }
}

/** What to do now, empty while the others play. */
@Composable
private fun turnHint(state: TarockState): String = when {
    state.selectedCard != null && state.playableCards.isNotEmpty() -> stringResource(Res.string.live_jass_tap_again)
    state.canMove -> stringResource(Res.string.live_your_turn)
    else -> ""
}

@Preview
@Composable
private fun TarockScreenPreview() {
    SchneaggchatTheme { TarockScreen(state = previewTarockState(), serverNow = { 0L }, onAction = {}, onBackClick = {}) }
}

@Preview
@Composable
private fun TarockBiddingPreview() {
    SchneaggchatTheme { TarockScreen(state = previewTarockState(TarockPhase.BIDDING), serverNow = { 0L }, onAction = {}, onBackClick = {}) }
}

@Preview(widthDp = 1600, heightDp = 1000)
@Composable
private fun TarockDesktopPreview() {
    SchneaggchatTheme { TarockScreen(state = previewTarockState(TarockPhase.BIDDING), serverNow = { 0L }, onAction = {}, onBackClick = {}) }
}
