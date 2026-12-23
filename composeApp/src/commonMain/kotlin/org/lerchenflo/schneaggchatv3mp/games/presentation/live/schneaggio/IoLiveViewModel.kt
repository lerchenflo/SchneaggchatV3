package org.lerchenflo.schneaggchatv3mp.games.presentation.live.schneaggio

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.lerchenflo.schneaggchatv3mp.app.SessionCache
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentityRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveGamesRepository
import kotlin.time.Duration.Companion.milliseconds

/** The server takes at most 20 per second. */
private val STEER_INTERVAL = 50.milliseconds

/** Schneagg.io. The server drives all snails, this passes on where the own one should turn. */
class IoLiveViewModel(
    private val repository: LiveGamesRepository,
    private val userIdentityRepository: UserIdentityRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(IoLiveState(ownUserId = SessionCache.requireLoggedIn()?.userId.orEmpty()))
    val state = _state.asStateFlow()

    private val steerAngle = MutableStateFlow<Double?>(null)

    init {
        repository.match.collectInto { copy(match = it as? IoMatch) }
        repository.lobby.collectInto { copy(lobby = it) }
        observePlayers()
        sendSteering()
    }

    fun serverNow(): Long = repository.serverNow()

    fun onAction(action: IoLiveAction) {
        when (action) {
            is IoLiveAction.OnSteer -> steerAngle.value = action.angle
            IoLiveAction.OnWatchNextClick -> _state.update { it.copy(chosenWatchedSlot = nextWatchedSlot(it)) }
            IoLiveAction.OnPlayAgainClick -> viewModelScope.launch { repository.rematch() }
            IoLiveAction.OnBackToLobbyClick -> viewModelScope.launch { repository.backToLobby() }
        }
    }

    private fun <T> Flow<T>.collectInto(change: IoLiveState.(T) -> IoLiveState) {
        viewModelScope.launch { collect { value -> _state.update { it.change(value) } } }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun observePlayers() {
        combine(repository.lobby, repository.match) { lobby, match ->
            val members = lobby?.members.orEmpty().map { it.userId }
            val players = (match as? IoMatch)?.round?.slots.orEmpty().mapNotNull { it.userId }
            (members + players).toSet()
        }
            .distinctUntilChanged()
            .flatMapLatest { userIdentityRepository.observeUsers(it) }
            .collectInto { copy(users = it) }
    }

    /** Only the newest heading counts. It is sent again when the snail comes back, which then heads elsewhere on the server. */
    private fun sendSteering() {
        val isAlive = state.map { it.isOwnSnailAlive }.distinctUntilChanged()
        viewModelScope.launch {
            combine(steerAngle.filterNotNull(), isAlive) { angle, alive -> angle.takeIf { alive } }
                .filterNotNull()
                .conflate()
                .collect { angle ->
                    repository.steer(angle)
                    delay(STEER_INTERVAL)
                }
        }
    }

    private fun nextWatchedSlot(state: IoLiveState): Int? {
        val living = state.match?.snails.orEmpty().map { it.slot }.sorted()
        val current = state.watchedSlot ?: return living.firstOrNull()
        return living.firstOrNull { it > current } ?: living.firstOrNull()
    }
}
