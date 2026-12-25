package org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles

import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.LightColor
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.RunnerStage
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.StageMesh
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.VehicleLights
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.switchLights

/** Everything of one kind of vehicle that is uploaded once for all of them. */
internal class VehicleModel(stage: RunnerStage, shape: VehicleShape) {
    val body: StageMesh = stage.mesh(shape.body)
    val axle: StageMesh = stage.mesh(shape.axle)
    val shadow: StageMesh = stage.mesh(shape.shadow)
    val glass: StageMesh? = shape.glass?.let(stage::mesh)
    val axles: List<Float> = shape.axles
    val wheelRadius: Float = shape.wheelRadius
}

/** One vehicle on the road. [far]: the same with fewer details, if there is one. */
internal class VehicleFigure(stage: RunnerStage, private val model: VehicleModel, paint: LightColor, private val far: VehicleModel = model) {
    private val lacquer = stage.createLacquer(paint)
    private val body = stage.add(model.body, lacquer)
    private val axles = model.axles.map { stage.add(model.axle, lacquer).also { axle -> axle.attachTo(body) } }
    private val shadow = stage.add(model.shadow, lacquer, castsShadow = false)
    private val glass = model.glass?.let { mesh -> stage.add(mesh, stage.glass, castsShadow = false).also { it.attachTo(body) } }
    private var rolled = 0f

    var isShown = false
        set(value) {
            field = value
            body.isShown = value
            axles.forEach { it.isShown = value }
            shadow.isShown = value
            glass?.isShown = value
        }

    var isNear = true
        set(value) {
            if (field == value) return
            field = value
            val meshes = if (value) model else far
            body.changeMesh(meshes.body)
            axles.forEach { it.changeMesh(meshes.axle) }
            meshes.glass?.let { glass?.changeMesh(it) }
        }

    /** [turn] 0 drives towards -z. [driven]: meters since the last picture. */
    fun moveTo(x: Float, z: Float, y: Float = 0f, turn: Float = 0f, pitch: Float = 0f, roll: Float = 0f, driven: Float = 0f) {
        body.moveTo(x, y, z, turn = turn, pitch = pitch, roll = roll)
        shadow.moveTo(x, CONTACT_SHADOW_LIFT, z, turn = turn)
        rolled = (rolled + driven / model.wheelRadius) % FULL_TURN
        axles.forEachIndexed { index, axle -> axle.moveTo(0f, model.wheelRadius, model.axles[index], pitch = -rolled) }
    }

    fun switch(lights: VehicleLights) = lacquer.switchLights(lights)

    private companion object {
        const val FULL_TURN = 6.2831855f
    }
}
