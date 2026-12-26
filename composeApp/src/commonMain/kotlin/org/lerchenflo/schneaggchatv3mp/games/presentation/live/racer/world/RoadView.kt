package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.world

import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.LastingMeshes
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.LightColor
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.LitThings
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.MeshShape
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.RunnerStage
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.StageMesh
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.VehicleLights
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.switchLights
import kotlin.random.Random

private const val PIECES = 5
private const val PIECES_BEHIND = 1

/** What comes one after the other, places in [RoadMeshes.pieces]. After the last one it begins again. */
private val Journey = listOf(0, 1, 2, 4, 3, 5, 5, 2, 0, 1, 0, 3, 2, 1)

internal class RoadShapes {
    val pieces: List<MeshShape> =
        listOf(Countryside.WOODS, Countryside.WOODS, Countryside.FIELDS, Countryside.FIELDS, Countryside.BRIDGE, Countryside.VILLAGE)
            .mapIndexed { number, countryside -> roadPiece(countryside, Random(number + 3)) }
    val finish: MeshShape = finishGate()
}

internal class RoadMeshes(val pieces: List<StageMesh>, val finish: StageMesh)

internal val LastingRoad = LastingMeshes(build = ::RoadShapes, upload = { shapes, uploadOne -> RoadMeshes(shapes.pieces.map(uploadOne), uploadOne(shapes.finish)) })

/** A few pieces of the road that are always put down again further ahead. */
internal class RoadView(stage: RunnerStage, seed: Long, finish: Double?, daytime: Daytime) {
    // The windows of the houses shine like headlights
    private val paint = stage.createLacquer(LightColor(1f, 1f, 1f)).apply { switchLights(VehicleLights.Off.copy(front = daytime.windows)) }
    private val meshes = stage.meshes(LastingRoad)
    private val pieces = List(PIECES) { stage.add(meshes.pieces[0], paint, litAs = LitThings.ROAD) }
    private val numbers = arrayOfNulls<Int>(PIECES)
    private val journeyFrom = seed.mod(Journey.size)

    init {
        if (finish != null) stage.add(meshes.finish, paint, litAs = LitThings.ROAD).apply {
            moveTo(0f, 0f, toWorldZ(finish))
            isShown = true
        }
    }

    fun show(place: Double) {
        val first = (place / PIECE_LENGTH).toInt() - PIECES_BEHIND
        for (number in first until first + PIECES) {
            val index = number.mod(PIECES)
            if (numbers[index] == number) continue
            numbers[index] = number
            pieces[index].changeMesh(meshes.pieces[Journey[(journeyFrom + number).mod(Journey.size)]])
            pieces[index].moveTo(0f, 0f, -number * PIECE_LENGTH)
            pieces[index].isShown = true
        }
    }
}
