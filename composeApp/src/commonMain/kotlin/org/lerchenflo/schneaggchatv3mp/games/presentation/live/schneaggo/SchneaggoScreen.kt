package org.lerchenflo.schneaggchatv3mp.games.presentation.live.schneaggo

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveGameId
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SchneaggoCard
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SchneaggoColor
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SchneaggoEnd
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SchneaggoEventKind
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SchneaggoKind
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SchneaggoPhase
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SchneaggoTable
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.cards.CardGameLayout
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.cards.CardHand
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.cards.CardHandNote
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.cards.LocalCardDrop
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.CenteredProgress
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveEndLine
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveGameTitle
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveMatchEnd
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.hud.Vibration
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.hud.rememberVibrator
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.text
import schneaggchatv3mp.composeapp.generated.resources.live_game_schneaggo_title
import schneaggchatv3mp.composeapp.generated.resources.live_jass_tap_again
import schneaggchatv3mp.composeapp.generated.resources.live_points
import schneaggchatv3mp.composeapp.generated.resources.live_schneaggo_add_or_draw
import schneaggchatv3mp.composeapp.generated.resources.live_schneaggo_play_or_keep
import schneaggchatv3mp.composeapp.generated.resources.live_schneaggo_throw_in_now
import schneaggchatv3mp.composeapp.generated.resources.live_round_of
import schneaggchatv3mp.composeapp.generated.resources.live_your_turn
import schneaggchatv3mp.composeapp.generated.resources.Res

/** From here on a second row, so the cards stay big enough to tap. */
private const val CARDS_PER_ROW = 10

/** [onBackClick] asks before it leaves a running match. */
@Composable
fun SchneaggoRoot(onBackClick: () -> Unit, viewModel: SchneaggoViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    SchneaggoScreen(state = state, serverNow = viewModel::serverNow, onAction = viewModel::onAction, onBackClick = onBackClick)
}

/** Everybody in a row, the piles in the middle, the own hand below, and the winner at the end. */
@Composable
internal fun SchneaggoScreen(state: SchneaggoState, serverNow: () -> Long, onAction: (SchneaggoAction) -> Unit, onBackClick: () -> Unit, modifier: Modifier = Modifier) {
    val table = state.table
    val end = state.match?.end
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier.fillMaxSize()) {
        LiveGameTitle(title = schneaggoTitle(table.takeIf { end == null }), onBackClick = onBackClick)
        when {
            end != null -> SchneaggoEndView(state = state, end = end, onAction = onAction)
            table != null -> {
                VibrateWhenCaught(state = state, table = table)
                CardGameLayout(
                    turnEndsAt = table.phaseEndsAt.takeIf { table.currentSeat != null },
                    lobby = state.lobby,
                    serverNow = serverNow,
                    isPlaying = state.ownSeat != null,
                    score = { SchneaggoPlayerRow(state = state, table = table, modifier = Modifier.padding(horizontal = 16.dp)) },
                    hand = { SchneaggoHandView(state = state, table = table, onAction = onAction, modifier = it) },
                    table = { SchneaggoTableWithChoices(state = state, table = table, onAction = onAction, modifier = it) },
                )
            }
            else -> CenteredProgress()
        }
    }
}

@Composable
private fun schneaggoTitle(table: SchneaggoTable?): String = listOfNotNull(
    stringResource(Res.string.live_game_schneaggo_title),
    table?.takeIf { it.rounds > 1 }?.let { stringResource(Res.string.live_round_of, it.round, it.rounds) },
).joinToString(" · ")

@Composable
private fun VibrateWhenCaught(state: SchneaggoState, table: SchneaggoTable) {
    val vibrator = rememberVibrator()
    val event = table.lastEvent
    val isCaught = event?.kind == SchneaggoEventKind.CAUGHT && event.targetSeat == state.ownSeat?.seat
    LaunchedEffect(table.step, event) {
        if (isCaught) vibrator.play(Vibration.PUSH)
    }
}

@Composable
private fun SchneaggoTableWithChoices(state: SchneaggoState, table: SchneaggoTable, onAction: (SchneaggoAction) -> Unit, modifier: Modifier = Modifier) {
    val pick = state.pick
    SchneaggoTableView(state = state, table = table, onDrawClick = { onAction(SchneaggoAction.OnDrawClick) }, modifier = modifier) {
        when {
            table.phase == SchneaggoPhase.ROUND_DONE -> SchneaggoRoundResult(state = state, table = table)
            pick != null -> SchneaggoPickPanel(state = state, table = table, pick = pick, onAction = onAction)
        }
        SchneaggoQuickButtons(state = state, table = table, onAction = onAction, modifier = Modifier.align(Alignment.BottomCenter))
    }
}

/** The own cards and what to do now. */
@Composable
private fun SchneaggoHandView(state: SchneaggoState, table: SchneaggoTable, onAction: (SchneaggoAction) -> Unit, modifier: Modifier = Modifier) {
    val drop = LocalCardDrop.current
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp), modifier = modifier) {
        CardHandNote(isAway = state.ownSeat?.isAway == true, hint = turnHint(state, table), onComeBackClick = { onAction(SchneaggoAction.OnComeBackClick) })
        CardHand(
            cards = state.ownCards,
            usable = state.usableCards,
            playable = state.usableCards,
            lifted = setOfNotNull(state.selectedCard),
            cardRatio = SCHNEAGGO_CARD_RATIO,
            onCardClick = { onAction(SchneaggoAction.OnCardClick(it)) },
            onCardPullOut = { onAction(SchneaggoAction.OnCardPullOut(it, drop.spotOnTable())) },
            cardsPerRow = CARDS_PER_ROW,
            asking = state.pick?.card,
            modifier = Modifier.fillMaxWidth(),
        ) { card, width, shade -> SchneaggoCardFace(card = card, width = width, shade = shade) }
    }
}

/** What to do now, empty while the others play. */
@Composable
private fun turnHint(state: SchneaggoState, table: SchneaggoTable): String = when {
    state.selectedCard != null && state.selectedCard in state.usableCards -> stringResource(Res.string.live_jass_tap_again)
    state.isOwnTurn && table.drawSum > 0 && state.playableCards.isNotEmpty() -> stringResource(Res.string.live_schneaggo_add_or_draw, table.drawSum)
    state.isOwnTurn && state.options?.canPass == true -> stringResource(Res.string.live_schneaggo_play_or_keep)
    state.isOwnTurn -> stringResource(Res.string.live_your_turn)
    state.throwableCards.isNotEmpty() -> stringResource(Res.string.live_schneaggo_throw_in_now)
    else -> ""
}

@Composable
private fun SchneaggoEndView(state: SchneaggoState, end: SchneaggoEnd, onAction: (SchneaggoAction) -> Unit) {
    LiveMatchEnd(
        gameId = LiveGameId.SCHNEAGGO_LIVE,
        lines = end.standings.map { standing ->
            val user = state.users[standing.userId]
            LiveEndLine(
                place = standing.place,
                user = user,
                name = user?.name.text(),
                isOwn = standing.userId == state.ownUserId,
                score = pluralStringResource(Res.plurals.live_points, standing.points, standing.points),
            )
        },
        winnerNames = end.winnerIds.map { state.users[it]?.name.text() },
        isOwnWin = state.ownUserId in end.winnerIds,
        lobby = state.lobby,
        ownUserId = state.ownUserId,
        users = state.users,
        onPlayAgainClick = { onAction(SchneaggoAction.OnPlayAgainClick) },
        onBackToLobbyClick = { onAction(SchneaggoAction.OnBackToLobbyClick) },
    )
}

@Preview
@Composable
private fun SchneaggoScreenPreview() = SchneaggoPreview(previewSchneaggoState())

@Preview
@Composable
private fun SchneaggoBigHandPreview() = SchneaggoPreview(previewSchneaggoState(ownCardCount = 30, drawSum = 6))

@Preview
@Composable
private fun SchneaggoLastCardPreview() = SchneaggoPreview(previewSchneaggoState(ownCardCount = 2))

@Preview
@Composable
private fun SchneaggoRoundDonePreview() = SchneaggoPreview(previewSchneaggoState(phase = SchneaggoPhase.ROUND_DONE))

@Preview
@Composable
private fun SchneaggoPickColorPreview() = SchneaggoPreview(previewSchneaggoState().picking(color = null))

@Preview
@Composable
private fun SchneaggoPickPlayerPreview() = SchneaggoPreview(previewSchneaggoState().picking(color = SchneaggoColor.GREEN))

@Preview
@Composable
private fun SchneaggoEndPreview() = previewSchneaggoState().let { SchneaggoPreview(it.copy(match = it.match?.copy(end = previewSchneaggoEnd))) }

@Composable
private fun SchneaggoPreview(state: SchneaggoState) {
    SchneaggchatTheme { SchneaggoScreen(state = state, serverNow = { 0L }, onAction = {}, onBackClick = {}) }
}

private fun SchneaggoState.picking(color: SchneaggoColor?): SchneaggoState {
    val jump = SchneaggoCard(id = 99, color = null, kind = SchneaggoKind.JUMP, number = null)
    return copy(match = match?.copy(hand = match.hand?.copy(playable = setOf(jump))), startedPick = SchneaggoPick(jump, color))
}
