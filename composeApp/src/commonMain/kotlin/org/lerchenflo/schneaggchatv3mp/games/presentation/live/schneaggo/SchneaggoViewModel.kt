package org.lerchenflo.schneaggchatv3mp.games.presentation.live.schneaggo

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.lerchenflo.schneaggchatv3mp.app.SessionCache
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentityRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.live.CardSpot
import org.lerchenflo.schneaggchatv3mp.games.domain.live.hasMessyPile
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveConnectionState
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveGamesRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SchneaggoCard
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SchneaggoColor
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SchneaggoMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SchneaggoMove
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.cards.playOnlyCard
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.observePlayers

/** Schneaggo with everyone in the lobby. The server deals and knows the rules, this only shows the table and sends the own moves. */
class SchneaggoViewModel(
    private val repository: LiveGamesRepository,
    userIdentityRepository: UserIdentityRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(SchneaggoState(ownUserId = SessionCache.requireLoggedIn()?.userId.orEmpty()))
    val state = _state.asStateFlow()

    init {
        repository.lobby.collectInto { copy(lobby = it) }
        repository.match.map { it as? SchneaggoMatch }.collectInto { withMatch(it) }
        repository.observePlayers(userIdentityRepository) { match -> (match as? SchneaggoMatch).playerIds() }
            .collectInto { copy(users = it) }
        // A move sent right before the connection was lost may never have arrived
        repository.connection.filter { it == LiveConnectionState.CONNECTED }.collectInto { copy(sentStep = null) }
        repository.refusals.collectInto { copy(sentStep = null) }
        viewModelScope.launch { state.playOnlyCard(SchneaggoState::lastCard) { useCard(it) } }
    }

    fun serverNow(): Long = repository.serverNow()

    fun onAction(action: SchneaggoAction) {
        val state = _state.value
        when (action) {
            is SchneaggoAction.OnCardClick -> onCardClick(action.card)
            is SchneaggoAction.OnCardPullOut -> useCard(action.card, action.spot.takeIf { state.lobby.hasMessyPile })
            is SchneaggoAction.OnColorClick -> onColorClick(action.color)
            is SchneaggoAction.OnTargetClick -> state.pick?.let { play(it.card, it.color, targetSeat = action.seat, spot = it.spot) }
            SchneaggoAction.OnCancelPickClick -> _state.update { it.copy(startedPick = null, selectedCard = null) }
            SchneaggoAction.OnDrawClick -> if (state.options?.canDraw == true) move { step -> SchneaggoMove.Draw(step) }
            SchneaggoAction.OnPassClick -> if (state.options?.canPass == true) move { step -> SchneaggoMove.Pass(step) }
            SchneaggoAction.OnCallClick -> send(SchneaggoMove.Call)
            is SchneaggoAction.OnCatchClick -> send(SchneaggoMove.Catch(action.seat))
            SchneaggoAction.OnComeBackClick -> send(SchneaggoMove.ComeBack)
            SchneaggoAction.OnPlayAgainClick -> viewModelScope.launch { repository.rematch() }
            SchneaggoAction.OnBackToLobbyClick -> viewModelScope.launch { repository.backToLobby() }
        }
    }

    private fun <T> Flow<T>.collectInto(change: SchneaggoState.(T) -> SchneaggoState) {
        viewModelScope.launch { collect { value -> _state.update { it.change(value) } } }
    }

    /**
     * Shows [newMatch]. What was picked or sent only stays as long as it still fits to it.
     * Keywords: match, table, step, turn, follow, state
     */
    private fun SchneaggoState.withMatch(newMatch: SchneaggoMatch?): SchneaggoState {
        val cards = newMatch?.hand?.cards.orEmpty()
        return copy(
            match = newMatch,
            // Every match counts its steps from the start, so an old one would block the same step of the next match
            sentStep = sentStep.takeIf { newMatch?.table?.step == table?.step },
            selectedCard = selectedCard?.takeIf { it in cards },
            startedPick = startedPick?.takeIf { it.card in cards },
        )
    }

    private fun SchneaggoMatch?.playerIds(): List<String> =
        this?.table?.seats?.map { it.userId } ?: this?.end?.standings.orEmpty().map { it.userId }

    private fun onCardClick(card: SchneaggoCard) {
        val state = _state.value
        when {
            card !in state.usableCards -> Unit
            state.selectedCard == card -> useCard(card)
            else -> _state.update { it.copy(selectedCard = card, startedPick = null) }
        }
    }

    private fun useCard(card: SchneaggoCard, spot: CardSpot? = null) {
        val state = _state.value
        // Stays lifted until it lies on the table
        if (card in state.usableCards) _state.update { it.copy(selectedCard = card) }
        when (card) {
            in state.playableCards -> if (card.needsColor) _state.update { it.copy(startedPick = SchneaggoPick(card, spot = spot)) } else play(card, spot = spot)
            in state.throwableCards -> move { step -> SchneaggoMove.ThrowIn(step, card, spot) }
        }
    }

    private fun onColorClick(color: SchneaggoColor) {
        val pick = _state.value.pick ?: return
        if (pick.card.needsTarget) _state.update { it.copy(startedPick = pick.copy(color = color)) } else play(pick.card, color, spot = pick.spot)
    }

    private fun play(card: SchneaggoCard, color: SchneaggoColor? = null, targetSeat: Int? = null, spot: CardSpot? = null) =
        move { step -> SchneaggoMove.Play(step, card, color, targetSeat, spot) }

    private fun move(createMove: (step: Int) -> SchneaggoMove) {
        val step = _state.value.options?.step ?: return
        _state.update { it.copy(sentStep = step, startedPick = null) }
        viewModelScope.launch {
            val isSent = repository.play(createMove(step))
            if (!isSent) _state.update { it.copy(sentStep = null) }
        }
    }

    private fun send(move: SchneaggoMove) {
        viewModelScope.launch { repository.play(move) }
    }
}
