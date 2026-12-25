package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world

import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.stage.RunnerStage
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.stage.StagePicture

private const val SAMPLE_PICTURE_SIDE = 64

/** One of each way of drawing that the race needs: a thing, a crowd and a profile picture, in the light of the day. */
internal fun RunnerStage.fillWithSample() {
    light(WorldColors.day)
    add(mesh(crateShape())).isShown = true
    addCrowd(mesh(coinShape()), size = 1).apply {
        place(0, x = -1.5f, y = 0.5f, z = 0f)
        commit()
        thing.isShown = true
    }
    val disc = pictureDisc()
    val picture = StagePicture(SAMPLE_PICTURE_SIDE, SAMPLE_PICTURE_SIDE, ByteArray(SAMPLE_PICTURE_SIDE * SAMPLE_PICTURE_SIDE * 4))
    add(pictureMesh(disc.shape, disc.pictureCorners), createPicturePaint(picture)).apply {
        moveTo(1.5f, 0.5f, 0f)
        isShown = true
    }
}
