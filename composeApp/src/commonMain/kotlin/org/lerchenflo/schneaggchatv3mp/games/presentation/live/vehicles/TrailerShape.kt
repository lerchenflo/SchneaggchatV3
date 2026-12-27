package org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles

import androidx.compose.ui.graphics.Color
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Finish
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.MeshBuilder
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.MeshShape
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Point3
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.meshShape
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.cage.Skin
import kotlin.math.PI

// A small car that pulls two motorcycles. They are drawn one by one, but are one block for hits, see VehicleKind.CAR_WITH_TRAILER

internal const val WITH_TRAILER_WIDTH = 2f
internal const val WITH_TRAILER_LENGTH = 8.5f
private const val REAR = WITH_TRAILER_LENGTH / 2

/** Where the middle of the car is, from the middle of both. */
internal val CAR_MIDDLE = -REAR + SmallCar.length / 2

/** Where the trailer hangs on the car, from the middle of both. */
internal val HITCH = CAR_MIDDLE + SmallCar.length / 2

private const val BED_FROM = 1.1f
private const val BED_WIDTH = 1.5f
private const val BED_LENGTH = REAR - BED_FROM
private const val BED_MIDDLE = (BED_FROM + REAR) / 2

/** Of the bed, from the hitch. */
internal val TRAILER_MIDDLE = BED_MIDDLE - HITCH
internal const val TRAILER_LENGTH = BED_LENGTH
private const val BED_FLOOR = 0.42f
private const val BED_THICKNESS = 0.08f
private const val TRAILER_AXLE = 2.85f
private val TrailerWheel = WheelForm(radius = 0.28f, width = 0.17f, spokes = 6, rimShare = 0.62f)

private const val MOTORCYCLE_WHEEL = 0.31f
private const val MOTORCYCLE_AXLE = 0.7f
private val Zinc = Skin(Finish.DULL, Color(0xFF8E959B))
private val Strap = Skin(Finish.DULL, Color(0xFFD9870E))
private val Tire = Skin(Finish.DULL, Color(0xFF131416))
private val RedTank = Skin(Finish.GLASS, Color(0xFFA0131A))
private val GreenTank = Skin(Finish.GLASS, Color(0xFF1E7D4B))

/** The car alone, around the middle of both. */
internal fun pullingCarShape(detail: Detail): MeshShape = meshShape { standing(Point3(0f, 0f, CAR_MIDDLE)) { car(SmallCar, detail) } }

internal fun pullingCarAxles(detail: Detail): List<VehicleAxle<MeshShape>> {
    val mesh = axleShape(SmallCar.wheel, SmallCar.track(), detail)
    return listOf(SmallCar.frontAxle, SmallCar.rearAxle).map { VehicleAxle(mesh, CAR_MIDDLE + it, SmallCar.wheel.radius) }
}

/** Everything but the wheels. The hitch is at zero, there it turns. */
internal fun trailerShape(): MeshShape = meshShape {
    standing(Point3(0f, 0f, -HITCH)) {
        bed()
        lampsOfTrailer()
        val floor = BED_FLOOR + BED_THICKNESS
        // Head to tail, so that both handlebars have room
        standing(Point3(-0.38f, floor, BED_MIDDLE)) { motorcycle(RedTank) }
        standing(Point3(0.38f, floor, BED_MIDDLE), turn = PI.toFloat()) { motorcycle(GreenTank) }
        for (side in Sides) for (end in listOf(-0.55f, 0.55f)) strap(side, BED_MIDDLE + end)
    }
}

internal fun trailerAxle(detail: Detail) = VehicleAxle(axleShape(TrailerWheel, WITH_TRAILER_WIDTH - TrailerWheel.width, detail), TRAILER_AXLE - HITCH, TrailerWheel.radius)

private fun MeshBuilder.bed() {
    solid(Point3(0f, BED_FLOOR, BED_MIDDLE), BED_WIDTH, BED_THICKNESS, BED_LENGTH, Zinc)
    solid(Point3(0f, 0.25f, TRAILER_AXLE), WITH_TRAILER_WIDTH - TrailerWheel.width * 2, 0.07f, 0.07f, CarSkins.Plastic)
    for (side in Sides) {
        solid(Point3(side * (BED_WIDTH / 2 - 0.02f), BED_FLOOR + BED_THICKNESS, BED_MIDDLE), 0.04f, 0.16f, BED_LENGTH, Zinc)
        solid(Point3(side * (WITH_TRAILER_WIDTH - TrailerWheel.width) / 2, 0.6f, TRAILER_AXLE), TrailerWheel.width + 0.06f, 0.05f, 0.74f, CarSkins.Plastic)
        // The two bars that meet at the hitch
        pipe(Point3(side * 0.55f, BED_FLOOR, BED_FROM + 0.1f), Point3(0f, BED_FLOOR, HITCH + 0.3f), 0.035f, Zinc)
    }
    pipe(Point3(0f, BED_FLOOR, HITCH + 0.35f), Point3(0f, BED_FLOOR, HITCH - 0.05f), 0.04f, CarSkins.Plastic)
}

private fun MeshBuilder.lampsOfTrailer() {
    val back = REAR - 0.03f
    solid(Point3(0f, 0.28f, back), WITH_TRAILER_WIDTH * 0.92f, 0.16f, 0.04f, CarSkins.Plastic)
    solid(Point3(0f, 0.3f, back + 0.025f), 0.5f, 0.11f, 0.01f, CarSkins.NumberPlate)
    for (side in Sides) {
        solid(Point3(side * 0.58f, 0.31f, back + 0.025f), 0.24f, 0.1f, 0.01f, CarSkins.RearLampBright)
        solid(Point3(side * 0.81f, 0.31f, back + 0.025f), 0.16f, 0.1f, 0.01f, if (side < 0f) CarSkins.LeftIndicator else CarSkins.RightIndicator)
    }
}

/** From the edge of the bed to the frame of the motorcycle beside it. */
private fun MeshBuilder.strap(side: Float, z: Float) =
    pipe(Point3(side * (BED_WIDTH / 2 - 0.04f), BED_FLOOR + 0.2f, z), Point3(side * 0.42f, BED_FLOOR + 0.78f, z * 0.6f + BED_MIDDLE * 0.4f), 0.014f, Strap, sides = 4)

/** Stands at zero and looks towards -z, about 2 m long. */
private fun MeshBuilder.motorcycle(tank: Skin) {
    val metal = CarSkins.Chrome
    for (end in Sides) {
        val hub = Point3(0f, MOTORCYCLE_WHEEL, end * MOTORCYCLE_AXLE)
        fun wheel(radius: Float, halfWidth: Float, skin: Skin) = pipe(hub + Point3(-halfWidth, 0f, 0f), hub + Point3(halfWidth, 0f, 0f), radius, skin, sides = 14)
        wheel(MOTORCYCLE_WHEEL, 0.06f, Tire)
        wheel(MOTORCYCLE_WHEEL * 0.66f, 0.063f, metal)
        wheel(MOTORCYCLE_WHEEL * 0.56f, 0.066f, CarSkins.Dark)
    }
    val head = Point3(0f, 0.92f, -0.4f)
    for (side in Sides) {
        pipe(Point3(side * 0.09f, MOTORCYCLE_WHEEL, -MOTORCYCLE_AXLE), head + Point3(side * 0.09f, 0f, 0f), 0.028f, metal)
        pipe(Point3(side * 0.09f, MOTORCYCLE_WHEEL, MOTORCYCLE_AXLE), Point3(side * 0.09f, 0.45f, 0.1f), 0.028f, CarSkins.Plastic)
        pipe(head, head + Point3(side * 0.34f, 0.12f, 0.1f), 0.018f, CarSkins.Plastic)
    }
    solid(Point3(0f, 0.27f, -0.05f), 0.26f, 0.36f, 0.46f, CarSkins.Plastic)
    pipe(Point3(0.15f, 0.34f, -0.1f), Point3(0.17f, 0.46f, 0.85f), 0.045f, metal, sides = 8)
    ellipsoid(Point3(0f, 0.8f, -0.12f), Point3(0.15f, 0.15f, 0.32f), tank.color, rings = 6, sides = 10, glow = tank.finish.mark)
    solid(Point3(0f, 0.72f, 0.42f), 0.22f, 0.09f, 0.62f, CarSkins.Seat)
    solid(Point3(0f, 0.68f, 0.78f), 0.14f, 0.05f, 0.34f, tank)
    ellipsoid(Point3(0f, 0.88f, -0.52f), Point3(0.1f, 0.1f, 0.08f), CarSkins.Mirror.color, rings = 5, sides = 8, glow = CarSkins.Mirror.finish.mark)
}
