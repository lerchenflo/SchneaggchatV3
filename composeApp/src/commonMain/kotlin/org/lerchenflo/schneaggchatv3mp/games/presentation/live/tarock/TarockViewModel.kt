package org.lerchenflo.schneaggchatv3mp.games.presentation.live.tarock

import androidx.compose.foundation.layout.size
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
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TarockCard
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TarockMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TarockMove
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TarockTarget
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.cards.playOnlyCard
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.observePlayers

/** Tarock with everyone in the lobby. The server deals and knows the rules, this only shows the table and sends the own moves. */
class TarockViewModel(
    private val repository: LiveGamesRepository,
    userIdentityRepository: UserIdentityRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(TarockState(ownUserId = SessionCache.requireLoggedIn()?.userId.orEmpty()))
    val state = _state.asStateFlow()

    private val tarockMatch: Flow<TarockMatch?> = repository.match.map { it as? TarockMatch }

    init {
        repository.lobby.collectInto { copy(lobby = it) }
        tarockMatch.collectInto { withMatch(it) }
        repository.observePlayers(userIdentityRepository) { match -> (match as? TarockMatch).playerIds() }
            .collectInto { copy(users = it) }
        // A move sent right before the connection was lost may never have arrived
        repository.connection.filter { it == LiveConnectionState.CONNECTED }.collectInto { copy(sentStep = null) }
        repository.refusals.collectInto { copy(sentStep = null) }
        viewModelScope.launch { state.playOnlyCard(TarockState::onlyCard) { playCard(it) } }
    }

    fun serverNow(): Long = repository.serverNow()

    fun onAction(action: TarockAction) {
        val state = _state.value
        when (action) {
            is TarockAction.OnContractClick -> _state.update { it.copy(selectedContract = action.contract) }
            TarockAction.OnBidClick -> state.selectedContract?.let { contract -> move { step -> TarockMove.Bid(step, contract) } }
            TarockAction.OnPassClick -> move { step -> TarockMove.Pass(step) }
            is TarockAction.OnKingClick -> _state.update { it.copy(selectedKing = action.card) }
            TarockAction.OnCallClick -> state.selectedKing?.let { card -> move { step -> TarockMove.Call(step, card) } }
            is TarockAction.OnHalfClick -> _state.update { it.copy(selectedHalf = action.index) }
            TarockAction.OnTakeHalfClick -> state.selectedHalf?.let { index -> move { step -> TarockMove.TakeHalf(step, index) } }
            TarockAction.OnGiveUpClick -> move { step -> TarockMove.GiveUp(step) }
            is TarockAction.OnLaidAwayCardClick -> if (state.canLayAway) _state.update { it.copy(laidAway = it.laidAway - action.card) }
            TarockAction.OnLayAwayClick -> layAway()
            is TarockAction.OnBonusClick -> _state.update { it.copy(selectedBonuses = it.selectedBonuses.filterNot(action.target::excludes).toSet().toggled(action.target)) }
            is TarockAction.OnDoubleClick -> _state.update { it.copy(selectedDoubles = it.selectedDoubles.toggled(action.target)) }
            TarockAction.OnAnnounceClick -> move { step -> TarockMove.Announce(step, state.selectedBonuses, state.selectedDoubles) }
            is TarockAction.OnCardClick -> onCardClick(action.card)
            is TarockAction.OnCardPullOut -> playCard(action.card, action.spot)
            TarockAction.OnComeBackClick -> viewModelScope.launch { repository.play(TarockMove.ComeBack) }
            TarockAction.OnPlayAgainClick -> viewModelScope.launch { repository.rematch() }
            TarockAction.OnBackToLobbyClick -> viewModelScope.launch { repository.backToLobby() }
        }
    }

    private fun <T> Flow<T>.collectInto(change: TarockState.(T) -> TarockState) {
        viewModelScope.launch { collect { value -> _state.update { it.change(value) } } }
    }

    /** What was picked but not sent only belongs to the step it was picked in. */
    private fun TarockState.withMatch(newMatch: TarockMatch?): TarockState {
        val isSameStep = newMatch?.table?.step == table?.step
        return copy(
            match = newMatch,
            // Every match counts its steps from the start, so an old one would block the same step of the next match
            sentStep = sentStep.takeIf { isSameStep },
            selectedCard = selectedCard?.takeIf { it in newMatch?.hand?.cards.orEmpty() },
            selectedContract = selectedContract.takeIf { isSameStep },
            selectedKing = selectedKing.takeIf { isSameStep },
            selectedHalf = selectedHalf.takeIf { isSameStep },
            laidAway = if (isSameStep) laidAway else emptyList(),
            selectedBonuses = if (isSameStep) selectedBonuses else emptySet(),
            selectedDoubles = if (isSameStep) selectedDoubles else emptySet(),
        )
    }

    private fun TarockMatch?.playerIds(): List<String> = (this?.table?.seats ?: this?.end?.seats).orEmpty().mapNotNull { it.userId }

    private fun Set<TarockTarget>.toggled(target: TarockTarget) = if (target in this) this - target else this + target

    private fun layAway() {
        val state = _state.value
        if (state.laidAway.size == state.options?.layAwayCount) move { step -> TarockMove.LayAway(step, state.laidAway) }
    }

    private fun onCardClick(card: TarockCard) {
        val state = _state.value
        if (card !in state.usableCards) return
        when {
            state.canLayAway -> if (state.laidAway.size < (state.options?.layAwayCount ?: 0)) _state.update { it.copy(laidAway = it.laidAway + card) }
            state.selectedCard == card -> playCard(card)
            else -> _state.update { it.copy(selectedCard = card) }
        }
    }

    private fun playCard(card: TarockCard, spot: CardSpot? = null) {
        if (card !in _state.value.playableCards) return
        // Stays lifted until it lies on the table
        _state.update { it.copy(selectedCard = card) }
        move { step -> TarockMove.Play(step, card, spot.takeIf { _state.value.lobby.hasMessyPile }) }
    }

    private fun move(createMove: (step: Int) -> TarockMove) {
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
