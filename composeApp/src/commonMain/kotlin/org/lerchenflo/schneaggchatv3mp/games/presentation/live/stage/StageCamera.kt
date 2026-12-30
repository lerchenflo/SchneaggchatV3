package org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage

import io.github.erkko68.filament.Camera
import io.github.erkko68.filament.Engine
import io.github.erkko68.filament.View
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.round
import kotlin.math.sin
import kotlin.math.tan

/**
 * Where the world is seen from, and the haze in the distance. It brings an own camera into the [view]: the one
 * of the library is moved back to its state whenever something is composed again, which would flash up.
 */
internal class StageCamera(private val engine: Engine, val view: View) {
    private val libraryCamera: Camera? = view.camera
    private val camera: Camera = engine.createCamera(engine.entityManager.create()).also { view.camera = it }

    /** Where the track leads, null for a straight one. */
    var course: StageCourse? = null

    /** As if the track was straight. */
    var eye = Point3.Zero
        private set

    /** Where it looks to in the world, in radians to the right. Goes on beyond a whole round. */
    var heading = 0f
        private set
    private var ahead = Point3.Zero
    private var right = Point3.Zero
    private var up = Point3.Up
    private var halfHeight = 0f

    /** Width by height, upright less than 1. */
    val aspect: Float get() = view.viewport.run { if (height > 0) width.toFloat() / height else 1f }

    /**
     * [tilt] in radians leans the picture into a curve. [opening] in degrees from the bottom to the top.
     * [watched]: who is looked at, [eye] and [target] are seen as if the track went on straight from there. [isLevel]: the slope of the track there doesn't tilt the picture.
     * Keywords: camera, look, eye, target, opening, tilt, projection
     */
    fun lookFrom(eye: Point3, target: Point3, opening: Float, tilt: Float = 0f, watched: Point3 = eye, isLevel: Boolean = false) {
        val viewport = view.viewport
        if (viewport.width <= 0 || viewport.height <= 0) return
        this.eye = eye
        val course = course
        fun carried(point: Point3) = (if (isLevel) course?.carryLevel(point, from = watched) else course?.carry(point, from = watched)) ?: point
        val from = carried(eye)
        val to = carried(target)
        val upright = leaning(tilt, looksTo = target - eye).let {
            (if (isLevel) course?.carryDirectionLevel(it, from = watched) else course?.carryDirection(it, from = watched)) ?: it
        }
        ahead = (to - from).normalized()
        right = ahead.cross(upright).normalized()
        up = right.cross(ahead)
        heading += (atan2(ahead.x, -ahead.z) - heading).let { it - round(it / WHOLE_ROUND) * WHOLE_ROUND }
        halfHeight = tan(opening * PI.toFloat() / 360)
        camera.setProjection(
            fovInDegrees = opening.toDouble(),
            aspect = aspect.toDouble(),
            near = NEAREST,
            far = FARTHEST,
        )
        camera.setExposure(1f)
        camera.lookAt(
            from.x.toDouble(), from.y.toDouble(), from.z.toDouble(),
            to.x.toDouble(), to.y.toDouble(), to.z.toDouble(),
            upX = upright.x.toDouble(),
            upY = upright.y.toDouble(),
            upZ = upright.z.toDouble(),
        )
    }

    /**
     * What is up in the picture: tilted by so many radians to the right of the direction it [looksTo].
     * Keywords: up, tilt, lean, camera, direction, vector
     */
    private fun leaning(tilt: Float, looksTo: Point3): Point3 {
        val flat = hypot(looksTo.x, looksTo.z)
        if (tilt == 0f || flat == 0f) return Point3.Up
        return Point3(-looksTo.z / flat * sin(tilt), cos(tilt), looksTo.x / flat * sin(tilt))
    }

    /** What is seen at this place of the picture [distance] in front of the camera. [across] and [upwards] go from -1 to 1. */
    fun pointAt(across: Float, upwards: Float, distance: Float): Point3 =
        eye + (ahead + right * (across * halfHeight * aspect) + up * (upwards * halfHeight)) * distance

    /** [isViewThere]: false when the view is already gone, it can't be changed anymore then. */
    fun close(isViewThere: Boolean) {
        if (isViewThere) view.camera = libraryCamera
        engine.destroyCameraComponent(camera.entity)
        engine.entityManager.destroy(camera.entity)
    }

    /** [share]: less where the air is clear. */
    fun haze(mood: StageMood, share: Float = 1f) {
        view.fogOptions = view.fogOptions.apply {
            enabled = true
            distance = mood.hazeStart
            density = mood.hazeDensity * share
            heightFalloff = 0f
            color = floatArrayOf(mood.haze.red, mood.haze.green, mood.haze.blue)
            inScatteringStart = mood.hazeStart
            inScatteringSize = mood.sunInHaze
        }
    }
}

private const val WHOLE_ROUND = 2 * PI.toFloat()
private const val NEAREST = 0.2
private const val FARTHEST = 500.0
