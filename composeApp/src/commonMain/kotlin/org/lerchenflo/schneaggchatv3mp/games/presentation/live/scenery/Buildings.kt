package org.lerchenflo.schneaggchatv3mp.games.presentation.live.scenery

import androidx.compose.ui.graphics.Color
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.MeshBuilder
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Point3

private val WindowFrame = Color(0xFFFFFFFF)
private val Copper = Color(0xFF6FA893)
private val Water = Color(0xFF63B7E6)
private const val FLOOR_HEIGHT = 2.7f
private const val RIDGE_SHARE = 0.42f

/** One kind of [house]. Every game has its own ones, all sizes in meters. */
internal class HouseLook(
    val wall: Color,
    val roof: Color,
    val shutters: Color,
    /** Rows of wooden shingles, null for plaster. */
    val shingles: Color? = null,
    val width: Float = 6f,
    val floors: Int = 2,
    val depth: Float = 7f,
    val hasBalcony: Boolean = false,
    /** So deep the walls go into the ground, where that is not flat. */
    val foundation: Float = 0f,
)

/**
 * The gable with door and windows looks towards the viewer.
 * Keywords: house, building, farm, barn, hut, roof, mesh
 */
internal fun MeshBuilder.house(style: SceneryStyle, look: HouseLook) {
    val height = look.floors * FLOOR_HEIGHT
    val front = look.depth / 2
    box(Point3(0f, -look.foundation, 0f), look.width, height + look.foundation, look.depth, look.wall)
    look.shingles?.let { color ->
        repeat(look.floors * 4) { row -> box(Point3(0f, 0.55f + row * FLOOR_HEIGHT / 4, 0f), look.width + 0.08f, 0.09f, look.depth + 0.08f, color) }
    }
    gable(look, height, beams = style.darkWood)
    val columns = (look.width / 2.2f).toInt()
    repeat(look.floors) { floor ->
        repeat(columns) { column ->
            val x = (column - (columns - 1) / 2f) * 2f
            val at = Point3(x, floor * FLOOR_HEIGHT + 1f, front)
            if (floor == 0 && column == columns / 2) door(style, Point3(x, 0f, front)) else window(style, at, look.shutters)
        }
    }
    if (look.hasBalcony) balcony(style, Point3(0f, FLOOR_HEIGHT, front), look.width * 0.86f)
}

/**
 * The gable walls and the roof with its [beams] over a house that is so high.
 * Keywords: gable, roof, ridge, eaves, house
 */
private fun MeshBuilder.gable(look: HouseLook, height: Float, beams: Color) {
    val half = look.width / 2
    val ridge = look.width * RIDGE_SHARE
    val front = look.depth / 2
    for (side in BothSides) quad(
        Point3(-half * side, height, front * side), Point3(half * side, height, front * side),
        Point3(0f, height + ridge, front * side), Point3(0f, height + ridge, front * side), look.wall,
    )
    val over = 0.55f
    val slope = ridge / half
    val eave = Point3(half + over, height - over * slope, front + over)
    val top = Point3(0f, height + ridge, front + over)
    for (side in BothSides) {
        fun corner(point: Point3, z: Float, lift: Float) = Point3(point.x * side, point.y + lift, z * point.z)
        val lifted = 0.24f
        val near = if (side > 0) 1f else -1f
        quad(corner(eave, near, lifted), corner(eave, -near, lifted), corner(top, -near, lifted), corner(top, near, lifted), look.roof)
        quad(corner(top, near, 0f), corner(top, -near, 0f), corner(eave, -near, 0f), corner(eave, near, 0f), beams)
        quad(corner(eave, near, 0f), corner(eave, -near, 0f), corner(eave, -near, lifted), corner(eave, near, lifted), beams)
        for (end in BothSides) {
            val bottom = if (side * end > 0) listOf(eave, top) else listOf(top, eave)
            quad(corner(bottom[1], end, 0f), corner(bottom[0], end, 0f), corner(bottom[0], end, lifted), corner(bottom[1], end, lifted), beams)
        }
    }
}

/**
 * A window with its frame and shutters.
 * Keywords: window, pane, shutters, house
 */
private fun MeshBuilder.window(style: SceneryStyle, at: Point3, shutters: Color) {
    box(at + Point3(0f, -0.06f, 0f), 0.92f, 1.22f, 0.1f, WindowFrame)
    box(at, 0.74f, 1.06f, 0.16f, style.pane, glow = style.marks.pane)
    for (side in BothSides) box(at + Point3(side * 0.68f, -0.04f, 0f), 0.36f, 1.16f, 0.14f, shutters)
}

/**
 * A wooden door with a small window.
 * Keywords: door, entrance, house
 */
private fun MeshBuilder.door(style: SceneryStyle, at: Point3) {
    box(at, 1.2f, 2.1f, 0.14f, style.darkWood)
    box(at + Point3(0f, 1.3f, 0f), 0.6f, 0.5f, 0.2f, style.pane, glow = style.marks.pane)
}

/**
 * A wooden balcony with flowers, [width] wide.
 * Keywords: balcony, flowers, wood, house
 */
private fun MeshBuilder.balcony(style: SceneryStyle, at: Point3, width: Float) {
    box(at + Point3(0f, 0f, 0.6f), width, 0.14f, 1.2f, style.darkWood)
    box(at + Point3(0f, 0.14f, 1.15f), width, 0.75f, 0.1f, style.lightWood)
    repeat((width / 0.42f).toInt()) { flower ->
        val x = -width / 2 + 0.25f + flower * 0.42f
        ellipsoid(at + Point3(x, 0.95f, 1.2f), Point3(0.2f, 0.16f, 0.18f), Blossoms[flower % 2], rings = 3, sides = 6, glow = style.marks.petals)
    }
}

/**
 * A church with the [nave] behind its tower, which stands towards the viewer.
 * Keywords: church, tower, clock, village, building, mesh
 */
internal fun MeshBuilder.church(style: SceneryStyle, nave: HouseLook) {
    standing(Point3(0f, 0f, -7f)) { house(style, nave) }
    box(Point3.Zero, 3.6f, 10f, 3.6f, style.plaster)
    box(Point3(0f, 10f, 0f), 4.1f, 0.35f, 4.1f, style.stone)
    ellipsoid(Point3(0f, 11.4f, 0f), Point3(2f, 1.8f, 2f), Copper, rings = 8, sides = 12)
    tube(Point3(0f, 12.7f, 0f), Point3(0f, 16f, 0f), 0.75f, 0f, Copper, sides = 10)
    ellipsoid(Point3(0f, 16.1f, 0f), Point3(0.24f, 0.24f, 0.24f), style.brass, rings = 5, sides = 8, glow = style.marks.brass)
    clock(style, Point3(0f, 8.2f, 1.82f))
}

/**
 * The face of a clock on a wall, 2 wide.
 * Keywords: clock, tower, time, wall
 */
internal fun MeshBuilder.clock(style: SceneryStyle, at: Point3) {
    tube(at, at + Point3(0f, 0f, 0.08f), 1f, 1f, style.iron, sides = 18)
    tube(at, at + Point3(0f, 0f, 0.12f), 0.86f, 0.86f, style.plaster, sides = 18, glow = style.marks.brass)
    box(at + Point3(0f, 0f, 0.14f), 0.09f, 0.66f, 0.03f, style.iron)
    box(at + Point3(0.22f, -0.04f, 0.14f), 0.48f, 0.09f, 0.03f, style.iron)
}

/**
 * A lamp 3.6 high, its arm points to the left (-1) or to the right (1): [armTo].
 * Keywords: lamp, street, light, post, village
 */
internal fun MeshBuilder.streetLamp(style: SceneryStyle, at: Point3, armTo: Float) {
    tube(at, at + Point3(0f, 3.6f, 0f), 0.09f, 0.06f, style.iron, sides = 7)
    val head = at + Point3(armTo * 0.5f, 3.4f, 0f)
    tube(at + Point3(0f, 3.6f, 0f), head + Point3(0f, 0.3f, 0f), 0.05f, 0.05f, style.iron, sides = 5)
    tube(head, head + Point3(0f, 0.3f, 0f), 0.26f, 0.1f, style.iron, sides = 8)
    ellipsoid(head, Point3(0.19f, 0.15f, 0.19f), style.lamp, rings = 4, sides = 7, glow = style.marks.lamp)
}

/**
 * A round fountain of stone, 2.2 wide.
 * Keywords: fountain, water, stone, village
 */
internal fun MeshBuilder.fountain(style: SceneryStyle) {
    tube(Point3.Zero, Point3(0f, 0.7f, 0f), 1.05f, 1.1f, style.stone, sides = 8)
    tube(Point3(0f, 0.7f, 0f), Point3(0f, 0.74f, 0f), 0.92f, 0.92f, Water, sides = 8, glow = style.marks.water)
    tube(Point3.Zero, Point3(0f, 1.7f, 0f), 0.2f, 0.16f, style.stone, sides = 8)
    ellipsoid(Point3(0f, 1.85f, 0f), Point3(0.28f, 0.24f, 0.28f), style.stone, rings = 5, sides = 8)
}
