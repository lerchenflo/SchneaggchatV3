package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.world

import androidx.compose.ui.graphics.Color
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Finish
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.MeshBuilder
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Point3
import kotlin.math.PI
import kotlin.random.Random

private val Crops = listOf(Color(0xFFB59B58), Color(0xFF75803F), Color(0xFF8A7355), Color(0xFF9AA35C), Color(0xFF5E7040))
private val Straw = Color(0xFFB9A062)
private val Walls = listOf(Color(0xFFE4DDCF), Color(0xFFD9C9A8), Color(0xFF8A6A4C), Color(0xFFC9CDC9), Color(0xFFB98F6E))
private val Roofs = listOf(Color(0xFF7A4334), Color(0xFF5B4A44), Color(0xFF8A5140), Color(0xFF4E5358))
private val Pane = Color(0xFF14191F)
private val LitPane = Color(0xFF6B4A22)
private const val AT_HOME = 0.4f
private val Frame = Color(0xFFE8E6E0)
private val Stone = Color(0xFFD8D3C6)
private const val FIELD_LIFT = 0.12f
private const val FIELDS = 4

/** Strips in different colors, with a few round bales on them. */
internal fun MeshBuilder.fields(side: Float, random: Random) {
    val length = PIECE_LENGTH / FIELDS
    repeat(FIELDS) { number ->
        val from = 9f + random.between(0f, 3f)
        val middle = random.between(34f, 48f)
        val z = -number * length - 1.5f
        field(side, from..middle - 1.5f, z, length - 3f, Crops.random(random))
        field(side, middle..95f, z, length - 3f, Crops.random(random))
    }
    repeat(5) { bale(onLand(side, random.between(12f, 40f), -random.between(4f, PIECE_LENGTH - 4f)), random) }
    farm(side, random)
}

private fun MeshBuilder.field(side: Float, outwards: ClosedFloatingPointRange<Float>, z: Float, length: Float, color: Color) {
    val columns = 5
    val rows = 8
    skin(columns, rows, glow = Finish.GRASS.mark, color = { color }) { column, row ->
        val along = length * column / (columns - 1f)
        val out = outwards.start + (outwards.endInclusive - outwards.start) * row / (rows - 1f)
        onLand(side, out, z - if (side > 0) length - along else along) + Point3(0f, FIELD_LIFT, 0f)
    }
}

private fun MeshBuilder.bale(at: Point3, random: Random) = standing(at, turn = random.between(0f, 3f)) {
    tube(Point3(-0.65f, 0.72f, 0f), Point3(0.65f, 0.72f, 0f), 0.78f, 0.78f, Straw, sides = 14)
}

private fun MeshBuilder.farm(side: Float, random: Random) {
    val z = -random.between(30f, 90f)
    standing(onLand(side, 40f, z), turn = random.between(-0.5f, 0.5f)) { house(random, width = 9f, depth = 8f, height = 5.2f) }
    standing(onLand(side, 54f, z - 8f), turn = random.between(-0.5f, 0.5f)) { house(random, width = 20f, depth = 11f, height = 5f) }
}

/** A few houses along the road, on one side with a church. */
internal fun MeshBuilder.houses(side: Float, random: Random) {
    repeat(4) { number ->
        val z = -(number + random.between(0.35f, 0.65f)) * PIECE_LENGTH / 4
        standing(onLand(side, random.between(15f, 22f), z), turn = random.between(-0.35f, 0.35f)) { house(random, random.between(8f, 12f), random.between(7f, 9f), random.between(4.6f, 6.4f)) }
        standing(onLand(side, random.between(38f, 60f), z - 9f), turn = random.between(-0.8f, 0.8f)) { house(random, random.between(8f, 13f), 8f, random.between(4.6f, 7f)) }
    }
    if (side > 0) standing(onLand(side, 48f, -PIECE_LENGTH * 0.55f)) { church() }
}

private fun MeshBuilder.house(random: Random, width: Float, depth: Float, height: Float) {
    val wall = Walls.random(random)
    // Also where the ground falls away
    box(Point3(0f, -1.5f, 0f), width, height + 1.5f, depth, wall)
    gable(width, depth, height, rise = depth * 0.36f, overhang = 0.7f, wall, Roofs.random(random))
    val floors = (height / 2.6f).toInt()
    val across = (width / 2.6f).toInt()
    repeat(floors) { floor ->
        repeat(across) { number ->
            val x = (number + 0.5f - across / 2f) * width / across
            for (end in listOf(-1f, 1f)) window(Point3(x, 1f + floor * 2.6f, end * depth / 2), wide = 1.1f, deep = 0.08f, isLit = random.nextFloat() < AT_HOME)
        }
        for (end in listOf(-1f, 1f)) for (z in listOf(-0.24f, 0.24f)) window(Point3(end * width / 2, 1f + floor * 2.6f, z * depth), wide = 0.08f, deep = 1.1f, isLit = random.nextFloat() < AT_HOME)
    }
}

/** [isLit]: in the evening. */
private fun MeshBuilder.window(at: Point3, wide: Float, deep: Float, isLit: Boolean) {
    box(at + Point3(0f, -0.08f, 0f), wide + 0.12f, 1.46f, deep + 0.12f, Frame)
    box(at, wide * 0.98f + 0.04f, 1.3f, deep + 0.16f, if (isLit) LitPane else Pane, glow = (if (isLit) Finish.HEADLIGHT else Finish.GLASS).mark)
}

/** A roof whose ridge runs along x. */
private fun MeshBuilder.gable(width: Float, depth: Float, height: Float, rise: Float, overhang: Float, wall: Color, roof: Color) {
    val half = width / 2
    for (end in listOf(-1f, 1f)) {
        val front = Point3(end * half, height, end * depth / 2)
        val back = Point3(end * half, height, -end * depth / 2)
        val top = Point3(end * half, height + rise, 0f)
        quad(front, back, top, top, wall)
        val out = half + overhang
        val low = height - rise * overhang / (depth / 2)
        val edge = end * (depth / 2 + overhang)
        quad(Point3(-end * out, low, edge), Point3(end * out, low, edge), Point3(end * out, height + rise + 0.12f, 0f), Point3(-end * out, height + rise + 0.12f, 0f), roof)
        quad(Point3(end * out, low - 0.12f, edge), Point3(-end * out, low - 0.12f, edge), Point3(-end * out, height + rise, 0f), Point3(end * out, height + rise, 0f), roof)
    }
}

private fun MeshBuilder.church() {
    box(Point3(0f, -2f, 0f), 18f, 9f, 9f, Stone)
    gable(18f, 9f, 7f, rise = 5.5f, overhang = 0.5f, Stone, Roofs.first())
    standing(Point3(-11f, 0f, 0f)) {
        box(Point3(0f, -2f, 0f), 5f, 20f, 5f, Stone)
        tube(Point3(0f, 18f, 0f), Point3(0f, 29f, 0f), 3.4f, 0.05f, Roofs.last(), sides = 8)
        for (turn in 0..3) standing(Point3.Zero, turn = turn * PI.toFloat() / 2) { box(Point3(0f, 14f, 2.5f), 1.4f, 2.4f, 0.1f, Pane) }
    }
}
