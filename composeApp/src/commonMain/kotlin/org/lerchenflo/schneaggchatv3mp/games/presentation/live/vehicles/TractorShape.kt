package org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles

import androidx.compose.ui.graphics.Color
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Finish
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.meshShape
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.MeshBuilder
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.MeshShape
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Point3
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.cage.block
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.cage.boxCorners
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.cage.cageSkin
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.cage.divided
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.cage.roundedBlock
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.cage.Skin
import kotlin.math.cos
import kotlin.math.PI
import kotlin.math.sin

// Mows a lawn in real life, so it is drawn much bigger than it is: it is hit like every other car

internal const val TRACTOR_WIDTH = 1.7f
internal const val TRACTOR_LENGTH = 3.5f
private const val FRONT_AXLE = -1.08f
private const val REAR_AXLE = 0.82f
private val FrontWheel = WheelForm(radius = 0.32f, width = 0.24f, spokes = 6, rimShare = 0.56f, rim = Color(0xFFF2C21B))
private val RearWheel = WheelForm(radius = 0.54f, width = 0.42f, spokes = 6, rimShare = 0.52f, rim = Color(0xFFF2C21B))

private const val FENDER_STEPS = 12
private const val FENDER_THICKNESS = 0.05f
private const val FENDER_HALF_WIDTH = 0.23f

/** Of the backrest of the seat. */
private val Hip = Point3(0f, 1.06f, 0.82f)
private val Lamp = Skin(Finish.HEADLIGHT, Color(0xFFFFF6E3))
private val Knives = Skin(Finish.DULL, Color(0xFFE3A512))

/**
 * The steered front wheels and the big rear ones.
 * Keywords: tractor, axle, wheels, front, rear, steer
 */
internal fun tractorAxles(detail: Detail): List<VehicleAxle<MeshShape>> =
    steeredWheels(FrontWheel, TRACTOR_WIDTH - FrontWheel.width, FRONT_AXLE, detail) +
        VehicleAxle(axleShape(RearWheel, TRACTOR_WIDTH - RearWheel.width, detail), REAR_AXLE, RearWheel.radius)

/** Everything but the wheels. White lacquer gets the color that was chosen. */
internal fun tractorShape(detail: Detail): MeshShape = meshShape {
    chassis(detail)
    bonnet(detail)
    mower(detail)
    for (side in Sides) fender(Point3(side * (TRACTOR_WIDTH / 2 - RearWheel.width / 2), RearWheel.radius, REAR_AXLE))
    grassBox(detail)
    lowSeat(detail)
    driver(Hip, detail)
    legs(detail)
}

private fun MeshBuilder.chassis(detail: Detail) {
    val dark = CarSkins.Plastic
    block(Point3(0f, 0.5f, -0.1f), 0.5f, 0.26f, 2.6f, dark, divisions = 1)
    for ((wheel, at) in listOf(FrontWheel to FRONT_AXLE, RearWheel to REAR_AXLE)) {
        tube(Point3(-0.62f, wheel.radius, at), Point3(0.62f, wheel.radius, at), 0.06f, 0.06f, dark.color, sides = 8, glow = dark.finish.mark)
    }
    // Where the feet stand, and what carries the seat
    for (side in Sides) block(Point3(side * 0.42f, 0.5f, 0.02f), 0.5f, 0.05f, 0.72f, dark, divisions = 1)
    block(Point3(0f, 0.78f, 0.82f), 0.86f, 0.36f, 0.9f, CarSkins.Lacquer, detail.divisions)
}

private fun MeshBuilder.bonnet(detail: Detail) {
    val nose = -1.62f
    val end = -0.22f
    val middle = (nose + end) / 2
    // It falls a bit towards the front
    val corners = boxCorners(Point3(0f, 0.92f, middle), 0.8f, 0.6f, end - nose).map { if (it.y > 0.92f && it.z < middle) it + Point3(0f, -0.1f, 0.06f) else it }
    cageSkin(roundedBlock(corners, CarSkins.Lacquer).divided(detail.divisions))
    block(Point3(0f, 1.02f, end + 0.05f), 0.66f, 0.52f, 0.24f, CarSkins.Dashboard, detail.divisions)
    block(Point3(0f, 0.76f, nose + 0.02f), 0.46f, 0.26f, 0.06f, CarSkins.Trim, divisions = 1)
    for (bar in 0..3) block(Point3(0f, 0.68f + bar * 0.055f, nose - 0.012f), 0.42f, 0.014f, 0.03f, CarSkins.Chrome, divisions = 1)
    for (side in Sides) {
        for (slot in 0..3) block(Point3(side * 0.395f, 0.9f, middle - 0.28f + slot * 0.16f), 0.03f, 0.2f, 0.07f, CarSkins.Trim, divisions = 1)
        lamp(Point3(side * 0.23f, 0.98f, nose + 0.05f), towards = -1f, radius = 0.085f, Lamp, detail)
        lamp(Point3(side * 0.34f, 0.72f, nose + 0.05f), towards = -1f, radius = 0.05f, indicator(side), detail)
    }
    steering(detail)
    // The exhaust stands on it
    val pipe = Point3(0.27f, 1.1f, -1.18f)
    tube(pipe, pipe + Point3(0f, 0.46f, 0f), 0.035f, 0.035f, CarSkins.Chrome.color, sides = 10, glow = CarSkins.Chrome.finish.mark)
    tube(pipe + Point3(0f, 0.12f, 0f), pipe + Point3(0f, 0.34f, 0f), 0.06f, 0.06f, CarSkins.Plastic.color, sides = 10, glow = CarSkins.Plastic.finish.mark)
}

/** Where the hands of the driver are. */
private fun MeshBuilder.steering(detail: Detail) {
    val wheel = Hip + Point3(0f, 0.34f, -0.56f)
    tube(Point3(0f, 1.1f, -0.12f), wheel, 0.03f, 0.03f, CarSkins.Dashboard.color, sides = detail.sides / 3, glow = CarSkins.Dashboard.finish.mark)
    steeringWheel(wheel)
}

private fun indicator(side: Float): Skin = if (side < 0f) CarSkins.LeftIndicator else CarSkins.RightIndicator

/** Round and flat. [towards]: -1 to the front, 1 to the rear. */
private fun MeshBuilder.lamp(at: Point3, towards: Float, radius: Float, light: Skin, detail: Detail) {
    fun out(by: Float) = at + Point3(0f, 0f, towards * by)
    val sides = maxOf(8, detail.sides / 3)
    tube(out(-0.04f), out(0.05f), radius * 1.2f, radius * 1.2f, CarSkins.Trim.color, sides = sides, glow = CarSkins.Trim.finish.mark)
    tube(out(0.04f), out(0.062f), radius, radius * 0.9f, light.color, sides = sides, glow = light.finish.mark)
}

/** Between the axles, close to the ground. The grass comes out on the right. */
private fun MeshBuilder.mower(detail: Detail) {
    block(Point3(0f, 0.27f, -0.2f), 1.5f, 0.2f, 1.02f, Knives, detail.divisions)
    block(Point3(0f, 0.38f, -0.2f), 0.9f, 0.08f, 0.6f, CarSkins.Plastic, divisions = 1)
    block(Point3(0.74f, 0.27f, -0.12f), 0.2f, 0.16f, 0.46f, CarSkins.Plastic, divisions = 1)
}

/** An arch over a rear wheel, [middle] is where that turns. */
private fun MeshBuilder.fender(middle: Point3) {
    val inner = RearWheel.radius + 0.07f
    fun at(step: Int, radius: Float, x: Float): Point3 {
        // From low behind the wheel over it down to the feet
        val angle = (-0.36f + 0.78f * step / FENDER_STEPS) * PI.toFloat()
        return middle + Point3(x, cos(angle) * radius, -sin(angle) * radius)
    }
    val outer = inner + FENDER_THICKNESS
    val skin = CarSkins.Lacquer
    val left = -FENDER_HALF_WIDTH
    val right = FENDER_HALF_WIDTH
    repeat(FENDER_STEPS) { step ->
        val next = step + 1
        fun face(a: Point3, b: Point3, c: Point3, d: Point3) = quad(a, b, c, d, skin.color, glow = skin.finish.mark)
        face(at(step, outer, left), at(step, outer, right), at(next, outer, right), at(next, outer, left))
        face(at(next, inner, left), at(next, inner, right), at(step, inner, right), at(step, inner, left))
        face(at(step, inner, right), at(next, inner, right), at(next, outer, right), at(step, outer, right))
        face(at(step, outer, left), at(next, outer, left), at(next, inner, left), at(step, inner, left))
    }
    fun end(step: Int, isFirst: Boolean) {
        val corners = listOf(at(step, inner, left), at(step, inner, right), at(step, outer, right), at(step, outer, left)).let { if (isFirst) it else it.reversed() }
        quad(corners[0], corners[1], corners[2], corners[3], skin.color, glow = skin.finish.mark)
    }
    end(step = 0, isFirst = true)
    end(step = FENDER_STEPS, isFirst = false)
}

/** Behind the driver, with the lamps for whoever comes after. */
private fun MeshBuilder.grassBox(detail: Detail) {
    val rear = TRACTOR_LENGTH / 2
    block(Point3(0f, 0.92f, rear - 0.24f), 0.86f, 0.62f, 0.46f, CarSkins.Plastic, detail.divisions)
    block(Point3(0f, 1.24f, rear - 0.24f), 0.9f, 0.07f, 0.5f, CarSkins.Lacquer, detail.divisions)
    block(Point3(0f, 0.78f, rear - 0.005f), 0.42f, 0.11f, 0.02f, CarSkins.NumberPlate, divisions = 1)
    for (side in Sides) {
        lamp(Point3(side * 0.31f, 1.02f, rear - 0.03f), towards = 1f, radius = 0.075f, CarSkins.RearLampBright, detail)
        lamp(Point3(side * 0.31f, 0.8f, rear - 0.03f), towards = 1f, radius = 0.05f, indicator(side), detail)
    }
}

/** Without a headrest, so the driver is seen from behind. */
private fun MeshBuilder.lowSeat(detail: Detail) {
    block(Hip + Point3(0f, -0.04f, -0.2f), 0.56f, 0.14f, 0.52f, CarSkins.Seat, detail.divisions)
    block(Hip + Point3(0f, 0.14f, 0.07f), 0.54f, 0.34f, 0.12f, CarSkins.SeatEdge, detail.divisions)
}

/** In a car nobody sees them. */
private fun MeshBuilder.legs(detail: Detail) {
    val sides = maxOf(6, detail.sides / 5)
    for (side in Sides) {
        val hip = Hip + Point3(side * 0.12f, 0.08f, -0.16f)
        val knee = Hip + Point3(side * 0.24f, 0.12f, -0.6f)
        val foot = Point3(side * 0.34f, 0.6f, Hip.z - 0.68f)
        tube(hip, knee, 0.09f, 0.075f, CarSkins.Overall.color, sides = sides)
        ellipsoid(knee, Point3(0.078f, 0.078f, 0.078f), CarSkins.Overall.color, rings = 6, sides = sides)
        tube(knee, foot, 0.07f, 0.055f, CarSkins.Overall.color, sides = sides)
        block(foot + Point3(0f, -0.02f, -0.07f), 0.12f, 0.1f, 0.28f, CarSkins.Trim, divisions = 1)
    }
}
