package org.lerchenflo.schneaggchatv3mp.games.presentation.live.swipe

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlin.time.TimeMark
import kotlin.time.TimeSource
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
import org.lerchenflo.schneaggchatv3mp.games.domain.live.MazeDirection
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SwipeAnswer
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SwipeMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SwipeRound
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.observePlayers

/** Swipe with everyone in the lobby. The server decides who is out, this measures the own reaction. */
class SwipeViewModel(
    private val repository: LiveGamesRepository,
    userIdentityRepository: UserIdentityRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(SwipeState(ownUserId = SessionCache.requireLoggedIn()?.userId.orEmpty()))
    val state = _state.asStateFlow()

    private val swipeMatch: Flow<SwipeMatch?> = repository.match.map { it as? SwipeMatch }

    /** The round whose arrow is on the screen, and since when. */
    private var shownRound: Pair<SwipeRound, TimeMark>? = null

    init {
        repository.lobby.collectInto { copy(lobby = it) }
        // The next match counts its rounds from the start again
        swipeMatch.collectInto { copy(match = it, swipes = swipes.takeIf { _ -> it != null && it.end == null }) }
        repository.observePlayers(userIdentityRepository) { match -> (match as? SwipeMatch)?.let { it.playerIds + it.end?.standings.orEmpty().map { line -> line.userId } }.orEmpty().distinct() }
            .collectInto { copy(users = it) }
        // Swipes sent right before the connection was lost may never have arrived; if they did, the server says so
        repository.connection.filter { it == LiveConnectionState.CONNECTED }.collectInto { copy(swipes = null) }
        repository.refusals.collectInto { copy(swipes = null) }
    }

    fun serverNow(): Long = repository.serverNow()

    fun onAction(action: SwipeAction) {
        when (action) {
            is SwipeAction.OnArrowShown -> onArrowShown(action.round)
            is SwipeAction.OnSwipe -> onSwipe(action.direction)
            SwipeAction.OnPlayAgainClick -> viewModelScope.launch { repository.rematch() }
            SwipeAction.OnBackToLobbyClick -> viewModelScope.launch { repository.backToLobby() }
        }
    }

    private fun <T> Flow<T>.collectInto(change: SwipeState.(T) -> SwipeState) {
        viewModelScope.launch { collect { value -> _state.update { it.change(value) } } }
    }

    /** Turning the phone shows the same arrow again, the time still counts from the first moment. */
    private fun onArrowShown(number: Int) {
        val round = _state.value.match?.round?.takeIf { it.number == number } ?: return
        if (shownRound?.first != round) shownRound = round to TimeSource.Monotonic.markNow()
    }

    private fun onSwipe(direction: MazeDirection) {
        val state = _state.value
        val (round, shownAt) = shownRound ?: return
        if (!state.canSwipe || state.match?.round != round) return
        val directions = state.ownSwipes + direction
        _state.update { it.copy(swipes = OwnSwipes(round = round.number, directions = directions)) }
        if (directions.size < round.swipesNeeded) return
        viewModelScope.launch {
            val isSent = repository.play(SwipeAnswer(round = round.number, directions = directions, reactionMillis = shownAt.elapsedNow().inWholeMilliseconds))
            if (!isSent) _state.update { it.copy(swipes = null) }
        }
    }
}
