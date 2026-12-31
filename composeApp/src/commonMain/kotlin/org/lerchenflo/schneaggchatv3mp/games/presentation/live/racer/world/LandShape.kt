package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.world

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.Field
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.MapSpot
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.Obstacle
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.ObstacleKind
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.chosenFrom
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.ENTRY_WIDTH
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.LAND_CELL
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.LAND_ENDS
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.LAND_TILE
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.RacerCourse
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.RacerLand
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.RacerRoad
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.RoadCurves
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.Shortcut
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.ShortcutKind
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.Surface
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.railX
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.scenery.appleTree
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.scenery.between
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.scenery.farSpruce
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.scenery.farmTractor
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.scenery.house
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.scenery.leafTree
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.scenery.poplar
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.scenery.spruce
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Finish
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.MeshBuilder
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.MeshShape
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Point3
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.meshShape
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.shareBetween
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

private const val CELLS = LAND_TILE / LAND_CELL

/** Around a tunnel a cell is cut into so many parts in both directions, so that only those inside of it are missing. Under the dirt track it is so many. */
private const val PARTS_AT_TUNNEL = 8
private const val PARTS_AT_TRACK = 3

/** From the edge of the road, in meters: there the track can be. */
private val TrackWithin = 6.0..27.0

private const val TUNNEL_POINT_EVERY = 0.5
private const val TUNNEL_CUT_WITHIN = 0.35

/** Closer to the road than this a tree is drawn with all its branches. */
private const val NEAR_TREE = 34.0
private const val TREE_INTO_GROUND = 0.3f

/** On a pass the land falls away where it ends, so many meters outwards and down. Else one would see it from below from a lower leg, and trees that stand on nothing. */
private const val RIM_OUTWARDS = 60f
private const val RIM_DROP = 160f

private const val HIGH_FROM = 40f
private const val HIGH_FULL = 260f
private const val SNOW_FROM = 330f
private const val SNOW_FULL = 520f
private const val ROCK_FROM_STEEPNESS = 0.75f
private const val ONLY_ROCK_FROM_STEEPNESS = 1.35f
private val Meadow = Color(0xFF667650)
private val HighMeadow = Color(0xFF868A5E)
private val Rock = Color(0xFF8B8880)
private val Snow = Color(0xFFE9EEF2)
private val Track = Color(0xFF6E5A42)
internal val Wood = Color(0xFF7A6247)
private val Field.color: Color
    get() = when (this) {
        Field.WHEAT -> Color(0xFFB7A45A)
        Field.PLOUGHED -> Color(0xFF7D6548)
        Field.RAPE -> Color(0xFFC4B53C)
    }

/** Some tiles have a herd of cows on a flat meadow, all of them within so many meters. Closer to the road or to something that stands there than this there is none. */
private const val HERDS_IN_PERCENT = 35
private const val HERD_WITHIN = 15f
private val HerdSize = 3..7
private const val COW_FROM_ROAD = 12.0
private const val COW_FROM_OTHERS = 3.0
private const val COW_FROM_HOUSE = 11.0
private const val STEEPEST_WITH_COWS = 0.16

/** Trees so close to a house are fruit trees, in meters. */
private const val ORCHARD_WITHIN = 34.0
private const val POPLARS = 0.12f
private val OrchardLeaves = listOf(Color(0xFF55703A), Color(0xFF627C42), Color(0xFF4B6636))

/** After so many times [LAND_TILE] meters to the [east] and to the [north]. */
internal data class LandTile(val east: Int, val north: Int) {
    /** Its corner to the south and west, in the world of the picture. */
    val origin: Point3 get() = Point3((east * LAND_TILE).toFloat(), 0f, -(north * LAND_TILE).toFloat())
}

/**
 * The shapes of the land around a [road] with its [ways], tile by tile. All of it has exactly the height that [RacerLand] gives a car. Works away from the main thread.
 * [hasFence]: one can drive on it, up to a fence.
 */
internal class LandShape(private val road: RacerRoad, ways: List<Shortcut>, lanes: Int, hasLot: Boolean = false, private val hasFence: Boolean = false) {
    /** Of a [LandTile], seen from its [LandTile.origin]. [things]: what is no part of it, in the world. */
    class Shapes(val ground: MeshShape, val trees: MeshShape, val things: List<FieldThing>)

    /** On the floor of a tunnel. [half] its width, [height] from the floor to the roof. */
    private class TunnelPoint(val at: Point3, val aheadEast: Float, val aheadNorth: Float, val half: Float, val height: Float)

    private val land = RacerLand(road, ways, railX(lanes), hasLot)
    private val course = RacerCourse(road)
    private val hasTrack = road.curves != RoadCurves.EXTREME
    private val tunnels: Map<LandTile, List<TunnelPoint>> = ways.flatMap(::tunnelPoints).flatMap { point ->
        // Also the tiles next to it, a tunnel is wider than its middle
        listOf(-point.half, point.half).flatMap { a -> listOf(-point.half, point.half).map { b -> tileOf(point.at.x + a, -point.at.z + b) } }.distinct().map { it to point }
    }.groupBy({ it.first }, { it.second })

    private fun tileOf(east: Float, north: Float) = LandTile(floor(east / LAND_TILE).toInt(), floor(north / LAND_TILE).toInt())

    private fun tunnelPoints(way: Shortcut): List<TunnelPoint> {
        val range = way.tunnel ?: return emptyList()
        val isDark = way.kind == ShortcutKind.DARK_TUNNEL
        return generateSequence(range.start + TUNNEL_CUT_WITHIN) { it + TUNNEL_POINT_EVERY }.takeWhile { it < range.endInclusive - TUNNEL_CUT_WITHIN }.map { along ->
            course.goAlongWay(way, along)
            TunnelPoint(
                Point3(course.east.toFloat(), course.height.toFloat(), -course.north.toFloat()), course.aheadEast.toFloat(), course.aheadNorth.toFloat(),
                half = if (isDark) DARK_TUNNEL_HALF else (ENTRY_WIDTH / 2).toFloat() + 0.4f, height = if (isDark) TUNNEL_HEIGHT else WIDE_TUNNEL_HEIGHT,
            )
        }.toList()
    }

    /**
     * Works out one [tile], null where there is no land.
     * Keywords: tile, land, ground, trees, mesh, build
     */
    fun shapesOf(tile: LandTile): Shapes? {
        val ground = meshShape { ground(tile) }
        return if (ground.cornerCount == 0) null else Shapes(ground, meshShape {
            trees(tile)
            if (hasFence) fence(tile)
        }, hay(tile) + herd(tile))
    }

    // ── Ground ──

    private fun MeshBuilder.ground(tile: LandTile) {
        val column = tile.east * CELLS
        val row = tile.north * CELLS
        fun isInside(cell: Pair<Int, Int>): Boolean = listOf(0 to 0, 1 to 0, 1 to 1, 0 to 1).all { (a, b) -> land.corner(column + cell.first + a, row + cell.second + b).fromRoad < LAND_ENDS }
        val cells = (0 until CELLS).flatMap { a -> (0 until CELLS).map { b -> a to b } }.filterTo(HashSet(), ::isInside)
        if (cells.isEmpty()) return
        val points = tunnels[tile].orEmpty()
        val atTunnel = cells.filterTo(HashSet()) { (a, b) -> points.any { it.touches(tile, a, b) } }
        val atTrack = if (hasTrack) cells.filterTo(HashSet()) { cell -> cell !in atTunnel && land.corner(column + cell.first, row + cell.second).fromRoad in TrackWithin } else emptySet()
        val colors = HashMap<Point3, Color>()
        val corners = List(CELLS + 1) { b ->
            List(CELLS + 1) { a -> cornerAt(tile, a.toDouble() * LAND_CELL, b.toDouble() * LAND_CELL).also { colors[it] = colorOf(column + a, row + b) } }
        }
        skin(CELLS + 1, CELLS + 1, glow = Finish.GRASS.mark, isLeftOut = { a, b -> (a to b).let { it !in cells || it in atTunnel || it in atTrack } }, color = colors::getValue) { a, b -> corners[b][a] }
        for ((a, b) in atTrack) finely(tile, a, b, PARTS_AT_TRACK)
        for ((a, b) in atTunnel) aroundTunnel(tile, a, b, points)
        if (road.curves == RoadCurves.EXTREME) for ((a, b) in cells) Around.indices.forEach { side ->
            val (east, north) = Beside[side]
            if (!isInside(a + east to b + north)) rim(tile, from = Around[side].let { a + it.first to b + it.second }, to = Around[(side + 1) % Around.size].let { a + it.first to b + it.second })
        }
    }

    /**
     * The slope below the edge of the land between two corners of a cell, [from] and [to] counterclockwise around it.
     * Keywords: edge, rim, end, land, slope, cliff, pass, below
     */
    private fun MeshBuilder.rim(tile: LandTile, from: Pair<Int, Int>, to: Pair<Int, Int>) {
        fun top(corner: Pair<Int, Int>) = cornerAt(tile, corner.first.toDouble() * LAND_CELL, corner.second.toDouble() * LAND_CELL)
        fun foot(corner: Pair<Int, Int>) = top(corner) + awayFromRoad(tile.east * CELLS + corner.first, tile.north * CELLS + corner.second) * RIM_OUTWARDS - Point3(0f, RIM_DROP, 0f)
        quad(top(to), top(from), foot(from), foot(to), Rock, Finish.GRASS.mark)
    }

    /**
     * The direction straight away from the nearest road at a corner of the ground, 1 long. The same for every tile that has this corner, so there is no gap between two.
     * Keywords: direction, away, road, outwards, edge, gradient
     */
    private fun awayFromRoad(column: Int, row: Int): Point3 {
        // Farther away it is endless
        fun fromRoad(a: Int, b: Int) = land.corner(column + a, row + b).fromRoad.coerceAtMost(LAND_ENDS + LAND_CELL)
        val outwards = Point3((fromRoad(1, 0) - fromRoad(-1, 0)).toFloat(), 0f, -(fromRoad(0, 1) - fromRoad(0, -1)).toFloat())
        return if (outwards.length > 0f) outwards.normalized() else Point3.Zero
    }

    /** [east] and [north] in meters from the origin of the [tile]. */
    private fun cornerAt(tile: LandTile, east: Double, north: Double): Point3 =
        Point3(east.toFloat(), land.heightAt(tile.east * LAND_TILE + east, tile.north * LAND_TILE + north).toFloat(), -north.toFloat())

    /**
     * A cell with more corners, so that the edge of the dirt track is seen.
     * Keywords: cell, fine, track, dirt, ground, split
     */
    private fun MeshBuilder.finely(tile: LandTile, column: Int, row: Int, parts: Int) {
        val step = LAND_CELL.toDouble() / parts
        val around = land.corner(tile.east * CELLS + column, tile.north * CELLS + row).place
        val meadow = colorOf(tile.east * CELLS + column, tile.north * CELLS + row)
        val colors = HashMap<Point3, Color>()
        val corners = List(parts + 1) { b ->
            List(parts + 1) { a ->
                val east = column * LAND_CELL + a * step
                val north = row * LAND_CELL + b * step
                val spot = course.toRoad(tile.east * LAND_TILE + east, tile.north * LAND_TILE + north, around)
                cornerAt(tile, east, north).also { colors[it] = if (land.surfaceAt(spot.place, spot.x) == Surface.DIRT) Track else meadow }
            }
        }
        skin(parts + 1, parts + 1, glow = Finish.GRASS.mark, color = colors::getValue) { a, b -> corners[b][a] }
    }

    /**
     * A cell of the ground without what is inside of a tunnel, else the slope would close the tunnel where it rises over it.
     * Keywords: tunnel, hole, cut, ground, cell, opening
     */
    private fun MeshBuilder.aroundTunnel(tile: LandTile, column: Int, row: Int, points: List<TunnelPoint>) {
        val step = LAND_CELL.toDouble() / PARTS_AT_TUNNEL
        val color = colorOf(tile.east * CELLS + column, tile.north * CELLS + row)
        fun spot(a: Int, b: Int) = cornerAt(tile, column * LAND_CELL + a * step, row * LAND_CELL + b * step)
        for (b in 0 until PARTS_AT_TUNNEL) for (a in 0 until PARTS_AT_TUNNEL) {
            val part = listOf(spot(a, b), spot(a + 1, b), spot(a + 1, b + 1), spot(a, b + 1))
            if (points.none { it.isAround(part, tile.origin) }) quad(part[0], part[1], part[2], part[3], color, Finish.GRASS.mark)
        }
    }

    /** Whether some of a cell may be inside of the tunnel at this point. */
    private fun TunnelPoint.touches(tile: LandTile, column: Int, row: Int): Boolean {
        val east = tile.east * LAND_TILE + (column + 0.5f) * LAND_CELL
        val north = tile.north * LAND_TILE + (row + 0.5f) * LAND_CELL
        return abs(east - at.x) <= half + LAND_CELL && abs(north + at.z) <= half + LAND_CELL
    }

    /**
     * Whether the middle of a small [part] of the ground is inside of the tunnel at this point.
     * Keywords: tunnel, inside, part, ground, hole
     */
    private fun TunnelPoint.isAround(part: List<Point3>, origin: Point3): Boolean {
        val middle = (part[0] + part[2]) * 0.5f + origin
        val east = middle.x - at.x
        val north = at.z - middle.z
        return abs(east * aheadEast + north * aheadNorth) <= TUNNEL_CUT_WITHIN && abs(east * aheadNorth - north * aheadEast) <= half && part.maxOf { it.y } > at.y && part.minOf { it.y } < at.y + height
    }

    private fun colorOf(column: Int, row: Int): Color {
        fun height(a: Int, b: Int) = land.corner(column + a, row + b).height
        val steepness = (hypot(height(1, 0) - height(-1, 0), height(0, 1) - height(0, -1)) / (2 * LAND_CELL)).toFloat()
        val high = height(0, 0).toFloat()
        val grass = land.fieldAt(column, row)?.color ?: lerp(Meadow, HighMeadow, shareBetween(high + 25f * sin(column * 0.11f) * sin(row * 0.09f), HIGH_FROM, HIGH_FULL))
        val uneven = steepness + 0.12f * sin((column + row * CELLS) * 1.9f)
        val rocky = shareBetween(uneven, ROCK_FROM_STEEPNESS, ONLY_ROCK_FROM_STEEPNESS)
        return lerp(lerp(grass, Rock, rocky), Snow, shareBetween(high + 30f * sin((column + row * CELLS) * 0.7f), SNOW_FROM, SNOW_FULL) * (1f - 0.7f * rocky))
    }

    // ── Trees, houses, hay and cows ──

    private fun MeshBuilder.trees(tile: LandTile) {
        val standing = land.treesOn(tile.east, tile.north)
        val house = standing.find { it.kind == ObstacleKind.HOUSE }
        standing.filterNot { it.kind.isHay }.forEach { thing -> standing(tile, thing, isInOrchard = house != null && hypot(thing.x - house.x, thing.place - house.place) < ORCHARD_WITHIN) }
    }

    /**
     * A tree, a house or a tractor on a [tile]. [isInOrchard]: close to a house.
     * Keywords: tree, house, tractor, land, tile, mesh, orchard
     */
    private fun MeshBuilder.standing(tile: LandTile, tree: Obstacle, isInOrchard: Boolean) {
        val random = Random(tree.id)
        val east = tree.x - tile.east * LAND_TILE
        val north = tree.place - tile.north * LAND_TILE
        val isNear = land.corner(floor(tree.x / LAND_CELL).toInt(), floor(tree.place / LAND_CELL).toInt()).fromRoad < NEAR_TREE
        // Straight beside the road, as the box that one runs into
        if (tree.kind == ObstacleKind.HOUSE) return standing(cornerAt(tile, east, north), turn = frontToRoad(tree)) { house(RacerStyle, FarmHouses.random(random)) }
        if (tree.kind == ObstacleKind.TRACTOR) return standing(cornerAt(tile, east, north), turn = -roadHeadingAt(tree)) { farmTractor(RacerStyle) }
        standing(cornerAt(tile, east, north) - Point3(0f, TREE_INTO_GROUND, 0f), turn = random.between(0f, 2 * PI.toFloat())) {
            when {
                isInOrchard -> appleTree(RacerStyle, random, OrchardLeaves.random(random))
                !isNear -> farSpruce(random, random.between(8f, 15f))
                random.nextFloat() < LEAF_TREES -> leafTree(random, random.between(6f, 11f), isNear = false)
                random.nextFloat() < POPLARS -> standing(Point3.Zero, size = random.between(1.1f, 1.6f)) { poplar(RacerStyle, OrchardLeaves.random(random)) }
                else -> spruce(random, random.between(8f, 15f))
            }
        }
    }

    /**
     * The bales and the cart of hay on a [tile].
     * Keywords: hay, bales, cart, tile, land, field
     */
    private fun hay(tile: LandTile): List<FieldThing> = land.treesOn(tile.east, tile.north).filter { it.kind.isHay }.map { hay ->
        val isCart = hay.kind == ObstacleKind.HAY_CART
        FieldThing(if (isCart) FieldKind.HAY_CART else FieldKind.HAY, hay.id, inWorld(hay.x, hay.place), turn = if (isCart) -roadHeadingAt(hay) else Random(hay.id).between(0f, 2 * PI.toFloat()))
    }

    /**
     * The cows on a [tile]. They are only in the picture, so no rule knows them.
     * Keywords: cows, herd, meadow, animals, tile, land
     */
    private fun herd(tile: LandTile): List<FieldThing> {
        val random = Random(chosenFrom(road.seed, tile.east * 100_003L + tile.north, Int.MAX_VALUE))
        if (random.nextInt(100) >= HERDS_IN_PERCENT) return emptyList()
        val standing = land.treesOn(tile.east, tile.north)
        val east = (tile.east + random.nextDouble()) * LAND_TILE
        val north = (tile.north + random.nextDouble()) * LAND_TILE
        return List(random.nextInt(HerdSize.first, HerdSize.last + 1)) { number ->
            val x = east + random.between(-HERD_WITHIN, HERD_WITHIN)
            val place = north + random.between(-HERD_WITHIN, HERD_WITHIN)
            val turn = random.between(0f, 2 * PI.toFloat())
            val isFree = standing.none { hypot(it.x - x, it.place - place) < if (it.kind == ObstacleKind.HOUSE) COW_FROM_HOUSE else COW_FROM_OTHERS }
            if (!isFree || !land.hasRoomFor(x, place, COW_FROM_ROAD, STEEPEST_WITH_COWS) || land.fieldAt(floor(x / LAND_CELL).toInt(), floor(place / LAND_CELL).toInt()) != null) return@List null
            val spot = MapSpot(x, place)
            FieldThing(FieldKind.COW, number, inWorld(x, place), turn, riseEast = land.slopeTowards(spot, heading = PI / 2).toFloat(), riseSouth = -land.slopeTowards(spot, heading = 0.0).toFloat())
        }.filterNotNull()
    }

    /** On the ground after so many meters to the [east] and to the [north], in the world of the picture. */
    private fun inWorld(east: Double, north: Double) = Point3(east.toFloat(), land.heightAt(east, north).toFloat(), -north.toFloat())

    /**
     * How far a [house] is turned so that its front looks at the road, in radians.
     * Keywords: house, front, road, turn, face
     */
    private fun frontToRoad(house: Obstacle): Float {
        val heading = roadHeadingAt(house)
        val side = course.toRoad(house.x, house.place, around = placeNear(house)).x
        return (if (side > 0) -PI.toFloat() else PI.toFloat()) / 2 - heading
    }

    private fun placeNear(thing: Obstacle): Double = land.corner(floor(thing.x / LAND_CELL).toInt(), floor(thing.place / LAND_CELL).toInt()).place

    /**
     * The direction of the road next to a [house] or something else on the land, in radians to the right of the north.
     * Keywords: house, road, heading, direction, turn
     */
    private fun roadHeadingAt(house: Obstacle): Float {
        course.toRoad(house.x, house.place, around = placeNear(house))
        return course.heading.toFloat()
    }

    // ── Fence ──

    /**
     * The wooden fence where nobody gets any further, through every cell that it crosses. A way that leads through it stays free, but behind the start it goes on across the road.
     * Keywords: fence, wood, border, edge, land, end
     */
    private fun MeshBuilder.fence(tile: LandTile) {
        for (b in 0 until CELLS) for (a in 0 until CELLS) {
            val ends = Around.map { (east, north) -> a + east to b + north }
            val corners = ends.map { (east, north) -> land.corner(tile.east * CELLS + east, tile.north * CELLS + north) }
            if (corners.any { it.fromRoad < FENCE_FROM_ROAD && it.place >= 0 || abs(it.toFence) > 3 * LAND_CELL }) continue
            val crossed = ends.indices.mapNotNull { index ->
                val next = (index + 1) % ends.size
                val from = corners[index].toFence
                val to = corners[next].toFence
                if (from > 0 == to > 0) return@mapNotNull null
                val share = from / (from - to)
                cornerAt(tile, mix(ends[index].first, ends[next].first, share), mix(ends[index].second, ends[next].second, share))
            }
            if (crossed.size == 2) fenceBetween(crossed[0], crossed[1])
        }
    }

    /** In meters, from the corners of the cells [from] and [to]. */
    private fun mix(from: Int, to: Int, share: Double): Double = (from + (to - from) * share) * LAND_CELL

    private companion object {
        /** The corners of a cell, one after the other around it. */
        val Around = listOf(0 to 0, 1 to 0, 1 to 1, 0 to 1)

        /** The cell next to each side of a cell, the side begins at the same corner in [Around]. */
        val Beside = listOf(0 to -1, 1 to 0, 0 to 1, -1 to 0)

        /** Closer to a road or a way than this there is none, in meters. */
        const val FENCE_FROM_ROAD = 3.0
        const val LEAF_TREES = 0.3f
        const val DARK_TUNNEL_HALF = 3.2f
        const val WIDE_TUNNEL_HEIGHT = 6.2f
    }
}

private const val FENCE_HIGH = 1.3f

/**
 * A post and two bars to where the next one stands.
 * Keywords: fence, post, bars, wood, mesh
 */
internal fun MeshBuilder.fenceBetween(from: Point3, to: Point3) {
    box(from - Point3(0f, TREE_INTO_GROUND, 0f), 0.16f, FENCE_HIGH + TREE_INTO_GROUND, 0.16f, Wood)
    if ((to - from).length < 0.1f) return
    for (height in listOf(FENCE_HIGH * 0.5f, FENCE_HIGH * 0.88f)) tube(from + Point3(0f, height, 0f), to + Point3(0f, height, 0f), 0.06f, 0.06f, Wood, sides = 4)
}
