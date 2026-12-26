package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner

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
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.RunnerRace
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.FrameClock
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.hud.rememberStagePictures
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world.RunnerShow
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world.RunnerWorldInput
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world.fillWithSample
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world.scenery.FirstSceneShapes
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world.scenery.SceneWorkshop
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.LobbyWarmUp
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.StageView
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.rememberIsPrepared
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.rememberMaterialFiles

private const val NANOS_PER_MILLI = 1_000_000L

/**
 * The race in 3D from behind the runner [followedId].
 *
 * @param onFailed this device will never show it.
 */
@Composable
internal fun RunnerScene(
    race: RunnerRace,
    followedId: String?,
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
    val areShapesReady by rememberIsPrepared(race) { FirstSceneShapes }
    if (!areShapesReady) return
    val files by rememberMaterialFiles(onFailed)
    val pictures by rememberUpdatedState(rememberStagePictures(users))
    val currentFollowedId by rememberUpdatedState(followedId)
    val scope = rememberCoroutineScope()
    StageView(files = files ?: return, key = race, onShown = onShown, onFailed = onFailed, modifier = modifier) { stage ->
        val clock = FrameClock(serverNow)
        RunnerShow(
            stage = stage,
            input = RunnerWorldInput(
                race = race,
                serverTimeAt = { nanos -> clock.timeAt(nanos / NANOS_PER_MILLI) },
                followedId = { currentFollowedId },
                pictureOf = { userId -> pictures[userId] },
                workshop = SceneWorkshop(scope),
            ),
        )
    }
}

/** For the lobby, see [LobbyWarmUp]. */
@Composable
internal fun RunnerWarmUp(isRaceOpen: Boolean) = LobbyWarmUp(isRaceOpen, prepare = { FirstSceneShapes }, fill = ::fillWithSample)
