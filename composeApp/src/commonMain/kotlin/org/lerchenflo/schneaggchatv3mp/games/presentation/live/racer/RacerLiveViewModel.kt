package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.lerchenflo.schneaggchatv3mp.app.SessionCache
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentityRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.GameDifficulty
import org.lerchenflo.schneaggchatv3mp.games.domain.GameSaveRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.CARS
import org.lerchenflo.schneaggchatv3mp.games.domain.live.CarLook
import org.lerchenflo.schneaggchatv3mp.games.domain.live.ChosenCars
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LAST_CAR_VERSION
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LastCarSlot
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveConnectionState
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveGamesRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RacerMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RacerMove
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RACER_PICTURE_VERSION
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RacerPicture
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RacerPictureSlot
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.Controls
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.RacerRace
import org.lerchenflo.schneaggchatv3mp.games.domain.live.toLiveLook
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.observePlayers
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.world.DriverCars
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.PictureMeasurement
import org.lerchenflo.schneaggchatv3mp.utilities.device.AppVersion
import kotlin.random.Random
import kotlin.time.Duration.Companion.milliseconds

/** The pictures move the race on. Without any, in the background, the car still rolls on: nobody escapes a crash by putting the phone away. */
private const val LONGEST_WITHOUT_PICTURE_MILLIS = 300L
private val WATCHDOG_INTERVAL = 100.milliseconds

private const val STAYS_ON_CAR_MILLIS = 600L

/** Brennerautobahn with everyone in the lobby. What happens in a race is decided in [RacerRace], the server hears of it. */
class RacerLiveViewModel(
    private val repository: LiveGamesRepository,
    userIdentityRepository: UserIdentityRepository,
    appVersion: AppVersion,
    private val gameSaves: GameSaveRepository,
) : ViewModel() {

    val isDesktop: Boolean = appVersion.isDesktop()

    private var slowPictures = SlowPictureWatch()

    private val _state = MutableStateFlow(RacerLiveState(ownUserId = SessionCache.requireLoggedIn()?.userId.orEmpty(), ownCar = anyCar()))
    internal val state = _state.asStateFlow()

    /** They have to reach the server in their order. */
    private val moves = Channel<RacerMove>(Channel.UNLIMITED)

    init {
        repository.lobby.collectInto { follow(it) }
        repository.connection.collectInto { copy(isReconnecting = it == LiveConnectionState.RECONNECTING) }
        repository.pingMillis.collectInto { copy(pingMillis = it) }
        viewModelScope.launch { repository.match.collect { onMatch(it as? RacerMatch) } }
        repository.observePlayers(userIdentityRepository) { match -> (match as? RacerMatch).playerIds() }
            .collectInto { copy(users = it) }
        viewModelScope.launch { for (move in moves) repository.play(move) }
        viewModelScope.launch { keepRacing() }
        viewModelScope.launch { fetchPicture() }
        viewModelScope.launch {
            fetchLastCar()
            tellOwnCar()
        }
    }

    fun serverNow(): Long = repository.serverNow()

    /**
     * Everything the player does, and what the screen measures.
     * Keywords: action, input, button, race, click
     */
    internal fun onAction(action: RacerLiveAction) {
        when (action) {
            is RacerLiveAction.OnCarChoose -> chooseForNextRace(action.car)
            is RacerLiveAction.OnLightHornHold -> _state.value.race?.holdLightHorn(action.isHeld)
            RacerLiveAction.OnBoost -> _state.value.race?.boost()
            RacerLiveAction.OnTrick -> _state.value.race?.trick()
            RacerLiveAction.OnBackOnRoad -> _state.value.race?.backOnRoad()
            RacerLiveAction.OnNextCar -> takeNextCar()
            is RacerLiveAction.OnBlinkerPress -> _state.value.race?.blink(action.button)
            is RacerLiveAction.OnPictureQualityChoose -> choosePicture(_state.value.picture.copy(chosen = action.quality))
            is RacerLiveAction.OnDriversViewChange -> keepPicture(_state.value.picture.copy(isFromInside = action.isFromInside))
            is RacerLiveAction.OnPictureMeasured -> onPictureMeasured(action.measurement)
            is RacerLiveAction.OnSlowPictureDismiss -> dismissSlowPicture(action.isDeclined)
            RacerLiveAction.OnWatchNextClick -> _state.update { it.copy(chosenWatchedId = it.nextWatchedId) }
            RacerLiveAction.OnPlayAgainClick -> viewModelScope.launch { repository.rematch() }
            RacerLiveAction.OnBackToLobbyClick -> viewModelScope.launch { repository.backToLobby() }
        }
    }

    private fun takeNextCar() {
        val race = _state.value.race ?: return
        val own = race.own ?: return
        val look = race.lookOf(own)
        val car = look.copy(model = (look.model + 1) % CARS.size)
        chooseForNextRace(car)
        moves.trySend(RacerMove.ChooseCar(car))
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
        else -> RacerRace(match, _state.value.ownUserId, serverNow(), send = moves::trySend).also(::chooseCar).also { slowPictures = SlowPictureWatch() }
    }

    /** Only if the race doesn't begin with the car that was told in the lobby, as with an older server. */
    private fun chooseCar(race: RacerRace) {
        val own = race.own ?: return
        val car = _state.value.ownCar
        if (race.now < 0 && race.lookOf(own) != car) moves.trySend(RacerMove.ChooseCar(car))
    }

    /** Waits until somebody stays on a car, most are only tapped past. */
    private suspend fun tellOwnCar() = _state.map { it.untoldCar }.distinctUntilChanged().collectLatest { car ->
        if (car == null || !repository.takesLooks) return@collectLatest
        delay(STAYS_ON_CAR_MILLIS)
        repository.setLook(car.toLiveLook())
    }

    /** Whoever never chose one gets any. */
    private suspend fun fetchLastCar() {
        val last = gameSaves.load(LastCarSlot, ChosenCars.serializer(), LAST_CAR_VERSION)?.data ?: return
        val car = CarLook(last.model, last.paint)
        _state.update { it.copy(ownCar = car, pickedPaints = last.paints + (car.model to car.paint)).follow(it.lobby) }
    }

    private fun chooseForNextRace(car: CarLook) {
        _state.update { it.choose(car) }
        val chosen = ChosenCars(car.model, car.paint, _state.value.pickedPaints)
        gameSaves.saveAsync(LastCarSlot, ChosenCars.serializer(), LAST_CAR_VERSION, GameDifficulty.MEDIUM, chosen)
    }

    private suspend fun fetchPicture() {
        val picture = gameSaves.load(RacerPictureSlot, RacerPicture.serializer(), RACER_PICTURE_VERSION)?.data ?: return
        _state.update { it.copy(picture = picture) }
    }

    /**
     * Keeps what the device manages for the next races and tells the player when it is slow.
     * Keywords: fps, frame rate, slow, automatic, propose, recommended, quality
     */
    private fun onPictureMeasured(measurement: PictureMeasurement) {
        val picture = _state.value.picture
        if (measurement.recommended != picture.recommended) keepPicture(picture.copy(recommended = measurement.recommended))
        val help = slowPictures.follow(measurement, picture.chosen) ?: return
        if (help.isSwitched || !picture.isProposalDeclined) _state.update { it.copy(slowPictureHelp = help) }
    }

    /**
     * What the player decided, the message about a slow picture is answered with it.
     * Keywords: choose, picture, quality, player, setting
     */
    private fun choosePicture(picture: RacerPicture) {
        _state.update { it.copy(slowPictureHelp = null) }
        keepPicture(picture)
    }

    /**
     * Takes the message away, unanswered it may come again in the next race.
     * Keywords: dismiss, decline, message, proposal, slow
     */
    private fun dismissSlowPicture(isDeclined: Boolean) = choosePicture(_state.value.picture.run { copy(isProposalDeclined = isProposalDeclined || isDeclined) })

    /**
     * Shows the [picture] and saves it for the next races.
     * Keywords: save, store, picture, setting, quality
     */
    private fun keepPicture(picture: RacerPicture) {
        _state.update { it.copy(picture = picture) }
        gameSaves.saveAsync(RacerPictureSlot, RacerPicture.serializer(), RACER_PICTURE_VERSION, GameDifficulty.MEDIUM, picture)
    }

    private suspend fun keepRacing() {
        while (true) {
            delay(WATCHDOG_INTERVAL)
            val race = _state.value.race?.takeUnless { it.isOver } ?: continue
            val passed = serverNow() - race.startsAt - race.now
            if (passed <= LONGEST_WITHOUT_PICTURE_MILLIS) continue
            race.control(Controls())
            race.advance(serverNow().toDouble())
        }
    }

    private fun anyCar() = Random.nextInt(DriverCars.size).let { model -> CarLook(model, DriverCars[model].paint) }

    private fun RacerMatch?.playerIds(): List<String> =
        (this?.overview?.drivers.orEmpty().map { it.userId } + this?.overview?.end?.standings.orEmpty().map { it.userId }).distinct()
}
