package org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles

import androidx.compose.ui.graphics.Color
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.MeshShape
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.meshShape
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Finish
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.MeshBuilder
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Point3
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.cage.Skin
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// A motocross bike with small, wide road wheels: high and slim, a flat seat, high fenders, a wide handlebar

private const val WHEEL = 0.3f
private const val RIM = 0.215f
private const val SPOKES = 6
private const val FRONT_TIRE = 0.12f
private const val REAR_TIRE = 0.16f

/** So much wider is a tire with knobs. */
private const val KNOBS = 0.04f
private const val BRAKE_DISC = 0.16f
private val FrontHub = Point3(0f, WHEEL, -0.74f)
private val RearHub = Point3(0f, WHEEL, 0.72f)
private val SteeringHead = Point3(0f, 0.98f, -0.42f)
private val Tire = Skin(Finish.DULL, Color(0xFF131416))
private val Gold = Skin(Finish.CHROME, Color(0xFFB98A2E))
private val Aluminium = Skin(Finish.DULL, Color(0xFFA4AAB0))

/** Stands at zero and looks towards -z, about 2 m long. Its plastic parts are of [plastic]. */
internal fun MeshBuilder.supermoto(plastic: Skin, hasWheels: Boolean = true) {
    if (hasWheels) {
        roadWheel(FrontHub, FRONT_TIRE)
        roadWheel(RearHub, REAR_TIRE)
    }
    fork()
    handlebar(plastic)
    engineAndFrame()
    exhaust()
    plastics(plastic)
}

/**
 * The wheels of a motorcycle on their own, so that they turn. The enduro has wider tires on dark rims.
 * Keywords: wheels, motorcycle, axle, turn, enduro, supermoto
 */
internal fun motorcycleAxles(isEnduro: Boolean): List<VehicleAxle<MeshShape>> = listOf(FrontHub to FRONT_TIRE, RearHub to REAR_TIRE).map { (hub, width) ->
    val mesh = meshShape { roadWheel(Point3(0f, 0f, 0f), if (isEnduro) width + KNOBS else width, if (isEnduro) CarSkins.Dark else Gold) }
    VehicleAxle(mesh, at = hub.z, WHEEL, isSteered = hub == FrontHub)
}

/** What an enduro has on top of a supermoto: guards for the hands, a high screen and a bag behind the seat. */
internal fun MeshBuilder.enduroGear(plastic: Skin) {
    for (side in Sides) solid(Point3(side * 0.38f, 1.09f, -0.36f), 0.1f, 0.12f, 0.06f, CarSkins.Plastic)
    plate(x = 0f, width = 0.22f, plastic, -0.5f to 1.05f, -0.56f to 1.06f, -0.44f to 1.34f, -0.4f to 1.33f)
    solid(Point3(0f, 1.01f, 0.86f), 0.3f, 0.2f, 0.26f, CarSkins.Plastic)
}

/**
 * The headlight in the mask and the rear light under the seat, only for a motorcycle that is ridden.
 * Keywords: lamps, headlight, rear light, brake, motorcycle
 */
internal fun MeshBuilder.motorcycleLamps() {
    solid(Point3(0f, 0.86f, -0.53f), 0.12f, 0.1f, 0.05f, CarSkins.Lens)
    solid(Point3(0f, 0.92f, 1.03f), 0.1f, 0.05f, 0.04f, CarSkins.RearLampBright)
}

/** Somebody who sits on it, leaning forward with the hands on the grips. */
internal fun MeshBuilder.motorcycleRider() {
    val suit = CarSkins.Plastic
    val hip = Point3(0f, 1.02f, 0.2f)
    val shoulders = Point3(0f, 1.48f, -0.04f)
    pipe(hip, shoulders, 0.17f, suit, sides = 8)
    pipe(shoulders + Point3(0f, 0.12f, -0.03f), shoulders + Point3(0f, 0.34f, -0.07f), 0.14f, CarSkins.Lacquer, sides = 10)
    for (side in Sides) {
        val shoulder = shoulders + Point3(side * 0.2f, -0.06f, 0f)
        val elbow = Point3(side * 0.32f, 1.24f, -0.14f)
        pipe(shoulder, elbow, 0.055f, suit)
        pipe(elbow, Point3(side * 0.3f, 1.15f, -0.31f), 0.045f, suit)
        val knee = Point3(side * 0.19f, 0.92f, -0.2f)
        pipe(hip + Point3(side * 0.1f, 0f, 0f), knee, 0.085f, suit)
        pipe(knee, Point3(side * 0.2f, 0.45f, 0f), 0.06f, suit)
    }
}

private fun MeshBuilder.roadWheel(hub: Point3, width: Float, rim: Skin = Gold) {
    fun disc(radius: Float, halfWidth: Float, skin: Skin) = pipe(hub - Point3(halfWidth, 0f, 0f), hub + Point3(halfWidth, 0f, 0f), radius, skin, sides = 16)
    disc(WHEEL, width / 2, Tire)
    disc(RIM, width / 2 + 0.002f, rim)
    disc(RIM * 0.86f, width / 2 + 0.004f, CarSkins.Dark)
    for (side in Sides) for (spoke in 0 until SPOKES) {
        val angle = spoke * PI.toFloat() / SPOKES
        val out = Point3(0f, sin(angle) * RIM * 0.86f, cos(angle) * RIM * 0.86f)
        val middle = hub + Point3(side * (width / 2 + 0.006f), 0f, 0f)
        pipe(middle - out, middle + out, 0.005f, CarSkins.Chrome, sides = 3)
    }
    disc(0.045f, width / 2 + 0.03f, Aluminium)
    pipe(hub - Point3(width / 2 + 0.02f, 0f, 0f), hub - Point3(width / 2 + 0.012f, 0f, 0f), BRAKE_DISC, CarSkins.Chrome, sides = 14)
}

/** Upside down: the thick part is above. */
private fun MeshBuilder.fork() = Sides.forEach { side ->
    val aside = Point3(side * 0.105f, 0f, 0f)
    val change = FrontHub + (SteeringHead - FrontHub) * 0.42f
    pipe(FrontHub + aside, change + aside, 0.021f, CarSkins.Chrome)
    pipe(change + aside, SteeringHead + aside, 0.031f, Gold, sides = 8)
}

private fun MeshBuilder.handlebar(plastic: Skin) {
    solid(SteeringHead, 0.25f, 0.04f, 0.09f, Aluminium)
    for (side in Sides) {
        val bend = Point3(side * 0.16f, 1.12f, -0.36f)
        val grip = Point3(side * 0.27f, 1.14f, -0.32f)
        val end = Point3(side * 0.4f, 1.15f, -0.27f)
        pipe(SteeringHead + Point3(side * 0.05f, 0.03f, 0.03f), bend, 0.014f, Aluminium)
        pipe(bend, grip, 0.014f, Aluminium)
        pipe(grip, end, 0.02f, CarSkins.Plastic)
        solid(Point3(side * 0.32f, 1.08f, -0.41f), 0.17f, 0.11f, 0.03f, plastic)
    }
}

private fun MeshBuilder.engineAndFrame() {
    solid(Point3(0f, 0.25f, -0.04f), 0.25f, 0.24f, 0.38f, CarSkins.Plastic)
    pipe(Point3(0f, 0.48f, -0.1f), Point3(0f, 0.74f, -0.17f), 0.08f, Aluminium, sides = 8)
    pipe(SteeringHead - Point3(0f, 0.08f, 0f), Point3(0f, 0.3f, -0.27f), 0.03f, Aluminium)
    for (side in Sides) {
        val pivot = Point3(side * 0.12f, 0.43f, 0.18f)
        pipe(Point3(side * 0.05f, 0.88f, -0.38f), pivot, 0.03f, Aluminium)
        pipe(pivot, RearHub + Point3(side * 0.12f, 0f, 0f), 0.033f, Aluminium)
        pipe(Point3(side * 0.08f, 0.78f, 0.05f), Point3(side * 0.07f, 0.87f, 0.66f), 0.016f, CarSkins.Plastic)
    }
}

/** Under the engine and up to a short silencer beside the seat. */
private fun MeshBuilder.exhaust() {
    val bends = listOf(Point3(0.04f, 0.66f, -0.22f), Point3(0.12f, 0.42f, -0.3f), Point3(0.16f, 0.46f, 0.1f), Point3(0.16f, 0.68f, 0.36f))
    bends.zipWithNext { from, to -> pipe(from, to, 0.024f, CarSkins.Chrome) }
    pipe(bends.last(), Point3(0.17f, 0.82f, 0.82f), 0.055f, Aluminium, sides = 8)
}

private fun MeshBuilder.plastics(plastic: Skin) {
    // Fenders, high above the wheels
    plate(x = 0f, width = 0.15f, plastic, -0.34f to 0.77f, -1.0f to 0.7f, -1.0f to 0.73f, -0.34f to 0.81f)
    plate(x = 0f, width = 0.16f, plastic, 1.04f to 0.98f, 0.56f to 0.85f, 0.56f to 0.91f, 1.04f to 1.01f)
    // The mask in front of the handlebar
    plate(x = 0f, width = 0.2f, plastic, -0.47f to 0.81f, -0.55f to 0.81f, -0.48f to 1.07f, -0.44f to 1.07f)
    plate(x = 0f, width = 0.2f, plastic, 0.05f to 0.7f, -0.36f to 0.74f, -0.34f to 0.97f, 0f to 0.96f)
    plate(x = 0f, width = 0.17f, CarSkins.Seat, 0.76f to 0.91f, -0.12f to 0.86f, -0.18f to 0.98f, 0.78f to 0.99f)
    for (side in Sides) {
        plate(x = side * 0.14f, width = 0.04f, plastic, 0f to 0.62f, -0.36f to 0.64f, -0.44f to 0.9f, -0.04f to 0.94f)
        plate(x = side * 0.1f, width = 0.04f, plastic, 0.56f to 0.72f, 0.04f to 0.58f, 0.02f to 0.86f, 0.66f to 0.9f)
        plate(x = side * 0.123f, width = 0.01f, CarSkins.NumberPlate, 0.44f to 0.72f, 0.16f to 0.66f, 0.16f to 0.84f, 0.46f to 0.87f)
    }
}
