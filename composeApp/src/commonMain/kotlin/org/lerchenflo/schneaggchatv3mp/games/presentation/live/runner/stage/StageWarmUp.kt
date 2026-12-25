package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.stage

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import io.github.erkko68.filament.compose.FilamentEffect
import io.github.erkko68.filament.compose.rememberFilamentScene
import io.github.erkko68.filament.compose.rememberRenderTargetTexture
import io.github.erkko68.filament.compose.scene.Fog
import io.github.erkko68.filament.compose.scene.Position
import io.github.erkko68.filament.compose.scene.rememberCameraState

private const val PICTURE_SIDE = 64

/**
 * Keeps the engine ready as long as this is shown. At first it draws [fill] a few times where nobody sees it, so the
 * graphics chip has already learned everything when the real picture comes. [fill] stands around the middle.
 */
@Composable
internal fun StageWarmUp(files: StageMaterialFiles, fill: (RunnerStage) -> Unit) {
    val engine = rememberStageEngine(files) ?: return
    var isWarm by remember(engine) { mutableStateOf(engine.isWarm) }
    if (!isWarm) {
        UnseenPictures(engine, fill) {
            engine.isWarm = true
            isWarm = true
        }
    }
}

@Composable
private fun UnseenPictures(engine: StageEngine, fill: (RunnerStage) -> Unit, onFinished: () -> Unit) {
    val scene = rememberFilamentScene(engine.filament) {
        FilamentEffect(engine) {
            val stage = RunnerStage(engine, scene).also(fill)
            val finished = FinishedPictures(engine.filament)
            onFrame {
                finished.check()
                if (finished.hasAny) onFinished()
            }
            onDispose {
                finished.close()
                stage.close()
            }
        }
    }
    rememberRenderTargetTexture(
        scene = scene,
        cameraState = rememberCameraState(initialEye = Position(0f, 3f, 6f), initialTarget = Position(0f, 0f, 0f)),
        width = PICTURE_SIDE,
        height = PICTURE_SIDE,
        postProcessing = StageLook.copy(fog = Fog()),
        shadows = StageShadows,
    )
}
