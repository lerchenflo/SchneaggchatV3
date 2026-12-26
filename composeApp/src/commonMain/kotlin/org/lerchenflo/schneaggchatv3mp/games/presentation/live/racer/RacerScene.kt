package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalInspectionMode
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentity
import org.lerchenflo.schneaggchatv3mp.games.domain.live.CarLook
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.RacerRace
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.FrameClock
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.hud.rememberStagePictures
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.world.Daytime
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.world.GarageShow
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.world.RacerMeshes
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.world.RacerShow
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.world.RacerWorldInput
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.world.fillWithRacerSample
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.LobbyWarmUp
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.StageView
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.rememberIsPrepared
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.rememberMaterialFiles

private const val NANOS_PER_MILLI = 1_000_000L

/**
 * The race in 3D from behind the car of [followedId].
 *
 * @param onFailed this device will never show it.
 */
@Composable
internal fun RacerScene(
    race: RacerRace,
    steering: RacerSteering,
    followedId: String?,
    ownCar: CarLook,
    users: Map<String, UserIdentity>,
    serverNow: () -> Long,
    onShown: () -> Unit,
    onFailed: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (LocalInspectionMode.current) {
        Box(modifier = modifier.background(MaterialTheme.colorScheme.surfaceContainerHighest))
        return
    }
    val workshop = rememberCoroutineScope()
    // The other cars get their details during the race
    val areShapesReady by rememberIsPrepared(race) {
        RacerMeshes.prepare()
        RacerMeshes.of(ownCar).detailed.prepare()
    }
    if (!areShapesReady) return
    val files by rememberMaterialFiles(onFailed)
    val pictures by rememberUpdatedState(rememberStagePictures(users))
    val currentFollowedId by rememberUpdatedState(followedId)
    val currentSteering by rememberUpdatedState(steering)
    StageView(files = files ?: return, key = race, onShown = onShown, onFailed = onFailed, modifier = modifier, look = Daytime.of(race.startsAt).look) { stage ->
        val clock = FrameClock(serverNow)
        RacerShow(
            stage = stage,
            input = RacerWorldInput(
                race = race,
                serverTimeAt = { nanos -> clock.timeAt(nanos / NANOS_PER_MILLI) },
                controls = { currentSteering.controls() },
                followedId = { currentFollowedId },
                pictureOf = { userId -> pictures[userId] },
            ),
            workshop = workshop,
        )
    }
}

/** The chosen car for the next race, from all sides. */
@Composable
internal fun GarageScene(car: CarLook, onShown: () -> Unit, onFailed: () -> Unit, modifier: Modifier = Modifier) {
    if (LocalInspectionMode.current) return
    val workshop = rememberCoroutineScope()
    val currentCar by rememberUpdatedState(car)
    val areShapesReady by rememberIsPrepared(Unit) { RacerMeshes.prepare() }
    if (!areShapesReady) return
    val files by rememberMaterialFiles(onFailed)
    StageView(files = files ?: return, key = Unit, onShown = onShown, onFailed = onFailed, modifier = modifier, look = Daytime.DAY.look) { stage ->
        GarageShow(stage, workshop, chosen = { currentCar })
    }
}

/** For the lobby, see [LobbyWarmUp]. */
@Composable
internal fun RacerWarmUp(isRaceOpen: Boolean) = LobbyWarmUp(isRaceOpen, prepare = RacerMeshes::prepare, fill = ::fillWithRacerSample)
