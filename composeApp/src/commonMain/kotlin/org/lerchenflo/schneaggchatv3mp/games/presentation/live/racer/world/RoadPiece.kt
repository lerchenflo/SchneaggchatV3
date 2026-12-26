package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.world

import androidx.compose.ui.graphics.Color
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Finish
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.MeshBuilder
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.MeshShape
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Point3
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.meshShape
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

internal const val PIECE_LENGTH = 120f
private const val LANE = 3.5f
private const val LANES = 3
private const val ROAD_HALF = LANE * LANES
internal const val PAVED_HALF = ROAD_HALF + 1.4f
private const val RAIL_AT = PAVED_HALF + 0.15f
private const val DASH = 6f
private const val DASH_EVERY = 15f
private const val POST_EVERY = 15f
private const val RAIL_POST_EVERY = 4f
private const val LAND_END = 190f

internal val Asphalt = Color(0xFF5A5C60)
private val WornAsphalt = Color(0xFF56585C)
private val Line = Color(0xFFDCDCD6)
private val Gravel = Color(0xFF7D776B)
private val Meadow = Color(0xFF667650)
private val Steel = Color(0xFFB4BAC0)
private val SteelPost = Color(0xFF7E848A)
private val PostWhite = Color(0xFFECECE8)
private val PostDark = Color(0xFF1C1E20)
private val Reflector = Color(0xFFFF8A2B)

/** What there is to see beside the road. */
internal enum class Countryside { WOODS, FIELDS, VILLAGE, BRIDGE }

/** [PIECE_LENGTH] of the road with everything beside it, from z = 0 towards -z. Any one fits behind any other. */
internal fun roadPiece(countryside: Countryside, random: Random): MeshShape = meshShape {
    asphalt()
    lines()
    for (side in listOf(-1f, 1f)) {
        guardRail(side)
        delineators(side)
        land(side)
        when (countryside) {
            Countryside.WOODS -> trees(side, random, near = 8, wood = 42)
            Countryside.FIELDS -> {
                fields(side, random)
                trees(side, random, near = 5, wood = 8)
            }
            Countryside.VILLAGE -> {
                houses(side, random)
                trees(side, random, near = 7, wood = 10)
            }
            Countryside.BRIDGE -> trees(side, random, near = 5, wood = 24)
        }
    }
    when (countryside) {
        Countryside.BRIDGE -> bridge(z = -PIECE_LENGTH * 0.5f)
        Countryside.FIELDS -> signGantry(z = -PIECE_LENGTH * 0.4f)
        else -> Unit
    }
}

private fun MeshBuilder.flat(x: ClosedFloatingPointRange<Float>, from: Float, to: Float, y: Float, color: Color, finish: Finish = Finish.DULL) =
    quad(Point3(x.start, y, -from), Point3(x.endInclusive, y, -from), Point3(x.endInclusive, y, -to), Point3(x.start, y, -to), color, finish.mark)

private fun MeshBuilder.asphalt() {
    val steps = 6
    repeat(steps) { step ->
        val from = PIECE_LENGTH * step / steps
        val to = PIECE_LENGTH * (step + 1) / steps
        flat(-PAVED_HALF..PAVED_HALF, from, to, 0f, Asphalt, Finish.ASPHALT)
        // Where the tires roll
        for (lane in -LANES until LANES) for (track in listOf(-0.8f, 0.8f)) {
            val x = (lane + 0.5f) * LANE + track
            flat(x - 0.3f..x + 0.3f, from, to, 0.004f, WornAsphalt, Finish.ASPHALT)
        }
    }
}

private fun MeshBuilder.lines() {
    for (x in listOf(-0.17f, 0.17f)) flat(x - 0.07f..x + 0.07f, 0f, PIECE_LENGTH, 0.012f, Line)
    for (side in listOf(-1f, 1f)) {
        flat(side * ROAD_HALF - 0.08f..side * ROAD_HALF + 0.08f, 0f, PIECE_LENGTH, 0.012f, Line)
        for (lane in 1 until LANES) repeat((PIECE_LENGTH / DASH_EVERY).toInt()) { number ->
            val from = number * DASH_EVERY + 2f
            flat(side * lane * LANE - 0.07f..side * lane * LANE + 0.07f, from, from + DASH, 0.012f, Line)
        }
    }
}

/** With the folded profile of a real one, so it catches the light in stripes. */
private fun MeshBuilder.guardRail(side: Float) {
    val profile = listOf(0f to 0.42f, 0.07f to 0.47f, 0.07f to 0.53f, 0.015f to 0.58f, 0.07f to 0.63f, 0.07f to 0.69f, 0f to 0.74f)
    val steps = 6
    skin(columns = steps + 1, rows = profile.size, glow = Finish.CHROME.mark, color = { Steel }) { column, row ->
        val (inwards, height) = profile[row]
        // From left to right for somebody on the road
        val share = column / steps.toFloat()
        Point3(side * (RAIL_AT - inwards), height, -PIECE_LENGTH * if (side > 0) 1f - share else share)
    }
    repeat((PIECE_LENGTH / RAIL_POST_EVERY).toInt()) { number ->
        box(Point3(side * (RAIL_AT + 0.08f), 0f, -(number + 0.5f) * RAIL_POST_EVERY), 0.1f, 0.7f, 0.08f, SteelPost)
    }
}

private fun MeshBuilder.delineators(side: Float) = repeat((PIECE_LENGTH / POST_EVERY).toInt()) { number ->
    val at = Point3(side * (RAIL_AT + 0.5f), 0f, -(number + 0.5f) * POST_EVERY)
    box(at, 0.12f, 1f, 0.08f, PostWhite, topShare = 0.8f)
    box(at + Point3(0f, 0.72f, 0f), 0.13f, 0.2f, 0.09f, PostDark)
    box(at + Point3(0f, 0.75f, 0.03f), 0.06f, 0.14f, 0.05f, Reflector, glow = Finish.REAR_LIGHT.mark)
}

/** Gravel, then meadows that rise to low hills. */
private fun MeshBuilder.land(side: Float) {
    flat(if (side > 0) PAVED_HALF..PAVED_HALF + 1.6f else -PAVED_HALF - 1.6f..-PAVED_HALF, 0f, PIECE_LENGTH, -0.01f, Gravel, Finish.ASPHALT)
    val outwards = listOf(1.5f, 5f, 12f, 22f, 36f, 54f, 78f, 110f, 145f, LAND_END - PAVED_HALF)
    val columns = 13
    skin(columns, outwards.size, glow = Finish.GRASS.mark, color = { Meadow }) { column, row ->
        val along = PIECE_LENGTH * column / (columns - 1f)
        val z = if (side > 0) along - PIECE_LENGTH else -along
        Point3(side * (PAVED_HALF + outwards[row]), landHeight(side, outwards[row], z), z)
    }
}

/** The same at both ends of a piece. */
internal fun landHeight(side: Float, outwards: Float, z: Float): Float {
    val around = z / PIECE_LENGTH * 2 * PI.toFloat()
    val rise = ((outwards - 5f) / 90f).coerceIn(0f, 1.6f)
    val waves = 1f + 0.45f * sin(around + side) + 0.25f * sin(around * 2 + outwards * 0.05f)
    return -0.05f - 0.35f * (1f - abs(outwards - 5f) / 5f).coerceAtLeast(0f) + rise * rise * 15f * waves
}

/** Single trees near the road, a wood further away. */
private fun MeshBuilder.trees(side: Float, random: Random, near: Int, wood: Int) {
    // Every second one so close that its shadow falls onto the road
    repeat(near) { number -> plant(side, if (number % 2 == 0) random.between(3f, 6f) else random.between(6f, 16f), random, isNear = true) }
    repeat(wood) { plant(side, 26f + 90f * random.nextFloat() * random.nextFloat(), random, isNear = false) }
}

private fun MeshBuilder.plant(side: Float, outwards: Float, random: Random, isNear: Boolean) {
    val z = -random.between(1f, PIECE_LENGTH - 1f)
    standing(onLand(side, outwards, z), turn = random.between(0f, 6f)) {
        if (random.nextFloat() < (if (isNear) 0.35f else 0.72f)) spruce(random, random.between(8f, 17f)) else leafTree(random, random.between(6f, 11f), isNear)
    }
}

/** [outwards]: meters from the edge of the road. */
internal fun onLand(side: Float, outwards: Float, z: Float) = Point3(side * (PAVED_HALF + outwards), landHeight(side, outwards, z), z)
