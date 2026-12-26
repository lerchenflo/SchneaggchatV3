package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.world

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Finish
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.MeshBuilder
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Point3
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private val Bark = Color(0xFF4A3A2C)
private val FirShade = Color(0xFF1B2F24)
private val FirLight = Color(0xFF4A6545)
private val LeafShade = Color(0xFF22331F)
private val LeafLight = Color(0xFF8E9C58)
private const val BRANCHES = 11

/** A spruce around zero with uneven branches, about [height] high. */
internal fun MeshBuilder.spruce(random: Random, height: Float) {
    tube(Point3(0f, -0.4f, 0f), Point3(0f, height * 0.3f, 0f), height * 0.022f, height * 0.016f, Bark, sides = 6)
    val tiers = 7
    val lightness = random.between(0.35f, 0.8f)
    repeat(tiers) { tier ->
        val share = tier / tiers.toFloat()
        val bottom = height * (0.1f + 0.8f * share)
        val radius = height * 0.2f * (1f - share * 0.88f)
        val rise = height * 0.24f * (1f - share * 0.35f)
        val lengths = List(BRANCHES) { random.between(0.72f, 1.12f) }
        val start = random.nextFloat()
        skin(columns = BRANCHES, rows = 3, isClosed = true, glow = Finish.LEAVES.mark, color = { point ->
            val out = ((point.x * point.x + point.z * point.z) / (radius * radius)).coerceIn(0f, 1f)
            lerp(FirShade, FirLight, out * lightness * (0.55f + 0.6f * share))
        }) { column, row ->
            // To the left, seen from outside
            val angle = -(column + start) * 2 * PI.toFloat() / BRANCHES
            val out = radius * lengths[column] * listOf(1f, 0.55f, 0.02f)[row]
            Point3(sin(angle) * out, bottom + rise * listOf(-0.06f - 0.1f * lengths[column], 0.42f, 1f)[row], -cos(angle) * out)
        }
    }
}

/** For far away: two cones have to do. */
internal fun MeshBuilder.farSpruce(random: Random, height: Float) {
    val color = lerp(FirShade, FirLight, random.between(0.1f, 0.55f))
    tube(Point3(0f, 0f, 0f), Point3(0f, height * 0.7f, 0f), height * 0.2f, height * 0.05f, color, sides = 5, glow = Finish.LEAVES.mark)
    tube(Point3(0f, height * 0.42f, 0f), Point3(0f, height, 0f), height * 0.15f, 0f, lerp(color, FirLight, 0.25f), sides = 5, glow = Finish.LEAVES.mark)
}

/** A tree with leaves, about [height] high. [isNear]: somebody drives past it, otherwise a few lumps have to do. */
internal fun MeshBuilder.leafTree(random: Random, height: Float, isNear: Boolean) {
    tube(Point3(0f, -0.4f, 0f), Point3(0f, height * 0.5f, 0f), height * 0.026f, height * 0.016f, Bark, sides = 7)
    val lumps = if (isNear) 16 else 5
    repeat(lumps) { number ->
        val angle = number * 2.4f
        // Like an egg: widest a bit below the middle
        val share = number / (lumps - 1f)
        val out = height * 0.2f * sin(PI.toFloat() * (0.16f + 0.76f * share)) * random.between(0.75f, 1.1f)
        val size = height * if (isNear) random.between(0.1f, 0.15f) else random.between(0.17f, 0.21f)
        val center = Point3(cos(angle) * out, height * (0.36f + 0.5f * share), sin(angle) * out)
        lump(center, size, random, lightness = random.between(0.6f, 1f) * (0.3f + 0.7f * share), columns = if (isNear) 9 else 7, rows = if (isNear) 6 else 5)
    }
}

/** A round thing with an uneven surface, darker below. */
private fun MeshBuilder.lump(center: Point3, size: Float, random: Random, lightness: Float, columns: Int, rows: Int) {
    val radii = List(columns * rows) { size * random.between(0.86f, 1.14f) }
    skin(columns, rows, isClosed = true, glow = Finish.LEAVES.mark, color = { lerp(LeafShade, LeafLight, ((it.y - center.y) / size * 0.5f + 0.5f).coerceIn(0f, 1f) * lightness) }) { column, row ->
        val around = -column * 2 * PI.toFloat() / columns
        val upwards = PI.toFloat() * (row / (rows - 1f) - 0.5f)
        val radius = if (row == 0 || row == rows - 1) size * 0.95f else radii[row * columns + column]
        center + Point3(sin(around) * cos(upwards), sin(upwards) * 0.85f, -cos(around) * cos(upwards)) * radius
    }
}

internal fun Random.between(low: Float, high: Float): Float = low + nextFloat() * (high - low)
