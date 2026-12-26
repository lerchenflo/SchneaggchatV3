package org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles

import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.LightColor
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.MeshShape
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Point3
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.RunnerStage
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.StageMesh
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.VehicleLights
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.paint
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.switchLights
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot

/** Everything of one kind of vehicle that is uploaded once for all of them. */
internal class VehicleModel(shape: VehicleShape, upload: (MeshShape) -> StageMesh) {
    val body: StageMesh = upload(shape.body)
    val axle: StageMesh = upload(shape.axle)
    val shadow: StageMesh = upload(shape.shadow)
    val glass: StageMesh? = shape.glass?.let(upload)
    val indicatorGlow: StageMesh = upload(indicatorGlowShape())
    val indicators: IndicatorPlaces = shape.indicators
    val axles: List<Float> = shape.axles
    val wheelRadius: Float = shape.wheelRadius
}

/** One vehicle on the road. [detailed]: the same with more details, if there is one and it is finished. */
internal class VehicleFigure(stage: RunnerStage, private val model: VehicleModel, paint: LightColor, private val detailed: () -> VehicleModel? = { null }) {
    private val lacquer = stage.createLacquer(paint)
    private val body = stage.add(model.body, lacquer)
    private val axles = model.axles.map { stage.add(model.axle, lacquer).also { axle -> axle.attachTo(body) } }
    private val shadow = stage.add(model.shadow, lacquer, castsShadow = false)
    private val glass = model.glass?.let { mesh -> stage.add(mesh, stage.glass, castsShadow = false).also { it.attachTo(body) } }
    private val indicatorGlow = stage.add(model.indicatorGlow, stage.glass, castsShadow = false).also { it.attachTo(body) }
    private var indicatorSide = 0
    private var shown = model
    private var rolled = 0f
    private var x = 0f
    private var z = 0f
    private var turn = 0f

    var isShown = false
        set(value) {
            field = value
            body.isShown = value
            axles.forEach { it.isShown = value }
            shadow.isShown = value
            glass?.isShown = value
            if (!value) indicatorGlow.isShown = false
        }

    /** To somebody at [eye] who watches the car at [watchedZ]. */
    fun showTo(eye: Point3, watchedZ: Float) {
        if (isInTheWay(eye, watchedZ)) isShown = false
        indicatorGlow.isShown = isShown && indicatorSide != 0
        if (indicatorGlow.isShown) growGlowFor(eye)
    }

    /** It drives so close behind that nothing else could be seen. */
    private fun isInTheWay(eye: Point3, watchedZ: Float): Boolean {
        val (halfWidth, _, halfLength) = model.body.bounds.halfExtent
        return abs(x - eye.x) < halfWidth + ROOM_ASIDE && z > watchedZ && z - halfLength < eye.z
    }

    /** At the end of the vehicle that is seen, and as big in the picture from far away as from nearby. */
    private fun growGlowFor(eye: Point3) {
        val isSeenFromBehind = (eye.z - z) * cos(turn) > 0f
        val lamp = if (isSeenFromBehind) model.indicators.rear else model.indicators.front
        val radius = (hypot(eye.x - x, eye.z - z) * GLOW_PER_METER).coerceIn(SMALLEST_GLOW, BIGGEST_GLOW)
        indicatorGlow.moveTo(lamp.x * indicatorSide, lamp.y, lamp.z, scaleX = radius)
    }

    /** Then it has all details, as soon as they are there. */
    var isNear = false
        set(value) {
            field = value
            show(if (value) detailed() ?: model else model)
        }

    private fun show(meshes: VehicleModel) {
        if (shown === meshes) return
        shown = meshes
        body.changeMesh(meshes.body)
        axles.forEach { it.changeMesh(meshes.axle) }
        meshes.glass?.let { glass?.changeMesh(it) }
    }

    /** [turn] 0 drives towards -z. [driven]: meters since the last picture. */
    fun moveTo(x: Float, z: Float, y: Float = 0f, turn: Float = 0f, pitch: Float = 0f, roll: Float = 0f, driven: Float = 0f) {
        this.x = x
        this.z = z
        this.turn = turn
        body.moveTo(x, y, z, turn = turn, pitch = pitch, roll = roll)
        shadow.moveTo(x, CONTACT_SHADOW_LIFT, z, turn = turn)
        rolled = (rolled + driven / model.wheelRadius) % FULL_TURN
        axles.forEachIndexed { index, axle -> axle.moveTo(0f, model.wheelRadius, model.axles[index], pitch = -rolled) }
    }

    fun paint(color: LightColor) = lacquer.paint(color)

    fun switch(lights: VehicleLights) {
        lacquer.switchLights(lights)
        indicatorSide = lights.indicatorSide
    }

    private companion object {
        const val FULL_TURN = 6.2831855f

        /** In meters, the camera has a bit of space to both sides. */
        const val ROOM_ASIDE = 0.4f

        /** Radius of the glow for each meter to who sees it. */
        const val GLOW_PER_METER = 0.018f
        const val SMALLEST_GLOW = 0.35f
        const val BIGGEST_GLOW = 2f
    }
}
