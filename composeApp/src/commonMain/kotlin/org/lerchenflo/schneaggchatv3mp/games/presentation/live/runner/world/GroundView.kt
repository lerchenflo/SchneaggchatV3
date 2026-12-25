package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world

import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.stage.RunnerStage
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.stage.StageThing
import kotlin.random.Random

private const val PIECES = 6
private const val PIECES_BEHIND = 1
private const val MEADOWS = 4
private const val GROUND_SEED = 7

/** The bent world moves corners out of the box a shape is measured with. */
private const val BEND_ROOM = 14f

/** A few pieces of ground and scenery that are always put down again further ahead. */
internal class GroundView(stage: RunnerStage) {
    private class Piece(val ground: StageThing, val scenery: StageThing)

    private val groundMesh = stage.mesh(groundShape(Random(GROUND_SEED)), BEND_ROOM)
    private val meadowMeshes = List(MEADOWS) { stage.mesh(meadowShape(Random(it)), BEND_ROOM) }
    private val pieces = List(PIECES) { index ->
        Piece(
            ground = stage.add(groundMesh, castsShadow = false).also { it.isShown = true },
            scenery = stage.add(meadowMeshes[index % MEADOWS]).also { it.isShown = true },
        )
    }
    private var firstShown = Int.MIN_VALUE

    fun showAround(distance: Double) {
        val first = (distance / GROUND_LENGTH).toInt() - PIECES_BEHIND
        if (first == firstShown) return
        firstShown = first
        for (number in first until first + PIECES) {
            val piece = pieces[number.mod(PIECES)]
            piece.ground.moveTo(0f, 0f, -number * GROUND_LENGTH)
            piece.scenery.moveTo(0f, 0f, -number * GROUND_LENGTH)
        }
    }
}
