package org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles

import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.stage.LightColor
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.stage.MeshShape
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.stage.RunnerStage
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.stage.StageMesh
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.stage.VehicleLights
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.stage.switchLights

/** Everything that has to be uploaded once for all vehicles of a kind. */
internal class VehicleModel(stage: RunnerStage, body: MeshShape, axle: MeshShape, val axles: List<Float>, val wheelRadius: Float) {
    val body: StageMesh = stage.mesh(body)
    val axle: StageMesh = stage.mesh(axle)

    companion object {
        fun car(stage: RunnerStage, form: CarForm) =
            VehicleModel(stage, carShape(form), axleShape(form.wheel, form.track()), listOf(form.frontAxle, form.rearAxle), form.wheel.radius)

        fun truck(stage: RunnerStage) = heavy(stage, truckShape(), TruckAxles)

        fun coach(stage: RunnerStage) = heavy(stage, coachShape(), CoachAxles)

        private fun heavy(stage: RunnerStage, body: MeshShape, axles: List<Float>) =
            VehicleModel(stage, body, axleShape(HeavyWheel, HEAVY_WIDTH - HeavyWheel.width), axles, HeavyWheel.radius)
    }
}

/** One vehicle on the road. */
internal class VehicleFigure(stage: RunnerStage, private val model: VehicleModel, paint: LightColor) {
    private val lacquer = stage.createLacquer(paint)
    private val body = stage.add(model.body, lacquer)
    private val axles = model.axles.map { stage.add(model.axle, lacquer).also { axle -> axle.attachTo(body) } }
    private var rolled = 0f

    var isShown = false
        set(value) {
            field = value
            body.isShown = value
            axles.forEach { it.isShown = value }
        }

    /** [turn] 0 drives towards -z. [driven]: meters since the last picture. */
    fun moveTo(x: Float, z: Float, turn: Float = 0f, pitch: Float = 0f, roll: Float = 0f, driven: Float = 0f) {
        body.moveTo(x, 0f, z, turn = turn, pitch = pitch, roll = roll)
        rolled = (rolled + driven / model.wheelRadius) % FULL_TURN
        axles.forEachIndexed { index, axle -> axle.moveTo(0f, model.wheelRadius, model.axles[index], pitch = -rolled) }
    }

    fun switch(lights: VehicleLights) = lacquer.switchLights(lights)

    private companion object {
        const val FULL_TURN = 6.2831855f
    }
}
