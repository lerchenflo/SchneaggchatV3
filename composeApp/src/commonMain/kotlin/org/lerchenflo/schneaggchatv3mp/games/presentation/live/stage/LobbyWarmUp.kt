package org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalInspectionMode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import schneaggchatv3mp.composeapp.generated.resources.Res
import kotlin.time.Duration.Companion.milliseconds

/** The lobby has to be there first, then there is time for the graphics chip. */
private val WARM_UP_DELAY = 250.milliseconds

/**
 * For the lobby: gets the 3D picture ready, so that the race can begin without waiting for it. Shows nothing.
 *
 * @param isRaceOpen its own picture is being drawn, then this one would only be in the way.
 * @param prepare builds shapes, away from the main thread.
 */
@Composable
internal fun LobbyWarmUp(isRaceOpen: Boolean, prepare: suspend () -> Unit, fill: (RunnerStage, StageCamera) -> Unit) {
    if (LocalInspectionMode.current) return
    var isDue by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(WARM_UP_DELAY)
        isDue = true
        withContext(Dispatchers.Default) { prepare() }
    }
    if (!isDue) return
    // The race itself tells when this device can't show it
    val files by rememberMaterialFiles(onFailed = {})
    StageWarmUp(files = files ?: return, isPaused = isRaceOpen, fill = fill)
}

/** For a picture that is wanted before [LobbyWarmUp] is done. On the main thread a slow phone would stand still for seconds. */
@Composable
internal fun rememberIsPrepared(key: Any, prepare: suspend () -> Unit): State<Boolean> {
    val isPrepared = remember(key) { mutableStateOf(false) }
    LaunchedEffect(key) {
        withContext(Dispatchers.Default) { prepare() }
        isPrepared.value = true
    }
    return isPrepared
}

@Composable
internal fun rememberMaterialFiles(onFailed: () -> Unit): State<StageMaterialFiles?> = produceState<StageMaterialFiles?>(initialValue = null) {
    try {
        value = StageMaterialFiles(
            world = readMaterial("world"),
            picture = readMaterial("picture"),
            sky = readMaterial("sky"),
            lacquer = readMaterial("lacquer"),
            glass = readMaterial("glass"),
        )
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        onFailed()
    }
}

private suspend fun readMaterial(name: String): ByteArray = Res.readBytes("files/games/runner/runner_$name.filamat")
