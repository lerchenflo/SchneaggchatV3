package org.lerchenflo.schneaggchatv3mp.games.presentation.live.scenery

import androidx.compose.ui.graphics.Color
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.MeshBuilder
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Point3

private val Muzzle = Color(0xFFE8D8C4)
private val Horn = Color(0xFFF3EBDC)
private val Bell = Color(0xFFE0A92E)
private val TractorPaint = Color(0xFF3B8C3F)
private val Fruits = listOf(Color(0xFFE98A2B), Color(0xFF8BC34A), Color(0xFFB23A48))

/**
 * A cow that looks to the left, 1.7 high.
 * Keywords: cow, animal, cattle, farm, meadow, mesh
 */
internal fun MeshBuilder.cow(style: SceneryStyle, skin: Color) {
    ellipsoid(Point3(0f, 1f, 0f), Point3(0.95f, 0.46f, 0.42f), skin, rings = 6, sides = 9)
    ellipsoid(Point3(-0.75f, 1.2f, 0f), Point3(0.42f, 0.32f, 0.24f), skin, rings = 5, sides = 7)
    ellipsoid(Point3(-1.12f, 1.32f, 0f), Point3(0.3f, 0.2f, 0.19f), skin, rings = 5, sides = 7)
    ellipsoid(Point3(-1.36f, 1.24f, 0f), Point3(0.13f, 0.14f, 0.16f), Muzzle, rings = 4, sides = 6)
    for (side in BothSides) {
        tube(Point3(-1.02f, 1.46f, side * 0.13f), Point3(-1.12f, 1.72f, side * 0.24f), 0.045f, 0.01f, Horn, sides = 5)
        for (end in listOf(-0.62f, 0.62f)) tube(Point3(end, 0f, side * 0.24f), Point3(end, 0.8f, side * 0.22f), 0.08f, 0.11f, skin, sides = 6)
    }
    tube(Point3(0.93f, 1.15f, 0f), Point3(1.05f, 0.45f, 0f), 0.04f, 0.03f, skin, sides = 5)
    ellipsoid(Point3(-0.92f, 0.92f, 0f), Point3(0.09f, 0.11f, 0.09f), Bell, rings = 4, sides = 6, glow = style.marks.brass)
}

/**
 * A round bale that lies on its side, 1.3 wide and 1.5 high.
 * Keywords: hay, bale, straw, field, farm, mesh
 */
internal fun MeshBuilder.hayBale(style: SceneryStyle) {
    tube(Point3(-0.65f, 0.75f, 0f), Point3(0.65f, 0.75f, 0f), 0.75f, 0.75f, style.hay, sides = 14)
    tube(Point3(-0.67f, 0.75f, 0f), Point3(0.67f, 0.75f, 0f), 0.5f, 0.5f, style.hayEnd, sides = 12)
}

/**
 * A wooden cart full of hay, 1.8 wide and 2.8 long.
 * Keywords: hay, cart, wagon, trailer, farm, mesh
 */
internal fun MeshBuilder.hayCart(style: SceneryStyle) {
    box(Point3(0f, 0.7f, 0f), 1.5f, 0.2f, 2.8f, style.darkWood)
    for (side in BothSides) {
        box(Point3(side * 0.75f, 0.9f, 0f), 0.08f, 0.7f, 2.8f, style.lightWood)
        for (end in listOf(-0.9f, 0.9f)) tube(Point3(side * 0.88f - 0.08f, 0.5f, end), Point3(side * 0.88f + 0.08f, 0.5f, end), 0.5f, 0.5f, style.trunk, sides = 12)
    }
    ellipsoid(Point3(0f, 1.3f, 0f), Point3(0.8f, 0.8f, 1.4f), style.hay, rings = 6, sides = 10)
}

/**
 * A farm tractor that stands there, without a driver, 1.8 wide and 3 long. The front looks at the viewer. The one that somebody drives is in the vehicles, that is a mower.
 * Keywords: tractor, farm, parked, field, vehicle, mesh
 */
internal fun MeshBuilder.farmTractor(style: SceneryStyle) {
    box(Point3(0f, 0.7f, 0.9f), 0.8f, 0.7f, 1.5f, TractorPaint)
    box(Point3(0f, 0.7f, -0.5f), 1.1f, 0.6f, 1.2f, TractorPaint)
    box(Point3(0f, 1.3f, -0.5f), 1.05f, 0.9f, 1.05f, style.iron)
    box(Point3(0f, 2.2f, -0.5f), 1.2f, 0.12f, 1.25f, TractorPaint)
    tube(Point3(0.25f, 1.4f, 1.1f), Point3(0.25f, 2.1f, 1.1f), 0.06f, 0.06f, style.tire, sides = 6)
    for (side in BothSides) {
        tractorWheel(style, Point3(side * 0.75f, 0.75f, -0.6f), radius = 0.75f)
        tractorWheel(style, Point3(side * 0.6f, 0.45f, 1.25f), radius = 0.45f)
        ellipsoid(Point3(side * 0.25f, 1.1f, 1.66f), Point3(0.1f, 0.1f, 0.05f), style.lamp, rings = 4, sides = 6, glow = style.marks.lamp)
    }
}

/**
 * A wheel with a yellow rim that turns around x.
 * Keywords: wheel, tire, rim, tractor
 */
private fun MeshBuilder.tractorWheel(style: SceneryStyle, middle: Point3, radius: Float) {
    fun across(half: Float) = Point3(half, 0f, 0f)
    tube(middle - across(0.15f), middle + across(0.15f), radius, radius, style.tire, sides = 12)
    tube(middle - across(0.18f), middle + across(0.18f), radius * 0.45f, radius * 0.45f, style.brass, sides = 8)
}

/**
 * A stand with fruit under a striped [awning], 2.4 wide.
 * Keywords: market, stand, stall, fruit, awning, mesh
 */
internal fun MeshBuilder.marketStand(style: SceneryStyle, awning: Color) {
    box(Point3.Zero, 2.2f, 0.85f, 1f, style.darkWood, topColor = style.lightWood)
    for (x in BothSides) for (z in listOf(-0.6f, 0.6f)) box(Point3(x, 0f, z), 0.08f, 2.2f, 0.08f, style.lightWood)
    repeat(6) { stripe ->
        val left = -1.2f + stripe * 0.4f
        val right = left + 0.4f
        val color = if (stripe % 2 == 0) awning else style.plaster
        quad(Point3(left, 2.05f, 0.95f), Point3(right, 2.05f, 0.95f), Point3(right, 2.6f, -0.7f), Point3(left, 2.6f, -0.7f), color)
        quad(Point3(left, 1.85f, 0.95f), Point3(right, 1.85f, 0.95f), Point3(right, 2.05f, 0.95f), Point3(left, 2.05f, 0.95f), color)
    }
    Fruits.forEachIndexed { box, fruit ->
        repeat(3) { number -> ellipsoid(Point3(-0.75f + box * 0.7f + number * 0.14f, 0.95f, 0.2f - number * 0.2f), Point3(0.17f, 0.15f, 0.17f), fruit, rings = 4, sides = 6) }
    }
}
