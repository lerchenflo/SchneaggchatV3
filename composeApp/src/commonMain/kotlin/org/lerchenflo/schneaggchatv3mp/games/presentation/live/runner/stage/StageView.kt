package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.stage

import androidx.compose.runtime.Composable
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

/** The 3D picture. It is redrawn all the time without composing anything again. */
@Composable
internal fun StageView(files: StageMaterialFiles, modifier: Modifier = Modifier, open: (RunnerStage) -> StageShow) {
    val currentOpen = rememberUpdatedState(open)
    val viewState = rememberFilamentViewState()
    val scene = rememberFilamentScene {
        FilamentEffect(files) {
            val stage = RunnerStage(engine, scene, files)
            val show = currentOpen.value(stage)
            var camera: StageCamera? = null
            onFrame { frame ->
                val view = viewState.view ?: return@onFrame
                val current = camera?.takeIf { it.view === view } ?: StageCamera(view).also { camera = it }
                show.play(frame.frameTimeNanos, current)
            }
            onDispose(stage::close)
        }
    }
    FilamentView(
        scene = scene,
        modifier = modifier,
        viewState = viewState,
        postProcessing = StageLook,
        shadows = Shadows.Pcf,
    )
}

/** Clear, strong colors like in a toy world, instead of the usual film look. */
private val StageLook = PostProcessing(
    colorGrade = ColorGrade(toneMapping = ToneMapping.PBRNeutral, saturation = 1.1f),
    antiAliasing = AntiAliasing(msaaEnabled = true, msaaSampleCount = 4, fxaaEnabled = false),
)
