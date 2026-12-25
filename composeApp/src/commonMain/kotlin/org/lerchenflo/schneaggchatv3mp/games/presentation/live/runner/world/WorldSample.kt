package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world

import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world.scenery.FirstScene
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world.scenery.look
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.LightColor
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.RunnerStage
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.StageCamera
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.StagePicture
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.pictureDisc

private const val SAMPLE_PICTURE_SIDE = 64

/** One of each way of drawing that the race needs: a thing, a vehicle, a crowd and a profile picture, in the light of the day. */
internal fun fillWithSample(stage: RunnerStage, camera: StageCamera) {
    camera.haze(FirstScene.look.mood)
    stage.light(FirstScene.look.mood)
    stage.add(stage.mesh(crateShape())).isShown = true
    stage.add(stage.mesh(vanShape(isOncoming = false)), stage.createLacquer(LightColor(1f, 1f, 1f))).apply {
        moveTo(-3f, 0f, 0f)
        isShown = true
    }
    stage.addCrowd(stage.mesh(coinShape()), size = 1).apply {
        place(0, x = -1.5f, y = 0.5f, z = 0f)
        commit()
        thing.isShown = true
    }
    val disc = pictureDisc()
    val picture = StagePicture(SAMPLE_PICTURE_SIDE, SAMPLE_PICTURE_SIDE, ByteArray(SAMPLE_PICTURE_SIDE * SAMPLE_PICTURE_SIDE * 4))
    stage.add(stage.pictureMesh(disc.shape, disc.pictureCorners), stage.createPicturePaint(picture)).apply {
        moveTo(1.5f, 0.5f, 0f)
        isShown = true
    }
}
