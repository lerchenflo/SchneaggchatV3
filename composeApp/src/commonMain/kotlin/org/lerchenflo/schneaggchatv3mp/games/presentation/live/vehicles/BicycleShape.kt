package org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles

import androidx.compose.ui.graphics.Color
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Finish
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.MeshBuilder
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Point3
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.cage.Skin
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// Two bicycles on a rack behind a car. Only something to look at, for hits the car is as long as without them

private const val RACK_HEIGHT = 0.5f
private const val RACK_WIDTH = 1.3f
private const val RACK_THICKNESS = 0.05f
private const val FIRST_BICYCLE = 0.2f
private const val SECOND_BICYCLE = 0.42f
private const val RACK_LENGTH = 0.55f

private const val WHEEL = 0.33f
private const val AXLE = 0.52f
private const val WHEEL_PIECES = 12
private val Tire = Skin(Finish.DULL, Color(0xFF131416))
private val BlueFrame = Skin(Finish.GLASS, Color(0xFF1C8A9A))
private val OrangeFrame = Skin(Finish.GLASS, Color(0xFFD9870E))

/** Hangs on a car that ends at zero, towards +z. */
internal fun MeshBuilder.bicycleRack() {
    val floor = RACK_HEIGHT - RACK_THICKNESS
    for (side in Sides) solid(Point3(side * 0.35f, floor, RACK_LENGTH / 2 - 0.05f), 0.05f, RACK_THICKNESS, RACK_LENGTH + 0.1f, CarSkins.Plastic)
    for (z in listOf(FIRST_BICYCLE, SECOND_BICYCLE)) solid(Point3(0f, floor, z), RACK_WIDTH, RACK_THICKNESS, 0.08f, CarSkins.Plastic)
    pipe(Point3(0f, floor, 0.08f), Point3(0f, RACK_HEIGHT + 0.75f, 0.08f), 0.025f, CarSkins.Plastic)
    // Head to tail, so that both handlebars have room
    standing(Point3(0f, RACK_HEIGHT, FIRST_BICYCLE), turn = PI.toFloat() / 2) { bicycle(BlueFrame) }
    standing(Point3(0f, RACK_HEIGHT, SECOND_BICYCLE), turn = -PI.toFloat() / 2) { bicycle(OrangeFrame) }
}

/** Stands at zero and looks towards -z, about 1.7 m long. */
private fun MeshBuilder.bicycle(frame: Skin) {
    val front = Point3(0f, WHEEL, -AXLE)
    val rear = Point3(0f, WHEEL, AXLE)
    val pedals = Point3(0f, 0.3f, 0.08f)
    val saddle = Point3(0f, 0.92f, 0.25f)
    val underSaddle = Point3(0f, 0.75f, 0.21f)
    val head = Point3(0f, 0.82f, -0.34f)
    bicycleWheel(front)
    bicycleWheel(rear)
    fun bar(from: Point3, to: Point3) = pipe(from, to, 0.02f, frame, sides = 5)
    bar(pedals, underSaddle)
    bar(pedals, head)
    bar(underSaddle, head)
    bar(pedals, rear)
    bar(underSaddle, rear)
    bar(head, front)
    pipe(underSaddle, saddle, 0.014f, CarSkins.Chrome, sides = 4)
    solid(saddle, 0.13f, 0.05f, 0.25f, CarSkins.Seat)
    val stem = Point3(0f, 0.95f, -0.36f)
    pipe(head, stem, 0.016f, CarSkins.Chrome, sides = 4)
    pipe(stem + Point3(-0.1f, 0f, 0f), stem + Point3(0.1f, 0f, 0f), 0.016f, CarSkins.Plastic, sides = 4)
}

private fun MeshBuilder.bicycleWheel(hub: Point3) {
    val rim = List(WHEEL_PIECES) { piece ->
        val angle = piece * 2 * PI.toFloat() / WHEEL_PIECES
        hub + Point3(0f, sin(angle) * WHEEL, cos(angle) * WHEEL)
    }
    rim.forEachIndexed { piece, from ->
        pipe(from, rim[(piece + 1) % WHEEL_PIECES], 0.022f, Tire, sides = 4)
        if (piece < WHEEL_PIECES / 2) pipe(from, rim[piece + WHEEL_PIECES / 2], 0.004f, CarSkins.Chrome, sides = 3)
    }
}
