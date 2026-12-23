package org.lerchenflo.schneaggchatv3mp.games.presentation.live.salt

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
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SaltMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SaltMove
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SaltPhase
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SaltSabotage
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.observePlayers

/** Salt! with everyone in the lobby. The server only tells what the own snail can see and know. */
class SaltViewModel(
    private val repository: LiveGamesRepository,
    userIdentityRepository: UserIdentityRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(SaltState(ownUserId = SessionCache.requireLoggedIn()?.userId.orEmpty()))
    val state = _state.asStateFlow()

    private val saltMatch: Flow<SaltMatch?> = repository.match.map { it as? SaltMatch }

    init {
        repository.lobby.collectInto { copy(lobby = it) }
        saltMatch.collectInto { withMatch(it) }
        repository.observePlayers(userIdentityRepository) { match -> (match as? SaltMatch).playerIds() }
            .collectInto { copy(users = it) }
    }

    fun serverNow(): Long = repository.serverNow()

    fun onAction(action: SaltAction) {
        when (action) {
            is SaltAction.OnWalk -> walk(action.direction)
            SaltAction.OnTaskClick -> startTask()
            SaltAction.OnTaskDone -> finishTask()
            SaltAction.OnTaskClose -> _state.update { it.copy(openTask = null) }
            is SaltAction.OnSaltClick -> play(SaltMove.Salt(action.id))
            SaltAction.OnReportClick -> play(SaltMove.Report)
            SaltAction.OnBellClick -> play(SaltMove.RingBell)
            is SaltAction.OnSabotageClick -> play(SaltMove.Sabotage(action.kind))
            is SaltAction.OnTextChange -> _state.update { it.copy(typed = action.text.take(SALT_TEXT_MAX_LENGTH)) }
            SaltAction.OnSayClick -> say()
            is SaltAction.OnVoteClick -> vote(action.id)
            SaltAction.OnPlayAgainClick -> viewModelScope.launch { repository.rematch() }
            SaltAction.OnBackToLobbyClick -> viewModelScope.launch { repository.backToLobby() }
        }
    }

    private fun <T> Flow<T>.collectInto(change: SaltState.(T) -> SaltState) {
        viewModelScope.launch { collect { value -> _state.update { it.change(value) } } }
    }

    private fun SaltMatch?.playerIds(): List<String> =
        (this?.players?.map { it.userId }?.ifEmpty { null } ?: this?.end?.standings?.map { it.userId }).orEmpty()

    /** A meeting closes every task, getting salted the own one. A meeting starts with an empty text and no vote. */
    private fun SaltState.withMatch(newMatch: SaltMatch?): SaltState {
        val isMeetingNew = newMatch?.meeting != null && match?.meeting == null
        val ownId = newMatch?.players?.find { it.userId == ownUserId }?.id
        val isJustSalted = ownId in newMatch?.outIds.orEmpty() && ownId !in match?.outIds.orEmpty()
        return copy(
            match = newMatch,
            openTask = openTask.takeIf { newMatch?.phase == SaltPhase.PLAY && newMatch.end == null && !isJustSalted },
            typed = if (isMeetingNew) "" else typed,
            hasVoted = if (isMeetingNew) ownId in newMatch.meeting.votedIds else hasVoted,
        )
    }

    private fun play(move: SaltMove) {
        if (_state.value.ownPlayer != null) viewModelScope.launch { repository.play(move) }
    }

    /** Mirrored steering is the impostor's joke on everybody else. */
    private fun walk(direction: MazeDirection?) {
        val match = _state.value.match ?: return
        if (!_state.value.canAct || _state.value.openTask != null && direction != null) return
        val isMirrored = match.activeSabotage(serverNow()) == SaltSabotage.MIRROR && !match.isImpostor
        play(SaltMove.Walk(if (isMirrored) direction?.opposite() else direction))
    }

    private fun MazeDirection.opposite(): MazeDirection = when (this) {
        MazeDirection.UP -> MazeDirection.DOWN
        MazeDirection.DOWN -> MazeDirection.UP
        MazeDirection.LEFT -> MazeDirection.RIGHT
        MazeDirection.RIGHT -> MazeDirection.LEFT
    }

    private fun startTask() {
        val state = _state.value
        val station = state.taskHere ?: return
        val lastStep = state.match?.steps?.get(state.ownPlayer?.id)?.lastOrNull()
        // Still on the way there, the server would refuse
        if (lastStep != null && serverNow() < lastStep.at + lastStep.millis) return
        _state.update { it.copy(openTask = station) }
        play(SaltMove.StartTask(station))
    }

    private fun finishTask() {
        val station = _state.value.openTask ?: return
        _state.update { it.copy(openTask = null) }
        play(SaltMove.FinishTask(station))
    }

    private fun say() {
        val text = _state.value.typed.trim()
        if (text.isEmpty()) return
        _state.update { it.copy(typed = "") }
        play(SaltMove.Say(text))
    }

    private fun vote(id: Int?) {
        val state = _state.value
        if (state.hasVoted || state.isOut) return
        _state.update { it.copy(hasVoted = true) }
        play(SaltMove.Vote(id))
    }
}
