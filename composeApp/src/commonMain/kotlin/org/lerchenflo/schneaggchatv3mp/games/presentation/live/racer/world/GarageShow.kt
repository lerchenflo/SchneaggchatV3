package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.world

import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.CoroutineScope
import org.lerchenflo.schneaggchatv3mp.games.domain.live.CarLook
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.NORMAL_LANES
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.STRAIGHT_ROAD
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Follower
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.LightColor
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.MeshShape
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Point3
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.RunnerStage
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.StageCamera
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.StageShow
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.meshShape
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.Detail
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.VehicleFigure
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** In the right lane next to the middle. */
private const val STANDS_AT_X = 1.75f
private const val BEHIND = 26f
private const val AHEAD = -60f
private const val CHANGE_SECONDS = 0.8f

/** The camera swings on one side of the car from its front corner to its rear corner and back, the way is free for the next one. */
private const val SWING_SECONDS = 26f
private const val BESIDE = 1.5f * PI.toFloat()
private const val SWING = 1.05f

private const val DISTANCE = 7.6f

/** Longer cars are seen from further away. */
private const val NORMAL_LENGTH = 4.5f

/** In a narrower picture it stands further away. */
private const val WIDE_ASPECT = 2.1f
private const val EYE_HEIGHT = 1.45f

/** Of the height of a car, there the camera looks. */
private const val MIDDLE_SHARE = 0.43f
private const val MIDDLE_SECONDS = 0.2f
private const val OPENING = 29f
private const val LONGEST_PICTURE_SECONDS = 0.1f

/** Short: when another car is chosen the camera has to be out of its way. */
private const val TURN_SECONDS = 0.1f

/** How far somebody has turned the car by hand, in radians. */
internal class HandTurn {
    var angle = 0f
        private set

    fun turnBy(angle: Float) {
        this.angle += angle
    }

    fun reset() {
        angle = 0f
    }
}

private const val STAND_HEIGHT = 0.4f
private const val STAND_RADIUS = 3.5f
private val StandTop = Color(0xFF3A3F47)
private val StandEdge = Color(0xFFE0B13A)

/** Round and low, for the car at the end of a race. */
private fun standShape(): MeshShape = meshShape {
    tube(Point3(0f, 0f, 0f), Point3(0f, STAND_HEIGHT - 0.06f, 0f), STAND_RADIUS + 0.12f, STAND_RADIUS + 0.12f, StandEdge, sides = 48)
    tube(Point3(0f, 0f, 0f), Point3(0f, STAND_HEIGHT, 0f), STAND_RADIUS, STAND_RADIUS, StandTop, sides = 48)
}

/** The [chosen] car on the road, or on a stand if it [isOnStand], seen from the front to the rear. The next one drives up from behind and the first one leaves ahead, back to the one before everything goes in reverse. */
internal class GarageShow(stage: RunnerStage, workshop: CoroutineScope, private val hand: HandTurn, private val isOnStand: Boolean = false, private val chosen: () -> CarLook) : StageShow {
    private val lift = if (isOnStand) STAND_HEIGHT else 0f

    private class Parked(val model: Int, val figure: VehicleFigure) {
        var z = BEHIND

        fun moveTo(nextZ: Float, y: Float) {
            figure.moveTo(STANDS_AT_X, nextZ, y = y, driven = z - nextZ)
            z = nextZ
        }
    }

    // From the side that the camera sees
    private val mood = Daytime.DAY.mood.copy(sunDirection = Point3(0.62f, -0.64f, -0.16f).normalized())
    private val garage = Garage(stage, workshop)
    private val land = LandView(stage, STRAIGHT_ROAD, ways = emptyList(), NORMAL_LANES, workshop)
    private val cars = HashMap<Int, Parked>()
    private var coming: Parked? = null
    private var leaving: Parked? = null
    private var isReversing = false
    private var sinceChange = CHANGE_SECONDS
    private val middle = Follower(MIDDLE_SECONDS)
    private val size = Follower(MIDDLE_SECONDS)
    private val turned = Follower(TURN_SECONDS)
    private var swung = 0f
    private var lastNanos: Long? = null

    init {
        stage.light(mood)
        stage.bend(0f, 0f, heading = 0f)
        RoadView(stage, seed = 0, finish = null, Daytime.DAY).show(place = 0.0, ViewReach.BOTH)
        if (isOnStand) stage.add(stage.mesh(standShape()), stage.createLacquer(LightColor(1f, 1f, 1f))).apply {
            moveTo(STANDS_AT_X, 0f, 0f)
            isShown = true
        }
    }

    override fun play(nanos: Long, camera: StageCamera) {
        val seconds = lastNanos?.let { ((nanos - it) / 1e9f).coerceIn(0f, LONGEST_PICTURE_SECONDS) } ?: 0f
        lastNanos = nanos
        sinceChange = minOf(sinceChange + seconds, CHANGE_SECONDS)
        land.show(place = 0.0, x = 0.0)
        val look = chosen()
        val car = cars.getOrPut(look.model) { Parked(look.model, garage.driverCar(look).apply { switch(Daytime.DAY.lights()) }) }
        if (car !== coming) change(to = car)
        car.figure.paint(LightColor(look.color))
        moveCars()
        showFromBeside(seconds, camera)
    }

    private fun change(to: Parked) {
        leaving?.figure?.isShown = false
        leaving = coming
        if (leaving != null) turnBack()
        isReversing = leaving?.let { isBefore(to.model, it.model) } ?: false
        coming = to
        // The first one stands there already
        if (leaving != null) sinceChange = 0f else {
            middle.jumpTo(to.figure.height * MIDDLE_SHARE)
            size.jumpTo(sizeOf(to))
        }
        to.z = if (isReversing) AHEAD else BEHIND
    }

    /** The shorter way, also after several rounds. */
    private fun turnBack() {
        hand.reset()
        turned.jumpTo((turned.value + PI.toFloat()).mod(2 * PI.toFloat()) - PI.toFloat())
    }

    /** By the shorter way round: after the last car comes the first one again. */
    private fun isBefore(model: Int, other: Int): Boolean = (model - other).mod(DriverCars.size) > DriverCars.size / 2

    /** 1 for a normal car. */
    private fun sizeOf(car: Parked): Float = maxOf(1f, car.figure.length / NORMAL_LENGTH)

    private fun moveCars() {
        val share = sinceChange / CHANGE_SECONDS
        val left = 1f - share
        coming?.run {
            moveTo((if (isReversing) AHEAD else BEHIND) * left * left, y = lift)
            figure.detail = Detail.FULL
            figure.isShown = true
        }
        leaving?.run {
            moveTo((if (isReversing) BEHIND else AHEAD) * share * share, y = lift)
            figure.isShown = share < 1f
        }
    }

    private fun showFromBeside(seconds: Float, camera: StageCamera) {
        // Turned by hand the car stays that way until another one is chosen
        if (hand.angle == 0f) swung += seconds / SWING_SECONDS * 2 * PI.toFloat()
        val angle = BESIDE - SWING * cos(swung) + turned.follow(hand.angle, seconds)
        coming?.let {
            middle.follow(it.figure.height * MIDDLE_SHARE, seconds)
            size.follow(sizeOf(it), seconds)
        }
        val distance = DISTANCE * size.value * maxOf(1f, WIDE_ASPECT / camera.aspect)
        camera.haze(mood)
        camera.lookFrom(
            eye = Point3(STANDS_AT_X + sin(angle) * distance, EYE_HEIGHT + lift, cos(angle) * distance),
            target = Point3(STANDS_AT_X, middle.value + lift, 0f),
            opening = OPENING,
        )
    }
}
