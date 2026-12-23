package org.lerchenflo.schneaggchatv3mp.games.presentation.live.tower

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.lerchenflo.schneaggchatv3mp.app.SessionCache
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentityRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveConnectionState
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveGamesRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TowerDrop
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TowerMatch
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.observePlayers

/** Stack Tower with everyone in the lobby. The server knows where the bar was and decides if the tower falls. */
class TowerLiveViewModel(
    private val repository: LiveGamesRepository,
    userIdentityRepository: UserIdentityRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(TowerLiveState(ownUserId = SessionCache.requireLoggedIn()?.userId.orEmpty()))
    val state = _state.asStateFlow()

    private val towerMatch: Flow<TowerMatch?> = repository.match.map { it as? TowerMatch }

    init {
        repository.lobby.collectInto { copy(lobby = it) }
        // The turns of a rematch are counted from 1 again
        towerMatch.onEach { waitForShownBar(it) }.collectInto { copy(match = it, sentDrop = sentDrop.takeIf { _ -> it != null && it.end == null }) }
        repository.observePlayers(userIdentityRepository) { match -> (match as? TowerMatch).playerIds() }
            .collectInto { copy(users = it) }
        // Let go right before the connection was lost: the tap may never have arrived
        repository.connection.filter { it == LiveConnectionState.CONNECTED }.collectInto { copy(sentDrop = null) }
    }

    fun serverNow(): Long = repository.serverNow()

    fun onAction(action: TowerLiveAction) {
        when (action) {
            TowerLiveAction.OnDrop -> drop()
            TowerLiveAction.OnPlayAgainClick -> viewModelScope.launch { repository.rematch() }
            TowerLiveAction.OnBackToLobbyClick -> viewModelScope.launch { repository.backToLobby() }
        }
    }

    private fun <T> Flow<T>.collectInto(change: TowerLiveState.(T) -> TowerLiveState) {
        viewModelScope.launch { collect { value -> _state.update { it.change(value) } } }
    }

    /** The bar of somebody else is shown late, so it first gets to where it was let go. */
    private suspend fun waitForShownBar(next: TowerMatch?) {
        val shown = _state.value
        val bar = shown.match?.bar ?: return
        val dropped = next?.lastDropped?.takeIf { it.turn == bar.turn } ?: return
        val slideMillis = serverNow() - bar.startsAt
        val droppedAt = bar.lastTimeAt(dropped.x, slideMillis) ?: return
        delay(droppedAt - (slideMillis - shown.barDelayMillis))
    }

    private fun TowerMatch?.playerIds(): List<String> =
        (this?.order?.ifEmpty { null } ?: this?.end?.standings?.map { it.userId }).orEmpty()

    private fun drop() {
        val bar = _state.value.ownBar ?: return
        val slideMillis = repository.serverNow() - bar.startsAt
        if (slideMillis < 0) return
        val drop = TowerDrop(turn = bar.turn, slideMillis = slideMillis)
        _state.update { it.copy(sentDrop = drop) }
        viewModelScope.launch {
            val isSent = repository.play(drop)
            if (!isSent) _state.update { it.copy(sentDrop = null) }
        }
    }
}
