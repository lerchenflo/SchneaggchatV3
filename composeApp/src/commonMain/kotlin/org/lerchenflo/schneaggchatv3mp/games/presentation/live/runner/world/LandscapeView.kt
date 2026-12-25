package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world

import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.RunnerScene
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.RunnerSection
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.stage.MeshShape
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.stage.RunnerStage
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.stage.StageMesh
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.stage.StageThing
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world.scenery.FirstScene
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world.scenery.SceneShapes
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world.scenery.SceneWorkshop
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world.scenery.sceneShapes

private const val PIECES = 6
private const val PIECES_BEHIND = 1

/** The bent world moves corners out of the box a shape is measured with. */
private const val BEND_ROOM = 20f

/** The scene at this place. A piece of ground always belongs to one scene, so it begins with the nearest piece. */
internal fun List<RunnerSection>.sceneAt(distance: Double): RunnerScene = sceneOfPiece(pieceAt(distance))

private fun pieceAt(distance: Double): Int = (distance / GROUND_LENGTH).toInt()

private fun List<RunnerSection>.sceneOfPiece(piece: Int): RunnerScene {
    val middle = (piece + 0.5) * GROUND_LENGTH
    return lastOrNull { it.from <= middle }?.scene ?: FirstScene
}

/** A few pieces of ground and scenery that are always put down again further ahead. */
internal class LandscapeView(private val stage: RunnerStage, private val workshop: SceneWorkshop) {
    private val meshes = SceneMeshes(stage).also { it.uploadAll(sceneShapes(FirstScene)) }
    private val pieces = List(PIECES) { Piece(meshes.find(FirstScene)) }

    fun show(sections: List<RunnerSection>, distance: Double) {
        meshes.uploadNext(workshop)
        val first = pieceAt(distance) - PIECES_BEHIND
        for (number in first until first + PIECES) {
            val scene = sections.sceneOfPiece(number).takeIf(meshes::has) ?: FirstScene
            val isFirstOfScene = number > 0 && sections.sceneOfPiece(number - 1) != scene
            pieces[number.mod(PIECES)].putDown(number, scene, isFirstOfScene)
        }
    }

    private inner class Piece(first: SceneMeshes.Finished) {
        private val ground = stage.add(first.pieces[0].ground, castsShadow = false)
        private val scenery = stage.add(first.pieces[0].scenery)
        private val gate = stage.add(first.gate)
        private var number = Int.MIN_VALUE
        private var scene: RunnerScene? = null
        private var hasGate = false

        fun putDown(number: Int, scene: RunnerScene, hasGate: Boolean) {
            if (number == this.number && scene == this.scene && hasGate == this.hasGate) return
            this.number = number
            this.scene = scene
            this.hasGate = hasGate
            val shown = meshes.find(scene)
            val variant = shown.pieces[number.mod(shown.pieces.size)]
            ground.put(variant.ground)
            scenery.put(variant.scenery)
            gate.put(shown.gate)
            gate.isShown = hasGate
        }

        private fun StageThing.put(mesh: StageMesh) {
            changeMesh(mesh)
            moveTo(0f, 0f, -number * GROUND_LENGTH)
            isShown = true
        }
    }

    /** The shapes that are on the graphics chip. */
    private class SceneMeshes(private val stage: RunnerStage) {
        class PieceMeshes(val ground: StageMesh, val scenery: StageMesh)
        class Finished(val pieces: List<PieceMeshes>, val gate: StageMesh)

        private val finished = HashMap<RunnerScene, Finished>()

        /** What is left of the scene that is being uploaded. */
        private var upload: Iterator<Unit>? = null

        fun has(scene: RunnerScene): Boolean = scene in finished

        fun find(scene: RunnerScene): Finished = finished.getValue(scene)

        fun uploadAll(shapes: SceneShapes) = steps(shapes).forEach { _ -> }

        /** A small portion for each picture, so none of them takes long. */
        fun uploadNext(workshop: SceneWorkshop) {
            val current = upload?.takeIf { it.hasNext() } ?: workshop.takeFinished()?.let { steps(it).iterator() }
            upload = current
            if (current?.hasNext() == true) current.next()
        }

        private fun steps(shapes: SceneShapes) = sequence {
            val pieces = shapes.pieces.map { piece ->
                val ground = upload(piece.ground)
                val scenery = upload(piece.scenery)
                PieceMeshes(ground, scenery)
            }
            finished[shapes.scene] = Finished(pieces, gate = upload(shapes.gate))
        }

        private suspend fun SequenceScope<Unit>.upload(shape: MeshShape): StageMesh = stage.mesh(shape, BEND_ROOM).also { yield(Unit) }
    }
}
