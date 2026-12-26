package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.world

import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.CAR_PAINTS
import org.lerchenflo.schneaggchatv3mp.games.domain.live.CarLook
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.Vehicle
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.VehicleKind
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.LightColor
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.RunnerStage
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.CarForm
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

/** Also for a number that only a later version of the app knows. */
internal val CarLook.color: Color get() = DriverPaints[paint.mod(DriverPaints.size)]

private val TrafficPaints = listOf(Color(0xFFE9ECEE), Color(0xFF8F989F), Color(0xFF35507A), Color(0xFF3A3D42), Color(0xFF8C2B2B), Color(0xFF5F6B4E))

/** The own car and whoever is close to it are drawn [detailed], the others [simple]. */
internal class DriverShape(form: CarForm) {
    val simple: VehicleShape by lazy { VehicleShape.car(form, Asphalt, Detail.MEDIUM) }
    val detailed: VehicleShape by lazy { VehicleShape.car(form, Asphalt) }
}

/** Working them out takes seconds on a slow phone, so the main thread may only ask for what is finished already. */
internal object RacerShapes {
    val drivers: List<DriverShape> = DriverCars.map(::DriverShape)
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

    /** Enough for a race to begin. */
    fun prepare() {
        drivers.forEach { it.simple }
        traffic
        RoadShapes
    }

    fun shapeOf(look: CarLook): DriverShape = drivers[look.model.mod(drivers.size)]
}

/** Every car of the race comes from here, those of the traffic are used again. */
internal class Garage(private val stage: RunnerStage, private val workshop: CoroutineScope) {
    private val driverModels = HashMap<DriverShape, DriverModel>()
    private val trafficModels = RacerShapes.traffic.mapValues { (_, shape) -> VehicleModel(stage, shape) }
    private val parked = HashMap<TrafficLook, ArrayDeque<VehicleFigure>>()

    private inner class DriverModel(private val shape: DriverShape) {
        val simple = VehicleModel(stage, shape.simple)
        private var detailed: VehicleModel? = null
        private val finished = Channel<VehicleShape>(Channel.CONFLATED)
        private var isOrdered = false

        /** Null until it is worked out, that begins with the first question. */
        fun detailed(): VehicleModel? {
            if (!isOrdered) workshop.launch(Dispatchers.Default) { finished.send(shape.detailed) }
            isOrdered = true
            if (detailed == null) detailed = finished.tryReceive().getOrNull()?.let { VehicleModel(stage, it) }
            return detailed
        }
    }

    internal data class TrafficLook(val kind: VehicleKind, val paint: Color)

    fun driverCar(look: CarLook): VehicleFigure {
        val model = driverModels.getOrPut(RacerShapes.shapeOf(look)) { DriverModel(RacerShapes.shapeOf(look)) }
        return VehicleFigure(stage, model.simple, LightColor(look.color), detailed = model::detailed)
    }

    fun lookOf(vehicle: Vehicle) = TrafficLook(vehicle.kind, TrafficPaints[vehicle.look.mod(TrafficPaints.size)])

    fun fetch(look: TrafficLook): VehicleFigure =
        parked[look]?.removeLastOrNull() ?: VehicleFigure(stage, trafficModels.getValue(look.kind), LightColor(look.paint))

    fun park(look: TrafficLook, figure: VehicleFigure) {
        figure.isShown = false
        parked.getOrPut(look, ::ArrayDeque).addLast(figure)
    }
}
