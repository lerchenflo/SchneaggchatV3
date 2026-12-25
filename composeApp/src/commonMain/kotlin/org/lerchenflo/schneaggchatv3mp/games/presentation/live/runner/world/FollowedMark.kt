package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world

import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.stage.RunnerStage
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.stage.StageThing
import kotlin.math.sin

/** Of the race: everybody still stands or runs close together. */
private const val ARROW_AT_START_MILLIS = 2_500L
/** Before that the camera still flies around the snail. */
private const val RING_FROM_MILLIS = -500L
private const val ARROW_AFTER_PUSH_MILLIS = 1_200L

/** Says in a crowd which snail the camera follows: a ring on the ground, and an arrow when it is easily lost. */
internal class FollowedMark(stage: RunnerStage) {
    private val ring: StageThing = stage.add(stage.mesh(ringShape()), castsShadow = false)
    private val arrow: StageThing = stage.add(stage.mesh(arrowShape(WorldColors.followed)), castsShadow = false)
    private var arrowUntil = ARROW_AT_START_MILLIS

    fun onPushed(now: Long) {
        arrowUntil = now + ARROW_AFTER_PUSH_MILLIS
    }

    fun show(snail: SnailFigure, isRunning: Boolean, now: Long) {
        ring.isShown = isRunning && now >= RING_FROM_MILLIS
        arrow.isShown = isRunning && now < arrowUntil
        val pulse = sin(now / 140f)
        ring.moveTo(snail.x, snail.groundY, snail.z, pitch = snail.slope, scaleX = 1f + 0.05f * pulse)
        arrow.moveTo(snail.x, snail.y + 2.2f + 0.15f * pulse, snail.z, turn = now / 400f, scaleX = 1.4f)
    }
}
