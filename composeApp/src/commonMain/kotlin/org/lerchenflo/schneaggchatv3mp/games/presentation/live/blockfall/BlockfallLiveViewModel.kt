package org.lerchenflo.schneaggchatv3mp.games.presentation.live.blockfall

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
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
import org.lerchenflo.schneaggchatv3mp.games.domain.GameDifficulty
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BlockfallBattle
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BlockfallMove
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveConnectionState
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveGamesRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveLobby
import org.lerchenflo.schneaggchatv3mp.games.domain.live.OwnBlockfallField
import org.lerchenflo.schneaggchatv3mp.games.domain.tetris.TetrisEngine
import org.lerchenflo.schneaggchatv3mp.games.domain.tetris.TetrisGame
import org.lerchenflo.schneaggchatv3mp.games.domain.tetris.TetrisLanding

/** Small enough for the soft drop to react at once. */
private val LOOP_RESOLUTION = 25.milliseconds

/** The own piece falls here and only its landings are sent; order of the pieces, garbage and who is out come from the server. */
class BlockfallLiveViewModel(
    private val repository: LiveGamesRepository,
    private val userIdentityRepository: UserIdentityRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(BlockfallLiveState(ownUserId = SessionCache.requireLoggedIn()?.userId.orEmpty()))
    val state = _state.asStateFlow()

    private val engine = TetrisEngine(pieceAt = { number -> _state.value.match?.pieces?.get(number) })

    private val battle: Flow<BlockfallBattle?> = repository.match.map { it as? BlockfallBattle }

    /** One after the other, so they arrive in the order they landed. */
    private val landings = Channel<TetrisLanding>(Channel.UNLIMITED)

    init {
        repository.lobby.collectInto { copy(lobby = it) }
        viewModelScope.launch { battle.collect(::onBattle) }
        viewModelScope.launch { for (landing in landings) repository.play(BlockfallMove(landing)) }
        viewModelScope.launch { runClock() }
        observePlayers()
    }

    fun serverNow(): Long = repository.serverNow()

    fun onAction(action: BlockfallLiveAction) {
        when (action) {
            is BlockfallLiveAction.OnMove -> if (isRunning()) updateGame { engine.apply(it, action.move) }
            BlockfallLiveAction.OnPlayAgainClick -> viewModelScope.launch { repository.rematch() }
            BlockfallLiveAction.OnBackToLobbyClick -> viewModelScope.launch { repository.backToLobby() }
        }
    }

    private fun <T> Flow<T>.collectInto(change: BlockfallLiveState.(T) -> BlockfallLiveState) {
        viewModelScope.launch { collect { value -> _state.update { it.change(value) } } }
    }

    /** The match is set before the field is worked out from it: the engine asks it for the pieces. */
    private fun onBattle(newBattle: BlockfallBattle?) {
        val before = _state.value
        val isNewMatch = newBattle?.startsAt != before.match?.startsAt
        _state.update { it.copy(match = newBattle, ownField = it.ownField.takeIf { !isNewMatch }) }

        val fighter = _state.value.ownFighter ?: return
        val hasLostLandings = newBattle?.lostLandings != before.match?.lostLandings
        if (!isNewMatch && !hasLostLandings && fighter == before.ownFighter) return
        _state.update { state ->
            val known = state.ownField ?: OwnBlockfallField(TetrisGame(difficulty = difficultyOf(state.lobby)))
            val field = if (hasLostLandings) known.withoutUnconfirmed() else known
            state.copy(ownField = field.confirmedBy(fighter, engine))
        }
    }

    private suspend fun runClock() {
        var lastTick = serverNow()
        while (true) {
            delay(LOOP_RESOLUTION)
            val now = serverNow()
            val elapsed = now - lastTick
            lastTick = now
            if (isRunning()) updateGame { engine.tick(it.copy(elapsedMillis = now - (_state.value.match?.startsAt ?: now)), elapsed) }
        }
    }

    /** Without a connection the piece waits: nothing that lands now would count. */
    private fun isRunning(): Boolean {
        val state = _state.value
        val match = state.match ?: return false
        return state.isPlaying && match.end == null && serverNow() >= match.startsAt &&
            repository.connection.value == LiveConnectionState.CONNECTED
    }

    private fun updateGame(change: (TetrisGame) -> TetrisGame) {
        val field = _state.value.ownField ?: return
        val newField = field.after(change(field.game))
        _state.update { it.copy(ownField = newField) }
        if (newField.unconfirmed.size > field.unconfirmed.size) landings.trySend(newField.unconfirmed.last())
    }

    private fun difficultyOf(lobby: LiveLobby?): GameDifficulty =
        GameDifficulty.entries.find { it.name == lobby?.settings?.get("difficulty") } ?: GameDifficulty.MEDIUM

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun observePlayers() {
        repository.lobby.map { lobby -> lobby?.members.orEmpty().map { it.userId }.toSet() }
            .combine(battle) { members, match -> members + match?.fighters.orEmpty().map { it.userId } }
            .distinctUntilChanged()
            .flatMapLatest { userIdentityRepository.observeUsers(it) }
            .collectInto { copy(users = it) }
    }
}
