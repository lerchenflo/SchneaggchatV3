package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.stage

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import io.github.erkko68.filament.Engine
import io.github.erkko68.filament.compose.FilamentEffect
import io.github.erkko68.filament.compose.FilamentView
import io.github.erkko68.filament.compose.rememberFilamentScene
import io.github.erkko68.filament.compose.rememberFilamentViewState
import io.github.erkko68.filament.compose.scene.AntiAliasing
import io.github.erkko68.filament.compose.scene.ColorGrade
import io.github.erkko68.filament.compose.scene.PostProcessing
import io.github.erkko68.filament.compose.scene.Shadows
import io.github.erkko68.filament.compose.scene.ToneMapping

/** The first ones are still on their way to the screen, and slow because everything is new to the graphics chip. */
private const val PICTURES_UNTIL_SHOWN = 4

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
    val engine = rememberStageEngine()
    if (engine == null) {
        LaunchedEffect(Unit) { onFailed() }
    } else {
        StagePictures(engine, files, key, onShown, onFailed, modifier, open)
    }
}

@Composable
private fun StagePictures(
    engine: Engine,
    files: StageMaterialFiles,
    key: Any,
    onShown: () -> Unit,
    onFailed: () -> Unit,
    modifier: Modifier,
    open: (RunnerStage) -> StageShow,
) {
    val currentOpen = rememberUpdatedState(open)
    val currentOnShown = rememberUpdatedState(onShown)
    val currentOnFailed = rememberUpdatedState(onFailed)
    val viewState = rememberFilamentViewState()
    val scene = rememberFilamentScene(engine) {
        FilamentEffect(files, key) {
            val stage = RunnerStage.openOrNull(engine, scene, files)
            if (stage == null) {
                currentOnFailed.value()
                return@FilamentEffect
            }
            val show = currentOpen.value(stage)
            var camera: StageCamera? = null
            var pictures = 0
            onFrame { frame ->
                val view = viewState.view ?: return@onFrame
                val current = camera?.takeIf { it.view === view } ?: StageCamera(engine, view).also { camera = it }
                show.play(frame.frameTimeNanos, current)
                if (view.viewport.width > 0 && ++pictures == PICTURES_UNTIL_SHOWN) currentOnShown.value()
            }
            onDispose {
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
        shadows = if (canStageCastShadows) Shadows.Pcf else null,
    )
}

/** Clear, strong colors like in a toy world, instead of the usual film look. */
private val StageLook = PostProcessing(
    colorGrade = ColorGrade(toneMapping = ToneMapping.PBRNeutral, saturation = 1.1f),
    antiAliasing = AntiAliasing(msaaEnabled = true, msaaSampleCount = 4, fxaaEnabled = false),
)
