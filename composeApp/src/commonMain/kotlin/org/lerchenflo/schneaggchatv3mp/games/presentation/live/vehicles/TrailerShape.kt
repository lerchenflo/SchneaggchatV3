package org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles

import androidx.compose.ui.graphics.Color
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Finish
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.MeshBuilder
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.MeshShape
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Point3
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.meshShape
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.cage.Skin
import kotlin.math.PI

// A small car that pulls two supermotos. They are drawn one by one, but are one block for hits, see VehicleKind.CAR_WITH_TRAILER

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

private val Zinc = Skin(Finish.DULL, Color(0xFF8E959B))
private val Strap = Skin(Finish.DULL, Color(0xFFD9870E))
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
        standing(Point3(-0.38f, floor, BED_MIDDLE)) { supermoto(RedTank) }
        standing(Point3(0.38f, floor, BED_MIDDLE), turn = PI.toFloat()) { supermoto(GreenTank) }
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

/** From the edge of the bed to the frame of the supermoto beside it. */
private fun MeshBuilder.strap(side: Float, z: Float) =
    pipe(Point3(side * (BED_WIDTH / 2 - 0.04f), BED_FLOOR + 0.2f, z), Point3(side * 0.42f, BED_FLOOR + 0.78f, z * 0.6f + BED_MIDDLE * 0.4f), 0.014f, Strap, sides = 4)
