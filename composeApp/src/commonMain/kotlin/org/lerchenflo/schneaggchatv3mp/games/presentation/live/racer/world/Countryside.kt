package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.world

import androidx.compose.ui.graphics.Color
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Finish
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.MeshBuilder
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Point3
import kotlin.math.PI
import kotlin.random.Random

private val Walls = listOf(Color(0xFFE4DDCF), Color(0xFFD9C9A8), Color(0xFF8A6A4C), Color(0xFFC9CDC9), Color(0xFFB98F6E))
private val Roofs = listOf(Color(0xFF7A4334), Color(0xFF5B4A44), Color(0xFF8A5140), Color(0xFF4E5358))
private val Pane = Color(0xFF14191F)
private val LitPane = Color(0xFF6B4A22)
private const val AT_HOME = 0.4f
private val Frame = Color(0xFFE8E6E0)
private val Stone = Color(0xFFD8D3C6)

internal fun MeshBuilder.house(random: Random, width: Float, depth: Float, height: Float) {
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

internal fun MeshBuilder.church() {
    box(Point3(0f, -2f, 0f), 18f, 9f, 9f, Stone)
    gable(18f, 9f, 7f, rise = 5.5f, overhang = 0.5f, Stone, Roofs.first())
    standing(Point3(-11f, 0f, 0f)) {
        box(Point3(0f, -2f, 0f), 5f, 20f, 5f, Stone)
        tube(Point3(0f, 18f, 0f), Point3(0f, 29f, 0f), 3.4f, 0.05f, Roofs.last(), sides = 8)
        for (turn in 0..3) standing(Point3.Zero, turn = turn * PI.toFloat() / 2) { box(Point3(0f, 14f, 2.5f), 1.4f, 2.4f, 0.1f, Pane) }
    }
}
