package org.lerchenflo.schneaggchatv3mp.games.presentation.live.yatzi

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
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveConnectionState
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveGamesRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.live.YatziLiveMove
import org.lerchenflo.schneaggchatv3mp.games.domain.live.YatziMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.YatziTable
import org.lerchenflo.schneaggchatv3mp.games.domain.yatzi.YatziCategory
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.observePlayers

/** Yatzi with everyone in the lobby. Only which dice stay is decided here until the next roll, the rest comes from the server. */
class YatziLiveViewModel(
    private val repository: LiveGamesRepository,
    userIdentityRepository: UserIdentityRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(YatziLiveState(ownUserId = SessionCache.requireLoggedIn()?.userId.orEmpty()))
    val state = _state.asStateFlow()

    private val yatziMatch: Flow<YatziMatch?> = repository.match.map { it as? YatziMatch }

    init {
        repository.lobby.collectInto { copy(lobby = it) }
        yatziMatch.collectInto { withMatch(it) }
        repository.observePlayers(userIdentityRepository) { match -> (match as? YatziMatch).playerIds() }
            .collectInto { copy(users = it) }
        // A move sent right before the connection was lost may never have arrived
        repository.connection.filter { it == LiveConnectionState.CONNECTED }.collectInto { copy(sentTurn = null) }
        repository.refusals.collectInto { copy(sentTurn = null) }
    }

    fun serverNow(): Long = repository.serverNow()

    fun onAction(action: YatziLiveAction) {
        when (action) {
            is YatziLiveAction.OnDieClick -> onDieClick(action.index)
            YatziLiveAction.OnRollClick -> onRollClick()
            is YatziLiveAction.OnCategoryClick -> onCategoryClick(action.category)
            YatziLiveAction.OnPlayAgainClick -> viewModelScope.launch { repository.rematch() }
            YatziLiveAction.OnBackToLobbyClick -> viewModelScope.launch { repository.backToLobby() }
        }
    }

    private fun <T> Flow<T>.collectInto(change: YatziLiveState.(T) -> YatziLiveState) {
        viewModelScope.launch { collect { value -> _state.update { it.change(value) } } }
    }

    private fun YatziMatch?.playerIds(): List<String> =
        this?.table?.seats?.map { it.userId } ?: this?.end?.standings.orEmpty().map { it.userId }

    private fun YatziLiveState.withMatch(newMatch: YatziMatch?): YatziLiveState = when {
        // The next match counts its turns from the start again
        newMatch == null -> copy(match = null, keptDice = emptySet(), sentTurn = null)
        newMatch.table?.turn == table?.turn -> copy(match = newMatch)
        else -> copy(match = newMatch, keptDice = newMatch.table?.dice.orEmpty().indices.filter { newMatch.table?.dice?.get(it)?.isKept == true }.toSet())
    }

    /** Before the first roll there is nothing to keep, after the last one nothing to roll. */
    private fun onDieClick(index: Int) {
        val state = _state.value
        if (!state.isOwnTurn || index !in state.table?.dice.orEmpty().indices) return
        _state.update { it.copy(keptDice = if (index in it.keptDice) it.keptDice - index else it.keptDice + index) }
    }

    private fun onRollClick() {
        val keptDice = _state.value.keptDice
        if (_state.value.table?.rollsLeft == 0) return
        play { table -> YatziLiveMove.Roll(table.turn, keptDice) }
    }

    private fun onCategoryClick(category: YatziCategory) = play { table -> YatziLiveMove.Score(table.turn, category) }

    private fun play(createMove: (YatziTable) -> YatziLiveMove) {
        val state = _state.value
        val table = state.table ?: return
        if (!state.isOwnTurn) return
        _state.update { it.copy(sentTurn = table.turn) }
        viewModelScope.launch {
            val isSent = repository.play(createMove(table))
            if (!isSent) _state.update { it.copy(sentTurn = null) }
        }
    }
}
