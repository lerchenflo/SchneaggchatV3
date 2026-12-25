package org.lerchenflo.schneaggchatv3mp.games.presentation.live.elements

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.lerchenflo.schneaggchatv3mp.app.SessionCache
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentityRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.live.ElementsMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.ElementsMove
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveConnectionState
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveGamesRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.live.elements.ElementsPlay
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.observePlayers
import org.lerchenflo.schneaggchatv3mp.utilities.device.AppVersion

/** The pictures move the level on. Without any, in the background, a figure on a lift still has to go with it. */
private const val LONGEST_WITHOUT_PICTURE_MILLIS = 300L
private val WATCHDOG_INTERVAL = 100.milliseconds

/** Fire & Water with everyone in the lobby. The own figure is moved by [ElementsPlay], the server hears of it and moves the machines. */
class ElementsViewModel(
    private val repository: LiveGamesRepository,
    userIdentityRepository: UserIdentityRepository,
    appVersion: AppVersion,
) : ViewModel() {

    val hasKeyboard: Boolean = appVersion.isDesktop()

    private val _state = MutableStateFlow(ElementsState(ownUserId = SessionCache.requireLoggedIn()?.userId.orEmpty()))
    val state = _state.asStateFlow()

    /** They have to reach the server in their order. */
    private val moves = Channel<ElementsMove>(Channel.UNLIMITED)

    init {
        repository.lobby.collectInto { copy(lobby = it) }
        viewModelScope.launch { repository.connection.collect(::onConnection) }
        viewModelScope.launch { repository.match.collect { onMatch(it as? ElementsMatch) } }
        repository.observePlayers(userIdentityRepository) { match -> (match as? ElementsMatch).playerIds() }
            .collectInto { copy(users = it) }
        viewModelScope.launch { repository.refusals.collect { _state.value.play?.giveGemsBack() } }
        viewModelScope.launch { for (move in moves) repository.play(move) }
        viewModelScope.launch { keepPlaying() }
    }

    fun serverNow(): Long = repository.serverNow()

    fun onAction(action: ElementsAction) {
        val epoch = _state.value.match?.stage?.epoch
        when (action) {
            is ElementsAction.OnSteer -> _state.value.play?.input = action.input
            is ElementsAction.OnAgainClick -> if (epoch != null) moves.trySend(ElementsMove.WantAgain(epoch, action.isWanted))
            is ElementsAction.OnGiveUpClick -> if (epoch != null) moves.trySend(ElementsMove.GiveUp(epoch, action.isWanted))
            ElementsAction.OnPlayAgainClick -> viewModelScope.launch { repository.rematch() }
            ElementsAction.OnBackToLobbyClick -> viewModelScope.launch { repository.backToLobby() }
        }
    }

    private fun <T> Flow<T>.collectInto(change: ElementsState.(T) -> ElementsState) {
        viewModelScope.launch { collect { value -> _state.update { it.change(value) } } }
    }

    private fun onConnection(connection: LiveConnectionState) {
        val isBack = _state.value.isReconnecting && connection == LiveConnectionState.CONNECTED
        _state.update { it.copy(isReconnecting = connection == LiveConnectionState.RECONNECTING) }
        if (isBack) _state.value.play?.tellAgain()
    }

    private fun onMatch(match: ElementsMatch?) {
        val play = playOf(match, known = _state.value.play)
        _state.update { it.copy(match = match, play = play) }
    }

    /** The [known] one goes on until the level starts again or another one does. */
    private fun playOf(match: ElementsMatch?, known: ElementsPlay?): ElementsPlay? {
        val stage = match?.stage ?: return null
        if (known != null && known.isStillOf(stage)) return known.also { it.follow(match) }
        return ElementsPlay(match, stage, _state.value.ownUserId, send = moves::trySend).also { it.input = known?.input ?: it.input }
    }

    private suspend fun keepPlaying() {
        while (true) {
            delay(WATCHDOG_INTERVAL)
            val play = _state.value.play ?: continue
            if (serverNow() - play.now > LONGEST_WITHOUT_PICTURE_MILLIS) play.advance(serverNow())
        }
    }

    private fun ElementsMatch?.playerIds(): List<String> =
        (this?.stage?.players.orEmpty().map { it.userId } + this?.end?.teams.orEmpty().flatMap { it.userIds }).distinct()
}
