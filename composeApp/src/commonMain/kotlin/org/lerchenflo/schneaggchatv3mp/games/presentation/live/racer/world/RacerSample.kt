package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.world

import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.NORMAL_LANES
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.LightColor
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.LitThings
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.RunnerStage
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.StageCamera

/** One of each way of drawing that the race needs, so the graphics chip knows them when it begins. */
internal fun fillWithRacerSample(stage: RunnerStage, camera: StageCamera) {
    camera.haze(Daytime.DAY.mood)
    stage.light(Daytime.DAY.mood)
    stage.add(stage.mesh(finishGate(NORMAL_LANES)), stage.createLacquer(LightColor(1f, 1f, 1f))).isShown = true
    stage.addCrowd(stage.mesh(sparkShape()), size = 1).apply {
        place(0, x = 0f, y = 0.5f, z = 0f)
        commit()
        thing.isShown = true
    }
    stage.addCrowd(stage.mesh(smokeShape()), size = 1, stage.glass, castsShadow = false).apply {
        place(0, x = 0f, y = 1f, z = 0f)
        commit()
        thing.isShown = true
    }
    stage.addBeam(LightColor(1f, 1f, 1f), reach = 10f, LitThings.ROAD).isShown = true
}
