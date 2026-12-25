package org.lerchenflo.schneaggchatv3mp.games.presentation.live.undercover

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.lerchenflo.schneaggchatv3mp.app.SessionCache
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentityRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveGamesRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.live.MAX_UNDERCOVER_TEXT_LENGTH
import org.lerchenflo.schneaggchatv3mp.games.domain.live.UndercoverLivePhase
import org.lerchenflo.schneaggchatv3mp.games.domain.live.UndercoverMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.UndercoverMove
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.observePlayers

/** Undercover, everyone on their own phone. The server deals the words and never tells this app more than its user may know. */
class UndercoverLiveViewModel(
    private val repository: LiveGamesRepository,
    userIdentityRepository: UserIdentityRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(UndercoverLiveState(ownUserId = SessionCache.requireLoggedIn()?.userId.orEmpty()))
    val state = _state.asStateFlow()

    init {
        repository.lobby.collectInto { copy(lobby = it) }
        repository.match.collectInto { withMatch(it as? UndercoverMatch) }
        repository.observePlayers(userIdentityRepository) { match -> (match as? UndercoverMatch)?.let { it.players.map { player -> player.userId } + it.end?.players.orEmpty().map { player -> player.userId } }.orEmpty().distinct() }
            .collectInto { copy(users = it) }
    }

    fun serverNow(): Long = repository.serverNow()

    fun onAction(action: UndercoverLiveAction) {
        when (action) {
            is UndercoverLiveAction.OnTextChange -> _state.update { it.copy(typed = action.text.take(MAX_UNDERCOVER_TEXT_LENGTH)) }
            UndercoverLiveAction.OnSendClick -> send()
            is UndercoverLiveAction.OnPlayerClick -> choose(action.userId)
            UndercoverLiveAction.OnVoteClick -> vote()
            UndercoverLiveAction.OnPlayAgainClick -> viewModelScope.launch { repository.rematch() }
            UndercoverLiveAction.OnBackToLobbyClick -> viewModelScope.launch { repository.backToLobby() }
        }
    }

    private fun <T> Flow<T>.collectInto(change: UndercoverLiveState.(T) -> UndercoverLiveState) {
        viewModelScope.launch { collect { value -> _state.update { it.change(value) } } }
    }

    private fun send() {
        val state = _state.value
        val match = state.match ?: return
        val text = state.typed.trim()
        if (!state.isOwnTurn || text.isEmpty()) return
        play(if (match.phase == UndercoverLivePhase.MR_WHITE_GUESS) UndercoverMove.GuessWord(match.step, text) else UndercoverMove.GiveClue(match.step, text))
    }

    private fun choose(userId: String) = _state.update { state ->
        val canBeChosen = state.canVote && userId != state.ownUserId && state.match?.player(userId)?.isAlive == true
        if (canBeChosen) state.copy(chosenUserId = userId) else state
    }

    private fun vote() {
        val state = _state.value
        val match = state.match ?: return
        val userId = state.chosenUserId ?: return
        if (state.canVote) play(UndercoverMove.Vote(match.step, userId))
    }

    private fun play(move: UndercoverMove) {
        viewModelScope.launch { repository.play(move) }
    }
}
