package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentity
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.RunnerRace
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.FrameClock
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.isComputer
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.stage.StageMaterialFiles
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.stage.StagePicture
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.stage.StageView
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.stage.StageWarmUp
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.stage.toStagePicture
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world.RunnerShow
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world.RunnerWorldInput
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world.WorldColors
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world.fillWithSample
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world.scenery.FirstSceneShapes
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world.scenery.SceneWorkshop
import org.lerchenflo.schneaggchatv3mp.sharedUi.map.drawPlaceholderPicture
import org.lerchenflo.schneaggchatv3mp.sharedUi.map.rememberPlayerPictures
import org.lerchenflo.schneaggchatv3mp.sharedUi.picture.rememberProfilePicturePlaceholder
import schneaggchatv3mp.composeapp.generated.resources.Res
import kotlin.time.Duration.Companion.milliseconds

private const val NANOS_PER_MILLI = 1_000_000L

/** The lobby has to be there first, then there is time for the graphics chip. */
private val WARM_UP_DELAY = 250.milliseconds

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

/**
 * For the lobby: gets the 3D picture ready, so that the race can begin without waiting for it. Shows nothing.
 *
 * @param isRaceOpen its own picture is being drawn, then this one would only be in the way.
 */
@Composable
internal fun RunnerWarmUp(isRaceOpen: Boolean) {
    if (LocalInspectionMode.current) return
    var isDue by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(WARM_UP_DELAY)
        isDue = true
        withContext(Dispatchers.Default) { FirstSceneShapes }
    }
    if (!isDue) return
    // The race itself tells when this device can't show it
    val files by rememberMaterialFiles(onFailed = {})
    StageWarmUp(files = files ?: return, isPaused = isRaceOpen, fill = ::fillWithSample)
}

@Composable
private fun rememberMaterialFiles(onFailed: () -> Unit): State<StageMaterialFiles?> = produceState<StageMaterialFiles?>(initialValue = null) {
    try {
        value = StageMaterialFiles(world = readMaterial("world"), picture = readMaterial("picture"), sky = readMaterial("sky"), lacquer = readMaterial("lacquer"))
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        onFailed()
    }
}

private suspend fun readMaterial(name: String): ByteArray = Res.readBytes("files/games/runner/runner_$name.filamat")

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
