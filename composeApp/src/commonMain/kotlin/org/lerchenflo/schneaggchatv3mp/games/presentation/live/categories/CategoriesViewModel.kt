package org.lerchenflo.schneaggchatv3mp.games.presentation.live.categories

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
import org.lerchenflo.schneaggchatv3mp.games.domain.live.ANSWER_MAX_LENGTH
import org.lerchenflo.schneaggchatv3mp.games.domain.live.CATEGORY_MAX_LENGTH
import org.lerchenflo.schneaggchatv3mp.games.domain.live.CategoriesMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.CategoriesMove
import org.lerchenflo.schneaggchatv3mp.games.domain.live.CategoriesPhase
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveConnectionState
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveGamesRepository
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.observePlayers

/** While somebody types, the server gets the answers so far this often. What it has counts when the time is up. */
private const val SEND_PAUSE_MILLIS = 400L

/** Stadt-Land-Fluss with everyone in the lobby. */
class CategoriesViewModel(
    private val repository: LiveGamesRepository,
    userIdentityRepository: UserIdentityRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(CategoriesState(ownUserId = SessionCache.requireLoggedIn()?.userId.orEmpty()))
    val state = _state.asStateFlow()

    /** The server's next answer knows better what of the own input arrived. */
    private var isBack = false
    private var sending: Job? = null

    init {
        repository.lobby.collectInto { copy(lobby = it) }
        viewModelScope.launch { repository.match.map { it as? CategoriesMatch }.collect(::onMatch) }
        repository.observePlayers(userIdentityRepository) { match -> (match as? CategoriesMatch).playerIds() }
            .collectInto { copy(users = it) }
        viewModelScope.launch { repository.connection.filter { it == LiveConnectionState.CONNECTED }.collect { isBack = true } }
    }

    fun serverNow(): Long = repository.serverNow()

    fun onAction(action: CategoriesAction) {
        when (action) {
            is CategoriesAction.OnCategoryTextChange -> _state.update { it.copy(typedCategory = action.text.take(CATEGORY_MAX_LENGTH)) }
            CategoriesAction.OnAddOwnClick -> addOwnCategory()
            is CategoriesAction.OnPresetClick -> if (_state.value.canAddCategory) play(CategoriesMove.AddPreset(action.preset))
            is CategoriesAction.OnRemoveClick -> if (_state.value.canRemoveCategory) play(CategoriesMove.Remove(action.categoryId))
            CategoriesAction.OnStartClick -> play(CategoriesMove.Start)
            is CategoriesAction.OnAnswerChange -> onAnswerChange(action)
            is CategoriesAction.OnVoteClick -> onVoteClick(action)
            is CategoriesAction.OnDoneClick -> onDoneClick(action.isDone)
            CategoriesAction.OnNextClick -> onNextClick()
            CategoriesAction.OnPlayAgainClick -> viewModelScope.launch { repository.rematch() }
            CategoriesAction.OnBackToLobbyClick -> viewModelScope.launch { repository.backToLobby() }
        }
    }

    private fun <T> Flow<T>.collectInto(change: CategoriesState.(T) -> CategoriesState) {
        viewModelScope.launch { collect { value -> _state.update { it.change(value) } } }
    }

    private fun play(move: CategoriesMove) {
        viewModelScope.launch { repository.play(move) }
    }

    private fun CategoriesMatch?.playerIds(): List<String> =
        (this?.playerIds?.ifEmpty { null } ?: this?.end?.standings?.map { it.userId }).orEmpty()

    private fun onMatch(match: CategoriesMatch?) {
        val before = _state.value.match
        val isNewPhase = match?.phase != before?.phase || match?.startsAt != before?.startsAt
        val isSamePhaseAgain = isBack && !isNewPhase
        _state.update { if (isNewPhase || isBack) it.startingWith(match, isNewPhase) else it.copy(match = match) }
        if (match != null) isBack = false
        // What was typed without a connection
        if (isSamePhaseAgain && match?.phase == CategoriesPhase.WRITE) sendAnswers()
    }

    private fun CategoriesState.startingWith(newMatch: CategoriesMatch?, isNewPhase: Boolean) = copy(
        match = newMatch,
        answers = newMatch?.ownAnswers.orEmpty() + if (isNewPhase) emptyMap() else answers,
        votes = newMatch?.ownVotes.orEmpty() + if (isNewPhase) emptyMap() else votes,
        isDone = ownUserId in newMatch?.doneUserIds.orEmpty(),
        hasReadAnswers = false,
    )

    private fun addOwnCategory() {
        val state = _state.value
        if (!state.canAddCategory || !state.isTypedCategoryNew) return
        val text = state.typedCategory.trim()
        viewModelScope.launch {
            if (repository.play(CategoriesMove.AddOwn(text))) _state.update { if (it.typedCategory.trim() == text) it.copy(typedCategory = "") else it }
        }
    }

    private fun onAnswerChange(action: CategoriesAction.OnAnswerChange) {
        if (!_state.value.canWrite) return
        _state.update { it.copy(answers = it.answers + (action.categoryId to action.text.take(ANSWER_MAX_LENGTH))) }
        if (sending?.isActive == true) return
        sending = viewModelScope.launch {
            delay(SEND_PAUSE_MILLIS)
            sendAnswers()
        }
    }

    private fun onVoteClick(action: CategoriesAction.OnVoteClick) {
        if (!_state.value.canVote) return
        _state.update { it.copy(votes = it.votes + (action.wordId to action.isAccepted)) }
        sendVotes()
    }

    private fun onDoneClick(isDone: Boolean) {
        _state.update { it.copy(isDone = isDone) }
        sendAnswers()
        sendVotes()
    }

    private fun sendAnswers() {
        val state = _state.value
        val match = state.match?.takeIf { state.isPlayer && it.phase == CategoriesPhase.WRITE } ?: return
        play(CategoriesMove.Answer(match.round, state.answers.mapValues { it.value.trim() }, state.isDone))
    }

    private fun sendVotes() {
        val state = _state.value
        val match = state.match?.takeIf { state.isPlayer && it.phase == CategoriesPhase.VOTE } ?: return
        play(CategoriesMove.Vote(match.round, state.votes, state.isDone))
    }

    private fun onNextClick() {
        val match = _state.value.match ?: return
        if (match.end != null) _state.update { it.copy(hasReadAnswers = true) } else play(CategoriesMove.Next(match.round))
    }
}
