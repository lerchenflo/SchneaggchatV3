package org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles

import androidx.compose.ui.graphics.Color
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.MeshShape

/** Both wheels of an axle, [at] is where they are along the vehicle. */
internal class VehicleAxle<Mesh>(val mesh: Mesh, val at: Float, val radius: Float)

/** One kind of vehicle. Building it takes a moment, but needs no graphics chip. */
internal class VehicleShape(
    val body: MeshShape,
    val shadow: MeshShape,
    val axles: List<VehicleAxle<MeshShape>>,
    val glass: MeshShape? = null,
) {
    val lamps = LampPlaces(body)

    companion object {
        /** [road]: the color of what they stand on. */
        fun car(form: CarForm, road: Color, detail: Detail = Detail.FULL): VehicleShape {
            val meshes = carMeshes(form, detail)
            return VehicleShape(
                body = meshes.body,
                shadow = contactShadow(form.width, form.length, road),
                axles = axles(form.wheel, form.track(), listOf(form.frontAxle, form.rearAxle), detail),
                glass = meshes.glass,
            )
        }

        fun truck(road: Color, detail: Detail = Detail.FULL) = heavy(truckShape(detail), TruckAxles, TRUCK_LENGTH, road, detail)

        fun coach(road: Color, detail: Detail = Detail.FULL) = heavy(coachShape(detail), CoachAxles, COACH_LENGTH, road, detail)

        fun tractor(road: Color, detail: Detail = Detail.FULL) = VehicleShape(
            body = tractorShape(detail),
            shadow = contactShadow(TRACTOR_WIDTH, TRACTOR_LENGTH, road),
            axles = tractorAxles(detail),
        )

        fun carWithTrailer(road: Color, detail: Detail = Detail.FULL) = VehicleShape(
            body = carWithTrailerShape(detail),
            shadow = contactShadow(WITH_TRAILER_WIDTH, WITH_TRAILER_LENGTH, road),
            axles = carWithTrailerAxles(detail),
        )

        private fun heavy(body: MeshShape, axles: List<Float>, length: Float, road: Color, detail: Detail) = VehicleShape(
            body = body,
            shadow = contactShadow(HEAVY_WIDTH, length, road),
            axles = axles(HeavyWheel, HEAVY_WIDTH - HeavyWheel.width, axles, detail),
        )

        /** All alike. */
        private fun axles(wheel: WheelForm, track: Float, places: List<Float>, detail: Detail): List<VehicleAxle<MeshShape>> {
            val mesh = axleShape(wheel, track, detail)
            return places.map { VehicleAxle(mesh, at = it, wheel.radius) }
        }
    }
}
