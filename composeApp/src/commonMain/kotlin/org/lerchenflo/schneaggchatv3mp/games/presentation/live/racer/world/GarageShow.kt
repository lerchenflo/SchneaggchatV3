package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.world

import kotlinx.coroutines.CoroutineScope
import org.lerchenflo.schneaggchatv3mp.games.domain.live.CarLook
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.LightColor
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Point3
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.RunnerStage
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.StageCamera
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.StageShow
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.VehicleFigure
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** In the right lane next to the middle. */
private const val STANDS_AT_X = 1.75f
private const val COMES_FROM = 26f
private const val LEAVES_TO = -60f
private const val CHANGE_SECONDS = 0.8f

private const val ROUND_SECONDS = 32f

/** Begins with a look at its front. */
private const val FIRST_ANGLE = PI.toFloat() + 0.6f
private const val DISTANCE = 6.4f
private const val EYE_HEIGHT = 1.45f
private const val CAR_MIDDLE = 0.62f
private const val OPENING = 29f
private const val LONGEST_PICTURE_SECONDS = 0.1f

/** The [chosen] car on the road, seen from all sides. When another one is chosen, that one drives up and the first one leaves. */
internal class GarageShow(stage: RunnerStage, workshop: CoroutineScope, private val chosen: () -> CarLook) : StageShow {
    private class Parked(val figure: VehicleFigure) {
        var z = COMES_FROM

        fun moveTo(nextZ: Float) {
            figure.moveTo(STANDS_AT_X, nextZ, driven = (z - nextZ).coerceAtLeast(0f))
            z = nextZ
        }
    }

    private val mood = Daytime.DAY.mood
    private val garage = Garage(stage, workshop)
    private val cars = HashMap<Int, Parked>()
    private var coming: Parked? = null
    private var leaving: Parked? = null
    private var sinceChange = CHANGE_SECONDS
    private var angle = FIRST_ANGLE
    private var lastNanos: Long? = null

    init {
        stage.light(mood)
        stage.bend(0f, 0f, heading = 0f)
        RoadView(stage, seed = 0, finish = null).show(place = 0.0)
    }

    override fun play(nanos: Long, camera: StageCamera) {
        val seconds = lastNanos?.let { ((nanos - it) / 1e9f).coerceIn(0f, LONGEST_PICTURE_SECONDS) } ?: 0f
        lastNanos = nanos
        sinceChange = minOf(sinceChange + seconds, CHANGE_SECONDS)
        val look = chosen()
        val car = cars.getOrPut(look.model) { Parked(garage.driverCar(look).apply { switch(Daytime.DAY.lights()) }) }
        if (car !== coming) change(to = car)
        car.figure.paint(LightColor(look.color))
        moveCars()
        showFromAround(seconds, camera)
    }

    private fun change(to: Parked) {
        leaving?.figure?.isShown = false
        leaving = coming
        coming = to
        // The first one stands there already
        if (leaving != null) sinceChange = 0f
        to.z = COMES_FROM
    }

    private fun moveCars() {
        val share = sinceChange / CHANGE_SECONDS
        val left = 1f - share
        coming?.run {
            moveTo(COMES_FROM * left * left)
            figure.isNear = true
            figure.isShown = true
        }
        leaving?.run {
            moveTo(LEAVES_TO * share * share)
            figure.isShown = share < 1f
        }
    }

    private fun showFromAround(seconds: Float, camera: StageCamera) {
        angle += seconds / ROUND_SECONDS * 2 * PI.toFloat()
        camera.haze(mood)
        camera.lookFrom(
            eye = Point3(STANDS_AT_X + sin(angle) * DISTANCE, EYE_HEIGHT, cos(angle) * DISTANCE),
            target = Point3(STANDS_AT_X, CAR_MIDDLE, 0f),
            opening = OPENING,
        )
    }
}
