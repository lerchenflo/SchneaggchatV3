package org.lerchenflo.schneaggchatv3mp.games.presentation.live.scenery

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

internal val Blossoms = listOf(Color(0xFFE8456B), Color(0xFFFFF3F0), Color(0xFFFFD23F), Color(0xFF8F6BE0))
internal val Leaves = listOf(Color(0xFF4E9E3A), Color(0xFF5DAE45), Color(0xFF6CBB4C))
internal val Moss = Color(0xFF6E9A3E)
internal val CutWood = Color(0xFFE0BC86)
private val Apple = Color(0xFFE04A3A)
private val Fern = Color(0xFF6FAE3F)
private val MushroomFoot = Color(0xFFF4E8D2)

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

/**
 * A fir of three cones, about 1.6 wide to every side and 4.6 high. [snow]: its color on the branches, null for none.
 * Keywords: fir, tree, conifer, snow, simple, mesh
 */
internal fun MeshBuilder.fir(style: SceneryStyle, color: Color, snow: Color? = null) {
    tube(Point3.Zero, Point3(0f, 1.2f, 0f), 0.22f, 0.16f, style.trunk, sides = 6)
    repeat(3) { tier ->
        val bottom = Point3(0f, 0.9f + tier, 0f)
        val radius = 1.6f - tier * 0.4f
        tube(bottom, bottom + Point3(0f, 1.7f, 0f), radius, 0f, color, sides = 9, glow = style.marks.leaves)
        if (snow != null) tube(bottom + Point3(0f, 0.66f, 0f), bottom + Point3(0f, 1.76f, 0f), radius * 0.68f, 0f, snow, sides = 9)
    }
}

/**
 * A fir with a long bare trunk, one sees between several of them. 6.4 high.
 * Keywords: fir, tree, tall, trunk, forest, mesh
 */
internal fun MeshBuilder.tallFir(style: SceneryStyle, color: Color) {
    tube(Point3.Zero, Point3(0f, 2.6f, 0f), 0.24f, 0.17f, style.trunk, sides = 7)
    repeat(4) { tier ->
        val bottom = Point3(0f, 1.9f + tier * 0.95f, 0f)
        tube(bottom, bottom + Point3(0f, 1.6f, 0f), 1.45f - tier * 0.28f, 0f, color, sides = 9, glow = style.marks.leaves)
    }
}

/**
 * A very tall fir, bare up to 6.6, with moss at its foot. One of the [greens] for each of its three tiers.
 * Keywords: fir, tree, giant, trunk, moss, forest, mesh
 */
internal fun MeshBuilder.giantFir(style: SceneryStyle, greens: List<Color>) {
    tube(Point3.Zero, Point3(0f, 0.7f, 0f), 0.75f, 0.42f, style.trunk, sides = 9)
    tube(Point3(0f, 0.7f, 0f), Point3(0f, 9f, 0f), 0.42f, 0.3f, style.trunk, sides = 9)
    ellipsoid(Point3(0f, 0.2f, 0.3f), Point3(0.7f, 0.25f, 0.6f), Moss, rings = 4, sides = 7)
    repeat(3) { tier -> tube(Point3(0f, 6.6f + tier * 1.2f, 0f), Point3(0f, 8.6f + tier * 1.2f, 0f), 1.9f - tier * 0.4f, 0f, greens[tier], sides = 9, glow = style.marks.leaves) }
}

/**
 * A slim tree, 7.3 high.
 * Keywords: poplar, tree, slim, tall, avenue, mesh
 */
internal fun MeshBuilder.poplar(style: SceneryStyle, color: Color) {
    tube(Point3.Zero, Point3(0f, 1.4f, 0f), 0.16f, 0.13f, style.trunk, sides = 6)
    ellipsoid(Point3(0f, 4.2f, 0f), Point3(0.75f, 3.1f, 0.75f), color, rings = 9, sides = 9, glow = style.marks.leaves)
}

/**
 * A round tree with apples, about 4 high.
 * Keywords: apple, tree, fruit, orchard, garden, mesh
 */
internal fun MeshBuilder.appleTree(style: SceneryStyle, random: Random, color: Color) {
    val leaves = style.marks.leaves
    tube(Point3.Zero, Point3(0f, 1.6f, 0f), 0.2f, 0.15f, style.trunk, sides = 7)
    ellipsoid(Point3(0f, 2.8f, 0f), Point3(1.5f, 1.3f, 1.5f), color, rings = 7, sides = 10, glow = leaves)
    ellipsoid(Point3(0.8f, 2.3f, 0.4f), Point3(0.9f, 0.8f, 0.9f), color, rings = 5, sides = 8, glow = leaves)
    ellipsoid(Point3(-0.8f, 2.4f, -0.2f), Point3(0.95f, 0.85f, 0.9f), color, rings = 5, sides = 8, glow = leaves)
    repeat(9) {
        val around = random.nextFloat() * 2 * PI.toFloat()
        ellipsoid(Point3(cos(around) * 1.4f, random.between(2.2f, 3.2f), sin(around) * 1.4f), Point3(0.14f, 0.14f, 0.14f), Apple, rings = 4, sides = 6)
    }
}

/**
 * A flower on its stalk, 0.4 high.
 * Keywords: flower, blossom, meadow, stalk, mesh
 */
internal fun MeshBuilder.flower(style: SceneryStyle, at: Point3, color: Color, stalk: Color) {
    val top = at + Point3(0f, 0.38f, 0f)
    tube(at, top, 0.025f, 0.02f, stalk, sides = 4)
    ellipsoid(top, Point3(0.13f, 0.08f, 0.13f), color, rings = 3, sides = 6, glow = style.marks.petals)
}

/**
 * A mushroom with dots, 0.9 high.
 * Keywords: mushroom, toadstool, forest, mesh
 */
internal fun MeshBuilder.mushroom(style: SceneryStyle, cap: Color) {
    tube(Point3.Zero, Point3(0f, 0.6f, 0f), 0.17f, 0.12f, MushroomFoot, sides = 8)
    ellipsoid(Point3(0f, 0.62f, 0f), Point3(0.5f, 0.32f, 0.5f), cap, rings = 6, sides = 10, glow = style.marks.petals)
    repeat(6) { dot ->
        val around = dot * PI.toFloat() / 3
        ellipsoid(Point3(cos(around) * 0.32f, 0.84f, sin(around) * 0.32f), Point3(0.07f, 0.04f, 0.07f), MushroomFoot, rings = 3, sides = 5)
    }
}

/**
 * Six long trunks on top of each other, 3.4 long. They lie along the way of the viewer, so the cut ends look at whoever comes.
 * Keywords: logs, wood, pile, stack, forest, mesh
 */
internal fun MeshBuilder.logPile(style: SceneryStyle) {
    for ((row, count) in listOf(3, 2, 1).withIndex()) repeat(count) { number ->
        lyingLog(style, Point3((number - (count - 1) / 2f) * 0.75f, 0.38f + row * 0.64f, 0f), radius = 0.37f, length = 3.4f)
    }
}

/**
 * One trunk of a [logPile] with its rings at both ends.
 * Keywords: log, trunk, wood, cut
 */
private fun MeshBuilder.lyingLog(style: SceneryStyle, middle: Point3, radius: Float, length: Float) {
    val half = Point3(0f, 0f, length / 2)
    val rim = Point3(0f, 0f, 0.02f)
    tube(middle - half, middle + half, radius, radius, style.trunk, sides = 10)
    tube(middle - half - rim, middle + half + rim, radius * 0.82f, radius * 0.82f, CutWood, sides = 10)
    tube(middle - half - rim * 2f, middle + half + rim * 2f, radius * 0.4f, radius * 0.4f, style.lightWood, sides = 8)
}

/**
 * What is left of a felled tree, 0.6 high.
 * Keywords: stump, tree, felled, forest, mesh
 */
internal fun MeshBuilder.stump(style: SceneryStyle) {
    tube(Point3.Zero, Point3(0f, 0.55f, 0f), 0.5f, 0.4f, style.trunk, sides = 9)
    tube(Point3(0f, 0.5f, 0f), Point3(0f, 0.58f, 0f), 0.34f, 0.34f, CutWood, sides = 9)
    ellipsoid(Point3(0.3f, 0.12f, 0.25f), Point3(0.3f, 0.16f, 0.26f), Moss, rings = 4, sides = 6)
}

/**
 * Six bent leaves on the ground, 0.5 high.
 * Keywords: fern, leaves, forest, ground, mesh
 */
internal fun MeshBuilder.fern() = repeat(6) { leaf ->
    val around = leaf * PI.toFloat() / 3
    val out = Point3(cos(around), 0f, sin(around))
    val bend = out * 0.4f + Point3(0f, 0.5f, 0f)
    tube(Point3.Zero, bend, 0.03f, 0.09f, Fern, sides = 4)
    tube(bend, out * 0.85f + Point3(0f, 0.34f, 0f), 0.09f, 0f, Fern, sides = 4)
}

/**
 * A number between [low] and [high].
 * Keywords: random, number, between, range
 */
internal fun Random.between(low: Float, high: Float): Float = low + nextFloat() * (high - low)
