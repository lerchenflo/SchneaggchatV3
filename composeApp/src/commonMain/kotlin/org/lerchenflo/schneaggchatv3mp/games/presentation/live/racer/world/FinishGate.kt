package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.world

import androidx.compose.ui.graphics.Color
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.MeshBuilder
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.MeshShape
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Point3
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.meshShape

private val Light = Color(0xFFF1F1EE)
private val Dark = Color(0xFF17191C)
private val Post = Color(0xFF9AA2A9)
private const val CLEARANCE = 6.4f
private const val FIELD = 0.8f
private const val ROWS = 3
private const val LINE_LIFT = 0.016f

/** A chequered line across the road and a banner of the same pattern over it. */
internal fun finishGate(lanes: Int): MeshShape = meshShape {
    val half = pavedHalf(lanes)
    val columns = (half * 2 / FIELD).toInt()
    for (row in 0 until ROWS) for (column in 0 until columns) {
        val color = if ((row + column) % 2 == 0) Light else Dark
        val left = -half + column * FIELD
        onRoad(left, row * FIELD, color)
        box(Point3(left + FIELD / 2, CLEARANCE + row * FIELD, 0f), FIELD, FIELD, 0.12f, color)
    }
    for (side in listOf(-1f, 1f)) {
        val x = side * (half + 0.7f)
        tube(Point3(x, 0f, 0f), Point3(x, CLEARANCE + ROWS * FIELD, 0f), 0.2f, 0.16f, Post, sides = 12)
    }
}

private fun MeshBuilder.onRoad(left: Float, behind: Float, color: Color) = quad(
    Point3(left, LINE_LIFT, -behind),
    Point3(left + FIELD, LINE_LIFT, -behind),
    Point3(left + FIELD, LINE_LIFT, -behind - FIELD),
    Point3(left, LINE_LIFT, -behind - FIELD),
    color,
)
