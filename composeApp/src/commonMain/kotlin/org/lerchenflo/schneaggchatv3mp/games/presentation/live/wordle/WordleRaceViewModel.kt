package org.lerchenflo.schneaggchatv3mp.games.presentation.live.wordle

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.lerchenflo.schneaggchatv3mp.app.SessionCache
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentityRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveGamesRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.live.WordleRaceGuess
import org.lerchenflo.schneaggchatv3mp.games.domain.live.WordleRaceMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.wordle.WORDLE_WORD_LENGTH

/** The same word for everyone in the lobby. The server knows it and colors the guesses, this only types and shows them. */
class WordleRaceViewModel(
    private val repository: LiveGamesRepository,
    private val userIdentityRepository: UserIdentityRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(WordleRaceState(ownUserId = SessionCache.requireLoggedIn()?.userId.orEmpty()))
    val state = _state.asStateFlow()

    private val race: Flow<WordleRaceMatch?> = repository.match.map { it as? WordleRaceMatch }

    init {
        repository.lobby.collectInto { copy(lobby = it) }
        race.collectInto { withMatch(it) }
        observePlayers()
    }

    fun serverNow(): Long = repository.serverNow()

    fun onAction(action: WordleRaceAction) {
        when (action) {
            is WordleRaceAction.OnLetterClick -> type(action.letter.uppercaseChar())
            // Also takes back a full row the server never answered
            WordleRaceAction.OnBackspaceClick -> _state.update { it.copy(typed = it.typed.dropLast(1)) }
            WordleRaceAction.OnPlayAgainClick -> viewModelScope.launch { repository.rematch() }
            WordleRaceAction.OnBackToLobbyClick -> viewModelScope.launch { repository.backToLobby() }
        }
    }

    private fun <T> Flow<T>.collectInto(change: WordleRaceState.(T) -> WordleRaceState) {
        viewModelScope.launch { collect { value -> _state.update { it.change(value) } } }
    }

    private fun WordleRaceState.withMatch(newMatch: WordleRaceMatch?): WordleRaceState {
        val isNextRow = newMatch?.round?.number != match?.round?.number || newMatch?.ownGuesses?.size != match?.ownGuesses?.size
        return copy(match = newMatch, typed = if (isNextRow) "" else typed)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun observePlayers() {
        repository.lobby.map { lobby -> lobby?.members.orEmpty().map { it.userId }.toSet() }
            .combine(race) { members, match -> members + match?.racers.orEmpty().map { it.userId } }
            .distinctUntilChanged()
            .flatMapLatest { userIdentityRepository.observeUsers(it) }
            .collectInto { copy(users = it) }
    }

    /** A full row is sent right away, as in the offline game. */
    private fun type(letter: Char) {
        val state = _state.value
        val round = state.match?.round ?: return
        if (!state.canType || letter !in 'A'..'Z' || serverNow() < round.startsAt) return
        val typed = state.typed + letter
        _state.update { it.copy(typed = typed) }
        if (typed.length < WORDLE_WORD_LENGTH) return
        viewModelScope.launch {
            repository.play(WordleRaceGuess(round = round.number, row = state.match.ownGuesses.size, word = typed))
        }
    }
}
