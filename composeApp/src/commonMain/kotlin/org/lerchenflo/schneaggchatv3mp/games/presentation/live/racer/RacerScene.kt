package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalInspectionMode
import kotlin.math.abs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentity
import org.lerchenflo.schneaggchatv3mp.games.domain.live.CarLook
import org.lerchenflo.schneaggchatv3mp.games.domain.live.PictureQuality
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.KMH
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RacerPicture
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.NORMAL_LANES
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.RacerRace
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.FrameClock
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.hud.rememberStagePictures
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.world.Daytime
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.world.GarageShow
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.world.HandTurn
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.world.RacerMeshes
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.world.RacerShow
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.world.RacerWorldInput
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.world.fillWithRacerSample
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.world.lastingRoad
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.FrameRate
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.LobbyWarmUp
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.PictureControl
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.PictureMeasurement
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.StageView
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.rememberMaterialFiles

/**
 * The race in 3D from behind the car of [followedId].
 *
 * @param onFailed this device will never show it.
 * @param picture how beautiful it is, and [onMeasured] how fast that was.
 * Keywords: race, 3d, scene, car, camera, picture
 */
@Composable
internal fun RacerScene(
    race: RacerRace,
    steering: RacerSteering,
    followedId: String?,
    ownCar: CarLook,
    picture: RacerPicture,
    users: Map<String, UserIdentity>,
    serverNow: () -> Long,
    onShown: () -> Unit,
    onFailed: () -> Unit,
    onMeasured: (PictureMeasurement) -> Unit,
    frameRate: FrameRate,
    modifier: Modifier = Modifier,
) {
    if (LocalInspectionMode.current) {
        Box(modifier = modifier.background(MaterialTheme.colorScheme.surfaceContainerHighest))
        return
    }
    val workshop = rememberCoroutineScope()
    val files by rememberMaterialFiles(onFailed)
    val pictures by rememberUpdatedState(rememberStagePictures(users))
    val currentPicture by rememberUpdatedState(picture)
    val currentFollowedId by rememberUpdatedState(followedId)
    val control = rememberPictureControl(picture, onMeasured)
    val currentSteering by rememberUpdatedState(steering)
    // The other cars get their details during the race
    val prepare = suspend {
        RacerMeshes.prepare(race.rules.lanes, race.rules.hasRails)
        RacerMeshes.of(ownCar).detailed.prepare()
    }
    StageView(files = files ?: return, key = race, onShown = onShown, onFailed = onFailed, modifier = modifier, look = Daytime.of(race.startsAt).look, prepare = prepare, control = control, frameRate = frameRate) { stage ->
        val clock = FrameClock(serverNow)
        RacerShow(
            stage = stage,
            input = RacerWorldInput(
                race = race,
                serverTimeAt = clock::exactTimeAt,
                controls = { currentSteering.controls(kmh = race.own?.let { (abs(it.state.pace) / KMH).toFloat() } ?: 0f) },
                looksBack = { currentSteering.looksBack },
                isFromInside = { currentPicture.isFromInside },
                followedId = { currentFollowedId },
                pictureOf = { userId -> pictures[userId] },
            ),
            workshop = workshop,
        )
    }
}

/**
 * Always the same one, with the newest [picture] in it.
 * Keywords: picture, quality, control, remember, stage
 */
@Composable
private fun rememberPictureControl(picture: RacerPicture, onMeasured: (PictureMeasurement) -> Unit): PictureControl {
    val currentPicture by rememberUpdatedState(picture)
    val currentOnMeasured by rememberUpdatedState(onMeasured)
    return remember {
        object : PictureControl {
            override val chosen get() = currentPicture.chosen
            override val startsWith get() = currentPicture.recommended ?: PictureQuality.BEST
            override fun onMeasured(measurement: PictureMeasurement) = currentOnMeasured(measurement)
        }
    }
}

/**
 * The chosen car for the next race, or on a stand ([isOnStand]) after one. With [hand] one sees it from all sides.
 * Keywords: garage, car, 3d, stand, podium, turn
 */
@Composable
internal fun GarageScene(car: CarLook, hand: HandTurn, onShown: () -> Unit, onFailed: () -> Unit, modifier: Modifier = Modifier, isOnStand: Boolean = false) {
    if (LocalInspectionMode.current) return
    val workshop = rememberCoroutineScope()
    val currentCar by rememberUpdatedState(car)
    val files by rememberMaterialFiles(onFailed)
    StageView(files = files ?: return, key = Unit, onShown = onShown, onFailed = onFailed, modifier = modifier, look = Daytime.DAY.look, prepare = { RacerMeshes.prepare(NORMAL_LANES) }) { stage ->
        GarageShow(stage, workshop, hand, isOnStand, chosen = { currentCar })
    }
}

/**
 * For the lobby, see [LobbyWarmUp]. [lanes] and [hasRails]: as chosen for the next race.
 * Keywords: warm up, lobby, prepare, meshes, road, race
 */
@Composable
internal fun RacerWarmUp(isRaceOpen: Boolean, lanes: Int, hasRails: Boolean) {
    LobbyWarmUp(isRaceOpen, prepare = { RacerMeshes.prepare(lanes, hasRails) }, fill = ::fillWithRacerSample)
    // Somebody may change it while everybody is waiting
    LaunchedEffect(lanes, hasRails) { withContext(Dispatchers.Default) { lastingRoad(lanes, hasRails).prepare() } }
}
