package org.lerchenflo.schneaggchatv3mp.games.presentation.live.jass

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.lerchenflo.schneaggchatv3mp.app.SessionCache
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentityRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.live.CardSpot
import org.lerchenflo.schneaggchatv3mp.games.domain.live.hasMessyPile
import org.lerchenflo.schneaggchatv3mp.games.domain.live.JassCard
import org.lerchenflo.schneaggchatv3mp.games.domain.live.JassMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.JassMove
import org.lerchenflo.schneaggchatv3mp.games.domain.live.JassPhase
import org.lerchenflo.schneaggchatv3mp.games.domain.live.JassTable
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveConnectionState
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveGamesRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.live.STEIGERN_MIDDLE_CARDS
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.cards.playOnlyCard
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.observePlayers

/** Jass with everyone in the lobby. The server deals and knows the rules, this only shows the table and sends the own moves. */
class JassLiveViewModel(
    private val repository: LiveGamesRepository,
    private val userIdentityRepository: UserIdentityRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(JassLiveState(ownUserId = SessionCache.requireLoggedIn()?.userId.orEmpty()))
    val state = _state.asStateFlow()

    private val jassMatch: Flow<JassMatch?> = repository.match.map { it as? JassMatch }

    init {
        repository.lobby.collectInto { copy(lobby = it) }
        jassMatch.collectInto { withMatch(it) }
        repository.observePlayers(userIdentityRepository) { match -> (match as? JassMatch).playerIds() }
            .collectInto { copy(users = it) }
        // A move sent right before the connection was lost may never have arrived
        repository.connection.filter { it == LiveConnectionState.CONNECTED }.collectInto { copy(sentStep = null) }
        repository.refusals.collectInto { copy(sentStep = null) }
        viewModelScope.launch { state.playOnlyCard(JassLiveState::onlyCard) { playCard(it) } }
    }

    fun serverNow(): Long = repository.serverNow()

    fun onAction(action: JassLiveAction) {
        when (action) {
            is JassLiveAction.OnCallClick -> move { step -> JassMove.Call(step, action.call) }
            JassLiveAction.OnPushClick -> move { step -> JassMove.Push(step) }
            is JassLiveAction.OnBidClick -> move { step -> JassMove.Bid(step, action.points) }
            JassLiveAction.OnPassClick -> move { step -> JassMove.Pass(step) }
            is JassLiveAction.OnLaidAwayCardClick -> _state.update { it.withCardTaken(action.card) }
            JassLiveAction.OnLayAwayClick -> layAway()
            is JassLiveAction.OnWishClick -> _state.update { it.copy(wishedCard = action.card) }
            JassLiveAction.OnSwapClick -> swap()
            JassLiveAction.OnCallPartnerClick -> _state.value.wishedCard?.let { card -> move { step -> JassMove.CallPartner(step, card) } }
            is JassLiveAction.OnCardClick -> onCardClick(action.card)
            is JassLiveAction.OnCardPullOut -> playCard(action.card, action.spot)
            JassLiveAction.OnSayWeisClick -> _state.update { it.copy(saysWeis = true) }
            JassLiveAction.OnComeBackClick -> viewModelScope.launch { repository.play(JassMove.ComeBack) }
            JassLiveAction.OnPlayAgainClick -> viewModelScope.launch { repository.rematch() }
            JassLiveAction.OnBackToLobbyClick -> viewModelScope.launch { repository.backToLobby() }
        }
    }

    private fun <T> Flow<T>.collectInto(change: JassLiveState.(T) -> JassLiveState) {
        viewModelScope.launch { collect { value -> _state.update { it.change(value) } } }
    }

    /**
     * Shows [newMatch]. What was picked or sent only stays as long as it still fits to it.
     * Keywords: match, table, step, turn, follow, state
     */
    private fun JassLiveState.withMatch(newMatch: JassMatch?): JassLiveState {
        val isNewRound = newMatch?.table?.round != table?.round
        return copy(
            match = newMatch,
            // Every match counts its steps from the start, so an old one would block the same step of the next match
            sentStep = sentStep.takeIf { newMatch?.table?.step == table?.step },
            selectedCard = selectedCard?.takeIf { it in newMatch?.hand?.cards.orEmpty() },
            saysWeis = saysWeis && !isNewRound,
            laidAway = laidAwayIn(newMatch?.table),
            wishedCard = wishedCard.takeIf { newMatch?.table?.phase == table?.phase },
        )
    }

    /** Starts with the cards from the middle, so the solo player only changes what they want to. */
    private fun JassLiveState.laidAwayIn(newTable: JassTable?): List<JassCard> = when {
        newTable?.phase != JassPhase.LAYING_AWAY || newTable.currentSeat != newTable.seatOf(ownUserId)?.seat -> emptyList()
        // Who takes over the solo player starts with the middle too
        table?.phase == JassPhase.LAYING_AWAY && table?.currentSeat == ownSeat?.seat -> laidAway
        else -> newTable.steigern?.middle.orEmpty()
    }

    private fun JassMatch?.playerIds(): List<String> = (this?.table?.seats ?: this?.end?.seats).orEmpty().mapNotNull { it.userId }

    /** With no space left on the table the card is lifted and waits for the one it is changed for. */
    private fun JassLiveState.withCardPutDown(card: JassCard): JassLiveState = when {
        laidAway.size < STEIGERN_MIDDLE_CARDS -> copy(laidAway = laidAway + card, selectedCard = null)
        else -> copy(selectedCard = card.takeIf { it != selectedCard })
    }

    private fun JassLiveState.withCardTaken(card: JassCard): JassLiveState {
        if (!canLayAway) return this
        val swapped = selectedCard ?: return copy(laidAway = laidAway - card)
        return copy(laidAway = laidAway.map { if (it == card) swapped else it }, selectedCard = null)
    }

    private fun layAway() {
        val cards = _state.value.laidAway
        if (cards.size == STEIGERN_MIDDLE_CARDS) move { step -> JassMove.LayAway(step, cards) }
    }

    private fun swap() {
        val state = _state.value
        val wish = state.wishedCard ?: return
        val give = state.selectedCard ?: return
        move { step -> JassMove.Swap(step, wish = wish, give = give) }
    }

    private fun onCardClick(card: JassCard) {
        val state = _state.value
        if (state.canLayAway) {
            _state.update { it.withCardPutDown(card) }
            return
        }
        if (state.canSwap) {
            _state.update { it.copy(selectedCard = card) }
            return
        }
        if (card !in state.playableCards) return
        if (state.selectedCard == card) {
            playCard(card)
        } else {
            _state.update { it.copy(selectedCard = card) }
        }
    }

    private fun playCard(card: JassCard, spot: CardSpot? = null) {
        val state = _state.value
        if (card !in state.playableCards) return
        // Stays lifted until it lies on the table
        _state.update { it.copy(selectedCard = card) }
        move { step -> JassMove.Play(step, card, state.saysWeis, spot.takeIf { state.lobby.hasMessyPile }) }
    }

    private fun move(createMove: (step: Int) -> JassMove) {
        val state = _state.value
        val step = state.table?.step ?: return
        if (!state.canMove) return
        _state.update { it.copy(sentStep = step) }
        viewModelScope.launch {
            val isSent = repository.play(createMove(step))
            if (!isSent) _state.update { it.copy(sentStep = null) }
        }
    }
}
