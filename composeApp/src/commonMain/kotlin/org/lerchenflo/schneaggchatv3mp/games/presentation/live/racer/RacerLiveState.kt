package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer

import androidx.compose.runtime.Stable
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentity
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BlinkerSide
import org.lerchenflo.schneaggchatv3mp.games.domain.live.CarLook
import org.lerchenflo.schneaggchatv3mp.games.domain.live.DriverStatus
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveGameId
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveLobby
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveMember
import org.lerchenflo.schneaggchatv3mp.games.domain.live.PictureQuality
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RacerOverview
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RacerPicture
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.RacerRace
import org.lerchenflo.schneaggchatv3mp.games.domain.live.toCarLook
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.world.DriverCars
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.PictureMeasurement

/** Everything the race screen shows, made by [RacerLiveViewModel]. What moves is in the [race]. */
@Stable
internal data class RacerLiveState(
    val ownUserId: String = "",
    val lobby: LiveLobby? = null,
    val isReconnecting: Boolean = false,
    /** To the server and back, null until it is measured. */
    val pingMillis: Int? = null,
    /** Null until the start is announced. */
    val overview: RacerOverview? = null,
    /** The running match with everything that moves, null without one. */
    val race: RacerRace? = null,
    /** For the next race, and in the running one if it was chosen before. */
    val ownCar: CarLook = CarLook(),
    /** The user picked [ownCar] and the lobby doesn't show it yet. */
    val isOwnCarNew: Boolean = false,
    /** What the user picked for each model, the others have the paint they come with. */
    val pickedPaints: Map<Int, Int> = emptyMap(),
    val users: Map<String, UserIdentity> = emptyMap(),
    /** Whom somebody without an own car looks at, until that one is done; null: the first one. */
    val chosenWatchedId: String? = null,
    /** Without the surroundings, for a slow device. */
    val picture: RacerPicture = RacerPicture(),
    /** What the player hears about a slow picture, null for nothing. */
    val slowPictureHelp: SlowPictureHelp? = null,
) {
    private val ownMember: LiveMember? get() = lobby?.members?.find { it.userId == ownUserId }

    private val toldCar: CarLook? get() = ownMember?.look?.toCarLook()

    /** The own car while the lobby takes one and doesn't have it yet. */
    val untoldCar: CarLook? get() = ownCar.takeIf {
        val isLobbyOfRace = lobby?.gameId == LiveGameId.RACER_LIVE && !lobby.isBusy && ownMember != null
        isLobbyOfRace && !isReconnecting && (toldCar == null || isOwnCarNew && toldCar != ownCar)
    }

    /**
     * Whatever car the lobby has for the user counts, unless they just picked another one. Two of these screens
     * of one user that both insist on their own car would change it back and forth for ever.
     */
    fun follow(lobby: LiveLobby?): RacerLiveState = copy(lobby = lobby).run {
        val told = toldCar
        when {
            told == null -> this
            told == ownCar -> copy(isOwnCarNew = false)
            isOwnCarNew -> this
            else -> copy(ownCar = told)
        }
    }

    fun choose(car: CarLook): RacerLiveState = copy(
        ownCar = car,
        isOwnCarNew = car != toldCar,
        pickedPaints = if (car.model == ownCar.model) pickedPaints + (car.model to car.paint) else pickedPaints,
    )

    /** The car that many places further in the garage. */
    fun carAfter(steps: Int): CarLook {
        val model = (ownCar.model + steps).mod(DriverCars.size)
        return CarLook(model, paint = pickedPaints[model] ?: DriverCars[model].paint)
    }

    /** What the others in the lobby drive in the next race, null as long as they chose nothing. */
    val otherCars: Map<String, CarLook?> get() = lobby?.players.orEmpty()
        .filter { it.userId != ownUserId }
        .associate { it.userId to it.look?.toCarLook() }

    /** Null for who only watches. */
    val own: DriverStatus? get() = overview?.statusOf(ownUserId)

    val isWatching: Boolean get() = own?.isDriving != true

    private val drivingIds: List<String> get() = overview?.drivers.orEmpty().filter { it.isDriving }.map { it.userId }

    val watchedId: String? get() = drivingIds.let { driving -> chosenWatchedId?.takeIf { it in driving } ?: driving.firstOrNull() }

    /** Stays with whom one watches, otherwise the picture jumps each time somebody else gets the lead. */
    fun keepWatching(): RacerLiveState = copy(chosenWatchedId = watchedId.takeIf { isWatching })

    val nextWatchedId: String? get() = drivingIds.let { driving -> driving.getOrNull(driving.indexOf(watchedId) + 1) ?: driving.firstOrNull() }
}

/** What the player does on the race screen, for [RacerLiveViewModel]. */
internal sealed interface RacerLiveAction {
    data class OnCarChoose(val car: CarLook) : RacerLiveAction
    data class OnLightHornHold(val isHeld: Boolean) : RacerLiveAction
    data object OnBoost : RacerLiveAction
    data object OnTrick : RacerLiveAction

    data object OnBackOnRoad : RacerLiveAction

    /** On a free ride: into the next car of the list. */
    data object OnNextCar : RacerLiveAction

    /** [button]: LEFT, RIGHT or HAZARD. */
    data class OnBlinkerPress(val button: BlinkerSide) : RacerLiveAction
    /** Null: automatic. */
    data class OnPictureQualityChoose(val quality: PictureQuality?) : RacerLiveAction
    data class OnDriversViewChange(val isFromInside: Boolean) : RacerLiveAction
    data class OnPictureMeasured(val measurement: PictureMeasurement) : RacerLiveAction

    /** The message about the slow picture goes away. [isDeclined]: the player doesn't want to be asked again. */
    data class OnSlowPictureDismiss(val isDeclined: Boolean) : RacerLiveAction
    data object OnWatchNextClick : RacerLiveAction
    data object OnPlayAgainClick : RacerLiveAction
    data object OnBackToLobbyClick : RacerLiveAction
}
