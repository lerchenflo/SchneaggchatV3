package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world

import androidx.compose.ui.graphics.Color
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.BLOCK_HEIGHT
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.PLATFORM_HEIGHT
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Finish
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.MeshBuilder
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.MeshShape
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Point3
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.VehicleLights
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.meshShape
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.CityVan
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.Detail
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.HeavyWheel
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.TrailerAxles
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.TruckAxles
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.axle
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.car
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.coach
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.rampTruck
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.rampTruckAxles
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.track
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.trailer
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.truck
import kotlin.math.PI
import kotlin.math.roundToInt

/** One vehicle with the way to the next one. */
internal const val VEHICLE_SPACING = 9f

/** The vehicles are built in real size, on the track they are as wide as a lane allows. */
private const val SIZE = 0.8f
private val ROOF = PLATFORM_HEIGHT.toFloat()
private val BUILT_HEIGHT = ROOF / SIZE

/** As long as the server makes every RAMP. */
private const val RAMP_LENGTH = 8f
private const val COACH_BUILT_LENGTH = 11f
private val ShortCoachAxles = listOf(-3.2f, 2.8f)
private const val WHEELS_APART = 2.1f
private const val WALKWAY = 1.86f
private const val WALKWAY_THICKNESS = 0.03f
private const val END = 0.12f
private const val JOINT = 1.5f
private const val LIGHT_CONE = 9f
private const val HALF_TURN = PI.toFloat()

/** What somebody on the ground sees of a platform first: a way up, a wall, or a vehicle that comes towards them. */
internal enum class ConvoyFront { RAMP, WALL, ONCOMING }

/** Trucks with trailers, or a coach with joints. */
internal enum class ConvoyKind { TRUCKS, COACH }

internal val ConvoyLights = VehicleLights(front = 2.2f, rear = 0.75f, left = 0.6f, right = 0.6f)

/** The vehicles are stretched a bit to fill a platform exactly. */
internal fun vehiclesFor(platformLength: Double): Int = (platformLength / VEHICLE_SPACING).roundToInt().coerceAtLeast(1)

/** Its roofs are one long way to run on. The seams across it show how fast it goes. */
internal fun convoyShape(kind: ConvoyKind, vehicles: Int, front: ConvoyFront): MeshShape = meshShape {
    val isOncoming = front == ConvoyFront.ONCOMING
    repeat(vehicles) { number ->
        val leads = if (isOncoming) number == 0 else number == vehicles - 1
        standing(Point3(0f, 0f, -(number + 0.5f) * VEHICLE_SPACING), turn = if (isOncoming) HALF_TURN else 0f, size = SIZE) { vehicle(kind, leads) }
        if (number > 0) joint(kind, z = -number * VEHICLE_SPACING)
    }
    val end = -vehicles * VEHICLE_SPACING
    walkway(from = -END, to = end + END)
    if (front != ConvoyFront.RAMP) edge(z = -END - 0.15f)
    edge(z = end + END + 0.15f)
    when (front) {
        ConvoyFront.RAMP -> Unit
        ConvoyFront.WALL -> warningBoards(z = -0.03f)
        ConvoyFront.ONCOMING -> for (side in listOf(-1f, 1f)) lightOnRoad(side * 0.62f, from = 0.2f)
    }
}

private fun MeshBuilder.vehicle(kind: ConvoyKind, leads: Boolean) {
    val axles = when {
        kind == ConvoyKind.COACH -> ShortCoachAxles.also { coach(COACH_BUILT_LENGTH, BUILT_HEIGHT, it, Detail.SIMPLE) }
        leads -> TruckAxles.also { truck(BUILT_HEIGHT, Detail.SIMPLE, isFlat = true) }
        else -> TrailerAxles.also { trailer(BUILT_HEIGHT, Detail.SIMPLE) }
    }
    heavyWheels(axles)
}

private fun MeshBuilder.heavyWheels(axles: List<Float>) {
    for (along in axles) standing(Point3(0f, HeavyWheel.radius, along)) { axle(HeavyWheel, WHEELS_APART, Detail.SIMPLE) }
}

/** The way up to the roofs: parked right behind them, with the ramp down. */
internal fun rampTruckShape(): MeshShape = meshShape {
    val length = RAMP_LENGTH / SIZE
    standing(Point3(0f, 0f, -RAMP_LENGTH / 2), size = SIZE) {
        rampTruck(length, BUILT_HEIGHT, Detail.SIMPLE)
        heavyWheels(rampTruckAxles(length))
    }
}

private fun MeshBuilder.joint(kind: ConvoyKind, z: Float) = when (kind) {
    ConvoyKind.TRUCKS -> box(Point3(0f, ROOF - 0.12f, z), WALKWAY, 0.12f, JOINT / 2, WorldColors.roofSeam)
    ConvoyKind.COACH -> box(Point3(0f, 0.4f, z), 1.9f, ROOF - 0.42f, JOINT, WorldColors.wagonBase)
}

private fun MeshBuilder.walkway(from: Float, to: Float) {
    val middle = (from + to) / 2
    val length = from - to
    val top = ROOF - WALKWAY_THICKNESS
    box(Point3(0f, top, middle), WALKWAY, WALKWAY_THICKNESS, length, WorldColors.roof)
    for (side in listOf(-1f, 1f)) box(Point3(side * WALKWAY / 2, top, middle), 0.1f, WALKWAY_THICKNESS + 0.05f, length, WorldColors.roofRim)
    val seams = (length / (VEHICLE_SPACING / 4)).roundToInt()
    for (number in 1 until seams) {
        val z = from - length * number / seams
        box(Point3(0f, ROOF, z), WALKWAY - 0.2f, 0.012f, 0.08f, WorldColors.roofSeam)
        if (number % 4 == 1) box(Point3(if (number % 8 == 1) -0.5f else 0.5f, ROOF, z - 1.1f), 0.5f, 0.07f, 0.7f, WorldColors.roofSeam)
    }
}

/** Where the roof really ends: whoever runs up there has to jump. */
private fun MeshBuilder.edge(z: Float) {
    box(Point3(0f, ROOF, z), 2f, 0.1f, 0.3f, WorldColors.roofEnd, glow = Finish.REAR_LIGHT.mark)
    for (x in listOf(-0.75f, -0.25f, 0.25f, 0.75f)) box(Point3(x, ROOF, z), 0.22f, 0.11f, 0.32f, WorldColors.wagonBase)
}

/** No way up: stripes that point past it on both sides. */
private fun MeshBuilder.warningBoards(z: Float) {
    val width = 0.92f
    val low = 1.35f
    val high = 2.55f
    val stripe = width / 6
    for (side in listOf(-1f, 1f)) {
        fun at(out: Float, y: Float, lift: Float) = Point3(side * out, y, z + lift)
        fun board(a: Point3, b: Point3, c: Point3, d: Point3, color: Color) =
            if (side > 0) quad(a, b, c, d, color, Finish.REAR_LIGHT.mark) else quad(b, a, d, c, color, Finish.REAR_LIGHT.mark)
        board(at(0.03f, low, 0f), at(0.03f + width, low, 0f), at(0.03f + width, high, 0f), at(0.03f, high, 0f), WorldColors.barWhite)
        repeat(3) { number ->
            val from = 0.03f + number * 2 * stripe
            board(at(from + stripe, low, 0.01f), at(from + 2 * stripe, low, 0.01f), at(from + stripe, high, 0.01f), at(from, high, 0.01f), WorldColors.barRed)
        }
        box(Point3(side * 0.8f, 2.75f, z), 0.22f, 0.2f, 0.08f, WorldColors.lamp, glow = Finish.REAR_LIGHT.mark)
    }
}

private fun MeshBuilder.lightOnRoad(x: Float, from: Float) = quad(
    Point3(x - 0.25f, 0.02f, from), Point3(x - 0.55f, 0.02f, from + LIGHT_CONE), Point3(x + 0.55f, 0.02f, from + LIGHT_CONE), Point3(x + 0.25f, 0.02f, from),
    WorldColors.lamp,
)

/** As wide as a lane allows. */
private const val VAN_SIZE = 1.15f
private const val VAN_ROOF = 1.9f * VAN_SIZE
internal val VAN_LENGTH = CityVan.length * VAN_SIZE

/** To dodge: with its load too high to jump over. */
internal fun vanShape(isOncoming: Boolean): MeshShape = meshShape {
    standing(Point3(0f, 0f, -VAN_LENGTH / 2), turn = if (isOncoming) HALF_TURN else 0f, size = VAN_SIZE) {
        car(CityVan, Detail.SIMPLE)
        for (along in listOf(CityVan.frontAxle, CityVan.rearAxle)) standing(Point3(0f, CityVan.wheel.radius, along)) { axle(CityVan.wheel, CityVan.track(), Detail.SIMPLE) }
    }
    vanLoad()
    if (isOncoming) for (side in listOf(-1f, 1f)) lightOnRoad(side * 0.6f, from = 0.1f)
}

/** Crates on the roof, tied down. */
private fun MeshBuilder.vanLoad() {
    val rack = VAN_ROOF + 0.04f
    val length = VAN_LENGTH * 0.72f
    val middle = -VAN_LENGTH / 2
    for (side in listOf(-1f, 1f)) box(Point3(side * 0.72f, VAN_ROOF - 0.06f, middle), 0.07f, 0.13f, length, WorldColors.steel)
    val height = BLOCK_HEIGHT.toFloat() - rack
    val front = length * 0.56f
    box(Point3(0f, rack, middle - (length - front) / 2), 1.5f, height * 0.78f, front - 0.05f, WorldColors.crate, topColor = WorldColors.crateTop)
    box(Point3(0f, rack, middle + front / 2), 1.42f, height, length - front - 0.05f, WorldColors.crate, topColor = WorldColors.crateTop)
    for (z in listOf(middle - (length - front) / 2, middle + front / 2)) {
        val top = if (z < middle) height * 0.78f else height
        box(Point3(0f, rack, z), 1.54f, top + 0.02f, 0.12f, WorldColors.crateBand)
    }
}
