package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.updateAndGet
import kotlinx.coroutines.launch
import org.lerchenflo.schneaggchatv3mp.app.SessionCache
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentityRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.GameDifficulty
import org.lerchenflo.schneaggchatv3mp.games.domain.GameSaveRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveConnectionState
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveGamesRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RunnerMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RunnerMove
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.BUTTON_SIDE_VERSION
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.ButtonSide
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.ButtonSideSlot
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.RunnerRace
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.observePlayers
import org.lerchenflo.schneaggchatv3mp.settings.domain.SettingsRepository
import org.lerchenflo.schneaggchatv3mp.utilities.device.AppVersion
import kotlin.time.Duration.Companion.milliseconds

/** The pictures move the race on. Without any, in the background, it still has to go on: nobody escapes a crash by putting the phone away. */
private const val LONGEST_WITHOUT_PICTURE_MILLIS = 300L
private val WATCHDOG_INTERVAL = 100.milliseconds

/** Snail Rush with everyone in the lobby. What happens in a race is decided in [RunnerRace], the server hears of it. */
class RunnerLiveViewModel(
    private val repository: LiveGamesRepository,
    userIdentityRepository: UserIdentityRepository,
    appVersion: AppVersion,
    private val gameSaves: GameSaveRepository,
    settingsRepository: SettingsRepository,
) : ViewModel() {

    val isDesktop: Boolean = appVersion.isDesktop()

    private val _state = MutableStateFlow(RunnerLiveState(ownUserId = SessionCache.requireLoggedIn()?.userId.orEmpty()))
    val state = _state.asStateFlow()

    /** They have to reach the server in their order. */
    private val moves = Channel<RunnerMove>(Channel.UNLIMITED)

    init {
        repository.lobby.collectInto { copy(lobby = it) }
        repository.connection.collectInto { copy(isReconnecting = it == LiveConnectionState.RECONNECTING) }
        settingsRepository.getDevSettingsFlow().collectInto { copy(showsFrameRate = it) }
        viewModelScope.launch { repository.match.collect { onMatch(it as? RunnerMatch) } }
        repository.observePlayers(userIdentityRepository) { match -> (match as? RunnerMatch).playerIds() }
            .collectInto { copy(users = it) }
        viewModelScope.launch {
            for (move in moves) if (!repository.play(move)) _state.value.race?.onLost(move)
        }
        viewModelScope.launch { keepRacing() }
        viewModelScope.launch { fetchButtonSide() }
    }

    fun serverNow(): Long = repository.serverNow()

    fun onAction(action: RunnerLiveAction) {
        val race = _state.value.race
        when (action) {
            is RunnerLiveAction.OnChangeLane -> race?.changeLane(action.side)
            RunnerLiveAction.OnJump -> race?.jump()
            RunnerLiveAction.OnDuck -> race?.duck()
            RunnerLiveAction.OnPush -> race?.push()
            RunnerLiveAction.OnRoadTap -> race?.pushWhoIsNear()
            RunnerLiveAction.OnThrowSlime -> race?.throwSlime()
            RunnerLiveAction.OnSwapSidesClick -> swapSides()
            RunnerLiveAction.OnWatchNextClick -> _state.update { it.copy(chosenWatchedId = it.nextWatchedId) }
            RunnerLiveAction.OnPlayAgainClick -> viewModelScope.launch { repository.rematch() }
            RunnerLiveAction.OnBackToLobbyClick -> viewModelScope.launch { repository.backToLobby() }
        }
    }

    private fun <T> Flow<T>.collectInto(change: RunnerLiveState.(T) -> RunnerLiveState) {
        viewModelScope.launch { collect { value -> _state.update { it.change(value) } } }
    }

    private fun onMatch(match: RunnerMatch?) = _state.update { it.copy(match = match, race = raceOf(match, known = it.race)).keepWatching() }

    /** The [known] one goes on until another match starts. */
    private fun raceOf(match: RunnerMatch?, known: RunnerRace?): RunnerRace? = when {
        match == null || match.runners.isEmpty() -> null
        known?.startsAt == match.startsAt -> known.also { it.follow(match) }
        else -> RunnerRace(match, _state.value.ownUserId, serverNow(), send = moves::trySend)
    }

    private suspend fun fetchButtonSide() {
        val last = gameSaves.load(ButtonSideSlot, ButtonSide.serializer(), BUTTON_SIDE_VERSION) ?: return
        _state.update { it.copy(buttonSide = last.data) }
    }

    private fun swapSides() {
        val side = _state.updateAndGet { it.copy(buttonSide = it.buttonSide.opposite) }.buttonSide
        gameSaves.saveAsync(ButtonSideSlot, ButtonSide.serializer(), BUTTON_SIDE_VERSION, GameDifficulty.MEDIUM, side)
    }

    private suspend fun keepRacing() {
        while (true) {
            delay(WATCHDOG_INTERVAL)
            val race = _state.value.race?.takeUnless { it.isOver } ?: continue
            val passed = serverNow() - race.startsAt - race.now
            if (passed > LONGEST_WITHOUT_PICTURE_MILLIS) race.advance(serverNow())
        }
    }

    private fun RunnerMatch?.playerIds(): List<String> =
        (this?.runners.orEmpty().map { it.userId } + this?.end?.standings.orEmpty().map { it.userId }).distinct()
}
