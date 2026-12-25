package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world.scenery

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.RunnerScene
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.stage.MeshShape
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.stage.meshShape
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world.groundShape
import kotlin.random.Random

private const val VARIANTS = 3

/** The track always begins there. */
internal val FirstScene = RunnerScene.MEADOW

/** All shapes of a scene, not on the graphics chip yet. */
internal class SceneShapes(val scene: RunnerScene, val pieces: List<PieceShapes>, val gate: MeshShape)

internal class PieceShapes(val ground: MeshShape, val scenery: MeshShape)

internal fun sceneShapes(scene: RunnerScene): SceneShapes {
    val look = scene.look
    return SceneShapes(
        scene = scene,
        pieces = List(VARIANTS) { variant ->
            val random = Random(variant)
            val land = look.hills?.let { Land(it, random) }
            PieceShapes(
                ground = groundShape(look.ground, land, random),
                scenery = meshShape { look.scenery(this, Roadside(land, random)) },
            )
        },
        gate = meshShape(look.gate),
    )
}

/** Worked out only once. The first picture of a race waits for them, so it is good to ask for them long before. */
internal val FirstSceneShapes: SceneShapes by lazy { sceneShapes(FirstScene) }

/** Works out the shapes of all scenes after the first one beside the pictures, for one picture that would take too long. */
internal class SceneWorkshop(scope: CoroutineScope) {
    private val finished = Channel<SceneShapes>(Channel.UNLIMITED)

    init {
        scope.launch(Dispatchers.Default) {
            RunnerScene.entries.filter { it != FirstScene }.forEach { finished.send(sceneShapes(it)) }
        }
    }

    /** Null while nothing new is finished. */
    fun takeFinished(): SceneShapes? = finished.tryReceive().getOrNull()
}
