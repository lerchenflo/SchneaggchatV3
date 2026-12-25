package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.stage

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import io.github.erkko68.filament.Viewport

private const val PICTURE_SIDE = 64
private const val OPENING = 60f

/**
 * Keeps the engine ready as long as this is shown. At first it draws [fill] a few times where nobody sees it, so the
 * graphics chip has already learned everything when the real picture comes. [fill] stands around the middle.
 *
 * @param isPaused only keeps the engine and draws nothing.
 */
@Composable
internal fun StageWarmUp(files: StageMaterialFiles, isPaused: Boolean, fill: (RunnerStage, StageCamera) -> Unit) {
    val engine = rememberStageEngine(files) ?: return
    LaunchedEffect(engine, isPaused) {
        if (isPaused || engine.isWarm) return@LaunchedEffect
        StageEngine.borrowAgain()
        try {
            drawUnseen(engine, fill)
            engine.isWarm = true
        } finally {
            StageEngine.giveBack()
        }
    }
}

private suspend fun drawUnseen(engine: StageEngine, fill: (RunnerStage, StageCamera) -> Unit) {
    val filament = engine.filament
    val renderer = filament.createRenderer()
    val target = filament.createSwapChain(PICTURE_SIDE, PICTURE_SIDE)
    val scene = filament.createScene()
    val view = filament.createView().also {
        it.scene = scene
        it.viewport = Viewport(0, 0, PICTURE_SIDE, PICTURE_SIDE)
    }
    val colorGrading = view.applyStageLook(filament)
    val camera = StageCamera(filament, view)
    val stage = RunnerStage(engine, scene)
    val finished = FinishedPictures(filament)
    try {
        fill(stage, camera)
        camera.lookFrom(eye = Point3(0f, 3f, 6f), target = Point3.Zero, OPENING)
        while (!finished.hasAny) withFrameNanos { nanos ->
            finished.check()
            if (renderer.beginFrame(target, nanos)) {
                renderer.render(view)
                renderer.endFrame()
            }
        }
    } finally {
        finished.close()
        stage.close()
        camera.close(isViewThere = false)
        filament.destroy(view)
        filament.destroy(colorGrading)
        filament.destroy(scene)
        filament.destroy(target)
        filament.destroy(renderer)
    }
}
