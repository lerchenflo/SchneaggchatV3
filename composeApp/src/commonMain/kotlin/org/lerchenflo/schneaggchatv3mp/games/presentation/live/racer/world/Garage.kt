package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.world

import androidx.compose.ui.graphics.Color
import org.lerchenflo.schneaggchatv3mp.games.domain.live.CAR_PAINTS
import org.lerchenflo.schneaggchatv3mp.games.domain.live.CarLook
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.Vehicle
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.VehicleKind
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.LightColor
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.RunnerStage
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.Detail
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.Estate
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.Hatchback
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.OffRoader
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.Pickup
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.SmallCar
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.SportsCar
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.Van
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.VehicleFigure
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.VehicleModel
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.VehicleShape

/** What the drivers can choose, [CarLook.model] counts from here. */
internal val DriverCars = listOf(SportsCar, Hatchback, Estate, OffRoader, Pickup)

/** [CarLook.paint] counts from here, there are [CAR_PAINTS]. */
internal val DriverPaints = listOf(
    Color(0xFFA0131A), Color(0xFF14509E), Color(0xFFD9870E), Color(0xFF1E7D4B), Color(0xFFDDE2E6), Color(0xFF5B2A86), Color(0xFF23262B), Color(0xFF1C8A9A),
)

private val TrafficPaints = listOf(Color(0xFFE9ECEE), Color(0xFF8F989F), Color(0xFF35507A), Color(0xFF3A3D42), Color(0xFF8C2B2B), Color(0xFF5F6B4E))

/** Built in the lobby already, away from the main thread. */
internal object RacerShapes {
    val drivers: List<VehicleShape> by lazy { DriverCars.map { VehicleShape.car(it, Asphalt) } }
    val traffic: Map<VehicleKind, VehicleShape> by lazy {
        VehicleKind.entries.associateWith { kind ->
            when (kind) {
                VehicleKind.SMALL_CAR -> VehicleShape.car(SmallCar, Asphalt, Detail.SIMPLE)
                VehicleKind.VAN -> VehicleShape.car(Van, Asphalt, Detail.SIMPLE)
                VehicleKind.TRUCK -> VehicleShape.truck(Asphalt, Detail.SIMPLE)
                VehicleKind.COACH -> VehicleShape.coach(Asphalt, Detail.SIMPLE)
            }
        }
    }

    fun prepare() {
        drivers
        traffic
        RoadShapes
    }
}

/** Every car of the race comes from here, those of the traffic are used again. */
internal class Garage(private val stage: RunnerStage) {
    private val driverModels = HashMap<Int, VehicleModel>()
    private val trafficModels = RacerShapes.traffic.mapValues { (_, shape) -> VehicleModel(stage, shape) }
    private val parked = HashMap<TrafficLook, ArrayDeque<VehicleFigure>>()

    internal data class TrafficLook(val kind: VehicleKind, val paint: Color)

    fun driverCar(look: CarLook): VehicleFigure {
        val number = look.model.mod(DriverCars.size)
        val model = driverModels.getOrPut(number) { VehicleModel(stage, RacerShapes.drivers[number]) }
        return VehicleFigure(stage, model, LightColor(DriverPaints[look.paint]))
    }

    fun lookOf(vehicle: Vehicle) = TrafficLook(vehicle.kind, TrafficPaints[vehicle.look.mod(TrafficPaints.size)])

    fun fetch(look: TrafficLook): VehicleFigure =
        parked[look]?.removeLastOrNull() ?: VehicleFigure(stage, trafficModels.getValue(look.kind), LightColor(look.paint))

    fun park(look: TrafficLook, figure: VehicleFigure) {
        figure.isShown = false
        parked.getOrPut(look, ::ArrayDeque).addLast(figure)
    }
}
