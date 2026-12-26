package org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles

import androidx.compose.ui.graphics.Color
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Finish
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.MeshShape
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Point3

/** Of an indicator on the right side, the left one is opposite. */
internal class IndicatorPlaces(val front: Point3, val rear: Point3)

/** One kind of vehicle. Building it takes a moment, but needs no graphics chip. [axles]: where they are along it. */
internal class VehicleShape(
    val body: MeshShape,
    val axle: MeshShape,
    val shadow: MeshShape,
    val axles: List<Float>,
    val wheelRadius: Float,
    val glass: MeshShape? = null,
) {
    val indicators: IndicatorPlaces = body.cornersWith(Finish.RIGHT_INDICATOR).let { corners -> IndicatorPlaces(front = corners.minBy { it.z }, rear = corners.maxBy { it.z }) }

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
