package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.world

import androidx.compose.ui.graphics.Color
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.ObstacleKind
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.scenery.farmTractor
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.scenery.hayBale
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.scenery.hayCart
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.scenery.house
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.scenery.spruce
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Finish
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.MeshBuilder
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.MeshShape
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Point3
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.meshShape
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private val Trunk = Color(0xFF5B4A3B)
private val PaintedRing = Color(0xFFF0EDE4)
private val LogBark = Color(0xFF6B4A30)
private val CutWood = Color(0xFFD8B27C)
private val WetEarth = Color(0xFF46372A)
private val Water = Color(0xFF3A3832)

/** The trunk has no branches as high as a car, so everybody sees past it. */
private const val CROWN_FROM = 4.2f

/** As large as [ObstacleKind] says. */
internal fun obstacleShape(kind: ObstacleKind): MeshShape = meshShape {
    when (kind) {
        ObstacleKind.TREE -> tree(radius = kind.halfWidth.toFloat())
        ObstacleKind.LOG -> log(half = kind.halfWidth.toFloat(), radius = kind.halfLength.toFloat())
        ObstacleKind.MUD -> mud(kind.halfWidth.toFloat(), kind.halfLength.toFloat())
        ObstacleKind.HOUSE -> house(RacerStyle, FarmHouses.first())
        ObstacleKind.TRACTOR -> farmTractor(RacerStyle)
        ObstacleKind.HAY -> hayBale(RacerStyle)
        ObstacleKind.HAY_CART -> hayCart(RacerStyle)
    }
}

/** With a white ring, as trees beside a road have it. */
private fun MeshBuilder.tree(radius: Float) {
    tube(Point3(0f, -0.3f, 0f), Point3(0f, CROWN_FROM + 2f, 0f), radius, radius * 0.6f, Trunk, sides = 9)
    tube(Point3(0f, 0.7f, 0f), Point3(0f, 1.35f, 0f), radius + 0.02f, radius * 0.96f, PaintedRing, sides = 9)
    standing(Point3(0f, CROWN_FROM, 0f)) { spruce(Random(5), height = 9f) }
}

private fun MeshBuilder.log(half: Float, radius: Float) {
    val y = radius * 0.9f
    tube(Point3(-half, y, 0f), Point3(half, y, 0f), radius, radius * 0.88f, LogBark, sides = 12)
    for (side in listOf(-1f, 1f)) tube(Point3(side * half, y, 0f), Point3(side * (half + 0.02f), y, 0f), radius * 0.85f, radius * 0.85f, CutWood, sides = 12)
    tube(Point3(half * 0.3f, y, 0f), Point3(half * 0.45f, y + radius * 1.7f, 0.1f), 0.09f, 0.06f, LogBark, sides = 6)
}

/** Wet earth with puddles in it. */
private fun MeshBuilder.mud(halfWidth: Float, halfLength: Float) {
    patch(Point3(0f, 0.03f, 0f), halfWidth, halfLength, WetEarth, Finish.GRASS, uneven = 0.12f)
    patch(Point3(-halfWidth * 0.35f, 0.045f, halfLength * 0.3f), halfWidth * 0.4f, halfLength * 0.42f, Water, Finish.GLASS, uneven = 0.2f)
    patch(Point3(halfWidth * 0.4f, 0.045f, -halfLength * 0.35f), halfWidth * 0.36f, halfLength * 0.38f, Water, Finish.GLASS, uneven = 0.2f)
}

private fun MeshBuilder.patch(middle: Point3, halfWidth: Float, halfLength: Float, color: Color, finish: Finish, uneven: Float) {
    val sides = 18
    val center = corner(middle, Point3.Up, color, finish.mark)
    val rim = List(sides) { side ->
        val angle = side * 2 * PI.toFloat() / sides
        val out = 1f - uneven * (0.5f + 0.5f * sin(angle * 3 + halfWidth * 7))
        corner(middle + Point3(sin(angle) * halfWidth * out, 0f, cos(angle) * halfLength * out), Point3.Up, color, finish.mark)
    }
    for (side in rim.indices) triangle(center, rim[side], rim[(side + 1) % sides])
}
