package org.lerchenflo.schneaggchatv3mp.games.presentation.live.whowroteit

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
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
import org.lerchenflo.schneaggchatv3mp.games.domain.live.WhoMove
import org.lerchenflo.schneaggchatv3mp.games.domain.live.WhoPhase
import org.lerchenflo.schneaggchatv3mp.games.domain.live.WhoWroteItMatch
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.observePlayers

/** A text still being typed is sent this long before the time is up. */
private const val LAST_CALL_MILLIS = 500L

/** Who Wrote It with everyone in the lobby. The server keeps the authors secret until all have guessed. */
class WhoWroteItViewModel(
    private val repository: LiveGamesRepository,
    userIdentityRepository: UserIdentityRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(WhoWroteItState(ownUserId = SessionCache.requireLoggedIn()?.userId.orEmpty()))
    val state = _state.asStateFlow()

    private val whoMatch: Flow<WhoWroteItMatch?> = repository.match.map { it as? WhoWroteItMatch }

    /** The server's next answer knows better what of the own input arrived. */
    private var isBack = false
    private var lastCall: Job? = null

    init {
        repository.lobby.collectInto { copy(lobby = it) }
        viewModelScope.launch { whoMatch.collect(::onMatch) }
        repository.observePlayers(userIdentityRepository) { match -> (match as? WhoWroteItMatch).playerIds() }
            .collectInto { copy(users = it) }
        viewModelScope.launch { repository.connection.filter { it == LiveConnectionState.CONNECTED }.collect { isBack = true } }
    }

    fun serverNow(): Long = repository.serverNow()

    fun onAction(action: WhoWroteItAction) {
        when (action) {
            is WhoWroteItAction.OnTextChange -> _state.update { it.copy(typed = action.text.take(WHO_TEXT_MAX_LENGTH)) }
            WhoWroteItAction.OnSendTextClick -> sendText()
            WhoWroteItAction.OnChangeTextClick -> _state.update { it.copy(sentText = null) }
            is WhoWroteItAction.OnTextCardClick -> _state.update { it.copy(openTextId = action.textId.takeIf { id -> id != it.openTextId }) }
            is WhoWroteItAction.OnAuthorClick -> onAuthorClick(action)
            is WhoWroteItAction.OnDoneClick -> {
                _state.update { it.copy(isDone = action.isDone, openTextId = null) }
                sendGuesses()
            }
            WhoWroteItAction.OnNextClick -> onNextClick()
            WhoWroteItAction.OnPlayAgainClick -> viewModelScope.launch { repository.rematch() }
            WhoWroteItAction.OnBackToLobbyClick -> viewModelScope.launch { repository.backToLobby() }
        }
    }

    private fun <T> Flow<T>.collectInto(change: WhoWroteItState.(T) -> WhoWroteItState) {
        viewModelScope.launch { collect { value -> _state.update { it.change(value) } } }
    }

    private fun WhoWroteItMatch?.playerIds(): List<String> =
        (this?.playerIds?.ifEmpty { null } ?: this?.end?.standings?.map { it.userId }).orEmpty()

    private fun onMatch(match: WhoWroteItMatch?) {
        val before = _state.value.match
        val isNewPhase = match?.phase != before?.phase || match?.startsAt != before?.startsAt
        _state.update { if (isNewPhase || isBack) it.startingWith(match) else it.copy(match = match) }
        if (match != null) isBack = false
        if (isNewPhase && match?.phase == WhoPhase.WRITE) callForText(match)
    }

    private fun WhoWroteItState.startingWith(newMatch: WhoWroteItMatch?): WhoWroteItState {
        val isSameRound = newMatch?.phase == WhoPhase.WRITE && newMatch.startsAt == match?.startsAt
        return copy(
            match = newMatch,
            typed = newMatch?.ownText ?: typed.takeIf { isSameRound }.orEmpty(),
            sentText = newMatch?.ownText,
            guesses = newMatch?.ownGuesses.orEmpty(),
            isDone = ownUserId in newMatch?.doneUserIds.orEmpty(),
            openTextId = newMatch?.texts?.find { it.id != newMatch.ownTextId && it.id !in newMatch.ownGuesses }?.id,
            hasReadSolution = false,
        )
    }

    /** Nobody loses what they have typed only because they didn't tap in time. */
    private fun callForText(match: WhoWroteItMatch) {
        lastCall?.cancel()
        lastCall = viewModelScope.launch {
            delay(match.endsAt - serverNow() - LAST_CALL_MILLIS)
            if (_state.value.sentText == null) sendText()
        }
    }

    private fun sendText() {
        val state = _state.value
        val text = state.typed.trim()
        val match = state.match
        if (!state.isPlayer || match?.phase != WhoPhase.WRITE || text.isEmpty()) return
        _state.update { it.copy(typed = text, sentText = text) }
        viewModelScope.launch {
            val isSent = repository.play(WhoMove.Write(match.round, text))
            if (!isSent) _state.update { it.copy(sentText = null) }
        }
    }

    private fun onAuthorClick(action: WhoWroteItAction.OnAuthorClick) {
        if (!_state.value.canAssign) return
        _state.update { it.withGuess(action.textId, action.userId) }
        sendGuesses()
    }

    /** Every change right away, so the guesses so far count when the time is up. */
    private fun sendGuesses() {
        val state = _state.value
        val match = state.match?.takeIf { it.phase == WhoPhase.GUESS } ?: return
        viewModelScope.launch { repository.play(WhoMove.Assign(match.round, state.guesses, state.isDone)) }
    }

    private fun onNextClick() {
        val match = _state.value.match ?: return
        if (match.end != null) {
            _state.update { it.copy(hasReadSolution = true) }
        } else {
            viewModelScope.launch { repository.play(WhoMove.Next(match.round)) }
        }
    }
}
