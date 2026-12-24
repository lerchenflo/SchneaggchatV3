package org.lerchenflo.schneaggchatv3mp.games.presentation.live.boomgrid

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
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BoomGridMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveConnectionState
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveGamesRepository
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.observePlayers

/** Boom Grid with everyone in the lobby. The server keeps the choices secret and decides what comes of them. */
class BoomGridViewModel(
    private val repository: LiveGamesRepository,
    userIdentityRepository: UserIdentityRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(BoomGridState(ownUserId = SessionCache.requireLoggedIn()?.userId.orEmpty()))
    val state = _state.asStateFlow()

    private val boomMatch: Flow<BoomGridMatch?> = repository.match.map { it as? BoomGridMatch }

    init {
        repository.lobby.collectInto { copy(lobby = it) }
        boomMatch.collectInto { withMatch(it) }
        repository.observePlayers(userIdentityRepository) { match -> (match as? BoomGridMatch).playerIds() }
            .collectInto { copy(users = it) }
        // A choice sent right before the connection was lost may never have arrived; if it did, the server says so
        repository.connection.filter { it == LiveConnectionState.CONNECTED }.collectInto { copy(sentChoice = null) }
        repository.refusals.collectInto { copy(sentChoice = null) }
    }

    fun serverNow(): Long = repository.serverNow()

    fun onAction(action: BoomGridAction) {
        when (action) {
            is BoomGridAction.OnTileClick -> choose(action.tile)
            is BoomGridAction.OnModeClick -> _state.update { it.copy(pickedMode = action.mode) }
            BoomGridAction.OnPlayAgainClick -> viewModelScope.launch { repository.rematch() }
            BoomGridAction.OnBackToLobbyClick -> viewModelScope.launch { repository.backToLobby() }
        }
    }

    private fun <T> Flow<T>.collectInto(change: BoomGridState.(T) -> BoomGridState) {
        viewModelScope.launch { collect { value -> _state.update { it.change(value) } } }
    }

    /** Every turn starts with the move, and the next match counts its rounds and turns from the start again. */
    private fun BoomGridState.withMatch(newMatch: BoomGridMatch?): BoomGridState {
        val isNewTurn = newMatch?.round != match?.round
        return copy(
            match = newMatch,
            pickedMode = if (isNewTurn) BoomTapMode.MOVE else pickedMode,
            sentChoice = sentChoice.takeIf { !isNewTurn },
        )
    }

    private fun BoomGridMatch?.playerIds(): List<String> =
        (this?.players?.map { it.userId }?.ifEmpty { null } ?: this?.end?.standings?.map { it.userId }).orEmpty()

    /** After the move the next tap is for the bomb. */
    private fun choose(tile: Int) {
        val choice = _state.value.choiceWith(tile) ?: return
        _state.update { it.copy(sentChoice = choice, pickedMode = BoomTapMode.BOMB) }
        viewModelScope.launch {
            val isSent = repository.play(choice)
            if (!isSent) _state.update { it.copy(sentChoice = null) }
        }
    }
}
