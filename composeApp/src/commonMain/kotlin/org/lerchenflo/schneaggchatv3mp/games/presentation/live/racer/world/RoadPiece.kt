package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.world

import androidx.compose.ui.graphics.Color
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.CarSkins
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.cage.Skin
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.cage.block
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.LOT_HALF
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.railX
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.LANE_WIDTH
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.NORMAL_LANES
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.SHOULDER_WIDTH
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.Shortcut
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.COURSE_PIECE
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Finish
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.MeshBuilder
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.MeshShape
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Point3
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.meshShape
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.mix
import kotlin.math.floor

internal const val PIECE_LENGTH = COURSE_PIECE.toFloat()
internal const val LANE = LANE_WIDTH.toFloat()
private const val SHOULDER = SHOULDER_WIDTH.toFloat()

/** From the middle of the road to its edge, with the usual number of lanes. Everything beside it is built for that and moved, see [besideRoad]. */
internal const val PAVED_HALF = LANE * NORMAL_LANES + SHOULDER
private const val RAIL_AT = PAVED_HALF + 0.15f
private const val DASH = 6f

/** From the begin of a detour, see [Shortcut.leaves], and before its end, see [Shortcut.joins]. It ends this much after a piece of the road. */
private const val LEAVES_AFTER = 68f
private const val JOINS_BEFORE = 108f
private const val REACHES_FURTHER = 10f

/** So short that a bend looks round. */
private const val STEP = 5f
private const val STEPS = (PIECE_LENGTH / STEP).toInt()

/** The same in a hairpin. */
private const val PASS_STEP = 2f
private const val PASS_STEPS = (PIECE_LENGTH / PASS_STEP).toInt()
private const val DASH_EVERY = 15f
private const val POST_EVERY = 15f
private const val RAIL_POST_EVERY = 4f

/** The bays of the parking lot, in meters. */
private const val BAY_EVERY = 3f
private const val BAY_DEPTH = 5f
private const val POLE_EVERY = 40f
private const val POLE_HIGH = 8f
private const val CONE_EVERY = 24f
/** The fence around the parking lot: outside of its asphalt, before its far end, and from post to post. In meters. */
private const val LOT_FENCE_ASIDE = 1.2f
private const val LOT_FENCE_FROM_END = 2f
private const val FENCE_POST_EVERY = 4f

private val ConeSkin = Skin(Finish.DULL, Color(0xFFE8751F))

private val Asphalt = Color(0xFF5A5C60)
private val Gravel = Color(0xFF7D776B)
private val Dirt = Color(0xFF8A6E4B)
private val Wall = Color(0xFF8A847A)
private val Line = Color(0xFFDCDCD6)
private val Steel = Color(0xFFB4BAC0)
private val SteelPost = Color(0xFF7E848A)
private val PostWhite = Color(0xFFECECE8)
private val PostDark = Color(0xFF1C1E20)
private val Reflector = Color(0xFFFF8A2B)

/** What there is to see beside the road. */
internal enum class Countryside { WOODS, FIELDS, VILLAGE, BRIDGE }

/** As [PAVED_HALF], with this many lanes for each direction. */
internal fun pavedHalf(lanes: Int): Float = LANE * lanes + SHOULDER

/** [draw] what stands on one side of a road with the usual number of lanes, here it may have more or fewer. */
private fun MeshBuilder.besideRoad(side: Float, lanes: Int, draw: MeshBuilder.() -> Unit) =
    standing(Point3(side * (pavedHalf(lanes) - PAVED_HALF), 0f, 0f), draw = draw)

/**
 * [PIECE_LENGTH] of the road with everything beside it, from z = 0 towards -z. Any one fits behind any other with as many [lanes].
 * Keywords: road, piece, rails, countryside, surroundings, mesh
 */
internal fun roadPiece(countryside: Countryside, lanes: Int, hasRails: Boolean = true): MeshShape = meshShape {
    asphalt(lanes)
    lines(lanes)
    for (side in listOf(-1f, 1f)) besideRoad(side, lanes) {
        if (hasRails) guardRail(side)
        delineators(side)
        gravel(side)
        verge(side)
    }
    when (countryside) {
        Countryside.BRIDGE -> bridge(z = -PIECE_LENGTH * 0.5f, lanes)
        Countryside.FIELDS -> signGantry(z = -PIECE_LENGTH * 0.4f, lanes)
        else -> Unit
    }
}

/** Where a rail is open for a way, in meters from the begin of a piece of the road, on the [side] (1 or -1). */
internal class RailGap(val side: Int, val along: ClosedFloatingPointRange<Float>)

/**
 * A piece of a mountain pass, cut finely enough for its hairpins, with [gaps] in its rails. The land around it is a [LandShape].
 * Keywords: pass, mountain, piece, road, rail, gap, hairpin
 */
internal fun passPiece(lanes: Int, gaps: List<RailGap> = emptyList(), hasRails: Boolean = true): MeshShape = meshShape {
    asphalt(lanes, PASS_STEP)
    lines(lanes, PASS_STEP)
    for (side in listOf(-1f, 1f)) besideRoad(side, lanes) {
        if (hasRails) railsBetween(gaps.filter { it.side == side.toInt() }).forEach { guardRail(side, it, steps = PASS_STEPS) }
        gravel(side, PASS_STEP)
        verge(side, PASS_STEPS)
    }
}

/**
 * What is left of a rail on a whole piece of the road.
 * Keywords: rail, gap, between, ranges, open
 */
private fun railsBetween(gaps: List<RailGap>): List<ClosedFloatingPointRange<Float>> {
    val ends = listOf(0f) + gaps.sortedBy { it.along.start }.flatMap { listOf(it.along.start, it.along.endInclusive) } + PIECE_LENGTH
    return ends.chunked(2).map { (from, to) -> from..to }.filter { it.endInclusive > it.start }
}

/** From the gravel down into the ground, a wall holds the road where the mountain falls away. */
private fun MeshBuilder.verge(side: Float, steps: Int = STEPS) {
    val profile = listOf(1.5f to -0.02f, 2.3f to -0.25f, 2.6f to -3.5f)
    skin(columns = steps + 1, rows = profile.size, glow = Finish.DULL.mark, color = { if (it.y < -1f) Wall else Gravel }) { column, row ->
        val (outwards, height) = profile[row]
        val share = column / steps.toFloat()
        Point3(side * (PAVED_HALF + outwards), height, -PIECE_LENGTH * if (side > 0) 1f - share else share)
    }
}

/** What a piece of the road is like where it goes around a hill: on the side of the shortcut there is only the rail, with a gap where that begins and ends. */
internal enum class DetourPiece(val rail: ClosedFloatingPointRange<Float>) {
    BEGINS(LEAVES_AFTER..PIECE_LENGTH),
    GOES_ON(0f..PIECE_LENGTH),
    ENDS(0f..PIECE_LENGTH - JOINS_BEFORE + REACHES_FURTHER),
}

/**
 * As [roadPiece] with nothing beside the road but its rails. For slow devices.
 * Keywords: road, piece, plain, simple, slow, hills
 */
internal fun plainRoadPiece(lanes: Int, hasRails: Boolean = true): MeshShape = meshShape {
    asphalt(lanes)
    lines(lanes)
    for (side in listOf(-1f, 1f)) besideRoad(side, lanes) {
        if (hasRails) guardRail(side)
        gravel(side)
        verge(side)
    }
}

/**
 * As [roadPiece], the shortcut is on the [side]. [hasPosts]: the white ones beside the rail.
 * Keywords: road, piece, shortcut, detour, surroundings
 */
internal fun detourPiece(piece: DetourPiece, side: Float, lanes: Int, hasPosts: Boolean = true, hasRails: Boolean = true): MeshShape = meshShape {
    asphalt(lanes)
    lines(lanes)
    besideRoad(side, lanes) {
        if (hasRails) guardRail(side, piece.rail)
        gravel(side)
        verge(side)
        if (hasPosts) delineators(side, piece.rail)
    }
    besideRoad(-side, lanes) {
        if (hasRails) guardRail(-side)
        gravel(-side)
        verge(-side)
        if (hasPosts) delineators(-side)
    }
}

/**
 * A piece of the parking lot of a free ride: asphalt far to both sides, with rows of bays along its edges. [hasFence]: nobody gets off it, a wooden fence stands around it.
 * [isAtRoad]: the piece where the road begins, [isAtEnd]: the one at the other end.
 * Keywords: parking lot, free ride, fence, bays, asphalt, mesh
 */
internal fun lotPiece(lanes: Int, hasFence: Boolean, isAtRoad: Boolean, isAtEnd: Boolean): MeshShape = meshShape {
    val half = LOT_HALF.toFloat()
    if (hasFence) {
        val outside = half + LOT_FENCE_ASIDE
        for (side in listOf(-1f, 1f)) {
            fenceAlong(Point3(side * outside, 0f, 0f), Point3(side * outside, 0f, -PIECE_LENGTH))
            if (isAtRoad) fenceAlong(Point3(side * (railX(lanes).toFloat() + 0.4f), 0f, -PIECE_LENGTH), Point3(side * outside, 0f, -PIECE_LENGTH))
        }
        if (isAtEnd) fenceAlong(Point3(-outside, 0f, -LOT_FENCE_FROM_END), Point3(outside, 0f, -LOT_FENCE_FROM_END))
    }
    flat(-half..half, 0f, PIECE_LENGTH, 0f, Asphalt, Finish.ASPHALT)
    for (side in listOf(-1f, 1f)) {
        flat(side * (half - 0.3f) - 0.15f..side * (half - 0.3f) + 0.15f, 0f, PIECE_LENGTH, 0.012f, Line)
        repeat((PIECE_LENGTH / BAY_EVERY).toInt()) { bay ->
            val from = bay * BAY_EVERY
            flat(side * (half - BAY_DEPTH / 2) - BAY_DEPTH / 2..side * (half - BAY_DEPTH / 2) + BAY_DEPTH / 2, from, from + 0.15f, 0.012f, Line)
        }
        repeat((PIECE_LENGTH / POLE_EVERY).toInt()) { pole ->
            val z = -(pole + 0.5f) * POLE_EVERY
            val x = side * (half + 0.6f)
            block(Point3(x, POLE_HIGH / 2, z), 0.2f, POLE_HIGH, 0.2f, CarSkins.Chrome, divisions = 1)
            block(Point3(x - side * 0.5f, POLE_HIGH, z), 1.2f, 0.18f, 0.4f, CarSkins.Lacquer, divisions = 1)
        }
        // Cones along the edge, only to look at
        repeat((PIECE_LENGTH / CONE_EVERY).toInt()) { cone ->
            val at = Point3(side * (half - BAY_DEPTH - 1f), 0f, -(cone + 0.5f) * CONE_EVERY)
            block(at + Point3(0f, 0.03f, 0f), 0.5f, 0.06f, 0.5f, ConeSkin, divisions = 1)
            block(at + Point3(0f, 0.3f, 0f), 0.22f, 0.5f, 0.22f, ConeSkin, divisions = 1)
        }
    }
}

/**
 * A straight wooden fence with a post every few meters.
 * Keywords: fence, wood, straight, posts, line
 */
private fun MeshBuilder.fenceAlong(from: Point3, to: Point3) {
    val parts = ((to - from).length / FENCE_POST_EVERY).toInt().coerceAtLeast(1)
    val posts = (0..parts).map { from + (to - from) * (it.toFloat() / parts) }
    posts.zipWithNext { post, next -> fenceBetween(post, next) }
    fenceBetween(posts.last(), posts.last())
}

/** At both sides of the road where a dirt stretch begins. */
internal fun dirtSign(lanes: Int): MeshShape = meshShape {
    for (side in listOf(-1f, 1f)) {
        val x = side * (pavedHalf(lanes) + 2f)
        block(Point3(x, 1f, 0f), 0.12f, 2f, 0.12f, CarSkins.Chrome, divisions = 1)
        block(Point3(x, 2.4f, 0f), 1.1f, 1.1f, 0.08f, ConeSkin, divisions = 1)
        block(Point3(x, 2.25f, 0.05f), 0.7f, 0.2f, 0.04f, CarSkins.Plastic, divisions = 1)
        block(Point3(x - 0.15f, 2.5f, 0.05f), 0.25f, 0.25f, 0.04f, CarSkins.Plastic, divisions = 1)
    }
}

/** Lies over the road where it is a dirt track, over its lines too. */
internal fun dirtCover(lanes: Int): MeshShape = meshShape {
    val half = pavedHalf(lanes)
    flat(-half..half, 0f, PIECE_LENGTH, 0.02f, Dirt, Finish.ASPHALT, PASS_STEP)
}

/** Everything flat is cut at the same places, or lines and asphalt would go through each other in a bend. */
private fun MeshBuilder.flat(x: ClosedFloatingPointRange<Float>, from: Float, to: Float, y: Float, color: Color, finish: Finish = Finish.DULL, step: Float = STEP) {
    var near = from
    while (near < to) {
        val far = minOf((floor(near / step) + 1) * step, to)
        quad(Point3(x.start, y, -near), Point3(x.endInclusive, y, -near), Point3(x.endInclusive, y, -far), Point3(x.start, y, -far), color, finish.mark)
        near = far
    }
}

private fun MeshBuilder.asphalt(lanes: Int, step: Float = STEP) {
    val half = pavedHalf(lanes)
    flat(-half..half, 0f, PIECE_LENGTH, 0f, Asphalt, Finish.ASPHALT, step)
}

private fun MeshBuilder.gravel(side: Float, step: Float = STEP) =
    flat(if (side > 0) PAVED_HALF..PAVED_HALF + 1.6f else -PAVED_HALF - 1.6f..-PAVED_HALF, 0f, PIECE_LENGTH, -0.01f, Gravel, Finish.ASPHALT, step)

private fun MeshBuilder.lines(lanes: Int, step: Float = STEP) {
    val edge = LANE * lanes
    for (x in listOf(-0.17f, 0.17f)) flat(x - 0.07f..x + 0.07f, 0f, PIECE_LENGTH, 0.012f, Line, step = step)
    for (side in listOf(-1f, 1f)) {
        flat(side * edge - 0.08f..side * edge + 0.08f, 0f, PIECE_LENGTH, 0.012f, Line, step = step)
        for (lane in 1 until lanes) repeat((PIECE_LENGTH / DASH_EVERY).toInt()) { number ->
            val from = number * DASH_EVERY + 2f
            flat(side * lane * LANE - 0.07f..side * lane * LANE + 0.07f, from, from + DASH, 0.012f, Line, step = step)
        }
    }
}

/** Where a rail stands on the ground. [inwards] points to who drives along it, one meter long. */
internal class RailFoot(val at: Point3, val inwards: Point3)

/** Of a rail, from its lower edge up: how far it reaches inwards and how high. Folded as a real one, so it catches the light in stripes. */
private val RailProfile = listOf(0f to 0.42f, 0.07f to 0.47f, 0.07f to 0.53f, 0.015f to 0.58f, 0.07f to 0.63f, 0.07f to 0.69f, 0f to 0.74f)

/**
 * The steel of a rail past all [feet], those go from left to right for somebody on the road.
 * Keywords: rail, guard, steel, mesh, edge, barrier
 */
private fun MeshBuilder.railPast(feet: List<RailFoot>) = skin(columns = feet.size, rows = RailProfile.size, glow = Finish.CHROME.mark, color = { Steel }) { column, row ->
    val (inwards, height) = RailProfile[row]
    feet[column].at + feet[column].inwards * inwards + Point3(0f, height, 0f)
}

/**
 * A rail of its own beside a way, with a post at every second one of the [feet]. They go from left to right for somebody on the way.
 * Keywords: rail, guard, posts, way, shortcut, edge, barrier
 */
internal fun MeshBuilder.wayRail(feet: List<RailFoot>) {
    if (feet.size < 2) return
    railPast(feet)
    // Down into the ground, that is a bit lower beside a way
    feet.filterIndexed { index, _ -> index % 2 == 0 }.forEach { box(it.at - it.inwards * 0.08f - Point3(0f, 0.5f, 0f), 0.1f, 1.2f, 0.08f, SteelPost) }
}

private fun MeshBuilder.guardRail(side: Float, along: ClosedFloatingPointRange<Float> = 0f..PIECE_LENGTH, steps: Int = STEPS) {
    railPast(List(steps + 1) { step ->
        val share = step / steps.toFloat()
        RailFoot(Point3(side * RAIL_AT, 0f, -mix(along.start, along.endInclusive, if (side > 0) 1f - share else share)), inwards = Point3(-side, 0f, 0f))
    })
    repeat((PIECE_LENGTH / RAIL_POST_EVERY).toInt()) { number ->
        val at = (number + 0.5f) * RAIL_POST_EVERY
        if (at in along) box(Point3(side * (RAIL_AT + 0.08f), 0f, -at), 0.1f, 0.7f, 0.08f, SteelPost)
    }
}

private fun MeshBuilder.delineators(side: Float, along: ClosedFloatingPointRange<Float> = 0f..PIECE_LENGTH) = repeat((PIECE_LENGTH / POST_EVERY).toInt()) { number ->
    if ((number + 0.5f) * POST_EVERY !in along) return@repeat
    val at = Point3(side * (RAIL_AT + 0.5f), 0f, -(number + 0.5f) * POST_EVERY)
    box(at, 0.12f, 1f, 0.08f, PostWhite, topShare = 0.8f)
    box(at + Point3(0f, 0.72f, 0f), 0.13f, 0.2f, 0.09f, PostDark)
    box(at + Point3(0f, 0.75f, 0.03f), 0.06f, 0.14f, 0.05f, Reflector, glow = Finish.REAR_LIGHT.mark)
}
