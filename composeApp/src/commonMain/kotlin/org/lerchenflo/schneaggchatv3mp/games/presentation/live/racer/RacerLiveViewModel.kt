package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.lerchenflo.schneaggchatv3mp.app.SessionCache
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentityRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.live.CarLook
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveConnectionState
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveGamesRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RacerMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RacerMove
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.Controls
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.RacerRace
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.observePlayers
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.world.DriverCars
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.world.DriverPaints
import org.lerchenflo.schneaggchatv3mp.utilities.device.AppVersion
import kotlin.random.Random
import kotlin.time.Duration.Companion.milliseconds

/** The pictures move the race on. Without any, in the background, the car still rolls on: nobody escapes a crash by putting the phone away. */
private const val LONGEST_WITHOUT_PICTURE_MILLIS = 300L
private val WATCHDOG_INTERVAL = 100.milliseconds

/** Vollgas with everyone in the lobby. What happens in a race is decided in [RacerRace], the server hears of it. */
class RacerLiveViewModel(
    private val repository: LiveGamesRepository,
    userIdentityRepository: UserIdentityRepository,
    appVersion: AppVersion,
) : ViewModel() {

    val isDesktop: Boolean = appVersion.isDesktop()

    private val _state = MutableStateFlow(RacerLiveState(ownUserId = SessionCache.requireLoggedIn()?.userId.orEmpty()))
    val state = _state.asStateFlow()

    /** They have to reach the server in their order. */
    private val moves = Channel<RacerMove>(Channel.UNLIMITED)

    /** Another car in every race. */
    private val random = Random.Default

    init {
        repository.lobby.collectInto { copy(lobby = it) }
        repository.connection.collectInto { copy(isReconnecting = it == LiveConnectionState.RECONNECTING) }
        viewModelScope.launch { repository.match.collect { onMatch(it as? RacerMatch) } }
        repository.observePlayers(userIdentityRepository) { match -> (match as? RacerMatch).playerIds() }
            .collectInto { copy(users = it) }
        viewModelScope.launch { for (move in moves) repository.play(move) }
        viewModelScope.launch { keepRacing() }
    }

    fun serverNow(): Long = repository.serverNow()

    fun onAction(action: RacerLiveAction) {
        when (action) {
            RacerLiveAction.OnLightHorn -> _state.value.race?.flashLights()
            RacerLiveAction.OnBoost -> _state.value.race?.boost()
            RacerLiveAction.OnWatchNextClick -> _state.update { it.copy(chosenWatchedId = it.nextWatchedId) }
            RacerLiveAction.OnPlayAgainClick -> viewModelScope.launch { repository.rematch() }
            RacerLiveAction.OnBackToLobbyClick -> viewModelScope.launch { repository.backToLobby() }
        }
    }

    private fun <T> Flow<T>.collectInto(change: RacerLiveState.(T) -> RacerLiveState) {
        viewModelScope.launch { collect { value -> _state.update { it.change(value) } } }
    }

    /** Most news only move cars, then the state stays the same and nothing is composed again. */
    private fun onMatch(match: RacerMatch?) {
        val race = raceOf(match, known = _state.value.race)
        _state.update { it.copy(overview = match?.overview, race = race).keepWatching() }
    }

    /** The [known] one goes on until another match starts. */
    private fun raceOf(match: RacerMatch?, known: RacerRace?): RacerRace? = when {
        match == null || match.overview.drivers.isEmpty() -> null
        known?.startsAt == match.overview.startsAt -> known.also { it.follow(match) }
        else -> RacerRace(match, _state.value.ownUserId, serverNow(), send = moves::trySend).also(::chooseCar)
    }

    private fun chooseCar(race: RacerRace) {
        if (race.own == null || race.now >= 0) return
        val car = CarLook(random.nextInt(DriverCars.size), random.nextInt(DriverPaints.size))
        _state.update { it.copy(ownCar = car) }
        moves.trySend(RacerMove.ChooseCar(car))
    }

    private suspend fun keepRacing() {
        while (true) {
            delay(WATCHDOG_INTERVAL)
            val race = _state.value.race?.takeUnless { it.isOver } ?: continue
            val passed = serverNow() - race.startsAt - race.now
            if (passed <= LONGEST_WITHOUT_PICTURE_MILLIS) continue
            race.control(Controls())
            race.advance(serverNow())
        }
    }

    private fun RacerMatch?.playerIds(): List<String> =
        (this?.overview?.drivers.orEmpty().map { it.userId } + this?.overview?.end?.standings.orEmpty().map { it.userId }).distinct()
}
