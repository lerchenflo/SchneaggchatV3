package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.world

import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.CAR_PAINTS
import org.lerchenflo.schneaggchatv3mp.games.domain.live.CarLook
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.RAMP_TOP
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.Vehicle
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.VehicleKind
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.CARS
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.LastingMeshes
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.LightColor
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.RunnerStage
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.BigVan
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.CarForm
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.Detail
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.Estate
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.OffRoader
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.OldConvertible
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.Pickup
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.SmallCar
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.SportsCar
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.Van
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.VehicleFigure
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.VehicleModel
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.VehicleShape
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.crashCabinShapes

/** What the drivers can choose, [CarLook.model] counts from here. How they drive is in [CARS], in the same order. */
internal val DriverCars: List<DriverCar> = listOf(
    car(SportsCar), car(OldConvertible, paint = RED), car(Estate), car(OffRoader), car(Pickup), car(BigVan, paint = GRAY),
    DriverCar(BLACK, hasAirbag = false) { detail -> VehicleShape.tractor(detail) },
    DriverCar(RED, hasAirbag = false) { VehicleShape.motorcycle(isEnduro = false) },
    DriverCar(GRAY, hasAirbag = false) { VehicleShape.motorcycle(isEnduro = true) },
)

/** [paint]: as long as nobody picks another one, a number of [DriverPaints]. */
internal class DriverCar(val paint: Int, val hasAirbag: Boolean, val shapeWith: (Detail) -> VehicleShape)

private fun car(form: CarForm, paint: Int = BLACK) = DriverCar(paint, hasAirbag = !form.cabin.isOpen) { detail -> VehicleShape.car(form, detail, isSteered = true) }

private const val RED = 0
private const val BLACK = 6
private const val GRAY = 8

/** [CarLook.paint] counts from here, there are [CAR_PAINTS]. */
internal val DriverPaints = listOf(
    Color(0xFFA0131A), Color(0xFF14509E), Color(0xFFD9870E), Color(0xFF1E7D4B), Color(0xFFDDE2E6), Color(0xFF5B2A86), Color(0xFF23262B), Color(0xFF1C8A9A), Color(0xFF7C8288),
)

/** Also for a number that only a later version of the app knows. */
internal val CarLook.hasAirbag: Boolean get() = DriverCars[model.mod(DriverCars.size)].hasAirbag

/** Also for a number that only a later version of the app knows. */
internal val CarLook.color: Color get() = DriverPaints[paint.mod(DriverPaints.size)]

private val TrafficPaints = listOf(Color(0xFFE9ECEE), Color(0xFF8F989F), Color(0xFF35507A), Color(0xFF3A3D42), Color(0xFF8C2B2B), Color(0xFF5F6B4E))

/** Every which small car has bicycles at the back. Not a divisor of the number of colors, else they would all have the same one. */
private const val BICYCLES_EVERY = 5

/** Every which van has crates on its roof, chosen like the bicycles. */
private const val LOAD_EVERY = 5

/** What makes one vehicle of a kind different from the others. */
internal enum class TrafficExtra { NONE, BICYCLES, ROOF_LOAD }

private val Vehicle.extra: TrafficExtra
    get() = when {
        kind == VehicleKind.SMALL_CAR && look.mod(BICYCLES_EVERY) == 0 -> TrafficExtra.BICYCLES
        kind == VehicleKind.VAN && look.mod(LOAD_EVERY) == 0 -> TrafficExtra.ROOF_LOAD
        else -> TrafficExtra.NONE
    }

/** The own car and whoever is close to it are drawn [detailed], the others [simple], and with a low picture quality [simplest]. */
internal class DriverMeshes(shapeWith: (Detail) -> VehicleShape) {
    val simple = lastingVehicle { shapeWith(Detail.MEDIUM) }
    val detailed = lastingVehicle { shapeWith(Detail.FULL) }
    val simplest = lastingVehicle { shapeWith(Detail.SIMPLE) }
}

private fun lastingVehicle(build: () -> VehicleShape) = LastingMeshes(build, upload = ::VehicleModel)

/** Working them out takes seconds on a slow phone, so the main thread may only ask for what is finished already. */
internal object RacerMeshes {
    private val drivers = DriverCars.map { DriverMeshes(it.shapeWith) }
    val traffic: Map<VehicleKind, LastingMeshes<VehicleShape, VehicleModel>> = VehicleKind.entries.associateWith { kind ->
        lastingVehicle {
            when (kind) {
                VehicleKind.SMALL_CAR, VehicleKind.WRECK -> VehicleShape.car(SmallCar, Detail.SIMPLE)
                VehicleKind.VAN -> VehicleShape.car(Van, Detail.SIMPLE)
                VehicleKind.CAR_WITH_TRAILER -> VehicleShape.carWithTrailer(Detail.SIMPLE)
                VehicleKind.TRUCK -> VehicleShape.truck(Detail.SIMPLE)
                VehicleKind.COACH -> VehicleShape.coach(Detail.SIMPLE)
                VehicleKind.RAMP_TRUCK -> VehicleShape.rampTruck(kind.length.toFloat(), RAMP_TOP.toFloat())
            }
        }
    }

    val carWithBicycles = lastingVehicle { VehicleShape.carWithBicycles(SmallCar) }
    val vanWithLoad = lastingVehicle { VehicleShape.vanWithLoad() }

    val crashCabin = LastingMeshes(build = { crashCabinShapes() }, upload = { shapes, uploadOne -> shapes.map(uploadOne) })

    /**
     * Enough for a race to begin on a road with this many [lanes] for each direction, with or without rails.
     * Keywords: prepare, meshes, cars, traffic, road, race
     */
    suspend fun prepare(lanes: Int, hasRails: Boolean = true) {
        drivers.forEach { it.simple.prepare() }
        traffic.values.forEach { it.prepare() }
        carWithBicycles.prepare()
        vanWithLoad.prepare()
        lastingRoad(lanes, hasRails).prepare()
        crashCabin.prepare()
    }

    fun of(look: CarLook): DriverMeshes = drivers[look.model.mod(drivers.size)]
}

/** Every car of the race comes from here, those of the traffic are used again. */
internal class Garage(private val stage: RunnerStage, private val workshop: CoroutineScope) {
    private val driverModels = HashMap<DriverMeshes, DriverModel>()
    private val trafficModels = RacerMeshes.traffic.mapValues { (_, meshes) -> stage.meshes(meshes) }
    private val carWithBicycles = stage.meshes(RacerMeshes.carWithBicycles)
    private val vanWithLoad = stage.meshes(RacerMeshes.vanWithLoad)
    private val parked = HashMap<TrafficLook, ArrayDeque<VehicleFigure>>()

    private inner class DriverModel(private val meshes: DriverMeshes) {
        val simple = stage.meshes(meshes.simple)
        private val ordered = HashSet<LastingMeshes<VehicleShape, VehicleModel>>()

        fun detailed(): VehicleModel? = finished(meshes.detailed)

        fun simplest(): VehicleModel? = finished(meshes.simplest)

        /**
         * Null until it is worked out, that begins with the first question.
         * Keywords: mesh, order, prepare, background, detail
         */
        private fun finished(wanted: LastingMeshes<VehicleShape, VehicleModel>): VehicleModel? {
            if (wanted.isPrepared) return stage.meshes(wanted)
            if (ordered.add(wanted)) workshop.launch(Dispatchers.Default) { wanted.prepare() }
            return null
        }
    }

    internal data class TrafficLook(val kind: VehicleKind, val paint: Color, val extra: TrafficExtra)

    fun driverCar(look: CarLook): VehicleFigure {
        val model = RacerMeshes.of(look).let { meshes -> driverModels.getOrPut(meshes) { DriverModel(meshes) } }
        return VehicleFigure(stage, model.simple, LightColor(look.color), finer = model::detailed, simpler = model::simplest)
    }

    fun lookOf(vehicle: Vehicle) = TrafficLook(vehicle.kind, TrafficPaints[vehicle.look.mod(TrafficPaints.size)], vehicle.extra)

    private fun modelOf(look: TrafficLook) = when (look.extra) {
        TrafficExtra.NONE -> trafficModels.getValue(look.kind)
        TrafficExtra.BICYCLES -> carWithBicycles
        TrafficExtra.ROOF_LOAD -> vanWithLoad
    }

    fun fetch(look: TrafficLook): VehicleFigure =
        parked[look]?.removeLastOrNull() ?: VehicleFigure(stage, modelOf(look), LightColor(look.paint))

    fun park(look: TrafficLook, figure: VehicleFigure) {
        figure.isShown = false
        parked.getOrPut(look, ::ArrayDeque).addLast(figure)
    }
}
