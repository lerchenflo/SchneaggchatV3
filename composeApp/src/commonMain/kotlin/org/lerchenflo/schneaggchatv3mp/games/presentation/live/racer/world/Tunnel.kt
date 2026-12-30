package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.world

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.ENTRY_WIDTH
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Finish
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.MeshBuilder
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Point3
import kotlin.math.abs
import kotlin.math.exp

private val Wall = Color(0xFFB79E78)
private val DarkWall = Color(0xFF4A4136)
private val Daylight = Color(0xFFB9C4CC)
private val TunnelFloor = Color(0xFF33302D)
private val LitFloor = Color(0xFF82735C)
private val Lamp = Color(0xFFFFD9A0)
private val Frame = Color(0xFFA19E96)
private val EdgeLine = Color(0xFF8D897E)

private const val LAMP_EVERY = 20.0
private const val RING_EVERY = 4.0
private const val WIDTH = ENTRY_WIDTH.toFloat()

/** Half of the profile from the floor to the middle of the roof: how far from the wall, and how high. */
private val Profile = listOf(0f to 0f, 0f to 1.6f, 0f to 3.2f, 0.35f to 4.3f, 1.2f to 5.2f, 2.5f to 5.8f, WIDTH / 2 to 6f)
private val WholeProfile = Profile + Profile.dropLast(1).reversed().map { (inwards, height) -> WIDTH - inwards to height }
private const val FRAME_ASIDE = 2.4f
private const val FRAME_HEIGHT = 8.6f

/** [along] the way, [across] it from its inner edge, both in meters. */
private class Spot(val along: Double, val across: Float, val height: Float)

private fun PassWayLand.pointAt(spot: Spot): Point3 = acrossWay(spot.along, spot.across, spot.height)

/** Its walls with a lamp every few meters, the floor, and a frame of concrete around both ends. [range]: from where to where, along the way of [land]. */
internal fun MeshBuilder.tunnel(land: PassWayLand, range: ClosedFloatingPointRange<Double>) {
    val light = TunnelLight(range)
    val rings = ((range.endInclusive - range.start) / RING_EVERY).toInt()
    val places = (0..rings).map { range.start + (range.endInclusive - range.start) * it / rings }
    for ((from, to) in places.zipWithNext()) {
        for ((one, next) in WholeProfile.zipWithNext()) {
            inside(land, listOf(Spot(from, one.first, one.second), Spot(from, next.first, next.second), Spot(to, next.first, next.second), Spot(to, one.first, one.second)), color = light::onWall)
        }
        floor(land, from, to, across = 0f..WIDTH, height = 0f, light::onFloor)
        for (across in listOf(0.45f, WIDTH - 0.6f)) floor(land, from, to, across..across + 0.15f, height = 0.015f, light::onLine)
    }
    repeat(((range.endInclusive - range.start) / LAMP_EVERY).toInt()) { number ->
        for (across in listOf(1.9f, WIDTH - 2.3f)) lamp(land, range.start + (number + 0.5) * LAMP_EVERY, across)
    }
    frame(land, range.start, looksBack = true)
    frame(land, range.endInclusive, looksBack = false)
}

/** Painted onto everything in the tunnel, no light of the world gets there. */
private class TunnelLight(private val range: ClosedFloatingPointRange<Double>) {
    private fun lampAt(along: Double): Float = exp(-abs((along - range.start).mod(LAMP_EVERY) - LAMP_EVERY / 2) / 5.0).toFloat()

    /** From both ends the day shines a bit into it. */
    private fun dayAt(along: Double): Float = exp(-minOf(along - range.start, range.endInclusive - along) / 14.0).toFloat()

    fun onWall(spot: Spot): Color = lerp(lerp(DarkWall, Wall, lampAt(spot.along) * (0.35f + spot.height / 9f)), Daylight, dayAt(spot.along) * 0.8f)
    fun onFloor(spot: Spot): Color = lerp(lerp(TunnelFloor, LitFloor, lampAt(spot.along)), Daylight, dayAt(spot.along) * 0.6f)
    fun onLine(spot: Spot): Color = lerp(EdgeLine, Daylight, dayAt(spot.along))
}

private fun MeshBuilder.floor(land: PassWayLand, from: Double, to: Double, across: ClosedFloatingPointRange<Float>, height: Float, color: (Spot) -> Color) =
    inside(land, listOf(Spot(from, across.start, height), Spot(from, across.endInclusive, height), Spot(to, across.endInclusive, height), Spot(to, across.start, height)), color = color)

private fun MeshBuilder.lamp(land: PassWayLand, along: Double, across: Float) =
    inside(land, listOf(Spot(along - 1.3, across, 5.3f), Spot(along - 1.3, across + 0.4f, 5.3f), Spot(along + 1.3, across + 0.4f, 5.3f), Spot(along + 1.3, across, 5.3f)), Finish.REAR_LIGHT) { Lamp }

/** Seen from inside, whichever side of the road the way is on. */
private fun MeshBuilder.inside(land: PassWayLand, spots: List<Spot>, finish: Finish = Finish.INSIDE, color: (Spot) -> Color) =
    facing(spots.map(land::pointAt), spots.map(color), towards = land.acrossWay(spots.first().along, WIDTH / 2, 2.6f), finish)

/** Four corners around, seen from [towards]. */
internal fun MeshBuilder.facing(points: List<Point3>, colors: List<Color>, towards: Point3, finish: Finish) {
    val normal = (points[1] - points[0]).cross(points[2] - points[0]).normalized()
    val isFront = normal.dot(towards - points[0]) >= 0f
    val corners = points.mapIndexed { index, point -> corner(point, if (isFront) normal else normal * -1f, colors[index], finish.mark) }
    if (isFront) {
        triangle(corners[0], corners[1], corners[2])
        triangle(corners[0], corners[2], corners[3])
    } else {
        triangle(corners[0], corners[2], corners[1])
        triangle(corners[0], corners[3], corners[2])
    }
}

/** From the hole outwards to a big rectangle. [looksBack]: towards somebody who drives in. */
private fun MeshBuilder.frame(land: PassWayLand, along: Double, looksBack: Boolean) {
    val out = along + if (looksBack) -0.25 else 0.25
    val viewer = land.acrossWay(along + if (looksBack) -20.0 else 20.0, WIDTH / 2, 2f)
    fun edgeOf(spot: Pair<Float, Float>): Pair<Float, Float> {
        val (across, height) = spot
        if (height <= 3.2f) return (if (across < WIDTH / 2) -FRAME_ASIDE else WIDTH + FRAME_ASIDE) to height * FRAME_HEIGHT / 3.2f
        return -FRAME_ASIDE + across / WIDTH * (WIDTH + 2 * FRAME_ASIDE) to FRAME_HEIGHT
    }
    for ((one, next) in WholeProfile.zipWithNext()) {
        val spots = listOf(one, next, edgeOf(next), edgeOf(one))
        facing(spots.map { (across, height) -> land.acrossWay(out, across, height) }, List(4) { Frame }, viewer, Finish.DULL)
        // How thick the frame is, inside of the hole
        val thick = listOf(out to one, out to next, along to next, along to one).map { (at, spot) -> land.acrossWay(at, spot.first, spot.second) }
        facing(thick, List(4) { Frame }, land.acrossWay(along, WIDTH / 2, 2.6f), Finish.DULL)
    }
    // On top of it, up to the hill
    val top = listOf(out to -FRAME_ASIDE, out to WIDTH + FRAME_ASIDE, along to WIDTH + FRAME_ASIDE, along to -FRAME_ASIDE).map { (at, across) -> land.acrossWay(at, across, FRAME_HEIGHT) }
    facing(top, List(4) { Frame }, viewer + Point3(0f, 60f, 0f), Finish.DULL)
}
