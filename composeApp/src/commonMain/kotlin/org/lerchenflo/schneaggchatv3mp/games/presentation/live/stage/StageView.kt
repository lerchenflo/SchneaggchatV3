package org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import io.github.erkko68.filament.compose.FilamentEffect
import io.github.erkko68.filament.compose.FilamentView
import io.github.erkko68.filament.compose.rememberFilamentScene
import io.github.erkko68.filament.compose.rememberFilamentViewState
import io.github.erkko68.filament.compose.scene.PostProcessing
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Fills the stage once and then moves everything for each picture. */
internal fun interface StageShow {
    fun play(nanos: Long, camera: StageCamera)
}

/**
 * The 3D picture. It is redrawn all the time without composing anything again.
 *
 * @param key a new one opens a new show.
 * @param prepare builds shapes before the show opens, away from the main thread: a slow phone would stand still for seconds.
 * @param onShown the picture is there, whatever covered it can go.
 * @param onFailed this device can't show it, nothing will ever be seen here.
 * @param control what the player decides about the picture, the same one as long as the [key]. Null: they can't.
 * @param showsFrameRate small over the picture, how many pictures a second there are.
 * Keywords: 3d, stage, picture, frame rate, filament, show
 */
@Composable
internal fun StageView(
    files: StageMaterialFiles,
    key: Any,
    onShown: () -> Unit,
    onFailed: () -> Unit,
    modifier: Modifier = Modifier,
    look: PostProcessing = StageLook,
    prepare: suspend () -> Unit = {},
    control: PictureControl? = null,
    showsFrameRate: Boolean = true,
    open: (RunnerStage) -> StageShow,
) {
    val engine = rememberStageEngine(files)
    if (engine == null) {
        LaunchedEffect(Unit) { onFailed() }
        return
    }
    val isPrepared by rememberIsPrepared(engine, key, prepare)
    val frameRate = remember { FrameRate() }
    Box(modifier = modifier) {
        if (isPrepared) StagePictures(engine, key, onShown, Modifier.fillMaxSize(), look, control, frameRate, open)
        if (showsFrameRate) FrameRateText(frameRate, modifier = Modifier.align(Alignment.CenterStart))
    }
}

/** [LastingMeshes] go with their engine, so it has to be held already and every new one asks again. */
@Composable
private fun rememberIsPrepared(engine: StageEngine, key: Any, prepare: suspend () -> Unit): State<Boolean> {
    val isPrepared = remember(engine, key) { mutableStateOf(false) }
    LaunchedEffect(engine, key) {
        withContext(Dispatchers.Default) { prepare() }
        isPrepared.value = true
    }
    return isPrepared
}

/**
 * Draws the show for every picture of the display.
 * Keywords: draw, frame, filament, loop, camera, stage
 */
@Composable
private fun StagePictures(
    engine: StageEngine,
    key: Any,
    onShown: () -> Unit,
    modifier: Modifier,
    look: PostProcessing,
    control: PictureControl?,
    frameRate: FrameRate,
    open: (RunnerStage) -> StageShow,
) {
    val currentOpen = rememberUpdatedState(open)
    val currentOnShown = rememberUpdatedState(onShown)
    val viewState = rememberFilamentViewState()
    val picturesUntilShown = remember { mutableIntStateOf(0) }
    val scene = rememberFilamentScene(engine.filament) {
        FilamentEffect(key) {
            val stage = RunnerStage(engine, scene)
            val show = currentOpen.value(stage)
            val finished = FinishedPictures(engine.filament)
            var camera: StageCamera? = null
            var effort: PictureEffort? = null
            var lastNanos: Long? = null
            var isShown = false
            onFrame { frame ->
                if (!isShown) picturesUntilShown.intValue++
                val view = viewState.view ?: return@onFrame
                val current = camera?.takeIf { it.view === view } ?: StageCamera(engine.filament, view).also {
                    camera = it
                    effort = PictureEffort(view, control)
                }
                effort?.let { stage.quality = it.wanted }
                show.play(frame.frameTimeNanos, current)
                lastNanos?.takeIf { isShown }?.let { effort?.onPicture((frame.frameTimeNanos - it) / 1e9f) }
                lastNanos = frame.frameTimeNanos
                if (isShown) frameRate.onPicture(frame.frameTimeNanos)
                if (isShown || view.viewport.width <= 0) return@onFrame
                finished.check()
                isShown = finished.hasAny
                if (!isShown) return@onFrame
                engine.isWarm = true
                currentOnShown.value()
            }
            onDispose {
                finished.close()
                camera?.let { it.close(isViewThere = viewState.view === it.view) }
                stage.close()
            }
        }
    }
    FilamentView(
        scene = scene,
        // Android opens the surface only while it draws the window, and nothing else asks for that when animations are off
        modifier = modifier.drawBehind { picturesUntilShown.intValue },
        viewState = viewState,
        postProcessing = look,
        shadows = StageShadows,
    )
}
