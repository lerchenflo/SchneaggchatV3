package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world

import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.RunnerScene
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.stage.RunnerStage
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.stage.StageCamera
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.stage.mix
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world.scenery.FirstScene
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world.scenery.look

private const val CHANGE_SECONDS = 1.5f

/** Light, sky and haze. They change slowly from one scene to the next. */
internal class SkyView(private val stage: RunnerStage) {
    private var scene = FirstScene
    private var shown = FirstScene.look.mood
    private var before = shown
    private var share = 1f
    private var hazyCamera: StageCamera? = null

    init {
        stage.light(shown)
    }

    fun show(scene: RunnerScene, seconds: Float, camera: StageCamera) {
        if (scene != this.scene) {
            this.scene = scene
            before = shown
            share = 0f
        }
        if (share < 1f) {
            share = (share + seconds / CHANGE_SECONDS).coerceAtMost(1f)
            shown = before.mix(scene.look.mood, share)
            stage.light(shown)
            hazyCamera = null
        }
        if (camera === hazyCamera) return
        camera.haze(shown)
        hazyCamera = camera
    }
}
