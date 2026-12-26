package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.world

import io.github.erkko68.filament.MaterialInstance
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.PICTURE_RADIUS
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.RunnerStage
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.StagePicture
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.StageThing
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.pictureDisc
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.shareBetween

private const val ABOVE_ROAD = 2.15f
private const val ABOVE_ROOF = 0.2f

/** Whoever drives beside the followed car can be seen well enough. From there on it grows to its size. */
private const val SHOWN_FROM = 9f
private const val GROWN_FROM = 13f

/** Farther away it stays as big as it is there. */
private const val FULL_SIZE_UNTIL = 16f
private const val SMALLEST = 0.8f
private const val BIGGEST = 2.2f

/** The round picture of a driver above the car, so one knows whom one rams. */
internal class DriverSigns(private val stage: RunnerStage, private val pictureOf: (userId: String) -> StagePicture?) {
    private class Sign(val thing: StageThing, val paint: MaterialInstance, var picture: StagePicture)

    private val mesh = pictureDisc().let { stage.pictureMesh(it.shape, it.pictureCorners) }
    private val signs = HashMap<String, Sign>()

    /** [from]: where the camera is along the road. */
    fun show(userId: String, car: DriverFigure, from: Float) {
        val distance = from - car.z
        val sign = signOf(userId) ?: return
        sign.thing.isShown = distance > SHOWN_FROM
        val size = (SMALLEST * distance / FULL_SIZE_UNTIL).coerceIn(SMALLEST, BIGGEST) * shareBetween(distance, SHOWN_FROM, GROWN_FROM)
        sign.thing.moveTo(car.x, maxOf(ABOVE_ROAD, car.height + ABOVE_ROOF) + PICTURE_RADIUS * size, car.z, scaleX = size)
    }

    fun hide(userId: String) {
        signs[userId]?.thing?.isShown = false
    }

    /** The first picture is often only a placeholder. */
    private fun signOf(userId: String): Sign? {
        val picture = pictureOf(userId) ?: return signs[userId]
        val sign = signs.getOrPut(userId) {
            val paint = stage.createPicturePaint(picture)
            Sign(stage.add(mesh, paint, castsShadow = false), paint, picture)
        }
        if (sign.picture !== picture) stage.changePicture(sign.paint, picture)
        sign.picture = picture
        return sign
    }
}
