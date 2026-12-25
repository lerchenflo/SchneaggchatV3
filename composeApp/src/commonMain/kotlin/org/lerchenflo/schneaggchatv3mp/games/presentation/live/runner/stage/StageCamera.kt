package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.stage

import io.github.erkko68.filament.Camera
import io.github.erkko68.filament.Engine
import io.github.erkko68.filament.View
import kotlin.math.cos
import kotlin.math.sin

/**
 * Where the world is seen from, and the haze in the distance. It brings an own camera into the [view]: the one
 * of the library is moved back to its state whenever something is composed again, which would flash up.
 */
internal class StageCamera(private val engine: Engine, val view: View) {
    private val libraryCamera: Camera? = view.camera
    private val camera: Camera = engine.createCamera(engine.entityManager.create()).also { view.camera = it }

    /** Width by height, upright less than 1. */
    val aspect: Float get() = view.viewport.run { if (height > 0) width.toFloat() / height else 1f }

    /** [tilt] in radians leans the picture into a curve. [opening] in degrees from the bottom to the top. */
    fun lookFrom(eye: Point3, target: Point3, opening: Float, tilt: Float = 0f) {
        val viewport = view.viewport
        if (viewport.width <= 0 || viewport.height <= 0) return
        camera.setProjection(
            fovInDegrees = opening.toDouble(),
            aspect = aspect.toDouble(),
            near = NEAREST,
            far = FARTHEST,
        )
        camera.setExposure(1f)
        camera.lookAt(
            eye.x.toDouble(), eye.y.toDouble(), eye.z.toDouble(),
            target.x.toDouble(), target.y.toDouble(), target.z.toDouble(),
            upX = sin(tilt).toDouble(),
            upY = cos(tilt).toDouble(),
            upZ = 0.0,
        )
    }

    /** [isViewThere]: false when the view is already gone, it can't be changed anymore then. */
    fun close(isViewThere: Boolean) {
        if (isViewThere) view.camera = libraryCamera
        engine.destroyCameraComponent(camera.entity)
        engine.entityManager.destroy(camera.entity)
    }

    fun haze(mood: StageMood) {
        view.fogOptions = view.fogOptions.apply {
            enabled = true
            distance = mood.hazeStart
            density = mood.hazeDensity
            heightFalloff = 0f
            color = floatArrayOf(mood.horizon.red, mood.horizon.green, mood.horizon.blue)
        }
    }
}

private const val NEAREST = 0.2
private const val FARTHEST = 500.0
