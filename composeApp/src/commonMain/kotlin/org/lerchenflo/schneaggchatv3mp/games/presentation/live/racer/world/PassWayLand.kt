package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.world

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.ENTRY_WIDTH
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.JUMP_SPEED
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.Shortcut
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.ShortcutKind
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Finish
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.MeshBuilder
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.MeshShape
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Point3
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.SideWay
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.StageCourse
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.meshShape
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.exp
import kotlin.random.Random

private val Gravel = Color(0xFF7D776B)
private val GravelRut = Color(0xFF635E54)
private val Dirt = Color(0xFF6E5A42)
private val DirtRut = Color(0xFF55442F)
private val Plank = Color(0xFF8A6A45)
private val DarkPlank = Color(0xFF755838)
private val PlankEdge = Color(0xFFC9B48C)
private val Beam = Color(0xFF5B442C)
private val RampEdge = Color(0xFFFFC21A)
private val Bank = Color(0xFF544738)
private val PortalRock = Color(0xFF6B6761)
private val TunnelWall = Color(0xFF1B1917)
private val TunnelFloor = Color(0xFF262321)
private val Daylight = Color(0xFFB9C4CC)
private val Reflector = Color(0xFFFF8A2B)
private val Concrete = Color(0xFF8F8C84)

private const val STEP_ON_WAY = 2.0
private const val STEP_AT_ROAD = 2.5
private const val PLANK = 1.0

/** Above the ground and above the edge of the road, on which the way begins. */
private const val SURFACE = 0.03f
private const val OVER_SHOULDER = 1.2
private const val MOUTH_WIDER = 1.0
private const val THICK = 1.2f
private const val BRIDGE_THICK = 0.45f

private const val TUNNEL_FROM = 5.0
private const val TUNNEL_HALF = 2.8f
private const val TUNNEL_SHELL = 0.8f
private const val TUNNEL_SHELL_HEIGHT = 5.7f

/** How finely the ground is cut out around the tunnel, and how far along it one of its points counts. In a bend they are farther apart at the outside. */
private const val TUNNEL_CUT_EVERY = 0.5
internal const val TUNNEL_CUT_WITHIN = 0.35

/** From the floor to the middle of the roof. */
internal const val TUNNEL_HEIGHT = 4.9f
private const val REFLECTOR_EVERY = 5.0
private const val DAY_REACHES = 4.0

/** Of the walls from the floor to the middle of the roof: how far from the middle, and how high. */
private val HalfTunnel = listOf(TUNNEL_HALF to 0f, TUNNEL_HALF to 2.6f, 2.2f to 3.9f, 1.1f to 4.7f, 0f to TUNNEL_HEIGHT)
private val WholeTunnel = HalfTunnel.map { (aside, height) -> -aside to height } + HalfTunnel.dropLast(1).reversed()

/** In meters along the way. Outside of the mountain its walls stand free at both ends. */
internal val Shortcut.inDarkTunnel: ClosedFloatingPointRange<Double> get() = TUNNEL_FROM..length - TUNNEL_FROM

/** Where the ground below a way is, for the [PassMountain]: [ahead] is the direction of the way, [half] its width from the middle, [rise] in a meter. */
internal class GroundPoint(val at: Point3, val ahead: Point3, val rise: Float, val half: Float)

/** Here the ground is as high as [at], also so many meters around it, and farther away it becomes the usual one until [endsAt]. */
internal class GroundShift(val at: Point3, val fullWithin: Float, val endsAt: Float)

/**
 * The picture of a [shortcut] on a pass: gravel road, forest, bridge or dark tunnel, all of it in the world itself. The [PassMountain] makes the ground around it from
 * [groundPoints] and [groundShifts]. Works on a [course] of its own, away from the main thread.
 */
internal class PassWayLand(private val shortcut: Shortcut, private val sideWay: SideWay, private val course: StageCourse) {
    val origin: Point3 = course.carry(Point3(0f, 0f, toWorldZ(shortcut.from)))
    private val side = shortcut.side
    private val jump = shortcut.jump
    private val isBridge = shortcut.kind == ShortcutKind.BRIDGE

    /** Both edges of the way, seen by who drives there. [along] is null where it still lies beside the road. */
    private class Cut(val left: Point3, val right: Point3, val along: Double?) {
        fun at(share: Float): Point3 = left + (right - left) * share
    }

    // ── Places ──

    /** In the world, [right] of the middle of the way. */
    private fun onWay(along: Double, right: Float, y: Float = 0f): Point3 = course.beside(sideWay, along, right) + Point3(0f, y, 0f)

    /** [aside] from the middle of the road, to the side of the way. */
    private fun atRoad(place: Double, aside: Double): Point3 = course.carry(Point3((side * aside).toFloat(), SURFACE, toWorldZ(place)), aside = 0f)

    /** From the left edge to the right one, from the middle of the way. */
    private fun edgesAt(along: Double): ClosedFloatingPointRange<Float> {
        val inner = (shortcut.innerEdgeAt(along) - ENTRY_WIDTH / 2).toFloat()
        val outer = inner + shortcut.widthAt(along).toFloat()
        return if (side > 0) inner..outer else -outer..-inner
    }

    private fun cutOnWay(along: Double, lift: Float = 0f): Cut =
        edgesAt(along).let { Cut(onWay(along, it.start, SURFACE + lift) - origin, onWay(along, it.endInclusive, SURFACE + lift) - origin, along) }

    private fun cutAtRoad(place: Double): Cut {
        val inner = atRoad(place, shortcut.rail - OVER_SHOULDER) - origin
        val outer = atRoad(place, maxOf(shortcut.rail, shortcut.outerEdgeAt(place) + MOUTH_WIDER)) - origin
        return if (side > 0) Cut(inner, outer, along = null) else Cut(outer, inner, along = null)
    }

    /** All of [range] in steps of at most [step], with both ends. */
    private fun steps(range: ClosedFloatingPointRange<Double>, step: Double): List<Double> {
        val count = ceil((range.endInclusive - range.start) / step).toInt().coerceAtLeast(1)
        return (0..count).map { range.start + (range.endInclusive - range.start) * it / count }
    }

    /** The way in pieces that hang together: with a [jump] there are two. */
    private val pieces: List<List<Cut>> = run {
        val step = if (isBridge) PLANK else STEP_ON_WAY
        val into = steps(shortcut.from..shortcut.leaves, STEP_AT_ROAD).dropLast(1).map(::cutAtRoad)
        val out = steps(shortcut.joins..shortcut.to, STEP_AT_ROAD).drop(1).map(::cutAtRoad)
        if (jump == null) return@run listOf(into + steps(0.0..shortcut.length, step).map { cutOnWay(it) } + out)
        val ramp = steps(jump.rampFrom..jump.from, step = 0.5).drop(1).map { cutOnWay(it, lift = jump.heightAt(it, JUMP_SPEED).toFloat()) }
        listOf(into + steps(0.0..jump.rampFrom, step).map { cutOnWay(it) } + ramp, steps(jump.to..shortcut.length, step).map { cutOnWay(it) } + out)
    }

    // ── For the mountain ──

    /**
     * Where the way lies on the mountain, in the world.
     * Keywords: ground, points, way, mountain, height
     */
    fun groundPoints(): List<GroundPoint> {
        val besideRoad = (steps(shortcut.from..shortcut.leaves, 4.0) + steps(shortcut.joins..shortcut.to, 4.0)).map { place ->
            GroundPoint(atRoad(place, shortcut.outerEdgeAt(place) - ENTRY_WIDTH / 2), ahead = Point3(0f, 0f, 0f), rise = 0f, half = (ENTRY_WIDTH / 2).toFloat())
        }
        return besideRoad + steps(0.0..shortcut.length, STEP_ON_WAY).map { along ->
            val edges = edgesAt(along)
            GroundPoint(onWay(along, (edges.start + edges.endInclusive) / 2), course.directionOn(sideWay, along, right = 0f, ahead = 1f), (shortcut.slopeAt(along) ?: 0.0).toFloat(), (edges.endInclusive - edges.start) / 2)
        }
    }

    /**
     * Where the ground is not as high as the way: a gorge below a bridge, a hole at a jump, and the hill over a tunnel.
     * Keywords: gorge, hole, hill, bridge, jump, tunnel, ground
     */
    fun groundShifts(): List<GroundShift> = when (shortcut.kind) {
        ShortcutKind.BRIDGE -> steps(GORGE_FROM..shortcut.length - GORGE_FROM, 3.0).map { GroundShift(onWay(it, 0f, -GORGE_DEPTH), fullWithin = 3f, endsAt = 11f) }
        ShortcutKind.DARK_TUNNEL -> steps(shortcut.inDarkTunnel.run { start + HILL_FROM..endInclusive - HILL_FROM }, 2.0).map { GroundShift(onWay(it, 0f, HILL_HEIGHT), fullWithin = 3.5f, endsAt = 9f) }
        else -> jump?.let { gap ->
            val middle = (gap.from + gap.to) / 2
            edgesAt(middle).let { edges -> steps(edges.start.toDouble()..edges.endInclusive.toDouble(), 2.5) }.map { GroundShift(onWay(middle, it.toFloat(), -HOLE_DEPTH), fullWithin = 1.5f, endsAt = 5.5f) }
        }.orEmpty()
    }

    /**
     * Along the floor of the tunnel, one every [TUNNEL_CUT_EVERY] meters: there no ground may be. As wide as the middle of its thick walls, they hide the edge.
     * Keywords: tunnel, hole, cut, floor, ground, points, mountain
     */
    fun tunnelPoints(): List<GroundPoint> {
        if (shortcut.kind != ShortcutKind.DARK_TUNNEL) return emptyList()
        return steps(shortcut.inDarkTunnel.run { start + TUNNEL_CUT_WITHIN..endInclusive - TUNNEL_CUT_WITHIN }, TUNNEL_CUT_EVERY).map { along ->
            GroundPoint(onWay(along, 0f), course.directionOn(sideWay, along, right = 0f, ahead = 1f), rise = 0f, half = TUNNEL_HALF + TUNNEL_SHELL / 2)
        }
    }

    // ── Drawing ──

    /**
     * All that somebody has to see to drive there, also on a slow device.
     * Keywords: draw, way, surface, bridge, tunnel, ramp, mesh
     */
    fun way(): MeshShape = meshShape {
        pieces.forEach { piece ->
            piece.zipWithNext().forEachIndexed { index, (from, to) -> surface(from, to, index) }
            piece.zipWithNext().forEach { (from, to) -> sides(from, to) }
        }
        jump?.let {
            gapEnd(pieces.first().last(), pieces.first()[pieces.first().size - 2])
            gapEnd(pieces.last().first(), pieces.last()[1])
        }
        if (isBridge) beams()
        if (shortcut.kind == ShortcutKind.DARK_TUNNEL) darkTunnel()
    }

    /**
     * What only stands beside the way.
     * Keywords: draw, trees, forest, beside, way
     */
    fun surroundings(random: Random): MeshShape = meshShape {
        val perSide = when (shortcut.kind) {
            ShortcutKind.FOREST -> 3
            ShortcutKind.GRAVEL -> 1
            else -> return@meshShape
        }
        for (along in steps(TREES_FROM..shortcut.length - TREES_FROM, TREES_EVERY)) for (isRight in listOf(false, true)) repeat(perSide) { tree(random, along, isRight) }
    }

    private fun MeshBuilder.tree(random: Random, along: Double, isRight: Boolean) {
        val at = (along + random.between(-1.2f, 1.2f)).coerceIn(0.0, shortcut.length)
        val edges = edgesAt(at)
        val out = random.between(1.4f, 6.5f)
        val foot = onWay(at, if (isRight) edges.endInclusive + out else edges.start - out, y = -0.5f) - origin
        standing(foot, turn = random.between(0f, 2 * PI.toFloat())) { spruce(random, random.between(8f, 14f)) }
    }

    private fun MeshBuilder.flat(from: Cut, to: Cut, left: Float, right: Float, color: Color, lift: Float = 0f) {
        val up = Point3(0f, lift, 0f)
        quad(from.at(left) + up, from.at(right) + up, to.at(right) + up, to.at(left) + up, color, Finish.DULL.mark)
    }

    private fun MeshBuilder.surface(from: Cut, to: Cut, index: Int) {
        val isRamp = jump != null && to.along != null && to.along > jump.rampFrom && to.along <= jump.from
        when {
            isRamp -> flat(from, to, 0f, 1f, if (jump.from - (from.along ?: 0.0) < 0.9) RampEdge else if (index % 2 == 0) Plank else DarkPlank)
            isBridge && from.along != null -> {
                flat(from, to, 0f, 1f, if (index % 2 == 0) Plank else DarkPlank)
                flat(from, to, 0f, 0.05f, PlankEdge, lift = 0.015f)
                flat(from, to, 0.95f, 1f, PlankEdge, lift = 0.015f)
            }
            else -> withRuts(from, to)
        }
    }

    private fun MeshBuilder.withRuts(from: Cut, to: Cut) {
        val (usual, rut) = when (shortcut.kind) {
            ShortcutKind.FOREST -> Dirt to DirtRut
            ShortcutKind.DARK_TUNNEL -> (if (from.along != null && from.along in shortcut.inDarkTunnel) TunnelFloor else Gravel).let { it to it }
            else -> Gravel to GravelRut
        }
        for ((number, part) in Ruts.zipWithNext().withIndex()) flat(from, to, part.first, part.second, if (number % 2 == 1) rut else usual)
    }

    /** Down into the ground, so that nobody looks under the way. */
    private fun MeshBuilder.sides(from: Cut, to: Cut) {
        val down = Point3(0f, if (isBridge && from.along != null) -BRIDGE_THICK else -THICK, 0f)
        val color = if (isBridge) Beam else Bank
        quad(from.right, from.right + down, to.right + down, to.right, color, Finish.DULL.mark)
        quad(from.left + down, from.left, to.left, to.left + down, color, Finish.DULL.mark)
    }

    /** Where the way breaks off at [end], [before] is a bit further inside of it. */
    private fun MeshBuilder.gapEnd(end: Cut, before: Cut) {
        val down = Point3(0f, if (isBridge) -BRIDGE_THICK else -HOLE_DEPTH, 0f)
        facing(listOf(end.left, end.right, end.right + down, end.left + down), List(4) { if (isBridge) Beam else Bank }, towards = end.left + (end.left - before.left) * 5f, Finish.DULL)
    }

    /** What carries the bridge, down into the gorge. */
    private fun MeshBuilder.beams() = steps(BEAMS_FROM..shortcut.length - BEAMS_FROM, BEAMS_EVERY).filter { jump == null || it < jump.from - 0.5 || it > jump.to + 0.5 }.forEach { along ->
        val edges = edgesAt(along)
        val feet = listOf(edges.start + 0.5f, edges.endInclusive - 0.5f)
        val tops = feet.map { onWay(along, it, -BRIDGE_THICK) - origin }
        tops.zip(feet).forEach { (top, foot) -> tube(onWay(along, foot * 1.7f, -GORGE_DEPTH - 1f) - origin, top, 0.24f, 0.18f, Beam, sides = 6) }
        tube(tops.first(), tops.last(), 0.16f, 0.16f, Beam, sides = 6)
    }

    // ── Dark tunnel ──

    private fun MeshBuilder.darkTunnel() {
        val range = shortcut.inDarkTunnel
        steps(range, STEP_ON_WAY).zipWithNext().forEach { (from, to) ->
            val middle = onWay((from + to) / 2, 0f, 2f) - origin
            for ((one, next) in WholeTunnel.zipWithNext()) {
                val corners = listOf(from to one, from to next, to to next, to to one)
                facing(corners.map { (along, spot) -> inTunnel(along, spot) }, corners.map { (along, _) -> lerp(TunnelWall, Daylight, dayAt(along)) }, towards = middle, Finish.INSIDE)
            }
            shell(from, to)
        }
        for (end in listOf(range.start, range.endInclusive)) portal(end, outwards = if (end == range.start) -1 else 1)
        steps(range.start + 2..range.endInclusive - 2, REFLECTOR_EVERY).forEach { along ->
            for (aside in listOf(-1f, 1f)) reflector(along, aside)
        }
    }

    private fun inTunnel(along: Double, spot: Pair<Float, Float>): Point3 = onWay(along, spot.first, spot.second) - origin

    /** From 0 to 1, only right at both ends. There are no lamps, only the own headlights. */
    private fun dayAt(along: Double): Float = 0.7f * exp(-shortcut.inDarkTunnel.let { minOf(along - it.start, it.endInclusive - along) } / DAY_REACHES).toFloat()

    /** What is seen of the tunnel from outside, where the mountain does not cover it yet. */
    private fun MeshBuilder.shell(from: Double, to: Double) {
        val half = TUNNEL_HALF + TUNNEL_SHELL
        val outline = listOf(-half to -THICK, -half to TUNNEL_SHELL_HEIGHT, half to TUNNEL_SHELL_HEIGHT, half to -THICK)
        for ((one, next) in outline.zipWithNext()) {
            val outside = onWay((from + to) / 2, (one.first + next.first) * 2, if (one.second == next.second) 20f else 1f) - origin
            facing(listOf(from to one, from to next, to to next, to to one).map { (along, spot) -> inTunnel(along, spot) }, List(4) { Concrete }, outside, Finish.DULL)
        }
    }

    /** The front around the hole. [outwards]: -1 at the beginning of the way, 1 at its end. */
    private fun MeshBuilder.portal(along: Double, outwards: Int) {
        val viewer = onWay(along + outwards * 4.0, 0f, 2f) - origin
        val half = TUNNEL_HALF + TUNNEL_SHELL
        fun edgeOf(spot: Pair<Float, Float>): Pair<Float, Float> =
            if (spot.second <= WALL_HEIGHT) (if (spot.first < 0) -half else half) to spot.second * TUNNEL_SHELL_HEIGHT / WALL_HEIGHT else spot.first * half / TUNNEL_HALF to TUNNEL_SHELL_HEIGHT
        for ((one, next) in WholeTunnel.zipWithNext()) {
            facing(listOf(one, next, edgeOf(next), edgeOf(one)).map { inTunnel(along, it) }, List(4) { PortalRock }, viewer, Finish.DULL)
        }
    }

    private fun MeshBuilder.reflector(along: Double, aside: Float) {
        val x = aside * (TUNNEL_HALF - 0.03f)
        val corners = listOf(along - 0.12 to 0.7f, along - 0.12 to 0.95f, along + 0.12 to 0.95f, along + 0.12 to 0.7f).map { (at, height) -> onWay(at, x, height) - origin }
        facing(corners, List(4) { Reflector }, towards = onWay(along, 0f, 0.8f) - origin, Finish.REAR_LIGHT)
    }

    private companion object {
        /** In meters along the way from both ends, near a road the ground stays as it is. */
        const val GORGE_FROM = 14.0
        const val GORGE_DEPTH = 13f
        const val HOLE_DEPTH = 5f
        const val HILL_FROM = 9.0
        const val HILL_HEIGHT = 9f
        const val BEAMS_FROM = 9.0
        const val BEAMS_EVERY = 4.5
        const val TREES_FROM = 9.0
        const val TREES_EVERY = 3.0

        /** Of the straight part of [WholeTunnel]. */
        const val WALL_HEIGHT = 2.6f

        /** As shares of the width, every second part is a rut. */
        val Ruts = listOf(0f, 0.2f, 0.36f, 0.64f, 0.8f, 1f)
    }
}
