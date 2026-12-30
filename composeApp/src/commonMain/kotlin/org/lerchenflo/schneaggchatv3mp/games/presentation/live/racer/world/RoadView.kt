package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.world

import io.github.erkko68.filament.MaterialInstance
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.LOT_LENGTH
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.MOST_LANES
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.NORMAL_LANES
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.RacerShortcuts
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.STRAIGHT_ROAD
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.COURSE_PIECE
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.LastingMeshes
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.LightColor
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.LitThings
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.MeshShape
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.RunnerStage
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.StageMesh
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.StageThing
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.VehicleLights
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.switchLights
import kotlin.math.floor

private const val PIECES = 7
private const val PIECES_NEAR = 1
private const val PIECES_FAR = 3

/** On a mountain pass one also sees the legs below and above. */
private const val PASS_PIECES = 17
private const val PASS_PIECES_BEHIND = 8

/** What comes one after the other, places in [RoadMeshes.pieces]. After the last one it begins again. */
private val Journey = listOf(0, 1, 2, 4, 3, 5, 5, 2, 0, 1, 0, 3, 2, 1)

internal class RoadShapes(lanes: Int, hasRails: Boolean) {
    val pieces: List<MeshShape> =
        listOf(Countryside.WOODS, Countryside.WOODS, Countryside.FIELDS, Countryside.FIELDS, Countryside.BRIDGE, Countryside.VILLAGE)
            .map { roadPiece(it, lanes, hasRails) }
    val detours: Map<DetourLook, MeshShape> = DetourLooks
        .associateWith { detourPiece(it.piece, it.side.toFloat(), lanes, hasRails = hasRails) }
    val plain = plainRoad(lanes, hasRails)
    val passPiece: MeshShape = passPiece(lanes, hasRails = hasRails)
    val finish: MeshShape = finishGate(lanes)
}

/** The same road for slow devices, with less beside it than [RoadShapes] has. */
internal class PlainRoad<Shape>(val piece: Shape, val detours: Map<DetourLook, Shape>) {
    /**
     * With other shapes, for example the uploaded ones.
     * Keywords: map, convert, upload, mesh, shape
     */
    fun <Other> map(change: (Shape) -> Other) = PlainRoad(change(piece), detours.mapValues { change(it.value) })
}

/**
 * Works out the shapes with nothing but the rails beside the road, or not even those.
 * Keywords: road, plain, build, shapes, surroundings
 */
private fun plainRoad(lanes: Int, hasRails: Boolean): PlainRoad<MeshShape> = PlainRoad(
    piece = plainRoadPiece(lanes, hasRails),
    detours = DetourLooks.associateWith { detourPiece(it.piece, it.side.toFloat(), lanes, hasPosts = false, hasRails) },
)

private val DetourLooks = DetourPiece.entries.flatMap { piece -> listOf(-1, 1).map { DetourLook(piece, it) } }

/** [side]: of the shortcut. */
internal data class DetourLook(val piece: DetourPiece, val side: Int)

internal class RoadMeshes(
    val pieces: List<StageMesh>,
    val detours: Map<DetourLook, StageMesh>,
    val plain: PlainRoad<StageMesh>,
    val passPiece: StageMesh,
    val finish: StageMesh,
)

private fun lastingRoads(hasRails: Boolean) = (1..MOST_LANES).map { lanes ->
    LastingMeshes(build = { RoadShapes(lanes, hasRails) }, upload = { shapes, uploadOne ->
        RoadMeshes(
            pieces = shapes.pieces.map(uploadOne),
            detours = shapes.detours.mapValues { uploadOne(it.value) },
            plain = shapes.plain.map(uploadOne),
            passPiece = uploadOne(shapes.passPiece),
            finish = uploadOne(shapes.finish),
        )
    })
}

private val RoadsWithRails = lastingRoads(hasRails = true)
private val OpenRoads = lastingRoads(hasRails = false)

/**
 * With this many [lanes] for each direction. Without [hasRails] one drives off the road there, so no rail is seen either.
 * Keywords: road, meshes, lanes, rails, open, lasting
 */
internal fun lastingRoad(lanes: Int, hasRails: Boolean = true) = (if (hasRails) RoadsWithRails else OpenRoads)[lanes - 1]

/**
 * Where the rails of the piece of a pass with this [number] are open: a way leaves the road there or comes back.
 * Keywords: rail, gap, pass, shortcut, piece, open
 */
internal fun RacerShortcuts.railGapsIn(number: Int): List<RailGap> {
    val start = number * PIECE_LENGTH.toDouble()
    return all.filter { it.kind.isOnPass }.flatMap { way -> listOf(way.from..way.leaves, way.joins..way.to).map { way.side to it } }
        .filter { (_, gap) -> gap.start < start + PIECE_LENGTH && gap.endInclusive > start }
        .map { (side, gap) -> RailGap(side, (gap.start - start).toFloat().coerceAtLeast(0f)..(gap.endInclusive - start).toFloat().coerceAtMost(PIECE_LENGTH)) }
}

/** A few pieces of the road that are always put down again further ahead. */
internal class RoadView(
    private val stage: RunnerStage,
    seed: Long,
    finish: Double?,
    private val daytime: Daytime,
    private val lanes: Int = NORMAL_LANES,
    private val shortcuts: RacerShortcuts = RacerShortcuts(STRAIGHT_ROAD, lanes),
    private val isPass: Boolean = false,
    private val isDirtAt: (Double) -> Boolean = { false },
    private val hasLot: Boolean = false,
    private val hasRails: Boolean = true,
) {
    /** Every one has its own paint, that is what knows how it bends. */
    private class Piece(val thing: StageThing, val paint: MaterialInstance)

    private val meshes = stage.meshes(lastingRoad(lanes, hasRails))
    private val count = if (isPass) PASS_PIECES else PIECES
    private val pieces = List(count) { createPaint().let { Piece(stage.add(meshes.pieces[0], it, litAs = LitThings.ROAD), it) } }
    private val numbers = arrayOfNulls<Int>(count)
    private var surroundings = Surroundings.EVERYTHING
    private val lotPieces = (LOT_LENGTH / PIECE_LENGTH).toInt()

    /** From the road to its far end. */
    private val lot by lazy { List(lotPieces) { stage.mesh(lotPiece(lanes, hasFence = hasRails, isAtRoad = it == 0, isAtEnd = it == lotPieces - 1)) } }
    private val cover by lazy { stage.mesh(dirtCover(lanes)) }

    /** Over the pieces that are dirt track, made when the first one is. */
    private val covers = arrayOfNulls<Piece>(count)
    private val sign by lazy { stage.mesh(dirtSign(lanes)) }

    /** Where a dirt stretch begins. */
    private val signs = arrayOfNulls<Piece>(count)

    /** The pieces of a pass with an open rail, by their number. */
    private val openPieces = HashMap<Int, StageMesh>()
    private val journeyFrom = seed.mod(Journey.size)

    init {
        if (finish != null) stage.add(meshes.finish, createPaint(), litAs = LitThings.ROAD).apply {
            moveTo(0f, 0f, toWorldZ(finish))
            isShown = true
        }
    }

    /** The windows of the houses shine like headlights. */
    private fun createPaint() = stage.createLacquer(LightColor(1f, 1f, 1f)).apply { switchLights(VehicleLights.Off.copy(front = daytime.windows)) }

    /**
     * Lays the road down around [place], in the directions of the [reach].
     * Keywords: road, pieces, lay, show, place, visible
     */
    fun show(place: Double, reach: ViewReach) {
        val seen = if (isPass) piecesOnPass(place) else piecesAround(place, reach)
        if (surroundings != stage.quality.surroundings) numbers.fill(null)
        surroundings = stage.quality.surroundings
        for (number in seen) {
            val index = number.mod(count)
            if (numbers[index] == number) continue
            numbers[index] = number
            pieces[index].layDown(number)
            if (isDirt(number)) coverOf(index).layDown(number, cover)
            if (beginsDirt(number)) signOf(index).layDown(number, sign)
        }
        pieces.forEachIndexed { index, piece ->
            val number = numbers[index]
            piece.thing.isShown = number != null && number in seen
            covers[index]?.thing?.isShown = piece.thing.isShown && number != null && isDirt(number)
            signs[index]?.thing?.isShown = piece.thing.isShown && number != null && beginsDirt(number)
        }
    }

    private fun piecesOnPass(place: Double): IntRange = (pieceAt(place) - PASS_PIECES_BEHIND).let { it until it + PASS_PIECES }

    private fun piecesAround(place: Double, reach: ViewReach): IntRange =
        pieceAt(place).let { it - (if (reach == ViewReach.AHEAD) PIECES_NEAR else PIECES_FAR)..it + if (reach == ViewReach.BACK) PIECES_NEAR else PIECES_FAR }

    /** Below 0 it is behind the start. */
    private fun pieceAt(place: Double): Int = floor(place / PIECE_LENGTH).toInt()

    /** A detour begins with a piece of the road, and ends a few meters after one. */
    private fun detourAt(number: Int): DetourLook? {
        val shortcut = shortcuts.at((number + 0.5) * COURSE_PIECE) ?: return null
        val first = (shortcut.from / COURSE_PIECE).toInt()
        val last = (shortcut.to / COURSE_PIECE).toInt() - 1
        return DetourLook(if (number == first) DetourPiece.BEGINS else if (number == last) DetourPiece.ENDS else DetourPiece.GOES_ON, shortcut.side)
    }

    private fun meshAt(number: Int): StageMesh {
        // Two pieces of parking lot behind the start
        if (hasLot && number < 0 && number >= -lotPieces) return lot[-number - 1]
        if (isPass) return passPieceAt(number)
        val detour = detourAt(number)
        val plain = meshes.plain.takeIf { surroundings != Surroundings.EVERYTHING }
        if (detour != null) return (plain?.detours ?: meshes.detours).getValue(detour)
        return plain?.piece ?: meshes.pieces[Journey[(journeyFrom + number).mod(Journey.size)]]
    }

    private fun passPieceAt(number: Int): StageMesh {
        val gaps = if (hasRails) shortcuts.railGapsIn(number) else emptyList()
        return if (gaps.isEmpty()) meshes.passPiece else openPieces.getOrPut(number) { stage.mesh(passPiece(lanes, gaps)) }
    }

    private fun isDirt(number: Int): Boolean = !(hasLot && number < 0) && isDirtAt((number + 0.5) * PIECE_LENGTH)

    private fun coverOf(index: Int): Piece = covers[index] ?: createPaint().let { Piece(stage.add(cover, it, litAs = LitThings.ROAD), it) }.also { covers[index] = it }

    private fun beginsDirt(number: Int): Boolean = isDirt(number) && !isDirt(number - 1)

    private fun signOf(index: Int): Piece = signs[index] ?: createPaint().let { Piece(stage.add(sign, it, litAs = LitThings.ROAD), it) }.also { signs[index] = it }

    private fun Piece.layDown(number: Int, mesh: StageMesh = meshAt(number)) {
        val course = stage.course
        if (course != null) {
            course.lay(thing, mesh, paint, from = number * COURSE_PIECE)
        } else {
            thing.changeMesh(mesh)
            thing.moveTo(0f, 0f, -number * PIECE_LENGTH)
        }
    }
}
