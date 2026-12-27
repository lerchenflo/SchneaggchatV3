package org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Finish
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.MeshShape
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Point3
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.meshShape
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sign
import kotlin.math.sin

/** Above the road, below its lines. */
internal const val CONTACT_SHADOW_LIFT = 0.008f
private const val SIDES = 40

/** 2 is an ellipse, more has tighter corners. */
private const val CORNERS = 3.4f

/** As shares of the vehicle's size, from the rim to the middle. */
private val Rings = listOf(1.24f, 1.08f, 0.96f, 0.8f, 0.01f)
private val Darkness = Profile(0f to 0.92f, 0.8f to 0.9f, 0.96f to 0.72f, 1.08f to 0.3f, 1.24f to 0f)

/** Hardly any light gets under a vehicle, its [middle] is along it. It lies on a [road] of this color and is one with it at its rim. */
internal fun contactShadow(width: Float, length: Float, road: Color, middle: Float = 0f): MeshShape = meshShape {
    fun shareAt(point: Point3) = (abs(point.x * 2 / width).pow(CORNERS) + abs((point.z - middle) * 2 / length).pow(CORNERS)).pow(1 / CORNERS)
    skin(columns = SIDES, rows = Rings.size, isClosed = true, glow = Finish.ASPHALT.mark, color = { lerp(road, Color.Black, Darkness.at(shareAt(it))) }) { column, row ->
        val angle = column * 2 * PI.toFloat() / SIDES
        Point3(Rings[row] * width / 2 * roundedSquare(sin(angle)), 0f, middle + Rings[row] * length / 2 * roundedSquare(cos(angle)))
    }
}

private fun roundedSquare(way: Float): Float = sign(way) * abs(way).pow(2 / CORNERS)
