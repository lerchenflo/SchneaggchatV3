package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.world

import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.LightColor
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Point3
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.RunnerStage
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.StageCamera
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.StageThing
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.mix
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.shareBetween
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.smooth
import kotlin.math.exp
import kotlin.math.sin

/** The own crash, then the picture moves on to somebody else. */
internal const val CRASH_FILM_MILLIS = 2_600L
private const val OUTSIDE_SECONDS = 1.1f
private const val INSIDE_SECONDS = CRASH_FILM_MILLIS / 1000f - OUTSIDE_SECONDS

/** As for the camera around the winner: a bit behind the car and beside it. */
private const val FROM_RIGHT = 0.2f
private const val FROM_LEFT = 0.8f

/** In radians: how far the driver falls into the airbag, and where they come to rest. The hands hold on to the wheel for longer. */
private const val FALLS_FORWARD = 0.38f
private const val RESTS_AT = 0.24f
private const val ARMS_FOLLOW = 0.35f

/** Of its full size, the air goes out again. */
private const val AIRBAG_SHRINKS_TO = 0.75f

/** The camera sits where a passenger would, and looks at the driver a bit from the front. In meters from the hip of the driver. */
private val PassengerEye = Point3(0.86f, 0.6f, -0.62f)
private val DriverChest = Point3(0f, 0.36f, -0.3f)
private const val OPENING_SIDEWAYS = 54f
private const val OPENING_UPRIGHT = 78f
private const val JOLT_METERS = 0.05f
private const val JOLT_SECONDS = 0.18f

/**
 * What whoever destroys their car sees: how it crashes from beside in slow motion, then from inside how the airbag catches the driver.
 * Only the picture of this phone, it goes by its own clock.
 *
 * @param hasAirbag open cars have none, for them everything is seen from outside.
 */
internal class CrashFilm(private val stage: RunnerStage, private val hasAirbag: Boolean) {
    private var passed: Float? = null
    private val cabin = if (hasAirbag) Cabin(stage) else null

    val isRunning: Boolean get() = passed != null
    val isInside: Boolean get() = hasAirbag && passed.let { it != null && it >= OUTSIDE_SECONDS }

    fun start() {
        passed = 0f
    }

    /** Over, or somebody skipped it. */
    fun stop() {
        passed = null
        cabin?.hide()
    }

    fun advance(seconds: Float) {
        val now = (passed ?: return) + seconds
        if (now * 1000 >= CRASH_FILM_MILLIS) stop() else passed = now
    }

    /** From the side of the car where the road is. */
    fun aroundFor(car: DriverFigure): Float = if (car.x > 0) FROM_LEFT else FROM_RIGHT

    /** The cabin stands where the car is, always on its wheels. */
    fun showInside(car: DriverFigure, camera: StageCamera) {
        val since = (passed ?: return) - OUTSIDE_SECONDS
        cabin?.show(Point3(car.x, 0f, car.z), since, camera)
    }

    /** Ready from the beginning of the race, so that nothing has to be uploaded in the middle of a crash. */
    private class Cabin(stage: RunnerStage) {
        private val meshes = stage.meshes(RacerMeshes.crashCabin)
        private val paint = stage.createLacquer(LightColor(1f, 1f, 1f))
        private val room = stage.add(meshes.room, paint)
        private val torso = stage.add(meshes.torso, paint)
        private val arms = stage.add(meshes.arms, paint)
        private val airbag = stage.add(meshes.airbag, paint)
        private val things: List<StageThing> get() = listOf(room, torso, arms, airbag)

        fun hide() = things.forEach { it.isShown = false }

        fun show(at: Point3, seconds: Float, camera: StageCamera) {
            val hip = at + meshes.hip
            val leans = mix(FALLS_FORWARD * smooth(shareBetween(seconds, 0.04f, 0.4f)), RESTS_AT, smooth(shareBetween(seconds, 0.45f, 1f)))
            room.moveTo(at.x, at.y, at.z)
            torso.moveTo(hip.x, hip.y, hip.z, pitch = -leans)
            arms.moveTo(hip.x, hip.y, hip.z, pitch = -leans * ARMS_FOLLOW)
            showAirbag(at + meshes.wheel, seconds)
            things.forEach { it.isShown = true }
            airbag.isShown = seconds > AIRBAG_OPENS_AT
            val jolt = JOLT_METERS * exp(-seconds / JOLT_SECONDS)
            val shake = Point3(sin(seconds * 71f), sin(seconds * 83f + 1f), 0f) * jolt
            camera.lookFrom(
                eye = hip + PassengerEye + shake,
                target = hip + DriverChest,
                opening = if (camera.aspect < 1f) OPENING_UPRIGHT else OPENING_SIDEWAYS,
            )
        }

        private fun showAirbag(wheel: Point3, seconds: Float) {
            val opened = smooth(shareBetween(seconds, AIRBAG_OPENS_AT, AIRBAG_OPENS_AT + 0.16f))
            val size = opened * mix(1f, AIRBAG_SHRINKS_TO, smooth(shareBetween(seconds, 0.6f, INSIDE_SECONDS)))
            // It grows out of the wheel
            airbag.moveTo(wheel.x, wheel.y, wheel.z + meshes.airbagDepth * size, scaleX = size.coerceAtLeast(0.05f))
        }
    }

    private companion object {
        const val AIRBAG_OPENS_AT = 0.1f
    }
}
