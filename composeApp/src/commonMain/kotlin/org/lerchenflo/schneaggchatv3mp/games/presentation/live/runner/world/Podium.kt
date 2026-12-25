package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world

import org.lerchenflo.schneaggchatv3mp.games.domain.live.RunnerStanding
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.MeshShape
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Point3
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.RunnerStage
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.StageThing
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.meshShape
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.shareBetween
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.smooth
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/** Of the first, the second and the third place. */
private val STEP_HEIGHTS = listOf(1.15f, 0.75f, 0.45f)
private const val STEP_WIDTH = 1.9f
private const val STEP_DEPTH = 2.4f
private const val HIDDEN_BELOW = 0.1f
private const val RISES_AFTER = 0.45f
private const val RISES_WITHIN = 0.5f
private const val HOP_HEIGHT = 0.5f
private const val HOPS_PER_SECOND = 1.6f

/** The best one in the middle, the next one on the winner's right. */
private val STEPS_ASIDE = listOf(0f, STEP_WIDTH, -STEP_WIDTH)

/** Where somebody stands on the podium, [share] from 0 to 1 on the way there. Several can have the same [place]. */
internal class PodiumStep(val place: Int, val x: Float) {
    val height = STEP_HEIGHTS[place - 1]
    private val hopHeight = if (place == 1) HOP_HEIGHT else 0f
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

/** Rises out of the road at the end, with the best three of the [standings] on it. */
internal class Podium(stage: RunnerStage, standings: List<RunnerStanding>) {
    private val best = standings.take(STEPS_ASIDE.size)
    private val steps = STEPS_ASIDE.mapIndexed { index, x -> PodiumStep(place = best.getOrNull(index)?.place ?: (index + 1), x = x) }
    private val body: StageThing by lazy { stage.add(stage.mesh(podiumShape(steps))).also { it.isShown = true } }
    private var seconds = 0f

    /** From 0 to 1: how much of it is there. */
    var share = 0f
        private set

    fun stepOf(userId: String): PodiumStep? = steps.getOrNull(best.indexOfFirst { it.userId == userId })

    fun show(z: Float, passedSeconds: Float) {
        seconds += passedSeconds
        share = smooth(shareBetween(seconds, RISES_AFTER, RISES_AFTER + RISES_WITHIN))
        steps.forEach { it.update(share, z, seconds) }
        body.moveTo(0f, -(STEP_HEIGHTS.first() + HIDDEN_BELOW) * (1f - share), z)
    }
}

private fun podiumShape(steps: List<PodiumStep>): MeshShape = meshShape {
    steps.forEach { step ->
        box(Point3(step.x, 0f, 0f), STEP_WIDTH, step.height - 0.12f, STEP_DEPTH, WorldColors.podium[step.place - 1], glow = 0.12f)
        box(Point3(step.x, step.height - 0.12f, 0f), STEP_WIDTH + 0.1f, 0.12f, STEP_DEPTH + 0.1f, WorldColors.podiumEdge)
    }
}
