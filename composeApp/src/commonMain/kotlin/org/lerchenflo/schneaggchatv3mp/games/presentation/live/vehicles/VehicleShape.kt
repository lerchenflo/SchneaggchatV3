package org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles

import androidx.compose.ui.graphics.Color
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.MeshShape

/** One kind of vehicle. Building it takes a moment, but needs no graphics chip. [axles]: where they are along it. */
internal class VehicleShape(
    val body: MeshShape,
    val axle: MeshShape,
    val shadow: MeshShape,
    val axles: List<Float>,
    val wheelRadius: Float,
    val glass: MeshShape? = null,
) {
    val lamps = LampPlaces(body)

    companion object {
        /** [road]: the color of what they stand on. */
        fun car(form: CarForm, road: Color, detail: Detail = Detail.FULL): VehicleShape {
            val meshes = carMeshes(form, detail)
            return VehicleShape(
                body = meshes.body,
                axle = axleShape(form.wheel, form.track(), detail),
                shadow = contactShadow(form.width, form.length, road),
                axles = listOf(form.frontAxle, form.rearAxle),
                wheelRadius = form.wheel.radius,
                glass = meshes.glass,
            )
        }

        fun truck(road: Color, detail: Detail = Detail.FULL) = heavy(truckShape(detail), TruckAxles, TRUCK_LENGTH, road, detail)

        fun coach(road: Color, detail: Detail = Detail.FULL) = heavy(coachShape(detail), CoachAxles, COACH_LENGTH, road, detail)

        private fun heavy(body: MeshShape, axles: List<Float>, length: Float, road: Color, detail: Detail) = VehicleShape(
            body = body,
            axle = axleShape(HeavyWheel, HEAVY_WIDTH - HeavyWheel.width, detail),
            shadow = contactShadow(HEAVY_WIDTH, length, road),
            axles = axles,
            wheelRadius = HeavyWheel.radius,
        )
    }
}
