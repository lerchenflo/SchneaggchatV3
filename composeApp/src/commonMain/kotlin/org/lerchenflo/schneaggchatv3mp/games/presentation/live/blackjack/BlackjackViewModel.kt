package org.lerchenflo.schneaggchatv3mp.games.presentation.live.blackjack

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
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BlackjackMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BlackjackMove
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BlackjackMoveKind
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveConnectionState
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveGamesRepository
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.observePlayers
import org.lerchenflo.schneaggchatv3mp.utilities.device.AppVersion

/** Blackjack with everyone in the lobby. The server deals and knows the rules, this only shows the table and sends the own bets and moves. */
class BlackjackViewModel(
    private val repository: LiveGamesRepository,
    userIdentityRepository: UserIdentityRepository,
    appVersion: AppVersion,
) : ViewModel() {

    val hasKeyboard: Boolean = appVersion.isDesktop()

    private val _state = MutableStateFlow(BlackjackState(ownUserId = SessionCache.requireLoggedIn()?.userId.orEmpty()))
    val state = _state.asStateFlow()

    init {
        repository.lobby.collectInto { copy(lobby = it) }
        repository.match.map { it as? BlackjackMatch }.collectInto { withMatch(it) }
        repository.observePlayers(userIdentityRepository) { match -> (match as? BlackjackMatch)?.playerIds.orEmpty() }
            .collectInto { copy(users = it) }
        // What was sent right before the connection was lost may never have arrived
        repository.connection.filter { it == LiveConnectionState.CONNECTED }.collectInto { withNothingSent() }
        repository.refusals.collectInto { withNothingSent() }
    }

    fun serverNow(): Long = repository.serverNow()

    fun onAction(action: BlackjackAction) {
        val state = _state.value
        when (action) {
            is BlackjackAction.OnChipClick -> if (state.canAddChip(action.value)) draftBet(state.shownBet + action.value)
            BlackjackAction.OnClearBetClick -> draftBet(0)
            BlackjackAction.OnUsualBetClick -> draftBet(state.usualBet)
            BlackjackAction.OnAllInClick -> draftBet(state.ownSeat?.chips ?: 0)
            BlackjackAction.OnBetClick -> onBetClick(state)
            BlackjackAction.OnSitOutClick -> if (state.canSitOut) bet(0)
            is BlackjackAction.OnInsuranceClick -> onInsuranceClick(action.isWanted)
            is BlackjackAction.OnMoveClick -> onMoveClick(action.kind)
            BlackjackAction.OnGoOnClick -> onGoOnClick(state)
            BlackjackAction.OnComeBackClick -> send(BlackjackMove.ComeBack)
            BlackjackAction.OnPlayAgainClick -> viewModelScope.launch { repository.rematch() }
            BlackjackAction.OnBackToLobbyClick -> viewModelScope.launch { repository.backToLobby() }
        }
    }

    private fun <T> Flow<T>.collectInto(change: BlackjackState.(T) -> BlackjackState) {
        viewModelScope.launch { collect { value -> _state.update { it.change(value) } } }
    }

    /** The next match counts its rounds from the start again, so what was sent in this one must not count there. */
    private fun BlackjackState.withMatch(newMatch: BlackjackMatch?): BlackjackState {
        val isNextMatch = newMatch?.end != null || (newMatch?.table?.round ?: 0) < (table?.round ?: 0)
        val updated = copy(match = newMatch)
        return if (isNextMatch) updated.copy(draftBet = null).withNothingSent() else updated
    }

    private fun BlackjackState.withNothingSent() = copy(sentBet = null, sentMove = null, insuranceSentRound = null, goOnSentRound = null)

    private fun draftBet(amount: Int) {
        val round = _state.value.takeIf { it.canBet }?.table?.round ?: return
        _state.update { it.copy(draftBet = BlackjackBet(round, amount)) }
    }

    private fun onBetClick(state: BlackjackState) {
        val seat = state.ownSeat ?: return
        val step = state.table?.betStep ?: return
        if (state.shownBet > 0) bet(seat.allowedBet(state.shownBet, step))
    }

    private fun bet(amount: Int) {
        val state = _state.value
        val round = state.table?.round ?: return
        if (!state.canBet || state.pendingBet != null || state.ownSeat?.placedBet == amount) return
        _state.update { it.copy(sentBet = BlackjackBet(round, amount)) }
        send(BlackjackMove.Bet(round, amount))
    }

    private fun onInsuranceClick(isWanted: Boolean) {
        val round = _state.value.takeIf { it.isAskedForInsurance }?.table?.round ?: return
        _state.update { it.copy(insuranceSentRound = round) }
        send(BlackjackMove.Insure(round, isWanted))
    }

    private fun onMoveClick(kind: BlackjackMoveKind) {
        val state = _state.value
        val turn = state.ownTurn ?: return
        if (state.pendingMove != null || kind !in state.possibleMoves) return
        _state.update { it.copy(sentMove = BlackjackSentMove(turn, kind)) }
        send(BlackjackMove.Play(turn.round, turn.hand, turn.cardCount, kind))
    }

    private fun onGoOnClick(state: BlackjackState) {
        val round = state.takeIf { it.canGoOn && !it.hasGoneOn }?.table?.round ?: return
        _state.update { it.copy(goOnSentRound = round) }
        send(BlackjackMove.GoOn(round))
    }

    private fun send(move: BlackjackMove) {
        viewModelScope.launch {
            val isSent = repository.play(move)
            if (!isSent) _state.update { it.withNothingSent() }
        }
    }
}
