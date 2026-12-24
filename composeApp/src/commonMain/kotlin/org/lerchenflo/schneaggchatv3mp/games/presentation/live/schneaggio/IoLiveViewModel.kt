package org.lerchenflo.schneaggchatv3mp.games.presentation.live.schneaggio

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.lerchenflo.schneaggchatv3mp.app.SessionCache
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentityRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoPose
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoUseExtra
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveGamesRepository
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.observePlayers

/** The server takes at most 20 per second. */
private val STEER_INTERVAL = 50.milliseconds

/** Schneagg.io. The server drives all snails, this passes on where the own one should turn. */
class IoLiveViewModel(
    private val repository: LiveGamesRepository,
    userIdentityRepository: UserIdentityRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(IoLiveState(ownUserId = SessionCache.requireLoggedIn()?.userId.orEmpty()))
    val state = _state.asStateFlow()

    /** [angle] null: straight on. [pose] null: not known or not wanted by the server. */
    private data class Steering(val angle: Double? = null, val pose: IoPose? = null) {
        val sentAngle: Double? get() = angle ?: pose?.angle
    }

    private val steering = MutableStateFlow(Steering())

    init {
        viewModelScope.launch { repository.match.collect { onMatch(it as? IoMatch) } }
        repository.lobby.collectInto { copy(lobby = it) }
        repository.observePlayers(userIdentityRepository) { match -> (match as? IoMatch)?.round?.slots.orEmpty().mapNotNull { it.userId } }
            .collectInto { copy(users = it) }
        sendSteering()
    }

    fun serverNow(): Long = repository.serverNow()

    fun onAction(action: IoLiveAction) {
        when (action) {
            is IoLiveAction.OnSteer -> steering.update { it.copy(angle = action.angle) }
            is IoLiveAction.OnDrive -> onDrive(action.slot, action.pose)
            IoLiveAction.OnUseExtraClick -> useExtra()
            IoLiveAction.OnWatchNextClick -> _state.update { it.copy(chosenWatchedSlot = nextWatchedSlot(it)) }
            IoLiveAction.OnPlayAgainClick -> viewModelScope.launch { repository.rematch() }
            IoLiveAction.OnBackToLobbyClick -> viewModelScope.launch { repository.backToLobby() }
        }
    }

    private fun <T> Flow<T>.collectInto(change: IoLiveState.(T) -> IoLiveState) {
        viewModelScope.launch { collect { value -> _state.update { it.change(value) } } }
    }

    private fun onDrive(slot: Int, pose: IoPose) {
        // The screen can still show the old snail for a moment after the player took over a bot
        val isCurrentSnail = _state.value.isOwnSnailAlive && _state.value.ownSlot?.slot == slot
        if (repository.takesSnailPosition && isCurrentSnail) steering.update { it.copy(pose = pose) }
    }

    private fun onMatch(match: IoMatch?) {
        // A new snail starts straight on. Before the state, else the heading of the last one would still go out for it
        val before = _state.value
        val isNewRound = match?.round?.startsAt != before.match?.round?.startsAt
        val isNewSnail = match?.slotOf(before.ownUserId)?.slot != before.ownSlot?.slot
        if (isNewRound || isNewSnail) steering.value = Steering()
        _state.update { it.withMatch(match) }
        // It comes back somewhere else
        if (!_state.value.isOwnSnailAlive) steering.update { it.copy(pose = null) }
    }

    /** Only the newest one counts. It is sent again when the snail comes back, which then heads elsewhere on the server. */
    private fun sendSteering() {
        val isAlive = state.map { it.isOwnSnailAlive }.distinctUntilChanged()
        viewModelScope.launch {
            combine(steering, isAlive) { steering, isAlive -> steering.takeIf { isAlive } }
                .filterNotNull()
                .conflate()
                .collect { steering ->
                    val angle = steering.sentAngle ?: return@collect
                    repository.steer(angle, steering.pose)
                    delay(STEER_INTERVAL)
                }
        }
    }

    private fun useExtra() {
        if (_state.value.ownExtra?.extra?.isUsedByTap != true) return
        viewModelScope.launch { repository.play(IoUseExtra) }
    }

    private fun nextWatchedSlot(state: IoLiveState): Int? {
        val living = state.match?.snails.orEmpty().map { it.slot }.sorted()
        val current = state.watchedSlot ?: return living.firstOrNull()
        return living.firstOrNull { it > current } ?: living.firstOrNull()
    }
}
