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
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.OwnWalker
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.observePlayers

/** Schneaggman with everyone in the lobby. The own one moves at once, see [OwnWalker]. */
class MazeLiveViewModel(
    private val repository: LiveGamesRepository,
    userIdentityRepository: UserIdentityRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(MazeLiveState(ownUserId = SessionCache.requireLoggedIn()?.userId.orEmpty()))
    val state = _state.asStateFlow()

    private val mazeMatch: Flow<MazeMatch?> = repository.match.map { it as? MazeMatch }

    private val ownWalker = OwnWalker<MazeDirection>(
        scope = viewModelScope,
        serverNow = ::serverNow,
        walkingAt = { now -> _state.value.run { ownActor?.let { match?.walkingOf(it, now) } } },
        send = { repository.play(it) },
    )

    init {
        repository.lobby.collectInto { copy(lobby = it) }
        mazeMatch.collectInto { copy(match = it) }
        viewModelScope.launch { mazeMatch.collect { ownWalker.onPut(it?.ownPut) } }
        ownWalker.walk.collectInto { copy(ownWalk = it) }
        repository.observePlayers(userIdentityRepository) { match -> (match as? MazeMatch).playerIds() }
            .collectInto { copy(users = it) }
    }

    fun serverNow(): Long = repository.serverNow()

    fun onAction(action: MazeLiveAction) {
        when (action) {
            is MazeLiveAction.OnSteer -> ownWalker.steer(action.direction)
            MazeLiveAction.OnPlayAgainClick -> viewModelScope.launch { repository.rematch() }
            MazeLiveAction.OnBackToLobbyClick -> viewModelScope.launch { repository.backToLobby() }
        }
    }

    private fun <T> Flow<T>.collectInto(change: MazeLiveState.(T) -> MazeLiveState) {
        viewModelScope.launch { collect { value -> _state.update { it.change(value) } } }
    }

    private fun MazeMatch?.playerIds(): List<String> =
        (this?.scores.orEmpty().map { it.userId } + this?.actors.orEmpty().mapNotNull { it.userId } + this?.end?.standings.orEmpty().map { it.userId }).distinct()
}
