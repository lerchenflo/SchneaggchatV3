package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.stage

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import io.github.erkko68.filament.compose.FilamentEffect
import io.github.erkko68.filament.compose.FilamentView
import io.github.erkko68.filament.compose.rememberFilamentScene
import io.github.erkko68.filament.compose.rememberFilamentViewState
import io.github.erkko68.filament.compose.scene.AntiAliasing
import io.github.erkko68.filament.compose.scene.ColorGrade
import io.github.erkko68.filament.compose.scene.PostProcessing
import io.github.erkko68.filament.compose.scene.Shadows
import io.github.erkko68.filament.compose.scene.ToneMapping

/** Fills the stage once and then moves everything for each picture. */
internal fun interface StageShow {
    fun play(nanos: Long, camera: StageCamera)
}

/**
 * The 3D picture. It is redrawn all the time without composing anything again.
 *
 * @param key a new one opens a new show.
 * @param onShown the picture is there, whatever covered it can go.
 * @param onFailed this device can't show it, nothing will ever be seen here.
 */
@Composable
internal fun StageView(
    files: StageMaterialFiles,
    key: Any,
    onShown: () -> Unit,
    onFailed: () -> Unit,
    modifier: Modifier = Modifier,
    open: (RunnerStage) -> StageShow,
) {
    val engine = rememberStageEngine(files)
    if (engine == null) {
        LaunchedEffect(Unit) { onFailed() }
    } else {
        StagePictures(engine, key, onShown, modifier, open)
    }
}

@Composable
private fun StagePictures(
    engine: StageEngine,
    key: Any,
    onShown: () -> Unit,
    modifier: Modifier,
    open: (RunnerStage) -> StageShow,
) {
    val currentOpen = rememberUpdatedState(open)
    val currentOnShown = rememberUpdatedState(onShown)
    val viewState = rememberFilamentViewState()
    val scene = rememberFilamentScene(engine.filament) {
        FilamentEffect(key) {
            val stage = RunnerStage(engine, scene)
            val show = currentOpen.value(stage)
            val finished = FinishedPictures(engine.filament)
            var camera: StageCamera? = null
            var isShown = false
            onFrame { frame ->
                val view = viewState.view ?: return@onFrame
                val current = camera?.takeIf { it.view === view } ?: StageCamera(engine.filament, view).also { camera = it }
                show.play(frame.frameTimeNanos, current)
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
        modifier = modifier,
        viewState = viewState,
        postProcessing = StageLook,
        shadows = StageShadows,
    )
}

/** Clear, strong colors like in a toy world, instead of the usual film look. */
internal val StageLook = PostProcessing(
    colorGrade = ColorGrade(toneMapping = ToneMapping.PBRNeutral, saturation = 1.1f),
    antiAliasing = AntiAliasing(msaaEnabled = true, msaaSampleCount = 4, fxaaEnabled = false),
)

internal val StageShadows: Shadows? = Shadows.Pcf.takeIf { canStageCastShadows }
