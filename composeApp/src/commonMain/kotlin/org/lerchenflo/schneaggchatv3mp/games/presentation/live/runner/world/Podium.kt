package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world

import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.stage.MeshShape
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.stage.Point3
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.stage.RunnerStage
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.stage.StageThing
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.stage.meshShape
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

internal const val PODIUM_PLACES = 3

private const val STEP_WIDTH = 1.9f
private const val STEP_DEPTH = 2.4f
private const val HIDDEN_BELOW = 0.1f
private const val RISES_AFTER = 0.45f
private const val RISES_WITHIN = 0.5f
private const val HOP_HEIGHT = 0.5f
private const val HOPS_PER_SECOND = 1.6f

/** Where somebody stands on the podium, [share] from 0 to 1 on the way there. */
internal class PodiumPlace(val x: Float, val height: Float, private val hopHeight: Float) {
    var y = 0f
        private set
    var z = 0f
        private set
    var share = 0f
        private set

    internal fun update(share: Float, z: Float, seconds: Float) {
        this.share = share
        this.z = z
        val hop = if (share < 1f) 0f else hopHeight * abs(sin(seconds * HOPS_PER_SECOND * PI.toFloat()))
        y = height * share + hop
    }
}

/** Rises out of the road at the end, with the best three on it. */
internal class Podium(private val stage: RunnerStage) {
    /** First, second and third, seen from the front: the second stands on the winner's right. */
    private val places = listOf(
        PodiumPlace(x = 0f, height = 1.15f, hopHeight = HOP_HEIGHT),
        PodiumPlace(x = STEP_WIDTH, height = 0.75f, hopHeight = 0f),
        PodiumPlace(x = -STEP_WIDTH, height = 0.45f, hopHeight = 0f),
    )
    private val steps: StageThing by lazy { stage.add(stage.mesh(podiumShape(places))).also { it.isShown = true } }
    private var best: List<String> = emptyList()
    private var seconds = 0f

    /** From 0 to 1: how much of it is there. */
    var share = 0f
        private set

    fun placeOf(userId: String): PodiumPlace? = places.getOrNull(best.indexOf(userId))

    fun show(best: List<String>, z: Float, passedSeconds: Float) {
        this.best = best
        seconds += passedSeconds
        share = smooth(shareBetween(seconds, RISES_AFTER, RISES_AFTER + RISES_WITHIN))
        places.forEach { it.update(share, z, seconds) }
        steps.moveTo(0f, -(places.first().height + HIDDEN_BELOW) * (1f - share), z)
    }
}

private fun podiumShape(places: List<PodiumPlace>): MeshShape = meshShape {
    places.forEachIndexed { index, place ->
        box(Point3(place.x, 0f, 0f), STEP_WIDTH, place.height - 0.12f, STEP_DEPTH, WorldColors.podium[index], glow = 0.12f)
        box(Point3(place.x, place.height - 0.12f, 0f), STEP_WIDTH + 0.1f, 0.12f, STEP_DEPTH + 0.1f, WorldColors.podiumEdge)
    }
}
