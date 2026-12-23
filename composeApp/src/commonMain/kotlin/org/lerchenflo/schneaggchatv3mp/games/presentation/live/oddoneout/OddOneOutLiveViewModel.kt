package org.lerchenflo.schneaggchatv3mp.games.presentation.live.oddoneout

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
import org.lerchenflo.schneaggchatv3mp.games.domain.live.OddOneOutRace
import org.lerchenflo.schneaggchatv3mp.games.domain.live.OddOneOutTap
import org.lerchenflo.schneaggchatv3mp.games.domain.live.OddRound
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.observePlayers

/** Odd One Out with everyone in the lobby. The server decides who was the fastest, this measures the own reaction. */
class OddOneOutLiveViewModel(
    private val repository: LiveGamesRepository,
    userIdentityRepository: UserIdentityRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(OddOneOutLiveState(ownUserId = SessionCache.requireLoggedIn()?.userId.orEmpty()))
    val state = _state.asStateFlow()

    private val race: Flow<OddOneOutRace?> = repository.match.map { it as? OddOneOutRace }

    /** The round whose grid is on the screen, and since when. */
    private var shownRound: Pair<OddRound, TimeMark>? = null

    init {
        repository.lobby.collectInto { copy(lobby = it) }
        // The next match counts its rounds from the start again
        race.collectInto { copy(match = it, sentTap = sentTap.takeIf { _ -> it != null }) }
        repository.observePlayers(userIdentityRepository) { match -> (match as? OddOneOutRace)?.standings.orEmpty().map { it.userId } }
            .collectInto { copy(users = it) }
        // A tap sent right before the connection was lost may never have arrived; if it did, the server says so
        repository.connection.filter { it == LiveConnectionState.CONNECTED }.collectInto { copy(sentTap = null) }
    }

    fun serverNow(): Long = repository.serverNow()

    fun onAction(action: OddOneOutLiveAction) {
        when (action) {
            is OddOneOutLiveAction.OnGridShown -> onGridShown(action.round)
            is OddOneOutLiveAction.OnTileClick -> onTileClick(action.index)
            OddOneOutLiveAction.OnPlayAgainClick -> viewModelScope.launch { repository.rematch() }
            OddOneOutLiveAction.OnBackToLobbyClick -> viewModelScope.launch { repository.backToLobby() }
        }
    }

    private fun <T> Flow<T>.collectInto(change: OddOneOutLiveState.(T) -> OddOneOutLiveState) {
        viewModelScope.launch { collect { value -> _state.update { it.change(value) } } }
    }

    /** Turning the phone shows the same grid again, the time still counts from the first moment. */
    private fun onGridShown(number: Int) {
        val round = _state.value.match?.round?.takeIf { it.number == number } ?: return
        if (shownRound?.first != round) shownRound = round to TimeSource.Monotonic.markNow()
    }

    private fun onTileClick(index: Int) {
        val state = _state.value
        val (round, shownAt) = shownRound ?: return
        if (!state.canTap || state.match?.round != round) return
        val tap = OddOneOutTap(round = round.number, index = index, reactionMillis = shownAt.elapsedNow().inWholeMilliseconds)
        _state.update { it.copy(sentTap = tap) }
        viewModelScope.launch {
            val isSent = repository.play(tap)
            if (!isSent) _state.update { it.copy(sentTap = null) }
        }
    }
}
