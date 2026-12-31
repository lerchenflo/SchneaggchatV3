package org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles

import androidx.compose.ui.graphics.Color
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.MeshShape
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Point3
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.meshShape

/** Both wheels of an axle, or only one of a front axle that [isSteered]. [at] is where they are along the vehicle, [x] across it. */
internal class VehicleAxle<Mesh>(val mesh: Mesh, val at: Float, val radius: Float, val x: Float = 0f, val isSteered: Boolean = false)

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
        /**
         * A car of the traffic, or with [isSteered] one whose front wheels turn with the steering.
         * Keywords: car, shape, mesh, wheels, front, steer
         */
        fun car(form: CarForm, detail: Detail = Detail.FULL, isSteered: Boolean = false): VehicleShape {
            val meshes = carMeshes(form, detail)
            return VehicleShape(
                body = meshes.body,
                shadow = contactShadow(form.width, form.length),
                axles = if (isSteered) steeredWheels(form.wheel, form.track(), form.frontAxle, detail) + axles(form.wheel, form.track(), listOf(form.rearAxle), detail)
                else axles(form.wheel, form.track(), listOf(form.frontAxle, form.rearAxle), detail),
                glass = meshes.glass,
            )
        }

        /** A simple one only, the others are never that close. */
        fun carWithBicycles(form: CarForm) = VehicleShape(
            body = meshShape {
                car(form, Detail.SIMPLE)
                standing(Point3(0f, 0f, form.length / 2)) { bicycleRack() }
            },
            shadow = contactShadow(form.width, form.length),
            axles = axles(form.wheel, form.track(), listOf(form.frontAxle, form.rearAxle), Detail.SIMPLE),
        )

        /**
         * A van of the traffic with crates on its roof, a simple one only.
         * Keywords: van, crates, load, roof, traffic, shape
         */
        fun vanWithLoad() = VehicleShape(
            body = meshShape {
                car(Van, Detail.SIMPLE)
                roofLoad(CratesOnVan, roof = VAN_ROOF, top = 3.1f, middle = 0.95f, length = 3.1f)
            },
            shadow = contactShadow(Van.width, Van.length),
            axles = axles(Van.wheel, Van.track(), listOf(Van.frontAxle, Van.rearAxle), Detail.SIMPLE),
        )

        private const val VAN_ROOF = 2.27f
        private val CratesOnVan = RoofLoadLook(rack = Color(0xFF5C6268), crate = Color(0xFF8F6B3E), crateTop = Color(0xFFA57F4F), band = Color(0xFF3D3429))

        fun truck(detail: Detail = Detail.FULL) = heavy(truckShape(detail), TruckAxles, TRUCK_LENGTH, detail)

        fun coach(detail: Detail = Detail.FULL) = heavy(coachShape(detail), CoachAxles, COACH_LENGTH, detail)

        /**
         * A truck whose back is a ramp up to [height] at its front, a simple one only. In meters.
         * Keywords: ramp, truck, jump, traffic, shape, mesh
         */
        fun rampTruck(length: Float, height: Float) = heavy(meshShape { rampTruck(length, height, Detail.SIMPLE) }, rampTruckAxles(length), length, Detail.SIMPLE)

        /** Both motorcycles: in one piece with its rider, the wheels turn. */
        fun motorcycle(isEnduro: Boolean) = VehicleShape(
            body = meshShape {
                supermoto(CarSkins.Lacquer, hasWheels = false)
                if (isEnduro) enduroGear(CarSkins.Lacquer)
                motorcycleLamps()
                motorcycleRider()
            },
            shadow = contactShadow(MOTORCYCLE_WIDTH, MOTORCYCLE_LENGTH),
            axles = motorcycleAxles(isEnduro),
        )

        private const val MOTORCYCLE_WIDTH = 0.8f
        private const val MOTORCYCLE_LENGTH = 2f

        fun tractor(detail: Detail = Detail.FULL) = VehicleShape(
            body = tractorShape(detail),
            shadow = contactShadow(TRACTOR_WIDTH, TRACTOR_LENGTH),
            axles = tractorAxles(detail),
        )

        fun carWithTrailer(detail: Detail = Detail.FULL) = VehicleShape(
            body = pullingCarShape(detail),
            shadow = contactShadow(SmallCar.width, SmallCar.length, middle = CAR_MIDDLE),
            axles = pullingCarAxles(detail),
            trailer = Towed(trailer(detail), HITCH),
        )

        private fun trailer(detail: Detail) = VehicleShape(
            body = trailerShape(),
            shadow = contactShadow(WITH_TRAILER_WIDTH, TRAILER_LENGTH, middle = TRAILER_MIDDLE),
            axles = listOf(trailerAxle(detail)),
        )

        private fun heavy(body: MeshShape, axles: List<Float>, length: Float, detail: Detail) = VehicleShape(
            body = body,
            shadow = contactShadow(HEAVY_WIDTH, length),
            axles = axles(HeavyWheel, HEAVY_WIDTH - HeavyWheel.width, axles, detail),
        )

        /** All alike. */
        private fun axles(wheel: WheelForm, track: Float, places: List<Float>, detail: Detail): List<VehicleAxle<MeshShape>> {
            val mesh = axleShape(wheel, track, detail)
            return places.map { VehicleAxle(mesh, at = it, wheel.radius) }
        }
    }
}
