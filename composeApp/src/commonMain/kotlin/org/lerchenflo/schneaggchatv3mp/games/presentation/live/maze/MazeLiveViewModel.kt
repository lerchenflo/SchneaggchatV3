package org.lerchenflo.schneaggchatv3mp.games.presentation.live.maze

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.lerchenflo.schneaggchatv3mp.app.SessionCache
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentityRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveGamesRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.live.MazeDirection
import org.lerchenflo.schneaggchatv3mp.games.domain.live.MazeMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.MazeTurn
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.observePlayers

/** Schneaggman with everyone in the lobby. The server moves all of them, the app only says where to turn. */
class MazeLiveViewModel(
    private val repository: LiveGamesRepository,
    userIdentityRepository: UserIdentityRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(MazeLiveState(ownUserId = SessionCache.requireLoggedIn()?.userId.orEmpty()))
    val state = _state.asStateFlow()

    private val mazeMatch: Flow<MazeMatch?> = repository.match.map { it as? MazeMatch }

    init {
        repository.lobby.collectInto { copy(lobby = it) }
        mazeMatch.collectInto { copy(match = it) }
        repository.observePlayers(userIdentityRepository) { match -> (match as? MazeMatch).playerIds() }
            .collectInto { copy(users = it) }
    }

    fun serverNow(): Long = repository.serverNow()

    fun onAction(action: MazeLiveAction) {
        when (action) {
            is MazeLiveAction.OnSteer -> steer(action.direction)
            MazeLiveAction.OnPlayAgainClick -> viewModelScope.launch { repository.rematch() }
            MazeLiveAction.OnBackToLobbyClick -> viewModelScope.launch { repository.backToLobby() }
        }
    }

    private fun <T> Flow<T>.collectInto(change: MazeLiveState.(T) -> MazeLiveState) {
        viewModelScope.launch { collect { value -> _state.update { it.change(value) } } }
    }

    private fun MazeMatch?.playerIds(): List<String> =
        (this?.scores.orEmpty().map { it.userId } + this?.actors.orEmpty().mapNotNull { it.userId } + this?.end?.standings.orEmpty().map { it.userId }).distinct()

    private fun steer(direction: MazeDirection) {
        val match = _state.value.match ?: return
        if (_state.value.ownActor == null || match.roundEnd != null || serverNow() < match.startsAt) return
        viewModelScope.launch { repository.play(MazeTurn(match.round, direction)) }
    }
}
