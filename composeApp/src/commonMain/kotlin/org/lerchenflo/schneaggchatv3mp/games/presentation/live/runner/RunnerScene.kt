package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.unit.dp
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentity
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.RunnerRace
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.FrameClock
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.isComputer
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world.RunnerShow
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world.RunnerWorldInput
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world.WorldColors
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world.fillWithSample
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world.scenery.FirstSceneShapes
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world.scenery.SceneWorkshop
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.LobbyWarmUp
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.StagePicture
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.StageView
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.rememberMaterialFiles
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.toStagePicture
import org.lerchenflo.schneaggchatv3mp.sharedUi.map.drawPlaceholderPicture
import org.lerchenflo.schneaggchatv3mp.sharedUi.map.rememberPlayerPictures
import org.lerchenflo.schneaggchatv3mp.sharedUi.picture.rememberProfilePicturePlaceholder

private const val NANOS_PER_MILLI = 1_000_000L

/** On the shell of the snail, never large. */
private val SHELL_PICTURE_SIZE = 64.dp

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
    val files by rememberMaterialFiles(onFailed)
    val pictures by rememberUpdatedState(rememberShellPictures(users))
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

/** By user id; a robot for the computer players. */
@Composable
private fun rememberShellPictures(users: Map<String, UserIdentity>): Map<String, StagePicture> {
    val density = LocalDensity.current
    val placeholderPainter = rememberProfilePicturePlaceholder()
    val placeholder = remember(placeholderPainter, density) { drawPlaceholderPicture(density, placeholderPainter) }
    val storedPictures = remember(users) { users.filterValues { !it.isComputer }.mapValues { it.value.profilePictureUrl } }
    val icons = rememberPlayerPictures(storedPictures = storedPictures, placeholder = placeholder, size = SHELL_PICTURE_SIZE)
    val playerPictures = remember(icons) { icons.mapValues { it.value.bitmap.toStagePicture(WorldColors.pictureBackground) } }
    val robot = rememberRobotPicture()
    val robotPicture = remember(robot) { robot.toStagePicture(WorldColors.pictureBackground) }
    return remember(users, playerPictures, robotPicture) {
        playerPictures + users.filterValues { it.isComputer }.mapValues { robotPicture }
    }
}

@Composable
private fun rememberRobotPicture(): ImageBitmap {
    val density = LocalDensity.current
    val painter = rememberVectorPainter(Icons.Default.SmartToy)
    val background = MaterialTheme.colorScheme.primaryContainer
    val color = MaterialTheme.colorScheme.onPrimaryContainer
    return remember(density, painter, background, color) {
        drawPlaceholderPicture(density) {
            drawRect(background)
            with(painter) { draw(size, colorFilter = ColorFilter.tint(color)) }
        }
    }
}
