package org.lerchenflo.schneaggchatv3mp.games.presentation.live.jass

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.lerchenflo.schneaggchatv3mp.app.SessionCache
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentityRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.live.JassCard
import org.lerchenflo.schneaggchatv3mp.games.domain.live.JassMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.JassMove
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveConnectionState
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveGamesRepository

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
        observePlayers()
        // A move sent right before the connection was lost may never have arrived
        repository.connection.filter { it == LiveConnectionState.CONNECTED }.collectInto { copy(sentStep = null) }
    }

    fun serverNow(): Long = repository.serverNow()

    fun onAction(action: JassLiveAction) {
        when (action) {
            is JassLiveAction.OnCallClick -> move { step -> JassMove.Call(step, action.call) }
            JassLiveAction.OnPushClick -> move { step -> JassMove.Push(step) }
            is JassLiveAction.OnCardClick -> onCardClick(action.card)
            is JassLiveAction.OnSayWeisChange -> _state.update { it.copy(saysWeis = action.saysWeis) }
            JassLiveAction.OnComeBackClick -> viewModelScope.launch { repository.play(JassMove.ComeBack) }
            JassLiveAction.OnPlayAgainClick -> viewModelScope.launch { repository.rematch() }
            JassLiveAction.OnBackToLobbyClick -> viewModelScope.launch { repository.backToLobby() }
        }
    }

    private fun <T> Flow<T>.collectInto(change: JassLiveState.(T) -> JassLiveState) {
        viewModelScope.launch { collect { value -> _state.update { it.change(value) } } }
    }

    private fun JassLiveState.withMatch(newMatch: JassMatch?): JassLiveState {
        val isNewRound = newMatch?.table?.round != table?.round
        return copy(
            match = newMatch,
            selectedCard = selectedCard?.takeIf { it in newMatch?.hand?.cards.orEmpty() },
            saysWeis = isNewRound || saysWeis,
        )
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun observePlayers() {
        repository.lobby.map { lobby -> lobby?.members.orEmpty().map { it.userId }.toSet() }
            .combine(jassMatch) { members, match -> members + match.playerIds() }
            .distinctUntilChanged()
            .flatMapLatest { userIdentityRepository.observeUsers(it) }
            .collectInto { copy(users = it) }
    }

    private fun JassMatch?.playerIds(): List<String> = (this?.table?.seats ?: this?.end?.seats).orEmpty().mapNotNull { it.userId }

    private fun onCardClick(card: JassCard) {
        val state = _state.value
        if (card !in state.playableCards) return
        if (state.selectedCard == card) {
            move { step -> JassMove.Play(step, card, state.saysWeis) }
        } else {
            _state.update { it.copy(selectedCard = card) }
        }
    }

    private fun move(createMove: (step: Int) -> JassMove) {
        val state = _state.value
        val step = state.table?.step ?: return
        if (!state.isOwnTurn) return
        _state.update { it.copy(sentStep = step) }
        viewModelScope.launch {
            val isSent = repository.play(createMove(step))
            if (!isSent) _state.update { it.copy(sentStep = null) }
        }
    }
}
