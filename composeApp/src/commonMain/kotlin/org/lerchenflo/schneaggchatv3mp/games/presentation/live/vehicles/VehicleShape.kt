package org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles

import androidx.compose.ui.graphics.Color
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.MeshShape
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Point3
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.meshShape

/** Both wheels of an axle, [at] is where they are along the vehicle. */
internal class VehicleAxle<Mesh>(val mesh: Mesh, val at: Float, val radius: Float)

/** Hangs on another vehicle, [hitch] is where along it. There is also its own zero. */
internal class Towed<Vehicle>(val vehicle: Vehicle, val hitch: Float)

/** One kind of vehicle. Building it takes a moment, but needs no graphics chip. */
internal class VehicleShape(
    val body: MeshShape,
    val shadow: MeshShape,
    val axles: List<VehicleAxle<MeshShape>>,
    val glass: MeshShape? = null,
    val trailer: Towed<VehicleShape>? = null,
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

        /** A simple one only, the others are never that close. */
        fun carWithBicycles(form: CarForm, road: Color) = VehicleShape(
            body = meshShape {
                car(form, Detail.SIMPLE)
                standing(Point3(0f, 0f, form.length / 2)) { bicycleRack() }
            },
            shadow = contactShadow(form.width, form.length, road),
            axles = axles(form.wheel, form.track(), listOf(form.frontAxle, form.rearAxle), Detail.SIMPLE),
        )

        fun truck(road: Color, detail: Detail = Detail.FULL) = heavy(truckShape(detail), TruckAxles, TRUCK_LENGTH, road, detail)

        fun coach(road: Color, detail: Detail = Detail.FULL) = heavy(coachShape(detail), CoachAxles, COACH_LENGTH, road, detail)

        fun tractor(road: Color, detail: Detail = Detail.FULL) = VehicleShape(
            body = tractorShape(detail),
            shadow = contactShadow(TRACTOR_WIDTH, TRACTOR_LENGTH, road),
            axles = tractorAxles(detail),
        )

        fun carWithTrailer(road: Color, detail: Detail = Detail.FULL) = VehicleShape(
            body = pullingCarShape(detail),
            shadow = contactShadow(SmallCar.width, SmallCar.length, road, middle = CAR_MIDDLE),
            axles = pullingCarAxles(detail),
            trailer = Towed(trailer(road, detail), HITCH),
        )

        private fun trailer(road: Color, detail: Detail) = VehicleShape(
            body = trailerShape(),
            shadow = contactShadow(WITH_TRAILER_WIDTH, TRAILER_LENGTH, road, middle = TRAILER_MIDDLE),
            axles = listOf(trailerAxle(detail)),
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
